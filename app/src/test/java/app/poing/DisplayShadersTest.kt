package app.poing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Phase 8 — the chain shader source, on the JVM: the passes
 * exist, the chain is flat (no curvature, no CRT geometry
 * anywhere), and a compile failure has a plain fallback.
 * This pins the text the renderer compiles — the look itself
 * is a device check for Robert.
 */
class DisplayShadersTest {

    @Test
    fun vertexPassesTextureThroughWithAFlipUniform() {
        assertTrue(DisplayShaders.VERTEX.contains("aPos"))
        assertTrue(DisplayShaders.VERTEX.contains("aTex"))
        assertTrue(DisplayShaders.VERTEX.contains("uFlipV"))
        assertTrue(DisplayShaders.VERTEX.contains("vTex"))
    }

    @Test
    fun colourPassHasTheJadeModes() {
        val src = DisplayShaders.COLOUR_FRAGMENT
        assertTrue(src.contains("uMode"))
        assertTrue(src.contains("uTex"))
        // The FSTN ramp is a 4-stop piecewise map in luma,
        // the stops at the core's Grayscale palette lumas,
        // landing on mGBA's GB Pocket palette shades —
        // never the old linear blue ramp.
        assertTrue(src.contains("dot(col"))
        assertTrue(src.contains("vec3(0.647, 0.710, 0.647)"))
        assertTrue(src.contains("vec3(0.518, 0.612, 0.518)"))
        assertTrue(src.contains("vec3(0.290, 0.388, 0.322)"))
        assertTrue(src.contains("vec3(0.094, 0.161, 0.129)"))
        assertFalse(src.contains("mix(dark, light, luma)"))
        assertFalse(src.contains("vec3(0.85, 0.89, 0.93)"))
    }

    @Test
    fun gridPassIsDotMatrixOverNativeTexels() {
        val src = DisplayShaders.GRID_FRAGMENT
        assertTrue(src.contains("uTexSize"))
        assertTrue(src.contains("uGridStrength"))
        // One dot per native texel: the cell is the texel grid.
        assertTrue(src.contains("fract(vTex * uTexSize)"))
        assertTrue(src.contains("distance(cell, vec2(0.5))"))
    }

    @Test
    fun reconGridStrengthIsTheSpecifiedFifteenPercent() {
        // The LCD grid over the reconstruction (Robert,
        // 2026-11-14): 15% is the specified starting
        // value for him to judge on device — not a
        // slider, and not the chain's scale-tapered
        // strength.
        assertEquals(0.15f, DisplayShaders.RECON_GRID_STRENGTH)
    }

    @Test
    fun colourPassHasThePrismMode() {
        val src = DisplayShaders.COLOUR_FRAGMENT
        // Prism is mode 2, rebuilt 2026-11-13: SameBoy's
        // measured CGB response ramp (the 32-entry LUT, row 0),
        // then the mGBA colorspace matrix in linear light
        // (x0.94). The old Pokefan531 ramp + matrix was the
        // palest of the three measured models — grey8 92,
        // white 243 — and that paleness is what Robert
        // rejected. No green-mix: the matrix already carries
        // the channel crosstalk.
        assertTrue(src.contains("uMode == 2"))
        assertTrue(src.contains("uGammaLut"))
        assertTrue(src.contains("uGammaRow"))
        assertTrue(src.contains("min(floor(col.r * 32.0), 31.0)"))
        assertTrue(src.contains("texture2D(uGammaLut, vec2((ri + 0.5) / 32.0, vr)).r"))
        assertTrue(src.contains("pow(ramp, vec3(2.2))"))
        // The mGBA matrix, executed rows, x0.94 — never the
        // old Pokefan531 matrix (which did not lift the
        // shadows enough and washed the mid-tones).
        assertTrue(src.contains("0.94 * (0.82 * lin.r + 0.24 * lin.g - 0.06 * lin.b)"))
        assertTrue(src.contains("0.94 * (0.125 * lin.r + 0.665 * lin.g + 0.21 * lin.b)"))
        assertTrue(src.contains("0.94 * (0.195 * lin.r + 0.075 * lin.g + 0.73 * lin.b)"))
        assertTrue(src.contains("pow(max(m, vec3(0.0)), vec3(1.0 / 2.2))"))
        assertFalse(src.contains("pow(col, vec3(1.7))"))
        assertFalse(src.contains("col * 1.08"))
        // The old Pokefan531 matrix is gone from Prism's own
        // block (Dusk still uses it until its own commit —
        // the Dusk test pins it there, so scope this check).
        val prism = src.substringAfter("uMode == 2").substringBefore("uMode == 3")
        assertFalse(prism.contains("0.8944 * lin.r"))
        assertFalse(prism.contains("0.8989"))
        assertFalse(prism.contains("0.82 * c.r + 0.125 * c.g + 0.195 * c.b"))
    }

