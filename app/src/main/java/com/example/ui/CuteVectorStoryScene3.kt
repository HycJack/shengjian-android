package com.example.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.story.StoryArtTheme

/**
 * Draws the 20 Batch-3 adorable storybook Canvas scenes so all 64 stories have bespoke art.
 */
internal fun DrawScope.drawExtraStoryTheme3(theme: StoryArtTheme, c: Offset, u: Float): Boolean {
    when (theme) {
        StoryArtTheme.GIRAFFE -> drawCuteGiraffe(c, u)
        StoryArtTheme.ELEPHANT -> drawCuteElephant(c, u)
        StoryArtTheme.WHALE -> drawBlueWhale(c, u)
        StoryArtTheme.STRAWBERRY -> drawRedStrawberry(c, u)
        StoryArtTheme.HELICOPTER -> drawYellowHelicopter(c, u)
        StoryArtTheme.BEE -> drawHoneyBee(c, u)
        StoryArtTheme.LADYBUG -> drawCuteLadybug(c, u)
        StoryArtTheme.DRUM -> drawToyDrum(c, u)
        StoryArtTheme.SOCK -> drawStripedSock(c, u)
        StoryArtTheme.MUSHROOM -> drawForestMushroom(c, u)
        StoryArtTheme.AIRPLANE -> drawPaperAirplane(c, u)
        StoryArtTheme.CHEF -> drawChefHatPancake(c, u)
        StoryArtTheme.SEASHELL -> drawPinkSeashell(c, u)
        StoryArtTheme.OCTOPUS -> drawCuteOctopus(c, u)
        StoryArtTheme.BICYCLE -> drawSunnyBicycle(c, u)
        StoryArtTheme.PAINTBRUSH -> drawRainbowPaintbrush(c, u)
        StoryArtTheme.TELESCOPE -> drawStarTelescope(c, u)
        StoryArtTheme.PIRATE_HAT -> drawCaptainHat(c, u)
        StoryArtTheme.CLOCK -> drawRedAlarmClock(c, u)
        StoryArtTheme.MAGIC_BOOK -> drawMagicStorybook(c, u)
        else -> return false
    }
    return true
}

private fun DrawScope.drawCuteGiraffe(c: Offset, u: Float) {
    val gold = Color(0xFFFFCA3A)
    val spot = Color(0xFFB5692A)
    // Ossicones (horns)
    drawLine(gold, c + Offset(-u * 0.08f, -u * 0.24f), c + Offset(-u * 0.12f, -u * 0.37f), u * 0.032f, StrokeCap.Round)
    drawLine(gold, c + Offset(u * 0.08f, -u * 0.24f), c + Offset(u * 0.12f, -u * 0.37f), u * 0.032f, StrokeCap.Round)
    drawCircle(spot, u * 0.034f, c + Offset(-u * 0.12f, -u * 0.37f))
    drawCircle(spot, u * 0.034f, c + Offset(u * 0.12f, -u * 0.37f))
    // Long neck + spots
    drawRoundRect(gold, Offset(c.x - u * 0.10f, c.y - u * 0.02f), Size(u * 0.20f, u * 0.40f), CornerRadius(u * 0.06f))
    drawCircle(spot, u * 0.042f, c + Offset(-u * 0.03f, u * 0.14f))
    drawCircle(spot, u * 0.035f, c + Offset(u * 0.04f, u * 0.26f))
    // Head + snout
    drawOval(gold, Offset(c.x - u * 0.20f, c.y - u * 0.26f), Size(u * 0.40f, u * 0.30f))
    drawOval(Color(0xFFFFE5A3), Offset(c.x - u * 0.13f, c.y - u * 0.10f), Size(u * 0.26f, u * 0.14f))
    drawCuteFace(c + Offset(0f, -u * 0.12f), u * 0.78f)
}

