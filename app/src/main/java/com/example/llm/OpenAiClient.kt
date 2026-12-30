package com.example.llm

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException
import kotlin.coroutines.resume

data class NormalizedOpenAiEndpoints(
    val chatCompletionsUrl: String,
    val modelsUrl: String,
    val isLanHttp: Boolean,
    val warnings: List<String> = emptyList()
)

sealed interface UrlValidationResult {
    data class Valid(val endpoints: NormalizedOpenAiEndpoints) : UrlValidationResult
    data class Invalid(val error: String) : UrlValidationResult
}

object OpenAiConfigValidator {
    fun validateAndNormalize(
        rawBaseUrl: String,
        allowLanHttp: Boolean
    ): UrlValidationResult {
        val trimmed = rawBaseUrl.trim()
        if (trimmed.isBlank()) {
            return UrlValidationResult.Invalid("请先填写 OpenAI 兼容接口的 Base URL")
        }
        val parsed = trimmed.toHttpUrlOrNull()
            ?: return UrlValidationResult.Invalid("Base URL 格式无效，请以 https:// 开头")

        val warnings = mutableListOf<String>()
        val host = parsed.host
        val isLoopback = host == "127.0.0.1" || host.equals("localhost", ignoreCase = true) || host == "::1"
        val isPrivateLan = isPrivateIpv4(host)

        if (isLoopback) {
            warnings += "注意：手机上的 127.0.0.1 指向手机自身，而非你的 Mac；连接局域网 Ollama 请使用 Mac 的局域网 IP（例如 192.168.x.x）。"
        }

        val isHttp = parsed.scheme.equals("http", ignoreCase = true)
        if (isHttp) {
            if (!isPrivateLan && !isLoopback) {
                return UrlValidationResult.Invalid("公网 OpenAI 兼容接口必须使用 HTTPS。仅局域网地址在显式开启后才允许 HTTP。")
            }
            if (!allowLanHttp) {
                return UrlValidationResult.Invalid("检测到 HTTP 局域网地址。如需连接局域网 Ollama，请先开启「允许局域网 HTTP」并确认风险提示。")
            }
            warnings += "当前通过明文 HTTP 访问局域网地址，对话文字在局域网内不经 TLS 加密。"
        } else if (!parsed.scheme.equals("https", ignoreCase = true)) {
            return UrlValidationResult.Invalid("不支持的协议：${parsed.scheme}，仅支持 https://（或已授权的局域网 http://）。")
        }

        if (parsed.queryParameterNames.any {
                it.equals("api_key", true) || it.equals("key", true) || it.equals("token", true)
            }
        ) {
            return UrlValidationResult.Invalid("禁止将 API Key 放入 URL 查询参数中，请填写到 API Key 输入框。")
        }

        val path = parsed.encodedPath.trimEnd('/')
        val chatPath: String
        val modelsPath: String

        when {
            path.endsWith("/chat/completions") -> {
                chatPath = path
                modelsPath = path.removeSuffix("/chat/completions") + "/models"
            }
            path.endsWith("/models") -> {
                modelsPath = path
                chatPath = path.removeSuffix("/models") + "/chat/completions"
            }
            path.isEmpty() -> {
                chatPath = "/v1/chat/completions"
                modelsPath = "/v1/models"
            }
            else -> {
                chatPath = "$path/chat/completions"
                modelsPath = "$path/models"
            }
        }

        val chatUrl = parsed.newBuilder().encodedPath(chatPath).build().toString()
        val modelsUrl = parsed.newBuilder().encodedPath(modelsPath).build().toString()

        return UrlValidationResult.Valid(
            NormalizedOpenAiEndpoints(
                chatCompletionsUrl = chatUrl,
                modelsUrl = modelsUrl,
                isLanHttp = isHttp,
                warnings = warnings
            )
        )
    }

    internal fun isPrivateIpv4(host: String): Boolean {
        val parts = host.split('.')
        if (parts.size != 4) return false
        val nums = parts.map { it.toIntOrNull() ?: return false }
        if (nums.any { it !in 0..255 }) return false
        return nums[0] == 10 ||
            (nums[0] == 192 && nums[1] == 168) ||
            (nums[0] == 172 && nums[1] in 16..31)
    }

