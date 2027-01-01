package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.dub.BadgeVisualKind
import com.example.ui.theme.Berry
import com.example.ui.theme.BerryLip
import com.example.ui.theme.BerrySoft
import com.example.ui.theme.Grape
import com.example.ui.theme.GrapeSoft
import com.example.ui.theme.Mango
import com.example.ui.theme.MangoLip
import com.example.ui.theme.MangoSoft
import com.example.ui.theme.Mint
import com.example.ui.theme.MintLip
import com.example.ui.theme.MintSoft
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SkyBlueLip
import com.example.ui.theme.SkyBlueSoft
import com.example.ui.theme.Sunny
import com.example.ui.theme.SunnyLip
import com.example.ui.theme.SunnySoft
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal data class BadgePalette(
    val primary: Color,
    val lip: Color,
    val soft: Color
)

internal fun badgePaletteFor(accentIndex: Int): BadgePalette = when (accentIndex) {
    0 -> BadgePalette(Mango, MangoLip, MangoSoft)
    1 -> BadgePalette(SkyBlue, SkyBlueLip, SkyBlueSoft)
    2 -> BadgePalette(Mint, MintLip, MintSoft)
    3 -> BadgePalette(Grape, Color(0xFF5A40D6), GrapeSoft)
    4 -> BadgePalette(Berry, BerryLip, BerrySoft)
    else -> BadgePalette(Sunny, SunnyLip, SunnySoft)
}

/**
 * Custom Canvas 3D toy medallion with fluttering twin ribbons, scalloped outer rim,
 * specular gloss arc, and bespoke vector emblem for every BadgeVisualKind.
 */
