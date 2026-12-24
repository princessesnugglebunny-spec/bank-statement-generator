package com.desiigna.statement.data

/**
 * A bank statement template modeled on a real institution's passbook / statement layout.
 *
 * Logos are stylized, representative wordmarks/logomarks — not reproductions of any
 * trademarked logo — used only to give each template the visual structure of its
 * institution's statement header.
 */
data class BankTemplate(
    val id: String,
    val name: String,
    val shortName: String,
    val country: String, // "IN" | "AU"
    val currency: String, // "INR" | "AUD"
    val currencySymbol: String, // "₹" | "$"
    val headerColor: String, // hex ARGB for the statement header band
    val logoResName: String, // drawable resource name (without extension)
    val ifscOrBsbPrefix: String, // IFSC prefix (IN) or BSB prefix (AU)
    val accountPrefix: String,
    val defaultBranch: String,
    val defaultCity: String,
    val defaultState: String,
    val defaultPostcode: String,
)

val BANK_TEMPLATES = listOf(
    // ---------- India ----------
    BankTemplate(
        id = "sbi",
        name = "State Bank of India",
        shortName = "SBI",
        country = "IN",
        currency = "INR",
        currencySymbol = "₹",
        headerColor = "#001A4D",
        logoResName = "logo_sbi",
        ifscOrBsbPrefix = "SBIN",
        accountPrefix = "3",
        defaultBranch = "Main Branch",
        defaultCity = "Mumbai",
        defaultState = "Maharashtra",
        defaultPostcode = "400001",
    ),
    BankTemplate(
        id = "hdfc",
        name = "HDFC Bank",
        shortName = "HDFC",
        country = "IN",
        currency = "INR",
        currencySymbol = "₹",
        headerColor = "#0033A0",
        logoResName = "logo_hdfc",
        ifscOrBsbPrefix = "HDFC",
        accountPrefix = "5",
        defaultBranch = "Bandra Kurla Complex",
        defaultCity = "Mumbai",
        defaultState = "Maharashtra",
        defaultPostcode = "400051",
    ),
    BankTemplate(
        id = "icici",
        name = "ICICI Bank",
        shortName = "ICICI",
        country = "IN",
        currency = "INR",
        currencySymbol = "₹",
        headerColor = "#F95428",
        logoResName = "logo_icici",
        ifscOrBsbPrefix = "ICICI",
        accountPrefix = "6",
        defaultBranch = "Connaught Place",
        defaultCity = "New Delhi",
        defaultState = "Delhi",
        defaultPostcode = "110001",
    ),
    BankTemplate(
        id = "axis",
        name = "Axis Bank",
        shortName = "AXIS",
        country = "IN",
        currency = "INR",
        currencySymbol = "₹",
        headerColor = "#003366",
        logoResName = "logo_axis",
        ifscOrBsbPrefix = "UTIB",
        accountPrefix = "9",
        defaultBranch = "Nehru Place",
        defaultCity = "New Delhi",
        defaultState = "Delhi",
        defaultPostcode = "110019",
    ),
    BankTemplate(
        id = "kotak",
        name = "Kotak Mahindra Bank",
        shortName = "KOTAK",
        country = "IN",
        currency = "INR",
        currencySymbol = "₹",
        headerColor = "#004080",
        logoResName = "logo_kotak",
        ifscOrBsbPrefix = "KKBK",
        accountPrefix = "4",
        defaultBranch = "Bandra West",
        defaultCity = "Mumbai",
        defaultState = "Maharashtra",
        defaultPostcode = "400050",
    ),
    // ---------- Australia ----------
    BankTemplate(
        id = "cba",
        name = "Commonwealth Bank of Australia",
        shortName = "CommBank",
        country = "AU",
        currency = "AUD",
        currencySymbol = "$",
        headerColor = "#002639", // CBA deep yellow/blue family -> navy here
        logoResName = "logo_cba",
        ifscOrBsbPrefix = "06", // BSB prefix
        accountPrefix = "",
        defaultBranch = "Sydney City",
        defaultCity = "Sydney",
        defaultState = "NSW",
        defaultPostcode = "2000",
    ),
    BankTemplate(
        id = "westpac",
        name = "Westpac Banking Corporation",
        shortName = "Westpac",
        country = "AU",
        currency = "AUD",
        currencySymbol = "$",
        headerColor = "#FFA300", // Westpac red/orange
        logoResName = "logo_westpac",
        ifscOrBsbPrefix = "03",
        accountPrefix = "",
        defaultBranch = "Sydney CBD",
        defaultCity = "Sydney",
        defaultState = "NSW",
        defaultPostcode = "2000",
    ),
    BankTemplate(
        id = "nab",
        name = "National Australia Bank",
        shortName = "NAB",
        country = "AU",
        currency = "AUD",
        currencySymbol = "$",
        headerColor = "#003057", // NAB navy
        logoResName = "logo_nab",
        ifscOrBsbPrefix = "08",
        accountPrefix = "",
        defaultBranch = "Melbourne CBD",
        defaultCity = "Melbourne",
        defaultState = "VIC",
        defaultPostcode = "3000",
    ),
    BankTemplate(
        id = "anz",
        name = "Australia and New Zealand Banking Group",
        shortName = "ANZ",
        country = "AU",
        currency = "AUD",
        currencySymbol = "$",
        headerColor = "#00A0E3", // ANZ blue
        logoResName = "logo_anz",
        ifscOrBsbPrefix = "01",
        accountPrefix = "",
        defaultBranch = "Brisbane City",
        defaultCity = "Brisbane",
        defaultState = "QLD",
        defaultPostcode = "4000",
    ),
    BankTemplate(
        id = "macquarie",
        name = "Macquarie Bank",
        shortName = "Macquarie",
        country = "AU",
        currency = "AUD",
        currencySymbol = "$",
        headerColor = "#00447A", // Macquarie blue
        logoResName = "logo_macquarie",
        ifscOrBsbPrefix = "04",
        accountPrefix = "",
        defaultBranch = "Sydney",
        defaultCity = "Sydney",
        defaultState = "NSW",
        defaultPostcode = "2000",
    ),
)

fun findTemplate(id: String): BankTemplate =
    BANK_TEMPLATES.firstOrNull { it.id == id } ?: BANK_TEMPLATES.first()

fun templatesByCountry(country: String): List<BankTemplate> =
    BANK_TEMPLATES.filter { it.country == country }
