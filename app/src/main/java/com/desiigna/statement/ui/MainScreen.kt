package com.desiigna.statement.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.remember
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardOptions
import android.provider.MediaStore
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.desiigna.statement.R
import com.desiigna.statement.data.AccountDetails
import com.desiigna.statement.data.BANK_TEMPLATES
import com.desiigna.statement.data.findTemplate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: StatementViewModel,
    onSavePdf: (android.graphics.Bitmap?) -> Unit,
    onShare: () -> Unit,
) {
    val context = LocalContext.current
    val windowSizeClass = calculateWindowSizeClass(LocalView.current.context)
    val isTablet = windowSizeClass.widthSizeClass == WindowWidthSizeClass.Expanded

    val bank = findTemplate(viewModel.details.bankTemplateId)

    // Image picker launcher for logo customization
    val pickImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = { uri: Uri? ->
            uri?.let { viewModel.setLogoUri(it) }
        },
    )

    // Monthly income input (for magic generator)
    var monthlyIncome by remember { mutableStateOf("") }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.screen_title)) },
                colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFF6F2E9),
                    contentColor = Color(0xFF141311),
                ),
            )
        },
        contentPadding = androidx.compose.foundation.layout.WindowInsetsInsets(0.dp, 0.dp, 0.dp, 0.dp),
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
                        text = "Create an Australian bank statement with realistic, " +
                            "randomized transaction data. All fields are customizable.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(0xFF5B6470),
                    )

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
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(BANK_TEMPLATES) { template ->
                            FilterChip(
                                selected = viewModel.details.bankTemplateId == template.id,
                                onClick = {
                                    viewModel.updateField { it.copy(bankTemplateId = template.id) }
                                },
                                label = { Text(template.shortName) },
                                colors = androidx.compose.material3.FilterChipDefaults.colors(
                                    containerColor = if (viewModel.details.bankTemplateId == template.id)
                                        Color(0xFFFF4D1C) else Color(0xFFEEF2F6),
                                    labelContentColor = if (viewModel.details.bankTemplateId == template.id)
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
                                bank = bank,
                            )
                            FormColumn(
                                modifier = Modifier.weight(1f),
                                viewModel = viewModel,
                                bank = bank,
                                secondColumn = true,
                            )
                        }
                    } else {
                        FormColumn(
                            modifier = Modifier.fillMaxWidth(),
                            viewModel = viewModel,
                            bank = bank,
                        )
                        FormColumn(
                            modifier = Modifier.fillMaxWidth(),
                            viewModel = viewModel,
                            bank = bank,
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
                                decimal = true,
                                imeAction = ImeAction.Done,
                            ),
                        )
                        FilledButton(
                            modifier = Modifier.height(48.dp),
                            onClick = {
                                val income = monthlyIncome.toDoubleOrNull()
                                if (income != null && income > 0) {
                                    viewModel.generateFromMonthlyIncome(income)
                                }
                            },
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = Color(0x007D44),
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
                    FilledButton(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clickable { viewModel.generate() },
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFF4D1C),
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

            // ===== Statement results =====
            when (val state = viewModel.uiState) {
                is StatementViewModel.StatementUiState.Loading -> {
                    LoadingState()
                }
                is StatementViewModel.StatementUiState.Error -> {
                    ErrorState(message = state.message, onRetry = { viewModel.generate() })
                }
                is StatementViewModel.StatementUiState.Success -> {
                    StatementPreview(
                        statement = state.statement,
                        onSavePdf = { onSavePdf(viewModel.logoUri?.let { loadBitmap(context, it) }) },
                        onShare = onShare,
                        onRegenerate = { viewModel.regenerate() },
                    )
                }
                StatementViewModel.StatementUiState.Empty -> {
                    EmptyState()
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
                    imageVector = Icons.Default.Image,
                    contentDescription = "Custom logo uploaded",
                    tint = Color(0xFFFF4D1C),
                    modifier = Modifier.size(32.dp),
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Business,
                    contentDescription = "Bank logo",
                    tint = Color(0xFFFF4D1C),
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
                    text = bank.bsbPrefix.replace(Regex("(\\d{3})(\\d{3})"), "$1-$2"),
                    style = TextStyle(fontSize = 11.sp, color = Color(0xFF5B6470)),
                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                )
            }
        }
    }
}

