package com.desiigna.statement.core.au

import kotlin.math.roundToLong

/** Exact integer-cents money for AU amounts. New code uses cents; Double only at legacy boundaries. */
object AuMoney {
    fun toCents(amount: Double): Long = (amount * 100.0).roundToLong()

    fun fromCents(cents: Long): Double = cents / 100.0

    fun formatCents(cents: Long): String {
        val negative = cents < 0
        val abs = kotlin.math.abs(cents)
        val dollars = abs / 100
        val rem = (abs % 100).toInt()
        val grouped = groupThousands(dollars)
        val sign = if (negative) "-" else ""
        return "$sign$$grouped.${rem.toString().padStart(2, '0')}"
    }

    private fun groupThousands(value: Long): String {
        val digits = value.toString()
        val out = StringBuilder()
        digits.forEachIndexed { index, ch ->
            out.append(ch)
            val remaining = digits.length - index - 1
            if (remaining > 0 && remaining % 3 == 0) out.append(',')
        }
        return out.toString()
    }

    /**
     * Parses AU statement amounts: optional $, thousands commas, parentheses for
     * negatives, and CR/DR suffixes (DR = negative/overdrawn, CR = positive).
     * Returns null for empty or non-numeric input.
     */
    fun parseCents(rawInput: String): Long? {
        val compact = rawInput.trim().lowercase().replace(" ", "").replace("$", "").replace(",", "")
        val negative = compact.startsWith("(") || compact.endsWith("dr") || compact.startsWith("-")
        val unsigned = compact
            .removeSuffix("cr").removeSuffix("dr")
            .trim('(', ')', '-', '+')
        val magnitude = parseUnsignedCents(unsigned)
        val result = when {
            compact.isEmpty() -> null
            magnitude == null -> null
            negative -> -magnitude
            else -> magnitude
        }
        return result
    }

    private fun parseUnsignedCents(number: String): Long? {
        val parts = number.split(".")
        val whole = parts.firstOrNull()?.ifEmpty { "0" }?.toLongOrNull()
        val fracRaw = parts.getOrNull(1).orEmpty()
        val frac = fracRaw.padEnd(2, '0').ifEmpty { "0" }.toLongOrNull()
        val validChars = number.isNotEmpty() && number.all { it.isDigit() || it == '.' }
        val result = when {
            !validChars -> null
            parts.size > 2 -> null
            whole == null -> null
            fracRaw.length > 2 -> null
            frac == null -> null
            else -> whole * 100 + frac
        }
        return result
    }
}
