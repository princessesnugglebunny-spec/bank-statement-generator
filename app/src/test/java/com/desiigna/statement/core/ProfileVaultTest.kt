package com.desiigna.statement.core

import com.desiigna.statement.data.AccountDetails
import com.desiigna.statement.data.ProfileFillMapper
import com.desiigna.statement.data.ProfileVault
import com.desiigna.statement.data.ProfileVaultValidator
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ProfileVaultTest {
    private val vault = ProfileVault(
        personName = "Ana Nguyen",
        email = "ana@example.com",
        phone = "04 0000 0000",
        addressLine1 = "12 King St",
        suburb = "Surry Hills",
        state = "NSW",
        postcode = "2010",
        employer = "Acme Pty Ltd",
        abn = "53 005 856 163",
    )

    @Test
    fun `vault json round trips`() {
        val restored = ProfileVault.fromJson(vault.toJson())
        assertEquals(vault.personName, restored.personName)
        assertEquals(vault.postcode, restored.postcode)
        assertEquals(vault.abn, restored.abn)
    }

    @Test
    fun `validator accepts clean vault and flags bad fields`() {
        assertTrue(ProfileVaultValidator.validate(vault).isEmpty())
        val bad = vault.copy(postcode = "201", abn = "53 005 856 164", email = "nope")
        val errors = ProfileVaultValidator.validate(bad)
        assertEquals(3, errors.size)
    }

    @Test
    fun `fill applies valid fields to account details`() {
        val filled = ProfileFillMapper.applyToAccountDetails(vault, AccountDetails.initial())
        assertEquals("Ana Nguyen", filled.accountHolder)
        assertEquals("ana@example.com", filled.customerEmail)
        assertEquals("Surry Hills", filled.city)
        assertEquals("2010", filled.postcode)
        assertEquals("12 King St", filled.addressLine1)
    }

    @Test
    fun `fill skips blank and invalid postcode`() {
        val sparse = ProfileVault(personName = "Bo", postcode = "99")
        val base = AccountDetails.initial().copy(city = "Sydney", postcode = "2000")
        val filled = ProfileFillMapper.applyToAccountDetails(sparse, base)
        assertEquals("Bo", filled.accountHolder)
        assertEquals("Sydney", filled.city)
        assertEquals("2000", filled.postcode)
    }

    @Test
    fun `fill skips invalid abn for income paperwork`() {
        val badAbn = vault.copy(abn = "53 005 856 164")
        val income = com.desiigna.statement.data.IncomeSummary(payerAbn = "11 222 333 444")
        val filled = ProfileFillMapper.applyToIncome(badAbn, income)
        assertEquals("Ana Nguyen", filled.personName)
        assertEquals("Acme Pty Ltd", filled.payerName)
        assertEquals("11 222 333 444", filled.payerAbn)
    }
}