@Composable
private fun FormColumn(
    modifier: Modifier,
    viewModel: StatementViewModel,
    bank: com.desiigna.statement.data.BankTemplate,
    secondColumn: Boolean = false,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(BlockSpacing),
    ) {
        if (!secondColumn) {
            OutlinedTextField(
                value = viewModel.details.accountHolder,
                onValueChange = {
                    viewModel.updateField { it.copy(accountHolder = it) }
                },
                label = { Text(stringResource(R.string.account_holder)) },
                placeholder = { Text(stringResource(R.string.placeholder_name)) },
                leadingIcon = {
                    androidx.compose.material3.Icon(
                        imageVector = Icons.Default.AccountCircle,
                        contentDescription = null,
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                textStyle = TextStyle(fontSize = 15.sp, color = Color(0xFF141311)),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = Color(0xFFEEF2F6),
                    focusedContainerColor = Color(0xFFFFFFFF),
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )
        }

        OutlinedTextField(
            value = viewModel.details.accountNumber,
            onValueChange = {
                viewModel.updateField { it.copy(accountNumber = it) }
            },
            label = { Text(stringResource(R.string.account_number)) },
            placeholder = { Text(stringResource(R.string.placeholder_account)) },
            leadingIcon = {
                androidx.compose.material3.Icon(
                    imageVector = Icons.Default.ListAlt,
                    contentDescription = null,
                )
            },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            textStyle = TextStyle(fontSize = 15.sp, color = Color(0xFF141311)),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = Color(0xFFEEF2F6),
                focusedContainerColor = Color(0xFFFFFFFF),
            ),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Next,
            ),
        )

        OutlinedTextField(
            value = viewModel.details.ifsc,
            onValueChange = {
                viewModel.updateField { it.copy(ifsc = it.uppercase()) }
            },
            label = { Text(stringResource(R.string.bsb_code)) },
            placeholder = { Text(stringResource(R.string.bsb_placeholder)) },
            leadingIcon = {
                androidx.compose.material3.Icon(
                    imageVector = Icons.Default.Label,
                    contentDescription = null,
                )
            },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            textStyle = TextStyle(fontSize = 15.sp, color = Color(0xFF141311)),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = Color(0xFFEEF2F6),
                focusedContainerColor = Color(0xFFFFFFFF),
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            visualTransformation = VisualTransformation { ->
                it.uppercase()
            },
        )

        OutlinedTextField(
            value = viewModel.details.branch,
            onValueChange = {
                viewModel.updateField { it.copy(branch = it) }
            },
            label = { Text(stringResource(R.string.branch)) },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            textStyle = TextStyle(fontSize = 15.sp, color = Color(0xFF141311)),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = Color(0xFFEEF2F6),
                focusedContainerColor = Color(0xFFFFFFFF),
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        )

        OutlinedTextField(
            value = viewModel.details.customerId,
            onValueChange = {
                viewModel.updateField { it.copy(customerId = it) }
            },
            label = { Text(stringResource(R.string.customer_id)) },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            textStyle = TextStyle(fontSize = 15.sp, color = Color(0xFF141311)),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = Color(0xFFEEF2F6),
                focusedContainerColor = Color(0xFFFFFFFF),
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        )

        if (secondColumn) {
            OutlinedTextField(
                value = viewModel.details.addressLine1,
                onValueChange = {
                    viewModel.updateField { it.copy(addressLine1 = it) }
                },
                label = { Text(stringResource(R.string.address_line1)) },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                textStyle = TextStyle(fontSize = 15.sp, color = Color(0xFF141311)),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = Color(0xFFEEF2F6),
                    focusedContainerColor = Color(0xFFFFFFFF),
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )
            OutlinedTextField(
                value = viewModel.details.addressLine2,
                onValueChange = {
                    viewModel.updateField { it.copy(addressLine2 = it) }
                },
                label = { Text(stringResource(R.string.address_line2)) },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                textStyle = TextStyle(fontSize = 15.sp, color = Color(0xFF141311)),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = Color(0xFFEEF2F6),
                    focusedContainerColor = Color(0xFFFFFFFF),
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(TightSpacing),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = viewModel.details.city,
                    onValueChange = {
                        viewModel.updateField { it.copy(city = it) }
                    },
                    label = { Text(stringResource(R.string.city)) },
                    modifier = Modifier.weight(1f).height(48.dp),
                    textStyle = TextStyle(fontSize = 15.sp, color = Color(0xFF141311)),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = Color(0xFFEEF2F6),
                        focusedContainerColor = Color(0xFFFFFFFF),
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                )
                OutlinedTextField(
                    value = viewModel.details.state,
                    onValueChange = {
                        viewModel.updateField { it.copy(state = it) }
                    },
                    label = { Text(stringResource(R.string.state)) },
                    modifier = Modifier.weight(1f).height(48.dp),
                    textStyle = TextStyle(fontSize = 15.sp, color = Color(0xFF141311)),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = Color(0xFFEEF2F6),
                        focusedContainerColor = Color(0xFFFFFFFF),
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                )
            }
            OutlinedTextField(
                value = viewModel.details.pincode,
                onValueChange = {
                    viewModel.updateField { it.copy(pincode = it) }
                },
                label = { Text(stringResource(R.string.pincode)) },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                textStyle = TextStyle(fontSize = 15.sp, color = Color(0xFF141311)),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = Color(0xFFEEF2F6),
                    focusedContainerColor = Color(0xFFFFFFFF),
                ),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                ),
                maxLines = 1,
            )
        } else {
            OutlinedTextField(
                value = viewModel.details.addressLine1,
                onValueChange = {
                    viewModel.updateField { it.copy(addressLine1 = it) }
                },
                label = { Text(stringResource(R.string.address_line1)) },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                textStyle = TextStyle(fontSize = 15.sp, color = Color(0xFF141311)),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = Color(0xFFEEF2F6),
                    focusedContainerColor = Color(0xFFFFFFFF),
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )
            OutlinedTextField(
                value = viewModel.details.addressLine2,
                onValueChange = {
                    viewModel.updateField { it.copy(addressLine2 = it) }
                },
                label = { Text(stringResource(R.string.address_line2)) },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                textStyle = TextStyle(fontSize = 15.sp, color = Color(0xFF141311)),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = Color(0xFFEEF2F6),
                    focusedContainerColor = Color(0xFFFFFFFF),
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(TightSpacing),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = viewModel.details.city,
                    onValueChange = {
                        viewModel.updateField { it.copy(city = it) }
                    },
                    label = { Text(stringResource(R.string.city)) },
                    modifier = Modifier.weight(1f).height(48.dp),
                    textStyle = TextStyle(fontSize = 15.sp, color = Color(0xFF141311)),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = Color(0xFFEEF2F6),
                        focusedContainerColor = Color(0xFFFFFFFF),
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                )
                OutlinedTextField(
                    value = viewModel.details.state,
                    onValueChange = {
                        viewModel.updateField { it.copy(state = it) }
                    },
                    label = { Text(stringResource(R.string.state)) },
                    modifier = Modifier.weight(1f).height(48.dp),
                    textStyle = TextStyle(fontSize = 15.sp, color = Color(0xFF141311)),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = Color(0xFFEEF2F6),
                        focusedContainerColor = Color(0xFFFFFFFF),
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                )
            }
            OutlinedTextField(
                value = viewModel.details.pincode,
                onValueChange = {
                    viewModel.updateField { it.copy(pincode = it) }
                },
                label = { Text(stringResource(R.string.pincode)) },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                textStyle = TextStyle(fontSize = 15.sp, color = Color(0xFF141311)),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = Color(0xFFEEF2F6),
                    focusedContainerColor = Color(0xFFFFFFFF),
                ),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                ),
                maxLines = 1,
            )
        }

        // Statement period with date pickers
        Text(
            text = stringResource(R.string.statement_period),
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
                value = viewModel.details.fromDate,
                onValueChange = {
                    viewModel.updateField { it.copy(fromDate = it) }
                },
                label = { Text(stringResource(R.string.from_date)) },
                modifier = Modifier.weight(1f).height(48.dp),
                textStyle = TextStyle(fontSize = 15.sp, color = Color(0xFF141311)),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = Color(0xFFEEF2F6),
                    focusedContainerColor = Color(0xFFFFFFFF),
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )
            OutlinedTextField(
                value = viewModel.details.toDate,
                onValueChange = {
                    viewModel.updateField { it.copy(toDate = it) }
                },
                label = { Text(stringResource(R.string.to_date)) },
                modifier = Modifier.weight(1f).height(48.dp),
                textStyle = TextStyle(fontSize = 15.sp, color = Color(0xFF141311)),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = Color(0xFFEEF2F6),
                    focusedContainerColor = Color(0xFFFFFFFF),
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            )
        }

        OpeningBalanceField(viewModel)
    }
}

