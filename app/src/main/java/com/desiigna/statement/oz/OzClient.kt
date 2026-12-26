package com.desiigna.statement.oz

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class OzToolCall(val id: String = "", val name: String, val arguments: String = "{}")

data class OzChatResult(
    val ok: Boolean,
    val text: String,
    val error: String = "",
    val finishReason: String = "",
    val toolCalls: List<OzToolCall> = emptyList(),
    val errorKind: OzErrorKind = OzErrorKind.UNKNOWN,
)

data class OzPayloadMessage(val role: String, val content: String)

class OzClient {
    suspend fun testConnection(baseUrl: String, apiKey: String, model: String): OzChatResult = withContext(Dispatchers.IO) {
        runCatching {
            val conn = openConn(normalizeBase(baseUrl) + "/models", "GET", apiKey, timeoutSec = 15)
            conn.use { c ->
                val code = c.responseCode
                val body = readBody(c)
                if (code in 200..299) OzChatResult(true, "Connected. Model target: $model")
                else fail(httpError(code, body))
            }
        }.getOrElse { fail(it.message ?: "Connection failed") }
    }

    /** Non-streaming chat with optional tool definitions. */
    suspend fun chatMessages(
        baseUrl: String,
        apiKey: String,
        model: String,
        messages: List<OzPayloadMessage>,
        tools: JSONArray? = null,
    ): OzChatResult = withContext(Dispatchers.IO) {
        runCatching {
            val conn = openConn(normalizeBase(baseUrl) + "/chat/completions", "POST", apiKey, timeoutSec = 60)
            conn.doOutput = true
            setJsonHeaders(conn)
            conn.outputStream.use { it.write(payload(model, messages, tools, stream = false).toByteArray(Charsets.UTF_8)) }
            conn.use { c ->
                val code = c.responseCode
                val body = readBody(c)
                if (code !in 200..299) fail(httpError(code, body)) else parseChatBody(body)
            }
        }.getOrElse { fail(it.message ?: "Request failed") }
    }

    /**
     * Streaming chat (SSE). Accumulates text and tool-call deltas, invoking
     * [onText] as tokens arrive. Returns ok=false with no partial output when
     * the endpoint does not support streaming, so the caller can fall back.
     */
    suspend fun chatStream(
        baseUrl: String,
        apiKey: String,
        model: String,
        messages: List<OzPayloadMessage>,
        tools: JSONArray? = null,
        onText: (String) -> Unit = {},
    ): OzChatResult = withContext(Dispatchers.IO) {
        runCatching {
            val conn = openConn(normalizeBase(baseUrl) + "/chat/completions", "POST", apiKey, timeoutSec = 90)
            conn.doOutput = true
            setJsonHeaders(conn)
            conn.outputStream.use { it.write(payload(model, messages, tools, stream = true).toByteArray(Charsets.UTF_8)) }
            conn.use { c -> readStream(c, onText) }
        }.getOrElse { fail(it.message ?: "Streaming failed") }
    }

    private fun readStream(conn: HttpURLConnection, onText: (String) -> Unit): OzChatResult {
        val code = conn.responseCode
        val reader = if (code in 200..299) conn.inputStream?.bufferedReader() else null
        val result = if (reader == null) {
            fail(httpError(code, readBody(conn)))
        } else {
            drainStream(reader, onText)
        }
        return result
    }

    private fun drainStream(reader: java.io.BufferedReader, onText: (String) -> Unit): OzChatResult {
        val text = StringBuilder()
        val calls = sortedMapOf<Int, Triple<String, String, StringBuilder>>()
        var finish = ""
        var refusal = ""
        var done = false
        while (!done) {
            val raw = reader.readLine()
            if (raw == null) {
                done = true
            } else if (raw.startsWith("data:")) {
                val data = raw.removePrefix("data:").trim()
                done = data == "[DONE]"
                if (!done) {
                    val parsed = parseStreamChunk(data, onText, text, calls)
                    finish = parsed.first.ifBlank { finish }
                    refusal = parsed.second.ifBlank { refusal }
                }
            }
        }
        return finishStream(text.toString(), calls.values.toList(), finish, refusal)
    }

    private fun parseStreamChunk(
        data: String,
        onText: (String) -> Unit,
        text: StringBuilder,
        calls: MutableMap<Int, Triple<String, String, StringBuilder>>,
    ): Pair<String, String> {
        val root = if (data.isBlank()) null else runCatching { JSONObject(data) }.getOrNull()
        val choice = root?.optJSONArray("choices")?.optJSONObject(0)
        val delta = choice?.optJSONObject("delta") ?: choice?.optJSONObject("message")
        val token = delta?.optString("content").orEmpty()
        if (token.isNotEmpty()) {
            text.append(token)
            onText(token)
        }
        accumulateTools(delta, calls)
        val result = (choice?.optString("finish_reason") ?: "") to (delta?.optString("refusal").orEmpty())
        return result
    }

