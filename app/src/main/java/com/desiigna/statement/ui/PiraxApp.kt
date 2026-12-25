package com.desiigna.statement.ui

import android.graphics.Bitmap
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

/** Pirax app shell: Bank Statements + AU ID Cards + About/Updates (local-only). */
@Composable
fun PiraxApp(
    statementViewModel: StatementViewModel,
    idCardViewModel: IdCardViewModel,
    onSavePdf: (Bitmap?) -> Unit,
    onShare: () -> Unit,
    onSaveIdPng: (com.desiigna.statement.core.IdCardRecord) -> Unit,
    onSaveIdPdf: (com.desiigna.statement.core.IdCardRecord) -> Unit,
    onShareId: () -> Unit,
    onDeleteId: (com.desiigna.statement.core.IdCardRecord) -> Unit,
    onCheckUpdates: () -> Unit,
    updateStatus: String,
    currentVersion: String,
) {
    var tab by remember { mutableIntStateOf(0) }
    val items = listOf("Statements", "ID Cards", "About")
    val icons = listOf(Icons.Filled.Description, Icons.Filled.Badge, Icons.Filled.Info)

    Scaffold(
        bottomBar = {
            NavigationBar {
                items.forEachIndexed { index, label ->
                    NavigationBarItem(
                        selected = tab == index,
                        onClick = { tab = index },
                        icon = { Icon(icons[index], contentDescription = label) },
                        label = { Text(label) },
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
                modifier = Modifier.padding(inner),
            )
            1 -> IdCardScreen(
                viewModel = idCardViewModel,
                onSavePng = onSaveIdPng,
                onSavePdf = onSaveIdPdf,
                onShare = onShareId,
                onDelete = onDeleteId,
                modifier = Modifier.padding(inner),
            )
            else -> AboutScreen(
                currentVersion = currentVersion,
                updateStatus = updateStatus,
                onCheckUpdates = onCheckUpdates,
                modifier = Modifier.padding(inner),
            )
        }
    }
}
