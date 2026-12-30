package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.MainUiState
import com.example.domain.BargeInSensitivity
import com.example.llm.OpenAiConfigValidator
import com.example.llm.UrlValidationResult
import androidx.compose.ui.graphics.SolidColor
import com.example.ui.theme.SjAccent
import com.example.ui.theme.SjLine
import com.example.ui.theme.SjLineSoft
import com.example.ui.theme.SjMuted
import com.example.ui.theme.SjNoticeBg
import com.example.ui.theme.SjNoticeInk
import com.example.ui.theme.SjSurfaceMuted
import com.example.ui.theme.SjTint
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    uiState: MainUiState,
    onBack: () -> Unit,
    onOpenModelCenter: () -> Unit,
    onSaveOpenAi: (baseUrl: String, model: String, allowLanHttp: Boolean, apiKey: String?, persistKey: Boolean) -> Unit,
    onClearApiKey: () -> Unit,
    onFetchModels: (baseUrl: String, apiKeyInput: String, allowLanHttp: Boolean) -> Unit,
    onTestConnection: (baseUrl: String, apiKeyInput: String, model: String, allowLanHttp: Boolean) -> Unit,
    onUpdateCoach: (scenario: String, goal: String, language: String) -> Unit,
    onUpdateSpeechRate: (Float) -> Unit,
    onUpdateBargeIn: (Boolean, BargeInSensitivity, Boolean) -> Unit,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var baseUrl by remember { mutableStateOf(uiState.settings.openAiBaseUrl) }
    var modelName by remember { mutableStateOf(uiState.settings.openAiModel) }
    var allowLanHttp by remember { mutableStateOf(uiState.settings.allowLanHttp) }
    var apiKeyInput by remember { mutableStateOf("") }
    var persistKey by remember { mutableStateOf(uiState.savedApiKeyExists) }
    var showKey by remember { mutableStateOf(false) }

    var scenario by remember { mutableStateOf(uiState.settings.scenario) }
    var goal by remember { mutableStateOf(uiState.settings.turnGoal) }

    LaunchedEffect(uiState.settings.openAiBaseUrl, uiState.settings.openAiModel, uiState.settings.allowLanHttp) {
        if (baseUrl.isEmpty() && uiState.settings.openAiBaseUrl.isNotEmpty()) baseUrl = uiState.settings.openAiBaseUrl
        if (modelName.isEmpty() && uiState.settings.openAiModel.isNotEmpty()) modelName = uiState.settings.openAiModel
    }

    val scenarios = listOf("日常闲聊", "咖啡店点单", "旅行问路", "机场值机", "工作站会")
    val urlCheck = remember(baseUrl, allowLanHttp) {
        if (baseUrl.isBlank()) null else OpenAiConfigValidator.validateAndNormalize(baseUrl, allowLanHttp)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable(onClick = onBack)
            .padding(horizontal = 18.dp, vertical = 22.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, SjLine),
            shadowElevation = 18.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .heightIn(max = 780.dp)
                .clickable(enabled = false) {}
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Exact underline tab bar mirroring shengjian-live2d openai_settings.png
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 0.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable(onClick = onOpenModelCenter)
                            .testTag("settings_open_model_center"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "模型中心",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(
                        modifier = Modifier.heightIn(min = 48.dp),
                        verticalArrangement = Arrangement.Bottom,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "本机设置",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(bottom = 11.dp)
                        )
                        Box(
                            modifier = Modifier
                                .width(64.dp)
                                .height(2.5.dp)
                                .background(SjAccent, RoundedCornerShape(2.dp))
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "关闭",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider(color = SjLineSoft)

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Quick Model Center summary card
                    item {
                        Surface(
                            color = SjTint,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color(0xFFF3DAC7)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenModelCenter)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.CloudDownload,
                                    contentDescription = null,
                                    tint = SjAccent
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("模型中心（ASR / TTS / 音色）", style = MaterialTheme.typography.titleMedium)
                                    val count = uiState.settings.installedModels.size
                                    Text(
                                        text = "已安装 $count 个模型 · HuggingFace / ModelScope / 本地导入",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                            }
                        }
                    }

                    // OpenAI-compatible API block mirroring .openai-panel
                    item {
                        PanelSection(title = "OpenAI 兼容接口") {
                            Text(
                                text = "由当前设备直接请求你填写的接口；文字会发送到该 Base URL，不会经隐藏代理或静默切换模型。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            FlatPanelField(
                                label = "Base URL",
                                value = baseUrl,
                                onValueChange = { baseUrl = it },
                                placeholder = "https://api.openai.com/v1",
                                testTag = "openai_base_url_input"
                            )

                            if (urlCheck is UrlValidationResult.Invalid) {
                                Text(
                                    text = urlCheck.error,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            } else if (urlCheck is UrlValidationResult.Valid && urlCheck.endpoints.warnings.isNotEmpty()) {
                                urlCheck.endpoints.warnings.forEach { warn ->
                                    Text(
                                        text = warn,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SjNoticeInk
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("允许局域网 HTTP（用于 Mac Ollama）", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = "例如 http://192.168.x.x:11434/v1（公网始终强制 HTTPS）",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = allowLanHttp,
                                    onCheckedChange = { allowLanHttp = it },
                                    modifier = Modifier.testTag("allow_lan_http_switch")
                                )
                            }

                            FlatPanelField(
                                label = "API Key（可留空）",
                                value = apiKeyInput,
                                onValueChange = { apiKeyInput = it },
                                placeholder = if (uiState.savedApiKeyExists) "已加密保存于 Keystore（留空保持）" else "可选，默认不落盘",
                                isPassword = !showKey,
                                trailingContent = {
                                    IconButton(onClick = { showKey = !showKey }) {
                                        Icon(
                                            if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = if (showKey) "隐藏 Key" else "显示 Key",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },
                                testTag = "openai_api_key_input"
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = persistKey,
                                        onCheckedChange = { persistKey = it },
                                        modifier = Modifier.testTag("persist_api_key_checkbox")
                                    )
                                    Text("使用 Keystore 加密保存", style = MaterialTheme.typography.bodySmall)
                                }
                                if (uiState.savedApiKeyExists) {
                                    TextButton(
                                        onClick = {
                                            apiKeyInput = ""
                                            persistKey = false
                                            onClearApiKey()
                                        },
                                        modifier = Modifier.testTag("clear_api_key_button")
                                    ) {
                                        Text("清除 Key", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }

                            FlatPanelField(
                                label = "模型名",
                                value = modelName,
                                onValueChange = { modelName = it },
                                placeholder = "例如 gpt-4o-mini / qwen2.5:7b",
                                testTag = "openai_model_input"
                            )

                            if (uiState.fetchedModels.isNotEmpty()) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(uiState.fetchedModels) { id ->
                                        FilterChip(
                                            selected = modelName == id,
                                            onClick = { modelName = id },
                                            label = { Text(id) }
                                        )
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onFetchModels(baseUrl, apiKeyInput, allowLanHttp) },
                                    enabled = !uiState.isFetchingModels,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("fetch_models_button")
                                ) {
                                    Text("拉取 /models")
                                }
                                OutlinedButton(
                                    onClick = { onTestConnection(baseUrl, apiKeyInput, modelName, allowLanHttp) },
                                    enabled = !uiState.isFetchingModels,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("test_connection_button")
                                ) {
                                    Text("测试连接")
                                }
                                Button(
                                    onClick = {
                                        onSaveOpenAi(
                                            baseUrl,
                                            modelName,
                                            allowLanHttp,
                                            if (apiKeyInput.isNotEmpty() || !uiState.savedApiKeyExists) apiKeyInput else null,
                                            persistKey
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = SjAccent),
                                    modifier = Modifier.testTag("save_openai_button")
                                ) {
                                    Text("保存")
                                }
                            }

                            if (uiState.apiStatusMessage.isNotBlank()) {
                                Surface(
                                    color = SjNoticeBg,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = uiState.apiStatusMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SjNoticeInk,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Speaking coach & dynamic languages
                    item {
                        PanelSection(title = "口语陪练与动态语言") {
                            Text("练习场景", style = MaterialTheme.typography.labelLarge)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(scenarios) { item ->
                                    FilterChip(
                                        selected = scenario == item,
                                        onClick = {
                                            scenario = item
                                            onUpdateCoach(item, goal, uiState.settings.replyLanguage)
                                        },
                                        label = { Text(item) }
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = goal,
                                onValueChange = {
                                    goal = it
                                    onUpdateCoach(scenario, it, uiState.settings.replyLanguage)
                                },
                                label = { Text("本轮目标") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text("回复语言（由已验证模型能力动态生成）", style = MaterialTheme.typography.labelLarge)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(uiState.availableLanguages, key = { it.code }) { opt ->
                                    FilterChip(
                                        selected = uiState.settings.replyLanguage == opt.code,
                                        onClick = { onUpdateCoach(scenario, goal, opt.code) },
                                        label = { Text(opt.labelZh) }
                                    )
                                }
                            }
                            if (uiState.availableLanguages.size == 1) {
                                Text(
                                    text = "尚未检测到经设备实测通过的 ASR/TTS 语种，因此仅提供「自动」，不会硬编码未验证的中英文选项。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SjNoticeInk
                                )
                            }

                            Text("实验性变速（AudioTrack PlaybackParams）", style = MaterialTheme.typography.labelLarge)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Slider(
                                    value = uiState.settings.speechRate,
                                    onValueChange = onUpdateSpeechRate,
                                    valueRange = 0.7f..1.3f,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("${(uiState.settings.speechRate * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    // Barge-in & Mute
                    item {
                        PanelSection(title = "开口打断与静音") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("开口打断（默认开启）", style = MaterialTheme.typography.bodyMedium)
                                Switch(
                                    checked = uiState.settings.bargeInEnabled,
                                    onCheckedChange = {
                                        onUpdateBargeIn(it, uiState.settings.bargeInSensitivity, uiState.settings.bargeInWordConfirm)
                                    },
                                    modifier = Modifier.testTag("barge_in_switch")
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                BargeInSensitivity.entries.forEach { preset ->
                                    FilterChip(
                                        selected = uiState.settings.bargeInSensitivity == preset,
                                        onClick = {
                                            onUpdateBargeIn(
                                                uiState.settings.bargeInEnabled,
                                                preset,
                                                uiState.settings.bargeInWordConfirm
                                            )
                                        },
                                        label = { Text(preset.labelZh) }
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("流式短词确认", style = MaterialTheme.typography.bodyMedium)
                                    Text("减少轻点/咳嗽误打断", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(
                                    checked = uiState.settings.bargeInWordConfirm,
                                    onCheckedChange = {
                                        onUpdateBargeIn(
                                            uiState.settings.bargeInEnabled,
                                            uiState.settings.bargeInSensitivity,
                                            it
                                        )
                                    }
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("静音朗读（仅保留文字字幕）", style = MaterialTheme.typography.bodyMedium)
                                Switch(
                                    checked = uiState.settings.ttsMuted,
                                    onCheckedChange = { onToggleMute() }
                                )
                            }
                        }
                    }

                    // Privacy & diagnostics
                    item {
                        PanelSection(title = "隐私、离线边界与诊断计数") {
                            Text(
                                text = "• 本地音频：安装模型并打包原生 AAR 后，ASR 与 TTS 完全在手机本地运行，录音不离开设备。\n" +
                                    "• 远端对话：文字会发往你明确配置的 OpenAI 兼容接口（无隐藏代理、无遥测）。\n" +
                                    "• 本次会话 TTS 实际调用次数：${uiState.totalTtsCalls}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlatPanelField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    testTag: String,
    isPassword: Boolean = false,
    trailingContent: (@Composable () -> Unit)? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Surface(
            color = SjSurfaceMuted,
            shape = RoundedCornerShape(11.dp),
            border = BorderStroke(1.dp, SjLine),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(start = 13.dp, end = if (trailingContent != null) 2.dp else 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SjMuted
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = true,
                        visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(SjAccent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(testTag)
                    )
                }
                trailingContent?.invoke()
            }
        }
    }
}

@Composable
private fun PanelSection(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, SjLine),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
            content()
        }
    }
}
