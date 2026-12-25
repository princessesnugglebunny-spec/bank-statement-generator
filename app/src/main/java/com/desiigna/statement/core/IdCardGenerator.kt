package com.desiigna.statement.core

import java.time.LocalDate
import kotlin.random.Random

/**
 * Deterministic AU-only synthetic ID generator. No government-issued formats.
 */
object IdCardGenerator {
    private val firstNames = listOf(
        "Olivia", "Charlotte", "Amelia", "Mia", "Ava", "Jack", "Noah", "Oliver",
        "Leo", "William", "Sienna", "Harper", "Matilda", "Henry", "Lucas", "Isla"
    )
    private val lastNames = listOf(
        "Smith", "Jones", "Williams", "Brown", "Wilson", "Taylor", "Nguyen", "Martin",
        "Thompson", "Walker", "Kelly", "Robinson", "King", "Wright", "Green", "Harris"
    )
    private val streets = listOf(
        "King St", "George St", "Queen St", "Elizabeth St", "Victoria Rd", "Pacific Hwy",
        "High St", "Church St", "Station St", "Princes Hwy"
    )
    private val suburbs = listOf(
        "Sydney" to "NSW", "Parramatta" to "NSW", "Newcastle" to "NSW",
        "Melbourne" to "VIC", "Geelong" to "VIC", "Brisbane" to "QLD",
        "Cairns" to "QLD", "Perth" to "WA", "Adelaide" to "SA", "Hobart" to "TAS",
        "Canberra" to "ACT", "Darwin" to "NT"
    )
    private val postcodes = mapOf(
        "NSW" to listOf("2000", "2150", "2300"), "VIC" to listOf("3000", "3220"),
        "QLD" to listOf("4000", "4870"), "WA" to listOf("6000"), "SA" to listOf("5000"),
        "TAS" to listOf("7000"), "ACT" to listOf("2600"), "NT" to listOf("0800")
    )
    private val orgs = mapOf(
        IdTemplateType.EMPLOYEE to listOf("Southern Cross Logistics", "Harbourside Retail Group", "Wattle Works Pty Ltd"),
        IdTemplateType.STUDENT to listOf("Northern Rivers TAFE", "East Coast Institute", "Sydney Metro College"),
        IdTemplateType.VISITOR to listOf("Wattle Works Pty Ltd", "Harbourside Retail Group"),
        IdTemplateType.MEMBERSHIP to listOf("Community Fitness Club", "Coastline Makers Guild"),
        IdTemplateType.VOLUNTEER to listOf("Coastal Community Care", "Riverbank Volunteers"),
        IdTemplateType.AGE_PROOF_18_PLUS to listOf("Pirax Sample Identity"),
        IdTemplateType.DRIVER_STYLE_NOVELTY to listOf("Pirax Sample Identity"),
    )
    private val roles = mapOf(
        IdTemplateType.EMPLOYEE to listOf("Team Member", "Supervisor", "Technician", "Operations Assistant"),
        IdTemplateType.STUDENT to listOf("Student", "Student"),
        IdTemplateType.VISITOR to listOf("Visitor", "Contractor"),
        IdTemplateType.MEMBERSHIP to listOf("Member", "Gold Member"),
        IdTemplateType.VOLUNTEER to listOf("Volunteer", "Coordinator"),
        IdTemplateType.AGE_PROOF_18_PLUS to listOf("18+ Sample"),
        IdTemplateType.DRIVER_STYLE_NOVELTY to listOf("Sample Licence Class C"),
    )

    fun generate(
        type: IdTemplateType,
        seed: Long = System.currentTimeMillis(),
        now: LocalDate = LocalDate.now(),
    ): IdCardDetails {
        val rng = Random(seed)
        val (suburb, state) = suburbs[rng.nextInt(suburbs.size)]
        val postcode = postcodes[state]?.random(rng) ?: "2000"
        val first = firstNames[rng.nextInt(firstNames.size)]
        val last = lastNames[rng.nextInt(lastNames.size)]
        val streetNo = rng.nextInt(1, 220)
        val street = streets[rng.nextInt(streets.size)]
        val adultYears = if (type.requires18Plus) rng.nextInt(18, 55) else rng.nextInt(16, 45)
        val dob = now.minusYears(adultYears.toLong()).minusDays(rng.nextInt(0, 360).toLong())
        val issue = now.minusDays(rng.nextInt(10, 500).toLong())
        val expiry = issue.plusYears(if (type.requires18Plus) 5 else 2)
        val org = orgs[type]?.random(rng) ?: "Pirax Sample Org"
        val role = roles[type]?.random(rng) ?: "Member"
        val phone = "04${rng.nextInt(10,99)} ${rng.nextInt(100,999)} ${rng.nextInt(100,999)}"
        val email = "${first.lowercase()}.${last.lowercase()}@example.com.au"

        return IdCardDetails(
            templateType = type,
            fullName = "$first $last",
            dateOfBirth = AuIdFormat.formatDate(dob),
            addressLine1 = "$streetNo $street",
            suburb = suburb,
            state = state,
            postcode = postcode,
            idNumber = AuIdFormat.generateIdNumber(type, seed),
            issueDate = AuIdFormat.formatDate(issue),
            expiryDate = AuIdFormat.formatDate(expiry),
            organisation = org,
            titleOrRole = role,
            phone = phone,
            email = email,
            emergencyContact = "04${rng.nextInt(10,99)} ${rng.nextInt(100,999)} ${rng.nextInt(100,999)}",
            signature = "$first $last",
            cardColourHex = when (type) {
                IdTemplateType.AGE_PROOF_18_PLUS -> IdCardColours.AGE_PROOF
                IdTemplateType.DRIVER_STYLE_NOVELTY -> IdCardColours.DRIVER_STYLE
                IdTemplateType.EMPLOYEE -> IdCardColours.EMPLOYEE
                IdTemplateType.STUDENT -> IdCardColours.STUDENT
                IdTemplateType.VISITOR -> IdCardColours.VISITOR
                IdTemplateType.MEMBERSHIP -> IdCardColours.MEMBERSHIP
                IdTemplateType.VOLUNTEER -> IdCardColours.VOLUNTEER
            },
            showQr = false,
            seed = seed,
        )
    }
}

private fun <T> List<T>.random(rng: Random): T = this[rng.nextInt(size)]
