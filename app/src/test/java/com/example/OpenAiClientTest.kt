package com.example

import com.example.llm.ChatTurnMessage
import com.example.llm.OpenAiClient
import com.example.llm.OpenAiConfigValidator
import com.example.llm.SseEvent
import com.example.llm.SseParser
import com.example.llm.UrlValidationResult
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayInputStream
import java.util.concurrent.TimeUnit

class OpenAiClientTest {
    private lateinit var server: MockWebServer
    private lateinit var client: OpenAiClient

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        client = OpenAiClient()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `normalizes v1 base url and preserves query parameters`() {
        val res = OpenAiConfigValidator.validateAndNormalize(
            "https://api.example.com/openai/v1?api-version=2025-01",
            allowLanHttp = false
        )
        assertTrue(res is UrlValidationResult.Valid)
        val ep = (res as UrlValidationResult.Valid).endpoints
        assertEquals("https://api.example.com/openai/v1/chat/completions?api-version=2025-01", ep.chatCompletionsUrl)
        assertEquals("https://api.example.com/openai/v1/models?api-version=2025-01", ep.modelsUrl)
        assertFalse(ep.isLanHttp)
    }

    @Test
    fun `normalizes full chat completions url`() {
        val res = OpenAiConfigValidator.validateAndNormalize(
            "https://api.example.com/custom/v1/chat/completions",
            allowLanHttp = false
        ) as UrlValidationResult.Valid
        assertEquals("https://api.example.com/custom/v1/chat/completions", res.endpoints.chatCompletionsUrl)
        assertEquals("https://api.example.com/custom/v1/models", res.endpoints.modelsUrl)
    }

    @Test
    fun `blocks public http and api key in url query`() {
        val pubHttp = OpenAiConfigValidator.validateAndNormalize("http://api.openai.com/v1", allowLanHttp = true)
        assertTrue(pubHttp is UrlValidationResult.Invalid)

        val keyInUrl = OpenAiConfigValidator.validateAndNormalize("https://api.example.com/v1?api_key=sk-secret", allowLanHttp = false)
        assertTrue(keyInUrl is UrlValidationResult.Invalid)
    }

    @Test
    fun `lan http requires explicit opt-in and warns on loopback`() {
        val blocked = OpenAiConfigValidator.validateAndNormalize("http://192.168.1.20:11434/v1", allowLanHttp = false)
        assertTrue(blocked is UrlValidationResult.Invalid)

        val allowed = OpenAiConfigValidator.validateAndNormalize("http://192.168.1.20:11434/v1", allowLanHttp = true) as UrlValidationResult.Valid
        assertTrue(allowed.endpoints.isLanHttp)
        assertTrue(allowed.endpoints.warnings.isNotEmpty())

        val loopback = OpenAiConfigValidator.validateAndNormalize("http://127.0.0.1:11434/v1", allowLanHttp = true) as UrlValidationResult.Valid
        assertTrue(loopback.endpoints.warnings.any { it.contains("127.0.0.1") })
    }

    @Test
    fun `sse parser handles split utf8 bytes and strips reasoning fields`() {
        val sse = buildString {
            append(": keep-alive\n\n")
            append("event: message\n")
            append("data: {\"choices\":[{\"delta\":{\"reasoning_content\":\"secret thought\"}}]}\n\n")
            append("data: {\"choices\":[{\"delta\":{\"content\":\"你好 \"}}]}\n\n")
            append("data: {\"choices\":[{\"delta\":{\"content\":\"airport!\"}}]}\n\n")
            append("data: [DONE]\n\n")
        }.toByteArray(Charsets.UTF_8)

        // Feed 1 byte at a time to simulate worst-case split UTF-8 chunk boundaries
        val oneByteStream = object : java.io.InputStream() {
            private var pos = 0
            override fun read(): Int = if (pos >= sse.size) -1 else sse[pos++].toInt() and 0xFF
            override fun read(b: ByteArray, off: Int, len: Int): Int {
                if (pos >= sse.size) return -1
                b[off] = sse[pos++]
                return 1
            }
        }

        val deltas = mutableListOf<String>()
        var doneSeen = false
        SseParser.readEvents(oneByteStream) { ev ->
            when (ev) {
                is SseEvent.ContentDelta -> deltas.add(ev.text)
                is SseEvent.Done -> doneSeen = true
                else -> Unit
            }
            true
        }
        assertEquals("你好 airport!", deltas.joinToString(""))
        assertTrue(doneSeen)
    }

