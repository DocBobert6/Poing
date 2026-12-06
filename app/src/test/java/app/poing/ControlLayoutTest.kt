package app.poing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Overlay rework (Robert, 2026-11-13) — ControlLayout: every
 * control's centre as a fraction of the screen plus its size,
 * clusters that move together by default, resize, snap, and
 * opacity.
 */
class ControlLayoutTest {
    @Test
    fun `defaults reproduce the old spots as fractions`() {
        val def = ControlLayout.DEFAULT
        // Reference canvas 923x411dp (Pixel 10a landscape, bar
        // hidden): D-pad centred in the left flank, A/B in the
        // right flank, L/R at the top corners, Start/Select at
        // the bottom centre.
        assertEquals(88f / 923f, def.control(ControlId.DPAD).cx, 0.001f)
        assertEquals(0.5f, def.control(ControlId.DPAD).cy, 0.001f)
        assertEquals(875f / 923f, def.control(ControlId.A).cx, 0.001f)
        assertEquals(799f / 923f, def.control(ControlId.B).cx, 0.001f)
        assertEquals(0.5f, def.control(ControlId.A).cy, 0.001f)
        assertEquals(64f / 923f, def.control(ControlId.L).cx, 0.001f)
        assertEquals(84f / 411f, def.control(ControlId.L).cy, 0.001f)
        assertEquals(859f / 923f, def.control(ControlId.R).cx, 0.001f)
        assertEquals(423.5f / 923f, def.control(ControlId.START).cx, 0.001f)
        assertEquals(499.5f / 923f, def.control(ControlId.SELECT).cx, 0.001f)
        assertEquals(379f / 411f, def.control(ControlId.START).cy, 0.001f)
        // Alpha.10 (Part D) — the FF / 0.5x / RW trio keeps
        // the fixed Row's spot: 48dp circles, bottom-right,
        // 16dp in, 16dp up, 12dp apart (centres 883 / 823 /
        // 763 across, 371 down).
        assertEquals(883f / 923f, def.control(ControlId.FF).cx, 0.001f)
        assertEquals(823f / 923f, def.control(ControlId.SLOW).cx, 0.001f)
        assertEquals(763f / 923f, def.control(ControlId.RW).cx, 0.001f)
        assertEquals(371f / 411f, def.control(ControlId.FF).cy, 0.001f)
        assertEquals(371f / 411f, def.control(ControlId.SLOW).cy, 0.001f)
        assertEquals(371f / 411f, def.control(ControlId.RW).cy, 0.001f)
    }

    @Test
    fun `default sizes and opacity`() {
        val def = ControlLayout.DEFAULT
        assertEquals(144, def.control(ControlId.DPAD).sizeDp)
        assertEquals(64, def.control(ControlId.A).sizeDp)
        assertEquals(64, def.control(ControlId.B).sizeDp)
        assertEquals(96, def.control(ControlId.L).sizeDp)
        assertEquals(96, def.control(ControlId.R).sizeDp)
        assertEquals(64, def.control(ControlId.START).sizeDp)
        assertEquals(64, def.control(ControlId.SELECT).sizeDp)
        assertEquals(48, def.control(ControlId.FF).sizeDp)
        assertEquals(48, def.control(ControlId.SLOW).sizeDp)
        assertEquals(48, def.control(ControlId.RW).sizeDp)
        // Alpha.25 — the popup is a wide chip: 320dp at the
        // top centre, the old TopCenter spot with the bar
        // hidden.
        assertEquals(320, def.control(ControlId.POPUP).sizeDp)
        assertEquals(0.5f, def.control(ControlId.POPUP).cx, 0f)
        assertEquals(32f / 411f, def.control(ControlId.POPUP).cy, 0.001f)
        // Alpha.32 — the fps counter is a wide chip too:
        // 360dp at the top centre, 100dp down, clear of the
        // top bar and the RA chip below it.
        assertEquals(360, def.control(ControlId.FPS).sizeDp)
        assertEquals(0.5f, def.control(ControlId.FPS).cx, 0f)
        assertEquals(100f / 411f, def.control(ControlId.FPS).cy, 0.001f)
        // Alpha.33 — the HUD pin chip is a wide chip too:
        // 280dp at the top-left, 100dp down — the same row
        // as the fps counter, clear of the power light and
        // of the fps chip.
        assertEquals(280, def.control(ControlId.HUD).sizeDp)
        assertEquals(140f / 923f, def.control(ControlId.HUD).cx, 0.001f)
        assertEquals(100f / 411f, def.control(ControlId.HUD).cy, 0.001f)
        assertEquals(100, def.opacity)
    }

