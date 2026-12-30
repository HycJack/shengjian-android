package com.example.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import com.example.MainUiState
import com.example.download.DownloadPhase
import com.example.models.InstalledModelRecord
import com.example.models.ModelDescriptor
import com.example.models.ModelKind
import com.example.models.ModelSourceType
import com.example.ui.components.SmallInfoChip
import com.example.ui.theme.SjAccent
import com.example.ui.theme.SjLine
import com.example.ui.theme.SjLineSoft
import com.example.ui.theme.SjNoticeBg
import com.example.ui.theme.SjNoticeInk
import com.example.ui.theme.SjOnlineSoft

@Composable
fun ModelCenterScreen(
    uiState: MainUiState,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectPreferredSource: (ModelSourceType) -> Unit,
    onProbeSources: () -> Unit,
    onSaveHubToken: (ModelSourceType, String, Boolean) -> Unit,
    onClearHubToken: (ModelSourceType) -> Unit,
    onConsentAndDownload: (ModelDescriptor, ModelSourceType?) -> Unit,
    onPauseDownload: (String) -> Unit,
    onCancelDownload: (String) -> Unit,
    onImportLocalFolder: (ModelDescriptor, Uri) -> Unit,
    onToggleModelEnabled: (InstalledModelRecord) -> Unit,
    onSelectActiveModel: (ModelDescriptor) -> Unit,
    onReVerifyModel: (ModelDescriptor, InstalledModelRecord) -> Unit,
    onTestVoiceModel: (ModelDescriptor) -> Unit,
    onDeleteModel: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var selectedCategory by remember { mutableStateOf<ModelKind?>(null) }
    var licenseDialogModel by remember { mutableStateOf<ModelDescriptor?>(null) }
    var licenseDialogSource by remember { mutableStateOf<ModelSourceType?>(null) }
    var licenseDialogIsImport by remember { mutableStateOf(false) }
    var licenseChecked by remember { mutableStateOf(false) }
    var pendingDeleteModel by remember { mutableStateOf<ModelDescriptor?>(null) }
    var pendingImportModel by remember { mutableStateOf<ModelDescriptor?>(null) }
    var showTokenDialog by remember { mutableStateOf(false) }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        val model = pendingImportModel
        pendingImportModel = null
        if (uri != null && model != null) {
            onImportLocalFolder(model, uri)
        }
    }

    val mc = uiState.modelCenter
    val filteredModels = remember(mc.catalog, selectedCategory) {
        if (selectedCategory == null) mc.catalog else mc.catalog.filter { it.kind == selectedCategory }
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
                .widthIn(max = 560.dp)
                .heightIn(max = 800.dp)
                .clickable(enabled = false) {}
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Underline tabbar mirroring shengjian-live2d openai_settings.png
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Column(
                        modifier = Modifier.heightIn(min = 48.dp),
                        verticalArrangement = Arrangement.Bottom,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "模型中心",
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
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable(onClick = onOpenSettings),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "本机设置",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(
                        onClick = { showTokenDialog = true },
                        modifier = Modifier.testTag("hub_token_button")
                    ) {
                        Text("Token", color = SjAccent)
                    }
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("model_center_back_button")
                    ) {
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
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Runtime status & source probe card
                    item {
                        Surface(
                            color = Color(0xFFFAF8F4),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, SjLine),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SmallInfoChip(
                                        text = "sherpa-onnx: ${if (mc.nativeAsrPresent) "已链接" else "未打包AAR"}",
                                        containerColor = if (mc.nativeAsrPresent) SjOnlineSoft else SjNoticeBg
                                    )
                                    SmallInfoChip(
                                        text = "NeuTTS: ${if (mc.nativeTtsPresent) "已链接" else "未打包.so"}",
                                        containerColor = if (mc.nativeTtsPresent) SjOnlineSoft else SjNoticeBg
                                    )
                                    SmallInfoChip("可用 ${mc.availableSpaceMb} MB")
                                }
                                if (mc.isMeteredNetwork) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Default.Warning, null, tint = SjNoticeInk, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = "当前为移动/计费网络，下载大模型将消耗流量。",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SjNoticeInk
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ModelSourceType.entries.forEach { src ->
                                        FilterChip(
                                            selected = uiState.settings.preferredModelSource == src,
                                            onClick = { onSelectPreferredSource(src) },
                                            label = { Text(src.labelZh) }
                                        )
                                    }
                                }

                                OutlinedButton(
                                    onClick = onProbeSources,
                                    enabled = !mc.isProbing,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("probe_sources_button")
                                ) {
                                    Icon(Icons.Default.NetworkCheck, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (mc.isProbing) "检测中..." else "检测 HuggingFace / ModelScope 连通性")
                                }

                                if (mc.probes.isNotEmpty()) {
                                    mc.probes.forEach { (src, result) ->
                                        Text(
                                            text = "• ${src.labelZh}：${if (result.available) "可用 (${result.latencyMs} ms)" else "${result.errorKind.labelZh} — ${result.message}"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (result.available) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                                        )
                                    }
                                }

                                if (mc.statusBanner.isNotBlank()) {
                                    Surface(
                                        color = SjNoticeBg,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = mc.statusBanner,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SjNoticeInk,
                                            modifier = Modifier.padding(8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Category filter row
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { selectedCategory = null },
                                label = { Text("全部") }
                            )
                            ModelKind.entries.forEach { kind ->
                                FilterChip(
                                    selected = selectedCategory == kind,
                                    onClick = { selectedCategory = kind },
                                    label = { Text(kind.labelZh.substringBefore(" ")) }
                                )
                            }
                        }
                    }

                    items(filteredModels, key = { it.id }) { model ->
                        val installed = uiState.settings.installedModels[model.id]
                        val progress = mc.downloads[model.id]
                        val isActive = uiState.settings.activeAsrModelId == model.id ||
                            uiState.settings.activeTtsModelId == model.id ||
                            uiState.settings.activeVoiceId == model.id

                        ModelCardItem(
                            model = model,
                            preferredSource = uiState.settings.preferredModelSource,
                            installed = installed,
                            isActive = isActive,
                            progress = progress,
                            onRequestDownload = { src ->
                                licenseChecked = false
                                licenseDialogModel = model
                                licenseDialogSource = src
                                licenseDialogIsImport = false
                            },
                            onRequestImport = {
                                licenseChecked = false
                                licenseDialogModel = model
                                licenseDialogSource = null
                                licenseDialogIsImport = true
                            },
                            onPause = { onPauseDownload(model.id) },
                            onCancel = { onCancelDownload(model.id) },
                            onToggleEnabled = { installed?.let(onToggleModelEnabled) },
                            onSetActive = { onSelectActiveModel(model) },
                            onReVerify = { installed?.let { onReVerifyModel(model, it) } },
                            onTestVoice = { onTestVoiceModel(model) },
                            onRequestDelete = { pendingDeleteModel = model }
                        )
                    }
                }
            }
        }
    }

    licenseDialogModel?.let { model ->
        AlertDialog(
            onDismissRequest = { licenseDialogModel = null },
            title = { Text("下载/导入前请确认许可") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${model.displayName} (${model.version})", style = MaterialTheme.typography.titleMedium)
                    SmallInfoChip(model.license)
                    Text(model.licenseSummary, style = MaterialTheme.typography.bodySmall)
                    if (model.gated) {
                        Text(
                            text = "此模型为 gated 仓库：下载前须在 HuggingFace 官网同意条款并填入独立的 Access Token。",
                            style = MaterialTheme.typography.bodySmall,
                            color = SjNoticeInk
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = licenseChecked,
                            onCheckedChange = { licenseChecked = it },
                            modifier = Modifier.testTag("license_consent_checkbox")
                        )
                        Text("我已阅读并同意上述模型许可条款", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = licenseChecked,
                    colors = ButtonDefaults.buttonColors(containerColor = SjAccent),
                    onClick = {
                        val isImport = licenseDialogIsImport
                        val src = licenseDialogSource
                        licenseDialogModel = null
                        if (isImport) {
                            pendingImportModel = model
                            folderPicker.launch(null)
                        } else {
                            onConsentAndDownload(model, src)
                        }
                    },
                    modifier = Modifier.testTag("confirm_license_download")
                ) {
                    Text(if (licenseDialogIsImport) "同意并选择文件夹" else "同意并开始下载")
                }
            },
            dismissButton = {
                TextButton(onClick = { licenseDialogModel = null }) { Text("取消") }
            }
        )
    }

    pendingDeleteModel?.let { model ->
        AlertDialog(
            onDismissRequest = { pendingDeleteModel = null },
            title = { Text("确认删除模型？") },
            text = { Text("将删除「${model.displayName}」的本地私有文件并卸载内存句柄。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteModel(model.id)
                        pendingDeleteModel = null
                    },
                    modifier = Modifier.testTag("confirm_delete_model")
                ) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteModel = null }) { Text("取消") }
            }
        )
    }

    if (showTokenDialog) {
        HubTokenDialog(
            hasHfToken = uiState.hasHfToken,
            hasMsToken = uiState.hasMsToken,
            onSave = onSaveHubToken,
            onClear = onClearHubToken,
            onDismiss = { showTokenDialog = false }
        )
    }
}

