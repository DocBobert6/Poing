package app.poing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class LibraryStoreTest {
    @get:Rule
    val temp = TemporaryFolder()

    private fun store() = LibraryStore(temp.root)

    @Test
    fun addAndListRoundTrip() {
        val store = store()
        val game = store.addRom(GameSystemTest.fakeGbHeader(0x00, "TETRIS"), "tetris.gb")
        assertEquals("TETRIS", game?.title)
        assertEquals(GameSystem.GB, game?.system)
        assertTrue(store.gameFile(game!!).exists())
        // A fresh store on the same root reads the same index.
        assertEquals(listOf(game), LibraryStore(temp.root).list())
    }

    @Test
    fun reimportReplacesInsteadOfDuplicating() {
        val store = store()
        val bytes = GameSystemTest.fakeGbHeader(0x00, "TETRIS")
        val first = store.addRom(bytes, "tetris.gb")!!
        val second = store.addRom(bytes, "tetris-copy.gb")!!
        assertEquals(first.id, second.id)
        assertEquals(1, store.list().size)
    }

    @Test
    fun gbcInGbFileStillPlaysAsGbc() {
        val store = store()
        val game = store.addRom(GameSystemTest.fakeGbHeader(0xC0, "POKEMON"), "poke.gb")
        assertEquals(GameSystem.GBC, game?.system)
    }

    @Test
    fun nonRomBytesAreRejected() {
        val store = store()
        assertNull(store.addRom("hello world".toByteArray(), "hello.txt"))
        assertNull(store.addRom(ByteArray(0x200), "blank.gb"))
        assertEquals(0, store.list().size)
    }

    @Test
    fun zipUnwrapsFirstRomEntry() {
        val store = store()
        val rom = GameSystemTest.fakeGbaHeader("GOLDEN SUN")
        val zip = zipBytes(
            mapOf("readme.txt" to "hi".toByteArray(), "golden.gba" to rom),
        )
        val game = store.addZip(zip, "games.zip")
        assertEquals("GOLDEN SUN", game?.title)
        assertEquals(GameSystem.GBA, game?.system)
    }

    @Test
    fun zipWithNoRomReturnsNull() {
        val store = store()
        val zip = zipBytes(mapOf("readme.txt" to "hi".toByteArray()))
        assertNull(store.addZip(zip, "empty.zip"))
    }

    @Test
    fun titleFallsBackToFileName() {
        val store = store()
        val game = store.addRom(GameSystemTest.fakeGbHeader(0x00, ""), "my-cool-game.gb")
        assertEquals("my-cool-game", game?.title)
    }

    @Test
    fun removeDeletesCopySavesAndCover() {
        val store = store()
        val game = store.addRom(GameSystemTest.fakeGbHeader(0x00, "TETRIS"), "tetris.gb")!!
        // Fake a battery save and a cached cover for this game.
        val saves = temp.root.resolve("saves").apply { mkdirs() }
        saves.resolve("${game.id}.sav").writeText("save")
        val covers = temp.root.resolve("covers").apply { mkdirs() }
        covers.resolve("${game.id}.png").writeText("png")
        // Alpha.42 — fake a blurred wash for this game too.
        val wash = coverWashFile(temp.root, game.id).apply {
            parentFile?.mkdirs()
            writeText("wash")
        }
        store.remove(game)
        assertFalse(store.gameFile(game).exists())
        assertFalse(saves.resolve("${game.id}.sav").exists())
        assertFalse(covers.resolve("${game.id}.png").exists())
        assertFalse("the wash goes with the game", wash.exists())
        assertEquals(0, store.list().size)
    }

    @Test
    fun removeDeletesCheatFile() {
        val store = store()
        val game = store.addRom(GameSystemTest.fakeGbHeader(0x00, "TETRIS"), "tetris.gb")!!
        val cheats = temp.root.resolve("cheats").apply { mkdirs() }
        cheats.resolve("${game.id}.txt").writeText("1|01234567\n")
        assertTrue(cheats.resolve("${game.id}.txt").exists())
        store.remove(game)
        assertFalse(cheats.resolve("${game.id}.txt").exists())
    }

    @Test
    fun malformedIndexLinesAreSkipped() {
        val store = store()
        store.addRom(GameSystemTest.fakeGbHeader(0x00, "TETRIS"), "tetris.gb")
        temp.root.resolve("library.txt").appendText("garbage|line\n")
        assertEquals(1, store.list().size)
    }

    // -- alpha.38: display names + Rename ------------------------

    @Test
    fun displayNamePrefersRenameThenCoverThenStemThenHeader() {
        assertEquals("Mine", resolveDisplayName("Mine", "Cover", "stem", "HEADER"))
        assertEquals("Cover", resolveDisplayName("", "Cover", "stem", "HEADER"))
        assertEquals("Cover", resolveDisplayName("  ", "Cover", "stem", "HEADER"))
        assertEquals("stem", resolveDisplayName("", null, "stem", "HEADER"))
        assertEquals("stem", resolveDisplayName("", "  ", "stem", "HEADER"))
        assertEquals("HEADER", resolveDisplayName("", null, "", "HEADER"))
        assertEquals("HEADER", resolveDisplayName("", null, "  ", "HEADER"))
    }

    @Test
    fun displayNameTrimsTheWinner() {
        assertEquals("Mine", resolveDisplayName("  Mine  ", null, "stem", "HEADER"))
        assertEquals("Cover", resolveDisplayName("", "  Cover  ", "stem", "HEADER"))
    }

    @Test
    fun fileStemDropsTheExtension() {
        assertEquals("Kirby", fileStem("Kirby.gba"))
        assertEquals("tetris", fileStem("tetris.gb"))
        assertEquals("noext", fileStem("noext"))
        assertEquals("my.game", fileStem("my.game.gbc"))
    }

    @Test
    fun renameRoundTripsThroughAFreshStore() {
        val store = store()
        val game = store.addRom(GameSystemTest.fakeGbHeader(0x00, "TETRIS"), "tetris.gb")!!
        assertTrue(store.rename(game, "My Tetris"))
        assertEquals("My Tetris", LibraryStore(temp.root).list().single().customName)
    }

    @Test
    fun renameIsTrimmedAndEmptyClears() {
        val store = store()
        val game = store.addRom(GameSystemTest.fakeGbHeader(0x00, "TETRIS"), "tetris.gb")!!
        store.rename(game, "  Padded  ")
        assertEquals("Padded", LibraryStore(temp.root).list().single().customName)
        store.rename(game, "   ")
        assertEquals("", LibraryStore(temp.root).list().single().customName)
    }

    @Test
    fun renameOfAnUnknownGameReturnsFalse() {
        val store = store()
        val game = store.addRom(GameSystemTest.fakeGbHeader(0x00, "TETRIS"), "tetris.gb")!!
        assertFalse(store.rename(game.copy(id = "nope"), "X"))
    }

    @Test
    fun reimportKeepsTheRename() {
        val store = store()
        val bytes = GameSystemTest.fakeGbHeader(0x00, "TETRIS")
        val first = store.addRom(bytes, "tetris.gb")!!
        store.rename(first, "My Tetris")
        val second = store.addRom(bytes, "tetris-copy.gb")!!
        assertEquals("My Tetris", second.customName)
        assertEquals(1, store.list().size)
    }

    @Test
    fun oldSevenFieldIndexLinesParseWithNoRename() {
        val store = store()
        store.addRom(GameSystemTest.fakeGbHeader(0x00, "TETRIS"), "tetris.gb")
        // Strip the 8th field the current writer adds, so the
        // file reads exactly like a pre-alpha.38 index.
        val file = temp.root.resolve("library.txt")
        file.writeText(
            file.readLines().joinToString("\n") { it.substringBeforeLast('|') } + "\n",
        )
        val games = LibraryStore(temp.root).list()
        assertEquals(1, games.size)
        assertEquals("", games.single().customName)
        assertEquals("TETRIS", games.single().title)
    }

    private fun zipBytes(entries: Map<String, ByteArray>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zos ->
            for ((name, bytes) in entries) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(bytes)
                zos.closeEntry()
            }
        }
        return out.toByteArray()
    }
}