    @Test
    fun `popup width clamps to 120 and 480, not the button range`() {
        val wide = ControlLayout.DEFAULT.resized(ControlId.POPUP, 999, grouped = false)
        assertEquals(480, wide.control(ControlId.POPUP).sizeDp)
        val narrow = ControlLayout.DEFAULT.resized(ControlId.POPUP, 1, grouped = false)
        assertEquals(120, narrow.control(ControlId.POPUP).sizeDp)
    }

    @Test
    fun `fps width clamps to 120 and 480, like the popup`() {
        val wide = ControlLayout.DEFAULT.resized(ControlId.FPS, 999, grouped = false)
        assertEquals(480, wide.control(ControlId.FPS).sizeDp)
        val narrow = ControlLayout.DEFAULT.resized(ControlId.FPS, 1, grouped = false)
        assertEquals(120, narrow.control(ControlId.FPS).sizeDp)
    }

    @Test
    fun `hud width clamps to 120 and 480, like the popup`() {
        val wide = ControlLayout.DEFAULT.resized(ControlId.HUD, 999, grouped = false)
        assertEquals(480, wide.control(ControlId.HUD).sizeDp)
        val narrow = ControlLayout.DEFAULT.resized(ControlId.HUD, 1, grouped = false)
        assertEquals(120, narrow.control(ControlId.HUD).sizeDp)
    }

    @Test
    fun `hud is a cluster of one`() {
        assertEquals("hud", ControlLayout.clusterOf(ControlId.HUD))
        val moved = ControlLayout.DEFAULT.moved(ControlId.HUD, 0.2f, 0.8f, grouped = true)
        assertEquals(0.2f, moved.control(ControlId.HUD).cx, 0.001f)
        assertEquals(0.8f, moved.control(ControlId.HUD).cy, 0.001f)
        // A grouped move drags the chip alone — the buttons
        // stay where they were.
        assertEquals(
            ControlLayout.DEFAULT.control(ControlId.A),
            moved.control(ControlId.A),
        )
    }

    @Test
    fun `fps is a cluster of one`() {
        assertEquals("fps", ControlLayout.clusterOf(ControlId.FPS))
        val moved = ControlLayout.DEFAULT.moved(ControlId.FPS, 0.2f, 0.8f, grouped = true)
        assertEquals(0.2f, moved.control(ControlId.FPS).cx, 0.001f)
        assertEquals(0.8f, moved.control(ControlId.FPS).cy, 0.001f)
        // A grouped move drags the chip alone — the buttons
        // stay where they were.
        assertEquals(
            ControlLayout.DEFAULT.control(ControlId.A),
            moved.control(ControlId.A),
        )
    }

    @Test
    fun `popup width caps at 75 percent of the game width`() {
        // A 320dp spec fits a 457dp GB game untouched.
        assertEquals(320f, ControlLayout.popupWidthDp(320, 457f), 0.001f)
        // A 480dp spec is capped at 75% of the game.
        assertEquals(0.75f * 457f, ControlLayout.popupWidthDp(480, 457f), 0.001f)
        // A narrow game caps even the default spec.
        assertEquals(300f, ControlLayout.popupWidthDp(320, 400f), 0.001f)
    }

    @Test
    fun `moving the popup grouped moves only the popup`() {
        val moved = ControlLayout.DEFAULT.moved(ControlId.POPUP, 0.2f, 0.8f, grouped = true)
        assertEquals(0.2f, moved.control(ControlId.POPUP).cx, 0.001f)
        assertEquals(0.8f, moved.control(ControlId.POPUP).cy, 0.001f)
        assertEquals(
            ControlLayout.DEFAULT.control(ControlId.A),
            moved.control(ControlId.A),
        )
    }

    @Test
    fun `a control can sit over the game centre`() {
        val moved = ControlLayout.DEFAULT.moved(ControlId.DPAD, 0.5f, 0.5f, grouped = false)
        assertEquals(0.5f, moved.control(ControlId.DPAD).cx, 0f)
        assertEquals(0.5f, moved.control(ControlId.DPAD).cy, 0f)
    }

    @Test
    fun `centres clamp to 0-03 and 0-97`() {
        val moved = ControlLayout.DEFAULT.moved(ControlId.A, 0f, 2f, grouped = false)
        assertEquals(0.03f, moved.control(ControlId.A).cx, 0f)
        assertEquals(0.97f, moved.control(ControlId.A).cy, 0f)
    }

    @Test
    fun `sizes clamp to 36 and 220`() {
        val resized = ControlLayout.DEFAULT.resized(ControlId.A, 999, grouped = false)
        assertEquals(220, resized.control(ControlId.A).sizeDp)
        val small = ControlLayout.DEFAULT.resized(ControlId.A, 1, grouped = false)
        assertEquals(36, small.control(ControlId.A).sizeDp)
    }

