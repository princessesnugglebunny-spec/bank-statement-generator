package com.desiigna.statement.core.csv

import com.desiigna.statement.core.au.AuDate
import com.desiigna.statement.core.au.AuMoney
import java.time.LocalDate

data class ImportedTxn(
    val date: LocalDate,
    val particulars: String,
    val debitCents: Long,
    val creditCents: Long,
    val balanceCents: Long? = null,
    val refNo: String = "",
)

data class StatementImportResult(
    val txns: List<ImportedTxn> = emptyList(),
    val openingCents: Long? = null,
    val skipped: Int = 0,
    val errors: List<String> = emptyList(),
)

/**
 * AU statement CSV import handling the repo-documented bank quirks:
 * Debit/Credit vs Withdrawals/Deposits vs signed Amount columns,
 * blank-date carry-forward (NAB), Opening/Brought-forward rows, CR/DR balances.
 */
object AuStatementImportParser {
    fun parse(text: String, periodFrom: LocalDate? = null, periodTo: LocalDate? = null): StatementImportResult {
        val lines = text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        if (lines.isEmpty()) return StatementImportResult(errors = listOf("Empty file"))
        val header = splitCsv(lines.first()).map { it.lowercase().trim() }
        val hasHeader = header.any { it in HEADER_WORDS }
        return if (hasHeader) parseWithHeader(lines, header, periodFrom, periodTo)
        else StatementImportResult(errors = listOf("No recognisable header row (Date/Description/Amount expected)"))
    }

    private val HEADER_WORDS = setOf("date", "amount", "debit", "debits", "withdrawals", "withdrawal", "credit", "credits", "deposits", "deposit", "money out $", "money in $", "balance", "balance ($)", "description", "particulars", "transaction", "transaction description", "details", "narrative", "payee")

    private data class Columns(val date: Int, val desc: Int, val debit: Int, val credit: Int, val amount: Int, val balance: Int, val ref: Int)

    private fun columns(header: List<String>): Columns = Columns(
        date = header.indexOfFirst { it == "date" || it == "transaction date" },
        desc = header.indexOfFirst { it in DESC_WORDS } .takeIf { it >= 0 } ?: header.indexOfFirst { it == "payee" },
        debit = header.indexOfFirst { it in DEBIT_WORDS },
        credit = header.indexOfFirst { it in CREDIT_WORDS },
        amount = header.indexOfFirst { it == "amount" },
        balance = header.indexOfFirst { it == "balance" || it == "balance ($)" },
        ref = header.indexOfFirst { it == "reference" || it == "ref" || it == "refno" },
    )

    private val DESC_WORDS = setOf("description", "transaction description", "particulars", "transaction", "transaction details", "details", "narrative")
    private val DEBIT_WORDS = setOf("debit", "debits", "withdrawals", "withdrawal", "money out $", "money out", "debit amount")
    private val CREDIT_WORDS = setOf("credit", "credits", "deposits", "deposit", "money in $", "money in", "credit amount")

    private fun parseWithHeader(
        lines: List<String>,
        header: List<String>,
        periodFrom: LocalDate?,
        periodTo: LocalDate?,
    ): StatementImportResult {
        val cols = columns(header)
        val missingAmounts = cols.amount < 0 && cols.debit < 0 && cols.credit < 0
        if (cols.date < 0 || missingAmounts) {
            return StatementImportResult(errors = listOf("CSV needs a Date column and Amount or Debit/Credit columns"))
        }
        var lastDate: LocalDate? = null
        var opening: Long? = null
        var skipped = 0
        val errors = mutableListOf<String>()
        val txns = mutableListOf<ImportedTxn>()
        for (index in 1 until lines.size) {
            val parsed = parseRow(lines[index], cols, lastDate, periodFrom, periodTo)
            when (parsed) {
                is RowParse.Txn -> { lastDate = parsed.txn.date; txns += parsed.txn }
                is RowParse.Opening -> opening = parsed.cents
                is RowParse.Skip -> { skipped++; parsed.error?.let { errors += "Line ${index + 1}: $it" } }
            }
        }
        return StatementImportResult(txns, opening, skipped, errors)
    }

    private sealed class RowParse {
        data class Txn(val txn: ImportedTxn) : RowParse()
        data class Opening(val cents: Long) : RowParse()
        data class Skip(val error: String? = null) : RowParse()
    }

    private fun parseRow(
        line: String,
        cols: Columns,
        lastDate: LocalDate?,
        periodFrom: LocalDate?,
        periodTo: LocalDate?,
    ): RowParse {
        val cells = splitCsv(line)
        val desc = cleanDescription(cells.getOrElse(cols.desc) { "" })
        val balanceCents = if (cols.balance >= 0) cells.getOrElse(cols.balance) { "" }.let { AuMoney.parseCents(it) } else null
        val isOpening = desc.contains("opening balance", ignoreCase = true) || desc.contains("brought forward", ignoreCase = true)
        val dateCell = cells.getOrElse(cols.date) { "" }.trim()
        val date = if (dateCell.isEmpty()) lastDate else AuDate.parse(dateCell, periodFrom, periodTo)
        val amounts = rowAmounts(cells, cols)
        val error = when {
            date == null -> "bad date '$dateCell'"
            desc.isBlank() -> "missing description"
            amounts == null -> "bad amount"
            else -> null
        }
        val ref = if (cols.ref >= 0) cells.getOrElse(cols.ref) { "" }.trim() else ""
        val result = when {
            isOpening && balanceCents != null -> RowParse.Opening(balanceCents)
            isOpening -> RowParse.Skip("opening row without balance")
            error != null -> RowParse.Skip(error)
            else -> RowParse.Txn(ImportedTxn(date!!, desc, amounts!!.first, amounts.second, balanceCents, ref))
        }
        return result
    }

    private fun rowAmounts(cells: List<String>, cols: Columns): Pair<Long, Long>? {
        val debit = if (cols.debit >= 0) AuMoney.parseCents(cells.getOrElse(cols.debit) { "" }) else null
        val credit = if (cols.credit >= 0) AuMoney.parseCents(cells.getOrElse(cols.credit) { "" }) else null
        val signed = if (cols.amount >= 0) AuMoney.parseCents(cells.getOrElse(cols.amount) { "" }) else null
        return when {
            cols.amount >= 0 && signed != null -> if (signed >= 0) 0L to signed else (-signed) to 0L
            cols.debit >= 0 || cols.credit >= 0 -> kotlin.math.abs(debit ?: 0L) to kotlin.math.abs(credit ?: 0L)
            else -> null
        }
    }

    /** Removes NAB dotted leader lines and notice rows that are not transactions. */
    private fun cleanDescription(raw: String): String = raw
        .replace(Regex("""\.{3,}"""), " ")
        .replace(Regex("""\s+"""), " ")
        .trim()

    internal fun splitCsv(line: String): List<String> {
        val out = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' && inQuotes && line.getOrNull(i + 1) == '"' -> { current.append('"'); i++ }
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> { out += current.toString(); current.clear() }
                else -> current.append(ch)
            }
            i++
        }
        out += current.toString()
        return out
    }
}
