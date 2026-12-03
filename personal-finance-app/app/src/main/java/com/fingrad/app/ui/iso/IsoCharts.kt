package com.fingrad.app.ui.iso

import kotlin.math.roundToInt
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.layout
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.fingrad.app.domain.BarItem
import com.fingrad.app.domain.Currency
import com.fingrad.app.domain.Money
import com.fingrad.app.ui.theme.LocalDarkTheme
import com.fingrad.app.ui.theme.Palette
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/** 0 → 1 entrance animation, restarted whenever [key] changes. */
@Composable
fun rememberAppear(key: Any?, durationMs: Int = 900): Float {
    val anim = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { anim.animateTo(1f, tween(durationMs, easing = FastOutSlowInEasing)) }
    return anim.value
}

@Composable
private fun neutralTile(): Color = if (LocalDarkTheme.current) Color(0xFF34406A) else Color(0xFFCAD7EE)

@Composable
private fun slabColor(): Color = if (LocalDarkTheme.current) Color(0xFF26314F) else Color(0xFFDDE7F8)

@Composable
private fun labelColor(): Color = if (LocalDarkTheme.current) Color(0xFFEFF3FF) else Palette.Navy

private fun DrawScope.drawCenteredText(
    tm: TextMeasurer,
    text: String,
    center: Offset,
    color: Color,
    size: TextUnit,
    weight: FontWeight = FontWeight.Bold,
    anchorBottom: Boolean = false,
) {
    val layout = tm.measure(AnnotatedString(text), TextStyle(fontSize = size, fontWeight = weight, color = color))
    val x = center.x - layout.size.width / 2f
    val y = if (anchorBottom) center.y - layout.size.height else center.y - layout.size.height / 2f
    drawText(layout, topLeft = Offset(x, y))
}

private fun DrawScope.drawBubble(tm: TextMeasurer, text: String, anchor: Offset, bg: Color) {
    val layout = tm.measure(AnnotatedString(text), TextStyle(fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color.White))
    val padH = 10.sp.toPx()
    val padV = 5.sp.toPx()
    val w = layout.size.width + padH * 2
    val h = layout.size.height + padV * 2
    val arrow = 6.sp.toPx()
    var left = anchor.x - w / 2
    left = left.coerceIn(2f, size.width - w - 2f)
    val top = (anchor.y - h - arrow).coerceAtLeast(2f)
    drawRoundRect(bg, Offset(left, top), Size(w, h), CornerRadius(h / 2, h / 2))
    drawPath(
        polygon(
            Offset(anchor.x - arrow, top + h - 1),
            Offset(anchor.x + arrow, top + h - 1),
            Offset(anchor.x, top + h + arrow),
        ),
        bg,
    )
    drawText(layout, topLeft = Offset(left + padH, top + padV))
}

// ------------------------------------------------------------------ Bar grid

private fun gridProjection(size: Size, cols: Int, rows: Int, hMax: Float, topPad: Float, bottomPad: Float): IsoProjection {
    val span = (cols + rows).toFloat()
    val slab = 0.3f
    val side = size.width * 0.03f
    val uW = (size.width - 2 * side) / (span * COS30 + 0.6f)
    val uH = (size.height - topPad - bottomPad) / (span * SIN30 + hMax + slab)
    val u = min(uW, uH)
    val gridW = span * COS30 * u
    val left = (size.width - gridW) / 2
    val contentH = (span * SIN30 + hMax + slab) * u
    val top = topPad + ((size.height - topPad - bottomPad) - contentH) / 2
    return IsoProjection(Offset(left + rows * COS30 * u, top + hMax * u), u)
}

private fun barColor(value: Long, ref: Float): Color {
    val r = value / ref
    return when {
        r <= 0.6f -> Palette.Teal
        r <= 1.0f -> Palette.Blue
        r <= 1.5f -> Palette.Orange
        else -> Palette.Red
    }
}

