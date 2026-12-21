package com.anatero.cmp.motion

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Beam variants. */
public enum class BeamStyle {
    /** Comet circling the whole border with a soft inner glow, for cards and inputs. */
    Large,

    /** Tighter, longer comet for small controls such as icon buttons and avatars. */
    Small,

    /** Glow sweeping back and forth along the bottom edge, for search bars. */
    Line,
}

/**
 * Outline the beam follows: `rounded(26)` (dp), `rounded(26.dp)`, `capsule`, `circle`, or `path { size -> ... }`
 * for any closed outline, drawn clockwise.
 */
public sealed interface BeamShape {
    public companion object {
        public fun rounded(radius: Number): BeamShape = Rounded(radius.toFloat().dp)

        public fun rounded(radius: Dp): BeamShape = Rounded(radius)

        public val capsule: BeamShape get() = Capsule
        public val circle: BeamShape get() = Circle

        /**
         * Any closed [outline], drawn clockwise. Two shapes made from the same lambda are equal, so calling this
         * inline keeps the beam's track across recompositions; a lambda made anew each time rebuilds it.
         */
        public fun path(outline: (Size) -> Path): BeamShape = Outline(outline)
    }
}

internal data class Rounded(val radius: Dp) : BeamShape
internal data object Capsule : BeamShape
internal data object Circle : BeamShape
internal data class Outline(val build: (Size) -> Path) : BeamShape

internal val BeamShape.cornerRadius: Float
    get() = when (this) {
        is Rounded -> radius.value
        Capsule, Circle -> 10_000f
        is Outline -> 0f
    }

/** Which way the beam travels around the border, judged along the top edge. */
public enum class BeamDirection(internal val shaderValue: Float) {
    /** Clockwise, the default. */
    LeftToRight(1f),

    /** Counter-clockwise. */
    RightToLeft(-1f),
}

/**
 * Animation timings, in seconds.
 *
 * @param rotateDuration one full lap, for [BeamStyle.Large] and [BeamStyle.Small]
 * @param lineDuration one there-and-back sweep, for [BeamStyle.Line]
 * @param fade fade in or out when `active` changes
 */
public data class BeamTiming(
    val rotateDuration: Double = 2.4,
    val lineDuration: Double = 2.0,
    val fade: Double = 0.6,
)

/** Green, blue, violet, pink and orange: the default. Ready-made palettes run from the beam's tail to its head; any `List<Color>` works the same way. */
public val colorfulBeam: List<Color> = listOf(
    Color(0.25f, 0.85f, 0.45f),
    Color(0.20f, 0.60f, 0.95f),
    Color(0.70f, 0.35f, 0.95f),
    Color(1.00f, 0.35f, 0.65f),
    Color(1.00f, 0.65f, 0.25f),
)

/** The rainbow, from blue to red. */
public val spectrumBeam: List<Color> = listOf(
    Color(0.26f, 0.50f, 0.96f),
    Color(0.25f, 0.70f, 0.90f),
    Color(0.25f, 0.82f, 0.85f),
    Color(0.25f, 0.78f, 0.40f),
    Color(0.98f, 0.74f, 0.20f),
    Color(0.98f, 0.52f, 0.22f),
    Color(0.92f, 0.28f, 0.25f),
)

/** Cyan, blue, magenta and pink. */
public val neonBeam: List<Color> = listOf(
    Color(0.00f, 0.90f, 1.00f),
    Color(0.30f, 0.40f, 1.00f),
    Color(0.85f, 0.20f, 1.00f),
    Color(1.00f, 0.20f, 0.60f),
)

/** Gold, coral, rose and violet. */
public val sunsetBeam: List<Color> = listOf(
    Color(1.00f, 0.78f, 0.30f),
    Color(1.00f, 0.50f, 0.30f),
    Color(1.00f, 0.30f, 0.45f),
    Color(0.70f, 0.30f, 0.90f),
)

/** Mint, sky, indigo and lilac. */
public val auroraBeam: List<Color> = listOf(
    Color(0.30f, 1.00f, 0.70f),
    Color(0.20f, 0.80f, 1.00f),
    Color(0.50f, 0.40f, 1.00f),
    Color(0.90f, 0.50f, 1.00f),
)

/** A cool silver glint, faded at both ends. */
public val silverBeam: List<Color> = listOf(
    Color(0.75f, 0.80f, 1.00f).copy(alpha = 0.2f),
    Color(0.90f, 0.93f, 1.00f),
    Color(0.75f, 0.80f, 1.00f).copy(alpha = 0.2f),
)

/** White, faded at both ends, for a dark surface. */
public val monoBeam: List<Color> = listOf(
    Color.White.copy(alpha = 0.25f),
    Color.White.copy(alpha = 0.9f),
    Color.White.copy(alpha = 0.25f),
)

/** One color, fading in and out along the beam's length. */
public fun singleColorBeam(color: Color): List<Color> =
    listOf(color.copy(alpha = 0.3f), color, color.copy(alpha = 0.3f))

internal const val MAX_BEAM_COLORS = 8

internal fun fitPalette(colors: List<Color>, max: Int = MAX_BEAM_COLORS): List<Color> {
    val src = colors.ifEmpty { listOf(Color.White) }
    if (src.size <= max) return src
    return List(max) { i -> src[i * (src.size - 1) / (max - 1)] }
}

internal class PackedPalette(val data: FloatArray, val count: Int)

internal fun packPalette(colors: List<Color>): PackedPalette {
    val fit = fitPalette(colors)
    val out = FloatArray(MAX_BEAM_COLORS * 4)
    fit.forEachIndexed { i, color ->
        val c = color.convert(ColorSpaces.Srgb)
        out[i * 4] = c.red
        out[i * 4 + 1] = c.green
        out[i * 4 + 2] = c.blue
        out[i * 4 + 3] = c.alpha
    }
    return PackedPalette(out, fit.size)
}

internal fun glowReach(style: BeamStyle): Float = when (style) {
    BeamStyle.Large -> 20f
    BeamStyle.Small -> 4f
    BeamStyle.Line -> 10f
}

internal fun beamArc(style: BeamStyle, length: Double? = null): Float =
    length?.toFloat()?.coerceIn(0.05f, 0.95f) ?: if (style == BeamStyle.Small) 0.5f else 0.36f
