package com.example.download

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.StatFs
import androidx.core.app.NotificationCompat
import androidx.documentfile.provider.DocumentFile
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.R
import com.example.data.SecureCredentialStore
import com.example.models.HuggingFaceAdapter
import com.example.models.InstalledModelRecord
import com.example.models.ModelCatalogValidator
import com.example.models.ModelDescriptor
import com.example.models.ModelPathSecurity
import com.example.models.ModelScopeAdapter
import com.example.models.ModelSourceType
import com.example.models.SourceManifest
import com.example.models.VerificationStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.RandomAccessFile
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

enum class DownloadPhase(val labelZh: String) {
    IDLE("未开始"),
    CHECKING("检查空间与清单"),
    DOWNLOADING("下载中"),
    PAUSED("已暂停"),
    VERIFYING("校验 SHA-256"),
    COMPLETED("已完成"),
    FAILED("下载失败"),
    CANCELLED("已取消")
}

data class ModelDownloadProgress(
    val modelId: String,
    val source: ModelSourceType,
    val phase: DownloadPhase,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val speedBytesPerSec: Long = 0L,
    val currentFile: String = "",
    val errorMessage: String = "",
    val alternateSourceAvailable: ModelSourceType? = null
)

/**
 * Shared progress bus so WorkManager background downloads stream real progress to the UI.
 */
object DownloadProgressRegistry {
    private val _states = MutableStateFlow<Map<String, ModelDownloadProgress>>(emptyMap())
    val states: StateFlow<Map<String, ModelDownloadProgress>> = _states.asStateFlow()
    private val activeFlags = ConcurrentHashMap<String, Boolean>()

    fun update(progress: ModelDownloadProgress) {
        _states.value = _states.value.toMutableMap().apply { put(progress.modelId, progress) }
    }

    fun requestPause(modelId: String) {
        activeFlags[modelId] = false
    }

    fun markActive(modelId: String) {
        activeFlags[modelId] = true
    }

    fun shouldContinue(modelId: String): Boolean = activeFlags[modelId] ?: true
}

/**
 * Checks disk space, metered connection, downloads verified HTTPS catalog files with
 * HTTP Range resume support, verifies SHA-256, and atomically moves staging -> active dir.
 */
