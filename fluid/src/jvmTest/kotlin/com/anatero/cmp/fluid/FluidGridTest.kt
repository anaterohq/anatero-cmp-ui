package com.anatero.cmp.fluid

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class FluidGridTest {

    @Test
    fun fewerColumnsMoveCellsThroughInBetweenFrames() = runComposeUiTest {
        val width = mutableStateOf(812.dp)
        setContent {
            Box(Modifier.width(width.value)) {
                FluidGrid(listOf(0, 1, 2, 3), key = { it }, columns = { if (it < 560.dp) 2 else 4 }, spacing = 12.dp) { i ->
                    Box(Modifier.height(40.dp).testTag("cell$i"))
                }
            }
        }
        val third = { onNodeWithTag("cell2").getUnclippedBoundsInRoot() }
        assertEquals(412.dp, third().left)
        assertEquals(0.dp, third().top)

        mainClock.autoAdvance = false
        width.value = 412.dp
        repeat(6) { mainClock.advanceTimeByFrame() }
        val midway = third()
        assertTrue(midway.left > 0.dp && midway.left < 412.dp, "third cell should be on its way, was at ${midway.left}")

        mainClock.advanceTimeBy(2_000)
        assertEquals(0.dp, third().left)
        assertEquals(52.dp, third().top)
    }

}
