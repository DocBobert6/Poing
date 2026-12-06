package app.poing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Alpha.39 — the 64 MB import cap (audit A9c): a stream over
 * the cap is refused without ever being buffered whole, and a
 * .zip entry is capped as it is read, so a zip bomb cannot get
 * past the cap by compressing well.
 */
class ImportCapTest {
    @get:Rule
    val temp = TemporaryFolder()

    private fun store() = LibraryStore(temp.root)

    @Test
    fun readCappedReturnsBytesUnderTheCap() {
        val bytes = readCapped(ByteArrayInputStream(byteArrayOf(1, 2, 3)), 64)
        assertEquals(listOf<Byte>(1, 2, 3), bytes?.toList())
    }

    @Test
    fun readCappedReturnsBytesAtExactlyTheCap() {
        val bytes = readCapped(ByteArrayInputStream(ByteArray(64) { 1 }), 64)
        assertEquals(64, bytes?.size)
    }

    @Test
    fun readCappedRefusesOneByteOverTheCap() {
        assertNull(readCapped(ByteArrayInputStream(ByteArray(65) { 1 }), 64))
    }

    @Test
    fun readCappedReturnsEmptyForAnEmptyStream() {
        val bytes = readCapped(ByteArrayInputStream(ByteArray(0)), 64)
        assertEquals(0, bytes?.size)
    }

    @Test
    fun readCappedNeverBuffersTheOverCapChunk() {
        // A stream that yields 10 MB past a 64-byte cap: the
        // refusal must come back without buffering the rest.
        val big = object : ByteArrayInputStream(ByteArray(0)) {
            var remaining = 10 * 1024 * 1024
            override fun read(b: ByteArray, off: Int, len: Int): Int {
                if (remaining <= 0) return -1
                val n = minOf(len, remaining)
                remaining -= n
                return n
            }
        }
        assertNull(readCapped(big, 64))
        assertTrue(big.remaining > 0)
    }

    @Test
    fun zipEntryOverTheCapIsRefused() {
        // 65 MB of zeros compresses to almost nothing, so the
        // zip itself is small — but the entry inside is over
        // the cap, and addZip must refuse it, not buffer it.
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zos ->
            zos.putNextEntry(ZipEntry("big.gba"))
            val chunk = ByteArray(64 * 1024)
            var left = MAX_ROM_BYTES + 1
            while (left > 0) {
                val n = minOf(chunk.size, left)
                zos.write(chunk, 0, n)
                left -= n
            }
            zos.closeEntry()
        }
        assertNull(store().addZip(out.toByteArray(), "big.zip"))
    }

    @Test
    fun importResultTooLargeDefaultsToZero() {
        assertEquals(0, ImportResult(1, 0, 0).tooLarge)
    }
}
