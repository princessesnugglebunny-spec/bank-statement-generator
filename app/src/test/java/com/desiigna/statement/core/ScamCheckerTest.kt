package com.desiigna.statement.core

import com.desiigna.statement.core.checks.ScamChecker
import com.desiigna.statement.core.checks.ScamVerdict
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ScamCheckerTest {
    @Test
    fun `hi mum new phone text is high risk`() {
        val report = ScamChecker.check("Hi Mum, I lost my phone and this is my new number. Can you pay a bill urgently?")
        assertEquals(ScamVerdict.HIGH, report.verdict)
        assertTrue(report.signals.any { it.id == "family" })
        assertTrue(report.signals.any { it.id == "himum" })
    }

    @Test
    fun `bank details changed is strong signal`() {
        val report = ScamChecker.check("Hi, our bank details have changed. Please pay the invoice to our new BSB account.")
        assertTrue(report.signals.any { it.id == "bankchange" })
        assertEquals(ScamVerdict.HIGH, report.verdict)
    }

    @Test
    fun `legitimate code warning is downgraded`() {
        val report = ScamChecker.check("Your code is 482913. Never share this code, and do not send your PIN to anyone.")
        val creds = report.signals.firstOrNull { it.id == "creds" }
        assertEquals(1, creds?.level)
    }

    @Test
    fun `brand mismatch link is flagged`() {
        val report = ScamChecker.check("Australia Post: your parcel is on hold. Pay the redelivery fee at auspost-delivery.top/track")
        assertTrue(report.signals.any { it.id.startsWith("link-") })
        assertEquals(ScamVerdict.HIGH, report.verdict)
    }

    @Test
    fun `government link signal fires`() {
        val report = ScamChecker.check("ATO: claim your tax refund at ato-refund.xyz now")
        assertTrue(report.signals.any { it.id == "nolinks" })
        assertTrue(report.brands.isNotEmpty())
    }

    @Test
    fun `job offer moving to chat app escalates`() {
        val report = ScamChecker.check("Easy online tasks, earn $250 per day. Contact our recruiter on WhatsApp to start.")
        assertTrue(report.signals.any { it.id == "jobchat" })
    }

    @Test
    fun `ordinary message is low risk`() {
        val report = ScamChecker.check("Hi Sarah, thanks for dinner last night. See you at netball on Saturday.")
        assertEquals(ScamVerdict.LOW, report.verdict)
        assertTrue(report.signals.isEmpty())
    }
}
