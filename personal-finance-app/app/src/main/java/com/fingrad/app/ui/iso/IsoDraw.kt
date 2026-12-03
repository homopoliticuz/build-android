package com.fingrad.app.ui.iso

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

const val COS30 = 0.8660254f
const val SIN30 = 0.5f

/** Vertical squash of a circle seen in isometric projection (b / a of the ellipse). */
const val ISO_ELLIPSE_RATIO = 0.57735f

fun Color.lighten(f: Float): Color = lerp(this, Color.White, f.coerceIn(0f, 1f))
fun Color.darken(f: Float): Color = lerp(this, Color.Black, f.coerceIn(0f, 1f))

/** Isometric projection bound to a screen origin and a pixel size of one world unit. */
class IsoProjection(val origin: Offset, val unit: Float) {
    fun p(x: Float, y: Float, z: Float): Offset = Offset(
        origin.x + (x - y) * COS30 * unit,
        origin.y + (x + y) * SIN30 * unit - z * unit,
    )
}

fun polygon(pts: List<Offset>): Path = Path().apply {
    moveTo(pts[0].x, pts[0].y)
    for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
    close()
}

fun polygon(a: Offset, b: Offset, c: Offset): Path = polygon(listOf(a, b, c))
fun polygon(a: Offset, b: Offset, c: Offset, d: Offset): Path = polygon(listOf(a, b, c, d))

private fun verticalSpan(pts: List<Offset>): Pair<Float, Float> {
    var lo = Float.MAX_VALUE
    var hi = -Float.MAX_VALUE
    for (p in pts) {
        lo = min(lo, p.y)
        hi = max(hi, p.y)
    }
    return lo to max(hi, lo + 1f)
}

/**
 * Draws an axis-aligned box. Visible faces: top, "left" (facing +y) and "right" (facing +x).
 * Faces get gentle gradients and a light rim so the shapes look crisp and juicy.
 */
fun DrawScope.isoBox(
    iso: IsoProjection,
    x: Float, y: Float, z: Float,
    w: Float, d: Float, h: Float,
    color: Color,
    alpha: Float = 1f,
    topColor: Color = color.lighten(0.32f),
    rim: Boolean = true,
) {
    val x1 = x + w
    val y1 = y + d
    val z1 = z + h
    val l = listOf(iso.p(x, y1, z), iso.p(x1, y1, z), iso.p(x1, y1, z1), iso.p(x, y1, z1))
    val r = listOf(iso.p(x1, y1, z), iso.p(x1, y, z), iso.p(x1, y, z1), iso.p(x1, y1, z1))
    val t = listOf(iso.p(x, y, z1), iso.p(x1, y, z1), iso.p(x1, y1, z1), iso.p(x, y1, z1))
    if (h > 0.001f) {
        val left = polygon(l)
        val (lTop, lBottom) = verticalSpan(l)
        drawPath(left, Brush.verticalGradient(listOf(color.lighten(0.06f), color.darken(0.08f)), lTop, lBottom), alpha)
        val right = polygon(r)
        val (rTop, rBottom) = verticalSpan(r)
        drawPath(right, Brush.verticalGradient(listOf(color.darken(0.20f), color.darken(0.34f)), rTop, rBottom), alpha)
    }
    drawPath(polygon(t), topColor, alpha)
    if (rim) {
        val sw = max(1f, iso.unit * 0.025f)
        drawLine(Color.White.copy(alpha = 0.55f * alpha), t[3], t[2], sw)
        drawLine(Color.White.copy(alpha = 0.40f * alpha), t[2], t[1], sw)
        if (h > 0.001f) drawLine(Color.White.copy(alpha = 0.22f * alpha), r[0], r[3], sw)
    }
}

/** A flat parallelogram on a vertical face, used for windows. */
fun DrawScope.isoWindowLeft(iso: IsoProjection, x: Float, y: Float, z: Float, w: Float, h: Float, color: Color) {
    drawPath(polygon(iso.p(x, y, z), iso.p(x + w, y, z), iso.p(x + w, y, z + h), iso.p(x, y, z + h)), color)
}

