package com.anatero.cmp.fluid

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class FluidSplitTest {

    private fun ComposeUiTest.showSplit(width: MutableState<Dp>) = setContent {
        Box(Modifier.width(width.value)) {
            FluidSplit(
                splitFrom = 900.dp, spacing = 16.dp, modifier = Modifier.fillMaxWidth(),
                start = {
                    var taps by remember { mutableStateOf(0) }
                    Text("taps $taps", Modifier.height(100.dp).testTag("start").clickable { taps++ })
                },
                end = { Box(Modifier.height(50.dp).testTag("end")) },
            )
        }
    }

    private fun ComposeUiTest.end(): DpRect = onNodeWithTag("end").getUnclippedBoundsInRoot()

    @Test
    fun crossingTheLimitGlidesThroughInBetweenFrames() = runComposeUiTest {
        val width = mutableStateOf(1000.dp)
        showSplit(width)
        assertEquals(508.dp, end().left)
        assertEquals(0.dp, end().top)

        mainClock.autoAdvance = false
        width.value = 600.dp
        repeat(6) { mainClock.advanceTimeByFrame() }
        val midway = end()
        assertTrue(midway.left > 0.dp && midway.left < 508.dp, "end pane should be on its way left, was at ${midway.left}")

        mainClock.advanceTimeBy(2_000)
        assertEquals(0.dp, end().left)
        assertEquals(116.dp, end().top)
    }

    @Test
    fun resizingWithoutCrossingFollowsTheWindowAtOnce() = runComposeUiTest {
        val width = mutableStateOf(1000.dp)
        showSplit(width)

        mainClock.autoAdvance = false
        width.value = 960.dp
        val seen = (1..4).map { mainClock.advanceTimeByFrame(); end().left }
        assertEquals(listOf(488.dp, 488.dp, 488.dp, 488.dp), seen)
    }

    @Test
    fun aChangeLongAfterACrossingFollowsAtOnce() = runComposeUiTest {
        val tall = mutableStateOf(100.dp)
        val width = mutableStateOf(1000.dp)
        setContent {
            Box(Modifier.width(width.value)) {
                FluidSplit(
                    splitFrom = 900.dp, spacing = 16.dp, modifier = Modifier.fillMaxWidth(),
                    start = { Box(Modifier.height(tall.value)) },
                    end = { Box(Modifier.height(50.dp).testTag("end")) },
                )
            }
        }
        mainClock.autoAdvance = false
        width.value = 600.dp
        mainClock.advanceTimeBy(2_000)
        assertEquals(116.dp, end().top)

        tall.value = 200.dp
        mainClock.advanceTimeByFrame()
        assertEquals(216.dp, end().top)
    }

    @Test
    fun panesKeepTheirStateAcrossTheSwitch() = runComposeUiTest {
        val width = mutableStateOf(1000.dp)
        showSplit(width)
        onNodeWithTag("start").performClick()

        width.value = 600.dp
        mainClock.advanceTimeBy(2_000)
        onNodeWithTag("start").assertTextEquals("taps 1")
    }
}
