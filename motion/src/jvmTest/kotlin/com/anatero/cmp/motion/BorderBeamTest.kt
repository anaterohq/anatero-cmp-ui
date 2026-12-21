package com.anatero.cmp.motion

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class BorderBeamTest {
    @Test
    fun aRunningBeamMoves() = runComposeUiTest {
        mainClock.autoAdvance = false
        setContent { Box(Modifier.size(200.dp, 100.dp).testTag("beam").borderBeam()) }
        mainClock.advanceTimeBy(200)
        val first = pixels()
        mainClock.advanceTimeBy(400)
        val later = pixels()
        assertTrue(glow(first) > 0f, "the beam draws")
        assertNotEquals(first.buffer.toList(), later.buffer.toList(), "the beam moves")
    }

    @Test
    fun withReduceMotionTheBeamStandsStill() = runComposeUiTest {
        mainClock.autoAdvance = false
        setContent {
            CompositionLocalProvider(LocalReduceMotion provides true) {
                Box(Modifier.size(200.dp, 100.dp).testTag("beam").borderBeam())
            }
        }
        mainClock.advanceTimeBy(200)
        val first = pixels()
        mainClock.advanceTimeBy(400)
        val later = pixels()
        mainClock.advanceTimeBy(2_000)
        val last = pixels()
        assertTrue(glow(first) > 0f, "the beam still draws")
        assertEquals(first.buffer.toList(), later.buffer.toList(), "nothing moves")
        assertEquals(first.buffer.toList(), last.buffer.toList(), "nothing moves")
    }

    @Test
    fun anInactiveBeamFadesOutThenStops() = runComposeUiTest {
        val active = mutableStateOf(true)
        mainClock.autoAdvance = false
        setContent { Box(Modifier.size(200.dp, 100.dp).testTag("beam").borderBeam(active = active.value)) }
        mainClock.advanceTimeBy(300)
        val on = glow(pixels())

        active.value = false
        mainClock.advanceTimeBy(250)
        val fading = glow(pixels())
        assertTrue(fading > 0f && fading < on, "fading: $fading, against $on while active")

        mainClock.advanceTimeBy(1_000)
        val off = pixels()
        assertEquals(0f, glow(off), "faded out")
        mainClock.autoAdvance = true
        waitForIdle()
        assertEquals(off.buffer.toList(), pixels().buffer.toList(), "stopped: nothing left to draw")
    }

    @Test
    fun aPathShapeKeepsItsTrackAcrossRecompositions() = runComposeUiTest {
        var builds = 0
        val diamond: (Size) -> Path = { size ->
            builds++
            Path().apply {
                moveTo(size.width / 2f, 0f)
                lineTo(size.width, size.height / 2f)
                lineTo(size.width / 2f, size.height)
                lineTo(0f, size.height / 2f)
                close()
            }
        }
        val intensity = mutableStateOf(1.0)
        mainClock.autoAdvance = false
        setContent {
            Box(
                Modifier.size(200.dp, 100.dp).testTag("beam")
                    .borderBeam(shape = BeamShape.path(diamond), intensity = intensity.value),
            )
        }
        mainClock.advanceTimeBy(100)
        val first = builds
        repeat(5) {
            intensity.value = 0.5 + it * 0.1
            mainClock.advanceTimeBy(100)
        }
        assertEquals(1, first, "built once to draw")
        assertEquals(first, builds, "recomposing with a new BeamShape.path of the same lambda keeps the track")
    }

    @Test
    fun pathShapesFromTheSameLambdaAreEqual() {
        val outline: (Size) -> Path = { Path() }
        assertEquals(BeamShape.path(outline), BeamShape.path(outline))
        assertNotEquals(BeamShape.path(outline), BeamShape.path { Path() })
    }

    @Test
    fun theShadersCompileFromManyThreadsAtOnce() {
        val pool = Executors.newFixedThreadPool(8)
        try {
            val tasks = List(32) { i -> Callable { shaderBeamRenderer(if (i % 2 == 0) BEAM_SHADER else BEAM_PATH_SHADER) } }
            pool.invokeAll(tasks).forEach { assertNotNull(it.get()) }
        } finally {
            pool.shutdown()
        }
    }

    private fun ComposeUiTest.pixels(): PixelMap = onNodeWithTag("beam").captureToImage().toPixelMap()

    private fun glow(map: PixelMap): Float =
        (0 until map.width).sumOf { x -> (0 until map.height).sumOf { y -> map[x, y].alpha.toDouble() } }.toFloat()
}
