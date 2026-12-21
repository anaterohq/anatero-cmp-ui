package com.anatero.cmp.motion

import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BeamConfigurationTest {
    private fun assertNear(expected: Float, actual: Float, tolerance: Float) =
        assertTrue(abs(expected - actual) <= tolerance, "expected $expected, got $actual")

    @Test
    fun singleColorPaletteFadesInAndOut() {
        val palette = singleColorBeam(Color.Red)
        assertEquals(3, palette.size)
        assertNear(0.3f, palette[0].alpha, 0.01f)
        assertNear(1f, palette[1].alpha, 0.001f)
        assertNear(0.3f, palette[2].alpha, 0.01f)
    }

    @Test
    fun longPalettesAreThinnedAndKeepTheirEnds() {
        val colors = List(20) { Color(it / 20f, 0f, 0f) }
        val fit = fitPalette(colors)
        assertEquals(MAX_BEAM_COLORS, fit.size)
        assertEquals(colors.first(), fit.first())
        assertEquals(colors.last(), fit.last())
    }

    @Test
    fun emptyPaletteFallsBackToWhite() {
        assertEquals(listOf(Color.White), fitPalette(emptyList()))
    }

    @Test
    fun packedPaletteIsPaddedForTheShader() {
        val packed = packPalette(neonBeam)
        assertEquals(neonBeam.size, packed.count)
        assertEquals(MAX_BEAM_COLORS * 4, packed.data.size)
    }

    @Test
    fun capsuleAndCircleUseAHugeRadiusThatTheShaderClamps() {
        assertTrue(BeamShape.capsule.cornerRadius > 1000f)
        assertTrue(BeamShape.circle.cornerRadius > 1000f)
        assertNear(26f, BeamShape.rounded(26).cornerRadius, 0.001f)
    }

    @Test
    fun directionsMapToOppositeShaderSigns() {
        assertEquals(1f, BeamDirection.LeftToRight.shaderValue)
        assertEquals(-1f, BeamDirection.RightToLeft.shaderValue)
    }
}
