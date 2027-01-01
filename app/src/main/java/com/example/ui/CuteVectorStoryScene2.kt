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
 * Draws the 20 Batch-2 adorable storybook Canvas scenes cleanly so each file stays concise and modular.
 */
internal fun DrawScope.drawExtraStoryTheme2(theme: StoryArtTheme, c: Offset, u: Float): Boolean {
    when (theme) {
        StoryArtTheme.PENGUIN -> drawCutePenguin(c, u)
        StoryArtTheme.BUNNY -> drawFluffyBunny(c, u)
        StoryArtTheme.BUTTERFLY -> drawPrettyButterfly(c, u)
        StoryArtTheme.ICE_CREAM -> drawIceCreamCone(c, u)
        StoryArtTheme.BUS -> drawSchoolBus(c, u)
        StoryArtTheme.PANDA -> drawCutePanda(c, u)
        StoryArtTheme.BOAT -> drawPaperBoat(c, u)
        StoryArtTheme.CUPCAKE -> drawSweetCupcake(c, u)
        StoryArtTheme.OWL -> drawNightOwl(c, u)
        StoryArtTheme.SUBMARINE -> drawYellowSubmarine(c, u)
        StoryArtTheme.CAMPFIRE -> drawWarmCampfire(c, u)
        StoryArtTheme.TURTLE -> drawHappyTurtle(c, u)
        StoryArtTheme.CARROT -> drawBigCarrot(c, u)
        StoryArtTheme.FOX -> drawRedFox(c, u)
        StoryArtTheme.TREASURE -> drawTreasureBox(c, u)
        StoryArtTheme.UNICORN -> drawRainbowUnicorn(c, u)
        StoryArtTheme.DOLPHIN -> drawPlayfulDolphin(c, u)
        StoryArtTheme.PUPPY_CLOUD -> drawCloudPuppy(c, u)
        StoryArtTheme.LANTERN -> drawRedLantern(c, u)
        StoryArtTheme.TREEHOUSE -> drawWoodenTreehouse(c, u)
        else -> return false
    }
    return true
}

private fun DrawScope.drawCutePenguin(c: Offset, u: Float) {
    // Feet
    drawOval(Color(0xFFFF922B), Offset(c.x - u * 0.16f, c.y + u * 0.25f), Size(u * 0.13f, u * 0.08f))
    drawOval(Color(0xFFFF922B), Offset(c.x + u * 0.03f, c.y + u * 0.25f), Size(u * 0.13f, u * 0.08f))
    // Flippers
    rotate(-20f, c + Offset(-u * 0.22f, u * 0.06f)) {
        drawOval(Color(0xFF2E3440), Offset(c.x - u * 0.29f, c.y - u * 0.06f), Size(u * 0.12f, u * 0.26f))
    }
    rotate(20f, c + Offset(u * 0.22f, u * 0.06f)) {
        drawOval(Color(0xFF2E3440), Offset(c.x + u * 0.17f, c.y - u * 0.06f), Size(u * 0.12f, u * 0.26f))
    }
    // Body + white belly
    drawOval(Color(0xFF2E3440), Offset(c.x - u * 0.22f, c.y - u * 0.22f), Size(u * 0.44f, u * 0.52f))
    drawOval(Color.White, Offset(c.x - u * 0.15f, c.y - u * 0.08f), Size(u * 0.30f, u * 0.34f))
    // Eyes & cheeks
    drawCircle(Color.White, u * 0.055f, c + Offset(-u * 0.08f, -u * 0.10f))
    drawCircle(Color.White, u * 0.055f, c + Offset(u * 0.08f, -u * 0.10f))
    drawCircle(Color(0xFF1B1624), u * 0.028f, c + Offset(-u * 0.08f, -u * 0.10f))
    drawCircle(Color(0xFF1B1624), u * 0.028f, c + Offset(u * 0.08f, -u * 0.10f))
    drawCircle(Color(0xFFFF98A6), u * 0.036f, c + Offset(-u * 0.12f, -u * 0.02f))
    drawCircle(Color(0xFFFF98A6), u * 0.036f, c + Offset(u * 0.12f, -u * 0.02f))
    // Beak
    val beak = Path().apply {
        moveTo(c.x - u * 0.055f, c.y - u * 0.04f)
        lineTo(c.x + u * 0.055f, c.y - u * 0.04f)
        lineTo(c.x, c.y + u * 0.04f)
        close()
    }
    drawPath(beak, Color(0xFFFFB703))
}

