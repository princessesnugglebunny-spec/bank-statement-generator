package com.desiigna.statement.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.desiigna.statement.R
import com.desiigna.statement.data.Guides

@Composable
fun AboutScreen(
    currentVersion: String,
    updateStatus: String,
    onCheckUpdates: () -> Unit,
    onExportBackup: () -> Unit = {},
    onImportBackup: () -> Unit = {},
    onClearAllData: () -> Unit,
    crashLogText: String = "",
    liveBgEnabled: Boolean = false,
    onLiveBgChange: (Boolean) -> Unit = {},
    weatherHometown: String = "",
    weatherStatus: String = "",
    onWeatherHometownChange: (String) -> Unit = {},
    onWeatherRefresh: () -> Unit = {},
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            SectionCard(title = stringResource(R.string.version), subtitle = currentVersion) {
                Button(
                    onClick = onCheckUpdates,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = PiraxColors.Accent),
                ) { Text(stringResource(R.string.check_updates), color = PiraxColors.OnAccent) }
                if (updateStatus.isNotBlank()) {
                    Text(updateStatus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            SectionCard(title = stringResource(R.string.disclaimer_title)) {
                Text(stringResource(R.string.disclaimer_body_1), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.disclaimer_body_2), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(stringResource(R.string.about_local_data), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            SectionCard(title = "Guides", subtitle = "Plain-language AU money basics. Information only — not financial advice.") {
                Guides.all.forEach { guide ->
                    SectionCard(
                        title = guide.title,
                        subtitle = guide.subtitle,
                        collapsible = true,
                        initiallyExpanded = false,
                    ) {
                        guide.body.forEach { paragraph ->
                            Text(paragraph, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            SectionCard(title = "Appearance") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Live weather background", style = MaterialTheme.typography.bodyMedium)
                        Text("Animated weather sky behind the app. Off by default. Uses your hometown for real-time weather.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = liveBgEnabled, onCheckedChange = onLiveBgChange)
                }
                androidx.compose.material3.OutlinedTextField(
                    value = weatherHometown,
                    onValueChange = onWeatherHometownChange,
                    label = { Text("Hometown (city/suburb or lat,lon)") },
                    placeholder = { Text("e.g. Dubbo NSW or -32.25,148.60") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                OutlinedButton(onClick = onWeatherRefresh, modifier = Modifier.fillMaxWidth()) {
                    Text("Refresh weather")
                }
                if (weatherStatus.isNotBlank()) {
                    Text(weatherStatus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            SectionCard(title = "Diagnostics") {
                if (crashLogText.isBlank()) {
                    Text("No crash log recorded on this device.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Text(crashLogText.take(3000), style = MaterialTheme.typography.bodySmall, color = PiraxColors.Danger)
                }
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
