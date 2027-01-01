package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.story.StoryArtTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Playful, warm gouache-inspired Compose Canvas storybook illustrations for the 20 extra fun
 * stories. Every single theme renders an expressive, recognizable hero character or prop with
 * gentle sky/hill variation per [sceneIndex] so flipping pages always feels alive.
 */
@Composable
fun CuteVectorStoryScene(
    theme: StoryArtTheme,
    contentDescription: String,
    sceneIndex: Int = 0,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier.semantics {
            this.contentDescription = contentDescription
        }
    ) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        val cx = w * 0.5f
        val cy = h * 0.52f
        val unit = min(w, h)

        val palette = backdropPaletteFor(theme)
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(palette.skyTop, palette.skyBottom)
            )
        )

        // Subtle scene-based ambient sun/moon placement
        val orbShift = ((sceneIndex % 3) - 1) * w * 0.08f
        if (theme == StoryArtTheme.ROCKET || theme == StoryArtTheme.OWL ||
            theme == StoryArtTheme.CAMPFIRE || theme == StoryArtTheme.LANTERN ||
            theme == StoryArtTheme.TELESCOPE || theme == StoryArtTheme.MAGIC_BOOK
        ) {
            drawStarryNight(w, h, sceneIndex)
        } else {
            drawCircle(
                color = palette.sunColor.copy(alpha = 0.28f),
                radius = unit * 0.26f,
                center = Offset(w * 0.80f + orbShift, h * 0.22f)
            )
            drawCircle(
                color = palette.sunColor,
                radius = unit * 0.14f,
                center = Offset(w * 0.80f + orbShift, h * 0.22f)
            )
            drawSoftCloud(Offset(w * 0.18f - orbShift * 0.5f, h * 0.22f), unit * 0.14f, Color.White.copy(alpha = 0.82f))
            drawSoftCloud(Offset(w * 0.60f + orbShift * 0.3f, h * 0.16f), unit * 0.10f, Color.White.copy(alpha = 0.65f))
        }

        // Rolling storybook hills at the bottom
        drawHill(w, h, topY = h * 0.72f, arch = h * 0.11f, color = palette.hillBack, phase = sceneIndex * 0.3f)
        drawHill(w, h, topY = h * 0.81f, arch = h * 0.08f, color = palette.hillFront, phase = -sceneIndex * 0.2f)

        // Tiny decorative sparkles around the hero
        drawSparkle(Offset(cx - unit * 0.44f, cy - unit * 0.18f), unit * 0.045f, Color.White.copy(alpha = 0.88f))
        drawSparkle(Offset(cx + unit * 0.44f, cy - unit * 0.10f), unit * 0.036f, Color(0xFFFFF3B0))

        // Gentle horizontal offset per scene to make story beats feel dynamic
        val swayX = when (sceneIndex % 3) {
            1 -> -unit * 0.05f
            2 -> unit * 0.05f
            else -> 0f
        }
        val heroCenter = Offset(cx + swayX, cy)

        when (theme) {
            StoryArtTheme.CAT -> drawCuteCat(heroCenter, unit)
            StoryArtTheme.FROG -> drawCuteFrog(heroCenter, unit)
            StoryArtTheme.CAKE -> drawBirthdayCake(heroCenter, unit)
            StoryArtTheme.ROCKET -> drawRedRocket(heroCenter, unit)
            StoryArtTheme.DUCK -> drawRubberDuck(heroCenter, unit)
            StoryArtTheme.TRAIN -> drawBlueTrain(heroCenter, unit)
            StoryArtTheme.RAINBOW -> drawBigRainbow(w, h, unit)
            StoryArtTheme.COOKIE -> drawYummyCookie(heroCenter, unit)
            StoryArtTheme.BEAR -> drawHoneyBear(heroCenter, unit)
            StoryArtTheme.BALLOON -> drawRedBalloon(heroCenter, unit)
            StoryArtTheme.APPLE -> drawHappyApple(heroCenter, unit)
            StoryArtTheme.BIRD -> drawSingingBird(heroCenter, unit)
            StoryArtTheme.ROBOT -> drawDancingRobot(heroCenter, unit)
            StoryArtTheme.BEACH -> drawSandcastle(heroCenter, unit)
            StoryArtTheme.PIZZA -> drawCheesyPizza(heroCenter, unit)
            StoryArtTheme.FLOWER -> drawSunflower(heroCenter, unit)
            StoryArtTheme.KITE -> drawDancingKite(heroCenter, unit)
            StoryArtTheme.SNOWMAN -> drawCheerfulSnowman(heroCenter, unit)
            StoryArtTheme.CROWN -> drawGoldenCrown(heroCenter, unit)
            StoryArtTheme.DINO -> drawFriendlyDino(heroCenter, unit)
            StoryArtTheme.NONE -> Unit
            else -> if (!drawExtraStoryTheme2(theme, heroCenter, unit)) {
                drawExtraStoryTheme3(theme, heroCenter, unit)
            }
        }
    }
}

private data class BackdropPalette(
    val skyTop: Color,
    val skyBottom: Color,
    val sunColor: Color,
    val hillBack: Color,
    val hillFront: Color
)

