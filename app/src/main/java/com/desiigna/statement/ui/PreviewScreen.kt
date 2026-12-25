package com.desiigna.statement.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.desiigna.statement.R
import com.desiigna.statement.data.Statement
import com.desiigna.statement.data.findTemplate
import com.desiigna.statement.data.formatMoney

@Composable
fun StatementCard(
    modifier: Modifier,
    statement: Statement,
) {
    val template = findTemplate(statement.details.bankTemplateId)
    Column(modifier = modifier.clip(RoundedCornerShape(12.dp)).shadow(6.dp)) {
        // Header band
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .background(PiraxColors.Ink),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = statement.details.bankTemplateId.uppercase(),
                    style = TextStyle(
                        fontSize = 20.sp, fontWeight = FontWeight(700),
                        color = PiraxColors.Accent, letterSpacing = 2.sp,
                    ),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = template.shortName,
                        style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight(600), color = PiraxColors.OnAccent),
                    )
                    Text(
                        text = template.name,
                        style = TextStyle(
                            fontSize = 11.sp, fontWeight = FontWeight(500),
                            color = PiraxColors.Line, letterSpacing = 1.sp,
                        ),
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.account_statement),
                style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight(500), color = PiraxColors.OnAccent),
            )
        }

        // Account details grid
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .background(PiraxColors.OnAccent),
        ) {
            val d = statement.details
            DetailRow(stringResource(R.string.account_holder), d.accountHolder)
            DividerLine()
            DetailRow(stringResource(R.string.account_number), d.accountNumber)
            DividerLine()
            DetailRow(stringResource(R.string.bsb_code), d.bsb)
            DividerLine()
            DetailRow(stringResource(R.string.branch), d.branch)
            DividerLine()
            DetailRow(stringResource(R.string.account_type), d.accountType)
            DividerLine()
            DetailRow(stringResource(R.string.statement_number), d.statementNumber)
            DividerLine()
            DetailRow(stringResource(R.string.customer_id), d.customerId)
            DividerLine()
            DetailRow(stringResource(R.string.customer_phone), d.customerPhone)
            DividerLine()
            DetailRow(stringResource(R.string.customer_email), d.customerEmail)
            DividerLine()
            DetailRow(stringResource(R.string.city), d.city)
            DividerLine()
            DetailRow(stringResource(R.string.state), d.state)
            DividerLine()
            AddressBlock(
                line1 = d.addressLine1,
                line2 = d.addressLine2,
                postcode = d.postcode,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Statement meta row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .background(PiraxColors.SurfaceAlt),
            horizontalArrangement = Arrangement.spacedBy(SectionSpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MetaBlock(
                label = stringResource(R.string.period),
                value = "${statement.details.fromDate}  –  ${statement.details.toDate}",
                modifier = Modifier.weight(1f),
            )
            MetaBlock(
                label = stringResource(R.string.opening_balance),
                value = formatMoney(statement.details.openingBalance),
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Transaction table header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .background(PiraxColors.OnAccent),
        ) {
            TableHeaderCell(stringResource(R.string.column_date), Modifier.weight(0.18f))
            TableHeaderCell(stringResource(R.string.column_particulars), Modifier.weight(0.42f))
            TableHeaderCell(stringResource(R.string.column_ref), Modifier.weight(0.18f))
            TableHeaderCell(stringResource(R.string.column_debit), Modifier.weight(0.08f).padding(start = 4.dp))
            TableHeaderCell(stringResource(R.string.column_credit), Modifier.weight(0.08f).padding(start = 4.dp))
            TableHeaderCell(stringResource(R.string.column_balance), Modifier.weight(0.12f).padding(start = 4.dp), bold = true)
        }

        // Transactions (bounded parent scrolls; Column avoids nested lazy containers)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(PaddingValues(horizontal = 20.dp)),
        ) {
            statement.transactions.forEachIndexed { index, txn ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .background(if (index % 2 == 1) PiraxColors.SurfaceAlt else PiraxColors.OnAccent),
                ) {
                    Text(
                        text = txn.date,
                        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight(500), color = PiraxColors.Ink),
                        modifier = Modifier.weight(0.18f),
                    )
                    Text(
                        text = txn.particulars,
                        style = TextStyle(fontSize = 13.sp, color = PiraxColors.Ink),
                        modifier = Modifier.weight(0.42f),
                    )
                    Text(
                        text = txn.refNo,
                        style = TextStyle(fontSize = 13.sp, color = PiraxColors.Muted),
                        modifier = Modifier.weight(0.18f),
                    )
                    txn.debit?.let { d ->
                        Text(
                            text = "-${formatMoney(d)}",
                            style = TextStyle(fontSize = 13.sp, color = PiraxColors.Danger),
                            modifier = Modifier.weight(0.08f).padding(start = 4.dp),
                        )
                    } ?: Text(
                        text = "—",
                        style = TextStyle(fontSize = 13.sp, color = PiraxColors.Line),
                        modifier = Modifier.weight(0.08f).padding(start = 4.dp),
                    )
                    txn.credit?.let { c ->
                        Text(
                            text = "+${formatMoney(c)}",
                            style = TextStyle(fontSize = 13.sp, color = PiraxColors.Success),
                            modifier = Modifier.weight(0.08f).padding(start = 4.dp),
                        )
                    } ?: Text(
                        text = "—",
                        style = TextStyle(fontSize = 13.sp, color = PiraxColors.Line),
                        modifier = Modifier.weight(0.08f).padding(start = 4.dp),
                    )
                    Text(
                        text = formatMoney(txn.balance),
                        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight(600), color = PiraxColors.Ink),
                        modifier = Modifier.weight(0.12f).padding(start = 4.dp),
                    )
                }
                if (index < statement.transactions.size - 1) {
                    Spacer(modifier = Modifier.fillMaxWidth(0.82f).height(1.dp).background(PiraxColors.Line))
                }
            }
        }

        // Totals footer
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp).background(PiraxColors.OnAccent),
        ) {
            MetaBlock(stringResource(R.string.label_total_debit), formatMoney(statement.totalDebit), Modifier.weight(1f))
            MetaBlock(stringResource(R.string.label_total_credit), formatMoney(statement.totalCredit), Modifier.weight(1f))
            MetaBlock(stringResource(R.string.row_closing_balance), formatMoney(statement.closingBalance), Modifier.weight(1f), bold = true)
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight(500), color = PiraxColors.Muted),
            modifier = Modifier.width(110.dp),
        )
        Text(text = value, style = TextStyle(fontSize = 13.sp, color = PiraxColors.Ink))
    }
}