@Composable
fun BadgeMedallionIcon(
    visualKind: BadgeVisualKind,
    accentIndex: Int,
    unlocked: Boolean,
    iconSize: Dp = 84.dp,
    modifier: Modifier = Modifier
) {
    val palette = badgePaletteFor(accentIndex)

    Canvas(modifier = modifier.size(iconSize)) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.44f
        val r = minOf(w, h) * 0.36f

        val ribbonMain = if (unlocked) palette.primary else Color(0xFFD5CCBE)
        val ribbonDark = if (unlocked) palette.lip else Color(0xFFBDB3A4)
        val outerRing = if (unlocked) Sunny else Color(0xFFDFD7CA)
        val outerLip = if (unlocked) SunnyLip else Color(0xFFC7BDAF)
        val faceTop = if (unlocked) palette.primary.copy(alpha = 0.92f) else Color(0xFFEBE4D8)
        val faceBottom = if (unlocked) palette.lip else Color(0xFFD6CEC0)
        val emblemColor = if (unlocked) Color.White else Color(0xFFB6AC9D)

        // 1. Twin fluttering ribbons behind medallion
        val leftRibbon = Path().apply {
            moveTo(cx - r * 0.46f, cy + r * 0.56f)
            lineTo(cx - r * 0.66f, h * 0.94f)
            lineTo(cx - r * 0.28f, h * 0.85f)
            lineTo(cx - r * 0.04f, h * 0.95f)
            lineTo(cx + r * 0.02f, cy + r * 0.68f)
            close()
        }
        val rightRibbon = Path().apply {
            moveTo(cx + r * 0.46f, cy + r * 0.56f)
            lineTo(cx + r * 0.66f, h * 0.94f)
            lineTo(cx + r * 0.28f, h * 0.85f)
            lineTo(cx + r * 0.04f, h * 0.95f)
            lineTo(cx - r * 0.02f, cy + r * 0.68f)
            close()
        }
        drawPath(leftRibbon, ribbonDark)
        drawPath(rightRibbon, ribbonMain)

        // 2. Soft drop shadow beneath medallion
        drawOval(
            color = Color(0x221B1624),
            topLeft = Offset(cx - r * 0.92f, cy + r * 0.84f),
            size = Size(r * 1.84f, r * 0.26f)
        )

        // 3. 3D scalloped outer golden badge edge (lip + top layer)
        drawScallopedBadge(Offset(cx, cy + r * 0.09f), r * 1.07f, 12, outerLip)
        drawScallopedBadge(Offset(cx, cy), r * 1.07f, 12, outerRing)

        // 4. Inner gradient coin face
        drawCircle(
            brush = Brush.verticalGradient(
                colors = listOf(faceTop, faceBottom),
                startY = cy - r * 0.82f,
                endY = cy + r * 0.82f
            ),
            radius = r * 0.82f,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = if (unlocked) Color.White.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.3f),
            radius = r * 0.74f,
            center = Offset(cx, cy),
            style = Stroke(width = r * 0.055f)
        )

        // 5. Glossy specular arc
        drawArc(
            color = Color.White.copy(alpha = if (unlocked) 0.35f else 0.18f),
            startAngle = 205f,
            sweepAngle = 72f,
            useCenter = false,
            topLeft = Offset(cx - r * 0.64f, cy - r * 0.64f),
            size = Size(r * 1.28f, r * 1.28f),
            style = Stroke(width = r * 0.11f, cap = StrokeCap.Round)
        )

        // 6. Inner emblem icon
        when (visualKind) {
            BadgeVisualKind.MIC -> drawMicEmblem(Offset(cx, cy), r * 0.46f, emblemColor)
            BadgeVisualKind.STAR -> drawStarEmblem(Offset(cx, cy), r * 0.48f, emblemColor)
            BadgeVisualKind.BOOK -> drawBookEmblem(Offset(cx, cy), r * 0.46f, emblemColor)
            BadgeVisualKind.CROWN -> drawCrownEmblem(Offset(cx, cy + r * 0.04f), r * 0.48f, emblemColor)
            BadgeVisualKind.VOLUME -> drawVolumeEmblem(Offset(cx, cy), r * 0.46f, emblemColor)
            BadgeVisualKind.TROPHY -> drawTrophyEmblem(Offset(cx, cy), r * 0.48f, emblemColor)
            BadgeVisualKind.SPARKLE -> drawSparkleEmblem(Offset(cx, cy), r * 0.48f, emblemColor)
            BadgeVisualKind.ROCKET -> drawRocketEmblem(Offset(cx, cy), r * 0.48f, emblemColor)
            BadgeVisualKind.MEDAL -> drawHeartMedalEmblem(Offset(cx, cy + r * 0.04f), r * 0.44f, emblemColor)
            BadgeVisualKind.GRADUATION -> drawGradCapEmblem(Offset(cx, cy), r * 0.48f, emblemColor)
            BadgeVisualKind.RAINBOW -> drawRainbowEmblem(Offset(cx, cy + r * 0.14f), r * 0.50f, unlocked, emblemColor)
        }
    }
}

private fun DrawScope.drawScallopedBadge(center: Offset, outerR: Float, points: Int, color: Color) {
    val path = Path()
    val total = points * 2
    val innerR = outerR * 0.89f
    for (i in 0 until total) {
        val rad = if (i % 2 == 0) outerR else innerR
        val angle = -PI / 2.0 + i * (2.0 * PI / total)
        val x = center.x + (cos(angle) * rad).toFloat()
        val y = center.y + (sin(angle) * rad).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color)
}

private fun DrawScope.drawMicEmblem(c: Offset, s: Float, color: Color) {
    drawRoundRect(
        color = color,
        topLeft = Offset(c.x - s * 0.34f, c.y - s * 0.82f),
        size = Size(s * 0.68f, s * 1.05f),
        cornerRadius = CornerRadius(s * 0.34f)
    )
    drawArc(
        color = color,
        startAngle = 0f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(c.x - s * 0.58f, c.y - s * 0.35f),
        size = Size(s * 1.16f, s * 0.86f),
        style = Stroke(width = s * 0.17f, cap = StrokeCap.Round)
    )
    drawLine(color, Offset(c.x, c.y + s * 0.50f), Offset(c.x, c.y + s * 0.84f), s * 0.17f, StrokeCap.Round)
    drawLine(color, Offset(c.x - s * 0.34f, c.y + s * 0.84f), Offset(c.x + s * 0.34f, c.y + s * 0.84f), s * 0.17f, StrokeCap.Round)
}

