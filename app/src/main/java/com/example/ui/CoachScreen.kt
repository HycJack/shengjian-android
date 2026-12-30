package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainUiState
import com.example.UiMessage
import com.example.domain.SessionState
import com.example.ui.components.AcousticSilkOrb
import com.example.ui.components.DotTone
import com.example.ui.components.EmptyThreadArt
import com.example.ui.components.MicStatusDotBadge
import com.example.ui.components.ShengJianBrandMark
import com.example.ui.theme.SjAccent
import com.example.ui.theme.SjAccentDark
import com.example.ui.theme.SjAccentLight
import com.example.ui.theme.SjActionBg
import com.example.ui.theme.SjActionInk
import com.example.ui.theme.SjChipBorder
import com.example.ui.theme.SjComposerBg
import com.example.ui.theme.SjConnecting
import com.example.ui.theme.SjDisabledBtn
import com.example.ui.theme.SjLine
import com.example.ui.theme.SjLineSoft
import com.example.ui.theme.SjMuted
import com.example.ui.theme.SjNoticeBg
import com.example.ui.theme.SjNoticeInk
import com.example.ui.theme.SjOffline
import com.example.ui.theme.SjOnline
import com.example.ui.theme.SjOnlineDeep
import com.example.ui.theme.SjStopDark
import com.example.ui.theme.SjSurfaceMuted
import com.example.ui.theme.SjTint
import com.example.ui.theme.SjWarmWash
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@Composable
fun CoachScreen(
    uiState: MainUiState,
    onStartVoiceClick: () -> Unit,
    onStopVoiceClick: () -> Unit,
    onInterruptClick: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleBargeIn: () -> Unit,
    onSendText: (String) -> Unit,
    onNewSession: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenModelCenter: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    micLevelFlow: StateFlow<Float> = remember { MutableStateFlow(0f) },
    playbackLevelFlow: StateFlow<Float> = remember { MutableStateFlow(0f) }
) {
    val surfaceBg = MaterialTheme.colorScheme.background

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(surfaceBg)
            .imePadding()
    ) {
        val isWide = maxWidth >= 720.dp

        // Warm peach radial glow centered softly behind the silk orb (matches room.css body background)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val cx = if (isWide) size.width * 0.27f else size.width * 0.5f
                    val cy = if (isWide) size.height * 0.39f else size.height * 0.21f
                    val rad = if (isWide) size.maxDimension * 0.52f else size.width * 0.95f
                    drawCircle(
                        brush = Brush.radialGradient(
                            0f to SjWarmWash,
                            0.48f to SjWarmWash.copy(alpha = 0.45f),
                            1f to Color.Transparent,
                            center = androidx.compose.ui.geometry.Offset(cx, cy),
                            radius = rad
                        ),
                        radius = rad,
                        center = androidx.compose.ui.geometry.Offset(cx, cy)
                    )
                }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (isWide) 28.dp else 14.dp)
        ) {
            // Top voice room header (NO Live2D / digital human link!)
            VoiceRoomHeader(
                uiState = uiState,
                isWide = isWide,
                onOpenModelCenter = onOpenModelCenter,
                onOpenSettings = onOpenSettings
            )

            if (isWide) {
                // Desktop / Tablet 2-column room mirroring room.css `main` grid
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(28.dp)
                ) {
                    HeroVoiceStage(
                        uiState = uiState,
                        micLevelFlow = micLevelFlow,
                        playbackLevelFlow = playbackLevelFlow,
                        compact = false,
                        onStartVoiceClick = onStartVoiceClick,
                        onStopVoiceClick = onStopVoiceClick,
                        onInterruptClick = onInterruptClick,
                        onToggleMute = onToggleMute,
                        onToggleBargeIn = onToggleBargeIn,
                        onOpenModelCenter = onOpenModelCenter,
                        modifier = Modifier
                            .weight(1.18f)
                            .fillMaxHeight()
                    )
                    ThreadCard(
                        uiState = uiState,
                        showEmptyArt = true,
                        onSendText = onSendText,
                        onNewSession = onNewSession,
                        onOpenHistory = onOpenHistory,
                        onOpenModelCenter = onOpenModelCenter,
                        onOpenSettings = onOpenSettings,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            } else {
                // Portrait phone: calm compact silk orb stage above flexible rounded thread card
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HeroVoiceStage(
                        uiState = uiState,
                        micLevelFlow = micLevelFlow,
                        playbackLevelFlow = playbackLevelFlow,
                        compact = true,
                        onStartVoiceClick = onStartVoiceClick,
                        onStopVoiceClick = onStopVoiceClick,
                        onInterruptClick = onInterruptClick,
                        onToggleMute = onToggleMute,
                        onToggleBargeIn = onToggleBargeIn,
                        onOpenModelCenter = onOpenModelCenter,
                        modifier = Modifier.fillMaxWidth()
                    )
                    ThreadCard(
                        uiState = uiState,
                        showEmptyArt = false,
                        onSendText = onSendText,
                        onNewSession = onNewSession,
                        onOpenHistory = onOpenHistory,
                        onOpenModelCenter = onOpenModelCenter,
                        onOpenSettings = onOpenSettings,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun VoiceRoomHeader(
    uiState: MainUiState,
    isWide: Boolean,
    onOpenModelCenter: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val activeModelConfigured = uiState.settings.openAiModel.isNotBlank() && uiState.settings.openAiBaseUrl.isNotBlank()

    val dotColor = when {
        activeModelConfigured -> SjOnline
        uiState.settings.openAiBaseUrl.isNotBlank() -> SjConnecting
        else -> SjOffline
    }
    val chipText = when {
        activeModelConfigured -> "OpenAI · ${uiState.settings.openAiModel}"
        else -> "OpenAI 未配置"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (isWide) 68.dp else 56.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ShengJianBrandMark(size = if (isWide) 34.dp else 28.dp)
            Text(
                text = "声间",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                ),
                color = MaterialTheme.colorScheme.onBackground
            )
            if (isWide) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(16.dp)
                        .background(SjLine)
                )
                Text(
                    text = "本地语音对话",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Backend status pill chip mirroring room.css .chip (NO Live2D chip)
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, SjChipBorder),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onOpenSettings)
                    .testTag("header_model_chip")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(dotColor, CircleShape)
                    )
                    Text(
                        text = chipText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = if (isWide) 220.dp else 132.dp)
                    )
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "配置 OpenAI 接口",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("header_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = "设置",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun HeroVoiceStage(
    uiState: MainUiState,
    micLevelFlow: StateFlow<Float>,
    playbackLevelFlow: StateFlow<Float>,
    compact: Boolean,
    onStartVoiceClick: () -> Unit,
    onStopVoiceClick: () -> Unit,
    onInterruptClick: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleBargeIn: () -> Unit,
    onOpenModelCenter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isListening = uiState.sessionState == SessionState.LISTENING
    val isSpeaking = uiState.sessionState == SessionState.SPEAKING
    val isThinking = uiState.sessionState in setOf(
        SessionState.THINKING, SessionState.GENERATING, SessionState.LOADING_MODEL
    )
    val canInterrupt = uiState.sessionState in setOf(
        SessionState.THINKING, SessionState.GENERATING, SessionState.SPEAKING
    )

    val headline = when (uiState.sessionState) {
        SessionState.IDLE, SessionState.MODEL_MISSING -> "想聊点什么？"
        SessionState.LISTENING -> "正在听你说"
        SessionState.THINKING -> "正在思考…"
        SessionState.GENERATING -> "正在回答"
        SessionState.SPEAKING -> "正在朗读"
        SessionState.INTERRUPTED -> "已打断，请继续"
        SessionState.UNCLEAR_SPEECH -> "没太听清"
        SessionState.MUTED -> "已静音朗读"
        SessionState.NO_REPLY_THIS_TURN -> "本轮只听不回复"
        SessionState.PERMISSION_REQUIRED -> "需要麦克风权限"
        SessionState.LOADING_MODEL -> "正在加载本地模型"
        SessionState.DOWNLOADING -> "正在下载模型"
        SessionState.MODEL_UNAVAILABLE -> "语音运行时未就绪"
        SessionState.NETWORK_ERROR -> "接口连接异常"
    }

    val latestAssistantText = remember(uiState.messages) {
        uiState.messages.lastOrNull { it.role == "assistant" }?.text.orEmpty()
    }
    val subtitleText = when {
        (isSpeaking || uiState.sessionState == SessionState.GENERATING) && latestAssistantText.isNotBlank() ->
            latestAssistantText
        uiState.sessionState == SessionState.IDLE || uiState.sessionState == SessionState.MODEL_MISSING ->
            if (compact) "开始语音对话，或在下方输入文字" else "开始语音对话，或在右侧输入文字"
        else -> uiState.statusDetail
    }

    val activeVoiceLabel = remember(uiState.settings.activeVoiceId, uiState.settings.activeTtsModelId, uiState.availableVoices, uiState.settings.installedModels) {
        val voice = uiState.availableVoices.firstOrNull { it.id == uiState.settings.activeVoiceId }
        val ttsModel = uiState.settings.activeTtsModelId?.let { uiState.settings.installedModels[it] }
        when {
            voice != null -> voice.displayName
            ttsModel != null && ttsModel.enabled -> ttsModel.modelId.take(16)
            else -> "未安装语音模型"
        }
    }

    val micTone = when {
        isListening -> DotTone.ACTIVE
        uiState.isVoiceSessionActive -> DotTone.WARNING
        uiState.sessionState == SessionState.PERMISSION_REQUIRED || uiState.sessionState == SessionState.MODEL_UNAVAILABLE -> DotTone.ERROR
        else -> DotTone.IDLE
    }
    val micLabel = when {
        isListening -> "正在监听 · ${uiState.outputRouteLabel}"
        uiState.isVoiceSessionActive -> "连续对话运行中 · 开口可打断"
        uiState.sessionState == SessionState.PERMISSION_REQUIRED -> "麦克风未授权"
        else -> "麦克风未开启"
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            LiveAcousticSilkOrb(
                levelFlow = if (isSpeaking) playbackLevelFlow else micLevelFlow,
                isListening = isListening,
                isSpeaking = isSpeaking,
                isThinking = isThinking,
                modifier = Modifier.size(if (compact) 168.dp else 292.dp)
            )

            Spacer(Modifier.height(if (compact) 2.dp else 8.dp))

            Text(
                text = headline,
                style = if (compact) {
                    MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                } else {
                    MaterialTheme.typography.headlineSmall.copy(fontSize = 30.sp, fontWeight = FontWeight.SemiBold)
                },
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(5.dp))

            Text(
                text = subtitleText,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = if (compact) 12.5.sp else 13.5.sp, lineHeight = 20.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = if (compact) 2 else 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 360.dp)
            )

            Spacer(Modifier.height(if (compact) 12.dp else 22.dp))

            // Iconic 3-button voice control bar matching room.css .controls
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Mute circle button
                Surface(
                    shape = CircleShape,
                    color = if (uiState.settings.ttsMuted) SjTint else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (uiState.settings.ttsMuted) Color(0xFFF9C9AF) else SjChipBorder
                    ),
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .size(if (compact) 48.dp else 52.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleMute)
                        .testTag("toggle_mute_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (uiState.settings.ttsMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = if (uiState.settings.ttsMuted) "恢复朗读" else "静音朗读",
                            tint = if (uiState.settings.ttsMuted) Color(0xFFC4421B) else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                // Primary sunset-orange gradient pill (or dark espresso Stop pill matching home_answer.png)
                val showStopPill = uiState.isVoiceSessionActive || canInterrupt
                val pillBrush = if (showStopPill) {
                    Brush.horizontalGradient(listOf(SjStopDark, SjStopDark))
                } else {
                    Brush.linearGradient(listOf(SjAccentLight, SjAccentDark))
                }
                Box(
                    modifier = Modifier
                        .height(if (compact) 48.dp else 56.dp)
                        .widthIn(min = if (compact) 160.dp else 192.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(pillBrush)
                        .clickable(
                            onClick = if (showStopPill) {
                                if (uiState.isVoiceSessionActive) onStopVoiceClick else onInterruptClick
                            } else {
                                onStartVoiceClick
                            }
                        )
                        .padding(horizontal = 24.dp)
                        .testTag(if (showStopPill) "stop_voice_button" else "start_voice_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (showStopPill) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(if (showStopPill) 18.dp else 20.dp)
                        )
                        Text(
                            text = if (showStopPill) "停止回复" else "开始对话",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.6.sp
                            ),
                            color = Color.White
                        )
                    }
                }

                // Model Center / Voice Pack circle button
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, SjChipBorder),
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .size(if (compact) 48.dp else 52.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenModelCenter)
                        .testTag("stage_model_center_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = "模型中心",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(if (compact) 6.dp else 12.dp))

            // Secondary quiet actions row matching home_desktop.png & home_answer.png
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (canInterrupt || uiState.isVoiceSessionActive) {
                    Surface(
                        color = SjActionBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable(onClick = onInterruptClick)
                            .testTag("interrupt_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Text(
                                text = "停止回答",
                                style = MaterialTheme.typography.labelLarge,
                                color = SjActionInk
                            )
                        }
                    }
                }

                TextButton(
                    onClick = onToggleBargeIn,
                    modifier = Modifier.testTag("stage_duplex_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = if (uiState.settings.bargeInEnabled) SjOnlineDeep else Color(0xFF9A8E84)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (uiState.settings.bargeInEnabled) "开口打断：开" else "开口打断：关",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (uiState.settings.bargeInEnabled) SjOnlineDeep else Color(0xFF9A8E84)
                    )
                }

                if (!canInterrupt) {
                    TextButton(
                        onClick = onOpenModelCenter,
                        modifier = Modifier.testTag("stage_voice_picker")
                    ) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = activeVoiceLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            MicStatusDotBadge(
                label = micLabel,
                tone = micTone
            )
        }

        if (!compact) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = SjMuted,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "音频仅在设备本地处理；文字只发给你配置的后端，不会静默切换",
                    style = MaterialTheme.typography.labelSmall,
                    color = SjMuted
                )
            }
        }
    }
}

