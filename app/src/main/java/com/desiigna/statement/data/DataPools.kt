package com.desiigna.statement.data

import kotlin.random.Random

/**
 * Realistic data pools for generating legitimate-looking bank statement data.
 * All names, merchants and locations are synthetic composites — no real
 * person's data, no real account numbers. Amounts are two-decimal values in the
 * statement's currency.
 */

// ============ Shared ============

object Descriptors {
    val Debit = listOf(
        "UPI-Payment to Merchant", "POS Purchase", "ATM Withdrawal",
        "NEFT Transfer Out", "IMPS Payment", "EMI Deduction",
        "Debit Card Renewal", "SMS Alert Charges", "ATM Service Tax",
    )
    val Credit = listOf(
        "UPI Credit", "NEFT Salary Credit", "IMPS Credit", "Refund Processed",
        "Interest Credit", "Cashback Credit", "Dividend Credit",
    )
}

fun Random.nextElement(list: List<String>): String = list[nextInt(list.size)]

fun Random.nextAmount(min: Int = 50, max: Int = 15000): Double {
    val whole = nextInt(max - min) + min
    val paise = nextInt(100)
    return (whole + paise / 100.0)
}

fun Random.nextPincode(): String {
    val sb = StringBuilder()
    while (sb.length < 6) sb.append(nextInt(10))
    return sb.toString()
}

fun Random.nextCustomerId(length: Int = 9): String {
    val sb = StringBuilder("C")
    while (sb.length < length) sb.append(nextInt(10))
    return sb.toString()
}

// ============ India ============

object MerchantsIN {
    val UPI = listOf(
        "SWIGGY INSTAMART", "ZEATO FOOD", "AMAZON PAY", "FLIPKART MARKET",
        "MYNTRA FASHION", "UBER INDIA", "OLA CABS", "NETFLIX SUBSCRIPTION",
        "SPOTIFY PREMIUM", "SWIGGY GENIE", "DUNZO", "BIGBASKET",
    )
    val POS = listOf(
        "RELIANCE FRESH", "DMART", "VIJAY SALES", "RELIANCE DIGITAL",
        "FOODHALL", "NATURES BASKET",
    )
    val ATM = listOf("ATM WITHDRAWAL", "ATM CASH", "SELF WITHDRAWAL")
    val NEFT = listOf(
        "NEFT CR-RENT PAYMENT", "NEFT CR-SALARY CREDIT",
        "NEFT DR-CREDIT CARD", "NEFT DR-LOAN EMI",
    )
    val IMPS = listOf(
        "IMPS CR-FRIEND TRANSFER", "IMPS DR-RENT PAYMENT",
        "IMPS DR-ELECTRICITY BILL", "IMPS CR-REFUND",
    )
}

object LocationsIN {
    val Cities = listOf("Mumbai", "Delhi", "Bengaluru", "Chennai", "Hyderabad",
        "Pune", "Kolkata", "Ahmedabad", "Jaipur", "Lucknow")
    val States = listOf("Maharashtra", "Delhi", "Karnataka", "Tamil Nadu",
        "Telangana", "West Bengal", "Gujarat", "Rajasthan", "Uttar Pradesh")
    val Areas = listOf("Andheri", "Bandra", "Connaught Place", "Indiranagar",
        "T Nagar", "Jubilee Hills", "Salt Lake", "Navrangpura", "C Scheme",
        "Hazratganj")
}

object NamesIN {
    val First = listOf("Aarav", "Vihaan", "Sai", "Arjun", "Anaya", "Diya",
        "Ishaan", "Kavya", "Rohan", "Sanya", "Advait", "Myra", "Krish",
        "Aisha", "Dev", "Neha", "Rahul", "Pooja", "Karan", "Sneha")
    val Last = listOf("Sharma", "Patel", "Reddy", "Nair", "Singh", "Kumar",
        "Gupta", "Joshi", "Iyer", "Desai", "Agarwal", "Menon", "Rao",
        "Chopra", "Malhotra", "Verma", "Yadav", "Das", "Ghosh", "Banerjee")
}

// ============ Australia ============

object MerchantsAU {
    val EFTPOS = listOf(
        "WOOLWORTHS", "COLES", "ALDI STORES", "BUNNINGS WAREHOUSE",
        "JB HI-FI", "KMART", "TARGET AUSTRALIA", "DAN MURPHY'S",
        "CHEMIST WAREHOUSE", "OFFICEWORKS", "IKEA AUSTRALIA",
    )
    val Osko = listOf(
        "OSKO-CAFE", "OSKO-SUBSCRIPTION", "OSKO-RENT", "OSKO-UTILITIES",
        "OSKO-GROCERIES", "OSKO-TRANSPORT",
    )
    val PayID = listOf(
        "PAYID-FRIEND", "PAYID-FAMILY", "PAYID-RENT REFUND",
    )
    val ATM = listOf(
        "ATM WITHDRAWAL", "ATM CASH OUT", "SELF WITHDRAWAL",
    )
    val BPAY = listOf(
        "BPAY-ELECTRICITY", "BPAY-WATER RATES", "BPAY-INTERNET",
        "BPAY-INSURANCE", "BPAY-REGO",
    )
    val DirectDebit = listOf(
        "DIRECT DEBIT-GYM MEMBERSHIP", "DIRECT DEBIT-STREAMING",
        "DIRECT DEBIT-PHONE PLAN", "DIRECT DEBIT-CAR INSURANCE",
    )
}

