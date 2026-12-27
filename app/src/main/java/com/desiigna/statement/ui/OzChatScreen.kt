package com.desiigna.statement.ui

import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.desiigna.statement.oz.OzViewModel

private enum class OzPanel { NONE, SETTINGS, MEMORY, CANDIDATES, AUDIT, SANDBOX }

@Composable
fun OzChatScreen(
    viewModel: OzViewModel,
    suburb: String,
    postcode: String,
    state: String,
    onCorpusChanged: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ui by viewModel.ui.collectAsState()
    val ctx = LocalContext.current
    var draft by rememberSaveable { mutableStateOf("") }
    var panel by rememberSaveable { mutableStateOf(OzPanel.NONE.name) }
    var menuOpen by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val reduceMotion = remember {
        runCatching { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }.getOrDefault(false)
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = runCatching { ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.readText().orEmpty() }.getOrDefault("")
        if (text.isNotBlank()) viewModel.importCorpus(text, uri.lastPathSegment ?: "import")
    }
    fun launchImport() = importLauncher.launch(arrayOf("text/*", "application/json", "application/geo+json", "*/*"))

    val sandboxImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val bytes = runCatching { ctx.contentResolver.openInputStream(uri)?.readBytes() ?: ByteArray(0) }.getOrDefault(ByteArray(0))
        if (bytes.isNotEmpty()) {
            val name = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':') ?: "import.bin"
            viewModel.importFileToSandbox(name, bytes)
        }
    }
    fun launchSandboxImport() = sandboxImportLauncher.launch(arrayOf("*/*"))

    var pendingExportBytes by remember { mutableStateOf<ByteArray?>(null) }
    val sandboxExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri: Uri? ->
        val bytes = pendingExportBytes
        if (uri != null && bytes != null) {
            runCatching { ctx.contentResolver.openOutputStream(uri)?.use { it.write(bytes) } }
            viewModel.notifySandbox("Exported sandbox file.")
        }
        pendingExportBytes = null
    }
    fun launchSandboxExport(path: String) {
        val bytes = viewModel.readSandboxFile(path)
        if (bytes == null) {
            viewModel.notifySandbox("Sandbox file not found: $path")
            return
        }
        pendingExportBytes = bytes
        sandboxExportLauncher.launch(path.substringAfterLast('/').ifBlank { "export.bin" })
    }

    LaunchedEffect(ui.snapshots.firstOrNull()?.contentHash, suburb, postcode) {
        val seed = ("$suburb|$postcode|${ui.snapshots.firstOrNull()?.contentHash.orEmpty()}").hashCode().toLong()
        onCorpusChanged(viewModel.corpusForGeneration(postcode, suburb, seed))
    }
    LaunchedEffect(suburb, postcode, state, ui.config.enabled, ui.config.onlineConsent) {
        viewModel.setAddress(suburb, postcode, state)
        viewModel.rememberAddress(suburb, postcode, state)
        viewModel.autoScanIfNeeded(suburb, postcode)
    }
    val lastTextLength = ui.messages.lastOrNull()?.text?.length ?: 0
    LaunchedEffect(ui.messages.size, lastTextLength) {
        val lastIndex = ui.messages.lastIndex
        if (lastIndex >= 0) {
            if (reduceMotion) listState.scrollToItem(lastIndex) else listState.animateScrollToItem(lastIndex)
        }
    }

    Box(modifier.fillMaxSize().background(PiraxColors.Paper), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.fillMaxWidth().widthIn(max = 760.dp).fillMaxSize()) {
            OzHeader(
                liveLabel = ui.liveLabel,
                enabled = ui.config.enabled,
                busy = ui.busy,
                model = ui.config.model,
                candidateCount = ui.candidates.size,
                menuOpen = menuOpen,
                onMenuChange = { menuOpen = it },
                onNewThread = { viewModel.newThread(); menuOpen = false },
                onOpenPanel = { name -> panel = name; menuOpen = false },
            )
            HorizontalDivider(color = PiraxColors.Line)

            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (ui.messages.isEmpty()) {
                    OzEmptyState(
                        enabled = ui.config.enabled,
                        candidateCount = ui.candidates.size,
                        corpusCount = ui.corpus.size,
                        suburb = suburb,
                        postcode = postcode,
                        onSuggestion = { prompt -> draft = prompt },
                        onScan = { viewModel.scanNearby(suburb, postcode) },
                        onOpenCandidates = { panel = OzPanel.CANDIDATES.name },
                        onTest = { viewModel.testConnection() },
                        onImport = { launchImport() },
                    )
                } else {
                    OzTimeline(
                        messages = ui.messages,
                        busy = ui.busy,
                        phase = ui.phase,
                        reduceMotion = reduceMotion,
                        canRetry = ui.lastUserText.isNotBlank() && !ui.busy,
                        listState = listState,
                        onApprove = { viewModel.approvePending(it) },
                        onReject = { viewModel.rejectPending(it) },
                        onUndo = { viewModel.undoAgain(it) },
                        onRetry = { viewModel.retryLast() },
                        onDismiss = { viewModel.dismissMessage(it) },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            if (ui.candidates.isNotEmpty()) {
                Surface(color = PiraxColors.CautionBg, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().clickable { panel = OzPanel.CANDIDATES.name }.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("${ui.candidates.size} candidate(s) awaiting review", style = MaterialTheme.typography.bodySmall, color = PiraxColors.CautionText)
                        Text("Review", style = MaterialTheme.typography.labelLarge, color = PiraxColors.Accent)
                    }
                }
            }

            OzCapabilityTray(
                candidateCount = ui.candidates.size,
                enabled = ui.config.enabled,
                busy = ui.busy,
                onScan = { viewModel.scanNearby(suburb, postcode) },
                onImport = { launchImport() },
                onTest = { viewModel.testConnection() },
                onSnapshot = { viewModel.createSnapshot() },
                onBalance = { if (!ui.busy) viewModel.sendMessage("/balance") },
                onDoctor = { if (!ui.busy) viewModel.sendMessage("/doctor") },
                onImportSandbox = { launchSandboxImport() },
                onOpenCandidates = { panel = OzPanel.CANDIDATES.name },
            )
            OzComposer(
                draft = draft,
                onDraftChange = { draft = it },
                busy = ui.busy,
                enabled = ui.config.enabled,
                onSend = {
                    val text = draft.trim()
                    if (text.isNotEmpty()) {
                        draft = ""
                        viewModel.sendMessage(text)
                    }
                },
                onStop = { viewModel.stopChat() },
                onAttach = { launchImport() },
            )
        }
    }

    when (OzPanel.valueOf(panel)) {
        OzPanel.SETTINGS -> OzSettingsSheet(
            config = ui.config,
            apiKeyMasked = ui.apiKeyMasked,
            onConfig = { update -> viewModel.updateConfig(update) },
            onSaveKey = { viewModel.saveApiKey(it) },
            onTest = { viewModel.testConnection() },
            onDismiss = { panel = OzPanel.NONE.name },
        )
        OzPanel.MEMORY -> OzMemorySheet(
            facts = ui.facts,
            corpus = ui.corpus,
            snapshots = ui.snapshots,
            onSnapshot = { viewModel.createSnapshot() },
            onClearMemory = { viewModel.clearMemory() },
            onDismiss = { panel = OzPanel.NONE.name },
        )
        OzPanel.CANDIDATES -> OzCandidatesSheet(
            candidates = ui.candidates,
            onAccept = { viewModel.acceptCandidates(it) },
            onReject = { viewModel.rejectCandidates(it) },
            onClear = { viewModel.clearCandidates() },
            onDismiss = { panel = OzPanel.NONE.name },
        )
        OzPanel.AUDIT -> OzAuditSheet(log = ui.log, onDismiss = { panel = OzPanel.NONE.name })
        OzPanel.SANDBOX -> OzSandboxSheet(
            files = viewModel.listSandboxFiles(),
            onImport = { launchSandboxImport(); panel = OzPanel.NONE.name },
            onExport = { path -> launchSandboxExport(path) },
            onDelete = { path -> viewModel.deleteSandboxFile(path); panel = OzPanel.SANDBOX.name },
            onDismiss = { panel = OzPanel.NONE.name },
        )
        OzPanel.NONE -> Unit
    }
}

