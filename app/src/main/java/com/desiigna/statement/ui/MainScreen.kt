package com.desiigna.statement.ui

import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.desiigna.statement.R
import com.desiigna.statement.data.BANK_TEMPLATES
import com.desiigna.statement.data.findTemplate
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith

@OptIn(ExperimentalMaterial3Api::class, ExperimentalAnimationApi::class)
@Composable
fun MainScreen(
    viewModel: StatementViewModel,
    onSavePdf: (android.graphics.Bitmap?) -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isTablet = false

    val bank = findTemplate(viewModel.details.bankTemplateId)

    // Image picker launcher for logo customization
    val pickImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = { uri: Uri? ->
            uri?.let { viewModel.selectLogoUri(it) }
        },
    )

    // Monthly income input (for magic generator)
    var monthlyIncome by remember { mutableStateOf("") }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.screen_title)) },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(SectionSpacing),
        ) {
            // ===== Logo customization area =====
            LogoArea(
                viewModel = viewModel,
                bank = bank,
                onPickImage = { pickImageLauncher.launch("image/*") },
            )

            StatementSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .shadow(4.dp),
            ) {
                Column(modifier = Modifier.padding(BlockSpacing)) {
                    Text(
                        text = stringResource(R.string.screen_title),
                        style = MaterialTheme.typography.displayLarge,
                    )
                    Spacer(modifier = Modifier.height(TightSpacing))
                    Text(
                        text = "Deterministic Australian statement generator. Same inputs produce the same output; real-world spend cadence, weekend bias and income-tier merchant ranking drive the numbers.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(0xFF5B6470),
                    )
                    Text(
                        text = "Behaviour model: fortnightly pay (common AU cadence, ABS/Fair Work context), housing/utilities/discretionary shares and weekend spend bias. Data is synthetic, ranked by income tier.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF5B6470),
                    )

                    GenerationControls(viewModel = viewModel)

                    // Bank template selector
                    Text(
                        text = stringResource(R.string.bank_template),
                        style = TextStyle(
                            fontSize = 11.sp, fontWeight = FontWeight(500),
                            letterSpacing = 0.5.sp, color = Color(0xFF5B6470),
                        ),
                    )
                    Spacer(modifier = Modifier.height(TightSpacing))
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp),
                    ) {
                        items(BANK_TEMPLATES) { template ->
                            FilterChip(
                                selected = viewModel.details.bankTemplateId == template.id,
                                onClick = {
                                    viewModel.updateField { it.copy(bankTemplateId = template.id) }
                                },
                                label = { Text(template.shortName) },
                                colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                    containerColor = if (viewModel.details.bankTemplateId == template.id)
                                        Color(0xFFC7380F) else Color(0xFFEEF2F6),
                                    labelColor = if (viewModel.details.bankTemplateId == template.id)
                                        Color(0xFFFFFFFF) else Color(0xFF141311),
                                ),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(SectionSpacing))

                    // ---- Form ----
                    if (isTablet) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(BlockSpacing),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FormColumn(
                                modifier = Modifier.weight(1f),
                                viewModel = viewModel,
                            )
                            FormColumn(
                                modifier = Modifier.weight(1f),
                                viewModel = viewModel,
                                secondColumn = true,
                            )
                        }
                    } else {
                        FormColumn(
                            modifier = Modifier.fillMaxWidth(),
                            viewModel = viewModel,
                        )
                        FormColumn(
                            modifier = Modifier.fillMaxWidth(),
                            viewModel = viewModel,
                            secondColumn = true,
                        )
                    }

                    // ---- Bank error ----
                    viewModel.bankError?.let { error ->
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color(0xFFB3261E),
                        )
                        Spacer(modifier = Modifier.height(TightSpacing))
                    }

                    // ---- Monthly income + magic button ----
                    Text(
                        text = stringResource(R.string.magic_income_generator),
                        style = TextStyle(
                            fontSize = 11.sp, fontWeight = FontWeight(500),
                            letterSpacing = 0.5.sp, color = Color(0xFF5B6470),
                        ),
                    )
                    Spacer(modifier = Modifier.height(TightSpacing))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(TightSpacing),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = monthlyIncome,
                            onValueChange = { monthlyIncome = it },
                            label = { Text(stringResource(R.string.monthly_income_label)) },
                            placeholder = { Text(stringResource(R.string.monthly_income_placeholder)) },
                            modifier = Modifier.weight(1f).height(48.dp),
                            textStyle = TextStyle(fontSize = 15.sp, color = Color(0xFF141311)),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedContainerColor = Color(0xFFEEF2F6),
                                focusedContainerColor = Color(0xFFFFFFFF),
                            ),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done,
                            ),
                        )
                        Button(
                            modifier = Modifier.height(48.dp),
                            onClick = {
                                val income = monthlyIncome.toDoubleOrNull()
                                if (income != null && income > 0) {
                                    viewModel.generateFromMonthlyIncome(income)
                                }
                            },
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF007D44),
                                contentColor = Color(0xFFFFFFFF),
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.generate_from_income),
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFFFFFFFF),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(SectionSpacing))

                    // ---- Main generate button ----
                    Button(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        onClick = { viewModel.generate() },
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFC7380F),
                            contentColor = Color(0xFFFFFFFF),
                        ),
                        enabled = viewModel.uiState !is StatementViewModel.StatementUiState.Loading,
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = stringResource(
                                R.string.content_description_generate_button),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (viewModel.uiState is StatementViewModel.StatementUiState.Success)
                                stringResource(R.string.regenerate)
                            else stringResource(R.string.generate),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFFFFFFFF),
                        )
                    }
                }
            }

            // ===== Realtime preview / results =====
            AnimatedContent(
                targetState = viewModel.uiState,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "preview-state",
            ) { state ->
                when (state) {
                    is StatementViewModel.StatementUiState.Loading -> LoadingState()
                    is StatementViewModel.StatementUiState.Error -> ErrorState(
                        message = state.message,
                        onRetry = { viewModel.generate() },
                    )
                    is StatementViewModel.StatementUiState.Success -> StatementPreview(
                        statement = state.statement,
                        onSavePdf = { onSavePdf(viewModel.logoUri?.let { loadBitmap(context, it) }) },
                        onShare = onShare,
                        onRegenerate = { viewModel.regenerate() },
                    )
                    StatementViewModel.StatementUiState.Empty -> EmptyState()
                }
            }
        }
    }
}