private fun backdropPaletteFor(theme: StoryArtTheme): BackdropPalette = when (theme) {
    StoryArtTheme.ROCKET, StoryArtTheme.OWL, StoryArtTheme.CAMPFIRE,
    StoryArtTheme.LANTERN, StoryArtTheme.TELESCOPE, StoryArtTheme.MAGIC_BOOK -> BackdropPalette(
        Color(0xFF1F275C), Color(0xFF3E4B94), Color(0xFFFFE57F), Color(0xFF282E66), Color(0xFF1E224F)
    )
    StoryArtTheme.SNOWMAN, StoryArtTheme.PENGUIN -> BackdropPalette(
        Color(0xFFC8E7FF), Color(0xFFEFF8FF), Color(0xFFFFF3B0), Color(0xFFDCF0FF), Color(0xFFFFFFFF)
    )
    StoryArtTheme.SUBMARINE, StoryArtTheme.DOLPHIN, StoryArtTheme.WHALE, StoryArtTheme.OCTOPUS -> BackdropPalette(
        Color(0xFF1B86C9), Color(0xFF6DD5FA), Color(0xFFFFE57F), Color(0xFF14659B), Color(0xFF0E4D78)
    )
    StoryArtTheme.BEACH -> BackdropPalette(
        Color(0xFF7AD0FF), Color(0xFFD6F4FF), Color(0xFFFFD54F), Color(0xFF3AB8EB), Color(0xFFFFE3A3)
    )
    StoryArtTheme.CAKE, StoryArtTheme.BALLOON, StoryArtTheme.PIZZA -> BackdropPalette(
        Color(0xFFFFE0EC), Color(0xFFFFF6F9), Color(0xFFFFCC4D), Color(0xFFFFC9DC), Color(0xFFFFB4CE)
    )
    StoryArtTheme.FROG, StoryArtTheme.APPLE, StoryArtTheme.FLOWER, StoryArtTheme.DINO -> BackdropPalette(
        Color(0xFFC7F0D8), Color(0xFFF3FFF6), Color(0xFFFFD95A), Color(0xFF8CD99D), Color(0xFF68C27F)
    )
    StoryArtTheme.RAINBOW, StoryArtTheme.BIRD, StoryArtTheme.TRAIN, StoryArtTheme.KITE -> BackdropPalette(
        Color(0xFFB5E3FF), Color(0xFFEFF9FF), Color(0xFFFFD54F), Color(0xFF91DB9B), Color(0xFF6CC77C)
    )
    StoryArtTheme.ROBOT -> BackdropPalette(
        Color(0xFFD9D1FF), Color(0xFFF4F1FF), Color(0xFFFFE066), Color(0xFFB9AEFA), Color(0xFF9B8CF5)
    )
    else -> BackdropPalette(
        Color(0xFFFFE7C4), Color(0xFFFFF8EC), Color(0xFFFFC93C), Color(0xFFFFD094), Color(0xFFF9B86B)
    )
}

private fun DrawScope.drawHill(w: Float, h: Float, topY: Float, arch: Float, color: Color, phase: Float) {
    val path = Path().apply {
        moveTo(0f, h)
        lineTo(0f, topY + arch * 0.4f)
        cubicTo(
            w * (0.28f + phase * 0.08f), topY - arch,
            w * (0.68f - phase * 0.08f), topY - arch * 0.7f,
            w, topY + arch * 0.35f
        )
        lineTo(w, h)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawSoftCloud(center: Offset, r: Float, color: Color) {
    drawCircle(color, r * 0.62f, center + Offset(-r * 0.58f, r * 0.12f))
    drawCircle(color, r * 0.78f, center)
    drawCircle(color, r * 0.56f, center + Offset(r * 0.62f, r * 0.16f))
    drawRoundRect(
        color = color,
        topLeft = Offset(center.x - r * 0.9f, center.y + r * 0.05f),
        size = Size(r * 1.8f, r * 0.62f),
        cornerRadius = CornerRadius(r * 0.3f, r * 0.3f)
    )
}

private fun DrawScope.drawStarryNight(w: Float, h: Float, sceneIndex: Int) {
    val pts = listOf(
        Offset(w * 0.14f, h * 0.18f), Offset(w * 0.30f, h * 0.12f),
        Offset(w * 0.74f, h * 0.15f), Offset(w * 0.88f, h * 0.28f),
        Offset(w * 0.22f, h * 0.42f), Offset(w * 0.80f, h * 0.48f),
        Offset(w * 0.45f, h * 0.16f)
    )
    val unit = min(w, h)
    pts.forEachIndexed { idx, p ->
        val sz = unit * if ((idx + sceneIndex) % 2 == 0) 0.032f else 0.02f
        drawSparkle(p, sz, Color(0xFFFFF0A6))
    }
    // Cute crescent moon
    val moonC = Offset(w * 0.80f, h * 0.24f)
    drawCircle(Color(0xFFFFE57F), unit * 0.13f, moonC)
    drawCircle(Color(0xFF28326D), unit * 0.105f, moonC + Offset(unit * 0.055f, -unit * 0.03f))
}

private fun DrawScope.drawSparkle(center: Offset, r: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - r)
        quadraticTo(center.x + r * 0.18f, center.y - r * 0.18f, center.x + r, center.y)
        quadraticTo(center.x + r * 0.18f, center.y + r * 0.18f, center.x, center.y + r)
        quadraticTo(center.x - r * 0.18f, center.y + r * 0.18f, center.x - r, center.y)
        quadraticTo(center.x - r * 0.18f, center.y - r * 0.18f, center.x, center.y - r)
        close()
    }
    drawPath(path, color)
}

internal fun DrawScope.drawCuteFace(c: Offset, unit: Float, cheekColor: Color = Color(0xFFFF98A6), sleepy: Boolean = false) {
    val eyeOffsetX = unit * 0.095f
    val eyeY = c.y - unit * 0.02f
    val eyeInk = Color(0xFF2E2438)
    // Rosy cheeks
    drawCircle(cheekColor.copy(alpha = 0.65f), unit * 0.045f, Offset(c.x - eyeOffsetX * 1.35f, eyeY + unit * 0.065f))
    drawCircle(cheekColor.copy(alpha = 0.65f), unit * 0.045f, Offset(c.x + eyeOffsetX * 1.35f, eyeY + unit * 0.065f))
    if (sleepy) {
        val stroke = Stroke(width = unit * 0.022f, cap = StrokeCap.Round)
        drawLine(eyeInk, Offset(c.x - eyeOffsetX - unit * 0.03f, eyeY), Offset(c.x - eyeOffsetX + unit * 0.03f, eyeY), strokeWidth = stroke.width, cap = StrokeCap.Round)
        drawLine(eyeInk, Offset(c.x + eyeOffsetX - unit * 0.03f, eyeY), Offset(c.x + eyeOffsetX + unit * 0.03f, eyeY), strokeWidth = stroke.width, cap = StrokeCap.Round)
    } else {
        drawCircle(eyeInk, unit * 0.032f, Offset(c.x - eyeOffsetX, eyeY))
        drawCircle(eyeInk, unit * 0.032f, Offset(c.x + eyeOffsetX, eyeY))
        drawCircle(Color.White, unit * 0.012f, Offset(c.x - eyeOffsetX + unit * 0.01f, eyeY - unit * 0.012f))
        drawCircle(Color.White, unit * 0.012f, Offset(c.x + eyeOffsetX + unit * 0.01f, eyeY - unit * 0.012f))
    }
    // Smile
    val smile = Path().apply {
        moveTo(c.x - unit * 0.045f, eyeY + unit * 0.055f)
        quadraticTo(c.x, eyeY + unit * 0.105f, c.x + unit * 0.045f, eyeY + unit * 0.055f)
    }
    drawPath(smile, eyeInk, style = Stroke(width = unit * 0.02f, cap = StrokeCap.Round))
}

