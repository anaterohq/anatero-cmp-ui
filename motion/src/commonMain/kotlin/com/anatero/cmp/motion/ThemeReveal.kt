package com.anatero.cmp.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import kotlin.math.hypot
import kotlin.math.max

private const val RevealMillis = 650

/** Where the reveal starts: the control that changes the theme, marked with [themeRevealOrigin]. */
public class ThemeRevealOrigin internal constructor() {
    internal var coordinates: LayoutCoordinates? = null
}

/** The [ThemeRevealOrigin] of the nearest [ThemeReveal], null outside one. */
public val LocalThemeRevealOrigin: ProvidableCompositionLocal<ThemeRevealOrigin?> = staticCompositionLocalOf { null }

/** Marks this element as where a theme change starts its circle. Does nothing outside a [ThemeReveal]. */
public fun Modifier.themeRevealOrigin(origin: ThemeRevealOrigin?): Modifier =
    if (origin == null) this else onGloballyPositioned { origin.coordinates = it }

/**
 * Changes between light and dark with a circle: the new theme grows from the control marked with [themeRevealOrigin]
 * until it covers the screen, instead of the whole screen flashing at once.
 *
 * [content] is drawn with the theme it is handed, which follows [dark] once the old screen is captured. The old
 * screen stays on top as a still picture with a growing hole in it, so the app keeps running underneath. Under
 * [LocalReduceMotion], the theme changes at once.
 */
@Composable
public fun ThemeReveal(dark: Boolean, modifier: Modifier = Modifier, content: @Composable (dark: Boolean) -> Unit) {
    val origin = remember { ThemeRevealOrigin() }
    var shown by remember { mutableStateOf(dark) }
    var before by remember { mutableStateOf<ImageBitmap?>(null) }
    var center by remember { mutableStateOf(Offset.Zero) }
    val radius = remember { Animatable(0f) }
    val layer = rememberGraphicsLayer()
    var self by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val reduced by rememberUpdatedState(LocalReduceMotion.current)

    LaunchedEffect(dark) {
        if (dark == shown) return@LaunchedEffect
        if (reduced) {
            shown = dark
            return@LaunchedEffect
        }
        // Still showing the old theme: capture it before the content changes. Where capture fails, change at once.
        val picture = if (layer.size.width > 0) runCatching { layer.toImageBitmap() }.getOrNull() else null
        val area = Size(layer.size.width.toFloat(), layer.size.height.toFloat())
        center = startOf(origin.coordinates, self, area)
        radius.snapTo(0f)
        before = picture
        shown = dark
        if (picture == null) return@LaunchedEffect
        try {
            radius.animateTo(farthestCorner(center, area), tween(RevealMillis, easing = FastOutSlowInEasing))
        } finally {
            before = null
        }
    }

    Box(
        modifier
            .fillMaxSize()
            .onGloballyPositioned { self = it }
            .drawWithContent {
                layer.record { this@drawWithContent.drawContent() }
                drawLayer(layer)
                before?.let { picture ->
                    val hole = Path().apply { addOval(Rect(center, radius.value)) }
                    clipPath(hole, ClipOp.Difference) { drawImage(picture) }
                }
            },
    ) {
        CompositionLocalProvider(LocalThemeRevealOrigin provides origin) { content(shown) }
    }
}

/** The origin control's center in [self]'s space, or the top center when there is none. */
private fun startOf(control: LayoutCoordinates?, self: LayoutCoordinates?, area: Size): Offset {
    if (control != null && self != null && control.isAttached && self.isAttached) {
        val size = control.size
        return self.localPositionOf(control, Offset(size.width / 2f, size.height / 2f))
    }
    return Offset(area.width / 2f, 0f)
}

/** How far the circle grows: to the corner farthest from [center], so the last corner turns too. */
private fun farthestCorner(center: Offset, area: Size): Float {
    val dx = max(center.x, area.width - center.x)
    val dy = max(center.y, area.height - center.y)
    return hypot(dx, dy)
}
