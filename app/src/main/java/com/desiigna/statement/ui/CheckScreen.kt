package com.desiigna.statement.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.desiigna.statement.core.au.AuAbn
import com.desiigna.statement.core.au.AuBsb
import com.desiigna.statement.core.checks.ScamChecker
import com.desiigna.statement.core.checks.ScamReport
import com.desiigna.statement.core.checks.ScamSignal
import com.desiigna.statement.core.checks.ScamVerdict
import com.desiigna.statement.core.money.MoneyPlanner
import com.desiigna.statement.core.money.StartingFreshChecklist
import com.desiigna.statement.core.au.AuMoney
import com.desiigna.statement.data.formatMoney
import androidx.compose.material3.Checkbox
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType

@Composable
fun CheckScreen(
    sharedText: String = "",
    statement: com.desiigna.statement.data.Statement? = null,
    checklistState: Map<String, Boolean> = emptyMap(),
    onChecklistToggle: (String, Boolean) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    var section by rememberSaveable { mutableStateOf("scam") }
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier.widthIn(max = 760.dp).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Check", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Local-only checks and money decisions. Nothing you enter leaves this device.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SegmentChip("Scam message", section == "scam", Modifier.weight(1f)) { section = "scam" }
                SegmentChip("Validators", section == "validators", Modifier.weight(1f)) { section = "validators" }
                SegmentChip("Plan", section == "plan", Modifier.weight(0.7f)) { section = "plan" }
            }
            when (section) {
                "scam" -> ScamCheckPanel(initialText = sharedText)
                "validators" -> ValidatorsPanel()
                else -> PlanPanel(statement = statement, checklistState = checklistState, onChecklistToggle = onChecklistToggle)
            }
        }
    }
}