    @Test
    fun gammaLutDataIsTheMeasuredRamps() {
        // The LUTs are measured response ramps: row 0 is
        // SameBoy's CGB ramp (`Core/display.c`), row 1 was
        // SameBoy's AGB ramp and is now, alpha.36, Pokefan531's
        // April 2026 Gen 3 re-scan (Robert, 2026-12-05).
        // 32 entries each, one per 5-bit game value, 0 to
        // 255, strictly increasing. The GBC row changed in
        // the Prism commit and the GBA row in the Dusk
        // commit of the 2026-11-13 rebuild (Pokefan531's
        // older ramps were the palest model and Robert
        // rejected their look); the GBA row changed again
        // in alpha.36, to the new re-scan's numbers.
        val gbc = DisplayShaders.GAMMA_LUT_GBC
        val gba = DisplayShaders.GAMMA_LUT_GBA
        assertEquals(32, gbc.size)
        assertEquals(32, gba.size)
        assertEquals(0, gbc.first())
        assertEquals(255, gbc.last())
        assertEquals(0, gba.first())
        assertEquals(255, gba.last())
        assertTrue(gbc.zipWithNext().all { (a, b) -> b > a })
        assertTrue(gba.zipWithNext().all { (a, b) -> b > a })
        // Spot values, pinned so a typo in the table fails
        // loudly: GBC index 9 is 76 (Pokefan531 said 110 —
        // the known reference disagreement, light angle),
        // GBC index 16 is 161; GBA index 12 is 102, GBA
        // index 23 is 184, GBA index 24 is 193 (the old
        // SameBoy row said 78, 176, 185).
        assertEquals(76, gbc[9])
        assertEquals(161, gbc[16])
        assertEquals(102, gba[12])
        assertEquals(184, gba[23])
        assertEquals(193, gba[24])
        // The texture pixels: row 0 is the GBC ramp, row 1
        // the GBA ramp, 64 values in all.
        val pixels = DisplayShaders.gammaLutPixels()
        assertEquals(64, pixels.size)
        assertEquals(76, pixels[9])
        assertEquals(102, pixels[32 + 12])
        assertEquals(255, pixels[31])
        assertEquals(255, pixels[63])
    }

    @Test
    fun colourPassHasTheDuskMode() {
        val src = DisplayShaders.COLOUR_FRAGMENT
        // Dusk is mode 3, alpha.36 (Robert, 2026-12-05):
        // the 2026 colour profile — Pokefan531's April
        // 2026 Gen 3 re-scan ramp (the 32-entry LUT, row
        // 1), then the 2026 matrix in linear light
        // (x0.8915). It replaces SameBoy's AGB ramp + the
        // mGBA matrix the 2026-11-13 rebuild put here. No
        // power-law gamma, no extra gamma lift, no
        // saturation mix: the ramp already lifts the
        // shadows. The known look risk is stated in the
        // shader comment, not hidden: these are
        // Pokefan531's numbers, whose older set Robert
        // rejected as washed-out — the re-scan is new
        // numbers, and his device verdict is the gate.
        assertTrue(src.contains("uMode == 3"))
        assertTrue(src.contains("pow(ramp, vec3(2.2))"))
        // The 2026 matrix, executed rows, x0.8915 — scoped
        // to Dusk's own block, because Prism's block still
        // carries the mGBA matrix and a global check would
        // read the wrong block.
        val dusk = src.substringAfter("uMode == 3").substringBefore("gl_FragColor")
        assertTrue(dusk.contains("0.8915 * (0.8988 * lin.r + 0.2229 * lin.g - 0.1217 * lin.b)"))
        assertTrue(dusk.contains("0.8915 * (0.1163 * lin.r + 0.6217 * lin.g + 0.2620 * lin.b)"))
        assertTrue(dusk.contains("0.8915 * (0.1831 * lin.r + 0.2438 * lin.g + 0.5731 * lin.b)"))
        assertTrue(src.contains("pow(max(m, vec3(0.0)), vec3(1.0 / 2.2))"))
        // The output is clamped on both sides.
        assertTrue(src.contains("clamp(col, vec3(0.0), vec3(1.0))"))
        // The old SameBoy ramp + mGBA matrix is gone from
        // Dusk's block.
        assertFalse(dusk.contains("0.94 * (0.82 * lin.r + 0.24 * lin.g - 0.06 * lin.b)"))
        assertFalse(dusk.contains("0.94 * (0.125 * lin.r + 0.665 * lin.g + 0.21 * lin.b)"))
        assertFalse(dusk.contains("0.94 * (0.195 * lin.r + 0.075 * lin.g + 0.73 * lin.b)"))
        assertFalse(src.contains("pow(col, vec3(3.2))"))
        assertFalse(src.contains("pow(col, vec3(0.85))"))
        assertFalse(src.contains("mix(vec3(luma), col, 1.15)"))
        assertFalse(src.contains("0.82 * c.r + 0.125 * c.g + 0.195 * c.b"))
    }

    @Test
    fun colour2026NumbersAreTheMeasuredRescan() {
        // Alpha.36 — the 2026 profile as pure Kotlin
        // numbers: the lum factor and the matrix rows are
        // exactly Atomic's CONSTANTS_2026 (ColorProfile.kt),
        // and the oracle below runs the same maths. The
        // outputs are computed independently (an
        // out-of-tree Python port of the same formula), so
        // a typo in the constants or the ramp fails here
        // even if the shader text still looks right — and
        // the old Dusk numbers fail by construction (white
        // was 30 under the SameBoy ramp + mGBA matrix, not
        // 29; pure red's green was 12, not 11).
        assertEquals(0.8915f, DisplayShaders.COLOUR_2026_LUM)
        assertEquals(0.8988f, DisplayShaders.COLOUR_2026_MATRIX[0][0])
        assertEquals(0.2229f, DisplayShaders.COLOUR_2026_MATRIX[0][1])
        assertEquals(-0.1217f, DisplayShaders.COLOUR_2026_MATRIX[0][2])
        assertEquals(0.1163f, DisplayShaders.COLOUR_2026_MATRIX[1][0])
        assertEquals(0.6217f, DisplayShaders.COLOUR_2026_MATRIX[1][1])
        assertEquals(0.2620f, DisplayShaders.COLOUR_2026_MATRIX[1][2])
        assertEquals(0.1831f, DisplayShaders.COLOUR_2026_MATRIX[2][0])
        assertEquals(0.2438f, DisplayShaders.COLOUR_2026_MATRIX[2][1])
        assertEquals(0.5731f, DisplayShaders.COLOUR_2026_MATRIX[2][2])
        assertEquals(Triple(29, 29, 29), DisplayShaders.correctColour2026(31, 31, 31))
        assertEquals(Triple(15, 15, 15), DisplayShaders.correctColour2026(16, 16, 16))
        assertEquals(Triple(28, 11, 14), DisplayShaders.correctColour2026(31, 0, 0))
        assertEquals(Triple(0, 16, 23), DisplayShaders.correctColour2026(0, 0, 31))
        assertEquals(Triple(0, 0, 0), DisplayShaders.correctColour2026(0, 0, 0))
        assertEquals(Triple(7, 7, 7), DisplayShaders.correctColour2026(8, 8, 8))
    }