private fun DrawScope.drawCuteElephant(c: Offset, u: Float) {
    val gray = Color(0xFF9EAAB8)
    val dark = Color(0xFF7D8B9B)
    // Big floppy ears
    drawCircle(gray, u * 0.17f, c + Offset(-u * 0.22f, -u * 0.04f))
    drawCircle(gray, u * 0.17f, c + Offset(u * 0.22f, -u * 0.04f))
    drawCircle(Color(0xFFFFC1CC), u * 0.10f, c + Offset(-u * 0.22f, -u * 0.04f))
    drawCircle(Color(0xFFFFC1CC), u * 0.10f, c + Offset(u * 0.22f, -u * 0.04f))
    // Head + cute curled trunk
    drawCircle(gray, u * 0.24f, c + Offset(0f, -u * 0.02f))
    val trunk = Path().apply {
        moveTo(c.x, c.y + u * 0.02f)
        quadraticTo(c.x + u * 0.04f, c.y + u * 0.24f, c.x + u * 0.16f, c.y + u * 0.19f)
    }
    drawPath(trunk, dark, style = Stroke(width = u * 0.095f, cap = StrokeCap.Round))
    drawCuteFace(c + Offset(0f, -u * 0.07f), u * 0.85f)
}

private fun DrawScope.drawBlueWhale(c: Offset, u: Float) {
    // Water spout
    drawCircle(Color(0xFFB3E5FC), u * 0.045f, c + Offset(-u * 0.06f, -u * 0.29f))
    drawCircle(Color(0xFFB3E5FC), u * 0.045f, c + Offset(u * 0.06f, -u * 0.29f))
    drawLine(Color.White.copy(alpha = 0.85f), c + Offset(0f, -u * 0.15f), c + Offset(0f, -u * 0.27f), u * 0.032f, StrokeCap.Round)
    // Tail
    val tail = Path().apply {
        moveTo(c.x - u * 0.20f, c.y + u * 0.06f)
        lineTo(c.x - u * 0.40f, c.y - u * 0.10f)
        lineTo(c.x - u * 0.36f, c.y + u * 0.12f)
        close()
    }
    drawPath(tail, Color(0xFF1A73CC))
    // Body + belly
    drawOval(Color(0xFF3498FF), Offset(c.x - u * 0.28f, c.y - u * 0.14f), Size(u * 0.62f, u * 0.38f))
    drawOval(Color(0xFFD6F4FF), Offset(c.x - u * 0.16f, c.y + u * 0.08f), Size(u * 0.44f, u * 0.15f))
    drawCuteFace(c + Offset(u * 0.14f, 0f), u * 0.72f)
}

private fun DrawScope.drawRedStrawberry(c: Offset, u: Float) {
    val body = Path().apply {
        moveTo(c.x - u * 0.24f, c.y - u * 0.10f)
        quadraticTo(c.x - u * 0.26f, c.y + u * 0.24f, c.x, c.y + u * 0.34f)
        quadraticTo(c.x + u * 0.26f, c.y + u * 0.24f, c.x + u * 0.24f, c.y - u * 0.10f)
        quadraticTo(c.x, c.y - u * 0.24f, c.x - u * 0.24f, c.y - u * 0.10f)
        close()
    }
    drawPath(body, Color(0xFFFF4D62))
    // Green leafy crown
    drawOval(Color(0xFF26BE78), Offset(c.x - u * 0.20f, c.y - u * 0.22f), Size(u * 0.18f, u * 0.11f))
    drawOval(Color(0xFF26BE78), Offset(c.x + u * 0.02f, c.y - u * 0.22f), Size(u * 0.18f, u * 0.11f))
    drawOval(Color(0xFF42C767), Offset(c.x - u * 0.09f, c.y - u * 0.27f), Size(u * 0.18f, u * 0.13f))
    // Seeds
    val seeds = listOf(Offset(-0.12f, 0.10f), Offset(0.12f, 0.10f), Offset(0f, 0.20f), Offset(-0.10f, -0.02f), Offset(0.10f, -0.02f))
    seeds.forEach { drawCircle(Color(0xFFFFE57F), u * 0.02f, c + Offset(it.x * u, it.y * u)) }
    drawCuteFace(c + Offset(0f, u * 0.02f), u * 0.72f, cheekColor = Color(0xFFFFC1CC))
}

