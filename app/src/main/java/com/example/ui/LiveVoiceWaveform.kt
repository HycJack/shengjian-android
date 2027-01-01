package com.example.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.AmberInk
import com.example.ui.theme.Berry
import com.example.ui.theme.BerrySoft
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.Mango
import com.example.ui.theme.Mint
import com.example.ui.theme.MintSoft
import com.example.ui.theme.Sunny
import com.example.ui.theme.SunnySoft
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.max

/**
 * Vivid, kid-friendly real-time scrolling voice waveform panel strictly driven by live
 * AudioRecord PCM RMS frames (never injects fake random noise when silent).
 */
@Composable
fun LiveVoiceWaveformPanel(
    liveMicLevelFlow: StateFlow<Float>,
    recordingElapsedFlow: StateFlow<Long>,
    modifier: Modifier = Modifier,
    historySize: Int = 34
) {
    val liveLevel by liveMicLevelFlow.collectAsStateWithLifecycle()
    val elapsed by recordingElapsedFlow.collectAsStateWithLifecycle()

    // Scrolling real amplitude history ring buffer updated smoothly ~22 times/sec
    val history = remember(historySize) {
        mutableStateListOf<Float>().apply {
            repeat(historySize) { add(0.06f) }
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            val latest = liveMicLevelFlow.value.coerceIn(0f, 1f)
            if (history.size >= historySize) {
                history.removeAt(0)
            }
            history.add(latest)
            delay(46L)
        }
    }

    val smoothLevel by animateFloatAsState(
        targetValue = liveLevel.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 380f, dampingRatio = 0.72f),
        label = "smooth_mic_level"
    )
    val infinite = rememberInfiniteTransition(label = "rec_dot_pulse")
    val dotPulse by infinite.animateFloat(
        initialValue = 0.75f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(520),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot_pulse_scale"
    )

    val (statusLabel, statusBg, statusFg) = when {
        smoothLevel >= 0.42f -> Triple("声音好响亮！", MintSoft, Mint)
        smoothLevel >= 0.14f -> Triple("正在清晰收音", SunnySoft, AmberInk)
        else -> Triple("大声读出来吧", BerrySoft, Berry)
    }

    Surface(
        color = BerrySoft.copy(alpha = 0.92f),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            width = 2.dp,
            color = lerp(Berry.copy(alpha = 0.35f), Berry, smoothLevel)
        ),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_waveform_panel")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top bar: Live concentric glowing mic halo | Timer | Real-volume encouragement pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier.size(30.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        // Outer real-level reactive acoustic halo
                        Box(
                            modifier = Modifier
                                .size((20f + smoothLevel * 14f).dp)
                                .background(Berry.copy(alpha = 0.22f + smoothLevel * 0.25f), CircleShape)
                        )
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .scale(if (smoothLevel < 0.12f) dotPulse else 1f)
                                .background(Berry, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = "正在录音",
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    Text(
                        text = formatTimeMs(elapsed),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        ),
                        color = Berry
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = statusBg,
                    border = BorderStroke(1.dp, statusFg.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = statusFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Vivid scrolling candy-gradient voice waveform stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .background(Color.White.copy(alpha = 0.72f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                val samplesSnapshot = history.toList()
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .align(Alignment.Center)
                ) {
                    val count = samplesSnapshot.size.coerceAtLeast(1)
                    val gapFraction = 0.38f
                    val totalGap = size.width * gapFraction
                    val barW = max(3f, (size.width - totalGap) / count)
                    val gap = if (count > 1) totalGap / (count - 1) else 0f
                    val midY = size.height / 2f

                    // Subtle calm center guide line
                    drawLine(
                        color = Berry.copy(alpha = 0.16f),
                        start = Offset(0f, midY),
                        end = Offset(size.width, midY),
                        strokeWidth = 2f
                    )

                    for (i in 0 until count) {
                        val amp = samplesSnapshot[i].coerceIn(0f, 1f)
                        val ageAlpha = (0.38f + 0.62f * (i.toFloat() / max(1, count - 1))).coerceIn(0.38f, 1f)
                        val barH = max(5f, amp * (size.height - 4f))
                        val x = i * (barW + gap)

                        val barColor = when {
                            amp >= 0.55f -> lerp(Mango, Berry, ((amp - 0.55f) / 0.45f).coerceIn(0f, 1f))
                            amp >= 0.22f -> lerp(Sunny, Mango, ((amp - 0.22f) / 0.33f).coerceIn(0f, 1f))
                            else -> lerp(Berry.copy(alpha = 0.35f), Sunny, (amp / 0.22f).coerceIn(0f, 1f))
                        }

                        // Soft outer halo for loud peaks
                        if (amp >= 0.35f) {
                            drawRoundRect(
                                color = barColor.copy(alpha = 0.20f * ageAlpha),
                                topLeft = Offset(x - 1.5f, midY - barH / 2f - 2f),
                                size = Size(barW + 3f, barH + 4f),
                                cornerRadius = CornerRadius((barW + 3f) / 2f, (barW + 3f) / 2f)
                            )
                        }

                        // Solid rounded dynamic bar
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    barColor.copy(alpha = ageAlpha),
                                    barColor.copy(alpha = (ageAlpha * 0.78f).coerceIn(0.25f, 1f))
                                ),
                                startY = midY - barH / 2f,
                                endY = midY + barH / 2f
                            ),
                            topLeft = Offset(x, midY - barH / 2f),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                        )
                    }
                }
            }
        }
    }
}
