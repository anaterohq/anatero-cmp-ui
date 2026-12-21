package com.anatero.cmp.fluid

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class RealLayoutsTest {

    @Test
    fun gridInsideALazyGridItemReflowsCards() = runComposeUiTest {
        val width = mutableStateOf(812.dp)
        setContent {
            LazyVerticalGrid(GridCells.Fixed(1), Modifier.width(width.value).height(600.dp)) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    FluidGrid(listOf("Projects", "Open tasks", "Waiting on you", "Done this month"), key = { it }, columns = { if (it < 560.dp) 2 else 4 }, spacing = 12.dp) { label ->
                        Card(Modifier.testTag(label)) { Text("$label with a label long enough to wrap", Modifier.padding(14.dp)) }
                    }
                }
            }
        }
        mainClock.autoAdvance = false
        width.value = 412.dp
        repeat(120) { mainClock.advanceTimeByFrame() }
        val third = onNodeWithTag("Waiting on you").getUnclippedBoundsInRoot()
        assertEquals(0.dp, third.left)
        assertTrue(third.top > 0.dp, "third card should be on the second row, was at ${third.top}")
    }

    @Test
    fun splitInsideAScrollingColumnStacksCards() = runComposeUiTest {
        val width = mutableStateOf(1000.dp)
        setContent {
            Box(Modifier.width(width.value).height(600.dp)) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("Above")
                    FluidSplit(
                        splitFrom = 900.dp, spacing = 16.dp, startWeight = 1.2f, modifier = Modifier.fillMaxWidth(),
                        start = { Card { Text("Details, ".repeat(12), Modifier.padding(16.dp)) } },
                        end = { Card(Modifier.testTag("notes")) { Text("Notes", Modifier.padding(16.dp)) } },
                    )
                    Text("Below", Modifier.testTag("below"))
                }
            }
        }
        val belowBefore = onNodeWithTag("below").getUnclippedBoundsInRoot().top

        mainClock.autoAdvance = false
        width.value = 600.dp
        repeat(120) { mainClock.advanceTimeByFrame() }
        val notes = onNodeWithTag("notes").getUnclippedBoundsInRoot()
        assertEquals(0.dp, notes.left)
        assertTrue(notes.top > 0.dp)
        assertTrue(onNodeWithTag("below").getUnclippedBoundsInRoot().top > belowBefore, "what follows the split should move down")
    }

    @Test
    fun aDragAcrossTheLimitNeverJumps() = runComposeUiTest {
        val width = mutableStateOf(960.dp)
        setContent {
            Box(Modifier.width(width.value)) {
                FluidSplit(
                    splitFrom = 900.dp, spacing = 16.dp, modifier = Modifier.fillMaxWidth(),
                    start = { Box(Modifier.height(100.dp)) },
                    end = { Box(Modifier.height(50.dp).testTag("end")) },
                )
            }
        }
        mainClock.autoAdvance = false
        val lefts = (960 downTo 820 step 20).map { w ->
            width.value = w.dp
            mainClock.advanceTimeByFrame()
            onNodeWithTag("end").getUnclippedBoundsInRoot().left
        } + (1..60).map {
            mainClock.advanceTimeByFrame()
            onNodeWithTag("end").getUnclippedBoundsInRoot().left
        }
        val biggestStep = lefts.zipWithNext { a, b -> abs((a - b).value) }.max()
        assertTrue(biggestStep < 120f, "the end pane jumped $biggestStep dp in one frame: $lefts")
        assertEquals(0.dp, lefts.last())
    }
}
