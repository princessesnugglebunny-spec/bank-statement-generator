package com.desiigna.statement.core.csv

import com.desiigna.statement.core.au.AuMoney
import com.desiigna.statement.core.checks.BalanceReconciler
import com.desiigna.statement.data.AccountDetails
import com.desiigna.statement.data.Statement
import java.time.LocalDate

data class ImportCheckReport(
    val statement: Statement?,
    val importedCount: Int,
    val skipped: Int,
    val reconciled: Boolean?,
    val mismatchRow: Int,
    val expectedCents: Long,
    val actualCents: Long,
    val errors: List<String>,
) {
    val summary: String
        get() = buildString {
            if (statement == null) {
                append("Import failed: ${errors.firstOrNull() ?: "no transactions found"}")
                return@buildString
            }
            append("Imported $importedCount transaction(s)")
            if (skipped > 0) append(" ($skipped row(s) skipped)")
            when (reconciled) {
                true -> append(". Balances reconcile to the cent.")
                false -> append(". Balance check: row $mismatchRow expected ${AuMoney.formatCents(expectedCents)}, shows ${AuMoney.formatCents(actualCents)}.")
                null -> append(".")
            }
            if (errors.isNotEmpty()) append(" Issues: ${errors.take(2).joinToString("; ")}")
        }
}

/** Parse → build → reconcile in one check, so the UI reports exactly what was imported. */
object ImportChecker {
    fun check(
        raw: String,
        baseDetails: AccountDetails,
        periodFrom: LocalDate? = null,
        periodTo: LocalDate? = null,
    ): ImportCheckReport {
        val result = AuStatementImportParser.parse(raw, periodFrom, periodTo)
        val statement = if (result.txns.isEmpty()) null else ImportStatementBuilder.build(result, baseDetails)
        val recon = statement?.let { BalanceReconciler.reconcileStatement(it) }
        return ImportCheckReport(
            statement = statement,
            importedCount = result.txns.size,
            skipped = result.skipped,
            reconciled = recon?.ok,
            mismatchRow = (recon?.firstMismatchIndex ?: -1) + 1,
            expectedCents = recon?.expectedCents ?: 0L,
            actualCents = recon?.actualCents ?: 0L,
            errors = result.errors,
        )
    }
}
