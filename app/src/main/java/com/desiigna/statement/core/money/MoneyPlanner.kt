package com.desiigna.statement.core.money

import com.desiigna.statement.core.au.AuMoney
import kotlin.math.max
import kotlin.math.roundToLong

data class SafeToSpendResult(
    val closingCents: Long,
    val upcomingBillsCents: Long,
    val bufferCents: Long,
    val daysLeft: Int,
    val safeTotalCents: Long,
    val safePerDayCents: Long,
) {
    val summary: String
        get() = "Safe to spend ${AuMoney.formatCents(safeTotalCents)} total" +
            (if (daysLeft > 0) " (${AuMoney.formatCents(safePerDayCents)}/day for $daysLeft days)" else "") +
            " after ${AuMoney.formatCents(upcomingBillsCents)} bills and ${AuMoney.formatCents(bufferCents)} buffer."
}

data class LeftoverSplit(
    val leftoverCents: Long,
    val needsCents: Long,
    val wantsCents: Long,
    val saveCents: Long,
) {
    val summary: String
        get() = "Leftover ${AuMoney.formatCents(leftoverCents)}: needs ${AuMoney.formatCents(needsCents)}, wants ${AuMoney.formatCents(wantsCents)}, save ${AuMoney.formatCents(saveCents)}."
}

/** Local, deterministic money-decision helpers. No advice, just the numbers. */
object MoneyPlanner {
    fun safeToSpend(closingCents: Long, upcomingBillsCents: Long, daysLeft: Int, bufferCents: Long = 0L): SafeToSpendResult {
        val safeDays = max(0, daysLeft)
        val reserve = upcomingBillsCents.coerceAtLeast(0L) + bufferCents.coerceAtLeast(0L)
        val safeTotal = closingCents - reserve
        val perDay = if (safeDays > 0) (safeTotal.toDouble() / safeDays).roundToLong() else safeTotal
        return SafeToSpendResult(closingCents, upcomingBillsCents.coerceAtLeast(0L), bufferCents.coerceAtLeast(0L), safeDays, safeTotal, perDay)
    }

    /** Splits leftover by whole-percent weights; rounding remainder goes to save. */
    fun splitLeftover(leftoverCents: Long, needsPct: Int = 50, wantsPct: Int = 30, savePct: Int = 20): LeftoverSplit {
        val totalPct = (needsPct + wantsPct + savePct).coerceAtLeast(1)
        val base = leftoverCents.coerceAtLeast(0L)
        val needs = (base * needsPct / totalPct)
        val wants = (base * wantsPct / totalPct)
        val save = base - needs - wants
        return LeftoverSplit(leftoverCents, needs, wants, save)
    }
}
