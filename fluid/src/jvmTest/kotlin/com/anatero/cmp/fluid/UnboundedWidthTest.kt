package com.anatero.cmp.fluid

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

/** Layouts given no width limit, as in a horizontal scroll. */
@OptIn(ExperimentalTestApi::class)
class UnboundedWidthTest {

    @Test
    fun splitInAHorizontalScrollStacksItsPanes() = runComposeUiTest {
        setContent {
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                FluidSplit(
                    splitFrom = 900.dp, spacing = 16.dp, modifier = Modifier.fillMaxWidth(),
                    start = { Box(Modifier.size(200.dp, 100.dp).testTag("start")) },
                    end = { Box(Modifier.size(120.dp, 50.dp).testTag("end")) },
                )
                Box(Modifier.size(40.dp).testTag("after"))
            }
        }
        assertEquals(DpRect(0.dp, 0.dp, 200.dp, 100.dp), onNodeWithTag("start").getUnclippedBoundsInRoot())
        assertEquals(DpRect(0.dp, 116.dp, 200.dp, 166.dp), onNodeWithTag("end").getUnclippedBoundsInRoot())
        assertEquals(200.dp, onNodeWithTag("after").getUnclippedBoundsInRoot().left)
    }

    @Test
    fun gridInAHorizontalScrollIsOneColumn() = runComposeUiTest {
        setContent {
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                FluidGrid(listOf(0, 1, 2), key = { it }, columns = adaptiveColumns(minCellWidth = 100.dp), spacing = 12.dp) { i ->
                    Box(Modifier.width((60 + 40 * i).dp).height(40.dp).testTag("cell$i"))
                }
            }
        }
        assertEquals(DpRect(0.dp, 0.dp, 140.dp, 40.dp), onNodeWithTag("cell0").getUnclippedBoundsInRoot())
        assertEquals(DpRect(0.dp, 52.dp, 140.dp, 92.dp), onNodeWithTag("cell1").getUnclippedBoundsInRoot())
        assertEquals(DpRect(0.dp, 104.dp, 140.dp, 144.dp), onNodeWithTag("cell2").getUnclippedBoundsInRoot())
    }
}