@Composable
private fun DividerLine() {
    Spacer(modifier = Modifier.fillMaxWidth().height(1.dp).background(PiraxColors.Line))
}

@Composable
private fun AddressBlock(line1: String, line2: String, postcode: String) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(text = line1, style = TextStyle(fontSize = 13.sp, color = PiraxColors.Ink))
        Text(text = "$line2 - $postcode", style = TextStyle(fontSize = 13.sp, color = PiraxColors.Ink))
    }
}

@Composable
private fun MetaBlock(label: String, value: String, modifier: Modifier = Modifier, bold: Boolean = false) {
    Column(modifier) {
        Text(
            text = label,
            style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight(500), color = PiraxColors.Muted),
        )
        Text(
            text = value,
            style = TextStyle(
                fontSize = 14.sp,
                fontWeight = if (bold) FontWeight(700) else FontWeight(600),
                color = PiraxColors.Ink,
            ),
        )
    }
}

@Composable
private fun TableHeaderCell(label: String, modifier: Modifier = Modifier, bold: Boolean = false) {
    Text(
        text = label,
        style = TextStyle(
            fontSize = 11.sp,
            fontWeight = FontWeight(600),
            color = if (bold) PiraxColors.Ink else PiraxColors.Muted,
        ),
        modifier = modifier,
    )
}