private fun DrawScope.drawFluffyBunny(c: Offset, u: Float) {
    // Tall ears
    drawOval(Color.White, Offset(c.x - u * 0.16f, c.y - u * 0.42f), Size(u * 0.12f, u * 0.32f))
    drawOval(Color.White, Offset(c.x + u * 0.04f, c.y - u * 0.42f), Size(u * 0.12f, u * 0.32f))
    drawOval(Color(0xFFFFC1CC), Offset(c.x - u * 0.13f, c.y - u * 0.37f), Size(u * 0.06f, u * 0.22f))
    drawOval(Color(0xFFFFC1CC), Offset(c.x + u * 0.07f, c.y - u * 0.37f), Size(u * 0.06f, u * 0.22f))
    // Fluffy tail + body + head
    drawCircle(Color(0xFFFFF8F8), u * 0.09f, c + Offset(u * 0.22f, u * 0.22f))
    drawOval(Color.White, Offset(c.x - u * 0.20f, c.y + u * 0.06f), Size(u * 0.40f, u * 0.26f))
    drawCircle(Color.White, u * 0.22f, c + Offset(0f, -u * 0.02f))
    drawCuteFace(c + Offset(0f, -u * 0.01f), u * 0.88f)
    drawCircle(Color(0xFFFF8FAB), u * 0.026f, c + Offset(0f, u * 0.02f))
}

private fun DrawScope.drawPrettyButterfly(c: Offset, u: Float) {
    // Upper wings
    drawCircle(Color(0xFFFFD43B), u * 0.19f, c + Offset(-u * 0.18f, -u * 0.08f))
    drawCircle(Color(0xFFFFD43B), u * 0.19f, c + Offset(u * 0.18f, -u * 0.08f))
    drawCircle(Color(0xFF4DABF7), u * 0.11f, c + Offset(-u * 0.20f, -u * 0.10f))
    drawCircle(Color(0xFF4DABF7), u * 0.11f, c + Offset(u * 0.20f, -u * 0.10f))
    // Lower wings
    drawCircle(Color(0xFF7B61FF), u * 0.14f, c + Offset(-u * 0.14f, u * 0.14f))
    drawCircle(Color(0xFF7B61FF), u * 0.14f, c + Offset(u * 0.14f, u * 0.14f))
    drawCircle(Color(0xFFFFC1CC), u * 0.065f, c + Offset(-u * 0.14f, u * 0.14f))
    drawCircle(Color(0xFFFFC1CC), u * 0.065f, c + Offset(u * 0.14f, u * 0.14f))
    // Antennae + body
    drawLine(Color(0xFF2E2438), c + Offset(-u * 0.02f, -u * 0.18f), c + Offset(-u * 0.10f, -u * 0.32f), u * 0.022f, StrokeCap.Round)
    drawLine(Color(0xFF2E2438), c + Offset(u * 0.02f, -u * 0.18f), c + Offset(u * 0.10f, -u * 0.32f), u * 0.022f, StrokeCap.Round)
    drawCircle(Color(0xFFFF7A2F), u * 0.028f, c + Offset(-u * 0.10f, -u * 0.32f))
    drawCircle(Color(0xFFFF7A2F), u * 0.028f, c + Offset(u * 0.10f, -u * 0.32f))
    drawRoundRect(Color(0xFF2E2438), Offset(c.x - u * 0.045f, c.y - u * 0.18f), Size(u * 0.09f, u * 0.42f), CornerRadius(u * 0.05f))
}

