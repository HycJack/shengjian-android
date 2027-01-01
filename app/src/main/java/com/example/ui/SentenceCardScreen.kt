package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.DubbingUiState
import com.example.dub.PracticeScoreResult
import com.example.dub.SentenceTake
import com.example.story.StorySentence
import com.example.ui.theme.Berry
import com.example.ui.theme.BerryLip
import com.example.ui.theme.BerrySoft
import com.example.ui.theme.Grape
import com.example.ui.theme.GrapeSoft
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.Mango
import com.example.ui.theme.MangoLip
import com.example.ui.theme.MangoSoft
import com.example.ui.theme.Mint
import com.example.ui.theme.MintLip
import com.example.ui.theme.MintSoft
import com.example.ui.theme.PaperBg
import com.example.ui.theme.PaperBorder
import com.example.ui.theme.PaperElevated
import com.example.ui.theme.PaperSurface
import com.example.ui.theme.RecordRed
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SkyBlueLip
import com.example.ui.theme.SkyBlueSoft
import com.example.ui.theme.Sunny
import com.example.ui.theme.SunnySoft
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Kid-friendly single-sentence card stage.
 * - Strictly ONE sentence per page (swipeable HorizontalPager + explicit 上一句 / 下一句 buttons).
 * - Top-right icon-only playful speaker button (NO text label) that pulses during 1s auto-read & TTS playback.
 * - Tactile 3D toy-style controls for Record / Re-record / Play Take / Delete / Theater Preview.
 */