    @Test
    fun plainPassCarriesThe2026FoldForGba() {
        // Alpha.36 — the chain-off home of the 2026
        // profile: the plain program folds the same
        // numbers Dusk runs, behind the uColour2026 flag
        // the renderer sets only for the direct Bitmap
        // source on a GBA game. The fold runs first,
        // before the optics, like the colour pass runs
        // before the grid pass — and the pool still comes
        // after the optics.
        val src = DisplayShaders.PLAIN_FRAGMENT
        assertTrue(src.contains("uniform sampler2D uGammaLut"))
        assertTrue(src.contains("uniform float uColour2026"))
        assertTrue(src.contains("if (uColour2026 > 0.5)"))
        assertTrue(src.contains("0.8915 * (0.8988 * lin.r + 0.2229 * lin.g - 0.1217 * lin.b)"))
        assertTrue(src.contains("0.8915 * (0.1163 * lin.r + 0.6217 * lin.g + 0.2620 * lin.b)"))
        assertTrue(src.contains("0.8915 * (0.1831 * lin.r + 0.2438 * lin.g + 0.5731 * lin.b)"))
        val fold = src.indexOf("if (uColour2026 > 0.5)")
        val optics = src.indexOf("col *= uBrightness")
        assertTrue("the fold should run before the optics", fold >= 0 && optics > fold)
        val pool = src.indexOf("uWlIntensity * (wlFall")
        assertTrue("the pool should come after the optics", optics >= 0 && pool > optics)
    }

    @Test
    fun gridPassHasTheTftMode() {
        val src = DisplayShaders.GRID_FRAGMENT
        assertTrue(src.contains("uGridMode"))
        // TFT lines: dark where one native texel meets the
        // next, not dots.
        assertTrue(src.contains("uGridMode == 1"))
        assertTrue(src.contains("min(cell, 1.0 - cell)"))
        // And the dot-matrix mode is still there for Jade.
        assertTrue(src.contains("distance(cell, vec2(0.5))"))
    }

    @Test
    fun gridProfilesAreSubtleAtFullHeightSize() {
        // The 2026-11-13 rebuild (Robert's screenshots): the
        // old TFT line was a knife-edge — smoothstep(0.0,
        // 0.04), 0.08 of a cell, ~0.5 display px at 6.34x —
        // and it beat against the display pixels into a
        // lattice (5% of pixels ~5% dark on a flat white
        // field). The line is now a soft fall over the outer
        // quarter of the cell, and the strength fades with
        // the pixel's own brightness, so there is no grid at
        // all on a bright field. Jade's dot got the same
        // treatment: the same bright disc (r<=0.44) with a
        // fall twice as wide (0.68, 0.44), so the dots read
        // softer with less overall dulling.
        val src = DisplayShaders.GRID_FRAGMENT
        assertTrue(src.contains("smoothstep(0.68, 0.44, distance(cell, vec2(0.5)))"))
        assertTrue(src.contains("smoothstep(0.0, 0.25, min(d.x, d.y))"))
        assertTrue(src.contains("uGridStrength * (1.0 - luma)"))
        assertTrue(src.contains("dot(col, vec3(0.299, 0.587, 0.114))"))
        assertFalse(src.contains("smoothstep(0.56, 0.44,"))
        assertFalse(src.contains("smoothstep(0.0, 0.04,"))
        assertFalse(src.contains("smoothstep(0.0, 0.08,"))
    }

    @Test
    fun gridStrengthScalesDownWithDisplayScale() {
        // Base strength 0.08 (was 0.10, was a fixed 0.22),
        // full at 2x and below, tapering to half at 8x and
        // above — so the grid stays subtle as the game grows.
        // At Robert's sizes the effective peak is ~0.045
        // (6.34x) and ~0.053 (4.5x), and the brightness tie
        // takes it to zero on a bright field.
        assertEquals(0.08f, DisplayShaders.GRID_BASE_STRENGTH, 0.001f)
        assertEquals(0.08f, DisplayShaders.gridStrengthForScale(1.0f), 0.001f)
        assertEquals(0.08f, DisplayShaders.gridStrengthForScale(2.0f), 0.001f)
        assertEquals(0.0533f, DisplayShaders.gridStrengthForScale(4.5f), 0.001f)
        assertEquals(0.0506f, DisplayShaders.gridStrengthForScale(5.0f), 0.001f)
        assertEquals(0.04f, DisplayShaders.gridStrengthForScale(8.0f), 0.001f)
        assertEquals(0.04f, DisplayShaders.gridStrengthForScale(20.0f), 0.001f)
    }

    @Test
    fun gridPassHasTheScreenOpticsUniforms() {
        // The ambient light's brightness / contrast / gamma,
        // applied after the grid so the whole presented
        // picture sits under the room's light.
        val src = DisplayShaders.GRID_FRAGMENT
        assertTrue(src.contains("uBrightness"))
        assertTrue(src.contains("uContrast"))
        assertTrue(src.contains("uGamma"))
        assertTrue(src.contains("col *= uBrightness"))
        assertTrue(src.contains("(col - 0.5) * uContrast + 0.5"))
        assertTrue(src.contains("pow(max(col, vec3(0.0)), vec3(uGamma))"))
    }

