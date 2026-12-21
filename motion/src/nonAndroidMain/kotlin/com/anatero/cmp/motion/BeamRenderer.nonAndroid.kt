package com.anatero.cmp.motion

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asComposeShader
import androidx.compose.ui.graphics.drawscope.DrawScope
import org.jetbrains.skia.RuntimeEffect
import org.jetbrains.skia.RuntimeShaderBuilder

internal actual fun shaderBeamRenderer(source: String): BeamRenderer? =
    runCatching { SkslBeamRenderer(effectFor(source)) }.getOrNull()

internal actual fun DrawScope.canDrawShaders(): Boolean = true

private val beamEffect by lazy { RuntimeEffect.makeForShader(BEAM_SHADER) }
private val pathEffect by lazy { RuntimeEffect.makeForShader(BEAM_PATH_SHADER) }

private fun effectFor(source: String): RuntimeEffect = when (source) {
    BEAM_SHADER -> beamEffect
    BEAM_PATH_SHADER -> pathEffect
    else -> RuntimeEffect.makeForShader(source)
}

private class SkslBeamRenderer(effect: RuntimeEffect) : BeamRenderer() {
    private val builder = RuntimeShaderBuilder(effect)

    override fun uniform(name: String, vararg values: Float) = builder.uniform(name, values)

    override fun brush(): Brush = ShaderBrush(builder.makeShader().asComposeShader())
}
