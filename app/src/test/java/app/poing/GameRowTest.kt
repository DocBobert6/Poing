package app.poing

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.unit.dp
import java.io.File
import java.io.FileOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Phase 6 (item 5) — the library row shows "Played …" when the
 * game has playtime, and nothing when it has none.
 *
 * Pinned to emulated SDK 35, same as the startup gate.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class GameRowTest {

    @get:Rule
    val composeRule = createComposeRule()

    @get:Rule
    val temp = TemporaryFolder()

    private fun game() = LibraryGame(
        id = "abc123",
        title = "TETRIS",
        system = GameSystem.GB,
        fileName = "abc123.gb",
        sourceName = "tetris.gb",
        sha256 = "abc123",
        addedAt = 0L,
    )

    // -- alpha.42: blurred wash -----------------------------------

    private fun writePng(bitmap: Bitmap, file: File) {
        file.parentFile?.mkdirs()
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    private fun whiteCover(): Bitmap =
        Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).also {
            it.eraseColor(Color.WHITE)
        }

    @Test
    fun rowShowsPlaytimeWhenPlayed() {
        composeRule.setContent {
            PoingTheme {
                GameRow(
                    game = game(),
                    coverBitmap = null,
                    onPlay = {},
                    onRemove = {},
                    playtimeSeconds = 7500,
                )
            }
        }
        composeRule.onNodeWithText("TETRIS").assertIsDisplayed()
        composeRule.onNodeWithText("Played 2h 5m").assertIsDisplayed()
    }

    @Test
    fun rowShowsNoPlaytimeLineWhenNeverPlayed() {
        composeRule.setContent {
            PoingTheme {
                GameRow(
                    game = game(),
                    coverBitmap = null,
                    onPlay = {},
                    onRemove = {},
                    playtimeSeconds = 0,
                )
            }
        }
        composeRule.onNodeWithText("TETRIS").assertIsDisplayed()
        composeRule.onAllNodesWithText("Played", substring = true).assertCountEquals(0)
    }

    @Test
    fun sampleSizeBringsTheLongSideTo512() {
        assertEquals(1, sampleSizeFor(240, 160))
        assertEquals(1, sampleSizeFor(512, 512))
        assertEquals(2, sampleSizeFor(513, 513))
        assertEquals(2, sampleSizeFor(1024, 1024))
        assertEquals(4, sampleSizeFor(2048, 1024))
        assertEquals(8, sampleSizeFor(4096, 300))
    }

    /**
     * The grid cell shows the same title, badge, playtime and
     * actions as the row — it is the same game, only laid out
     * as a tile.
     */
    @Test
    fun gridCellShowsPlaytimeWhenPlayed() {
        composeRule.setContent {
            PoingTheme {
                GameGridCell(
                    game = game(),
                    coverBitmap = null,
                    onPlay = {},
                    onRemove = {},
                    playtimeSeconds = 7500,
                )
            }
        }
        composeRule.onNodeWithText("TETRIS").assertIsDisplayed()
        composeRule.onNodeWithText("GB · tetris.gb").assertIsDisplayed()
        composeRule.onNodeWithText("Played 2h 5m").assertIsDisplayed()
        composeRule.onNodeWithText("Saves").assertIsDisplayed()
        composeRule.onNodeWithText("Remove").assertIsDisplayed()
    }

    @Test
    fun gridCellShowsNoPlaytimeLineWhenNeverPlayed() {
        composeRule.setContent {
            PoingTheme {
                GameGridCell(
                    game = game(),
                    coverBitmap = null,
                    onPlay = {},
                    onRemove = {},
                    playtimeSeconds = 0,
                )
            }
        }
        composeRule.onNodeWithText("TETRIS").assertIsDisplayed()
        composeRule.onAllNodesWithText("Played", substring = true).assertCountEquals(0)
    }

    @Test
    fun gridCellTapPlays() {
        var played = false
        composeRule.setContent {
            PoingTheme {
                GameGridCell(
                    game = game(),
                    coverBitmap = null,
                    onPlay = { played = true },
                    onRemove = {},
                )
            }
        }
        // The title itself, not the merged cell: performClick
        // taps the node's center, and the merged cell node's
        // center falls on the button strip in the narrow test
        // window (the Cover button widened it past center) —
        // the tap hit Saves instead of the cell. The unmerged
        // title's center is on the tile/title area, inside
        // the cell's clickable, as a real tap on the title is.
        composeRule.onNodeWithText("TETRIS", useUnmergedTree = true).performClick()
        assertTrue(played)
    }

    /**
     * Alpha.22 — the library row shows the game's achievement
     * progress ("Achievements 3/12") once its set has loaded,
     * and nothing when it has never loaded — never a
     * misleading 0/N.
     */
    private fun progress() = RaHubGame(
        id = "abc123",
        title = "TETRIS",
        total = 12,
        unlocked = 3,
        pointsEarned = 30,
        pointsTotal = 120,
        lastPlayed = 0L,
    )

    @Test
    fun rowShowsRaProgressWhenSetLoaded() {
        composeRule.setContent {
            PoingTheme {
                GameRow(
                    game = game(),
                    coverBitmap = null,
                    onPlay = {},
                    onRemove = {},
                    raProgress = progress(),
                )
            }
        }
        composeRule.onNodeWithText("Achievements 3/12").assertIsDisplayed()
    }

    @Test
    fun rowShowsNoRaProgressWhenNeverLoaded() {
        composeRule.setContent {
            PoingTheme {
                GameRow(
                    game = game(),
                    coverBitmap = null,
                    onPlay = {},
                    onRemove = {},
                )
            }
        }
        composeRule.onAllNodesWithText("Achievements", substring = true).assertCountEquals(0)
    }

    @Test
    fun gridCellShowsRaProgressWhenSetLoaded() {
        composeRule.setContent {
            PoingTheme {
                GameGridCell(
                    game = game(),
                    coverBitmap = null,
                    onPlay = {},
                    onRemove = {},
                    raProgress = progress(),
                )
            }
        }
        composeRule.onNodeWithText("Achievements 3/12").assertIsDisplayed()
    }

    @Test
    fun gridCellRemoveStaysOnOneLineAtNarrowestWidth() {
        // Alpha.30 (audit 2) — the three action links
        // wrapped in the narrow grid cell ("Remove" became
        // "Remo"/"ve" on device). The cell is an adaptive
        // 160dp column, so 160dp is the narrowest it can
        // ever be (its 8dp padding each side leaves 144dp
        // of content). At that width the links must fit on
        // one line: the "Remove" node is one text line high
        // (12sp, ~16dp, plus the link's 16dp of vertical
        // padding — two lines would be ~48dp), and it is
        // wider than the "Cover" link in the same font and
        // size — the full six-letter word, not a wrapped
        // "Remo" (four letters, narrower than five-letter
        // "Cover"). The width check is relative, not an
        // absolute dp number: the Robolectric font measures
        // "Remove" at 12sp under 36dp, so an absolute
        // threshold would fail on a one-line word. All three
        // links sit inside the cell bounds. Bounds are
        // pixels; the density converts them (Robolectric
        // density is 1, so dp == px).
        composeRule.setContent {
            PoingTheme {
                Box(modifier = Modifier.width(160.dp)) {
                    GameGridCell(
                        game = game(),
                        coverBitmap = null,
                        onPlay = {},
                        onRemove = {},
                    )
                }
            }
        }
        val density = composeRule.density
        val cell = composeRule.onNodeWithTag("game-grid-cell")
            .fetchSemanticsNode().boundsInRoot
        val remove = composeRule.onNodeWithText("Remove")
            .fetchSemanticsNode().boundsInRoot
        val cover = composeRule.onNodeWithText("Cover")
            .fetchSemanticsNode().boundsInRoot
        with(density) {
            assertTrue(remove.height < 40.dp.toPx())
            assertTrue(remove.width > cover.width)
            assertTrue(cover.left >= cell.left - 0.5.dp.toPx())
            assertTrue(remove.right <= cell.right + 0.5.dp.toPx())
        }
    }

    @Test
    fun gridCellShowsNoRaProgressWhenNeverLoaded() {
        composeRule.setContent {
            PoingTheme {
                GameGridCell(
                    game = game(),
                    coverBitmap = null,
                    onPlay = {},
                    onRemove = {},
                )
            }
        }
        composeRule.onAllNodesWithText("Achievements", substring = true).assertCountEquals(0)
    }

    // -- alpha.38: display names + hold menu ----------------------

    @Test
    fun rowShowsDisplayNameInsteadOfHeaderTitle() {
        composeRule.setContent {
            PoingTheme {
                GameRow(
                    game = game(),
                    coverBitmap = null,
                    onPlay = {},
                    onRemove = {},
                    displayName = "Tetris (World)",
                )
            }
        }
        composeRule.onNodeWithText("Tetris (World)").assertIsDisplayed()
        composeRule.onNodeWithText("TETRIS").assertDoesNotExist()
    }

    @Test
    fun gridCellShowsDisplayNameInsteadOfHeaderTitle() {
        composeRule.setContent {
            PoingTheme {
                GameGridCell(
                    game = game(),
                    coverBitmap = null,
                    onPlay = {},
                    onRemove = {},
                    displayName = "Tetris (World)",
                )
            }
        }
        composeRule.onNodeWithText("Tetris (World)").assertIsDisplayed()
        composeRule.onNodeWithText("TETRIS").assertDoesNotExist()
    }

    @Test
    fun longPressOpensHoldMenuAndRenameCallsBack() {
        var renamed = false
        composeRule.setContent {
            PoingTheme {
                GameRow(
                    game = game(),
                    coverBitmap = null,
                    onPlay = {},
                    onRemove = {},
                    onRename = { renamed = true },
                )
            }
        }
        composeRule.onNodeWithText("Rename").assertDoesNotExist()
        composeRule.onNodeWithTag("game-row")
            .performSemanticsAction(SemanticsActions.OnLongClick)
        composeRule.onNodeWithText("Rename").assertIsDisplayed()
        composeRule.onNodeWithText("Rename").performClick()
        assertTrue(renamed)
    }

    @Test
    fun longPressOnGridCellOpensHoldMenu() {
        var renamed = false
        composeRule.setContent {
            PoingTheme {
                GameGridCell(
                    game = game(),
                    coverBitmap = null,
                    onPlay = {},
                    onRemove = {},
                    onRename = { renamed = true },
                )
            }
        }
        composeRule.onNodeWithTag("game-grid-cell")
            .performSemanticsAction(SemanticsActions.OnLongClick)
        composeRule.onNodeWithText("Rename").assertIsDisplayed()
        composeRule.onNodeWithText("Rename").performClick()
        assertTrue(renamed)
    }

    // -- alpha.42: blurred wash -----------------------------------

    @Test
    fun rowShowsWashZoneWhenCoverPresent() {
        val bitmap = whiteCover()
        val coverFile = temp.newFile("cover.png").also { writePng(bitmap, it) }
        val washFile = coverWashFile(temp.root, "abc123")
        // The wash file is pre-generated here: the row loads it
        // from disk on its own (the generation runs on
        // Dispatchers.IO, which the Compose test rule's runTest
        // scheduler never advances — the generation path itself
        // is proven in CoverWashTest, under runBlocking). The
        // file is newer than the cover, so the row reads it
        // instead of regenerating it.
        assertTrue(generateCoverWash(bitmap, washFile))
        composeRule.setContent {
            PoingTheme {
                GameRow(
                    game = game(),
                    coverBitmap = bitmap,
                    onPlay = {},
                    onRemove = {},
                    coverFile = coverFile,
                    washFile = washFile,
                )
            }
        }
        // The wash loads from disk in a LaunchedEffect — wait
        // for the zone tag to appear. The tag is queried in the
        // UNMERGED tree: the zone is a plain layout inside the
        // row's clickable, so semantics merging folds it into
        // the row node and the merged tree never shows it (the
        // first version of this test timed out on exactly that).
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("game-row-wash", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("game-row-wash", useUnmergedTree = true).assertIsDisplayed()
        // The title still reads on the wash, and the buttons
        // are still there — the wash is behind the title, not
        // over it.
        composeRule.onNodeWithText("TETRIS").assertIsDisplayed()
        composeRule.onNodeWithText("Remove").assertIsDisplayed()
    }

    @Test
    fun rowShowsNoWashZoneWithoutCover() {
        composeRule.setContent {
            PoingTheme {
                GameRow(
                    game = game(),
                    coverBitmap = null,
                    onPlay = {},
                    onRemove = {},
                )
            }
        }
        composeRule.onNodeWithTag("game-row-wash", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun gridCellShowsWashZoneWhenCoverPresent() {
        val bitmap = whiteCover()
        val coverFile = temp.newFile("cover.png").also { writePng(bitmap, it) }
        val washFile = coverWashFile(temp.root, "abc123")
        // Pre-generated, as in the row test above: the
        // generation's IO switch never advances under the
        // Compose rule's runTest scheduler.
        assertTrue(generateCoverWash(bitmap, washFile))
        composeRule.setContent {
            PoingTheme {
                GameGridCell(
                    game = game(),
                    coverBitmap = bitmap,
                    onPlay = {},
                    onRemove = {},
                    coverFile = coverFile,
                    washFile = washFile,
                )
            }
        }
        // Unmerged tree, as in the row test: the zone is a plain
        // layout inside the cell's clickable, so merging hides it.
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("game-grid-wash", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("game-grid-wash", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun gridCellShowsNoWashZoneWithoutCover() {
        composeRule.setContent {
            PoingTheme {
                GameGridCell(
                    game = game(),
                    coverBitmap = null,
                    onPlay = {},
                    onRemove = {},
                )
            }
        }
        composeRule.onNodeWithTag("game-grid-wash", useUnmergedTree = true).assertDoesNotExist()
    }
}