class ModelDownloadManager(
    private val context: Context,
    private val credentialStore: SecureCredentialStore
) {
    private val hfAdapter = HuggingFaceAdapter()
    private val msAdapter = ModelScopeAdapter()
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun modelsRootDir(): File = File(context.filesDir, "models").apply { mkdirs() }
    fun stagingRootDir(): File = File(context.filesDir, "models_staging").apply { mkdirs() }

    fun availableStorageBytes(): Long = runCatching {
        val stat = StatFs(context.filesDir.absolutePath)
        stat.availableBytes
    }.getOrDefault(0L)

    fun isMeteredNetwork(): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }

    fun hasSufficientSpace(requiredBytes: Long): Boolean {
        val safetyMargin = 64L * 1024L * 1024L // 64 MB cushion
        return availableStorageBytes() >= requiredBytes + safetyMargin
    }

    fun enqueueDownload(model: ModelDescriptor, source: ModelSourceType) {
        DownloadProgressRegistry.markActive(model.id)
        val input = Data.Builder()
            .putString(ModelDownloadWorker.KEY_MODEL_ID, model.id)
            .putString(ModelDownloadWorker.KEY_SOURCE, source.wireName)
            .build()
        val req = OneTimeWorkRequestBuilder<ModelDownloadWorker>()
            .setInputData(input)
            .addTag("model_download_${model.id}")
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            "download_${model.id}",
            ExistingWorkPolicy.REPLACE,
            req
        )
    }

    fun pauseDownload(modelId: String) {
        DownloadProgressRegistry.requestPause(modelId)
        WorkManager.getInstance(context).cancelUniqueWork("download_$modelId")
        val existing = DownloadProgressRegistry.states.value[modelId]
        if (existing != null) {
            DownloadProgressRegistry.update(existing.copy(phase = DownloadPhase.PAUSED, speedBytesPerSec = 0L))
        }
    }

    fun cancelAndClean(modelId: String) {
        DownloadProgressRegistry.requestPause(modelId)
        WorkManager.getInstance(context).cancelUniqueWork("download_$modelId")
        runCatching {
            val staging = ModelPathSecurity.resolveSafeChild(stagingRootDir(), modelId)
            staging.deleteRecursively()
        }
        val existing = DownloadProgressRegistry.states.value[modelId]
        if (existing != null) {
            DownloadProgressRegistry.update(existing.copy(phase = DownloadPhase.CANCELLED, downloadedBytes = 0L, speedBytesPerSec = 0L))
        }
    }

    suspend fun performDownload(
        model: ModelDescriptor,
        source: ModelSourceType,
        onProgress: (ModelDownloadProgress) -> Unit
    ): Result<InstalledModelRecord> = withContext(Dispatchers.IO) {
        val manifest = model.manifestFor(source)
            ?: return@withContext Result.failure(IllegalArgumentException("此来源（${source.labelZh}）没有该模型"))

        if (manifest.isFloatingBranch) {
            return@withContext Result.failure(IllegalArgumentException("拒绝下载：来源使用了浮动分支 (${manifest.revision})"))
        }

        val estimatedTotal = manifest.files.sumOf { it.sizeBytes }.coerceAtLeast(model.estimatedSizeMb * 1024L * 1024L)
        onProgress(
            ModelDownloadProgress(
                modelId = model.id,
                source = source,
                phase = DownloadPhase.CHECKING,
                totalBytes = estimatedTotal
            )
        )

        if (!hasSufficientSpace(estimatedTotal)) {
            val availMb = availableStorageBytes() / (1024 * 1024)
            return@withContext Result.failure(IOException("设备剩余空间不足（当前可用约 ${availMb} MB）"))
        }

        val adapter = when (source) {
            ModelSourceType.HUGGINGFACE -> hfAdapter
            ModelSourceType.MODELSCOPE -> msAdapter
            ModelSourceType.AUTO -> return@withContext Result.failure(IllegalArgumentException("下载前必须确定具体来源"))
        }

        // Hub token is strictly scoped to its own platform and NEVER sent cross-platform or placed in URLs
        val hubToken = credentialStore.getHubToken(source)
        val stagingDir = ModelPathSecurity.resolveSafeChild(stagingRootDir(), model.id).apply { mkdirs() }
        var totalDownloadedSoFar = 0L

        try {
            DownloadProgressRegistry.markActive(model.id)
            for (entry in manifest.files) {
                if (!DownloadProgressRegistry.shouldContinue(model.id)) {
                    onProgress(
                        ModelDownloadProgress(
                            modelId = model.id,
                            source = source,
                            phase = DownloadPhase.PAUSED,
                            downloadedBytes = totalDownloadedSoFar,
                            totalBytes = estimatedTotal,
                            currentFile = entry.path
                        )
                    )
                    return@withContext Result.failure(CancellationException("下载已暂停"))
                }

                val targetFile = ModelPathSecurity.resolveSafeChild(stagingDir, entry.path)
                targetFile.parentFile?.mkdirs()
                val partialFile = File(targetFile.parentFile, "${targetFile.name}.part")
                var existingBytes = if (partialFile.exists()) partialFile.length() else 0L

                val url = adapter.buildDownloadUrl(manifest.repo, manifest.revision, entry.path)
                val reqBuilder = Request.Builder()
                    .url(url)
                    .header("User-Agent", "ShengJianAndroid/0.1")
                if (hubToken.isNotBlank()) {
                    reqBuilder.header("Authorization", "Bearer $hubToken")
                }
                if (existingBytes > 0L) {
                    reqBuilder.header("Range", "bytes=$existingBytes-")
                }

                client.newCall(reqBuilder.build()).execute().use { response ->
                    when {
                        response.code == 416 -> {
                            // Verify local .part actually matches expected size before assuming complete
                            if (entry.sizeBytes > 0L && partialFile.length() != entry.sizeBytes) {
                                partialFile.delete()
                                throw IOException("HTTP 416：本地分片大小异常，已清理，请重试下载 ${entry.path}")
                            }
                        }
                        response.code == 401 || response.code == 403 -> {
                            throw IOException("HTTP ${response.code}：此模型可能需要登录或同意 gated 许可，请在模型中心填写 ${source.labelZh} Access Token")
                        }
                        response.code == 404 -> {
                            throw IOException("HTTP 404：未找到指定 revision (${manifest.revision}) 下的文件 ${entry.path}")
                        }
                        !response.isSuccessful -> {
                            throw IOException("下载失败：HTTP ${response.code}")
                        }
                        else -> {
                            val appendMode = response.code == 206 && existingBytes > 0L
                            if (!appendMode) {
                                existingBytes = 0L
                            }
                            val body = response.body ?: throw IOException("下载响应为空")
                            val contentLen = body.contentLength().coerceAtLeast(0L)
                            val effectiveTotal = maxOf(estimatedTotal, totalDownloadedSoFar + existingBytes + contentLen)

                            var lastTickMs = System.currentTimeMillis()
                            var bytesSinceTick = 0L
                            val buf = ByteArray(32 * 1024)

                            RandomAccessFile(partialFile, "rw").use { raf ->
                                if (appendMode) {
                                    raf.seek(existingBytes)
                                } else {
                                    raf.setLength(0L)
                                }
                                body.byteStream().use { input ->
                                    while (true) {
                                        if (!DownloadProgressRegistry.shouldContinue(model.id)) {
                                            throw CancellationException("下载已暂停")
                                        }
                                        val read = input.read(buf)
                                        if (read == -1) break
                                        raf.write(buf, 0, read)
                                        existingBytes += read
                                        bytesSinceTick += read
                                        val now = System.currentTimeMillis()
                                        if (now - lastTickMs >= 250L) {
                                            val speed = bytesSinceTick * 1000L / (now - lastTickMs).coerceAtLeast(1L)
                                            lastTickMs = now
                                            bytesSinceTick = 0L
                                            onProgress(
                                                ModelDownloadProgress(
                                                    modelId = model.id,
                                                    source = source,
                                                    phase = DownloadPhase.DOWNLOADING,
                                                    downloadedBytes = totalDownloadedSoFar + existingBytes,
                                                    totalBytes = effectiveTotal,
                                                    speedBytesPerSec = speed,
                                                    currentFile = entry.path
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (partialFile.exists()) {
                    if (targetFile.exists()) targetFile.delete()
                    if (!partialFile.renameTo(targetFile)) {
                        partialFile.copyTo(targetFile, overwrite = true)
                        partialFile.delete()
                    }
                }
                totalDownloadedSoFar += targetFile.length()
            }

            // SHA-256 verification step
            onProgress(
                ModelDownloadProgress(
                    modelId = model.id,
                    source = source,
                    phase = DownloadPhase.VERIFYING,
                    downloadedBytes = totalDownloadedSoFar,
                    totalBytes = totalDownloadedSoFar
                )
            )
            val (status, note) = verifyDirectoryAgainstManifest(stagingDir, manifest)
            if (status == VerificationStatus.FAILED) {
                return@withContext Result.failure(IOException(note))
            }

            // Atomic staging -> active swap
            val finalDir = ModelPathSecurity.resolveSafeChild(modelsRootDir(), model.id)
            val backupDir = ModelPathSecurity.resolveSafeChild(stagingRootDir(), "${model.id}.bak")
            backupDir.deleteRecursively()
            if (finalDir.exists() && !finalDir.renameTo(backupDir)) {
                throw IOException("无法备份旧模型目录")
            }
            if (!stagingDir.renameTo(finalDir)) {
                if (backupDir.exists()) backupDir.renameTo(finalDir)
                throw IOException("原子切换模型目录失败")
            }
            backupDir.deleteRecursively()

            val record = InstalledModelRecord(
                modelId = model.id,
                localDirPath = finalDir.absolutePath,
                installedSource = source.wireName,
                installedRevision = manifest.revision,
                installedAtEpochMs = System.currentTimeMillis(),
                totalBytes = computeDirBytes(finalDir),
                enabled = true,
                verificationStatus = status,
                verificationNote = note,
                verifiedLanguages = emptyList(),
                verifiedVoices = emptyList(),
                runtimeVerified = false
            )
            onProgress(
                ModelDownloadProgress(
                    modelId = model.id,
                    source = source,
                    phase = DownloadPhase.COMPLETED,
                    downloadedBytes = record.totalBytes,
                    totalBytes = record.totalBytes
                )
            )
            Result.success(record)
        } catch (ce: CancellationException) {
            // Preserve .part files so user can safely resume later
            throw ce
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun verifyDirectoryAgainstManifest(
        dir: File,
        manifest: SourceManifest?
    ): Pair<VerificationStatus, String> {
        if (!dir.exists() || !dir.isDirectory) {
            return VerificationStatus.FAILED to "模型目录不存在"
        }
        if (manifest == null) {
            return VerificationStatus.UNVERIFIED to "本地导入模型（未匹配远端清单哈希）"
        }
        var allPinned = true
        for (entry in manifest.files) {
            val file = try {
                ModelPathSecurity.resolveSafeChild(dir, entry.path)
            } catch (e: Exception) {
                return VerificationStatus.FAILED to "文件路径非法：${entry.path}"
            }
            if (!file.exists() || file.length() == 0L) {
                return VerificationStatus.FAILED to "缺少文件或文件为空：${entry.path}"
            }
            if (entry.hasValidPinnedHash) {
                val actual = ModelPathSecurity.sha256Hex(file)
                if (!actual.equals(entry.sha256, ignoreCase = true)) {
                    return VerificationStatus.FAILED to "SHA-256 校验失败：${entry.path}"
                }
            } else {
                allPinned = false
            }
        }
        return if (allPinned && manifest.revisionPinned) {
            VerificationStatus.VERIFIED to "全部文件 SHA-256 校验通过"
        } else {
            VerificationStatus.PENDING_HASH_PIN to "文件结构完整，但清单尚未锁定官方 SHA-256，暂标记为待固定校验值"
        }
    }

    /**
     * Imports a user-selected local folder via Android SAF DocumentTree into app-private storage.
     * Requires zero broad storage permissions.
     */
    suspend fun importLocalFolder(
        model: ModelDescriptor,
        treeUri: Uri
    ): Result<InstalledModelRecord> = withContext(Dispatchers.IO) {
        val tree = DocumentFile.fromTreeUri(context, treeUri)
            ?: return@withContext Result.failure(IllegalArgumentException("无法读取所选文件夹"))
        val stagingDir = ModelPathSecurity.resolveSafeChild(stagingRootDir(), "${model.id}_import")
        stagingDir.deleteRecursively()
        stagingDir.mkdirs()

        try {
            var copiedBytes = 0L
            fun copyRecursive(doc: DocumentFile, relativePrefix: String) {
                val name = doc.name ?: return
                val rel = if (relativePrefix.isEmpty()) name else "$relativePrefix/$name"
                if (!ModelPathSecurity.isSafeRelativePath(rel)) return
                if (doc.isDirectory) {
                    doc.listFiles().forEach { child -> copyRecursive(child, rel) }
                } else if (doc.isFile) {
                    val dest = ModelPathSecurity.resolveSafeChild(stagingDir, rel)
                    dest.parentFile?.mkdirs()
                    context.contentResolver.openInputStream(doc.uri)?.use { input ->
                        FileOutputStream(dest).use { out ->
                            copiedBytes += input.copyTo(out)
                        }
                    }
                }
            }
            tree.listFiles().forEach { child -> copyRecursive(child, "") }

            if (copiedBytes == 0L) {
                stagingDir.deleteRecursively()
                return@withContext Result.failure(IOException("所选文件夹为空或无法读取文件"))
            }

            val finalDir = ModelPathSecurity.resolveSafeChild(modelsRootDir(), model.id)
            val backupDir = ModelPathSecurity.resolveSafeChild(stagingRootDir(), "${model.id}_import.bak")
            backupDir.deleteRecursively()
            if (finalDir.exists() && !finalDir.renameTo(backupDir)) {
                throw IOException("无法备份原有模型目录，已中止覆盖")
            }
            if (!stagingDir.renameTo(finalDir)) {
                if (backupDir.exists()) backupDir.renameTo(finalDir)
                throw IOException("无法将导入文件移入应用私有目录，已恢复原有模型")
            }
            backupDir.deleteRecursively()

            val record = InstalledModelRecord(
                modelId = model.id,
                localDirPath = finalDir.absolutePath,
                installedSource = "local_import",
                installedRevision = model.version,
                installedAtEpochMs = System.currentTimeMillis(),
                totalBytes = copiedBytes,
                enabled = true,
                verificationStatus = VerificationStatus.UNVERIFIED,
                verificationNote = "已从本地文件夹导入；需在设备上通过原生 runtime 实测后才会标记为已验证。",
                verifiedLanguages = emptyList(),
                verifiedVoices = emptyList(),
                runtimeVerified = false
            )
            Result.success(record)
        } catch (e: Exception) {
            stagingDir.deleteRecursively()
            Result.failure(e)
        }
    }

    fun deleteInstalledModelFiles(modelId: String): Boolean = runCatching {
        val dir = ModelPathSecurity.resolveSafeChild(modelsRootDir(), modelId)
        val staging = ModelPathSecurity.resolveSafeChild(stagingRootDir(), modelId)
        staging.deleteRecursively()
        if (dir.exists()) dir.deleteRecursively() else true
    }.getOrDefault(false)

    private fun computeDirBytes(dir: File): Long =
        dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
}

/**
 * WorkManager worker executing large HTTPS model downloads off the main thread.
 */
class ModelDownloadWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val modelId = inputData.getString(KEY_MODEL_ID) ?: return Result.failure()
        val sourceWire = inputData.getString(KEY_SOURCE) ?: return Result.failure()
        val source = ModelSourceType.fromWire(sourceWire)

        val app = applicationContext as? com.example.ShengJianApp ?: return Result.failure()
        val model = app.container.catalog.firstOrNull { it.id == modelId } ?: return Result.failure()

        runCatching {
            setForeground(createForegroundInfo(model.displayName, 0))
        }

        val outcome = app.container.downloadManager.performDownload(model, source) { progress ->
            DownloadProgressRegistry.update(progress)
        }
        return outcome.fold(
            onSuccess = { record ->
                app.container.preferences.upsertInstalledModel(record)
                Result.success()
            },
            onFailure = { err ->
                if (err !is CancellationException) {
                    val alt = com.example.models.SourceSelectionResolver.alternateVerifiedSource(model, source)
                    DownloadProgressRegistry.update(
                        ModelDownloadProgress(
                            modelId = modelId,
                            source = source,
                            phase = DownloadPhase.FAILED,
                            errorMessage = err.message ?: "下载失败",
                            alternateSourceAvailable = alt
                        )
                    )
                }
                Result.failure()
            }
        )
    }

    private fun createForegroundInfo(modelName: String, percent: Int): ForegroundInfo {
        val channelId = "model_downloads"
        val nm = applicationContext.getSystemService(NotificationManager::class.java)
        if (nm?.getNotificationChannel(channelId) == null) {
            nm?.createNotificationChannel(
                NotificationChannel(channelId, "模型下载", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setContentTitle("声间 · 正在下载模型")
            .setContentText(modelName)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setProgress(100, percent, percent == 0)
            .setOngoing(true)
            .build()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(1001, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(1001, notification)
        }
    }

    companion object {
        const val KEY_MODEL_ID = "model_id"
        const val KEY_SOURCE = "source"
    }
}