@Composable
internal fun SegmentChip(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        color = if (selected) PiraxColors.Ink else PiraxColors.Surface,
        shape = RoundedCornerShape(999.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, PiraxColors.Line),
        modifier = modifier
            .heightIn(min = 48.dp)
            .then(if (selected) Modifier.shadow(3.dp, RoundedCornerShape(999.dp)) else Modifier)
            .semantics { contentDescription = "$label section${if (selected) ", selected" else ""}" },
        onClick = onClick,
    ) {
        Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
            Text(label, color = if (selected) PiraxColors.Paper else PiraxColors.Ink, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun ScamCheckPanel(initialText: String = "") {
    var message by rememberSaveable(initialText) { mutableStateOf(initialText) }
    var sender by rememberSaveable { mutableStateOf("") }
    var unverified by rememberSaveable { mutableStateOf(false) }
    var report by remember { mutableStateOf<ScamReport?>(null) }

    SectionCard(title = "Check a message", subtitle = "Paste a suspicious text or email — patterns common in Australian scams get highlighted.") {
        OutlinedTextField(
            value = message,
            onValueChange = { message = it },
            label = { Text("Message") },
            placeholder = { Text("Paste the text here…") },
            modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
            minLines = 4,
        )
        OutlinedTextField(
            value = sender,
            onValueChange = { sender = it },
            label = { Text("Sender (optional)") },
            placeholder = { Text("e.g. AusPost, +61400000000") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("My phone marked it “Unverified”", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = unverified, onCheckedChange = { unverified = it })
        }
        Button(
            onClick = { report = if (message.isBlank()) null else ScamChecker.check(message, sender, unverified) },
            enabled = message.isNotBlank(),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PiraxColors.Accent),
        ) { Text("Check message", color = PiraxColors.OnAccent) }
    }

    report?.let { result ->
        VerdictCard(result)
        if (result.signals.isNotEmpty()) {
            SectionCard(title = "Highlighted message") {
                Text(highlightedMessage(message, result.signals), style = MaterialTheme.typography.bodyMedium)
            }
            SectionCard(title = "Why it was flagged (${result.signals.size})") {
                result.signals.forEachIndexed { index, signal ->
                    SignalRow(index + 1, signal)
                }
            }
        }
        SectionCard(title = "What to do next") {
            Text(
                "Don't tap links, reply, or call numbers in a suspicious message. Report scams at scamwatch.gov.au/report-a-scam — Telstra customers can forward scam texts to 7226, then delete it. If you tapped, replied, or paid, call your bank on the number on your card straight away and contact IDCARE (idcare.org).",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                "This checker spots known patterns; it can't prove a message is safe.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun VerdictCard(report: ScamReport) {
    val bg = when (report.verdict) {
        ScamVerdict.HIGH -> PiraxColors.CautionBg
        ScamVerdict.MID -> PiraxColors.SurfaceAlt
        ScamVerdict.LOW -> PiraxColors.Surface
    }
    val titleColor = when (report.verdict) {
        ScamVerdict.HIGH -> PiraxColors.CautionText
        ScamVerdict.LOW -> PiraxColors.Success
        ScamVerdict.MID -> PiraxColors.Ink
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, PiraxColors.Line),
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Verdict: ${report.verdict.heading}" },
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(report.verdict.heading, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = titleColor)
            Text(report.verdict.summary, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun SignalRow(number: Int, signal: ScamSignal) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Box(
            Modifier.padding(end = 10.dp).clip(RoundedCornerShape(8.dp)).background(PiraxColors.Ink).padding(horizontal = 8.dp, vertical = 3.dp),
        ) {
            Text("$number", color = PiraxColors.Paper, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(signal.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text(levelLabel(signal.level), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(signal.why, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun levelLabel(level: Int): String = when (level) {
    3 -> "Strong"
    2 -> "Medium"
    else -> "Weak"
}

private fun highlightedMessage(text: String, signals: List<ScamSignal>): AnnotatedString {
    data class Mark(val start: Int, val end: Int, val level: Int, val n: Int)
    val marks = signals.flatMapIndexed { index, signal ->
        signal.ranges.map { Mark(it.first, it.last + 1, signal.level, index + 1) }
    }.sortedWith(compareByDescending<Mark> { it.level }.thenBy { it.start })
    val taken = mutableListOf<IntRange>()
    val keep = marks.filter { mark ->
        val overlaps = taken.any { range -> mark.start < range.last + 1 && mark.end > range.first }
        if (overlaps) false else { taken += mark.start..(mark.end - 1); true }
    }.sortedBy { it.start }
    return buildAnnotatedString {
        var pos = 0
        keep.forEach { mark ->
            append(text.substring(pos, mark.start))
            withStyle(SpanStyle(background = levelColor(mark.level))) {
                append(text.substring(mark.start, mark.end))
            }
            append(" [${mark.n}]")
            pos = mark.end
        }
        append(text.substring(pos))
    }
}

private fun levelColor(level: Int): Color = when (level) {
    3 -> Color(0xFFF3C1B8)
    2 -> Color(0xFFF7E3B0)
    else -> Color(0xFFD8DEE8)
}

@Composable
private fun ValidatorsPanel() {
    var bsb by rememberSaveable { mutableStateOf("") }
    var abn by rememberSaveable { mutableStateOf("") }
    val bsbParts = remember(bsb) { AuBsb.decode(bsb) }
    val abnValid = remember(abn) { if (abn.isBlank()) null else AuAbn.isValid(abn) }

    SectionCard(title = "BSB", subtitle = "Format and decode offline — structure only, not a live register check.") {
        OutlinedTextField(
            value = bsb,
            onValueChange = { bsb = it },
            label = { Text("BSB") },
            placeholder = { Text("062-000") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            isError = bsb.isNotBlank() && bsbParts == null,
            supportingText = {
                when {
                    bsb.isBlank() -> Text("Six digits, e.g. 062-000")
                    bsbParts == null -> Text("BSB must contain exactly 6 digits")
                    else -> Text("Valid format: ${bsbParts.formatted}")
                }
            },
        )
        if (bsbParts != null) {
            DetailRow("Bank code", bsbParts.bankCode + (bsbParts.bankHint?.let { " · $it" }.orEmpty()))
            DetailRow("State code", bsbParts.stateCode)
            DetailRow("Branch code", bsbParts.branchCode)
        }
    }

    SectionCard(title = "ABN", subtitle = "11-digit checksum used by the ATO.") {
        OutlinedTextField(
            value = abn,
            onValueChange = { abn = it },
            label = { Text("ABN") },
            placeholder = { Text("53 005 856 163") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            isError = abnValid == false,
            supportingText = {
                when (abnValid) {
                    null -> Text("11 digits")
                    true -> Text("Valid ABN: ${AuAbn.format(abn)}")
                    else -> Text("Checksum does not match — check the digits")
                }
            },
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun PlanPanel(
    statement: com.desiigna.statement.data.Statement?,
    checklistState: Map<String, Boolean>,
    onChecklistToggle: (String, Boolean) -> Unit,
) {
    var billsText by rememberSaveable { mutableStateOf("") }
    var daysText by rememberSaveable { mutableStateOf("14") }
    var bufferText by rememberSaveable { mutableStateOf("0") }

    val closingCents = if (statement != null) AuMoney.toCents(statement.closingBalance) else 0L
    val billsCents = AuMoney.toCents(billsText.toDoubleOrNull() ?: 0.0)
    val days = daysText.toIntOrNull() ?: 0
    val bufferCents = AuMoney.toCents(bufferText.toDoubleOrNull() ?: 0.0)
    val safe = remember(closingCents, billsCents, days, bufferCents) { MoneyPlanner.safeToSpend(closingCents, billsCents, days, bufferCents) }
    val split = remember(safe.safeTotalCents) { MoneyPlanner.splitLeftover(safe.safeTotalCents) }

    SectionCard(title = "Safe to spend", subtitle = "Numbers only, from the active statement closing balance. Adjust bills, days, and buffer.") {
        if (statement == null) {
            Text("No active statement loaded. Open Documents → Statements to use your real closing balance.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Text("Closing balance: ${formatMoney(statement.closingBalance)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        }
        OutlinedTextField(
            value = billsText,
            onValueChange = { billsText = it.filter { ch -> ch.isDigit() || ch == '.' } },
            label = { Text("Upcoming bills ($)") },
            placeholder = { Text("0.00") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = daysText,
                onValueChange = { daysText = it.filter { ch -> ch.isDigit() } },
                label = { Text("Days until next income") },
                modifier = Modifier.weight(1f),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            OutlinedTextField(
                value = bufferText,
                onValueChange = { bufferText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                label = { Text("Buffer ($)") },
                modifier = Modifier.weight(1f),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
        }
        Surface(color = PiraxColors.SurfaceAlt, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Safe to spend: ${AuMoney.formatCents(safe.safeTotalCents)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = if (safe.safeTotalCents >= 0) PiraxColors.Success else PiraxColors.CautionText)
                if (days > 0) Text("${AuMoney.formatCents(safe.safePerDayCents)} per day for $days days", style = MaterialTheme.typography.bodyMedium)
                Text("After ${AuMoney.formatCents(safe.upcomingBillsCents)} bills and ${AuMoney.formatCents(safe.bufferCents)} buffer.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    SectionCard(title = "Leftover split", subtitle = "A simple 50/30/20 split of what's left after bills and buffer.") {
        if (safe.safeTotalCents <= 0) {
            Text("No leftover to split (safe-to-spend is ${AuMoney.formatCents(safe.safeTotalCents)}).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            MoneyPlanRow("Needs (50%)", AuMoney.formatCents(split.needsCents))
            MoneyPlanRow("Wants (30%)", AuMoney.formatCents(split.wantsCents))
            MoneyPlanRow("Save (20%)", AuMoney.formatCents(split.saveCents), bold = true)
        }
    }

    SectionCard(title = "Starting fresh checklist", subtitle = "Practical local steps. Saved on this device only.") {
        val facts = StartingFreshChecklist.items.associate { it.id to (checklistState[it.id] == true) }
        val doneCount = facts.count { it.value }
        Text("$doneCount/${StartingFreshChecklist.items.size} done", style = MaterialTheme.typography.bodySmall, color = PiraxColors.Muted)
        StartingFreshChecklist.items.forEach { item ->
            val done = checklistState[item.id] == true
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                Checkbox(checked = done, onCheckedChange = { onChecklistToggle(item.id, it) })
                Column(Modifier.padding(top = 10.dp)) {
                    Text(item.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text(item.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun MoneyPlanRow(label: String, value: String, bold: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold)
    }
}
