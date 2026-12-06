package app.poing

import java.io.File

/**
 * Alpha.39 — writes [bytes] to [file] atomically (audit A4):
 * to a temp file in the same directory, then renamed over the
 * target. A crash or failure mid-write leaves the old file
 * intact (or no file at all), never a truncated live file, and
 * the temp file is deleted. The temp file lives in the same
 * directory precisely so the rename never crosses filesystems
 * (rename(2) is atomic within one). Returns false, never
 * throws, when the write or the rename fails.
 *
 * Mirrors Atomic's Store.writeFileAtomically; Poing's cover
 * writes already prove the same pattern in-tree
 * (CoverRepository.kt, ".tmp" + renameTo). The save writes
 * (battery save, save states, RA sidecar) all go through
 * here now, so a kill mid-write can no longer tear one.
 */
fun writeFileAtomically(file: File, bytes: ByteArray): Boolean {
    file.parentFile?.mkdirs()
    val tmp = File(file.parentFile, "${file.name}.tmp")
    return try {
        tmp.writeBytes(bytes)
        if (tmp.renameTo(file)) {
            true
        } else {
            tmp.delete()
            false
        }
    } catch (_: Exception) {
        tmp.delete()
        false
    }
}
