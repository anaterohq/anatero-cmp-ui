package com.anatero.cmp.motion

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas

internal actual fun shaderBeamRenderer(source: String): BeamRenderer? =
    if (Build.VERSION.SDK_INT >= 33) runCatching { AgslBeamRenderer(source) }.getOrNull() else null

internal actual fun DrawScope.canDrawShaders(): Boolean = drawContext.canvas.nativeCanvas.isHardwareAccelerated

@RequiresApi(33)
private class AgslBeamRenderer(source: String) : BeamRenderer() {
    private val shader = RuntimeShader(source)
    private val brush = ShaderBrush(shader)

    override fun uniform(name: String, vararg values: Float) = shader.setFloatUniform(name, values)

    override fun brush(): Brush = brush
}
