package com.desiigna.statement.core.au

data class BsbParts(
    val formatted: String,
    val bankCode: String,
    val stateCode: String,
    val branchCode: String,
    val bankHint: String? = null,
)

/**
 * Offline Australian BSB handling, ported from `bsb-validate` (MIT):
 * normalise to NNN-NNN, validate structure (6 digits), decode bank/state/branch.
 * Structure only — not an AusPayNet register check. Online lookup is a separate
 * consented step (Phase 6 Oz tool `bsb_lookup`).
 */
object AuBsb {
    fun format(raw: String): String? {
        val digits = raw.filter { it.isDigit() }
        if (digits.length != 6) return null
        return "${digits.take(3)}-${digits.drop(3)}"
    }

    fun validate(raw: String): Boolean = format(raw) != null

    fun decode(raw: String): BsbParts? {
        val formatted = format(raw) ?: return null
        val digits = formatted.replace("-", "")
        return BsbParts(
            formatted = formatted,
            bankCode = digits.take(2),
            stateCode = digits[2].toString(),
            branchCode = digits.drop(3),
            bankHint = BANK_HINTS[digits.take(2)],
        )
    }

    /** Two-digit institution hints for the prefixes used by Pirax templates. */
    private val BANK_HINTS = mapOf(
        "01" to "ANZ",
        "03" to "Westpac",
        "04" to "Macquarie",
        "06" to "CommBank",
        "08" to "NAB",
        "12" to "Bank of Queensland",
    )
}
