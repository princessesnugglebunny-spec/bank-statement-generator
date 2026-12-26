package com.desiigna.statement.core

import com.desiigna.statement.core.csv.AuStatementImportParser
import com.desiigna.statement.core.csv.ImportStatementBuilder
import com.desiigna.statement.core.csv.StatementCsvExporter
import com.desiigna.statement.core.csv.StatementExportFormat
import com.desiigna.statement.data.AccountDetails
import com.desiigna.statement.data.Statement
import com.desiigna.statement.data.Transaction
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate

class StatementCsvTest {
    private fun fixture(): Statement {
        val txns = listOf(
            Transaction("03/11/2025", "WOOLWORTHS 3321 PENRITH", "REF1", 86.40, null, 1000.00),
            Transaction("04/11/2025", "ACME, PTY LTD PAYMENT", "REF2", null, 2450.00, 3450.00),
        )
        return Statement(AccountDetails.initial().copy(openingBalance = 1086.40), txns, 3450.00, 86.40, 2450.00)
    }

    @Test
    fun `xero export uses signed amount and quotes commas`() {
        val out = StatementCsvExporter.export(fixture(), StatementExportFormat.XERO)
        val lines = out.lines()
        assertEquals("Date,Amount,Payee,Description,Reference", lines[0])
        assertTrue(lines[1].startsWith("03/11/2025,-86.40,"))
        assertTrue(lines[2].contains("\"ACME, PTY LTD PAYMENT\""))
        assertTrue(lines[2].startsWith("04/11/2025,2450.00,"))
    }

    @Test
    fun `myob generic and qif exports`() {
        val myob = StatementCsvExporter.export(fixture(), StatementExportFormat.MYOB_CSV)
        assertEquals("Date,Description,Debit,Credit", myob.lines()[0])
        assertTrue(myob.lines()[1].contains(",86.40,"))
        val generic = StatementCsvExporter.export(fixture(), StatementExportFormat.GENERIC_CSV)
        assertEquals("Date,Description,Debit,Credit,Balance", generic.lines()[0])
        assertTrue(generic.lines()[1].endsWith(",1000.00"))
        val qif = StatementCsvExporter.export(fixture(), StatementExportFormat.QIF)
        assertTrue(qif.startsWith("!Type:Bank\n"))
        assertTrue(qif.contains("T-86.40\n"))
        assertTrue(qif.contains("^\n"))
    }

    @Test
    fun `import nab-style csv carries blank dates and opening row`() {
        val csv = "Date,Particulars,Debits,Credits,Balance\n" +
            "01 Sep 2025,Brought forward,,,#9,314.27 Cr#\n" +
            "01 Sep 2025,Online Transfer From Northwind,,8800.00,#18,114.27 Cr#\n" +
            ",EFTPOS Purchase Guzman,42.50,,#18,071.77 Cr#\n" +
            "02 Sep 2025,Direct Debit Adobe,65.00,,#18,006.77 Cr#\n"
        val quoted = csv.replace('#', '"')
        val result = AuStatementImportParser.parse(quoted, LocalDate.of(2025, 9, 1), LocalDate.of(2025, 9, 30))
        assertEquals(931427L, result.openingCents)
        assertEquals(3, result.txns.size)
        assertEquals(LocalDate.of(2025, 9, 1), result.txns[1].date)
        assertEquals(880000L, result.txns[0].creditCents)
        assertEquals(4250L, result.txns[1].debitCents)
        assertEquals(LocalDate.of(2025, 9, 2), result.txns.last().date)
    }

    @Test
    fun `import xero signed amounts and build statement`() {
        val csv = "Date,Amount,Payee,Description,Reference\n" +
            "03/11/2025,-86.40,WOOLWORTHS,WOOLWORTHS 3321 PENRITH,\n" +
            "04/11/2025,2450.00,HARBOUR STRATA,Direct Credit HARBOUR STRATA,\n"
        val result = AuStatementImportParser.parse(csv, LocalDate.of(2025, 11, 1), LocalDate.of(2025, 11, 30))
        assertEquals(2, result.txns.size)
        assertEquals(8640L, result.txns[0].debitCents)
        assertEquals(245000L, result.txns[1].creditCents)
        val statement = ImportStatementBuilder.build(result, AccountDetails.initial())
        assertEquals(245000L - 8640L, Math.round(statement.closingBalance * 100))
        assertEquals(8640L, Math.round(statement.totalDebit * 100))
    }

