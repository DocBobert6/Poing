package app.poing

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import java.io.File
import kotlinx.coroutines.runBlocking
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
 * Phase 6 (item 1) — the player settings screen: the
 * fast-forward control toggle (off by default) and the speed
 * choice (shown only while the control is on). The store is a
 * real one on a temp dir, so the test pins that a toggle
 * actually persists.
 *
 * No single-node assertDoesNotExist on this classpath (see
 * LibraryScreenTest) — absence is asserted with
 * onAllNodesWithText(...).assertCountEquals(0).
 *
 * Pinned to emulated SDK 35, same as the startup gate.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AppSettingsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @get:Rule
    val temp = TemporaryFolder()

    private fun store() = AppSettingsStore(temp.root)

    /** Alpha.8 — open one handheld's page from the main list: scroll the list to the row, tap it. */
    private fun openHandheldPage(system: GameSystem) {
        val tag = "handheld-${system.name.lowercase()}-row"
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(hasTestTag(tag))
        composeRule.onNodeWithTag(tag).performClick()
        composeRule.onNodeWithTag("handheld-settings-page").assertIsDisplayed()
        // The page's chain switch tag exists only on that
        // system's page, so it proves the right page
        // opened. (Alpha.9: the main list is no longer
        // composed behind the page, so a title-text check
        // would work now too — the tag stays as the
        // precise proof.)
        composeRule.onNodeWithTag("handheld-${system.name.lowercase()}-chain-switch")
            .assertExists()
    }

    /** Alpha.8 — scroll the open handheld page to one of its rows. */
    private fun scrollHandheldPageTo(testTag: String) {
        composeRule.onNodeWithTag("handheld-settings-page")
            .performScrollToNode(hasTestTag(testTag))
    }

    private fun layoutStore() = ControlLayoutStore(File(temp.root, "control-layouts"))

    @Test
    fun ffControlOffByDefaultAndSpeedHidden() {
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = store(), onCoreOptions = {}, onBack = {})
            }
        }
        composeRule.onNodeWithText("Fast-forward control").assertIsDisplayed()
        assertFalse(AppSettingsStore(temp.root).ffControlVisible())
        composeRule.onAllNodesWithText("Fast-forward speed").assertCountEquals(0)
    }

    @Test
    fun togglingFfControlOnShowsSpeedAndPersists() {
        val s = store()
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = s, onCoreOptions = {}, onBack = {})
            }
        }
        composeRule.onNodeWithTag("ff-control-switch").performClick()
        composeRule.onNodeWithText("Fast-forward speed").assertIsDisplayed()
        assertTrue(AppSettingsStore(temp.root).ffControlVisible())
    }

    @Test
    fun choosingSpeedPersistsIt() {
        val s = store()
        s.setFfControlVisible(true)
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = s, onCoreOptions = {}, onBack = {})
            }
        }
        composeRule.onNodeWithText("4x").performClick()
        assertEquals(4, AppSettingsStore(temp.root).ffSpeed())
    }

    @Test
    fun coreOptionsButtonIsOffered() {
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = store(), onCoreOptions = {}, onBack = {})
            }
        }
        composeRule.onNodeWithText("Core options").assertIsDisplayed()
    }

    @Test
    fun inputDisplayOffByDefault() {
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = store(), onCoreOptions = {}, onBack = {})
            }
        }
        composeRule.onNodeWithText("Input display").assertIsDisplayed()
        assertFalse(AppSettingsStore(temp.root).inputDisplayVisible())
    }

    @Test
    fun togglingInputDisplayPersists() {
        val s = store()
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = s, onCoreOptions = {}, onBack = {})
            }
        }
        // The Input display row sits below the fold in the
        // test window once the Rewind row is above it
        // (alpha.30): scroll it into view first, or the
        // click lands outside the window and misses.
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(hasTestTag("input-display-switch"))
        composeRule.onNodeWithTag("input-display-switch").performClick()
        assertTrue(AppSettingsStore(temp.root).inputDisplayVisible())
    }

    @Test
    fun displayTraceSwitchIsOffByDefaultAndTogglingPersists() {
        val s = store()
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = s, onCoreOptions = {}, onBack = {})
            }
        }
        // The trace row sits in Display, below the Worm Light
        // rows: scroll the list to it (the worm-light coverage
        // pattern), or the switch sits below the fold. The
        // title text is not asserted: scrolling the switch
        // into view can leave the row's title clipped above
        // the viewport while the switch shows, and the switch
        // being off pins the default in the UI anyway.
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(hasTestTag("display-trace-switch"))
        composeRule.onNodeWithTag("display-trace-switch").assertIsOff()
        assertFalse(AppSettingsStore(temp.root).displayTraceEnabled())
        composeRule.onNodeWithTag("display-trace-switch").performClick()
        assertTrue(AppSettingsStore(temp.root).displayTraceEnabled())
    }

    @Test
    fun hapticsOnByDefaultAndTogglingPersists() {
        val s = store()
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = s, onCoreOptions = {}, onBack = { })
            }
        }
        // The haptics row sits below the fold in the test
        // window once the Rewind and Dev stats rows are
        // above it (alpha.30): scroll it into view before
        // asserting it is displayed and before clicking, or
        // both miss a row that is only just outside the
        // viewport.
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(hasTestTag("haptics-switch"))
        composeRule.onNodeWithText("Haptics").assertIsDisplayed()
        assertTrue(AppSettingsStore(temp.root).hapticsEnabled())
        composeRule.onNodeWithTag("haptics-switch").performScrollTo().performClick()
        assertFalse(AppSettingsStore(temp.root).hapticsEnabled())
    }

    @Test
    fun hapticsStrengthSliderShownWhileHapticsOn() {
        // Alpha.8 — the strength slider lives under the
        // Haptics row while haptics is on, 100 by default.
        // The list is a LazyColumn: scroll it to the slider
        // first, or the row is not composed in the small
        // test window (the item 5b lesson).
        val s = store()
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = s, onCoreOptions = {}, onBack = { })
            }
        }
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(hasTestTag("haptics-strength-slider"))
        composeRule.onNodeWithText("Haptic strength").assertIsDisplayed()
        composeRule.onNodeWithText("100%").assertIsDisplayed()
        assertEquals(100, AppSettingsStore(temp.root).hapticsStrength())
    }

    // Alpha.10 — the Worm Light coverage slider, in Display
    // beside the colour row: 75–175% in steps of 5, 100 by
    // default. Always shown (no toggle gates it — the lamp
    // itself is toggled per handheld, the coverage is one
    // global lamp setting like the colour).
    @Test
    fun wormLightCoverageSliderShowsTheDefault() {
        val s = store()
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = s, onCoreOptions = {}, onBack = { })
            }
        }
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(hasTestTag("worm-light-coverage-slider"))
        composeRule.onNodeWithText("Worm Light coverage").assertIsDisplayed()
        composeRule.onNodeWithText("100%").assertIsDisplayed()
        assertEquals(100, AppSettingsStore(temp.root).wormLightCoveragePct())
    }

    @Test
    fun movingWormLightCoverageSliderPersists() {
        // Setting the slider to 150 writes 150 to the store
        // (steps of 5: 150 is a valid stop). SetProgress takes
        // the TARGET VALUE in the slider's range (75..175
        // here), not a fraction.
        val s = store()
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = s, onCoreOptions = {}, onBack = { })
            }
        }
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(hasTestTag("worm-light-coverage-slider"))
        composeRule.onNodeWithTag("worm-light-coverage-slider")
            .performSemanticsAction(SemanticsActions.SetProgress) { it(150f) }
        assertEquals(150, AppSettingsStore(temp.root).wormLightCoveragePct())
        composeRule.onNodeWithText("150%").assertIsDisplayed()
    }

    @Test
    fun hapticsStrengthSliderHiddenWhileHapticsOff() {
        // Same pattern as the fast-forward speed and the edge
        // grid rows: the slider only exists while its toggle
        // is on.
        val s = store()
        s.setHapticsEnabled(false)
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = s, onCoreOptions = {}, onBack = { })
            }
        }
        composeRule.onAllNodesWithText("Haptic strength").assertCountEquals(0)
    }

    @Test
    fun movingHapticsStrengthSliderPersists() {
        // Alpha.8 — setting the slider to 50 writes 50 to
        // the store (steps of 5: 50 is a valid stop).
        // SetProgress takes the TARGET VALUE in the slider's
        // range (0..100 here), not a fraction: 0.5f would
        // set the value to 0.5, which truncates to 0.
        val s = store()
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = s, onCoreOptions = {}, onBack = { })
            }
        }
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(hasTestTag("haptics-strength-slider"))
        composeRule.onNodeWithTag("haptics-strength-slider")
            .performSemanticsAction(SemanticsActions.SetProgress) { it(50f) }
        assertEquals(50, AppSettingsStore(temp.root).hapticsStrength())
        composeRule.onNodeWithText("50%").assertIsDisplayed()
    }

    @Test
    fun stickDeadZoneSliderShownWithTheDefault() {
        // Alpha.14 — the joystick dead-zone slider lives
        // under the Left control row, 22 by default. The
        // list is a LazyColumn: scroll it to the slider
        // first, or the row is not composed in the small
        // test window (the item 5b lesson).
        val s = store()
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = s, onCoreOptions = {}, onBack = { })
            }
        }
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(hasTestTag("stick-dead-zone-slider"))
        composeRule.onNodeWithText("Joystick dead zone").assertIsDisplayed()
        composeRule.onNodeWithText("22%").assertIsDisplayed()
        assertEquals(22, AppSettingsStore(temp.root).stickDeadZonePct())
    }

    @Test
    fun movingStickDeadZoneSliderPersists() {
        // Alpha.14 — setting the slider to 30 writes 30 to
        // the store (steps of 5: 30 is a valid stop).
        // SetProgress takes the TARGET VALUE in the slider's
        // range (0..50 here), not a fraction.
        val s = store()
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = s, onCoreOptions = {}, onBack = { })
            }
        }
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(hasTestTag("stick-dead-zone-slider"))
        composeRule.onNodeWithTag("stick-dead-zone-slider")
            .performSemanticsAction(SemanticsActions.SetProgress) { it(30f) }
        assertEquals(30, AppSettingsStore(temp.root).stickDeadZonePct())
        composeRule.onNodeWithText("30%").assertIsDisplayed()
    }

    @Test
    fun proportionalSteeringSwitchIsOffByDefaultAndTogglingPersists() {
        // Alpha.16 — the switch lives under the dead-zone
        // slider, off by default; flipping it writes to the
        // store. The list is a LazyColumn: scroll it to the
        // switch first, or the row is not composed in the
        // small test window.
        val s = store()
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = s, onCoreOptions = {}, onBack = { })
            }
        }
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(hasTestTag("proportional-steering-switch"))
        composeRule.onNodeWithText("Proportional steering").assertIsDisplayed()
        assertFalse(AppSettingsStore(temp.root).proportionalSteering())
        composeRule.onNodeWithTag("proportional-steering-switch").performClick()
        assertTrue(AppSettingsStore(temp.root).proportionalSteering())
        composeRule.onNodeWithTag("proportional-steering-switch").performClick()
        assertFalse(AppSettingsStore(temp.root).proportionalSteering())
    }

    @Test
    fun devStatsOffByDefaultAndTogglingPersists() {
        val s = store()
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = s, onCoreOptions = {}, onBack = { })
            }
        }
        // The Dev stats row is index 5 now (header, Player,
        // fast-forward, Rewind, input display, Dev stats) —
        // alpha.30 moved it out of RetroAchievements into
        // Player, beside Input display.
        composeRule.onNodeWithTag("settings-list").performScrollToIndex(5)
        composeRule.onNodeWithText("Dev stats").assertIsDisplayed()
        assertFalse(AppSettingsStore(temp.root).devStatsEnabled())
        composeRule.onNodeWithTag("dev-stats-switch").performClick()
        assertTrue(AppSettingsStore(temp.root).devStatsEnabled())
    }

    @Test
    fun rewindAndDevStatsLiveUnderPlayerNotRetroAchievements() {
        // Alpha.30 (audit 6) — the Rewind control and Dev
        // stats rows moved out of the RetroAchievements
        // section into Player: Rewind beside the
        // fast-forward rows, Dev stats beside Input display.
        // The RA section keeps only login/Account (+ the web
        // API key). Proved by the switch tags' positions in
        // the list: with defaults (fast-forward off, so no
        // speed row), Rewind is item 3 and Dev stats item 5
        // (header, Player, fast-forward, Rewind, input
        // display, Dev stats, ...), and the RA title is item
        // 11 — after both. The headings carry tags, so the
        // section boundaries are tags, not title text.
        // Scrolled to the Display title (item 17), the
        // Player rows are disposed — the switches are gone
        // from the tree, so they sit above the RA section,
        // not inside it.
        val s = store()
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = s, onCoreOptions = {}, onBack = {})
            }
        }
        composeRule.onNodeWithTag("settings-list").performScrollToIndex(1)
        composeRule.onNodeWithTag("section-player").assertIsDisplayed()
        composeRule.onNodeWithTag("settings-list").performScrollToIndex(3)
        composeRule.onNodeWithTag("rewind-control-switch").assertIsDisplayed()
        composeRule.onNodeWithTag("settings-list").performScrollToIndex(5)
        composeRule.onNodeWithTag("dev-stats-switch").assertIsDisplayed()
        composeRule.onNodeWithTag("settings-list").performScrollToIndex(11)
        composeRule.onNodeWithTag("section-retroachievements").assertIsDisplayed()
        composeRule.onNodeWithTag("settings-list").performScrollToIndex(17)
        composeRule.onAllNodesWithTag("rewind-control-switch").assertCountEquals(0)
        composeRule.onAllNodesWithTag("dev-stats-switch").assertCountEquals(0)
    }

    @Test
    fun jadeOnByDefaultAndTogglingPersists() {
        // Alpha.8 — Jade lives on the Game Boy page now:
        // open it from the Handheld section.
        val s = store()
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = s, onCoreOptions = {}, onBack = { })
            }
        }
        openHandheldPage(GameSystem.GB)
        composeRule.onNodeWithText("Jade").assertIsDisplayed()
        assertTrue(AppSettingsStore(temp.root).jadeEnabled())
        composeRule.onNodeWithTag("handheld-gb-chain-switch").performClick()
        assertFalse(AppSettingsStore(temp.root).jadeEnabled())
    }

    @Test
    fun pickingAPalettePersistsItInCoreOptions() {
        val s = store()
        val options = CoreOptionsStore(temp.root)
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = s, optionsStore = options, onCoreOptions = {}, onBack = { })
            }
        }
        openHandheldPage(GameSystem.GB)
        scrollHandheldPageTo("jade-palette-row")
        composeRule.onNodeWithTag("jade-palette-row").performClick()
        composeRule.onNodeWithText("DMG Green").performScrollTo().performClick()
        assertEquals("DMG Green", options.get("mgba_gb_colors"))
        // Off hides the palette picker (it lives inside Jade).
        scrollHandheldPageTo("handheld-gb-chain-switch")
        composeRule.onNodeWithTag("handheld-gb-chain-switch").performClick()
        composeRule.onAllNodesWithText("Game Boy palette").assertCountEquals(0)
    }

    @Test
    fun prismOnByDefaultAndTogglingPersists() {
        // Alpha.8 — Prism lives on the Game Boy Color page.
        val s = store()
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = s, onCoreOptions = {}, onBack = { })
            }
        }
        openHandheldPage(GameSystem.GBC)
        composeRule.onNodeWithText("Prism").assertIsDisplayed()
        assertTrue(AppSettingsStore(temp.root).prismEnabled())
        composeRule.onNodeWithTag("handheld-gbc-chain-switch").performClick()
        assertFalse(AppSettingsStore(temp.root).prismEnabled())
    }

    @Test
    fun duskOnByDefaultAndTogglingPersists() {
        // Alpha.8 — Dusk lives on the Game Boy Advance page.
        val s = store()
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = s, onCoreOptions = {}, onBack = { })
            }
        }
        openHandheldPage(GameSystem.GBA)
        composeRule.onNodeWithText("Dusk").assertIsDisplayed()
        assertTrue(AppSettingsStore(temp.root).duskEnabled())
        composeRule.onNodeWithTag("handheld-gba-chain-switch").performClick()
        assertFalse(AppSettingsStore(temp.root).duskEnabled())
    }

    @Test
    fun wormLightOffByDefaultAndTogglingPersists() {
        // Alpha.8 — the Worm Light on/off is per-system now,
        // on the Game Boy page here.
        val s = store()
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = s, onCoreOptions = {}, onBack = { })
            }
        }
        openHandheldPage(GameSystem.GB)
        scrollHandheldPageTo("handheld-gb-worm-light-switch")
        composeRule.onNodeWithText("Worm Light").assertIsDisplayed()
        assertFalse(AppSettingsStore(temp.root).wormLightEnabled(GameSystem.GB))
        composeRule.onNodeWithTag("handheld-gb-worm-light-switch").performClick()
        assertTrue(AppSettingsStore(temp.root).wormLightEnabled(GameSystem.GB))
        // Per-system: the other handhelds stay off.
        assertFalse(AppSettingsStore(temp.root).wormLightEnabled(GameSystem.GBC))
        assertFalse(AppSettingsStore(temp.root).wormLightEnabled(GameSystem.GBA))
    }

    @Test
    fun wormLightColorSwatchesPickAndPersist() {
        // The hardware colour is a row of swatches in the
        // Display section (Robert, 2026-11-12): dark medium
        // gray by default, Atomic Purple / Clear / Green /
        // Black to pick from. The light itself is never a
        // choice — it stays warm white. Alpha.8 — the only
        // row left in Display: the colour is global, while
        // the Worm Light on/off lives on each handheld's
        // page.
        val s = store()
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = s, onCoreOptions = {}, onBack = { })
            }
        }
        // The colour row is index 18 here (header, Player,
        // fast-forward, Rewind, input display, Dev stats,
        // haptics, haptics strength, left control, dead
        // zone, proportional steering, RA title, RA login,
        // Handheld title, handheld rows, Display title,
        // colour row) — scrolling to 15 brings it into view.
        composeRule.onNodeWithTag("settings-list").performScrollToIndex(15)
        composeRule.onNodeWithText("Worm Light colour").assertIsDisplayed()
        assertEquals(WormLightColor.DEFAULT, AppSettingsStore(temp.root).wormLightColor())
        composeRule.onNodeWithTag("worm-light-color-ATOMIC_PURPLE").performClick()
        assertEquals(
            WormLightColor.ATOMIC_PURPLE,
            AppSettingsStore(temp.root).wormLightColor(),
        )
        composeRule.onNodeWithTag("worm-light-color-GREEN").performClick()
        assertEquals(WormLightColor.GREEN, AppSettingsStore(temp.root).wormLightColor())
    }

    @Test
    fun opticsDimmingOffByDefaultAndTogglingPersists() {
        // Alpha.8 — dimming is per-system now, on the Game
        // Boy Advance page here.
        val s = store()
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = s, onCoreOptions = {}, onBack = { })
            }
        }
        openHandheldPage(GameSystem.GBA)
        scrollHandheldPageTo("handheld-gba-optics-dimming-switch")
        composeRule.onNodeWithText("Dim in dark rooms").assertIsDisplayed()
        assertFalse(AppSettingsStore(temp.root).opticsDimmingEnabled(GameSystem.GBA))
        composeRule.onNodeWithTag("handheld-gba-optics-dimming-switch").performClick()
        assertTrue(AppSettingsStore(temp.root).opticsDimmingEnabled(GameSystem.GBA))
        // Per-system: GB stays off.
        assertFalse(AppSettingsStore(temp.root).opticsDimmingEnabled(GameSystem.GB))
    }

    @Test
    fun coverArtMobileDataOffByDefaultAndTogglingPersists() {
        // Cover-art fix, commit B (2026-11-14): the mobile
        // data opt-in — off by default, and the switch writes
        // it to the store.
        val s = store()
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = s, onCoreOptions = {}, onBack = { })
            }
        }
        // The row is index 20 here (header, Player,
        // fast-forward, Rewind, input display, Dev stats,
        // haptics, haptics strength, left control, dead
        // zone, proportional steering, RA title, RA login,
        // Handheld title, handheld rows, Display title,
        // colour row, Library title, cover-art row) —
        // scrolling to 17 brings it into view.
        composeRule.onNodeWithTag("settings-list").performScrollToIndex(17)
        composeRule.onNodeWithText("Download cover art over mobile data").assertIsDisplayed()
        assertFalse(AppSettingsStore(temp.root).coverArtMobileDataAllowed())
        composeRule.onNodeWithTag("cover-art-mobile-data-switch").performClick()
        assertTrue(AppSettingsStore(temp.root).coverArtMobileDataAllowed())
    }

    @Test
    fun edgeSmoothingOffByDefaultAndGridRowHidden() {
        // Phase 9 — off by default, and the combined-mode
        // row only exists while edge smoothing is on.
        // Alpha.8 — on the Game Boy page now.
        val s = store()
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = s, onCoreOptions = {}, onBack = { })
            }
        }
        openHandheldPage(GameSystem.GB)
        scrollHandheldPageTo("handheld-gb-edge-smoothing-switch")
        composeRule.onNodeWithText("Edge smoothing").assertIsDisplayed()
        assertFalse(AppSettingsStore(temp.root).edgeSmoothingEnabled(GameSystem.GB))
        composeRule.onAllNodesWithText("Edge smoothing + grid").assertCountEquals(0)
    }

    @Test
    fun togglingEdgeSmoothingOnShowsGridRowAndPersists() {
        // Alpha.8 — on the Game Boy page now, per-system.
        val s = store()
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = s, onCoreOptions = {}, onBack = { })
            }
        }
        openHandheldPage(GameSystem.GB)
        scrollHandheldPageTo("handheld-gb-edge-smoothing-switch")
        composeRule.onNodeWithTag("handheld-gb-edge-smoothing-switch").performClick()
        assertTrue(AppSettingsStore(temp.root).edgeSmoothingEnabled(GameSystem.GB))
        // The other handhelds stay off: edge is per-system.
        assertFalse(AppSettingsStore(temp.root).edgeSmoothingEnabled(GameSystem.GBC))
        scrollHandheldPageTo("handheld-gb-edge-grid-switch")
        composeRule.onNodeWithText("Edge smoothing + grid").assertIsDisplayed()
        assertFalse(AppSettingsStore(temp.root).edgeGridEnabled(GameSystem.GB))
        composeRule.onNodeWithTag("handheld-gb-edge-grid-switch").performClick()
        assertTrue(AppSettingsStore(temp.root).edgeGridEnabled(GameSystem.GB))
        assertEquals(EdgeMode.EDGE_GRID, AppSettingsStore(temp.root).edgeMode(GameSystem.GB))
    }

    @Test
    fun developerSectionHiddenUntilSevenFooterTaps() {
        // Task 6 — the Developer section is not straight up
        // out in the open: it appears only after the version
        // footer has been tapped 7 times. Six taps are not
        // enough; the seventh unlocks it, and the unlock
        // persists in the store.
        val s = store()
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = s, onCoreOptions = {}, onBack = { })
            }
        }
        composeRule.onAllNodesWithText("Developer — experimental").assertCountEquals(0)
        composeRule.onAllNodesWithText("Reconstruction (GBC)").assertCountEquals(0)
        composeRule.onAllNodesWithText("LCD grid on reconstruction").assertCountEquals(0)
        assertFalse(AppSettingsStore(temp.root).developerUnlocked())
        // The footer is the last item of the LazyColumn, so it
        // is not composed until the list is scrolled to it —
        // scroll the list to the footer node before each tap.
        repeat(6) {
            composeRule.onNodeWithTag("settings-list")
                .performScrollToNode(hasTestTag("version-footer"))
            composeRule.onNodeWithTag("version-footer").performClick()
        }
        composeRule.onAllNodesWithText("Developer — experimental").assertCountEquals(0)
        assertFalse(AppSettingsStore(temp.root).developerUnlocked())
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(hasTestTag("version-footer"))
        composeRule.onNodeWithTag("version-footer").performClick()
        assertTrue(AppSettingsStore(temp.root).developerUnlocked())
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(hasText("Developer — experimental"))
        composeRule.onNodeWithText("Developer — experimental").assertIsDisplayed()
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(hasText("Reconstruction (GBC)"))
        composeRule.onNodeWithText("Reconstruction (GBC)").assertIsDisplayed()
        // The warning line, verbatim.
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(
                hasText(
                    "Experimental. May look wrong and may use more battery. Replaces edge smoothing while on.",
                ),
            )
        composeRule.onNodeWithText(
            "Experimental. May look wrong and may use more battery. Replaces edge smoothing while on.",
        ).assertIsDisplayed()
    }

    @Test
    fun togglingReconGbcPersists() {
        // Task 6 — the GBC reconstruction toggle: off by
        // default, and the switch writes it to the store.
        // The section is already unlocked here (the store
        // is pre-seeded), so the toggle is visible at once.
        val s = store()
        s.setDeveloperUnlocked(true)
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = s, onCoreOptions = {}, onBack = { })
            }
        }
        assertFalse(AppSettingsStore(temp.root).reconGbcEnabled())
        // The toggle row sits below the fold in the
        // LazyColumn — scroll the list to it first.
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(hasTestTag("recon-gbc-switch"))
        composeRule.onNodeWithTag("recon-gbc-switch").performClick()
        assertTrue(AppSettingsStore(temp.root).reconGbcEnabled())
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(hasTestTag("recon-gbc-switch"))
        composeRule.onNodeWithTag("recon-gbc-switch").performClick()
        assertFalse(AppSettingsStore(temp.root).reconGbcEnabled())
    }

    @Test
    fun togglingReconGbaPersists() {
        // Task 7 — the GBA reconstruction toggle, same as
        // the GBC one: off by default, and the switch
        // writes it to the store. The section is already
        // unlocked here (the store is pre-seeded).
        val s = store()
        s.setDeveloperUnlocked(true)
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = s, onCoreOptions = {}, onBack = { })
            }
        }
        assertFalse(AppSettingsStore(temp.root).reconGbaEnabled())
        // The toggle row sits below the fold in the
        // LazyColumn — scroll the list to it first.
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(hasTestTag("recon-gba-switch"))
        composeRule.onNodeWithTag("recon-gba-switch").performClick()
        assertTrue(AppSettingsStore(temp.root).reconGbaEnabled())
        // The GBC toggle is independent: it stays off.
        assertFalse(AppSettingsStore(temp.root).reconGbcEnabled())
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(hasTestTag("recon-gba-switch"))
        composeRule.onNodeWithTag("recon-gba-switch").performClick()
        assertFalse(AppSettingsStore(temp.root).reconGbaEnabled())
    }

    @Test
    fun togglingReconGbPersists() {
        // Task 5 — the GB reconstruction toggle, same as
        // the GBC/GBA ones: off by default, and the switch
        // writes it to the store. The section is already
        // unlocked here (the store is pre-seeded).
        val s = store()
        s.setDeveloperUnlocked(true)
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = s, onCoreOptions = {}, onBack = { })
            }
        }
        assertFalse(AppSettingsStore(temp.root).reconGbEnabled())
        // The toggle row sits below the fold in the
        // LazyColumn — scroll the list to it first.
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(hasTestTag("recon-gb-switch"))
        composeRule.onNodeWithTag("recon-gb-switch").performClick()
        assertTrue(AppSettingsStore(temp.root).reconGbEnabled())
        // The GBC toggle is independent: it stays off.
        assertFalse(AppSettingsStore(temp.root).reconGbcEnabled())
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(hasTestTag("recon-gb-switch"))
        composeRule.onNodeWithTag("recon-gb-switch").performClick()
        assertFalse(AppSettingsStore(temp.root).reconGbEnabled())
    }

    @Test
    fun togglingReconGridPersists() {
        // The LCD grid over the reconstruction (Robert,
        // 2026-11-14): one toggle for all systems, off by
        // default, and the switch writes it to the store.
        // The section is already unlocked here (the store
        // is pre-seeded), so the toggle is visible at once.
        val s = store()
        s.setDeveloperUnlocked(true)
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = s, onCoreOptions = {}, onBack = { })
            }
        }
        assertFalse(AppSettingsStore(temp.root).reconGridEnabled())
        // The toggle row sits below the fold in the
        // LazyColumn — scroll the list to it first.
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(hasTestTag("recon-grid-switch"))
        composeRule.onNodeWithTag("recon-grid-switch").performClick()
        assertTrue(AppSettingsStore(temp.root).reconGridEnabled())
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(hasTestTag("recon-grid-switch"))
        composeRule.onNodeWithTag("recon-grid-switch").performClick()
        assertFalse(AppSettingsStore(temp.root).reconGridEnabled())
    }

    @Test
    fun handheldLayoutRowHiddenWithoutALayoutStore() {
        // Alpha.8 — the Handheld section itself needs no
        // layout store (its display rows are always there),
        // but the default-layout row on each page does:
        // without it the row is hidden, same pattern as
        // the Jade palette picker.
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = store(), onCoreOptions = {}, onBack = {})
            }
        }
        openHandheldPage(GameSystem.GB)
        composeRule.onAllNodesWithText("Default layout").assertCountEquals(0)
    }

    @Test
    fun handheldPageReplacesTheMainListInsteadOfStackingOverIt() {
        // Alpha.9 — Robert's alpha.8 report (screenshots):
        // the page drew OVER the list with both layers at
        // 0.45 alpha, so every page row overlapped a
        // main-list row and the screen was unreadable. The
        // list is not composed at all while a page is open
        // now — this test would have caught it: it asserts
        // the list (tag + rows) is absent from the tree on
        // each of the three pages, and that Back returns to
        // the main list.
        val s = store()
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = s, onCoreOptions = {}, onBack = { })
            }
        }
        for (system in GameSystem.entries) {
            openHandheldPage(system)
            composeRule.onNodeWithTag("handheld-settings-page").assertIsDisplayed()
            // The main list is gone, not hidden: no list
            // node, and none of its rows either — "Fast-
            // forward control" is list-only, and "Worm
            // Light colour" is the list's Display row (the
            // page's toggle is just "Worm Light").
            composeRule.onAllNodesWithTag("settings-list").assertCountEquals(0)
            composeRule.onAllNodesWithText("Fast-forward control").assertCountEquals(0)
            composeRule.onAllNodesWithText("Worm Light colour").assertCountEquals(0)
            // Back returns to the main list, whole — at
            // the same scroll position (the state is
            // hoisted above the list/page branch), so
            // scroll to the top to prove the top rows are
            // back too.
            composeRule.onNodeWithText("Back to Settings").performClick()
            composeRule.onNodeWithTag("settings-list").assertIsDisplayed()
            composeRule.onNodeWithTag("settings-list").performScrollToIndex(0)
            composeRule.onNodeWithText("Fast-forward control").assertExists()
        }
    }

    @Test
    fun defaultLayoutRowOpensTheEditorAndDoneSavesTheHandheldDefault() {
        // Overlay defaults (Robert, 2026-11-14): the GB
        // page's layout row opens the same full-screen
        // editor the player uses, and Done saves the draft
        // as the GB default — the other systems stay on the
        // factory default, and a fresh store instance (the
        // restart round-trip) reads it back.
        val layouts = layoutStore()
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = store(), layoutStore = layouts, onCoreOptions = {}, onBack = {})
            }
        }
        openHandheldPage(GameSystem.GB)
        scrollHandheldPageTo("handheld-gb-default-layout")
        composeRule.onNodeWithTag("handheld-gb-default-layout").performClick()
        composeRule.onNodeWithTag("editor-dpad").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-dpad").performTouchInput {
            swipe(start = center, end = center + Offset(0f, -200f), durationMillis = 300)
        }
        composeRule.onNodeWithTag("editor-done").performClick()
        val reopened = ControlLayoutStore(File(temp.root, "control-layouts"))
        val gb = reopened.loadDefault(GameSystem.GB)
        assertTrue("dragging up should save a smaller cy than the 0.5 default", gb.control(ControlId.DPAD).cy < 0.5f)
        assertEquals(ControlLayout.DEFAULT, reopened.loadDefault(GameSystem.GBC))
        assertEquals(ControlLayout.DEFAULT, reopened.loadDefault(GameSystem.GBA))
        // Done returns to the GB page, whose layout row now
        // says it is customised: scroll the row back into
        // view first, so the label is asserted on a composed
        // row, not on an empty tree. Substring: the row is
        // clickable, so its texts merge into one node
        // ("Default layout … Customised"). The page holds
        // only this system's row, so no "Factory default"
        // remains anywhere on it.
        scrollHandheldPageTo("handheld-gb-default-layout")
        composeRule.onAllNodesWithText("Customised", substring = true).assertCountEquals(1)
        composeRule.onAllNodesWithText("Factory default", substring = true).assertCountEquals(0)
    }

    @Test
    fun handheldSectionShowsOneRowPerSystem() {
        // Alpha.8 — the Handheld section: one row per
        // system, each opening that handheld's page. The
        // rows are clickable, so their texts merge into
        // one node each — assert on the tags, not the
        // titles (the titles are pinned by the page-open
        // helper, which checks the page title).
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = store(), onCoreOptions = {}, onBack = {})
            }
        }
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(hasTestTag("handheld-gb-row"))
        composeRule.onNodeWithTag("handheld-gb-row").assertIsDisplayed()
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(hasTestTag("handheld-gbc-row"))
        composeRule.onNodeWithTag("handheld-gbc-row").assertIsDisplayed()
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(hasTestTag("handheld-gba-row"))
        composeRule.onNodeWithTag("handheld-gba-row").assertIsDisplayed()
    }

    @Test
    fun handheldPageBackReturnsToTheMainList() {
        // Alpha.8 — Back on a handheld page closes the
        // page and shows the main list again.
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = store(), onCoreOptions = {}, onBack = {})
            }
        }
        openHandheldPage(GameSystem.GBC)
        composeRule.onNodeWithText("Back to Settings").performClick()
        composeRule.onAllNodesWithTag("handheld-settings-page").assertCountEquals(0)
        composeRule.onNodeWithTag("settings-list").assertIsDisplayed()
    }

    @Test
    fun handheldPageShowsTheMigratedGlobalValue() {
        // Alpha.8 — migration by read: the global edge on
        // shows as on for a system never set on its own.
        val s = store()
        s.setEdgeSmoothingEnabled(true)
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = s, onCoreOptions = {}, onBack = { })
            }
        }
        openHandheldPage(GameSystem.GBA)
        scrollHandheldPageTo("handheld-gba-edge-smoothing-switch")
        composeRule.onNodeWithTag("handheld-gba-edge-smoothing-switch").assertIsOn()
        // And the worm light, never set anywhere, reads off.
        scrollHandheldPageTo("handheld-gba-worm-light-switch")
        composeRule.onNodeWithTag("handheld-gba-worm-light-switch").assertIsOff()
    }

    /**
     * In-app updater (Step 2 of the alpha, 2026-11-15): the
     * Updates section shows the current version and a manual
     * check; a fake checker answers so no network is needed.
     * The section sits above the Reset row, so the list is
     * scrolled to it first, like the footer and layout rows.
     */
    @Test
    fun updatesSectionShowsVersionAndCheckButton() {
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = store(), onCoreOptions = {}, onBack = {})
            }
        }
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(hasTestTag("check-updates-button"))
        // The version line carries its own tag: the footer
        // below it also reads "Poing! 0.1.0", so a text
        // match finds two nodes once both are composed.
        composeRule.onNodeWithTag("update-version").assertExists()
        composeRule.onNodeWithTag("check-updates-button").assertIsDisplayed()
    }

    @Test
    fun checkForUpdatesShowsAvailableAndDownload() {
        val available = UpdateCheckResult.Available(
            UpdateRelease(
                "v0.1.0-alpha.2",
                AppVersion(0, 1, 0, listOf("alpha", "2")),
                "https://example.com/a2.apk",
            ),
        )
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(
                    store = store(),
                    onCoreOptions = {},
                    onBack = {},
                    checkUpdates = { available },
                )
            }
        }
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(hasTestTag("check-updates-button"))
        composeRule.onNodeWithTag("check-updates-button").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            try {
                composeRule.onNodeWithText("Update available: v0.1.0-alpha.2", substring = true)
                    .assertExists()
                true
            } catch (_: AssertionError) {
                false
            }
        }
        composeRule.onNodeWithTag("download-update-button").assertExists()
    }

    @Test
    fun checkForUpdatesShowsUpToDate() {
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(
                    store = store(),
                    onCoreOptions = {},
                    onBack = {},
                    checkUpdates = {
                        UpdateCheckResult.UpToDate(
                            UpdateRelease(
                                "v0.1.0",
                                AppVersion(0, 1, 0),
                                "https://example.com/a.apk",
                            ),
                        )
                    },
                )
            }
        }
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(hasTestTag("check-updates-button"))
        composeRule.onNodeWithTag("check-updates-button").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            try {
                composeRule.onNodeWithText("You're up to date.", substring = true).assertExists()
                true
            } catch (_: AssertionError) {
                false
            }
        }
    }

    @Test
    fun downloadShowsInstallButtonAndWritesTheApk() {
        val available = UpdateCheckResult.Available(
            UpdateRelease(
                "v0.1.0-alpha.2",
                AppVersion(0, 1, 0, listOf("alpha", "2")),
                "https://example.com/a2.apk",
            ),
        )
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(
                    store = store(),
                    onCoreOptions = {},
                    onBack = {},
                    checkUpdates = { available },
                    downloadUpdate = { _, dir ->
                        dir.mkdirs()
                        File(dir, AppUpdate.APK_FILE_NAME).apply {
                            writeBytes("fake-apk".toByteArray())
                        }
                    },
                )
            }
        }
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(hasTestTag("check-updates-button"))
        composeRule.onNodeWithTag("check-updates-button").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            try {
                composeRule.onNodeWithTag("download-update-button").assertExists()
                true
            } catch (_: AssertionError) {
                false
            }
        }
        composeRule.onNodeWithTag("download-update-button").performClick()
        // The download runs on IO; the Install button appears
        // once the file lands, whichever install branch the
        // device takes (direct install, or the unknown-apps
        // grant first).
        composeRule.waitUntil(timeoutMillis = 10_000) {
            try {
                composeRule.onNodeWithTag("install-update-button").assertExists()
                true
            } catch (_: AssertionError) {
                false
            }
        }
        val context = androidx.test.core.app.ApplicationProvider
            .getApplicationContext<android.content.Context>()
        assertTrue(File(context.filesDir, "updates/${AppUpdate.APK_FILE_NAME}").isFile)
    }

    // Alpha.10 — the global left-control row: the D-pad is
    // selected by default, and choosing the joystick persists
    // it as the global default (a game can still override it
    // in its layout editor).
    @Test
    fun leftControlDefaultsToDpadOnTheSettingsRow() {
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = store(), onCoreOptions = {}, onBack = {})
            }
        }
        // The row sits below the first viewport: scroll the
        // list to it first (the openHandheldPage pattern) —
        // performScrollTo on the row itself fails because a
        // LazyColumn row outside the composed viewport does
        // not exist yet.
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(hasTestTag("left-control-dpad"))
        composeRule.onNodeWithTag("left-control-dpad").assertIsSelected()
        composeRule.onNodeWithTag("left-control-stick").assertIsNotSelected()
    }

    @Test
    fun choosingJoystickAsTheLeftControlPersistsIt() {
        val s = store()
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = s, onCoreOptions = {}, onBack = {})
            }
        }
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(hasTestTag("left-control-stick"))
        composeRule.onNodeWithTag("left-control-stick").performClick()
        assertEquals(LeftControl.STICK, AppSettingsStore(temp.root).leftControl())
    }

    // Alpha.23 — the optional web API key row: save stores the
    // key and shows only its masked form; Remove drops it.

    private fun settingsWithSessionStore(scrollToTag: String = "ra-api-key-field") {
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(
                    store = store(),
                    sessionStore = RaSessionStore(temp.root),
                    onCoreOptions = {},
                    onBack = {},
                )
            }
        }
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(hasTestTag(scrollToTag))
    }

    @Test
    fun apiKeyRowSavesAndShowsOnlyTheMaskedKey() {
        settingsWithSessionStore()
        composeRule.onNodeWithTag("ra-api-key-field").performTextInput("abcd1234wxyz5678")
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(hasTestTag("ra-api-key-save"))
        composeRule.onNodeWithTag("ra-api-key-save").performClick()
        assertEquals("abcd1234wxyz5678", RaSessionStore(temp.root).apiKey())
        composeRule.onNodeWithText("API key saved: abcd…5678").assertIsDisplayed()
        // The full key never appears on screen.
        composeRule.onAllNodesWithText("abcd1234wxyz5678").assertCountEquals(0)
        // The field is gone once the key is saved.
        composeRule.onAllNodesWithTag("ra-api-key-field").assertCountEquals(0)
    }

    @Test
    fun apiKeyRemoveDropsTheKey() {
        RaSessionStore(temp.root).setApiKey("abcd1234wxyz5678")
        settingsWithSessionStore(scrollToTag = "ra-api-key-remove")
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(hasTestTag("ra-api-key-remove"))
        composeRule.onNodeWithText("API key saved: abcd…5678").assertIsDisplayed()
        composeRule.onNodeWithTag("ra-api-key-remove").performClick()
        assertEquals("", RaSessionStore(temp.root).apiKey())
        composeRule.onNodeWithTag("ra-api-key-field").assertExists()
    }

    @Test
    fun apiKeyRowHiddenWithoutASessionStore() {
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = store(), onCoreOptions = {}, onBack = {})
            }
        }
        composeRule.onAllNodesWithTag("ra-api-key-field").assertCountEquals(0)
        composeRule.onAllNodesWithText("Web API key (optional)").assertCountEquals(0)
    }

    // Alpha.34 — screenshot-on-unlock: off by default, and
    // flipping it persists to the session store.

    @Test
    fun unlockScreenshotToggleDefaultsOffAndPersists() {
        settingsWithSessionStore(scrollToTag = "ra-unlock-screenshot")
        composeRule.onNodeWithTag("ra-unlock-screenshot").assertIsOff()
        assertFalse(RaSessionStore(temp.root).unlockScreenshot())
        composeRule.onNodeWithTag("ra-unlock-screenshot").performClick()
        composeRule.onNodeWithTag("ra-unlock-screenshot").assertIsOn()
        assertTrue(RaSessionStore(temp.root).unlockScreenshot())
        composeRule.onNodeWithTag("ra-unlock-screenshot").performClick()
        composeRule.onNodeWithTag("ra-unlock-screenshot").assertIsOff()
        assertFalse(RaSessionStore(temp.root).unlockScreenshot())
    }

    @Test
    fun unlockScreenshotToggleHiddenWithoutASessionStore() {
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = store(), onCoreOptions = {}, onBack = {})
            }
        }
        composeRule.onAllNodesWithTag("ra-unlock-screenshot").assertCountEquals(0)
        composeRule.onAllNodesWithText("Screenshot on unlock").assertCountEquals(0)
    }

    // Alpha.40 — the manual cover-index refresh row: hidden
    // without a repository, and with one it refreshes and
    // reports the plain result.

    @Test
    fun refreshCoverIndexRowHiddenWithoutARepository() {
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(store = store(), onCoreOptions = {}, onBack = {})
            }
        }
        composeRule.onAllNodesWithTag("refresh-cover-index-button").assertCountEquals(0)
        composeRule.onAllNodesWithText("Refresh cover art index").assertCountEquals(0)
    }

    @Test
    fun refreshCoverIndexRowRefreshesAndReports() {
        val repo = CoverRepository(temp.root)
        // The startup scan runs on an IO thread; join it here
        // so the tap's refresh has nothing to wait on.
        runBlocking { assertTrue(repo.awaitIdle()) }
        composeRule.setContent {
            PoingTheme {
                AppSettingsScreen(
                    store = store(),
                    coverRepository = repo,
                    onCoreOptions = {},
                    onBack = {},
                )
            }
        }
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(hasTestTag("refresh-cover-index-button"))
        composeRule.onNodeWithTag("refresh-cover-index-button").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            try {
                composeRule.onNodeWithText("Finished — nothing to re-check.")
                    .assertExists()
                true
            } catch (_: AssertionError) {
                false
            }
        }
        // The result line appears below the description, so the
        // row grows when it lands — scroll it into view before
        // asserting it is displayed.
        composeRule.onNodeWithTag("settings-list")
            .performScrollToNode(hasTestTag("refresh-cover-index-result"))
        composeRule.onNodeWithTag("refresh-cover-index-result").assertIsDisplayed()
        repo.close()
    }
}
