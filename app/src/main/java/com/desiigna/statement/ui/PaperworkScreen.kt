package com.desiigna.statement.ui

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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.desiigna.statement.core.au.AuMoney
import com.desiigna.statement.data.IncomeSummary
import com.desiigna.statement.data.Receipt
import com.desiigna.statement.data.ReceiptStatus

private val RECEIPT_TYPES = listOf("Payment", "Transfer", "Deposit", "Withdrawal", "Refund", "Fee")

@Composable
fun PaperworkScreen(
    viewModel: PaperworkViewModel,
    profileViewModel: ProfileVaultViewModel,
    onExportReceipt: (Receipt) -> Unit,
    onExportIncome: (IncomeSummary) -> Unit,
    sectionOverride: String? = null,
    showHeader: Boolean = true,
    modifier: Modifier = Modifier,
) {
    var section by rememberSaveable { mutableStateOf(sectionOverride ?: "receipt") }
    if (sectionOverride != null) section = sectionOverride
    var showProfile by rememberSaveable { mutableStateOf(false) }
    var fillNotice by rememberSaveable { mutableStateOf<String?>(null) }
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier.widthIn(max = 760.dp).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (showHeader) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Paperwork", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("Receipts and income summaries, created and stored on this device.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SegmentChip("Receipts", section == "receipt", Modifier.weight(1f)) { section = "receipt" }
                    SegmentChip("Income", section == "income", Modifier.weight(1f)) { section = "income" }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { showProfile = true }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Profile vault") }
                OutlinedButton(
                    onClick = {
                        val vault = profileViewModel.loadVault()
                        if (vault == null || vault.isEmpty) {
                            fillNotice = "No profile saved yet — open Profile vault to add one."
                        } else {
                            if (section == "receipt") viewModel.fillReceiptFromVault(vault) else viewModel.fillIncomeFromVault(vault)
                            fillNotice = "Filled from profile — check the fields before saving."
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Fill from profile") }
            }
            fillNotice?.let { notice ->
                Text(notice, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (section == "receipt") {
                ReceiptPanel(viewModel, onExportReceipt)
            } else {
                IncomePanel(viewModel, onExportIncome)
            }
        }
    }
    if (showProfile) {
        ProfileSheet(profileViewModel) { showProfile = false }
    }
}

@Composable
private fun ReceiptPanel(viewModel: PaperworkViewModel, onExportReceipt: (Receipt) -> Unit) {
    val draft = viewModel.buildReceipt()
    SectionCard(title = "New receipt") {
        LabeledField("From (sender / business)", viewModel.receiptSender, { viewModel.receiptSender = it })
        LabeledField("Sender ABN (optional)", viewModel.receiptSenderAbn, { viewModel.receiptSenderAbn = it })
        LabeledField("Received from (customer)", viewModel.receiptCustomer, { viewModel.receiptCustomer = it })
        Text("Type", style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            RECEIPT_TYPES.take(3).forEach { type ->
                FilterChip(selected = viewModel.receiptType == type, onClick = { viewModel.receiptType = type }, label = { Text(type) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            RECEIPT_TYPES.drop(3).forEach { type ->
                FilterChip(selected = viewModel.receiptType == type, onClick = { viewModel.receiptType = type }, label = { Text(type) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            StatusChip("Completed", viewModel.receiptStatus == ReceiptStatus.COMPLETED, Modifier.weight(1f)) { viewModel.receiptStatus = ReceiptStatus.COMPLETED }
            StatusChip("Pending", viewModel.receiptStatus == ReceiptStatus.PENDING, Modifier.weight(1f)) { viewModel.receiptStatus = ReceiptStatus.PENDING }
        }
        LabeledField("Description", viewModel.receiptDescription, { viewModel.receiptDescription = it })
        TwoFields {
            LabeledField("Amount $", viewModel.receiptAmountText, { viewModel.receiptAmountText = it }, Modifier.weight(1f))
            LabeledField("Total $ (optional)", viewModel.receiptTotalText, { viewModel.receiptTotalText = it }, Modifier.weight(1f))
        }
        viewModel.receiptError?.let { errorText ->
            Text(errorText, style = MaterialTheme.typography.bodySmall, color = PiraxColors.Danger)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { viewModel.saveReceipt() },
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PiraxColors.Accent),
            ) { Text("Save receipt", color = PiraxColors.OnAccent) }
            OutlinedButton(
                onClick = { viewModel.saveReceipt()?.let(onExportReceipt) },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text("Save + PDF") }
        }
    }

    SectionCard(title = "Preview", subtitle = draft.reference) {
        PreviewRow("Status", draft.status.label)
        PreviewRow("Type", draft.type)
        PreviewRow("From", draft.senderName.ifBlank { "—" })
        PreviewRow("Received from", draft.customerName.ifBlank { "—" })
        if (draft.description.isNotBlank()) PreviewRow("Description", draft.description)
        PreviewRow("Amount", AuMoney.formatCents(draft.amountCents))
        PreviewRow("GST included", AuMoney.formatCents(draft.gstCents))
        PreviewRow("Total", AuMoney.formatCents(draft.totalCents), bold = true)
    }

    SectionCard(title = "Saved receipts (${viewModel.savedReceipts.size})") {
        if (viewModel.savedReceipts.isEmpty()) {
            Text("No saved receipts yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        viewModel.savedReceipts.take(10).forEach { receipt ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(receipt.reference, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text("${receipt.type} · ${AuMoney.formatCents(receipt.totalCents)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                OutlinedButton(onClick = { onExportReceipt(receipt) }, modifier = Modifier.heightIn(min = 44.dp)) { Text("PDF") }
                OutlinedButton(onClick = { viewModel.deleteReceipt(receipt) }, modifier = Modifier.heightIn(min = 44.dp)) { Text("Delete", color = PiraxColors.Danger) }
            }
        }
    }
}

@Composable
private fun IncomePanel(viewModel: PaperworkViewModel, onExportIncome: (IncomeSummary) -> Unit) {
    val draft = viewModel.buildIncome()
    SectionCard(title = "New income summary") {
        TwoFields {
            LabeledField("Name", viewModel.incomeName, { viewModel.incomeName = it }, Modifier.weight(1f))
            LabeledField("Payer / employer", viewModel.incomePayer, { viewModel.incomePayer = it }, Modifier.weight(1f))
        }
        LabeledField("Payer ABN (optional)", viewModel.incomePayerAbn, { viewModel.incomePayerAbn = it })
        TwoFields {
            LabeledField("Period from (dd/MM/yyyy)", viewModel.incomeFrom, { viewModel.incomeFrom = it }, Modifier.weight(1f))
            LabeledField("Period to", viewModel.incomeTo, { viewModel.incomeTo = it }, Modifier.weight(1f))
        }
        TwoFields {
            LabeledField("Gross $", viewModel.incomeGrossText, { viewModel.incomeGrossText = it }, Modifier.weight(1f))
            LabeledField("Tax withheld $", viewModel.incomeTaxText, { viewModel.incomeTaxText = it }, Modifier.weight(1f))
        }
        TwoFields {
            LabeledField("Super $", viewModel.incomeSuperText, { viewModel.incomeSuperText = it }, Modifier.weight(1f))
            LabeledField("YTD gross $", viewModel.incomeYtdText, { viewModel.incomeYtdText = it }, Modifier.weight(1f))
        }
        LabeledField("Payment reference", viewModel.incomeRef, { viewModel.incomeRef = it })
        viewModel.incomeError?.let { errorText ->
            Text(errorText, style = MaterialTheme.typography.bodySmall, color = PiraxColors.Danger)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { viewModel.saveIncome() },
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PiraxColors.Accent),
            ) { Text("Save summary", color = PiraxColors.OnAccent) }
            OutlinedButton(
                onClick = { viewModel.saveIncome()?.let(onExportIncome) },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text("Save + PDF") }
        }
    }

    SectionCard(title = "Preview") {
        PreviewRow("Name", draft.personName.ifBlank { "—" })
        PreviewRow("Payer", draft.payerName.ifBlank { "—" })
        PreviewRow("Gross", AuMoney.formatCents(draft.grossCents))
        PreviewRow("Tax withheld", AuMoney.formatCents(draft.taxCents))
        PreviewRow("Net pay", AuMoney.formatCents(draft.netCents), bold = true)
        PreviewRow("Super", AuMoney.formatCents(draft.superCents))
        if (draft.ytdGrossCents > 0) PreviewRow("YTD gross", AuMoney.formatCents(draft.ytdGrossCents))
    }

    SectionCard(title = "Saved summaries (${viewModel.savedIncome.size})") {
        if (viewModel.savedIncome.isEmpty()) {
            Text("No saved income summaries yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        viewModel.savedIncome.take(10).forEach { summary ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(summary.personName.ifBlank { "Income summary" }, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text("${summary.payerName} · net ${AuMoney.formatCents(summary.netCents)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                OutlinedButton(onClick = { onExportIncome(summary) }, modifier = Modifier.heightIn(min = 44.dp)) { Text("PDF") }
                OutlinedButton(onClick = { viewModel.deleteIncome(summary) }, modifier = Modifier.heightIn(min = 44.dp)) { Text("Delete", color = PiraxColors.Danger) }
            }
        }
    }
}

@Composable
private fun StatusChip(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(label) }, modifier = modifier)
}

@Composable
private fun LabeledField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
    )
}

@Composable
private fun PreviewRow(label: String, value: String, bold: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold)
    }
}