@Composable
fun SentenceCardScreen(
    uiState: DubbingUiState,
    liveMicLevelFlow: StateFlow<Float>,
    recordingElapsedFlow: StateFlow<Long>,
    playbackPlayingFlow: StateFlow<Boolean>,
    playbackPosFlow: StateFlow<Long>,
    playbackDurFlow: StateFlow<Long>,
    onBackToList: () -> Unit,
    onPageSettled: (Int) -> Unit,
    onToggleReference: (Int) -> Unit,
    onRecordOrStop: (Int) -> Unit,
    onTogglePlayTake: (Int) -> Unit,
    onRequestDelete: (Int) -> Unit,
    onConfirmDelete: () -> Unit,
    onDismissDelete: () -> Unit,
    onOpenScoreOverlay: (Int) -> Unit,
    onDismissScoreOverlay: () -> Unit,
    onDismissBadgeUnlock: () -> Unit,
    onStitchAndWatch: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackToList)

    val sentences = uiState.story.sentences
    val pagerState = rememberPagerState(
        initialPage = uiState.selectedSentenceIndex.coerceIn(0, sentences.lastIndex),
        pageCount = { sentences.size }
    )
    val scope = rememberCoroutineScope()

    // Notify ViewModel when user finishes swiping so 1s auto-read fires cleanly
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { settled ->
                onPageSettled(settled)
            }
    }

    // Keep pager aligned if ViewModel index jumps externally (e.g., opening a different story)
    LaunchedEffect(uiState.story.id, uiState.selectedSentenceIndex) {
        val target = uiState.selectedSentenceIndex.coerceIn(0, sentences.lastIndex)
        if (pagerState.currentPage != target) {
            pagerState.animateScrollToPage(target)
        }
    }

    val currentIdx = pagerState.currentPage.coerceIn(0, sentences.lastIndex)
    val currentTake = uiState.takes[currentIdx]
    val isRecordingCurrent = uiState.recordingSentenceIndex == currentIdx
    val isSpeakingCurrent = uiState.speakingRefIndex == currentIdx
    val isAutoReadPendingCurrent = uiState.autoReadPendingIndex == currentIdx
    val isPlayingCurrent = uiState.playingSentenceIndex == currentIdx
    val isActuallyPlayingCurrent = if (isPlayingCurrent) {
        playbackPlayingFlow.collectAsStateWithLifecycle().value
    } else {
        false
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(PaperBg)
                .drawBehind {
                    // Soft pastel storybook sky circles
                    drawCircle(
                        color = SkyBlueSoft.copy(alpha = 0.72f),
                        radius = size.width * 0.45f,
                        center = Offset(size.width * 0.96f, size.height * 0.08f)
                    )
                    drawCircle(
                        color = SunnySoft.copy(alpha = 0.7f),
                        radius = size.width * 0.36f,
                        center = Offset(size.width * 0.02f, size.height * 0.78f)
                    )
                }
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
        // Top bar: Back | Story title & star dots | Balanced spacer
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Back to story list button
            Surface(
                shape = CircleShape,
                color = PaperSurface,
                border = BorderStroke(1.5.dp, PaperBorder),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBackToList)
                    .testTag("back_to_list_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = "返回故事列表",
                        tint = InkPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            // Center title + star progress indicator dots
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
            ) {
                Text(
                    text = uiState.story.titleZh,
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    sentences.forEachIndexed { idx, _ ->
                        val recorded = uiState.takes.containsKey(idx)
                        val active = idx == currentIdx
                        if (recorded) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = if (active) Mango else Sunny,
                                modifier = Modifier.size(if (active) 16.dp else 13.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .width(if (active) 18.dp else 8.dp)
                                    .height(8.dp)
                                    .background(
                                        color = if (active) Mango else PaperBorder,
                                        shape = RoundedCornerShape(999.dp)
                                    )
                            )
                        }
                    }
                }
            }

            // Balanced spacer so title & star dots stay centered
            Spacer(Modifier.size(48.dp))
        }

        Spacer(Modifier.height(10.dp))

        // Main Single-Sentence Card Pager (swipe left/right smoothly between sentences)
        HorizontalPager(
            state = pagerState,
            pageSpacing = 14.dp,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { pageIdx ->
            val sentence = sentences[pageIdx]
            val take = uiState.takes[pageIdx]
            val score = uiState.scores[pageIdx]
            val showCelebrate = uiState.celebrateStarIndex == pageIdx

            SingleSentenceStoryCard(
                sentence = sentence,
                totalSentences = sentences.size,
                take = take,
                score = score,
                isRecording = uiState.recordingSentenceIndex == pageIdx,
                isPlayingThis = uiState.playingSentenceIndex == pageIdx,
                isSpeakingRef = uiState.speakingRefIndex == pageIdx,
                isAutoReadWaiting = uiState.autoReadPendingIndex == pageIdx,
                showStarBurst = showCelebrate,
                onToggleRef = { onToggleReference(pageIdx) },
                onOpenScore = { onOpenScoreOverlay(pageIdx) },
                liveMicLevelFlow = liveMicLevelFlow,
                recordingElapsedFlow = recordingElapsedFlow,
                playbackPosFlow = playbackPosFlow,
                playbackDurFlow = playbackDurFlow
            )
        }

        Spacer(Modifier.height(12.dp))

        // Playful Toy-Like Action Deck: [试听 / 删除]  [大录音/完成/重录按钮]  [看成片]
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Left: Play saved recording + tiny delete icon when present
            if (currentTake != null && !isRecordingCurrent) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ToyPillButton(
                        color = if (isActuallyPlayingCurrent) Mint else MintSoft,
                        lipColor = if (isActuallyPlayingCurrent) MintLip else Mint.copy(alpha = 0.35f),
                        contentColor = if (isActuallyPlayingCurrent) Color.White else Mint,
                        icon = if (isActuallyPlayingCurrent) Icons.Default.Pause else Icons.Default.PlayArrow,
                        label = if (isActuallyPlayingCurrent) "暂停" else "试听",
                        onClick = { onTogglePlayTake(currentIdx) },
                        testTag = "play_take_button_$currentIdx"
                    )
                    Surface(
                        shape = CircleShape,
                        color = PaperSurface,
                        border = BorderStroke(1.5.dp, PaperBorder),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { onRequestDelete(currentIdx) }
                            .testTag("delete_take_button_$currentIdx")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "删除录音",
                                tint = InkMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            } else {
                // Disabled soft placeholder when unrecorded
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = PaperElevated.copy(alpha = 0.65f),
                    modifier = Modifier.height(58.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, null, tint = InkMuted, modifier = Modifier.size(20.dp))
                        Text("试听", style = MaterialTheme.typography.labelLarge, color = InkMuted)
                    }
                }
            }

            // Center hero: Chunky bouncy Record / Finish / Re-record button
            val recColor = when {
                isRecordingCurrent -> Berry
                currentTake != null -> Mango
                else -> Mango
            }
            val recLip = when {
                isRecordingCurrent -> BerryLip
                else -> MangoLip
            }
            val recScale by animateFloatAsState(
                targetValue = if (isRecordingCurrent) 1.03f else 1f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "rec_scale"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(64.dp)
                    .scale(recScale)
                    .clip(RoundedCornerShape(22.dp))
                    .background(recLip)
                    .padding(bottom = 4.dp)
                    .clip(RoundedCornerShape(19.dp))
                    .background(recColor)
                    .clickable { onRecordOrStop(currentIdx) }
                    .testTag("record_button_$currentIdx"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = when {
                            isRecordingCurrent -> Icons.Default.Stop
                            currentTake != null -> Icons.Default.Refresh
                            else -> Icons.Default.Mic
                        },
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = when {
                            isRecordingCurrent -> "完成"
                            currentTake != null -> "重录"
                            else -> "按此录音"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }

            // Right: Watch stitched dubbing preview film
            val canWatch = uiState.recordedCount > 0 && !uiState.isStitching
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (canWatch) GrapeSoft else PaperElevated.copy(alpha = 0.65f),
                border = BorderStroke(
                    1.5.dp,
                    if (canWatch) Grape.copy(alpha = 0.45f) else Color.Transparent
                ),
                modifier = Modifier
                    .height(58.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(enabled = canWatch, onClick = onStitchAndWatch)
                    .testTag("stitch_and_watch_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Movie,
                        contentDescription = "合成配音并观看成片",
                        tint = if (canWatch) Grape else InkMuted,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "${uiState.recordedCount}/${sentences.size}",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily
                        ),
                        color = if (canWatch) Grape else InkMuted
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Previous / Next sentence navigation row
        val hasPrev = currentIdx > 0
        val hasNext = currentIdx < sentences.lastIndex

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (hasPrev) PaperSurface else PaperElevated.copy(alpha = 0.5f),
                border = BorderStroke(1.5.dp, if (hasPrev) PaperBorder else Color.Transparent),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(enabled = hasPrev) {
                        scope.launch { pagerState.animateScrollToPage(currentIdx - 1) }
                    }
                    .testTag("prev_sentence_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        tint = if (hasPrev) InkPrimary else InkMuted,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "上一句",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (hasPrev) InkPrimary else InkMuted
                    )
                }
            }

            if (hasNext) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SkyBlue,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            scope.launch { pagerState.animateScrollToPage(currentIdx + 1) }
                        }
                        .testTag("next_sentence_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "下一句",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                        Spacer(Modifier.width(5.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            } else {
                // On the very last sentence, turn Next into a joyful Watch Full Dubbing button!
                val canWatch = uiState.recordedCount > 0 && !uiState.isStitching
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (canWatch) Mint else PaperElevated.copy(alpha = 0.6f),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(enabled = canWatch, onClick = onStitchAndWatch)
                        .testTag("finish_watch_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Movie,
                            contentDescription = null,
                            tint = if (canWatch) Color.White else InkMuted,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "看配音成片",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (canWatch) Color.White else InkMuted
                        )
                    }
                }
            }
        }
        }

        // Joyful animated cartoon star reward & pronunciation coaching card
        CartoonStarScoreOverlay(
            score = uiState.activeScoreOverlay,
            onDismiss = onDismissScoreOverlay
        )

        // Celebratory newly-unlocked achievement badge popup right after score card closes
        if (uiState.activeScoreOverlay == null && uiState.newlyUnlockedBadges.isNotEmpty()) {
            BadgeUnlockDialog(
                badges = uiState.newlyUnlockedBadges,
                onDismiss = onDismissBadgeUnlock
            )
        }

        // Physics-based colorful confetti burst raining over the celebration card
        ConfettiBurstOverlay(
            triggerKey = uiState.confettiTrigger,
            starCount = uiState.confettiStars
        )
    }

    // Friendly delete confirmation dialog
    val deleteIdx = uiState.pendingDeleteIndex
    if (deleteIdx != null) {
        AlertDialog(
            onDismissRequest = onDismissDelete,
            containerColor = PaperSurface,
            title = { Text("删除第 ${deleteIdx + 1} 句录音？", style = MaterialTheme.typography.titleMedium) },
            text = {
                Text(
                    "删掉以后可以再录一次哦，其他句子的星星会保留着。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = onConfirmDelete,
                    modifier = Modifier.testTag("confirm_delete_button")
                ) {
                    Text("确认删除", color = RecordRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDelete) {
                    Text("先留着", color = InkSecondary)
                }
            }
        )
    }
}

