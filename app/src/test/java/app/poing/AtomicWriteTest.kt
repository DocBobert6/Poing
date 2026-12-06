package app.poing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Alpha.39 — the atomic writer (audit A4): a write either
 * lands whole or leaves the old file intact, and never leaves
 * a temp file behind.
 */
class AtomicWriteTest {
    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun writesNewFileWhole() {
        val file = File(temp.root, "game.sav")
        assertTrue(writeFileAtomically(file, byteArrayOf(1, 2, 3)))
        assertEquals(listOf<Byte>(1, 2, 3), file.readBytes().toList())
        assertFalse(File(temp.root, "game.sav.tmp").exists())
    }

    @Test
    fun overwriteReplacesTheOldFile() {
        val file = File(temp.root, "game.sav")
        file.writeBytes(byteArrayOf(9, 9))
        assertTrue(writeFileAtomically(file, byteArrayOf(1, 2, 3)))
        assertEquals(listOf<Byte>(1, 2, 3), file.readBytes().toList())
        assertFalse(File(temp.root, "game.sav.tmp").exists())
    }

    @Test
    fun failedWriteReturnsFalseAndKeepsTheOldFile() {
        // The parent path is an existing file, so the write
        // cannot proceed: the call returns false instead of
        // throwing, and the old file is untouched.
        val blocker = File(temp.root, "blocker")
        blocker.writeBytes(byteArrayOf(7))
        val file = File(blocker, "game.sav")
        assertFalse(writeFileAtomically(file, byteArrayOf(1, 2, 3)))
        assertEquals(listOf<Byte>(7), blocker.readBytes().toList())
        assertFalse(file.exists())
    }

    @Test
    fun failedWriteLeavesNoTempFile() {
        val blocker = File(temp.root, "blocker")
        blocker.writeBytes(byteArrayOf(7))
        writeFileAtomically(File(blocker, "game.sav"), byteArrayOf(1, 2, 3))
        assertTrue(temp.root.listFiles().none { it.name.endsWith(".tmp") })
    }
}
