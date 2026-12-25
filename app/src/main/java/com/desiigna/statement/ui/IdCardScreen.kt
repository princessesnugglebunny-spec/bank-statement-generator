package com.desiigna.statement.ui

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.desiigna.statement.core.IdCardPdfRenderer
import com.desiigna.statement.core.IdCardRecord
import com.desiigna.statement.core.IdTemplateType
import com.desiigna.statement.core.QrCode

@Composable
fun IdCardScreen(
    viewModel: IdCardViewModel,
    onSavePng: (IdCardRecord) -> Unit,
    onSavePdf: (IdCardRecord) -> Unit,
    onShare: () -> Unit,
    onDelete: (IdCardRecord) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) viewModel.photoUri = uri
    }
    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) viewModel.logoUri = uri
    }
    val d = viewModel.details
    val photoBitmap = remember(viewModel.photoUri) {
        viewModel.photoUri?.let { runCatching { context.contentResolver.openInputStream(it)?.use(BitmapFactory::decodeStream) }.getOrNull() }
    }
    val logoBitmap = remember(viewModel.logoUri) {
        viewModel.logoUri?.let { runCatching { context.contentResolver.openInputStream(it)?.use(BitmapFactory::decodeStream) }.getOrNull() }
    }
    val previewRecord = IdCardRecord(
        details = d,
        photoUri = viewModel.photoUri?.toString(),
        logoUri = viewModel.logoUri?.toString(),
        qrPayload = IdCardPdfRenderer.qrPayload(d),
    )
    val qrBitmap = remember(d.showQr, d.idNumber, d.fullName, d.dateOfBirth) {
        if (d.showQr) QrCode.render(previewRecord.qrPayload, 256) else null
    }
    val preview = remember(d, photoBitmap, logoBitmap, qrBitmap) {
        IdCardPdfRenderer.renderBitmap(previewRecord, photoBitmap, logoBitmap, qrBitmap)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Pirax ID Cards", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(
                "Australian-format synthetic samples only. Not a government ID. Not valid for identification.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF8A3A00),
            )
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Template", fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            IdTemplateType.entries.forEach { type ->
                                FilterChip(
                                    selected = d.templateType == type,
                                    onClick = { viewModel.setTemplate(type) },
                                    label = { Text(type.label) },
                                )
                            }
                        }
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Preview (realtime)", fontWeight = FontWeight.SemiBold)
                    Image(
                        bitmap = preview.asImageBitmap(),
                        contentDescription = "ID card preview",
                        modifier = Modifier.fillMaxWidth().height(220.dp).background(Color(0xFFF2F2F2), RoundedCornerShape(12.dp)),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { photoPicker.launch("image/*") }) { Text(if (viewModel.photoUri == null) "Upload photo" else "Change photo") }
                        OutlinedButton(onClick = { logoPicker.launch("image/*") }) { Text(if (viewModel.logoUri == null) "Upload logo" else "Change logo") }
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Details (editable)", fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(d.fullName, { viewModel.update { x -> x.copy(fullName = it) } }, label = { Text("Full name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(d.dateOfBirth, { viewModel.update { x -> x.copy(dateOfBirth = it) } }, label = { Text("DOB (dd/MM/yyyy)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(d.addressLine1, { viewModel.update { x -> x.copy(addressLine1 = it) } }, label = { Text("Address line") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(d.suburb, { viewModel.update { x -> x.copy(suburb = it) } }, label = { Text("Suburb") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(d.state, { viewModel.update { x -> x.copy(state = it.uppercase()) } }, label = { Text("State") }, modifier = Modifier.weight(0.6f))
                        OutlinedTextField(d.postcode, { viewModel.update { x -> x.copy(postcode = it) } }, label = { Text("Postcode") }, modifier = Modifier.weight(0.7f))
                    }
                    OutlinedTextField(d.idNumber, { viewModel.update { x -> x.copy(idNumber = it) } }, label = { Text("ID number") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(d.issueDate, { viewModel.update { x -> x.copy(issueDate = it) } }, label = { Text("Issue") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(d.expiryDate, { viewModel.update { x -> x.copy(expiryDate = it) } }, label = { Text("Expiry") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(d.organisation, { viewModel.update { x -> x.copy(organisation = it) } }, label = { Text("Organisation (sample)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(d.titleOrRole, { viewModel.update { x -> x.copy(titleOrRole = it) } }, label = { Text("Role / class") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(d.phone, { viewModel.update { x -> x.copy(phone = it) } }, label = { Text("Phone (AU)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(d.email, { viewModel.update { x -> x.copy(email = it) } }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Optional QR", modifier = Modifier.weight(1f))
                        Switch(checked = d.showQr, onCheckedChange = { v -> viewModel.update { x -> x.copy(showQr = v) } })
                    }
                    if (viewModel.error != null) {
                        Text(viewModel.error ?: "", color = Color(0xFFB3261E))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { viewModel.generate() }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC7380F))) { Text("Magic generate") }
                        OutlinedButton(onClick = { viewModel.currentRecord()?.let { onSavePng(it) } }) { Text("Save PNG") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.currentRecord()?.let { onSavePdf(it) } }) { Text("Save PDF") }
                        OutlinedButton(onClick = { viewModel.currentRecord()?.let { onShare() } }) { Text("Share") }
                    }
                }
            }
        }
        item {
            Text("Saved locally", fontWeight = FontWeight.SemiBold)
        }
        items(viewModel.savedRecords.take(10)) { rec ->
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFFF4F6F5))) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).clickable { viewModel.loadRecord(rec) }) {
                        Text(rec.details.fullName.ifBlank { "(unnamed)" }, fontWeight = FontWeight.Medium)
                        Text("${rec.details.templateType.label} • ${rec.details.idNumber}", style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { onDelete(rec) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete saved ID")
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}