/**
 * City-like isometric bar chart: each bar stands on a cell of a [cols]-wide grid.
 * Bars above [limit] turn orange/red. Tap a bar to see its value.
 */
@Composable
fun IsoBarChart(
    bars: List<BarItem>,
    cols: Int,
    limit: Long,
    currency: Currency,
    selected: Int?,
    onSelect: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    showValues: Boolean = false,
) {
    val tm = rememberTextMeasurer()
    val appear = rememberAppear(bars)
    val neutral = neutralTile()
    val slab = slabColor()
    val textColor = labelColor()
    val rows = (bars.maxOfOrNull { it.row } ?: 0) + 1
    val maxV = bars.maxOfOrNull { it.value } ?: 0L
    val hMax = when {
        rows == 1 -> 3.4f
        rows <= 3 -> 2.8f
        else -> 2.3f
    }
    val ref = if (limit > 0) limit.toFloat() else max(1f, maxV * 0.6f)
    val foot = 0.74f
    val off = (1 - foot) / 2
    val order = bars.indices.sortedWith(compareBy({ bars[it].col + bars[it].row }, { bars[it].col }))
    // Space above the grid's back corner that the tallest building really needs: a tall bar on a
    // front cell starts lower on screen, so reserving the full hMax would leave an empty band on top.
    val headroom = bars.maxOfOrNull { b ->
        val h = if (b.isFuture || b.value == 0L || maxV == 0L) 0f else max(0.12f, b.value.toFloat() / maxV * hMax)
        h - (b.col + b.row + 2 * off) * SIN30
    }?.coerceAtLeast(0.25f) ?: 0.25f

    Canvas(
        modifier
            .layout { measurable, constraints ->
                // Height follows the width, so the city always fills the card without empty bands.
                val w = constraints.maxWidth.toFloat()
                val span = (cols + rows).toFloat()
                val u = (w - 2 * w * 0.03f) / (span * COS30 + 0.6f)
                val wanted = (30.sp.toPx() + 6f + (span * SIN30 + headroom + 0.3f) * u).roundToInt()
                val h = wanted.coerceIn(constraints.minHeight, constraints.maxHeight)
                val p = measurable.measure(Constraints.fixed(constraints.maxWidth, h))
                layout(p.width, p.height) { p.place(0, 0) }
            }
            .pointerInput(bars, cols) {
            detectTapGestures { pos ->
                val s = Size(size.width.toFloat(), size.height.toFloat())
                val iso = gridProjection(s, cols, rows, headroom, 30.sp.toPx(), 6f)
                var best: Int? = null
                var bestDepth = -1
                for (i in bars.indices) {
                    val b = bars[i]
                    val h = if (maxV > 0) max(0.06f, b.value.toFloat() / maxV * hMax) else 0.06f
                    val base = iso.p(b.col + 0.5f, b.row + 0.5f, 0f)
                    val top = iso.p(b.col + 0.5f, b.row + 0.5f, h)
                    val half = foot * COS30 * iso.unit
                    val within = pos.x in (base.x - half)..(base.x + half) &&
                        pos.y in (top.y - foot * SIN30 * iso.unit)..(base.y + foot * SIN30 * iso.unit)
                    val depth = b.col + b.row
                    if (within && depth >= bestDepth) {
                        best = i
                        bestDepth = depth
                    }
                }
                onSelect(if (best == selected) null else best)
            }
        },
    ) {
        val iso = gridProjection(size, cols, rows, headroom, 30.sp.toPx(), 6f)
        // platform
        isoBox(iso, -0.18f, -0.18f, -0.28f, cols + 0.36f, rows + 0.36f, 0.28f, slab, topColor = slab.lighten(0.25f))
        val fontSize = (iso.unit * 0.30f).coerceIn(8.sp.toPx(), 13.sp.toPx()).toSp()
        for (i in order) {
            val b = bars[i]
            val ratio = if (maxV > 0) b.value.toFloat() / maxV else 0f
            val h = when {
                b.isFuture -> 0.02f
                b.value == 0L -> 0.06f
                else -> max(0.12f, ratio * hMax * appear)
            }
            val color = when {
                b.value == 0L -> neutral
                else -> barColor(b.value, ref)
            }
            val c = if (i == selected) color.lighten(0.18f) else color
            isoBox(
                iso, b.col + off, b.row + off, 0f, foot, foot, h, c,
                alpha = if (b.isFuture) 0.45f else 1f,
            )
            if (b.isToday) {
                drawPath(
                    polygon(
                        iso.p(b.col + off, b.row + off, h), iso.p(b.col + off + foot, b.row + off, h),
                        iso.p(b.col + off + foot, b.row + off + foot, h), iso.p(b.col + off, b.row + off + foot, h),
                    ),
                    Palette.Yellow,
                    style = Stroke(width = 2.5f.sp.toPx()),
                )
            }
            val topCenter = iso.p(b.col + 0.5f, b.row + 0.5f, h)
            val onTop = if (b.value == 0L || b.isFuture) textColor.copy(alpha = 0.75f) else Palette.Navy
            drawCenteredText(tm, b.label, topCenter, onTop, fontSize, FontWeight.ExtraBold)
            if (showValues && b.value > 0) {
                drawCenteredText(
                    tm, Money.compact(b.value), Offset(topCenter.x, topCenter.y - foot * SIN30 * iso.unit - 2f),
                    textColor, (fontSize.value * 0.95f).sp, FontWeight.Bold, anchorBottom = true,
                )
            }
        }
        selected?.let { i ->
            val b = bars.getOrNull(i) ?: return@let
            val ratio = if (maxV > 0) b.value.toFloat() / maxV else 0f
            val h = if (b.value == 0L) 0.06f else max(0.12f, ratio * hMax * appear)
            val anchor = iso.p(b.col + 0.5f, b.row + 0.5f, h)
            drawBubble(tm, Money.compact(b.value, currency), Offset(anchor.x, anchor.y - foot * SIN30 * iso.unit), Palette.Navy)
        }
    }
}

