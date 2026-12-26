package com.desiigna.statement.core

import com.desiigna.statement.core.checks.SubscriptionDetector
import com.desiigna.statement.data.Transaction
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SubscriptionDetectorTest {
    private fun txn(particulars: String, debit: Double?): Transaction =
        Transaction(date = "01/06/2026", particulars = particulars, refNo = "R1", debit = debit, credit = null, balance = 0.0)

    @Test
    fun `normalizes au channel prefixes and card suffix`() {
        assertEquals("NETFLIX.COM", SubscriptionDetector.normalizeName("VISA DEBIT NETFLIX.COM CARD 4821"))
        assertEquals("TELSTRA CORP LTD BPAY", SubscriptionDetector.normalizeName("BPAY TELSTRA CORP LTD BPAY"))
        assertEquals("SPOTIFY PTY LTD", SubscriptionDetector.normalizeName("EFTPOS SPOTIFY PTY LTD"))
    }

    @Test
    fun `recurring charges need two debits`() {
        val txns = listOf(
            txn("DIRECT DEBIT-NETFLIX.COM", 22.99),
            txn("VISA DEBIT NETFLIX.COM CARD 4821", 22.99),
            txn("WOOLWORTHS 3321", 86.40),
        )
        val recurring = SubscriptionDetector.recurring(txns)
        assertEquals(1, recurring.size)
        assertEquals(2, recurring[0].count)
        assertEquals(4598L, recurring[0].totalCents)
        assertEquals(2299L, recurring[0].averageCents)
    }

    @Test
    fun `top spend aggregates by merchant`() {
        val txns = listOf(
            txn("WOOLWORTHS 3321", 86.40),
            txn("EFTPOS WOOLWORTHS 3321", 13.60),
            txn("COLES 0812", 50.00),
        )
        val top = SubscriptionDetector.topSpend(txns, limit = 5)
        assertEquals(2, top.size)
        assertEquals(10000L, top[0].totalCents)
        assertTrue(top[0].name.contains("WOOLWORTHS"))
    }
}
