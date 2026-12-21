package com.anatero.cmp.motion

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** The outline a [ShapeLoader] travels around. */
public enum class LoaderShape {
    /** A plain ring. */
    Circle,

    /** A five-pointed star. */
    Star,

    /** A shield that ticks itself. */
    Shield,
}

internal class LoaderGeometry(val outline: Path, val sign: Path?)

internal fun LoaderShape.geometry(size: Size, inset: Float): LoaderGeometry {
    val side = min(size.width, size.height)
    val box = Rect(
        offset = Offset((size.width - side) / 2f + inset, (size.height - side) / 2f + inset),
        size = Size(side - 2 * inset, side - 2 * inset),
    )
    fun at(x: Float, y: Float) = Offset(box.left + x * box.width, box.top + y * box.height)
    return when (this) {
        LoaderShape.Circle -> LoaderGeometry(ring(box), null)
        LoaderShape.Star -> LoaderGeometry(star(box), null)
        LoaderShape.Shield -> LoaderGeometry(shield(::at), tick(listOf(at(0.34f, 0.49f), at(0.45f, 0.60f), at(0.66f, 0.37f))))
    }
}

private fun ring(box: Rect) = Path().apply {
    val c = box.center
    val r = box.width / 2f
    moveTo(c.x, c.y - r)
    arcTo(box, -90f, 180f, false)
    arcTo(box, 90f, 180f, false)
    close()
}

private fun star(box: Rect) = Path().apply {
    val c = Offset(box.center.x, box.top + box.height * 0.53f)
    val outer = box.width * 0.5f
    val inner = outer * 0.45f
    for (i in 0 until 10) {
        val angle = -PI / 2 + i * PI / 5
        val r = if (i % 2 == 0) outer else inner
        val x = c.x + (r * cos(angle)).toFloat()
        val y = c.y + (r * sin(angle)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private fun shield(at: (Float, Float) -> Offset) = Path().apply {
    fun move(p: Offset) = moveTo(p.x, p.y)
    fun line(p: Offset) = lineTo(p.x, p.y)
    fun curve(a: Offset, b: Offset, p: Offset) = cubicTo(a.x, a.y, b.x, b.y, p.x, p.y)
    move(at(0.5f, 0.03f))
    curve(at(0.64f, 0.12f), at(0.78f, 0.16f), at(0.9f, 0.16f))
    line(at(0.9f, 0.47f))
    curve(at(0.9f, 0.73f), at(0.72f, 0.89f), at(0.5f, 0.97f))
    curve(at(0.28f, 0.89f), at(0.1f, 0.73f), at(0.1f, 0.47f))
    line(at(0.1f, 0.16f))
    curve(at(0.22f, 0.16f), at(0.36f, 0.12f), at(0.5f, 0.03f))
    close()
}

private fun tick(points: List<Offset>) = Path().apply {
    moveTo(points.first().x, points.first().y)
    points.drop(1).forEach { lineTo(it.x, it.y) }
}

/** The closed outline of this shape inside [size], drawn clockwise from its top. */
public fun LoaderShape.outline(size: Size): Path = geometry(size, inset = 0f).outline
