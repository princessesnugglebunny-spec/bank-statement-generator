package com.desiigna.statement.core

import com.desiigna.statement.core.audit.EvidenceManifest
import com.desiigna.statement.data.Guides
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class Phase6Test {
    @Test
    fun `guides cover payslip credit and starting fresh`() {
        val ids = Guides.all.map { it.id }
        assertTrue(ids.containsAll(listOf("payslip-credit", "reading-payslip", "reading-statement", "starting-fresh")))
        val payslip = Guides.byId("payslip-credit")
        assertTrue(payslip?.body?.joinToString(" ")?.contains("payslip", ignoreCase = true) == true)
        assertTrue(Guides.all.all { it.body.isNotEmpty() })
    }

    @Test
    fun `evidence manifest is deterministic for same inputs`() {
        val a = EvidenceManifest.build("export_preview", "a,b\n1,2", listOf("format=XERO"), createdAtMs = 42)
        val b = EvidenceManifest.build("export_preview", "a,b\n1,2", listOf("format=XERO"), createdAtMs = 42)
        val c = EvidenceManifest.build("export_preview", "a,b\n1,3", listOf("format=XERO"), createdAtMs = 42)
        assertEquals(a, b)
        assertTrue(a != c)
        assertEquals(EvidenceManifest.hashOf(a), EvidenceManifest.hashOf(b))
        assertTrue(a.contains("contentHash"))
        assertTrue(a.contains("manifestHash"))
    }
}
