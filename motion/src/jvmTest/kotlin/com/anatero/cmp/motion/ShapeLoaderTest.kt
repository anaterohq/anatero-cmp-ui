package com.anatero.cmp.motion

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.use
import org.jetbrains.skia.Bitmap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class ShapeLoaderTest {
    @Test
    fun everyShapeDrawsItsComet() {
        LoaderShape.entries.forEach { shape ->
            val image = ImageComposeScene(200, 200, Density(2f)) {
                ShapeLoader(Modifier.size(100.dp), shape = shape, track = Color.Transparent)
            }.use { scene ->
                scene.render(0)
                scene.render(600_000_000)
            }
            val bitmap = Bitmap.makeFromImage(image)
            val lit = (0 until 200).sumOf { x -> (0 until 200).count { y -> (bitmap.getColor(x, y) ushr 24) > 80 } }
            assertTrue(lit > 200, "$shape lit $lit pixels")
        }
    }

    @Test
    fun everyShapesCometTravels() {
        LoaderShape.entries.forEach { shape ->
            runComposeUiTest {
                mainClock.autoAdvance = false
                setContent { ShapeLoader(Modifier.size(100.dp).testTag("loader"), shape = shape, track = Color.Transparent) }
                mainClock.advanceTimeBy(200)
                val first = pixels()
                mainClock.advanceTimeBy(350)
                val later = pixels()
                assertTrue(lit(first) > 100, "$shape draws at first: ${lit(first)}")
                assertTrue(lit(later) > 100, "$shape draws later: ${lit(later)}")
                assertNotEquals(first.buffer.toList(), later.buffer.toList(), "$shape moves")
            }
        }
    }

    @Test
    fun withReduceMotionEveryShapeStandsStillAndStillDraws() {
        LoaderShape.entries.forEach { shape ->
            runComposeUiTest {
                mainClock.autoAdvance = false
                setContent {
                    CompositionLocalProvider(LocalReduceMotion provides true) {
                        ShapeLoader(Modifier.size(100.dp).testTag("loader"), shape = shape, track = Color.Transparent)
                    }
                }
                mainClock.advanceTimeBy(200)
                val first = pixels()
                mainClock.advanceTimeBy(350)
                val later = pixels()
                mainClock.advanceTimeBy(1_100)
                val last = pixels()
                assertTrue(lit(first) > 100, "$shape draws: ${lit(first)}")
                assertEquals(first.buffer.toList(), later.buffer.toList(), "$shape stands still")
                assertEquals(first.buffer.toList(), last.buffer.toList(), "$shape stands still")
            }
        }
    }

    @Test
    fun withReduceMotionTheShieldsTickIsDrawnWhole() = runComposeUiTest {
        mainClock.autoAdvance = false
        setContent {
            CompositionLocalProvider(LocalReduceMotion provides true) {
                ShapeLoader(Modifier.size(100.dp).testTag("loader"), shape = LoaderShape.Shield, track = Color.Transparent)
            }
        }
        mainClock.advanceTimeBy(100)
        val map = pixels()
        val middle = (map.width * 3 / 8 until map.width * 5 / 8).sumOf { x ->
            (map.height * 3 / 8 until map.height * 5 / 8).count { y -> map[x, y].alpha > 0.3f }
        }
        assertTrue(middle > 20, "the tick shows inside the shield: $middle pixels")
    }

    private fun ComposeUiTest.pixels(): PixelMap = onNodeWithTag("loader").captureToImage().toPixelMap()

    private fun lit(map: PixelMap): Int =
        (0 until map.width).sumOf { x -> (0 until map.height).count { y -> map[x, y].alpha > 0.3f } }
}
