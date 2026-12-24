package com.desiigna.statement.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.sp
import com.desiigna.statement.R
import com.desiigna.statement.data.Statement
import com.desiigna.statement.data.formatMoney
import com.desiigna.statement.pdf.StatementPdfRenderer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Ink = Color(0xFF141311)
private val Slate600 = Color(0xFF5B6470)
private val Slate300 = Color(0xFFC9D1DE)
private val Slate100 = Color(0xFFEEF2F6)
private val Ember = Color(0xFFFF4D1C)
private val Paper = Color(0xFFF6F2E9)

@Composable
fun StatementPreview(
    statement: Statement,
    onSavePdf: () -> Unit,
    onShare: () -> Unit,
    onRegenerate: () -> Unit,
) {
    val context = LocalContext.current
    val scope = remember { CoroutineScope(Dispatchers.Main.immediate) }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(SectionSpacing),
    ) {
        StatementCard(
            modifier = Modifier
                .fillMaxWidth()
                .requiredWidth(MaxCardWidthDp)
                .align(Alignment.CenterHorizontally),
            statement = statement,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(TightSpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                modifier = Modifier.weight(1f).height(48.dp),
                onClick = onRegenerate,
                colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                    contentColor = Color(0xFF141311),
                ),
            ) {
                Text(
                    text = stringResource(R.string.regenerate),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFF141311),
                )
            }
            OutlinedButton(
                modifier = Modifier.weight(1f).height(48.dp),
                onClick = {
                    scope.launch {
                        val uri = withContext(Dispatchers.Default) {
                            StatementPdfRenderer.render(context, statement)
                        }
                        withContext(Dispatchers.Main) { onSavePdf() }
                        // uri exposed to caller via saved path handling in activity
                    }
                },
                colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                    contentColor = Color(0xFFFF4D1C),
                ),
            ) {
                Text(
                    text = stringResource(R.string.save_pdf),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFFFF4D1C),
                )
            }
            OutlinedButton(
                modifier = Modifier.weight(1f).height(48.dp),
                onClick = onShare,
                colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                    contentColor = Color(0xFF5B6470),
                ),
            ) {
                Text(
                    text = stringResource(R.string.share),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFF5B6470),
                )
            }
        }
    }
}

