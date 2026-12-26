package com.desiigna.statement.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.desiigna.statement.oz.AgentLogEntry
import com.desiigna.statement.oz.Business
import com.desiigna.statement.oz.CorpusSnapshot
import com.desiigna.statement.oz.MemoryFact

@Composable
internal fun OzMemorySheet(
    facts: List<MemoryFact>,
    corpus: List<Business>,
    snapshots: List<CorpusSnapshot>,
    onSnapshot: () -> Unit,
    onClearMemory: () -> Unit,
    onDismiss: () -> Unit,
) {
    var confirmingClear by remember { mutableStateOf(false) }
    OzSheet("Memory", "Deterministic local facts and accepted corpus.", onDismiss) {
        Text("Facts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        if (facts.isEmpty()) Text("No facts remembered yet.", style = MaterialTheme.typography.bodySmall, color = PiraxColors.Muted)
        facts.take(30).forEach { fact ->
            Text("${fact.key} = ${fact.value}", style = MaterialTheme.typography.bodySmall)
            Text(fact.source, style = MaterialTheme.typography.labelSmall)
        }
        Text("Accepted corpus · ${corpus.size}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        if (corpus.isEmpty()) Text("No accepted businesses yet. Accept candidates to build the corpus.", style = MaterialTheme.typography.bodySmall, color = PiraxColors.Muted)
        corpus.take(30).forEach { b ->
            Text("${b.name} — ${b.suburb} ${b.postcode} (${b.source})", style = MaterialTheme.typography.bodySmall)
        }
        Text("Snapshots · ${snapshots.size}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        snapshots.take(5).forEach { snap ->
            Text("${snap.contentHash.take(12)} · ${snap.businesses.size} businesses · ${snap.sourceSummary}", style = MaterialTheme.typography.bodySmall, color = PiraxColors.Muted)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onSnapshot, modifier = Modifier.heightIn(min = 48.dp)) { Text("Save snapshot") }
            if (!confirmingClear) {
                OutlinedButton(onClick = { confirmingClear = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Clear Oz memory", color = PiraxColors.Danger)
                }
            } else {
                Button(onClick = { onClearMemory(); confirmingClear = false }, modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PiraxColors.Danger)) {
                    Text("Tap again to clear everything", color = PiraxColors.OnAccent)
                }
            }
        }
    }
}

@Composable
internal fun OzCandidatesSheet(
    candidates: List<Business>,
    onAccept: (Set<String>) -> Unit,
    onReject: (Set<String>) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    OzSheet("Candidates", "Review before anything enters the corpus snapshot.", onDismiss) {
        if (candidates.isEmpty()) {
            Text("No pending candidates. Run Scan nearby or import a CSV/GeoJSON file.", style = MaterialTheme.typography.bodyMedium, color = PiraxColors.Muted)
        }
        candidates.take(40).forEach { b ->
            Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Text(b.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text("${b.category} · ${b.suburb} ${b.postcode} · ${b.source}${if (b.license.isNotBlank()) " · ${b.license}" else ""}", style = MaterialTheme.typography.bodySmall, color = PiraxColors.Muted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                    OutlinedButton(onClick = { onAccept(setOf(b.id)) }, modifier = Modifier.heightIn(min = 44.dp)) {
                        Icon(Icons.Filled.Check, contentDescription = null)
                        Text("Accept")
                    }
                    OutlinedButton(onClick = { onReject(setOf(b.id)) }, modifier = Modifier.heightIn(min = 44.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = null)
                        Text("Reject")
                    }
                }
            }
        }
        if (candidates.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onAccept(candidates.map { it.id }.toSet()) },
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PiraxColors.Accent),
                ) { Text("Accept all", color = PiraxColors.OnAccent) }
                OutlinedButton(onClick = onClear, modifier = Modifier.heightIn(min = 48.dp)) { Text("Clear candidates") }
            }
        }
    }
}

@Composable
internal fun OzAuditSheet(log: List<AgentLogEntry>, onDismiss: () -> Unit) {
    OzSheet("Audit log", "Hash-chained record of Oz actions on this device.", onDismiss) {
        if (log.isEmpty()) Text("No audit entries yet.", style = MaterialTheme.typography.bodySmall, color = PiraxColors.Muted)
        log.take(40).forEach { entry ->
            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Text(entry.action, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                if (entry.detail.isNotBlank()) Text(entry.detail, style = MaterialTheme.typography.bodySmall, color = PiraxColors.Muted)
            }
        }
    }
}

@Composable
internal fun OzSandboxSheet(
    files: List<String>,
    onImport: () -> Unit,
    onExport: (String) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    OzSheet("Sandbox files", "App-local Oz workspace. Import files here for Oz to read/OCR; export results back to device.", onDismiss) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onImport, modifier = Modifier.heightIn(min = 48.dp), colors = ButtonDefaults.buttonColors(containerColor = PiraxColors.Accent)) {
                Text("Import file", color = PiraxColors.OnAccent)
            }
        }
        Spacer(Modifier.height(8.dp))
        if (files.isEmpty()) {
            Text("No sandbox files yet.", style = MaterialTheme.typography.bodySmall, color = PiraxColors.Muted)
        } else {
            files.forEach { path ->
                Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Text(path, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onExport(path) }, modifier = Modifier.heightIn(min = 40.dp)) { Text("Export") }
                        OutlinedButton(onClick = { onDelete(path) }, modifier = Modifier.heightIn(min = 40.dp)) { Text("Delete") }
                    }
                }
            }
        }
    }
}
