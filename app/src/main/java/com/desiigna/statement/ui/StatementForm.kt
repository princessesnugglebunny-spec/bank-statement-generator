package com.desiigna.statement.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.desiigna.statement.R
import com.desiigna.statement.data.formatAccountNumberInput
import com.desiigna.statement.data.formatAuPhoneInput
import com.desiigna.statement.data.formatBsbInput
import com.desiigna.statement.data.formatPostcodeInput
import com.desiigna.statement.core.au.AuBsb

private fun bsbSupportingText(bsb: String): String? {
    val hint = AuBsb.decode(bsb)?.bankHint
    val result = when {
        bsb.isBlank() -> null
        !bsb.matches(Regex("""\d{3}-\d{3}""")) -> "Use format XXX-XXX"
        hint != null -> "Looks like $hint"
        else -> null
    }
    return result
}

@Composable
internal fun AccountIdentityFields(viewModel: StatementViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(TightSpacing)) {
        Field(
            value = viewModel.details.accountHolder,
            onValueChange = { raw -> viewModel.updateField { it.copy(accountHolder = raw) } },
            label = stringResource(R.string.account_holder),
            placeholder = stringResource(R.string.placeholder_name),
            leading = { Icon(Icons.Default.AccountCircle, contentDescription = null) },
            imeAction = ImeAction.Next,
        )
        TwoFields {
            Field(
                value = viewModel.details.bsb,
                onValueChange = { raw -> viewModel.updateField { it.copy(bsb = formatBsbInput(raw)) } },
                label = stringResource(R.string.bsb_code),
                placeholder = stringResource(R.string.bsb_placeholder),
                leading = { Icon(Icons.Default.Tag, contentDescription = null) },
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Next,
                modifier = Modifier.weight(1f),
                isError = viewModel.details.bsb.isNotBlank() && !viewModel.details.bsb.matches(Regex("""\d{3}-\d{3}""")),
                supportingText = bsbSupportingText(viewModel.details.bsb),
            )
            Field(
                value = viewModel.details.accountNumber,
                onValueChange = { raw -> viewModel.updateField { it.copy(accountNumber = formatAccountNumberInput(raw)) } },
                label = stringResource(R.string.account_number),
                placeholder = stringResource(R.string.placeholder_account),
                leading = { Icon(Icons.Default.Numbers, contentDescription = null) },
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Next,
                modifier = Modifier.weight(1f),
                isError = viewModel.details.accountNumber.isNotBlank() && viewModel.details.accountNumber.length !in 6..9,
                supportingText = if (viewModel.details.accountNumber.isNotBlank() && viewModel.details.accountNumber.length !in 6..9) "6–9 digits" else null,
            )
        }
        TwoFields {
            Field(
                value = viewModel.details.branch,
                onValueChange = { raw -> viewModel.updateField { it.copy(branch = raw) } },
                label = stringResource(R.string.branch),
                imeAction = ImeAction.Next,
                modifier = Modifier.weight(1f),
            )
            Field(
                value = viewModel.details.customerId,
                onValueChange = { raw -> viewModel.updateField { it.copy(customerId = raw) } },
                label = stringResource(R.string.customer_id),
                imeAction = ImeAction.Next,
                modifier = Modifier.weight(1f),
            )
        }
        TwoFields {
            Field(
                value = viewModel.details.accountType,
                onValueChange = { raw -> viewModel.updateField { it.copy(accountType = raw) } },
                label = stringResource(R.string.account_type),
                imeAction = ImeAction.Next,
                modifier = Modifier.weight(1f),
            )
            Field(
                value = viewModel.details.statementNumber,
                onValueChange = { raw -> viewModel.updateField { it.copy(statementNumber = raw) } },
                label = stringResource(R.string.statement_number),
                imeAction = ImeAction.Next,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
internal fun AccountAddressFields(viewModel: StatementViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(TightSpacing)) {
        Field(
            value = viewModel.details.addressLine1,
            onValueChange = { raw -> viewModel.updateField { it.copy(addressLine1 = raw) } },
            label = stringResource(R.string.address_line1),
            imeAction = ImeAction.Next,
        )
        Field(
            value = viewModel.details.addressLine2,
            onValueChange = { raw -> viewModel.updateField { it.copy(addressLine2 = raw) } },
            label = stringResource(R.string.address_line2),
            imeAction = ImeAction.Next,
        )
        TwoFields {
            Field(
                value = viewModel.details.city,
                onValueChange = { raw -> viewModel.updateField { it.copy(city = raw) } },
                label = stringResource(R.string.city),
                imeAction = ImeAction.Next,
                modifier = Modifier.weight(1f),
            )
            Field(
                value = viewModel.details.state,
                onValueChange = { raw -> viewModel.updateField { it.copy(state = raw) } },
                label = stringResource(R.string.state),
                imeAction = ImeAction.Next,
                modifier = Modifier.weight(1f),
            )
        }
        Field(
            value = viewModel.details.postcode,
            onValueChange = { raw -> viewModel.updateField { it.copy(postcode = formatPostcodeInput(raw)) } },
            label = stringResource(R.string.postcode),
            keyboardType = KeyboardType.Number,
            imeAction = ImeAction.Next,
        )

    }
}

@Composable
internal fun StatementPeriodFields(viewModel: StatementViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(TightSpacing)) {
        Text(
            text = stringResource(R.string.statement_period),
            style = TextStyle(
                fontSize = 11.sp,
                fontWeight = FontWeight(500),
                letterSpacing = 0.5.sp,
                color = PiraxColors.Muted,
            ),
        )
        TwoFields {
            Field(
                value = viewModel.details.fromDate,
                onValueChange = { raw -> viewModel.updateField { it.copy(fromDate = raw) } },
                label = stringResource(R.string.from_date),
                imeAction = ImeAction.Next,
                modifier = Modifier.weight(1f),
            )
            Field(
                value = viewModel.details.toDate,
                onValueChange = { raw -> viewModel.updateField { it.copy(toDate = raw) } },
                label = stringResource(R.string.to_date),
                imeAction = ImeAction.Next,
                modifier = Modifier.weight(1f),
            )
        }
        Field(
            value = viewModel.details.issueDate,
            onValueChange = { raw -> viewModel.updateField { it.copy(issueDate = raw) } },
            label = stringResource(R.string.issue_date),
            imeAction = ImeAction.Next,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = viewModel.openingBalanceText,
            onValueChange = viewModel::setOpeningBalance,
            label = { Text(stringResource(R.string.opening_balance)) },
            placeholder = { Text(stringResource(R.string.placeholder_balance)) },
            leadingIcon = { Icon(Icons.Default.AttachMoney, contentDescription = null) },
            modifier = Modifier.fillMaxWidth(),
            textStyle = TextStyle(fontSize = 15.sp, color = PiraxColors.Ink),
            colors = fieldColors(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
            singleLine = true,
        )
        TwoFields {
            Field(
                value = viewModel.details.customerPhone,
                onValueChange = { raw -> viewModel.updateField { it.copy(customerPhone = formatAuPhoneInput(raw)) } },
                label = stringResource(R.string.customer_phone),
                keyboardType = KeyboardType.Phone,
                imeAction = ImeAction.Next,
                modifier = Modifier.weight(1f),
                isError = viewModel.details.customerPhone.isNotBlank() && !com.desiigna.statement.core.AuIdFormat.isValidPhone(viewModel.details.customerPhone),
                supportingText = if (viewModel.details.customerPhone.isNotBlank() && !com.desiigna.statement.core.AuIdFormat.isValidPhone(viewModel.details.customerPhone)) "Use AU phone (e.g. 0412 345 678)" else null,
            )
            Field(
                value = viewModel.details.customerEmail,
                onValueChange = { raw -> viewModel.updateField { it.copy(customerEmail = raw) } },
                label = stringResource(R.string.customer_email),
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Done,
                modifier = Modifier.weight(1f),
                isError = viewModel.details.customerEmail.isNotBlank() && !android.util.Patterns.EMAIL_ADDRESS.matcher(viewModel.details.customerEmail).matches(),
                supportingText = if (viewModel.details.customerEmail.isNotBlank() && !android.util.Patterns.EMAIL_ADDRESS.matcher(viewModel.details.customerEmail).matches()) "Enter a valid email" else null,
            )
        }
    }
}

@Composable
internal fun TwoFields(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(TightSpacing),
        verticalAlignment = Alignment.Top,
        content = content,
    )
}

@Composable
private fun Field(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    placeholder: String? = null,
    leading: (@Composable (() -> Unit))? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Default,
    supportingText: String? = null,
    isError: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        leadingIcon = leading,
        modifier = modifier.heightIn(min = 56.dp),
        textStyle = TextStyle(fontSize = 15.sp, color = PiraxColors.Ink),
        colors = fieldColors(),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        singleLine = true,
        isError = isError,
        supportingText = supportingText?.let { { Text(it) } },
    )
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    unfocusedContainerColor = PiraxColors.SurfaceAlt,
    focusedContainerColor = PiraxColors.Surface,
)
