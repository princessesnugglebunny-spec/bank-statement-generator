package com.desiigna.statement.oz

import org.json.JSONObject
import java.util.UUID

/** Deterministic key-value fact the app can read without the LLM. */
data class MemoryFact(
    val key: String,
    val value: String,
    val source: String,
    val createdAt: Long = System.currentTimeMillis(),
    val contentHash: String = OzHash.sha256("$key|$value|$source"),
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("key", key); put("value", value); put("source", source)
        put("createdAt", createdAt); put("contentHash", contentHash)
    }
    companion object {
        fun fromJson(o: JSONObject): MemoryFact = MemoryFact(
            key = o.optString("key"),
            value = o.optString("value"),
            source = o.optString("source"),
            createdAt = o.optLong("createdAt"),
            contentHash = o.optString("contentHash"),
        )
    }
}

/** A business/place candidate or accepted corpus entry. */
data class Business(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val category: String = "",
    val suburb: String = "",
    val postcode: String = "",
    val lat: Double? = null,
    val lon: Double? = null,
    val source: String = "",
    val license: String = "",
    val sourceUrl: String = "",
    val retrievedAt: Long = System.currentTimeMillis(),
    val accepted: Boolean = false,
    val contentHash: String = OzHash.sha256("$name|$category|$suburb|$postcode|$source"),
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id); put("name", name); put("category", category)
        put("suburb", suburb); put("postcode", postcode)
        if (lat != null) put("lat", lat) else put("lat", JSONObject.NULL)
        if (lon != null) put("lon", lon) else put("lon", JSONObject.NULL)
        put("source", source); put("license", license); put("sourceUrl", sourceUrl)
        put("retrievedAt", retrievedAt); put("accepted", accepted); put("contentHash", contentHash)
    }
    companion object {
        fun fromJson(o: JSONObject): Business = Business(
            id = o.optString("id", UUID.randomUUID().toString()),
            name = o.optString("name"),
            category = o.optString("category"),
            suburb = o.optString("suburb"),
            postcode = o.optString("postcode"),
            lat = if (o.isNull("lat")) null else o.optDouble("lat").takeIf { !it.isNaN() },
            lon = if (o.isNull("lon")) null else o.optDouble("lon").takeIf { !it.isNaN() },
            source = o.optString("source"),
            license = o.optString("license"),
            sourceUrl = o.optString("sourceUrl"),
            retrievedAt = o.optLong("retrievedAt"),
            accepted = o.optBoolean("accepted"),
            contentHash = o.optString("contentHash"),
        )
    }
}

/** Immutable snapshot of accepted businesses used for deterministic generation. */
data class CorpusSnapshot(
    val id: String = UUID.randomUUID().toString(),
    val createdAt: Long = System.currentTimeMillis(),
    val sourceSummary: String = "",
    val businesses: List<Business> = emptyList(),
    val contentHash: String = OzHash.sha256(businesses.sortedBy { it.contentHash }.joinToString(",") { it.contentHash }),
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id); put("createdAt", createdAt); put("sourceSummary", sourceSummary)
        put("contentHash", contentHash)
        put("businesses", org.json.JSONArray().also { arr -> businesses.forEach { arr.put(it.toJson()) } })
    }
    companion object {
        fun fromJson(o: JSONObject): CorpusSnapshot {
            val arr = o.optJSONArray("businesses") ?: org.json.JSONArray()
            val list = (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(Business::fromJson) }
            return CorpusSnapshot(
                id = o.optString("id", UUID.randomUUID().toString()),
                createdAt = o.optLong("createdAt"),
                sourceSummary = o.optString("sourceSummary"),
                businesses = list,
                contentHash = o.optString("contentHash"),
            )
        }
    }
}

/** Append-only, hash-chained audit entry. */
data class AgentLogEntry(
    val ts: Long = System.currentTimeMillis(),
    val action: String,
    val inputHash: String = "",
    val detail: String = "",
    val prevHash: String = "",
    val hash: String = OzHash.sha256("$ts|$action|$inputHash|$detail|$prevHash"),
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("ts", ts); put("action", action); put("inputHash", inputHash)
        put("detail", detail); put("prevHash", prevHash); put("hash", hash)
    }
    companion object {
        fun fromJson(o: JSONObject): AgentLogEntry = AgentLogEntry(
            ts = o.optLong("ts"), action = o.optString("action"),
            inputHash = o.optString("inputHash"), detail = o.optString("detail"),
            prevHash = o.optString("prevHash"), hash = o.optString("hash"),
        )
    }
}

/** A source/result card parsed from a tool detail (e.g. "- Title — https://url"). */
data class SourceCard(
    val title: String,
    val url: String,
) {
    companion object {
        fun parse(detail: String): List<SourceCard> {
            val out = ArrayList<SourceCard>()
            for (line in detail.lineSequence()) {
                val m = Regex("""^-\s+(.+?)\s+—\s+(.+)$""").find(line) ?: continue
                val title = m.groupValues[1].trim()
                val url = m.groupValues[2].trim()
                if (title.isNotBlank() && url.isNotBlank()) out.add(SourceCard(title, url))
            }
            return out
        }
    }
}

/** A sandbox/file row parsed from a tool detail (e.g. "path=..." or "Wrote ... to ..."). */
data class FileRow(val path: String, val note: String) {
    companion object {
        fun parse(detail: String): List<FileRow> {
            val out = ArrayList<FileRow>()
            for (line in detail.lineSequence()) {
                val m = Regex("""(?:path|out|file)\s*=\s*(\S+)""").find(line) ?: continue
                if (out.none { it.path == m.groupValues[1] }) out.add(FileRow(m.groupValues[1], line.trim()))
            }
            return out
        }
    }
}