private fun DrawScope.drawIceCreamCone(c: Offset, u: Float) {
    // Waffle cone
    val cone = Path().apply {
        moveTo(c.x - u * 0.17f, c.y + u * 0.02f)
        lineTo(c.x + u * 0.17f, c.y + u * 0.02f)
        lineTo(c.x, c.y + u * 0.38f)
        close()
    }
    drawPath(cone, Color(0xFFE5A45A))
    // Scoop 1 & 2
    drawCircle(Color(0xFFFF9EC4), u * 0.19f, c + Offset(0f, -u * 0.04f))
    drawCircle(Color(0xFFFFF0A6), u * 0.15f, c + Offset(0f, -u * 0.21f))
    // Cherry
    drawCircle(Color(0xFFFF4D62), u * 0.055f, c + Offset(0f, -u * 0.35f))
    drawCuteFace(c + Offset(0f, -u * 0.04f), u * 0.68f, cheekColor = Color(0xFFFF6B8A))
}

private fun DrawScope.drawSchoolBus(c: Offset, u: Float) {
    drawRoundRect(Color(0xFFFFC42E), Offset(c.x - u * 0.38f, c.y - u * 0.18f), Size(u * 0.76f, u * 0.38f), CornerRadius(u * 0.08f))
    drawRoundRect(Color(0xFFFFA500), Offset(c.x - u * 0.38f, c.y + u * 0.08f), Size(u * 0.76f, u * 0.05f), CornerRadius(u * 0.02f))
    // Windows
    for (i in 0..2) {
        drawRoundRect(Color(0xFFD6F4FF), Offset(c.x - u * 0.31f + i * u * 0.21f, c.y - u * 0.11f), Size(u * 0.16f, u * 0.15f), CornerRadius(u * 0.03f))
    }
    // Headlight
    drawCircle(Color(0xFFFFF5D6), u * 0.04f, c + Offset(u * 0.35f, u * 0.08f))
    // Wheels
    drawCircle(Color(0xFF2E2438), u * 0.09f, c + Offset(-u * 0.22f, u * 0.21f))
    drawCircle(Color(0xFF2E2438), u * 0.09f, c + Offset(u * 0.22f, u * 0.21f))
    drawCircle(Color(0xFFEDE2CC), u * 0.04f, c + Offset(-u * 0.22f, u * 0.21f))
    drawCircle(Color(0xFFEDE2CC), u * 0.04f, c + Offset(u * 0.22f, u * 0.21f))
}

private fun DrawScope.drawCutePanda(c: Offset, u: Float) {
    // Ears
    drawCircle(Color(0xFF2E2438), u * 0.10f, c + Offset(-u * 0.19f, -u * 0.20f))
    drawCircle(Color(0xFF2E2438), u * 0.10f, c + Offset(u * 0.19f, -u * 0.20f))
    // Head
    drawCircle(Color.White, u * 0.25f, c + Offset(0f, -u * 0.01f))
    // Eye patches
    drawOval(Color(0xFF2E2438), Offset(c.x - u * 0.16f, c.y - u * 0.11f), Size(u * 0.12f, u * 0.14f))
    drawOval(Color(0xFF2E2438), Offset(c.x + u * 0.04f, c.y - u * 0.11f), Size(u * 0.12f, u * 0.14f))
    drawCircle(Color.White, u * 0.032f, c + Offset(-u * 0.09f, -u * 0.05f))
    drawCircle(Color.White, u * 0.032f, c + Offset(u * 0.09f, -u * 0.05f))
    drawCircle(Color(0xFF2E2438), u * 0.038f, c + Offset(0f, u * 0.04f))
    // Rosy cheeks + bamboo stalk
    drawCircle(Color(0xFFFF98A6), u * 0.044f, c + Offset(-u * 0.16f, u * 0.07f))
    drawCircle(Color(0xFFFF98A6), u * 0.044f, c + Offset(u * 0.16f, u * 0.07f))
    drawRoundRect(Color(0xFF26BE78), Offset(c.x + u * 0.23f, c.y - u * 0.12f), Size(u * 0.06f, u * 0.36f), CornerRadius(u * 0.02f))
}

