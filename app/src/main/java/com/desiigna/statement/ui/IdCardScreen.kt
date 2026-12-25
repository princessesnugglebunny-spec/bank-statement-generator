package com.desiigna.statement.ui

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.desiigna.statement.R
import com.desiigna.statement.core.IdCardColours
import com.desiigna.statement.core.IdCardPdfRenderer
import com.desiigna.statement.core.IdCardRecord
import com.desiigna.statement.core.IdTemplateType
import com.desiigna.statement.core.QrCode
import com.desiigna.statement.data.formatAuPhoneInput
import com.desiigna.statement.data.formatPostcodeInput

@Composable
fun IdCardScreen(
    viewModel: IdCardViewModel,
    loadImage: (String?) -> Bitmap?,
    onSavePng: (IdCardRecord) -> Unit,
    onSavePdf: (IdCardRecord) -> Unit,
    onShare: () -> Unit,
    onDelete: (IdCardRecord) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) viewModel.importPhoto(context, uri)
    }
    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) viewModel.importLogo(context, uri)
    }
    val d = viewModel.details
    val photoBitmap = remember(viewModel.photoPath) { loadImage(viewModel.photoPath) }
    val logoBitmap = remember(viewModel.logoPath) { loadImage(viewModel.logoPath) }
    val previewRecord = IdCardRecord(
        details = d,
        photoUri = viewModel.photoPath,
        logoUri = viewModel.logoPath,
        qrPayload = IdCardPdfRenderer.qrPayload(d),
    )
    val qrBitmap = remember(d.showQr, d.idNumber, d.fullName, d.dateOfBirth) {
        if (d.showQr) QrCode.render(previewRecord.qrPayload, 256) else null
    }
    val preview = remember(d, photoBitmap, logoBitmap, qrBitmap) {
        IdCardPdfRenderer.renderBitmap(previewRecord, photoBitmap, logoBitmap, qrBitmap)
    }
    val previewImage = remember(preview) { preview.asImageBitmap() }
    val previewDescription = stringResource(R.string.id_preview_description)

    val previewPanel: @Composable () -> Unit = {
        PreviewPanel(
            previewImage = previewImage,
            previewDescription = previewDescription,
            hasPhoto = viewModel.photoPath != null,
            hasLogo = viewModel.logoPath != null,
            onPickPhoto = { photoPicker.launch("image/*") },
            onPickLogo = { logoPicker.launch("image/*") },
            onRemovePhoto = viewModel::clearPhoto,
            onRemoveLogo = viewModel::clearLogo,
            onGenerate = { viewModel.generate() },
            onSavePng = { viewModel.currentRecord()?.let(onSavePng) },
            onSavePdf = { viewModel.currentRecord()?.let(onSavePdf) },
            onShare = { if (viewModel.currentRecord() != null) onShare() },
        )
    }
    val controlPanels: @Composable () -> Unit = {
        TemplatePanel(viewModel)
        DetailsPanel(viewModel)
        SavedPanel(viewModel, onDelete)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        item { IdCardHeader() }
        item {
            BoxWithConstraints {
                if (maxWidth >= 700.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) { previewPanel() }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) { controlPanels() }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        previewPanel()
                        controlPanels()
                    }
                }
            }
        }
    }
}

@Composable
private fun IdCardHeader() {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(stringResource(R.string.id_cards_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
            stringResource(R.string.id_cards_disclaimer),
            style = MaterialTheme.typography.bodySmall,
            color = PiraxColors.CautionText,
        )
    }
}

@Composable
private fun PreviewPanel(
    previewImage: ImageBitmap,
    previewDescription: String,
    hasPhoto: Boolean,
    hasLogo: Boolean,
    onPickPhoto: () -> Unit,
    onPickLogo: () -> Unit,
    onRemovePhoto: () -> Unit,
    onRemoveLogo: () -> Unit,
    onGenerate: () -> Unit,
    onSavePng: () -> Unit,
    onSavePdf: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = PiraxColors.OnAccent),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.preview_realtime), fontWeight = FontWeight.SemiBold)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1012f / 638f)
                    .background(PiraxColors.PreviewBg, RoundedCornerShape(12.dp))
                    .semantics { contentDescription = previewDescription },
            ) {
                Image(
                    bitmap = previewImage,
                    contentDescription = stringResource(R.string.id_preview_description),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = onPickPhoto, modifier = Modifier.weight(1f)) {
                    Text(stringResource(if (hasPhoto) R.string.change_photo else R.string.upload_photo))
                }
                if (hasPhoto) {
                    IconButton(onClick = onRemovePhoto) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.remove_photo))
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = onPickLogo, modifier = Modifier.weight(1f)) {
                    Text(stringResource(if (hasLogo) R.string.change_logo else R.string.upload_logo))
                }
                if (hasLogo) {
                    IconButton(onClick = onRemoveLogo) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.remove_logo))
                    }
                }
            }
            ActionButtonGrid(
                listOf(
                    GridAction(stringResource(R.string.generate_sample), Icons.Default.AutoAwesome, onGenerate, accent = true),
                    GridAction(stringResource(R.string.save_png), Icons.Default.Image, onSavePng),
                    GridAction(stringResource(R.string.save_pdf), Icons.Default.PictureAsPdf, onSavePdf),
                    GridAction(stringResource(R.string.share), Icons.Default.Share, onShare),
                ),
            )
        }
    }
}