    @Test
    fun `import normalises negative debit column values`() {
        val csv = "Date,Description,Debit,Credit,Balance\n" +
            "03/03/2026,Eftpos Purchase,-86.45,,3770.75\n" +
            "05/03/2026,Salary,,2450.00,6220.75\n"
        val result = AuStatementImportParser.parse(csv, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31))
        assertEquals(8645L, result.txns[0].debitCents)
        assertEquals(0L, result.txns[0].creditCents)
        assertEquals(245000L, result.txns[1].creditCents)
    }

    @Test
    fun `import commbank signed-amount csv`() {
        val csv = """Date,Amount,Description,Balance
03/11/2025,-86.40,WOOLWORTHS 3321 PENRITH,1000.00
04/11/2025,2450.00,ACME PTY LTD PAYMENT,3450.00"""
        val result = AuStatementImportParser.parse(csv, LocalDate.of(2025, 11, 1), LocalDate.of(2025, 11, 30))
        assertEquals(2, result.txns.size)
        assertEquals(8640L, result.txns[0].debitCents)
        assertEquals(0L, result.txns[0].creditCents)
        assertEquals(245000L, result.txns[1].creditCents)
        assertEquals(345000L, result.txns[1].balanceCents)
    }

    @Test
    fun `import anz signed-amount no-balance csv`() {
        val csv = """Date,Amount,Description
01/08/25,-42.50,EFTPOS GUMAN Y GOMEZ
02/08/25,1200.00,SALARY ACME"""
        val result = AuStatementImportParser.parse(csv, LocalDate.of(2025, 8, 1), LocalDate.of(2025, 8, 31))
        assertEquals(2, result.txns.size)
        assertEquals(LocalDate.of(2025, 8, 1), result.txns[0].date)
        assertEquals(4250L, result.txns[0].debitCents)
        assertEquals(120000L, result.txns[1].creditCents)
        assertEquals(null, result.txns[0].balanceCents)
    }

    @Test
    fun `import westpac debit-credit csv`() {
        val csv = """Date,Description,Debit,Credit,Balance
03/11/2025,WOOLWORTHS 3321,86.40,,1000.00
04/11/2025,ACME PTY LTD,,2450.00,3450.00"""
        val result = AuStatementImportParser.parse(csv, LocalDate.of(2025, 11, 1), LocalDate.of(2025, 11, 30))
        assertEquals(2, result.txns.size)
        assertEquals(8640L, result.txns[0].debitCents)
        assertEquals(0L, result.txns[0].creditCents)
        assertEquals(245000L, result.txns[1].creditCents)
    }

    @Test
    fun `import ing money-out-in csv`() {
        val csv = """Date,Description,Money out $,Money in $,Balance ($)
03/11/2025,WOOLWORTHS 3321,86.40,,1000.00
04/11/2025,ACME PTY LTD,,2450.00,3450.00"""
        val result = AuStatementImportParser.parse(csv, LocalDate.of(2025, 11, 1), LocalDate.of(2025, 11, 30))
        assertEquals(2, result.txns.size)
        assertEquals(8640L, result.txns[0].debitCents)
        assertEquals(245000L, result.txns[1].creditCents)
        assertEquals(100000L, result.txns[0].balanceCents)
    }

    @Test
    fun `import macquarie details debit-credit csv`() {
        val csv = """Transaction Date,Details,Debit Amount,Credit Amount,Balance
03/11/2025,WOOLWORTHS 3321,86.40,,1000.00
04/11/2025,ACME PTY LTD,,2450.00,3450.00"""
        val result = AuStatementImportParser.parse(csv, LocalDate.of(2025, 11, 1), LocalDate.of(2025, 11, 30))
        assertEquals(2, result.txns.size)
        assertEquals(8640L, result.txns[0].debitCents)
        assertEquals(245000L, result.txns[1].creditCents)
    }

    @Test
    fun `import checker reports reconciled result`() {
        val csv = """Date,Description,Debit,Credit,Balance
03/11/2025,WOOLWORTHS 3321,86.40,,1000.00
04/11/2025,ACME PTY LTD,,2450.00,3450.00"""
        val report = com.desiigna.statement.core.csv.ImportChecker.check(
            raw = csv,
            baseDetails = AccountDetails.initial().copy(openingBalance = 1086.40),
            periodFrom = LocalDate.of(2025, 11, 1),
            periodTo = LocalDate.of(2025, 11, 30),
        )
        assertEquals(2, report.importedCount)
        assertEquals(true, report.reconciled)
        assertTrue(report.statement != null)
        assertTrue(report.summary.contains("reconcile"))
    }
}
