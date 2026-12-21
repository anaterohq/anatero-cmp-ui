package com.anatero.cmp.fluid

import androidx.compose.ui.unit.Constraints
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

/**
 * The motion every fluid layout uses when it changes shape: a spring with no bounce, quick enough to follow
 * and slow enough to see where things went. Use it for your own animations next to a fluid layout so they move together.
 */
public fun <T> fluidSpec(): FiniteAnimationSpec<T> = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)

private val ArrangementChangeWindow = 600.milliseconds

/**
 * What a fluid layout tells its elements about itself: how many times its arrangement changed, whether the last
 * layout was a resize, and how wide it is. Written in the lookahead pass only, where sizes are final.
 * A change stays recent for a while on the clock of the [scope] it is given, which is the frame clock in a composition.
 */
internal class ArrangementGate(private val scope: CoroutineScope) {
    private var arrangement: Any? = null
    private var constraints: Constraints? = null
    private var settling: Job? = null

    var arrangements: Int = 0
        private set
    var resizing: Boolean = false
        private set
    var room: Int = 0
        private set
    var recent: Boolean = false
        private set

    fun update(next: Any, given: Constraints, width: Int = given.maxWidth) {
        if (arrangement != null && arrangement != next) {
            arrangements++
            recent = true
            settling?.cancel()
            settling = scope.launch {
                delay(ArrangementChangeWindow)
                recent = false
            }
        }
        arrangement = next
        resizing = constraints != null && constraints != given
        constraints = given
        room = width
    }
}
