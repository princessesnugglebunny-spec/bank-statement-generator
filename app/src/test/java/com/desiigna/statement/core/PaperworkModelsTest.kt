package com.desiigna.statement.core

import com.desiigna.statement.data.IncomeSummary
import com.desiigna.statement.data.IncomeSummaryValidator
import com.desiigna.statement.data.Receipt
import com.desiigna.statement.data.ReceiptValidator
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PaperworkModelsTest {
    @Test
    fun `receipt gst is one eleventh of total`() {
        val receipt = Receipt(senderName = "Shop", customerName = "Ana", amountCents = 11000, totalCents = 11000)
        assertEquals(1000L, receipt.gstCents)
        assertTrue(ReceiptValidator.validate(receipt).isEmpty())
        val restored = Receipt.fromJson(receipt.toJson())
        assertEquals(receipt.reference, restored.reference)
        assertEquals(11000L, restored.totalCents)
    }

    @Test
    fun `receipt validator catches missing fields and bad abn`() {
        val bad = Receipt(amountCents = 0, totalCents = 0, senderAbn = "53 005 856 164")
        val errors = ReceiptValidator.validate(bad)
        assertTrue(errors.any { it.contains("Sender") })
        assertTrue(errors.any { it.contains("Customer") })
        assertTrue(errors.any { it.contains("Amount") })
        assertTrue(errors.any { it.contains("ABN") })
    }

    @Test
    fun `income net is gross minus tax and validates`() {
        val summary = IncomeSummary(
            personName = "Ana Nguyen", payerName = "Acme Pty Ltd", payerAbn = "53 005 856 163",
            periodFrom = "01/06/2026", periodTo = "14/06/2026",
            grossCents = 350000, taxCents = 65000, superCents = 42000, ytdGrossCents = 2800000,
        )
        assertEquals(285000L, summary.netCents)
        assertTrue(IncomeSummaryValidator.validate(summary).isEmpty())
        val restored = IncomeSummary.fromJson(summary.toJson())
        assertEquals(summary.payerAbn, restored.payerAbn)
    }

    @Test
    fun `income validator catches tax over gross and bad dates`() {
        val bad = IncomeSummary(personName = "Ana", payerName = "Acme", grossCents = 1000, taxCents = 2000, periodFrom = "not-a-date")
        val errors = IncomeSummaryValidator.validate(bad)
        assertTrue(errors.any { it.contains("Tax withheld") })
        assertTrue(errors.any { it.contains("Period start") })
    }
}