data class OzConfig(
    val enabled: Boolean = false,
    val onlineConsent: Boolean = false,
    val baseUrl: String = "https://api.openai.com/v1",
    val model: String = "gpt-4o-mini",
    val useLocalCorpus: Boolean = true,
    val useOnlineDiscovery: Boolean = true,
    val useGooglePlaces: Boolean = false,
    val googlePlacesKey: String = "",
    val radiusKm: Double = 5.0,
    val category: String = "shop",
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("enabled", enabled); put("onlineConsent", onlineConsent)
        put("baseUrl", baseUrl); put("model", model)
        put("useLocalCorpus", useLocalCorpus); put("useOnlineDiscovery", useOnlineDiscovery)
        put("useGooglePlaces", useGooglePlaces); put("googlePlacesKey", googlePlacesKey)
        put("radiusKm", radiusKm); put("category", category)
    }
    companion object {
        fun fromJson(o: JSONObject): OzConfig = OzConfig(
            enabled = o.optBoolean("enabled", false),
            onlineConsent = o.optBoolean("onlineConsent", false),
            baseUrl = o.optString("baseUrl", "https://api.openai.com/v1"),
            model = o.optString("model", "gpt-4o-mini"),
            useLocalCorpus = o.optBoolean("useLocalCorpus", true),
            useOnlineDiscovery = o.optBoolean("useOnlineDiscovery", true),
            useGooglePlaces = o.optBoolean("useGooglePlaces", false),
            googlePlacesKey = o.optString("googlePlacesKey", ""),
            radiusKm = o.optDouble("radiusKm", 5.0),
            category = o.optString("category", "shop"),
        )
    }
}

object OzHash {
    fun sha256(input: String): String {
        val md = java.security.MessageDigest.getInstance("SHA-256")
        return md.digest(input.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }
}

/** Conversation thread persisted locally; messages are the source of truth for replay. */
data class OzThread(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "New conversation",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id); put("title", title); put("createdAt", createdAt); put("updatedAt", updatedAt)
    }
    companion object {
        fun fromJson(o: JSONObject): OzThread = OzThread(
            id = o.optString("id", UUID.randomUUID().toString()),
            title = o.optString("title", "New conversation").ifBlank { "New conversation" },
            createdAt = o.optLong("createdAt"),
            updatedAt = o.optLong("updatedAt"),
        )
    }
}

/**
 * One timeline entry. [kind] is one of: text, tool, error, notice.
 * [role] is user / assistant / system / tool. Tool entries carry [toolName]
 * and a [toolStatus] of running / done / error / pending.
 */
data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val threadId: String = "",
    val role: String = "assistant",
    val kind: String = "text",
    val text: String = "",
    val ts: Long = System.currentTimeMillis(),
    val toolName: String = "",
    val toolDetail: String = "",
    val toolStatus: String = "",
    val errorKind: String = "",
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id); put("threadId", threadId); put("role", role); put("kind", kind)
        put("text", text); put("ts", ts); put("toolName", toolName)
        put("toolDetail", toolDetail); put("toolStatus", toolStatus); put("errorKind", errorKind)
    }
    companion object {
        fun fromJson(o: JSONObject): ChatMessage = ChatMessage(
            id = o.optString("id", UUID.randomUUID().toString()),
            threadId = o.optString("threadId"),
            role = o.optString("role", "assistant"),
            kind = o.optString("kind", "text"),
            text = o.optString("text"),
            ts = o.optLong("ts"),
            toolName = o.optString("toolName"),
            toolDetail = o.optString("toolDetail"),
            toolStatus = o.optString("toolStatus"),
            errorKind = o.optString("errorKind"),
        )
    }
}

/** Plain-language classification of a provider failure — shown verbatim in the UI. */
enum class OzErrorKind(val title: String, val guidance: String) {
    AUTH("Sign-in needed", "Your API key was rejected. Open Settings, check the key, then try again."),
    RATE_LIMIT("Provider is busy", "Too many requests right now. Wait a moment, or keep working with local tools."),
    CONTENT_FILTER("Provider declined that request", "The hosted model declined to answer. Rephrase it, switch model in Settings, or use a local action below — your draft is kept."),
    NETWORK("No connection", "Could not reach the endpoint. Local memory, import, and corpus tools still work offline."),
    EMPTY("Empty reply", "The provider returned nothing usable. Try again, or switch model in Settings."),
    UNKNOWN("Something went wrong", "The request failed. Your draft is kept; local tools remain available."),
}

object OzErrorClassifier {
    fun classify(raw: String, finishReason: String = ""): OzErrorKind {
        val hay = "$finishReason $raw".lowercase()
        val isFilter = hay.contains("content_filter") || hay.contains("content filter") || hay.contains("refusal") || hay.contains("declined")
        val isAuth = hay.contains("401") || hay.contains("403") || hay.contains("invalid_token") || hay.contains("unauthorized") || hay.contains("authentication")
        val isRate = hay.contains("429") || hay.contains("rate") || hay.contains("quota")
        val isEmpty = hay.contains("empty")
        val isNet = hay.contains("unknownhost") || hay.contains("connect") || hay.contains("timeout") || hay.contains("timed out") || hay.contains("cleartext")
        return when {
            isFilter -> OzErrorKind.CONTENT_FILTER
            isAuth -> OzErrorKind.AUTH
            isRate -> OzErrorKind.RATE_LIMIT
            isEmpty -> OzErrorKind.EMPTY
            isNet -> OzErrorKind.NETWORK
            else -> OzErrorKind.UNKNOWN
        }
    }
}
