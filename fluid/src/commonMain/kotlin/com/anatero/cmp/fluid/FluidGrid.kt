package com.anatero.cmp.fluid

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.max

/**
 * A grid whose column count comes from its width. When the count changes, each cell glides to its new
 * row and column with [fluidSpec], and keeps its state because cells are keyed by [key].
 * A resize that keeps the count follows the window on the same frame.
 *
 * Every cell in the grid is as tall as the tallest one. It lays out all [items] at once, so use it for a
 * handful of cards, not a long list: put it inside a `LazyVerticalGrid` item if the screen scrolls.
 *
 * Given no width limit, as in a horizontal scroll, it is one column,
 * as wide as the widest cell needs, and [columns] is not asked.
 *
 * ```
 * FluidGrid(stats, key = { it.id }, columns = adaptiveColumns(minCellWidth = 260.dp, spacing = 12.dp), spacing = 12.dp) { stat ->
 *     StatCard(stat)
 * }
 * ```
 *
 * @param items what to show, one cell each.
 * @param key a stable, unique key per item, so a cell keeps its state when it moves.
 * @param columns how many columns fit in a given width. [adaptiveColumns] covers the usual case.
 * @param spacing the gap between cells, across and down.
 * @param itemContent draws one cell.
 */
@Composable
public fun <T> FluidGrid(
    items: List<T>,
    key: (T) -> Any,
    columns: (width: Dp) -> Int,
    modifier: Modifier = Modifier,
    spacing: Dp = 0.dp,
    itemContent: @Composable (T) -> Unit,
) {
    val coroutines = rememberCoroutineScope()
    val gate = remember { ArrangementGate(coroutines) }
    LookaheadScope {
        Layout(
            modifier = modifier,
            content = {
                items.forEach { item ->
                    key(key(item)) {
                        Box(Modifier.glide(gate), propagateMinConstraints = true) {
                            itemContent(item)
                        }
                    }
                }
            },
        ) { measurables, constraints ->
            val gap = spacing.roundToPx()
            val bounded = constraints.hasBoundedWidth
            val count = if (bounded) max(1, columns(constraints.maxWidth.toDp())) else 1
            val cellWidth = if (bounded) {
                max(0, (constraints.maxWidth - gap * (count - 1)) / count)
            } else {
                max(constraints.minWidth, measurables.maxOfOrNull { it.maxIntrinsicWidth(constraints.maxHeight) } ?: 0)
            }
            val width = if (bounded) constraints.maxWidth else cellWidth
            if (isLookingAhead) gate.update(count, constraints, width)
            val cellHeight = measurables.maxOfOrNull { it.maxIntrinsicHeight(cellWidth) } ?: 0
            val placeables = measurables.map { it.measure(Constraints.fixed(cellWidth, cellHeight)) }
            val rows = (placeables.size + count - 1) / count
            layout(width, rows * cellHeight + gap * max(0, rows - 1)) {
                placeables.forEachIndexed { i, p -> p.placeRelative((i % count) * (cellWidth + gap), (i / count) * (cellHeight + gap)) }
            }
        }
    }
}

/**
 * Columns for [FluidGrid]: as many as fit with each at least [minCellWidth] wide and [spacing] between them,
 * and never fewer than one.
 */
public fun adaptiveColumns(minCellWidth: Dp, spacing: Dp = 0.dp): (Dp) -> Int =
    { width -> max(1, ((width + spacing) / (minCellWidth + spacing)).toInt()) }