fun DrawScope.isoWindowRight(iso: IsoProjection, x: Float, y: Float, z: Float, d: Float, h: Float, color: Color) {
    drawPath(polygon(iso.p(x, y, z), iso.p(x, y + d, z), iso.p(x, y + d, z + h), iso.p(x, y, z + h)), color)
}

/**
 * Vertical cylinder in screen space. [base] is the centre of the bottom ellipse.
 */
fun DrawScope.isoCylinder(
    base: Offset,
    rx: Float,
    height: Float,
    color: Color,
    alpha: Float = 1f,
    ry: Float = rx * ISO_ELLIPSE_RATIO,
    topColor: Color = color.lighten(0.30f),
) {
    val topY = base.y - height
    if (height > 0.5f) {
        val side = Path().apply {
            moveTo(base.x - rx, topY)
            lineTo(base.x - rx, base.y)
            arcTo(Rect(base.x - rx, base.y - ry, base.x + rx, base.y + ry), 180f, -180f, false)
            lineTo(base.x + rx, topY)
            close()
        }
        drawPath(
            side,
            Brush.horizontalGradient(
                0f to color.darken(0.10f),
                0.35f to color.lighten(0.12f),
                0.55f to color,
                1f to color.darken(0.34f),
                startX = base.x - rx,
                endX = base.x + rx,
            ),
            alpha,
        )
    }
    drawOval(topColor, Offset(base.x - rx, topY - ry), Size(rx * 2, ry * 2), alpha)
    drawOval(
        Color.White.copy(alpha = 0.45f * alpha),
        Offset(base.x - rx, topY - ry),
        Size(rx * 2, ry * 2),
        style = Stroke(width = max(1f, rx * 0.04f)),
    )
}

data class PieSlice(val fraction: Float, val color: Color)

/**
 * Isometric 3D pie. Angles start at the top and go clockwise. The [selected] slice is lifted.
 */
fun DrawScope.isoPie(
    center: Offset,
    rx: Float,
    ry: Float,
    depth: Float,
    slices: List<PieSlice>,
    selected: Int?,
    lift: Float,
    sweepProgress: Float = 1f,
) {
    if (slices.isEmpty()) return
    val angles = ArrayList<Pair<Float, Float>>(slices.size)
    var a = -90f
    for (s in slices) {
        val sweep = s.fraction * 360f * sweepProgress
        angles += a to a + sweep
        a += sweep
    }
    // base shadow
    drawOval(
        Color.Black.copy(alpha = 0.10f),
        Offset(center.x - rx * 1.02f, center.y + depth - ry * 0.9f),
        Size(rx * 2.04f, ry * 2.1f),
    )
    val order = slices.indices.filter { it != selected } + listOfNotNull(selected)
    for (i in order) {
        val (a0, a1) = angles[i]
        if (a1 - a0 <= 0.01f) continue
        val dy = if (i == selected) -lift else 0f
        drawPieSlice(Offset(center.x, center.y + dy), rx, ry, depth, a0, a1, slices[i].color, raised = i == selected)
    }
}

private fun pointOn(c: Offset, rx: Float, ry: Float, deg: Float): Offset {
    val r = Math.toRadians(deg.toDouble())
    return Offset(c.x + rx * cos(r).toFloat(), c.y + ry * sin(r).toFloat())
}

