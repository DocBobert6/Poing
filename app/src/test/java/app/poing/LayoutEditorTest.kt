package app.poing

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Overlay rework (Robert, 2026-11-13) — the full-screen layout
 * editor, composed directly: every control renders, clusters
 * move together by default and separately with the Together
 * switch off, the size stepper changes the selected control
 * 1dp at a time, the opacity stepper steps by 5, Reset
 * restores the defaults, and Done commits the draft.
 *
 * Pinned to emulated SDK 35, same as the startup gate.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LayoutEditorTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var committed: ControlLayout? = null
    private var committedChoice: LeftControl? = null
    private var committedDeadZone: Int? = null
    private var committedSteering: Boolean? = null

    private fun setContent(
        isGba: Boolean = false,
        initial: ControlLayout = ControlLayout.DEFAULT,
        resetLayout: ControlLayout = ControlLayout.DEFAULT,
        // Alpha.10 — the per-game left-control choice: the
        // toggle row shows only when showLeftControlChoice is
        // true (the per-game editor); the Settings default
        // editor never passes it.
        showLeftControlChoice: Boolean = false,
        leftControlDefault: LeftControl = LeftControl.DPAD,
        leftControlOverride: LeftControl? = null,
        // Alpha.14 — the per-game joystick dead zone: the
        // stepper row shows only when showDeadZoneChoice is
        // true and the stick is the control in the slot.
        showDeadZoneChoice: Boolean = false,
        deadZoneDefaultPct: Int = StickInput.DEAD_ZONE_DEFAULT_PCT,
        deadZoneOverridePct: Int? = null,
        // Alpha.16 — proportional steering for this game: the
        // row shows only when showSteeringChoice is true and
        // the stick is the control in the slot.
        showSteeringChoice: Boolean = false,
        steeringDefault: Boolean = false,
        steeringOverride: Boolean? = null,
    ) {
        committed = null
        committedChoice = null
        committedDeadZone = null
        committedSteering = null
        composeRule.setContent {
            PoingTheme {
                LayoutEditor(
                    initial = initial,
                    isGba = isGba,
                    system = if (isGba) GameSystem.GBA else GameSystem.GB,
                    held = HeldInput(),
                    onInputChanged = {},
                    onControlDown = {},
                    leftControlDefault = leftControlDefault,
                    leftControlOverride = leftControlOverride,
                    showLeftControlChoice = showLeftControlChoice,
                    deadZoneDefaultPct = deadZoneDefaultPct,
                    deadZoneOverridePct = deadZoneOverridePct,
                    showDeadZoneChoice = showDeadZoneChoice,
                    steeringDefault = steeringDefault,
                    steeringOverride = steeringOverride,
                    showSteeringChoice = showSteeringChoice,
                    onDone = { layout, choice, deadZonePct, steering ->
                        committed = layout
                        committedChoice = choice
                        committedDeadZone = deadZonePct
                        committedSteering = steering
                    },
                    onBack = {},
                    resetLayout = resetLayout,
                )
            }
        }
    }

    private fun centreX(tag: String): Float =
        composeRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.center.x

    @Test
    fun editorRendersEveryControlAndPill() {
        setContent(isGba = true)
        composeRule.onNodeWithTag("editor-dpad").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-a").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-b").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-l").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-r").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-start").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-select").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-ff").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-slow").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-rw").assertIsDisplayed()
        // Alpha.25 — the unlock popup's editor handle, with
        // the sample popup inside it.
        composeRule.onNodeWithTag("editor-popup").assertIsDisplayed()
        composeRule.onNodeWithText("Achievement Unlocked: Sample Achievement (+5 pts)").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-done").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-back").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-reset").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-snap").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-together").assertIsDisplayed()
        composeRule.onNodeWithText("Opacity 100%").assertIsDisplayed()
    }

    @Test
    fun noLrControlsForGbGames() {
        setContent(isGba = false)
        composeRule.onNodeWithTag("editor-l").assertDoesNotExist()
        composeRule.onNodeWithTag("editor-r").assertDoesNotExist()
    }

    // A and B overlap in the narrow test window (their centres
    // sit 0.082 of the screen apart and both are 64dp wide), and
    // B is drawn on top of A, so a drag that starts on A's
    // centre grabs B. A-drags start on A's right strip instead:
    // inside A, clear of B in any window.
    private fun aDragStart(center: Offset, width: Int) =
        center + Offset(width * 0.35f, 0f)

    @Test
    fun draggingAMovesBTogetherByDefault() {
        setContent()
        val bBefore = centreX("editor-b")
        composeRule.onNodeWithTag("editor-a").performTouchInput {
            val start = aDragStart(center, width)
            swipe(start = start, end = start + Offset(200f, 0f), durationMillis = 300)
        }
        val bAfter = centreX("editor-b")
        assertTrue("B should move right with A when grouped, was $bBefore now $bAfter", bAfter > bBefore + 10f)
        // And the draft carries it: Done commits A and B both moved.
        composeRule.onNodeWithTag("editor-done").performClick()
        val done = committed
        assertNotNull(done)
        assertTrue(done!!.control(ControlId.A).cx > ControlLayout.DEFAULT.control(ControlId.A).cx)
        assertTrue(done.control(ControlId.B).cx > ControlLayout.DEFAULT.control(ControlId.B).cx)
    }

    // Alpha.10 (Part D) — the FF / 0.5x / RW trio moves
    // together in the editor like any other cluster: a drag
    // on FF's right strip (clear of Slow, which sits to its
    // left — the same overlap dodge as the A-drag) moves the
    // trio, and Done commits all three at their new spots.
    @Test
    fun draggingFfMovesTheTrioTogetherAndCommits() {
        setContent()
        val slowBefore = centreX("editor-slow")
        composeRule.onNodeWithTag("editor-ff").performTouchInput {
            val start = center + Offset(width * 0.35f, 0f)
            swipe(start = start, end = start + Offset(-120f, -60f), durationMillis = 300)
        }
        val slowAfter = centreX("editor-slow")
        assertTrue("Slow should move left with FF when grouped, was $slowBefore now $slowAfter", slowAfter < slowBefore - 10f)
        composeRule.onNodeWithTag("editor-done").performClick()
        val done = committed
        assertNotNull(done)
        assertTrue(done!!.control(ControlId.FF).cx < ControlLayout.DEFAULT.control(ControlId.FF).cx)
        assertTrue(done.control(ControlId.FF).cy < ControlLayout.DEFAULT.control(ControlId.FF).cy)
        assertTrue(done.control(ControlId.SLOW).cx < ControlLayout.DEFAULT.control(ControlId.SLOW).cx)
        assertTrue(done.control(ControlId.RW).cx < ControlLayout.DEFAULT.control(ControlId.RW).cx)
    }

    @Test
    fun editorShowsPopupSample() {
        // Alpha.25 — the real popup only shows on an unlock
        // and never while paused, so the editor shows a sample
        // popup at the spec's spot instead: the position is
        // visible while it is dragged.
        setContent()
        composeRule.onNodeWithTag("editor-popup").assertIsDisplayed()
        composeRule.onNodeWithTag("ra-unlock-popup-sample").assertIsDisplayed()
        composeRule.onNodeWithText("Achievement Unlocked: Sample Achievement (+5 pts)").assertIsDisplayed()
    }

    // Alpha.25 — the popup drags like any other overlay item.
    // The drag starts on the popup's lower-right strip, inside
    // the handle and clear of the pills row at the top — the
    // same overlap dodge as the A-drag, which starts on A's
    // right strip — and Done commits the new spot. (The
    // scope's own centre/width/height, like the FF-drag test:
    // boundsInRoot values do not land inside the handle here.)
    @Test
    fun draggingPopupMovesItAndCommits() {
        setContent()
        val before = centreX("editor-popup")
        composeRule.onNodeWithTag("editor-popup").performTouchInput {
            val start = center + Offset(width * 0.35f, height * 0.35f)
            swipe(start = start, end = start + Offset(200f, 0f), durationMillis = 300)
        }
        val after = centreX("editor-popup")
        assertTrue("Popup should move right, was $before now $after", after > before + 10f)
        composeRule.onNodeWithTag("editor-done").performClick()
        val done = committed
        assertNotNull(done)
        assertTrue(done!!.control(ControlId.POPUP).cx > ControlLayout.DEFAULT.control(ControlId.POPUP).cx)
        assertEquals(
            ControlLayout.DEFAULT.control(ControlId.POPUP).cy,
            done.control(ControlId.POPUP).cy,
            0.02f,
        )
    }

    @Test
    fun togetherOffMovesAAlone() {
        setContent()
        composeRule.onNodeWithTag("editor-together").performClick()
        val bBefore = centreX("editor-b")
        composeRule.onNodeWithTag("editor-a").performTouchInput {
            val start = aDragStart(center, width)
            swipe(start = start, end = start + Offset(200f, 0f), durationMillis = 300)
        }
        val bAfter = centreX("editor-b")
        assertEquals("B should not move when Together is off", bBefore, bAfter, 2f)
        composeRule.onNodeWithTag("editor-done").performClick()
        val done = committed
        assertNotNull(done)
        assertTrue(done!!.control(ControlId.A).cx > ControlLayout.DEFAULT.control(ControlId.A).cx)
        assertEquals(
            ControlLayout.DEFAULT.control(ControlId.B),
            done.control(ControlId.B),
        )
    }

    @Test
    fun sizeStepperChangesTheSelectedSizeOneDpAtATime() {
        setContent()
        // A drag selects the control (Mariner's model), so the
        // size stepper appears.
        composeRule.onNodeWithTag("editor-a").performTouchInput {
            val start = aDragStart(center, width)
            swipe(start = start, end = start + Offset(200f, 0f), durationMillis = 300)
        }
        // The tag sits on the pill's wrapper Box and the text in
        // its child Text, so the assertion reads the child: a
        // bare text lookup would find two "64dp" nodes (the
        // pill, and the size shown inside the selected control).
        assertSizeValue("64dp")
        composeRule.onNodeWithTag("editor-size-plus").performClick()
        assertSizeValue("65dp")
        composeRule.onNodeWithTag("editor-size-minus").performClick()
        assertSizeValue("64dp")
    }

    private fun assertSizeValue(expected: String) {
        composeRule.onNodeWithTag("editor-size-value")
            .onChildren()
            .onFirst()
            .assertTextEquals(expected)
    }

    @Test
    fun opacityStepperStepsByFive() {
        setContent()
        composeRule.onNodeWithTag("editor-opacity-minus").performClick()
        composeRule.onNodeWithText("Opacity 95%").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-opacity-plus").performClick()
        composeRule.onNodeWithText("Opacity 100%").assertIsDisplayed()
    }

    @Test
    fun resetRestoresTheDefaults() {
        setContent()
        val aBefore = centreX("editor-a")
        // Left, not right: A sits at 0.948 already, so a
        // rightward drag clamps at 0.97 after a few pixels and
        // the move is too small to assert on; left has room.
        composeRule.onNodeWithTag("editor-a").performTouchInput {
            val start = aDragStart(center, width)
            swipe(start = start, end = start + Offset(-200f, 0f), durationMillis = 300)
        }
        assertTrue(centreX("editor-a") < aBefore - 10f)
        composeRule.onNodeWithTag("editor-reset").performClick()
        assertEquals("Reset should put A back at its default spot", aBefore, centreX("editor-a"), 2f)
    }

    @Test
    fun resetRestoresTheGivenResetLayoutNotTheFactoryDefault() {
        // Overlay defaults (Robert, 2026-11-14): the player
        // passes the handheld default as the reset layout, so
        // Reset restores that — A at cx 0.2, opacity 60% —
        // not the factory default (A at 0.948, opacity 100%).
        val custom = ControlLayout.DEFAULT
            .moved(ControlId.A, 0.2f, 0.3f, grouped = false)
            .withOpacity(60)
        setContent(resetLayout = custom)
        composeRule.onNodeWithTag("editor-a").performTouchInput {
            val start = aDragStart(center, width)
            swipe(start = start, end = start + Offset(-200f, 0f), durationMillis = 300)
        }
        composeRule.onNodeWithTag("editor-opacity-minus").performClick()
        composeRule.onNodeWithText("Opacity 95%").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-reset").performClick()
        composeRule.onNodeWithText("Opacity 60%").assertIsDisplayed()
        // A back at the custom spot: cx 0.2 of the root width
        // (both in pixels, so the density cancels).
        val rootWidth = composeRule.onRoot().fetchSemanticsNode().boundsInRoot.width
        assertEquals(
            "Reset should put A back at the reset layout's spot",
            0.2f * rootWidth,
            centreX("editor-a"),
            3f,
        )
        // And Done commits the reset layout itself.
        composeRule.onNodeWithTag("editor-done").performClick()
        assertEquals(custom, committed)
    }

    // Alpha.10 — the per-game left-control choice: the toggle
    // row shows only in the per-game editor, choosing the
    // joystick previews the stick live in the slot, Done
    // commits the choice with the layout, and Reset never
    // touches the choice draft.
    @Test
    fun leftControlRowHiddenWithoutTheChoice() {
        setContent()
        composeRule.onAllNodesWithTag("editor-left-control-global").assertCountEquals(0)
        composeRule.onAllNodesWithTag("editor-left-control-dpad").assertCountEquals(0)
        composeRule.onAllNodesWithTag("editor-left-control-stick").assertCountEquals(0)
    }

    @Test
    fun choosingJoystickCommitsStickAndPreviewsTheStick() {
        setContent(showLeftControlChoice = true)
        composeRule.onNodeWithTag("editor-left-control-stick").performClick()
        // The preview switches live: the stick renders in the
        // slot and the cross leaves it.
        composeRule.onNodeWithTag("stick").assertIsDisplayed()
        composeRule.onAllNodesWithTag("dpad").assertCountEquals(0)
        composeRule.onNodeWithTag("editor-done").performClick()
        assertEquals(LeftControl.STICK, committedChoice)
    }

    @Test
    fun choosingGlobalCommitsNullAndPreviewsTheDefault() {
        setContent(showLeftControlChoice = true, leftControlOverride = LeftControl.STICK)
        // It starts on the stored override: the stick shows.
        composeRule.onNodeWithTag("stick").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-left-control-global").performClick()
        // Back to the global default (D-pad): the cross returns.
        composeRule.onNodeWithTag("dpad").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-done").performClick()
        assertEquals(null, committedChoice)
    }

    @Test
    fun resetLeavesTheLeftControlChoiceAlone() {
        setContent(showLeftControlChoice = true)
        composeRule.onNodeWithTag("editor-left-control-stick").performClick()
        composeRule.onNodeWithTag("editor-reset").performClick()
        composeRule.onNodeWithTag("editor-done").performClick()
        assertEquals(LeftControl.STICK, committedChoice)
    }

    // Alpha.14 — the per-game joystick dead zone: the stepper
    // row shows only in the per-game editor while the stick is
    // the control in the slot, stepping creates an override
    // from the global value, Global clears it, Done commits it
    // with the layout, and Reset never touches the draft.
    @Test
    fun deadZoneRowHiddenWithoutTheChoice() {
        // The per-game editor never passes the choice: the
        // stick is in the slot, but there is no dead-zone row.
        setContent(leftControlOverride = LeftControl.STICK)
        composeRule.onAllNodesWithTag("editor-dead-zone-value").assertCountEquals(0)
    }

    @Test
    fun deadZoneRowHiddenWithTheDpad() {
        // The choice is passed, but the D-pad is the control
        // in the slot: the dead zone is the stick's, so there
        // is no row to show.
        setContent(showDeadZoneChoice = true)
        composeRule.onAllNodesWithTag("editor-dead-zone-value").assertCountEquals(0)
    }

    @Test
    fun deadZoneRowShowsTheGlobalValueForTheStick() {
        setContent(showDeadZoneChoice = true, leftControlOverride = LeftControl.STICK)
        composeRule.onNodeWithText("Dead zone 22% (Global)").assertIsDisplayed()
    }

    @Test
    fun deadZoneStepperCreatesAnOverrideAndDoneCommitsIt() {
        setContent(showDeadZoneChoice = true, leftControlOverride = LeftControl.STICK)
        composeRule.onNodeWithTag("editor-dead-zone-plus").performClick()
        composeRule.onNodeWithText("Dead zone 27%").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-dead-zone-minus").performClick()
        composeRule.onNodeWithText("Dead zone 22%").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-dead-zone-plus").performClick()
        composeRule.onNodeWithTag("editor-done").performClick()
        assertEquals(27, committedDeadZone)
    }

    @Test
    fun deadZoneGlobalClearsTheOverride() {
        setContent(
            showDeadZoneChoice = true,
            leftControlOverride = LeftControl.STICK,
            deadZoneOverridePct = 30,
        )
        composeRule.onNodeWithText("Dead zone 30%").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-dead-zone-global").performClick()
        composeRule.onNodeWithText("Dead zone 22% (Global)").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-done").performClick()
        assertEquals(null, committedDeadZone)
    }

    @Test
    fun deadZoneRowHidesWhenTheDpadIsChosenButTheOverrideSurvives() {
        setContent(
            showLeftControlChoice = true,
            showDeadZoneChoice = true,
            leftControlOverride = LeftControl.STICK,
            deadZoneOverridePct = 30,
        )
        composeRule.onNodeWithText("Dead zone 30%").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-left-control-dpad").performClick()
        composeRule.onAllNodesWithTag("editor-dead-zone-value").assertCountEquals(0)
        // The hidden override is still committed: switching
        // away from the stick does not wipe it.
        composeRule.onNodeWithTag("editor-done").performClick()
        assertEquals(30, committedDeadZone)
    }

    @Test
    fun resetLeavesTheDeadZoneOverrideAlone() {
        setContent(showDeadZoneChoice = true, leftControlOverride = LeftControl.STICK)
        composeRule.onNodeWithTag("editor-dead-zone-plus").performClick()
        composeRule.onNodeWithTag("editor-reset").performClick()
        composeRule.onNodeWithTag("editor-done").performClick()
        assertEquals(27, committedDeadZone)
    }

    // Alpha.16 — proportional steering for this game: the row
    // shows only while the stick is in the slot, Global / On /
    // Off like the left-control row, Done commits the draft.
    @Test
    fun steeringRowHiddenWithoutTheChoice() {
        // The per-game editor never passes the choice: the
        // stick is in the slot, but there is no steering row.
        setContent(leftControlOverride = LeftControl.STICK)
        composeRule.onAllNodesWithTag("editor-steering-value").assertCountEquals(0)
    }

    @Test
    fun steeringRowHiddenWithTheDpad() {
        // The choice is passed, but the D-pad is the control
        // in the slot: steering is the stick's, so there is
        // no row to show.
        setContent(showSteeringChoice = true)
        composeRule.onAllNodesWithTag("editor-steering-value").assertCountEquals(0)
    }

    @Test
    fun steeringRowShowsTheGlobalValueForTheStick() {
        setContent(showSteeringChoice = true, leftControlOverride = LeftControl.STICK)
        composeRule.onNodeWithText("Steering off (Global)").assertIsDisplayed()
    }

    @Test
    fun steeringRowShowsTheGlobalOnValueForTheStick() {
        setContent(
            showSteeringChoice = true,
            leftControlOverride = LeftControl.STICK,
            steeringDefault = true,
        )
        composeRule.onNodeWithText("Steering on (Global)").assertIsDisplayed()
    }

    @Test
    fun steeringOnCreatesAnOverrideAndDoneCommitsIt() {
        setContent(showSteeringChoice = true, leftControlOverride = LeftControl.STICK)
        composeRule.onNodeWithTag("editor-steering-on").performClick()
        composeRule.onNodeWithText("Steering on").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-done").performClick()
        assertEquals(true, committedSteering)
    }

    @Test
    fun steeringGlobalClearsTheOverride() {
        setContent(
            showSteeringChoice = true,
            leftControlOverride = LeftControl.STICK,
            steeringOverride = true,
        )
        composeRule.onNodeWithText("Steering on").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-steering-global").performClick()
        composeRule.onNodeWithText("Steering off (Global)").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-done").performClick()
        assertEquals(null, committedSteering)
    }

    @Test
    fun steeringRowHidesWhenTheDpadIsChosenButTheOverrideSurvives() {
        setContent(
            showLeftControlChoice = true,
            showSteeringChoice = true,
            leftControlOverride = LeftControl.STICK,
            steeringOverride = true,
        )
        composeRule.onNodeWithText("Steering on").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-left-control-dpad").performClick()
        composeRule.onAllNodesWithTag("editor-steering-value").assertCountEquals(0)
        // The hidden override is still committed: switching
        // away from the stick does not wipe it.
        composeRule.onNodeWithTag("editor-done").performClick()
        assertEquals(true, committedSteering)
    }

    @Test
    fun resetLeavesTheSteeringOverrideAlone() {
        setContent(showSteeringChoice = true, leftControlOverride = LeftControl.STICK)
        composeRule.onNodeWithTag("editor-steering-on").performClick()
        composeRule.onNodeWithTag("editor-reset").performClick()
        composeRule.onNodeWithTag("editor-done").performClick()
        assertEquals(true, committedSteering)
    }

    // Alpha.41 — Racing mode (audit §6, ported from Atomic):
    // one tap in the layout editor sets the stick, the 30%
    // dead zone, and steering on together (per-game), and
    // grows the stick to 160dp; turning it off clears all
    // three back to Global and restores 144dp — unless the
    // stick was hand-resized meanwhile, in which case its
    // size is left alone. The row is per-game only: the
    // Settings default editor never passes the choice.
    @Test
    fun racingRowHiddenWithoutTheChoice() {
        setContent()
        composeRule.onAllNodesWithTag("editor-racing-label").assertCountEquals(0)
        composeRule.onAllNodesWithTag("editor-racing-off").assertCountEquals(0)
        composeRule.onAllNodesWithTag("editor-racing-on").assertCountEquals(0)
    }

    @Test
    fun racingOnSetsAllThreeOverridesAndGrowsTheStick() {
        setContent(
            showLeftControlChoice = true,
            showDeadZoneChoice = true,
            showSteeringChoice = true,
        )
        composeRule.onNodeWithTag("editor-racing-on").performClick()
        // The preview switches live: the stick renders in the
        // slot, and the dead-zone and steering rows show the
        // racing values.
        composeRule.onNodeWithTag("stick").assertIsDisplayed()
        composeRule.onAllNodesWithTag("dpad").assertCountEquals(0)
        composeRule.onNodeWithText("Dead zone 30%").assertIsDisplayed()
        composeRule.onNodeWithText("Steering on").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-done").performClick()
        assertEquals(LeftControl.STICK, committedChoice)
        assertEquals(30, committedDeadZone)
        assertEquals(true, committedSteering)
        assertNotNull(committed)
        assertEquals(160, committed!!.control(ControlId.DPAD).sizeDp)
    }

    @Test
    fun racingOffClearsAllThreeOverridesAndRestoresTheSize() {
        setContent(
            showLeftControlChoice = true,
            showDeadZoneChoice = true,
            showSteeringChoice = true,
            leftControlOverride = LeftControl.STICK,
            deadZoneOverridePct = 30,
            steeringOverride = true,
        )
        // It opens on the stored racing set: the rows show
        // the racing values.
        composeRule.onNodeWithText("Dead zone 30%").assertIsDisplayed()
        composeRule.onNodeWithText("Steering on").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-racing-off").performClick()
        // Turning it off switches the slot back to the
        // D-pad, so the dead-zone and steering rows hide —
        // the commit below is the check that all three
        // drafts cleared.
        composeRule.onAllNodesWithTag("editor-dead-zone-value").assertCountEquals(0)
        composeRule.onAllNodesWithTag("editor-steering-value").assertCountEquals(0)
        composeRule.onNodeWithTag("editor-done").performClick()
        assertEquals(null, committedChoice)
        assertEquals(null, committedDeadZone)
        assertEquals(null, committedSteering)
        assertNotNull(committed)
        assertEquals(144, committed!!.control(ControlId.DPAD).sizeDp)
    }

    @Test
    fun racingOffLeavesAHandResizedStickAlone() {
        // The stick was grown to the racing size, then
        // hand-resized to 170dp in the editor: turning racing
        // off must leave the hand-resized size alone, while
        // clearing the three drafts. Set up directly — the
        // pure guard is pinned in ControlLayoutTest, and this
        // proves the Off tap routes through it.
        val handResized = ControlLayout.DEFAULT
            .withRacingSize()
            .resized(ControlId.DPAD, 170, grouped = false)
        setContent(
            initial = handResized,
            showLeftControlChoice = true,
            leftControlOverride = LeftControl.STICK,
            deadZoneOverridePct = 30,
            steeringOverride = true,
        )
        composeRule.onNodeWithTag("editor-racing-off").performClick()
        composeRule.onNodeWithTag("editor-done").performClick()
        assertEquals(null, committedChoice)
        assertEquals(null, committedDeadZone)
        assertEquals(null, committedSteering)
        assertNotNull(committed)
        assertEquals(170, committed!!.control(ControlId.DPAD).sizeDp)
    }

    @Test
    fun draggingTheLeftSlotSelectsIt() {
        // Mariner's model: a drag selects the control first,
        // so the size stepper appears — the left slot
        // included, with the cross showing. (A drag on the
        // stick did not select it in this harness — the
        // racing-off test above sets the hand-resized state
        // up directly instead of dragging the stick.)
        setContent()
        composeRule.onNodeWithTag("editor-dpad").performTouchInput {
            val start = aDragStart(center, width)
            swipe(start = start, end = start + Offset(200f, 0f), durationMillis = 300)
        }
        assertSizeValue("144dp")
    }

    @Test
    fun racingRowHidesWhenTheSettingsPanelCollapses() {
        setContent(showLeftControlChoice = true)
        composeRule.onNodeWithTag("editor-racing-label").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-settings-collapse").performClick()
        composeRule.onAllNodesWithTag("editor-racing-label").assertCountEquals(0)
        composeRule.onNodeWithTag("editor-settings-collapse").performClick()
        composeRule.onNodeWithTag("editor-racing-label").assertIsDisplayed()
    }

    // Alpha.19 — the settings panel collapses (Robert,
    // 2026-11-16 11:16: the panel covers the whole screen
    // while editing): a slim bar stays, the action row stays,
    // the controls stay draggable. Session-only: a plain
    // remember, never persisted — a fresh editor (each test
    // method is one) always opens expanded.
    @Test
    fun settingsPanelStartsExpanded() {
        setContent()
        composeRule.onNodeWithTag("editor-settings-collapse").assertIsDisplayed()
        composeRule.onNodeWithText("Hide settings").assertIsDisplayed()
        composeRule.onNodeWithText("Opacity 100%").assertIsDisplayed()
    }

    @Test
    fun collapsingHidesTheSettingsRowsButKeepsTheActionRow() {
        setContent()
        composeRule.onNodeWithTag("editor-settings-collapse").performClick()
        composeRule.onNodeWithText("Show settings").assertIsDisplayed()
        composeRule.onAllNodesWithText("Opacity 100%").assertCountEquals(0)
        composeRule.onNodeWithTag("editor-back").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-done").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-reset").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-snap").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-together").assertIsDisplayed()
        // And it expands again, settings back.
        composeRule.onNodeWithTag("editor-settings-collapse").performClick()
        composeRule.onNodeWithText("Hide settings").assertIsDisplayed()
        composeRule.onNodeWithText("Opacity 100%").assertIsDisplayed()
    }

    @Test
    fun collapsingSurvivesRecompositionWithinTheSession() {
        setContent()
        composeRule.onNodeWithTag("editor-settings-collapse").performClick()
        // Any other state change recomposes the editor; the
        // collapsed panel stays collapsed in this session.
        composeRule.onNodeWithTag("editor-snap").performClick()
        composeRule.onAllNodesWithText("Opacity 100%").assertCountEquals(0)
        composeRule.onNodeWithText("Show settings").assertIsDisplayed()
    }

    @Test
    fun controlsStayDraggableWhileMinimized() {
        setContent()
        composeRule.onNodeWithTag("editor-settings-collapse").performClick()
        val bBefore = centreX("editor-b")
        composeRule.onNodeWithTag("editor-a").performTouchInput {
            val start = aDragStart(center, width)
            swipe(start = start, end = start + Offset(200f, 0f), durationMillis = 300)
        }
        val bAfter = centreX("editor-b")
        assertTrue("B should move right with A when grouped, was $bBefore now $bAfter", bAfter > bBefore + 10f)
        composeRule.onNodeWithTag("editor-done").performClick()
        val done = committed
        assertNotNull(done)
        assertTrue(done!!.control(ControlId.A).cx > ControlLayout.DEFAULT.control(ControlId.A).cx)
    }
}
