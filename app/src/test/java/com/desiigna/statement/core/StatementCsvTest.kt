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
}