private fun DrawScope.drawStarEmblem(c: Offset, s: Float, color: Color) {
    val path = Path()
    for (i in 0 until 10) {
        val rad = if (i % 2 == 0) s else s * 0.46f
        val angle = -PI / 2.0 + i * PI / 5.0
        val x = c.x + (cos(angle) * rad).toFloat()
        val y = c.y + (sin(angle) * rad).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color)
}

private fun DrawScope.drawBookEmblem(c: Offset, s: Float, color: Color) {
    val leftPage = Path().apply {
        moveTo(c.x, c.y - s * 0.48f)
        quadraticTo(c.x - s * 0.45f, c.y - s * 0.68f, c.x - s * 0.88f, c.y - s * 0.42f)
        lineTo(c.x - s * 0.88f, c.y + s * 0.52f)
        quadraticTo(c.x - s * 0.42f, c.y + s * 0.28f, c.x, c.y + s * 0.56f)
        close()
    }
    val rightPage = Path().apply {
        moveTo(c.x, c.y - s * 0.48f)
        quadraticTo(c.x + s * 0.45f, c.y - s * 0.68f, c.x + s * 0.88f, c.y - s * 0.42f)
        lineTo(c.x + s * 0.88f, c.y + s * 0.52f)
        quadraticTo(c.x + s * 0.42f, c.y + s * 0.28f, c.x, c.y + s * 0.56f)
        close()
    }
    drawPath(leftPage, color)
    drawPath(rightPage, color.copy(alpha = 0.88f))
    drawLine(Color(0x331B1624), Offset(c.x, c.y - s * 0.46f), Offset(c.x, c.y + s * 0.54f), s * 0.08f, StrokeCap.Round)
}

private fun DrawScope.drawCrownEmblem(c: Offset, s: Float, color: Color) {
    val path = Path().apply {
        moveTo(c.x - s * 0.86f, c.y + s * 0.44f)
        lineTo(c.x - s * 0.96f, c.y - s * 0.34f)
        lineTo(c.x - s * 0.36f, c.y + s * 0.02f)
        lineTo(c.x, c.y - s * 0.64f)
        lineTo(c.x + s * 0.36f, c.y + s * 0.02f)
        lineTo(c.x + s * 0.96f, c.y - s * 0.34f)
        lineTo(c.x + s * 0.86f, c.y + s * 0.44f)
        close()
    }
    drawPath(path, color)
    drawRoundRect(
        color = color,
        topLeft = Offset(c.x - s * 0.84f, c.y + s * 0.44f),
        size = Size(s * 1.68f, s * 0.22f),
        cornerRadius = CornerRadius(s * 0.1f)
    )
    drawCircle(color, s * 0.12f, Offset(c.x, c.y - s * 0.72f))
    drawCircle(color, s * 0.10f, Offset(c.x - s * 0.96f, c.y - s * 0.42f))
    drawCircle(color, s * 0.10f, Offset(c.x + s * 0.96f, c.y - s * 0.42f))
}

