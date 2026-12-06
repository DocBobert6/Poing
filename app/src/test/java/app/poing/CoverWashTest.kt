package app.poing

import android.graphics.Bitmap
import android.graphics.Color
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Alpha.42 — the blurred wash: freshness, generation, loading.
 *
 * Pinned to emulated SDK 35, same as the startup gate.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CoverWashTest {

    @get:Rule
    val temp = TemporaryFolder()

    private fun solidBitmap(width: Int, height: Int, color: Int): Bitmap =
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
            it.eraseColor(color)
        }

    private fun writePng(bitmap: Bitmap, file: File) {
        file.parentFile?.mkdirs()
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    // -- freshness ---------------------------------------------------

    @Test
    fun washIsFreshOnlyWhenItExistsAndIsNotOlderThanTheCover() {
        val cover = temp.newFile("cover.png").apply { writeText("cover") }
        val wash = File(temp.root, "wash.png")
        assertFalse("no wash file yet", washIsFresh(cover, wash))
        wash.writeText("wash")
        wash.setLastModified(cover.lastModified())
        assertTrue("same age is fresh", washIsFresh(cover, wash))
        wash.setLastModified(cover.lastModified() + 1000)
        assertTrue("newer wash is fresh", washIsFresh(cover, wash))
        wash.setLastModified(cover.lastModified() - 1000)
        assertFalse("older wash is stale", washIsFresh(cover, wash))
    }

    // -- generation --------------------------------------------------

    @Test
    fun generateCoverWashDarkensAWhiteCoverToNearBlack() {
        val white = solidBitmap(64, 64, Color.WHITE)
        // The source must really be white, or this test would
        // pass on a blank bitmap without proving the darkening.
        assertEquals(255, Color.red(white.getPixel(0, 0)))
        val washFile = coverWashFile(temp.root, "abc123")
        assertTrue(generateCoverWash(white, washFile))
        assertTrue("the wash file must exist", washFile.isFile)
        assertFalse(
            "no temp file left behind",
            File(temp.root, "cover-wash/abc123.png.tmp").exists(),
        )
        val decoded = decodeCoverFile(washFile)
        assertNotNull("the wash must decode", decoded)
        assertEquals(216, decoded!!.width)
        assertEquals(144, decoded.height)
        // A pure-white cover darkened 85% lands at 0.15
        // luminance — 38 per channel. The 48 cap leaves room
        // for the resampling filter; a wash that skipped the
        // darkening would read 255 and fail here.
        val pixel = decoded.getPixel(108, 72)
        assertTrue("red must be darkened, was ${Color.red(pixel)}", Color.red(pixel) <= 48)
        assertTrue("green must be darkened, was ${Color.green(pixel)}", Color.green(pixel) <= 48)
        assertTrue("blue must be darkened, was ${Color.blue(pixel)}", Color.blue(pixel) <= 48)
    }

    @Test
    fun darkenWashPixelsKeeps38Of255() {
        // The pixel math, pinned directly: 85% black over
        // opaque white keeps 38 of 255 per channel, and the
        // alpha stays opaque — the darkening must never make
        // the wash transparent.
        val bitmap = solidBitmap(4, 4, Color.WHITE)
        darkenWashPixels(bitmap)
        val pixel = bitmap.getPixel(0, 0)
        assertEquals(38, Color.red(pixel))
        assertEquals(38, Color.green(pixel))
        assertEquals(38, Color.blue(pixel))
        assertEquals(255, Color.alpha(pixel))
    }

    @Test
    fun generateCoverWashKeepsTheHueOfAColouredCover() {
        // A pure-red cover stays red, only darker: the wash is
        // a tint of the game's art, not a grey smear.
        val red = solidBitmap(64, 64, Color.RED)
        val washFile = coverWashFile(temp.root, "abc123")
        assertTrue(generateCoverWash(red, washFile))
        val decoded = decodeCoverFile(washFile)
        assertNotNull(decoded)
        val pixel = decoded!!.getPixel(108, 72)
        assertTrue("red must dominate, was $pixel", Color.red(pixel) > Color.green(pixel))
        assertTrue("red must dominate, was $pixel", Color.red(pixel) > Color.blue(pixel))
    }

    // -- loading -----------------------------------------------------

    @Test
    fun loadOrGenerateCoverWashReturnsNullWithoutArt() = runBlocking {
        val washFile = coverWashFile(temp.root, "abc123")
        assertNull(
            loadOrGenerateCoverWash(null, File(temp.root, "cover.png"), washFile),
        )
        assertFalse("no wash file without art", washFile.exists())
    }

    @Test
    fun loadOrGenerateCoverWashGeneratesOnceThenReusesTheFile() = runBlocking {
        val white = solidBitmap(64, 64, Color.WHITE)
        val coverFile = temp.newFile("cover.png").also { writePng(white, it) }
        val washFile = coverWashFile(temp.root, "abc123")

        val first = loadOrGenerateCoverWash(white, coverFile, washFile)
        assertNotNull("first load generates", first)
        assertEquals(216, first!!.width)
        assertEquals(144, first.height)
        assertTrue("the wash file must exist", washFile.isFile)

        val generatedAt = washFile.lastModified()
        val second = loadOrGenerateCoverWash(white, coverFile, washFile)
        assertNotNull("second load reuses", second)
        assertEquals(
            "a fresh wash is reused, not regenerated",
            generatedAt,
            washFile.lastModified(),
        )

        // A replaced cover (newer than the wash) regenerates:
        // force the wash older than the cover and load again.
        washFile.setLastModified(1000)
        val third = loadOrGenerateCoverWash(white, coverFile, washFile)
        assertNotNull("stale wash regenerates", third)
        assertTrue(
            "the wash file must be rewritten, was ${washFile.lastModified()}",
            washFile.lastModified() > 1000,
        )
    }
}
