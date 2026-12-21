package com.anatero.cmp.motion

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure

internal const val MAX_BEAM_POINTS = 64

internal class OutlineTrack {
    private var size = Size.Unspecified
    private var outline = Path()
    private val measure = PathMeasure()

    val points = FloatArray(MAX_BEAM_POINTS * 2)
    var spacing = 1f
        private set

    fun outline(shape: Outline, size: Size): Path {
        if (size != this.size) {
            this.size = size
            outline = shape.build(size)
            measure.setPath(outline, false)
        }
        return outline
    }

    fun follow(arc: Float, direction: BeamDirection, phase: Float, density: Float) {
        val length = measure.length
        for (k in 0 until MAX_BEAM_POINTS) {
            val t = k / (MAX_BEAM_POINTS - 1f)
            val at = (((1f - arc) + t * arc + direction.shaderValue * phase) % 1f + 1f) % 1f
            val position = measure.getPosition(at * length)
            points[k * 2] = position.x / density
            points[k * 2 + 1] = position.y / density
        }
        spacing = arc * length / density / (MAX_BEAM_POINTS - 1)
    }
}
