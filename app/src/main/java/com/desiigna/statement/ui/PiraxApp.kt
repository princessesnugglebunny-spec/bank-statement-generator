package com.desiigna.statement.ui

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.desiigna.statement.R
import com.desiigna.statement.core.IdCardRecord
import com.desiigna.statement.core.csv.StatementExportFormat
import com.desiigna.statement.core.UpdateChecker
import com.desiigna.statement.data.ImportedGuide
import com.desiigna.statement.data.StatementRecord
import com.desiigna.statement.oz.OzViewModel

/** Pirax app shell: Today + Documents + Check + Oz + About (local-only). */
@Composable
fun PiraxApp(
    statementViewModel: StatementViewModel,
    idCardViewModel: IdCardViewModel,
    ozViewModel: OzViewModel,
    paperworkViewModel: PaperworkViewModel,
    payslipViewModel: PayslipViewModel,
    profileViewModel: ProfileVaultViewModel,
    onFillProfile: () -> Unit = {},
    onMagicProfile: () -> Unit = {},
    onExportReceipt: (com.desiigna.statement.data.Receipt) -> Unit = {},
    onExportIncome: (com.desiigna.statement.data.IncomeSummary) -> Unit = {},
    onExportPayslip: (com.desiigna.statement.data.Payslip) -> Unit = {},
    onExportPayslips: (List<com.desiigna.statement.data.Payslip>) -> Unit = {},
    onPickPayslipLogo: () -> Unit = {},
    loadImage: (String?) -> Bitmap?,
    onSavePdf: () -> Unit,
    onExportCsv: (StatementExportFormat) -> Unit = {},
    onImportCsv: () -> Unit = {},
    onShare: () -> Unit,
    canShareStatement: Boolean,
    onSaveStatement: () -> Unit,
    onDeleteStatement: (StatementRecord) -> Unit,
    onSaveIdPng: (IdCardRecord) -> Unit,
    onSaveIdPdf: (IdCardRecord) -> Unit,
    onShareId: () -> Unit,
    canShareId: Boolean,
    onDeleteId: (IdCardRecord) -> Unit,
    onClearAllData: () -> Unit,
    onExportBackup: () -> Unit = {},
    onImportBackup: () -> Unit = {},
    onCheckUpdates: () -> Unit,
    updateStatus: String,
    updatePrompt: UpdateChecker.UpdateResult.UpdateAvailable?,
    onDismissUpdate: () -> Unit,
    onConfirmUpdate: (Boolean) -> Unit,
    currentVersion: String,
    exportStatus: String = "",
    crashLogText: String = "",
    sharedText: String = "",
    showOnboarding: Boolean = false,
    liveBgEnabled: Boolean = false,
    onLiveBgChange: (Boolean) -> Unit = {},
    onDismissOnboarding: () -> Unit = {},
    checklistState: Map<String, Boolean> = emptyMap(),
    onChecklistToggle: (String, Boolean) -> Unit = { _, _ -> },
    importedGuides: List<ImportedGuide> = emptyList(),
    onUploadGuide: () -> Unit = {},
    onDeleteGuide: (ImportedGuide) -> Unit = {},
    weatherReading: com.desiigna.statement.core.weather.WeatherReading? = null,
    weatherHometown: String = "",
    weatherStatus: String = "",
    onWeatherHometownChange: (String) -> Unit = {},
    onWeatherRefresh: () -> Unit = {},
) {
    var tab by remember { mutableIntStateOf(0) }
    var docSection by rememberSaveable { mutableStateOf("statements") }
    val ozUi by ozViewModel.ui.collectAsState()
    androidx.compose.runtime.LaunchedEffect(sharedText) {
        if (sharedText.isNotBlank()) tab = 2
    }
    var confirmClear by remember { mutableStateOf(false) }
    val fallbackBackground = MaterialTheme.colorScheme.background
    val items = listOf(R.string.tab_today, R.string.tab_documents, R.string.tab_check, "Oz", R.string.tab_about)
    val icons = listOf(Icons.Filled.Home, Icons.Filled.Description, Icons.Filled.FactCheck, Icons.Filled.SmartToy, Icons.Filled.Info)

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)) {
                items.forEachIndexed { index, label ->
                    val text = if (label is Int) stringResource(label) else label as String
                    NavigationBarItem(
                        selected = tab == index,
                        onClick = { tab = index },
                        icon = { Icon(icons[index], contentDescription = text) },
                        label = { Text(text) },
                    )
                }
            }
        }
    ) { inner ->
        Box(Modifier.fillMaxSize().padding(inner)) {
            if (liveBgEnabled) {
                LiveWeatherBackground(modifier = Modifier.fillMaxSize(), reading = weatherReading)
            } else {
                androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                    drawRect(fallbackBackground)
                }
            }
            when (tab) {
            0 -> TodayScreen(
                statement = (statementViewModel.uiState as? StatementViewModel.StatementUiState.Success)?.statement,
                savedStatements = statementViewModel.savedRecords.size,
                savedIds = idCardViewModel.savedRecords.size,
                candidateCount = ozUi.candidates.size,
                corpusCount = ozUi.corpus.size,
                importedGuides = importedGuides,
                onOpenStatements = { docSection = "statements"; tab = 1 },
                onOpenId = { docSection = "id"; tab = 1 },
                onOpenOz = { tab = 3 },
                onUploadGuide = onUploadGuide,
                onDeleteGuide = onDeleteGuide,
                modifier = Modifier.fillMaxSize(),
            )
            1 -> DocumentsHub(
                initialSection = docSection,
                statementViewModel = statementViewModel,
                idCardViewModel = idCardViewModel,
                paperworkViewModel = paperworkViewModel,
                payslipViewModel = payslipViewModel,
                profileViewModel = profileViewModel,
                loadImage = loadImage,
                onPickPayslipLogo = onPickPayslipLogo,
                onSavePdf = onSavePdf,
                onExportCsv = onExportCsv,
                onImportCsv = onImportCsv,
                onFillProfile = onFillProfile,
                onMagicProfile = onMagicProfile,
                onShare = onShare,
                canShareStatement = canShareStatement,
                onSaveStatement = onSaveStatement,
                onDeleteStatement = onDeleteStatement,
                onSaveIdPng = onSaveIdPng,
                onSaveIdPdf = onSaveIdPdf,
                onShareId = onShareId,
                canShareId = canShareId,
                onDeleteId = onDeleteId,
                onExportReceipt = onExportReceipt,
                onExportIncome = onExportIncome,
                onExportPayslip = onExportPayslip,
                onExportPayslips = onExportPayslips,
                exportStatus = exportStatus,
                modifier = Modifier.fillMaxSize(),
            )
            2 -> CheckScreen(
                sharedText = sharedText,
                statement = (statementViewModel.uiState as? StatementViewModel.StatementUiState.Success)?.statement,
                checklistState = checklistState,
                onChecklistToggle = onChecklistToggle,
                modifier = Modifier.fillMaxSize(),
            )
            3 -> OzChatScreen(
                viewModel = ozViewModel,
                suburb = statementViewModel.details.city,
                postcode = statementViewModel.details.postcode,
                state = statementViewModel.details.state,
                onCorpusChanged = { pool -> statementViewModel.applyOzMerchantPool(pool) },
                modifier = Modifier.fillMaxSize(),
            )
            else -> AboutScreen(
                currentVersion = currentVersion,
                updateStatus = updateStatus,
                onCheckUpdates = onCheckUpdates,
                onExportBackup = onExportBackup,
                onImportBackup = onImportBackup,
                onClearAllData = { confirmClear = true },
                crashLogText = crashLogText,
                liveBgEnabled = liveBgEnabled,
                onLiveBgChange = onLiveBgChange,
                weatherHometown = weatherHometown,
                weatherStatus = weatherStatus,
                onWeatherHometownChange = onWeatherHometownChange,
                onWeatherRefresh = onWeatherRefresh,
                modifier = Modifier.fillMaxSize(),
            )
        }
        }
    }

    if (showOnboarding) {
        AlertDialog(
            onDismissRequest = onDismissOnboarding,
            title = { Text("Welcome to Pirax") },
            text = {
                Text("Your statements, receipts and profile stay on this device. Oz is off until you turn it on and add an endpoint. Start with a statement, or just look around — you can change everything later.")
            },
            confirmButton = {
                Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                    TextButton(onClick = { onDismissOnboarding(); docSection = "statements"; tab = 1 }) { Text("Start with a statement") }
                    TextButton(onClick = onDismissOnboarding) { Text("Just look around") }
                }
            },
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.clear_all_data)) },
            text = { Text(stringResource(R.string.clear_all_data_confirm)) },
            confirmButton = {
                TextButton(onClick = { confirmClear = false; onClearAllData() }) {
                    Text(stringResource(R.string.clear))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    updatePrompt?.let { prompt ->
        AlertDialog(
            onDismissRequest = onDismissUpdate,
            title = { Text(stringResource(R.string.update_available_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.update_available_body,
                        prompt.current,
                        prompt.latest.versionName,
                        prompt.latest.releaseNotes.take(600).ifBlank { prompt.latest.tagName },
                    ),
                )
            },
            confirmButton = {
                Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                    TextButton(onClick = { onConfirmUpdate(false) }) {
                        Text(stringResource(R.string.open_release_page))
                    }
                    TextButton(onClick = { onConfirmUpdate(true) }) {
                        Text(stringResource(R.string.download_apk))
                    }
                    TextButton(onClick = onDismissUpdate) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            },
        )
    }
}
