package com.anatero.cmp.motion

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class BeamRenderingTest {
    private val width = 480
    private val height = 240

    @Test
    fun theShaderCompilesOnSkia() {
        assertNotNull(shaderBeamRenderer())
    }

    @Test
    fun thePathShaderCompilesOnSkia() {
        assertNotNull(shaderBeamRenderer(BEAM_PATH_SHADER))
    }

    @Test
    fun aBeamFollowsACustomOutline() {
        val diamond = BeamShape.path { size ->
            Path().apply {
                moveTo(size.width / 2f, 0f)
                lineTo(size.width, size.height / 2f)
                lineTo(size.width / 2f, size.height)
                lineTo(0f, size.height / 2f)
                close()
            }
        }
        val image = ImageComposeScene(width, height, Density(2f)) {
            Box(Modifier.fillMaxSize().background(Color(0xFF1C1C1C), diamondShape()).borderBeam(diamond, length = 0.7))
        }.use { scene ->
            scene.render(0)
            scene.render(400_000_000)
        }
        File("build/beam").mkdirs()
        File("build/beam/diamond.png").writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
        val bitmap = Bitmap.makeFromImage(image)
        val corner = bitmap.getColor(4, 4) ushr 24
        val lit = (0 until width).sumOf { x -> (0 until height).count { y -> ((bitmap.getColor(x, y) shr 8) and 0xFF) > 120 } }
        assertEquals(0, corner)
        assertTrue(lit > 40, "lit $lit")
    }

    private fun diamondShape() = androidx.compose.foundation.shape.GenericShape { size, _ ->
        moveTo(size.width / 2f, 0f)
        lineTo(size.width, size.height / 2f)
        lineTo(size.width / 2f, size.height)
        lineTo(0f, size.height / 2f)
        close()
    }

    @Test
    fun anOrbitBeamLightsTheBorderAndLeavesTheMiddleClear() {
        val alpha = render("orbit", BeamStyle.Large)
        assertTrue(lit(alpha) { x, y -> x < 6 || y < 6 || x >= width - 6 || y >= height - 6 } > 40)
        assertEquals(0, alpha(width / 2, height / 2))
    }

    @Test
    fun aLineBeamOnlyLightsTheBottomEdge() {
        val alpha = render("line", BeamStyle.Line)
        assertTrue(lit(alpha) { _, y -> y >= height - 6 } > 40)
        assertEquals(0, lit(alpha) { _, y -> y < 6 })
    }

    private fun render(name: String, style: BeamStyle): (Int, Int) -> Int {
        val image = ImageComposeScene(width, height, Density(2f)) {
            Box(Modifier.fillMaxSize().borderBeam(BeamShape.rounded(20), style))
        }.use { scene ->
            scene.render(0)
            scene.render(400_000_000)
        }
        save(name, image, style)
        val bitmap = Bitmap.makeFromImage(image)
        return { x, y -> bitmap.getColor(x, y) ushr 24 }
    }

    private fun save(name: String, beam: Image, style: BeamStyle) {
        val preview = ImageComposeScene(width, height, Density(2f)) {
            Box(Modifier.fillMaxSize().background(Color(0xFF1C1C1C)).borderBeam(BeamShape.rounded(20), style))
        }.use { scene ->
            scene.render(0)
            scene.render(400_000_000)
        }
        File("build/beam").mkdirs()
        File("build/beam/$name.png").writeBytes(preview.encodeToData(EncodedImageFormat.PNG)!!.bytes)
        File("build/beam/$name-alpha.png").writeBytes(beam.encodeToData(EncodedImageFormat.PNG)!!.bytes)
    }

    private fun lit(alpha: (Int, Int) -> Int, where: (Int, Int) -> Boolean): Int =
        (0 until width).sumOf { x -> (0 until height).count { y -> where(x, y) && alpha(x, y) > 50 } }
}
