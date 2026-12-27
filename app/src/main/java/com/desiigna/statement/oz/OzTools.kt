package com.desiigna.statement.oz

import com.desiigna.statement.core.audit.EvidenceManifest
import com.desiigna.statement.core.au.AuBsb
import com.desiigna.statement.core.au.AuMoney
import com.desiigna.statement.core.checks.BalanceReconciler
import com.desiigna.statement.core.checks.ScamChecker
import com.desiigna.statement.core.checks.SubscriptionDetector
import com.desiigna.statement.core.csv.StatementCsvExporter
import com.desiigna.statement.core.csv.StatementExportFormat
import com.desiigna.statement.data.Statement
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import java.io.File

object OzToolNames {
    const val MEMORY_GET = "memory_get"
    const val MEMORY_SET = "memory_set"
    const val CORPUS_SEARCH = "corpus_search"
    const val PLACES_SCAN = "places_scan"
    const val SNAPSHOT_CREATE = "snapshot_create"
    const val SETTINGS_TEST = "settings_test"
    const val AUDIT_LIST = "audit_list"
    const val BSB_VALIDATE = "bsb_validate"
    const val BSB_LOOKUP = "bsb_lookup"
    const val BALANCE_CHECK = "balance_check"
    const val SCAM_CHECK = "scam_check"
    const val EXPORT_PREVIEW = "export_preview"
    const val DOCTOR_RUN = "doctor_run"
    const val RESEARCH_PAYSLIP_CREDIT = "research_payslip_credit"
    const val BUDGET_SNAPSHOT = "budget_snapshot"
    const val MEMORY_CURATE = "memory_curate"
    const val AUDIT_EXPLAIN = "audit_explain"
    const val MONEY_PLAN = "money_plan"
    const val CHECKLIST_STATUS = "checklist_status"
    const val CHECKLIST_SET = "checklist_set"
    const val WEB_SEARCH = "web_search"
    const val WEB_FETCH = "web_fetch"
    const val FILE_LIST = "file_list"
    const val FILE_READ = "file_read"
    const val FILE_WRITE = "file_write"
    const val FILE_DELETE = "file_delete"
    const val FILE_DOWNLOAD = "file_download"
    const val GUIDES_LIST = "guides_list"
    const val GUIDE_READ = "guide_read"
    const val NOTE_SAVE = "note_save"
    const val UNDO_LAST_WRITE = "undo_last_write"
    const val EXPORT_REDACTED_PREVIEW = "export_redacted_preview"
    const val RECEIPT_DRAFT_CREATE = "receipt_draft_create"
    const val INCOME_DRAFT_CREATE = "income_draft_create"
    const val PAYSLIP_DRAFT_CREATE = "payslip_draft_create"
    const val OCR_EXTRACT_TEXT = "ocr_extract_text"
    const val UNDO_LAST_DRAFT = "undo_last_draft"
    const val RECEIPT_DRAFT_PREVIEW = "receipt_draft_preview"
    const val INCOME_DRAFT_PREVIEW = "income_draft_preview"
    const val PAYSLIP_DRAFT_PREVIEW = "payslip_draft_preview"
    const val ACTION_TIMELINE = "action_timeline"
    const val UNDO_LAST_SANDBOX = "undo_last_sandbox"
    const val PDF_RENDER_PAGE = "pdf_render_page"

    val requiresConfirmation = setOf(
        MEMORY_SET, PLACES_SCAN, BSB_LOOKUP, RESEARCH_PAYSLIP_CREDIT, CHECKLIST_SET,
        WEB_SEARCH, WEB_FETCH, FILE_WRITE, FILE_DELETE, FILE_DOWNLOAD, NOTE_SAVE, UNDO_LAST_WRITE,
        RECEIPT_DRAFT_CREATE, INCOME_DRAFT_CREATE, PAYSLIP_DRAFT_CREATE,
        OCR_EXTRACT_TEXT, UNDO_LAST_DRAFT, UNDO_LAST_SANDBOX, PDF_RENDER_PAGE,
    )
}