private fun DrawScope.drawYellowHelicopter(c: Offset, u: Float) {
    // Top rotor blades
    drawLine(Color(0xFF2E2438), c + Offset(-u * 0.36f, -u * 0.26f), c + Offset(u * 0.36f, -u * 0.26f), u * 0.042f, StrokeCap.Round)
    drawLine(Color(0xFF2E2438), c + Offset(0f, -u * 0.26f), c + Offset(0f, -u * 0.16f), u * 0.04f)
    // Tail boom + small rotor
    drawRoundRect(Color(0xFFFFA500), Offset(c.x - u * 0.38f, c.y - u * 0.04f), Size(u * 0.32f, u * 0.08f), CornerRadius(u * 0.04f))
    drawCircle(Color(0xFFFF4D62), u * 0.06f, c + Offset(-u * 0.38f, 0f))
    // Cabin + window
    drawOval(Color(0xFFFFD43B), Offset(c.x - u * 0.16f, c.y - u * 0.16f), Size(u * 0.48f, u * 0.34f))
    drawOval(Color(0xFFB3E5FC), Offset(c.x + u * 0.05f, c.y - u * 0.11f), Size(u * 0.22f, u * 0.19f))
    // Skids
    drawLine(Color(0xFF2E2438), c + Offset(-u * 0.14f, u * 0.26f), c + Offset(u * 0.28f, u * 0.26f), u * 0.036f, StrokeCap.Round)
    drawLine(Color(0xFF2E2438), c + Offset(-u * 0.02f, u * 0.16f), c + Offset(-u * 0.02f, u * 0.26f), u * 0.03f)
    drawLine(Color(0xFF2E2438), c + Offset(u * 0.16f, u * 0.16f), c + Offset(u * 0.16f, u * 0.26f), u * 0.03f)
}

private fun DrawScope.drawHoneyBee(c: Offset, u: Float) {
    // Wings
    drawOval(Color.White.copy(alpha = 0.85f), Offset(c.x - u * 0.20f, c.y - u * 0.30f), Size(u * 0.22f, u * 0.24f))
    drawOval(Color.White.copy(alpha = 0.85f), Offset(c.x - u * 0.02f, c.y - u * 0.30f), Size(u * 0.22f, u * 0.24f))
    // Body + stripes
    drawOval(Color(0xFFFFD43B), Offset(c.x - u * 0.28f, c.y - u * 0.12f), Size(u * 0.56f, u * 0.36f))
    drawRoundRect(Color(0xFF2E2438), Offset(c.x - u * 0.14f, c.y - u * 0.11f), Size(u * 0.08f, u * 0.34f), CornerRadius(u * 0.03f))
    drawRoundRect(Color(0xFF2E2438), Offset(c.x + u * 0.02f, c.y - u * 0.11f), Size(u * 0.08f, u * 0.34f), CornerRadius(u * 0.03f))
    drawCircle(Color(0xFF2E2438), u * 0.032f, c + Offset(u * 0.17f, 0f))
    drawCircle(Color(0xFFFF98A6), u * 0.038f, c + Offset(u * 0.19f, u * 0.08f))
}

private fun DrawScope.drawCuteLadybug(c: Offset, u: Float) {
    // Head
    drawCircle(Color(0xFF2E2438), u * 0.13f, c + Offset(0f, -u * 0.18f))
    // Shell
    drawCircle(Color(0xFFFF4D4F), u * 0.25f, c + Offset(0f, u * 0.04f))
    drawLine(Color(0xFF2E2438), c + Offset(0f, -u * 0.20f), c + Offset(0f, u * 0.29f), u * 0.03f)
    // Polka dots
    val dots = listOf(Offset(-0.12f, -0.02f), Offset(-0.13f, 0.14f), Offset(0.12f, -0.02f), Offset(0.13f, 0.14f))
    dots.forEach { drawCircle(Color(0xFF2E2438), u * 0.048f, c + Offset(it.x * u, it.y * u)) }
    drawCircle(Color.White, u * 0.026f, c + Offset(-u * 0.05f, -u * 0.20f))
    drawCircle(Color.White, u * 0.026f, c + Offset(u * 0.05f, -u * 0.20f))
}

