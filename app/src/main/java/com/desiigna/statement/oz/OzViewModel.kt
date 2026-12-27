package com.desiigna.statement.oz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import com.desiigna.statement.data.Statement
import kotlinx.coroutines.launch
import java.io.File

data class OzUiState(
    val config: OzConfig = OzConfig(),
    val apiKeyMasked: String = "",
    val facts: List<MemoryFact> = emptyList(),
    val corpus: List<Business> = emptyList(),
    val candidates: List<Business> = emptyList(),
    val snapshots: List<CorpusSnapshot> = emptyList(),
    val log: List<AgentLogEntry> = emptyList(),
    val threads: List<OzThread> = emptyList(),
    val activeThreadId: String = "",
    val messages: List<ChatMessage> = emptyList(),
    val status: String = "Oz is off.",
    val phase: String = "",
    val busy: Boolean = false,
    val lastCenter: String = "",
    val lastUserText: String = "",
    val lastErrorKind: OzErrorKind? = null,
) {
    val liveLabel: String
        get() = when {
            busy && phase.isNotBlank() -> phase
            busy -> "Working"
            config.enabled -> "Ready"
            else -> "Off"
        }
}

class OzViewModel(
    private val store: OzMemoryStore,
    private val secrets: OzSecretStore,
    private val scout: OzScout = OzScout(),
    private val client: OzClient = OzClient(),
    private val statementProvider: () -> Statement? = { null },
    private val sandboxRootProvider: () -> File? = { null },
    private val guidesProvider: () -> List<Pair<String, String>> = { emptyList() },
    private val createReceiptDraft: ((org.json.JSONObject) -> String)? = null,
    private val createIncomeDraft: ((org.json.JSONObject) -> String)? = null,
    private val createPayslipDraft: ((org.json.JSONObject) -> String)? = null,
    private val undoLastDraftAction: (() -> String)? = null,
) : ViewModel() {
    private val _ui = MutableStateFlow(OzUiState())
    val ui: StateFlow<OzUiState> = _ui
    private var autoJob: Job? = null
    private var chatJob: Job? = null
    private var lastAutoKey: String = ""
    private var addressSuburb: String = ""
    private var addressPostcode: String = ""
    private var addressState: String = ""
    private val pendingTools = mutableMapOf<String, OzToolCall>()
    private val undoCalls = mutableMapOf<String, OzToolCall>()
    private var pendingPlan: String? = null

    companion object {
        val UNDO_TOOL_NAMES = setOf(OzToolNames.UNDO_LAST_WRITE, OzToolNames.UNDO_LAST_DRAFT, OzToolNames.UNDO_LAST_SANDBOX)
    }

    private val toolExecutor: OzToolExecutor by lazy {
        OzToolExecutor(store, scout, client, { _ui.value.config }, { secrets.loadApiKey() }, {
            Triple(addressSuburb, addressPostcode, addressState)
        }, statementProvider, sandboxRootProvider, guidesProvider, createReceiptDraft, createIncomeDraft, createPayslipDraft, undoLastDraftAction)
    }

    fun load() {
        val config = store.loadConfig()
        val thread = store.loadThreads().firstOrNull() ?: store.createThread()
        _ui.value = _ui.value.copy(
            config = config,
            apiKeyMasked = mask(secrets.loadApiKey()),
            threads = store.loadThreads(),
            activeThreadId = thread.id,
            messages = store.loadMessages(thread.id),
            status = if (config.enabled) "Oz ready." else "Oz is off.",
        )
        refreshData()
    }

    fun newThread() {
        stopChat(postNotice = false)
        val thread = store.createThread()
        _ui.value = _ui.value.copy(
            threads = store.loadThreads(),
            activeThreadId = thread.id,
            messages = emptyList(),
            lastUserText = "",
            lastErrorKind = null,
            status = "New conversation.",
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
        _ui.value = _ui.value.copy(
            apiKeyMasked = mask(value.trim()),
            status = if (value.isBlank()) "API key cleared." else "API key saved.",
        )
        store.appendLog("api_key_saved", OzHash.sha256(value.trim().ifBlank { "empty" }), "set=${value.isNotBlank()}")
        refreshLog()
    }

    fun setAddress(suburb: String, postcode: String, state: String) {
        addressSuburb = suburb
        addressPostcode = postcode
        addressState = state
    }

    fun sendMessage(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty() || _ui.value.busy) return
        chatJob = viewModelScope.launch { runTurn(text) }
    }

    fun stopChat() = stopChat(postNotice = true)

    private fun stopChat(postNotice: Boolean) {
        val wasBusy = _ui.value.busy
        chatJob?.cancel()
        chatJob = null
        pendingTools.clear()
        if (wasBusy && postNotice) {
            postSystem("Stopped. Partial replies are kept in the thread.")
        }
        setBusy(false, "")
    }

    fun retryLast() {
        val text = _ui.value.lastUserText
        if (text.isNotBlank() && !_ui.value.busy) sendMessage(text)
    }

    fun dismissMessage(messageId: String) {
        store.deleteMessage(messageId)
        _ui.value = _ui.value.copy(messages = _ui.value.messages.filterNot { it.id == messageId })
    }

    fun undoAgain(messageId: String) {
        val call = undoCalls.remove(messageId) ?: return
        pendingTools[messageId] = call
        updateMessage(messageId) { it.copy(toolStatus = "pending") }
    }

    fun approvePending(messageId: String) {
        val call = pendingTools.remove(messageId) ?: return
        if (call.name in UNDO_TOOL_NAMES) undoCalls[messageId] = call
        val threadId = _ui.value.activeThreadId
        updateMessage(messageId) { it.copy(toolStatus = "running") }
        _ui.value = _ui.value.copy(lastErrorKind = null)
        chatJob = viewModelScope.launch {
            setBusy(true, "Running ${call.name}…")
            val result = runCatching { toolExecutor.execute(call) }.getOrElse { e ->
                if (e is CancellationException) throw e else "Tool failed: ${e.message}"
            }
            pendingTools.clear()
            updateMessage(messageId) { it.copy(toolStatus = "done", toolDetail = result, text = result) }
            appendMessage(ChatMessage(threadId = threadId, role = "tool", kind = "text", text = result, toolName = call.name))
            refreshData()
            agentLoop(threadId)
        }
    }

    fun rejectPending(messageId: String) {
        val call = pendingTools.remove(messageId) ?: return
        updateMessage(messageId) { it.copy(toolStatus = "error", toolDetail = "Rejected by you. Nothing ran.") }
        appendMessage(ChatMessage(threadId = _ui.value.activeThreadId, role = "tool", kind = "text", text = "User rejected tool ${call.name}. Continue without it."))
        store.appendLog("tool_rejected", OzHash.sha256(messageId), "tool=${call.name}")
        refreshData()
        setStatus("Rejected. Oz can continue when you send the next message.")
    }

    private suspend fun runTurn(text: String) {
        val threadId = _ui.value.activeThreadId.ifBlank { store.createThread().also { _ui.value = _ui.value.copy(activeThreadId = it.id, threads = store.loadThreads()) }.id }
        _ui.value = _ui.value.copy(lastUserText = text, lastErrorKind = null)
        val planText = pendingPlan
        val effectiveText = if (planText != null && text.equals("GO", ignoreCase = true)) {
            pendingPlan = null
            "Approved plan — execute it step by step using tools where helpful: $planText"
        } else {
            text
        }
        appendMessage(ChatMessage(threadId = threadId, role = "user", kind = "text", text = effectiveText))
        if (handleSlashCommand(effectiveText, threadId)) {
            setStatus("Done.")
            return
        }
        val cfg = _ui.value.config
        val key = secrets.loadApiKey()
        val preflight = preflightError(cfg, key)
        if (preflight != null) {
            postError(threadId, preflight.first, preflight.second)
            return
        }
        agentLoop(threadId)
    }

    private fun preflightError(cfg: OzConfig, key: String): Pair<OzErrorKind, String>? {
        val hasKey = key.isNotBlank()
        val badKey = cfg.enabled && !hasKey
        return when {
            !cfg.enabled -> OzErrorKind.UNKNOWN to "Oz is off. Turn it on in Settings, then send again."
            badKey -> OzErrorKind.AUTH to "No API key saved. Add one in Settings, then send again."
            else -> null
        }
    }

    private suspend fun agentLoop(threadId: String) {
        var assistantId: String? = null
        var iterations = 0
        var done = false
        while (!done && iterations < 3) {
            iterations++
            val current = ChatMessage(threadId = threadId, role = "assistant", kind = "text", text = "")
            appendMessage(current)
            assistantId = current.id
            done = when (callModel(threadId, current.id)) {
                is LoopOutcome.Done, is LoopOutcome.ToolBlocked -> true
                is LoopOutcome.Continue -> false
            }
        }
        if (!done && assistantId != null) {
            updateMessage(assistantId) { it.copy(text = it.text.ifBlank { "Stopped after repeated tool steps. Send a follow-up to continue." }) }
        }
        setBusy(false, "")
        refreshData()
    }

    private sealed class LoopOutcome {
        object Done : LoopOutcome()
        object ToolBlocked : LoopOutcome()
        data class Continue(val nextAssistantId: String = "next") : LoopOutcome()
    }

    private suspend fun callModel(threadId: String, assistantId: String): LoopOutcome {
        val cfg = _ui.value.config
        val key = secrets.loadApiKey()
        setBusy(true, "Thinking…")
        val payload = buildPayload(threadId)
        val streamed = StringBuilder()
        val streamRes = client.chatStream(cfg.baseUrl, key, cfg.model, payload, ozToolDefinitions()) { token ->
            streamed.append(token)
            updateMessage(assistantId, persist = false) { it.copy(text = streamed.toString()) }
        }
        val canFallback = !streamRes.ok && streamed.isEmpty() && streamRes.toolCalls.isEmpty() &&
            (streamRes.errorKind == OzErrorKind.NETWORK || streamRes.errorKind == OzErrorKind.UNKNOWN || streamRes.errorKind == OzErrorKind.EMPTY)
        val res = if (canFallback) {
            setBusy(true, "Thinking…")
            client.chatMessages(cfg.baseUrl, key, cfg.model, payload, ozToolDefinitions())
        } else {
            streamRes
        }
        return handleResponse(threadId, assistantId, res, streamed)
    }

    private suspend fun handleResponse(threadId: String, assistantId: String, res: OzChatResult, streamed: StringBuilder): LoopOutcome {
        val failed = !res.ok && res.toolCalls.isEmpty()
        val outcome = when {
            failed -> {
                updateMessage(assistantId) { it.copy(text = if (streamed.isNotEmpty()) streamed.toString() else it.text) }
                postError(threadId, res.errorKind, res.error)
                setBusy(false, "")
                LoopOutcome.Done
            }
            res.toolCalls.isNotEmpty() -> handleToolCalls(threadId, assistantId, res, streamed)
            else -> {
                finishAssistant(assistantId, res.text.ifBlank { streamed.toString() })
                store.appendLog("oz_chat", OzHash.sha256(res.text), "finish=${res.finishReason}")
                setBusy(false, "")
                refreshData()
                LoopOutcome.Done
            }
        }
        return outcome
    }

    private suspend fun handleToolCalls(threadId: String, assistantId: String, res: OzChatResult, streamed: StringBuilder): LoopOutcome {
        val lead = res.text.ifBlank { streamed.toString() }
        if (lead.isNotBlank()) updateMessage(assistantId) { it.copy(text = lead) }
        for (call in res.toolCalls) {
            val receipt = appendMessage(
                ChatMessage(threadId = threadId, role = "assistant", kind = "tool", text = describeTool(call),
                    toolName = call.name, toolStatus = "pending", toolDetail = call.arguments)
            )
            if (call.name in OzToolNames.requiresConfirmation) {
                pendingTools[receipt.id] = call
                updateMessage(receipt.id) { it.copy(toolStatus = "pending") }
                setBusy(false, "Waiting for your approval.")
                return LoopOutcome.ToolBlocked
            }
            updateMessage(receipt.id) { it.copy(toolStatus = "running") }
            setBusy(true, "Running ${call.name}…")
            val result = runCatching { toolExecutor.execute(call) }.getOrElse { e ->
                if (e is CancellationException) throw e else "Tool failed: ${e.message}"
            }
            updateMessage(receipt.id) { it.copy(toolStatus = "done", toolDetail = result, text = result) }
            appendMessage(ChatMessage(threadId = threadId, role = "tool", kind = "text", text = result, toolName = call.name))
            refreshData()
        }
        setBusy(false, "")
        return LoopOutcome.Continue("next")
    }

    private fun finishAssistant(assistantId: String, text: String) {
        updateMessage(assistantId) { it.copy(text = text.ifBlank { "No reply text returned." }) }
    }

    private fun buildPayload(threadId: String): List<OzPayloadMessage> {
        val facts = store.loadFacts().take(14).joinToString("\n") { "- ${it.key} = ${it.value}" }.ifBlank { "(none)" }
        val system = "You are Oz, a local assistant inside Pirax. Be concise and factual. " +
            "Use tools for memory and nearby-business lookup; never invent businesses, people, or personal data. " +
            "Remembered facts:\n$facts\n" +
            "Address on file: suburb=${addressSuburb.ifBlank { "?" }}, postcode=${addressPostcode.ifBlank { "?" }}, state=${addressState.ifBlank { "?" }}. " +
            "Accepted corpus: ${store.loadCorpus().count { it.accepted }} businesses. Pending candidates: ${store.loadCorpus().count { !it.accepted }}."
        val history = store.loadMessages(threadId).takeLast(14).map { msg ->
            val role = when (msg.role) {
                "user" -> "user"
                "tool" -> "user"
                "system" -> "system"
                else -> "assistant"
            }
            val prefix = if (msg.role == "tool") "[tool result] " else ""
            OzPayloadMessage(role, (prefix + msg.text).take(2000))
        }.filter { it.content.isNotBlank() }
        return listOf(OzPayloadMessage("system", system)) + history
    }

    private suspend fun handleSlashCommand(text: String, threadId: String): Boolean {
        if (!text.startsWith("/")) return false
        val cmd = text.substringBefore(" ").lowercase()
        val rest = text.removePrefix(cmd).trim()
        val handled = when (cmd) {
            "/help" -> { postNotice(threadId, "Commands: /scan [category] · /balance · /doctor · /budget · /bsb <code> · /scam <text> · /guides · /plan <goal> then GO · /test · /snapshot · /remember <text> · attach imports a corpus · /clear clears this thread."); true }
            "/balance" -> { executeToolNow(threadId, OzToolNames.BALANCE_CHECK); true }
            "/doctor" -> { executeToolNow(threadId, OzToolNames.DOCTOR_RUN); true }
            "/budget" -> { executeToolNow(threadId, OzToolNames.BUDGET_SNAPSHOT); true }
            "/bsb" -> { executeToolNow(threadId, OzToolCall(name = OzToolNames.BSB_VALIDATE, arguments = org.json.JSONObject().put("bsb", rest).toString())); true }
            "/scam" -> {
                if (rest.isBlank()) postNotice(threadId, "Usage: /scam followed by the message text to check.") else executeToolNow(threadId, OzToolCall(name = OzToolNames.SCAM_CHECK, arguments = org.json.JSONObject().put("text", rest).toString()))
                true
            }
            "/guides" -> { postNotice(threadId, "Guides live in About → Guides: payslip-based credit, reading your payslip, reading a statement, starting fresh."); true }
            "/plan" -> {
                if (rest.isBlank()) postNotice(threadId, "Usage: /plan <goal> — Oz records the plan; reply GO to execute it with tools.")
                else { pendingPlan = rest; postNotice(threadId, "Plan recorded: $rest — reply GO to execute step by step.") }
                true
            }
            "/scan" -> { scanNearby(addressSuburb, addressPostcode, rest.ifBlank { null }, announce = true); true }
            "/test" -> { testConnection(); true }
            "/snapshot" -> { createSnapshot(); true }
            "/remember" -> {
                if (rest.isBlank()) postNotice(threadId, "Usage: /remember <text> — stores it as address.note.")
                else { store.putFact("address.note", rest.take(300), "user"); postNotice(threadId, "Remembered."); refreshData() }
                true
            }
            "/clear" -> { store.clearThread(threadId); _ui.value = _ui.value.copy(messages = emptyList()); postNotice(threadId, "Thread cleared."); true }
            else -> false
        }
        return handled
    }

    private suspend fun executeToolNow(threadId: String, call: OzToolCall) {
        if (call is OzToolCall) {
            val receipt = appendMessage(
                ChatMessage(threadId = threadId, role = "assistant", kind = "tool", text = describeTool(call), toolName = call.name, toolStatus = "running", toolDetail = call.arguments)
            )
            val result = runCatching { toolExecutor.execute(call) }.getOrElse { e ->
                if (e is CancellationException) throw e else "Tool failed: ${e.message}"
            }
            updateMessage(receipt.id) { it.copy(toolStatus = "done", toolDetail = result, text = result) }
            appendMessage(ChatMessage(threadId = threadId, role = "tool", kind = "text", text = result, toolName = call.name))
            refreshData()
        }
    }

    private suspend fun executeToolNow(threadId: String, name: String) = executeToolNow(threadId, OzToolCall(name = name))

    private fun describeTool(call: OzToolCall): String {
        val label = when (call.name) {
            OzToolNames.MEMORY_SET -> "Remember a fact"
            OzToolNames.PLACES_SCAN -> "Scout · scan nearby places"
            OzToolNames.MEMORY_GET -> "Keeper · read memory"
            OzToolNames.CORPUS_SEARCH -> "Keeper · search corpus"
            OzToolNames.SNAPSHOT_CREATE -> "Keeper · save snapshot"
            OzToolNames.SETTINGS_TEST -> "Test connection"
            OzToolNames.AUDIT_LIST -> "Keeper · read audit log"
            else -> call.name
        }
        val needs = if (call.name in OzToolNames.requiresConfirmation) " — needs your approval" else ""
        return "$label$needs"
    }

    fun testConnection() {
        val cfg = _ui.value.config
        val key = secrets.loadApiKey()
        if (key.isBlank()) { postError(_ui.value.activeThreadId, OzErrorKind.AUTH, "Add an API key in Settings first."); return }
        viewModelScope.launch {
            setBusy(true, "Testing connection…")
            val res = client.testConnection(cfg.baseUrl, key, cfg.model)
            if (res.ok) postNotice(_ui.value.activeThreadId, res.text) else postError(_ui.value.activeThreadId, res.errorKind, res.error)
            setBusy(false, "")
        }
    }

    fun askOz(prompt: String) = sendMessage(prompt)

    fun importCorpus(text: String, sourceName: String) {
        viewModelScope.launch {
            setBusy(true, "Importing corpus…")
            val items = runCatching { scout.parseImport(text, sourceName) }.getOrDefault(emptyList())
            if (items.isEmpty()) {
                postError(_ui.value.activeThreadId, OzErrorKind.UNKNOWN, "No businesses found in that file. Expected CSV columns name,category,suburb,postcode… or GeoJSON.")
            } else {
                store.addCandidates(items)
                refreshData()
                postNotice(_ui.value.activeThreadId, "Imported ${items.size} candidates. Review them in Candidates.")
            }
            setBusy(false, "")
        }
    }

    fun importFileToSandbox(name: String, bytes: ByteArray) {
        val root = sandboxRootProvider() ?: run { postError(_ui.value.activeThreadId, OzErrorKind.UNKNOWN, "Sandbox unavailable."); return }
        val safe = name.replace(Regex("[^A-Za-z0-9._-]"), "_").take(80).ifBlank { "import.bin" }
        val file = java.io.File(root, safe)
        val msg = runCatching {
            root.mkdirs()
            val maxBytes = 10 * 1024 * 1024
            val total = root.walkTopDown().filter { it.isFile }.sumOf { it.length() }
            when {
                bytes.isEmpty() -> "Import failed: empty file."
                bytes.size > maxBytes -> "Import failed: file too large (max 10 MB)."
                total + bytes.size > 25L * 1024L * 1024L -> "Import failed: sandbox quota exceeded (25 MB)."
                else -> {
                    val prev = if (file.exists()) file.readBytes() else null
                    file.writeBytes(bytes)
                    val undo = java.io.File(root, ".undo_last_sandbox.json")
                    undo.writeText("""{"op":"import","path":"${file.name}","hadPrev":${prev != null}}""")
                    if (prev != null) java.io.File(root, ".undo_last_sandbox_prev.bin").writeBytes(prev)
                    store.appendLog("sandbox_import", OzHash.sha256(bytes.take(2000).toByteArray().decodeToString()), "path=${file.name} bytes=${file.length()}")
                    refreshData()
                    "Imported ${file.name} to Oz sandbox (${file.length()} bytes). Ask Oz to read/ocr it."
                }
            }
        }.getOrElse { "Import failed: ${it.message}" }
        postNotice(_ui.value.activeThreadId, msg)
    }

    @Suppress("ReturnCount")
    fun listSandboxFiles(): List<String> {
        val root = sandboxRootProvider() ?: return emptyList()
        if (!root.exists()) return emptyList()
        return root.walkTopDown().filter { it.isFile }.map { it.relativeTo(root).path }.sorted().take(100).toList()
    }

    @Suppress("ReturnCount")
    fun readSandboxFile(path: String): ByteArray? {
        val root = sandboxRootProvider() ?: return null
        val file = runCatching { java.io.File(root, path).canonicalFile }.getOrNull() ?: return null
        val rootPath = runCatching { root.canonicalPath }.getOrNull() ?: return null
        if (!file.path.startsWith(rootPath + java.io.File.separator) && file.path != rootPath) return null
        return runCatching { if (file.exists() && file.isFile) file.readBytes() else null }.getOrNull()
    }

    @Suppress("ReturnCount")
    fun deleteSandboxFile(path: String) {
        val root = sandboxRootProvider() ?: return
        val file = runCatching { java.io.File(root, path).canonicalFile }.getOrNull() ?: return
        val rootPath = runCatching { root.canonicalPath }.getOrNull() ?: return
        if (!file.path.startsWith(rootPath + java.io.File.separator)) return
        runCatching {
            if (file.exists()) {
                val prev = java.io.File(root, ".undo_last_sandbox_prev.bin")
                prev.writeBytes(file.readBytes())
                java.io.File(root, ".undo_last_sandbox.json").writeText("""{"op":"delete","path":"${file.relativeTo(root).path}","hadPrev":true}""")
                file.delete()
            }
        }
        store.appendLog("sandbox_delete_ui", OzHash.sha256(path), "path=$path")
        refreshData()
        postNotice(_ui.value.activeThreadId, "Deleted $path from sandbox.")
    }

    fun notifySandbox(message: String) {
        postNotice(_ui.value.activeThreadId, message)
    }

    fun scanNearby(suburb: String, postcode: String, categoryOverride: String? = null, announce: Boolean = true) {
        val cfg = _ui.value.config
        val error = scanPreflight(cfg, suburb, postcode)
        if (error != null) {
            if (announce) postError(_ui.value.activeThreadId, error.first, error.second)
            else setStatus(error.second)
            return
        }
        viewModelScope.launch {
            if (announce) postToolReceipt("Scout · scanning $suburb $postcode…", "running")
            setBusy(true, "Scanning nearby businesses…")
            val result = performScan(cfg, suburb, postcode, categoryOverride)
            if (announce) {
                val last = _ui.value.messages.lastOrNull { it.kind == "tool" }
                if (last != null) updateMessage(last.id) { it.copy(toolStatus = "done", toolDetail = result.summary, text = result.summary) }
                if (result.errors.isNotEmpty()) postNotice(_ui.value.activeThreadId, "Lookup notes: ${result.errors.joinToString("; ")}")
            }
            setBusy(false, result.summary)
        }
    }

    private data class ScanOutcome(val summary: String, val errors: List<String>)

    private suspend fun performScan(cfg: OzConfig, suburb: String, postcode: String, categoryOverride: String?): ScanOutcome {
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
        if (center != null) {
            store.putFact("address.lat", center.first.toString(), "geocode")
            store.putFact("address.lon", center.second.toString(), "geocode")
            _ui.value = _ui.value.copy(lastCenter = "%.5f, %.5f".format(center.first, center.second))
        }
        val dedup = all.distinctBy { it.contentHash }
        if (dedup.isNotEmpty()) store.addCandidates(dedup)
        refreshData()
        val summary = "Found ${dedup.size} candidates near $suburb $postcode within ${cfg.radiusKm}km. Review in Candidates."
        return ScanOutcome(summary, errors)
    }

    private fun scanPreflight(cfg: OzConfig, suburb: String, postcode: String): Pair<OzErrorKind, String>? {
        val emptyAddress = postcode.isBlank() && suburb.isBlank()
        return when {
            !cfg.enabled -> OzErrorKind.UNKNOWN to "Oz is off. Enable Oz in Settings first."
            !cfg.onlineConsent -> OzErrorKind.UNKNOWN to "Online consent is off. Enable it in Settings to use online lookup."
            emptyAddress -> OzErrorKind.UNKNOWN to "Add a suburb or postcode on the Statements tab first."
            else -> null
        }
    }

    private fun recordLocalMatch(postcode: String, suburb: String, center: Pair<Double, Double>?, radiusKm: Double) {
        val local = store.loadCorpus().filter { it.accepted }
        val nearLocal = local.filter { b ->
            val pcOk = postcode.isBlank() || b.postcode == postcode
            val hasGeo = center != null && b.lat != null && b.lon != null
            val geoOk = hasGeo && OzMemoryStore.haversineKm(center!!.first, center.second, b.lat!!, b.lon!!) <= radiusKm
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
            scanNearby(suburb, postcode, announce = false)
        }
    }

    fun acceptCandidates(ids: Set<String>) {
        store.accept(ids)
        store.createSnapshotFromAccepted("accepted ${ids.size} candidates")
        refreshData()
        postNotice(_ui.value.activeThreadId, "Accepted ${ids.size} candidate(s) and updated the corpus snapshot.")
    }
    fun rejectCandidates(ids: Set<String>) {
        store.reject(ids)
        refreshData()
        setStatus("Rejected ${ids.size} candidate(s).")
    }
    fun clearCandidates() {
        store.clearCandidates()
        refreshData()
        setStatus("Cleared pending candidates.")
    }
    fun createSnapshot() {
        val snap = store.createSnapshotFromAccepted("manual snapshot")
        refreshData()
        postNotice(_ui.value.activeThreadId, "Snapshot saved (${snap.businesses.size} businesses, hash ${snap.contentHash.take(10)}).")
    }

    fun clearMemory() {
        stopChat(postNotice = false)
        store.clearAll()
        store.saveConfig(_ui.value.config)
        val thread = store.createThread()
        _ui.value = _ui.value.copy(threads = store.loadThreads(), activeThreadId = thread.id, messages = emptyList(), lastUserText = "", lastErrorKind = null)
        refreshData()
        setStatus("Oz memory cleared.")
    }

    fun corpusForGeneration(postcode: String, suburb: String, seed: Long): List<String> {
        val snap = store.latestSnapshot() ?: return emptyList()
        val factLat = store.getFact("address.lat")?.toDoubleOrNull()
        val factLon = store.getFact("address.lon")?.toDoubleOrNull()
        val names = store.businessesNear(snap, postcode, factLat, factLon, _ui.value.config.radiusKm, null, seed, 50).map { it.name }
        val fallback = if (names.isEmpty() && suburb.isNotBlank()) {
            store.businessesNear(snap, "", factLat, factLon, _ui.value.config.radiusKm, suburb, seed, 50).map { it.name }
        } else {
            emptyList()
        }
        return names.ifEmpty { fallback }
    }

    fun rememberAddress(suburb: String, postcode: String, state: String) {
        setAddress(suburb, postcode, state)
        if (suburb.isNotBlank()) store.putFact("address.suburb", suburb, "user")
        if (postcode.isNotBlank()) store.putFact("address.postcode", postcode, "user")
        if (state.isNotBlank()) store.putFact("address.state", state, "user")
        refreshData()
    }

    private fun postNotice(threadId: String, text: String) {
        if (threadId.isBlank()) { setStatus(text); return }
        appendMessage(ChatMessage(threadId = threadId, role = "system", kind = "notice", text = text))
        setStatus(text)
    }

    private fun postSystem(text: String) {
        val threadId = _ui.value.activeThreadId
        if (threadId.isNotBlank()) appendMessage(ChatMessage(threadId = threadId, role = "system", kind = "notice", text = text))
        setStatus(text)
    }

    private fun postToolReceipt(text: String, status: String): ChatMessage {
        val msg = ChatMessage(threadId = _ui.value.activeThreadId, role = "assistant", kind = "tool", text = text, toolName = "places_scan", toolStatus = status)
        appendMessage(msg)
        return msg
    }

    private fun postError(threadId: String, kind: OzErrorKind, detail: String) {
        _ui.value = _ui.value.copy(lastErrorKind = kind)
        if (threadId.isBlank()) { setStatus(kind.title); return }
        appendMessage(
            ChatMessage(
                threadId = threadId, role = "assistant", kind = "error",
                text = kind.guidance, toolDetail = detail.take(300), errorKind = kind.name,
            )
        )
        store.appendLog("oz_error", OzHash.sha256(detail), "kind=$kind")
        refreshLog()
        setStatus(kind.title)
    }

    private fun appendMessage(message: ChatMessage): ChatMessage {
        store.appendMessage(message)
        _ui.value = _ui.value.copy(messages = _ui.value.messages + message)
        return message
    }

    private fun updateMessage(id: String, persist: Boolean = true, transform: (ChatMessage) -> ChatMessage) {
        val updated = _ui.value.messages.map { if (it.id == id) transform(it) else it }
        _ui.value = _ui.value.copy(messages = updated)
        if (persist) updated.firstOrNull { it.id == id }?.let { store.replaceMessage(it) }
    }

    private fun refreshData() {
        _ui.value = _ui.value.copy(
            facts = store.loadFacts(),
            corpus = store.loadCorpus().filter { it.accepted },
            candidates = store.loadCorpus().filter { !it.accepted },
            snapshots = store.loadSnapshots(),
            log = store.loadLog().takeLast(80).reversed(),
            threads = store.loadThreads(),
        )
    }

    private fun refreshLog() { _ui.value = _ui.value.copy(log = store.loadLog().takeLast(80).reversed()) }
    private fun setBusy(busy: Boolean, phase: String) { _ui.value = _ui.value.copy(busy = busy, phase = phase, status = phase.ifBlank { _ui.value.status }) }
    private fun setStatus(status: String) { _ui.value = _ui.value.copy(status = status) }
    private fun mask(key: String): String = if (key.length <= 8) if (key.isEmpty()) "" else "••••" else "••••${key.takeLast(4)}"
}
