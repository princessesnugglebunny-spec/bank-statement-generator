package com.desiigna.statement.oz

import org.json.JSONArray
import org.json.JSONObject

object OzToolNames {
    const val MEMORY_GET = "memory_get"
    const val MEMORY_SET = "memory_set"
    const val CORPUS_SEARCH = "corpus_search"
    const val PLACES_SCAN = "places_scan"
    const val SNAPSHOT_CREATE = "snapshot_create"
    const val SETTINGS_TEST = "settings_test"
    const val AUDIT_LIST = "audit_list"

    val requiresConfirmation = setOf(MEMORY_SET, PLACES_SCAN)
}

fun ozToolDefinitions(): JSONArray = JSONArray().also { arr ->
    arr.put(toolDef(OzToolNames.MEMORY_GET, "Read one remembered fact by key.", props("key" to strProp("Fact key, e.g. address.suburb")), listOf("key")))
    arr.put(toolDef(OzToolNames.MEMORY_SET, "Remember a fact. Requires user confirmation.", props("key" to strProp("Fact key"), "value" to strProp("Fact value")), listOf("key", "value")))
    arr.put(toolDef(OzToolNames.CORPUS_SEARCH, "Search accepted local businesses deterministically.", props("postcode" to strProp("4-digit postcode"), "category" to strProp("Category substring")), emptyList()))
    arr.put(toolDef(OzToolNames.PLACES_SCAN, "Scan public places near an AU suburb/postcode. Requires user confirmation and online consent.", props("suburb" to strProp("Suburb"), "postcode" to strProp("4-digit postcode"), "category" to strProp("Category, e.g. cafe"), "radiusKm" to numProp("Radius in km, 1 to 25")), listOf("suburb", "postcode")))
    arr.put(toolDef(OzToolNames.SNAPSHOT_CREATE, "Freeze accepted businesses into a generation snapshot.", props(), emptyList()))
    arr.put(toolDef(OzToolNames.SETTINGS_TEST, "Test the hosted endpoint connection.", props(), emptyList()))
    arr.put(toolDef(OzToolNames.AUDIT_LIST, "List recent Oz audit actions.", props(), emptyList()))
}

private fun strProp(desc: String): JSONObject = JSONObject().put("type", "string").put("description", desc)
private fun numProp(desc: String): JSONObject = JSONObject().put("type", "number").put("description", desc)
private fun props(vararg entries: Pair<String, JSONObject>): JSONObject {
    val obj = JSONObject()
    entries.forEach { (k, v) -> obj.put(k, v) }
    return obj
}
private fun toolDef(name: String, desc: String, parameters: JSONObject, required: List<String>): JSONObject =
    JSONObject().put("type", "function").put("function", JSONObject()
        .put("name", name)
        .put("description", desc)
        .put("parameters", JSONObject().put("type", "object").put("properties", parameters).put("required", JSONArray(required))))