private fun DrawScope.drawToyDrum(c: Offset, u: Float) {
    // Drumsticks
    drawLine(Color(0xFFC7843D), c + Offset(-u * 0.26f, -u * 0.26f), c + Offset(-u * 0.04f, -u * 0.08f), u * 0.034f, StrokeCap.Round)
    drawLine(Color(0xFFC7843D), c + Offset(u * 0.26f, -u * 0.26f), c + Offset(u * 0.04f, -u * 0.08f), u * 0.034f, StrokeCap.Round)
    drawCircle(Color(0xFFFFC42E), u * 0.042f, c + Offset(-u * 0.04f, -u * 0.08f))
    drawCircle(Color(0xFFFFC42E), u * 0.042f, c + Offset(u * 0.04f, -u * 0.08f))
    // Drum cylinder
    drawRoundRect(Color(0xFFFF4D62), Offset(c.x - u * 0.28f, c.y - u * 0.04f), Size(u * 0.56f, u * 0.34f), CornerRadius(u * 0.06f))
    drawOval(Color(0xFFFFF8EE), Offset(c.x - u * 0.28f, c.y - u * 0.14f), Size(u * 0.56f, u * 0.18f))
    // Zigzag gold trim
    val zig = Path().apply {
        moveTo(c.x - u * 0.26f, c.y + u * 0.06f)
        lineTo(c.x - u * 0.13f, c.y + u * 0.22f)
        lineTo(c.x, c.y + u * 0.06f)
        lineTo(c.x + u * 0.13f, c.y + u * 0.22f)
        lineTo(c.x + u * 0.26f, c.y + u * 0.06f)
    }
    drawPath(zig, Color(0xFFFFCA28), style = Stroke(width = u * 0.036f, cap = StrokeCap.Round))
}

private fun DrawScope.drawStripedSock(c: Offset, u: Float) {
    rotate(-12f, c) {
        drawRoundRect(Color(0xFF3498FF), Offset(c.x - u * 0.13f, c.y - u * 0.28f), Size(u * 0.26f, u * 0.44f), CornerRadius(u * 0.08f))
        drawRoundRect(Color(0xFF3498FF), Offset(c.x - u * 0.13f, c.y + u * 0.04f), Size(u * 0.42f, u * 0.20f), CornerRadius(u * 0.10f))
        drawRoundRect(Color(0xFFFFD43B), Offset(c.x - u * 0.13f, c.y - u * 0.28f), Size(u * 0.26f, u * 0.09f), CornerRadius(u * 0.04f))
        drawRoundRect(Color.White, Offset(c.x - u * 0.13f, c.y - u * 0.10f), Size(u * 0.26f, u * 0.06f), CornerRadius(u * 0.02f))
        drawCircle(Color(0xFFFFD43B), u * 0.09f, c + Offset(u * 0.20f, u * 0.14f))
    }
}

private fun DrawScope.drawForestMushroom(c: Offset, u: Float) {
    // Stem
    drawRoundRect(Color(0xFFFFF3E0), Offset(c.x - u * 0.12f, c.y + u * 0.02f), Size(u * 0.24f, u * 0.30f), CornerRadius(u * 0.07f))
    // Cap
    drawArc(Color(0xFFFF4D4F), 180f, 180f, true, Offset(c.x - u * 0.32f, c.y - u * 0.24f), Size(u * 0.64f, u * 0.56f))
    // Polka dots
    drawCircle(Color.White, u * 0.055f, c + Offset(-u * 0.14f, -u * 0.07f))
    drawCircle(Color.White, u * 0.065f, c + Offset(u * 0.02f, -u * 0.15f))
    drawCircle(Color.White, u * 0.048f, c + Offset(u * 0.17f, -u * 0.06f))
    drawCuteFace(c + Offset(0f, u * 0.14f), u * 0.55f)
}

