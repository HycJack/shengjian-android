package com.example.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.story.StoryArtTheme
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sin

@Composable
fun StorySceneArtwork(
    @DrawableRes resId: Int,
    artTheme: StoryArtTheme,
    contentDescription: String,
    sceneIndex: Int = 0,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    if (artTheme == StoryArtTheme.NONE && resId != 0) {
        StorySceneImage(
            resId = resId,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale
        )
    } else {
        CuteVectorStoryScene(
            theme = artTheme,
            contentDescription = contentDescription,
            sceneIndex = sceneIndex,
            modifier = modifier
        )
    }
}

@Composable
fun StorySceneImage(
    @DrawableRes resId: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(resId)
    } else {
        null
    }
    AsyncImage(
        model = resId,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = contentScale,
        modifier = modifier
    )
}

/**
 * Renders real PCM amplitude bins extracted from a saved sentence recording.
 */
@Composable
fun SavedWaveformBars(
    bins: List<Float>,
    activeColor: Color,
    inactiveColor: Color,
    progressFraction: Float = 0f,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(26.dp)
    ) {
        if (bins.isEmpty()) return@Canvas
        val barCount = bins.size
        val totalGap = size.width * 0.36f
        val barWidth = max(2f, (size.width - totalGap) / barCount)
        val gap = if (barCount > 1) totalGap / (barCount - 1) else 0f
        val centerY = size.height / 2f

        for (i in 0 until barCount) {
            val amp = bins[i].coerceIn(0.12f, 1f)
            val barH = max(4f, amp * (size.height - 2f))
            val x = i * (barWidth + gap)
            val passed = progressFraction > 0f && (i.toFloat() / barCount) <= progressFraction
            drawRoundRect(
                color = if (passed) activeColor else inactiveColor,
                topLeft = Offset(x, centerY - barH / 2f),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

/**
 * Renders live symmetric equalizer bars strictly driven by real microphone or playback RMS level.
 */
@Composable
fun LiveAudioLevelBars(
    level: Float,
    color: Color,
    barCount: Int = 20,
    modifier: Modifier = Modifier
) {
    val safeLevel = level.coerceIn(0f, 1f)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(24.dp)
    ) {
        val totalGap = size.width * 0.42f
        val barWidth = max(2.5f, (size.width - totalGap) / barCount)
        val gap = if (barCount > 1) totalGap / (barCount - 1) else 0f
        val mid = (barCount - 1) / 2f
        val centerY = size.height / 2f

        for (i in 0 until barCount) {
            val dist = abs(i - mid) / max(1f, mid)
            val envelope = (1f - dist * 0.72f).coerceIn(0.2f, 1f)
            val harmonic = 0.78f + 0.22f * abs(sin((i + 1) * 1.15f))
            val barRatio = (0.14f + safeLevel * 0.86f * envelope * harmonic).coerceIn(0.14f, 1f)
            val barH = max(4f, barRatio * (size.height - 2f))
            val x = i * (barWidth + gap)
            drawRoundRect(
                color = color.copy(alpha = (0.45f + safeLevel * 0.55f).coerceIn(0.45f, 1f)),
                topLeft = Offset(x, centerY - barH / 2f),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

fun formatTimeMs(ms: Long): String {
    val clamped = ms.coerceAtLeast(0L)
    val totalSec = clamped / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    val tenths = (clamped % 1000L) / 100L
    return String.format(Locale.US, "%02d:%02d.%d", mins, secs, tenths)
}

fun formatSecondsShort(ms: Long): String {
    val secs = ms.coerceAtLeast(0L) / 1000.0
    return String.format(Locale.US, "%.1fs", secs)
}
