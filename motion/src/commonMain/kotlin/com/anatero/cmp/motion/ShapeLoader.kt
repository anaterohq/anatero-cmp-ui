package com.anatero.cmp.motion

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.isSpecified
import kotlin.math.min
import kotlin.math.pow

/**
 * An indeterminate loader: a glowing comet travels around [shape], its tail stretching and
 * shrinking, while the shield draws its tick in and out.
 *
 * Under [LocalReduceMotion] it stands still: the comet holds its place with its tail at full length, and the tick is
 * drawn whole, so the loader still reads as one without moving.
 *
 * @param color the comet's head and the tick
 * @param accent the end of the comet's tail
 * @param track the shape's resting outline, [Color.Transparent] for none
 * @param strokeWidth the line's width; unspecified grows it with the size, more slowly on big loaders
 * @param lap one trip around the shape, in milliseconds
 */
@Composable
public fun ShapeLoader(
    modifier: Modifier = Modifier,
    shape: LoaderShape = LoaderShape.Shield,
    color: Color = Color(0xFFFF6A2A),
    accent: Color = Color(0xFFFF9A4D),
    track: Color = color.copy(alpha = 0.14f),
    strokeWidth: Dp = Dp.Unspecified,
    lap: Int = 1400,
) {
    val reduced = LocalReduceMotion.current
    val phase: State<Float>
    val tail: State<Float>
    val tick: State<Float>
    if (reduced) {
        phase = StillPhase
        tail = StillTail
        tick = StillTick
    } else {
        val moving = movingLoader(lap)
        phase = moving.phase
        tail = moving.tail
        tick = moving.tick
    }

    Spacer(
        modifier
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate }
            .drawWithCache {
                val stroke = if (strokeWidth.isSpecified) strokeWidth.toPx() else defaultStroke(min(size.width, size.height), density)
                val geometry = shape.geometry(size, inset = stroke * 2f)
                val outline = PathMeasure().apply { setPath(geometry.outline, false) }
                val signMeasure = geometry.sign?.let { PathMeasure().apply { setPath(it, false) } }
                val piece = Path()
                onDrawBehind {
                    if (track.alpha > 0f) {
                        drawPath(geometry.outline, track, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                    drawComet(outline, piece, phase, tail, stroke, color, accent)
                    if (signMeasure != null) drawSign(signMeasure, piece, tick, stroke, color)
                }
            },
    )
}

private class Fixed(override val value: Float) : State<Float>

private val StillPhase = Fixed(0.3f)
private val StillTail = Fixed(MAX_TAIL)
private val StillTick = Fixed(1f)

private class LoaderMotion(val phase: State<Float>, val tail: State<Float>, val tick: State<Float>)

@Composable
private fun movingLoader(lap: Int): LoaderMotion {
    val motion = rememberInfiniteTransition(label = "shapeLoader")
    val phase = motion.animateFloat(0f, 1f, infiniteRepeatable(tween(lap, easing = LinearEasing)), label = "phase")
    val tail = motion.animateFloat(
        initialValue = MIN_TAIL,
        targetValue = MIN_TAIL,
        animationSpec = infiniteRepeatable(
            keyframes {
                durationMillis = lap * 2
                MIN_TAIL at 0 using FastOutSlowInEasing
                MAX_TAIL at lap using FastOutSlowInEasing
                MIN_TAIL at lap * 2
            },
        ),
        label = "tail",
    )
    val tick = motion.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            keyframes {
                durationMillis = lap * 2
                0f at 0
                0f at lap / 4 using FastOutSlowInEasing
                1f at lap
                1f at lap * 7 / 4
                0f at lap * 2
            },
            repeatMode = RepeatMode.Restart,
        ),
        label = "tick",
    )
    return LoaderMotion(phase, tail, tick)
}

private fun defaultStroke(side: Float, density: Float): Float = min(side * 0.075f, 4f * density + side * 0.035f)

private const val MIN_TAIL = 0.1f
private const val MAX_TAIL = 0.42f
private const val SEGMENTS = 28

private fun DrawScope.drawComet(
    measure: PathMeasure,
    piece: Path,
    phase: State<Float>,
    tail: State<Float>,
    stroke: Float,
    color: Color,
    accent: Color,
) {
    val length = measure.length
    if (length <= 0f) return
    val head = phase.value * length
    val span = tail.value * length
    val halo = Stroke(stroke * 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    segment(measure, length, head - span * 0.5f, head, piece) { drawPath(it, color.copy(alpha = 0.14f), style = halo) }
    for (k in 0 until SEGMENTS) {
        val t = (k + 1f) / SEGMENTS
        val from = head - span + span * k / SEGMENTS
        val to = head - span + span * (k + 1) / SEGMENTS
        val line = Stroke(stroke * (0.3f + 0.7f * t), cap = StrokeCap.Butt, join = StrokeJoin.Round)
        segment(measure, length, from, to, piece) { drawPath(it, lerp(accent, color, t).copy(alpha = t.pow(1.6f)), style = line) }
    }
    val tip = measure.getPosition(head.mod(length))
    drawCircle(color.copy(alpha = 0.18f), radius = stroke * 1.5f, center = tip)
    drawCircle(color, radius = stroke * 0.5f, center = tip)
}

private fun DrawScope.drawSign(measure: PathMeasure, piece: Path, progress: State<Float>, stroke: Float, color: Color) {
    val drawn = progress.value * measure.length
    if (drawn <= 0f) return
    piece.rewind()
    measure.getSegment(0f, drawn, piece, true)
    drawPath(piece, color.copy(alpha = 0.14f), style = Stroke(stroke * 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(piece, color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private inline fun segment(measure: PathMeasure, length: Float, from: Float, to: Float, piece: Path, draw: (Path) -> Unit) {
    val start = from.mod(length)
    val end = start + (to - from)
    if (end <= length) {
        piece.rewind()
        measure.getSegment(start, end, piece, true)
        draw(piece)
    } else {
        piece.rewind()
        measure.getSegment(start, length, piece, true)
        draw(piece)
        piece.rewind()
        measure.getSegment(0f, end - length, piece, true)
        draw(piece)
    }
}