    fun formatHttpError(code: Int, bodySnippet: String = ""): String {
        val label = when (code) {
            401 -> "401 鉴权失败：请检查 API Key 是否有效"
            403 -> "403 拒绝访问：当前 Key 无权限或触发策略限制"
            404 -> "404 接口不存在：请核对 Base URL 路径与模型名"
            429 -> "429 请求过于频繁或额度不足，请稍后重试"
            in 500..599 -> "HTTP $code 服务端错误，请稍后重试"
            else -> "HTTP $code 请求失败"
        }
        val cleanSnippet = bodySnippet.replace(Regex("""sk-[A-Za-z0-9_-]{8,}"""), "[REDACTED]")
            .trim()
            .take(120)
        return if (cleanSnippet.isNotEmpty()) "$label（$cleanSnippet）" else label
    }
}

sealed interface SseEvent {
    data class ContentDelta(val text: String) : SseEvent
    data object Done : SseEvent
    data class Error(val message: String) : SseEvent
    data object Ignored : SseEvent
}

/**
 * Streaming SSE parser reading raw bytes to safely handle multi-byte UTF-8 sequences split
 * across TCP chunks, multi-line `data:` fields, `[DONE]`, empty chunks, unknown events,
 * and strict stripping of reasoning/thinking fields.
 */
object SseParser {
    fun readEvents(
        inputStream: InputStream,
        onEvent: (SseEvent) -> Boolean
    ) {
        val lineBytes = ByteArrayOutputStream()
        val dataBuffer = StringBuilder()

        fun flushEvent(): Boolean {
            if (dataBuffer.isEmpty()) return true
            val payload = dataBuffer.toString().trim()
            dataBuffer.setLength(0)
            val event = parseDataPayload(payload)
            return onEvent(event)
        }

        val buf = ByteArray(1024)
        var skipLf = false
        while (true) {
            val read = inputStream.read(buf)
            if (read == -1) break
            for (i in 0 until read) {
                val b = buf[i]
                if (skipLf) {
                    skipLf = false
                    if (b == '\n'.code.toByte()) continue
                }
                if (b == '\n'.code.toByte() || b == '\r'.code.toByte()) {
                    if (b == '\r'.code.toByte()) skipLf = true
                    val line = lineBytes.toByteArray().toString(Charsets.UTF_8)
                    lineBytes.reset()
                    if (line.isEmpty()) {
                        if (!flushEvent()) return
                    } else if (line.startsWith(":")) {
                        // SSE comment heartbeat
                    } else if (line.startsWith("data:")) {
                        val content = line.removePrefix("data:").let {
                            if (it.startsWith(" ")) it.substring(1) else it
                        }
                        if (dataBuffer.isNotEmpty()) dataBuffer.append('\n')
                        dataBuffer.append(content)
                    }
                    // Ignore event:, id:, retry: and unknown fields
                } else {
                    lineBytes.write(b.toInt())
                }
            }
        }
        if (lineBytes.size() > 0) {
            val line = lineBytes.toByteArray().toString(Charsets.UTF_8)
            if (line.startsWith("data:")) {
                val content = line.removePrefix("data:").let {
                    if (it.startsWith(" ")) it.substring(1) else it
                }
                if (dataBuffer.isNotEmpty()) dataBuffer.append('\n')
                dataBuffer.append(content)
            }
        }
        flushEvent()
    }

    fun parseDataPayload(payload: String): SseEvent {
        if (payload.isEmpty()) return SseEvent.Ignored
        if (payload == "[DONE]") return SseEvent.Done
        return try {
            val root = JSONObject(payload)
            if (root.has("error")) {
                val errObj = root.optJSONObject("error")
                val msg = errObj?.optString("message")?.takeIf { it.isNotBlank() }
                    ?: root.optString("error").take(120)
                return SseEvent.Error("流式响应错误：$msg")
            }
            val choices = root.optJSONArray("choices") ?: return SseEvent.Ignored
            if (choices.length() == 0) return SseEvent.Ignored
            val choice = choices.getJSONObject(0)
            val delta = choice.optJSONObject("delta") ?: choice.optJSONObject("message")
                ?: return SseEvent.Ignored

            // Strictly IGNORE reasoning_content, reasoning, thinking fields!
            val content = if (delta.has("content") && !delta.isNull("content")) {
                delta.optString("content", "")
            } else {
                ""
            }
            if (content.isEmpty()) SseEvent.Ignored else SseEvent.ContentDelta(content)
        } catch (_: Exception) {
            SseEvent.Error("流式响应 JSON 解析失败")
        }
    }

