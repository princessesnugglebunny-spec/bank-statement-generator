package com.desiigna.statement.ui

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
    canShare: Boolean = false,
    onDelete: (IdCardRecord) -> Unit,
    exportStatus: String = "",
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
            canShare = canShare,
            exportStatus = exportStatus,
            layout = d.layout ?: com.desiigna.statement.core.IdLayout(),
            onLayoutChange = { layout -> viewModel.update { it.copy(layout = layout) } },
            onResetLayout = { viewModel.update { it.copy(layout = null) } },
        )
    }
    val controlPanels: @Composable () -> Unit = {
        TemplatePanel(viewModel)
        DetailsPanel(viewModel)
        SavedPanel(viewModel, onDelete)
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val wide = maxWidth >= 700.dp
        if (wide) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 20.dp),
            ) {
                item { IdCardHeader() }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) { previewPanel() }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) { controlPanels() }
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item { IdCardHeader() }
                    item { previewPanel() }
                    item { controlPanels() }
                    item { androidx.compose.foundation.layout.Spacer(Modifier.padding(bottom = 88.dp)) }
                }
                StickyActionBar(
                    primaryLabel = stringResource(R.string.generate_sample),
                    onPrimary = { viewModel.generate() },
                    secondaryLabel = stringResource(R.string.save_pdf),
                    onSecondary = { viewModel.currentRecord()?.let(onSavePdf) },
                )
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
    canShare: Boolean,
    exportStatus: String,
    layout: com.desiigna.statement.core.IdLayout,
    onLayoutChange: (com.desiigna.statement.core.IdLayout) -> Unit,
    onResetLayout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var editingLayout by remember { androidx.compose.runtime.mutableStateOf(false) }
    var dragLabel by remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    SectionCard(
        modifier = modifier,
        title = stringResource(R.string.preview_realtime),
        subtitle = if (editingLayout) stringResource(R.string.layout_editor_hint) else stringResource(R.string.id_cards_disclaimer),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.edit_layout), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            Switch(checked = editingLayout, onCheckedChange = { editingLayout = it })
        }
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
            if (editingLayout) {
                LayoutEditorOverlay(
                    layout = layout,
                    onLayoutChange = onLayoutChange,
                    onDragLabel = { dragLabel = it },
                )
            }
        }
        if (editingLayout) {
            Text(dragLabel ?: "Drag photo, details, or QR blocks", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "Photo ${pct(layout.photo.x)},${pct(layout.photo.y)} · Name ${pct(layout.name.x)},${pct(layout.name.y)} · DOB ${pct(layout.dob.x)},${pct(layout.dob.y)} · ID ${pct(layout.idNumber.x)},${pct(layout.idNumber.y)} · QR ${pct(layout.qr.x)},${pct(layout.qr.y)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = onResetLayout) { Text(stringResource(R.string.reset_layout)) }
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
                GridAction(if (canShare) stringResource(R.string.share) else stringResource(R.string.share_after_save), Icons.Default.Share, onShare, enabled = canShare),
            ),
        )
        if (exportStatus.isNotBlank()) {
            Text(exportStatus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun LayoutEditorOverlay(
    layout: com.desiigna.statement.core.IdLayout,
    onLayoutChange: (com.desiigna.statement.core.IdLayout) -> Unit,
    onDragLabel: (String?) -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val w = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val h = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        Canvas(modifier = Modifier.matchParentSize()) {
            val stepX = size.width / 10f
            val stepY = size.height / 10f
            for (i in 1..9) {
                drawLine(gridColor, Offset(i * stepX, 0f), Offset(i * stepX, size.height), strokeWidth = 1f)
                drawLine(gridColor, Offset(0f, i * stepY), Offset(size.width, i * stepY), strokeWidth = 1f)
            }
        }
        DraggableBlock("Photo", layout.photo, w, h, { onLayoutChange(layout.copy(photo = it)) }, onDragLabel)
        DraggableBlock("Name", layout.name, w, h, { onLayoutChange(layout.copy(name = it)) }, onDragLabel)
        DraggableBlock("DOB", layout.dob, w, h, { onLayoutChange(layout.copy(dob = it)) }, onDragLabel)
        DraggableBlock("ID No.", layout.idNumber, w, h, { onLayoutChange(layout.copy(idNumber = it)) }, onDragLabel)
        DraggableBlock("Address", layout.address, w, h, { onLayoutChange(layout.copy(address = it)) }, onDragLabel)
        DraggableBlock("Role", layout.role, w, h, { onLayoutChange(layout.copy(role = it)) }, onDragLabel)
        DraggableBlock("Issue/Expiry", layout.issueExpiry, w, h, { onLayoutChange(layout.copy(issueExpiry = it)) }, onDragLabel)
        DraggableBlock("QR", layout.qr, w, h, { onLayoutChange(layout.copy(qr = it)) }, onDragLabel)
    }
}

@Composable
private fun pct(v: Float): String = "${(v * 100).roundToInt()}%"

@Composable
private fun DraggableBlock(
    label: String,
    pos: com.desiigna.statement.core.IdElementPos,
    parentW: Float,
    parentH: Float,
    onChange: (com.desiigna.statement.core.IdElementPos) -> Unit,
    onDragLabel: (String?) -> Unit,
) {
    val xPx = pos.x * parentW
    val yPx = pos.y * parentH
    val wPx = (pos.w * parentW).coerceAtLeast(48f)
    val hPx = (pos.h * parentH).coerceAtLeast(32f)
    Box(
        modifier = Modifier
            .offset { IntOffset(xPx.roundToInt(), yPx.roundToInt()) }
            .size(width = (wPx / (android.content.res.Resources.getSystem().displayMetrics.density)).dp, height = (hPx / (android.content.res.Resources.getSystem().displayMetrics.density)).dp)
            .border(1.dp, PiraxColors.Accent, RoundedCornerShape(6.dp))
            .background(PiraxColors.Accent.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
            .pointerInput(pos.x, pos.y, pos.w, pos.h, parentW, parentH) {
                detectDragGestures(
                    onDragStart = { onDragLabel("$label  x:${(pos.x * 100).roundToInt()}% y:${(pos.y * 100).roundToInt()}%") },
                    onDragEnd = { onDragLabel(null) },
                    onDragCancel = { onDragLabel(null) },
                    onDrag = { change, drag ->
                        change.consume()
                        fun snap(v: Float): Float {
                            val g = (v * 20f).roundToInt() / 20f // 5% grid
                            return when {
                                kotlin.math.abs(v - 0.5f) < 0.02f -> 0.5f
                                kotlin.math.abs(v - g) < 0.015f -> g
                                else -> v
                            }.coerceIn(0f, 0.95f)
                        }
                        val nx = snap(((pos.x * parentW + drag.x) / parentW).coerceIn(0f, 0.95f))
                        val ny = snap(((pos.y * parentH + drag.y) / parentH).coerceIn(0f, 0.95f))
                        onChange(pos.copy(x = nx, y = ny))
                        onDragLabel("$label  x:${(nx * 100).roundToInt()}% y:${(ny * 100).roundToInt()}% (snap on)")
                    },
                )
            },
        contentAlignment = Alignment.TopStart,
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(4.dp))
    }
}

@Composable
private fun TemplatePanel(viewModel: IdCardViewModel, modifier: Modifier = Modifier) {
    SectionCard(
        modifier = modifier,
        title = "Card style",
        subtitle = "Choose colour and save your layout as a reusable template.",
    ) {
        Text(stringResource(R.string.card_colour), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            IdCardColours.ALL.forEach { hex ->
                val selected = viewModel.details.cardColourHex.equals(hex, ignoreCase = true)
                val isTransparent = hex.equals(IdCardColours.TRANSPARENT, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isTransparent) MaterialTheme.colorScheme.surface else Color(android.graphics.Color.parseColor(hex)))
                        .then(if (isTransparent) Modifier.background(MaterialTheme.colorScheme.surface) else Modifier)
                        .semantics { contentDescription = if (isTransparent) "No colour" else hex }
                        .clickable { viewModel.update { it.copy(cardColourHex = hex) } },
                ) {
                    if (isTransparent) {
                        androidx.compose.foundation.Canvas(modifier = Modifier.matchParentSize()) {
                            drawLine(PiraxColors.Danger, start = androidx.compose.ui.geometry.Offset(6f, 6f), end = androidx.compose.ui.geometry.Offset(size.width - 6f, size.height - 6f), strokeWidth = 3f)
                        }
                    }
                    if (selected) {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = null,
                            tint = if (isTransparent) PiraxColors.Ink else PiraxColors.OnAccent,
                            modifier = Modifier.align(Alignment.Center).size(18.dp),
                        )
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { viewModel.saveLayoutTemplate() }) { Text("Save layout template") }
            OutlinedButton(onClick = { viewModel.applySavedLayoutTemplate() }, enabled = viewModel.savedLayout != null) { Text("Apply saved layout") }
        }
        if (viewModel.savedLayout != null) {
            Text("Saved layout template available.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun DetailsPanel(viewModel: IdCardViewModel, modifier: Modifier = Modifier) {
    val d = viewModel.details
    SectionCard(modifier = modifier, title = stringResource(R.string.details_editable), collapsible = true, initiallyExpanded = true) {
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
                    isError = d.dateOfBirth.isNotBlank() && com.desiigna.statement.core.AuIdFormat.parseDate(d.dateOfBirth) == null,
                    supportingText = if (d.dateOfBirth.isNotBlank() && com.desiigna.statement.core.AuIdFormat.parseDate(d.dateOfBirth) == null) { { Text("dd/MM/yyyy") } } else null,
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
                    isError = d.postcode.isNotBlank() && !com.desiigna.statement.core.AuIdFormat.isValidPostcode(d.postcode),
                    supportingText = if (d.postcode.isNotBlank() && !com.desiigna.statement.core.AuIdFormat.isValidPostcode(d.postcode)) { { Text("4 digits") } } else null,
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

@Composable
private fun SavedPanel(
    viewModel: IdCardViewModel,
    onDelete: (IdCardRecord) -> Unit,
    modifier: Modifier = Modifier,
) {
    SectionCard(
        modifier = modifier,
        title = stringResource(R.string.saved_locally),
        collapsible = true,
        initiallyExpanded = true,
    ) {
        if (viewModel.savedRecords.isEmpty()) {
            Text(
                stringResource(R.string.no_saved_cards),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        viewModel.savedRecords.forEach { record ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Row(
                    Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(record.details.fullName, fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${record.details.templateType.label} · ${record.details.idNumber}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    OutlinedButton(onClick = { viewModel.loadRecord(record) }) { Text(stringResource(R.string.open_saved)) }
                    IconButton(onClick = { onDelete(record) }) {
                        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete_saved_id))
                    }
                }
            }
        }
    }
}
