package com.fingrad.app.ui.utilities

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.fingrad.app.domain.UtilityKind
import com.fingrad.app.ui.iso.COS30
import com.fingrad.app.ui.iso.IsoProjection
import com.fingrad.app.ui.iso.SIN30
import com.fingrad.app.ui.iso.darken
import com.fingrad.app.ui.iso.isoBox
import com.fingrad.app.ui.iso.isoWindowLeft
import com.fingrad.app.ui.iso.isoWindowRight
import com.fingrad.app.ui.iso.lighten
import com.fingrad.app.ui.iso.polygon
import com.fingrad.app.ui.theme.LocalDarkTheme
import com.fingrad.app.ui.theme.Palette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** State of one system's marker. */
enum class MarkStatus { NONE, PAID, SOON, LATE, WAITING }

private data class V3(val x: Float, val y: Float, val z: Float)

private class HouseColors(
    val ground: Color,
    val floor: Color,
    val wall: Color,
    val roof: Color,
    val white: Color,
    val wood: Color,
    val sofa: Color,
    val metal: Color,
    val dark: Color,
    val glass: Color,
)

private val LightHouse = HouseColors(
    ground = Color(0xFFDDE6D2), floor = Color(0xFFEADFCB), wall = Color(0xFFF6F3EE), roof = Color(0xFFB8664E),
    white = Color(0xFFFFFFFF), wood = Color(0xFFA57D5E), sofa = Color(0xFFC8C1B4), metal = Color(0xFFCCD1D6),
    dark = Color(0xFF3B4047), glass = Color(0xFFBFDDF2),
)

private val DarkHouse = HouseColors(
    ground = Color(0xFF2F3A31), floor = Color(0xFF5C5043), wall = Color(0xFF4C4F55), roof = Color(0xFF9A5844),
    white = Color(0xFFDDE0E3), wood = Color(0xFF7B5D46), sofa = Color(0xFF615C55), metal = Color(0xFF8B9198),
    dark = Color(0xFF1C1F23), glass = Color(0xFF3E5A70),
)

// World layout. x runs to the lower right, y to the lower left, z up.
private const val W = 12f
private const val D = 8f
private const val H = 4.6f
private const val T = 0.35f
private const val RIDGE_Y = 4f
private const val RIDGE_Z = 7.4f

private val groundMin = V3(-0.6f, -0.6f, -0.6f)
private val groundMax = V3(14.6f, 8.8f, -0.25f)

/** Where each system's marker sits. */
private val anchors = mapOf(
    UtilityKind.COLD_WATER to V3(1.0f, 7.6f, 1.6f),
    UtilityKind.HOT_WATER to V3(1.8f, 0.4f, 3.7f),
    UtilityKind.GAS to V3(5.7f, 0.55f, 2.9f),
    UtilityKind.HEATING to V3(7.9f, 0.15f, 3.0f),
    UtilityKind.ELECTRICITY to V3(8.5f, 4.0f, 2.2f),
    UtilityKind.INTERNET to V3(9.6f, 7.6f, 1.6f),
    UtilityKind.GARBAGE to V3(13.3f, 6.3f, 3.0f),
    UtilityKind.TAX to V3(6.0f, 2.0f, 6.1f),
    UtilityKind.HOUSING to V3(10.7f, 0.05f, 3.6f),
)

// Screen-space bounds of the scene in world units, used to fit it into the canvas.
private val boundsMinX = (groundMin.x - groundMax.y) * COS30
private val boundsMaxX = (groundMax.x - groundMin.y) * COS30
private val boundsMinY = (-T - 0.3f + RIDGE_Y) * SIN30 - RIDGE_Z - 0.3f
private val boundsMaxY = (groundMax.x + groundMax.y) * SIN30 - groundMin.z
private val aspect = (boundsMaxX - boundsMinX) / (boundsMaxY - boundsMinY)

private fun fit(width: Float, height: Float): IsoProjection {
    val u = min(width / (boundsMaxX - boundsMinX), height / (boundsMaxY - boundsMinY))
    val ox = (width - (boundsMaxX - boundsMinX) * u) / 2 - boundsMinX * u
    val oy = (height - (boundsMaxY - boundsMinY) * u) / 2 - boundsMinY * u
    return IsoProjection(Offset(ox, oy), u)
}