/** Loads a Bitmap from a content URI. Returns null on failure. */
private fun loadBitmap(context: android.content.Context, uri: Uri): android.graphics.Bitmap? {
    return try {
        MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
    } catch (e: Exception) {
        null
    }
}

@Composable
private fun LogoArea(
    viewModel: StatementViewModel,
    bank: com.desiigna.statement.data.BankTemplate,
    onPickImage: () -> Unit,
) {
    val hasCustomLogo = viewModel.logoUri != null
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .clickable { onPickImage() },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Logo placeholder / custom image
            if (hasCustomLogo) {
                // Custom logo shown as a small preview; actual bitmap passed to PDF at save time
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Custom logo uploaded",
                    tint = Color(0xFFC7380F),
                    modifier = Modifier.size(32.dp),
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Business,
                    contentDescription = "Bank logo",
                    tint = Color(0xFFC7380F),
                    modifier = Modifier.size(32.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = bank.name,
                    style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight(700), color = Color(0xFF141311)),
                )
                Text(
                    text = bank.shortName,
                    style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight(500), color = Color(0xFF5B6470)),
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.fillMaxWidth(0.2f)) {
                Text(
                    text = if (hasCustomLogo) stringResource(R.string.custom_logo_uploaded) else stringResource(R.string.tap_to_upload_logo),
                    style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight(500), color = Color(0xFF007D44)),
                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                )
                Text(
                    text = com.desiigna.statement.data.formatBsb(viewModel.details.bsb.ifBlank { bank.bsbPrefix }),
                    style = TextStyle(fontSize = 11.sp, color = Color(0xFF5B6470)),
                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                )
            }
        }
    }
}