/** Validated, bounded tool execution. Every proposal is checked before it touches memory or network. */
class OzToolExecutor(
    private val store: OzMemoryStore,
    private val scout: OzScout,
    private val client: OzClient,
    private val configProvider: () -> OzConfig,
    private val apiKeyProvider: () -> String,
    private val addressProvider: () -> Triple<String, String, String>,
) {
    suspend fun execute(call: OzToolCall): String {
        val args = runCatching { JSONObject(call.arguments.ifBlank { "{}" }) }.getOrDefault(JSONObject())
        return when (call.name) {
            OzToolNames.MEMORY_GET -> memoryGet(args)
            OzToolNames.MEMORY_SET -> memorySet(args)
            OzToolNames.CORPUS_SEARCH -> corpusSearch(args)
            OzToolNames.PLACES_SCAN -> placesScan(args)
            OzToolNames.SNAPSHOT_CREATE -> snapshotCreate()
            OzToolNames.SETTINGS_TEST -> settingsTest()
            OzToolNames.AUDIT_LIST -> auditList()
            else -> "Unknown tool: ${call.name}"
        }
    }

    private fun memoryGet(args: JSONObject): String {
        val key = safeKey(args.optString("key"))
        if (key == null) return "Invalid fact key."
        return store.getFact(key) ?: "No fact stored for $key."
    }

    private fun memorySet(args: JSONObject): String {
        val key = safeKey(args.optString("key"))
        val value = args.optString("value").trim().take(300)
        if (key == null || value.isBlank() || value.contains('\n')) return "Invalid fact. Use a short single-line value."
        store.putFact(key, value, "oz-tool")
        return "Remembered $key."
    }

    private fun corpusSearch(args: JSONObject): String {
        val postcode = args.optString("postcode").filter { it.isDigit() }.take(4)
        val category = args.optString("category").trim().take(40)
        val pool = store.loadCorpus().filter { it.accepted }
        val hits = pool.filter { b ->
            val pcOk = postcode.isEmpty() || b.postcode == postcode
            val catOk = category.isEmpty() || b.category.contains(category, ignoreCase = true)
            pcOk && catOk
        }.take(30)
        if (hits.isEmpty()) return "No accepted businesses match. Corpus has ${pool.size} accepted entries."
        return hits.joinToString("\n") { "- ${it.name} (${it.category}, ${it.suburb} ${it.postcode}, ${it.source})" }
    }

    private suspend fun placesScan(args: JSONObject): String {
        val cfg = configProvider()
        val preflight = placesPreflight(cfg)
        val result = if (preflight != null) preflight else performPlacesScan(args, cfg)
        return result
    }

    private fun placesPreflight(cfg: OzConfig): String? {
        val onlineReady = cfg.enabled && cfg.onlineConsent && cfg.useOnlineDiscovery
        return when {
            !cfg.enabled -> "Oz is off. Enable Oz in Settings first."
            !cfg.onlineConsent -> "Online consent is off. Enable it in Settings first."
            !cfg.useOnlineDiscovery -> "Online discovery is disabled in Settings."
            !onlineReady -> "Online lookup is not ready."
            else -> null
        }
    }

    private suspend fun performPlacesScan(args: JSONObject, cfg: OzConfig): String {
        val (defSuburb, defPostcode, _) = addressProvider()
        val suburb = args.optString("suburb").ifBlank { defSuburb }.trim().take(60)
        val postcode = args.optString("postcode").filter { it.isDigit() }.take(4).ifBlank { defPostcode }
        val category = args.optString("category").trim().take(40).ifBlank { cfg.category }
        val radius = args.optDouble("radiusKm", cfg.radiusKm).coerceIn(1.0, 25.0)
        if (suburb.isBlank() && postcode.length < 4) return "Need a suburb or 4-digit postcode to scan."
        val center = runCatching { scout.geocodeAu(postcode, suburb) }.getOrNull()
        val nom = scout.searchNominatim(postcode, suburb, category, radius, center)
        val all = nom.candidates.toMutableList()
        val errors = nom.errors.toMutableList()
        if (cfg.useGooglePlaces) {
            val g = scout.searchGooglePlaces(cfg.googlePlacesKey, postcode, suburb, category, radius, center)
            all += g.candidates
            errors += g.errors
        }
        if (center != null) {
            store.putFact("address.lat", center.first.toString(), "geocode")
            store.putFact("address.lon", center.second.toString(), "geocode")
        }
        val dedup = all.distinctBy { it.contentHash }
        if (dedup.isNotEmpty()) store.addCandidates(dedup)
        return "Found ${dedup.size} candidates near $suburb $postcode within ${radius}km" +
            if (errors.isEmpty()) "." else ". Issues: ${errors.joinToString("; ")}"
    }

    private fun snapshotCreate(): String {
        val snap = store.createSnapshotFromAccepted("oz-tool snapshot")
        return "Snapshot saved with ${snap.businesses.size} businesses (hash ${snap.contentHash.take(10)})."
    }

    private suspend fun settingsTest(): String {
        val cfg = configProvider()
        val key = apiKeyProvider()
        if (key.isBlank()) return "No API key saved. Add one in Settings."
        val res = client.testConnection(cfg.baseUrl, key, cfg.model)
        return if (res.ok) res.text else "Connection failed: ${res.error}"
    }

    private fun auditList(): String {
        val entries = store.loadLog().takeLast(10)
        if (entries.isEmpty()) return "No audit entries yet."
        return entries.joinToString("\n") { "- ${it.action}: ${it.detail}" }
    }

    private fun safeKey(raw: String): String? {
        val key = raw.trim().lowercase()
        val ok = key.length in 2..64 && key.matches(Regex("^[a-z][a-z0-9_.]*$"))
        return if (ok) key else null
    }
}