    @Test
    fun gridPassHasTheWormLightPool() {
        // Worm Light realism: the lamp's pool, added AFTER
        // the optics lines so the room dim never cancels
        // the lamp. An elliptical warm-white pool, additive
        // — intensity 0 adds exactly 0.0, so the chains are
        // pixel-identical with the lamp off.
        val src = DisplayShaders.GRID_FRAGMENT
        assertTrue(src.contains("uWlCenter"))
        assertTrue(src.contains("uWlRadii"))
        assertTrue(src.contains("uWlRot"))
        assertTrue(src.contains("uWlIntensity"))
        assertTrue(src.contains("smoothstep(1.0, 0.0, wlE)"))
        assertTrue(src.contains("smoothstep(0.45, 0.0, wlE)"))
        assertTrue(src.contains("uWlIntensity * (wlFall * 0.14 + wlHot * 0.16)"))
        assertTrue(src.contains("vec3(1.0, 0.82, 0.55)"))
        assertTrue(src.contains("col = clamp(col, vec3(0.0), vec3(1.0))"))
        // The pool comes after the optics: the dim is
        // applied first, the lamp added on top of it.
        val optics = src.indexOf("pow(max(col, vec3(0.0)), vec3(uGamma))")
        val pool = src.indexOf("uWlIntensity * (wlFall")
        assertTrue("the pool should be added after the optics", optics >= 0 && pool > optics)
    }

    @Test
    fun plainPassHasTheWormLightPool() {
        // The lamp works with the chain off (clean) too:
        // the plain program carries the same pool add.
        val src = DisplayShaders.PLAIN_FRAGMENT
        assertTrue(src.contains("uWlCenter"))
        assertTrue(src.contains("uWlRadii"))
        assertTrue(src.contains("uWlRot"))
        assertTrue(src.contains("uWlIntensity"))
        assertTrue(src.contains("uWlIntensity * (wlFall * 0.14 + wlHot * 0.16)"))
        assertTrue(src.contains("vec3(1.0, 0.82, 0.55)"))
        assertTrue(src.contains("texture2D(uTex, vTex)"))
    }

    @Test
    fun plainPassHasTheScreenOpticsUniforms() {
        // Alpha.12 — the optics gap (Robert, 2026-11-15):
        // edge-without-grid and plain never had the room's
        // brightness / contrast / gamma — the final blit is
        // the plain program, which carried the Worm Light
        // pool but no optics uniforms. The plain final step
        // now applies the same three lines as the grid pass,
        // before the pool add, so the room dim never cancels
        // the lamp.
        val src = DisplayShaders.PLAIN_FRAGMENT
        assertTrue(src.contains("uBrightness"))
        assertTrue(src.contains("uContrast"))
        assertTrue(src.contains("uGamma"))
        assertTrue(src.contains("col *= uBrightness"))
        assertTrue(src.contains("(col - 0.5) * uContrast + 0.5"))
        assertTrue(src.contains("pow(max(col, vec3(0.0)), vec3(uGamma))"))
        assertTrue(src.contains("if (uGamma != 1.0)"))
        // The pool comes after the optics: the dim is
        // applied first, the lamp added on top of it.
        val optics = src.indexOf("pow(max(col, vec3(0.0)), vec3(uGamma))")
        val pool = src.indexOf("uWlIntensity * (wlFall")
        assertTrue("the pool should be added after the optics", optics >= 0 && pool > optics)
    }

    @Test
    fun plainFallbackIsABareSample() {
        val src = DisplayShaders.PLAIN_FRAGMENT
        assertTrue(src.contains("texture2D(uTex, vTex)"))
        assertFalse(src.contains("uMode"))
        assertFalse(src.contains("uGridStrength"))
        assertFalse(src.contains("uGridMode"))
    }