private fun DrawScope.drawCuteCat(c: Offset, u: Float) {
    val orange = Color(0xFFFF9642)
    val darkOrange = Color(0xFFE07120)
    // Ears
    val leftEar = Path().apply {
        moveTo(c.x - u * 0.23f, c.y - u * 0.08f)
        lineTo(c.x - u * 0.19f, c.y - u * 0.34f)
        lineTo(c.x - u * 0.04f, c.y - u * 0.19f)
        close()
    }
    val rightEar = Path().apply {
        moveTo(c.x + u * 0.23f, c.y - u * 0.08f)
        lineTo(c.x + u * 0.19f, c.y - u * 0.34f)
        lineTo(c.x + u * 0.04f, c.y - u * 0.19f)
        close()
    }
    drawPath(leftEar, orange)
    drawPath(rightEar, orange)
    drawCircle(Color(0xFFFFC1CC), u * 0.055f, c + Offset(-u * 0.145f, -u * 0.20f))
    drawCircle(Color(0xFFFFC1CC), u * 0.055f, c + Offset(u * 0.145f, -u * 0.20f))
    // Tail
    val tail = Path().apply {
        moveTo(c.x + u * 0.20f, c.y + u * 0.24f)
        quadraticTo(c.x + u * 0.42f, c.y + u * 0.26f, c.x + u * 0.36f, c.y + u * 0.04f)
    }
    drawPath(tail, darkOrange, style = Stroke(width = u * 0.07f, cap = StrokeCap.Round))
    // Body + head
    drawOval(orange, Offset(c.x - u * 0.22f, c.y + u * 0.05f), Size(u * 0.44f, u * 0.31f))
    drawOval(Color(0xFFFFF3E0), Offset(c.x - u * 0.12f, c.y + u * 0.14f), Size(u * 0.24f, u * 0.19f))
    drawCircle(orange, u * 0.24f, c + Offset(0f, -u * 0.02f))
    // Forehead stripes
    drawRoundRect(darkOrange, Offset(c.x - u * 0.025f, c.y - u * 0.24f), Size(u * 0.05f, u * 0.09f), CornerRadius(u * 0.02f))
    drawRoundRect(darkOrange, Offset(c.x - u * 0.10f, c.y - u * 0.22f), Size(u * 0.04f, u * 0.07f), CornerRadius(u * 0.02f))
    drawRoundRect(darkOrange, Offset(c.x + u * 0.06f, c.y - u * 0.22f), Size(u * 0.04f, u * 0.07f), CornerRadius(u * 0.02f))
    // Whiskers
    val ws = Stroke(width = u * 0.014f, cap = StrokeCap.Round)
    drawLine(Color(0xFF704224), c + Offset(-u * 0.18f, u * 0.02f), c + Offset(-u * 0.31f, u * 0.0f), ws.width, StrokeCap.Round)
    drawLine(Color(0xFF704224), c + Offset(-u * 0.18f, u * 0.06f), c + Offset(-u * 0.31f, u * 0.09f), ws.width, StrokeCap.Round)
    drawLine(Color(0xFF704224), c + Offset(u * 0.18f, u * 0.02f), c + Offset(u * 0.31f, u * 0.0f), ws.width, StrokeCap.Round)
    drawLine(Color(0xFF704224), c + Offset(u * 0.18f, u * 0.06f), c + Offset(u * 0.31f, u * 0.09f), ws.width, StrokeCap.Round)
    drawCuteFace(c + Offset(0f, -u * 0.01f), u)
}

private fun DrawScope.drawCuteFrog(c: Offset, u: Float) {
    val green = Color(0xFF42C767)
    val darkGreen = Color(0xFF28A44E)
    // Lily pad
    drawOval(darkGreen, Offset(c.x - u * 0.38f, c.y + u * 0.22f), Size(u * 0.76f, u * 0.18f))
    // Eyes bumps
    drawCircle(green, u * 0.11f, c + Offset(-u * 0.14f, -u * 0.19f))
    drawCircle(green, u * 0.11f, c + Offset(u * 0.14f, -u * 0.19f))
    drawCircle(Color.White, u * 0.075f, c + Offset(-u * 0.14f, -u * 0.19f))
    drawCircle(Color.White, u * 0.075f, c + Offset(u * 0.14f, -u * 0.19f))
    drawCircle(Color(0xFF2E2438), u * 0.036f, c + Offset(-u * 0.14f, -u * 0.19f))
    drawCircle(Color(0xFF2E2438), u * 0.036f, c + Offset(u * 0.14f, -u * 0.19f))
    // Body/head
    drawOval(green, Offset(c.x - u * 0.27f, c.y - u * 0.15f), Size(u * 0.54f, u * 0.42f))
    drawOval(Color(0xFFD5F9B7), Offset(c.x - u * 0.18f, c.y + u * 0.04f), Size(u * 0.36f, u * 0.20f))
    // Cheeks + wide grin
    drawCircle(Color(0xFFFF98A6), u * 0.048f, c + Offset(-u * 0.15f, -u * 0.02f))
    drawCircle(Color(0xFFFF98A6), u * 0.048f, c + Offset(u * 0.15f, -u * 0.02f))
    val smile = Path().apply {
        moveTo(c.x - u * 0.11f, c.y + u * 0.01f)
        quadraticTo(c.x, c.y + u * 0.11f, c.x + u * 0.11f, c.y + u * 0.01f)
    }
    drawPath(smile, Color(0xFF2E2438), style = Stroke(width = u * 0.024f, cap = StrokeCap.Round))
}