private fun DrawScope.drawVolumeEmblem(c: Offset, s: Float, color: Color) {
    val cone = Path().apply {
        moveTo(c.x - s * 0.82f, c.y - s * 0.26f)
        lineTo(c.x - s * 0.36f, c.y - s * 0.26f)
        lineTo(c.x + s * 0.14f, c.y - s * 0.66f)
        lineTo(c.x + s * 0.14f, c.y + s * 0.66f)
        lineTo(c.x - s * 0.36f, c.y + s * 0.26f)
        lineTo(c.x - s * 0.82f, c.y + s * 0.26f)
        close()
    }
    drawPath(cone, color)
    val waveStroke = Stroke(width = s * 0.16f, cap = StrokeCap.Round)
    drawArc(color, -45f, 90f, false, Offset(c.x + s * 0.06f, c.y - s * 0.36f), Size(s * 0.56f, s * 0.72f), style = waveStroke)
    drawArc(color, -50f, 100f, false, Offset(c.x + s * 0.22f, c.y - s * 0.60f), Size(s * 0.78f, s * 1.20f), style = waveStroke)
}

private fun DrawScope.drawTrophyEmblem(c: Offset, s: Float, color: Color) {
    val cup = Path().apply {
        moveTo(c.x - s * 0.56f, c.y - s * 0.70f)
        lineTo(c.x + s * 0.56f, c.y - s * 0.70f)
        lineTo(c.x + s * 0.44f, c.y + s * 0.08f)
        quadraticTo(c.x, c.y + s * 0.44f, c.x - s * 0.44f, c.y + s * 0.08f)
        close()
    }
    drawPath(cup, color)
    val hStroke = Stroke(width = s * 0.14f, cap = StrokeCap.Round)
    drawArc(color, 90f, 180f, false, Offset(c.x - s * 0.86f, c.y - s * 0.56f), Size(s * 0.46f, s * 0.52f), style = hStroke)
    drawArc(color, -90f, 180f, false, Offset(c.x + s * 0.40f, c.y - s * 0.56f), Size(s * 0.46f, s * 0.52f), style = hStroke)
    drawRect(color, Offset(c.x - s * 0.14f, c.y + s * 0.22f), Size(s * 0.28f, s * 0.36f))
    drawRoundRect(
        color = color,
        topLeft = Offset(c.x - s * 0.46f, c.y + s * 0.54f),
        size = Size(s * 0.92f, s * 0.24f),
        cornerRadius = CornerRadius(s * 0.10f)
    )
}

private fun DrawScope.drawSparkleEmblem(c: Offset, s: Float, color: Color) {
    drawFourPointStar(Offset(c.x - s * 0.08f, c.y + s * 0.04f), s * 0.82f, color)
    drawFourPointStar(Offset(c.x + s * 0.56f, c.y - s * 0.52f), s * 0.34f, color)
    drawFourPointStar(Offset(c.x - s * 0.62f, c.y - s * 0.48f), s * 0.24f, color)
}

