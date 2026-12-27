package com.desiigna.statement.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.desiigna.statement.oz.ChatMessage
import com.desiigna.statement.oz.FileRow
import com.desiigna.statement.oz.SourceCard
import com.desiigna.statement.oz.OzErrorKind
import com.desiigna.statement.oz.OzToolNames
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun OzTimeline(
    messages: List<ChatMessage>,
    busy: Boolean,
    phase: String,
    reduceMotion: Boolean,
    canRetry: Boolean,
    listState: LazyListState,
    onApprove: (String) -> Unit,
    onReject: (String) -> Unit,
    onUndo: (String) -> Unit,
    onRetry: () -> Unit,
    onDismiss: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(messages.size, key = { messages[it].id }, contentType = { messages[it].kind }) { index ->
            val message = messages[index]
            val prevDay = messages.getOrNull(index - 1)?.let { dayLabel(it.ts) }
            if (prevDay != dayLabel(message.ts)) {
                DateDivider(dayLabel(message.ts))
            }
            OzMessageFrame(reduceMotion = reduceMotion) {
                OzMessageRow(
                    message = message,
                    phase = phase,
                    isStreaming = busy && index == messages.lastIndex && message.role == "assistant" && message.kind == "text",
                    canRetry = canRetry,
                    onApprove = { onApprove(message.id) },
                    onReject = { onReject(message.id) },
                    onUndo = { onUndo(message.id) },
                    onRetry = onRetry,
                    onDismiss = { onDismiss(message.id) },
                )
            }
        }
    }
}

@Composable
private fun OzMessageFrame(reduceMotion: Boolean, content: @Composable () -> Unit) {
    var shown by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(Unit) { shown = true }
    if (reduceMotion) {
        content()
    } else {
        AnimatedVisibility(
            visible = shown,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it / 3 }),
            exit = fadeOut() + shrinkVertically(),
        ) { content() }
    }
}

@Composable
private fun DateDivider(label: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f).height(1.dp).background(PiraxColors.Line))
        Text(label, modifier = Modifier.padding(horizontal = 10.dp), style = MaterialTheme.typography.labelSmall, color = PiraxColors.Muted)
        Box(Modifier.weight(1f).height(1.dp).background(PiraxColors.Line))
    }
}

@Composable
private fun OzMessageRow(
    message: ChatMessage,
    phase: String,
    isStreaming: Boolean,
    canRetry: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onUndo: (String) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    when {
        message.kind == "notice" || message.role == "system" -> NoticeRow(message.text)
        message.kind == "tool" -> ToolReceipt(message, onApprove, onReject, onUndo)
        message.kind == "error" -> ErrorCard(message, canRetry, onRetry, onDismiss)
        message.role == "user" -> UserEntry(message)
        else -> AssistantEntry(message, isStreaming, phase)
    }
}

@Composable
private fun NoticeRow(text: String) {
    Text(
        text,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        style = MaterialTheme.typography.bodySmall,
        color = PiraxColors.Muted,
    )
}

