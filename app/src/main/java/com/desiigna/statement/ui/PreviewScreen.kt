package com.desiigna.statement.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.desiigna.statement.R
import com.desiigna.statement.data.Statement
import com.desiigna.statement.data.findTemplate
import com.desiigna.statement.data.formatBsb
import com.desiigna.statement.data.formatMoney

@Composable
fun StatementCard(
    modifier: Modifier,
    statement: Statement,
    largeText: Boolean = false,
) {
    val scaledDensity = androidx.compose.ui.platform.LocalDensity.current
    val effectiveDensity = androidx.compose.ui.unit.Density(
        scaledDensity.density,
        if (largeText) scaledDensity.fontScale * 1.4f else scaledDensity.fontScale,
    )
    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides effectiveDensity) {
        StatementCardContent(modifier, statement)
    }
}

@Composable
private fun StatementCardContent(modifier: Modifier, statement: Statement) {
    val template = findTemplate(statement.details.bankTemplateId)
    val accent = runCatching { Color(android.graphics.Color.parseColor(template.headerColor)) }.getOrElse { PiraxColors.Ink }
    val d = statement.details

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White),
    ) {
        // Header band
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(accent)
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = template.shortName,
                        style = TextStyle(fontSize = 22.sp, fontWeight = FontWeight(700), color = Color.White, letterSpacing = 0.2.sp),
                    )
                    Text(
                        text = template.name,
                        style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight(400), color = Color.White.copy(alpha = 0.82f), letterSpacing = 0.4.sp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = stringResource(R.string.account_statement).uppercase(),
                        style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight(700), color = Color.White.copy(alpha = 0.9f), letterSpacing = 1.2.sp),
                    )
                    Text(
                        text = "Statement ${d.statementNumber}",
                        style = TextStyle(fontSize = 10.sp, color = Color.White.copy(alpha = 0.8f)),
                    )
                }
            }
        }

        // Account holder / address / period
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(PiraxColors.SurfaceMutedInner)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(d.accountHolder.ifBlank { "Account holder" }, style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight(700), color = PiraxColors.Ink))
                if (d.addressLine1.isNotBlank()) Text(d.addressLine1, style = TextStyle(fontSize = 11.sp, color = PiraxColors.Muted))
                val line2 = listOf(d.addressLine2, d.city, d.state, d.postcode).filter { it.isNotBlank() }.joinToString(" ")
                if (line2.isNotBlank()) Text(line2, style = TextStyle(fontSize = 11.sp, color = PiraxColors.Muted))
                if (d.customerEmail.isNotBlank()) Text(d.customerEmail, style = TextStyle(fontSize = 10.sp, color = PiraxColors.Muted))
            }
            Column(modifier = Modifier.weight(0.9f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                MetaLine("Issue date", d.issueDate.ifBlank { d.toDate })
                MetaLine("Statement period", "${d.fromDate} to ${d.toDate}")
                MetaLine("BSB", formatBsb(d.bsb))
                MetaLine("Account number", d.accountNumber)
                MetaLine("Account type", d.accountType.ifBlank { "Transaction" })
            }
        }

        HorizontalDivider(color = PiraxColors.Line)

        // Summary boxes
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SummaryBox("Opening balance", formatMoney(statement.details.openingBalance), modifier = Modifier.weight(1f))
            SummaryBox("Total credits", formatMoney(statement.totalCredit), modifier = Modifier.weight(1f), valueColor = PiraxColors.Success)
            SummaryBox("Total debits", formatMoney(statement.totalDebit), modifier = Modifier.weight(1f), valueColor = PiraxColors.Danger)
            SummaryBox("Closing balance", formatMoney(statement.closingBalance), modifier = Modifier.weight(1f), emphasis = true)
        }

        HorizontalDivider(color = PiraxColors.Line)

        // Transaction table
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text("Transaction details", style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight(700), color = PiraxColors.Ink), modifier = Modifier.padding(bottom = 6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PiraxColors.SurfaceAlt)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
            ) {
                TableCell("Date", Modifier.weight(0.16f), header = true)
                TableCell(template.layoutFamily.descriptionLabel, Modifier.weight(0.40f), header = true)
                TableCell(template.layoutFamily.debitLabel, Modifier.weight(0.14f), header = true, align = TextAlign.End)
                TableCell(template.layoutFamily.creditLabel, Modifier.weight(0.14f), header = true, align = TextAlign.End)
                TableCell("Balance", Modifier.weight(0.16f), header = true, align = TextAlign.End)
            }
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 7.dp), verticalAlignment = Alignment.Top) {
                TableCell(d.fromDate, Modifier.weight(0.16f))
                TableCell(template.layoutFamily.openingLabel, Modifier.weight(0.40f), weight = FontWeight(700))
                TableCell("", Modifier.weight(0.14f), align = TextAlign.End)
                TableCell("", Modifier.weight(0.14f), align = TextAlign.End)
                TableCell(formatMoney(statement.details.openingBalance), Modifier.weight(0.16f), align = TextAlign.End, weight = FontWeight(700))
            }
            HorizontalDivider(color = PiraxColors.SurfaceMuted)

            statement.transactions.forEachIndexed { index, txn ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (index % 2 == 0) Color.White else PiraxColors.SurfaceMutedInner)
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    TableCell(txn.date, Modifier.weight(0.16f))
                    Column(Modifier.weight(0.40f)) {
                        TableCell(txn.particulars, Modifier.fillMaxWidth())
                        if (txn.refNo.isNotBlank()) {
                            Text(txn.refNo, style = TextStyle(fontSize = 9.sp, color = PiraxColors.Muted), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    TableCell(
                        txn.debit?.let { formatMoney(it) } ?: "",
                        Modifier.weight(0.14f),
                        align = TextAlign.End,
                        valueColor = if (txn.debit != null) PiraxColors.Danger else PiraxColors.Muted,
                    )
                    TableCell(
                        txn.credit?.let { formatMoney(it) } ?: "",
                        Modifier.weight(0.14f),
                        align = TextAlign.End,
                        valueColor = if (txn.credit != null) PiraxColors.Success else PiraxColors.Muted,
                    )
                    TableCell(
                        formatMoney(txn.balance) + template.layoutFamily.balanceSuffix(txn.balance),
                        Modifier.weight(0.16f),
                        align = TextAlign.End,
                        weight = FontWeight(600),
                    )
                }
                HorizontalDivider(color = PiraxColors.SurfaceMuted)
            }
        }

        // Footer
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(PiraxColors.SurfaceMutedInner)
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Text(d.toDate, style = TextStyle(fontSize = 10.sp, color = PiraxColors.Ink), modifier = Modifier.weight(0.16f))
                Text("Closing balance", style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight(700), color = PiraxColors.Ink), modifier = Modifier.weight(0.40f))
                Spacer(Modifier.weight(0.28f))
                Text(formatMoney(statement.closingBalance) + template.layoutFamily.balanceSuffix(statement.closingBalance), style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight(700), color = PiraxColors.Ink), modifier = Modifier.weight(0.16f), textAlign = TextAlign.End)
            }
            Text("End of statement", style = TextStyle(fontSize = 10.sp, color = PiraxColors.Muted))
        }
    }
}

