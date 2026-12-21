package com.anatero.cmp.motion

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.requireLayoutCoordinates
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/** One loop of the shimmer: the light crosses in the first [ShimmerSweepMillis], then rests. */
public const val ShimmerCycleMillis: Int = 1_500

/** How long the light takes to cross the host, inside each [ShimmerCycleMillis]. */
public const val ShimmerSweepMillis: Int = 1_200

/**
 * The shimmer's two colours. [base] fills a shape still loading; [shine] is the band of light that crosses it. Use
 * veils of the theme's ink rather than solid colours, so a shape takes the tint of what it lies on, and make [shine]
 * a step lighter than [base] in both themes.
 */
@Immutable
public data class ShimmerColors(val base: Color, val shine: Color)

/** The [ShimmerColors] every [shimmer] shape draws with. Provide the theme's own once, near the root. */
public val LocalShimmerColors: ProvidableCompositionLocal<ShimmerColors> =
    staticCompositionLocalOf { ShimmerColors(base = Color(0x17000000), shine = Color(0x0A000000)) }

/** How wide the band of light is: this share of the host's width, and never under [MinBand]. */
private const val BandShare = 0.4f
private val MinBand = 240.dp

/** How far the band leans from upright, so it reads as light passing, not a bar sliding. */
private const val SlantRadians = (20 * PI / 180).toFloat()

/**
 * The light that sweeps a [ShimmerHost]'s shapes. Every shape under one host reads the same [phase], and the phase comes
 * from the frame clock's time, so two hosts on one screen sweep in step too.
 */
@Stable
internal class Shimmer(val moving: Boolean) {
    /** Where the loop is, 0 to 1, written every frame and read only while drawing: a frame redraws, never recomposes. */
    var phase by mutableFloatStateOf(0f)

    /** The host's box, which the band crosses from its start edge to its end edge. */
    var host: LayoutCoordinates? = null
}

internal val LocalShimmer = staticCompositionLocalOf<Shimmer?> { null }

/**
 * The space one band of light crosses: every [shimmer] shape inside it shows its own piece of the same band, so the light
 * runs across the whole screen at once, from the start edge to the end edge (right to left in Arabic and Hebrew).
 * It crosses in [ShimmerSweepMillis] and rests until [ShimmerCycleMillis]. Under [LocalReduceMotion], or when the
 * system turns animations off, the shapes stand still in [ShimmerColors.base].
 *
 * Wrap a screen's whole skeleton in one host, not each shape.
 */
@Composable
public fun ShimmerHost(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val moving = !LocalReduceMotion.current
    val shimmer = remember(moving) { Shimmer(moving) }
    if (moving) {
        LaunchedEffect(shimmer) {
            if (coroutineContext[MotionDurationScale]?.scaleFactor == 0f) return@LaunchedEffect
            while (true) {
                withFrameMillis { now -> shimmer.phase = (now % ShimmerCycleMillis) / ShimmerCycleMillis.toFloat() }
            }
        }
    }
    CompositionLocalProvider(LocalShimmer provides shimmer) {
        Box(modifier.onPlaced { shimmer.host = it }, content = content)
    }
}

/**
 * Fills this box's [shape] with [ShimmerColors.base], the shape of something still loading, and draws the
 * [ShimmerHost]'s band of light where it crosses. Outside a host the shape stands still. Size it like what it stands for.
 */
public fun Modifier.shimmer(shape: Shape = RectangleShape): Modifier = this then ShimmerElement(shape)

private data class ShimmerElement(val shape: Shape) : ModifierNodeElement<ShimmerNode>() {
    override fun create() = ShimmerNode(shape)

    override fun update(node: ShimmerNode) {
        node.shape = shape
        node.invalidateDraw()
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "shimmer"
        properties["shape"] = shape
    }
}

private class ShimmerNode(var shape: Shape) : Modifier.Node(), DrawModifierNode, CompositionLocalConsumerModifierNode {
    override fun ContentDrawScope.draw() {
        val colors = currentValueOf(LocalShimmerColors)
        val outline = shape.createOutline(size, layoutDirection, this)
        val shimmer = currentValueOf(LocalShimmer)
        val host = shimmer?.host
        val me = requireLayoutCoordinates()
        // One fill, never two: the colours are veils, and a band drawn over a filled shape would darken it.
        if (shimmer != null && shimmer.moving && host != null && host.isAttached && me.isAttached) {
            val origin = host.localPositionOf(me, Offset.Zero)
            val band = max(host.size.width * BandShare, MinBand.toPx())
            drawOutline(outline, shine(shimmer.phase, host.size, origin, band, layoutDirection, colors))
        } else {
            drawOutline(outline, colors.base)
        }
        drawContent()
    }
}

/**
 * The band at [phase], in the coordinates of a shape whose top start corner is at [origin] in the host: a gradient from
 * [ShimmerColors.base] through [ShimmerColors.shine] and back, [band] wide, slanted, outside it plain base.
 */
private fun shine(phase: Float, host: IntSize, origin: Offset, band: Float, direction: LayoutDirection, colors: ShimmerColors): Brush {
    val width = host.width.toFloat()
    val crossed = (phase * ShimmerCycleMillis / ShimmerSweepMillis).coerceAtMost(1f)
    // The band's middle, from the start edge: just outside it at the beginning, just outside the end edge when done.
    val along = -band / 2 + crossed * (width + band)
    val ltr = direction == LayoutDirection.Ltr
    val centre = Offset(if (ltr) along else width - along, host.height / 2f) - origin
    val half = Offset(cos(SlantRadians) * (if (ltr) 1f else -1f), sin(SlantRadians)) * (band / 2)
    return Brush.linearGradient(
        listOf(colors.base, colors.shine, colors.base),
        start = centre - half,
        end = centre + half,
    )
}