private fun IsoProjection.p(v: V3) = p(v.x, v.y, v.z)

/**
 * The utilities house: a cutaway with water, gas, heating, light, internet, rubbish, tax and rent.
 * Tapping a marker selects that system; the selected one comes alive (water runs, the lamp lights up…).
 */
@Composable
fun HouseScene(
    selected: UtilityKind?,
    status: Map<UtilityKind, MarkStatus>,
    onSelect: (UtilityKind) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = if (LocalDarkTheme.current) DarkHouse else LightHouse
    val loop = rememberInfiniteTransition(label = "house")
    val phase by loop.animateFloat(0f, 1f, infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart), label = "phase")
    val appear = remember { Animatable(1f) }
    LaunchedEffect(selected) {
        appear.snapTo(0f)
        appear.animateTo(1f, tween(450))
    }
    val density = LocalDensity.current

    BoxWithConstraints(modifier.fillMaxWidth().aspectRatio(aspect)) {
        val wPx = with(density) { maxWidth.toPx() }
        val hPx = with(density) { maxHeight.toPx() }
        val iso = remember(wPx, hPx) { fit(wPx, hPx) }
        Canvas(Modifier.matchParentSize()) {
            drawHouse(iso, colors, selected, phase, appear.value)
        }
        val markerSize = 30.dp
        val half = with(density) { markerSize.toPx() / 2 }
        UtilityKind.house.forEach { kind ->
            val pos = iso.p(anchors.getValue(kind))
            Marker(
                kind,
                kind == selected,
                status[kind] ?: MarkStatus.NONE,
                Modifier
                    .offset { IntOffset((pos.x - half).roundToInt(), (pos.y - half).roundToInt()) }
                    .size(markerSize),
            ) { onSelect(kind) }
        }
    }
}

@Composable
private fun Marker(kind: UtilityKind, active: Boolean, status: MarkStatus, modifier: Modifier, onClick: () -> Unit) {
    val surface = MaterialTheme.colorScheme.surface
    val configured = status != MarkStatus.NONE
    Box(modifier) {
        Box(
            Modifier
                .matchParentSize()
                .shadow(if (active) 6.dp else 2.dp, CircleShape)
                .clip(CircleShape)
                .background(if (active) kind.color else surface)
                .then(if (!configured && !active) Modifier.border(1.5.dp, kind.color.copy(alpha = 0.5f), CircleShape) else Modifier)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                kind.icon,
                kind.title,
                tint = when {
                    active -> Color.White
                    configured -> kind.color
                    else -> kind.color.copy(alpha = 0.55f)
                },
                modifier = Modifier.size(17.dp),
            )
        }
        val dot = when (status) {
            MarkStatus.PAID -> Palette.Income
            MarkStatus.SOON -> Palette.Amber
            MarkStatus.LATE -> Palette.Red
            else -> null
        }
        if (dot != null) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(surface)
                    .border(2.dp, dot, CircleShape),
            ) {
                Box(Modifier.matchParentSize().clip(CircleShape).background(dot))
            }
        }
    }
}

// ---------------------------------------------------------------- drawing

