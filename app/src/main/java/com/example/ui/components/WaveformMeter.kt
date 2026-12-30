package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.SjBrandBg
import com.example.ui.theme.SjConnecting
import com.example.ui.theme.SjMuted
import com.example.ui.theme.SjOffline
import com.example.ui.theme.SjOnline
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Exact 5-bar rounded-square brand emblem matching shengjian-live2d/mark.svg.
 */
@Composable
fun ShengJianBrandMark(
    size: Dp = 32.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val s = this.size.minDimension
        val scale = s / 40f
        drawRoundRect(
            color = SjBrandBg,
            size = Size(s, s),
            cornerRadius = CornerRadius(13f * scale, 13f * scale)
        )
        val bars = listOf(
            Triple(8f, 19f, 23f),
            Triple(14f, 13f, 27f),
            Triple(20f, 8f, 32f),
            Triple(26f, 15f, 25f),
            Triple(32f, 18f, 22f)
        )
        bars.forEach { (x, y1, y2) ->
            drawLine(
                color = Color.White,
                start = Offset(x * scale, y1 * scale),
                end = Offset(x * scale, y2 * scale),
                strokeWidth = 3.4f * scale,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Silk glowing acoustic orb inspired by shengjian-live2d/visual.js — NO digital human!
 * Visual honesty:
 * - Motion only drives the subtle contour rotation during thinking/loading or real active audio.
 * - Radial expansion & ripple energy strictly derive from REAL [audioLevel] (mic or TTS RMS).
 * - At rest (idle), renders a calm, serene warm silk sculpture without faking audio activity.
 */
@Composable
fun AcousticSilkOrb(
    audioLevel: Float,
    isListening: Boolean,
    isSpeaking: Boolean,
    isThinking: Boolean,
    modifier: Modifier = Modifier
) {
    val activeMotion = isListening || isSpeaking || isThinking
    val transition = rememberInfiniteTransition(label = "orb_phase")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isThinking) 4200 else 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_angle"
    )

    val steps = 60
    val trigTable = remember {
        val angles = FloatArray(steps + 1) { (it.toFloat() / steps) * (2f * PI.toFloat()) }
        Triple(
            FloatArray(steps + 1) { cos(angles[it]) },
            FloatArray(steps + 1) { sin(angles[it]) },
            angles
        )
    }
    val reusablePath = remember { Path() }

    val motion = if (activeMotion) phase else 0.48f
    val realEnergy = when {
        isListening || isSpeaking -> (audioLevel * 4.0f).coerceIn(0f, 1f)
        isThinking -> 0.14f + 0.06f * sin(motion * 2.5f)
        else -> 0f
    }

    Canvas(modifier = modifier) {
        val side = size.minDimension
        if (side <= 0f) return@Canvas
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = side * (0.36f + 0.048f * realEnergy)

        // Wide warm sunset radial halo matching visual.js (radius * 1.42)
        drawCircle(
            brush = Brush.radialGradient(
                0f to Color(0xFFFFF9EA),
                0.48f to Color(0x80FFCB96),
                0.68f to Color(0x44FF9466),
                1f to Color(0x00FFB97A),
                center = Offset(cx, cy),
                radius = radius * 1.42f
            ),
            radius = radius * 1.42f,
            center = Offset(cx, cy)
        )

        // Soft inner luminous cream cavity matching home_desktop.png
        drawCircle(
            brush = Brush.radialGradient(
                0f to Color(0xB8FFF8EC),
                0.55f to Color(0x52FFE0BE),
                1f to Color(0x00FFD1A3),
                center = Offset(cx + radius * 0.08f, cy + radius * 0.1f),
                radius = radius * 0.72f
            ),
            radius = radius * 0.72f,
            center = Offset(cx + radius * 0.08f, cy + radius * 0.1f)
        )

        val silkBrush = Brush.linearGradient(
            colors = listOf(
                Color(0xFFFFB43E),
                Color(0xFFFF8326),
                Color(0xFFFC512E),
                Color(0xFFEC3B2C)
            ),
            start = Offset(cx - radius * 0.72f, cy - radius),
            end = Offset(cx + radius * 0.42f, cy + radius)
        )

        val cosA = trigTable.first
        val sinA = trigTable.second
        val angles = trigTable.third

        // Hairline stroke width for translucent moiré silk interference
        val strokeWidth = (side / 620f).coerceIn(0.65f, 1.35f)
        val lineCount = if (side >= 180f) 72 else 52
        val bloom = if (isSpeaking || isListening) 0.12f * realEnergy else 0f

        for (layer in 0..2) {
            val layerAngleRad = layer * 1.9f + sin(motion * 0.7f + layer) * 0.32f
            val layerAngleDeg = (layerAngleRad * (180.0 / PI)).toFloat() - 22f
            val alpha = if (layer == 0) 0.34f else 0.19f

            rotate(degrees = layerAngleDeg, pivot = Offset(cx, cy)) {
                val layerShift = layer * 2.15f
                val cosShift = cos(motion + layer * 2f)
                for (line in 0 until lineCount) {
                    val depth = line.toFloat() / (lineCount - 1)
                    val drift = depth * 3.1f + motion + layerShift
                    val amp1 = 0.075f + realEnergy * 0.095f + bloom * 0.5f
                    val baseR = 0.96f - 0.10f * depth
                    val squash = 1f - depth * 0.66f
                    val dShift = depth * 0.34f
                    val dCos = 0.24f * depth * cosShift
                    val c2Phase = -motion * 1.15f + depth * 4.2f
                    val s5Phase = -drift * 1.35f

                    reusablePath.reset()
                    for (step in 0..steps) {
                        val angle = angles[step]
                        val ripple = amp1 * sin(3f * angle + drift) +
                            0.048f * cos(2f * angle + c2Phase) +
                            0.021f * sin(5f * angle + s5Phase)
                        val dist = radius * (baseR + ripple)
                        val hx = cx + dist * cosA[step]
                        val vy = cy + dist * (
                            sinA[step] * squash +
                                dShift * sin(2f * angle + motion + layer) +
                                dCos
                            )
                        if (step == 0) reusablePath.moveTo(hx, vy) else reusablePath.lineTo(hx, vy)
                    }
                    reusablePath.close()
                    drawPath(
                        path = reusablePath,
                        brush = silkBrush,
                        alpha = alpha,
                        style = Stroke(width = strokeWidth)
                    )
                }
            }
        }
    }
}

/**
 * Small dot + status text badge mirroring shengjian-live2d's `.mic-badge`.
 */
@Composable
fun MicStatusDotBadge(
    label: String,
    tone: DotTone,
    modifier: Modifier = Modifier
) {
    val dotColor = when (tone) {
        DotTone.ACTIVE -> SjOnline
        DotTone.WARNING -> SjConnecting
        DotTone.ERROR -> SjOffline
        DotTone.IDLE -> SjMuted.copy(alpha = 0.7f)
    }
    val textColor = when (tone) {
        DotTone.ACTIVE -> SjOnline
        DotTone.WARNING -> Color(0xFFB26B31)
        DotTone.ERROR -> SjOffline
        DotTone.IDLE -> SjMuted
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(if (tone == DotTone.ACTIVE) 10.dp else 7.dp)
                .background(dotColor.copy(alpha = if (tone == DotTone.ACTIVE) 0.18f else 0f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(dotColor, CircleShape)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = textColor
        )
    }
}

enum class DotTone { IDLE, ACTIVE, WARNING, ERROR }

/**
 * Stacked speech-bubble empty-state illustration inspired by shengjian-live2d/index.html `.art`.
 */
@Composable
fun EmptyThreadArt(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = 96.dp, height = 78.dp)) {
        val sx = size.width / 102f
        val sy = size.height / 86f
        // Back neutral bubble
        rotate(degrees = 9f, pivot = Offset(66f * sx, 47f * sy)) {
            drawRoundRect(
                color = Color(0xFFF4F2EE),
                topLeft = Offset(42f * sx, 28f * sy),
                size = Size(48f * sx, 38f * sy),
                cornerRadius = CornerRadius(19f * sx, 19f * sy)
            )
            drawRoundRect(
                color = Color(0xFFE5E2DA),
                topLeft = Offset(42f * sx, 28f * sy),
                size = Size(48f * sx, 38f * sy),
                cornerRadius = CornerRadius(19f * sx, 19f * sy),
                style = Stroke(width = 1.5f * sx)
            )
        }
        // Front warm apricot bubble with 5 voice bars
        rotate(degrees = -9f, pivot = Offset(39f * sx, 36f * sy)) {
            drawRoundRect(
                color = Color(0xFFFFF4EA),
                topLeft = Offset(10f * sx, 12f * sy),
                size = Size(58f * sx, 46f * sy),
                cornerRadius = CornerRadius(22f * sx, 22f * sy)
            )
            drawRoundRect(
                color = Color(0xFFEDB498),
                topLeft = Offset(10f * sx, 12f * sy),
                size = Size(58f * sx, 46f * sy),
                cornerRadius = CornerRadius(22f * sx, 22f * sy),
                style = Stroke(width = 1.6f * sx)
            )
            listOf(
                Triple(25f, 32f, 38f),
                Triple(32f, 27f, 42f),
                Triple(39f, 22f, 47f),
                Triple(46f, 28f, 42f),
                Triple(53f, 32f, 38f)
            ).forEach { (x, y1, y2) ->
                drawLine(
                    color = Color(0xFFEC7444),
                    start = Offset(x * sx, y1 * sy),
                    end = Offset(x * sx, y2 * sy),
                    strokeWidth = 3f * sx,
                    cap = StrokeCap.Round
                )
            }
        }
        // Small warm spark star top-right
        val star = Path().apply {
            moveTo(79f * sx, 3f * sy)
            quadraticTo(82f * sx, 13f * sy, 89f * sx, 14f * sy)
            quadraticTo(82f * sx, 15f * sy, 79f * sx, 25f * sy)
            quadraticTo(76f * sx, 15f * sy, 69f * sx, 14f * sy)
            quadraticTo(76f * sx, 13f * sy, 79f * sx, 3f * sy)
            close()
        }
        drawPath(star, color = Color(0xFFF69A66))
    }
}

@Composable
fun SmallInfoChip(
    text: String,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier: Modifier = Modifier
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
