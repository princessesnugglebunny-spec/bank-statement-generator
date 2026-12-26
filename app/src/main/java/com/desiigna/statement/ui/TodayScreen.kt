package com.desiigna.statement.ui

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.desiigna.statement.core.au.AuMoney
import com.desiigna.statement.core.checks.BalanceReconciler
import com.desiigna.statement.core.checks.SubscriptionDetector
import com.desiigna.statement.data.Guides
import com.desiigna.statement.data.ImportedGuide
import com.desiigna.statement.data.Statement
import com.desiigna.statement.data.formatMoney

@Composable
fun TodayScreen(
    statement: Statement?,
    savedStatements: Int,
    savedIds: Int,
    candidateCount: Int,
    corpusCount: Int,
    importedGuides: List<ImportedGuide> = emptyList(),
    onOpenStatements: () -> Unit,
    onOpenId: () -> Unit,
    onOpenOz: () -> Unit,
    onUploadGuide: () -> Unit = {},
    onDeleteGuide: (ImportedGuide) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val recon = remember(statement) { statement?.let { BalanceReconciler.reconcileStatement(it) } }
    val recurring = remember(statement) { statement?.let { SubscriptionDetector.recurring(it.transactions) } ?: emptyList() }
    val topSpend = remember(statement) { statement?.let { SubscriptionDetector.topSpend(it.transactions) } ?: emptyList() }

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier.widthIn(max = 760.dp).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Today", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Your money at a glance. Exact cents, local records only.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (statement == null) {
                SectionCard(title = "No statement yet", subtitle = "Create one to see your position, top spend, and recurring charges here.") {
                    Button(
                        onClick = onOpenStatements,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PiraxColors.Accent),
                    ) { Text("Create a statement", color = PiraxColors.OnAccent) }
                }
            } else {
                SectionCard(
                    title = "Position",
                    subtitle = "${statement.details.fromDate} – ${statement.details.toDate}",
                ) {
                    MoneyRow("Opening balance", formatMoney(statement.details.openingBalance))
                    MoneyRow("Money in", formatMoney(statement.totalCredit), color = PiraxColors.Success)
                    MoneyRow("Money out", formatMoney(statement.totalDebit), color = PiraxColors.Danger)
                    MoneyRow("Closing balance", formatMoney(statement.closingBalance), bold = true)
                    if (recon != null) {
                        Text(
                            if (recon.ok) "Balances reconcile to the cent."
                            else "Balance check failed at row ${recon.firstMismatchIndex + 1}: expected ${AuMoney.formatCents(recon.expectedCents)}, shows ${AuMoney.formatCents(recon.actualCents)}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (recon.ok) PiraxColors.Success else PiraxColors.CautionText,
                        )
                    }
                }

                SectionCard(title = "Top spend") {
                    if (topSpend.isEmpty()) {
                        Text("No debits in this statement yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    topSpend.forEach { spend ->
                        MoneyRow(spend.name, AuMoney.formatCents(spend.totalCents), trailing = "${spend.count}x")
                    }
                }

                SectionCard(title = "Recurring charges", subtitle = "Merchants debited more than once in this statement.") {
                    if (recurring.isEmpty()) {
                        Text("No recurring charges detected.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    recurring.take(8).forEach { charge ->
                        MoneyRow(
                            charge.name,
                            AuMoney.formatCents(charge.totalCents),
                            trailing = "${charge.count} payments · avg ${AuMoney.formatCents(charge.averageCents)}",
                        )
                    }
                }
            }

            SectionCard(title = "Documents") {
                NavRow("Saved statements", "$savedStatements") { onOpenStatements() }
                NavRow("Saved ID cards", "$savedIds") { onOpenId() }
                NavRow("Oz candidates", "$candidateCount pending · $corpusCount accepted") { onOpenOz() }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                    Button(
                        onClick = onOpenStatements,
                        modifier = Modifier.heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PiraxColors.Accent),
                    ) { Text("New statement", color = PiraxColors.OnAccent) }
                    OutlinedButton(onClick = onOpenOz, modifier = Modifier.heightIn(min = 48.dp)) { Text("Ask Oz") }
                }
            }

            SectionCard(title = "Guides", subtitle = "Plain-language AU money basics. Upload .txt/.md guides to read here.") {
                OutlinedButton(onClick = onUploadGuide, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("Upload guide (.txt / .md)")
                }
                if (importedGuides.isNotEmpty()) {
                    Text("Your guides", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    importedGuides.forEach { guide ->
                        SectionCard(title = guide.title, subtitle = guide.fileName, collapsible = true, initiallyExpanded = false) {
                            Text(guide.body.ifBlank { "(Empty file)" }, style = MaterialTheme.typography.bodySmall)
                            OutlinedButton(onClick = { onDeleteGuide(guide) }) { Text("Remove") }
                        }
                    }
                }
                Text("Built-in guides", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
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
        }
    }
}

@Composable
private fun MoneyRow(label: String, value: String, color: androidx.compose.ui.graphics.Color = PiraxColors.Ink, bold: Boolean = false, trailing: String? = null) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
            if (trailing != null) Text(trailing, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold, color = color)
    }
}

@Composable
private fun NavRow(label: String, detail: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onClick() }.heightIn(min = 48.dp).padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(detail, style = MaterialTheme.typography.bodySmall, color = PiraxColors.Accent, fontWeight = FontWeight.SemiBold)
    }
}