// ------------------------------------------------------------------ Pie

private const val PIE_RY = 0.56f
private const val PIE_DEPTH = 0.20f
private const val PIE_LIFT = 0.12f

/** Interactive isometric pie. */
@Composable
fun IsoPieChart(
    slices: List<PieSlice>,
    selected: Int?,
    onSelect: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val appear = rememberAppear(slices, 1100)
    fun geometry(s: Size): Pair<Offset, Float> {
        val rx = min(s.width * 0.47f, s.height / (2 * PIE_RY + PIE_DEPTH + PIE_LIFT + 0.08f))
        val cy = s.height / 2 - (PIE_DEPTH - PIE_LIFT) * rx / 2
        return Offset(s.width / 2, cy) to rx
    }
    Canvas(
        modifier.pointerInput(slices) {
            detectTapGestures { pos ->
                val (c, rx) = geometry(Size(size.width.toFloat(), size.height.toFloat()))
                val dx = (pos.x - c.x) / rx
                val dy = (pos.y - c.y) / (rx * PIE_RY)
                if (dx * dx + dy * dy > 1.25f) {
                    onSelect(null)
                    return@detectTapGestures
                }
                var deg = Math.toDegrees(atan2(dy, dx).toDouble()).toFloat()
                if (deg < -90f) deg += 360f
                var a = -90f
                var hit: Int? = null
                slices.forEachIndexed { i, sl ->
                    val e = a + sl.fraction * 360f
                    if (deg >= a && deg < e) hit = i
                    a = e
                }
                onSelect(if (hit == selected) null else hit)
            }
        },
    ) {
        val (c, rx) = geometry(size)
        isoPie(c, rx, rx * PIE_RY, rx * PIE_DEPTH, slices, selected, rx * PIE_LIFT, appear)
    }
}

// ------------------------------------------------------------------ Columns

data class IsoColumn(val label: String, val value: Long, val color: Color, val valueText: String)