    @Test
    fun edgeFragmentHasTheRework() {
        // Edge smoothing, REWORKED 2026-11-14: HowlingDog's
        // dither-aware edge shader, rebuilt per-system for
        // these handhelds. The rework's shape is all in the
        // text: (1) multi-pattern dither — checkerboard,
        // stripes, Bayer 2x2 and the 4x4 local proxy — that
        // BLENDS to the average of its shades (the
        // ditherAvg, applied by patternEff), gated by the
        // 1px and text bypasses; (2) 1-pixel detail
        // preservation; (3) the text / UI bypass with a
        // per-system threshold (uTextAlign); (4) the 15-bit
        // snap-back for GBC / GBA only (uSnap15) — GB has
        // NO snap; (5) NO motion-adaptive (uMotion is gone:
        // frame history breaks the pure-function goal);
        // (6) grid-aligned — the pass runs at display size
        // (the fix for the 2026-11-14 no-op: at native size
        // every fragment sat at a texel centre and the
        // boundary weight was exactly 0), so fragments land
        // between texel centres (fract of vTex * uTexSize);
        // (7) NO subpixel branch (uSubpixel is gone: the
        // offset was 0.3333 of a texel, and the target phone
        // is pOLED); (8) per-system parameters as uniforms
        // (uDitherTol, uEdgeLo, uEdgeHi, uBlendMax,
        // uTextAlign, uSnap15); (9) Task 4 item 4: the
        // shade-distance guard on the dither flattening
        // (uDitherGuardHi, 0.7 for all systems — the
        // flattening only runs when the shades it would
        // average are close enough to be one intended grey).
        val src = DisplayShaders.EDGE_FRAGMENT
        assertTrue(src.contains("uTexSize"))
        assertTrue(src.contains("uDitherTol"))
        assertTrue(src.contains("uDitherGuardHi"))
        assertTrue(src.contains("uEdgeLo"))
        assertTrue(src.contains("uEdgeHi"))
        assertTrue(src.contains("uBlendMax"))
        assertTrue(src.contains("uSnap15"))
        assertTrue(src.contains("uTextAlign"))
        // Deleted in the rework: the motion factor, the GB
        // palette snap, the scanned palette uniforms, and
        // the subpixel branch.
        assertFalse(src.contains("uMotion"))
        assertFalse(src.contains("uSnapGb"))
        assertFalse(src.contains("uSubpixel"))
        assertFalse(src.contains("uPal0"))
        assertFalse(src.contains("uPal1"))
        assertFalse(src.contains("uPal2"))
        assertFalse(src.contains("uPal3"))
        // Dither: checkerboard (the diagonal must actually
        // match — the loose dDiag*3.0 rule false-fired on
        // Bayer 2x2), stripes (match along, differ across),
        // Bayer 2x2 (opposite neighbours match), Bayer 4x4
        // (non-monotonic steps in both axes, opposite sides
        // differ — the guard that keeps it from erasing
        // isolated 1px dots).
        assertTrue(src.contains("checker"))
        assertTrue(src.contains("stripeV"))
        assertTrue(src.contains("stripeH"))
        assertTrue(src.contains("bayer2"))
        assertTrue(src.contains("bayer4"))
        assertTrue(src.contains("float checker = step(dDiag, tol)"))
        assertTrue(src.contains("step(0.05, abs(lE - lW))"))
        assertTrue(src.contains("step(0.05, abs(lN - lS))"))
        // The dither blend: the average of the pattern's
        // shades, applied in pattern regions gated by the
        // 1px and text bypasses — and by the Task 4 item 4
        // shade-distance guard: only when the shades are
        // within 0.7 of each other (uDitherGuardHi), so a
        // high-contrast texture checkerboard stays sharp.
        assertTrue(src.contains("ditherAvg"))
        assertTrue(src.contains("float shadeDist;"))
        assertTrue(src.contains("float patternEff = pattern * (1.0 - isolated) * (1.0 - text) * step(shadeDist, uDitherGuardHi)"))
        assertTrue(src.contains("col = mix(col, ditherAvg, patternEff)"))
        // 1-pixel detail and text bypass (per-system threshold).
        // Fix 3: the ratio is evaluated over the 5x5 outer
        // ring, RAW luma (gx5 / gy5) — the 3x3 ratio fired on
        // staircase steps and defeated the blend on every
        // real diagonal (Robert's device photos, 2026-11-14).
        assertTrue(src.contains("isolated"))
        assertTrue(src.contains("float text = step(0.5, lMax - lMin) * axisAligned"))
        assertTrue(src.contains("uTextAlign * max(abs(gx5), abs(gy5))"))
        assertTrue(src.contains("float gx5 = (rE2 + rNE2 + rSE2) - (rW2 + rNW2 + rSW2)"))
        assertTrue(src.contains("float gy5 = (rN2 + rN2E + rN2W) - (rS2 + rS2E + rS2W)"))
        assertFalse(src.contains("uTextAlign * max(abs(gx), abs(gy))"))
        // Directional blend along the edge, weight growing
        // toward the texel boundary — and no motion factor.
        // Task 4 item 1: the edge blend takes the gated
        // bypass (textGated), while patternEff above keeps
        // the ungated text — the gate must not un-bypass
        // glyphs for a replacement (the dither average).
        // Task 4 item 2: the (1.0 - pattern) factor is GONE
        // from w — it killed the blend inside or next to any
        // dither field, and the dither flattening
        // (patternEff) already handles patterned texels, so
        // the factor only ever removed blending. The sim's
        // A/B (sim5.py C21) proves the deletion: strongest
        // edge widths identical with/without it (SML2 map
        // 27px, TD6 car 19px), flat-field changed>0.08 = 0
        // either way.
        assertTrue(src.contains("fract(vTex * uTexSize)"))
        assertTrue(src.contains("float textGated = text * gate"))
        assertTrue(src.contains("float gate = max(step(gateScale, abs(lF2 - l0r)), step(gateScale, abs(lB2 - l0r)))"))
        assertTrue(src.contains("float w = edge * wAlong * (1.0 - isolated) * (1.0 - textGated) * (1.0 - corner)"))
        assertFalse(src.contains("(1.0 - pattern)"))
        assertFalse(src.contains("(1.0 - text) * (1.0 - corner)"))
        assertFalse(src.contains("uMotion"))
        // 15-bit snap-back, GBC / GBA only, gated on
        // uSnap15 — and only a blend or a pattern is ever
        // snapped (w == 0 and patternEff == 0 keeps its own
        // colour).
        assertTrue(src.contains("floor(col * 31.0 + 0.5) / 31.0"))
        assertTrue(src.contains("if (uSnap15 > 0.5)"))
        assertTrue(src.contains("col = mix(c0, snapped, max(step(0.001, distance(col, c0)), patternEff))"))
        // The corner test survives from HowlingDog.
        assertTrue(src.contains("float corner = step(distance(cNW, cSE), 0.1)"))
    }