private fun DrawScope.drawPaperAirplane(c: Offset, u: Float) {
    rotate(-14f, c) {
        val topWing = Path().apply { moveTo(c.x - u * 0.32f, c.y - u * 0.02f); lineTo(c.x + u * 0.36f, c.y - u * 0.12f); lineTo(c.x - u * 0.16f, c.y + u * 0.16f); close() }
        val shadow = Path().apply { moveTo(c.x - u * 0.16f, c.y + u * 0.16f); lineTo(c.x + u * 0.36f, c.y - u * 0.12f); lineTo(c.x - u * 0.06f, c.y + u * 0.24f); close() }
        val botWing = Path().apply { moveTo(c.x - u * 0.06f, c.y + u * 0.24f); lineTo(c.x + u * 0.36f, c.y - u * 0.12f); lineTo(c.x + u * 0.02f, c.y + u * 0.08f); close() }
        drawPath(topWing, Color.White)
        drawPath(shadow, Color(0xFFB3E5FC))
        drawPath(botWing, Color(0xFFEAF6FF))
        drawLine(Color(0xFF3498FF), c + Offset(-u * 0.10f, u * 0.06f), c + Offset(u * 0.22f, -u * 0.08f), u * 0.025f, StrokeCap.Round)
    }
}

private fun DrawScope.drawChefHatPancake(c: Offset, u: Float) {
    // Golden pancake stack + butter
    drawOval(Color(0xFFE5A45A), Offset(c.x - u * 0.28f, c.y + u * 0.12f), Size(u * 0.56f, u * 0.18f))
    drawOval(Color(0xFFFFC42E), Offset(c.x - u * 0.26f, c.y + u * 0.02f), Size(u * 0.52f, u * 0.16f))
    drawRoundRect(Color(0xFFFFF5D6), Offset(c.x - u * 0.08f, c.y - u * 0.02f), Size(u * 0.16f, u * 0.08f), CornerRadius(u * 0.02f))
    // Fluffy chef hat floating above
    drawCircle(Color.White, u * 0.13f, c + Offset(-u * 0.13f, -u * 0.19f))
    drawCircle(Color.White, u * 0.14f, c + Offset(0f, -u * 0.24f))
    drawCircle(Color.White, u * 0.13f, c + Offset(u * 0.13f, -u * 0.19f))
    drawRoundRect(Color.White, Offset(c.x - u * 0.18f, c.y - u * 0.16f), Size(u * 0.36f, u * 0.10f), CornerRadius(u * 0.03f))
}

private fun DrawScope.drawPinkSeashell(c: Offset, u: Float) {
    val fan = Path().apply {
        moveTo(c.x, c.y + u * 0.26f)
        quadraticTo(c.x - u * 0.38f, c.y + u * 0.02f, c.x - u * 0.22f, c.y - u * 0.20f)
        quadraticTo(c.x, c.y - u * 0.34f, c.x + u * 0.22f, c.y - u * 0.20f)
        quadraticTo(c.x + u * 0.38f, c.y + u * 0.02f, c.x, c.y + u * 0.26f)
        close()
    }
    drawPath(fan, Color(0xFFFF9EC4))
    for (i in -2..2) {
        drawLine(Color(0xFFFFE0EC), c + Offset(0f, u * 0.22f), c + Offset(i * u * 0.11f, -u * 0.14f), u * 0.022f, StrokeCap.Round)
    }
    drawCircle(Color.White, u * 0.075f, c + Offset(0f, u * 0.08f))
}

private fun DrawScope.drawCuteOctopus(c: Offset, u: Float) {
    val purple = Color(0xFF9775FA)
    for (i in -2..2) {
        drawRoundRect(purple, Offset(c.x + i * u * 0.12f - u * 0.045f, c.y + u * 0.08f), Size(u * 0.09f, u * 0.26f), CornerRadius(u * 0.045f))
    }
    drawCircle(purple, u * 0.23f, c + Offset(0f, -u * 0.04f))
    drawCuteFace(c + Offset(0f, -u * 0.02f), u * 0.85f, cheekColor = Color(0xFFFFC1CC))
}

