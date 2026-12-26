package com.desiigna.statement.core.csv

import com.desiigna.statement.core.au.AuMoney
import com.desiigna.statement.core.checks.SubscriptionDetector
import com.desiigna.statement.data.Statement
import com.desiigna.statement.data.Transaction

enum class StatementExportFormat(val extension: String, val label: String) {
    XERO("csv", "Xero CSV"),
    MYOB_CSV("csv", "MYOB CSV"),
    GENERIC_CSV("csv", "CSV"),
    QIF("qif", "QIF"),
}

/**
 * AU statement interchange exporters (from au-bank-statement-to-xero-myob specs):
 * Xero signed Amount, MYOB accountant CSV, generic ledger CSV, and basic QIF.
 * Dates are dd/MM/yyyy; amounts are exact cents rendered without $ signs.
 */
object StatementCsvExporter {
    fun export(statement: Statement, format: StatementExportFormat): String {
        val body = when (format) {
            StatementExportFormat.XERO -> exportXero(statement.transactions)
            StatementExportFormat.MYOB_CSV -> exportDebitCredit(statement.transactions)
            StatementExportFormat.GENERIC_CSV -> exportGeneric(statement)
            StatementExportFormat.QIF -> exportQif(statement.transactions)
        }
        return body
    }

    private fun exportXero(txns: List<Transaction>): String {
        val lines = mutableListOf("Date,Amount,Payee,Description,Reference")
        txns.forEach { txn ->
            lines += listOf(
                txn.date,
                signedAmount(txn),
                SubscriptionDetector.normalizeName(txn.particulars),
                txn.particulars,
                txn.refNo,
            ).joinCsv()
        }
        return lines.joinToString("\n")
    }

    private fun exportDebitCredit(txns: List<Transaction>): String {
        val lines = mutableListOf("Date,Description,Debit,Credit")
        txns.forEach { txn ->
            lines += listOf(
                txn.date,
                txn.particulars,
                txn.debit?.let { cents(it) }.orEmpty(),
                txn.credit?.let { cents(it) }.orEmpty(),
            ).joinCsv()
        }
        return lines.joinToString("\n")
    }

    private fun exportGeneric(statement: Statement): String {
        val lines = mutableListOf("Date,Description,Debit,Credit,Balance")
        statement.transactions.forEach { txn ->
            lines += listOf(
                txn.date,
                txn.particulars,
                txn.debit?.let { cents(it) }.orEmpty(),
                txn.credit?.let { cents(it) }.orEmpty(),
                cents(txn.balance),
            ).joinCsv()
        }
        return lines.joinToString("\n")
    }

    private fun exportQif(txns: List<Transaction>): String {
        val out = StringBuilder("!Type:Bank\n")
        txns.forEach { txn ->
            out.append("D${txn.date}\n")
            out.append("T${signedAmount(txn)}\n")
            out.append("P${SubscriptionDetector.normalizeName(txn.particulars)}\n")
            out.append("M${txn.particulars}\n")
            out.append("R${txn.refNo}\n")
            out.append("^\n")
        }
        return out.toString()
    }

    private fun signedAmount(txn: Transaction): String {
        val signed = (txn.credit ?: 0.0) - (txn.debit ?: 0.0)
        return cents(signed)
    }

    private fun cents(amount: Double): String {
        val value = AuMoney.toCents(amount)
        val sign = if (value < 0) "-" else ""
        val magnitude = kotlin.math.abs(value)
        return "$sign${magnitude / 100}.${(magnitude % 100).toString().padStart(2, '0')}"
    }

    private fun List<String>.joinCsv(): String = joinToString(",") { field ->
        if (field.contains(',') || field.contains('"') || field.contains('\n')) {
            "\"${field.replace("\"", "\"\"")}\""
        } else {
            field
        }
    }
}