    @Test
    fun edgeFragmentReadsTheColourPassAndTheRawFrame() {
        // Performance fix 7 (2026-11-14): the colour-fold
        // moved OUT of the edge pass into its own native-size
        // pass (the colour program — see
        // DisplayRenderer.drawEdge), so the edge shader reads
        // the already-corrected colours with plain taps, and
        // the 5x5 ring, the stroke-gate taps and the centre
        // reference still read the RAW frame (uRawTex).
        // The fold itself lives in COLOUR_FRAGMENT with the
        // same pins (mode 0 Jade FSTN, mode 1 pass-through,
        // modes 2 / 3 the SameBoy ramp + mGBA matrix x0.94),
        // and the renderer sets uMode from the system there.
        val src = DisplayShaders.EDGE_FRAGMENT
        // No fold in this pass any more.
        assertFalse(src.contains("colourCorrect"))
        assertFalse(src.contains("uGammaLut"))
        assertFalse(src.contains("uniform int uMode"))
        assertFalse(src.contains("uGammaRow"))
        // Two textures: the corrected colours (uTex) and the
        // raw frame (uRawTex).
        assertTrue(src.contains("uniform sampler2D uTex"))
        assertTrue(src.contains("uniform sampler2D uRawTex"))
        // The nine 3x3 samples are plain taps on the
        // corrected texture.
        assertTrue(src.contains("vec3 c0 = texture2D(uTex, vTex).rgb"))
        assertTrue(src.contains("vec3 cN = texture2D(uTex, vTex + vec2(0.0, texel.y)).rgb"))
        assertTrue(src.contains("vec3 cS = texture2D(uTex, vTex - vec2(0.0, texel.y)).rgb"))
        assertTrue(src.contains("vec3 cE = texture2D(uTex, vTex + vec2(texel.x, 0.0)).rgb"))
        assertTrue(src.contains("vec3 cW = texture2D(uTex, vTex - vec2(texel.x, 0.0)).rgb"))
        assertTrue(src.contains("vec3 cNE = texture2D(uTex, vTex + vec2(texel.x, texel.y)).rgb"))
        assertTrue(src.contains("vec3 cNW = texture2D(uTex, vTex + vec2(-texel.x, texel.y)).rgb"))
        assertTrue(src.contains("vec3 cSE = texture2D(uTex, vTex + vec2(texel.x, -texel.y)).rgb"))
        assertTrue(src.contains("vec3 cSW = texture2D(uTex, vTex + vec2(-texel.x, -texel.y)).rgb"))
        // The ring (12), the centre reference (1) and the
        // stroke-gate taps (4) read the raw frame — 17 in
        // all. The counts pin the split: a tap on the wrong
        // texture moves a count.
        assertEquals(9, countOccurrences(src, "texture2D(uTex,"))
        assertEquals(17, countOccurrences(src, "texture2D(uRawTex,"))
        // And the fold's pins are still in the colour pass.
        val colour = DisplayShaders.COLOUR_FRAGMENT
        assertTrue(colour.contains("uniform sampler2D uGammaLut"))
        assertTrue(colour.contains("uniform int uMode"))
        assertTrue(colour.contains("uniform float uGammaRow"))
        assertTrue(colour.contains("vec3 s0 = vec3(0.094, 0.161, 0.129)"))
        assertTrue(colour.contains("vec3 s3 = vec3(0.647, 0.710, 0.647)"))
        assertTrue(colour.contains("texture2D(uGammaLut, vec2((ri + 0.5) / 32.0, vr)).r"))
        assertTrue(colour.contains("0.94 * (0.82 * lin.r + 0.24 * lin.g - 0.06 * lin.b)"))
        assertTrue(colour.contains("0.94 * (0.125 * lin.r + 0.665 * lin.g + 0.21 * lin.b)"))
        assertTrue(colour.contains("0.94 * (0.195 * lin.r + 0.075 * lin.g + 0.73 * lin.b)"))
    }

    private fun countOccurrences(haystack: String, needle: String): Int {
        var count = 0
        var from = 0
        while (true) {
            val at = haystack.indexOf(needle, from)
            if (at < 0) return count
            count++
            from = at + needle.length
        }
    }

    @Test
    fun plainPassHasTheWlFlipUniform() {
        // Phase 9 — the edge pass's blit runs the plain
        // program on the pass-1 framebuffer, where V is
        // flipped: the pool centre's y flips with it (the
        // same flip the grid pass does inline). The direct
        // Bitmap path is unchanged (uWlFlip 0).
        val src = DisplayShaders.PLAIN_FRAGMENT
        assertTrue(src.contains("uWlFlip"))
        assertTrue(src.contains("mix(uWlCenter.y, 1.0 - uWlCenter.y, uWlFlip)"))
    }

    @Test
    fun reconA1ClassifiesThe3x3AndOutputsThePatternMap() {
        // Task 6 — Pass A, first half: the 3x3 detectors
        // run on the colour-corrected samples (the fold
        // copied from the colour pass), and the pass outputs
        // the corrected centre colour with the pattern flag
        // in alpha — the map A2 reads back as the field.
        val src = DisplayShaders.RECON_A1_FRAGMENT
        assertTrue(src.contains("vec3 colourCorrect(vec3 col)"))
        assertTrue(src.contains("if (uMode == 2 || uMode == 3)"))
        assertTrue(src.contains("0.94 * (0.82 * lin.r + 0.24 * lin.g - 0.06 * lin.b)"))
        assertTrue(src.contains("0.94 * (0.125 * lin.r + 0.665 * lin.g + 0.21 * lin.b)"))
        assertTrue(src.contains("0.94 * (0.195 * lin.r + 0.075 * lin.g + 0.73 * lin.b)"))
        // Alpha.36 — mode 3 (Dusk / GBA) splits off inside
        // the shared branch and takes the 2026 matrix;
        // mode 2 (Prism / GBC) keeps the mGBA matrix above.
        assertTrue(src.contains("if (uMode == 2)"))
        assertTrue(src.contains("0.8915 * (0.8988 * lin.r + 0.2229 * lin.g - 0.1217 * lin.b)"))
        assertTrue(src.contains("0.8915 * (0.1163 * lin.r + 0.6217 * lin.g + 0.2620 * lin.b)"))
        assertTrue(src.contains("0.8915 * (0.1831 * lin.r + 0.2438 * lin.g + 0.5731 * lin.b)"))
        assertTrue(src.contains("float checker = step(dDiag, tol)"))
        assertTrue(src.contains("stripeV"))
        assertTrue(src.contains("stripeH"))
        assertTrue(src.contains("bayer2"))
        assertTrue(src.contains("bayer4"))
        assertTrue(src.contains("float pattern = max(max(checker, max(stripeV, stripeH)), max(bayer2, bayer4))"))
        assertTrue(src.contains("gl_FragColor = vec4(c0, pattern)"))
        // A1 does not classify and does not collapse — that
        // is A2's job (the field needs the pattern map, not
        // one texel's detectors).
        assertFalse(src.contains("float cls"))
        assertFalse(src.contains("float field"))
        assertFalse(src.contains("mean5"))
    }

