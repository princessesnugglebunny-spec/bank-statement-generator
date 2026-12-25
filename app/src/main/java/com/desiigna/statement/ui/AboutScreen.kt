package com.desiigna.statement.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.desiigna.statement.R

@Composable
fun AboutScreen(
    currentVersion: String,
    updateStatus: String,
    onCheckUpdates: () -> Unit,
    onExportBackup: () -> Unit = {},
    onImportBackup: () -> Unit = {},
    onClearAllData: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier.widthIn(max = 640.dp).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    stringResource(R.string.about_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = PiraxColors.Muted,
                )
            }
            SectionCard(title = stringResource(R.string.version), subtitle = currentVersion) {
                Button(
                    onClick = onCheckUpdates,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = PiraxColors.Accent),
                ) { Text(stringResource(R.string.check_updates), color = PiraxColors.OnAccent) }
                if (updateStatus.isNotBlank()) {
                    Text(updateStatus, style = MaterialTheme.typography.bodySmall, color = PiraxColors.Muted)
                }
            }
            SectionCard(title = stringResource(R.string.disclaimer_title)) {
                Text(stringResource(R.string.disclaimer_body_1), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.disclaimer_body_2), style = MaterialTheme.typography.bodySmall, color = PiraxColors.Muted)
                Text(stringResource(R.string.about_local_data), style = MaterialTheme.typography.bodySmall, color = PiraxColors.Muted)
            }
            SectionCard(title = "Local data") {
                OutlinedButton(onClick = onExportBackup, modifier = Modifier.fillMaxWidth()) { Text("Export backup (JSON)") }
                OutlinedButton(onClick = onImportBackup, modifier = Modifier.fillMaxWidth()) { Text("Import backup (JSON)") }
            }
            OutlinedButton(onClick = onClearAllData, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.clear_all_data), color = PiraxColors.Danger)
            }
        }
    }
}
