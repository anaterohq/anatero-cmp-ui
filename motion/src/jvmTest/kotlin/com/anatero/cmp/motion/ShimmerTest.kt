package com.anatero.cmp.motion

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The shimmer's band: one band across every shape under a host, moving from the start edge to the end edge, and still
 * when the person asked for less motion.
 */
@OptIn(ExperimentalTestApi::class)
class ShimmerTest {
    private val Panel = Color.White
    private val Colors = ShimmerColors(base = Color(0x174B2E2A), shine = Color(0x0A4B2E2A))

    @Test
    fun oneBandCrossesNeighbouringShapesWithoutABreak() = runComposeUiTest {
        mainClock.autoAdvance = false
        setContent { TwoShapes() }
        mainClock.advanceTimeBy(560)
        val row = capture()
        val middle = row.size / 2
        assertTrue(row.any { it > row.min() + 6 }, "the band shows: some pixels are lighter than the plain shape")
        // The left shape's last column and the right shape's first one show the same piece of light.
        assertTrue(abs(row[middle - 1] - row[middle]) <= 3, "no break where one shape meets the next: ${row[middle - 1]} vs ${row[middle]}")
    }

    @Test
    fun theBandMovesFromTheStartEdgeToTheEndEdge() = runComposeUiTest {
        mainClock.autoAdvance = false
        setContent { TwoShapes() }
        mainClock.advanceTimeBy(400)
        val before = brightest(capture())
        mainClock.advanceTimeBy(160)
        val after = brightest(capture())
        assertTrue(after > before, "left to right: the light was at $before, then at $after")
    }

    @Test
    fun inArabicAndHebrewTheBandMovesRightToLeft() = runComposeUiTest {
        mainClock.autoAdvance = false
        setContent { CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { TwoShapes() } }
        mainClock.advanceTimeBy(400)
        val before = brightest(capture())
        mainClock.advanceTimeBy(160)
        val after = brightest(capture())
        assertTrue(after < before, "right to left: the light was at $before, then at $after")
    }

    @Test
    fun withReduceMotionTheShapesStandStillInTheSkeletonColour() = runComposeUiTest {
        mainClock.autoAdvance = false
        setContent { TwoShapes(reduceMotion = true) }
        mainClock.advanceTimeBy(400)
        val first = pixels()
        mainClock.advanceTimeBy(500)
        val later = pixels()
        val still = Colors.base.compositeOver(Panel)
        assertNear(still, first[10, 10])
        assertNear(still, first[first.width / 2, first.height / 2])
        assertEquals(first.buffer.toList(), later.buffer.toList(), "nothing moves")
    }

    @Test
    fun aShapeOutsideAHostIsPlain() = runComposeUiTest {
        mainClock.autoAdvance = false
        setContent {
            CompositionLocalProvider(LocalShimmerColors provides Colors) {
                Box(Modifier.size(200.dp, 40.dp).testTag("host").background(Panel).shimmer())
            }
        }
        mainClock.advanceTimeBy(400)
        val map = pixels()
        assertNear(Colors.base.compositeOver(Panel), map[100, 20])
    }

    /** Two shapes side by side, each half of one 600 wide host. */
    @Composable
    private fun TwoShapes(reduceMotion: Boolean = false) {
        CompositionLocalProvider(LocalShimmerColors provides Colors, LocalReduceMotion provides reduceMotion) {
            ShimmerHost(Modifier.size(600.dp, 40.dp).testTag("host").background(Panel)) {
                Row {
                    Box(Modifier.width(300.dp).fillMaxHeight().shimmer())
                    Box(Modifier.width(300.dp).fillMaxHeight().shimmer())
                }
            }
        }
    }

    private fun ComposeUiTest.pixels(): PixelMap = onNodeWithTag("host").captureToImage().toPixelMap()

    /** How light each column is, along the host's middle line. */
    private fun ComposeUiTest.capture(): List<Int> {
        val map = pixels()
        return (0 until map.width).map { x -> map[x, map.height / 2].light() }
    }

    private fun brightest(row: List<Int>) = row.indices.maxBy { row[it] }

    private fun Color.light() = ((red + green + blue) * 255).toInt()

    /** The same colour, give or take a step of rounding where the veil was blended in. */
    private fun assertNear(expected: Color, actual: Color) {
        val far = listOf(expected.red - actual.red, expected.green - actual.green, expected.blue - actual.blue).maxOf { abs(it) }
        assertTrue(far <= 2f / 255, "expected $expected, was $actual")
    }
}
