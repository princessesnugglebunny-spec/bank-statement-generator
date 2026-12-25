package com.desiigna.statement.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StatementGeneratorTest {

    private val baseDetails = AccountDetails(
        bankTemplateId = "cba",
        accountHolder = "Test User",
        accountNumber = "123456",
        bsb = "062-000", // BSB
        branch = "Sydney City",
        city = "Sydney",
        state = "NSW",
        customerId = "C123456789",
        addressLine1 = "1 George St",
        addressLine2 = "Sydney NSW 2000",
        postcode = "2000",
        fromDate = "01/06/2024",
        toDate = "30/06/2024",
        openingBalance = 5000.0,
    )

    @Test
    fun `running balance is correctly maintained`() {
        val statement = StatementGenerator.generate(baseDetails)
        var expected = baseDetails.openingBalance
        for (txn in statement.transactions) {
            txn.debit?.let { expected -= it }
            txn.credit?.let { expected += it }
            assertEquals(expected, txn.balance, 0.01, "Balance mismatch at ${txn.date}")
        }
        assertEquals(expected, statement.closingBalance, 0.01)
    }

    @Test
    fun `totals equal sum of debits and credits`() {
        val statement = StatementGenerator.generate(baseDetails)
        var totalDebit = 0.0
        var totalCredit = 0.0
        for (txn in statement.transactions) {
            txn.debit?.let { totalDebit += it }
            txn.credit?.let { totalCredit += it }
        }
        assertEquals(totalDebit, statement.totalDebit, 0.01)
        assertEquals(totalCredit, statement.totalCredit, 0.01)
    }

    @Test
    fun `all transaction dates are within statement period`() {
        val statement = StatementGenerator.generate(baseDetails)
        for (txn in statement.transactions) {
            assertTrue(
                txn.date >= baseDetails.fromDate && txn.date <= baseDetails.toDate,
                "Date ${txn.date} outside period",
            )
        }
    }

    @Test
    fun `balance never goes negative`() {
        val statement = StatementGenerator.generate(baseDetails.copy(openingBalance = 0.0))
        for (txn in statement.transactions) {
            assertTrue(txn.balance >= -50.0, "Balance below overdraft at ${txn.date}: ${txn.balance}")
        }
    }

    @Test
    fun `randomize fills blank fields with plausible AU data`() {
        val blank = AccountDetails.initial()
        val randomized = StatementGenerator.randomize(blank)
        assertTrue(randomized.accountHolder.isNotBlank())
        assertTrue(randomized.accountNumber.isNotBlank())
        assertTrue(randomized.bsb.isNotBlank())
        assertTrue(randomized.bsb.matches(Regex("^\\d{3}-\\d{3}$")), "Bad BSB: ${randomized.bsb}")
        assertTrue(randomized.branch.isNotBlank())
        assertTrue(randomized.city.isNotBlank())
        assertTrue(randomized.state.isNotBlank())
        assertTrue(randomized.customerId.isNotBlank())
        assertTrue(randomized.addressLine1.isNotBlank())
        assertTrue(randomized.addressLine2.isNotBlank())
        assertTrue(randomized.postcode.isNotBlank())
    }

    @Test
    fun `randomize preserves user-supplied fields`() {
        val custom = baseDetails.copy(
            accountHolder = "Custom Name",
            accountNumber = "987654321",
            bsb = "082-000",
        )
        val randomized = StatementGenerator.randomize(custom)
        assertEquals("Custom Name", randomized.accountHolder)
        assertEquals("987654321", randomized.accountNumber)
        assertEquals("082-000", randomized.bsb)
    }

    @Test
    fun `generateFromMonthlyIncome produces salary and scaled spend`() {
        val statement = StatementGenerator.generateFromMonthlyIncome(8000.0, "cba")

        // Should have at least one salary credit
        assertTrue(statement.transactions.any { it.credit != null && it.particulars.contains("SALARY") })

        // Closing balance should be roughly consistent
        var expected = statement.details.openingBalance
        for (txn in statement.transactions) {
            txn.debit?.let { expected -= it }
            txn.credit?.let { expected += it }
        }
        assertEquals(expected, statement.closingBalance, 0.01)

        // Total credit should be approximately the monthly income
        assertTrue(statement.totalCredit >= 7000.0 && statement.totalCredit <= 9000.0)
    }

    @Test
    fun `higher income unlocks premium merchants`() {
        val low = StatementGenerator.generateFromMonthlyIncome(3000.0, "cba")
        val premium = StatementGenerator.generateFromMonthlyIncome(20000.0, "cba")

        val lowMerchants = low.transactions.map { it.particulars }.toSet()
        val premiumMerchants = premium.transactions.map { it.particulars }.toSet()

        // Premium statement should contain at least some premium-only merchants
        val premiumOnly = MerchantsAU.Premium.toSet() -
            MerchantsAU.Low.toSet() - MerchantsAU.Medium.toSet() - MerchantsAU.High.toSet()
        assertTrue(premiumMerchants.intersect(premiumOnly).isNotEmpty(),
            "Premium income should show premium merchants: ${premiumMerchants}")

        // Low income should not show premium-only merchants
        assertTrue(lowMerchants.intersect(premiumOnly).isEmpty(),
            "Low income should not show premium merchants")
    }

    @Test
    fun `deterministic generation is stable for same inputs`() {
        val opts = StatementGenerator.GenerationOptions(deterministic = true, seed = 12345L)
        val a = StatementGenerator.generate(baseDetails, options = opts)
        val b = StatementGenerator.generate(baseDetails, options = opts)
        assertEquals(a.transactions.size, b.transactions.size)
        assertEquals(a.closingBalance, b.closingBalance, 0.01)
        assertEquals(a.totalDebit, b.totalDebit, 0.01)
        assertEquals(a.totalCredit, b.totalCredit, 0.01)
        assertEquals(
            a.transactions.map { it.date + it.particulars + (it.debit ?: 0.0) + (it.credit ?: 0.0) + it.balance },
            b.transactions.map { it.date + it.particulars + (it.debit ?: 0.0) + (it.credit ?: 0.0) + it.balance },
        )
    }

    @Test
    fun `magic income generation is deterministic with options`() {
        val opts = StatementGenerator.GenerationOptions(deterministic = true, seed = 99L, density = 1.1, payCadenceDays = 14)
        val a = StatementGenerator.generateFromMonthlyIncome(8000.0, "cba", options = opts)
        val b = StatementGenerator.generateFromMonthlyIncome(8000.0, "cba", options = opts)
        assertEquals(a.totalCredit, b.totalCredit, 0.01)
        assertEquals(a.totalDebit, b.totalDebit, 0.01)
        assertEquals(a.transactions.size, b.transactions.size)
        assertEquals(a.transactions.first().date, b.transactions.first().date)
    }
}