/** Cylinders on pedestals, like a podium. */
@Composable
fun IsoColumns(items: List<IsoColumn>, modifier: Modifier = Modifier) {
    val tm = rememberTextMeasurer()
    val appear = rememberAppear(items)
    val textColor = labelColor()
    val pedestal = slabColor()
    Canvas(modifier) {
        if (items.isEmpty()) return@Canvas
        val slot = size.width / items.size
        val rx = min(slot * 0.30f, size.height * 0.22f)
        val ry = rx * ISO_ELLIPSE_RATIO
        val topText = 22.sp.toPx()
        val bottomText = 20.sp.toPx()
        val pedH = rx * 0.32f
        val maxH = size.height - topText - bottomText - ry * 2 - pedH - 4f
        val maxV = max(1L, items.maxOf { it.value })
        items.forEachIndexed { i, item ->
            val cx = slot * i + slot / 2
            val baseY = size.height - bottomText - ry
            isoCylinder(Offset(cx, baseY), rx * 1.28f, pedH, pedestal, topColor = pedestal.lighten(0.3f))
            val h = max(rx * 0.12f, maxH * (item.value.toFloat() / maxV) * appear)
            isoCylinder(Offset(cx, baseY - pedH), rx, h, item.color)
            drawCenteredText(
                tm, item.valueText, Offset(cx, baseY - pedH - h - ry - 4f), item.color.darken(0.08f),
                14.sp, FontWeight.Black, anchorBottom = true,
            )
            drawCenteredText(
                tm, item.label, Offset(cx, size.height - bottomText / 2), textColor.copy(alpha = 0.75f),
                12.sp, FontWeight.SemiBold,
            )
        }
    }
}

// ------------------------------------------------------------------ Tank

fun progressColor(p: Float): Color = when {
    p < 0.7f -> Palette.Teal
    p < 1.0f -> Palette.Orange
    else -> Palette.Red
}

/** Glass cylinder filled with "liquid" — today's spending against the daily allowance. */
@Composable
fun IsoTank(progress: Float, modifier: Modifier = Modifier) {
    val appear = rememberAppear(progress, 1000)
    val dark = LocalDarkTheme.current
    Canvas(modifier) {
        val rx = min(size.width * 0.42f, size.height * 0.30f)
        val ry = rx * 0.45f
        val glassH = size.height - ry * 2 - 6f
        val base = Offset(size.width / 2, size.height - ry - 3f)
        val p = progress.coerceAtLeast(0f)
        val fillH = glassH * min(p, 1f) * appear
        val color = progressColor(p)
        // glass back
        drawOval(
            if (dark) Color.White.copy(alpha = 0.06f) else Palette.Blue.copy(alpha = 0.06f),
            Offset(base.x - rx, base.y - glassH - ry), Size(rx * 2, ry * 2),
        )
        drawRect(
            if (dark) Color.White.copy(alpha = 0.05f) else Palette.Blue.copy(alpha = 0.05f),
            Offset(base.x - rx, base.y - glassH), Size(rx * 2, glassH),
        )
        if (fillH > 1f) isoCylinder(base, rx * 0.94f, fillH, color, ry = ry * 0.94f)
        else drawOval(color.copy(alpha = 0.5f), Offset(base.x - rx * 0.94f, base.y - ry * 0.94f), Size(rx * 1.88f, ry * 1.88f))
        // glass front
        val glassStroke = if (dark) Color.White.copy(alpha = 0.55f) else Palette.Navy.copy(alpha = 0.35f)
        val sw = 2.2f.sp.toPx()
        drawLine(glassStroke, Offset(base.x - rx, base.y - glassH), Offset(base.x - rx, base.y), sw)
        drawLine(glassStroke, Offset(base.x + rx, base.y - glassH), Offset(base.x + rx, base.y), sw)
        drawArc(
            glassStroke, 0f, 180f, false, Offset(base.x - rx, base.y - ry), Size(rx * 2, ry * 2),
            style = Stroke(sw),
        )
        drawOval(glassStroke, Offset(base.x - rx, base.y - glassH - ry), Size(rx * 2, ry * 2), style = Stroke(sw))
        drawRoundRect(
            Color.White.copy(alpha = 0.45f), Offset(base.x - rx * 0.72f, base.y - glassH + ry),
            Size(rx * 0.16f, glassH - ry * 2.2f), CornerRadius(rx * 0.1f, rx * 0.1f),
        )
        // scale marks
        for (k in 1..3) {
            val y = base.y - glassH * k / 4f
            drawLine(glassStroke, Offset(base.x + rx * 0.55f, y + ry * 0.55f), Offset(base.x + rx * 0.85f, y + ry * 0.35f), sw * 0.7f)
        }
        if (p > 1f) {
            val drop = Palette.Red
            for (k in 0..2) {
                val dx = rx * (-0.6f + k * 0.6f)
                drawCircle(drop, rx * 0.09f, Offset(base.x + dx, base.y - glassH - ry * 0.2f - k % 2 * rx * 0.12f))
            }
        }
    }
}