private fun DrawScope.drawBirthdayCake(c: Offset, u: Float) {
    // Plate
    drawOval(Color(0xFFFFFFFF), Offset(c.x - u * 0.36f, c.y + u * 0.22f), Size(u * 0.72f, u * 0.14f))
    // Cake layers
    drawRoundRect(Color(0xFFFFA9C5), Offset(c.x - u * 0.28f, c.y - u * 0.02f), Size(u * 0.56f, u * 0.30f), CornerRadius(u * 0.06f))
    drawRoundRect(Color(0xFFFFF5E4), Offset(c.x - u * 0.28f, c.y - u * 0.06f), Size(u * 0.56f, u * 0.12f), CornerRadius(u * 0.06f))
    // Icing drips
    for (i in -2..2) {
        drawCircle(Color(0xFFFFF5E4), u * 0.055f, Offset(c.x + i * u * 0.11f, c.y + u * 0.04f))
    }
    // 5 colorful candles
    val candleColors = listOf(Color(0xFF4DABF7), Color(0xFFFFD43B), Color(0xFF69DB7C), Color(0xFF9775FA), Color(0xFFFF6B6B))
    candleColors.forEachIndexed { idx, col ->
        val x = c.x + (idx - 2) * u * 0.095f
        drawRoundRect(col, Offset(x - u * 0.02f, c.y - u * 0.22f), Size(u * 0.04f, u * 0.16f), CornerRadius(u * 0.015f))
        drawOval(Color(0xFFFFB703), Offset(x - u * 0.022f, c.y - u * 0.31f), Size(u * 0.044f, u * 0.075f))
        drawCircle(Color(0xFFFFF3B0), u * 0.016f, Offset(x, c.y - u * 0.265f))
    }
    drawCuteFace(c + Offset(0f, u * 0.14f), u * 0.72f)
}

private fun DrawScope.drawRedRocket(c: Offset, u: Float) {
    rotate(degrees = -18f, pivot = c) {
        // Exhaust flame
        val flame = Path().apply {
            moveTo(c.x - u * 0.11f, c.y + u * 0.19f)
            lineTo(c.x, c.y + u * 0.42f)
            lineTo(c.x + u * 0.11f, c.y + u * 0.19f)
            close()
        }
        drawPath(flame, Color(0xFFFF922B))
        drawOval(Color(0xFFFFE066), Offset(c.x - u * 0.055f, c.y + u * 0.18f), Size(u * 0.11f, u * 0.14f))
        // Fins
        val finL = Path().apply {
            moveTo(c.x - u * 0.14f, c.y + u * 0.04f)
            lineTo(c.x - u * 0.27f, c.y + u * 0.24f)
            lineTo(c.x - u * 0.12f, c.y + u * 0.20f)
            close()
        }
        val finR = Path().apply {
            moveTo(c.x + u * 0.14f, c.y + u * 0.04f)
            lineTo(c.x + u * 0.27f, c.y + u * 0.24f)
            lineTo(c.x + u * 0.12f, c.y + u * 0.20f)
            close()
        }
        drawPath(finL, Color(0xFFFF4D62))
        drawPath(finR, Color(0xFFFF4D62))
        // Body
        drawOval(Color(0xFFFFFFFF), Offset(c.x - u * 0.16f, c.y - u * 0.28f), Size(u * 0.32f, u * 0.50f))
        // Nose cone
        val nose = Path().apply {
            moveTo(c.x - u * 0.135f, c.y - u * 0.13f)
            quadraticTo(c.x, c.y - u * 0.40f, c.x + u * 0.135f, c.y - u * 0.13f)
            close()
        }
        drawPath(nose, Color(0xFFFF4D62))
        // Window
        drawCircle(Color(0xFF4DABF7), u * 0.085f, c + Offset(0f, -u * 0.02f))
        drawCircle(Color(0xFFB3E5FC), u * 0.06f, c + Offset(0f, -u * 0.02f))
        drawCircle(Color.White.copy(alpha = 0.8f), u * 0.02f, c + Offset(-u * 0.025f, -u * 0.04f))
    }
}

private fun DrawScope.drawRubberDuck(c: Offset, u: Float) {
    // Blue bath bubbles
    drawCircle(Color(0xFF74C0FC).copy(alpha = 0.55f), u * 0.08f, c + Offset(-u * 0.30f, u * 0.16f))
    drawCircle(Color.White.copy(alpha = 0.8f), u * 0.065f, c + Offset(u * 0.29f, -u * 0.05f))
    drawCircle(Color.White.copy(alpha = 0.8f), u * 0.045f, c + Offset(-u * 0.26f, -u * 0.10f))
    // Body
    drawOval(Color(0xFFFFD43B), Offset(c.x - u * 0.27f, c.y + u * 0.02f), Size(u * 0.52f, u * 0.30f))
    // Wing
    drawOval(Color(0xFFFCC419), Offset(c.x - u * 0.10f, c.y + u * 0.08f), Size(u * 0.24f, u * 0.16f))
    // Head
    drawCircle(Color(0xFFFFD43B), u * 0.17f, c + Offset(-u * 0.12f, -u * 0.10f))
    // Beak
    drawOval(Color(0xFFFF7A2F), Offset(c.x - u * 0.36f, c.y - u * 0.10f), Size(u * 0.15f, u * 0.09f))
    // Eye
    drawCircle(Color(0xFF2E2438), u * 0.032f, c + Offset(-u * 0.17f, -u * 0.12f))
    drawCircle(Color.White, u * 0.012f, c + Offset(-u * 0.16f, -u * 0.132f))
}