private fun DrawScope.drawHouse(iso: IsoProjection, c: HouseColors, sel: UtilityKind?, phase: Float, appear: Float) {
    val u = iso.unit
    fun on(k: UtilityKind) = if (sel == k) appear else 0f

    // Ground
    isoBox(
        iso, groundMin.x, groundMin.y, groundMin.z,
        groundMax.x - groundMin.x, groundMax.y - groundMin.y, groundMax.z - groundMin.z,
        c.ground, topColor = c.ground, leftColor = c.ground.darken(0.08f), rightColor = c.ground.darken(0.16f),
    )

    // Back walls: the far-left one (x = 0) and the far-right one (y = 0); the near walls are cut away.
    isoBox(iso, -T, 0f, -0.25f, T, D, H + 0.25f, c.wall, topColor = c.wall.darken(0.12f), leftColor = c.wall.darken(0.15f), rightColor = c.wall.darken(0.07f))
    isoBox(iso, -T, -T, -0.25f, W + T, T, H + 0.25f, c.wall, topColor = c.wall.darken(0.12f), leftColor = c.wall, rightColor = c.wall.darken(0.15f))
    // Gable on the far-left wall
    drawPath(polygon(iso.p(0f, 0f, H), iso.p(0f, D, H), iso.p(0f, RIDGE_Y, RIDGE_Z)), c.wall.darken(0.07f))
    drawPath(polygon(iso.p(-T, D, H), iso.p(0f, D, H), iso.p(0f, RIDGE_Y, RIDGE_Z), iso.p(-T, RIDGE_Y, RIDGE_Z)), c.wall.darken(0.15f))
    // Window in the bathroom
    isoWindowRight(iso, 0.01f, 1.0f, 1.9f, 1.4f, 1.3f, c.glass)
    drawLine(c.wall, iso.p(0.02f, 1.7f, 1.9f), iso.p(0.02f, 1.7f, 3.2f), max(1f, u * 0.08f))

    // Roof: only the back slope, so the rooms stay visible.
    val taxOn = on(UtilityKind.TAX)
    val roofColor = androidx.compose.ui.graphics.lerp(c.roof, UtilityKind.TAX.color.lighten(0.35f), taxOn * 0.55f)
    val eave = -T - 0.6f
    val slopeZ0 = H - 0.25f
    val roofPath = polygon(iso.p(-T - 0.3f, eave, slopeZ0), iso.p(W + 0.4f, eave, slopeZ0), iso.p(W + 0.4f, RIDGE_Y, RIDGE_Z), iso.p(-T - 0.3f, RIDGE_Y, RIDGE_Z))
    drawPath(roofPath, roofColor)
    // Tiles
    for (i in 1..5) {
        val t = i / 6f
        val y = eave + (RIDGE_Y - eave) * t
        val z = slopeZ0 + (RIDGE_Z - slopeZ0) * t
        drawLine(roofColor.darken(0.14f), iso.p(-T - 0.3f, y, z), iso.p(W + 0.4f, y, z), max(1f, u * 0.05f))
    }
    // Roof thickness along the ridge and the cut end
    drawPath(
        polygon(iso.p(W + 0.4f, eave, slopeZ0), iso.p(W + 0.4f, RIDGE_Y, RIDGE_Z), iso.p(W + 0.4f, RIDGE_Y, RIDGE_Z - 0.3f), iso.p(W + 0.4f, eave, slopeZ0 - 0.3f)),
        roofColor.darken(0.3f),
    )
    drawLine(roofColor.darken(0.25f), iso.p(-T - 0.3f, RIDGE_Y, RIDGE_Z), iso.p(W + 0.4f, RIDGE_Y, RIDGE_Z), max(1.5f, u * 0.12f))
    if (taxOn > 0f) {
        drawPath(roofPath, Color.White.copy(alpha = 0.8f * taxOn), style = Stroke(max(2f, u * 0.12f)))
    }

    // Floor
    isoBox(iso, 0f, 0f, -0.25f, W, D, 0.25f, c.floor, topColor = c.floor, leftColor = c.floor.darken(0.12f), rightColor = c.floor.darken(0.2f))
    for (i in 1 until 12) {
        drawLine(c.floor.darken(0.06f), iso.p(i * 1f, 0f, 0f), iso.p(i * 1f, D, 0f), max(1f, u * 0.03f))
    }

    // ---- Pipes on the walls (drawn before the furniture that stands in front of them)
    val pipeW = max(2f, u * 0.13f)
    pipe(iso, listOf(V3(1.3f, 0.15f, 1.6f), V3(1.3f, 0.15f, 1.15f), V3(0.15f, 0.15f, 1.15f), V3(0.15f, 5.25f, 1.15f), V3(0.15f, 5.25f, 1.55f)), UtilityKind.HOT_WATER.color, pipeW, on(UtilityKind.HOT_WATER), phase)
    pipe(iso, listOf(V3(1.9f, 0.15f, 0f), V3(1.9f, 0.15f, 1.6f)), UtilityKind.COLD_WATER.color, pipeW, on(UtilityKind.COLD_WATER), phase)
    pipe(iso, listOf(V3(0.15f, 0.6f, 0f), V3(0.15f, 0.6f, 0.55f), V3(0.15f, 5.75f, 0.55f), V3(0.15f, 5.75f, 1.55f)), UtilityKind.COLD_WATER.color, pipeW, on(UtilityKind.COLD_WATER), phase)
    pipe(iso, listOf(V3(2.45f, 0.15f, 1.6f), V3(2.45f, 0.15f, 0.25f), V3(7.3f, 0.15f, 0.25f), V3(7.3f, 0.15f, 0.5f)), UtilityKind.HEATING.color, pipeW, on(UtilityKind.HEATING), phase)
    pipe(iso, listOf(V3(W, 0.15f, 3.2f), V3(5.7f, 0.15f, 3.2f), V3(5.7f, 0.15f, 1.3f)), UtilityKind.GAS.color, pipeW, on(UtilityKind.GAS), phase)
    // Shower riser and head
    drawLine(c.metal.darken(0.2f), iso.p(0.15f, 5.5f, 1.55f), iso.p(0.15f, 5.5f, 3.0f), pipeW * 0.8f, StrokeCap.Round)
    isoBox(iso, 0f, 5.3f, 2.95f, 0.6f, 0.4f, 0.15f, c.metal)
    // Mixer
    isoBox(iso, 0f, 5.15f, 1.48f, 0.35f, 0.7f, 0.16f, c.metal)
    isoBox(iso, 0.3f, 5.42f, 1.4f, 0.3f, 0.16f, 0.1f, c.metal.darken(0.1f))

    // ---- Boiler (hot water)
    val hotOn = on(UtilityKind.HOT_WATER)
    isoBox(iso, 1.0f, 0f, 1.6f, 1.6f, 0.8f, 1.4f, c.white, topColor = c.white.darken(0.04f), leftColor = c.white.darken(0.02f), rightColor = c.white.darken(0.12f))
    isoWindowLeft(iso, 1.45f, 0.81f, 1.85f, 0.7f, 0.45f, c.dark)
    if (hotOn > 0f || on(UtilityKind.HEATING) > 0f) {
        val f = max(hotOn, on(UtilityKind.HEATING))
        flame(iso.p(1.8f, 0.81f, 1.9f), u * 0.32f * f, phase, Color(0xFF3D8BFF), Color(0xFFFFB300))
    }
    // Temperature lamp
    drawCircle(androidx.compose.ui.graphics.lerp(c.metal, UtilityKind.HOT_WATER.color, hotOn), u * 0.09f, iso.p(2.3f, 0.81f, 2.65f))

    // ---- Bathtub (cold water)
    val coldOn = on(UtilityKind.COLD_WATER)
    isoBox(iso, 0f, 3.4f, 0f, 1.9f, 4.0f, 1.0f, c.white, topColor = c.white, leftColor = c.white.darken(0.05f), rightColor = c.white.darken(0.12f))
    val water = when {
        hotOn > 0f -> androidx.compose.ui.graphics.lerp(c.white.darken(0.1f), Color(0xFFF2B8A8), hotOn)
        coldOn > 0f -> androidx.compose.ui.graphics.lerp(c.white.darken(0.1f), Color(0xFF9CCAF2), coldOn)
        else -> c.white.darken(0.1f)
    }
    drawPath(polygon(iso.p(0.2f, 3.6f, 1.0f), iso.p(1.7f, 3.6f, 1.0f), iso.p(1.7f, 7.2f, 1.0f), iso.p(0.2f, 7.2f, 1.0f)), water)
    if (coldOn > 0f || hotOn > 0f) {
        val f = max(coldOn, hotOn)
        val head = iso.p(0.45f, 5.5f, 2.92f)
        val bottom = iso.p(0.45f, 5.5f, 1.0f)
        for (i in 0 until 5) {
            val t = (phase + i / 5f) % 1f
            val y = head.y + (bottom.y - head.y) * t
            for (dx in listOf(-0.18f, 0f, 0.18f)) {
                drawOval(
                    (if (hotOn > coldOn) UtilityKind.HOT_WATER.color else UtilityKind.COLD_WATER.color).copy(alpha = 0.75f * f),
                    Offset(head.x + dx * u - u * 0.05f, y - u * 0.09f),
                    Size(u * 0.1f, u * 0.18f),
                )
            }
        }
        if (hotOn > 0f) steam(iso.p(1.0f, 5.6f, 1.1f), u, phase, hotOn)
    }

    // ---- Partition between the bathroom and the living room (low, cut away)
    isoBox(iso, 4.6f, 2.6f, 0f, 0.2f, D - 2.6f, 2.0f, c.wall, topColor = c.wall.darken(0.15f), leftColor = c.wall.darken(0.08f), rightColor = c.wall.darken(0.03f))

    // ---- Gas stove
    val gasOn = on(UtilityKind.GAS)
    isoBox(iso, 5.0f, 0f, 0f, 1.4f, 1.1f, 1.3f, c.white, topColor = c.metal.lighten(0.3f), leftColor = c.white.darken(0.03f), rightColor = c.white.darken(0.13f))
    isoWindowLeft(iso, 5.2f, 1.11f, 0.25f, 1.0f, 0.65f, c.dark.copy(alpha = 0.85f))
    for (bx in listOf(5.4f, 6.0f)) {
        val center = iso.p(bx, 0.55f, 1.3f)
        drawOval(c.dark, Offset(center.x - u * 0.24f, center.y - u * 0.13f), Size(u * 0.48f, u * 0.26f))
        if (gasOn > 0f) flame(center, u * 0.28f * gasOn, (phase + bx) % 1f, Color(0xFF2F7FD0), Color(0xFF7FC4FF))
    }

    // ---- Radiator (heating)
    val heatOn = on(UtilityKind.HEATING)
    val radColor = androidx.compose.ui.graphics.lerp(c.metal, Color(0xFFE07A4F), heatOn)
    for (i in 0 until 7) {
        isoBox(iso, 7.0f + i * 0.27f, 0f, 0.45f, 0.2f, 0.3f, 1.05f, radColor)
    }
    if (heatOn > 0f) heatWaves(iso, 7.9f, 0.3f, 1.6f, u, phase, heatOn)

    // ---- Front door (rent / housing)
    val doorOn = on(UtilityKind.HOUSING)
    isoWindowLeft(iso, 10.0f, 0.01f, 0f, 1.4f, 2.8f, if (doorOn > 0f) Color(0xFFFFF1C9) else c.wood.darken(0.15f))
    if (doorOn > 0f) {
        // The door swings open into the room.
        val a = (PI / 2.6 * doorOn).toFloat()
        val ex = 10.0f + 1.4f * cos(a)
        val ey = 0.01f + 1.4f * sin(a)
        drawPath(polygon(iso.p(10.0f, 0.01f, 0f), iso.p(ex, ey, 0f), iso.p(ex, ey, 2.8f), iso.p(10.0f, 0.01f, 2.8f)), c.wood)
        drawPath(
            polygon(iso.p(10.3f, 0.6f, 0f), iso.p(11.4f, 0.6f, 0f), iso.p(11.4f, 1.6f, 0f), iso.p(10.3f, 1.6f, 0f)),
            Color(0xFFFFF1C9).copy(alpha = 0.6f * doorOn),
        )
    } else {
        drawCircle(c.metal, u * 0.08f, iso.p(11.2f, 0.02f, 1.35f))
    }

    // ---- Sofa
    isoBox(iso, 6.0f, 6.2f, 0f, 3.0f, 0.45f, 1.55f, c.sofa.darken(0.05f))
    isoBox(iso, 6.0f, 6.2f, 0f, 3.0f, 1.6f, 0.7f, c.sofa)
    isoBox(iso, 6.0f, 6.2f, 0.7f, 0.3f, 1.6f, 0.35f, c.sofa.darken(0.06f))
    isoBox(iso, 8.7f, 6.2f, 0.7f, 0.3f, 1.6f, 0.35f, c.sofa.darken(0.06f))

    // ---- Side table and router (internet)
    val netOn = on(UtilityKind.INTERNET)
    isoBox(iso, 10.2f, 6.2f, 0f, 1.2f, 1.2f, 0.9f, c.wood)
    isoBox(iso, 10.45f, 6.5f, 0.9f, 0.7f, 0.6f, 0.22f, c.dark)
    val antenna = max(1.5f, u * 0.06f)
    drawLine(c.dark, iso.p(10.55f, 6.55f, 1.1f), iso.p(10.55f, 6.55f, 1.65f), antenna, StrokeCap.Round)
    drawLine(c.dark, iso.p(11.05f, 6.55f, 1.1f), iso.p(11.05f, 6.55f, 1.65f), antenna, StrokeCap.Round)
    drawCircle(if (netOn > 0f) Color(0xFF3DDC84) else c.metal.darken(0.3f), u * 0.05f, iso.p(10.8f, 7.11f, 1.0f))
    if (netOn > 0f) wifi(iso.p(10.8f, 6.8f, 1.5f), u, phase, netOn, UtilityKind.INTERNET.color)

    // ---- Pendant lamp (electricity)
    val lightOn = on(UtilityKind.ELECTRICITY)
    val lx = 8.5f
    val ly = RIDGE_Y
    drawLine(if (lightOn > 0f) UtilityKind.ELECTRICITY.color else c.dark.copy(alpha = 0.7f), iso.p(lx, ly, RIDGE_Z), iso.p(lx, ly, 4.3f), max(1f, u * 0.05f))
    val bulb = iso.p(lx, ly, 3.75f)
    if (lightOn > 0f) {
        val floor = iso.p(lx, ly, 0f)
        drawPath(
            polygon(Offset(bulb.x - u * 0.55f, bulb.y), Offset(bulb.x + u * 0.55f, bulb.y), Offset(floor.x + u * 2.4f, floor.y), Offset(floor.x - u * 2.4f, floor.y)),
            Brush.verticalGradient(listOf(Color(0xFFFFE08A).copy(alpha = 0.45f * lightOn), Color(0xFFFFE08A).copy(alpha = 0.05f * lightOn)), bulb.y, floor.y),
        )
        drawOval(Color(0xFFFFE08A).copy(alpha = 0.35f * lightOn), Offset(floor.x - u * 2.4f, floor.y - u * 1.2f), Size(u * 4.8f, u * 2.4f))
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE08A).copy(alpha = 0.9f * lightOn), Color.Transparent), bulb, u * 1.6f), u * 1.6f, bulb)
    }
    // Shade
    val top = iso.p(lx, ly, 4.3f)
    val shadeColor = if (lightOn > 0f) UtilityKind.ELECTRICITY.color else c.metal.darken(0.25f)
    drawPath(
        polygon(Offset(top.x - u * 0.2f, top.y), Offset(top.x + u * 0.2f, top.y), Offset(bulb.x + u * 0.6f, bulb.y), Offset(bulb.x - u * 0.6f, bulb.y)),
        shadeColor,
    )
    drawOval(shadeColor.darken(0.25f), Offset(bulb.x - u * 0.6f, bulb.y - u * 0.17f), Size(u * 1.2f, u * 0.34f))
    drawCircle(if (lightOn > 0f) Color(0xFFFFF6D5) else c.metal, u * 0.16f, Offset(bulb.x, bulb.y + u * 0.08f))

    // ---- Rubbish bin outside
    val binOn = on(UtilityKind.GARBAGE)
    val bin = UtilityKind.GARBAGE.color
    isoBox(iso, 12.8f, 5.8f, -0.25f, 1.0f, 1.0f, 1.4f, bin)
    if (binOn > 0f) {
        isoBox(iso, 12.9f, 5.9f, 1.15f, 0.8f, 0.8f, 0.35f * binOn, c.dark.lighten(0.2f))
        isoBox(iso, 12.75f, 5.75f, 1.15f + 0.6f * binOn, 1.1f, 1.1f, 0.14f, bin.darken(0.2f))
    } else {
        isoBox(iso, 12.75f, 5.75f, 1.15f, 1.1f, 1.1f, 0.14f, bin.darken(0.2f))
    }
}

