package com.anatero.cmp.fluid

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The same layouts in a right-to-left language, where the start pane sits on the right. */
@OptIn(ExperimentalTestApi::class)
class RightToLeftTest {

    private val shrinking = listOf(
        1000, 999, 997, 993, 986, 976, 963, 944, 921, 891, 855, 812, 761, 701, 633, 564, 536, 512, 492, 475, 461, 449,
        440, 432, 426, 421, 417, 414, 413, 412,
    )

    private fun ComposeUiTest.pane(tag: String): DpRect = onNodeWithTag(tag).getUnclippedBoundsInRoot()

    private fun ComposeUiTest.showSplit(width: MutableState<Dp>) = setContent {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(Modifier.width(width.value)) {
                FluidSplit(
                    splitFrom = 900.dp, spacing = 16.dp, modifier = Modifier.fillMaxWidth(),
                    start = { Box(Modifier.fillMaxWidth().height(100.dp).testTag("start")) },
                    end = { Box(Modifier.fillMaxWidth().height(50.dp).testTag("end")) },
                )
            }
        }
    }

    private fun ComposeUiTest.resizeThrough(widths: List<Int>, settle: Int = 60): List<Triple<Int, DpRect, DpRect>> {
        val width = mutableStateOf(widths.first().dp)
        showSplit(width)
        mainClock.autoAdvance = false
        return (widths.drop(1) + List(settle) { widths.last() }).map { next ->
            width.value = next.dp
            mainClock.advanceTimeByFrame()
            Triple(next, pane("start"), pane("end"))
        }
    }

    @Test
    fun theStartPaneSitsOnTheRight() = runComposeUiTest {
        showSplit(mutableStateOf(1000.dp))
        assertEquals(DpRect(508.dp, 0.dp, 1000.dp, 100.dp), pane("start"))
        assertEquals(DpRect(0.dp, 0.dp, 492.dp, 50.dp), pane("end"))
    }

    @Test
    fun crossingTheLimitGlidesTheStartPaneLeft() = runComposeUiTest {
        val width = mutableStateOf(1000.dp)
        showSplit(width)

        mainClock.autoAdvance = false
        width.value = 600.dp
        repeat(6) { mainClock.advanceTimeByFrame() }
        val midway = pane("start")
        assertTrue(midway.left > 0.dp && midway.left < 508.dp, "start pane should be on its way left, was at ${midway.left}")
        assertTrue(midway.right <= 600.dp, "start pane reached ${midway.right} in a window 600 wide")

        mainClock.advanceTimeBy(2_000)
        assertEquals(DpRect(0.dp, 0.dp, 600.dp, 100.dp), pane("start"))
        assertEquals(DpRect(0.dp, 116.dp, 600.dp, 166.dp), pane("end"))
    }

    @Test
    fun aPaneNeverReachesPastAShrinkingWindow() = runComposeUiTest {
        val frames = resizeThrough(shrinking)
        frames.forEach { (width, start, end) ->
            assertTrue(start.right <= width.dp, "start pane reached ${start.right} in a window $width wide")
            assertTrue(end.right <= width.dp, "end pane reached ${end.right} in a window $width wide")
            assertTrue(start.left >= 0.dp && end.left >= 0.dp, "a pane left the window at $width")
        }
        val (_, start, end) = frames.last()
        assertEquals(DpRect(0.dp, 0.dp, 412.dp, 100.dp), start)
        assertEquals(DpRect(0.dp, 116.dp, 412.dp, 166.dp), end)
    }

    @Test
    fun aPaneFollowsAGrowingWindowBackToSideBySide() = runComposeUiTest {
        val frames = resizeThrough(shrinking.reversed())
        frames.forEach { (width, start, end) ->
            assertTrue(start.right <= width.dp && end.right <= width.dp, "a pane reached past a window $width wide")
            assertTrue(start.left >= 0.dp && end.left >= 0.dp, "a pane left the window at $width")
        }
        val (_, start, end) = frames.last()
        assertEquals(DpRect(508.dp, 0.dp, 1000.dp, 100.dp), start)
        assertEquals(DpRect(0.dp, 0.dp, 492.dp, 50.dp), end)
    }

    @Test
    fun gridCellsGlideToTheirMirroredPlaces() = runComposeUiTest {
        val width = mutableStateOf(812.dp)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Box(Modifier.width(width.value)) {
                    FluidGrid(listOf(0, 1, 2, 3), key = { it }, columns = { if (it < 560.dp) 2 else 4 }, spacing = 12.dp) { i ->
                        Box(Modifier.height(40.dp).testTag("cell$i"))
                    }
                }
            }
        }
        assertEquals(DpRect(206.dp, 0.dp, 400.dp, 40.dp), pane("cell2"))

        mainClock.autoAdvance = false
        width.value = 412.dp
        val frames = (1..90).map { mainClock.advanceTimeByFrame(); pane("cell2") }
        frames.forEach { assertTrue(it.left >= 0.dp && it.right <= 412.dp, "third cell left the window at $it") }
        assertEquals(DpRect(212.dp, 52.dp, 412.dp, 92.dp), frames.last())
    }
}