private fun DrawScope.drawBlueTrain(c: Offset, u: Float) {
    // Steam puffs
    drawCircle(Color.White.copy(alpha = 0.88f), u * 0.07f, c + Offset(u * 0.18f, -u * 0.30f))
    drawCircle(Color.White.copy(alpha = 0.72f), u * 0.09f, c + Offset(u * 0.29f, -u * 0.38f))
    // Chimney
    drawRoundRect(Color(0xFF2E2438), Offset(c.x + u * 0.13f, c.y - u * 0.22f), Size(u * 0.09f, u * 0.18f), CornerRadius(u * 0.02f))
    // Cab + boiler
    drawRoundRect(Color(0xFF3498FF), Offset(c.x - u * 0.30f, c.y - u * 0.22f), Size(u * 0.26f, u * 0.44f), CornerRadius(u * 0.04f))
    drawRoundRect(Color(0xFF1A73CC), Offset(c.x - u * 0.33f, c.y - u * 0.26f), Size(u * 0.32f, u * 0.06f), CornerRadius(u * 0.03f))
    drawRoundRect(Color(0xFF4DABF7), Offset(c.x - u * 0.06f, c.y - u * 0.06f), Size(u * 0.36f, u * 0.28f), CornerRadius(u * 0.05f))
    // Window
    drawRoundRect(Color(0xFFFFF3BF), Offset(c.x - u * 0.24f, c.y - u * 0.15f), Size(u * 0.14f, u * 0.14f), CornerRadius(u * 0.02f))
    // Wheels
    drawCircle(Color(0xFFFF7A2F), u * 0.09f, c + Offset(-u * 0.17f, u * 0.24f))
    drawCircle(Color(0xFFFF7A2F), u * 0.09f, c + Offset(u * 0.05f, u * 0.24f))
    drawCircle(Color(0xFFFF7A2F), u * 0.09f, c + Offset(u * 0.22f, u * 0.24f))
    drawCircle(Color(0xFFFFE066), u * 0.035f, c + Offset(-u * 0.17f, u * 0.24f))
    drawCircle(Color(0xFFFFE066), u * 0.035f, c + Offset(u * 0.05f, u * 0.24f))
    drawCircle(Color(0xFFFFE066), u * 0.035f, c + Offset(u * 0.22f, u * 0.24f))
}

private fun DrawScope.drawBigRainbow(w: Float, h: Float, u: Float) {
    val colors = listOf(
        Color(0xFFFF595E), Color(0xFFFF924C), Color(0xFFFFCA3A),
        Color(0xFF8AC926), Color(0xFF1982C4), Color(0xFF6A4C93)
    )
    val base = Offset(w * 0.5f, h * 0.80f)
    colors.forEachIndexed { idx, col ->
        val r = u * (0.64f - idx * 0.062f)
        drawArc(
            color = col,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(base.x - r, base.y - r),
            size = Size(r * 2f, r * 2f),
            style = Stroke(width = u * 0.066f, cap = StrokeCap.Round)
        )
    }
    drawSoftCloud(Offset(w * 0.24f, h * 0.78f), u * 0.13f, Color.White)
    drawSoftCloud(Offset(w * 0.76f, h * 0.78f), u * 0.13f, Color.White)
}

private fun DrawScope.drawYummyCookie(c: Offset, u: Float) {
    drawCircle(Color(0xFFE09F5A), u * 0.28f, c)
    drawCircle(Color(0xFFC7843D), u * 0.28f, c, style = Stroke(width = u * 0.025f))
    val chips = listOf(
        Offset(-0.12f, -0.11f), Offset(0.11f, -0.14f), Offset(0.16f, 0.08f),
        Offset(-0.16f, 0.11f), Offset(0.02f, 0.17f), Offset(0.0f, -0.02f)
    )
    chips.forEach {
        drawCircle(Color(0xFF5D3A1A), u * 0.042f, c + Offset(it.x * u, it.y * u))
    }
    drawCuteFace(c + Offset(0f, u * 0.04f), u * 0.72f)
}

private fun DrawScope.drawHoneyBear(c: Offset, u: Float) {
    val brown = Color(0xFFB5764A)
    val darkBrown = Color(0xFF8C5630)
    // Ears
    drawCircle(brown, u * 0.10f, c + Offset(-u * 0.19f, -u * 0.20f))
    drawCircle(brown, u * 0.10f, c + Offset(u * 0.19f, -u * 0.20f))
    drawCircle(Color(0xFFFFD8B5), u * 0.055f, c + Offset(-u * 0.19f, -u * 0.20f))
    drawCircle(Color(0xFFFFD8B5), u * 0.055f, c + Offset(u * 0.19f, -u * 0.20f))
    // Head & snout
    drawCircle(brown, u * 0.25f, c + Offset(0f, -u * 0.02f))
    drawOval(Color(0xFFFFE1C2), Offset(c.x - u * 0.11f, c.y + u * 0.01f), Size(u * 0.22f, u * 0.15f))
    drawOval(darkBrown, Offset(c.x - u * 0.045f, c.y + u * 0.02f), Size(u * 0.09f, u * 0.06f))
    // Golden honey hat on top
    drawRoundRect(Color(0xFFFFC42E), Offset(c.x - u * 0.19f, c.y - u * 0.30f), Size(u * 0.38f, u * 0.11f), CornerRadius(u * 0.04f))
    drawOval(Color(0xFFFF922B), Offset(c.x - u * 0.24f, c.y - u * 0.22f), Size(u * 0.48f, u * 0.07f))
    drawCuteFace(c + Offset(0f, -u * 0.05f), u * 0.90f)
}