private fun DrawScope.drawSunnyBicycle(c: Offset, u: Float) {
    // Wheels
    drawCircle(Color(0xFF2E2438), u * 0.16f, c + Offset(-u * 0.24f, u * 0.12f), style = Stroke(u * 0.045f))
    drawCircle(Color(0xFF2E2438), u * 0.16f, c + Offset(u * 0.24f, u * 0.12f), style = Stroke(u * 0.045f))
    // Frame
    drawLine(Color(0xFF26BE78), c + Offset(-u * 0.24f, u * 0.12f), c + Offset(0f, -u * 0.06f), u * 0.045f, StrokeCap.Round)
    drawLine(Color(0xFF26BE78), c + Offset(0f, -u * 0.06f), c + Offset(u * 0.18f, -u * 0.06f), u * 0.045f, StrokeCap.Round)
    drawLine(Color(0xFF26BE78), c + Offset(u * 0.18f, -u * 0.06f), c + Offset(u * 0.24f, u * 0.12f), u * 0.045f, StrokeCap.Round)
    drawLine(Color(0xFF26BE78), c + Offset(-u * 0.24f, u * 0.12f), c + Offset(u * 0.04f, u * 0.12f), u * 0.045f, StrokeCap.Round)
    drawLine(Color(0xFF26BE78), c + Offset(0f, -u * 0.06f), c + Offset(u * 0.04f, u * 0.12f), u * 0.045f, StrokeCap.Round)
    // Bell & seat
    drawCircle(Color(0xFFFFCA28), u * 0.045f, c + Offset(u * 0.16f, -u * 0.16f))
    drawRoundRect(Color(0xFFFF7A2F), Offset(c.x - u * 0.08f, c.y - u * 0.14f), Size(u * 0.14f, u * 0.06f), CornerRadius(u * 0.03f))
}

private fun DrawScope.drawRainbowPaintbrush(c: Offset, u: Float) {
    rotate(-32f, c) {
        drawRoundRect(Color(0xFFC7843D), Offset(c.x - u * 0.045f, c.y - u * 0.06f), Size(u * 0.09f, u * 0.42f), CornerRadius(u * 0.04f))
        drawRoundRect(Color(0xFFB3BECB), Offset(c.x - u * 0.065f, c.y - u * 0.16f), Size(u * 0.13f, u * 0.12f), CornerRadius(u * 0.02f))
        val tip = Path().apply {
            moveTo(c.x - u * 0.07f, c.y - u * 0.16f)
            quadraticTo(c.x - u * 0.10f, c.y - u * 0.34f, c.x, c.y - u * 0.38f)
            quadraticTo(c.x + u * 0.10f, c.y - u * 0.34f, c.x + u * 0.07f, c.y - u * 0.16f)
            close()
        }
        drawPath(tip, Color(0xFF3498FF))
    }
    drawCircle(Color(0xFFFFD43B), u * 0.055f, c + Offset(-u * 0.24f, -u * 0.14f))
    drawCircle(Color(0xFFFF6B9D), u * 0.048f, c + Offset(u * 0.24f, -u * 0.08f))
    drawCircle(Color(0xFF26BE78), u * 0.042f, c + Offset(u * 0.20f, u * 0.14f))
}

private fun DrawScope.drawStarTelescope(c: Offset, u: Float) {
    // Tripod
    drawLine(Color(0xFF8D6E63), c + Offset(0f, u * 0.02f), c + Offset(-u * 0.22f, u * 0.34f), u * 0.04f, StrokeCap.Round)
    drawLine(Color(0xFF8D6E63), c + Offset(0f, u * 0.02f), c + Offset(u * 0.22f, u * 0.34f), u * 0.04f, StrokeCap.Round)
    // Scope tube
    rotate(-26f, c) {
        drawRoundRect(Color(0xFFEAF4FF), Offset(c.x - u * 0.30f, c.y - u * 0.08f), Size(u * 0.56f, u * 0.16f), CornerRadius(u * 0.05f))
        drawRoundRect(Color(0xFFFFC42E), Offset(c.x + u * 0.18f, c.y - u * 0.10f), Size(u * 0.10f, u * 0.20f), CornerRadius(u * 0.03f))
    }
}

