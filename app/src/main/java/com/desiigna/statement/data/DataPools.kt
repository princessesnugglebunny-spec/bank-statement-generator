package com.desiigna.statement.data

import kotlin.random.Random

/**
 * Australian-only data pools for generating legitimate-looking bank statement data.
 * All names, merchants and locations are synthetic composites — no real
 * person's data, no real account numbers. Amounts are two-decimal AUD values.
 *
 * Merchants are ranked by income tier: higher income tiers unlock higher-class
 * businesses, so a user entering a large monthly income is more likely to see
 * premium merchants on the generated statement.
 */

// ============ Merchant pools ranked by income tier ============

object MerchantsAU {
    /** Budget / discount merchants — most common for lower income tiers. */
    val Low = listOf(
        "WOOLWORTHS", "COLES", "ALDI STORES", "KMART", "TARGET AUSTRALIA",
        "BIG W", "THE REJECT SHOP", "DAISO", "MCDONALD'S", "KFC",
        "SUBWAY", "DOMINO'S PIZZA", "HUNGRY JACK'S", "RED ROOSTER",
        "SHELL", "CALTEX", "BP", "7-ELEVEN", "CHEMIST WAREHOUSE",
        "PRICELINE PHARMACY", "AUSTRALIA POST", "UBER", "OLA",
        "OPAL TRANSPORT", "MYKI TRANSPORT", "GO CARD",
    )

    /** Mid-market merchants — unlocked at Medium tier and above. */
    val Medium = listOf(
        "JB HI-FI", "OFFICEWORKS", "BUNNINGS WAREHOUSE", "DAN MURPHY'S",
        "IKEA", "HARVEY NORMAN", "SPOTLIGHT", "REPCO", "SUPERCHEAP AUTO",
        "TELSTRA", "OPTUS", "VODAFONE", "ORIGIN ENERGY", "AGL ENERGY",
        "ENERGYAUSTRALIA", "SYDNEY WATER", "NETFLIX", "STAN", "BINGE",
        "SPOTIFY", "APPLE MUSIC", "ANYTIME FITNESS", "GOODLIFE HEALTH CLUBS",
        "NRMA INSURANCE", "RACV INSURANCE", "MEDIBANK", "BUPA",
        "COUNTRY ROAD", "DAVID JONES",
    )

    /** Premium merchants — unlocked at High tier and above. */
    val High = listOf(
        "DAVID JONES", "MYER", "COUNTRY ROAD", "WITCHERY", "SPORTSBET",
        "TAB", "CROWN CASINO", "QANTAS", "VIRGIN AUSTRALIA", "UBER EATS",
        "DELIVEROO", "MENULOG", "PRIVATE SCHOOL FEES", "CHILDCARE CENTRE",
        "DENTAL CLINIC", "OPTOMETRIST", "ACCOUNTANT", "FLIGHT CENTRE",
        "WEBJET", "BOOKING.COM",
    )

    /** Luxury merchants — unlocked at Premium tier only. */
    val Premium = listOf(
        "PORSCHE CENTRE", "MERCEDES-BENZ", "BMW", "LEXUS", "COMMSEC",
        "SELFWEALTH", "PRIVATE HEALTH INSURANCE", "INTERNATIONAL TRAVEL",
        "CRUISE LINES", "QUAY RESTAURANT", "TETSUYA'S", "ATTICA",
        "CHARITY DONATION", "FINANCIAL PLANNER", "PRIVATE BANKING",
        "JEWELLERY STORE", "REAL ESTATE AGENT", "AUCTION HOUSE",
        "YACHT CLUB", "GOLF CLUB MEMBERSHIP",
    )

    /**
     * Returns the merchant pool appropriate for the given monthly income.
     * Higher tiers include lower-tier merchants too (people still shop at
     * Woolworths regardless of income), weighted so premium merchants appear
     * more often as income rises.
     */
    fun forIncome(monthlyIncome: Double): List<String> {
        val tier = incomeTier(monthlyIncome)
        val (base, currentTier) = when (tier) {
            IncomeTier.Low -> Low to Low
            IncomeTier.Medium -> (Low + Medium) to Medium
            IncomeTier.High -> (Low + Medium + High) to High
            IncomeTier.Premium -> (Low + Medium + High + Premium) to Premium
        }
        // Weight the current income tier 3x so higher income reliably produces
        // higher-class merchants while still keeping everyday purchases.
        return base + currentTier + currentTier + currentTier
    }
}

// ============ Names ============