private fun DrawScope.drawRedBalloon(c: Offset, u: Float) {
    // Curly string
    val string = Path().apply {
        moveTo(c.x, c.y + u * 0.16f)
        quadraticTo(c.x - u * 0.08f, c.y + u * 0.27f, c.x + u * 0.06f, c.y + u * 0.36f)
        quadraticTo(c.x - u * 0.04f, c.y + u * 0.43f, c.x, c.y + u * 0.47f)
    }
    drawPath(string, Color(0xFF6F6379), style = Stroke(width = u * 0.018f, cap = StrokeCap.Round))
    // Balloon body
    drawOval(Color(0xFFFF4D62), Offset(c.x - u * 0.21f, c.y - u * 0.31f), Size(u * 0.42f, u * 0.48f))
    // Knot
    val knot = Path().apply {
        moveTo(c.x - u * 0.04f, c.y + u * 0.19f)
        lineTo(c.x, c.y + u * 0.14f)
        lineTo(c.x + u * 0.04f, c.y + u * 0.19f)
        close()
    }
    drawPath(knot, Color(0xFFD42F44))
    // Gloss shine
    drawOval(Color.White.copy(alpha = 0.45f), Offset(c.x - u * 0.13f, c.y - u * 0.23f), Size(u * 0.08f, u * 0.15f))
    drawCuteFace(c + Offset(0f, -u * 0.05f), u * 0.80f, cheekColor = Color(0xFFFFD6DF))
}

private fun DrawScope.drawHappyApple(c: Offset, u: Float) {
    // Stem + leaf
    drawLine(Color(0xFF6D4C41), c + Offset(0f, -u * 0.20f), c + Offset(u * 0.04f, -u * 0.34f), u * 0.036f, StrokeCap.Round)
    val leaf = Path().apply {
        moveTo(c.x + u * 0.02f, c.y - u * 0.26f)
        quadraticTo(c.x + u * 0.20f, c.y - u * 0.36f, c.x + u * 0.22f, c.y - u * 0.20f)
        quadraticTo(c.x + u * 0.10f, c.y - u * 0.16f, c.x + u * 0.02f, c.y - u * 0.26f)
        close()
    }
    drawPath(leaf, Color(0xFF26BE78))
    // Apple halves
    drawCircle(Color(0xFFFF4D4F), u * 0.22f, c + Offset(-u * 0.08f, u * 0.02f))
    drawCircle(Color(0xFFFF4D4F), u * 0.22f, c + Offset(u * 0.08f, u * 0.02f))
    drawOval(Color.White.copy(alpha = 0.38f), Offset(c.x - u * 0.22f, c.y - u * 0.10f), Size(u * 0.08f, u * 0.15f))
    drawCuteFace(c + Offset(0f, u * 0.04f), u * 0.85f, cheekColor = Color(0xFFFFC1CC))
}

private fun DrawScope.drawSingingBird(c: Offset, u: Float) {
    // Music notes
    drawCircle(Color(0xFFFF7A2F), u * 0.032f, c + Offset(u * 0.26f, -u * 0.24f))
    drawLine(Color(0xFFFF7A2F), c + Offset(u * 0.29f, -u * 0.24f), c + Offset(u * 0.29f, -u * 0.37f), u * 0.018f)
    // Branch
    drawLine(Color(0xFF8D6E63), c + Offset(-u * 0.42f, u * 0.25f), c + Offset(u * 0.42f, u * 0.22f), u * 0.045f, StrokeCap.Round)
    // Body + tail
    val tail = Path().apply {
        moveTo(c.x - u * 0.18f, c.y + u * 0.02f)
        lineTo(c.x - u * 0.38f, c.y - u * 0.10f)
        lineTo(c.x - u * 0.32f, c.y + u * 0.12f)
        close()
    }
    drawPath(tail, Color(0xFF1A73CC))
    drawOval(Color(0xFF3498FF), Offset(c.x - u * 0.22f, c.y - u * 0.14f), Size(u * 0.44f, u * 0.36f))
    drawOval(Color(0xFFE5F2FF), Offset(c.x - u * 0.08f, c.y + u * 0.02f), Size(u * 0.24f, u * 0.18f))
    drawOval(Color(0xFF74C0FC), Offset(c.x - u * 0.16f, c.y - u * 0.02f), Size(u * 0.22f, u * 0.15f))
    // Beak
    val beak = Path().apply {
        moveTo(c.x + u * 0.18f, c.y - u * 0.06f)
        lineTo(c.x + u * 0.32f, c.y - u * 0.01f)
        lineTo(c.x + u * 0.18f, c.y + u * 0.05f)
        close()
    }
    drawPath(beak, Color(0xFFFFC42E))
    drawCircle(Color(0xFF2E2438), u * 0.032f, c + Offset(u * 0.09f, -u * 0.04f))
    drawCircle(Color.White, u * 0.012f, c + Offset(u * 0.10f, -u * 0.052f))
}

private fun DrawScope.drawDancingRobot(c: Offset, u: Float) {
    // Antenna
    drawLine(Color(0xFF5A40D6), c + Offset(0f, -u * 0.22f), c + Offset(0f, -u * 0.34f), u * 0.028f, StrokeCap.Round)
    drawCircle(Color(0xFFFFC42E), u * 0.048f, c + Offset(0f, -u * 0.36f))
    // Arms (raised dancing!)
    drawLine(Color(0xFF7B61FF), c + Offset(-u * 0.22f, u * 0.12f), c + Offset(-u * 0.36f, -u * 0.06f), u * 0.055f, StrokeCap.Round)
    drawLine(Color(0xFF7B61FF), c + Offset(u * 0.22f, u * 0.12f), c + Offset(u * 0.36f, -u * 0.06f), u * 0.055f, StrokeCap.Round)
    // Head + body
    drawRoundRect(Color(0xFF9C8CFF), Offset(c.x - u * 0.22f, c.y - u * 0.22f), Size(u * 0.44f, u * 0.30f), CornerRadius(u * 0.07f))
    drawRoundRect(Color(0xFF2E2438), Offset(c.x - u * 0.17f, c.y - u * 0.17f), Size(u * 0.34f, u * 0.19f), CornerRadius(u * 0.04f))
    drawCircle(Color(0xFF5CE1E6), u * 0.036f, c + Offset(-u * 0.07f, -u * 0.08f))
    drawCircle(Color(0xFF5CE1E6), u * 0.036f, c + Offset(u * 0.07f, -u * 0.08f))
    drawRoundRect(Color(0xFF7B61FF), Offset(c.x - u * 0.20f, c.y + u * 0.10f), Size(u * 0.40f, u * 0.24f), CornerRadius(u * 0.06f))
    drawCircle(Color(0xFFFFD43B), u * 0.035f, c + Offset(-u * 0.07f, u * 0.22f))
    drawCircle(Color(0xFFFF6B6B), u * 0.035f, c + Offset(u * 0.07f, u * 0.22f))
}

