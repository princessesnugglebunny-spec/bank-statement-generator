package com.desiigna.statement.core

import com.desiigna.statement.core.money.MoneyPlanner
import com.desiigna.statement.core.money.StartingFreshChecklist
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MoneyPlannerTest {
    @Test
    fun `safe to spend subtracts bills and buffer and computes per day`() {
        val result = MoneyPlanner.safeToSpend(
            closingCents = 250_000,
            upcomingBillsCents = 80_000,
            daysLeft = 10,
            bufferCents = 20_000,
        )
        assertEquals(150_000, result.safeTotalCents)
        assertEquals(15_000, result.safePerDayCents)
        assertTrue(result.summary.contains("$1,500.00"))
    }

    @Test
    fun `safe to spend can go negative without crashing`() {
        val result = MoneyPlanner.safeToSpend(
            closingCents = 10_000,
            upcomingBillsCents = 30_000,
            daysLeft = 5,
            bufferCents = 0,
        )
        assertEquals(-20_000, result.safeTotalCents)
        assertEquals(-4_000, result.safePerDayCents)
    }

    @Test
    fun `leftover split uses 50 30 20 and keeps whole cents`() {
        val split = MoneyPlanner.splitLeftover(100_001)
        assertEquals(50_000, split.needsCents)
        assertEquals(30_000, split.wantsCents)
        assertEquals(20_001, split.saveCents)
        assertEquals(100_001, split.needsCents + split.wantsCents + split.saveCents)
    }

    @Test
    fun `starting fresh checklist tracks done count`() {
        val facts = mutableMapOf<String, String>()
        assertEquals("0/6 steps done", StartingFreshChecklist.summary(facts))
        StartingFreshChecklist.mark(facts, "bank_account", true)
        StartingFreshChecklist.mark(facts, "secure_phone", true)
        assertTrue(StartingFreshChecklist.isDone(facts, "bank_account"))
        assertEquals("2/6 steps done", StartingFreshChecklist.summary(facts))
        StartingFreshChecklist.mark(facts, "bank_account", false)
        assertEquals("1/6 steps done", StartingFreshChecklist.summary(facts))
    }
}
