package com.desiigna.statement.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt
import kotlin.random.Random

private val DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy")

private data class RawTxn(
    val date: LocalDate,
    val particulars: String,
    val refNo: String,
    val debit: Double?,
    val credit: Double?,
)

/**
 * Generates legitimate-looking Australian bank statements.
 *
 * Two entry points:
 * - [generate]: fully randomized statement from user-supplied [AccountDetails].
 * - [generateFromMonthlyIncome]: "magic" one-touch generator. Enter a monthly
 *   income and get a 30-day statement where salary, bills, and merchant spend
 *   all scale proportionally, with merchant class ranked to income tier.
 */
object StatementGenerator {

    // ========================================================================
    // region Randomized generation from AccountDetails
    // ========================================================================

    data class GenerationOptions(
        val seed: Long? = null,
        val deterministic: Boolean = true,
        val weekendBias: Boolean = true,
        val roundCents: Boolean = false,
        val payCadenceDays: Int = 14, // 14 = fortnightly (common AU cadence)
        val density: Double = 1.0,
        val merchantPool: List<String>? = null, // when set, used for discretionary spend
    )

    fun generate(
        details: AccountDetails,
        random: Random = Random,
        options: GenerationOptions = GenerationOptions(),
    ): Statement {
        val rng = if (options.deterministic) Random(resolveSeed(details, options.seed)) else random
        val normalized = randomize(details, rng)
        val from = LocalDate.parse(normalized.fromDate, DATE_FMT)
        val to = LocalDate.parse(normalized.toDate, DATE_FMT)

        val recurring = buildRecurring(from, to, rng, options, normalized)
        val oneOff = buildOneOff(from, to, rng, options, normalized)

        val all = (recurring + oneOff).sortedBy { it.date }

        var balance = normalized.openingBalance.coerceAtLeast(0.0)
        var totalDebit = 0.0
        var totalCredit = 0.0
        val transactions = mutableListOf<Transaction>()

        for (raw in all) {
            val debit = normalizeAmount(raw.debit, options.roundCents)
            val credit = normalizeAmount(raw.credit, options.roundCents)

            // Running-balance guard: never let balance drop below a small
            // overdraft allowance (-$50). Debits that would breach it are skipped.
            if (debit != null && balance - debit < -50.0) {
                continue
            }

            if (debit != null) {
                balance -= debit
                totalDebit += debit
            }
            if (credit != null) {
                balance += credit
                totalCredit += credit
            }

            transactions.add(
                Transaction(
                    DATE_FMT.format(raw.date),
                    raw.particulars,
                    raw.refNo,
                    debit,
                    credit,
                    round2(balance),
                )
            )
        }

        return Statement(
            details = normalized,
            transactions = transactions,
            closingBalance = round2(balance),
            totalDebit = round2(totalDebit),
            totalCredit = round2(totalCredit),
        )
    }

    private fun resolveSeed(details: AccountDetails, explicit: Long?): Long {
        if (explicit != null) return explicit
        val key = listOf(
            details.bankTemplateId, details.accountHolder, details.accountNumber,
            details.bsb, details.fromDate, details.toDate, details.openingBalance.toString(),
            details.city, details.state, details.postcode
        ).joinToString("|")
        return key.hashCode().toLong() * 31L + details.openingBalance.toBits()
    }

    private fun normalizeAmount(value: Double?, roundCents: Boolean): Double? {
        value ?: return null
        val v = if (roundCents) kotlin.math.round(value) else round2(value)
        return round2(v)
    }

    private fun round2(v: Double): Double = (v * 100.0).roundToInt() / 100.0
    // endregion

    // ========================================================================
    // region Magic income-based generation
    // ========================================================================

    /**
     * Generates a 30-day statement from a single monthly income figure.
     *
     * Salary (fortnightly credits), rent/mortgage (~35% of income), bills
     * (~15%), and discretionary spend (~40%) are derived from the income.
     * Merchant selection is ranked to income tier: a higher monthly income
     * produces higher-class businesses on the statement.
     */
    fun generateFromMonthlyIncome(
        monthlyIncome: Double,
        templateId: String = "cba",
        random: Random = Random,
        options: GenerationOptions = GenerationOptions(),
    ): Statement {
        require(monthlyIncome > 0) { "Monthly income must be positive" }
        val baseNow = LocalDate.now()
        val to = if (options.deterministic) LocalDate.of(2026, 1, 31) else baseNow
        val from = to.minusDays(29)
        val rng = if (options.deterministic) {
            val seed = options.seed ?: (monthlyIncome.toBits() xor templateId.hashCode().toLong() * 31L xor options.payCadenceDays.toLong() xor (options.density * 1000).toLong())
            Random(seed)
        } else random
        val tier = incomeTier(monthlyIncome)
        val merchantPool = options.merchantPool?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() } ?: MerchantsAU.forIncome(monthlyIncome)