@Composable
private fun ModelCardItem(
    model: ModelDescriptor,
    preferredSource: ModelSourceType,
    installed: InstalledModelRecord?,
    isActive: Boolean,
    progress: com.example.download.ModelDownloadProgress?,
    onRequestDownload: (ModelSourceType?) -> Unit,
    onRequestImport: () -> Unit,
    onPause: () -> Unit,
    onCancel: () -> Unit,
    onToggleEnabled: () -> Unit,
    onSetActive: () -> Unit,
    onReVerify: () -> Unit,
    onTestVoice: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val selectedManifestMissing = preferredSource != ModelSourceType.AUTO && model.manifestFor(preferredSource) == null

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, SjLine),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("model_card_${model.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(model.displayName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "v${model.version} · 约 ${model.estimatedSizeMb} MB · 内存约 ${model.estimatedMemoryMb} MB" +
                            if (model.estimatedLatencyMs > 0) " · 预计 ${model.estimatedLatencyMs}ms" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isActive) {
                    SmallInfoChip(
                        "使用中",
                        containerColor = SjOnlineSoft,
                        contentColor = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SmallInfoChip(model.modeLabelZh)
                SmallInfoChip(model.languages.joinToString("/"))
                SmallInfoChip(model.license.take(22))
            }

            Text(
                text = model.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val sourceText = buildString {
                append("已审核来源：")
                val hasHf = model.manifestFor(ModelSourceType.HUGGINGFACE) != null
                val hasMs = model.manifestFor(ModelSourceType.MODELSCOPE) != null
                when {
                    !hasHf && !hasMs -> append("无在线镜像（仅支持本地导入）")
                    hasHf && hasMs -> append("HuggingFace / ModelScope（独立哈希）")
                    hasHf -> append("仅 HuggingFace（ModelScope 无此模型）")
                    else -> append("仅 ModelScope（HuggingFace 无此模型）")
                }
            }
            Text(sourceText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            if (selectedManifestMissing) {
                Text(
                    text = "此来源（${preferredSource.labelZh}）没有该模型，不能假装镜像。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (progress != null && progress.phase in setOf(
                    DownloadPhase.CHECKING, DownloadPhase.DOWNLOADING, DownloadPhase.PAUSED, DownloadPhase.VERIFYING, DownloadPhase.FAILED
                )
            ) {
                val frac = if (progress.totalBytes > 0L) (progress.downloadedBytes.toFloat() / progress.totalBytes).coerceIn(0f, 1f) else 0f
                LinearProgressIndicator(
                    progress = { frac },
                    color = SjAccent,
                    modifier = Modifier.fillMaxWidth()
                )
                val dlMb = progress.downloadedBytes / (1024 * 1024)
                val totalMb = progress.totalBytes / (1024 * 1024)
                val speedKb = progress.speedBytesPerSec / 1024
                Text(
                    text = "${progress.phase.labelZh} · ${dlMb}/${totalMb} MB · ${speedKb} KB/s ${progress.errorMessage}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (progress.phase == DownloadPhase.FAILED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (progress.phase == DownloadPhase.DOWNLOADING) {
                        OutlinedButton(onClick = onPause) { Text("暂停") }
                    } else if (progress.phase == DownloadPhase.PAUSED || progress.phase == DownloadPhase.FAILED) {
                        Button(
                            onClick = { onRequestDownload(progress.source) },
                            colors = ButtonDefaults.buttonColors(containerColor = SjAccent)
                        ) { Text("继续/重试") }
                    }
                    progress.alternateSourceAvailable?.let { alt ->
                        OutlinedButton(onClick = { onRequestDownload(alt) }) {
                            Text("改用 ${alt.labelZh}")
                        }
                    }
                    TextButton(onClick = onCancel) { Text("取消") }
                }
            }

            if (installed != null) {
                Surface(
                    color = Color(0xFFFAF8F4),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "状态：${if (installed.enabled) "已启用" else "已禁用"} · 校验：${installed.verificationStatus.labelZh} · 来源：${installed.installedSource}",
                            style = MaterialTheme.typography.labelSmall
                        )
                        if (installed.verificationNote.isNotBlank()) {
                            Text(installed.verificationNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!isActive) {
                        Button(
                            onClick = onSetActive,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SjAccent)
                        ) { Text("启用切换") }
                    }
                    OutlinedButton(onClick = onToggleEnabled, shape = RoundedCornerShape(10.dp)) { Text(if (installed.enabled) "禁用" else "启用") }
                    OutlinedButton(onClick = onReVerify, shape = RoundedCornerShape(10.dp)) { Text("重校验") }
                    if (model.kind == ModelKind.TTS) {
                        OutlinedButton(onClick = onTestVoice, shape = RoundedCornerShape(10.dp)) { Text("试音") }
                    }
                    TextButton(onClick = onRequestDelete) {
                        Text("删除", color = MaterialTheme.colorScheme.error)
                    }
                }
            } else if (progress == null || progress.phase in setOf(DownloadPhase.IDLE, DownloadPhase.CANCELLED, DownloadPhase.FAILED)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (model.sources.isNotEmpty() && !selectedManifestMissing) {
                        Button(
                            onClick = { onRequestDownload(null) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SjAccent),
                            modifier = Modifier.testTag("download_model_${model.id}")
                        ) {
                            Text("下载")
                        }
                    }
                    OutlinedButton(
                        onClick = onRequestImport,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("import_model_${model.id}")
                    ) {
                        Icon(Icons.Default.FolderOpen, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("本地导入")
                    }
                }
            }
        }
    }
}