private fun DrawScope.drawPaperBoat(c: Offset, u: Float) {
    // Water ripples
    drawRoundRect(Color(0xFF74C0FC), Offset(c.x - u * 0.36f, c.y + u * 0.18f), Size(u * 0.72f, u * 0.09f), CornerRadius(u * 0.05f))
    // Sail triangle
    val sail = Path().apply {
        moveTo(c.x, c.y - u * 0.27f)
        lineTo(c.x + u * 0.20f, c.y + u * 0.02f)
        lineTo(c.x - u * 0.16f, c.y + u * 0.02f)
        close()
    }
    drawPath(sail, Color.White)
    // Hull
    val hull = Path().apply {
        moveTo(c.x - u * 0.32f, c.y + u * 0.02f)
        lineTo(c.x + u * 0.32f, c.y + u * 0.02f)
        lineTo(c.x + u * 0.20f, c.y + u * 0.20f)
        lineTo(c.x - u * 0.20f, c.y + u * 0.20f)
        close()
    }
    drawPath(hull, Color(0xFFFF4D62))
}

private fun DrawScope.drawSweetCupcake(c: Offset, u: Float) {
    // Wrapper cup
    val cup = Path().apply {
        moveTo(c.x - u * 0.22f, c.y + u * 0.02f)
        lineTo(c.x + u * 0.22f, c.y + u * 0.02f)
        lineTo(c.x + u * 0.16f, c.y + u * 0.30f)
        lineTo(c.x - u * 0.16f, c.y + u * 0.30f)
        close()
    }
    drawPath(cup, Color(0xFFFFB4CE))
    // Cream frosting cloud
    drawCircle(Color(0xFFFFFAF2), u * 0.15f, c + Offset(-u * 0.12f, -u * 0.03f))
    drawCircle(Color(0xFFFFFAF2), u * 0.15f, c + Offset(u * 0.12f, -u * 0.03f))
    drawCircle(Color(0xFFFFFAF2), u * 0.17f, c + Offset(0f, -u * 0.14f))
    // Sprinkles & cherry
    drawCircle(Color(0xFF4DABF7), u * 0.025f, c + Offset(-u * 0.11f, -u * 0.12f))
    drawCircle(Color(0xFFFFD43B), u * 0.025f, c + Offset(u * 0.10f, -u * 0.09f))
    drawCircle(Color(0xFF26BE78), u * 0.025f, c + Offset(u * 0.02f, -u * 0.03f))
    drawCircle(Color(0xFFFF4D62), u * 0.06f, c + Offset(0f, -u * 0.29f))
}