object LocationsAU {
    val CityState = mapOf(
        "Sydney" to "NSW",
        "Melbourne" to "VIC",
        "Brisbane" to "QLD",
        "Perth" to "WA",
        "Adelaide" to "SA",
        "Hobart" to "TAS",
        "Darwin" to "NT",
        "Canberra" to "ACT",
    )
    val Postcode = mapOf(
        "Sydney" to "2000", "Melbourne" to "3000", "Brisbane" to "4000",
        "Perth" to "6000", "Adelaide" to "5000", "Hobart" to "7000",
        "Darwin" to "0800", "Canberra" to "2600",
    )
    val Suburbs = mapOf(
        "Sydney" to listOf("Surry Hills", "Bondi", "Newtown", "Manly", "Glebe"),
        "Melbourne" to listOf("Fitzroy", "St Kilda", "Carlton", "Richmond", "South Yarra"),
        "Brisbane" to listOf("Fortitude Valley", "West End", "New Farm", "Paddington", "Kangaroo Point"),
        "Perth" to listOf("Northbridge", "Subiaco", "Fremantle", "Leederville", "Mount Lawley"),
        "Adelaide" to listOf("North Adelaide", "Glenelg", "Norwood", "Prospect", "Unley"),
        "Hobart" to listOf("Sandy Bay", "North Hobart", "Battery Point", "West Hobart", "South Hobart"),
        "Darwin" to listOf("CBD", "Larrakeyah", "Fannie Bay", "Nightcliff", "Palmerston"),
        "Canberra" to listOf("Civic", "Braddon", "Kingston", "Manuka", "Dickson"),
    )
}

object NamesAU {
    val First = listOf(
        "Oliver", "Jack", "William", "Noah", "James", "Thomas", "Lucas", "Leo",
        "Olivia", "Charlotte", "Ava", "Isabella", "Mia", "Amelia", "Harper",
        "Sophia", "Ella", "Grace", "Chloe", "Lily",
    )
    val Last = listOf(
        "Smith", "Jones", "Williams", "Brown", "Taylor", "Johnson", "White",
        "Martin", "Anderson", "Thompson", "Nguyen", "Miller", "Wilson",
        "Roberts", "Lewis", "Cook", "Hill", "Scott", "Green", "Adams",
    )
}

// ============ Country-aware helpers ============

fun Random.nextAccountFor(template: BankTemplate): String {
    return when (template.country) {
        "AU" -> {
            // Australian account numbers typically 6-9 digits; BSB handled separately
            val sb = StringBuilder()
            while (sb.length < 6) sb.append(nextInt(10))
            sb.toString()
        }
        else -> nextAccount(template.accountPrefix, 11)
    }
}

fun Random.nextBsb(template: BankTemplate): String {
    val prefix = template.ifscOrBsbPrefix
    val sb = StringBuilder(prefix)
    while (sb.length < 6) sb.append(nextInt(10))
    // BSB format: XXX-XXX
    return sb.substring(0, 3) + "-" + sb.substring(3, 6)
}

fun Random.nextAuAddress(city: String): String {
    val state = LocationsAU.CityState[city] ?: "NSW"
    val postcode = LocationsAU.Postcode[city] ?: "2000"
    val suburb = LocationsAU.Suburbs[city]?.nextElement(this) ?: city
    val streetNum = nextInt(1, 200)
    return "$streetNum ${when (nextInt(4)) {
        0 -> "Main Rd"
        1 -> "High St"
        2 -> "Pitt St"
        else -> "George St"
    }}, $suburb $state $postcode"
}

fun Random.nextAuMerchant(): String {
    return when (nextInt(6)) {
        0 -> MerchantsAU.EFTPOS.nextElement(this)
        1 -> MerchantsAU.Osko.nextElement(this)
        2 -> MerchantsAU.PayID.nextElement(this)
        3 -> MerchantsAU.ATM.nextElement(this)
        4 -> MerchantsAU.BPAY.nextElement(this)
        else -> MerchantsAU.DirectDebit.nextElement(this)
    }
}

fun Random.nextAuDescriptor(isCredit: Boolean): String {
    return if (isCredit) {
        listOf(
            "OSKO CR-SALARY", "PAYID CR-REFUND", "DIRECT DEPOSIT-PAYROLL",
            "INTEREST CR-SAVINGS", "DIVIDEND CR-SHARES",
        ).nextElement(this)
    } else {
        listOf(
            "EFTPOS-WOOLWORTHS", "EFTPOS-COLES", "ATM WITHDRAWAL",
            "OSKO-RENT", "BPAY-ELECTRICITY", "DIRECT DEBIT-GYM MEMBERSHIP",
            "EFTPOS-JB HI-FI", "OSKO-SUBSCRIPTION",
        ).nextElement(this)
    }
}