@Composable
private fun HubTokenDialog(
    hasHfToken: Boolean,
    hasMsToken: Boolean,
    onSave: (ModelSourceType, String, Boolean) -> Unit,
    onClear: (ModelSourceType) -> Unit,
    onDismiss: () -> Unit
) {
    var selected by remember { mutableStateOf(ModelSourceType.HUGGINGFACE) }
    var tokenInput by remember { mutableStateOf("") }
    var persist by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("独立 Hub Access Token") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "仅用于访问 gated 模型（例如 NeuTTS Mini 1）。与 OpenAI API Key 严格隔离，绝不跨平台发送。",
                    style = MaterialTheme.typography.bodySmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selected == ModelSourceType.HUGGINGFACE,
                        onClick = { selected = ModelSourceType.HUGGINGFACE },
                        label = { Text("HuggingFace" + if (hasHfToken) " ✓" else "") }
                    )
                    FilterChip(
                        selected = selected == ModelSourceType.MODELSCOPE,
                        onClick = { selected = ModelSourceType.MODELSCOPE },
                        label = { Text("ModelScope" + if (hasMsToken) " ✓" else "") }
                    )
                }
                OutlinedTextField(
                    value = tokenInput,
                    onValueChange = { tokenInput = it },
                    label = { Text("Access Token") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = persist, onCheckedChange = { persist = it })
                    Text("用 Keystore 加密保存（默认仅内存）", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = SjAccent),
                onClick = {
                    if (tokenInput.isNotBlank()) onSave(selected, tokenInput, persist)
                    onDismiss()
                }
            ) { Text("保存") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { onClear(selected); onDismiss() }) {
                    Text("清除", color = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = onDismiss) { Text("取消") }
            }
        }
    )
}
