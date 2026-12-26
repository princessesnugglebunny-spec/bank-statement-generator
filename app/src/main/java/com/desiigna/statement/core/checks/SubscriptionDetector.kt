package com.desiigna.statement.core.checks

import com.desiigna.statement.core.au.AuMoney
import com.desiigna.statement.data.Transaction

data class RecurringCharge(
    val name: String,
    val count: Int,
    val totalCents: Long,
    val averageCents: Long,
    val lastDate: String,
)

data class MerchantSpend(
    val name: String,
    val totalCents: Long,
    val count: Int,
)

/**
 * Local transaction analysis for the Today dashboard: recurring charges
 * (same merchant debited 2+ times) and top spend merchants.
 * Names are normalised by stripping AU channel prefixes and card suffixes.
 */
object SubscriptionDetector {
    private val PREFIXES = listOf(
        "DIRECT DEBIT-", "DIRECT DEBIT ", "EFTPOS ", "VISA DEBIT ", "OSKO CR-", "OSKO ",
        "BPAY-", "BPAY ", "DEBITCARD", "TRANSFER ",
    )
    private val CARD_SUFFIX = Regex("""\s+CARD\s+\d{3,4}\s*$""")

    fun normalizeName(particulars: String): String {
        var name = particulars.uppercase().trim()
        PREFIXES.forEach { prefix ->
            if (name.startsWith(prefix)) name = name.removePrefix(prefix)
        }
        name = CARD_SUFFIX.replace(name, "")
        return name.replace(Regex("\\s+"), " ").trim()
    }

    fun recurring(txns: List<Transaction>): List<RecurringCharge> {
        val debits = txns.filter { it.debit != null }
        val grouped = debits.groupBy { normalizeName(it.particulars) }
        return grouped.entries.mapNotNull { (name, rows) ->
            if (rows.size >= 2 && name.isNotBlank()) {
                val total = rows.sumOf { AuMoney.toCents(it.debit ?: 0.0) }
                RecurringCharge(
                    name = name,
                    count = rows.size,
                    totalCents = total,
                    averageCents = if (rows.isEmpty()) 0 else total / rows.size,
                    lastDate = rows.last().date,
                )
            } else {
                null
            }
        }.sortedByDescending { it.totalCents }
    }

    fun topSpend(txns: List<Transaction>, limit: Int = 5): List<MerchantSpend> {
        val debits = txns.filter { it.debit != null }
        val grouped = debits.groupBy { normalizeName(it.particulars) }
        return grouped.entries.map { (name, rows) ->
            MerchantSpend(
                name = name,
                totalCents = rows.sumOf { AuMoney.toCents(it.debit ?: 0.0) },
                count = rows.size,
            )
        }.sortedByDescending { it.totalCents }.take(limit)
    }
}
