package com.example

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.BadgeWallScreen
import com.example.ui.DailyChallengeScreen
import com.example.ui.HomeDiscoverScreen
import com.example.ui.SentenceCardScreen
import com.example.ui.StoryLibraryScreen
import com.example.ui.TheaterPlayerScreen
import com.example.ui.WordsHubScreen
import com.example.ui.theme.HuiShengTheme
import com.example.ui.theme.InkMuted
import com.example.ui.theme.Mango
import com.example.ui.theme.MangoSoft
import com.example.ui.theme.Mint
import com.example.ui.theme.MintSoft
import com.example.ui.theme.PaperBg
import com.example.ui.theme.PaperBorderSoft
import com.example.ui.theme.PaperSurface
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SkyBlueSoft
import com.example.ui.theme.SunnyLip
import com.example.ui.theme.SunnySoft

class MainActivity : ComponentActivity() {
    private val viewModel: DubbingViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HuiShengTheme {
                HuiShengAppRoot(viewModel = viewModel)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        viewModel.onAppBackgrounded()
    }
}

@Composable
private fun HuiShengAppRoot(viewModel: DubbingViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingRecordIndex by remember { mutableStateOf<Int?>(null) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val idx = pendingRecordIndex
        pendingRecordIndex = null
        if (granted && idx != null) {
            viewModel.startOrStopRecording(idx)
        } else if (!granted) {
            viewModel.onPermissionDenied()
        }
    }

    val onRecordOrStop: (Int) -> Unit = { idx ->
        if (uiState.recordingSentenceIndex == idx || viewModel.hasMicPermission()) {
            viewModel.startOrStopRecording(idx)
        } else {
            pendingRecordIndex = idx
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(uiState.toastMessage) {
        val msg = uiState.toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    val showBottomBar = uiState.currentScreen == AppScreen.MAIN_TABS && !uiState.theaterOpen

    Scaffold(
        containerColor = PaperBg,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            if (showBottomBar) {
                HuiShengBottomBar(
                    selectedTab = uiState.selectedTab,
                    onSelectTab = viewModel::selectTab
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedContent(
                targetState = uiState.currentScreen,
                transitionSpec = {
                    if (targetState != AppScreen.MAIN_TABS) {
                        (slideInHorizontally { it / 3 } + fadeIn(tween(200))) togetherWith
                            (slideOutHorizontally { -it / 3 } + fadeOut(tween(150)))
                    } else {
                        (slideInHorizontally { -it / 3 } + fadeIn(tween(200))) togetherWith
                            (slideOutHorizontally { it / 3 } + fadeOut(tween(150)))
                    }
                },
                label = "root_screen_switch"
            ) { screen ->
                when (screen) {
                    AppScreen.MAIN_TABS -> {
                        AnimatedContent(
                            targetState = uiState.selectedTab,
                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                            label = "tab_switch"
                        ) { tab ->
                            when (tab) {
                                AppTab.HOME -> HomeDiscoverScreen(
                                    uiState = uiState,
                                    onOpenStory = { story -> viewModel.openStory(story, startIndex = 0) },
                                    onOpenLibraryFiltered = viewModel::openLibraryFiltered,
                                    onOpenWordsTab = { viewModel.selectTab(AppTab.WORDS) },
                                    onOpenBadgesTab = { viewModel.selectTab(AppTab.BADGES) }
                                )

                                AppTab.LIBRARY -> StoryLibraryScreen(
                                    uiState = uiState,
                                    onSelectFilter = viewModel::setLevelFilter,
                                    onOpenStory = { story -> viewModel.openStory(story, startIndex = 0) },
                                    onWatchStory = viewModel::openStoryAndWatchTheater
                                )

                                AppTab.WORDS -> WordsHubScreen(
                                    uiState = uiState,
                                    onPlayWordAudio = viewModel::playChallengeWordAudio,
                                    onStartDailyQuiz = viewModel::openDailyChallenge,
                                    onStartBonusQuiz = viewModel::startBonusWordChallenge
                                )

                                AppTab.BADGES -> BadgeWallScreen(
                                    uiState = uiState,
                                    onBack = { viewModel.selectTab(AppTab.HOME) },
                                    showBackButton = false
                                )
                            }
                        }
                    }

                    AppScreen.DAILY_QUIZ -> DailyChallengeScreen(
                        questions = uiState.activeQuizQuestions,
                        snapshot = uiState.dailyChallengeSnapshot,
                        isBonusRound = uiState.isBonusQuizRound,
                        isSpeakingAudio = uiState.isSpeakingChallengeAudio,
                        onPlayWordAudio = viewModel::playChallengeWordAudio,
                        onRoundFinished = viewModel::onDailyChallengeRoundFinished,
                        onStartBonusRound = viewModel::startBonusWordChallenge,
                        onBack = viewModel::backToStoryList
                    )

                    AppScreen.PRACTICE -> SentenceCardScreen(
                        uiState = uiState,
                        liveMicLevelFlow = viewModel.liveMicLevel,
                        recordingElapsedFlow = viewModel.recordingElapsedMs,
                        playbackPlayingFlow = viewModel.playbackPlaying,
                        playbackPosFlow = viewModel.playbackPositionMs,
                        playbackDurFlow = viewModel.playbackDurationMs,
                        onBackToList = viewModel::backToStoryList,
                        onPageSettled = viewModel::onPageSettled,
                        onToggleReference = viewModel::toggleReferenceSpeech,
                        onRecordOrStop = onRecordOrStop,
                        onTogglePlayTake = viewModel::togglePlayTake,
                        onRequestDelete = viewModel::requestDeleteTake,
                        onConfirmDelete = viewModel::confirmDeleteTake,
                        onDismissDelete = viewModel::dismissDeleteDialog,
                        onOpenScoreOverlay = viewModel::openScoreOverlayFor,
                        onDismissScoreOverlay = viewModel::dismissScoreOverlay,
                        onDismissBadgeUnlock = viewModel::dismissNewlyUnlockedBadges,
                        onStitchAndWatch = viewModel::stitchAndOpenTheater
                    )
                }
            }

            AnimatedVisibility(
                visible = uiState.theaterOpen,
                enter = fadeIn() + slideInVertically(initialOffsetY = { it / 8 }),
                exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 8 })
            ) {
                TheaterPlayerScreen(
                    uiState = uiState,
                    playbackPlayingFlow = viewModel.playbackPlaying,
                    playbackPosFlow = viewModel.playbackPositionMs,
                    playbackOutputLevelFlow = viewModel.playbackOutputLevel,
                    onClose = viewModel::closeTheater,
                    onTogglePlayPause = viewModel::toggleTheaterPlayPause,
                    onReplayAll = { viewModel.playFullDubFrom(0L) },
                    onSeek = viewModel::seekTheater,
                    onStepSegment = viewModel::stepTheaterSegment,
                    onJumpSegment = viewModel::jumpTheaterToSegment,
                    onCycleSubtitleMode = viewModel::cycleSubtitleMode
                )
            }
        }
    }
}

private data class BottomTabItem(
    val tab: AppTab,
    val label: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
    val accent: Color,
    val softBg: Color
)

@Composable
private fun HuiShengBottomBar(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit
) {
    val items = remember {
        listOf(
            BottomTabItem(AppTab.HOME, "首页", Icons.Rounded.Home, Icons.Outlined.Home, Mango, MangoSoft),
            BottomTabItem(AppTab.LIBRARY, "绘本", Icons.Rounded.MenuBook, Icons.Outlined.MenuBook, Mint, MintSoft),
            BottomTabItem(AppTab.WORDS, "单词", Icons.Rounded.School, Icons.Outlined.School, SkyBlue, SkyBlueSoft),
            BottomTabItem(AppTab.BADGES, "勋章", Icons.Rounded.EmojiEvents, Icons.Outlined.EmojiEvents, SunnyLip, SunnySoft)
        )
    }

    Surface(
        color = PaperSurface,
        shadowElevation = 6.dp
    ) {
        Column {
            HorizontalDivider(thickness = 1.dp, color = PaperBorderSoft)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                items.forEach { item ->
                    val selected = selectedTab == item.tab
                    val iconTint by animateColorAsState(
                        targetValue = if (selected) item.accent else InkMuted,
                        animationSpec = tween(180),
                        label = "tab_tint"
                    )
                    val pillColor by animateColorAsState(
                        targetValue = if (selected) item.softBg else Color.Transparent,
                        animationSpec = tween(180),
                        label = "tab_pill"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onSelectTab(item.tab) }
                            )
                            .padding(vertical = 6.dp)
                            .testTag("bottom_tab_${item.tab.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(pillColor)
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (selected) item.activeIcon else item.inactiveIcon,
                                contentDescription = item.label,
                                tint = iconTint,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                            ),
                            color = iconTint
                        )
                    }
                }
            }
        }
    }
}