    @Test
    fun reconA2BuildsTheFieldClassAndCollapse() {
        // Task 6 — Pass A, second half: the 5x5 field (the
        // pattern map averaged over the window) and the 5x5
        // mean of the corrected colours, the class priority
        // (edge, then dither, then text, then the field
        // guard, then 1px), and the
        // collapse — the field mean where the field test
        // passes, else the 3x3 dither average where a
        // pattern texel passes the guard. The collapse is
        // gated by the UNGATED text bypass and the 1px test
        // (a glyph texel that happens to look like a pattern
        // texel keeps its own colour), and the class is
        // written as cls / 4.0 in alpha.
        val src = DisplayShaders.RECON_A2_FRAGMENT
        assertTrue(src.contains("uniform sampler2D uRawTex"))
        assertTrue(src.contains("field /= 25.0"))
        assertTrue(src.contains("mean5 /= 25.0"))
        assertTrue(src.contains("float fieldOk = step(0.6, field) * guard * (1.0 - noCollapse)"))
        assertTrue(src.contains("float patOk = step(0.5, pattern) * guard * (1.0 - noCollapse)"))
        // Task 5, R5 — the class guard: a texel inside a
        // dither field (field >= 0.3) is dither, not text,
        // even when the text test fires on it; and a texel
        // that IS a pattern texel is never protected by the
        // text test from the collapse (a glyph stroke texel
        // has pattern ≈ 0, so it keeps its protection).
        // Field-only for the class: a thin line's own
        // texels are pattern texels but sit outside any
        // field (the 1px outline's field peaks at 0.24),
        // so they stay TEXT.
        assertTrue(src.contains("float noCollapse = max(text * (1.0 - step(0.5, pattern)), isolated)"))
        assertTrue(src.contains("if (pattern > 0.5 || field >= 0.3) cls = 2.0"))
        assertTrue(src.contains("if (text > 0.5) cls = 3.0"))
        assertTrue(src.contains("if (field >= 0.3) cls = 2.0"))
        assertTrue(src.indexOf("if (text > 0.5) cls = 3.0") < src.indexOf("if (field >= 0.3) cls = 2.0"))
        assertTrue(src.contains("if (isolated > 0.5) cls = 4.0"))
        assertTrue(src.contains("gl_FragColor = vec4(rgb, cls / 4.0)"))
        // The text test is the 5x5 outer-ring ratio on RAW
        // luma, as in the edge pass — and UNGATED here: the
        // stroke-length gate belongs to the edge blend,
        // which Pass B replaces.
        assertTrue(src.contains("float gx5 = (rE2 + rNE2 + rSE2) - (rW2 + rNW2 + rSW2)"))
        assertTrue(src.contains("float text = step(0.5, lMax - lMin) * axisAligned"))
        assertFalse(src.contains("textGated"))
        assertFalse(src.contains("gateScale"))
        // The stroke-width text test (Task 5 — GB only):
        // a thick uniform run along the normal marks a
        // glyph texel as text, so a large glyph's diagonal
        // edges are never line-reconstructed. Gated by the
        // uTextStroke uniform (GB on, GBC/GBA off until
        // the perfection pass). The run is the TOTAL
        // contiguous run through the centre along the
        // dominant axis (the sim's "total" form, cap 16),
        // aligned with sim10.py: it must terminate on
        // BOTH sides within the cap, and its total length
        // must be 3..15 texels — a glyph stroke is 3–15
        // wide, so a flat run longer than 15 is not a
        // stroke (Task 5, SW4b — the V-Rally car wheel).
        assertTrue(src.contains("uniform float uTextStroke"))
        assertTrue(src.contains("for (int k = 1; k <= 16; k++)"))
        assertTrue(src.contains("vec2 swDir = abs(gx5) > abs(gy5) ? vec2(texel.x, 0.0) : vec2(0.0, texel.y)"))
        assertTrue(src.contains("runP += step(swHiP - swLoP, tolStroke)"))
        assertTrue(src.contains("runM += step(swHiM - swLoM, tolStroke)"))
        assertTrue(src.contains("float termP = step(runP, 15.0)"))
        assertTrue(src.contains("float termM = step(runM, 15.0)"))
        assertTrue(src.contains("float total = runP + runM + 1.0"))
        assertTrue(src.contains("float stroke = termP * termM * step(3.0, total) * step(total, 15.0) * step(0.5, lMax - lMin)"))
        assertTrue(src.contains("text = max(text, stroke * uTextStroke)"))
        // Task 5, SW4b — the run is gradient-aware: each
        // step counts only while the whole run's luma band
        // (centre plus steps so far) stays within
        // tolStroke. A solid stroke is flat, so it still
        // runs; a shaded body drifts out of the band. The
        // per-step |luma − centre| masks are gone, and the
        // old max-form run (runX/runY, 3 steps) is gone.
        assertFalse(src.contains("float mE1 = step(abs(rE1 - r0), tolStroke)"))
        assertFalse(src.contains("float mS3 = step(abs(rS3 - r0), tolStroke)"))
        assertFalse(src.contains("float runX = max(bE1"))
        assertFalse(src.contains("float run = abs(gx5) >= abs(gy5) ? runX : runY"))
        assertFalse(src.contains("float bE1 = step(max(r0, rE1)"))
        // The shade-distance guard (Task 4 item 4, 0.7 for
        // all systems) gates the collapse.
        assertTrue(src.contains("float shadeDist;"))
        assertTrue(src.contains("float guard = step(shadeDist, uDitherGuardHi)"))
        // R8 (2026-11-15): the collapse fires ONLY where the
        // final class is DITHER. A text+pattern texel (the
        // Task 5 pattern exemption zeroes noCollapse for
        // it) used to collapse to the dither mean — a
        // half-step value — while keeping class TEXT, and
        // Pass B's snap only fires when the colour moved or
        // the class is DITHER, so the mean passed through
        // off-grid (V-Rally: 3,505 pixels, max dist
        // 0.01612). A TEXT texel keeps its own colour now.
        assertTrue(src.contains("if (fieldOk > 0.5 && cls == 2.0)"))
        assertTrue(src.contains("} else if (patOk > 0.5 && cls == 2.0) {"))
        assertFalse(src.contains("if (fieldOk > 0.5) {"))
        assertFalse(src.contains("} else if (patOk > 0.5) {"))
    }

