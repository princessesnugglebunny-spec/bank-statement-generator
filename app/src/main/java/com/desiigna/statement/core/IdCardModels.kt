package com.desiigna.statement.core

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Australian states/territories for ID address fields. */
val AU_STATES = listOf("NSW", "VIC", "QLD", "WA", "SA", "TAS", "ACT", "NT")

/** Selectable card colours; also the defaults per template type. */
object IdCardColours {
    const val TRANSPARENT = "transparent"
    const val AGE_PROOF = "#1F4F46"
    const val DRIVER_STYLE = "#2B3A67"
    const val EMPLOYEE = "#2E5C3A"
    const val STUDENT = "#6B3F2A"
    const val VISITOR = "#7A4B1F"
    const val MEMBERSHIP = "#4B3F72"
    const val VOLUNTEER = "#2F5D62"

    val ALL = listOf(TRANSPARENT, AGE_PROOF, DRIVER_STYLE, EMPLOYEE, STUDENT, VISITOR, MEMBERSHIP, VOLUNTEER)

    fun parse(hex: String, fallback: Int = android.graphics.Color.parseColor(AGE_PROOF)): Int {
        if (hex.equals(TRANSPARENT, ignoreCase = true)) return android.graphics.Color.TRANSPARENT
        return runCatching { android.graphics.Color.parseColor(hex) }.getOrDefault(fallback)
    }
}

/**
 * Supported ID template types.
 * Reference: docs/pirax/australian-drivers-licences.md (layout/field guide).
 * These are generic card templates; "Driver Card" is a stylized layout, not a real state licence.
 */
enum class IdTemplateType(
    val label: String,
    val requires18Plus: Boolean,
    val defaultColourHex: String,
    val title: String,
    val subtitle: String,
) {
    AGE_PROOF_18_PLUS("18+ Proof of Age", true, "#1F4F46", "Proof of Age Card", "18+ Identity Sample"),
    DRIVER_STYLE_NOVELTY("Driver Card", true, "#2B3A67", "Driver Card", "Generic AU-style layout"),
    EMPLOYEE("Employee ID", false, "#2E5C3A", "Employee Identification", "Workplace identity card"),
    STUDENT("Student ID", false, "#6B3F2A", "Student Identification", "Education identity card"),
    VISITOR("Visitor Pass", false, "#7A4B1F", "Visitor Pass", "Temporary site pass"),
    MEMBERSHIP("Membership Card", false, "#4B3F72", "Membership Card", "Member identity card"),
    VOLUNTEER("Volunteer ID", false, "#2F5D62", "Volunteer Identification", "Volunteer identity card");

    companion object {
        fun fromNameOrNull(name: String?): IdTemplateType? = entries.firstOrNull { it.name == name }
    }
}

data class IdCardDetails(
    val templateType: IdTemplateType = IdTemplateType.AGE_PROOF_18_PLUS,
    val fullName: String = "",
    val dateOfBirth: String = "", // dd/MM/yyyy
    val addressLine1: String = "",
    val suburb: String = "",
    val state: String = "NSW",
    val postcode: String = "",
    val idNumber: String = "",
    val issueDate: String = "",
    val expiryDate: String = "",
    val organisation: String = "",
    val titleOrRole: String = "",
    val phone: String = "",
    val email: String = "",
    val emergencyContact: String = "",
    val signature: String = "",
    val cardColourHex: String = "#1F4F46",
    val showQr: Boolean = false,
    val seed: Long = 0L,
    val layout: IdLayout? = null,
)

data class IdCardRecord(
    val details: IdCardDetails,
    val photoUri: String? = null,
    val logoUri: String? = null,
    val qrPayload: String = "",
)

object AuIdFormat {
    private val dateFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ENGLISH)

    fun formatDate(date: LocalDate): String = date.format(dateFmt)

    fun parseDate(value: String): LocalDate? = try {
        LocalDate.parse(value.trim(), dateFmt)
    } catch (_: Exception) {
        null
    }

    fun isValidPostcode(postcode: String): Boolean = postcode.trim().matches(Regex("""\d{4}"""))

    fun isValidPhone(phone: String): Boolean {
        val digits = phone.trim().replace(Regex("""[\s\-()]"""), "")
        return digits.matches(Regex("""0\d{9}""")) || digits.matches(Regex("""\+61\d{9}"""))
    }

    fun isAdult(dateOfBirth: String, onDate: LocalDate = LocalDate.now()): Boolean {
        val dob = parseDate(dateOfBirth) ?: return false
        var age = onDate.year - dob.year
        if (onDate.dayOfYear < dob.dayOfYear) age -= 1
        return age >= 18
    }

    fun generateIdNumber(type: IdTemplateType, seed: Long): String {
        val n = (seed and 0x7FFFFFFF).toInt() % 900000 + 100000
        val prefix = when (type) {
            IdTemplateType.AGE_PROOF_18_PLUS -> "PXA"
            IdTemplateType.DRIVER_STYLE_NOVELTY -> "PXD"
            IdTemplateType.EMPLOYEE -> "PXE"
            IdTemplateType.STUDENT -> "PXS"
            IdTemplateType.VISITOR -> "PXV"
            IdTemplateType.MEMBERSHIP -> "PXM"
            IdTemplateType.VOLUNTEER -> "PXR"
        }
        return "$prefix-$n"
    }
}
