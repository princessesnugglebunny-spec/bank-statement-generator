package com.desiigna.statement.data

import com.desiigna.statement.core.au.AuAbn
import com.desiigna.statement.core.au.AuDate
import org.json.JSONObject
import java.util.UUID

enum class ReceiptStatus(val label: String) {
    COMPLETED("Completed"),
    PENDING("Pending"),
}

/** AU receipt (from banking-receipt-generator field set), money in exact cents. GST is 1/11 of the GST-inclusive total. */
data class Receipt(
    val id: String = UUID.randomUUID().toString(),
    val reference: String = newReceiptReference(),
    val createdAtMs: Long = System.currentTimeMillis(),
    val status: ReceiptStatus = ReceiptStatus.COMPLETED,
    val senderName: String = "",
    val senderAbn: String = "",
    val customerName: String = "",
    val type: String = "Payment",
    val description: String = "",
    val amountCents: Long = 0,
    val totalCents: Long = 0,
) {
    val gstCents: Long get() = if (totalCents > 0) (totalCents + 5) / 11 else 0

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id); put("reference", reference); put("createdAtMs", createdAtMs)
        put("status", status.name); put("senderName", senderName); put("senderAbn", senderAbn)
        put("customerName", customerName); put("type", type); put("description", description)
        put("amountCents", amountCents); put("totalCents", totalCents)
    }

    companion object {
        fun newReceiptReference(): String = "PXR-" + UUID.randomUUID().toString().take(8).uppercase()
        fun fromJson(o: JSONObject): Receipt = Receipt(
            id = o.optString("id", UUID.randomUUID().toString()),
            reference = o.optString("reference", newReceiptReference()),
            createdAtMs = o.optLong("createdAtMs"),
            status = runCatching { ReceiptStatus.valueOf(o.optString("status", "COMPLETED")) }.getOrDefault(ReceiptStatus.COMPLETED),
            senderName = o.optString("senderName"),
            senderAbn = o.optString("senderAbn"),
            customerName = o.optString("customerName"),
            type = o.optString("type", "Payment"),
            description = o.optString("description"),
            amountCents = o.optLong("amountCents"),
            totalCents = o.optLong("totalCents"),
        )
    }
}

object ReceiptValidator {
    fun validate(receipt: Receipt): List<String> {
        val errors = mutableListOf<String>()
        if (receipt.senderName.isBlank()) errors += "Sender name is required"
        if (receipt.customerName.isBlank()) errors += "Customer name is required"
        if (receipt.amountCents <= 0) errors += "Amount must be greater than $0"
        if (receipt.totalCents < receipt.amountCents) errors += "Total cannot be less than the amount"
        if (receipt.senderAbn.isNotBlank() && !AuAbn.isValid(receipt.senderAbn)) errors += "Sender ABN checksum does not match"
        return errors
    }
}

/** Payslip-style income summary (freelancer-income-toolkit concepts), money in exact cents. Net = gross − tax. */
data class IncomeSummary(
    val id: String = UUID.randomUUID().toString(),
    val personName: String = "",
    val payerName: String = "",
    val payerAbn: String = "",
    val periodFrom: String = "",
    val periodTo: String = "",
    val grossCents: Long = 0,
    val taxCents: Long = 0,
    val superCents: Long = 0,
    val ytdGrossCents: Long = 0,
    val paymentRef: String = "",
) {
    val netCents: Long get() = grossCents - taxCents

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id); put("personName", personName); put("payerName", payerName); put("payerAbn", payerAbn)
        put("periodFrom", periodFrom); put("periodTo", periodTo)
        put("grossCents", grossCents); put("taxCents", taxCents); put("superCents", superCents)
        put("ytdGrossCents", ytdGrossCents); put("paymentRef", paymentRef)
    }

    companion object {
        fun fromJson(o: JSONObject): IncomeSummary = IncomeSummary(
            id = o.optString("id", UUID.randomUUID().toString()),
            personName = o.optString("personName"),
            payerName = o.optString("payerName"),
            payerAbn = o.optString("payerAbn"),
            periodFrom = o.optString("periodFrom"),
            periodTo = o.optString("periodTo"),
            grossCents = o.optLong("grossCents"),
            taxCents = o.optLong("taxCents"),
            superCents = o.optLong("superCents"),
            ytdGrossCents = o.optLong("ytdGrossCents"),
            paymentRef = o.optString("paymentRef"),
        )
    }
}

object IncomeSummaryValidator {
    fun validate(summary: IncomeSummary): List<String> {
        val errors = mutableListOf<String>()
        if (summary.personName.isBlank()) errors += "Name is required"
        if (summary.payerName.isBlank()) errors += "Payer/employer name is required"
        if (summary.grossCents <= 0) errors += "Gross pay must be greater than $0"
        if (summary.taxCents > summary.grossCents) errors += "Tax withheld cannot exceed gross pay"
        if (summary.superCents > summary.grossCents) errors += "Super amount looks larger than gross pay — check the figure"
        if (summary.ytdGrossCents in 1 until summary.grossCents) errors += "YTD gross cannot be less than this pay's gross"
        if (summary.payerAbn.isNotBlank() && !AuAbn.isValid(summary.payerAbn)) errors += "Payer ABN checksum does not match"
        if (summary.periodFrom.isNotBlank() && AuDate.parse(summary.periodFrom) == null) errors += "Period start must be a date (dd/MM/yyyy)"
        if (summary.periodTo.isNotBlank() && AuDate.parse(summary.periodTo) == null) errors += "Period end must be a date (dd/MM/yyyy)"
        return errors
    }
}
