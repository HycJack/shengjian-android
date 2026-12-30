package com.example.models

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.URLEncoder
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException

enum class ProbeErrorKind(val labelZh: String) {
    NONE("正常"),
    DNS("DNS 解析失败"),
    TLS("TLS 证书/握手失败"),
    TIMEOUT("连接超时"),
    HTTP("HTTP 错误"),
    NETWORK("网络异常")
}

data class ProbeResult(
    val source: ModelSourceType,
    val available: Boolean,
    val latencyMs: Long?,
    val httpCode: Int? = null,
    val errorKind: ProbeErrorKind = ProbeErrorKind.NONE,
    val message: String = "",
    val checkedAtMs: Long = System.currentTimeMillis()
)

interface ModelSourceAdapter {
    val sourceType: ModelSourceType
    val probeEndpointUrl: String
    fun buildDownloadUrl(repo: String, revision: String, filePath: String): String
    suspend fun probeHealth(client: OkHttpClient): ProbeResult
}

private fun encodePathSegments(path: String): String =
    path.split('/').joinToString("/") { segment ->
        URLEncoder.encode(segment, "UTF-8").replace("+", "%20")
    }

private suspend fun executeHealthProbe(
    client: OkHttpClient,
    sourceType: ModelSourceType,
    endpointUrl: String
): ProbeResult = withContext(Dispatchers.IO) {
    val probeClient = client.newBuilder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    // Strictly send NO tokens, NO API keys, NO device identifiers, NO user text
    val request = Request.Builder()
        .url(endpointUrl)
        .header("Accept", "application/json")
        .header("User-Agent", "ShengJianAndroid/0.1")
        .get()
        .build()

    val startMs = System.currentTimeMillis()
    try {
        probeClient.newCall(request).execute().use { response ->
            val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(0L)
            if (response.isSuccessful) {
                ProbeResult(
                    source = sourceType,
                    available = true,
                    latencyMs = elapsed,
                    httpCode = response.code,
                    errorKind = ProbeErrorKind.NONE,
                    message = "可用 (${elapsed} ms, HTTP ${response.code})"
                )
            } else {
                ProbeResult(
                    source = sourceType,
                    available = false,
                    latencyMs = elapsed,
                    httpCode = response.code,
                    errorKind = ProbeErrorKind.HTTP,
                    message = "HTTP ${response.code}"
                )
            }
        }
    } catch (e: UnknownHostException) {
        ProbeResult(
            source = sourceType,
            available = false,
            latencyMs = null,
            errorKind = ProbeErrorKind.DNS,
            message = "DNS 解析失败"
        )
    } catch (e: SSLException) {
        ProbeResult(
            source = sourceType,
            available = false,
            latencyMs = null,
            errorKind = ProbeErrorKind.TLS,
            message = "TLS 握手失败: ${e.javaClass.simpleName}"
        )
    } catch (e: SocketTimeoutException) {
        ProbeResult(
            source = sourceType,
            available = false,
            latencyMs = null,
            errorKind = ProbeErrorKind.TIMEOUT,
            message = "连接超时"
        )
    } catch (e: IOException) {
        ProbeResult(
            source = sourceType,
            available = false,
            latencyMs = null,
            errorKind = ProbeErrorKind.NETWORK,
            message = e.message?.take(80) ?: "网络异常"
        )
    }
}

class HuggingFaceAdapter(
    private val baseHost: String = "https://huggingface.co"
) : ModelSourceAdapter {
    override val sourceType: ModelSourceType = ModelSourceType.HUGGINGFACE
    override val probeEndpointUrl: String = "$baseHost/api/models?limit=1"

    override fun buildDownloadUrl(repo: String, revision: String, filePath: String): String {
        require(baseHost.startsWith("https://")) { "HuggingFace 下载必须使用 HTTPS" }
        require(ModelPathSecurity.isSafeRelativePath(filePath)) { "文件路径不安全" }
        require(revision.isNotBlank() && !revision.equals("main", true) && !revision.equals("master", true)) {
            "HuggingFace 下载必须使用固定 revision"
        }
        val encodedRev = URLEncoder.encode(revision, "UTF-8").replace("+", "%20")
        val encodedPath = encodePathSegments(filePath)
        return "$baseHost/$repo/resolve/$encodedRev/$encodedPath?download=true"
    }

    override suspend fun probeHealth(client: OkHttpClient): ProbeResult =
        executeHealthProbe(client, sourceType, probeEndpointUrl)
}