object NamesAU {
    val First = listOf(
        "Oliver", "Jack", "William", "Noah", "James", "Thomas", "Lucas", "Leo",
        "Olivia", "Charlotte", "Ava", "Isabella", "Mia", "Amelia", "Harper",
        "Sophia", "Ella", "Grace", "Chloe", "Lily", "Henry", "Oscar", "Hugo",
        "Charlie", "Theodore", "Ava", "Mia", "Oliver", "William", "Noah",
        "Sophie", "Emily", "Ella", "Hannah", "Ruby", "Zoe", "Mila", "Aria",
        "Elijah", "Isaac", "Jacob", "Ethan", "Mason", "Liam", "Alexander",
        "Isla", "Poppy", "Audrey", "Ivy", "Willow", "Daisy", "Ruby", "Alice",
    )
    val Last = listOf(
        "Smith", "Jones", "Williams", "Brown", "Taylor", "Johnson", "White",
        "Martin", "Anderson", "Thompson", "Nguyen", "Miller", "Wilson",
        "Roberts", "Lewis", "Cook", "Hill", "Scott", "Green", "Adams", "Baker",
        "Nelson", "Carter", "Mitchell", "Perez", "Campbell", "Edwards",
        "Collins", "Stewart", "Sanchez", "Morris", "Rogers", "Reed", "Morgan",
        "Bell", "Murphy", "Bailey", "Rivera", "Cooper", "Richardson", "Cox",
        "Howard", "Ward", "Torres", "Peterson", "Gray", "Ramirez", "James",
        "Watson", "Brooks", "Kelly", "Price", "Bennett", "Wood", "Barnes",
        "Ross", "Henderson", "Coleman", "Jenkins", "Perry", "Powell",
    )
}

// ============ Locations: suburbs + postcodes for all states/territories ============

object LocationsAU {
    val CityState = mapOf(
        "Sydney" to "NSW", "Melbourne" to "VIC", "Brisbane" to "QLD",
        "Perth" to "WA", "Adelaide" to "SA", "Hobart" to "TAS",
        "Darwin" to "NT", "Canberra" to "ACT",
        "Newcastle" to "NSW",
        "Wollongong" to "NSW",
        "Forbes" to "NSW",
        "Lismore" to "NSW",
        "Tamworth" to "NSW",
        "Mascot" to "NSW",
        "Toowoomba" to "QLD",
        "Atherton" to "QLD",
        "Geelong" to "VIC",
        "Ballarat" to "VIC",
        "Pakenham" to "VIC",
        "Bendigo" to "VIC",
        "Launceston" to "TAS",
        "Bunbury" to "WA",
    )
    val Postcode = mapOf(
        "Sydney" to "2000", "Melbourne" to "3000", "Brisbane" to "4000",
        "Perth" to "6000", "Adelaide" to "5000", "Hobart" to "7000",
        "Darwin" to "0800", "Canberra" to "2600",
        "Newcastle" to "2300",
        "Wollongong" to "2500",
        "Forbes" to "2871",
        "Lismore" to "2480",
        "Tamworth" to "2340",
        "Mascot" to "2020",
        "Toowoomba" to "4350",
        "Atherton" to "4883",
        "Geelong" to "3220",
        "Ballarat" to "3350",
        "Pakenham" to "3810",
        "Bendigo" to "3550",
        "Launceston" to "7250",
        "Bunbury" to "6230",
    )
    val Suburbs = mapOf(
        "Sydney" to listOf("Surry Hills", "Bondi", "Newtown", "Manly", "Glebe", "Parramatta", "Paddington", "Randwick", "Chatswood"),
        "Melbourne" to listOf("Fitzroy", "St Kilda", "Carlton", "Richmond", "South Yarra", "Brunswick", "Footscray", "Carlton North"),
        "Brisbane" to listOf("Fortitude Valley", "West End", "New Farm", "Paddington", "Kangaroo Point", "South Brisbane", "Newstead"),
        "Perth" to listOf("Northbridge", "Subiaco", "Fremantle", "Leederville", "Mount Lawley", "Joondalup"),
        "Adelaide" to listOf("North Adelaide", "Glenelg", "Norwood", "Prospect", "Unley", "Port Adelaide"),
        "Hobart" to listOf("Sandy Bay", "North Hobart", "Battery Point", "West Hobart", "South Hobart"),
        "Darwin" to listOf("CBD", "Larrakeyah", "Fannie Bay", "Nightcliff", "Palmerston"),
        "Canberra" to listOf("Civic", "Braddon", "Kingston", "Manuka", "Dickson", "Belconnen"),
        "Newcastle" to listOf("Newcastle West"),
        "Wollongong" to listOf("North Wollongong"),
        "Forbes" to listOf("Forbes CBD"),
        "Lismore" to listOf("North Lismore"),
        "Tamworth" to listOf("West Tamworth"),
        "Mascot" to listOf("Mascot CBD"),
        "Toowoomba" to listOf("South Toowoomba"),
        "Atherton" to listOf("Atherton CBD"),
        "Geelong" to listOf("South Geelong"),
        "Ballarat" to listOf("Ballarat Central"),
        "Pakenham" to listOf("Pakenham CBD"),
        "Bendigo" to listOf("Strathfieldsaye"),
        "Launceston" to listOf("Invermay"),
        "Bunbury" to listOf("South Bunbury"),
    )
    val RegionalCentres = listOf(
        "Newcastle", "Wollongong", "Coffs Harbour", "Port Macquarie", "Geelong",
        "Ballarat", "Bendigo", "Mildura", "Gold Coast", "Cairns", "Townsville",
        "Toowoomba", "Joondalup", "Mandurah", "Bunbury", "Broome", "Port Lincoln",
        "Mount Gambier", "Whyalla", "Launceston", "Devonport", "Burnie",
        "Alice Springs", "Katherine", "Nhulunbuy",
    )
}