private fun DrawScope.drawNightOwl(c: Offset, u: Float) {
    drawLine(Color(0xFF6D4C41), c + Offset(-u * 0.40f, u * 0.26f), c + Offset(u * 0.40f, u * 0.26f), u * 0.05f, StrokeCap.Round)
    // Ear tufts
    val earL = Path().apply { moveTo(c.x - u * 0.21f, c.y - u * 0.12f); lineTo(c.x - u * 0.19f, c.y - u * 0.30f); lineTo(c.x - u * 0.07f, c.y - u * 0.18f); close() }
    val earR = Path().apply { moveTo(c.x + u * 0.21f, c.y - u * 0.12f); lineTo(c.x + u * 0.19f, c.y - u * 0.30f); lineTo(c.x + u * 0.07f, c.y - u * 0.18f); close() }
    drawPath(earL, Color(0xFF8D6E63))
    drawPath(earR, Color(0xFF8D6E63))
    drawOval(Color(0xFF9E7B6A), Offset(c.x - u * 0.23f, c.y - u * 0.20f), Size(u * 0.46f, u * 0.48f))
    drawOval(Color(0xFFFFE8CC), Offset(c.x - u * 0.14f, c.y + u * 0.02f), Size(u * 0.28f, u * 0.22f))
    // Big wide owl eyes
    drawCircle(Color.White, u * 0.09f, c + Offset(-u * 0.10f, -u * 0.06f))
    drawCircle(Color.White, u * 0.09f, c + Offset(u * 0.10f, -u * 0.06f))
    drawCircle(Color(0xFF2E2438), u * 0.045f, c + Offset(-u * 0.10f, -u * 0.06f))
    drawCircle(Color(0xFF2E2438), u * 0.045f, c + Offset(u * 0.10f, -u * 0.06f))
    val beak = Path().apply { moveTo(c.x - u * 0.045f, c.y - u * 0.01f); lineTo(c.x + u * 0.045f, c.y - u * 0.01f); lineTo(c.x, c.y + u * 0.07f); close() }
    drawPath(beak, Color(0xFFFFC42E))
}

private fun DrawScope.drawYellowSubmarine(c: Offset, u: Float) {
    // Bubbles
    drawCircle(Color.White.copy(alpha = 0.72f), u * 0.04f, c + Offset(-u * 0.36f, -u * 0.12f))
    drawCircle(Color.White.copy(alpha = 0.72f), u * 0.055f, c + Offset(-u * 0.32f, -u * 0.24f))
    // Periscope
    drawLine(Color(0xFFFF922B), c + Offset(0f, -u * 0.18f), c + Offset(0f, -u * 0.30f), u * 0.045f, StrokeCap.Round)
    drawLine(Color(0xFFFF922B), c + Offset(0f, -u * 0.30f), c + Offset(u * 0.10f, -u * 0.30f), u * 0.045f, StrokeCap.Round)
    drawRoundRect(Color(0xFFFFC42E), Offset(c.x - u * 0.10f, c.y - u * 0.20f), Size(u * 0.20f, u * 0.16f), CornerRadius(u * 0.05f))
    // Hull
    drawOval(Color(0xFFFFD43B), Offset(c.x - u * 0.34f, c.y - u * 0.10f), Size(u * 0.68f, u * 0.32f))
    // Portholes
    for (i in -1..1) {
        drawCircle(Color(0xFF1A73CC), u * 0.065f, c + Offset(i * u * 0.16f, u * 0.06f))
        drawCircle(Color(0xFFB3E5FC), u * 0.045f, c + Offset(i * u * 0.16f, u * 0.06f))
    }
}

private fun DrawScope.drawWarmCampfire(c: Offset, u: Float) {
    // Logs
    rotate(-18f, c + Offset(0f, u * 0.20f)) {
        drawRoundRect(Color(0xFF795548), Offset(c.x - u * 0.28f, c.y + u * 0.14f), Size(u * 0.56f, u * 0.11f), CornerRadius(u * 0.04f))
    }
    rotate(18f, c + Offset(0f, u * 0.20f)) {
        drawRoundRect(Color(0xFF5D4037), Offset(c.x - u * 0.28f, c.y + u * 0.14f), Size(u * 0.56f, u * 0.11f), CornerRadius(u * 0.04f))
    }
    // Glowing flames
    val outer = Path().apply {
        moveTo(c.x - u * 0.18f, c.y + u * 0.16f)
        quadraticTo(c.x - u * 0.22f, c.y - u * 0.06f, c.x, c.y - u * 0.30f)
        quadraticTo(c.x + u * 0.22f, c.y - u * 0.06f, c.x + u * 0.18f, c.y + u * 0.16f)
        close()
    }
    drawPath(outer, Color(0xFFFF7A2F))
    val inner = Path().apply {
        moveTo(c.x - u * 0.10f, c.y + u * 0.15f)
        quadraticTo(c.x - u * 0.12f, c.y, c.x, c.y - u * 0.16f)
        quadraticTo(c.x + u * 0.12f, c.y, c.x + u * 0.10f, c.y + u * 0.15f)
        close()
    }
    drawPath(inner, Color(0xFFFFE066))
}