        val opening = round2(monthlyIncome * randomBetween(rng, 0.15, 0.35)) // starting savings buffer
        var balance = opening
        var totalDebit = 0.0
        var totalCredit = 0.0
        val txns = mutableListOf<RawTxn>()

        // --- Salary: pay cadence (real-world AU: fortnightly common) ---
        val cadence = options.payCadenceDays.coerceIn(7, 30)
        val payAmount = round2(monthlyIncome * (cadence / 30.0))
        var payCursor = from.plusDays(2)
        while (!payCursor.isAfter(to)) {
            txns.add(RawTxn(payCursor, "OSKO CR-SALARY", "SAL${rng.nextInt(1000000,9999999)}", null, normalizeAmount(payAmount, options.roundCents)))
            payCursor = payCursor.plusDays(cadence.toLong())
        }
        // --- Rent/mortgage (ABS-informed housing share band) ---
        val rentAmount = round2(monthlyIncome * randomBetween(rng, 0.28, 0.38))
        txns.add(RawTxn(from.plusDays(1), "OSKO-RENT", "RENT${rng.nextInt(100000,999999)}", normalizeAmount(rentAmount, options.roundCents), null))
        // --- Bills/utilities/transport/phone (real-world essentials mix) ---
        val essentials = listOf(
            "BPAY-UTILITIES" to round2(monthlyIncome * randomBetween(rng, 0.03, 0.06)),
            "DIRECT DEBIT-MOBILE" to round2(randomBetween(rng, 45.0, 120.0)),
            "DIRECT DEBIT-INSURANCE" to round2(monthlyIncome * randomBetween(rng, 0.01, 0.04)),
            "TRANSPORT-TOP UP" to round2(randomBetween(rng, 30.0, 180.0)),
        )
        essentials.forEachIndexed { i, (name, amt) ->
            txns.add(RawTxn(from.plusDays((3 + i * 4).toLong()), name, buildRefNo(name, rng), normalizeAmount(amt, options.roundCents), null))
        }
        // --- Discretionary spend: behaviour-driven (weekend bias, tier-ranked merchants) ---
        val dayCount = 30
        val targetCount = (28 * options.density).roundToInt().coerceIn(12, 70)
        var guard = 0
        while (txns.count { it.debit != null } < targetCount && guard++ < 500) {
            val date = from.plusDays(rng.nextInt(dayCount).toLong())
            val weekend = date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY
            val keep = if (options.weekendBias && weekend) 0.75 else 0.48
            if (rng.nextDouble() > keep) continue
            val amount = when (tier) {
                IncomeTier.Low -> if (rng.nextInt(100) < 75) randomBetween(rng, 6.0, 120.0) else randomBetween(rng, 120.0, 500.0)
                IncomeTier.Medium -> if (rng.nextInt(100) < 65) randomBetween(rng, 10.0, 240.0) else randomBetween(rng, 240.0, 1200.0)
                IncomeTier.High -> if (rng.nextInt(100) < 55) randomBetween(rng, 20.0, 500.0) else randomBetween(rng, 500.0, 2800.0)
                IncomeTier.Premium -> if (rng.nextInt(100) < 45) randomBetween(rng, 60.0, 1200.0) else randomBetween(rng, 1200.0, 7500.0)
            }
            val merchant = merchantPool[rng.nextInt(merchantPool.size)]
            txns.add(RawTxn(date, merchant, "REF${rng.nextInt(100000,999999)}", normalizeAmount(amount, options.roundCents), null))
        }

        // --- Sort, guard, finalize ---
        val sorted = txns.sortedBy { it.date }
        var currentBalance = balance
        val finalTxns = mutableListOf<Transaction>()
        for (raw in sorted) {
            val debit = normalizeAmount(raw.debit, options.roundCents)
            val credit = normalizeAmount(raw.credit, options.roundCents)
            if (debit != null && currentBalance - debit < -50.0) {
                continue
            }
            debit?.let { currentBalance -= it; totalDebit += it }
            credit?.let { currentBalance += it; totalCredit += it }
            finalTxns.add(
                Transaction(
                    DATE_FMT.format(raw.date),
                    raw.particulars,
                    raw.refNo,
                    debit,
                    credit,
                    round2(currentBalance),
                )
            )
        }

