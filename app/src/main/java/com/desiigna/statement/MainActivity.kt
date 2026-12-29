package com.desiigna.statement

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.lifecycleScope
import com.desiigna.statement.core.DocumentExporter
import com.desiigna.statement.core.au.AuDate
import com.desiigna.statement.core.csv.ImportChecker
import com.desiigna.statement.core.csv.StatementExportFormat
import com.desiigna.statement.core.IdCardRecord
import com.desiigna.statement.core.IdCardStore
import com.desiigna.statement.core.LocalImageStore
import com.desiigna.statement.core.LocalJsonStore
import com.desiigna.statement.core.UpdateChecker
import com.desiigna.statement.core.weather.WeatherStore
import com.desiigna.statement.core.weather.WeatherReading
import com.desiigna.statement.core.UpdateController
import com.desiigna.statement.data.StatementRepository
import com.desiigna.statement.data.StatementStore
import com.desiigna.statement.oz.OzMemoryStore
import com.desiigna.statement.oz.OzSecretStore
import com.desiigna.statement.oz.OzViewModel
import com.desiigna.statement.ui.IdCardViewModel
import com.desiigna.statement.ui.PiraxApp
import com.desiigna.statement.ui.StatementTheme
import com.desiigna.statement.data.GuideLibrary
import com.desiigna.statement.data.ImportedGuide
import com.desiigna.statement.data.IncomeSummaryStore
import com.desiigna.statement.data.PayslipStore
import com.desiigna.statement.data.MagicProfile
import com.desiigna.statement.data.ProfileFillMapper
import com.desiigna.statement.data.ProfileVaultStore
import com.desiigna.statement.data.ReceiptStore
import com.desiigna.statement.ui.PaperworkViewModel
import com.desiigna.statement.ui.PayslipViewModel
import com.desiigna.statement.ui.ProfileVaultViewModel
import com.desiigna.statement.ui.StatementViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private val imageStore by lazy { LocalImageStore(filesDir) }
    private val idStore by lazy { IdCardStore(this) }
    private val statementStore by lazy { StatementStore(this) }
    private val vaultStore by lazy { ProfileVaultStore(this) }
    private val receiptStore by lazy { ReceiptStore(this) }
    private val incomeStore by lazy { IncomeSummaryStore(this) }
    private val payslipStore by lazy { PayslipStore(this) }
    private val weatherStore by lazy { WeatherStore(this) }
    private val guideLibrary by lazy { GuideLibrary(this) }
    private val ozStore by lazy { OzMemoryStore(this) }
    private val ozSecrets by lazy { OzSecretStore(this) }
    private val exporter by lazy { DocumentExporter(this, imageStore) }
    private val updateController by lazy { UpdateController(this) }

    private val statementViewModel: StatementViewModel by lazy {
        ViewModelProvider(this, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                return StatementViewModel(StatementRepository(), statementStore) as T
            }
        })[StatementViewModel::class.java]
    }
    private val idCardViewModel: IdCardViewModel by lazy {
        ViewModelProvider(this, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                return IdCardViewModel(imageStore, idStore) as T
            }
        })[IdCardViewModel::class.java]
    }
    private val profileViewModel: ProfileVaultViewModel by lazy {
        ViewModelProvider(this, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                return ProfileVaultViewModel(vaultStore) as T
            }
        })[ProfileVaultViewModel::class.java]
    }
    private val paperworkViewModel: PaperworkViewModel by lazy {
        ViewModelProvider(this, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                return PaperworkViewModel(receiptStore, incomeStore) as T
            }
        })[PaperworkViewModel::class.java]
    }
    private val payslipViewModel: PayslipViewModel by lazy {
        ViewModelProvider(this, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                return PayslipViewModel(payslipStore) as T
            }
        })[PayslipViewModel::class.java]
    }
    private val ozViewModel: OzViewModel by lazy {
        ViewModelProvider(this, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                return OzViewModel(
                    ozStore,
                    ozSecrets,
                    statementProvider = {
                        (statementViewModel.uiState as? StatementViewModel.StatementUiState.Success)?.statement
                    },
                    sandboxRootProvider = { java.io.File(filesDir, "oz_workspace") },
                    guidesProvider = {
                        val builtIn = com.desiigna.statement.data.Guides.all.map { g -> g.title to (g.title + "\n" + g.subtitle + "\n\n" + g.body.joinToString("\n\n")) }
                        val imported = guideLibrary.list().map { g -> g.title to g.body }
                        builtIn + imported
                    },
                    createReceiptDraft = { args ->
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
                        if (errs.isNotEmpty()) "Receipt draft invalid: ${errs.first()}" else {
                            receiptStore.save(receipt); paperworkViewModel.load()
                            runCatching { java.io.File(filesDir, "oz_workspace/.undo_last_draft.txt").apply { parentFile?.mkdirs() }.writeText("receipt:${receipt.id}") }
                            "Receipt draft saved (${receipt.senderName} → ${receipt.customerName}, ${com.desiigna.statement.core.au.AuMoney.formatCents(receipt.totalCents)})."
                        }
                    },
                    createIncomeDraft = { args ->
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
                        if (errs.isNotEmpty()) "Income draft invalid: ${errs.first()}" else {
                            incomeStore.save(summary); paperworkViewModel.load()
                            runCatching { java.io.File(filesDir, "oz_workspace/.undo_last_draft.txt").apply { parentFile?.mkdirs() }.writeText("income:${summary.id}") }
                            "Income draft saved (${summary.personName}, gross ${com.desiigna.statement.core.au.AuMoney.formatCents(summary.grossCents)})."
                        }
                    },
                    createPayslipDraft = { args ->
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
                        payslipStore.saveAll(slips); payslipViewModel.load()
                        runCatching { java.io.File(filesDir, "oz_workspace/.undo_last_draft.txt").apply { parentFile?.mkdirs() }.writeText("payslip:" + slips.joinToString(",") { it.id }) }
                        "Payslip draft created: ${slips.size} weekly payslips saved for ${calc.employeeName} (${com.desiigna.statement.core.au.AuMoney.formatCents(calc.grossCents)} gross each)."
                    },
                    undoLastDraftAction = {
                        val marker = java.io.File(filesDir, "oz_workspace/.undo_last_draft.txt")
                        val token = runCatching { marker.readText().trim() }.getOrDefault("")
                        when {
                            token.startsWith("receipt:") -> {
                                val id = token.removePrefix("receipt:")
                                val item = receiptStore.load().firstOrNull { it.id == id }
                                if (item != null) { receiptStore.delete(item); paperworkViewModel.load(); "Undid receipt draft $id." } else "Receipt draft not found."
                            }
                            token.startsWith("income:") -> {
                                val id = token.removePrefix("income:")
                                val item = incomeStore.load().firstOrNull { it.id == id }
                                if (item != null) { incomeStore.delete(item); paperworkViewModel.load(); "Undid income draft $id." } else "Income draft not found."
                            }
                            token.startsWith("payslip:") -> {
                                val ids = token.removePrefix("payslip:").split(",").filter { it.isNotBlank() }.toSet()
                                val items = payslipStore.load().filter { it.id in ids }
                                items.forEach { payslipStore.delete(it) }
                                payslipViewModel.load()
                                "Undid ${items.size} payslip draft(s)."
                            }
                            else -> "No draft to undo."
                        }
                    },
                ) as T
            }
        })[OzViewModel::class.java]
    }

    private var lastPdfUri by mutableStateOf<Uri?>(null)
    private var lastIdUri by mutableStateOf<Uri?>(null)
    private var pendingExportUri: Uri? = null
    private var updateStatus by mutableStateOf("Not checked yet.")
    private var updatePrompt by mutableStateOf<UpdateChecker.UpdateResult.UpdateAvailable?>(null)
    private var exportStatus by mutableStateOf("")
    private var crashLogText by mutableStateOf("")
    private var sharedText by mutableStateOf("")
    private var showOnboarding by mutableStateOf(false)
    private var liveBgEnabled by mutableStateOf(false)
    private var checklistState by mutableStateOf<Map<String, Boolean>>(emptyMap())
    private var weatherReading by mutableStateOf<WeatherReading?>(null)
    private var weatherHometown by mutableStateOf("")
    private var weatherStatus by mutableStateOf("")
    private var importedGuides by mutableStateOf<List<ImportedGuide>>(emptyList())

    private val saveDocumentLauncher = registerForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { dest ->
        val source = pendingExportUri
        pendingExportUri = null
        if (dest == null || source == null) return@registerForActivityResult
        val ok = runCatching {
            contentResolver.openOutputStream(dest)?.use { out ->
                contentResolver.openInputStream(source)?.use { input -> input.copyTo(out) }
            } ?: error("No output stream")
        }.isSuccess
        exportStatus = if (ok) "Saved to selected location. Share is ready." else "Save failed."
        piraxToast(exportStatus)
    }

    private fun backupPayload(): String {
        return org.json.JSONObject().apply {
            put("statements", org.json.JSONArray(statementStore.exportJson()))
            put("ids", org.json.JSONArray(idStore.exportJson()))
            put("oz", ozStore.exportJson())
            put("receipts", org.json.JSONArray(receiptStore.exportJson()))
            put("income", org.json.JSONArray(incomeStore.exportJson()))
            put("payslips", org.json.JSONArray(payslipStore.exportJson()))
        }.toString(2)
    }

    private val exportBackupLauncher = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { dest ->
        if (dest == null) return@registerForActivityResult
        promptBackupPassphrase { passphrase ->
            val ok = runCatching {
                val payload = backupPayload()
                val encrypted = com.desiigna.statement.data.BackupCrypto.encrypt(payload, passphrase)
                contentResolver.openOutputStream(dest)?.use { it.write(encrypted.toByteArray(Charsets.UTF_8)) } ?: error("No output stream")
            }.isSuccess
            piraxToast(if (ok) "Backup exported (encrypted)" else "Backup export failed")
        }
    }

    private val importBackupLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@registerForActivityResult
        val raw = runCatching { contentResolver.openInputStream(uri)?.bufferedReader()?.readText() }.getOrNull() ?: run {
            piraxToast("Could not read backup file")
            return@registerForActivityResult
        }
        if (com.desiigna.statement.data.BackupCrypto.isEncrypted(raw)) {
            promptBackupPassphrase { passphrase ->
                val plain = runCatching { com.desiigna.statement.data.BackupCrypto.decrypt(raw, passphrase) }
                    .getOrNull()
                    ?: run {
                        piraxToast("Backup passphrase wrong or file corrupted")
                        return@promptBackupPassphrase
                    }
                importBackupPayload(plain)
            }
            return@registerForActivityResult
        }
        importBackupPayload(raw)
    }

    private fun importBackupPayload(raw: String) {
        val ok = runCatching {
            val obj = org.json.JSONObject(raw)
            if (obj.has("statements")) statementStore.importJson(obj.getJSONArray("statements").toString())
            if (obj.has("ids")) idStore.importJson(obj.getJSONArray("ids").toString())
            if (obj.has("oz")) ozStore.importJson(obj.getJSONObject("oz").toString())
            if (obj.has("receipts")) receiptStore.importJson(obj.getJSONArray("receipts").toString())
            if (obj.has("income")) incomeStore.importJson(obj.getJSONArray("income").toString())
            if (obj.has("payslips")) payslipStore.importJson(obj.getJSONArray("payslips").toString())
            paperworkViewModel.load()
            statementViewModel.setSaved(statementStore.load())
            idCardViewModel.setSaved(idStore.load())
            ozViewModel.load()
        }.isSuccess
        piraxToast(if (ok) "Backup imported" else "Backup import failed")
    }

    private fun promptBackupPassphrase(onOk: (String) -> Unit) {
        val input = android.widget.EditText(this).apply { hint = "Backup passphrase" }
        android.app.AlertDialog.Builder(this)
            .setTitle("Backup passphrase")
            .setMessage("Enter a passphrase to encrypt/decrypt the backup.")
            .setView(input)
            .setPositiveButton("OK") { d, _ -> onOk(input.text.toString()) }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private val importStatementLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@registerForActivityResult
        val outcome = runCatching {
            val raw = contentResolver.openInputStream(uri)?.bufferedReader()?.readText() ?: error("No input")
            val details = statementViewModel.details
            val from = AuDate.parse(details.fromDate)
            val to = AuDate.parse(details.toDate)
            ImportChecker.check(raw, details, from, to)
        }
        outcome.fold(
            onSuccess = { report ->
                if (report.statement != null) statementViewModel.importParsedStatement(report.statement)
                exportStatus = report.summary
                piraxToast(exportStatus)
            },
            onFailure = { exportStatus = "CSV import failed: ${it.message}"; piraxToast(exportStatus) },
        )
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    @Suppress("ReturnCount")
    private fun handleIncomingIntent(incoming: android.content.Intent?) {
        if (incoming == null) return
        incoming.getStringExtra(android.content.Intent.EXTRA_TEXT)?.let { sharedText = it }
        val stream = incoming.getParcelableExtra<android.net.Uri>(android.content.Intent.EXTRA_STREAM) ?: return
        runCatching {
            val bytes = contentResolver.openInputStream(stream)?.readBytes() ?: return
            val name = stream.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':') ?: "shared.bin"
            val root = java.io.File(filesDir, "oz_workspace").apply { mkdirs() }
            val safe = name.replace(Regex("[^A-Za-z0-9._-]"), "_").take(80).ifBlank { "shared.bin" }
            val out = java.io.File(root, safe)
            if (bytes.size > 10 * 1024 * 1024) { piraxToast("Shared file too large (max 10 MB)"); return }
            out.writeBytes(bytes)
            ozViewModel.notifySandbox("Imported shared file to Oz sandbox: ${out.name}. Ask Oz to read/ocr it.")
            piraxToast("Imported to Oz sandbox: ${out.name}")
        }.onFailure { piraxToast("Could not import shared file: ${it.message}") }
    }

    private val importGuideLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@registerForActivityResult
        runCatching {
            val name = uri.lastPathSegment?.substringAfterLast('/') ?: "guide.md"
            val content = contentResolver.openInputStream(uri)?.bufferedReader()?.readText().orEmpty()
            if (content.isBlank()) error("File is empty")
            guideLibrary.import(name, content)
            importedGuides = guideLibrary.list()
            piraxToast("Guide imported")
        }.onFailure { piraxToast("Could not import guide: ${it.message}") }
    }

    private val pickPayslipLogoLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@registerForActivityResult
        runCatching {
            val path = imageStore.import(this, uri)
            payslipViewModel.logoUri = path
            if (path == null) piraxToast("Could not import logo")
        }.onFailure { piraxToast("Could not import logo: ${it.message}") }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        installPiraxCrashHandler()
        handleIncomingIntent(intent)
        val prefs = getSharedPreferences("pirax_onboarding", MODE_PRIVATE)
        showOnboarding = !prefs.getBoolean("seen_v1", false)
        liveBgEnabled = getSharedPreferences("pirax_prefs", MODE_PRIVATE).getBoolean("live_bg", false)
        runCatching { loadLocalData() }
            .onFailure { piraxToast("Startup data load failed: ${it.message}") }
        runCatching { ozViewModel.load() }
        runCatching { paperworkViewModel.load() }
        runCatching { profileViewModel.load() }
        runCatching { payslipViewModel.load() }
        runCatching { loadChecklistState() }
        importedGuides = runCatching { guideLibrary.list() }.getOrDefault(emptyList())
        weatherHometown = weatherStore.loadHomeTown()
        weatherReading = weatherStore.loadReading()
        if (weatherHometown.isNotBlank()) refreshWeather(force = false)
        crashLogText = runCatching { java.io.File(filesDir, "crash.txt").takeIf { it.exists() }?.readText().orEmpty() }.getOrDefault("")
        setContent {
            StatementTheme(darkTheme = androidx.compose.foundation.isSystemInDarkTheme()) {
                Surface(modifier = Modifier.fillMaxSize(), color = androidx.compose.ui.graphics.Color.Transparent) {
                    PiraxApp(
                        statementViewModel = statementViewModel,
                        idCardViewModel = idCardViewModel,
                        ozViewModel = ozViewModel,
                        paperworkViewModel = paperworkViewModel,
                        payslipViewModel = payslipViewModel,
                        profileViewModel = profileViewModel,
                        onFillProfile = {
                            val vault = profileViewModel.loadVault()
                            if (vault == null || vault.isEmpty) {
                                piraxToast("No profile saved yet — add one in Paperwork → Profile vault")
                            } else {
                                statementViewModel.updateField { ProfileFillMapper.applyToAccountDetails(vault, it) }
                                piraxToast("Profile applied — check fields before saving")
                            }
                        },
                        onMagicProfile = {
                            val generated = MagicProfile.generate()
                            val errors = com.desiigna.statement.data.ProfileVaultValidator.validate(generated)
                            if (errors.isNotEmpty()) {
                                piraxToast("Could not generate valid profile: ${errors.first()}")
                            } else {
                                profileViewModel.replaceWith(generated)
                                statementViewModel.updateField { ProfileFillMapper.applyToAccountDetails(generated, it) }
                                piraxToast("Magic profile generated and applied — synthetic sample only")
                            }
                        },
                        onExportReceipt = { receipt ->
                            pendingExportUri = exporter.saveReceiptPdf(receipt)
                            exporter.pruneExports()
                            exportStatus = "Receipt PDF ready. Choose where to save it."
                            saveDocumentLauncher.launch("pirax-receipt.pdf")
                        },
                        onExportIncome = { summary ->
                            pendingExportUri = exporter.saveIncomePdf(summary)
                            exporter.pruneExports()
                            exportStatus = "Income summary PDF ready. Choose where to save it."
                            saveDocumentLauncher.launch("pirax-income-summary.pdf")
                        },
                        onExportPayslip = { slip ->
                            pendingExportUri = exporter.savePayslipPdf(slip)
                            exporter.pruneExports()
                            exportStatus = "Payslip PDF ready. Choose where to save it."
                            saveDocumentLauncher.launch("pirax-payslip.pdf")
                        },
                        onExportPayslips = { slips ->
                            slips.forEachIndexed { index, slip ->
                                val uri = exporter.savePayslipPdf(slip)
                                pendingExportUri = uri
                                if (index == slips.lastIndex) {
                                    exporter.pruneExports()
                                    exportStatus = "Saved ${slips.size} payslip PDFs. Choose where to save the last one."
                                    saveDocumentLauncher.launch("pirax-payslip-${index + 1}.pdf")
                                }
                            }
                        },
                        onPickPayslipLogo = { pickPayslipLogoLauncher.launch(arrayOf("image/*")) },
                        loadImage = { path -> exporter.loadImage(path) },
                        onSavePdf = { savePdf() },
                        onExportCsv = { format -> saveStatementCsv(format) },
                        onImportCsv = { importStatementLauncher.launch(arrayOf("text/*", "text/csv", "application/json", "*/*")) },
                        onShare = { piraxShare(exporter, lastPdfUri, "application/pdf", "Share statement", "Save a PDF first") },
                        canShareStatement = lastPdfUri != null,
                        onSaveStatement = { saveStatement() },
                        onDeleteStatement = { rec -> statementViewModel.deleteRecord(rec) },
                        onSaveIdPng = { rec -> saveId(rec, png = true) },
                        onSaveIdPdf = { rec -> saveId(rec, png = false) },
                        onShareId = {
                            val type = if (lastIdUri?.toString().orEmpty().endsWith(".png")) "image/png" else "application/pdf"
                            piraxShare(exporter, lastIdUri, type, "Share ID", "Save an ID first")
                        },
                        canShareId = lastIdUri != null,
                        onDeleteId = { rec -> deleteId(rec) },
                        onClearAllData = { clearAllData() },
                        onExportBackup = { exportBackupLauncher.launch("pirax-backup.json") },
                        onImportBackup = { importBackupLauncher.launch(arrayOf("application/json", "text/*")) },
                        onCheckUpdates = { checkForUpdates() },
                        updateStatus = updateStatus,
                        updatePrompt = updatePrompt,
                        onDismissUpdate = { updatePrompt = null },
                        onConfirmUpdate = { directApk ->
                            val result = updatePrompt
                            updatePrompt = null
                            if (result != null && !updateController.openRelease(result, directApk)) {
                                piraxToast("No browser available. Open Releases on the web.")
                            }
                        },
                        currentVersion = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        crashLogText = crashLogText,
                        sharedText = sharedText,
                        showOnboarding = showOnboarding,
                        liveBgEnabled = liveBgEnabled,
                        onLiveBgChange = { enabled ->
                            liveBgEnabled = enabled
                            getSharedPreferences("pirax_prefs", MODE_PRIVATE).edit().putBoolean("live_bg", enabled).apply()
                        },
                        onDismissOnboarding = {
                            showOnboarding = false
                            getSharedPreferences("pirax_onboarding", MODE_PRIVATE).edit().putBoolean("seen_v1", true).apply()
                        },
                        exportStatus = exportStatus,
                        checklistState = checklistState,
                        onChecklistToggle = { id, done -> toggleChecklist(id, done) },
                        importedGuides = importedGuides,
                        onUploadGuide = { importGuideLauncher.launch(arrayOf("text/*", "text/plain", "text/markdown", "application/octet-stream")) },
                        onDeleteGuide = { guide -> guideLibrary.delete(guide.id); importedGuides = guideLibrary.list() },
                        weatherReading = weatherReading,
                        weatherHometown = weatherHometown,
                        weatherStatus = weatherStatus,
                        onWeatherHometownChange = {
                            weatherHometown = it
                            weatherStore.saveHomeTown(it)
                        },
                        onWeatherRefresh = { refreshWeather(force = true) },
                    )
                }
            }
        }
    }

    private fun loadChecklistState() {
        val facts = ozStore.loadFacts().associate { it.key to it.value }
        checklistState = com.desiigna.statement.core.money.StartingFreshChecklist.items.associate { it.id to (facts[com.desiigna.statement.core.money.StartingFreshChecklist.FACT_PREFIX + it.id] == "1") }
    }

    private fun refreshWeather(force: Boolean) {
        val home = weatherHometown.trim()
        if (home.isBlank()) {
            weatherStatus = "Enter a hometown to load real-time weather."
            return
        }
        weatherStatus = "Refreshing weather…"
        lifecycleScope.launch {
            val reading = withContext(Dispatchers.IO) { weatherStore.fetch(home, force) }
            weatherReading = reading
            weatherStatus = if (reading != null) {
                val loc = weatherStore.loadLocation()?.name?.takeIf { it.isNotBlank() } ?: home
                "${reading.summary()} · $loc"
            } else {
                "Could not load weather. Check hometown or connection."
            }
        }
    }

    private fun toggleChecklist(id: String, done: Boolean) {
        ozStore.putFact(com.desiigna.statement.core.money.StartingFreshChecklist.FACT_PREFIX + id, if (done) "1" else "0", "ui")
        checklistState = checklistState + (id to done)
    }

    private fun loadLocalData() {
        val ids = runCatching { idStore.load() }
            .onFailure { if (it is LocalJsonStore.CorruptDataException) piraxToast("Saved ID data was damaged and reset") }
            .getOrDefault(emptyList())
        val statements = runCatching { statementStore.load() }
            .onFailure { if (it is LocalJsonStore.CorruptDataException) piraxToast("Saved statement data was damaged and reset") }
            .getOrDefault(emptyList())
        idCardViewModel.setSaved(ids)
        statementViewModel.setSaved(statements)
        runCatching { statementViewModel.restoreDraft() }
            .onFailure { piraxToast("Draft restore failed; using defaults") }
        runCatching { pruneImages() }
        runCatching { exporter.pruneExports() }
    }

    private fun savePdf() {
        val statement = (statementViewModel.uiState as? StatementViewModel.StatementUiState.Success)?.statement
        if (statement == null) {
            piraxToast("Generate a statement first")
            return
        }
        try {
            lastPdfUri = exporter.saveStatementPdf(statement, exporter.loadImage(statementViewModel.logoUri?.toString()))
            exporter.pruneExports()
            pendingExportUri = lastPdfUri
            exportStatus = "Statement PDF ready. Choose where to save it."
            saveDocumentLauncher.launch("pirax-statement.pdf")
        } catch (e: Exception) {
            exportStatus = "PDF save failed."
            piraxToast("PDF save failed: ${e.message}")
        }
    }

    private fun saveStatementCsv(format: StatementExportFormat) {
        val statement = (statementViewModel.uiState as? StatementViewModel.StatementUiState.Success)?.statement
        if (statement == null) {
            piraxToast("Generate a statement first")
            return
        }
        try {
            val uri = exporter.saveStatementCsv(statement, format)
            exporter.pruneExports()
            pendingExportUri = uri
            exportStatus = "${format.label} ready. Choose where to save it."
            saveDocumentLauncher.launch("pirax-statement.${format.extension}")
        } catch (e: Exception) {
            exportStatus = "${format.label} export failed."
            piraxToast("Export failed: ${e.message}")
        }
    }

    private fun saveStatement() {
        if (statementViewModel.saveCurrent() != null) piraxToast("Statement saved locally")
        else piraxToast("Generate a statement first")
    }

    private fun saveId(record: IdCardRecord, png: Boolean) {
        try {
            lastIdUri = if (png) exporter.saveIdPng(record) else exporter.saveIdPdf(record)
            idStore.save(record)
            idCardViewModel.setSaved(idStore.load())
            pruneImages()
            pendingExportUri = lastIdUri
            exportStatus = if (png) "ID PNG ready. Choose where to save it." else "ID PDF ready. Choose where to save it."
            saveDocumentLauncher.launch(if (png) "pirax-id-card.png" else "pirax-id-card.pdf")
        } catch (e: Exception) {
            exportStatus = "ID save failed."
            piraxToast("Save failed: ${e.message}")
        }
    }

    private fun deleteId(record: IdCardRecord) {
        idStore.delete(record)
        idCardViewModel.setSaved(idStore.load())
        pruneImages()
        piraxToast("Saved ID deleted")
    }

    private fun pruneImages() {
        val referenced = idCardViewModel.savedRecords.flatMap { listOf(it.photoUri, it.logoUri) }
            .filterNotNull().toSet() + listOfNotNull(idCardViewModel.photoPath, idCardViewModel.logoPath)
        imageStore.prune(referenced)
    }

    private fun clearAllData() {
        idStore.clear()
        statementStore.clear()
        ozStore.clearAll()
        ozSecrets.clear()
        receiptStore.clear()
        incomeStore.clear()
        payslipStore.clear()
        profileViewModel.clear()
        paperworkViewModel.load()
        imageStore.prune(emptySet())
        idCardViewModel.setSaved(emptyList())
        statementViewModel.setSaved(emptyList())
        ozViewModel.load()
        piraxToast("All local data cleared")
    }

    private fun checkForUpdates() {
        updateStatus = "Checking GitHub for updates…"
        lifecycleScope.launch {
            when (val result = updateController.check(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE)) {
                is UpdateChecker.UpdateResult.UpToDate -> updateStatus = "You're up to date (${result.current})."
                is UpdateChecker.UpdateResult.UpdateAvailable -> {
                    updateStatus = "Update available: ${result.latest.versionName}"
                    updatePrompt = result
                }
                is UpdateChecker.UpdateResult.Error -> {
                    updateStatus = "Update check failed: ${result.message} · ${UpdateChecker.RELEASES_PAGE}"
                }
            }
        }
    }

}
