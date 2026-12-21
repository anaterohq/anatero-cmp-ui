package com.anatero.cmp.fluid

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class AdaptiveColumnsTest {

    @Test
    fun adaptiveColumnsFitAsManyAsTheMinimumAllows() {
        val columns = adaptiveColumns(minCellWidth = 260.dp, spacing = 12.dp)
        assertEquals(1, columns(200.dp))
        assertEquals(2, columns(532.dp))
        assertEquals(3, columns(816.dp))
    }
}
