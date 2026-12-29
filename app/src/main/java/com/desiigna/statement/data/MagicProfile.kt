package com.desiigna.statement.data

import com.desiigna.statement.core.au.AuAbn
import kotlin.random.Random

/**
 * Deterministic AU-synthetic profile generator for the "Magic profile" action.
 * Every field passes [ProfileVaultValidator] and uses only fictional AU pools
 * (no real person's identity, no real ABN or licence numbers).
 */
object MagicProfile {
    private val OCCUPATIONS = listOf(
        "Software Developer", "Nurse", "Accountant", "Electrician", "Teacher",
        "Chef", "Designer", "Logistics Coordinator", "Marketing Specialist",
        "Civil Engineer", "Retail Manager", "Data Analyst",
    )

    private val EMPLOYERS = listOf(
        "Northside Examples Pty Ltd", "Harbour Synthetic Services Pty Ltd",
        "Wattle Works Pty Ltd", "Southern Demo Group Pty Ltd",
        "Eucalyptus Labs Pty Ltd", "Coastal Sample Co Pty Ltd",
    )

    /** Builds a valid 11-digit ABN whose mod-89 checksum passes [AuAbn.isValid]. */
    private fun validAbn(random: Random): String {
        while (true) {
            val first = random.nextInt(10, 100)
            val candidate = (first.toString() + (100000000L..999999999L).random(random)).take(11)
            // Solve the final digit using the published ATO mod-89 weights.
            val weights = intArrayOf(10, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10)
            val base = candidate.take(10).mapIndexed { i, c ->
                val digit = if (i == 0) (c - '0') - 1 else (c - '0')
                digit * weights[i]
            }.sum()
            val last = (89 - (base % 89)) / weights[10]
            if (last in 0..9) {
                val abn = candidate.take(10) + last.toString()
                if (AuAbn.isValid(abn)) return abn
            }
        }
    }

    fun generate(seed: Long = System.currentTimeMillis()): ProfileVault {
        val random = Random(seed)
        val city = LocationsAU.CityState.keys.elementAt(random.nextInt(LocationsAU.CityState.size))
        val first = NamesAU.First.random(random)
        val last = NamesAU.Last.random(random)
        val name = "$first $last"
        val streetNumber = random.nextInt(1, 999)
        val street = listOf("Sample St", "Demo Rd", "Fictional Ave", "Placeholder Pl", "Example Ct").random(random)
        val phone = "04${random.nextInt(10)} ${random.nextInt(100, 1000)} ${random.nextInt(100, 1000)}"
        return ProfileVault(
            personName = name,
            email = "${first.lowercase()}.${last.lowercase()}@example.invalid",
            phone = phone,
            addressLine1 = "$streetNumber $street",
            suburb = city,
            state = LocationsAU.CityState.getValue(city),
            postcode = LocationsAU.Postcode[city] ?: "2000",
            employer = EMPLOYERS.random(random),
            occupation = OCCUPATIONS.random(random),
            annualIncomeCents = (55_000L..140_000L).random(random) * 100L,
            abn = validAbn(random),
            notes = "Magic profile — synthetic sample, not a real identity",
        )
    }
}
