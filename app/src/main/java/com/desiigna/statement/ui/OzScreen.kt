package com.desiigna.statement.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.desiigna.statement.oz.OzViewModel

@Composable
fun OzScreen(
    viewModel: OzViewModel,
    suburb: String,
    postcode: String,
    state: String,
    onCorpusChanged: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ui by viewModel.ui.collectAsState()
    val ctx = LocalContext.current
    var apiKeyInput by remember { mutableStateOf("") }
    var prompt by remember { mutableStateOf("") }
    var category by remember(ui.config.category) { mutableStateOf(ui.config.category) }
    var radiusText by remember(ui.config.radiusKm) { mutableStateOf(ui.config.radiusKm.toString()) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = runCatching { ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.readText().orEmpty() }.getOrDefault("")
        if (text.isNotBlank()) viewModel.importCorpus(text, uri.lastPathSegment ?: "import")
    }

    LaunchedEffect(ui.snapshots.firstOrNull()?.contentHash, suburb, postcode) {
        val seed = ("$suburb|$postcode|${ui.snapshots.firstOrNull()?.contentHash.orEmpty()}").hashCode().toLong()
        onCorpusChanged(viewModel.corpusForGeneration(postcode, suburb, seed))
    }
    LaunchedEffect(suburb, postcode, state, ui.config.enabled, ui.config.onlineConsent) {
        viewModel.rememberAddress(suburb, postcode, state)
        viewModel.autoScanIfNeeded(suburb, postcode)
    }

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier.widthIn(max = 760.dp).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Oz", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Local memory + optional online lookup. Generation stays deterministic.", style = MaterialTheme.typography.bodySmall, color = PiraxColors.Muted)
            }

            SectionCard(title = "Status", subtitle = if (ui.busy) "Working…" else if (ui.config.enabled) "Enabled" else "Off") {
                Text(ui.status, style = MaterialTheme.typography.bodySmall)
                if (ui.lastCenter.isNotBlank()) Text("Geocode: ${ui.lastCenter}", style = MaterialTheme.typography.bodySmall, color = PiraxColors.Muted)
                Text("Accepted corpus: ${ui.corpus.size} · Candidates: ${ui.candidates.size} · Snapshots: ${ui.snapshots.size}", style = MaterialTheme.typography.bodySmall, color = PiraxColors.Muted)
            }

            SectionCard(title = "Agent settings", subtitle = "Hosted OpenAI-compatible endpoint") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Enable Oz"); Switch(checked = ui.config.enabled, onCheckedChange = { v -> viewModel.updateConfig { it.copy(enabled = v) } })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Online consent (suburb/postcode/radius only)"); Switch(checked = ui.config.onlineConsent, onCheckedChange = { v -> viewModel.updateConfig { it.copy(onlineConsent = v) } })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Use local corpus"); Switch(checked = ui.config.useLocalCorpus, onCheckedChange = { v -> viewModel.updateConfig { it.copy(useLocalCorpus = v) } })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Use online discovery"); Switch(checked = ui.config.useOnlineDiscovery, onCheckedChange = { v -> viewModel.updateConfig { it.copy(useOnlineDiscovery = v) } })
                }
                OutlinedTextField(value = ui.config.baseUrl, onValueChange = { v -> viewModel.updateConfig { it.copy(baseUrl = v) } }, label = { Text("Base URL") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = ui.config.model, onValueChange = { v -> viewModel.updateConfig { it.copy(model = v) } }, label = { Text("Model") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = apiKeyInput, onValueChange = { apiKeyInput = it }, label = { Text("API key (stored locally, not exported)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { viewModel.saveApiKey(apiKeyInput); apiKeyInput = "" }, colors = ButtonDefaults.buttonColors(containerColor = PiraxColors.Accent)) { Text("Save key", color = PiraxColors.OnAccent) }
                    OutlinedButton(onClick = { viewModel.testConnection() }) { Text("Test connection") }
                }
                if (ui.apiKeyMasked.isNotBlank()) Text("Key: ${ui.apiKeyMasked}", style = MaterialTheme.typography.bodySmall, color = PiraxColors.Muted)
            }

            SectionCard(title = "Nearby business lookup", subtitle = "Uses statement suburb/postcode") {
                Text("Address: ${suburb.ifBlank { "(no suburb)" }} ${postcode.ifBlank { "(no postcode)" }} $state", style = MaterialTheme.typography.bodySmall, color = PiraxColors.Muted)
                OutlinedTextField(value = category, onValueChange = { category = it; viewModel.updateConfig { c -> c.copy(category = it) } }, label = { Text("Category (e.g. supermarket, cafe, pharmacy)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = radiusText, onValueChange = { radiusText = it; it.toDoubleOrNull()?.let { km -> viewModel.updateConfig { c -> c.copy(radiusKm = km.coerceIn(1.0, 25.0)) } } }, label = { Text("Radius km (1-25)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Google Places (optional)"); Switch(checked = ui.config.useGooglePlaces, onCheckedChange = { v -> viewModel.updateConfig { it.copy(useGooglePlaces = v) } })
                }
                if (ui.config.useGooglePlaces) {
                    OutlinedTextField(value = ui.config.googlePlacesKey, onValueChange = { v -> viewModel.updateConfig { it.copy(googlePlacesKey = v) } }, label = { Text("Google Places key") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { viewModel.scanNearby(suburb, postcode, category) }, enabled = !ui.busy, colors = ButtonDefaults.buttonColors(containerColor = PiraxColors.Accent)) { Text("Scan nearby", color = PiraxColors.OnAccent) }
                    OutlinedButton(onClick = { importLauncher.launch(arrayOf("text/*", "application/json", "application/geo+json", "*/*")) }) { Text("Import CSV/GeoJSON") }
                }
                Text("Online lookup sends only suburb/postcode/radius/category. Name/account/DOB are never sent.", style = MaterialTheme.typography.bodySmall, color = PiraxColors.Muted)
            }

            SectionCard(title = "Candidates (${ui.candidates.size})", subtitle = "Accept to add to deterministic corpus snapshot") {
                if (ui.candidates.isEmpty()) Text("No pending candidates.", style = MaterialTheme.typography.bodySmall, color = PiraxColors.Muted)
                ui.candidates.take(30).forEach { b ->
                    CandidateRow(name = b.name, detail = "${b.category} · ${b.suburb} ${b.postcode} · ${b.source}", onAccept = { viewModel.acceptCandidates(setOf(b.id)) }, onReject = { viewModel.rejectCandidates(setOf(b.id)) })
                }
                if (ui.candidates.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { viewModel.acceptCandidates(ui.candidates.map { it.id }.toSet()) }, colors = ButtonDefaults.buttonColors(containerColor = PiraxColors.Accent)) { Text("Accept all", color = PiraxColors.OnAccent) }
                    OutlinedButton(onClick = { viewModel.clearCandidates() }) { Text("Clear candidates") }
                }
            }

            SectionCard(title = "Accepted corpus (${ui.corpus.size})", subtitle = "Used for statement realism when available") {
                if (ui.corpus.isEmpty()) Text("No accepted businesses yet.", style = MaterialTheme.typography.bodySmall, color = PiraxColors.Muted)
                ui.corpus.take(20).forEach { b ->
                    Text("• ${b.name} — ${b.suburb} ${b.postcode} (${b.source})", style = MaterialTheme.typography.bodySmall)
                }
                if (ui.corpus.size > 20) Text("… and ${ui.corpus.size - 20} more", style = MaterialTheme.typography.bodySmall, color = PiraxColors.Muted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { viewModel.createSnapshot() }) { Text("Save snapshot") }
                    OutlinedButton(onClick = { viewModel.clearMemory() }) { Text("Clear Oz memory", color = PiraxColors.Danger) }
                }
            }

            SectionCard(title = "Ask Oz", subtitle = "On-demand; responses are logged") {
                OutlinedTextField(value = prompt, onValueChange = { prompt = it }, label = { Text("Ask Oz (e.g. suggest realistic merchant categories for this suburb)") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { if (prompt.isNotBlank()) viewModel.askOz(prompt) }, enabled = !ui.busy, colors = ButtonDefaults.buttonColors(containerColor = PiraxColors.Accent)) { Text("Ask", color = PiraxColors.OnAccent) }
                }
            }

            SectionCard(title = "Audit log", subtitle = "Latest actions (hash-chained)") {
                if (ui.log.isEmpty()) Text("No log entries yet.", style = MaterialTheme.typography.bodySmall, color = PiraxColors.Muted)
                ui.log.take(12).forEach { e ->
                    Text("${e.action} · ${e.detail}", style = MaterialTheme.typography.bodySmall)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun CandidateRow(name: String, detail: String, onAccept: () -> Unit, onReject: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        Text(detail, style = MaterialTheme.typography.bodySmall, color = PiraxColors.Muted)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onAccept) { Text("Accept") }
            OutlinedButton(onClick = onReject) { Text("Reject") }
        }
    }
}