private fun DrawScope.drawHappyTurtle(c: Offset, u: Float) {
    // Legs
    drawOval(Color(0xFF68C27F), Offset(c.x - u * 0.24f, c.y + u * 0.14f), Size(u * 0.14f, u * 0.14f))
    drawOval(Color(0xFF68C27F), Offset(c.x + u * 0.08f, c.y + u * 0.14f), Size(u * 0.14f, u * 0.14f))
    // Head
    drawCircle(Color(0xFF68C27F), u * 0.12f, c + Offset(u * 0.28f, u * 0.06f))
    drawCircle(Color(0xFF2E2438), u * 0.025f, c + Offset(u * 0.31f, u * 0.03f))
    // Shell dome
    drawArc(Color(0xFF268E55), 180f, 180f, true, Offset(c.x - u * 0.28f, c.y - u * 0.18f), Size(u * 0.56f, u * 0.68f))
    drawArc(Color(0xFF38C172), 180f, 180f, true, Offset(c.x - u * 0.21f, c.y - u * 0.11f), Size(u * 0.42f, u * 0.52f))
    drawCircle(Color(0xFFFFD43B), u * 0.065f, c + Offset(-u * 0.02f, u * 0.02f))
}

private fun DrawScope.drawBigCarrot(c: Offset, u: Float) {
    // Leafy greens
    drawOval(Color(0xFF26BE78), Offset(c.x - u * 0.16f, c.y - u * 0.35f), Size(u * 0.13f, u * 0.24f))
    drawOval(Color(0xFF42C767), Offset(c.x - u * 0.06f, c.y - u * 0.40f), Size(u * 0.12f, u * 0.28f))
    drawOval(Color(0xFF26BE78), Offset(c.x + u * 0.04f, c.y - u * 0.34f), Size(u * 0.13f, u * 0.22f))
    // Carrot root
    val body = Path().apply {
        moveTo(c.x - u * 0.18f, c.y - u * 0.12f)
        quadraticTo(c.x, c.y - u * 0.20f, c.x + u * 0.18f, c.y - u * 0.12f)
        lineTo(c.x, c.y + u * 0.36f)
        close()
    }
    drawPath(body, Color(0xFFFF7A2F))
    drawCuteFace(c + Offset(0f, u * 0.01f), u * 0.72f, cheekColor = Color(0xFFFFC1CC))
}

private fun DrawScope.drawRedFox(c: Offset, u: Float) {
    // Ears
    val earL = Path().apply { moveTo(c.x - u * 0.22f, c.y - u * 0.08f); lineTo(c.x - u * 0.20f, c.y - u * 0.34f); lineTo(c.x - u * 0.04f, c.y - u * 0.18f); close() }
    val earR = Path().apply { moveTo(c.x + u * 0.22f, c.y - u * 0.08f); lineTo(c.x + u * 0.20f, c.y - u * 0.34f); lineTo(c.x + u * 0.04f, c.y - u * 0.18f); close() }
    drawPath(earL, Color(0xFFFF6D2E))
    drawPath(earR, Color(0xFFFF6D2E))
    // Head + white cheeks
    drawOval(Color(0xFFFF6D2E), Offset(c.x - u * 0.26f, c.y - u * 0.18f), Size(u * 0.52f, u * 0.38f))
    drawOval(Color.White, Offset(c.x - u * 0.22f, c.y + u * 0.02f), Size(u * 0.44f, u * 0.18f))
    // Blue cozy scarf
    drawRoundRect(Color(0xFF3498FF), Offset(c.x - u * 0.18f, c.y + u * 0.16f), Size(u * 0.36f, u * 0.09f), CornerRadius(u * 0.04f))
    drawCuteFace(c + Offset(0f, -u * 0.01f), u * 0.85f)
}