@Composable
private fun LiveAcousticSilkOrb(
    levelFlow: StateFlow<Float>,
    isListening: Boolean,
    isSpeaking: Boolean,
    isThinking: Boolean,
    modifier: Modifier = Modifier
) {
    val level by levelFlow.collectAsStateWithLifecycle()
    AcousticSilkOrb(
        audioLevel = level,
        isListening = isListening,
        isSpeaking = isSpeaking,
        isThinking = isThinking,
        modifier = modifier
    )
}

@Composable
private fun ThreadCard(
    uiState: MainUiState,
    showEmptyArt: Boolean,
    onSendText: (String) -> Unit,
    onNewSession: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenModelCenter: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var draftText by remember { mutableStateOf("") }
    var composerFocused by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(uiState.messages.size) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.lastIndex)
        }
    }

    val activeAsrInstalled = uiState.settings.activeAsrModelId?.let {
        uiState.settings.installedModels[it]?.enabled == true
    } == true

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.dp, SjLine),
        shadowElevation = 2.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Thread header bar matching room.css .threadbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "对话记录",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Surface(
                        color = SjComposerBg,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, SjLine)
                    ) {
                        Text(
                            text = if (uiState.settings.historyEnabled) "本机保存" else "仅本页",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onOpenHistory,
                        modifier = Modifier.testTag("open_history_button")
                    ) {
                        Icon(Icons.Default.History, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("回看", style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.width(4.dp))
                        Surface(
                            color = Color(0xFFF1ECE4),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = uiState.savedSessions.size.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = Color(0xFF8F8175),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                    TextButton(
                        onClick = onNewSession,
                        modifier = Modifier.testTag("new_session_button")
                    ) {
                        Icon(Icons.Default.RateReview, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("新对话", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            HorizontalDivider(color = SjLineSoft)

            // Message viewport or warm empty state with starter prompts
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (uiState.messages.isEmpty() && uiState.partialCaption.isBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (showEmptyArt) {
                            EmptyThreadArt()
                            Spacer(Modifier.height(10.dp))
                            Text("还没有对话", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(3.dp))
                            Text(
                                "对话开始后，实时字幕会显示在这里",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(18.dp))
                        }

                        Column(
                            modifier = Modifier.widthIn(max = 340.dp).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (showEmptyArt) {
                                Text(
                                    text = "试试这样问",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SjMuted,
                                    modifier = Modifier.padding(start = 4.dp)
                                )
                            }
                            StarterPromptRow(
                                icon = Icons.Default.WbSunny,
                                text = "在咖啡店怎么自然地点一杯少冰拿铁？",
                                onClick = { onSendText("在咖啡店怎么自然地点一杯少冰拿铁？") }
                            )
                            StarterPromptRow(
                                icon = Icons.Default.Coffee,
                                text = "我昨天去了 airport，帮我润色一下",
                                onClick = { onSendText("我昨天去了 airport，帮我润色一下") }
                            )
                            if (showEmptyArt) {
                                StarterPromptRow(
                                    icon = Icons.Default.FlightTakeoff,
                                    text = "How do I order coffee politely?",
                                    onClick = { onSendText("How do I order coffee politely?") }
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(uiState.messages, key = { it.id }) { msg ->
                            RoomMessageBubble(msg)
                        }
                        if (uiState.partialCaption.isNotBlank()) {
                            item(key = "partial_caption") {
                                RoomMessageBubble(
                                    UiMessage(
                                        id = "live_partial",
                                        role = "user",
                                        text = uiState.partialCaption,
                                        statusNote = "实时识别中"
                                    ),
                                    isLivePartial = true
                                )
                            }
                        }
                    }
                }
            }

            // Soft inline notice mirroring room.css #notice
            if (!activeAsrInstalled || uiState.settings.openAiBaseUrl.isBlank()) {
                val showApiPrompt = uiState.settings.openAiBaseUrl.isBlank()
                Surface(
                    color = SjNoticeBg,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (showApiPrompt) {
                                "请先配置 OpenAI 兼容接口（支持局域网 Ollama）"
                            } else {
                                "尚未安装语音模型 · 文字对话可直接使用"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = SjNoticeInk,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        TextButton(
                            onClick = if (showApiPrompt) onOpenSettings else onOpenModelCenter,
                            modifier = Modifier.testTag(if (showApiPrompt) "notice_open_settings" else "open_model_center_banner")
                        ) {
                            Text(
                                text = if (showApiPrompt) "去设置" else "模型中心",
                                color = SjNoticeInk,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Rounded composer bar with vermilion up-arrow button (room.css #composer)
            Surface(
                color = SjComposerBg,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(
                    1.dp,
                    if (composerFocused) Color(0xFFF49B73) else Color(0xFFE8E5DF)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 38.dp)
                            .padding(end = 8.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (draftText.isEmpty()) {
                            Text(
                                text = "输入消息...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SjMuted
                            )
                        }
                        BasicTextField(
                            value = draftText,
                            onValueChange = { draftText = it },
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(SjAccent),
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { composerFocused = it.isFocused }
                                .testTag("text_message_input")
                        )
                    }

                    val canSend = draftText.isNotBlank()
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(enabled = canSend) {
                                val msg = draftText.trim()
                                if (msg.isNotEmpty()) {
                                    draftText = ""
                                    onSendText(msg)
                                }
                            }
                            .testTag("send_message_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(if (canSend) SjAccent else SjDisabledBtn, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowUpward,
                                contentDescription = "发送",
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StarterPromptRow(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit
) {
    Surface(
        color = SjPaperFallback(),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, SjLineSoft),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFFCC6A3C),
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Default.NorthEast,
                contentDescription = null,
                tint = Color(0xFF9C978E),
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun SjPaperFallback(): Color = MaterialTheme.colorScheme.background

@Composable
private fun RoomMessageBubble(
    msg: UiMessage,
    isLivePartial: Boolean = false
) {
    val isUser = msg.role == "user"
    val isSystem = msg.role == "system_note"

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = when {
            isSystem -> Alignment.CenterHorizontally
            isUser -> Alignment.End
            else -> Alignment.Start
        }
    ) {
        if (!isSystem) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 3.dp)
            ) {
                if (!isUser) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = null,
                        tint = SjAccent,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = when {
                        isLivePartial -> "正在识别"
                        isUser -> "我"
                        msg.unclear -> "声间 · 没听清"
                        else -> "声间 · OpenAI 兼容"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        val bg = when {
            isSystem -> SjNoticeBg
            isUser -> SjTint
            msg.unclear -> SjNoticeBg
            else -> SjSurfaceMuted
        }
        val fg = when {
            isSystem -> SjNoticeInk
            isLivePartial -> Color(0xFF99502F)
            else -> MaterialTheme.colorScheme.onSurface
        }
        Surface(
            color = bg,
            shape = RoundedCornerShape(
                topStart = if (isUser) 17.dp else 5.dp,
                topEnd = if (isUser) 5.dp else 17.dp,
                bottomStart = 17.dp,
                bottomEnd = 17.dp
            ),
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(
                    text = msg.text,
                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp),
                    color = fg
                )
                if (msg.statusNote.isNotBlank() && !isLivePartial) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = msg.statusNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
