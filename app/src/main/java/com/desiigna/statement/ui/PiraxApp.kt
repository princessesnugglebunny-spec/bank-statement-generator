package com.desiigna.statement.ui

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.desiigna.statement.R
import com.desiigna.statement.core.IdCardRecord
import com.desiigna.statement.core.csv.StatementExportFormat
import com.desiigna.statement.core.UpdateChecker
import com.desiigna.statement.data.StatementRecord
import com.desiigna.statement.oz.OzViewModel

/** Pirax app shell: Today + Bank Statements + AU ID Cards + Oz + About/Updates (local-only). */
@Composable
fun PiraxApp(
    statementViewModel: StatementViewModel,
    idCardViewModel: IdCardViewModel,
    ozViewModel: OzViewModel,
    paperworkViewModel: PaperworkViewModel,
    profileViewModel: ProfileVaultViewModel,
    onFillProfile: () -> Unit = {},
    onExportReceipt: (com.desiigna.statement.data.Receipt) -> Unit = {},
    onExportIncome: (com.desiigna.statement.data.IncomeSummary) -> Unit = {},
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
) {
    var tab by remember { mutableIntStateOf(0) }
    val ozUi by ozViewModel.ui.collectAsState()
    androidx.compose.runtime.LaunchedEffect(sharedText) {
        if (sharedText.isNotBlank()) tab = 1
    }
    var confirmClear by remember { mutableStateOf(false) }
    val items = listOf(R.string.tab_today, R.string.tab_check, R.string.tab_statements, R.string.tab_id_cards, R.string.tab_paperwork, "Oz", R.string.tab_about)
    val icons = listOf(Icons.Filled.Home, Icons.Filled.FactCheck, Icons.Filled.Description, Icons.Filled.Badge, Icons.Filled.Receipt, Icons.Filled.SmartToy, Icons.Filled.Info)

    Scaffold(
        bottomBar = {
            NavigationBar {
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
        when (tab) {
            0 -> TodayScreen(
                statement = (statementViewModel.uiState as? StatementViewModel.StatementUiState.Success)?.statement,
                savedStatements = statementViewModel.savedRecords.size,
                savedIds = idCardViewModel.savedRecords.size,
                candidateCount = ozUi.candidates.size,
                corpusCount = ozUi.corpus.size,
                onOpenStatements = { tab = 2 },
                onOpenId = { tab = 3 },
                onOpenOz = { tab = 5 },
                liveBgEnabled = liveBgEnabled,
                modifier = Modifier.padding(inner),
            )
            1 -> CheckScreen(sharedText = sharedText, modifier = Modifier.padding(inner))
            2 -> MainScreen(
                viewModel = statementViewModel,
                onSavePdf = onSavePdf,
                onExportCsv = onExportCsv,
                onImportCsv = onImportCsv,
                onFillProfile = onFillProfile,
                onShare = onShare,
                canShare = canShareStatement,
                onSaveStatement = onSaveStatement,
                onDeleteStatement = onDeleteStatement,
                exportStatus = exportStatus,
                modifier = Modifier.padding(inner),
            )
            3 -> IdCardScreen(
                viewModel = idCardViewModel,
                loadImage = loadImage,
                onSavePng = onSaveIdPng,
                onSavePdf = onSaveIdPdf,
                onShare = onShareId,
                canShare = canShareId,
                onDelete = onDeleteId,
                exportStatus = exportStatus,
                modifier = Modifier.padding(inner),
            )
            4 -> PaperworkScreen(
                viewModel = paperworkViewModel,
                profileViewModel = profileViewModel,
                onExportReceipt = onExportReceipt,
                onExportIncome = onExportIncome,
                modifier = Modifier.padding(inner),
            )
            5 -> OzChatScreen(
                viewModel = ozViewModel,
                suburb = statementViewModel.details.city,
                postcode = statementViewModel.details.postcode,
                state = statementViewModel.details.state,
                onCorpusChanged = { pool -> statementViewModel.applyOzMerchantPool(pool) },
                modifier = Modifier.padding(inner),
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
                modifier = Modifier.padding(inner),
            )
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
                    TextButton(onClick = { onDismissOnboarding(); tab = 2 }) { Text("Start with a statement") }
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
