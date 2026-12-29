package com.desiigna.statement.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.desiigna.statement.R
import com.desiigna.statement.data.BANK_TEMPLATES
import com.desiigna.statement.data.StatementRecord
import com.desiigna.statement.data.findTemplate
import com.desiigna.statement.core.au.AuMoney
import com.desiigna.statement.core.checks.BalanceReconciler
import com.desiigna.statement.core.csv.StatementExportFormat
import com.desiigna.statement.data.formatBsb

/** Statements tab. Wide screens split preview and controls; phones keep a single-column flow. */
@OptIn(ExperimentalAnimationApi::class)
@Composable
fun MainScreen(
    viewModel: StatementViewModel,
    onSavePdf: () -> Unit,
    onExportCsv: (StatementExportFormat) -> Unit = {},
    onImportCsv: () -> Unit = {},
    onFillProfile: () -> Unit = {},
    onMagicProfile: () -> Unit = {},
    onShare: () -> Unit,
    canShare: Boolean = false,
    onSaveStatement: () -> Unit,
    onDeleteStatement: (StatementRecord) -> Unit,
    exportStatus: String = "",
    modifier: Modifier = Modifier,
) {
    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) viewModel.selectLogoUri(uri)
    }
    var fullPagePreview by remember { mutableStateOf(false) }
    val bank = findTemplate(viewModel.details.bankTemplateId)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val wide = maxWidth >= 700.dp
        val previewHeight: Dp = if (fullPagePreview) {
            (maxHeight - 140.dp).coerceIn(360.dp, 1400.dp)
        } else if (wide) {
            (maxHeight - 140.dp).coerceIn(360.dp, 760.dp)
        } else {
            260.dp
        }
        val bankCard: @Composable () -> Unit = {
            BankTemplateCard(
                viewModel = viewModel,
                bankName = bank.name,
                bsb = bank.bsbPrefix,
                hasLogo = viewModel.logoUri != null,
                onPickLogo = { logoPicker.launch("image/*") },
            )
        }
        val previewCard: @Composable () -> Unit = {
            PreviewCard(
                viewModel = viewModel,
                previewHeight = previewHeight,
                fullPagePreview = fullPagePreview,
                onToggleFullPage = { fullPagePreview = !fullPagePreview },
                onSavePdf = onSavePdf,
                onExportCsv = onExportCsv,
                onImportCsv = onImportCsv,
                onShare = onShare,
                canShare = canShare,
                onSaveStatement = onSaveStatement,
                exportStatus = exportStatus,
            )
        }
        val detailsCard: @Composable () -> Unit = { DetailsCard(viewModel = viewModel, onFillProfile = onFillProfile) }
        val libraryCard: @Composable () -> Unit = { SavedStatementsCard(viewModel, onDeleteStatement) }

        if (wide) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                LazyColumn(
                    modifier = Modifier.weight(0.95f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(BlockSpacing),
                ) {
                    item { Header() }
                    item { previewCard() }
                    item { Spacer(Modifier.height(20.dp)) }
                }
                LazyColumn(
                    modifier = Modifier.weight(1.05f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(BlockSpacing),
                ) {
                    item { bankCard() }
                    item { detailsCard() }
                    item { libraryCard() }
                    item { Spacer(Modifier.height(20.dp)) }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(BlockSpacing),
                ) {
                    item { Header() }
                    item { bankCard() }
                    item { previewCard() }
                    item { detailsCard() }
                    item { libraryCard() }
                    item { Spacer(Modifier.height(88.dp)) }
                }
                // Profile action row — replaces StickyActionBar
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    // Create profile button
                    OutlinedButton(
                        onClick = { onFillProfile() },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .semantics { contentDescription = "Apply your saved profile to statement fields" },
                        colors = ButtonDefaults.buttonColors(containerColor = PiraxColors.Accent),
                    ) {
                        Text("Create profile", color = PiraxColors.OnAccent)
                    }
                    // Magic profile button
                    OutlinedButton(
                        onClick = onMagicProfile,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .semantics { contentDescription = "Generate a random synthetic Australian profile" },
                        colors = ButtonDefaults.buttonColors(containerColor = PiraxColors.SurfaceMutedInner),
                    ) {
                        Text("Magic profile", style = MaterialTheme.typography.bodySmall, color = PiraxColors.Muted)
                    }
                }
            }
        }
    }
}