// ------------------------------------------------------------------ Building (goal)

/**
 * A building that grows floor by floor as the goal fills up; a crane works on it until it is done.
 */
@Composable
fun IsoBuilding(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    floors: Int = 7,
) {
    val appear = rememberAppear(progress, 1100)
    val pedTop = Palette.Green
    Canvas(modifier) {
        val floorH = 0.42f
        val fullH = floors * floorH
        val u = min(size.width / 3.3f, size.height / (fullH + 3.4f))
        val ground = Offset(size.width / 2, size.height - u * 0.95f)
        val iso = IsoProjection(Offset(ground.x, ground.y - u * SIN30), u)
        val prx = 1.32f * u
        // pedestal: blue base, orange layer, green lawn
        isoCylinder(Offset(ground.x, ground.y + u * 0.56f), prx, u * 0.28f, Palette.Blue)
        isoCylinder(Offset(ground.x, ground.y + u * 0.28f), prx, u * 0.28f, Palette.Orange, topColor = pedTop.lighten(0.15f))
        val p = progress.coerceIn(0f, 1f)
        val done = p >= 0.999f
        val builtH = max(0.08f, fullH * p * appear)
        // ghost (planned) building
        isoBox(iso, 0f, 0f, 0f, 1f, 1f, fullH, color, alpha = 0.16f, topColor = color.lighten(0.6f), rim = false)
        val dash = PathEffect.dashPathEffect(floatArrayOf(u * 0.08f, u * 0.06f))
        val ghostStroke = Stroke(width = max(1f, u * 0.02f), pathEffect = dash)
        drawPath(
            polygon(iso.p(0f, 0f, fullH), iso.p(1f, 0f, fullH), iso.p(1f, 1f, fullH), iso.p(0f, 1f, fullH)),
            color.copy(alpha = 0.6f), style = ghostStroke,
        )
        drawLine(color.copy(alpha = 0.5f), iso.p(1f, 1f, builtH), iso.p(1f, 1f, fullH), ghostStroke.width, pathEffect = dash)
        drawLine(color.copy(alpha = 0.5f), iso.p(0f, 1f, builtH), iso.p(0f, 1f, fullH), ghostStroke.width, pathEffect = dash)
        drawLine(color.copy(alpha = 0.5f), iso.p(1f, 0f, builtH), iso.p(1f, 0f, fullH), ghostStroke.width, pathEffect = dash)
        // built part
        isoBox(iso, 0f, 0f, 0f, 1f, 1f, builtH, color)
        val built = (builtH / floorH).toInt()
        val lit = Palette.Yellow.lighten(0.35f)
        val glassL = Color(0xFFDDF0FF)
        val glassR = Color(0xFFB0CFF0)
        for (k in 0 until built) {
            val z = k * floorH + 0.11f
            for ((j, x) in listOf(0.14f, 0.58f).withIndex()) {
                isoWindowLeft(iso, x, 1f, z, 0.28f, 0.22f, if ((k * 3 + j) % 4 == 1) lit else glassL)
                isoWindowRight(iso, 1f, x, z, 0.28f, 0.22f, if ((k * 5 + j) % 3 == 0) lit.darken(0.08f) else glassR)
            }
        }
        if (done) {
            isoBox(iso, 0.3f, 0.3f, builtH, 0.4f, 0.4f, 0.22f, color.darken(0.15f))
            val poleBase = iso.p(0.5f, 0.5f, builtH + 0.22f)
            val poleTop = Offset(poleBase.x, poleBase.y - u * 0.75f)
            drawLine(Palette.Navy, poleBase, poleTop, max(1.5f, u * 0.04f))
            drawPath(
                polygon(poleTop, Offset(poleTop.x + u * 0.42f, poleTop.y + u * 0.12f), Offset(poleTop.x, poleTop.y + u * 0.26f)),
                Palette.Red,
            )
        } else {
            // crane
            val craneH = fullH + 0.9f
            val mastX = 1.25f
            val mastY = -0.25f
            val mb = iso.p(mastX, mastY, 0f)
            val mt = iso.p(mastX, mastY, craneH)
            val yellow = Palette.Yellow
            val sw = max(1.5f, u * 0.06f)
            drawLine(yellow.darken(0.25f), mb, mt, sw * 1.4f)
            val steps = 8
            for (s in 0 until steps) {
                val a = iso.p(mastX, mastY, craneH * s / steps)
                val b = iso.p(mastX, mastY, craneH * (s + 1) / steps)
                drawLine(yellow.darken(0.1f), Offset(a.x - sw * 1.2f, a.y), Offset(b.x + sw * 1.2f, b.y), sw * 0.5f)
            }
            val jibEnd = iso.p(-0.5f, mastY, craneH)
            val counter = iso.p(mastX + 0.6f, mastY, craneH)
            drawLine(yellow, jibEnd, counter, sw)
            drawLine(yellow.darken(0.2f), Offset(mt.x, mt.y - u * 0.35f), jibEnd, sw * 0.4f)
            drawLine(yellow.darken(0.2f), Offset(mt.x, mt.y - u * 0.35f), counter, sw * 0.4f)
            drawLine(yellow.darken(0.25f), mt, Offset(mt.x, mt.y - u * 0.35f), sw)
            isoBox(iso, mastX + 0.35f, mastY - 0.1f, craneH - 0.25f, 0.3f, 0.2f, 0.22f, Palette.Gray)
            val hookTop = iso.p(0.35f, mastY, craneH)
            val hookBottom = iso.p(0.35f, mastY, builtH + 0.75f)
            drawLine(Palette.Navy.copy(alpha = 0.7f), hookTop, hookBottom, max(1f, u * 0.02f))
            isoBox(iso, 0.2f, mastY - 0.15f, builtH + 0.45f, 0.3f, 0.3f, 0.28f, color.lighten(0.1f))
        }
    }
}

