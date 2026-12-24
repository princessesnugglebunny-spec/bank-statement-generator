package com.desiigna.statement.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.FilledButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import com.desiigna.statement.data.BankTemplates.BANK_TEMPLATES
import com.desiigna.statement.data.BankTemplates.findTemplate
import com.desiigna.statement.data.StatementGenerator

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFillApi::class)
@Composable
fun MainScreen(
    onGenerate: (AccountDetails) -> Unit,
    onSavePdf: () -> Unit,
    onShare: () -> Unit,
    statement: StatementUiState?,
) {
    val context = LocalContext.current
    val windowSizeClass = calculateWindowSizeClass(LocalView.current.context)
    val isTablet = windowSizeClass.widthSizeClass == WindowWidthSizeClass.Expanded

    var details by remember { mutableStateOf(AccountDetails.initial()) }
    var bankId by remember { mutableStateOf(details.bankTemplateId) }
    var showRandomized by remember { mutableStateOf(true) }

    // Keep bankId in sync when template changes elsewhere
    val bank = findTemplate(bankId)

    val cardWidth = if (isTablet) MaxCardWidthDp else FillMaxWidth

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
        contentPadding = PaddingValues(0.dp),
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(SectionSpacing),
        ) {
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
                        text = "Create a bank statement with realistic, randomized " +
                            "transaction data based on real-life patterns. All fields are " +
                            "customizable.",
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
                                selected = bankId == template.id,
                                onClick = { bankId = template.id },
                                label = { Text(template.shortName) },
                                colors = androidx.compose.material3.FilterChipDefaults.colors(
                                    containerColor = if (bankId == template.id)
                                        Color(0xFFFF4D1C) else Color(0xFFEEF2F6),
                                    labelContentColor = if (bankId == template.id)
                                        Color(0xFFFFFFFF) else Color(0xFF141311),
                                ),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(SectionSpacing))

                    // Two-column form on wide screens, single column on phones
                    if (isTablet) {
                        androidx.compose.foundation.layout.Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(BlockSpacing),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FormColumn(
                                modifier = Modifier.weight(1f),
                                details = details,
                                bank = bank,
                                onDetailsChange = { details = it },
                                showRandomized = showRandomized,
                                onRandomizedChange = { showRandomized = it },
                            )
                            FormColumn(
                                modifier = Modifier.weight(1f),
                                details = details,
                                bank = bank,
                                onDetailsChange = { details = it },
                                showRandomized = showRandomized,
                                onRandomizedChange = { showRandomized = it },
                                secondColumn = true,
                            )
                        }
                    } else {
                        FormColumn(
                            modifier = Modifier.fillMaxWidth(),
                            details = details,
                            bank = bank,
                            onDetailsChange = { details = it },
                            showRandomized = showRandomized,
                            onRandomizedChange = { showRandomized = it },
                        )
                        FormColumn(
                            modifier = Modifier.fillMaxWidth(),
                            details = details,
                            bank = bank,
                            onDetailsChange = { details = it },
                            showRandomized = showRandomized,
                            onRandomizedChange = { showRandomized = it },
                            secondColumn = true,
                        )
                    }

                    Spacer(modifier = Modifier.height(SectionSpacing))

                    FilledButton(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clickable { onGenerate(details) },
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFF4D1C),
                            contentColor = Color(0xFFFFFFFF),
                        ),
                        enabled = statement == null || statement.isLoaded,
                    ) {
                        Icon(
                            imageVector = androidx.compose.material3.Icons.Default.PictureAsPdf,
                            contentDescription = stringResource(
                                R.string.content_description_generate_button),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (statement == null) stringResource(R.string.generate)
                            else stringResource(R.string.regenerate),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFFFFFFFF),
                        )
                    }
                }
            }

            statement?.let { state ->
                when (state) {
                    is StatementUiState.Loading -> {
                        LoadingState()
                    }
                    is StatementUiState.Error -> {
                        ErrorState(message = state.message, onRetry = {
                            onGenerate(details)
                        })
                    }
                    is StatementUiState.Success -> {
                        StatementPreview(
                            statement = state.statement,
                            onSavePdf = onSavePdf,
                            onShare = onShare,
                            onRegenerate = { onGenerate(details) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FormColumn(
    modifier: Modifier,
    details: AccountDetails,
    bank: com.desiigna.statement.data.BankTemplate,
    onDetailsChange: (AccountDetails) -> Unit,
    showRandomized: Boolean,
    onRandomizedChange: (Boolean) -> Unit,
    secondColumn: Boolean = false,
) {
    val ctx = LocalContext.current
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(BlockSpacing),
    ) {
        if (!secondColumn) {
            OutlinedTextField(
                value = details.accountHolder,
                onValueChange = {
                    onDetailsChange(details.copy(accountHolder = it))
                },
                label = { Text(stringResource(R.string.account_holder)) },
                placeholder = { Text(stringResource(R.string.placeholder_name)) },
                leadingIcon = {
                    androidx.compose.material3.Icon(
                        imageVector = androidx.compose.material3.Icons.Default.AccountCircle,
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
            value = details.accountNumber,
            onValueChange = {
                onDetailsChange(details.copy(accountNumber = it))
            },
            label = { Text(stringResource(R.string.account_number)) },
            placeholder = { Text(stringResource(R.string.placeholder_account)) },
            leadingIcon = {
                androidx.compose.material3.Icon(
                    imageVector = androidx.compose.material3.Icons.Default.ListAlt,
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
            value = details.ifsc,
            onValueChange = {
                onDetailsChange(details.copy(ifsc = it.uppercase()))
            },
            label = { Text(stringResource(R.string.ifsc)) },
            placeholder = { Text(stringResource(R.string.placeholder_ifsc)) },
            leadingIcon = {
                androidx.compose.material3.Icon(
                    imageVector = androidx.compose.material3.Icons.Default.Label,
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
            value = details.branch,
            onValueChange = {
                onDetailsChange(details.copy(branch = it))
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
            value = details.customerId,
            onValueChange = {
                onDetailsChange(details.copy(customerId = it))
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Switch(
                checked = showRandomized,
                onCheckedChange = onRandomizedChange,
                colors = androidx.compose.material3.SwitchDefaults.colors(
                    checkedTrackColor = Color(0xFFFF4D1C),
                    uncheckedTrackColor = Color(0xFFC9D1DE),
                ),
            )
            Text(
                text = "Randomize data",
                style = MaterialTheme.typography.bodyLarge,
                color = Color(0xFF141311),
            )
        }

        if (secondColumn) {
            OutlinedTextField(
                value = details.addressLine1,
                onValueChange = {
                    onDetailsChange(details.copy(addressLine1 = it))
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
                value = details.addressLine2,
                onValueChange = {
                    onDetailsChange(details.copy(addressLine2 = it))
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
                    value = details.city,
                    onValueChange = {
                        onDetailsChange(details.copy(city = it))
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
                    value = details.state,
                    onValueChange = {
                        onDetailsChange(details.copy(state = it))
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
                value = details.pincode,
                onValueChange = {
                    onDetailsChange(details.copy(pincode = it))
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
                value = details.addressLine1,
                onValueChange = {
                    onDetailsChange(details.copy(addressLine1 = it))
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
                value = details.addressLine2,
                onValueChange = {
                    onDetailsChange(details.copy(addressLine2 = it))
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
                    value = details.city,
                    onValueChange = {
                        onDetailsChange(details.copy(city = it))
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
                    value = details.state,
                    onValueChange = {
                        onDetailsChange(details.copy(state = it))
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
                value = details.pincode,
                onValueChange = {
                    onDetailsChange(details.copy(pincode = it))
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

        OutlinedTextField(
            value = details.openingBalance.toString(),
            onValueChange = {
                val cleaned = it.replace(",", "").replace("$", "").replace("₹", "").trim()
                val parsed = cleaned.toDoubleOrNull()
                onDetailsChange(details.copy(openingBalance = parsed ?: 0.0))
            },
            label = { Text(stringResource(R.string.opening_balance)) },
            placeholder = { Text(stringResource(R.string.placeholder_balance)) },
            leadingIcon = {
                androidx.compose.material3.Icon(
                    imageVector = androidx.compose.material3.Icons.Default.AttachMoney,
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
}

private sealed interface StatementUiState {
    val isLoaded: Boolean get() = this is StatementUiState.Success
    object Loading : StatementUiState
    data class Error(val message: String) : StatementUiState
    data class Success(val statement: com.desiigna.statement.data.Statement) : StatementUiState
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
            imageVector = androidx.compose.material3.Icons.Default.ErrorOutline,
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
