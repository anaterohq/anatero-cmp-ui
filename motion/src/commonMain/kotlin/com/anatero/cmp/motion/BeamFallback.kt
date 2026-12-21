package com.anatero.cmp.motion

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

private const val SEGMENTS = 36

internal fun DrawScope.drawBeamFallback(
    shape: BeamShape,
    style: BeamStyle,
    arc: Float,
    direction: BeamDirection,
    phase: Float,
    colors: List<Color>,
    intensity: Float,
    alpha: Float,
) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return
    val palette = fitPalette(colors)
    val strength = (intensity * alpha).coerceIn(0f, 1f)
    if (shape is Outline) {
        val outline = shape.build(size)
        clipPath(outline) { drawOrbitAlong(outline, style, arc, direction, phase, palette, strength) }
        return
    }
    val r = min(shape.cornerRadius * density, min(w, h) / 2f)
    val clip = Path().apply { addRoundRect(RoundRect(0f, 0f, w, h, CornerRadius(r))) }

    clipPath(clip) {
        if (style == BeamStyle.Line) {
            drawSweep(phase, palette, strength)
        } else {
            val inset = 1f * density
            val path = Path().apply {
                addRoundRect(RoundRect(inset, inset, w - inset, h - inset, CornerRadius(max(r - inset, 0f))))
            }
            drawOrbitAlong(path, style, arc, direction, phase, palette, strength)
        }
    }
}

private fun samplePalette(palette: List<Color>, t: Float): Color {
    if (palette.size == 1) return palette[0]
    val x = t.coerceIn(0f, 1f) * (palette.size - 1)
    val i = min(x.toInt(), palette.size - 2)
    return lerp(palette[i], palette[i + 1], x - i)
}

private fun bell(t: Float, power: Double): Float = max(sin(PI * t), 0.0).pow(power).toFloat()

private fun DrawScope.drawOrbitAlong(
    path: Path,
    style: BeamStyle,
    arc: Float,
    direction: BeamDirection,
    phase: Float,
    palette: List<Color>,
    strength: Float,
) {
    val d = density
    val measure = PathMeasure().apply { setPath(path, false) }
    val length = measure.length
    if (length <= 0f) return

    val glowWidth = max(glowReach(style) * 0.9f, 6f) * d
    val segment = Path()

    for (k in 0 until SEGMENTS) {
        val t = (k + 0.5f) / SEGMENTS
        val color = samplePalette(palette, t)
        val weight = bell(t, 1.2) * color.alpha * strength
        if (weight <= 0.01f) continue

        val pos = (((1f - arc) + k * arc / SEGMENTS + direction.shaderValue * phase) % 1f + 1f) % 1f
        val s0 = pos * length
        val s1 = s0 + arc * length / SEGMENTS * 1.2f

        val pieces = if (s1 <= length) listOf(s0 to s1) else listOf(s0 to length, 0f to (s1 - length))
        for ((a, b) in pieces) {
            segment.rewind()
            measure.getSegment(a, b, segment, true)
            val rgb = color.copy(alpha = 1f)
            drawPath(segment, rgb.copy(alpha = 0.22f * weight), style = Stroke(glowWidth, cap = StrokeCap.Round))
            drawPath(segment, rgb.copy(alpha = 0.45f * weight), style = Stroke(4f * d, cap = StrokeCap.Round))
            drawPath(segment, rgb.copy(alpha = weight), style = Stroke(2f * d, cap = StrokeCap.Round))
        }
    }
}

private fun DrawScope.drawSweep(phase: Float, palette: List<Color>, strength: Float) {
    val d = density
    val w = size.width
    val y = size.height - 1f * d
    val len = w * 0.28f
    val tri = if (phase < 0.5f) phase * 2f else (1f - phase) * 2f
    val eased = tri * tri * (3f - 2f * tri)
    val start = (w - len) * eased
    val glowWidth = max(glowReach(BeamStyle.Line) * 0.9f, 6f) * d

    for (k in 0 until SEGMENTS) {
        val t = (k + 0.5f) / SEGMENTS
        val color = samplePalette(palette, t)
        val weight = bell(t, 1.2) * color.alpha * strength
        if (weight <= 0.01f) continue
        val x0 = start + len * k / SEGMENTS
        val x1 = start + len * (k + 1.2f) / SEGMENTS
        val rgb = color.copy(alpha = 1f)
        drawLine(rgb.copy(alpha = 0.22f * weight), Offset(x0, y), Offset(x1, y), glowWidth, StrokeCap.Round)
        drawLine(rgb.copy(alpha = 0.45f * weight), Offset(x0, y), Offset(x1, y), 4f * d, StrokeCap.Round)
        drawLine(rgb.copy(alpha = weight), Offset(x0, y), Offset(x1, y), 2f * d, StrokeCap.Round)
    }
}