@Composable
fun StatementCard(
    modifier: Modifier,
    statement: Statement,
) {
    Column(modifier = modifier.clip(RoundedCornerShape(12.dp)).shadow(6.dp)) {
        // Header band
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .background(Color(0xFF141311)),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = statement.details.bankTemplateId.uppercase(),
                    style = TextStyle(
                        fontSize = 20.sp, fontWeight = FontWeight(700),
                        color = Color(0xFFFF4D1C), letterSpacing = 2.sp,
                    ),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = statement.details.bankTemplateId.uppercase(),
                        style = TextStyle(
                            fontSize = 15.sp, fontWeight = FontWeight(600),
                            color = Color(0xFFFFFFFF),
                        ),
                    )
                    Text(
                        text = "Passbook",
                        style = TextStyle(
                            fontSize = 11.sp, fontWeight = FontWeight(500),
                            color = Color(0xFFC9D1DE), letterSpacing = 1.sp,
                        ),
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.account_statement),
                style = TextStyle(
                    fontSize = 16.sp, fontWeight = FontWeight(500),
                    color = Color(0xFFFFFFFF),
                ),
            )
        }

        // Account details grid
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .background(Color(0xFFFFFFFF)),
        ) {
            DetailRow(
                label = "Account Holder",
                value = statement.details.accountHolder,
            )
            DividerLine()
            DetailRow(label = "Account Number", value = statement.details.accountNumber)
            DividerLine()
            DetailRow(label = "IFSC Code", value = statement.details.ifsc)
            DividerLine()
            DetailRow(label = "Branch", value = statement.details.branch)
            DividerLine()
            DetailRow(label = "Customer ID", value = statement.details.customerId)
            DividerLine()
            DetailRow(label = "City", value = statement.details.city)
            DividerLine()
            DetailRow(label = "State", value = statement.details.state)
            DividerLine()
            AddressBlock(
                line1 = statement.details.addressLine1,
                line2 = statement.details.addressLine2,
                pincode = statement.details.pincode,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Statement meta row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .background(Color(0xFFEEF2F6)),
            horizontalArrangement = Arrangement.spacedBy(SectionSpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "Period",
                    style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight(500),
                        color = Color(0xFF5B6470), letterSpacing = 0.5.sp),
                )
                Text(
                    text = "${statement.details.fromDate}  \u2013  ${statement.details.toDate}",
                    style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight(600),
                        color = Color(0xFF141311)),
                )
            }
            Column {
                Text(
                    text = "Opening Balance",
                    style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight(500),
                        color = Color(0xFF5B6470), letterSpacing = 0.5.sp),
                )
                Text(
                    text = formatMoney(statement.details.openingBalance),
                    style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight(600),
                        color = Color(0xFF141311)),
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Transaction table header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .background(Color(0xFFFFFFFF)),
        ) {
            Text(text = stringResource(R.string.column_date),
                style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight(600),
                    color = Color(0xFF5B6470)),
                modifier = Modifier.weight(0.18f))
            Text(text = stringResource(R.string.column_particulars),
                style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight(600),
                    color = Color(0xFF5B6470)),
                modifier = Modifier.weight(0.42f))
            Text(text = stringResource(R.string.column_ref),
                style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight(600),
                    color = Color(0xFF5B6470)),
                modifier = Modifier.weight(0.18f))
            Text(text = stringResource(R.string.column_debit),
                style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight(600),
                    color = Color(0xFF5B6470)),
                modifier = Modifier.weight(0.08f).padding(start = 4.dp))
            Text(text = stringResource(R.string.column_credit),
                style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight(600),
                    color = Color(0xFF5B6470)),
                modifier = Modifier.weight(0.08f).padding(start = 4.dp))
            Text(text = stringResource(R.string.column_balance),
                style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight(600),
                    color = Color(0xFF141311)),
                modifier = Modifier.weight(0.12f).padding(start = 4.dp))
        }

        // Transactions
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp),
        ) {
            itemsIndexed(statement.transactions) { index, txn ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .background(
                            if (index % 2 == 1) Color(0xFFEEF2F6) else Color(0xFFFFFFFF),
                        ),
                ) {
                    Text(text = txn.date,
                        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight(500),
                            color = Color(0xFF141311)),
                        modifier = Modifier.weight(0.18f))
                    Text(text = txn.particulars,
                        style = TextStyle(fontSize = 13.sp, color = Color(0xFF141311)),
                        modifier = Modifier.weight(0.42f))
                    Text(text = txn.refNo,
                        style = TextStyle(fontSize = 13.sp, color = Color(0xFF5B6470)),
                        modifier = Modifier.weight(0.18f))
                    txn.debit?.let { d ->
                        Text(text = "-${formatMoney(d)}",
                            style = TextStyle(fontSize = 13.sp, color = Color(0xFFB3261E)),
                            modifier = Modifier.weight(0.08f).padding(start = 4.dp))
                    } ?: Text(text = "\u2014",
                        style = TextStyle(fontSize = 13.sp, color = Color(0xFFC9D1DE)),
                        modifier = Modifier.weight(0.08f).padding(start = 4.dp))
                    txn.credit?.let { c ->
                        Text(text = "+${formatMoney(c)}",
                            style = TextStyle(fontSize = 13.sp, color = Color(0xFF2E7D32)),
                            modifier = Modifier.weight(0.08f).padding(start = 4.dp))
                    } ?: Text(text = "\u2014",
                        style = TextStyle(fontSize = 13.sp, color = Color(0xFFC9D1DE)),
                        modifier = Modifier.weight(0.08f).padding(start = 4.dp))
                    Text(text = formatMoney(txn.balance),
                        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight(600),
                            color = Color(0xFF141311)),
                        modifier = Modifier.weight(0.12f).padding(start = 4.dp))
                }
                if (index < statement.transactions.size - 1) {
                    Spacer(
                        modifier = Modifier
                            .fillMaxWidth(0.82f)
                            .height(1.dp)
                            .background(Color(0xFFC9D1DE))
                            .padding(start = 0.18f),
                    )
                }
            }
        }

        // Totals footer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .background(Color(0xFFFFFFFF)),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.label_total_debit),
                    style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight(500),
                        color = Color(0xFF5B6470)),
                )
                Text(
                    text = formatMoney(statement.totalDebit),
                    style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight(600),
                        color = Color(0xFF141311)),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.label_total_credit),
                    style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight(500),
                        color = Color(0xFF5B6470)),
                )
                Text(
                    text = formatMoney(statement.totalCredit),
                    style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight(600),
                        color = Color(0xFF141311)),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.row_closing_balance),
                    style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight(500),
                        color = Color(0xFF5B6470)),
                )
                Text(
                    text = formatMoney(statement.closingBalance),
                    style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight(700),
                        color = Color(0xFF141311)),
                )
            }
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
            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight(500),
                color = Color(0xFF5B6470)),
            modifier = Modifier.width(110.dp),
        )
        Text(
            text = value,
            style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight(400),
                color = Color(0xFF141311)),
        )
    }
}

@Composable
private fun DividerLine() {
    Spacer(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Color(0xFFC9D1DE)),
    )
}

@Composable
private fun AddressBlock(line1: String, line2: String, pincode: String) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(
            text = line1,
            style = TextStyle(fontSize = 13.sp, color = Color(0xFF141311)),
        )
        Text(
            text = "$line2 - $pincode",
            style = TextStyle(fontSize = 13.sp, color = Color(0xFF141311)),
        )
    }
}
