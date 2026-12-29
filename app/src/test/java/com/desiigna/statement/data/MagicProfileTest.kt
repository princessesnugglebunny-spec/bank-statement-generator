package com.desiigna.statement.data

import com.desiigna.statement.core.au.AuAbn
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MagicProfileTest {
    @Test
    fun `generated profile passes AU validator`() {
        for (seed in 1L..25L) {
            val profile = MagicProfile.generate(seed)
            assertTrue(ProfileVaultValidator.validate(profile).isEmpty(), "seed=$seed")
            assertTrue(AuAbn.isValid(profile.abn), "ABN checksum for seed=$seed")
            assertTrue(profile.phone.startsWith("04"), "AU mobile prefix for seed=$seed")
            assertTrue(profile.postcode.matches(Regex("""^\d{4}$""")), "postcode for seed=$seed")
            assertTrue(profile.state in setOf("NSW", "VIC", "QLD", "WA", "SA", "TAS", "NT", "ACT"))
        }
    }

    @Test
    fun `same seed produces identical profile`() {
        assertEquals(MagicProfile.generate(42L), MagicProfile.generate(42L))
    }

    @Test
    fun `generated profile carries explicit synthetic marker`() {
        assertTrue(MagicProfile.generate(7L).notes.contains("synthetic", ignoreCase = true))
    }
}
