package com.anatero.cmp.fluid

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A window that changes size on every frame while a layout crosses its limit, as a preview does when it becomes another device. */
@OptIn(ExperimentalTestApi::class)
class MovingWindowTest {

    private val shrinking = listOf(
        1000, 999, 997, 993, 986, 976, 963, 944, 921, 891, 855, 812, 761, 701, 633, 564, 536, 512, 492, 475, 461, 449,
        440, 432, 426, 421, 417, 414, 413, 412,
    )

    private fun ComposeUiTest.pane(tag: String): DpRect = onNodeWithTag(tag).getUnclippedBoundsInRoot()

    private fun ComposeUiTest.resizeThrough(widths: List<Int>, settle: Int = 60): List<Triple<Int, DpRect, DpRect>> {
        val width = mutableStateOf(widths.first().dp)
        setContent {
            Box(Modifier.width(width.value)) {
                FluidSplit(
                    splitFrom = 900.dp, spacing = 16.dp, modifier = Modifier.fillMaxWidth(),
                    start = { Box(Modifier.fillMaxWidth().height(100.dp).testTag("start")) },
                    end = { Box(Modifier.fillMaxWidth().height(50.dp).testTag("end")) },
                )
            }
        }
        mainClock.autoAdvance = false
        return (widths.drop(1) + List(settle) { widths.last() }).map { next ->
            width.value = next.dp
            mainClock.advanceTimeByFrame()
            Triple(next, pane("start"), pane("end"))
        }
    }

    @Test
    fun aPaneNeverReachesPastAShrinkingWindow() = runComposeUiTest {
        val frames = resizeThrough(shrinking)
        frames.forEach { (width, start, end) ->
            assertTrue(start.right <= width.dp, "start pane reached ${start.right} in a window $width wide")
            assertTrue(end.right <= width.dp, "end pane reached ${end.right} in a window $width wide")
            assertTrue(start.left >= 0.dp && end.left >= 0.dp, "a pane left the window at $width")
        }
    }

    @Test
    fun aPaneGrowsIntoItsNewPlaceWithoutTurningBack() = runComposeUiTest {
        val frames = resizeThrough(shrinking)
        val crossed = frames.indexOfFirst { it.first < 900 }
        val shares = frames.drop(crossed).map { (width, start, _) -> (start.right - start.left).value / width }
        shares.zipWithNext().forEach { (before, after) ->
            assertTrue(after >= before - 0.01f, "start pane's share of the window went back from $before to $after: $shares")
        }
        assertEquals(1f, shares.last())
    }

    @Test
    fun thePanesLandWhereAStillWindowPutsThem() = runComposeUiTest {
        val (_, start, end) = resizeThrough(shrinking).last()
        assertEquals(DpRect(0.dp, 0.dp, 412.dp, 100.dp), start)
        assertEquals(DpRect(0.dp, 116.dp, 412.dp, 166.dp), end)
    }

    @Test
    fun aPaneFollowsAGrowingWindowBackToSideBySide() = runComposeUiTest {
        val frames = resizeThrough(shrinking.reversed())
        frames.forEach { (width, start, end) ->
            assertTrue(start.right <= width.dp && end.right <= width.dp, "a pane reached past a window $width wide")
        }
        val (_, start, end) = frames.last()
        assertEquals(DpRect(0.dp, 0.dp, 492.dp, 100.dp), start)
        assertEquals(DpRect(508.dp, 0.dp, 1000.dp, 50.dp), end)
    }
}