@Composable
private fun Header() {
    Column {
        Text(stringResource(R.string.statements_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
            stringResource(R.string.statements_disclaimer),
            style = MaterialTheme.typography.bodySmall,
            color = PiraxColors.CautionText,
        )
    }
}

@Composable
private fun BankTemplateCard(
    viewModel: StatementViewModel,
    bankName: String,
    bsb: String,
    hasLogo: Boolean,
    onPickLogo: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query) {
        val q = query.trim().lowercase()
        if (q.isBlank()) BANK_TEMPLATES
        else BANK_TEMPLATES.filter { t -> t.name.lowercase().contains(q) || t.shortName.lowercase().contains(q) || t.id.contains(q) }
    }
    SectionCard(
        title = stringResource(R.string.bank_template_section),
        subtitle = "$bankName · ${formatBsb(viewModel.details.bsb.ifBlank { bsb })} · ${findTemplate(viewModel.details.bankTemplateId).layoutFamily.descriptionLabel} · ${findTemplate(viewModel.details.bankTemplateId).layoutFamily.dateStyleLabel}",
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text(stringResource(R.string.search_templates)) },
            modifier = Modifier.fillMaxWidth(),
            textStyle = TextStyle(fontSize = 14.sp, color = PiraxColors.Ink),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = PiraxColors.SurfaceAlt,
                focusedContainerColor = PiraxColors.Surface,
            ),
            singleLine = true,
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            filtered.forEach { template ->
                val selected = viewModel.details.bankTemplateId == template.id
                FilterChip(
                    selected = selected,
                    onClick = { viewModel.updateField { it.copy(bankTemplateId = template.id) } },
                    label = { Text(template.shortName) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = if (selected) PiraxColors.Accent else PiraxColors.SurfaceAlt,
                        labelColor = if (selected) PiraxColors.OnAccent else PiraxColors.Ink,
                    ),
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            OutlinedButton(onClick = onPickLogo) {
                Text(stringResource(if (!hasLogo) R.string.upload_logo else R.string.change_logo))
            }
        }
    }
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
private fun PreviewCard(
    viewModel: StatementViewModel,
    previewHeight: Dp,
    fullPagePreview: Boolean,
    onToggleFullPage: () -> Unit,
    onSavePdf: () -> Unit,
    onExportCsv: (StatementExportFormat) -> Unit = {},
    onImportCsv: () -> Unit = {},
    onShare: () -> Unit,
    canShare: Boolean,
    onSaveStatement: () -> Unit,
    exportStatus: String = "",
) {
    val previewDescription = stringResource(R.string.content_description_statement_card)
    val realtimeEnabled = viewModel.realtimePreview && viewModel.options.deterministic
    val actions = listOf(
        GridAction(stringResource(R.string.regenerate_short), Icons.Default.Refresh, viewModel::regenerate),
        GridAction(
            if (viewModel.uiState is StatementViewModel.StatementUiState.Success) {
                stringResource(R.string.regenerate)
            } else stringResource(R.string.generate),
            Icons.Default.AutoAwesome,
            viewModel::generate,
            accent = true,
        ),
        GridAction(stringResource(R.string.save_pdf), Icons.Default.PictureAsPdf, onSavePdf),
        GridAction("Xero CSV", Icons.Default.Save, { onExportCsv(StatementExportFormat.XERO) }),
        GridAction("MYOB CSV", Icons.Default.Save, { onExportCsv(StatementExportFormat.MYOB_CSV) }),
        GridAction("QIF", Icons.Default.Save, { onExportCsv(StatementExportFormat.QIF) }),
        GridAction("Import CSV", Icons.Default.FolderOpen, onImportCsv),
        GridAction(if (canShare) stringResource(R.string.share) else stringResource(R.string.share_after_save), Icons.Default.Share, onShare, enabled = canShare),
        GridAction(stringResource(R.string.save_to_library), Icons.Default.Save, onSaveStatement),
        GridAction(
            stringResource(if (fullPagePreview) R.string.preview_fit_pane else R.string.preview_full_page),
            Icons.Default.Fullscreen,
            onToggleFullPage,
        ),
    )
    SectionCard(
        title = if (realtimeEnabled) stringResource(R.string.preview_realtime) else stringResource(R.string.preview_static),
        subtitle = if (realtimeEnabled) stringResource(R.string.preview_updates) else stringResource(R.string.preview_realtime_hint),
    ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.preview_realtime_toggle), style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.width(4.dp))
                Switch(
                    checked = viewModel.realtimePreview,
                    onCheckedChange = viewModel::toggleRealtimePreview,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(previewHeight)
                    .background(PiraxColors.PreviewBg, RoundedCornerShape(12.dp))
                    .semantics { contentDescription = previewDescription },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(8.dp),
                ) {
                    val successStatement = (viewModel.uiState as? StatementViewModel.StatementUiState.Success)?.statement
                    val recon = remember(successStatement) { successStatement?.let { BalanceReconciler.reconcileStatement(it) } }
                    if (recon != null && !recon.ok) {
                        Text(
                            "Balance check: row ${recon.firstMismatchIndex + 1} should be ${AuMoney.formatCents(recon.expectedCents)} (shows ${AuMoney.formatCents(recon.actualCents)}).",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = PiraxColors.CautionText,
                        )
                    }
                    AnimatedContent(
                        targetState = viewModel.uiState,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "preview-state",
                    ) { state ->
                        when (state) {
                            is StatementViewModel.StatementUiState.Loading -> LoadingState()
                            is StatementViewModel.StatementUiState.Error -> ErrorState(
                                message = state.message,
                                onRetry = viewModel::generate,
                            )
                            is StatementViewModel.StatementUiState.Success -> StatementCard(
                                modifier = Modifier.fillMaxWidth(),
                                statement = state.statement,
                            )
                            StatementViewModel.StatementUiState.Empty -> EmptyState()
                        }
                    }
                }
            }
            ActionButtonGrid(actions)
            if (exportStatus.isNotBlank()) {
                Text(exportStatus, style = MaterialTheme.typography.bodySmall, color = PiraxColors.Muted)
            }
        }
}