    @Test
    fun `moving A moves B by the same delta when grouped`() {
        val a = ControlLayout.DEFAULT.control(ControlId.A)
        val b = ControlLayout.DEFAULT.control(ControlId.B)
        // A sits at 0.948 already, so the delta stays small
        // enough to miss the 0.97 clamp.
        val moved = ControlLayout.DEFAULT.moved(ControlId.A, a.cx + 0.01f, a.cy - 0.02f, grouped = true)
        assertEquals(a.cx + 0.01f, moved.control(ControlId.A).cx, 0.001f)
        assertEquals(b.cx + 0.01f, moved.control(ControlId.B).cx, 0.001f)
        assertEquals(b.cy - 0.02f, moved.control(ControlId.B).cy, 0.001f)
        // The other clusters do not move.
        assertEquals(
            ControlLayout.DEFAULT.control(ControlId.DPAD),
            moved.control(ControlId.DPAD),
        )
    }

    @Test
    fun `moving A alone leaves B when separate`() {
        val moved = ControlLayout.DEFAULT.moved(ControlId.A, 0.9f, 0.4f, grouped = false)
        assertEquals(0.9f, moved.control(ControlId.A).cx, 0f)
        assertEquals(
            ControlLayout.DEFAULT.control(ControlId.B),
            moved.control(ControlId.B),
        )
    }

    @Test
    fun `moving Start moves Select when grouped, and L moves R`() {
        val moved = ControlLayout.DEFAULT
            .moved(ControlId.START, 0.4f, 0.9f, grouped = true)
            .moved(ControlId.L, 0.1f, 0.3f, grouped = true)
        assertEquals(0.4f, moved.control(ControlId.START).cx, 0.001f)
        // Select keeps its offset from Start.
        val startDx = 0.4f - ControlLayout.DEFAULT.control(ControlId.START).cx
        assertEquals(
            ControlLayout.DEFAULT.control(ControlId.SELECT).cx + startDx,
            moved.control(ControlId.SELECT).cx,
            0.001f,
        )
        assertEquals(0.1f, moved.control(ControlId.L).cx, 0.001f)
        val lDx = 0.1f - ControlLayout.DEFAULT.control(ControlId.L).cx
        assertEquals(
            ControlLayout.DEFAULT.control(ControlId.R).cx + lDx,
            moved.control(ControlId.R).cx,
            0.001f,
        )
    }

    @Test
    fun `resizing A resizes B when grouped, alone when separate`() {
        val grouped = ControlLayout.DEFAULT.resized(ControlId.A, 80, grouped = true)
        assertEquals(80, grouped.control(ControlId.A).sizeDp)
        assertEquals(80, grouped.control(ControlId.B).sizeDp)
        val separate = ControlLayout.DEFAULT.resized(ControlId.A, 80, grouped = false)
        assertEquals(80, separate.control(ControlId.A).sizeDp)
        assertEquals(64, separate.control(ControlId.B).sizeDp)
    }

    @Test
    fun `snap rounds to the 8dp grid only when on`() {
        assertEquals(104f, ControlLayout.snap(100f, true), 0f)
        assertEquals(96f, ControlLayout.snap(99f, true), 0f)
        assertEquals(100f, ControlLayout.snap(100f, false), 0f)
        assertEquals(99f, ControlLayout.snap(99f, false), 0f)
    }

    @Test
    fun `opacity clamps to 0 and 100`() {
        assertEquals(0, ControlLayout.DEFAULT.withOpacity(-5).opacity)
        assertEquals(100, ControlLayout.DEFAULT.withOpacity(105).opacity)
        assertEquals(55, ControlLayout.DEFAULT.withOpacity(55).opacity)
    }

    @Test
    fun `clusters are the five groups`() {
        assertEquals("dpad", ControlLayout.clusterOf(ControlId.DPAD))
        assertEquals("ab", ControlLayout.clusterOf(ControlId.A))
        assertEquals("ab", ControlLayout.clusterOf(ControlId.B))
        assertEquals("lr", ControlLayout.clusterOf(ControlId.L))
        assertEquals("lr", ControlLayout.clusterOf(ControlId.R))
        assertEquals("startselect", ControlLayout.clusterOf(ControlId.START))
        assertEquals("startselect", ControlLayout.clusterOf(ControlId.SELECT))
        assertEquals("ffrw", ControlLayout.clusterOf(ControlId.FF))
        assertEquals("ffrw", ControlLayout.clusterOf(ControlId.SLOW))
        assertEquals("ffrw", ControlLayout.clusterOf(ControlId.RW))
    }