/** A pipe along the walls; when its system is selected it gets bright and water/gas runs through it. */
private fun DrawScope.pipe(iso: IsoProjection, pts: List<V3>, color: Color, width: Float, active: Float, phase: Float) {
    val path = Path().apply {
        val first = iso.p(pts[0])
        moveTo(first.x, first.y)
        for (i in 1 until pts.size) {
            val p = iso.p(pts[i])
            lineTo(p.x, p.y)
        }
    }
    val base = androidx.compose.ui.graphics.lerp(color.copy(alpha = 0.4f), color, active)
    drawPath(path, base, style = Stroke(width * (1f + 0.35f * active), cap = StrokeCap.Round, join = StrokeJoin.Round))
    if (active > 0f) {
        val dash = width * 1.6f
        drawPath(
            path,
            Color.White.copy(alpha = 0.85f * active),
            style = Stroke(
                width * 0.45f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash * 1.6f), -phase * dash * 2.6f),
            ),
        )
    }
}

private fun DrawScope.flame(base: Offset, size: Float, phase: Float, outer: Color, inner: Color) {
    if (size <= 0.5f) return
    val flicker = 1f + 0.12f * sin(phase * 2 * PI.toFloat() * 2)
    val h = size * 1.6f * flicker
    fun tongue(w: Float, hh: Float, color: Color) {
        val p = Path().apply {
            moveTo(base.x - w, base.y)
            quadraticTo(base.x - w, base.y - hh * 0.6f, base.x, base.y - hh)
            quadraticTo(base.x + w, base.y - hh * 0.6f, base.x + w, base.y)
            close()
        }
        drawPath(p, color)
    }
    tongue(size * 0.55f, h, outer)
    tongue(size * 0.3f, h * 0.6f, inner)
}

