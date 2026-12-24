package com.desiigna.statement.data

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.assertNull
import kotlin.test.assertNotNull

class ValidationTest {

    @Test
    fun `valid BSB codes pass`() {
        assertTrue(validateBsb("062-000"))
        assertTrue(validateBsb("032-000"))
        assertTrue(validateBsb("082-000"))
        assertTrue(validateBsb("012-000"))
        assertTrue(validateBsb("042-000"))
        assertTrue(validateBsb("124-000"))
        assertTrue(validateBsb("484-000"))
        assertTrue(validateBsb("633-000"))
        assertTrue(validateBsb("923-000"))
        assertTrue(validateBsb("849-000"))
    }

    @Test
    fun `invalid BSB codes fail`() {
        assertFalse(validateBsb(""))
        assertFalse(validateBsb("062000"))    // no hyphen
        assertFalse(validateBsb("06-2000"))   // wrong hyphen position
        assertFalse(validateBsb("062-00"))    // too short
        assertFalse(validateBsb("062-0000"))  // too long
        assertFalse(validateBsb("ABC-DEF"))   // non-numeric
        assertFalse(validateBsb("062-00A"))   // alphanumeric
    }

    @Test
    fun `bsbError returns null for valid BSB`() {
        assertNull(bsbError("062-000"))
        assertNotNull(bsbError(""))
        assertNotNull(bsbError("062000"))
    }

    @Test
    fun `valid account numbers pass`() {
        assertTrue(validateAccountNumber("123456"))
        assertTrue(validateAccountNumber("1234567"))
        assertTrue(validateAccountNumber("123456789"))
    }

    @Test
    fun `invalid account numbers fail`() {
        assertFalse(validateAccountNumber(""))
        assertFalse(validateAccountNumber("12345"))   // too short
        assertFalse(validateAccountNumber("1234567890")) // too long
        assertFalse(validateAccountNumber("ABC123"))  // alphanumeric
    }

    @Test
    fun `accountNumberError returns null for valid`() {
        assertNull(accountNumberError("123456"))
        assertNotNull(accountNumberError(""))
    }

    @Test
    fun `money uses AUD dollar formatting`() {
        assertTrue(formatMoney(1234.5).startsWith("$"), "Expected AUD $ prefix")
        assertTrue(formatMoney(1234.5).contains("1,234.50"), "Expected en-AU grouping")
    }

    @Test
    fun `BSB formatting handles prefixes and full codes`() {
        assertEquals("062-000", formatBsb("062000"))
        assertEquals("06-XXX", formatBsb("06"))
        assertEquals("124-XXX", formatBsb("124"))
    }

    @Test
    fun `every bank template yields a valid BSB and unique id`() {
        val ids = BANK_TEMPLATES.map { it.id }.toSet()
        assertEquals(BANK_TEMPLATES.size, ids.size, "Duplicate template ids")
        for (template in BANK_TEMPLATES) {
            val bsb = Random(42).nextBSB(template.bsbPrefix)
            assertTrue(validateBsb(bsb), "Invalid BSB for ${template.id}: $bsb")
        }
    }
}
