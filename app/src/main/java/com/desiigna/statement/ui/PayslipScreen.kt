package com.desiigna.statement.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.desiigna.statement.core.au.AuMoney
import com.desiigna.statement.data.Payslip
import com.desiigna.statement.data.PayslipGenerator
import com.desiigna.statement.data.PayslipTemplate
import com.desiigna.statement.pdf.PayslipPdfRenderer

@Composable
fun PayslipScreen(
    viewModel: PayslipViewModel,
    loadImage: (String?) -> Bitmap?,
    onPickLogo: () -> Unit,
    onExportPdf: (Payslip) -> Unit,
    onExportAll: (List<Payslip>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val slip = viewModel.current() ?: PayslipGenerator.magicCalc(viewModel.buildBase())
    val preview = androidx.compose.runtime.remember(slip, viewModel.selectedIndex, viewModel.generated.size) { PayslipPdfRenderer.renderPreviewBitmap(slip, loadImage(slip.logoUri)) }

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier.widthIn(max = 1100.dp).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionCard(title = "Payslip template", subtitle = "Generic or professional. Logo and a light accent colour are optional.") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PayslipTemplate.entries.forEach { t ->
                        FilterChip(selected = viewModel.template == t, onClick = { viewModel.template = t }, label = { Text(t.label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = onPickLogo) { Text(if (viewModel.logoUri == null) "Choose logo" else "Change logo") }
                    if (viewModel.logoUri != null) OutlinedButton(onClick = { viewModel.logoUri = null }) { Text("Remove logo") }
                    Text("Accent:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    listOf("#2F6F6A", "#3A5A7A", "#7A4B3A", "#5B6470").forEach { hex ->
                        val c = runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(PiraxColors.Accent)
                        Box(Modifier.height(28.dp).widthIn(min = 28.dp).clip(RoundedCornerShape(8.dp)).background(c).border(
                            width = if (viewModel.accentHex == hex) 2.dp else 1.dp,
                            color = if (viewModel.accentHex == hex) PiraxColors.Ink else PiraxColors.Line,
                            shape = RoundedCornerShape(8.dp)
                        ).clickable { viewModel.accentHex = hex })
                    }
                }
                OutlinedTextField(value = viewModel.accentHex, onValueChange = { viewModel.accentHex = it }, label = { Text("Accent hex") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }

            SectionCard(title = "Employer details") {
                OutlinedTextField(viewModel.employerName, { viewModel.employerName = it }, label = { Text("Employer name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(viewModel.employerTradingName, { viewModel.employerTradingName = it }, label = { Text("Trading name (optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(viewModel.employerAbn, { viewModel.employerAbn = it }, label = { Text("ABN") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(viewModel.employerAddress, { viewModel.employerAddress = it }, label = { Text("Address") }, modifier = Modifier.fillMaxWidth())
                if (viewModel.template == PayslipTemplate.PROFESSIONAL) {
                    OutlinedTextField(viewModel.employerPhone, { viewModel.employerPhone = it }, label = { Text("Phone") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(viewModel.employerEmail, { viewModel.employerEmail = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                }
            }

            SectionCard(title = "Employee details") {
                OutlinedTextField(viewModel.employeeName, { viewModel.employeeName = it }, label = { Text("Employee name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(viewModel.employeeAddress, { viewModel.employeeAddress = it }, label = { Text("Address (optional)") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(viewModel.employmentType, { viewModel.employmentType = it }, label = { Text("Employment type") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(viewModel.payFrequency, { viewModel.payFrequency = it }, label = { Text("Pay frequency") }, modifier = Modifier.weight(1f), singleLine = true)
                }
            }

            SectionCard(title = "Hours & rates", subtitle = "Magic calc updates super at 11.5% of gross. Tax is manual (editable).") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(viewModel.hoursText, { viewModel.hoursText = it }, label = { Text("Hours") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(viewModel.hourlyRateText, { viewModel.hourlyRateText = it }, label = { Text("Hourly rate ($)") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(viewModel.overtimeHoursText, { viewModel.overtimeHoursText = it }, label = { Text("OT hours") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(viewModel.overtimeRateText, { viewModel.overtimeRateText = it }, label = { Text("OT rate ($)") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(viewModel.allowancesText, { viewModel.allowancesText = it }, label = { Text("Allowances ($)") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(viewModel.deductionsText, { viewModel.deductionsText = it }, label = { Text("Other deductions ($)") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(viewModel.taxText, { viewModel.taxText = it }, label = { Text("PAYG tax ($)") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(viewModel.superText, { viewModel.superText = it }, label = { Text("Super ($)") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                OutlinedTextField(viewModel.superFund, { viewModel.superFund = it }, label = { Text("Super fund (professional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { viewModel.magicCalc() }, colors = ButtonDefaults.buttonColors(containerColor = PiraxColors.Accent)) { Text("Magic calc", color = PiraxColors.OnAccent) }
                    OutlinedButton(onClick = { viewModel.generateThree() }) { Text("Generate 3 payslips") }
                }
                Text("Generates 3 weekly payslips (Mon–Sun) starting Monday 3 weeks before the current week.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            SectionCard(title = "YTD & payment") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(viewModel.ytdGrossText, { viewModel.ytdGrossText = it }, label = { Text("YTD gross ($)") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(viewModel.ytdTaxText, { viewModel.ytdTaxText = it }, label = { Text("YTD tax ($)") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(viewModel.ytdSuperText, { viewModel.ytdSuperText = it }, label = { Text("YTD super ($)") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                OutlinedTextField(viewModel.paymentMethod, { viewModel.paymentMethod = it }, label = { Text("Payment method") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(viewModel.bsb, { viewModel.bsb = it }, label = { Text("BSB") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(viewModel.accountNumber, { viewModel.accountNumber = it }, label = { Text("Account") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                OutlinedTextField(viewModel.paymentReference, { viewModel.paymentReference = it }, label = { Text("Payment reference") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(viewModel.notes, { viewModel.notes = it }, label = { Text("Notes (optional)") }, modifier = Modifier.fillMaxWidth())
            }

            SectionCard(title = "Preview", subtitle = "Live preview. When 3 payslips are generated, tap one to preview/export it.") {
                if (viewModel.generated.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        viewModel.generated.forEachIndexed { i, p ->
                            FilterChip(selected = viewModel.selectedIndex == i, onClick = { viewModel.selectedIndex = i }, label = { Text(p.periodEnd.ifBlank { "Payslip ${i + 1}" }) })
                        }
                    }
                }
                Text("Gross ${AuMoney.formatCents(slip.grossCents)} · Net ${AuMoney.formatCents(slip.netCents)} · Super ${AuMoney.formatCents(slip.superCents)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Image(preview.asImageBitmap(), contentDescription = "Payslip preview", modifier = Modifier.fillMaxWidth().heightIn(min = 420.dp).clip(RoundedCornerShape(10.dp)).border(1.dp, PiraxColors.Line, RoundedCornerShape(10.dp)))
                viewModel.error?.let { Text(it, color = PiraxColors.Danger, style = MaterialTheme.typography.bodySmall) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { viewModel.saveAllGenerated() }, colors = ButtonDefaults.buttonColors(containerColor = PiraxColors.Accent)) { Text("Save 3 to library", color = PiraxColors.OnAccent) }
                    OutlinedButton(onClick = { viewModel.current()?.let(onExportPdf) }) { Text("Save PDF") }
                    OutlinedButton(onClick = { if (viewModel.generated.isNotEmpty()) onExportAll(viewModel.generated) }) { Text("Save all 3 PDFs") }
                }
            }

            SectionCard(title = "Saved payslips") {
                if (viewModel.saved.isEmpty()) {
                    Text("No payslips saved yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    viewModel.saved.forEach { savedSlip ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f).clickable { viewModel.loadIntoForm(savedSlip) }) {
                                Text("${savedSlip.employeeName} · ${savedSlip.periodEnd}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text("Net ${AuMoney.formatCents(savedSlip.netCents)} · ${savedSlip.template.label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedButton(onClick = { onExportPdf(savedSlip) }) { Text("PDF") }
                                OutlinedButton(onClick = { viewModel.delete(savedSlip) }) { Text("Delete") }
                            }
                        }
                    }
                }
            }
        }
    }
}
