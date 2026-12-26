package com.desiigna.statement.oz

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class OzChatResult(val ok: Boolean, val text: String, val error: String = "")

class OzClient {
    suspend fun testConnection(baseUrl: String, apiKey: String, model: String): OzChatResult = withContext(Dispatchers.IO) {
        runCatching {
            val url = URL(normalizeBase(baseUrl) + "/models")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10000; readTimeout = 15000
                setRequestProperty("Authorization", "Bearer $apiKey")
                setRequestProperty("Accept", "application/json")
            }
            conn.use { c ->
                val code = c.responseCode
                val body = readBody(c)
                if (code in 200..299) OzChatResult(true, "Connected. Model target: $model")
                else OzChatResult(false, "", "HTTP $code: ${body.take(200)}")
            }
        }.getOrElse { OzChatResult(false, "", it.message ?: "Connection failed") }
    }

    /**
     * Sends a structured request. The system prompt forces JSON tool proposals only.
     * Returns raw assistant text (caller validates/parses).
     */
    suspend fun chat(
        baseUrl: String,
        apiKey: String,
        model: String,
        system: String,
        user: String,
    ): OzChatResult = withContext(Dispatchers.IO) {
        runCatching {
            val url = URL(normalizeBase(baseUrl) + "/chat/completions")
            val payload = JSONObject().apply {
                put("model", model)
                put("temperature", 0.1)
                put("messages", JSONArray().apply {
                    put(JSONObject().put("role", "system").put("content", system))
                    put(JSONObject().put("role", "user").put("content", user))
                })
            }
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10000; readTimeout = 30000
                doOutput = true
                setRequestProperty("Authorization", "Bearer $apiKey")
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "application/json")
            }
            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            conn.use { c ->
                val code = c.responseCode
                val body = readBody(c)
                if (code !in 200..299) return@use OzChatResult(false, "", "HTTP $code: ${body.take(300)}")
                val root = JSONObject(body)
                val text = root.optJSONArray("choices")
                    ?.optJSONObject(0)
                    ?.optJSONObject("message")
                    ?.optString("content")
                    .orEmpty()
                if (text.isBlank()) OzChatResult(false, "", "Empty response") else OzChatResult(true, text)
            }
        }.getOrElse { OzChatResult(false, "", it.message ?: "Request failed") }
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