// ============ Random helpers ============

fun Random.nextElement(list: List<String>): String = list[nextInt(list.size)]

fun Random.nextAmount(min: Int = 50, max: Int = 15000): Double {
    val whole = nextInt(max - min) + min
    val cents = nextInt(100)
    return (whole + cents / 100.0)
}

fun Random.nextBSB(prefix: String): String {
    val sb = StringBuilder(prefix)
    while (sb.length < 6) sb.append(nextInt(10))
    // BSB format: XXX-XXX
    return sb.substring(0, 3) + "-" + sb.substring(3, 6)
}

fun Random.nextAccountNumber(): String {
    val sb = StringBuilder()
    while (sb.length < 6) sb.append(nextInt(10))
    return sb.toString()
}

fun Random.nextCustomerId(length: Int = 9): String {
    val sb = StringBuilder("C")
    while (sb.length < length) sb.append(nextInt(10))
    return sb.toString()
}

fun Random.nextAuAddress(city: String): String {
    val state = LocationsAU.CityState[city] ?: "NSW"
    val postcode = LocationsAU.Postcode[city] ?: "2000"
    val suburb = LocationsAU.Suburbs[city]?.let { this.nextElement(it) } ?: city
    val streetNum = nextInt(1, 200)
    return "$streetNum ${when (nextInt(4)) {
        0 -> "Main Rd"
        1 -> "High St"
        2 -> "Pitt St"
        else -> "George St"
    }}, $suburb $state $postcode"
}

fun Random.nextPostcode(): String {
    val sb = StringBuilder()
    while (sb.length < 4) sb.append(nextInt(10))
    return sb.toString()
}

// ============ Validation & formatting ============

/** Formats BSB input as XXX-XXX (max 6 digits). */
fun formatBsbInput(raw: String): String {
    val digits = raw.filter { it.isDigit() }.take(6)
    return when {
        digits.length <= 3 -> digits
        else -> "${digits.take(3)}-${digits.drop(3)}"
    }
}

/** Formats AU phone input loosely: allows +61/0 prefix, digits/spaces, max 15 chars. */
fun formatAuPhoneInput(raw: String): String {
    val cleaned = raw.filter { it.isDigit() || it == '+' || it == ' ' }
    return cleaned.take(16).trimStart()
}

/** Keeps postcode to 4 digits. */
fun formatPostcodeInput(raw: String): String = raw.filter { it.isDigit() }.take(4)

/** Keeps account number to 6-9 digits while typing. */
fun formatAccountNumberInput(raw: String): String = raw.filter { it.isDigit() }.take(9)

/**
 * Validates an Australian BSB code: XXX-XXX (6 digits with hyphen).
 */
fun validateBsb(bsb: String): Boolean {
    return bsb.matches(Regex("^\\d{3}-\\d{3}$"))
}

/**
 * Validates an Australian account number: 6-9 digits.
 */
fun validateAccountNumber(acc: String): Boolean {
    return acc.matches(Regex("^\\d{6,9}$"))
}

/**
 * Returns a human-readable error message for the BSB, or null if valid.
 */
fun bsbError(bsb: String): String? {
    return when {
        bsb.isBlank() -> "BSB is required"
        !validateBsb(bsb) -> "BSB must be in XXX-XXX format"
        else -> null
    }
}

/**
 * Returns a human-readable error message for the account number, or null if valid.
 */
fun accountNumberError(acc: String): String? {
    return when {
        acc.isBlank() -> "Account number is required"
        !validateAccountNumber(acc) -> "Account number must be 6-9 digits"
        else -> null
    }
}