    @Test
    fun reconBReconstructsTheLineFromTheSobelAndInterval() {
        // Task 6 — Pass B: the 5x5 Sobel gradient gives the
        // edge angle (the 6-direction vote was designed,
        // built in the sim and DISPROVEN there — errors
        // 13.3 / 90.0 / 39.9 degrees — so it is not here),
        // the side colours come from the profile ends, the
        // offset from a 2D interval fit, and the output is
        // a 1-display-px transition centred on the line.
        // Only edge-class texels are reconstructed; the
        // 15-bit snap follows the edge pass's rule (snap
        // only when the colour actually moved, including a
        // dither texel). The Worm Light pool rides on this
        // pass (it draws to the screen); there are no
        // optics here, following the edge precedent.
        val src = DisplayShaders.RECON_B_FRAGMENT
        assertTrue(src.contains("float sobW(int i)"))
        assertTrue(src.contains("gx += sobW(j) * float(i - 2) * l"))
        assertTrue(src.contains("gy += float(j - 2) * sobW(i) * l"))
        assertFalse(src.contains("vote"))
        assertTrue(src.contains("float corner = step(distance(cNW, cSE), 0.1)"))
        assertTrue(src.contains("vec2 offA = vec2(floor(-2.0 * nx + 0.5), floor(-2.0 * ny + 0.5))"))
        assertTrue(src.contains("vec2 offB = vec2(floor(2.0 * nx + 0.5), floor(2.0 * ny + 0.5))"))
        assertTrue(src.contains("float dLow = -100.0"))
        assertTrue(src.contains("float dHigh = 100.0"))
        assertTrue(src.contains("if (dA < 0.15 && dA < dB && okCls > 0.5) { dLow = max(dLow, sv); nDark += 1.0; }"))
        assertTrue(src.contains("if (dB < 0.15 && dB < dA && okCls > 0.5) { dHigh = min(dHigh, sv); nLight += 1.0; }"))
        // Task 5, R4 — the interval-fit fallback: the fit
        // needs >= 3 supporting texels per side, else the
        // texel falls back to nearest, exactly like a
        // missing interval.
        assertTrue(src.contains("float nDark = 0.0"))
        assertTrue(src.contains("float nLight = 0.0"))
        assertTrue(src.contains("nDark >= 3.0 && nLight >= 3.0"))
        assertTrue(src.contains("float mixw = smoothstep(-0.5, 0.5, sPx)"))
        assertTrue(src.contains("if (cls0 == 1.0 && okInterval > 0.5"))
        assertTrue(src.contains("float moved = max(step(0.001, distance(outCol, c0)), step(abs(cls0 - 2.0), 0.5))"))
        assertTrue(src.contains("uWlCenter"))
        assertTrue(src.contains("uWlIntensity * (wlFall * 0.14 + wlHot * 0.16)"))
        assertFalse(src.contains("uBrightness"))
        assertFalse(src.contains("uGamma"))
        // The class channel is decoded from alpha.
        assertTrue(src.contains("float cls0 = floor(c0v.a * 4.0 + 0.5)"))
    }

    @Test
    fun noCurvatureOrCrtGeometryAnywhere() {
        // Every handheld LCD here is flat. If a curve ever
        // creeps into a chain, this fails first.
        val all = DisplayShaders.VERTEX +
            DisplayShaders.COLOUR_FRAGMENT +
            DisplayShaders.GRID_FRAGMENT +
            DisplayShaders.EDGE_FRAGMENT +
            DisplayShaders.PLAIN_FRAGMENT +
            DisplayShaders.RECON_A1_FRAGMENT +
            DisplayShaders.RECON_A2_FRAGMENT +
            DisplayShaders.RECON_B_FRAGMENT
        val lower = all.lowercase()
        for (word in listOf("curve", "barrel", "pincushion", "distort", "scanline", "grille", "vignette")) {
            assertFalse("shader source must not contain '$word'", lower.contains(word))
        }
    }

    @Test
    fun gridPassSkipsGammaPowAtNeutralGamma() {
        // Performance fix 8 — the gamma pow ran on every
        // fragment even at the neutral 1.0; it is branched
        // on the uniform now (the pow itself is unchanged).
        val src = DisplayShaders.GRID_FRAGMENT
        assertTrue(src.contains("if (uGamma != 1.0)"))
        assertTrue(src.contains("col = pow(max(col, vec3(0.0)), vec3(uGamma));"))
    }

    @Test
    fun gridAndPlainPassesSkipPoolMathAtZeroIntensity() {
        // Performance fix 8 — the Worm Light pool math ran
        // per fragment even at intensity 0, where it adds
        // exactly 0.0; both passes branch on it now, with
        // the clamp outside the branch (the optics lines
        // above can still push col out of range with the
        // lamp off).
        for (src in listOf(DisplayShaders.GRID_FRAGMENT, DisplayShaders.PLAIN_FRAGMENT)) {
            assertTrue(src.contains("if (uWlIntensity > 0.0)"))
            assertTrue(src.contains("col = clamp(col, vec3(0.0), vec3(1.0));"))
        }
    }
}
