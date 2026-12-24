package com.desiigna.statement.data

/**
 * Australian bank statement templates.
 *
 * Logos are stylized, representative wordmarks/logomarks — not reproductions of any
 * trademarked logo — used only to give each template the visual structure of its
 * institution's statement header. Users can replace the logo with an uploaded image
 * at runtime via the logo customization button.
 */
data class BankTemplate(
    val id: String,
    val name: String,
    val shortName: String,
    val headerColor: String, // hex ARGB for the statement header band
    val logoResName: String, // drawable resource name (without extension) — stylized fallback
    val bsbPrefix: String,   // BSB prefix (e.g. "06" for CBA)
    val defaultBranch: String,
    val defaultCity: String,
    val defaultState: String,
    val defaultPostcode: String,
)

val BANK_TEMPLATES = listOf(
    BankTemplate(
        id = "cba",
        name = "Commonwealth Bank of Australia",
        shortName = "CommBank",
        headerColor = "#002639",
        logoResName = "logo_cba",
        bsbPrefix = "06",
        defaultBranch = "Sydney City",
        defaultCity = "Sydney",
        defaultState = "NSW",
        defaultPostcode = "2000",
    ),
    BankTemplate(
        id = "westpac",
        name = "Westpac Banking Corporation",
        shortName = "Westpac",
        headerColor = "#FFA300",
        logoResName = "logo_westpac",
        bsbPrefix = "03",
        defaultBranch = "Sydney CBD",
        defaultCity = "Sydney",
        defaultState = "NSW",
        defaultPostcode = "2000",
    ),
    BankTemplate(
        id = "nab",
        name = "National Australia Bank",
        shortName = "NAB",
        headerColor = "#003057",
        logoResName = "logo_nab",
        bsbPrefix = "08",
        defaultBranch = "Melbourne CBD",
        defaultCity = "Melbourne",
        defaultState = "VIC",
        defaultPostcode = "3000",
    ),
    BankTemplate(
        id = "anz",
        name = "Australia and New Zealand Banking Group",
        shortName = "ANZ",
        headerColor = "#00A0E3",
        logoResName = "logo_anz",
        bsbPrefix = "01",
        defaultBranch = "Brisbane City",
        defaultCity = "Brisbane",
        defaultState = "QLD",
        defaultPostcode = "4000",
    ),
    BankTemplate(
        id = "macquarie",
        name = "Macquarie Bank",
        shortName = "Macquarie",
        headerColor = "#00447A",
        logoResName = "logo_macquarie",
        bsbPrefix = "04",
        defaultBranch = "Sydney",
        defaultCity = "Sydney",
        defaultState = "NSW",
        defaultPostcode = "2000",
    ),
    BankTemplate(
        id = "boq",
        name = "Bank of Queensland",
        shortName = "BOQ",
        headerColor = "#0033A0",
        logoResName = "logo_boq",
        bsbPrefix = "124",
        defaultBranch = "Brisbane City",
        defaultCity = "Brisbane",
        defaultState = "QLD",
        defaultPostcode = "4000",
    ),
    BankTemplate(
        id = "suncorp",
        name = "Suncorp Bank",
        shortName = "Suncorp",
        headerColor = "#F58220",
        logoResName = "logo_suncorp",
        bsbPrefix = "484",
        defaultBranch = "Brisbane CBD",
        defaultCity = "Brisbane",
        defaultState = "QLD",
        defaultPostcode = "4000",
    ),
    BankTemplate(
        id = "bendigo",
        name = "Bendigo and Adelaide Bank",
        shortName = "Bendigo",
        headerColor = "#005792",
        logoResName = "logo_bendigo",
        bsbPrefix = "633",
        defaultBranch = "Bendigo",
        defaultCity = "Bendigo",
        defaultState = "VIC",
        defaultPostcode = "3550",
    ),
    BankTemplate(
        id = "ing",
        name = "ING Bank Australia",
        shortName = "ING",
        headerColor = "#00B2A9",
        logoResName = "logo_ing",
        bsbPrefix = "923",
        defaultBranch = "Sydney",
        defaultCity = "Sydney",
        defaultState = "NSW",
        defaultPostcode = "2000",
    ),
    BankTemplate(
        id = "virgin",
        name = "Virgin Money Australia",
        shortName = "Virgin Money",
        headerColor = "#EE2A7B",
        logoResName = "logo_virgin",
        bsbPrefix = "849",
        defaultBranch = "Sydney",
        defaultCity = "Sydney",
        defaultState = "NSW",
        defaultPostcode = "2000",
    ),
    BankTemplate(
        id = "greater",
        name = "Greater Bank",
        shortName = "Greater",
        headerColor = "#004B8D",
        logoResName = "logo_greater",
        bsbPrefix = "637",
        defaultBranch = "Newcastle",
        defaultCity = "Newcastle",
        defaultState = "NSW",
        defaultPostcode = "2300",
    ),
    BankTemplate(
        id = "heritage",
        name = "Heritage Bank",
        shortName = "Heritage",
        headerColor = "#C41E3A",
        logoResName = "logo_heritage",
        bsbPrefix = "638",
        defaultBranch = "Toowoomba",
        defaultCity = "Toowoomba",
        defaultState = "QLD",
        defaultPostcode = "4350",
    ),
    BankTemplate(
        id = "newcastle",
        name = "Newcastle Permanent",
        shortName = "Newcastle Perm",
        headerColor = "#1E4E79",
        logoResName = "logo_newcastle",
        bsbPrefix = "650",
        defaultBranch = "Newcastle",
        defaultCity = "Newcastle",
        defaultState = "NSW",
        defaultPostcode = "2300",
    ),
    BankTemplate(
        id = "teachers",
        name = "Teachers Mutual Bank",
        shortName = "Teachers Mutual",
        headerColor = "#1E9E89",
        logoResName = "logo_teachers",
        bsbPrefix = "932",
        defaultBranch = "Sydney",
        defaultCity = "Sydney",
        defaultState = "NSW",
        defaultPostcode = "2000",
    ),
    BankTemplate(
        id = "ethical",
        name = "Australian Ethical",
        shortName = "Australian Ethical",
        headerColor = "#007D44",
        logoResName = "logo_ethical",
        bsbPrefix = "504",
        defaultBranch = "Sydney",
        defaultCity = "Sydney",
        defaultState = "NSW",
        defaultPostcode = "2000",
    ),
)

fun findTemplate(id: String): BankTemplate =
    BANK_TEMPLATES.firstOrNull { it.id == id } ?: BANK_TEMPLATES.first()

fun incomeTier(monthlyIncome: Double): IncomeTier = when {
    monthlyIncome < 4000 -> IncomeTier.Low
    monthlyIncome < 8000 -> IncomeTier.Medium
    monthlyIncome < 15000 -> IncomeTier.High
    else -> IncomeTier.Premium
}

enum class IncomeTier { Low, Medium, High, Premium }
