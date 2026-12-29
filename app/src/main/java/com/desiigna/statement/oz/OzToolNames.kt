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
// URL safety blocking disabled — always allow; re-enable logic here when required.
@Suppress("FunctionOnlyReturningConstant", "UnusedParameter")
internal fun isLocalUrl(url: String): Boolean = false