    private fun accumulateTools(delta: JSONObject?, calls: MutableMap<Int, Triple<String, String, StringBuilder>>) {
        val arr = delta?.optJSONArray("tool_calls") ?: return
        for (i in 0 until arr.length()) {
            val tc = arr.optJSONObject(i) ?: continue
            val idx = tc.optInt("index", i)
            val fn = tc.optJSONObject("function")
            val prev = calls[idx]
            val id = tc.optString("id").ifBlank { prev?.first.orEmpty() }
            val name = fn?.optString("name")?.ifBlank { prev?.second.orEmpty() }.orEmpty()
            val args = prev?.third ?: StringBuilder()
            fn?.optString("arguments")?.let { args.append(it) }
            calls[idx] = Triple(id, name, args)
        }
    }

    private fun finishStream(text: String, rawCalls: List<Triple<String, String, StringBuilder>>, finish: String, refusal: String): OzChatResult {
        val calls = rawCalls.filter { it.second.isNotBlank() }.map { OzToolCall(it.first, it.second, it.third.toString()) }
        val filtered = finish == "content_filter" || refusal.isNotBlank()
        return when {
            filtered -> OzChatResult(false, "", "content_filter: ${refusal.ifBlank { "provider declined" }}", finish.ifBlank { "content_filter" }, calls, OzErrorKind.CONTENT_FILTER)
            calls.isNotEmpty() -> OzChatResult(true, text, "", finish, calls)
            text.isBlank() -> fail("Empty response", finish)
            else -> OzChatResult(true, text, "", finish, calls)
        }
    }

    private fun parseChatBody(body: String): OzChatResult {
        val root = JSONObject(body)
        val choice = root.optJSONArray("choices")?.optJSONObject(0)
        val message = choice?.optJSONObject("message")
        val text = message?.optString("content").orEmpty()
        val finish = choice?.optString("finish_reason").orEmpty()
        val refusal = message?.optString("refusal").orEmpty()
        val calls = parseToolCalls(message?.optJSONArray("tool_calls"))
        val filtered = finish == "content_filter" || refusal.isNotBlank()
        val result = when {
            filtered -> OzChatResult(false, "", "content_filter: ${refusal.ifBlank { "provider declined" }}", finish.ifBlank { "content_filter" }, calls, OzErrorKind.CONTENT_FILTER)
            text.isBlank() && calls.isEmpty() -> fail("Empty response", finish)
            else -> OzChatResult(true, text, "", finish, calls)
        }
        return result
    }

    private fun parseToolCalls(arr: JSONArray?): List<OzToolCall> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val tc = arr.optJSONObject(i) ?: return@mapNotNull null
            val fn = tc.optJSONObject("function")
            val name = fn?.optString("name").orEmpty()
            if (name.isBlank()) null else OzToolCall(tc.optString("id"), name, fn?.optString("arguments").orEmpty().ifBlank { "{}" })
        }
    }

    private fun payload(model: String, messages: List<OzPayloadMessage>, tools: JSONArray?, stream: Boolean): String {
        val obj = JSONObject().apply {
            put("model", model)
            put("temperature", 0.1)
            put("stream", stream)
            put("messages", JSONArray().also { arr ->
                messages.forEach { arr.put(JSONObject().put("role", it.role).put("content", it.content)) }
            })
            if (tools != null && tools.length() > 0) put("tools", tools)
        }
        return obj.toString()
    }

    private fun openConn(urlStr: String, method: String, apiKey: String, timeoutSec: Int): HttpURLConnection {
        val conn = URL(urlStr).openConnection() as HttpURLConnection
        conn.requestMethod = method
        conn.connectTimeout = 10000
        conn.readTimeout = timeoutSec * 1000
        conn.setRequestProperty("Authorization", "Bearer $apiKey")
        conn.setRequestProperty("Accept", "application/json")
        if (method == "POST") conn.setRequestProperty("Accept", "text/event-stream, application/json")
        return conn
    }

    private fun setJsonHeaders(conn: HttpURLConnection) {
        conn.setRequestProperty("Content-Type", "application/json")
    }

    private fun httpError(code: Int, body: String): String = "HTTP $code: ${body.take(300)}"

    private fun fail(error: String, finish: String = ""): OzChatResult {
        val kind = OzErrorClassifier.classify(error, finish)
        return OzChatResult(false, "", error, finish, emptyList(), kind)
    }

    private fun normalizeBase(baseUrl: String): String = baseUrl.trim().trimEnd('/')

    private fun readBody(conn: HttpURLConnection): String {
        val stream = runCatching { conn.inputStream }.getOrNull() ?: conn.errorStream
        return stream?.bufferedReader()?.use { it.readText() }.orEmpty()
    }

    private inline fun <T> HttpURLConnection.use(block: (HttpURLConnection) -> T): T {
        try { return block(this) } finally { disconnect() }
    }
}