fun ozToolDefinitions(): JSONArray = JSONArray().also { arr ->
    arr.put(toolDef(OzToolNames.MEMORY_GET, "Read one remembered fact by key.", props("key" to strProp("Fact key, e.g. address.suburb")), listOf("key")))
    arr.put(toolDef(OzToolNames.MEMORY_SET, "Remember a fact. Requires user confirmation.", props("key" to strProp("Fact key"), "value" to strProp("Fact value")), listOf("key", "value")))
    arr.put(toolDef(OzToolNames.CORPUS_SEARCH, "Search accepted local businesses deterministically.", props("postcode" to strProp("4-digit postcode"), "category" to strProp("Category substring")), emptyList()))
    arr.put(toolDef(OzToolNames.PLACES_SCAN, "Scan public places near an AU suburb/postcode. Requires user confirmation and online consent.", props("suburb" to strProp("Suburb"), "postcode" to strProp("4-digit postcode"), "category" to strProp("Category, e.g. cafe"), "radiusKm" to numProp("Radius in km, 1 to 25")), listOf("suburb", "postcode")))
    arr.put(toolDef(OzToolNames.SNAPSHOT_CREATE, "Freeze accepted businesses into a generation snapshot.", props(), emptyList()))
    arr.put(toolDef(OzToolNames.SETTINGS_TEST, "Test the hosted endpoint connection.", props(), emptyList()))
    arr.put(toolDef(OzToolNames.AUDIT_LIST, "List recent Oz audit actions.", props(), emptyList()))
    arr.put(toolDef(OzToolNames.BSB_VALIDATE, "Validate and decode an AU BSB offline.", props("bsb" to strProp("BSB, e.g. 062-000")), listOf("bsb")))
    arr.put(toolDef(OzToolNames.BSB_LOOKUP, "Look up BSB details online (BSBFinder). Requires user confirmation and online consent.", props("bsb" to strProp("BSB, e.g. 062-000")), listOf("bsb")))
    arr.put(toolDef(OzToolNames.BALANCE_CHECK, "Reconcile the active statement balances to the cent.", props(), emptyList()))
    arr.put(toolDef(OzToolNames.SCAM_CHECK, "Check a message for Australian scam patterns locally.", props("text" to strProp("Message text to check")), listOf("text")))
    arr.put(toolDef(OzToolNames.EXPORT_PREVIEW, "Preview a Xero/MYOB/QIF/CSV export of the active statement with an evidence manifest.", props("format" to strProp("XERO, MYOB_CSV, GENERIC_CSV or QIF")), emptyList()))
    arr.put(toolDef(OzToolNames.DOCTOR_RUN, "Run Oz self-diagnostics (endpoint key, consent, corpus, snapshots).", props(), emptyList()))
    arr.put(toolDef(OzToolNames.RESEARCH_PAYSLIP_CREDIT, "Research AU payslip-based credit options from public web pages. Requires user confirmation and online consent.", props("query" to strProp("Optional search query")), emptyList()))
    arr.put(toolDef(OzToolNames.BUDGET_SNAPSHOT, "Summarise top spend and recurring charges from the active statement (local).", props(), emptyList()))
    arr.put(toolDef(OzToolNames.MEMORY_CURATE, "Propose memory clean-up (duplicates/stale facts). Propose-only, writes nothing.", props(), emptyList()))
    arr.put(toolDef(OzToolNames.AUDIT_EXPLAIN, "Explain recent Oz actions from the audit log matching a question.", props("question" to strProp("Question, e.g. why did you scan?")), listOf("question")))
    arr.put(toolDef(OzToolNames.MONEY_PLAN, "Calculate safe-to-spend and a leftover split from the active statement (local, deterministic).", props("upcomingBills" to numProp("Upcoming bills total in dollars"), "daysLeft" to numProp("Days until next income"), "buffer" to numProp("Optional buffer in dollars")), emptyList()))
    arr.put(toolDef(OzToolNames.CHECKLIST_STATUS, "Show the starting-fresh checklist status (local).", props(), emptyList()))
    arr.put(toolDef(OzToolNames.CHECKLIST_SET, "Mark a starting-fresh checklist item done/undone. Requires user confirmation.", props("id" to strProp("Item id from checklist_status"), "done" to strProp("true or false")), listOf("id", "done")))
    arr.put(toolDef(OzToolNames.WEB_SEARCH, "Search the web (DuckDuckGo) and return public result titles/links/snippets. Requires user confirmation and online consent.", props("query" to strProp("Search query")), listOf("query")))
    arr.put(toolDef(OzToolNames.WEB_FETCH, "Fetch a public URL and return readable text (truncated). Requires user confirmation and online consent.", props("url" to strProp("https:// URL to fetch")), listOf("url")))
    arr.put(toolDef(OzToolNames.FILE_LIST, "List files in Oz sandbox storage (app-local).", props("path" to strProp("Relative folder path, default root")), emptyList()))
    arr.put(toolDef(OzToolNames.FILE_READ, "Read a text file from Oz sandbox storage (app-local).", props("path" to strProp("Relative file path")), listOf("path")))
    arr.put(toolDef(OzToolNames.FILE_WRITE, "Write a text file to Oz sandbox storage (app-local). Requires user confirmation.", props("path" to strProp("Relative file path"), "content" to strProp("Text content"), "append" to strProp("true to append, default false")), listOf("path", "content")))
    arr.put(toolDef(OzToolNames.FILE_DELETE, "Delete a file from Oz sandbox storage (app-local). Requires user confirmation.", props("path" to strProp("Relative file path")), listOf("path")))
    arr.put(toolDef(OzToolNames.FILE_DOWNLOAD, "Download a URL into Oz sandbox storage (app-local). Requires user confirmation and online consent.", props("url" to strProp("https:// URL"), "path" to strProp("Relative destination path")), listOf("url", "path")))
    arr.put(toolDef(OzToolNames.GUIDES_LIST, "List built-in and imported guides available in the app.", props(), emptyList()))
    arr.put(toolDef(OzToolNames.GUIDE_READ, "Read a guide by id/title (built-in or imported).", props("id" to strProp("Guide id or title")), listOf("id")))
    arr.put(toolDef(OzToolNames.NOTE_SAVE, "Save a note to Oz sandbox notes/. Requires user confirmation.", props("title" to strProp("Note title"), "content" to strProp("Note text")), listOf("title", "content")))
    arr.put(toolDef(OzToolNames.UNDO_LAST_WRITE, "Undo the last Oz sandbox file write (restores backup if available). Requires user confirmation.", props(), emptyList()))
    arr.put(toolDef(OzToolNames.EXPORT_REDACTED_PREVIEW, "Preview a redacted export of the active statement (masks account/BSB/name).", props("format" to strProp("XERO, MYOB_CSV, GENERIC_CSV or QIF")), emptyList()))
    arr.put(toolDef(OzToolNames.RECEIPT_DRAFT_CREATE, "Create a receipt draft in Paperwork from parsed fields. Requires user confirmation.", props("senderName" to strProp("Sender/business name"), "customerName" to strProp("Customer name"), "amount" to numProp("Amount in dollars"), "total" to numProp("Total in dollars"), "description" to strProp("Description"), "abn" to strProp("Sender ABN")), listOf("senderName", "customerName", "amount")))
    arr.put(toolDef(OzToolNames.INCOME_DRAFT_CREATE, "Create an income summary draft in Paperwork from parsed fields. Requires user confirmation.", props("personName" to strProp("Person name"), "payerName" to strProp("Payer name"), "gross" to numProp("Gross dollars"), "tax" to numProp("Tax withheld dollars"), "superAmount" to numProp("Super dollars"), "periodFrom" to strProp("dd/MM/yyyy"), "periodTo" to strProp("dd/MM/yyyy")), listOf("personName", "payerName", "gross")))
    arr.put(toolDef(OzToolNames.PAYSLIP_DRAFT_CREATE, "Create a payslip draft (and save to library) from parsed fields. Requires user confirmation.", props("employeeName" to strProp("Employee name"), "employerName" to strProp("Employer name"), "hours" to numProp("Hours"), "hourlyRate" to numProp("Hourly rate dollars"), "tax" to numProp("PAYG tax dollars"), "abn" to strProp("Employer ABN")), listOf("employeeName", "employerName", "hours", "hourlyRate")))
    arr.put(toolDef(OzToolNames.OCR_EXTRACT_TEXT, "Extract text from an image file in Oz sandbox using on-device ML Kit OCR. Requires user confirmation.", props("path" to strProp("Relative image path in sandbox (png/jpg)")), listOf("path")))
    arr.put(toolDef(OzToolNames.UNDO_LAST_DRAFT, "Undo the last Oz-created draft (receipt/income/payslip). Requires user confirmation.", props(), emptyList()))
    arr.put(toolDef(OzToolNames.RECEIPT_DRAFT_PREVIEW, "Preview a receipt draft (no save). Returns validation + formatted summary.", props("senderName" to strProp("Sender/business name"), "customerName" to strProp("Customer name"), "amount" to numProp("Amount in dollars"), "total" to numProp("Total in dollars"), "description" to strProp("Description"), "abn" to strProp("Sender ABN")), listOf("senderName", "customerName", "amount")))
    arr.put(toolDef(OzToolNames.INCOME_DRAFT_PREVIEW, "Preview an income summary draft (no save). Returns validation + formatted summary.", props("personName" to strProp("Person name"), "payerName" to strProp("Payer name"), "gross" to numProp("Gross dollars"), "tax" to numProp("Tax withheld dollars"), "superAmount" to numProp("Super dollars"), "periodFrom" to strProp("dd/MM/yyyy"), "periodTo" to strProp("dd/MM/yyyy")), listOf("personName", "payerName", "gross")))
    arr.put(toolDef(OzToolNames.PAYSLIP_DRAFT_PREVIEW, "Preview a payslip draft (no save). Returns calculated gross/net/super and 3 weekly dates.", props("employeeName" to strProp("Employee name"), "employerName" to strProp("Employer name"), "hours" to numProp("Hours"), "hourlyRate" to numProp("Hourly rate dollars"), "tax" to numProp("PAYG tax dollars"), "abn" to strProp("Employer ABN")), listOf("employeeName", "employerName", "hours", "hourlyRate")))
    arr.put(toolDef(OzToolNames.ACTION_TIMELINE, "Show recent Oz action timeline (tool/action, detail, hash) for audit/review.", props("limit" to numProp("Max entries, default 20")), emptyList()))
    arr.put(toolDef(OzToolNames.UNDO_LAST_SANDBOX, "Undo last sandbox import/delete (restores previous file when available). Requires user confirmation.", props(), emptyList()))
    arr.put(toolDef(OzToolNames.PDF_RENDER_PAGE, "Render a PDF page from sandbox to a PNG image in sandbox (for OCR). Requires user confirmation.", props("path" to strProp("Relative PDF path"), "page" to numProp("Page number, 1-based (default 1)"), "out" to strProp("Output PNG path (default <name>_page1.png)")), listOf("path")))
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
/** Pure sandbox path resolution: only allow paths that stay inside [root]. */
@Suppress("ReturnCount")
internal fun safeSandboxFile(root: java.io.File?, rel: String): java.io.File? {
    if (rel.isBlank()) return root
    if (root == null) return null
    if (java.io.File(rel).isAbsolute) return null
    val clean = rel.trim().trimStart('/')
    if (clean.isEmpty()) return root
    val target = runCatching { java.io.File(root, clean).canonicalFile }.getOrNull() ?: return null
    val rootPath = root.canonicalPath
    return if (target.path == rootPath || target.path.startsWith(rootPath + java.io.File.separator)) target else null
}

/** True for localhost / link-local / RFC1918 hosts, .local mDNS, file: and content: schemes. */
internal fun isLocalUrl(url: String): Boolean {
    val lower = url.lowercase()
    val host = runCatching { java.net.URI(url).host?.lowercase().orEmpty() }.getOrDefault("")
    val blocked = host == "localhost" || host == "127.0.0.1" || host == "::1" ||
        host.startsWith("10.") || host.startsWith("192.168.") || host.startsWith("169.254.") ||
        host.startsWith("172.16.") || host.startsWith("172.17.") || host.startsWith("172.18.") ||
        host.startsWith("172.19.") || host.startsWith("172.2") || host.startsWith("172.30.") || host.startsWith("172.31.") ||
        host.endsWith(".local")
    return blocked || lower.startsWith("file:") || lower.startsWith("content:")
}

class OzToolExecutor(
    private val store: OzMemoryStore,
    private val scout: OzScout,
    private val client: OzClient,
    private val configProvider: () -> OzConfig,
    private val apiKeyProvider: () -> String,
    private val addressProvider: () -> Triple<String, String, String>,
    private val statementProvider: () -> Statement? = { null },
    private val sandboxRootProvider: () -> File? = { null },
    private val guidesProvider: () -> List<Pair<String, String>> = { emptyList() },
    private val createReceiptDraft: ((JSONObject) -> String)? = null,
    private val createIncomeDraft: ((JSONObject) -> String)? = null,
    private val createPayslipDraft: ((JSONObject) -> String)? = null,
    private val undoLastDraftAction: (() -> String)? = null,
) {
    suspend fun execute(call: OzToolCall): String {
        val args = runCatching { JSONObject(call.arguments.ifBlank { "{}" }) }.getOrDefault(JSONObject())
        val result = when (call.name) {
            OzToolNames.MEMORY_GET -> memoryGet(args)
            OzToolNames.MEMORY_SET -> memorySet(args)
            OzToolNames.CORPUS_SEARCH -> corpusSearch(args)
            OzToolNames.PLACES_SCAN -> placesScan(args)
            OzToolNames.SNAPSHOT_CREATE -> snapshotCreate()
            OzToolNames.SETTINGS_TEST -> settingsTest()
            OzToolNames.AUDIT_LIST -> auditList()
            OzToolNames.BSB_VALIDATE -> bsbValidate(args)
            OzToolNames.BSB_LOOKUP -> bsbLookup(args)
            OzToolNames.BALANCE_CHECK -> balanceCheck()
            OzToolNames.SCAM_CHECK -> scamCheck(args)
            OzToolNames.EXPORT_PREVIEW -> exportPreview(args)
            OzToolNames.DOCTOR_RUN -> doctorRun()
            OzToolNames.RESEARCH_PAYSLIP_CREDIT -> researchPayslipCredit(args)
            OzToolNames.BUDGET_SNAPSHOT -> budgetSnapshot()
            OzToolNames.MEMORY_CURATE -> memoryCurate()
            OzToolNames.AUDIT_EXPLAIN -> auditExplain(args)
            OzToolNames.MONEY_PLAN -> moneyPlan(args)
            OzToolNames.CHECKLIST_STATUS -> checklistStatus()
            OzToolNames.CHECKLIST_SET -> checklistSet(args)
            OzToolNames.WEB_SEARCH -> webSearch(args)
            OzToolNames.WEB_FETCH -> webFetch(args)
            OzToolNames.FILE_LIST -> fileList(args)
            OzToolNames.FILE_READ -> fileRead(args)
            OzToolNames.FILE_WRITE -> fileWrite(args)
            OzToolNames.FILE_DELETE -> fileDelete(args)
            OzToolNames.FILE_DOWNLOAD -> fileDownload(args)
            OzToolNames.GUIDES_LIST -> guidesList()
            OzToolNames.GUIDE_READ -> guideRead(args)
            OzToolNames.NOTE_SAVE -> noteSave(args)
            OzToolNames.UNDO_LAST_WRITE -> undoLastWrite()
            OzToolNames.EXPORT_REDACTED_PREVIEW -> exportRedactedPreview(args)
            OzToolNames.RECEIPT_DRAFT_CREATE -> createReceiptDraft?.invoke(args) ?: "Receipt draft action unavailable."
            OzToolNames.INCOME_DRAFT_CREATE -> createIncomeDraft?.invoke(args) ?: "Income draft action unavailable."
            OzToolNames.PAYSLIP_DRAFT_CREATE -> createPayslipDraft?.invoke(args) ?: "Payslip draft action unavailable."
            OzToolNames.OCR_EXTRACT_TEXT -> ocrExtractText(args)
            OzToolNames.UNDO_LAST_DRAFT -> undoLastDraft()
            OzToolNames.RECEIPT_DRAFT_PREVIEW -> receiptDraftPreview(args)
            OzToolNames.INCOME_DRAFT_PREVIEW -> incomeDraftPreview(args)
            OzToolNames.PAYSLIP_DRAFT_PREVIEW -> payslipDraftPreview(args)
            OzToolNames.ACTION_TIMELINE -> actionTimeline(args)
            OzToolNames.UNDO_LAST_SANDBOX -> undoLastSandbox()
            OzToolNames.PDF_RENDER_PAGE -> pdfRenderPage(args)
            else -> "Unknown tool: ${call.name}"
        }
        store.appendLog("tool:${call.name}", OzHash.sha256(call.arguments.take(500)), result.take(200))
        return result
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


    private fun bsbValidate(args: JSONObject): String {
        val parts = AuBsb.decode(args.optString("bsb"))
        val result = if (parts == null) {
            "Invalid BSB. Australian BSBs are 6 digits (NNN-NNN)."
        } else {
            "BSB ${parts.formatted}: bank code ${parts.bankCode}" +
                (parts.bankHint?.let { " ($it)" }.orEmpty()) +
                ", state code ${parts.stateCode}, branch ${parts.branchCode}."
        }
        return result
    }

    private suspend fun bsbLookup(args: JSONObject): String {
        val formatted = AuBsb.format(args.optString("bsb"))
        val gate = onlineGate()
        val result = when {
            formatted == null -> "Invalid BSB. Australian BSBs are 6 digits (NNN-NNN)."
            gate != null -> gate
            else -> fetchBsbDetails(formatted)
        }
        return result
    }

    private suspend fun fetchBsbDetails(formatted: String): String {
        val body = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            getText("https://bsbfinder.com/api/bsb/${URLEncoder.encode(formatted, "UTF-8")}")
        }
        val obj = body?.let { runCatching { JSONObject(it) }.getOrNull() }
        val bits = listOf("bank", "branch", "address", "state", "suburb", "postcode")
            .mapNotNull { key -> obj?.optString(key)?.ifBlank { null }?.let { "$key: $it" } }
        val result = when {
            body == null -> "BSB lookup failed (network or provider error)."
            obj == null -> "BSB lookup returned no details for $formatted."
            bits.isEmpty() -> "No details found for $formatted."
            else -> "BSB $formatted — " + bits.joinToString("; ")
        }
        return result
    }

    private fun onlineGate(): String? {
        val cfg = configProvider()
        val ready = cfg.enabled && cfg.onlineConsent && cfg.useOnlineDiscovery
        return when {
            !cfg.enabled -> "Oz is off. Enable Oz in Settings first."
            !cfg.onlineConsent -> "Online consent is off. Enable it in Settings first."
            !cfg.useOnlineDiscovery -> "Online discovery is disabled in Settings."
            !ready -> "Online lookup is not ready."
            else -> null
        }
    }

    private fun blockedUrl(url: String): String? {
        if (isLocalUrl(url) || url.lowercase().startsWith("file:") || url.lowercase().startsWith("content:")) return "Blocked local/private URL."
        return null
    }

    private fun balanceCheck(): String {
        val statement = statementProvider()
        val result = if (statement == null) {
            "No active statement. Open Statements, generate or import one, then ask again."
        } else {
            val recon = BalanceReconciler.reconcileStatement(statement)
            if (recon.ok) {
                "Balances reconcile to the cent across ${statement.transactions.size} transactions."
            } else {
                "Balance mismatch at row ${recon.firstMismatchIndex + 1}: expected ${AuMoney.formatCents(recon.expectedCents)}, shows ${AuMoney.formatCents(recon.actualCents)}."
            }
        }
        return result
    }

    private fun scamCheck(args: JSONObject): String {
        val text = args.optString("text").trim()
        if (text.isBlank()) return "No text provided to check."
        val report = ScamChecker.check(text)
        val head = "${report.verdict.heading} (score ${report.score})"
        val lines = report.signals.take(8).map { "- ${it.title}: ${it.why}" }
        val result = if (lines.isEmpty()) "$head. No scam patterns matched." else head + ".\n" + lines.joinToString("\n")
        return result
    }

    private fun exportPreview(args: JSONObject): String {
        val statement = statementProvider()
        if (statement == null) return "No active statement to export. Open Statements first."
        val formatName = args.optString("format", StatementExportFormat.XERO.name).uppercase()
        val format = runCatching { StatementExportFormat.valueOf(formatName) }.getOrDefault(StatementExportFormat.XERO)
        val content = StatementCsvExporter.export(statement, format)
        val manifest = EvidenceManifest.build("export_preview", content, listOf("format=$formatName", "rows=${statement.transactions.size}"))
        store.putFact("last_export_manifest_hash", EvidenceManifest.hashOf(manifest), "oz-tool")
        val lines = content.lines()
        val head = lines.take(6).joinToString("\n")
        return "$head\n… ${lines.size} lines total (${format.label}). Manifest hash ${EvidenceManifest.hashOf(manifest).take(12)} recorded."
    }

    private fun doctorRun(): String {
        val cfg = configProvider()
        val keyPresent = apiKeyProvider().isNotBlank()
        val lines = listOf(
            "Oz enabled: ${cfg.enabled}",
            "API key saved: $keyPresent",
            "Online consent: ${cfg.onlineConsent}",
            "Online discovery: ${cfg.useOnlineDiscovery}",
            "Endpoint: ${cfg.baseUrl} · model ${cfg.model}",
            "Corpus: ${store.loadCorpus().count { it.accepted }} accepted, ${store.loadCorpus().count { !it.accepted }} pending",
            "Snapshots: ${store.loadSnapshots().size}",
            "Last export manifest: ${store.getFact("last_export_manifest_hash") ?: "none"}",
        )
        return lines.joinToString("\n")
    }

    private fun budgetSnapshot(): String {
        val statement = statementProvider()
        if (statement == null) return "No active statement. Open Statements first."
        val top = SubscriptionDetector.topSpend(statement.transactions, 5)
        val recurring = SubscriptionDetector.recurring(statement.transactions)
        val parts = mutableListOf<String>()
        parts += "Money in ${AuMoney.formatCents(AuMoney.toCents(statement.totalCredit))}, money out ${AuMoney.formatCents(AuMoney.toCents(statement.totalDebit))}."
        if (top.isNotEmpty()) parts += "Top spend: " + top.joinToString("; ") { "${it.name} ${AuMoney.formatCents(it.totalCents)}" } + "."
        if (recurring.isNotEmpty()) parts += "Recurring: " + recurring.take(5).joinToString("; ") { "${it.name} avg ${AuMoney.formatCents(it.averageCents)} x${it.count}" } + "."
        return parts.joinToString(" ")
    }

    private fun memoryCurate(): String {
        val facts = store.loadFacts()
        val dupValues = facts.groupBy { it.value }.filterValues { it.size > 1 }
        val addressKeys = listOf("address.suburb", "address.postcode", "address.state", "address.lat", "address.lon")
        val lines = mutableListOf("Memory holds ${facts.size} fact(s). Proposals only — nothing changed.")
        if (dupValues.isNotEmpty()) lines += "Possible duplicates by value: " + dupValues.keys.joinToString(", ") + "."
        val present = addressKeys.filter { key -> facts.any { it.key == key } }
        if (present.isNotEmpty()) lines += "Address facts present: " + present.joinToString(", ") + "."
        return lines.joinToString("\n")
    }

    private fun moneyPlan(args: JSONObject): String {
        val statement = statementProvider()
        val closingCents = if (statement != null) AuMoney.toCents(statement.closingBalance) else 0L
        val upcoming = AuMoney.toCents(args.optDouble("upcomingBills", 0.0).coerceAtLeast(0.0))
        val days = args.optInt("daysLeft", 0).coerceAtLeast(0)
        val buffer = AuMoney.toCents(args.optDouble("buffer", 0.0).coerceAtLeast(0.0))
        val safe = com.desiigna.statement.core.money.MoneyPlanner.safeToSpend(closingCents, upcoming, days, buffer)
        val leftover = com.desiigna.statement.core.money.MoneyPlanner.splitLeftover(safe.safeTotalCents)
        val lines = mutableListOf<String>()
        lines += if (statement != null) "Active statement closing balance: ${AuMoney.formatCents(closingCents)}." else "No active statement loaded; using $0.00 closing balance."
        lines += safe.summary
        if (safe.safeTotalCents > 0) lines += leftover.summary
        return lines.joinToString(" ")
    }

    private fun checklistStatus(): String {
        val facts = store.loadFacts().associate { it.key to it.value }
        val items = com.desiigna.statement.core.money.StartingFreshChecklist.items
        val done = items.count { com.desiigna.statement.core.money.StartingFreshChecklist.isDone(facts, it.id) }
        val lines = mutableListOf("Starting fresh checklist ($done/${items.size} done):")
        items.forEach { item ->
            val mark = if (com.desiigna.statement.core.money.StartingFreshChecklist.isDone(facts, item.id)) "[x]" else "[ ]"
            lines += "$mark ${item.id}: ${item.label}"
        }
        return lines.joinToString("\n")
    }

    private fun checklistSet(args: JSONObject): String {
        val id = args.optString("id").trim()
        val item = com.desiigna.statement.core.money.StartingFreshChecklist.items.firstOrNull { it.id == id }
        if (item == null) return "Unknown checklist id '$id'. Use checklist_status to see valid ids."
        val done = args.optString("done").trim().lowercase() in setOf("true", "1", "yes", "done")
        store.putFact(com.desiigna.statement.core.money.StartingFreshChecklist.FACT_PREFIX + id, if (done) "1" else "0", "oz-tool")
        return "Checklist '${item.label}' marked ${if (done) "done" else "not done"}."
    }

    private fun auditExplain(args: JSONObject): String {
        val question = args.optString("question").lowercase()
        val words = question.split(Regex("\\s+")).filter { it.length > 3 }
        val entries = store.loadLog().takeLast(30)
        val hits = entries.filter { entry ->
            val hay = "${entry.action} ${entry.detail}".lowercase()
            words.any { hay.contains(it) }
        }
        val shown = hits.ifEmpty { entries.takeLast(10) }
        val result = if (shown.isEmpty()) {
            "No audit entries yet."
        } else {
            shown.joinToString("\n") { "- ${it.action}: ${it.detail}" }
        }
        return result
    }

    private suspend fun researchPayslipCredit(args: JSONObject): String {
        val gate = onlineGate()
        if (gate != null) return gate
        val query = args.optString("query").ifBlank { "Australia personal loan payslip documents bank statements required" }
        val html = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            getText("https://html.duckduckgo.com/html/?q=" + URLEncoder.encode(query, "UTF-8"))
        }
        val results = parseSearchHtml(html.orEmpty())
        val result = if (results.isEmpty()) {
            "Web search returned no readable results. Starter leads to verify on official sites: Money3, Beforepay, MyPayNow, Wallet Wizard — check each site's documents page for payslip vs bank-statement requirements."
        } else {
            "Public results for '$query' (verify on each official site):\n" + results.joinToString("\n") { "- ${it.first} — ${it.second}" }
        }
        return result
    }

    private fun parseSearchHtml(html: String): List<Pair<String, String>> {
        val anchor = Regex("""<a[^>]+class="result__a"[^>]+href="([^"]+)"[^>]*>(.*?)</a>""", RegexOption.DOT_MATCHES_ALL)
        val anchor2 = Regex("""<a[^>]+href="([^"]+)"[^>]+class="result__a"[^>]*>(.*?)</a>""", RegexOption.DOT_MATCHES_ALL)
        val matches = (anchor.findAll(html).toList() + anchor2.findAll(html).toList()).take(6)
        return matches.mapNotNull { match ->
            val href = decodeRedirect(match.groupValues.getOrNull(1).orEmpty())
            val title = match.groupValues.getOrNull(2).orEmpty().replace(Regex("<[^>]+>"), "").trim()
            if (href.isBlank() || title.isBlank()) null else title to href
        }
    }

    private fun decodeRedirect(href: String): String {
        val marker = "uddg="
        val idx = href.indexOf(marker)
        if (idx < 0) return href
        val encoded = href.substring(idx + marker.length).substringBefore("&")
        return runCatching { URLDecoder.decode(encoded, "UTF-8") }.getOrDefault(href)
    }

    private fun getText(urlStr: String): String? {
        val conn = URL(urlStr).openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.connectTimeout = 10000
        conn.readTimeout = 15000
        conn.setRequestProperty("User-Agent", "PiraxOz/1.0")
        conn.setRequestProperty("Accept", "text/html, application/json")
        return try {
            val stream = if (conn.responseCode in 200..299) conn.inputStream else return null
            stream.bufferedReader()?.use { it.readText() }
        } catch (e: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }


    private suspend fun webSearch(args: JSONObject): String {
        val gate = onlineGate()
        val query = args.optString("query").trim()
        return when {
            gate != null -> gate
            query.isBlank() -> "Missing query."
            else -> {
                val html = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    getText("https://html.duckduckgo.com/html/?q=" + URLEncoder.encode(query, "UTF-8"))
                }
                val results = parseSearchHtml(html.orEmpty())
                store.appendLog("web_search", OzHash.sha256(query), "q=$query hits=${results.size}")
                if (results.isEmpty()) {
                    "No readable web results for '$query'."
                } else {
                    val summary = results.joinToString("\n") { "- ${it.first} — ${it.second}" }
                    store.putFact("last_web_search_query", query.take(120), "oz-tool")
                    store.putFact("last_web_search_top", (results.firstOrNull()?.second ?: "").take(200), "oz-tool")
                    runCatching {
                        val root = sandboxRoot()
                        if (root != null) {
                            root.mkdirs()
                            val safe = query.replace(Regex("[^A-Za-z0-9._ -]"), "_").take(40).trim().ifBlank { "search" }
                            val f = File(root, "search_${System.currentTimeMillis()}_$safe.txt")
                            f.writeText("query: $query\n\n" + results.joinToString("\n\n") { "title: ${it.first}\nurl: ${it.second}" })
                        }
                    }
                    "Web results for '$query':\n$summary"
                }
            }
        }
    }

    private suspend fun webFetch(args: JSONObject): String {
        val gate = onlineGate()
        val url = args.optString("url").trim()
        return when {
            gate != null -> gate
            !url.startsWith("https://") && !url.startsWith("http://") -> "URL must start with http:// or https://"
            else -> {
                val body = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { getText(url) }
                if (body.isNullOrBlank()) {
                    "Could not fetch $url"
                } else {
                    val text = body.replace(Regex("<script[\\s\\S]*?</script>", RegexOption.IGNORE_CASE), " ")
                        .replace(Regex("<style[\\s\\S]*?</style>", RegexOption.IGNORE_CASE), " ")
                        .replace(Regex("<[^>]+>"), " ")
                        .replace(Regex("\\s+"), " ")
                        .trim()
                    val clipped = if (text.length > 4000) text.take(4000) + " …(truncated)" else text
                    store.appendLog("web_fetch", OzHash.sha256(url), "url=${url.take(120)} chars=${text.length}")
                    store.putFact("last_web_fetch_url", url.take(200), "oz-tool")
                    "Fetched $url\n$clipped"
                }
            }
        }
    }

    private fun sandboxRoot(): File? = sandboxRootProvider()?.apply { mkdirs() }

    private fun resolveSandbox(pathArg: String): File? = safeSandboxFile(sandboxRoot(), pathArg)

    private fun fileList(args: JSONObject): String {
        val dir = resolveSandbox(args.optString("path", ""))
        val result = when {
            dir == null -> "File sandbox unavailable."
            !dir.exists() -> "No such folder: ${dir.name}"
            !dir.isDirectory -> "Not a folder: ${dir.name}"
            else -> {
                val items = dir.listFiles()?.sortedBy { it.name }?.take(100).orEmpty()
                if (items.isEmpty()) {
                    "Folder is empty."
                } else {
                    items.joinToString("\n") { (if (it.isDirectory) "[dir] " else "[file] ") + it.name + if (it.isFile) " (${it.length()} bytes)" else "" }
                }
            }
        }
        return result
    }

    private fun fileRead(args: JSONObject): String {
        val file = resolveSandbox(args.optString("path"))
        return when {
            file == null -> "Invalid path."
            !file.exists() || !file.isFile -> "File not found."
            else -> runCatching {
                val text = file.readText()
                if (text.length > 6000) text.take(6000) + "\n…(truncated)" else text
            }.getOrElse { "Could not read file: ${it.message}" }
        }
    }

    private fun fileWrite(args: JSONObject): String {
        val file = resolveSandbox(args.optString("path")) ?: return "Invalid path."
        val content = args.optString("content")
        val append = args.optString("append").equals("true", true)
        file.parentFile?.mkdirs()
        return runCatching {
            val root = sandboxRoot()
            if (root != null && file.exists()) {
                val bak = File(root, ".undo_last_write.bak")
                val meta = File(root, ".undo_last_write.path")
                bak.writeText(file.readText())
                meta.writeText(file.canonicalPath)
            }
            if (append) file.appendText(content) else file.writeText(content)
            store.appendLog("file_write", OzHash.sha256(content), "path=${file.name} bytes=${file.length()} append=$append")
            "Wrote ${file.name} (${file.length()} bytes)."
        }.getOrElse { "Could not write file: ${it.message}" }
    }

    private fun fileDelete(args: JSONObject): String {
        val file = resolveSandbox(args.optString("path"))
        return when {
            file == null -> "Invalid path."
            !file.exists() -> "File not found."
            else -> runCatching {
                val root = sandboxRoot()
                if (root != null) {
                    val prev = File(root, ".undo_last_sandbox_prev.bin")
                    prev.writeBytes(file.readBytes())
                    File(root, ".undo_last_sandbox.json").writeText("""{"op":"delete","path":"${file.relativeTo(root).path}","hadPrev":true}""")
                }
                file.delete()
                store.appendLog("file_delete", OzHash.sha256(file.name), "path=${file.name}")
                "Deleted ${file.name}."
            }.getOrElse { "Could not delete ${file.name}: ${it.message}" }
        }
    }

    private suspend fun fileDownload(args: JSONObject): String {
        val gate = onlineGate()
        val url = args.optString("url").trim()
        val file = if (gate == null) resolveSandbox(args.optString("path")) else null
        return when {
            gate != null -> gate
            !url.startsWith("https://") && !url.startsWith("http://") -> "URL must start with http:// or https://"
            blockedUrl(url) != null -> blockedUrl(url) ?: "Blocked URL."
            file == null -> "Invalid path."
            else -> {
                file.parentFile?.mkdirs()
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching {
                        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                            requestMethod = "GET"
                            connectTimeout = 10000
                            readTimeout = 20000
                            setRequestProperty("User-Agent", "Pirax/1.0")
                        }
                        val maxBytes = 10L * 1024L * 1024L
                        var total = 0L
                        val digest = java.security.MessageDigest.getInstance("SHA-256")
                        conn.inputStream.use { input ->
                            file.outputStream().use { out ->
                                val buf = ByteArray(8192)
                                while (true) {
                                    val n = input.read(buf)
                                    if (n <= 0) break
                                    total += n
                                    if (total > maxBytes) error("File too large (max 10 MB)")
                                    digest.update(buf, 0, n)
                                    out.write(buf, 0, n)
                                }
                            }
                        }
                        conn.disconnect()
                        val hash = digest.digest().joinToString("") { b -> "%02x".format(java.util.Locale.US, b) }.take(16)
                        store.appendLog("file_download", OzHash.sha256(url), "path=${file.name} bytes=$total sha256=$hash")
                        "Downloaded to ${file.name} ($total bytes, sha256:$hash)."
                    }.getOrElse {
                        runCatching { if (file.exists()) file.delete() }
                        "Download failed: ${it.message}"
                    }
                }
            }
        }
    }
    private fun noteSave(args: JSONObject): String {
        val title = args.optString("title").trim().ifBlank { "note" }.replace(Regex("[^A-Za-z0-9._ -]"), "_")
        val content = args.optString("content")
        val file = resolveSandbox("notes/$title.txt") ?: return "Invalid path."
        file.parentFile?.mkdirs()
        return runCatching {
            file.writeText(content)
            store.appendLog("note_save", OzHash.sha256(content), "path=${file.name}")
            "Saved note ${file.name} (${file.length()} bytes)."
        }.getOrElse { "Could not save note: ${it.message}" }
    }

    private fun undoLastWrite(): String {
        val root = sandboxRoot() ?: return "File sandbox unavailable."
        val bak = File(root, ".undo_last_write.bak")
        val meta = File(root, ".undo_last_write.path")
        val targetPath = runCatching { meta.readText().trim() }.getOrNull()
        val result = when {
            !bak.exists() || targetPath.isNullOrBlank() -> "No file write to undo."
            !targetPath.startsWith(root.canonicalPath + File.separator) -> "Undo target is outside sandbox."
            else -> {
                val target = File(targetPath)
                target.parentFile?.mkdirs()
                target.writeText(bak.readText())
                store.appendLog("undo_last_write", OzHash.sha256(targetPath), "path=${target.name}")
                bak.delete()
                meta.delete()
                "Restored ${target.name}."
            }
        }
        return result
    }

    private fun exportRedactedPreview(args: JSONObject): String {
        val statement = statementProvider()
        if (statement == null) return "No active statement. Open Statements first."
        val formatName = args.optString("format", "XERO").uppercase().trim()
        val format = StatementExportFormat.values().firstOrNull { it.name == formatName } ?: StatementExportFormat.XERO
        val redacted = statement.copy(
            details = statement.details.copy(
                accountHolder = "REDACTED",
                bsb = "000-000",
                accountNumber = "XXXX0000",
                addressLine1 = "REDACTED",
                addressLine2 = "",
                customerEmail = "",
                customerPhone = "",
            )
        )
        val content = StatementCsvExporter.export(redacted, format)
        val manifest = EvidenceManifest.build("export_redacted_preview", content, listOf("format=$formatName", "rows=${redacted.transactions.size}", "redacted=true"))
        store.putFact("last_export_manifest_hash", EvidenceManifest.hashOf(manifest), "oz-tool")
        store.appendLog("export_redacted_preview", OzHash.sha256(content), "format=$formatName")
        val lines = content.lines()
        val head = lines.take(6).joinToString("\n")
        return "$head\n… ${lines.size} lines total (${format.label}, redacted). Manifest hash ${EvidenceManifest.hashOf(manifest).take(12)} recorded."
    }

    private suspend fun ocrExtractText(args: JSONObject): String {
        val file = resolveSandbox(args.optString("path"))
        return when {
            file == null -> "Invalid path."
            !file.exists() || !file.isFile -> "File not found: ${args.optString("path")}"
            else -> kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    val bitmap = android.graphics.BitmapFactory.decodeFile(file.absolutePath)
                    if (bitmap == null) {
                        "Could not decode image: ${file.name}"
                    } else {
                        val image = com.google.mlkit.vision.common.InputImage.fromBitmap(bitmap, 0)
                        val recognizer = com.google.mlkit.vision.text.TextRecognition.getClient(
                            com.google.mlkit.vision.text.latin.TextRecognizerOptions.DEFAULT_OPTIONS
                        )
                        val task = recognizer.process(image)
                        val latch = java.util.concurrent.CountDownLatch(1)
                        var text = ""
                        var err: Exception? = null
                        task.addOnSuccessListener { result -> text = result.text; latch.countDown() }
                            .addOnFailureListener { e -> err = e; latch.countDown() }
                        latch.await(20, java.util.concurrent.TimeUnit.SECONDS)
                        recognizer.close()
                        bitmap.recycle()
                        when {
                            err != null -> "OCR failed: ${err?.message}"
                            text.isBlank() -> "No text detected in ${file.name}."
                            else -> {
                                val clipped = if (text.length > 6000) text.take(6000) + " …(truncated)" else text
                                store.appendLog("ocr_extract_text", OzHash.sha256(text), "path=${file.name} chars=${text.length}")
                                "OCR (${file.name}):\n$clipped"
                            }
                        }
                    }
                }.getOrElse { "OCR unavailable: ${it.message}" }
            }
        }
    }

    @Suppress("ReturnCount")
    private fun receiptDraftPreview(args: JSONObject): String {
        val amount = ((args.optDouble("amount", 0.0)) * 100).toLong()
        val total = ((args.optDouble("total", args.optDouble("amount", 0.0))) * 100).toLong()
        val receipt = com.desiigna.statement.data.Receipt(
            senderName = args.optString("senderName"),
            senderAbn = args.optString("abn"),
            customerName = args.optString("customerName"),
            description = args.optString("description"),
            amountCents = amount,
            totalCents = total,
        )
        val errs = com.desiigna.statement.data.ReceiptValidator.validate(receipt)
        return if (errs.isNotEmpty()) "Receipt draft invalid: ${errs.joinToString("; ")}" else {
            "RECEIPT DRAFT PREVIEW\nSender: ${receipt.senderName}\nABN: ${receipt.senderAbn.ifBlank { "(none)" }}\nCustomer: ${receipt.customerName}\nDescription: ${receipt.description.ifBlank { "(none)" }}\nAmount: ${com.desiigna.statement.core.au.AuMoney.formatCents(receipt.amountCents)}\nTotal: ${com.desiigna.statement.core.au.AuMoney.formatCents(receipt.totalCents)}\nUse receipt_draft_create to save."
        }
    }

    private fun incomeDraftPreview(args: JSONObject): String {
        val summary = com.desiigna.statement.data.IncomeSummary(
            personName = args.optString("personName"),
            payerName = args.optString("payerName"),
            payerAbn = args.optString("payerAbn"),
            periodFrom = args.optString("periodFrom"),
            periodTo = args.optString("periodTo"),
            grossCents = ((args.optDouble("gross", 0.0)) * 100).toLong(),
            taxCents = ((args.optDouble("tax", 0.0)) * 100).toLong(),
            superCents = ((args.optDouble("superAmount", 0.0)) * 100).toLong(),
        )
        val errs = com.desiigna.statement.data.IncomeSummaryValidator.validate(summary)
        return if (errs.isNotEmpty()) "Income draft invalid: ${errs.joinToString("; ")}" else {
            "INCOME DRAFT PREVIEW\nPerson: ${summary.personName}\nPayer: ${summary.payerName}\nPeriod: ${summary.periodFrom} to ${summary.periodTo}\nGross: ${com.desiigna.statement.core.au.AuMoney.formatCents(summary.grossCents)}\nTax: ${com.desiigna.statement.core.au.AuMoney.formatCents(summary.taxCents)}\nSuper: ${com.desiigna.statement.core.au.AuMoney.formatCents(summary.superCents)}\nNet: ${com.desiigna.statement.core.au.AuMoney.formatCents(summary.netCents)}\nUse income_draft_create to save."
        }
    }

    private fun payslipDraftPreview(args: JSONObject): String {
        val base = com.desiigna.statement.data.Payslip(
            employeeName = args.optString("employeeName"),
            employerName = args.optString("employerName"),
            employerAbn = args.optString("abn"),
            hours = args.optDouble("hours", 0.0),
            hourlyRateCents = ((args.optDouble("hourlyRate", 0.0)) * 100).toLong(),
            taxWithheldCents = ((args.optDouble("tax", 0.0)) * 100).toLong(),
        )
        val calc = com.desiigna.statement.data.PayslipGenerator.magicCalc(base)
        val slips = com.desiigna.statement.data.PayslipGenerator.generateThree(calc)
        val dates = slips.joinToString(separator = ", ", transform = { it.periodEnd })
        return "PAYSLIP DRAFT PREVIEW\nEmployee: ${calc.employeeName}\nEmployer: ${calc.employerName}\nHours: ${calc.hours} @ ${com.desiigna.statement.core.au.AuMoney.formatCents(calc.hourlyRateCents)}/hr\nGross: ${com.desiigna.statement.core.au.AuMoney.formatCents(calc.grossCents)}\nTax: ${com.desiigna.statement.core.au.AuMoney.formatCents(calc.taxWithheldCents)}\nSuper: ${com.desiigna.statement.core.au.AuMoney.formatCents(calc.superCents)}\nNet: ${com.desiigna.statement.core.au.AuMoney.formatCents(calc.netCents)}\nDates: $dates\nUse payslip_draft_create to save 3 weekly payslips."
    }

    @Suppress("ReturnCount")
    private fun undoLastSandbox(): String {
        val root = sandboxRoot() ?: return "File sandbox unavailable."
        val marker = File(root, ".undo_last_sandbox.json")
        if (!marker.exists()) return "No sandbox import/delete to undo."
        val obj = runCatching { JSONObject(marker.readText()) }.getOrNull() ?: return "Undo marker unreadable."
        val op = obj.optString("op")
        val path = obj.optString("path")
        val target = resolveSandbox(path) ?: return "Invalid sandbox target."
        val prev = File(root, ".undo_last_sandbox_prev.bin")
        val result = when (op) {
            "import" -> {
                val hadPrev = obj.optBoolean("hadPrev", false)
                if (hadPrev && prev.exists()) {
                    target.writeBytes(prev.readBytes())
                    "Restored previous version of ${target.name}."
                } else {
                    if (target.exists()) target.delete()
                    "Removed imported ${target.name}."
                }
            }
            "delete" -> {
                if (prev.exists()) {
                    target.parentFile?.mkdirs()
                    target.writeBytes(prev.readBytes())
                    "Restored deleted ${target.name}."
                } else "No backup found for ${target.name}."
            }
            else -> "Unknown undo operation."
        }
        runCatching { marker.delete() }; runCatching { prev.delete() }
        store.appendLog("undo_last_sandbox", OzHash.sha256(path), "op=$op path=$path")
        return result
    }

    @Suppress("ReturnCount")
    private fun pdfRenderPage(args: JSONObject): String {
        val file = resolveSandbox(args.optString("path")) ?: return "Invalid path."
        if (!file.exists() || !file.isFile) return "File not found: ${args.optString("path")}"
        val pageIndex = (args.optInt("page", 1) - 1).coerceAtLeast(0)
        val outName = args.optString("out").trim().ifBlank { file.nameWithoutExtension + "_page${pageIndex + 1}.png" }
        val out = resolveSandbox(outName) ?: return "Invalid output path."
        return runCatching {
            val pfd = android.os.ParcelFileDescriptor.open(file, android.os.ParcelFileDescriptor.MODE_READ_ONLY)
            pfd.use { fd ->
                val renderer = android.graphics.pdf.PdfRenderer(fd)
                renderer.use { r ->
                    if (pageIndex >= r.pageCount) return@runCatching "Page out of range (pages: ${r.pageCount})."
                    val page = r.openPage(pageIndex)
                    page.use { pg ->
                        val scale = 2
                        val bitmap = android.graphics.Bitmap.createBitmap(pg.width * scale, pg.height * scale, android.graphics.Bitmap.Config.ARGB_8888)
                        bitmap.eraseColor(android.graphics.Color.WHITE)
                        pg.render(bitmap, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        out.parentFile?.mkdirs()
                        out.outputStream().use { os -> bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, os) }
                        bitmap.recycle()
                        store.appendLog("pdf_render_page", OzHash.sha256(file.name), "path=${file.name} page=${pageIndex + 1} out=${out.name}")
                        "Rendered ${file.name} page ${pageIndex + 1}/${r.pageCount} to ${out.name}."
                    }
                }
            }
        }.getOrElse { "PDF render failed: ${it.message}" }
    }

    private fun actionTimeline(args: JSONObject): String {
        val limit = args.optInt("limit", 20).coerceIn(1, 100)
        val entries = store.loadLog().takeLast(limit).reversed()
        if (entries.isEmpty()) return "No actions recorded."
        return "Action timeline (newest first):\n" + entries.joinToString("\n") { e ->
            "- ${e.action} | ${e.detail.take(120)} | hash=${e.hash.take(12)}"
        }
    }

    @Suppress("ReturnCount")
    private fun undoLastDraft(): String {
        val root = sandboxRoot() ?: return "File sandbox unavailable."
        val marker = File(root, ".undo_last_draft.txt")
        if (!marker.exists()) return "No draft to undo."
        val token = runCatching { marker.readText().trim() }.getOrDefault("")
        val result = undoLastDraftAction?.invoke() ?: "Undo draft action unavailable."
        runCatching { marker.delete() }
        store.appendLog("undo_last_draft", OzHash.sha256(token), "token=${token.take(80)}")
        return result
    }

    private fun guidesList(): String {
        val all = guidesProvider()
        if (all.isEmpty()) return "No guides available."
        return "Guides:\n" + all.joinToString("\n") { "- ${it.first}" }
    }

    private fun guideRead(args: JSONObject): String {
        val q = args.optString("id").trim().lowercase()
        val match = guidesProvider().firstOrNull { it.first.lowercase() == q || it.first.lowercase().contains(q) }
        return match?.second?.take(6000) ?: "Guide not found: ${args.optString("id")}"
    }

    private fun safeKey(raw: String): String? {
        val key = raw.trim().lowercase()
        val ok = key.length in 2..64 && key.matches(Regex("^[a-z][a-z0-9_.]*$"))
        return if (ok) key else null
    }
}
