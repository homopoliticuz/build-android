package com.fingrad.app.ui.iso

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min

/** One column of a stacked chart; [parts] go from the bottom up. */
@Immutable
data class IsoStack(val parts: List<Pair<Long, Color>>, val label: String, val highlight: Boolean = false) {
    val total: Long get() = parts.sumOf { it.first }
}

enum class StackLook { BANKNOTES, BLOCKS }

/**
 * Evenly spaced isometric columns with labels underneath.
 * BANKNOTES draws each column as a pack of notes (income), BLOCKS as plain blocks (spending).
 */
@Composable
fun IsoStackChart(
    stacks: List<IsoStack>,
    modifier: Modifier = Modifier,
    height: Dp = 150.dp,
    look: StackLook = StackLook.BLOCKS,
    emptyColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    dimOthers: Boolean = true,
) {
    val max = max(1L, stacks.maxOfOrNull { it.total } ?: 1L)
    Column(modifier) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(height),
        ) {
            if (stacks.isEmpty()) return@Canvas
            val slot = size.width / stacks.size
            val w = if (look == StackLook.BANKNOTES) 1.5f else 1f
            val d = if (look == StackLook.BANKNOTES) 0.8f else 1f
            val u = slot * 0.62f / ((w + d) * COS30)
            val baseY = size.height - (w + d) * SIN30 * u - 2f
            val maxH = (baseY - 6f) / u
            stacks.forEachIndexed { i, s ->
                val cx = slot * (i + 0.5f) - (w - d) * COS30 * u / 2f
                val iso = IsoProjection(Offset(cx, baseY), u)
                val alpha = if (dimOthers && stacks.any { it.highlight } && !s.highlight) 0.65f else 1f
                if (s.total <= 0) {
                    isoBox(iso, 0f, 0f, 0f, w, d, 0.06f, emptyColor)
                    return@forEachIndexed
                }
                var z = 0f
                s.parts.filter { it.first > 0 }.forEach { (value, color) ->
                    val h = max(0.08f, maxH * value / max)
                    isoBox(iso, 0f, 0f, z, w, d, h, color, alpha)
                    if (look == StackLook.BANKNOTES) noteLines(iso, w, d, z, h, color, alpha)
                    z += h
                }
                if (look == StackLook.BANKNOTES) {
                    // Paper band across the top of the pack.
                    val bx = w * 0.42f
                    drawPath(
                        polygon(iso.p(bx, 0f, z), iso.p(bx + w * 0.16f, 0f, z), iso.p(bx + w * 0.16f, d, z), iso.p(bx, d, z)),
                        Color.White.copy(alpha = 0.55f * alpha),
                    )
                    drawPath(
                        polygon(iso.p(bx, d, z), iso.p(bx + w * 0.16f, d, z), iso.p(bx + w * 0.16f, d, 0f), iso.p(bx, d, 0f)),
                        Color.White.copy(alpha = 0.30f * alpha),
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth()) {
            stacks.forEach { s ->
                Text(
                    s.label,
                    Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (s.highlight) FontWeight.Bold else FontWeight.Normal,
                    color = if (s.highlight) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Fine horizontal lines on the sides of a pack: the edges of individual notes. */
private fun DrawScope.noteLines(iso: IsoProjection, w: Float, d: Float, z: Float, h: Float, color: Color, alpha: Float) {
    val step = 0.16f
    var zz = z + step
    val line = color.darken(0.25f).copy(alpha = 0.35f * alpha)
    val sw = max(1f, iso.unit * 0.025f)
    while (zz < z + h - step / 2) {
        drawLine(line, iso.p(0f, d, zz), iso.p(w, d, zz), sw)
        drawLine(line, iso.p(w, d, zz), iso.p(w, 0f, zz), sw)
        zz += step
    }
}

/** Stack of coins standing on [base] (centre of the bottom ellipse). */
fun DrawScope.coinStack(base: Offset, rx: Float, height: Float, color: Color, alpha: Float = 1f) {
    val ry = rx * ISO_ELLIPSE_RATIO
    val coin = max(3f, rx * 0.16f)
    val side = color.darken(0.12f)
    val h = max(coin, height)
    // Body
    val body = Path().apply {
        moveTo(base.x - rx, base.y - h)
        lineTo(base.x - rx, base.y)
        arcTo(androidx.compose.ui.geometry.Rect(base.x - rx, base.y - ry, base.x + rx, base.y + ry), 180f, -180f, false)
        lineTo(base.x + rx, base.y - h)
        close()
    }
    drawPath(body, side, alpha)
    // Right half in shade
    val shade = Path().apply {
        moveTo(base.x + rx * 0.35f, base.y - h + ry * 0.94f)
        lineTo(base.x + rx * 0.35f, base.y + ry * 0.94f)
        arcTo(androidx.compose.ui.geometry.Rect(base.x - rx, base.y - ry, base.x + rx, base.y + ry), 70f, -70f, false)
        lineTo(base.x + rx, base.y - h)
        close()
    }
    drawPath(shade, color.darken(0.28f), alpha)
    // Coin edges
    var y = base.y - coin
    val edge = color.darken(0.4f).copy(alpha = 0.35f * alpha)
    while (y > base.y - h + coin / 2) {
        drawArc(
            edge, 0f, 180f, false,
            Offset(base.x - rx, y - ry), Size(rx * 2, ry * 2),
            style = Stroke(max(1f, rx * 0.03f)),
        )
        y -= coin
    }
    // Top face
    drawOval(color.lighten(0.25f), Offset(base.x - rx, base.y - h - ry), Size(rx * 2, ry * 2), alpha)
    drawOval(
        color.darken(0.1f).copy(alpha = 0.6f * alpha),
        Offset(base.x - rx * 0.62f, base.y - h - ry * 0.62f),
        Size(rx * 1.24f, ry * 1.24f),
        style = Stroke(max(1f, rx * 0.05f)),
    )
}

/** Isometric staircase towards a flag; [progress] fills the steps from the bottom. */
fun DrawScope.goalStairs(progress: Float, color: Color, empty: Color, steps: Int = 6) {
    val stepW = 1.1f
    val stepH = 0.62f
    val depth = 2.4f
    val lenX = steps * stepW
    val u = min(size.width / ((lenX + depth) * COS30 * 1.08f), size.height / (steps * stepH + 2.6f + (lenX + depth) * SIN30))
    val totalW = (lenX + depth) * COS30 * u
    val origin = Offset(size.width / 2 - totalW / 2 + depth * COS30 * u, size.height - (lenX + depth) * SIN30 * u - 4f)
    val iso = IsoProjection(origin, u)
    val filled = (progress.coerceIn(0f, 1f) * steps).toInt().let { if (progress >= 1f) steps else it }
    // Steps rise towards the back (x decreases) so the flag stands at the far, higher end.
    for (i in steps - 1 downTo 0) {
        val x = (steps - 1 - i) * stepW
        val h = (i + 1) * stepH
        val c = if (i < filled) color.lighten(0.08f * (steps - i) / steps) else empty
        isoBox(iso, x, 0f, 0f, stepW, depth, h, c)
    }
    // Flag on the top step
    val top = steps * stepH
    val pole0 = iso.p(stepW * 0.45f, depth * 0.5f, top)
    val pole1 = iso.p(stepW * 0.45f, depth * 0.5f, top + 2.2f)
    drawLine(color.darken(0.45f), pole0, pole1, max(2f, u * 0.08f))
    val f1 = iso.p(stepW * 0.45f + 1.1f, depth * 0.5f, top + 1.95f)
    val f2 = iso.p(stepW * 0.45f, depth * 0.5f, top + 1.45f)
    drawPath(polygon(pole1, f1, f2), if (progress >= 1f) color else Palette_Flag)
}

private val Palette_Flag = Color(0xFFD64545)

/**
 * A pile of debt: [total] bricks, the paid share drawn as faint ghosts that are already "removed".
 */
fun DrawScope.debtPile(paidShare: Float, color: Color, ghost: Color, rows: Int = 5, cols: Int = 3) {
    val bw = 1.6f
    val bd = 1.6f
    val bh = 0.55f
    val lenX = cols * bw
    val lenY = bd
    val u = min(size.width / ((lenX + lenY) * COS30 * 1.15f), size.height / (rows * bh + (lenX + lenY) * SIN30 + 0.4f))
    val origin = Offset(size.width / 2 - (lenX - lenY) * COS30 * u / 2, size.height - (lenX + lenY) * SIN30 * u - 3f)
    val iso = IsoProjection(origin, u)
    val total = rows * cols
    val left = ((1f - paidShare.coerceIn(0f, 1f)) * total).let { kotlin.math.ceil(it).toInt() }
    var n = 0
    for (r in 0 until rows) {
        for (c in 0 until cols) {
            val solid = n < left
            val gap = 0.06f
            isoBox(iso, c * bw + gap, gap, r * bh, bw - gap * 2, bd - gap * 2, bh - gap, if (solid) color else ghost)
            n++
        }
    }
}