private fun DrawScope.steam(base: Offset, u: Float, phase: Float, f: Float) {
    for (i in 0 until 3) {
        val t = (phase + i / 3f) % 1f
        val x = base.x + (i - 1) * u * 0.5f
        val y = base.y - t * u * 2.2f
        val p = Path().apply {
            moveTo(x, y)
            quadraticTo(x + u * 0.25f, y - u * 0.3f, x, y - u * 0.6f)
            quadraticTo(x - u * 0.25f, y - u * 0.9f, x, y - u * 1.2f)
        }
        drawPath(p, Color.White.copy(alpha = 0.8f * (1f - t) * f), style = Stroke(max(1.5f, u * 0.08f), cap = StrokeCap.Round))
    }
}

private fun DrawScope.heatWaves(iso: IsoProjection, x: Float, y: Float, z: Float, u: Float, phase: Float, f: Float) {
    for (i in -1..1) {
        val start = iso.p(x + i * 0.6f, y, z)
        val t = phase
        val p = Path().apply {
            val y0 = start.y - t * u * 0.6f
            moveTo(start.x, y0)
            quadraticTo(start.x + u * 0.2f, y0 - u * 0.3f, start.x, y0 - u * 0.6f)
            quadraticTo(start.x - u * 0.2f, y0 - u * 0.9f, start.x, y0 - u * 1.2f)
        }
        drawPath(p, Color(0xFFE07A4F).copy(alpha = 0.7f * f * (1f - t * 0.6f)), style = Stroke(max(1.5f, u * 0.09f), cap = StrokeCap.Round))
    }
}

private fun DrawScope.wifi(center: Offset, u: Float, phase: Float, f: Float, color: Color) {
    for (i in 0 until 3) {
        val r = u * (0.5f + i * 0.45f)
        val a = (1f - ((phase * 3 - i).let { ((it % 3) + 3) % 3 } / 3f)).coerceIn(0.25f, 1f)
        drawArc(
            color.copy(alpha = a * f),
            startAngle = 215f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = Offset(center.x - r, center.y - r),
            size = Size(r * 2, r * 2),
            style = Stroke(max(2f, u * 0.12f), cap = StrokeCap.Round),
        )
    }
}
