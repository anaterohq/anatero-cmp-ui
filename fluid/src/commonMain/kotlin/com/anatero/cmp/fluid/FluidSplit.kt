package com.anatero.cmp.fluid

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Two panes side by side from [splitFrom] wide, one above the other below it.
 * Use it instead of `if (wide) Row else Column`.
 *
 * When the width crosses [splitFrom], both panes glide to their new place and size with [fluidSpec].
 * An ordinary resize that stays on one side follows the window on the same frame.
 * Each pane stays in the composition across the switch, so it keeps its state.
 *
 * Given no width limit, as in a horizontal scroll, the panes stack,
 * both as wide as the wider one needs.
 *
 * ```
 * FluidSplit(
 *     splitFrom = 900.dp,
 *     spacing = 16.dp,
 *     startWeight = 1.2f,
 *     start = { Details() },
 *     end = { Notes() },
 * )
 * ```
 *
 * @param splitFrom the narrowest width at which the panes sit side by side.
 * @param spacing the gap between the panes, across or down.
 * @param startWeight the start pane's share of the width when side by side. Must be above zero.
 * @param endWeight the end pane's share of the width when side by side. Must be above zero.
 * @param start the pane drawn first: on the start side, or on top.
 * @param end the pane drawn second: on the end side, or below.
 */
@Composable
public fun FluidSplit(
    splitFrom: Dp,
    modifier: Modifier = Modifier,
    spacing: Dp = 0.dp,
    startWeight: Float = 1f,
    endWeight: Float = 1f,
    start: @Composable () -> Unit,
    end: @Composable () -> Unit,
) {
    require(startWeight > 0f && startWeight.isFinite() && endWeight > 0f && endWeight.isFinite()) {
        "FluidSplit needs both weights above zero, was startWeight = $startWeight and endWeight = $endWeight"
    }
    val coroutines = rememberCoroutineScope()
    val gate = remember { ArrangementGate(coroutines) }
    LookaheadScope {
        Layout(
            modifier = modifier,
            content = {
                Box(Modifier.glide(gate), propagateMinConstraints = true) { start() }
                Box(Modifier.glide(gate), propagateMinConstraints = true) { end() }
            },
        ) { (first, second), constraints ->
            val gap = spacing.roundToPx()
            val bounded = constraints.hasBoundedWidth
            val width = if (bounded) {
                constraints.maxWidth
            } else {
                max(first.maxIntrinsicWidth(constraints.maxHeight), second.maxIntrinsicWidth(constraints.maxHeight))
                    .coerceAtLeast(constraints.minWidth)
            }
            val split = bounded && width >= splitFrom.roundToPx()
            if (isLookingAhead) gate.update(split, constraints, width)
            if (split) {
                val free = max(0, width - gap)
                val startWidth = (free * startWeight / (startWeight + endWeight)).roundToInt()
                val a = first.measure(Constraints(minWidth = startWidth, maxWidth = startWidth))
                val b = second.measure(Constraints(minWidth = free - startWidth, maxWidth = free - startWidth))
                layout(width, max(a.height, b.height).coerceIn(constraints.minHeight, constraints.maxHeight)) {
                    a.placeRelative(0, 0)
                    b.placeRelative(startWidth + gap, 0)
                }
            } else {
                val full = Constraints(minWidth = width, maxWidth = width)
                val a = first.measure(full)
                val b = second.measure(full)
                layout(width, (a.height + gap + b.height).coerceIn(constraints.minHeight, constraints.maxHeight)) {
                    a.placeRelative(0, 0)
                    b.placeRelative(0, a.height + gap)
                }
            }
        }
    }
}