// ------------------------------------------------------------------ Coins

/** Stacks of golden coins; [stacks] are coin counts. */
@Composable
fun IsoCoins(stacks: List<Int>, modifier: Modifier = Modifier, color: Color = Palette.Gold) {
    val appear = rememberAppear(stacks, 1000)
    Canvas(modifier) {
        if (stacks.isEmpty()) return@Canvas
        val n = stacks.size
        val maxCoins = max(1, stacks.max())
        val rx = min(size.width / (n * 1.55f + 0.6f), size.height / (maxCoins * 0.24f + 1.6f))
        val ry = rx * ISO_ELLIPSE_RATIO
        val t = rx * 0.24f
        val order = (0 until n).sortedBy { if (it % 2 == 0) 1 else 0 }
        for (i in order) {
            val cx = size.width / 2 + (i - (n - 1) / 2f) * rx * 1.45f
            val baseY = size.height - ry - 2f - if (i % 2 == 0) 0f else ry * 0.9f
            val count = ceil(stacks[i] * appear).toInt()
            for (j in 0 until count) {
                val b = Offset(cx, baseY - j * t)
                isoCylinder(b, rx, t * 0.92f, color, ry = ry, topColor = color.lighten(0.35f))
                drawArc(
                    color.darken(0.35f), 0f, 180f, false, Offset(cx - rx, b.y - ry), Size(rx * 2, ry * 2),
                    style = Stroke(max(1f, rx * 0.04f)),
                )
            }
            if (count > 0) {
                val topY = baseY - (count - 1) * t - t * 0.92f
                drawOval(
                    color.darken(0.22f), Offset(cx - rx * 0.62f, topY - ry * 0.62f), Size(rx * 1.24f, ry * 1.24f),
                    style = Stroke(max(1f, rx * 0.07f)),
                )
            }
        }
    }
}