private fun DrawScope.drawPieSlice(
    c: Offset, rx: Float, ry: Float, depth: Float,
    a0: Float, a1: Float, color: Color, raised: Boolean,
) {
    val topRect = Rect(c.x - rx, c.y - ry, c.x + rx, c.y + ry)
    val bottomRect = topRect.translate(0f, depth)
    val wallColor = color.darken(0.22f)
    // Radial faces, only those facing the viewer, visible when the slice is lifted.
    if (raised) {
        val bottomC = Offset(c.x, c.y + depth)
        if (cos(Math.toRadians(a0.toDouble())) < 0) {
            val e = pointOn(c, rx, ry, a0)
            drawPath(polygon(c, e, Offset(e.x, e.y + depth), bottomC), color.darken(0.32f))
        }
        if (cos(Math.toRadians(a1.toDouble())) > 0) {
            val e = pointOn(c, rx, ry, a1)
            drawPath(polygon(c, e, Offset(e.x, e.y + depth), bottomC), color.darken(0.38f))
        }
    }
    // Front wall: part of the rim between 0° and 180° (the near half of the ellipse).
    val s = max(a0, 0f)
    val e = min(a1, 180f)
    if (e > s) {
        val wall = Path().apply {
            val p0 = pointOn(c, rx, ry, s)
            moveTo(p0.x, p0.y)
            arcTo(topRect, s, e - s, false)
            val p1 = pointOn(Offset(c.x, c.y + depth), rx, ry, e)
            lineTo(p1.x, p1.y)
            arcTo(bottomRect, e, -(e - s), false)
            close()
        }
        drawPath(
            wall,
            Brush.horizontalGradient(
                listOf(wallColor.lighten(0.10f), wallColor, wallColor.darken(0.18f)),
                startX = c.x - rx,
                endX = c.x + rx,
            ),
        )
    }
    // Top
    val top = Path().apply {
        moveTo(c.x, c.y)
        val p = pointOn(c, rx, ry, a0)
        lineTo(p.x, p.y)
        arcTo(topRect, a0, a1 - a0, false)
        close()
    }
    drawPath(
        top,
        Brush.linearGradient(
            listOf(color.lighten(0.22f), color),
            start = Offset(c.x - rx, c.y - ry),
            end = Offset(c.x + rx, c.y + ry),
        ),
    )
    drawPath(top, Color.White.copy(alpha = 0.85f), style = Stroke(width = max(1.5f, rx * 0.012f)))
}

/** Oblique 3D progress bar laid out horizontally. */
fun DrawScope.isoProgressBar(
    topLeft: Offset,
    width: Float,
    height: Float,
    depth: Float,
    progress: Float,
    doneColor: Color,
    restColor: Color,
) {
    val skew = depth * 1.2f
    val frontTop = topLeft.y + depth
    val doneW = (width - skew) * progress.coerceIn(0f, 1f)
    fun segment(x0: Float, x1: Float, color: Color) {
        if (x1 - x0 < 0.5f) return
        drawRect(
            Brush.verticalGradient(listOf(color, color.darken(0.14f)), frontTop, frontTop + height),
            Offset(x0, frontTop),
            Size(x1 - x0, height),
        )
        drawPath(
            polygon(
                Offset(x0, frontTop), Offset(x0 + skew, topLeft.y),
                Offset(x1 + skew, topLeft.y), Offset(x1, frontTop),
            ),
            color.lighten(0.30f),
        )
    }
    val x0 = topLeft.x
    val xEnd = topLeft.x + width - skew
    segment(x0 + doneW, xEnd, restColor)
    segment(x0, x0 + doneW, doneColor)
    val endColor = if (progress >= 0.999f) doneColor else restColor
    drawPath(
        polygon(
            Offset(xEnd, frontTop), Offset(xEnd + skew, topLeft.y),
            Offset(xEnd + skew, topLeft.y + height), Offset(xEnd, frontTop + height),
        ),
        endColor.darken(0.28f),
    )
    if (doneW > 2f && progress < 0.999f) {
        drawLine(Color.White.copy(alpha = 0.8f), Offset(x0 + doneW, frontTop + height), Offset(x0 + doneW, frontTop), 2f)
        drawLine(Color.White.copy(alpha = 0.8f), Offset(x0 + doneW, frontTop), Offset(x0 + doneW + skew, topLeft.y), 2f)
    }
}
