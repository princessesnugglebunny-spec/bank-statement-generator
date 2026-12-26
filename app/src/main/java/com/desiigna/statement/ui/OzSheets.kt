package com.desiigna.statement.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.desiigna.statement.oz.OzConfig

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OzSheet(title: String, subtitle: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            content()
            androidx.compose.foundation.layout.Spacer(Modifier.heightIn(min = 24.dp))
        }
    }
}

@Composable
internal fun OzSettingsSheet(
    config: OzConfig,
    apiKeyMasked: String,
    onConfig: ((OzConfig) -> OzConfig) -> Unit,
    onSaveKey: (String) -> Unit,
    onTest: () -> Unit,
    onDismiss: () -> Unit,
) {
    var keyInput by remember { mutableStateOf("") }
    var radiusText by remember(config.radiusKm) { mutableStateOf(config.radiusKm.toString()) }
    OzSheet("Settings", "Hosted OpenAI-compatible endpoint. Keys stay on this device.", onDismiss) {
        SwitchRow("Enable Oz", config.enabled) { v -> onConfig { it.copy(enabled = v) } }
        SwitchRow("Online consent — suburb/postcode/radius only", config.onlineConsent) { v -> onConfig { it.copy(onlineConsent = v) } }
        SwitchRow("Use local corpus", config.useLocalCorpus) { v -> onConfig { it.copy(useLocalCorpus = v) } }
        SwitchRow("Use online discovery", config.useOnlineDiscovery) { v -> onConfig { it.copy(useOnlineDiscovery = v) } }
        OutlinedTextField(config.baseUrl, { v -> onConfig { it.copy(baseUrl = v) } }, label = { Text("Base URL") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(config.model, { v -> onConfig { it.copy(model = v) } }, label = { Text("Model") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(keyInput, { keyInput = it }, label = { Text("API key (not exported)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onSaveKey(keyInput); keyInput = "" },
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PiraxColors.Accent),
            ) { Text("Save key", color = PiraxColors.OnAccent) }
            OutlinedButton(onClick = onTest, modifier = Modifier.heightIn(min = 48.dp)) { Text("Test connection") }
        }
        if (apiKeyMasked.isNotBlank()) Text("Saved key: $apiKeyMasked", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(config.category, { v -> onConfig { it.copy(category = v) } }, label = { Text("Scan category") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(radiusText, { v ->
            radiusText = v
            v.toDoubleOrNull()?.let { km -> onConfig { c -> c.copy(radiusKm = km.coerceIn(1.0, 25.0)) } }
        }, label = { Text("Radius km (1–25)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        SwitchRow("Google Places (optional)", config.useGooglePlaces) { v -> onConfig { it.copy(useGooglePlaces = v) } }
        if (config.useGooglePlaces) {
            OutlinedTextField(config.googlePlacesKey, { v -> onConfig { it.copy(googlePlacesKey = v) } }, label = { Text("Google Places key") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        }
        Text("Lookup sends only suburb, postcode, radius and category. Name, account and date of birth are never sent.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f).padding(end = 12.dp), style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