private fun DrawScope.drawSandcastle(c: Offset, u: Float) {
    val sand = Color(0xFFF6C26B)
    val sandDark = Color(0xFFDDA14A)
    // Flag pole
    drawLine(Color(0xFF6D4C41), c + Offset(0f, -u * 0.18f), c + Offset(0f, -u * 0.36f), u * 0.022f, StrokeCap.Round)
    val flag = Path().apply {
        moveTo(c.x, c.y - u * 0.36f)
        lineTo(c.x + u * 0.15f, c.y - u * 0.30f)
        lineTo(c.x, c.y - u * 0.24f)
        close()
    }
    drawPath(flag, Color(0xFFFF4D62))
    // Towers
    drawRoundRect(sand, Offset(c.x - u * 0.11f, c.y - u * 0.18f), Size(u * 0.22f, u * 0.46f), CornerRadius(u * 0.02f))
    drawRoundRect(sand, Offset(c.x - u * 0.30f, c.y - u * 0.04f), Size(u * 0.60f, u * 0.34f), CornerRadius(u * 0.03f))
    // Battlements
    for (i in -2..2) {
        drawRect(sandDark, Offset(c.x + i * u * 0.11f - u * 0.035f, c.y - u * 0.08f), Size(u * 0.07f, u * 0.06f))
    }
    // Arch gate
    drawRoundRect(Color(0xFF7D5A3B), Offset(c.x - u * 0.08f, c.y + u * 0.10f), Size(u * 0.16f, u * 0.20f), CornerRadius(u * 0.08f))
}

private fun DrawScope.drawCheesyPizza(c: Offset, u: Float) {
    // Golden cheese slice triangle
    val slice = Path().apply {
        moveTo(c.x, c.y - u * 0.29f)
        lineTo(c.x + u * 0.28f, c.y + u * 0.24f)
        quadraticTo(c.x, c.y + u * 0.34f, c.x - u * 0.28f, c.y + u * 0.24f)
        close()
    }
    drawPath(slice, Color(0xFFFFD43B))
    // Crust
    val crust = Path().apply {
        moveTo(c.x - u * 0.28f, c.y + u * 0.24f)
        quadraticTo(c.x, c.y + u * 0.34f, c.x + u * 0.28f, c.y + u * 0.24f)
    }
    drawPath(crust, Color(0xFFE08D3C), style = Stroke(width = u * 0.09f, cap = StrokeCap.Round))
    // Pepperoni dots
    drawCircle(Color(0xFFFF4D4F), u * 0.055f, c + Offset(-u * 0.07f, u * 0.09f))
    drawCircle(Color(0xFFFF4D4F), u * 0.055f, c + Offset(u * 0.10f, u * 0.12f))
    drawCircle(Color(0xFFFF4D4F), u * 0.045f, c + Offset(u * 0.01f, -u * 0.06f))
    drawCuteFace(c + Offset(0f, u * 0.03f), u * 0.65f)
}

private fun DrawScope.drawSunflower(c: Offset, u: Float) {
    // Stem + leaves
    drawLine(Color(0xFF26BE78), c + Offset(0f, u * 0.08f), c + Offset(0f, u * 0.38f), u * 0.048f, StrokeCap.Round)
    drawOval(Color(0xFF42C767), Offset(c.x - u * 0.20f, c.y + u * 0.22f), Size(u * 0.18f, u * 0.09f))
    drawOval(Color(0xFF42C767), Offset(c.x + u * 0.02f, c.y + u * 0.22f), Size(u * 0.18f, u * 0.09f))
    // 10 golden petals
    for (i in 0 until 10) {
        val ang = i * (2f * PI.toFloat() / 10f)
        val px = c.x + cos(ang) * u * 0.19f
        val py = c.y - u * 0.04f + sin(ang) * u * 0.19f
        drawCircle(Color(0xFFFFCA28), u * 0.09f, Offset(px, py))
    }
    drawCircle(Color(0xFF795548), u * 0.16f, c + Offset(0f, -u * 0.04f))
    drawCuteFace(c + Offset(0f, -u * 0.04f), u * 0.72f, cheekColor = Color(0xFFFFAB91))
}

