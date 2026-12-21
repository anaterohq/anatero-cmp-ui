package com.anatero.cmp.motion

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.Color
import kotlin.coroutines.coroutineContext
import kotlin.math.max
import kotlin.random.Random

/** Speed of every beam below this point: 1 is normal, 2 twice as fast. */
public val LocalBeamSpeed: ProvidableCompositionLocal<Double> = compositionLocalOf { 1.0 }

/** Sets the speed of every beam inside [content]. A running beam changes speed without jumping. */
@Composable
public fun BeamSpeed(speed: Double, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalBeamSpeed provides speed, content = content)
}

private const val STILL_PHASE = 0.15f

/**
 * Draws an animated beam around any composable. The beam stops animating while [active] is false
 * (after it fades out), and stands still when the system turns animations off. [length] is the share
 * of the lap the beam covers, 0.05 to 0.95; `null` keeps the style's own. [stillAt] holds the beam's head
 * at that share of the lap, from the top and clockwise, instead of running. Under [LocalReduceMotion] it stands still.
 */
public fun Modifier.borderBeam(
    shape: BeamShape = BeamShape.rounded(26),
    style: BeamStyle = BeamStyle.Large,
    direction: BeamDirection = BeamDirection.LeftToRight,
    active: Boolean = true,
    colors: List<Color> = colorfulBeam,
    intensity: Double = 1.0,
    timing: BeamTiming = BeamTiming(),
    length: Double? = null,
    stillAt: Float? = null,
): Modifier = composed {
    val speed = LocalBeamSpeed.current
    val fade by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween((timing.fade * 1000).toInt()),
        label = "borderBeamFade",
    )
    val running = active || fade > 0.001f

    val duration = if (style == BeamStyle.Line) timing.lineDuration else timing.rotateDuration
    val rate by rememberUpdatedState((max(speed, 0.0) / max(duration, 0.01)).toFloat())
    var phase by remember { mutableFloatStateOf(Random.nextFloat()) }

    val reduced = LocalReduceMotion.current
    LaunchedEffect(running, stillAt, reduced) {
        if (!running || stillAt != null) return@LaunchedEffect
        if (reduced) {
            phase = STILL_PHASE
            return@LaunchedEffect
        }
        if (coroutineContext[MotionDurationScale]?.scaleFactor == 0f) {
            phase = STILL_PHASE
            return@LaunchedEffect
        }
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) {
                    val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.1f)
                    phase = (phase + dt * rate) % 1f
                }
                last = now
            }
        }
    }

    val arc = beamArc(style, length)
    val palette = remember(colors) { packPalette(colors) }
    val renderer = remember { shaderBeamRenderer() }
    val pathRenderer = remember(shape is Outline) { if (shape is Outline) shaderBeamRenderer(BEAM_PATH_SHADER) else null }
    val track = remember(shape) { OutlineTrack() }

    drawWithContent {
        drawContent()
        val head = stillAt ?: phase
        if (fade > 0.001f) {
            val shaders = canDrawShaders()
            if (shape is Outline && pathRenderer != null && shaders) {
                val outline = track.outline(shape, size)
                track.follow(arc, direction, head, density)
                clipPath(outline) { pathRenderer.drawAlong(this, track, style, palette, intensity.toFloat(), fade) }
            } else if (renderer != null && shape !is Outline && shaders) {
                renderer.draw(this, shape, style, arc, direction, head, palette, intensity.toFloat(), fade)
            } else {
                drawBeamFallback(shape, style, arc, direction, head, colors, intensity.toFloat(), fade)
            }
        }
    }
}
