package com.anatero.cmp.motion

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.DrawScope

internal abstract class BeamRenderer {
    protected abstract fun uniform(name: String, vararg values: Float)

    protected abstract fun brush(): Brush

    fun draw(
        scope: DrawScope,
        shape: BeamShape,
        style: BeamStyle,
        arc: Float,
        direction: BeamDirection,
        phase: Float,
        palette: PackedPalette,
        intensity: Float,
        alpha: Float,
    ) = with(scope) {
        uniform("size", size.width / density, size.height / density)
        uniform("density", density)
        uniform("cornerRadius", shape.cornerRadius)
        uniform("phase", phase)
        uniform("direction", direction.shaderValue)
        uniform("mode", if (style == BeamStyle.Line) 1f else 0f)
        uniform("side", BOTTOM_EDGE)
        uniform("arc", arc)
        uniform("glow", glowReach(style))
        uniform("intensity", intensity)
        uniform("count", palette.count.toFloat())
        uniform("colors", *palette.data)
        drawRect(brush = brush(), alpha = alpha)
    }

    fun drawAlong(
        scope: DrawScope,
        track: OutlineTrack,
        style: BeamStyle,
        palette: PackedPalette,
        intensity: Float,
        alpha: Float,
    ) = with(scope) {
        uniform("density", density)
        uniform("count", MAX_BEAM_POINTS.toFloat())
        uniform("points", *track.points)
        uniform("spacing", track.spacing)
        uniform("glow", glowReach(style))
        uniform("intensity", intensity)
        uniform("pcount", palette.count.toFloat())
        uniform("colors", *palette.data)
        drawRect(brush = brush(), alpha = alpha)
    }

    private companion object {
        const val BOTTOM_EDGE = 2f
    }
}

internal expect fun shaderBeamRenderer(source: String = BEAM_SHADER): BeamRenderer?

internal expect fun DrawScope.canDrawShaders(): Boolean