@Composable
private fun MetaLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = TextStyle(fontSize = 9.sp, color = PiraxColors.Muted), modifier = Modifier.weight(0.9f))
        Text(value, style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight(500), color = PiraxColors.Ink), modifier = Modifier.weight(1f), textAlign = TextAlign.End, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SummaryBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = PiraxColors.Ink,
    emphasis: Boolean = false,
) {
    Column(
        modifier = modifier
            .background(if (emphasis) PiraxColors.SurfaceAlt else Color.White, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(label, style = TextStyle(fontSize = 8.sp, color = PiraxColors.Muted, fontWeight = FontWeight(500)), maxLines = 2)
        Text(value, style = TextStyle(fontSize = 12.sp, color = valueColor, fontWeight = FontWeight(700)), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun TableCell(
    text: String,
    modifier: Modifier = Modifier,
    header: Boolean = false,
    align: TextAlign = TextAlign.Start,
    valueColor: Color = PiraxColors.Ink,
    weight: FontWeight = if (header) FontWeight(700) else FontWeight(400),
) {
    Text(
        text = text,
        modifier = modifier,
        style = TextStyle(
            fontSize = if (header) 9.sp else 10.sp,
            fontWeight = weight,
            color = if (header) PiraxColors.Muted else valueColor,
            fontFamily = if (header) FontFamily.Default else FontFamily.Default,
        ),
        textAlign = align,
        maxLines = if (header) 2 else 2,
        overflow = TextOverflow.Ellipsis,
    )
}