private fun DrawScope.drawDancingKite(c: Offset, u: Float) {
    // Tail string + bows
    val tail = Path().apply {
        moveTo(c.x - u * 0.04f, c.y + u * 0.18f)
        quadraticTo(c.x + u * 0.16f, c.y + u * 0.30f, c.x - u * 0.08f, c.y + u * 0.42f)
    }
    drawPath(tail, Color(0xFF6F6379), style = Stroke(width = u * 0.018f, cap = StrokeCap.Round))
    drawCircle(Color(0xFFFF4D62), u * 0.036f, c + Offset(u * 0.05f, u * 0.27f))
    drawCircle(Color(0xFFFFC42E), u * 0.036f, c + Offset(0f, u * 0.36f))
    rotate(degrees = 14f, pivot = c) {
        val topL = Path().apply {
            moveTo(c.x, c.y - u * 0.30f)
            lineTo(c.x - u * 0.20f, c.y)
            lineTo(c.x, c.y)
            close()
        }
        val topR = Path().apply {
            moveTo(c.x, c.y - u * 0.30f)
            lineTo(c.x + u * 0.20f, c.y)
            lineTo(c.x, c.y)
            close()
        }
        val botL = Path().apply {
            moveTo(c.x, c.y + u * 0.22f)
            lineTo(c.x - u * 0.20f, c.y)
            lineTo(c.x, c.y)
            close()
        }
        val botR = Path().apply {
            moveTo(c.x, c.y + u * 0.22f)
            lineTo(c.x + u * 0.20f, c.y)
            lineTo(c.x, c.y)
            close()
        }
        drawPath(topL, Color(0xFFFF7A2F))
        drawPath(topR, Color(0xFFFFC42E))
        drawPath(botL, Color(0xFF3498FF))
        drawPath(botR, Color(0xFF26BE78))
    }
}

private fun DrawScope.drawCheerfulSnowman(c: Offset, u: Float) {
    // Snow body
    drawCircle(Color.White, u * 0.22f, c + Offset(0f, u * 0.14f))
    drawCircle(Color.White, u * 0.16f, c + Offset(0f, -u * 0.12f))
    // Red scarf
    drawRoundRect(Color(0xFFFF4D62), Offset(c.x - u * 0.15f, c.y - u * 0.01f), Size(u * 0.30f, u * 0.07f), CornerRadius(u * 0.03f))
    drawRoundRect(Color(0xFFFF4D62), Offset(c.x + u * 0.05f, c.y + u * 0.02f), Size(u * 0.07f, u * 0.18f), CornerRadius(u * 0.03f))
    // Carrot nose
    val nose = Path().apply {
        moveTo(c.x, c.y - u * 0.13f)
        lineTo(c.x + u * 0.14f, c.y - u * 0.10f)
        lineTo(c.x, c.y - u * 0.07f)
        close()
    }
    drawPath(nose, Color(0xFFFF7A2F))
    // Button eyes + belly buttons
    drawCircle(Color(0xFF2E2438), u * 0.025f, c + Offset(-u * 0.055f, -u * 0.16f))
    drawCircle(Color(0xFF2E2438), u * 0.025f, c + Offset(u * 0.055f, -u * 0.16f))
    drawCircle(Color(0xFF2E2438), u * 0.028f, c + Offset(0f, u * 0.12f))
    drawCircle(Color(0xFF2E2438), u * 0.028f, c + Offset(0f, u * 0.22f))
}

private fun DrawScope.drawGoldenCrown(c: Offset, u: Float) {
    val path = Path().apply {
        moveTo(c.x - u * 0.29f, c.y + u * 0.17f)
        lineTo(c.x - u * 0.32f, c.y - u * 0.14f)
        lineTo(c.x - u * 0.14f, c.y + u * 0.01f)
        lineTo(c.x, c.y - u * 0.22f)
        lineTo(c.x + u * 0.14f, c.y + u * 0.01f)
        lineTo(c.x + u * 0.32f, c.y - u * 0.14f)
        lineTo(c.x + u * 0.29f, c.y + u * 0.17f)
        close()
    }
    drawPath(path, Color(0xFFFFCA28))
    drawPath(path, Color(0xFFD99E10), style = Stroke(width = u * 0.022f, join = StrokeJoin.Round))
    drawCircle(Color(0xFFFF4D62), u * 0.042f, c + Offset(0f, u * 0.08f))
    drawCircle(Color(0xFF3498FF), u * 0.032f, c + Offset(-u * 0.15f, u * 0.08f))
    drawCircle(Color(0xFF26BE78), u * 0.032f, c + Offset(u * 0.15f, u * 0.08f))
    drawCircle(Color(0xFFFFE57F), u * 0.038f, c + Offset(0f, -u * 0.25f))
    drawCircle(Color(0xFFFFE57F), u * 0.034f, c + Offset(-u * 0.32f, -u * 0.17f))
    drawCircle(Color(0xFFFFE57F), u * 0.034f, c + Offset(u * 0.32f, -u * 0.17f))
}

private fun DrawScope.drawFriendlyDino(c: Offset, u: Float) {
    val green = Color(0xFF38C172)
    val ridge = Color(0xFFFFC42E)
    // Back spikes
    for (i in 0..2) {
        drawCircle(ridge, u * 0.055f, c + Offset(-u * 0.18f + i * u * 0.10f, -u * 0.08f + i * u * 0.03f))
    }
    // Tail & body
    drawOval(green, Offset(c.x - u * 0.30f, c.y - u * 0.02f), Size(u * 0.50f, u * 0.32f))
    drawOval(Color(0xFFBDF5D3), Offset(c.x - u * 0.12f, c.y + u * 0.12f), Size(u * 0.24f, u * 0.16f))
    // Neck & head
    drawRoundRect(green, Offset(c.x + u * 0.04f, c.y - u * 0.28f), Size(u * 0.16f, u * 0.36f), CornerRadius(u * 0.07f))
    drawOval(green, Offset(c.x + u * 0.02f, c.y - u * 0.33f), Size(u * 0.30f, u * 0.20f))
    // Legs
    drawRoundRect(green, Offset(c.x - u * 0.18f, c.y + u * 0.22f), Size(u * 0.11f, u * 0.14f), CornerRadius(u * 0.04f))
    drawRoundRect(green, Offset(c.x + u * 0.04f, c.y + u * 0.22f), Size(u * 0.11f, u * 0.14f), CornerRadius(u * 0.04f))
    // Cute eye + smile
    drawCircle(Color(0xFF2E2438), u * 0.032f, c + Offset(u * 0.17f, -u * 0.25f))
    drawCircle(Color.White, u * 0.012f, c + Offset(u * 0.18f, -u * 0.262f))
    drawCircle(Color(0xFFFF98A6), u * 0.036f, c + Offset(u * 0.22f, -u * 0.19f))
}
