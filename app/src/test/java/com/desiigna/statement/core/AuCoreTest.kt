package com.desiigna.statement.core

import com.desiigna.statement.core.au.AuAbn
import com.desiigna.statement.core.au.AuBsb
import com.desiigna.statement.core.au.AuDate
import com.desiigna.statement.core.au.AuMoney
import com.desiigna.statement.core.checks.BalanceReconciler
import com.desiigna.statement.core.checks.ReconTxn
import com.desiigna.statement.data.AuStatementLayout
import com.desiigna.statement.data.findTemplate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate

class AuCoreTest {
    @Test
    fun `bsb format validate decode`() {
        assertEquals("062-000", AuBsb.format("062000"))
        assertEquals("062-000", AuBsb.format(" 062 000 "))
        assertTrue(AuBsb.validate("062-000"))
        assertFalse(AuBsb.validate("62"))
        assertNull(AuBsb.format("62"))
        val parts = AuBsb.decode("062-000")
        assertEquals("06", parts?.bankCode)
        assertEquals("2", parts?.stateCode)
        assertEquals("000", parts?.branchCode)
        assertEquals("CommBank", parts?.bankHint)
        assertEquals("ANZ", AuBsb.decode("012-345")?.bankHint)
    }

    @Test
    fun `abn checksum and format`() {
        assertTrue(AuAbn.isValid("53 005 856 163"))
        assertFalse(AuAbn.isValid("53 005 856 164"))
        assertFalse(AuAbn.isValid("123"))
        assertEquals("53 005 856 163", AuAbn.format("53005856163"))
    }

    @Test
    fun `money parse and format cents`() {
        assertEquals(642015L, AuMoney.parseCents("$6,420.15 CR"))
        assertEquals(-123456L, AuMoney.parseCents("1,234.56 DR"))
        assertEquals(-3000L, AuMoney.parseCents("($30.00)"))
        assertEquals(118000L, AuMoney.parseCents("1180.00"))
        assertNull(AuMoney.parseCents(""))
        assertNull(AuMoney.parseCents("abc"))
        assertEquals("-$1,234.56", AuMoney.formatCents(-123456L))
        assertEquals("$0.05", AuMoney.formatCents(5L))
        assertEquals(4250L, AuMoney.toCents(42.50))
    }

    @Test
    fun `au date parsing including cross-year period`() {
        assertEquals(LocalDate.of(2025,11,3), AuDate.parse("03/11/2025"))
        assertEquals(LocalDate.of(2025,8,1), AuDate.parse("01/08/25"))
        assertEquals(LocalDate.of(2025,9,1), AuDate.parse("01 Sep 2025"))
        val from = LocalDate.of(2025,11,1)
        val to = LocalDate.of(2026,1,31)
        assertEquals(LocalDate.of(2025,11,3), AuDate.parse("3 Nov", from, to))
        assertEquals(LocalDate.of(2026,1,1), AuDate.parse("01 Jan", from, to))
        assertEquals(LocalDate.of(2025,11,3), AuDate.parse("03 NOV 25"))
        assertNull(AuDate.parse("32/01/2025"))
        assertEquals("03/11/2025", AuDate.format(LocalDate.of(2025,11,3)))
    }

    @Test
    fun `reconciler walks running balance to the cent`() {
        val txns = listOf(
            ReconTxn(debitCents = 0, creditCents = 880000, balanceCents = 1811427),
            ReconTxn(debitCents = 4250, creditCents = 0, balanceCents = 1807177),
        )
        val ok = BalanceReconciler.reconcile(931427, txns)
        assertTrue(ok.ok)
        assertEquals(1807177L, ok.closingCents)

        val broken = listOf(txns[0], ReconTxn(debitCents = 4250, creditCents = 0, balanceCents = 999999))
        val result = BalanceReconciler.reconcile(931427, broken)
        assertFalse(result.ok)
        assertEquals(1, result.firstMismatchIndex)
        assertEquals(1807177L, result.expectedCents)
        assertEquals(999999L, result.actualCents)
    }

    @Test
    fun `big four templates carry repo layout families`() {
        assertEquals(AuStatementLayout.COMMBANK, findTemplate("cba").layoutFamily)
        assertEquals("Debit", findTemplate("cba").layoutFamily.debitLabel)
        assertEquals("Withdrawals ($)", findTemplate("anz").layoutFamily.debitLabel)
        assertEquals("Transaction Details", findTemplate("anz").layoutFamily.descriptionLabel)
        assertEquals("Transaction", findTemplate("cba").layoutFamily.descriptionLabel)
        assertEquals("Particulars", findTemplate("nab").layoutFamily.descriptionLabel)
        assertEquals("Transaction Description", findTemplate("westpac").layoutFamily.descriptionLabel)
        assertEquals(" CR", findTemplate("cba").layoutFamily.balanceSuffix(100.0))
        assertEquals(" Dr", findTemplate("nab").layoutFamily.balanceSuffix(-5.0))
        assertEquals("", findTemplate("anz").layoutFamily.balanceSuffix(100.0))
        assertEquals("Brought forward", findTemplate("nab").layoutFamily.openingLabel)
        assertEquals("Credits", findTemplate("nab").layoutFamily.creditLabel)
        assertEquals("Opening Balance", findTemplate("westpac").layoutFamily.openingLabel)
        assertEquals(AuStatementLayout.ING, findTemplate("ing").layoutFamily)
        assertEquals("Money out $", findTemplate("ing").layoutFamily.debitLabel)
        assertEquals("Details", findTemplate("ing").layoutFamily.descriptionLabel)
        assertEquals(AuStatementLayout.MACQUARIE, findTemplate("macquarie").layoutFamily)
        assertEquals("DD MMM YYYY", findTemplate("macquarie").layoutFamily.dateStyleLabel)
        assertEquals(AuStatementLayout.GENERIC, findTemplate("boq").layoutFamily)
    }
}
