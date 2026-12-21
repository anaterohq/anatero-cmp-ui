package com.anatero.cmp.fluid

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class WeightsTest {

    private fun splitWith(startWeight: Float, endWeight: Float): IllegalArgumentException =
        assertFailsWith<IllegalArgumentException> {
            runComposeUiTest {
                setContent {
                    Box(Modifier.width(1000.dp)) {
                        FluidSplit(splitFrom = 900.dp, startWeight = startWeight, endWeight = endWeight, start = {}, end = {})
                    }
                }
            }
        }

    @Test
    fun weightsThatAddUpToNothingAreRefused() {
        val refused = splitWith(0f, 0f)
        assertTrue("weight" in refused.message.orEmpty(), "the message should name the weights: ${refused.message}")
    }

    @Test
    fun aNegativeWeightIsRefused() {
        splitWith(1f, -1f)
    }

    @Test
    fun aWeightThatIsNotANumberIsRefused() {
        splitWith(Float.NaN, 1f)
    }
}