private fun DrawScope.drawTreasureBox(c: Offset, u: Float) {
    // Glow stars inside
    drawCircle(Color(0xFFFFE57F), u * 0.10f, c + Offset(-u * 0.10f, -u * 0.06f))
    drawCircle(Color(0xFFFFC42E), u * 0.11f, c + Offset(u * 0.10f, -u * 0.07f))
    drawCircle(Color(0xFFFFF3B0), u * 0.11f, c + Offset(0f, -u * 0.11f))
    // Lid
    drawRoundRect(Color(0xFF8D5524), Offset(c.x - u * 0.28f, c.y - u * 0.24f), Size(u * 0.56f, u * 0.18f), CornerRadius(u * 0.05f))
    // Box base
    drawRoundRect(Color(0xFFA66632), Offset(c.x - u * 0.28f, c.y - u * 0.02f), Size(u * 0.56f, u * 0.30f), CornerRadius(u * 0.05f))
    drawRoundRect(Color(0xFFFFCA28), Offset(c.x - u * 0.06f, c.y + u * 0.02f), Size(u * 0.12f, u * 0.12f), CornerRadius(u * 0.03f))
}

private fun DrawScope.drawRainbowUnicorn(c: Offset, u: Float) {
    // Rainbow mane
    drawCircle(Color(0xFFFF6B9D), u * 0.10f, c + Offset(-u * 0.18f, -u * 0.06f))
    drawCircle(Color(0xFF9775FA), u * 0.10f, c + Offset(-u * 0.16f, u * 0.07f))
    drawCircle(Color(0xFF4DABF7), u * 0.09f, c + Offset(-u * 0.11f, u * 0.19f))
    // Golden horn
    val horn = Path().apply { moveTo(c.x - u * 0.04f, c.y - u * 0.18f); lineTo(c.x + u * 0.08f, c.y - u * 0.42f); lineTo(c.x + u * 0.08f, c.y - u * 0.16f); close() }
    drawPath(horn, Color(0xFFFFCA28))
    // White pony head
    drawOval(Color.White, Offset(c.x - u * 0.16f, c.y - u * 0.20f), Size(u * 0.44f, u * 0.30f))
    drawCircle(Color(0xFFFF9EC4), u * 0.055f, c + Offset(u * 0.20f, u * 0.02f))
    drawCircle(Color(0xFF2E2438), u * 0.032f, c + Offset(u * 0.07f, -u * 0.08f))
    drawCircle(Color.White, u * 0.012f, c + Offset(u * 0.08f, -u * 0.092f))
}

private fun DrawScope.drawPlayfulDolphin(c: Offset, u: Float) {
    rotate(-22f, c) {
        drawOval(Color(0xFF3498FF), Offset(c.x - u * 0.34f, c.y - u * 0.14f), Size(u * 0.66f, u * 0.28f))
        drawOval(Color(0xFFD6F4FF), Offset(c.x - u * 0.22f, c.y + u * 0.02f), Size(u * 0.44f, u * 0.12f))
        val fin = Path().apply { moveTo(c.x - u * 0.06f, c.y - u * 0.12f); lineTo(c.x - u * 0.16f, c.y - u * 0.28f); lineTo(c.x + u * 0.06f, c.y - u * 0.12f); close() }
        drawPath(fin, Color(0xFF1A73CC))
        drawCircle(Color(0xFF2E2438), u * 0.028f, c + Offset(u * 0.20f, -u * 0.04f))
    }
    drawCircle(Color.White.copy(alpha = 0.8f), u * 0.04f, c + Offset(-u * 0.22f, u * 0.24f))
    drawCircle(Color.White.copy(alpha = 0.8f), u * 0.055f, c + Offset(u * 0.06f, u * 0.26f))
}