class ModelScopeAdapter(
    private val baseHost: String = "https://www.modelscope.cn"
) : ModelSourceAdapter {
    override val sourceType: ModelSourceType = ModelSourceType.MODELSCOPE
    override val probeEndpointUrl: String = "$baseHost/api/v1/models?PageSize=1&PageNumber=1"

    override fun buildDownloadUrl(repo: String, revision: String, filePath: String): String {
        require(baseHost.startsWith("https://")) { "ModelScope 下载必须使用 HTTPS" }
        require(ModelPathSecurity.isSafeRelativePath(filePath)) { "文件路径不安全" }
        require(revision.isNotBlank() && !revision.equals("main", true) && !revision.equals("master", true)) {
            "ModelScope 下载必须使用固定 revision"
        }
        val encodedRev = URLEncoder.encode(revision, "UTF-8").replace("+", "%20")
        val encodedPath = encodePathSegments(filePath)
        return "$baseHost/models/$repo/resolve/$encodedRev/$encodedPath"
    }

    override suspend fun probeHealth(client: OkHttpClient): ProbeResult =
        executeHealthProbe(client, sourceType, probeEndpointUrl)
}

sealed interface SourceSelectionDecision {
    data class Selected(val source: ModelSourceType, val reason: String) : SourceSelectionDecision
    data class Unavailable(val reason: String) : SourceSelectionDecision
}

object SourceSelectionResolver {
    fun resolve(
        model: ModelDescriptor,
        preferred: ModelSourceType,
        probes: Map<ModelSourceType, ProbeResult>
    ): SourceSelectionDecision {
        val hfManifest = model.manifestFor(ModelSourceType.HUGGINGFACE)
        val msManifest = model.manifestFor(ModelSourceType.MODELSCOPE)

        return when (preferred) {
            ModelSourceType.HUGGINGFACE -> {
                if (hfManifest == null) {
                    SourceSelectionDecision.Unavailable("此来源（HuggingFace）没有该模型")
                } else {
                    SourceSelectionDecision.Selected(ModelSourceType.HUGGINGFACE, "已手动选择 HuggingFace")
                }
            }
            ModelSourceType.MODELSCOPE -> {
                if (msManifest == null) {
                    SourceSelectionDecision.Unavailable("此来源（ModelScope）没有该模型")
                } else {
                    SourceSelectionDecision.Selected(ModelSourceType.MODELSCOPE, "已手动选择 ModelScope")
                }
            }
            ModelSourceType.AUTO -> {
                val availableSources = buildList {
                    if (hfManifest != null) add(ModelSourceType.HUGGINGFACE)
                    if (msManifest != null) add(ModelSourceType.MODELSCOPE)
                }
                if (availableSources.isEmpty()) {
                    return SourceSelectionDecision.Unavailable("该模型暂无审核过的在线来源，可尝试本地文件夹导入")
                }
                val healthy = availableSources
                    .mapNotNull { src -> probes[src]?.takeIf { it.available }?.let { src to it } }
                    .sortedBy { it.second.latencyMs ?: Long.MAX_VALUE }

                when {
                    healthy.isNotEmpty() -> {
                        val (bestSrc, probe) = healthy.first()
                        val latencyText = probe.latencyMs?.let { "${it} ms" } ?: "可用"
                        SourceSelectionDecision.Selected(
                            source = bestSrc,
                            reason = "自动选择较健康的来源：${bestSrc.labelZh}（$latencyText）"
                        )
                    }
                    probes.isEmpty() -> {
                        val fallback = availableSources.first()
                        SourceSelectionDecision.Selected(
                            source = fallback,
                            reason = "尚未探测连通性，默认候选：${fallback.labelZh}"
                        )
                    }
                    else -> {
                        val details = availableSources.joinToString("；") { src ->
                            val p = probes[src]
                            "${src.labelZh}: ${p?.message ?: "未检测"}"
                        }
                        SourceSelectionDecision.Unavailable("所有已审核来源均不可用（$details）")
                    }
                }
            }
        }
    }

    fun alternateVerifiedSource(
        model: ModelDescriptor,
        failedSource: ModelSourceType
    ): ModelSourceType? {
        val other = when (failedSource) {
            ModelSourceType.HUGGINGFACE -> ModelSourceType.MODELSCOPE
            ModelSourceType.MODELSCOPE -> ModelSourceType.HUGGINGFACE
            ModelSourceType.AUTO -> return null
        }
        return if (model.manifestFor(other) != null) other else null
    }
}