private fun DrawScope.drawCaptainHat(c: Offset, u: Float) {
    val hat = Path().apply {
        moveTo(c.x - u * 0.36f, c.y + u * 0.14f)
        quadraticTo(c.x - u * 0.24f, c.y - u * 0.20f, c.x, c.y - u * 0.24f)
        quadraticTo(c.x + u * 0.24f, c.y - u * 0.20f, c.x + u * 0.36f, c.y + u * 0.14f)
        close()
    }
    drawPath(hat, Color(0xFF2E2438))
    drawRoundRect(Color(0xFFFFCA28), Offset(c.x - u * 0.36f, c.y + u * 0.08f), Size(u * 0.72f, u * 0.08f), CornerRadius(u * 0.04f))
    drawCircle(Color(0xFFFFD43B), u * 0.075f, c + Offset(0f, -u * 0.04f))
}

private fun DrawScope.drawRedAlarmClock(c: Offset, u: Float) {
    // Twin bells
    drawCircle(Color(0xFFFFCA28), u * 0.10f, c + Offset(-u * 0.20f, -u * 0.22f))
    drawCircle(Color(0xFFFFCA28), u * 0.10f, c + Offset(u * 0.20f, -u * 0.22f))
    // Clock body + face
    drawCircle(Color(0xFFFF4D62), u * 0.26f, c + Offset(0f, u * 0.02f))
    drawCircle(Color.White, u * 0.20f, c + Offset(0f, u * 0.02f))
    // Hands
    drawLine(Color(0xFF2E2438), c + Offset(0f, u * 0.02f), c + Offset(0f, -u * 0.12f), u * 0.032f, StrokeCap.Round)
    drawLine(Color(0xFFFF7A2F), c + Offset(0f, u * 0.02f), c + Offset(u * 0.12f, u * 0.06f), u * 0.032f, StrokeCap.Round)
    drawCircle(Color(0xFF2E2438), u * 0.03f, c + Offset(0f, u * 0.02f))
}

private fun DrawScope.drawMagicStorybook(c: Offset, u: Float) {
    // Warm golden glow
    drawCircle(Color(0xFFFFE57F).copy(alpha = 0.42f), u * 0.36f, c)
    // Open pages
    drawRoundRect(Color(0xFF7B61FF), Offset(c.x - u * 0.34f, c.y - u * 0.16f), Size(u * 0.68f, u * 0.40f), CornerRadius(u * 0.05f))
    drawRoundRect(Color(0xFFFFFAF2), Offset(c.x - u * 0.30f, c.y - u * 0.20f), Size(u * 0.29f, u * 0.38f), CornerRadius(u * 0.04f))
    drawRoundRect(Color(0xFFFFFAF2), Offset(c.x + u * 0.01f, c.y - u * 0.20f), Size(u * 0.29f, u * 0.38f), CornerRadius(u * 0.04f))
    drawCircle(Color(0xFFFFCA28), u * 0.07f, c + Offset(0f, -u * 0.28f))
    drawLine(Color(0xFFE0D2B8), c + Offset(-u * 0.24f, -u * 0.08f), c + Offset(-u * 0.07f, -u * 0.08f), u * 0.025f, StrokeCap.Round)
    drawLine(Color(0xFFE0D2B8), c + Offset(-u * 0.24f, u * 0.02f), c + Offset(-u * 0.07f, u * 0.02f), u * 0.025f, StrokeCap.Round)
    drawLine(Color(0xFFE0D2B8), c + Offset(u * 0.07f, -u * 0.08f), c + Offset(u * 0.24f, -u * 0.08f), u * 0.025f, StrokeCap.Round)
    drawLine(Color(0xFFE0D2B8), c + Offset(u * 0.07f, u * 0.02f), c + Offset(u * 0.24f, u * 0.02f), u * 0.025f, StrokeCap.Round)
}