private fun DrawScope.drawCloudPuppy(c: Offset, u: Float) {
    // Fluffy white cloud dog
    drawCircle(Color.White, u * 0.16f, c + Offset(-u * 0.18f, u * 0.06f))
    drawCircle(Color.White, u * 0.19f, c + Offset(0f, u * 0.02f))
    drawCircle(Color.White, u * 0.15f, c + Offset(u * 0.19f, u * 0.06f))
    drawOval(Color(0xFFEAF4FF), Offset(c.x - u * 0.24f, c.y - u * 0.16f), Size(u * 0.11f, u * 0.22f))
    drawOval(Color(0xFFEAF4FF), Offset(c.x + u * 0.13f, c.y - u * 0.16f), Size(u * 0.11f, u * 0.22f))
    drawCuteFace(c + Offset(0f, 0f), u * 0.78f)
}

private fun DrawScope.drawRedLantern(c: Offset, u: Float) {
    // Hanging string & tassel
    drawLine(Color(0xFFFFCA28), c + Offset(0f, -u * 0.36f), c + Offset(0f, -u * 0.20f), u * 0.028f)
    drawLine(Color(0xFFFFCA28), c + Offset(0f, u * 0.22f), c + Offset(0f, u * 0.38f), u * 0.045f, StrokeCap.Round)
    // Lantern caps
    drawRoundRect(Color(0xFFFFCA28), Offset(c.x - u * 0.12f, c.y - u * 0.22f), Size(u * 0.24f, u * 0.06f), CornerRadius(u * 0.03f))
    drawRoundRect(Color(0xFFFFCA28), Offset(c.x - u * 0.12f, c.y + u * 0.18f), Size(u * 0.24f, u * 0.06f), CornerRadius(u * 0.03f))
    // Glowing red globe
    drawOval(Color(0xFFFF4D4F), Offset(c.x - u * 0.24f, c.y - u * 0.17f), Size(u * 0.48f, u * 0.36f))
    drawOval(Color(0xFFFF7A2F).copy(alpha = 0.55f), Offset(c.x - u * 0.12f, c.y - u * 0.15f), Size(u * 0.24f, u * 0.32f))
    drawOval(Color(0xFFFFE57F), Offset(c.x - u * 0.18f, c.y - u * 0.16f), Size(u * 0.36f, u * 0.34f), style = Stroke(width = u * 0.015f))
}

private fun DrawScope.drawWoodenTreehouse(c: Offset, u: Float) {
    // Trunk
    drawRoundRect(Color(0xFF795548), Offset(c.x - u * 0.11f, c.y + u * 0.06f), Size(u * 0.22f, u * 0.34f), CornerRadius(u * 0.03f))
    // Foliage cloud
    drawCircle(Color(0xFF42C767), u * 0.22f, c + Offset(-u * 0.16f, -u * 0.16f))
    drawCircle(Color(0xFF26BE78), u * 0.24f, c + Offset(u * 0.14f, -u * 0.18f))
    // Cozy wood cabin
    drawRoundRect(Color(0xFFC7843D), Offset(c.x - u * 0.18f, c.y - u * 0.10f), Size(u * 0.36f, u * 0.26f), CornerRadius(u * 0.03f))
    val roof = Path().apply { moveTo(c.x - u * 0.24f, c.y - u * 0.08f); lineTo(c.x, c.y - u * 0.26f); lineTo(c.x + u * 0.24f, c.y - u * 0.08f); close() }
    drawPath(roof, Color(0xFFFF4D62))
    drawCircle(Color(0xFFFFF3BF), u * 0.06f, c + Offset(0f, u * 0.03f))
}
