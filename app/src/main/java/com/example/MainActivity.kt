package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.CoachScreen
import com.example.ui.HistoryScreen
import com.example.ui.ModelCenterScreen
import com.example.ui.SettingsScreen
import com.example.ui.theme.ShengJianTheme

private enum class RoomRoute {
    COACH,
    HISTORY,
    SETTINGS,
    MODEL_CENTER
}

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ShengJianTheme {
                ShengJianAppRoot(viewModel = viewModel)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        viewModel.onAppBackgrounded()
    }
}

@Composable
private fun ShengJianAppRoot(viewModel: MainViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var currentRoute by rememberSaveable { mutableStateOf(RoomRoute.COACH) }

    // Mic permission requested ONLY when user taps "开始对话"
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startVoiceConversation()
        } else {
            viewModel.onPermissionDenied()
        }
    }

    val startVoiceWithPermissionCheck: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.startVoiceConversation()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val modalOpen = currentRoute != RoomRoute.COACH
    val blurModifier = if (modalOpen && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
        Modifier.blur(8.dp)
    } else {
        Modifier
    }

    // Clean full-screen voice room mirroring shengjian-live2d; dialogs float over blurred room backdrop
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            CoachScreen(
                uiState = uiState,
                micLevelFlow = viewModel.micLevel,
                playbackLevelFlow = viewModel.playbackLevel,
                onStartVoiceClick = startVoiceWithPermissionCheck,
                onStopVoiceClick = viewModel::stopVoiceConversation,
                onInterruptClick = { viewModel.interruptCurrentOutput() },
                onToggleMute = viewModel::toggleMute,
                onToggleBargeIn = {
                    viewModel.updateBargeIn(
                        !uiState.settings.bargeInEnabled,
                        uiState.settings.bargeInSensitivity,
                        uiState.settings.bargeInWordConfirm
                    )
                },
                onSendText = { viewModel.sendUserMessage(it, fromVoice = false) },
                onNewSession = viewModel::startNewSession,
                onOpenHistory = { currentRoute = RoomRoute.HISTORY },
                onOpenModelCenter = {
                    viewModel.refreshStorageAndNetworkInfo()
                    currentRoute = RoomRoute.MODEL_CENTER
                },
                onOpenSettings = { currentRoute = RoomRoute.SETTINGS },
                modifier = blurModifier
            )

            AnimatedVisibility(
                visible = modalOpen,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x3823190D))
                ) {
                    when (currentRoute) {
                        RoomRoute.COACH -> Unit

                        RoomRoute.HISTORY -> HistoryScreen(
                            uiState = uiState,
                            onBack = { currentRoute = RoomRoute.COACH },
                            onToggleHistory = viewModel::toggleHistoryEnabled,
                            onSelectSession = { session ->
                                viewModel.loadSavedSession(session)
                                currentRoute = RoomRoute.COACH
                            },
                            onNewSession = viewModel::startNewSession,
                            onDeleteSession = viewModel::deleteSession,
                            onClearAll = viewModel::clearAllHistory
                        )

                        RoomRoute.SETTINGS -> SettingsScreen(
                            uiState = uiState,
                            onBack = { currentRoute = RoomRoute.COACH },
                            onOpenModelCenter = {
                                viewModel.refreshStorageAndNetworkInfo()
                                currentRoute = RoomRoute.MODEL_CENTER
                            },
                            onSaveOpenAi = viewModel::saveOpenAiSettings,
                            onClearApiKey = viewModel::clearLlmApiKey,
                            onFetchModels = viewModel::fetchModels,
                            onTestConnection = viewModel::testOpenAiConnection,
                            onUpdateCoach = viewModel::updateCoachPrefs,
                            onUpdateSpeechRate = viewModel::updateSpeechRate,
                            onUpdateBargeIn = viewModel::updateBargeIn,
                            onToggleMute = viewModel::toggleMute
                        )

                        RoomRoute.MODEL_CENTER -> ModelCenterScreen(
                            uiState = uiState,
                            onBack = { currentRoute = RoomRoute.COACH },
                            onOpenSettings = { currentRoute = RoomRoute.SETTINGS },
                            onSelectPreferredSource = viewModel::setPreferredSource,
                            onProbeSources = viewModel::probeModelSources,
                            onSaveHubToken = viewModel::saveHubToken,
                            onClearHubToken = viewModel::clearHubToken,
                            onConsentAndDownload = viewModel::consentAndStartDownload,
                            onPauseDownload = viewModel::pauseDownload,
                            onCancelDownload = viewModel::cancelDownload,
                            onImportLocalFolder = viewModel::importLocalModelFolder,
                            onToggleModelEnabled = viewModel::toggleModelEnabled,
                            onSelectActiveModel = viewModel::selectActiveModel,
                            onReVerifyModel = viewModel::reVerifyModel,
                            onTestVoiceModel = viewModel::testVoiceModel,
                            onDeleteModel = viewModel::deleteInstalledModel
                        )
                    }
                }
            }
        }
    }
}