/**
 * Playful kid-friendly ICON-ONLY speaker button centered below the sentence (strictly zero text).
 * Pulses happily when auto-read countdown is waiting (1s) or while actively speaking!
 */
@Composable
private fun PlayfulSpeakerIconButton(
    isSpeaking: Boolean,
    isAutoReadWaiting: Boolean,
    onClick: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "speaker_pulse")
    val pulse by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isSpeaking) 420 else 650),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val bgColor = when {
        isSpeaking -> Sunny
        isAutoReadWaiting -> SkyBlue.copy(alpha = 0.85f)
        else -> SkyBlue
    }
    val lipColor = if (isSpeaking) Color(0xFFD99E10) else SkyBlueLip

    Box(
        modifier = Modifier
            .size(52.dp)
            .scale(if (isSpeaking || isAutoReadWaiting) pulse else 1f)
            .clip(CircleShape)
            .background(lipColor)
            .padding(bottom = 3.dp)
            .clip(CircleShape)
            .background(bgColor)
            .clickable(onClick = onClick)
            .testTag("ref_speaker_icon_button"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
            contentDescription = if (isSpeaking) "停止朗读" else "朗读句子",
            tint = Color.White,
            modifier = Modifier.size(26.dp)
        )
    }
}

@Composable
private fun SingleSentenceStoryCard(
    sentence: StorySentence,
    totalSentences: Int,
    take: SentenceTake?,
    score: PracticeScoreResult?,
    isRecording: Boolean,
    isPlayingThis: Boolean,
    isSpeakingRef: Boolean,
    isAutoReadWaiting: Boolean,
    showStarBurst: Boolean,
    onToggleRef: () -> Unit,
    onOpenScore: () -> Unit,
    liveMicLevelFlow: StateFlow<Float>,
    recordingElapsedFlow: StateFlow<Long>,
    playbackPosFlow: StateFlow<Long>,
    playbackDurFlow: StateFlow<Long>
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
            // 16:10 Big Open Storybook Illustration with subtle corner badges
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .clip(RoundedCornerShape(26.dp))
            ) {
                StorySceneArtwork(
                    resId = sentence.imageRes,
                    artTheme = sentence.artTheme,
                    contentDescription = sentence.sceneLabel,
                    sceneIndex = sentence.index,
                    modifier = Modifier.fillMaxSize()
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color(0x281B1624),
                                0.6f to Color.Transparent,
                                1f to Color(0x441B1624)
                            )
                        )
                )

                // Cute scene pill
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xCC2E2438),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "${sentence.index + 1} / $totalSentences · ${sentence.sceneLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                // Golden star score badge when recorded (tap anytime to reopen praise & tips!)
                if (take != null) {
                    if (score != null) {
                        CompactStarScoreBadge(
                            score = score,
                            onClick = onOpenScore,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                        )
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = Sunny,
                            shadowElevation = 3.dp,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = "已录制",
                                    tint = Color.White,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }

                // Celebratory star burst overlay right after first recording!
                androidx.compose.animation.AnimatedVisibility(
                    visible = showStarBurst,
                    enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                    exit = scaleOut() + fadeOut(),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Sunny.copy(alpha = 0.96f),
                        shadowElevation = 8.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Star, null, tint = Color.White, modifier = Modifier.size(28.dp))
                            Text(
                                text = "真棒！+1 星",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.weight(0.6f))

            // Big Clear Rounded English Sentence
            Text(
                text = sentence.english,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = if (sentence.english.length > 52) 20.sp else 24.sp,
                    lineHeight = if (sentence.english.length > 52) 28.sp else 33.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = InkPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp)
            )

            Spacer(Modifier.height(10.dp))

            // Open clean Chinese translation directly on the warm paper backdrop
            Text(
                text = sentence.chinese,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.5.sp),
                color = InkSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            Spacer(Modifier.height(8.dp))

            // Tiny warm coach tip
            Text(
                text = sentence.speakingTip,
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 14.dp)
            )

            Spacer(Modifier.height(14.dp))

            // Icon-only playful speaker button right below the sentence
            PlayfulSpeakerIconButton(
                isSpeaking = isSpeakingRef,
                isAutoReadWaiting = isAutoReadWaiting,
                onClick = onToggleRef
            )

            Spacer(Modifier.weight(0.5f))

            // Real recording live waveform OR saved take waveform bar
            when {
                isRecording -> {
                    LiveVoiceWaveformPanel(
                        liveMicLevelFlow = liveMicLevelFlow,
                        recordingElapsedFlow = recordingElapsedFlow
                    )
                }
                take != null -> {
                    val posMs by playbackPosFlow.collectAsStateWithLifecycle()
                    val durMs by playbackDurFlow.collectAsStateWithLifecycle()
                    val progress = if (isPlayingThis && durMs > 0L) {
                        (posMs.toFloat() / durMs.toFloat()).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    Surface(
                        color = MintSoft,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SavedWaveformBars(
                                bins = take.waveform,
                                activeColor = Mint,
                                inactiveColor = Mint.copy(alpha = 0.35f),
                                progressFraction = progress,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (isPlayingThis) formatTimeMs(posMs) else formatSecondsShort(take.durationMs),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                color = Mint
                            )
                        }
                    }
                }
                else -> {
                    // Calm minimal single-take hint directly on canvas
                    Text(
                        text = "听完点下方橘色按钮开始录音（每句存 1 段）",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
    }
}

@Composable
private fun ToyPillButton(
    color: Color,
    lipColor: Color,
    contentColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .height(58.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(lipColor)
            .padding(bottom = 3.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(color)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(icon, contentDescription = label, tint = contentColor, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = contentColor)
        }
    }
}
