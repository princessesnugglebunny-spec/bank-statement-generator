package com.desiigna.statement.core.au

/** Australian Business Number helpers: 11-digit mod-89 checksum (ATO algorithm). */
object AuAbn {
    private val WEIGHTS = intArrayOf(10, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10)

    fun normalize(raw: String): String = raw.filter { it.isDigit() }

    fun isValid(raw: String): Boolean {
        val digits = normalize(raw)
        if (digits.length != 11) return false
        val adjusted = digits.toCharArray().also { it[0] = (it[0].digitToInt() - 1).digitToChar() }
        val sum = adjusted.mapIndexed { index, ch -> (ch - '0') * WEIGHTS[index] }.sum()
        return sum % 89 == 0
    }

    fun format(raw: String): String? {
        val digits = normalize(raw)
        if (digits.length != 11) return null
        return "${digits.take(2)} ${digits.substring(2, 5)} ${digits.substring(5, 8)} ${digits.substring(8)}"
    }
}
