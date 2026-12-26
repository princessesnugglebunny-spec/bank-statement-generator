package com.desiigna.statement.core.checks

import com.desiigna.statement.core.au.AuMoney
import com.desiigna.statement.data.Statement

data class ReconTxn(val debitCents: Long, val creditCents: Long, val balanceCents: Long)

data class ReconResult(
    val ok: Boolean,
    val firstMismatchIndex: Int = -1,
    val expectedCents: Long = 0,
    val actualCents: Long = 0,
    val closingCents: Long = 0,
    val closingMatches: Boolean = true,
)

/**
 * Exact cents reconciliation (xero/myob repo rule):
 * opening + credits − debits = closing, walked row by row.
 * The first mismatch pinpoints the misread row.
 */
object BalanceReconciler {
    fun reconcile(openingCents: Long, txns: List<ReconTxn>): ReconResult {
        var running = openingCents
        var firstMismatch = -1
        var expectedAtMismatch = 0L
        var actualAtMismatch = 0L
        txns.forEachIndexed { index, txn ->
            running += txn.creditCents - txn.debitCents
            if (txn.balanceCents != running && firstMismatch == -1) {
                firstMismatch = index
                expectedAtMismatch = running
                actualAtMismatch = txn.balanceCents
            }
            running = txn.balanceCents
        }
        val closing = txns.lastOrNull()?.balanceCents ?: openingCents
        val ok = firstMismatch == -1
        return ReconResult(
            ok = ok,
            firstMismatchIndex = firstMismatch,
            expectedCents = expectedAtMismatch,
            actualCents = actualAtMismatch,
            closingCents = closing,
            closingMatches = ok,
        )
    }

    fun reconcileStatement(statement: Statement): ReconResult {
        val txns = statement.transactions.map { txn ->
            ReconTxn(
                debitCents = txn.debit?.let { AuMoney.toCents(it) } ?: 0L,
                creditCents = txn.credit?.let { AuMoney.toCents(it) } ?: 0L,
                balanceCents = AuMoney.toCents(txn.balance),
            )
        }
        val result = reconcile(AuMoney.toCents(statement.details.openingBalance), txns)
        val closingOk = result.closingCents == AuMoney.toCents(statement.closingBalance)
        return result.copy(ok = result.ok && closingOk, closingMatches = closingOk)
    }
}