@Composable
private fun OzHeader(
    liveLabel: String,
    enabled: Boolean,
    busy: Boolean,
    model: String,
    candidateCount: Int,
    menuOpen: Boolean,
    onMenuChange: (Boolean) -> Unit,
    onNewThread: () -> Unit,
    onOpenPanel: (String) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OzAvatar(size = 40)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Oz", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                val dotColor = when {
                    busy -> PiraxColors.Accent
                    enabled -> PiraxColors.Success
                    else -> PiraxColors.Muted
                }
                Box(Modifier.size(8.dp).clip(CircleShape).background(dotColor).semantics { contentDescription = liveLabel })
                Spacer(Modifier.width(6.dp))
                Text(
                    if (busy) liveLabel else if (enabled) "$model · Ready" else "Off",
                    style = MaterialTheme.typography.bodySmall,
                    color = PiraxColors.Muted,
                    maxLines = 1,
                )
            }
        }
        Box {
            IconButton(onClick = { onMenuChange(true) }, modifier = Modifier.size(48.dp).semantics { contentDescription = "Oz options" }) {
                Icon(Icons.Filled.MoreVert, contentDescription = "Oz options")
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { onMenuChange(false) }) {
                DropdownMenuItem(text = { Text("New conversation") }, leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) }, onClick = onNewThread)
                DropdownMenuItem(text = { Text("Memory") }, leadingIcon = { Icon(Icons.Filled.History, contentDescription = null) }, onClick = { onOpenPanel(OzPanel.MEMORY.name) })
                DropdownMenuItem(
                    text = { Text(if (candidateCount > 0) "Candidates · $candidateCount" else "Candidates") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
                    onClick = { onOpenPanel(OzPanel.CANDIDATES.name) },
                )
                DropdownMenuItem(text = { Text("Settings") }, leadingIcon = { Icon(Icons.Filled.Settings, contentDescription = null) }, onClick = { onOpenPanel(OzPanel.SETTINGS.name) })
                DropdownMenuItem(text = { Text("Sandbox files") }, leadingIcon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) }, onClick = { onOpenPanel(OzPanel.SANDBOX.name) })
                DropdownMenuItem(text = { Text("Audit log") }, leadingIcon = { Icon(Icons.Filled.History, contentDescription = null) }, onClick = { onOpenPanel(OzPanel.AUDIT.name) })
            }
        }
    }
}

