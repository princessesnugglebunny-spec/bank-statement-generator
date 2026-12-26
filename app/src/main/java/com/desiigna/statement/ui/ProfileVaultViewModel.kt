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
        }
        return saved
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
