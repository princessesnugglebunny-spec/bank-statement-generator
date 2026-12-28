package com.desiigna.statement.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.desiigna.statement.core.IdCardRecord
import com.desiigna.statement.core.csv.StatementExportFormat
import com.desiigna.statement.data.IncomeSummary
import com.desiigna.statement.data.Payslip
import com.desiigna.statement.data.Receipt
import com.desiigna.statement.data.StatementRecord

private object DocSections {
    const val STATEMENTS = "statements"
    const val RECEIPTS = "receipts"
    const val INCOME = "income"
    const val PAYSLIPS = "payslips"
    const val ID = "id"
}

/** One Documents tab grouping statements, receipts, income summaries and ID cards. */
@Composable
fun DocumentsHub(
    initialSection: String = DocSections.STATEMENTS,
    statementViewModel: StatementViewModel,
    idCardViewModel: IdCardViewModel,
    paperworkViewModel: PaperworkViewModel,
    payslipViewModel: PayslipViewModel,
    profileViewModel: ProfileVaultViewModel,
    loadImage: (String?) -> android.graphics.Bitmap?,
    onPickPayslipLogo: () -> Unit = {},
    onSavePdf: () -> Unit,
    onExportCsv: (StatementExportFormat) -> Unit,
    onImportCsv: () -> Unit,
    onFillProfile: () -> Unit,
    onShare: () -> Unit,
    canShareStatement: Boolean,
    onSaveStatement: () -> Unit,
    onDeleteStatement: (StatementRecord) -> Unit,
    onSaveIdPng: (IdCardRecord) -> Unit,
    onSaveIdPdf: (IdCardRecord) -> Unit,
    onShareId: () -> Unit,
    canShareId: Boolean,
    onDeleteId: (IdCardRecord) -> Unit,
    onExportReceipt: (Receipt) -> Unit,
    onExportIncome: (IncomeSummary) -> Unit,
    onExportPayslip: (Payslip) -> Unit = {},
    onExportPayslips: (List<Payslip>) -> Unit = {},
    exportStatus: String,
    modifier: Modifier = Modifier,
) {
    var section by rememberSaveable(initialSection) { mutableStateOf(initialSection) }
    BackHandler(enabled = section != DocSections.STATEMENTS) {
        section = DocSections.STATEMENTS
    }

    Column(modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Documents", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(
                "${statementViewModel.savedRecords.size} statements · ${paperworkViewModel.savedReceipts.size} receipts · ${payslipViewModel.saved.size} payslips · " +
                    "${paperworkViewModel.savedIncome.size} income · ${idCardViewModel.savedRecords.size} ID cards — saved on this device.",
                style = MaterialTheme.typography.bodySmall,
                color = PiraxColors.Muted,
            )
        }
        // Soul stats panel — digital soul state overview
        val soulStats = profileViewModel?.getSoulStats() ?: "No active digital soul."
        Text(
            soulStats,
            style = MaterialTheme.typography.bodySmall,
            color = PiraxColors.Muted,
            modifier = Modifier.padding(bottom = 8.dp),
        )

        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SegmentChip("Statements", section == DocSections.STATEMENTS, Modifier.weight(1f)) { section = DocSections.STATEMENTS }
            SegmentChip("Receipts", section == DocSections.RECEIPTS, Modifier.weight(1f)) { section = DocSections.RECEIPTS }
            SegmentChip("Payslips", section == DocSections.PAYSLIPS, Modifier.weight(1f)) { section = DocSections.PAYSLIPS }
            SegmentChip("Income", section == DocSections.INCOME, Modifier.weight(0.8f)) { section = DocSections.INCOME }
            SegmentChip("ID", section == DocSections.ID, Modifier.weight(0.5f)) { section = DocSections.ID }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (section) {
                DocSections.STATEMENTS -> MainScreen(
                    viewModel = statementViewModel,
                    onSavePdf = onSavePdf,
                    onExportCsv = onExportCsv,
                    onImportCsv = onImportCsv,
                    onFillProfile = onFillProfile,
                    onShare = onShare,
                    canShare = canShareStatement,
                    onSaveStatement = onSaveStatement,
                    onDeleteStatement = onDeleteStatement,
                    exportStatus = exportStatus,
                )
                DocSections.RECEIPTS -> PaperworkScreen(
                    viewModel = paperworkViewModel,
                    profileViewModel = profileViewModel,
                    onExportReceipt = onExportReceipt,
                    onExportIncome = onExportIncome,
                    sectionOverride = "receipt",
                    showHeader = false,
                )
                DocSections.INCOME -> PaperworkScreen(
                    viewModel = paperworkViewModel,
                    profileViewModel = profileViewModel,
                    onExportReceipt = onExportReceipt,
                    onExportIncome = onExportIncome,
                    sectionOverride = "income",
                    showHeader = false,
                )
                DocSections.PAYSLIPS -> PayslipScreen(
                    viewModel = payslipViewModel,
                    loadImage = loadImage,
                    onPickLogo = onPickPayslipLogo,
                    onExportPdf = onExportPayslip,
                    onExportAll = onExportPayslips,
                )
                else -> IdCardScreen(
                    viewModel = idCardViewModel,
                    loadImage = loadImage,
                    onSavePng = onSaveIdPng,
                    onSavePdf = onSaveIdPdf,
                    onShare = onShareId,
                    canShare = canShareId,
                    onDelete = onDeleteId,
                    exportStatus = exportStatus,
                )
            }
        }
    }
}