@Composable
private fun TemplatePanel(viewModel: IdCardViewModel, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = PiraxColors.OnAccent),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(
            Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(stringResource(R.string.id_template_section), fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IdTemplateType.entries.forEach { type ->
                    val selected = viewModel.details.templateType == type
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.setTemplate(type) },
                        label = { Text(type.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = if (selected) PiraxColors.Accent else PiraxColors.SurfaceAlt,
                            labelColor = if (selected) PiraxColors.OnAccent else PiraxColors.Ink,
                        ),
                    )
                }
            }
            Text(stringResource(R.string.card_colour), style = MaterialTheme.typography.bodySmall, color = PiraxColors.Muted)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IdCardColours.ALL.forEach { hex ->
                    val selected = viewModel.details.cardColourHex.equals(hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(android.graphics.Color.parseColor(hex)))
                            .semantics { contentDescription = hex }
                            .clickable { viewModel.update { it.copy(cardColourHex = hex) } },
                    ) {
                        if (selected) {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = null,
                                tint = PiraxColors.OnAccent,
                                modifier = Modifier.align(Alignment.Center).size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailsPanel(viewModel: IdCardViewModel, modifier: Modifier = Modifier) {
    val d = viewModel.details
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = PiraxColors.OnAccent),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.details_editable), fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = d.fullName,
                onValueChange = { viewModel.update { x -> x.copy(fullName = it) } },
                label = { Text(stringResource(R.string.full_name)) },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = d.dateOfBirth,
                    onValueChange = { viewModel.update { x -> x.copy(dateOfBirth = it) } },
                    label = { Text(stringResource(R.string.dob_label)) },
                    modifier = Modifier.weight(1.1f),
                )
                OutlinedTextField(
                    value = d.idNumber,
                    onValueChange = { viewModel.update { x -> x.copy(idNumber = it) } },
                    label = { Text(stringResource(R.string.id_number)) },
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = d.issueDate,
                    onValueChange = { viewModel.update { x -> x.copy(issueDate = it) } },
                    label = { Text(stringResource(R.string.issue_date)) },
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = d.expiryDate,
                    onValueChange = { viewModel.update { x -> x.copy(expiryDate = it) } },
                    label = { Text(stringResource(R.string.expiry_date)) },
                    modifier = Modifier.weight(1f),
                )
            }
            OutlinedTextField(
                value = d.addressLine1,
                onValueChange = { viewModel.update { x -> x.copy(addressLine1 = it) } },
                label = { Text(stringResource(R.string.address_line)) },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = d.suburb,
                    onValueChange = { viewModel.update { x -> x.copy(suburb = it) } },
                    label = { Text(stringResource(R.string.suburb)) },
                    modifier = Modifier.weight(1.1f),
                )
                OutlinedTextField(
                    value = d.state,
                    onValueChange = { viewModel.update { x -> x.copy(state = it.uppercase()) } },
                    label = { Text(stringResource(R.string.state)) },
                    modifier = Modifier.weight(0.7f),
                )
                OutlinedTextField(
                    value = d.postcode,
                    onValueChange = { viewModel.update { x -> x.copy(postcode = formatPostcodeInput(it)) } },
                    label = { Text(stringResource(R.string.postcode)) },
                    modifier = Modifier.weight(0.8f),
                )
            }
            OutlinedTextField(
                value = d.organisation,
                onValueChange = { viewModel.update { x -> x.copy(organisation = it) } },
                label = { Text(stringResource(R.string.organisation_sample)) },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = d.titleOrRole,
                onValueChange = { viewModel.update { x -> x.copy(titleOrRole = it) } },
                label = { Text(stringResource(R.string.role_class)) },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = d.phone,
                    onValueChange = { viewModel.update { x -> x.copy(phone = formatAuPhoneInput(it)) } },
                    label = { Text(stringResource(R.string.phone_au)) },
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = d.email,
                    onValueChange = { viewModel.update { x -> x.copy(email = it) } },
                    label = { Text(stringResource(R.string.email)) },
                    modifier = Modifier.weight(1.2f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = d.emergencyContact,
                    onValueChange = { viewModel.update { x -> x.copy(emergencyContact = it) } },
                    label = { Text(stringResource(R.string.emergency_contact)) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = d.signature,
                    onValueChange = { viewModel.update { x -> x.copy(signature = it) } },
                    label = { Text(stringResource(R.string.signature)) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.optional_qr), modifier = Modifier.weight(1f))
                Switch(checked = d.showQr, onCheckedChange = { v -> viewModel.update { x -> x.copy(showQr = v) } })
            }
            viewModel.error?.let { error ->
                Text(error, color = PiraxColors.Danger, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun SavedPanel(
    viewModel: IdCardViewModel,
    onDelete: (IdCardRecord) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.saved_locally), fontWeight = FontWeight.SemiBold)
        if (viewModel.savedRecords.isEmpty()) {
            Text(
                stringResource(R.string.no_saved_cards),
                style = MaterialTheme.typography.bodySmall,
                color = PiraxColors.Muted,
            )
        }
        viewModel.savedRecords.take(10).forEach { rec ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = PiraxColors.SurfaceAlt),
                shape = RoundedCornerShape(12.dp),
            ) {
                Row(
                    Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f).clickable { viewModel.loadRecord(rec) }) {
                        Text(rec.details.fullName.ifBlank { "(unnamed)" }, fontWeight = FontWeight.Medium)
                        Text("${rec.details.templateType.label} • ${rec.details.idNumber}", style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { onDelete(rec) }) {
                        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete_saved_id))
                    }
                }
            }
        }
    }
}
