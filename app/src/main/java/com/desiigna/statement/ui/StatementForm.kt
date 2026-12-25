package com.desiigna.statement.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.desiigna.statement.R

@Composable
fun FormColumn(
    modifier: Modifier,
    viewModel: StatementViewModel,
    secondColumn: Boolean = false,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(BlockSpacing),
    ) {
        if (!secondColumn) {
            OutlinedTextField(
                value = viewModel.details.accountHolder,
                onValueChange = { raw ->
                    viewModel.updateField { it.copy(accountHolder = raw) }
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
            onValueChange = { raw ->
                viewModel.updateField { it.copy(accountNumber = raw) }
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
            value = viewModel.details.bsb,
            onValueChange = { raw ->
                viewModel.updateField { it.copy(bsb = raw.uppercase()) }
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
        )

        OutlinedTextField(
            value = viewModel.details.branch,
            onValueChange = { raw ->
                viewModel.updateField { it.copy(branch = raw) }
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
            onValueChange = { raw ->
                viewModel.updateField { it.copy(customerId = raw) }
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
                onValueChange = { raw ->
                    viewModel.updateField { it.copy(addressLine1 = raw) }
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
                onValueChange = { raw ->
                    viewModel.updateField { it.copy(addressLine2 = raw) }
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
                    onValueChange = { raw ->
                        viewModel.updateField { it.copy(city = raw) }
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
                    onValueChange = { raw ->
                        viewModel.updateField { it.copy(state = raw) }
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
                value = viewModel.details.postcode,
                onValueChange = { raw ->
                    viewModel.updateField { it.copy(postcode = raw) }
                },
                label = { Text(stringResource(R.string.postcode)) },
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
                onValueChange = { raw ->
                    viewModel.updateField { it.copy(addressLine1 = raw) }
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
                onValueChange = { raw ->
                    viewModel.updateField { it.copy(addressLine2 = raw) }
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
                    onValueChange = { raw ->
                        viewModel.updateField { it.copy(city = raw) }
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
                    onValueChange = { raw ->
                        viewModel.updateField { it.copy(state = raw) }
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
                value = viewModel.details.postcode,
                onValueChange = { raw ->
                    viewModel.updateField { it.copy(postcode = raw) }
                },
                label = { Text(stringResource(R.string.postcode)) },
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
                onValueChange = { raw ->
                    viewModel.updateField { it.copy(fromDate = raw) }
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
                onValueChange = { raw ->
                    viewModel.updateField { it.copy(toDate = raw) }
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
            val cleaned = it.replace(",", "").replace("$", "").trim()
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
            keyboardType = KeyboardType.Decimal,
            imeAction = ImeAction.Done,
        ),
    )
}

