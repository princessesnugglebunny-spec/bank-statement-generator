package com.desiigna.statement.core.au

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * AU day-first date parsing for statement lines, from the xero/myob sample quirks:
 * `03/11/2025`, `01/08/25`, `3 Nov`, `03 NOV 25`, `1 Nov 2025`, `01 Sep 2025`.
 * Missing years resolve from the statement period (cross-year aware).
 */
object AuDate {
    private val FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ENGLISH)
    private val MONTHS = mapOf(
        "jan" to 1, "feb" to 2, "mar" to 3, "apr" to 4, "may" to 5, "jun" to 6,
        "jul" to 7, "aug" to 8, "sep" to 9, "oct" to 10, "nov" to 11, "dec" to 12,
    )

    fun format(date: LocalDate): String = FORMATTER.format(date)

    fun parse(rawInput: String, periodFrom: LocalDate? = null, periodTo: LocalDate? = null): LocalDate? {
        val raw = rawInput.trim().replace(",", " ")
        if (raw.isEmpty()) return null
        return parseSlash(raw) ?: parseTextual(raw, periodFrom, periodTo)
    }

    private fun parseSlash(raw: String): LocalDate? {
        val parts = raw.split("/").map { it.trim() }
        val day = parts.getOrNull(0)?.toIntOrNull()
        val month = parts.getOrNull(1)?.toIntOrNull()
        val yearDigits = parts.getOrNull(2)?.takeWhile { it.isDigit() }
        val yearRaw = yearDigits?.toIntOrNull()
        val year = if (yearDigits?.length == 2 && yearRaw != null) 2000 + yearRaw else yearRaw
        val hasValues = day != null && month != null && year != null
        val result = if (parts.size == 3 && hasValues) {
            safeDate(year!!, month!!, day!!)
        } else {
            null
        }
        return result
    }

    private fun parseTextual(raw: String, from: LocalDate?, to: LocalDate?): LocalDate? {
        val tokens = raw.lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
        val day = tokens.firstOrNull()?.takeWhile { it.isDigit() }?.toIntOrNull()
        val month = MONTHS[tokens.getOrNull(1)?.take(3)]
        val yearToken = tokens.getOrNull(2)?.filter { it.isDigit() }
        val year = if (month != null) resolveYear(yearToken, month, from, to) else null
        val hasValues = day != null && month != null && year != null
        val result = if (tokens.size >= 2 && hasValues) {
            safeDate(year!!, month!!, day!!)
        } else {
            null
        }
        return result
    }

    private fun resolveYear(yearToken: String?, month: Int, from: LocalDate?, to: LocalDate?): Int? {
        if (!yearToken.isNullOrEmpty()) return if (yearToken.length == 2) 2000 + yearToken.toInt() else yearToken.toIntOrNull()
        val spansYear = from != null && to != null && month < from.monthValue
        return when {
            spansYear -> to?.year
            from != null -> from.year
            else -> to?.year
        }
    }

    private fun safeDate(year: Int, month: Int, day: Int): LocalDate? =
        runCatching { LocalDate.of(year, month, day) }.getOrNull()
}
