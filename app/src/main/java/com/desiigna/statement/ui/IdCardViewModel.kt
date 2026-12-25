package com.desiigna.statement.ui

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.desiigna.statement.core.AuIdFormat
import com.desiigna.statement.core.IdCardDetails
import com.desiigna.statement.core.IdCardGenerator
import com.desiigna.statement.core.IdCardPdfRenderer
import com.desiigna.statement.core.IdCardRecord
import com.desiigna.statement.core.IdTemplateType
import com.desiigna.statement.core.LocalImageStore

/** UI state for synthetic AU ID card creation (local-only). */
class IdCardViewModel(private val imageStore: LocalImageStore, private val idStore: com.desiigna.statement.core.IdCardStore? = null) : ViewModel() {
    var details by mutableStateOf(IdCardGenerator.generate(IdTemplateType.AGE_PROOF_18_PLUS))
        private set
    var photoPath by mutableStateOf<String?>(null)
        private set
    var logoPath by mutableStateOf<String?>(null)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var savedRecords by mutableStateOf<List<IdCardRecord>>(emptyList())
        private set
    var savedLayout by mutableStateOf<com.desiigna.statement.core.IdLayout?>(idStore?.loadLayout())
        private set

    fun saveLayoutTemplate() {
        val layout = details.layout ?: com.desiigna.statement.core.IdLayout()
        savedLayout = layout
        idStore?.saveLayout(layout)
    }

    fun applySavedLayoutTemplate() {
        val layout = savedLayout ?: idStore?.loadLayout() ?: return
        details = details.copy(layout = layout)
        savedLayout = layout
    }

    fun importPhoto(context: Context, uri: Uri): Boolean {
        val path = imageStore.import(context, uri)
        if (path == null) {
            error = "Could not import photo. Try a smaller image."
            return false
        }
        photoPath = path
        error = null
        return true
    }

    fun importLogo(context: Context, uri: Uri): Boolean {
        val path = imageStore.import(context, uri)
        if (path == null) {
            error = "Could not import logo. Try a smaller image."
            return false
        }
        logoPath = path
        error = null
        return true
    }

    fun clearPhoto() { photoPath = null }

    fun clearLogo() { logoPath = null }

    fun update(block: (IdCardDetails) -> IdCardDetails) {
        details = block(details)
        error = null
    }

    fun setTemplate(type: IdTemplateType) {
        details = details.copy(
            templateType = type,
            titleOrRole = details.titleOrRole.ifBlank { defaultRole(type) },
            organisation = details.organisation.ifBlank { "Pirax Sample Identity" },
            idNumber = AuIdFormat.generateIdNumber(type, details.seed.takeIf { it != 0L } ?: System.currentTimeMillis()),
        )
        error = null
    }

    fun generate(seed: Long = System.currentTimeMillis()) {
        details = IdCardGenerator.generate(details.templateType, seed)
        error = null
    }

    fun validate(): String? {
        val d = details
        val checks = listOf(
            "Full name is required." to d.fullName.isBlank(),
            "DOB must be dd/MM/yyyy." to (d.dateOfBirth.isBlank() || AuIdFormat.parseDate(d.dateOfBirth) == null),
            "This template requires age 18+." to (d.templateType.requires18Plus && !AuIdFormat.isAdult(d.dateOfBirth)),
            "Suburb and state are required." to (d.suburb.isBlank() || d.state.isBlank()),
            "Postcode must be 4 digits." to (d.postcode.isNotBlank() && !AuIdFormat.isValidPostcode(d.postcode)),
            "Phone must be a valid AU number." to (d.phone.isNotBlank() && !AuIdFormat.isValidPhone(d.phone)),
            "Issue date must be dd/MM/yyyy." to (d.issueDate.isNotBlank() && AuIdFormat.parseDate(d.issueDate) == null),
            "Expiry date must be dd/MM/yyyy." to (d.expiryDate.isNotBlank() && AuIdFormat.parseDate(d.expiryDate) == null),
        )
        val issue = AuIdFormat.parseDate(d.issueDate)
        val expiry = AuIdFormat.parseDate(d.expiryDate)
        val dateOrderError = if (issue != null && expiry != null && !expiry.isAfter(issue)) {
            "Expiry must be after issue date."
        } else null
        return checks.firstOrNull { it.second }?.first ?: dateOrderError
    }

    fun currentRecord(): IdCardRecord? {
        val err = validate()
        if (err != null) {
            error = err
            return null
        }
        val d = details.copy(
            idNumber = details.idNumber.ifBlank {
                AuIdFormat.generateIdNumber(details.templateType, details.seed.takeIf { it != 0L } ?: System.currentTimeMillis())
            },
        )
        details = d
        return IdCardRecord(
            details = d,
            photoUri = photoPath,
            logoUri = logoPath,
            qrPayload = IdCardPdfRenderer.qrPayload(d),
        )
    }

    fun setSaved(records: List<IdCardRecord>) { savedRecords = records }

    fun loadRecord(record: IdCardRecord) {
        details = record.details
        photoPath = record.photoUri
        logoPath = record.logoUri
        error = null
    }

    private fun defaultRole(type: IdTemplateType): String = when (type) {
        IdTemplateType.AGE_PROOF_18_PLUS -> "18+ Sample"
        IdTemplateType.DRIVER_STYLE_NOVELTY -> "Sample Licence Class C"
        IdTemplateType.EMPLOYEE -> "Team Member"
        IdTemplateType.STUDENT -> "Student"
        IdTemplateType.VISITOR -> "Visitor"
        IdTemplateType.MEMBERSHIP -> "Member"
        IdTemplateType.VOLUNTEER -> "Volunteer"
    }
}