@Composable
private fun DetailsCard(viewModel: StatementViewModel, onFillProfile: () -> Unit = {}) {
    Column(verticalArrangement = Arrangement.spacedBy(BlockSpacing)) {
        SectionCard(title = stringResource(R.string.details_editable), subtitle = stringResource(R.string.statements_disclaimer)) {
            OutlinedButton(onClick = onFillProfile, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text("Fill from profile")
            }
            AccountIdentityFields(viewModel = viewModel)
            viewModel.bankError?.let { error ->
                Text(error, color = PiraxColors.Danger, style = MaterialTheme.typography.bodySmall)
            }
        }
        SectionCard(title = "Address", collapsible = true, initiallyExpanded = true) {
            AccountAddressFields(viewModel = viewModel)
        }
        SectionCard(title = "Statement period & balance", collapsible = true, initiallyExpanded = true) {
            StatementPeriodFields(viewModel = viewModel)
        }
        SectionCard(title = stringResource(R.string.generator_controls), collapsible = true, initiallyExpanded = false) {
            GenerationControls(viewModel = viewModel)
            OutlinedTextField(
                value = viewModel.monthlyIncomeText,
                onValueChange = { viewModel.setMonthlyIncome(it) },
                label = { Text(stringResource(R.string.monthly_income_label)) },
                placeholder = { Text(stringResource(R.string.monthly_income_placeholder)) },
                modifier = Modifier.fillMaxWidth(),
                textStyle = TextStyle(fontSize = 15.sp, color = PiraxColors.Ink),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = PiraxColors.SurfaceAlt,
                    focusedContainerColor = PiraxColors.OnAccent,
                ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                singleLine = true,
            )
            ActionButtonGrid(
                listOf(
                    GridAction(
                        stringResource(R.string.generate_from_income),
                        Icons.Default.AutoAwesome,
                        {
                            val income = viewModel.monthlyIncomeText.toDoubleOrNull()
                            if (income != null && income > 0) viewModel.generateFromMonthlyIncome(income)
                        },
                        accent = true,
                    ),
                    GridAction(
                        stringResource(R.string.generate),
                        Icons.Default.Refresh,
                        viewModel::generate,
                    ),
                ),
            )
        }
    }
}

@Composable
private fun SavedStatementsCard(
    viewModel: StatementViewModel,
    onDelete: (StatementRecord) -> Unit,
    modifier: Modifier = Modifier,
) {
    SectionCard(modifier = modifier, title = stringResource(R.string.saved_statements), collapsible = true, initiallyExpanded = true) {
            if (viewModel.savedRecords.isEmpty()) {
                Text(
                    stringResource(R.string.no_saved_statements),
                    style = MaterialTheme.typography.bodySmall,
                    color = PiraxColors.Muted,
                )
            }
            viewModel.savedRecords.take(10).forEach { rec ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f).clickable { viewModel.loadRecord(rec) }) {
                        Text(rec.statement.details.accountHolder.ifBlank { "(unnamed)" }, fontWeight = FontWeight.Medium)
                        Text(
                            "${findTemplate(rec.statement.details.bankTemplateId).shortName} • ${rec.statement.details.accountNumber}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            java.text.SimpleDateFormat("dd MMM yyyy, HH:mm", java.util.Locale.getDefault()).format(java.util.Date(rec.savedAtEpochMs)),
                            style = MaterialTheme.typography.labelSmall,
                            color = PiraxColors.Muted,
                        )
                    }
                    OutlinedButton(onClick = { viewModel.duplicateRecord(rec) }) { Text("Copy") }
                    IconButton(onClick = { onDelete(rec) }) {
                        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete_saved_statement))
                    }
                }
            }
        }
    }