    @Test
    fun `moving FF moves Slow and RW when grouped`() {
        val ff = ControlLayout.DEFAULT.control(ControlId.FF)
        val slow = ControlLayout.DEFAULT.control(ControlId.SLOW)
        val rw = ControlLayout.DEFAULT.control(ControlId.RW)
        val moved = ControlLayout.DEFAULT.moved(
            ControlId.FF, ff.cx - 0.05f, ff.cy - 0.05f, grouped = true,
        )
        assertEquals(ff.cx - 0.05f, moved.control(ControlId.FF).cx, 0.001f)
        assertEquals(ff.cy - 0.05f, moved.control(ControlId.FF).cy, 0.001f)
        assertEquals(slow.cx - 0.05f, moved.control(ControlId.SLOW).cx, 0.001f)
        assertEquals(rw.cx - 0.05f, moved.control(ControlId.RW).cx, 0.001f)
        // The other clusters do not move.
        assertEquals(
            ControlLayout.DEFAULT.control(ControlId.A),
            moved.control(ControlId.A),
        )
    }

    @Test
    fun `moving FF alone leaves Slow and RW when separate`() {
        val moved = ControlLayout.DEFAULT.moved(
            ControlId.FF, 0.5f, 0.5f, grouped = false,
        )
        assertEquals(0.5f, moved.control(ControlId.FF).cx, 0f)
        assertEquals(
            ControlLayout.DEFAULT.control(ControlId.SLOW),
            moved.control(ControlId.SLOW),
        )
        assertEquals(
            ControlLayout.DEFAULT.control(ControlId.RW),
            moved.control(ControlId.RW),
        )
    }

    @Test
    fun `GB and GBC have no L and R controls`() {
        val gb = ControlLayout.DEFAULT.controlsFor(isGba = false)
        assertFalse(gb.any { it.id == ControlId.L || it.id == ControlId.R })
        // Alpha.25 — the popup is on every system, so GB has
        // nine controls now and GBA eleven. Alpha.32 — the fps
        // counter is on every system too, so GB has ten now
        // and GBA twelve. Alpha.33 — the HUD pin chip is on
        // every system too, so GB has eleven now and GBA
        // thirteen.
        assertEquals(11, gb.size)
        assertEquals(13, ControlLayout.DEFAULT.controlsFor(isGba = true).size)
        // The FF / 0.5x / RW trio is on every system.
        assertTrue(gb.any { it.id == ControlId.FF })
        assertTrue(gb.any { it.id == ControlId.SLOW })
        assertTrue(gb.any { it.id == ControlId.RW })
        assertTrue(gb.any { it.id == ControlId.POPUP })
        assertTrue(gb.any { it.id == ControlId.FPS })
        assertTrue(gb.any { it.id == ControlId.HUD })
    }

    @Test
    fun `withControl replaces one control only`() {
        val updated = ControlLayout.DEFAULT.withControl(
            OverlayControl(ControlId.A, 0.5f, 0.5f, 80),
        )
        assertEquals(OverlayControl(ControlId.A, 0.5f, 0.5f, 80), updated.control(ControlId.A))
        assertEquals(
            ControlLayout.DEFAULT.control(ControlId.B),
            updated.control(ControlId.B),
        )
    }

    // Alpha.41 — Racing mode's stick sizes (audit §6, ported
    // from Atomic): the stick grows 144 -> 160 dp, and turning
    // racing off restores 144 dp — but only when the stick is
    // still at the racing size. A hand-resized stick is left
    // alone.
    @Test
    fun `withRacingSize grows only the left slot to 160dp`() {
        val racing = ControlLayout.DEFAULT.withRacingSize()
        assertEquals(160, racing.control(ControlId.DPAD).sizeDp)
        assertEquals(
            ControlLayout.DEFAULT.control(ControlId.A),
            racing.control(ControlId.A),
        )
        assertEquals(
            ControlLayout.DEFAULT.control(ControlId.DPAD).cx,
            racing.control(ControlId.DPAD).cx,
            0f,
        )
        assertEquals(
            ControlLayout.DEFAULT.control(ControlId.DPAD).cy,
            racing.control(ControlId.DPAD).cy,
            0f,
        )
    }

    @Test
    fun `withoutRacingSize restores 144dp from the racing size`() {
        val racing = ControlLayout.DEFAULT.withRacingSize()
        val off = racing.withoutRacingSize()
        assertEquals(144, off.control(ControlId.DPAD).sizeDp)
        assertEquals(ControlLayout.DEFAULT, off)
    }

    @Test
    fun `withoutRacingSize leaves a hand resized stick alone`() {
        val handResized = ControlLayout.DEFAULT
            .withRacingSize()
            .resized(ControlId.DPAD, 170, grouped = false)
        val off = handResized.withoutRacingSize()
        assertEquals(170, off.control(ControlId.DPAD).sizeDp)
        // And a stick that was never at the racing size either.
        val small = ControlLayout.DEFAULT.resized(ControlId.DPAD, 120, grouped = false)
        assertEquals(120, small.withoutRacingSize().control(ControlId.DPAD).sizeDp)
    }
}