@Composable
private fun OpeningBalanceField(viewModel: StatementViewModel) {
    OutlinedTextField(
        value = viewModel.details.openingBalance.toString(),
        onValueChange = {
            val cleaned = it.replace(",", "").replace("$", "").replace("₹", "").trim()
            val parsed = cleaned.toDoubleOrNull()
            viewModel.updateField { it.copy(openingBalance = parsed ?: 0.0) }
        },
        label = { Text(stringResource(R.string.opening_balance)) },
        placeholder = { Text(stringResource(R.string.placeholder_balance)) },
        leadingIcon = {
            androidx.compose.material3.Icon(
                imageVector = Icons.Default.AttachMoney,
                contentDescription = null,
            )
        },
        modifier = Modifier.fillMaxWidth().height(48.dp),
        textStyle = TextStyle(fontSize = 15.sp, color = Color(0xFF141311)),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = Color(0xFFEEF2F6),
            focusedContainerColor = Color(0xFFFFFFFF),
        ),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            decimal = true,
            imeAction = ImeAction.Done,
        ),
    )
}

@Composable
private fun LoadingState() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(SectionSpacing),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        androidx.compose.material3.CircularProgressIndicator(
            color = Color(0xFFFF4D1C),
            strokeWidth = 4.dp,
        )
        Spacer(modifier = Modifier.height(TightSpacing))
        Text(
            text = "Generating statement…",
            style = MaterialTheme.typography.bodyLarge,
            color = Color(0xFF5B6470),
        )
    }
}

@Composable
private fun ErrorState(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(SectionSpacing),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        androidx.compose.material3.Icon(
            imageVector = Icons.Default.ErrorOutline,
            contentDescription = null,
            tint = Color(0xFFB3261E),
            modifier = Modifier.size(40.dp),
        )
        Spacer(modifier = Modifier.height(TightSpacing))
        Text(
            text = "Could not generate statement",
            style = MaterialTheme.typography.titleLarge,
            color = Color(0xFF141311),
        )
        Spacer(modifier = Modifier.height(TightSpacing))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = Color(0xFF5B6470),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(BlockSpacing))
        OutlinedButton(
            onClick = onRetry,
            colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                contentColor = Color(0xFFB3261E),
            ),
        ) {
            Text(text = "Try again", color = Color(0xFFB3261E))
        }
    }
}
