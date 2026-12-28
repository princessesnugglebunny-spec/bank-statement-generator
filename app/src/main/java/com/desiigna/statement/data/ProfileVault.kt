package com.desiigna.statement.data

import com.desiigna.statement.core.au.AuAbn
import org.json.JSONObject

/**
 * Local personal profile (Pointhacks field taxonomy, distilled to AU fields).
 * Stored encrypted on-device only; never exported in backups, never sent to Oz.
 */
data class ProfileVault(
    val personName: String = "",
    val dateOfBirth: String = "",
    val email: String = "",
    val phone: String = "",
    val addressLine1: String = "",
    val addressLine2: String = "",
    val suburb: String = "",
    val state: String = "",
    val postcode: String = "",
    val employer: String = "",
    val occupation: String = "",
    val annualIncomeCents: Long = 0,
    val abn: String = "",
    val driverLicence: String = "",
    val medicare: String = "",
    val notes: String = "",
    // Digital soul state (persisted separately from vault encryption)
    val soulId: String = "",
    val soulGeneratedCents: Long = 0L,
    val soulIsLocked: Boolean = false,
    val soulLoadCount: Int = 0
) {
    val isEmpty: Boolean
        get() = personName.isBlank() && email.isBlank() && phone.isBlank() && suburb.isBlank() && employer.isBlank()

    fun toJson(): JSONObject = JSONObject().apply {
        put("personName", personName); put("dateOfBirth", dateOfBirth); put("email", email); put("phone", phone)
        put("addressLine1", addressLine1); put("addressLine2", addressLine2); put("suburb", suburb)
        put("state", state); put("postcode", postcode); put("employer", employer); put("occupation", occupation)
        put("annualIncomeCents", annualIncomeCents); put("abn", abn)
        put("driverLicence", driverLicence); put("medicare", medicare); put("notes", notes)
        put("soulId", soulId); put("soulGeneratedCents", soulGeneratedCents); put("soulIsLocked", soulIsLocked); put("soulLoadCount", soulLoadCount)
    }

    companion object {
        fun fromJson(o: JSONObject): ProfileVault = ProfileVault(
            personName = o.optString("personName"),
            dateOfBirth = o.optString("dateOfBirth"),
            email = o.optString("email"),
            phone = o.optString("phone"),
            addressLine1 = o.optString("addressLine1"),
            addressLine2 = o.optString("addressLine2"),
            suburb = o.optString("suburb"),
            state = o.optString("state"),
            postcode = o.optString("postcode"),
            employer = o.optString("employer"),
            occupation = o.optString("occupation"),
            annualIncomeCents = o.optLong("annualIncomeCents"),
            abn = o.optString("abn"),
            driverLicence = o.optString("driverLicence"),
            medicare = o.optString("medicare"),
            notes = o.optString("notes"),
            soulId = o.optString("soulId"),
            soulGeneratedCents = o.optLong("soulGeneratedCents"),
            soulIsLocked = o.optBoolean("soulIsLocked"),
            soulLoadCount = o.optInt("soulLoadCount")
        )
    }
}

object ProfileVaultValidator {
    fun validate(vault: ProfileVault): List<String> {
        val errors = mutableListOf<String>()
        if (vault.postcode.isNotBlank() && !vault.postcode.matches(Regex("""^\d{4}$"""))) errors += "Postcode must be 4 digits"
        if (vault.abn.isNotBlank() && !AuAbn.isValid(vault.abn)) errors += "ABN checksum does not match"
        if (vault.email.isNotBlank() && !vault.email.contains('@')) errors += "Email looks incomplete"
        if (vault.annualIncomeCents < 0) errors += "Annual income cannot be negative"
        return errors
    }
}

/** Maps vault fields into document forms. Only non-blank, valid vault values are applied. */
object ProfileFillMapper {
    fun applyToAccountDetails(vault: ProfileVault, details: AccountDetails): AccountDetails {
        val validPostcode = vault.postcode.matches(Regex("""^\d{4}$"""))
        return details.copy(
            accountHolder = vault.personName.ifBlank { details.accountHolder },
            customerEmail = vault.email.ifBlank { details.customerEmail },
            customerPhone = vault.phone.ifBlank { details.customerPhone },
            addressLine1 = vault.addressLine1.ifBlank { details.addressLine1 },
            addressLine2 = vault.addressLine2.ifBlank { details.addressLine2 },
            city = vault.suburb.ifBlank { details.city },
            state = vault.state.ifBlank { details.state },
            postcode = if (validPostcode) vault.postcode else details.postcode,
        )
    }

    fun applyToReceipt(vault: ProfileVault, receipt: Receipt): Receipt = receipt.copy(
        senderName = vault.employer.ifBlank { vault.personName }.ifBlank { receipt.senderName },
        senderAbn = if (vault.abn.isNotBlank() && AuAbn.isValid(vault.abn)) vault.abn else receipt.senderAbn,
        customerName = vault.personName.ifBlank { receipt.customerName },
    )

    fun applyToIncome(vault: ProfileVault, income: IncomeSummary): IncomeSummary = income.copy(
        personName = vault.personName.ifBlank { income.personName },
        payerName = vault.employer.ifBlank { income.payerName },
        payerAbn = if (vault.abn.isNotBlank() && AuAbn.isValid(vault.abn)) vault.abn else income.payerAbn,
    )
}
