package com.desiigna.statement.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
internal fun OzCapabilityTray(
    candidateCount: Int,
    enabled: Boolean,
    busy: Boolean,
    onScan: () -> Unit,
    onImport: () -> Unit,
    onTest: () -> Unit,
    onSnapshot: () -> Unit,
    onBalance: () -> Unit = {},
    onDoctor: () -> Unit = {},
    onOpenCandidates: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TrayChip("Scan nearby", Icons.Filled.Place, enabled = enabled && !busy, onClick = onScan)
        TrayChip("Import corpus", Icons.Filled.FolderOpen, enabled = !busy, onClick = onImport)
        TrayChip("Test connection", Icons.Filled.Check, enabled = !busy, onClick = onTest)
        TrayChip("Snapshot", Icons.Filled.Save, enabled = !busy, onClick = onSnapshot)
        TrayChip("Balance check", Icons.Filled.Check, enabled = !busy, onClick = onBalance)
        TrayChip("Doctor", Icons.Filled.Check, enabled = !busy, onClick = onDoctor)
        TrayChip(if (candidateCount > 0) "Candidates · $candidateCount" else "Candidates", Icons.AutoMirrored.Filled.List, enabled = true, onClick = onOpenCandidates)
    }
}

@Composable
private fun TrayChip(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(999.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(0.dp, MaterialTheme.colorScheme.surface, RoundedCornerShape(999.dp)),
        onClick = onClick,
        enabled = enabled,
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = if (enabled) PiraxColors.Accent else MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = if (enabled) PiraxColors.Ink else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
internal fun OzComposer(
    draft: String,
    onDraftChange: (String) -> Unit,
    busy: Boolean,
    enabled: Boolean,
    onSend: () -> Unit,
    onStop: () -> Unit,
    onAttach: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, shadowElevation = 3.dp, modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                IconButton(onClick = onAttach, modifier = Modifier.size(48.dp).semantics { contentDescription = "Attach CSV or GeoJSON corpus file" }) {
                    Icon(Icons.Filled.AttachFile, contentDescription = "Attach corpus file", tint = MaterialTheme.colorScheme.onSurface)
                }
                OutlinedTextField(
                    value = draft,
                    onValueChange = onDraftChange,
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Message Oz…  (/help for commands)", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    shape = RoundedCornerShape(24.dp),
                    maxLines = 5,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.background,
                        unfocusedContainerColor = MaterialTheme.colorScheme.background,
                        focusedBorderColor = PiraxColors.Ink,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    ),
                )
                Spacer(Modifier.width(8.dp))
                AnimatedContent(
                    targetState = busy,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "send-stop",
                ) { isBusy ->
                    if (isBusy) {
                        IconButton(
                            onClick = onStop,
                            modifier = Modifier.size(48.dp).clip(CircleShape).background(PiraxColors.Ink),
                        ) {
                            Icon(Icons.Filled.Stop, contentDescription = "Stop", tint = MaterialTheme.colorScheme.background)
                        }
                    } else {
                        IconButton(
                            onClick = onSend,
                            enabled = enabled && draft.isNotBlank(),
                            modifier = Modifier.size(48.dp).clip(CircleShape).background(if (enabled && draft.isNotBlank()) PiraxColors.Accent else MaterialTheme.colorScheme.outline),
                        ) {
                            Icon(Icons.Filled.ArrowUpward, contentDescription = "Send", tint = PiraxColors.OnAccent)
                        }
                    }
                }
            }
            if (!enabled) {
                Text("Oz is off — turn it on in Settings, or use Import/Candidates below.", modifier = Modifier.padding(start = 12.dp, top = 4.dp), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