@Composable
private fun UserEntry(message: ChatMessage) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
        Box(
            Modifier
                .widthIn(max = 560.dp)
                .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 6.dp))
                .background(PiraxColors.Ink)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Text(message.text, style = MaterialTheme.typography.bodyLarge.copy(color = PiraxColors.Paper))
        }
        Text(timeLabel(message.ts), modifier = Modifier.padding(top = 4.dp), style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun AssistantEntry(message: ChatMessage, isStreaming: Boolean, phase: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        OzAvatar(size = 34)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Surface(
                color = PiraxColors.Surface,
                shape = RoundedCornerShape(topStart = 6.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 18.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, PiraxColors.Line),
            ) {
                Box(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    if (message.text.isBlank() && isStreaming) {
                        ThinkingDots(phase.ifBlank { "Thinking" })
                    } else {
                        Text(message.text.ifBlank { "…" }, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            Text("Oz · ${timeLabel(message.ts)}", modifier = Modifier.padding(top = 4.dp), style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
internal fun OzAvatar(size: Int) {
    Box(
        Modifier
            .size(size.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(PiraxColors.Ink)
            .semantics { contentDescription = "Oz" },
        contentAlignment = Alignment.Center,
    ) {
        Text("O", color = PiraxColors.Paper, fontSize = (size * 0.55f).sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ThinkingDots(label: String) {
    Row(Modifier.heightIn(min = 24.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(3) { i ->
            var pulse by remember { mutableStateOf(false) }
            LaunchedEffect(i) {
                while (true) {
                    pulse = !pulse
                    kotlinx.coroutines.delay(260L + i * 110L)
                }
            }
            Box(
                Modifier
                    .size(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (pulse) PiraxColors.Accent else PiraxColors.Line),
            )
        }
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = PiraxColors.Muted)
    }
}

@Composable
private fun ToolReceipt(message: ChatMessage, onApprove: () -> Unit, onReject: () -> Unit, onUndo: (String) -> Unit) {
    var expanded by rememberSaveable(message.id) { mutableStateOf(message.toolStatus == "pending") }
    val icon = toolIcon(message.toolName)
    val statusText = when (message.toolStatus) {
        "pending" -> "Needs approval"
        "running" -> "Running…"
        "done" -> "Done"
        "error" -> "Rejected"
        else -> message.toolStatus
    }
    Column(Modifier.fillMaxWidth().padding(start = 44.dp)) {
        Surface(
            color = PiraxColors.SurfaceMutedInner,
            shape = RoundedCornerShape(14.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, PiraxColors.Line),
        ) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Row(
                    Modifier.fillMaxWidth().clickable { expanded = !expanded },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(32.dp).clip(RoundedCornerShape(9.dp)).background(PiraxColors.SurfaceAlt),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(icon, contentDescription = null, tint = PiraxColors.Ink, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(message.text, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 2)
                        Text(statusText, style = MaterialTheme.typography.labelSmall)
                    }
                    Icon(
                        if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (expanded) "Hide details" else "Show details",
                        tint = PiraxColors.Muted,
                    )
                }
                AnimatedVisibility(visible = expanded) {
                    Column(Modifier.padding(top = 8.dp)) {
                        val sourceCards = SourceCard.parse(message.toolDetail)
                        val fileRows = FileRow.parse(message.toolDetail)
                        if (sourceCards.isNotEmpty()) {
                            Column(Modifier.padding(top = 4.dp)) {
                                sourceCards.forEach { c ->
                                    Surface(
                                        color = PiraxColors.SurfaceMutedInner,
                                        shape = RoundedCornerShape(10.dp),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, PiraxColors.Line),
                                    ) {
                                        Row(
                                            Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(Icons.Filled.Place, contentDescription = null, tint = PiraxColors.Muted, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Column(Modifier.weight(1f)) {
                                                Text(c.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                                Text(c.url, style = MaterialTheme.typography.bodySmall, color = PiraxColors.Muted, maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (fileRows.isNotEmpty()) {
                            Column(Modifier.padding(top = 4.dp)) {
                                fileRows.forEach { r ->
                                    Row(
                                        Modifier.padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Filled.Save, contentDescription = null, tint = PiraxColors.Muted, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(r.path, style = MaterialTheme.typography.bodySmall, color = PiraxColors.Ink, maxLines = 1)
                                    }
                                }
                            }
                        }
                        if (message.toolDetail.isNotBlank()) {
                            Text(message.toolDetail, style = MaterialTheme.typography.bodySmall, color = PiraxColors.Ink)
                        } else {
                            Text("No details yet.", style = MaterialTheme.typography.bodySmall, color = PiraxColors.Muted)
                        }
                    }
                }
                if (message.toolName in setOf(OzToolNames.UNDO_LAST_WRITE, OzToolNames.UNDO_LAST_DRAFT, OzToolNames.UNDO_LAST_SANDBOX) && message.toolStatus == "done") {
                    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onUndo(message.id) }, modifier = Modifier.heightIn(min = 44.dp)) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Undo")
                        }
                    }
                }
                if (message.toolStatus == "pending") {
                    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onApprove,
                            modifier = Modifier.heightIn(min = 44.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PiraxColors.Accent),
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Approve", color = PiraxColors.OnAccent)
                        }
                        OutlinedButton(onClick = onReject, modifier = Modifier.heightIn(min = 44.dp)) {
                            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Reject")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorCard(message: ChatMessage, canRetry: Boolean, onRetry: () -> Unit, onDismiss: () -> Unit) {
    val kind = runCatching { OzErrorKind.valueOf(message.errorKind) }.getOrNull() ?: OzErrorKind.UNKNOWN
    Column(Modifier.fillMaxWidth().padding(start = 44.dp)) {
        Surface(
            color = PiraxColors.CautionBg,
            shape = RoundedCornerShape(14.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, PiraxColors.Line),
        ) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = PiraxColors.CautionText, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(kind.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = PiraxColors.CautionText)
                }
                Text(message.text, style = MaterialTheme.typography.bodySmall, color = PiraxColors.Ink)
                if (message.toolDetail.isNotBlank()) {
                    Text(message.toolDetail, style = MaterialTheme.typography.bodySmall, color = PiraxColors.Muted, maxLines = 4)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                    if (canRetry) {
                        OutlinedButton(onClick = onRetry, modifier = Modifier.heightIn(min = 44.dp)) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Retry")
                        }
                    }
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 44.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Dismiss")
                    }
                }
            }
        }
    }
}

private fun toolIcon(toolName: String): ImageVector = when (toolName) {
    "places_scan" -> Icons.Filled.Place
    "memory_set", "memory_get", "snapshot_create" -> Icons.Filled.Save
    "corpus_search" -> Icons.Filled.Search
    "settings_test" -> Icons.Filled.Check
    else -> Icons.Filled.Error
}

private fun dayLabel(ts: Long): String = SimpleDateFormat("EEE d MMM yyyy", Locale.ENGLISH).format(Date(ts))
private fun timeLabel(ts: Long): String = SimpleDateFormat("HH:mm", Locale.ENGLISH).format(Date(ts))