    @Test
    fun `sse parser handles non-streaming fallback and stream errors`() {
        val ok = SseParser.parseNonStreamingJson(
            """{"choices":[{"message":{"content":"Try saying: I took a taxi.","reasoning":"hidden"}}]}"""
        )
        assertEquals("Try saying: I took a taxi.", ok.getOrNull())

        val err = SseParser.parseDataPayload("""{"error":{"message":"rate limit"}}""")
        assertTrue(err is SseEvent.Error)
    }

    @Test
    fun `mock server streams chat completion and redacts leaked key in error`() = runBlocking {
        val baseUrl = server.url("/v1").toString()
        val buf = Buffer().writeUtf8(
            "data: {\"choices\":[{\"delta\":{\"reasoning\":\"ignore me\",\"content\":\"Nice try!\"}}]}\n\n" +
                "data: [DONE]\n\n"
        )
        server.enqueue(MockResponse().setHeader("Content-Type", "text/event-stream").setBody(buf))

        val collected = StringBuilder()
        val result = client.streamChatCompletion(
            baseUrl = baseUrl,
            apiKey = "sk-test-1234567890",
            model = "test-model",
            allowLanHttp = true,
            messages = listOf(ChatTurnMessage("user", "Hello")),
            onDelta = { collected.append(it) }
        )
        assertEquals("Nice try!", result.getOrNull())
        assertEquals("Nice try!", collected.toString())

        server.enqueue(
            MockResponse()
                .setResponseCode(401)
                .setBody("""{"error":"bad key sk-1234567890abcdef"}""")
        )
        val fail = client.streamChatCompletion(
            baseUrl = baseUrl,
            apiKey = "sk-1234567890abcdef",
            model = "test-model",
            allowLanHttp = true,
            messages = listOf(ChatTurnMessage("user", "Hello")),
            onDelta = {}
        )
        assertTrue(fail.isFailure)
        val msg = fail.exceptionOrNull()?.message.orEmpty()
        assertTrue(msg.contains("401"))
        assertFalse(msg.contains("sk-1234567890abcdef"))
        assertTrue(msg.contains("[REDACTED]"))
    }

    @Test
    fun `mock server fetches models list and handles cancellation`() = runBlocking {
        val baseUrl = server.url("/v1").toString()
        server.enqueue(
            MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody("""{"data":[{"id":"qwen2.5:7b"},{"id":"llama3.2:3b"}]}""")
        )
        val models = client.fetchModels(baseUrl, "", allowLanHttp = true).getOrThrow()
        assertEquals(listOf("llama3.2:3b", "qwen2.5:7b"), models)

        // Slow hanging response cancelled cleanly by coroutine cancel
        server.enqueue(
            MockResponse()
                .setHeader("Content-Type", "text/event-stream")
                .setBodyDelay(10, TimeUnit.SECONDS)
                .setSocketPolicy(SocketPolicy.KEEP_OPEN)
                .setBody("data: [DONE]\n\n")
        )
        val job = async {
            client.streamChatCompletion(
                baseUrl = baseUrl,
                apiKey = "",
                model = "qwen2.5:7b",
                allowLanHttp = true,
                messages = listOf(ChatTurnMessage("user", "Wait")),
                onDelta = {}
            )
        }
        delay(120)
        job.cancel()
        assertTrue(job.isCancelled)
    }

    @Test
    fun `mock server falls back to non-streaming json`() = runBlocking {
        val baseUrl = server.url("/v1").toString()
        server.enqueue(
            MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody("""{"choices":[{"message":{"content":"Could you say that again?"}}]}""")
        )
        val result = client.streamChatCompletion(
            baseUrl = baseUrl,
            apiKey = "",
            model = "fallback-model",
            allowLanHttp = true,
            messages = listOf(ChatTurnMessage("user", "Hi")),
            onDelta = {}
        )
        assertEquals("Could you say that again?", result.getOrNull())
    }
}