        val baseDetails = AccountDetails.initial().copy(
            bankTemplateId = templateId,
            fromDate = DATE_FMT.format(from),
            toDate = DATE_FMT.format(to),
            openingBalance = opening,
        )

        // Use randomized AU holder/location; keep generated period/balance/bank.
        val randomized = randomize(baseDetails, rng).copy(
            bankTemplateId = templateId,
            fromDate = DATE_FMT.format(from),
            toDate = DATE_FMT.format(to),
            openingBalance = opening,
        )

        return Statement(
            details = randomized,
            transactions = finalTxns,
            closingBalance = round2(currentBalance),
            totalDebit = round2(totalDebit),
            totalCredit = round2(totalCredit),
        )
    }

    private fun randomBetween(random: Random, min: Double, max: Double): Double = min + (max - min) * random.nextDouble()

    // endregion

    // ========================================================================
    // region Helpers shared by both generators
    // ========================================================================

    private fun buildRecurring(
        from: LocalDate,
        to: LocalDate,
        random: Random,
        options: GenerationOptions = GenerationOptions(),
        details: AccountDetails? = null,
    ): List<RawTxn> {
        val txns = mutableListOf<RawTxn>()
        val base = (details?.openingBalance ?: 5000.0).coerceAtLeast(1000.0)
        val incomeEstimate = (base / 0.25).coerceIn(2000.0, 30000.0)
        val salaryAmount = round2(incomeEstimate / (30.0 / options.payCadenceDays.coerceIn(7, 30)))
        val rentAmount = round2(incomeEstimate * random.nextDouble(0.28, 0.38))
        val utilities = round2(incomeEstimate * random.nextDouble(0.03, 0.06))
        val phone = round2(random.nextAmount(45, 120))
        val subscription = round2(random.nextAmount(10, 35))
        val gym = round2(random.nextAmount(25, 120))

        txns += recurringSeries(from, to, 0, options.payCadenceDays, "OSKO CR-SALARY", salaryAmount, true, random)
        txns += recurringSeries(from, to, 1, 30, "OSKO-RENT", rentAmount, false, random)
        txns += recurringSeries(from, to, 3, 30, "BPAY-UTILITIES", utilities, false, random)
        txns += recurringSeries(from, to, 5, 30, "DIRECT DEBIT-STREAMING", subscription, false, random)
        txns += recurringSeries(from, to, 7, 30, "DIRECT DEBIT-MOBILE", phone, false, random)
        txns += recurringSeries(from, to, 10, 30, "DIRECT DEBIT-GYM MEMBERSHIP", gym, false, random)
        return txns
    }

    private fun recurringSeries(
        from: LocalDate,
        to: LocalDate,
        startOffset: Int,
        intervalDays: Int,
        particulars: String,
        amount: Double,
        isCredit: Boolean,
        random: Random,
    ): List<RawTxn> {
        val txns = mutableListOf<RawTxn>()
        var cursor = from.plusDays(startOffset.toLong())
        while (!cursor.isAfter(to)) {
            txns.add(
                RawTxn(
                    date = cursor,
                    particulars = particulars,
                    refNo = buildRefNo(particulars, random),
                    debit = if (isCredit) null else amount,
                    credit = if (isCredit) amount else null,
                )
            )
            cursor = cursor.plusDays(intervalDays.toLong())
        }
        return txns
    }

    private fun buildOneOff(
        from: LocalDate,
        to: LocalDate,
        random: Random,
        options: GenerationOptions = GenerationOptions(),
        details: AccountDetails? = null,
    ): List<RawTxn> {
        val txns = mutableListOf<RawTxn>()
        val dayCount = (to.toEpochDay() - from.toEpochDay()).toInt() + 1
        val monthlyIncome = ((details?.openingBalance ?: 5000.0) / 0.25).coerceIn(2000.0, 30000.0)
        val tier = incomeTier(monthlyIncome)
        val merchants = options.merchantPool?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() } ?: MerchantsAU.forIncome(monthlyIncome)

        val baseCount = (dayCount * 0.9 * options.density).roundToInt().coerceIn(8, 90)
        val txnCount = random.nextInt((baseCount * 0.8).roundToInt().coerceAtLeast(6), (baseCount * 1.2).roundToInt().coerceAtLeast(8) + 1)

        fun weightedAmount(): Double = when (tier) {
            IncomeTier.Low -> if (random.nextInt(100) < 75) random.nextAmount(5, 120) else random.nextAmount(120, 450)
            IncomeTier.Medium -> if (random.nextInt(100) < 65) random.nextAmount(10, 220) else random.nextAmount(220, 900)
            IncomeTier.High -> if (random.nextInt(100) < 55) random.nextAmount(20, 450) else random.nextAmount(450, 2200)
            IncomeTier.Premium -> if (random.nextInt(100) < 45) random.nextAmount(50, 900) else random.nextAmount(900, 6000)
        }

        while (txns.size < txnCount) {
            val date = from.plusDays(random.nextInt(dayCount).toLong())
            val weekend = date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY
            val keepChance = if (options.weekendBias && weekend) 0.72 else 0.45
            if (random.nextDouble() > keepChance) continue

            val amount = weightedAmount()
            val isDebit = random.nextInt(100) < 78
            val merchant = merchants[random.nextInt(merchants.size)]
            val channel = when {
                merchant.contains("Transfer", true) || merchant.contains("Osko", true) -> "OSKO "
                merchant.contains("BPAY", true) -> "BPAY "
                merchant.contains("Salary", true) || merchant.contains("Payroll", true) -> ""
                random.nextInt(100) < 35 -> "EFTPOS "
                random.nextInt(100) < 55 -> "VISA DEBIT "
                else -> ""
            }
            val suffix = if (channel.startsWith("VISA") || channel.startsWith("EFTPOS")) " CARD ${random.nextInt(1000,9999)}" else ""
            val particulars = "$channel$merchant$suffix".trim()
            txns.add(
                RawTxn(
                    date = date,
                    particulars = particulars,
                    refNo = buildRefNo(merchant, random),
                    debit = if (isDebit) amount else null,
                    credit = if (!isDebit) round2(amount * random.nextDouble(0.2, 0.8)) else null,
                )
            )
        }
        return txns
    }

    private fun buildRefNo(particulars: String, random: Random): String {
        return when {
            particulars.contains("SALARY") -> "SAL${random.nextInt(1000000, 9999999)}"
            particulars.contains("RENT") -> "RENT${random.nextInt(100000, 999999)}"
            particulars.contains("BPAY") || particulars.contains("DIRECT DEBIT") ->
                "BPAY${random.nextInt(1000000, 9999999)}"
            else -> "REF${random.nextInt(100000, 999999)}"
        }
    }

    // endregion

    // ========================================================================
    // region Randomize details (AU)
    // ========================================================================

    fun randomize(details: AccountDetails, random: Random = Random): AccountDetails {
        val template = findTemplate(details.bankTemplateId)

        val holder = if (details.accountHolder.isBlank()) {
            "${random.nextElement(NamesAU.First)} ${random.nextElement(NamesAU.Last)}"
        } else details.accountHolder

        val city = if (details.city.isBlank()) template.defaultCity else details.city
        val state = if (details.state.isBlank()) template.defaultState else details.state
        val branch = if (details.branch.isBlank()) template.defaultBranch else details.branch

        val addressLine1 = if (details.addressLine1.isBlank()) {
            random.nextAuAddress(city).substringBefore(",")
        } else details.addressLine1

        val addressLine2 = if (details.addressLine2.isBlank()) {
            random.nextAuAddress(city).substringAfter(",").trim()
        } else details.addressLine2

        val postcode = if (details.postcode.isBlank()) {
            LocationsAU.Postcode[city] ?: template.defaultPostcode
        } else details.postcode

        return details.copy(
            bankTemplateId = template.id,
            accountHolder = holder,
            accountNumber = if (details.accountNumber.isBlank()) random.nextAccountNumber()
            else details.accountNumber,
            bsb = if (details.bsb.isBlank()) random.nextBSB(template.bsbPrefix)
            else details.bsb,
            branch = branch,
            city = city,
            state = state,
            customerId = if (details.customerId.isBlank()) random.nextCustomerId()
            else details.customerId,
            addressLine1 = addressLine1,
            addressLine2 = addressLine2,
            postcode = postcode,
        )
    }
    // endregion
}
