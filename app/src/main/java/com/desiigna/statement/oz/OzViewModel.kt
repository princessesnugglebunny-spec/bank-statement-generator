package com.desiigna.statement.oz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class OzUiState(
    val config: OzConfig = OzConfig(),
    val apiKeyMasked: String = "",
    val facts: List<MemoryFact> = emptyList(),
    val corpus: List<Business> = emptyList(),
    val candidates: List<Business> = emptyList(),
    val snapshots: List<CorpusSnapshot> = emptyList(),
    val log: List<AgentLogEntry> = emptyList(),
    val status: String = "Oz is off.",
    val busy: Boolean = false,
    val lastCenter: String = "",
)

class OzViewModel(
    private val store: OzMemoryStore,
    private val secrets: OzSecretStore,
    private val scout: OzScout = OzScout(),
    private val client: OzClient = OzClient(),
) : ViewModel() {
    private val _ui = MutableStateFlow(OzUiState())
    val ui: StateFlow<OzUiState> = _ui
    private var autoJob: Job? = null
    private var lastAutoKey: String = ""

    fun load() {
        val config = store.loadConfig()
        val key = secrets.loadApiKey()
        _ui.value = _ui.value.copy(
            config = config,
            apiKeyMasked = mask(key),
            facts = store.loadFacts(),
            corpus = store.loadCorpus().filter { it.accepted },
            candidates = store.loadCorpus().filter { !it.accepted },
            snapshots = store.loadSnapshots(),
            log = store.loadLog().takeLast(50).reversed(),
            status = if (config.enabled) "Oz ready." else "Oz is off.",
        )
    }

    fun updateConfig(update: (OzConfig) -> OzConfig) {
        val next = update(_ui.value.config)
        store.saveConfig(next)
        _ui.value = _ui.value.copy(config = next)
        store.appendLog("config_updated", OzHash.sha256(next.toJson().toString()), "enabled=${next.enabled}")
        refreshLog()
    }

    fun saveApiKey(value: String) {
        secrets.saveApiKey(value.trim())
        _ui.value = _ui.value.copy(apiKeyMasked = mask(value.trim()), status = if (value.isBlank()) "API key cleared." else "API key saved.")
        store.appendLog("api_key_saved", OzHash.sha256(value.trim().ifBlank { "empty" }), "set=${value.isNotBlank()}")
        refreshLog()
    }

    fun testConnection() {
        val cfg = _ui.value.config
        val key = secrets.loadApiKey()
        if (key.isBlank()) { setStatus("Add an API key first."); return }
        viewModelScope.launch {
            setBusy(true, "Testing connection...")
            val res = client.testConnection(cfg.baseUrl, key, cfg.model)
            setBusy(false, if (res.ok) res.text else "Connection failed: ${res.error}")
        }
    }

    fun askOz(prompt: String) {
        val cfg = _ui.value.config
        val key = secrets.loadApiKey()
        if (!cfg.enabled) { setStatus("Enable Oz first."); return }
        if (key.isBlank()) { setStatus("Add an API key first."); return }
        viewModelScope.launch {
            setBusy(true, "Oz is thinking...")
            val system = "You are Oz, a local app assistant. Return concise, factual output. " +
                "For business/corpus suggestions return JSON lines or a JSON array of objects with keys: name,category,suburb,postcode. " +
                "Do not invent personal data. Do not include secrets."
            val res = client.chat(cfg.baseUrl, key, cfg.model, system, prompt)
            if (res.ok) {
                store.appendLog("oz_chat", OzHash.sha256(prompt), "ok len=${res.text.length}")
                setBusy(false, "Oz: ${res.text.take(500)}")
            } else {
                store.appendLog("oz_chat_error", OzHash.sha256(prompt), res.error.take(200))
                setBusy(false, "Oz error: ${res.error}")
            }
            refreshLog()
        }
    }

    fun importCorpus(text: String, sourceName: String) {
        viewModelScope.launch {
            setBusy(true, "Importing corpus...")
            val items = runCatching { scout.parseImport(text, sourceName) }.getOrDefault(emptyList())
            if (items.isEmpty()) { setBusy(false, "No businesses found in import."); return@launch }
            store.addCandidates(items)
            refreshData()
            setBusy(false, "Imported ${items.size} candidates. Review and accept.")
        }
    }

    fun scanNearby(suburb: String, postcode: String, categoryOverride: String? = null) {
        val cfg = _ui.value.config
        val preflightError = when {
            !cfg.enabled -> "Enable Oz first."
            !cfg.onlineConsent -> "Online consent is off. Enable consent to use online lookup."
            postcode.isBlank() && suburb.isBlank() -> "Add suburb or postcode first."
            else -> null
        }
        if (preflightError != null) {
            setStatus(preflightError)
        } else {
            viewModelScope.launch {
                setBusy(true, "Scanning nearby businesses...")
                val category = categoryOverride?.ifBlank { null } ?: cfg.category
                val center = runCatching { scout.geocodeAu(postcode, suburb) }.getOrNull()
                val errors = mutableListOf<String>()
                val all = mutableListOf<Business>()
                if (cfg.useOnlineDiscovery) {
                    val nom = scout.searchNominatim(postcode, suburb, category, cfg.radiusKm, center)
                    all += nom.candidates; errors += nom.errors
                    if (cfg.useGooglePlaces) {
                        val g = scout.searchGooglePlaces(cfg.googlePlacesKey, postcode, suburb, category, cfg.radiusKm, center)
                        all += g.candidates; errors += g.errors
                    }
                } else {
                    errors += "Online discovery is disabled."
                }
                if (cfg.useLocalCorpus) recordLocalMatch(postcode, suburb, center, cfg.radiusKm)
                val dedup = all.distinctBy { it.contentHash }
                if (dedup.isNotEmpty()) store.addCandidates(dedup)
                val centerText = if (center != null) "%.5f, %.5f".format(center.first, center.second) else "no center"
                if (center != null) {
                    store.putFact("address.lat", center.first.toString(), "geocode")
                    store.putFact("address.lon", center.second.toString(), "geocode")
                }
                refreshData()
                val msg = buildString {
                    append("Found ${dedup.size} candidates")
                    if (center != null) append(" within ${cfg.radiusKm}km of $suburb $postcode")
                    if (errors.isNotEmpty()) append(". Issues: ${errors.joinToString("; ")}")
                }
                _ui.value = _ui.value.copy(lastCenter = centerText)
                setBusy(false, msg)
            }
        }
    }

    private fun recordLocalMatch(postcode: String, suburb: String, center: Pair<Double, Double>?, radiusKm: Double) {
        val local = store.loadCorpus().filter { it.accepted }
        val nearLocal = local.filter { b ->
            val pcOk = postcode.isBlank() || b.postcode == postcode
            val geoOk = center != null && b.lat != null && b.lon != null &&
                OzMemoryStore.haversineKm(center.first, center.second, b.lat, b.lon) <= radiusKm
            pcOk || geoOk
        }
        if (nearLocal.isNotEmpty()) store.appendLog("local_match", OzHash.sha256("$postcode|$suburb"), "count=${nearLocal.size}")
    }

    fun autoScanIfNeeded(suburb: String, postcode: String) {
        val cfg = _ui.value.config
        if (!cfg.enabled || !cfg.onlineConsent || !cfg.useOnlineDiscovery) return
        val key = "$suburb|$postcode|${cfg.radiusKm}|${cfg.category}"
        if (key == lastAutoKey || postcode.length < 4) return
        autoJob?.cancel()
        autoJob = viewModelScope.launch {
            delay(1200)
            lastAutoKey = key
            scanNearby(suburb, postcode)
        }
    }

    fun acceptCandidates(ids: Set<String>) {
        store.accept(ids)
        store.createSnapshotFromAccepted("accepted ${ids.size} candidates")
        refreshData()
        setStatus("Accepted ${ids.size} candidates and updated snapshot.")
    }
    fun rejectCandidates(ids: Set<String>) { store.reject(ids); refreshData(); setStatus("Rejected ${ids.size} candidates.") }
    fun clearCandidates() { store.clearCandidates(); refreshData(); setStatus("Cleared pending candidates.") }
    fun createSnapshot() { val snap = store.createSnapshotFromAccepted("manual snapshot"); refreshData(); setStatus("Snapshot ${snap.contentHash.take(10)} saved (${snap.businesses.size} businesses).") }

    fun clearMemory() {
        store.clearAll()
        // keep config? clearAll clears config too; reload defaults but keep key separately.
        store.saveConfig(_ui.value.config)
        refreshData()
        setStatus("Oz memory cleared.")
    }

    fun corpusForGeneration(postcode: String, suburb: String, seed: Long): List<String> {
        val snap = store.latestSnapshot() ?: return emptyList()
        val factLat = store.getFact("address.lat")?.toDoubleOrNull()
        val factLon = store.getFact("address.lon")?.toDoubleOrNull()
        val names = store.businessesNear(snap, postcode, factLat, factLon, _ui.value.config.radiusKm, null, seed, 50)
            .map { it.name }
        val fallback = if (names.isEmpty() && suburb.isNotBlank()) {
            store.businessesNear(snap, "", factLat, factLon, _ui.value.config.radiusKm, suburb, seed, 50).map { it.name }
        } else {
            emptyList()
        }
        return names.ifEmpty { fallback }
    }

    fun rememberAddress(suburb: String, postcode: String, state: String) {
        if (suburb.isNotBlank()) store.putFact("address.suburb", suburb, "user")
        if (postcode.isNotBlank()) store.putFact("address.postcode", postcode, "user")
        if (state.isNotBlank()) store.putFact("address.state", state, "user")
        refreshData()
    }

    private fun refreshData() {
        _ui.value = _ui.value.copy(
            facts = store.loadFacts(),
            corpus = store.loadCorpus().filter { it.accepted },
            candidates = store.loadCorpus().filter { !it.accepted },
            snapshots = store.loadSnapshots(),
            log = store.loadLog().takeLast(50).reversed(),
        )
    }
    private fun refreshLog() { _ui.value = _ui.value.copy(log = store.loadLog().takeLast(50).reversed()) }
    private fun setBusy(busy: Boolean, status: String) { _ui.value = _ui.value.copy(busy = busy, status = status) }
    private fun setStatus(status: String) { _ui.value = _ui.value.copy(status = status) }
    private fun mask(key: String): String = if (key.length <= 8) if (key.isEmpty()) "" else "••••" else "••••${key.takeLast(4)}"
}