@Composable
private fun OzEmptyState(
    enabled: Boolean,
    candidateCount: Int,
    corpusCount: Int,
    suburb: String,
    postcode: String,
    onSuggestion: (String) -> Unit,
    onScan: () -> Unit,
    onOpenCandidates: () -> Unit,
    onTest: () -> Unit,
    onImport: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
    ) {
        OzAvatar(size = 56)
        Spacer(Modifier.heightIn(min = 14.dp))
        Text("Oz", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
            "Ask, scan, import — answers and tool receipts land here. Memory stays on this device.",
            modifier = Modifier.padding(top = 6.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = PiraxColors.Muted,
        )
        Spacer(Modifier.heightIn(min = 18.dp))
        val place = listOf(suburb, postcode).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "my area" }
        SuggestionChip("Scan nearby businesses around $place") { onScan() }
        SuggestionChip("What do you remember about this address?") { onSuggestion("What facts do you have about $place? Answer from memory, and use memory_get if needed.") }
        SuggestionChip("Test the endpoint connection") { onTest() }
        if (candidateCount > 0) {
            SuggestionChip("Review $candidateCount pending candidate(s)") { onOpenCandidates() }
        }
        SuggestionChip("Import a CSV or GeoJSON corpus") { onImport() }
        Spacer(Modifier.heightIn(min = 12.dp))
        Text(
            if (enabled) "Corpus: $corpusCount accepted · $candidateCount pending" else "Oz is off. Open Settings from the menu above to enable it.",
            style = MaterialTheme.typography.bodySmall,
            color = PiraxColors.Muted,
        )
    }
}

@Composable
private fun SuggestionChip(label: String, onClick: () -> Unit) {
    Surface(
        color = PiraxColors.Surface,
        shape = RoundedCornerShape(999.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, PiraxColors.Line),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).heightIn(min = 48.dp),
        onClick = onClick,
    ) {
        Box(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), contentAlignment = Alignment.CenterStart) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
