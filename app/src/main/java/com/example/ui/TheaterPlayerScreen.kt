package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.DubbingUiState
import com.example.SubtitleMode
import com.example.story.CameraMotion
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.Sage
import com.example.ui.theme.Terracotta
import com.example.ui.theme.TerracottaLight
import com.example.ui.theme.TheaterBg
import com.example.ui.theme.TheaterBorder
import com.example.ui.theme.TheaterInk
import com.example.ui.theme.TheaterInkMuted
import com.example.ui.theme.TheaterSurface
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

/**
 * Full-screen synchronized cinema preview player.
 * Plays the real stitched WAV dubbing file while crossfading storyboard illustrations with
 * gentle Ken Burns motion, exact sentence timeline ticks, movie subtitles, and real PCM level bars.
 */
@Composable
fun TheaterPlayerScreen(
    uiState: DubbingUiState,
    playbackPlayingFlow: StateFlow<Boolean>,
    playbackPosFlow: StateFlow<Long>,
    playbackOutputLevelFlow: StateFlow<Float>,
    onClose: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onReplayAll: () -> Unit,
    onSeek: (Long) -> Unit,
    onStepSegment: (Int) -> Unit,
    onJumpSegment: (Int) -> Unit,
    onCycleSubtitleMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    val stitched = uiState.stitchedResult ?: return
    val isPlaying by playbackPlayingFlow.collectAsStateWithLifecycle()
    val posMs by playbackPosFlow.collectAsStateWithLifecycle()
    val outputLevel by playbackOutputLevelFlow.collectAsStateWithLifecycle()

    val totalMs = stitched.totalDurationMs.coerceAtLeast(1L)
    val activeSegment = stitched.segments.lastOrNull { posMs >= it.startMs } ?: stitched.segments.first()
    val activeSentence = uiState.story.sentences.getOrNull(activeSegment.sentenceIndex)
        ?: uiState.story.sentences.first()

    val segDuration = (activeSegment.endMs - activeSegment.startMs).coerceAtLeast(1L)
    val segProgress = ((posMs - activeSegment.startMs).toFloat() / segDuration.toFloat()).coerceIn(0f, 1f)

    // Subtle Ken Burns framing calculated directly from exact playback progress within the current sentence
    val (scale, panXFraction) = when (activeSentence.cameraMotion) {
        CameraMotion.ZOOM_IN -> (1.0f + 0.09f * segProgress) to 0f
        CameraMotion.ZOOM_OUT -> (1.09f - 0.09f * segProgress) to 0f
        CameraMotion.PAN_RIGHT -> 1.08f to (-0.025f + 0.05f * segProgress)
        CameraMotion.PAN_LEFT -> 1.08f to (0.025f - 0.05f * segProgress)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(TheaterBg)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top theater header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("theater_close_button")
            ) {
                Icon(Icons.Default.Close, contentDescription = "关闭成片预览", tint = TheaterInk)
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = uiState.story.titleEn,
                    style = MaterialTheme.typography.titleMedium,
                    color = TheaterInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "音画同步预览 · 已配 ${stitched.recordedCount}/${uiState.totalSentences} 句",
                    style = MaterialTheme.typography.labelSmall,
                    color = TheaterInkMuted
                )
            }

            Surface(
                color = TheaterSurface,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, TheaterBorder),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onCycleSubtitleMode)
                    .testTag("theater_subtitle_toggle")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Default.Subtitles, null, tint = TheaterInk, modifier = Modifier.size(16.dp))
                    Text(
                        text = uiState.subtitleMode.labelZh,
                        style = MaterialTheme.typography.labelSmall,
                        color = TheaterInk
                    )
                }
            }
        }

        Spacer(Modifier.weight(0.6f))

        // 16:9 Cinema Stage
        Surface(
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, TheaterBorder),
            color = Color.Black,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Crossfade(
                    targetState = Triple(activeSentence.imageRes, activeSentence.artTheme, activeSentence.index),
                    animationSpec = tween(durationMillis = 480, easing = LinearEasing),
                    label = "theater_scene_crossfade"
                ) { (resId, artTheme, idx) ->
                    StorySceneArtwork(
                        resId = resId,
                        artTheme = artTheme,
                        contentDescription = activeSentence.sceneLabel,
                        sceneIndex = idx,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = size.width * panXFraction
                            }
                    )
                }

                // Cinema vignette overlay
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color(0x55141210),
                                0.35f to Color.Transparent,
                                0.62f to Color(0x88141210),
                                1f to Color(0xE6141210)
                            )
                        )
                )

                // Top scene pill
                Surface(
                    color = Color(0xB3141210),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Text(
                        text = activeSentence.sceneLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = TheaterInk,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                // Synchronized movie subtitles
                if (uiState.subtitleMode != SubtitleMode.OFF) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = activeSentence.english,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                lineHeight = 20.sp
                            ),
                            color = TheaterInk,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (uiState.subtitleMode == SubtitleMode.BILINGUAL) {
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = activeSentence.chinese,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFE0D7CA),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Live real PCM output equalizer bars
        LiveAudioLevelBars(
            level = if (isPlaying) outputLevel else 0f,
            color = TerracottaLight,
            barCount = 26,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        )

        if (stitched.recordedCount < uiState.totalSentences) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "未录制的句子已自动跳过，继续录制可合成完整版",
                style = MaterialTheme.typography.labelSmall,
                color = TheaterInkMuted
            )
        }

        Spacer(Modifier.weight(0.5f))

        // Timeline scrubber with sentence boundary markers
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Slider(
                    value = (posMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f),
                    onValueChange = { frac -> onSeek((frac * totalMs).toLong()) },
                    colors = SliderDefaults.colors(
                        thumbColor = TerracottaLight,
                        activeTrackColor = TerracottaLight,
                        inactiveTrackColor = TheaterBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("theater_scrubber")
                )
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .align(Alignment.Center)
                        .padding(horizontal = 10.dp)
                ) {
                    stitched.segments.forEachIndexed { idx, seg ->
                        if (idx > 0) {
                            val x = size.width * (seg.startMs.toFloat() / totalMs.toFloat())
                            drawLine(
                                color = Color(0x99FFFFFF),
                                start = Offset(x, 0f),
                                end = Offset(x, size.height),
                                strokeWidth = 2f
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatTimeMs(posMs),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = TheaterInkMuted
                )
                Text(
                    text = formatTimeMs(totalMs),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = TheaterInkMuted
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Cinema transport controls (all >= 48dp touch target)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            IconButton(
                onClick = onReplayAll,
                modifier = Modifier.testTag("theater_replay_button")
            ) {
                Icon(Icons.Default.Replay, contentDescription = "从头播放", tint = TheaterInkMuted)
            }

            IconButton(
                onClick = { onStepSegment(-1) },
                modifier = Modifier.testTag("theater_prev_button")
            ) {
                Icon(Icons.Default.SkipPrevious, contentDescription = "上一句", tint = TheaterInk, modifier = Modifier.size(30.dp))
            }

            Surface(
                shape = CircleShape,
                color = Terracotta,
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onTogglePlayPause)
                    .testTag("theater_play_pause_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "暂停" else "播放",
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            IconButton(
                onClick = { onStepSegment(1) },
                modifier = Modifier.testTag("theater_next_button")
            ) {
                Icon(Icons.Default.SkipNext, contentDescription = "下一句", tint = TheaterInk, modifier = Modifier.size(30.dp))
            }

            Spacer(Modifier.size(48.dp))
        }

        Spacer(Modifier.height(18.dp))

        // Bottom recorded-segment sync strip
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp)
        ) {
            items(stitched.segments, key = { "seg_${it.sentenceIndex}" }) { seg ->
                val sentence = uiState.story.sentences.getOrNull(seg.sentenceIndex) ?: return@items
                val isCurrent = seg.sentenceIndex == activeSegment.sentenceIndex
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TheaterSurface,
                    border = BorderStroke(
                        if (isCurrent) 2.dp else 1.dp,
                        if (isCurrent) TerracottaLight else TheaterBorder
                    ),
                    modifier = Modifier
                        .width(74.dp)
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onJumpSegment(seg.sentenceIndex) }
                ) {
                    Column {
                        Box {
                            StorySceneArtwork(
                                resId = sentence.imageRes,
                                artTheme = sentence.artTheme,
                                contentDescription = sentence.sceneLabel,
                                sceneIndex = sentence.index,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(40.dp)
                            )
                            Surface(
                                color = if (isCurrent) Terracotta else Sage.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(bottomEnd = 6.dp)
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%02d", seg.sentenceIndex + 1),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.sp
                                    ),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
