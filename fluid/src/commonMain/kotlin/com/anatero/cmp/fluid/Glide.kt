package com.anatero.cmp.fluid

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.VectorConverter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.layout.approachLayout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.round
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Moves and resizes this element towards where the [scope]'s lookahead pass puts it.
 * When [gate] says the arrangement changed, the element starts from where it is drawn and the distance left
 * shrinks to nothing with [fluidSpec]. A resize on the way moves the element with the window on the same frame,
 * and the distance left across shrinks with the room, so the element never trails a window that keeps changing
 * and never reaches past the room it is laid out in.
 *
 * Workaround: `animateBounds` lands one frame behind every resize, even with `snap()`, so content trails the window edge.
 */
context(scope: LookaheadScope)
@Composable
internal fun Modifier.glide(gate: ArrangementGate): Modifier {
    val coroutines = rememberCoroutineScope()
    val size = remember { Follower() }
    val offset = remember { Follower() }
    return approachLayout(
        isMeasurementApproachInProgress = { target ->
            size.follow(IntOffset(target.width, target.height), gate, coroutines)
            size.moving
        },
        isPlacementApproachInProgress = { coordinates ->
            offset.follow(with(scope) { lookaheadScopeCoordinates.localLookaheadPositionOf(coordinates) }.round(), gate, coroutines)
            offset.moving
        },
    ) { measurable, _ ->
        val shown = size.follow(IntOffset(lookaheadSize.width, lookaheadSize.height), gate, coroutines)
        val width = min(shown.x, max(lookaheadSize.width, gate.room)).coerceAtLeast(0)
        val height = shown.y.coerceAtLeast(0)
        val placeable = measurable.measure(Constraints.fixed(width, height))
        layout(width, height) {
            val coordinates = coordinates
            if (coordinates == null) {
                placeable.place(0, 0)
            } else {
                val target = with(scope) { lookaheadScopeCoordinates.localLookaheadPositionOf(coordinates) }.round()
                val current = with(scope) { lookaheadScopeCoordinates.localPositionOf(coordinates, Offset.Zero) }.round()
                val to = offset.follow(target, gate, coroutines)
                val x = to.x.coerceIn(min(target.x, 0), max(target.x, gate.room - width))
                placeable.place(IntOffset(x, to.y) - current)
            }
        }
    }
}

/**
 * Follows a pair of numbers (a size or a place): what it gives back is the target plus the distance left
 * from the last change of arrangement, which shrinks to nothing with [fluidSpec].
 */
private class Follower {
    private var target: IntOffset? = null
    private var arrangement = 0
    private var left: Animatable<Offset, AnimationVector2D>? = null
    private var roomThen = 0
    private var job: Job? = null
    val moving: Boolean get() = left != null

    fun follow(next: IntOffset, gate: ArrangementGate, scope: CoroutineScope): IntOffset {
        val last = target
        if (last == null) {
            target = next
            arrangement = gate.arrangements
            return next
        }
        if (next != last) {
            target = next
            val rearranged = gate.arrangements != arrangement || (gate.recent && !gate.resizing)
            arrangement = gate.arrangements
            if (rearranged) {
                val before = left
                val start = Offset((last.x - next.x).toFloat(), (last.y - next.y).toFloat()) + leftNow(gate)
                val distance = Animatable(start, Offset.VectorConverter)
                left = distance
                roomThen = gate.room
                job?.cancel()
                job = scope.launch {
                    distance.animateTo(Offset.Zero, fluidSpec(), before?.velocity ?: Offset.Zero)
                    if (left === distance) left = null
                }
            }
        }
        val rest = leftNow(gate)
        return IntOffset(next.x + rest.x.roundToInt(), next.y + rest.y.roundToInt())
    }

    private fun leftNow(gate: ArrangementGate): Offset {
        val distance = left?.value ?: return Offset.Zero
        val across = if (roomThen > 0) gate.room.toFloat() / roomThen else 1f
        return Offset(distance.x * across, distance.y)
    }
}
