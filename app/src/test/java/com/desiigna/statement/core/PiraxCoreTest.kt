package com.desiigna.statement.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate

class PiraxCoreTest {

    @Test
    fun `deterministic ID generation repeats exact details`() {
        val a = IdCardGenerator.generate(IdTemplateType.DRIVER_STYLE_NOVELTY, 424242L, LocalDate.of(2026, 12, 25))
        val b = IdCardGenerator.generate(IdTemplateType.DRIVER_STYLE_NOVELTY, 424242L, LocalDate.of(2026, 12, 25))
        assertEquals(a, b)
        assertEquals("PXD-524242", a.idNumber)
        assertTrue(AuIdFormat.isAdult(a.dateOfBirth, LocalDate.of(2026, 12, 25)))
        assertTrue(AuIdFormat.parseDate(a.issueDate) != null)
    }

    @Test
    fun `18+ validation enforces AU date and adult age`() {
        assertTrue(AuIdFormat.isAdult("01/01/1990", LocalDate.of(2026, 12, 25)))
        assertFalse(AuIdFormat.isAdult("01/01/2010", LocalDate.of(2026, 12, 25)))
        assertFalse(AuIdFormat.isAdult("1990-01-01", LocalDate.of(2026, 12, 25)))
        assertTrue(AuIdFormat.isValidPostcode("2000"))
        assertFalse(AuIdFormat.isValidPostcode("110001"))
        assertTrue(AuIdFormat.isValidPhone("0412 345 678"))
        assertFalse(AuIdFormat.isValidPhone("555-1234"))
    }

    @Test
    fun `version comparison detects newer semver and build number`() {
        assertTrue(UpdateChecker.isNewer("1.2.0", 3, "1.1.0", 2))
        assertTrue(UpdateChecker.isNewer("1.1.1", 3, "1.1.0", 2))
        assertTrue(UpdateChecker.isNewer("1.1.0", 4, "1.1.0", 2))
        assertFalse(UpdateChecker.isNewer("1.1.0", 2, "1.2.0", 3))
        assertEquals("1.2.0", UpdateChecker.normalizeVersion("v1.2.0+3"))
    }
}