// ------------------------------------------------------------------ City

data class CityBlock(val height: Float, val color: Color)

/** Little isometric city: each block is a building whose height reflects a value. */
@Composable
fun IsoCity(blocks: List<CityBlock>, modifier: Modifier = Modifier) {
    val appear = rememberAppear(blocks, 1100)
    val slab = slabColor()
    Canvas(modifier) {
        val cols = 3
        val rows = max(1, (blocks.size + cols - 1) / cols)
        val hMax = 3.0f
        val iso = gridProjection(size, cols, rows, hMax + 0.3f, 4f, 4f)
        isoBox(iso, -0.15f, -0.15f, -0.3f, cols + 0.3f, rows + 0.3f, 0.3f, slab, topColor = slab.lighten(0.25f))
        // roads
        val road = slab.darken(0.12f)
        for (c in 1 until cols) {
            drawLine(road, iso.p(c.toFloat(), 0f, 0f), iso.p(c.toFloat(), rows.toFloat(), 0f), iso.unit * 0.06f)
        }
        val idx = blocks.indices.sortedBy { (it % cols) + (it / cols) }
        val foot = 0.66f
        val off = (1 - foot) / 2
        for (i in idx) {
            val b = blocks[i]
            val col = i % cols
            val row = i / cols
            val h = (0.35f + b.height.coerceIn(0f, 1f) * hMax) * appear
            val x = col + off
            val y = row + off
            isoBox(iso, x, y, 0f, foot, foot, h, b.color)
            val floors = (h / 0.36f).toInt()
            for (k in 0 until floors) {
                val z = k * 0.36f + 0.1f
                if (z + 0.18f > h) break
                isoWindowLeft(iso, x + 0.1f, y + foot, z, 0.18f, 0.16f, Color.White.copy(alpha = 0.75f))
                isoWindowLeft(iso, x + 0.38f, y + foot, z, 0.18f, 0.16f, if (k % 2 == 0) Palette.Yellow.lighten(0.4f) else Color.White.copy(alpha = 0.75f))
                isoWindowRight(iso, x + foot, y + 0.1f, z, 0.18f, 0.16f, Color.White.copy(alpha = 0.5f))
                isoWindowRight(iso, x + foot, y + 0.38f, z, 0.18f, 0.16f, Color.White.copy(alpha = 0.5f))
            }
        }
    }
}

// ------------------------------------------------------------------ Progress bar

@Composable
fun IsoProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    doneColor: Color = Palette.Green,
    restColor: Color = if (LocalDarkTheme.current) Color(0xFF34406A) else Color(0xFFD5E0F3),
) {
    val appear = rememberAppear(progress, 900)
    Canvas(modifier) {
        val depth = size.height * 0.36f
        isoProgressBar(Offset(0f, 0f), size.width, size.height - depth, depth, progress * appear, doneColor, restColor)
    }
}

/** Distance helper kept here for chart hit tests. */
internal fun dist(a: Offset, b: Offset) = hypot(a.x - b.x, a.y - b.y)
