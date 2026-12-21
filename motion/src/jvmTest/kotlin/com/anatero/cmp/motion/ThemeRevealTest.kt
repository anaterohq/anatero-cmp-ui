package com.anatero.cmp.motion

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ThemeRevealTest {

    @Test
    fun theNewThemeGrowsFromTheButtonUntilItCoversTheScreen() = runComposeUiTest {
        val dark = mutableStateOf(false)
        mainClock.autoAdvance = false
        setContent {
            Box(Modifier.size(400.dp).testTag("screen")) {
                ThemeReveal(dark.value) { shown ->
                    Box(Modifier.fillMaxSize().background(if (shown) Color.Black else Color.White)) {
                        // The theme button, in the top start corner.
                        Box(Modifier.size(10.dp).themeRevealOrigin(LocalThemeRevealOrigin.current))
                    }
                }
            }
        }
        mainClock.advanceTimeByFrame()

        dark.value = true
        mainClock.advanceTimeBy(300)
        val halfway = onNodeWithTag("screen").captureToImage().toPixelMap()
        assertEquals(Color.Black, halfway[20, 20], "near the button, the new theme is in")
        assertEquals(Color.White, halfway[halfway.width - 5, halfway.height - 5], "the far corner still shows the old one")

        mainClock.advanceTimeBy(1_000)
        val after = onNodeWithTag("screen").captureToImage().toPixelMap()
        assertEquals(Color.Black, after[after.width - 5, after.height - 5], "in the end, the whole screen has turned")
    }

    @Test
    fun withReduceMotionTheThemeChangesAtOnce() = runComposeUiTest {
        val dark = mutableStateOf(false)
        mainClock.autoAdvance = false
        setContent {
            CompositionLocalProvider(LocalReduceMotion provides true) {
                Box(Modifier.size(400.dp).testTag("screen")) {
                    ThemeReveal(dark.value) { shown ->
                        Box(Modifier.fillMaxSize().background(if (shown) Color.Black else Color.White))
                    }
                }
            }
        }
        mainClock.advanceTimeByFrame()

        dark.value = true
        mainClock.advanceTimeBy(50)
        val soon = onNodeWithTag("screen").captureToImage().toPixelMap()
        assertEquals(Color.Black, soon[soon.width - 5, soon.height - 5], "no circle: the far corner has turned already")
    }
}