private fun DrawScope.drawFourPointStar(c: Offset, r: Float, color: Color) {
    val path = Path().apply {
        moveTo(c.x, c.y - r)
        quadraticTo(c.x + r * 0.18f, c.y - r * 0.18f, c.x + r, c.y)
        quadraticTo(c.x + r * 0.18f, c.y + r * 0.18f, c.x, c.y + r)
        quadraticTo(c.x - r * 0.18f, c.y + r * 0.18f, c.x - r, c.y)
        quadraticTo(c.x - r * 0.18f, c.y - r * 0.18f, c.x, c.y - r)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawRocketEmblem(c: Offset, s: Float, color: Color) {
    val body = Path().apply {
        moveTo(c.x + s * 0.64f, c.y - s * 0.64f)
        quadraticTo(c.x + s * 0.56f, c.y + s * 0.10f, c.x - s * 0.06f, c.y + s * 0.52f)
        lineTo(c.x - s * 0.52f, c.y + s * 0.06f)
        quadraticTo(c.x - s * 0.10f, c.y - s * 0.56f, c.x + s * 0.64f, c.y - s * 0.64f)
        close()
    }
    drawPath(body, color)
    drawCircle(Color(0x551B1624), s * 0.17f, Offset(c.x + s * 0.14f, c.y - s * 0.14f))
    val leftFin = Path().apply {
        moveTo(c.x - s * 0.34f, c.y - s * 0.12f)
        lineTo(c.x - s * 0.78f, c.y - s * 0.16f)
        lineTo(c.x - s * 0.56f, c.y + s * 0.22f)
        close()
    }
    val bottomFin = Path().apply {
        moveTo(c.x + s * 0.12f, c.y + s * 0.34f)
        lineTo(c.x + s * 0.16f, c.y + s * 0.78f)
        lineTo(c.x - s * 0.22f, c.y + s * 0.56f)
        close()
    }
    drawPath(leftFin, color)
    drawPath(bottomFin, color)
    drawCircle(Sunny, s * 0.18f, Offset(c.x - s * 0.50f, c.y + s * 0.50f))
}

private fun DrawScope.drawHeartMedalEmblem(c: Offset, s: Float, color: Color) {
    val heart = Path().apply {
        moveTo(c.x, c.y + s * 0.74f)
        cubicTo(c.x - s * 1.1f, c.y + s * 0.06f, c.x - s * 0.88f, c.y - s * 0.82f, c.x, c.y - s * 0.30f)
        cubicTo(c.x + s * 0.88f, c.y - s * 0.82f, c.x + s * 1.1f, c.y + s * 0.06f, c.x, c.y + s * 0.74f)
        close()
    }
    drawPath(heart, color)
}

private fun DrawScope.drawGradCapEmblem(c: Offset, s: Float, color: Color) {
    val top = Path().apply {
        moveTo(c.x, c.y - s * 0.62f)
        lineTo(c.x + s * 0.94f, c.y - s * 0.14f)
        lineTo(c.x, c.y + s * 0.32f)
        lineTo(c.x - s * 0.94f, c.y - s * 0.14f)
        close()
    }
    drawPath(top, color)
    val band = Path().apply {
        moveTo(c.x - s * 0.54f, c.y + s * 0.16f)
        lineTo(c.x - s * 0.54f, c.y + s * 0.54f)
        quadraticTo(c.x, c.y + s * 0.78f, c.x + s * 0.54f, c.y + s * 0.54f)
        lineTo(c.x + s * 0.54f, c.y + s * 0.16f)
        lineTo(c.x, c.y + s * 0.42f)
        close()
    }
    drawPath(band, color.copy(alpha = 0.88f))
    drawLine(
        color = color,
        start = Offset(c.x + s * 0.86f, c.y - s * 0.10f),
        end = Offset(c.x + s * 0.86f, c.y + s * 0.52f),
        strokeWidth = s * 0.11f,
        cap = StrokeCap.Round
    )
    drawCircle(color, s * 0.12f, Offset(c.x + s * 0.86f, c.y + s * 0.56f))
}

private fun DrawScope.drawRainbowEmblem(c: Offset, s: Float, unlocked: Boolean, fallback: Color) {
    val colors = if (unlocked) {
        listOf(Berry, Sunny, Mint, SkyBlue)
    } else {
        listOf(fallback, fallback.copy(alpha = 0.75f), fallback.copy(alpha = 0.55f))
    }
    colors.forEachIndexed { idx, col ->
        val rad = s * (0.94f - idx * 0.21f)
        drawArc(
            color = col,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(c.x - rad, c.y - rad),
            size = Size(rad * 2f, rad * 2f),
            style = Stroke(width = s * 0.18f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
    // Cute tiny clouds on both ends
    val cloudColor = if (unlocked) Color.White else fallback
    drawCircle(cloudColor, s * 0.20f, Offset(c.x - s * 0.82f, c.y + s * 0.08f))
    drawCircle(cloudColor, s * 0.15f, Offset(c.x - s * 0.62f, c.y + s * 0.12f))
    drawCircle(cloudColor, s * 0.20f, Offset(c.x + s * 0.82f, c.y + s * 0.08f))
    drawCircle(cloudColor, s * 0.15f, Offset(c.x + s * 0.62f, c.y + s * 0.12f))
}
