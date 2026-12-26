package com.desiigna.statement.ui

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.desiigna.statement.R
import com.desiigna.statement.core.IdCardRecord
import com.desiigna.statement.core.UpdateChecker
import com.desiigna.statement.data.StatementRecord
import com.desiigna.statement.oz.OzViewModel

/** Pirax app shell: Bank Statements + AU ID Cards + About/Updates (local-only). */
@Composable
fun PiraxApp(
    statementViewModel: StatementViewModel,
    idCardViewModel: IdCardViewModel,
    ozViewModel: OzViewModel,
    loadImage: (String?) -> Bitmap?,
    onSavePdf: () -> Unit,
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
) {
    var tab by remember { mutableIntStateOf(0) }
    var confirmClear by remember { mutableStateOf(false) }
    val items = listOf(R.string.tab_statements, R.string.tab_id_cards, "Oz", R.string.tab_about)
    val icons = listOf(Icons.Filled.Description, Icons.Filled.Badge, Icons.Filled.SmartToy, Icons.Filled.Info)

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
            0 -> MainScreen(
                viewModel = statementViewModel,
                onSavePdf = onSavePdf,
                onShare = onShare,
                canShare = canShareStatement,
                onSaveStatement = onSaveStatement,
                onDeleteStatement = onDeleteStatement,
                exportStatus = exportStatus,
                modifier = Modifier.padding(inner),
            )
            1 -> IdCardScreen(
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
            2 -> OzChatScreen(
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
                modifier = Modifier.padding(inner),
            )
        }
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
