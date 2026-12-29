package com.desiigna.statement.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.desiigna.statement.core.au.AuMoney
import com.desiigna.statement.data.ProfileFillMapper
import com.desiigna.statement.data.ProfileVault
import com.desiigna.statement.data.ProfileVaultStore
import com.desiigna.statement.data.ProfileVaultValidator

class ProfileVaultViewModel(
    private val vaultStore: ProfileVaultStore,
) : ViewModel() {
    var personName by mutableStateOf("")
    var dateOfBirth by mutableStateOf("")
    var email by mutableStateOf("")
    var phone by mutableStateOf("")
    var addressLine1 by mutableStateOf("")
    var addressLine2 by mutableStateOf("")
    var suburb by mutableStateOf("")
    var state by mutableStateOf("")
    var postcode by mutableStateOf("")
    var employer by mutableStateOf("")
    var occupation by mutableStateOf("")
    var annualIncomeText by mutableStateOf("")
    var abn by mutableStateOf("")
    var driverLicence by mutableStateOf("")
    var medicare by mutableStateOf("")
    var notes by mutableStateOf("")
    // Digital soul state
    var soulId by mutableStateOf("") // unique ID for the active digital soul
    var soulGeneratedCents by mutableStateOf(0L) // total generated money attributed to this soul
    var soulIsLocked by mutableStateOf(false) // whether the soul is locked/inactive
    var soulLoadCount by mutableStateOf(0) // how many times soul has been loaded
    var status by mutableStateOf<String?>(null)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    fun load() {
        val vault = vaultStore.load() ?: return
        personName = vault.personName
        dateOfBirth = vault.dateOfBirth
        email = vault.email
        phone = vault.phone
        addressLine1 = vault.addressLine1
        addressLine2 = vault.addressLine2
        suburb = vault.suburb
        state = vault.state
        postcode = vault.postcode
        employer = vault.employer
        occupation = vault.occupation
        annualIncomeText = if (vault.annualIncomeCents > 0) (vault.annualIncomeCents / 100).toString() else ""
        abn = vault.abn
        driverLicence = vault.driverLicence
        medicare = vault.medicare
        notes = vault.notes
        // Load soul state from vault
        soulId = vault.soulId
        soulGeneratedCents = vault.soulGeneratedCents
        soulIsLocked = vault.soulIsLocked
        soulLoadCount = vault.soulLoadCount
    }

    fun buildVault(): ProfileVault = ProfileVault(
        personName = personName.trim(),
        dateOfBirth = dateOfBirth.trim(),
        email = email.trim(),
        phone = phone.trim(),
        addressLine1 = addressLine1.trim(),
        addressLine2 = addressLine2.trim(),
        suburb = suburb.trim(),
        state = state.trim(),
        postcode = postcode.trim(),
        employer = employer.trim(),
        occupation = occupation.trim(),
        annualIncomeCents = AuMoney.parseCents(annualIncomeText) ?: 0L,
        abn = abn.trim(),
        driverLicence = driverLicence.trim(),
        medicare = medicare.trim(),
        notes = notes.trim(),
    )

    fun save(): Boolean {
        val vault = buildVault()
        val errors = ProfileVaultValidator.validate(vault)
        error = errors.firstOrNull()
        val saved = errors.isEmpty()
        if (saved) {
            vaultStore.save(vault)
            status = "Profile saved on this device (encrypted)."
            // Attribute generated cents to the active soul if one is loaded
            if (soulId.isNotBlank()) {
                soulGeneratedCents = (soulGeneratedCents + vault.annualIncomeCents).coerceAtLeast(0L)
            }
        }
        return saved
    }

    /** Replaces all vault state with an externally generated profile and persists it locally. */
    fun replaceWith(vault: ProfileVault): Boolean {
        val errors = ProfileVaultValidator.validate(vault)
        error = errors.firstOrNull()
        if (errors.isNotEmpty()) return false
        personName = vault.personName
        dateOfBirth = vault.dateOfBirth
        email = vault.email
        phone = vault.phone
        addressLine1 = vault.addressLine1
        addressLine2 = vault.addressLine2
        suburb = vault.suburb
        state = vault.state
        postcode = vault.postcode
        employer = vault.employer
        occupation = vault.occupation
        annualIncomeText = if (vault.annualIncomeCents > 0) (vault.annualIncomeCents / 100).toString() else ""
        abn = vault.abn
        driverLicence = vault.driverLicence
        medicare = vault.medicare
        notes = vault.notes
        vaultStore.save(vault)
        status = "Magic profile saved on this device (encrypted)."
        return true
    }

    // ---- Digital soul ----
    fun generateRandomProfile(): ProfileVault {
        val seed = System.currentTimeMillis().toString().hashCode()
        val name = "Soul_${Math.abs(seed)}".take(12)
        val email = "$name@desiigna.local"
        val phone = "555-0100"
        val address = "Address 123"
        val suburb = "Suburb"
        val state = "ST"
        val postcode = "2000"
        val employer = "Employer"
        val occupation = "Occupation"
        val annualIncomeCents = 50000L
        val abn = "123456787"
        val driverLicence = "DL123456"
        val medicare = "MB123456"
        val notes = "Generated digital soul profile"
        return ProfileVault(
            personName = name, dateOfBirth = "", email = email, phone = phone,
            addressLine1 = address, addressLine2 = "", suburb = suburb, state = state,
            postcode = postcode, employer = employer, occupation = occupation,
            annualIncomeCents = annualIncomeCents, abn = abn,
            driverLicence = driverLicence, medicare = medicare, notes = notes,
            soulId = name.take(8),
            soulIsLocked = true,
            soulLoadCount = 1
        )
    }

    fun loadSoul(sid: String) {
        soulId = sid
        soulLoadCount++
        soulIsLocked = true
    }

    fun unloadSoul() {
        soulId = ""
        soulIsLocked = false
    }

    fun getSoulStats(): String {
        if (soulId.isBlank()) return "No active digital soul."
        return "Digital soul • ${soulId.take(8)}… • ${java.text.NumberFormat.getCurrencyInstance().format(soulGeneratedCents)} generated • ${soulLoadCount} loads"
    }

    fun clear() {
        vaultStore.clear()
        personName = ""; dateOfBirth = ""; email = ""; phone = ""
        addressLine1 = ""; addressLine2 = ""; suburb = ""; state = ""; postcode = ""
        employer = ""; occupation = ""; annualIncomeText = ""; abn = ""
        driverLicence = ""; medicare = ""; notes = ""
        error = null
        status = "Profile cleared."
    }

    fun loadVault(): ProfileVault? = vaultStore.load()

    fun mapper(): ProfileFillMapper = ProfileFillMapper
}
