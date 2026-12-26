package com.desiigna.statement.core

import com.desiigna.statement.data.Payslip
import com.desiigna.statement.data.PayslipGenerator
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate

class PayslipGeneratorTest {
    @Test
    fun `generates three weekly payslips starting monday three weeks before current week`() {
        val base = Payslip(
            employeeName = "Alex Smith",
            employerName = "Acme Pty Ltd",
            hours = 38.0,
            hourlyRateCents = 3200,
            taxWithheldCents = 25000,
        )
        val slips = PayslipGenerator.generateThree(base, now = LocalDate.of(2026, 3, 26)) // Thursday
        assertEquals(3, slips.size)
        assertEquals("02/03/2026", slips[0].periodStart)
        assertEquals("08/03/2026", slips[0].periodEnd)
        assertEquals("09/03/2026", slips[1].periodStart)
        assertEquals("15/03/2026", slips[1].periodEnd)
        assertEquals("16/03/2026", slips[2].periodStart)
        assertEquals("22/03/2026", slips[2].periodEnd)
        assertEquals(slips[0].grossCents, 121600)
        assertEquals(slips[0].netCents, 121600 - 25000)
        assertEquals(slips[2].ytdGrossCents, 121600 * 3)
    }
}
