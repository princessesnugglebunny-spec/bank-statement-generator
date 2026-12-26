package com.desiigna.statement.oz

import android.content.Context
import com.desiigna.statement.core.AndroidStorage
import com.desiigna.statement.core.LocalJsonStore
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Deterministic local memory for Oz.
 * Facts/corpus/snapshots/log are plain JSON records the app can query without the LLM.
 */
class OzMemoryStore(context: Context) {
    private val factsStore = LocalJsonStore(AndroidStorage(context, "oz_facts"), "oz_facts", version = 1, maxRecords = 500)
    private val corpusStore = LocalJsonStore(AndroidStorage(context, "oz_corpus"), "oz_corpus", version = 1, maxRecords = 2000)
    private val snapshotStore = LocalJsonStore(AndroidStorage(context, "oz_snapshots"), "oz_snapshots", version = 1, maxRecords = 20)
    private val logStore = LocalJsonStore(AndroidStorage(context, "oz_log"), "oz_log", version = 1, maxRecords = 500)
    private val configStore = LocalJsonStore(AndroidStorage(context, "oz_config"), "oz_config", version = 1, maxRecords = 1)
    private val threadStore = LocalJsonStore(AndroidStorage(context, "oz_threads"), "oz_threads", version = 1, maxRecords = 50)
    private val messageStore = LocalJsonStore(AndroidStorage(context, "oz_messages"), "oz_messages", version = 1, maxRecords = 2000)

    fun loadFacts(): List<MemoryFact> = factsStore.load().map(MemoryFact::fromJson)
    fun saveFacts(facts: List<MemoryFact>) = factsStore.save(facts.map { it.toJson() })
    fun putFact(key: String, value: String, source: String) {
        val facts = loadFacts().filterNot { it.key == key } + MemoryFact(key = key, value = value, source = source)
        saveFacts(facts)
        appendLog("fact_put", OzHash.sha256("$key|$value"), "key=$key source=$source")
    }
    fun getFact(key: String): String? = loadFacts().firstOrNull { it.key == key }?.value

    fun loadCorpus(): List<Business> = corpusStore.load().map(Business::fromJson)
    fun saveCorpus(items: List<Business>) = corpusStore.save(items.map { it.toJson() })
    fun addCandidates(candidates: List<Business>) {
        val existing = loadCorpus()
        val existingHashes = existing.map { it.contentHash }.toSet()
        val merged = existing + candidates.filter { it.contentHash !in existingHashes }
        saveCorpus(merged)
        appendLog("candidates_added", OzHash.sha256(candidates.joinToString("|") { it.contentHash }), "count=${candidates.size}")
    }
    fun accept(ids: Set<String>) {
        val updated = loadCorpus().map { if (it.id in ids) it.copy(accepted = true) else it }
        saveCorpus(updated)
        appendLog("candidates_accepted", OzHash.sha256(ids.sorted().joinToString(",")), "count=${ids.size}")
    }
    fun reject(ids: Set<String>) {
        val updated = loadCorpus().filterNot { it.id in ids && !it.accepted }
        saveCorpus(updated)
        appendLog("candidates_rejected", OzHash.sha256(ids.sorted().joinToString(",")), "count=${ids.size}")
    }
    fun clearCandidates() {
        saveCorpus(loadCorpus().filter { it.accepted })
        appendLog("candidates_cleared", "", "")
    }

    fun loadSnapshots(): List<CorpusSnapshot> = snapshotStore.load().map(CorpusSnapshot::fromJson)
    fun saveSnapshot(snapshot: CorpusSnapshot) {
        snapshotStore.save((listOf(snapshot) + loadSnapshots()).take(20).map { it.toJson() })
        appendLog("snapshot_saved", snapshot.contentHash, "id=${snapshot.id} count=${snapshot.businesses.size}")
    }
    fun latestSnapshot(): CorpusSnapshot? = loadSnapshots().firstOrNull()

    fun createSnapshotFromAccepted(sourceSummary: String): CorpusSnapshot {
        val accepted = loadCorpus().filter { it.accepted }.sortedBy { it.contentHash }
        val snap = CorpusSnapshot(sourceSummary = sourceSummary, businesses = accepted)
        saveSnapshot(snap)
        return snap
    }

    fun loadLog(): List<AgentLogEntry> = logStore.load().map(AgentLogEntry::fromJson)
    fun appendLog(action: String, inputHash: String, detail: String) {
        val log = loadLog()
        val prev = log.lastOrNull()?.hash ?: ""
        val entry = AgentLogEntry(action = action, inputHash = inputHash, detail = detail.take(300), prevHash = prev)
        logStore.save((log + entry).takeLast(500).map { it.toJson() })
    }

    fun loadConfig(): OzConfig {
        val obj = configStore.load().firstOrNull() ?: return OzConfig()
        return OzConfig.fromJson(obj)
    }
    fun saveConfig(config: OzConfig) = configStore.save(listOf(config.toJson()))

    fun clearAll() {
        factsStore.clear(); corpusStore.clear(); snapshotStore.clear(); logStore.clear()
        configStore.clear(); threadStore.clear(); messageStore.clear()
    }

