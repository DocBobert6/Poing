package app.poing

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.documentfile.provider.DocumentFile
import java.io.ByteArrayOutputStream
import java.io.InputStream

/**
 * Alpha.39 — largest importable ROM, in bytes (audit A9c).
 * A real GB/GBC/GBA ROM is at most 32 MB; the cap is 64 MB so
 * a corrupt or lying stream is refused instead of being loaded
 * whole into memory.
 */
const val MAX_ROM_BYTES = 64 * 1024 * 1024

/**
 * Alpha.39 — reads at most [cap] bytes; returns null when the
 * stream holds more than [cap] bytes. The over-cap chunk is
 * never buffered, so a lying stream cannot grow memory without
 * bound (audit A9c: the old code called readBytes() with no cap
 * at all). Mirrors Atomic's Library.readCapped.
 */
internal fun readCapped(input: InputStream, cap: Int): ByteArray? {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var total = 0
    while (true) {
        val read = input.read(buffer)
        if (read == -1) break
        if (total + read > cap) return null
        out.write(buffer, 0, read)
        total += read
    }
    return out.toByteArray()
}

/** The outcome of a folder import: how many games landed, skipped, or failed. */
data class ImportResult(
    val imported: Int,
    val skipped: Int,
    val failed: Int,
    /** Alpha.39 — of the failures, how many were over the 64 MB import cap. */
    val tooLarge: Int = 0,
)

/** The outcome of a single-file import, so the screen can say why a file was refused. */
sealed interface SingleImportResult {
    data class Added(val game: LibraryGame) : SingleImportResult
    /** The file (or the ROM inside its .zip) is over the 64 MB import cap. */
    data object TooLarge : SingleImportResult
    /** The file could not be read, or is not a Game Boy ROM. */
    data object Failed : SingleImportResult
}

fun displayName(context: Context, uri: Uri): String? {
    return context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
    }
}

/**
 * Import one picked file into the library. The picked file is
 * copied — the library never points at the user's original.
 * Alpha.39 — the read is capped at [MAX_ROM_BYTES]: a file
 * over the cap is refused as [SingleImportResult.TooLarge]
 * instead of being loaded whole into memory, and the .zip
 * entry inside is capped again in [LibraryStore.addZip], so a
 * zip bomb cannot get past the cap by compressing well.
 */
fun importSingleFile(context: Context, store: LibraryStore, uri: Uri): SingleImportResult {
    val name = displayName(context, uri) ?: return SingleImportResult.Failed
    val stream = context.contentResolver.openInputStream(uri)
        ?: return SingleImportResult.Failed
    // readCapped returns null only for an over-cap stream, so
    // a null here is too large, not unreadable.
    val bytes = stream.use { readCapped(it, MAX_ROM_BYTES) }
        ?: return SingleImportResult.TooLarge
    val game = store.addStream(bytes, name) ?: return SingleImportResult.Failed
    return SingleImportResult.Added(game)
}

/**
 * Import every Game Boy ROM in a picked folder (up to 4 levels
 * deep). Files that are not .gb / .gbc / .gba / .zip are skipped,
 * not errors; a file that fails to read counts as failed.
 */
fun importFolder(context: Context, store: LibraryStore, treeUri: Uri): ImportResult {
    val root = DocumentFile.fromTreeUri(context, treeUri)
        ?: return ImportResult(0, 0, 1)
    var imported = 0
    var skipped = 0
    var failed = 0
    var tooLarge = 0

    fun walk(dir: DocumentFile, depth: Int) {
        if (depth > 4) return
        for (child in dir.listFiles()) {
            if (child.isDirectory) {
                walk(child, depth + 1)
                continue
            }
            val name = child.name ?: continue
            val ext = name.substringAfterLast('.', "").lowercase()
            if (ext !in setOf("gb", "gbc", "gba", "zip")) {
                skipped++
                continue
            }
            try {
                // Alpha.39 — the read is capped at MAX_ROM_BYTES:
                // an over-cap file is a failure, counted
                // separately so the summary can say why. A null
                // stream is unreadable, not too large.
                val stream = context.contentResolver.openInputStream(child.uri)
                if (stream == null) {
                    failed++
                    continue
                }
                val bytes = stream.use { readCapped(it, MAX_ROM_BYTES) }
                if (bytes == null) {
                    failed++
                    tooLarge++
                    continue
                }
                if (store.addStream(bytes, name) != null) imported++ else skipped++
            } catch (_: Exception) {
                failed++
            }
        }
    }

    walk(root, 0)
    return ImportResult(imported, skipped, failed, tooLarge)
}

/**
 * Import the BIOS files in a picked folder: the three expected
 * filenames (gb_bios.bin / gbc_bios.bin / gba_bios.bin,
 * case-insensitive), each replacing an already-installed one —
 * the same as the per-file Replace. Only the folder's top level
 * is scanned, and only those three names count; every other file
 * is ignored, never an error. Returns which kinds landed, which
 * were in the folder but could not be read, and which were not
 * in the folder at all. The folder's URI permission is taken as
 * persistable when the grant allows it (the scan itself runs at
 * once, on the transient grant, so a refused persist still
 * imports); BIOS is never gated and nothing is ever downloaded.
 */
fun importBiosFolder(
    context: Context,
    bios: BiosStore,
    treeUri: Uri,
): Triple<List<BiosKind>, List<BiosKind>, List<BiosKind>> {
    val root = DocumentFile.fromTreeUri(context, treeUri)
        ?: return Triple(emptyList(), emptyList(), BiosKind.entries.toList())
    try {
        context.contentResolver.takePersistableUriPermission(
            treeUri, Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
    } catch (_: Exception) {
        // The transient grant still covers the immediate scan.
    }
    val imported = mutableListOf<BiosKind>()
    val unreadable = mutableListOf<BiosKind>()
    val found = mutableSetOf<BiosKind>()
    for (child in root.listFiles()) {
        if (child.isDirectory) continue
        val kind = child.name?.let { biosKindForFileName(it) } ?: continue
        if (kind in found) continue // First match wins per kind.
        found += kind
        try {
            val bytes = context.contentResolver.openInputStream(child.uri)
                ?.use { it.readBytes() }
            if (bytes == null) {
                unreadable += kind
                continue
            }
            bios.import(kind, bytes)
            imported += kind
        } catch (_: Exception) {
            unreadable += kind
        }
    }
    val missing = BiosKind.entries.filter { it !in found }
    return Triple(imported, unreadable, missing)
}
