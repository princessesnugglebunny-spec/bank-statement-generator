package com.desiigna.statement.core.csv

import com.desiigna.statement.core.au.AuDate
import com.desiigna.statement.core.au.AuMoney
import com.desiigna.statement.data.AccountDetails
import com.desiigna.statement.data.Statement
import com.desiigna.statement.data.Transaction

/** Builds a previewable [Statement] from parsed AU CSV rows, computing balances when absent. */
object ImportStatementBuilder {
    fun build(result: StatementImportResult, baseDetails: AccountDetails): Statement {
        val openingCents = result.openingCents ?: AuMoney.toCents(baseDetails.openingBalance)
        var running = openingCents
        var totalDebit = 0L
        var totalCredit = 0L
        val txns = result.txns.map { row ->
            running += row.creditCents - row.debitCents
            val balance = row.balanceCents ?: running
            running = balance
            totalDebit += row.debitCents
            totalCredit += row.creditCents
            Transaction(
                date = AuDate.format(row.date),
                particulars = row.particulars,
                refNo = row.refNo,
                debit = if (row.debitCents > 0) AuMoney.fromCents(row.debitCents) else null,
                credit = if (row.creditCents > 0) AuMoney.fromCents(row.creditCents) else null,
                balance = AuMoney.fromCents(balance),
            )
        }
        val firstDate = result.txns.firstOrNull()?.date
        val lastDate = result.txns.lastOrNull()?.date
        val details = baseDetails.copy(
            openingBalance = AuMoney.fromCents(openingCents),
            fromDate = firstDate?.let { AuDate.format(it) } ?: baseDetails.fromDate,
            toDate = lastDate?.let { AuDate.format(it) } ?: baseDetails.toDate,
        )
        return Statement(
            details = details,
            transactions = txns,
            closingBalance = AuMoney.fromCents(running),
            totalDebit = AuMoney.fromCents(totalDebit),
            totalCredit = AuMoney.fromCents(totalCredit),
        )
    }
}
