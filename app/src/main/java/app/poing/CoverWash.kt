package app.poing

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.ByteArrayOutputStream
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Alpha.42 — the library tile's blurred wash (audit A5, ported
 * from Atomic's alpha.64): the background behind a row's tile +
 * title, and behind a grid cell's tile + title, is a blurred,
 * darkened copy of that game's own box art. Generated once from
 * the cover, cached on disk as `cover-wash/<id>.png`, and
 * deleted with the game. No-art tiles keep Poing's existing
 * fallback background (the dark tile / black surface) — Atomic's
 * charcoal fallback is NOT imported; Poing keeps its own theme.
 *
 * THE DESIGN PASS (the audit called for one — Atomic's tiles
 * are larger than Poing's 56dp rows / 120dp grid cells):
 *
 * 1. The wash sits behind the tile + title ONLY, never under
 *    the action buttons/links. The buttons are purple text
 *    (luminance ~0.15, 4.03:1 on black — already the floor),
 *    and purple on any wash bright enough to see drops below
 *    readable contrast, so the buttons stay on the existing
 *    black surface. The white title and silver subtitle sit
 *    on the wash (see the darkening below).
 * 2. Darkening is 85% black (0xD9), stronger than Atomic's
 *    45% (0x73) — Atomic puts no text on its wash, Poing
 *    puts the white row title on it. Worst case, a pure-white
 *    cover: the wash lands at 0.15 luminance, so the white
 *    title is 5.25:1 and the silver subtitle ~3.2:1; a typical
 *    mid-tone cover (average ~0.4) lands at 0.06, so the
 *    title is 9.5:1 and the subtitle 5.8:1.
 * 3. Blur is Atomic's trick, unchanged: downscale hard to
 *    24x16 (which IS the blur) and upscale back to 216x144.
 *    At Poing's sizes the wash is cropped to fill, so the
 *    216x144 file serves both the wide-short row band and
 *    the grid cell.
 */

/**
 * The wash darkening, as a black overlay's alpha: 0xD9 is 85%
 * black over the blurred art. See the design note above for
 * the worst-case contrast math behind the number. Applied as
 * pixel math in [darkenWashPixels], not Canvas.drawColor:
 * the Canvas call is exact SRC_OVER on a real device, but
 * Robolectric's shadow Canvas does not execute it (proven by
 * the alpha.42 CI failure — the wash decoded pure white), so
 * the darkening must be observable in a test.
 */
const val WASH_DARKEN_ALPHA: Int = 0xD9 // 217 of 255, i.e. 85% black

/** The wash is generated at Atomic's size: 216x144. */
const val WASH_WIDTH: Int = 216
const val WASH_HEIGHT: Int = 144

/** The blur step: downscale to 24x16, which is the blur. */
const val WASH_TINY_WIDTH: Int = 24
const val WASH_TINY_HEIGHT: Int = 16

/**
 * The wash file for a game, under the app's files root — the
 * same shared-path shape as Atomic's coverBlurFile(root, sha),
 * so the store, the repository, and the tiles can never
 * disagree about where it lives. One file per game, named by
 * the game id, next to (never inside) covers/.
 */
fun coverWashFile(root: File, id: String): File =
    File(File(root, "cover-wash"), "$id.png")

/**
 * A wash is fresh only when it exists and is at least as new
 * as the cover it was made from — a replaced cover (custom
 * cover set, re-download) regenerates it instead of showing
 * the old wash. Pure java.io, so this is unit-testable on the
 * JVM.
 */
fun washIsFresh(coverFile: File, washFile: File): Boolean =
    washFile.isFile && coverFile.lastModified() <= washFile.lastModified()

/**
 * Darken a wash bitmap in place: each channel keeps
 * (255 - [WASH_DARKEN_ALPHA])/255 of its value — the exact
 * result of drawing 85% black over opaque art with SRC_OVER
 * (255 keeps 38, 0 keeps 0). The alpha channel is untouched:
 * the wash is opaque art, and the darkening must never make
 * it transparent. Pixel math, not Canvas: Robolectric's
 * shadow Canvas does not execute drawColor, so a Canvas
 * darkening would be unprovable in a test (and invisible in
 * the test run) — this loop is exact on device and under
 * Robolectric alike.
 */
fun darkenWashPixels(bitmap: Bitmap) {
    val keep = 255 - WASH_DARKEN_ALPHA // 38
    val pixels = IntArray(bitmap.width * bitmap.height)
    bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
    for (i in pixels.indices) {
        val p = pixels[i]
        val a = p ushr 24
        val r = ((p shr 16) and 0xFF) * keep / 255
        val g = ((p shr 8) and 0xFF) * keep / 255
        val b = (p and 0xFF) * keep / 255
        pixels[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
    }
    bitmap.setPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
}

/**
 * Generate a game's wash from its decoded cover bitmap and
 * write it atomically to [washFile] (alpha.39's helper — a
 * kill mid-write never leaves a torn wash). The source bitmap
 * is the repository's decoded cover: it is never recycled
 * here (it belongs to the covers map) and only its colour
 * information is used — the wash needs 24x16 of it. False,
 * never throwing, when the encode or the write fails; the
 * caller then shows the fallback background.
 */
fun generateCoverWash(source: Bitmap, washFile: File): Boolean {
    return try {
        val tiny = Bitmap.createScaledBitmap(source, WASH_TINY_WIDTH, WASH_TINY_HEIGHT, true)
        val big = Bitmap.createScaledBitmap(tiny, WASH_WIDTH, WASH_HEIGHT, true)
        tiny.recycle()
        darkenWashPixels(big)
        val out = ByteArrayOutputStream()
        val encoded = big.compress(Bitmap.CompressFormat.PNG, 100, out)
        big.recycle()
        if (!encoded) return false
        writeFileAtomically(washFile, out.toByteArray())
    } catch (_: Exception) {
        false
    }
}

/**
 * Load a game's wash for display: the cached file when it is
 * fresh, a fresh generation when the cover is newer, null
 * when there is no cover or the generation fails (the tile
 * then keeps its fallback background). The generation runs
 * on IO; the cached file just decodes. Re-runs whenever the
 * cover bitmap, the cover file, or the wash file changes —
 * a new cover object means the check runs again, so a
 * re-fetched cover regenerates instead of showing the old
 * wash. Suspends so the caller (a LaunchedEffect) can run it
 * off the main thread.
 */
suspend fun loadOrGenerateCoverWash(
    coverBitmap: Bitmap?,
    coverFile: File?,
    washFile: File?,
): ImageBitmap? {
    if (coverBitmap == null || coverFile == null || washFile == null) return null
    if (washIsFresh(coverFile, washFile)) {
        decodeCoverFile(washFile)?.asImageBitmap()?.let { return it }
    }
    val generated = withContext(Dispatchers.IO) { generateCoverWash(coverBitmap, washFile) }
    if (!generated) return null
    return decodeCoverFile(washFile)?.asImageBitmap()
}

/**
 * A row/cell's wash, resolved from its cover: null while
 * there is no art, or while the generation is still running,
 * or when it fails. The bitmap is remembered per cover, so a
 * recomposition never re-decodes and a scroll back over the
 * same tiles never regenerates — the disk file is the cache.
 */
@Composable
fun rememberCoverWash(
    coverBitmap: Bitmap?,
    coverFile: File?,
    washFile: File?,
): ImageBitmap? {
    var wash by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(coverBitmap, coverFile?.absolutePath, washFile?.absolutePath) {
        wash = loadOrGenerateCoverWash(coverBitmap, coverFile, washFile)
    }
    return wash
}
