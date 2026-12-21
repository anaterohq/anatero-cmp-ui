package com.anatero.cmp.motion

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * A surface with a hairline border and an animated beam around any content.
 *
 * @param surface background fill, `null` for none
 * @param borderColor hairline border drawn inside the shape
 * @param length share of the lap the beam covers, 0.05 to 0.95; `null` keeps the style's own
 */
@Composable
public fun BorderBeam(
    style: BeamStyle,
    modifier: Modifier = Modifier,
    shape: BeamShape = BeamShape.rounded(26),
    direction: BeamDirection = BeamDirection.LeftToRight,
    active: Boolean = true,
    colors: List<Color> = colorfulBeam,
    intensity: Double = 1.0,
    timing: BeamTiming = BeamTiming(),
    length: Double? = null,
    surface: Color? = Color(0.11f, 0.11f, 0.11f),
    borderColor: Color = Color.White.copy(alpha = 0.08f),
    content: @Composable BoxScope.() -> Unit,
) {
    val outline = remember(shape) { shape.toComposeShape() }
    Box(
        modifier = modifier
            .then(if (surface != null) Modifier.background(surface, outline) else Modifier)
            .border(1.dp, borderColor, outline)
            .borderBeam(
                shape = shape,
                style = style,
                direction = direction,
                active = active,
                colors = colors,
                intensity = intensity,
                timing = timing,
                length = length,
            ),
        content = content,
    )
}

/** [BorderBeam] with [BeamStyle.Large]. */
@Composable
public fun BorderBeam(
    modifier: Modifier = Modifier,
    shape: BeamShape = BeamShape.rounded(26),
    direction: BeamDirection = BeamDirection.LeftToRight,
    active: Boolean = true,
    colors: List<Color> = colorfulBeam,
    intensity: Double = 1.0,
    timing: BeamTiming = BeamTiming(),
    length: Double? = null,
    surface: Color? = Color(0.11f, 0.11f, 0.11f),
    borderColor: Color = Color.White.copy(alpha = 0.08f),
    content: @Composable BoxScope.() -> Unit,
) {
    BorderBeam(
        style = BeamStyle.Large,
        modifier = modifier,
        shape = shape,
        direction = direction,
        active = active,
        colors = colors,
        intensity = intensity,
        timing = timing,
        length = length,
        surface = surface,
        borderColor = borderColor,
        content = content,
    )
}

private fun BeamShape.toComposeShape(): Shape = when (this) {
    is Rounded -> RoundedCornerShape(radius)
    Capsule -> RoundedCornerShape(percent = 50)
    Circle -> CircleShape
    is Outline -> GenericShape { size, _ -> addPath(build(size)) }
}