    // ---- Conversations (persisted threads; exported in backup, secrets excluded) ----

    fun loadThreads(): List<OzThread> = threadStore.load().map(OzThread::fromJson).sortedByDescending { it.updatedAt }
    fun saveThreads(threads: List<OzThread>) = threadStore.save(threads.map { it.toJson() })
    fun createThread(title: String = "New conversation"): OzThread {
        val thread = OzThread(title = title.ifBlank { "New conversation" })
        saveThreads(listOf(thread) + loadThreads())
        return thread
    }
    fun touchThread(threadId: String) {
        val threads = loadThreads().map { if (it.id == threadId) it.copy(updatedAt = System.currentTimeMillis()) else it }
        saveThreads(threads)
    }
    fun loadMessages(threadId: String): List<ChatMessage> =
        messageStore.load().map(ChatMessage::fromJson).filter { it.threadId == threadId }.sortedBy { it.ts }
    fun appendMessage(message: ChatMessage) {
        val all = (messageStore.load().map(ChatMessage::fromJson) + message).takeLast(2000)
        messageStore.save(all.map { it.toJson() })
        touchThread(message.threadId)
    }
    fun replaceMessage(updated: ChatMessage) {
        val all = messageStore.load().map(ChatMessage::fromJson).map { if (it.id == updated.id) updated else it }
        messageStore.save(all.map { it.toJson() })
    }
    fun deleteMessage(messageId: String) {
        val all = messageStore.load().map(ChatMessage::fromJson).filterNot { it.id == messageId }
        messageStore.save(all.map { it.toJson() })
    }
    fun clearThread(threadId: String) {
        val all = messageStore.load().map(ChatMessage::fromJson).filterNot { it.threadId == threadId }
        messageStore.save(all.map { it.toJson() })
    }

    fun exportJson(): JSONObject = JSONObject().apply {
        put("facts", JSONArray(loadFacts().map { it.toJson() }))
        put("corpus", JSONArray(loadCorpus().map { it.toJson() }))
        put("snapshots", JSONArray(loadSnapshots().map { it.toJson() }))
        put("log", JSONArray(loadLog().map { it.toJson() }))
        val cfg = loadConfig()
        put("config", cfg.copy(googlePlacesKey = "").toJson()) // never export secrets
        put("threads", JSONArray(loadThreads().map { it.toJson() }))
        put("messages", JSONArray(messageStore.load()))
    }

    fun importJson(raw: String) {
        val obj = JSONObject(raw)
        obj.optJSONArray("facts")?.let { arr -> saveFacts((0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(MemoryFact::fromJson) }) }
        obj.optJSONArray("corpus")?.let { arr -> saveCorpus((0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(Business::fromJson) }) }
        obj.optJSONArray("snapshots")?.let { arr -> snapshotStore.save((0 until arr.length()).mapNotNull { arr.optJSONObject(it) }) }
        obj.optJSONArray("log")?.let { arr -> logStore.save((0 until arr.length()).mapNotNull { arr.optJSONObject(it) }) }
        obj.optJSONObject("config")?.let { saveConfig(OzConfig.fromJson(it).copy(googlePlacesKey = "")) }
        obj.optJSONArray("threads")?.let { arr -> threadStore.save((0 until arr.length()).mapNotNull { arr.optJSONObject(it) }) }
        obj.optJSONArray("messages")?.let { arr -> messageStore.save((0 until arr.length()).mapNotNull { arr.optJSONObject(it) }) }
    }

    /** Deterministic retrieval: same snapshot+seed+radius => same result. */
    fun businessesNear(
        snapshot: CorpusSnapshot,
        postcode: String,
        lat: Double?,
        lon: Double?,
        radiusKm: Double,
        category: String?,
        seed: Long,
        limit: Int = 30,
    ): List<Business> {
        val filtered = snapshot.businesses.filter { b ->
            val catOk = category.isNullOrBlank() || b.category.contains(category, ignoreCase = true) || category == "any"
            val hasCenter = lat != null && lon != null
            val hasBiz = b.lat != null && b.lon != null
            val geoOk = if (hasCenter && hasBiz) {
                haversineKm(lat!!, lon!!, b.lat!!, b.lon!!) <= radiusKm
            } else {
                postcode.isBlank() || b.postcode == postcode || b.postcode.isBlank()
            }
            catOk && geoOk
        }
        val hasCenter = lat != null && lon != null
        val sorted = filtered.sortedWith(compareBy<Business> { b ->
            val hasBiz = b.lat != null && b.lon != null
            if (hasCenter && hasBiz) haversineKm(lat!!, lon!!, b.lat!!, b.lon!!) else Double.MAX_VALUE
        }.thenBy { it.name.lowercase() }.thenBy { it.contentHash })
        // seeded stable shuffle within same-distance groups not needed; deterministic order is enough.
        val rng = java.util.Random(seed)
        return sorted.shuffled(rng).take(limit).sortedBy { it.name.lowercase() }
    }

    companion object {
        fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val r = 6371.0
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2) * sin(dLat / 2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2) * sin(dLon / 2)
            return r * 2 * atan2(sqrt(a), sqrt(1 - a))
        }
    }
}