    fun parseNonStreamingJson(jsonString: String): Result<String> = runCatching {
        val root = JSONObject(jsonString)
        if (root.has("error")) {
            val errObj = root.optJSONObject("error")
            val msg = errObj?.optString("message")?.takeIf { it.isNotBlank() }
                ?: root.optString("error")
            throw IOException("接口返回错误：$msg")
        }
        val choices = root.optJSONArray("choices")
            ?: throw IOException("响应缺少 choices 字段")
        if (choices.length() == 0) throw IOException("响应 choices 为空")
        val msg = choices.getJSONObject(0).optJSONObject("message")
            ?: throw IOException("响应缺少 message 字段")
        val content = if (msg.has("content") && !msg.isNull("content")) {
            msg.optString("content", "")
        } else {
            ""
        }
        if (content.isEmpty()) throw IOException("模型返回内容为空")
        content
    }
}

data class ChatTurnMessage(
    val role: String,
    val content: String
)

class OpenAiClient(
    private val baseClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun fetchModels(
        baseUrl: String,
        apiKey: String,
        allowLanHttp: Boolean
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        val endpoints = when (val v = OpenAiConfigValidator.validateAndNormalize(baseUrl, allowLanHttp)) {
            is UrlValidationResult.Invalid -> return@withContext Result.failure(IllegalArgumentException(v.error))
            is UrlValidationResult.Valid -> v.endpoints
        }

        val reqBuilder = Request.Builder()
            .url(endpoints.modelsUrl)
            .header("Accept", "application/json")
            .get()
        if (apiKey.isNotBlank()) {
            reqBuilder.header("Authorization", "Bearer ${apiKey.trim()}")
        }

        val call = baseClient.newCall(reqBuilder.build())
        try {
            val response = executeCancellable(call)
            response.use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IOException(OpenAiConfigValidator.formatHttpError(resp.code, body)))
                }
                val ids = parseModelsJson(body)
                if (ids.isEmpty()) {
                    Result.failure(IOException("模型列表为空，仍可手动填写模型名"))
                } else {
                    Result.success(ids)
                }
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IOException(classifyNetworkError(e)))
        }
    }

    suspend fun testConnection(
        baseUrl: String,
        apiKey: String,
        model: String,
        allowLanHttp: Boolean
    ): Result<String> {
        if (model.isBlank()) {
            return fetchModels(baseUrl, apiKey, allowLanHttp).map { models ->
                "连接成功，发现 ${models.size} 个模型（可从列表选择）"
            }
        }
        val sb = StringBuilder()
        val result = streamChatCompletion(
            baseUrl = baseUrl,
            apiKey = apiKey,
            model = model,
            allowLanHttp = allowLanHttp,
            messages = listOf(
                ChatTurnMessage("user", "Say OK in one word.")
            ),
            maxTokens = 16,
            onDelta = { sb.append(it) }
        )
        return result.map { "连接测试成功：${sb.toString().trim().ifEmpty { it.trim() }.take(40)}" }
    }

    /**
     * Streams completion deltas from `/chat/completions`, automatically falling back to
     * non-streaming JSON if server returns `application/json`. Cancelling the coroutine
     * immediately cancels the underlying OkHttp [Call].
     */
    suspend fun streamChatCompletion(
        baseUrl: String,
        apiKey: String,
        model: String,
        allowLanHttp: Boolean,
        messages: List<ChatTurnMessage>,
        temperature: Double = 0.6,
        maxTokens: Int = 220,
        onDelta: (String) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        val endpoints = when (val v = OpenAiConfigValidator.validateAndNormalize(baseUrl, allowLanHttp)) {
            is UrlValidationResult.Invalid -> return@withContext Result.failure(IllegalArgumentException(v.error))
            is UrlValidationResult.Valid -> v.endpoints
        }
        if (model.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("请先填写或选择模型名"))
        }

        val payload = JSONObject().apply {
            put("model", model.trim())
            put("stream", true)
            put("temperature", temperature)
            put("max_tokens", maxTokens)
            put(
                "messages",
                JSONArray().apply {
                    messages.forEach { msg ->
                        put(
                            JSONObject().apply {
                                put("role", msg.role)
                                put("content", msg.content)
                            }
                        )
                    }
                }
            )
        }.toString()

        val reqBuilder = Request.Builder()
            .url(endpoints.chatCompletionsUrl)
            .header("Accept", "text/event-stream, application/json")
            .header("Cache-Control", "no-cache")
            .post(payload.toRequestBody(jsonMediaType))
        if (apiKey.isNotBlank()) {
            reqBuilder.header("Authorization", "Bearer ${apiKey.trim()}")
        }

        val call = baseClient.newCall(reqBuilder.build())
        try {
            val response = executeCancellable(call)
            response.use { resp ->
                if (!resp.isSuccessful) {
                    val errBody = resp.body?.string().orEmpty()
                    return@withContext Result.failure(
                        IOException(OpenAiConfigValidator.formatHttpError(resp.code, errBody))
                    )
                }
                val body = resp.body ?: return@withContext Result.failure(IOException("响应体为空"))
                val contentType = resp.header("Content-Type").orEmpty().lowercase()

                if (contentType.contains("application/json") && !contentType.contains("text/event-stream")) {
                    val fullJson = body.string()
                    val parsed = SseParser.parseNonStreamingJson(fullJson)
                    return@withContext parsed.onSuccess { text -> onDelta(text) }
                }

                val accumulated = StringBuilder()
                var streamError: String? = null
                SseParser.readEvents(body.byteStream()) { event ->
                    when (event) {
                        is SseEvent.ContentDelta -> {
                            accumulated.append(event.text)
                            onDelta(event.text)
                            true
                        }
                        is SseEvent.Done -> false
                        is SseEvent.Error -> {
                            streamError = event.message
                            false
                        }
                        is SseEvent.Ignored -> true
                    }
                }

                if (streamError != null) {
                    return@withContext Result.failure(IOException(streamError))
                }
                val finalText = accumulated.toString()
                if (finalText.isBlank()) {
                    return@withContext Result.failure(IOException("模型未返回正文内容（已过滤思考字段）"))
                }
                Result.success(finalText)
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            call.cancel()
            throw e
        } catch (e: Exception) {
            Result.failure(IOException(classifyNetworkError(e)))
        }
    }

    private suspend fun executeCancellable(call: Call): Response =
        suspendCancellableCoroutine { cont ->
            cont.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (cont.isActive) {
                        cont.resumeWith(Result.failure(e))
                    }
                }

                override fun onResponse(call: Call, response: Response) {
                    if (cont.isActive) {
                        cont.resume(response)
                    } else {
                        response.close()
                    }
                }
            })
        }

    private fun parseModelsJson(body: String): List<String> = runCatching {
        val root = JSONObject(body)
        val data = root.optJSONArray("data") ?: return emptyList()
        buildList {
            for (i in 0 until data.length()) {
                val id = data.optJSONObject(i)?.optString("id").orEmpty()
                if (id.isNotBlank()) add(id)
            }
        }.distinct().sorted()
    }.getOrDefault(emptyList())

    private fun classifyNetworkError(e: Exception): String = when (e) {
        is UnknownHostException -> "DNS 解析失败：无法找到服务器地址"
        is SSLException -> "TLS/SSL 证书或握手失败"
        is SocketTimeoutException -> "请求超时，请检查网络或后端负载"
        is IOException -> e.message?.takeIf { it.isNotBlank() } ?: "网络连接异常"
        else -> e.message?.takeIf { it.isNotBlank() } ?: "请求失败 (${e.javaClass.simpleName})"
    }
}
