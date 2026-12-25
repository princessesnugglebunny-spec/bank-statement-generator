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
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.desiigna.statement.data.formatBsb

/** Statements tab. Wide screens split preview and controls; phones keep a single-column flow. */
@OptIn(ExperimentalAnimationApi::class)
@Composable
fun MainScreen(
    viewModel: StatementViewModel,
    onSavePdf: () -> Unit,
    onShare: () -> Unit,
    onSaveStatement: () -> Unit,
    onDeleteStatement: (StatementRecord) -> Unit,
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
            (maxHeight - 120.dp).coerceIn(360.dp, 1400.dp)
        } else if (wide) {
            (maxHeight - 120.dp).coerceIn(360.dp, 760.dp)
        } else {
            240.dp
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
                onShare = onShare,
                onSaveStatement = onSaveStatement,
            )
        }
        val detailsCard: @Composable () -> Unit = { DetailsCard(viewModel = viewModel) }
        val libraryCard: @Composable () -> Unit = { SavedStatementsCard(viewModel, onDeleteStatement) }

        if (wide) {
            Row(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                LazyColumn(
                    modifier = Modifier.weight(0.95f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(BlockSpacing),
                ) {
                    item { Header() }
                    item { previewCard() }
                    item { Spacer(Modifier.height(16.dp)) }
                }
                LazyColumn(
                    modifier = Modifier.weight(1.05f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(BlockSpacing),
                ) {
                    item { bankCard() }
                    item { detailsCard() }
                    item { libraryCard() }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(BlockSpacing),
            ) {
                item { Header() }
                item { bankCard() }
                item { previewCard() }
                item { detailsCard() }
                item { libraryCard() }
                item { Spacer(Modifier.height(16.dp)) }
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
    Card(colors = CardDefaults.cardColors(containerColor = PiraxColors.OnAccent), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(TightSpacing)) {
            Text(stringResource(R.string.bank_template_section), fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text(stringResource(R.string.search_templates)) },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                textStyle = TextStyle(fontSize = 14.sp, color = PiraxColors.Ink),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = PiraxColors.SurfaceAlt,
                    focusedContainerColor = PiraxColors.OnAccent,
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(bankName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Text(formatBsb(viewModel.details.bsb.ifBlank { bsb }), style = MaterialTheme.typography.bodySmall, color = PiraxColors.Muted)
                }
                OutlinedButton(onClick = onPickLogo) {
                    Text(stringResource(if (!hasLogo) R.string.upload_logo else R.string.change_logo))
                }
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
    onShare: () -> Unit,
    onSaveStatement: () -> Unit,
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
        GridAction(stringResource(R.string.share), Icons.Default.Share, onShare),
        GridAction(stringResource(R.string.save_to_library), Icons.Default.Save, onSaveStatement),
        GridAction(
            stringResource(if (fullPagePreview) R.string.preview_fit_pane else R.string.preview_full_page),
            Icons.Default.Fullscreen,
            onToggleFullPage,
        ),
    )
    Card(colors = CardDefaults.cardColors(containerColor = PiraxColors.OnAccent), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(TightSpacing)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(if (realtimeEnabled) R.string.preview_realtime else R.string.preview_static),
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        stringResource(if (realtimeEnabled) R.string.preview_updates else R.string.preview_realtime_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = PiraxColors.Muted,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.preview_realtime_toggle), style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.width(4.dp))
                    Switch(
                        checked = viewModel.realtimePreview,
                        onCheckedChange = viewModel::toggleRealtimePreview,
                    )
                }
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
        }
    }
}

@Composable
private fun DetailsCard(viewModel: StatementViewModel) {
    Card(colors = CardDefaults.cardColors(containerColor = PiraxColors.OnAccent), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(TightSpacing)) {
            Text(stringResource(R.string.details_editable), fontWeight = FontWeight.SemiBold)
            AccountDetailsFields(modifier = Modifier.fillMaxWidth(), viewModel = viewModel)
            GenerationControls(viewModel = viewModel)
            viewModel.bankError?.let { error ->
                Text(error, color = PiraxColors.Danger, style = MaterialTheme.typography.bodySmall)
            }
            OutlinedTextField(
                value = viewModel.monthlyIncomeText,
                onValueChange = { viewModel.setMonthlyIncome(it) },
                label = { Text(stringResource(R.string.monthly_income_label)) },
                placeholder = { Text(stringResource(R.string.monthly_income_placeholder)) },
                modifier = Modifier.fillMaxWidth().height(48.dp),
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
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = PiraxColors.OnAccent),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.saved_statements), fontWeight = FontWeight.SemiBold)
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
                    }
                    IconButton(onClick = { onDelete(rec) }) {
                        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete_saved_statement))
                    }
                }
            }
        }
    }
}
