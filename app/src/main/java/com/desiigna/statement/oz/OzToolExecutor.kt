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
import org.json.JSONObject
import java.net.URLEncoder
import java.io.File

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

    private val sandbox = OzSandboxTools(store, sandboxRootProvider) { onlineGate() }

    private fun sandboxRoot(): File? = sandbox.sandboxRoot()

    private fun resolveSandbox(pathArg: String): File? = sandbox.resolveSandbox(pathArg)

    private fun fileList(args: JSONObject): String = sandbox.fileList(args)

    private fun fileRead(args: JSONObject): String = sandbox.fileRead(args)

    private fun fileWrite(args: JSONObject): String = sandbox.fileWrite(args)

    private fun fileDelete(args: JSONObject): String = sandbox.fileDelete(args)

    private suspend fun fileDownload(args: JSONObject): String = sandbox.fileDownload(args)

    private fun noteSave(args: JSONObject): String = sandbox.noteSave(args)

    private fun undoLastWrite(): String = sandbox.undoLastWrite()

    private fun undoLastSandbox(): String = sandbox.undoLastSandbox()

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
