package com.desiigna.statement.data

import java.text.NumberFormat
import java.util.Locale

/**
 * A single transaction line as it appears on a bank statement.
 */
data class Transaction(
    val date: String,           // dd/MM/yyyy
    val particulars: String,    // merchant / description
    val refNo: String,          // cheque / reference number
    val debit: Double?,         // null when credit
    val credit: Double?,        // null when debit
    val balance: Double,        // running balance after this txn
)

/**
 * Formats an amount as Australian Dollars with two decimals and a thousands separator.
 */
fun formatMoney(amount: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("en-AU"))
    nf.maximumFractionDigits = 2
    nf.minimumFractionDigits = 2
    return "$${nf.format(amount)}"
}

/** Formats a BSB as XXX-XXX, or a bank prefix as XXX-XXX placeholder. */
fun formatBsb(raw: String): String {
    val digits = raw.filter { it.isDigit() }
    return when (digits.length) {
        6 -> "${digits.take(3)}-${digits.drop(3)}"
        2, 3 -> "$digits-XXX"
        else -> raw
    }
}

/**
 * User-supplied identity fields that appear in the statement header.
 */
data class AccountDetails(
    val bankTemplateId: String,
    val accountHolder: String,
    val accountNumber: String,
    val bsb: String,
    val branch: String,
    val city: String,
    val state: String,
    val customerId: String,
    val addressLine1: String,
    val addressLine2: String,
    val postcode: String,
    val fromDate: String,   // dd/MM/yyyy
    val toDate: String,     // dd/MM/yyyy
    val openingBalance: Double,
    val accountType: String = "Everyday",
    val statementNumber: String = "",
    val customerPhone: String = "",
    val customerEmail: String = "",
    val issueDate: String = "",
) {

    companion object {
        fun initial(): AccountDetails = AccountDetails(
            bankTemplateId = "cba",
            accountHolder = "",
            accountNumber = "",
            bsb = "", // BSB for AU
            branch = "",
            city = "",
            state = "",
            customerId = "",
            addressLine1 = "",
            addressLine2 = "",
            postcode = "",
            fromDate = "01/06/2024",
            toDate = "30/06/2024",
            openingBalance = 0.0,
            accountType = "Everyday",
        )
    }
}

/**
 * Fully rendered statement ready for preview and PDF export.
 */
data class Statement(
    val details: AccountDetails,
    val transactions: List<Transaction>,
    val closingBalance: Double,
    val totalDebit: Double,
    val totalCredit: Double,
)
