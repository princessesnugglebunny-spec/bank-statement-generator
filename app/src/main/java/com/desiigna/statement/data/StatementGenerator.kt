package com.desiigna.statement.data

import com.desiigna.statement.data.BANK_TEMPLATES
import com.desiigna.statement.data.findTemplate
import com.desiigna.statement.data.incomeTier
import com.desiigna.statement.data.MerchantsAU
import com.desiigna.statement.data.NamesAU
import com.desiigna.statement.data.nextAccountNumber
import com.desiigna.statement.data.nextAuAddress
import com.desiigna.statement.data.nextBSB
import com.desiigna.statement.data.nextCustomerId
import com.desiigna.statement.data.nextElement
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

    fun generate(details: AccountDetails, random: Random = Random): Statement {
        val template = findTemplate(details.bankTemplateId)

        val from = LocalDate.parse(details.fromDate, DATE_FMT)
        val to = LocalDate.parse(details.toDate, DATE_FMT)

        val recurring = buildRecurring(from, to, details, template, random)
        val oneOff = buildOneOff(from, to, details, template, random)

        val all = (recurring + oneOff).sortedBy { it.date }

        var balance = details.openingBalance.coerceAtLeast(0.0)
        var totalDebit = 0.0
        var totalCredit = 0.0
        val transactions = mutableListOf<Transaction>()

        for (raw in all) {
            var debit = raw.debit
            var credit = raw.credit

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
                    balance,
                )
            )
        }

        return Statement(
            details = details,
            transactions = transactions,
            closingBalance = balance,
            totalDebit = totalDebit,
            totalCredit = totalCredit,
        )
    }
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
    ): Statement {
        require(monthlyIncome > 0) { "Monthly income must be positive" }
        val template = findTemplate(templateId)
        val tier = incomeTier(monthlyIncome)
        val merchantPool = MerchantsAU.forIncome(monthlyIncome, random)

        val to = LocalDate.now()
        val from = to.minusDays(29)

        var balance = monthlyIncome * 0.25 // starting savings buffer
        var totalDebit = 0.0
        var totalCredit = 0.0
        val txns = mutableListOf<RawTxn>()

        // --- Salary: fortnightly credits (2x per month) ---
        val payAmount = monthlyIncome / 2.0
        val payDates = listOf(from.plusDays(2), from.plusDays(16))
            .filter { !it.isAfter(to) && !it.isBefore(from) }
        for (payDate in payDates) {
            txns.add(
                RawTxn(
                    date = payDate,
                    particulars = "OSKO CR-SALARY",
                    refNo = "SAL${random.nextInt(1000000, 9999999)}",
                    debit = null,
                    credit = payAmount,
                )
            )
        }

        // --- Rent / mortgage: ~35% of monthly income, on the 1st ---
        val rentAmount = (monthlyIncome * 0.35)
        val rentDate = from.plusDays(1)
        if (!rentDate.isAfter(to)) {
            txns.add(
                RawTxn(
                    date = rentDate,
                    particulars = "OSKO-RENT",
                    refNo = "RENT${random.nextInt(100000, 999999)}",
                    debit = rentAmount,
                    credit = null,
                )
            )
        }

        // --- Bills: ~15% of income spread across 2-3 dates ---
        val billsAmount = monthlyIncome * 0.15
        val billDates = listOf(from.plusDays(5), from.plusDays(20))
            .filter { !it.isAfter(to) && !it.isBefore(from) }
        val billNames = listOf(
            "BPAY-ELECTRICITY", "BPAY-WATER RATES", "BPAY-INTERNET",
            "BPAY-INSURANCE", "DIRECT DEBIT-PHONE PLAN",
        )
        for ((i, date) in billDates.withIndex()) {
            val amount = billsAmount / billDates.size
            txns.add(
                RawTxn(
                    date = date,
                    particulars = billNames[i % billNames.size],
                    refNo = "BPAY${random.nextInt(1000000, 9999999)}",
                    debit = amount,
                    credit = null,
                )
            )
        }

        // --- Discretionary spend: ~40% of income across 15-25 transactions ---
        val discretionaryBudget = monthlyIncome * 0.40
        val spendTxnCount = random.nextInt(15, 26)
        val basePerTxn = discretionaryBudget / spendTxnCount

        val tierMultiplier = when (tier) {
            IncomeTier.Low -> 0.5
            IncomeTier.Medium -> 1.0
            IncomeTier.High -> 1.8
            IncomeTier.Premium -> 3.0
        }

        val currentTierMerchants = when (tier) {
            IncomeTier.Low -> MerchantsAU.Low
            IncomeTier.Medium -> MerchantsAU.Medium
            IncomeTier.High -> MerchantsAU.High
            IncomeTier.Premium -> MerchantsAU.Premium
        }

        for (i in 0 until spendTxnCount) {
            // Place tier-defining merchants after the first pay day so the
            // balance guard never drops them before salary arrives.
            val dayOffset = if (i < 4 && tier != IncomeTier.Low) random.nextInt(3, 30)
            else random.nextInt(30)
            var date = from.plusDays(dayOffset.toLong())

            // Reduce weekend density slightly
            if (date.dayOfWeek in listOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
                && random.nextInt(100) < 50
            ) {
                continue
            }

            // Guarantee at least a couple of current-tier merchants on the
            // statement so income ranking is visible on every generation.
            val merchant = if (i < 4 && tier != IncomeTier.Low) {
                random.nextElement(currentTierMerchants)
            } else {
                random.nextElement(merchantPool)
            }
            var amount = basePerTxn * random.nextDouble(0.5, 1.5) * tierMultiplier
            amount = (amount * 100).roundToInt() / 100.0
            if (amount < 5.0) amount = 5.0

            txns.add(
                RawTxn(
                    date = date,
                    particulars = merchant,
                    refNo = "REF${random.nextInt(100000, 999999)}",
                    debit = amount,
                    credit = null,
                )
            )
        }

        // --- Sort, guard, finalize ---
        val sorted = txns.sortedBy { it.date }
        var currentBalance = balance
        val finalTxns = mutableListOf<Transaction>()
        for (raw in sorted) {
            if (raw.debit != null && currentBalance - raw.debit < -50.0) {
                continue
            }
            raw.debit?.let { currentBalance -= it; totalDebit += it }
            raw.credit?.let { currentBalance += it; totalCredit += it }
            finalTxns.add(
                Transaction(
                    DATE_FMT.format(raw.date),
                    raw.particulars,
                    raw.refNo,
                    raw.debit,
                    raw.credit,
                    currentBalance,
                )
            )
        }

        val details = AccountDetails.initial().copy(
            bankTemplateId = template.id,
            fromDate = DATE_FMT.format(from),
            toDate = DATE_FMT.format(to),
            openingBalance = monthlyIncome * 0.25,
        )

        return Statement(
            details = details,
            transactions = finalTxns,
            closingBalance = currentBalance,
            totalDebit = totalDebit,
            totalCredit = totalCredit,
        )
    }
    // endregion

    // ========================================================================
    // region Helpers shared by both generators
    // ========================================================================

    private fun buildRecurring(
        from: LocalDate,
        to: LocalDate,
        details: AccountDetails,
        template: BankTemplate,
        random: Random,
    ): List<RawTxn> {
        val txns = mutableListOf<RawTxn>()

        // Salary: fortnightly, credit
        val salaryAmount = random.nextAmount(3000, 7000)
        txns += recurringSeries(
            from = from, to = to, startOffset = 0, intervalDays = 14,
            particulars = "OSKO CR-SALARY",
            amount = salaryAmount, isCredit = true, random = random,
        )

        // Rent: monthly, debit
        val rentAmount = random.nextAmount(1200, 2500)
        txns += recurringSeries(
            from = from, to = to, startOffset = 1, intervalDays = 30,
            particulars = "OSKO-RENT",
            amount = rentAmount, isCredit = false, random = random,
        )

        // Subscription: monthly, debit
        txns += recurringSeries(
            from = from, to = to, startOffset = 5, intervalDays = 30,
            particulars = "DIRECT DEBIT-STREAMING",
            amount = random.nextAmount(10, 25), isCredit = false, random = random,
        )

        // Gym: monthly, debit
        txns += recurringSeries(
            from = from, to = to, startOffset = 10, intervalDays = 30,
            particulars = "DIRECT DEBIT-GYM MEMBERSHIP",
            amount = random.nextAmount(30, 80), isCredit = false, random = random,
        )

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
        details: AccountDetails,
        template: BankTemplate,
        random: Random,
    ): List<RawTxn> {
        val txns = mutableListOf<RawTxn>()
        val dayCount = (to.toEpochDay() - from.toEpochDay()).toInt() + 1

        var txnCount = random.nextInt(dayCount / 4, dayCount / 2 + 1)
            .coerceAtLeast(2).coerceAtMost(40)

        fun weightedAmount(): Double =
            when {
                random.nextInt(100) < 60 -> random.nextAmount(5, 200)
                random.nextInt(100) < 90 -> random.nextAmount(200, 800)
                else -> random.nextAmount(800, 3000)
            }

        while (txns.size < txnCount) {
            val dayOffset = random.nextInt(dayCount)
            var date = from.plusDays(dayOffset.toLong())

            if (date.dayOfWeek in listOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
                && random.nextInt(100) < 60
            ) {
                continue
            }

            val amount = weightedAmount()
            val isDebit = random.nextInt(100) < 55

            txns.add(
                RawTxn(
                    date = date,
                    particulars = random.nextElement(MerchantsAU.Low),
                    refNo = buildRefNo("EFTPOS", random),
                    debit = if (isDebit) amount else null,
                    credit = if (!isDebit) amount else null,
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

    fun randomize(details: AccountDetails): AccountDetails {
        val random = Random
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

        val pincode = if (details.pincode.isBlank()) {
            LocationsAU.Postcode[city] ?: template.defaultPostcode
        } else details.pincode

        return details.copy(
            bankTemplateId = template.id,
            accountHolder = holder,
            accountNumber = if (details.accountNumber.isBlank()) random.nextAccountNumber()
            else details.accountNumber,
            ifsc = if (details.ifsc.isBlank()) random.nextBSB(template.bsbPrefix)
            else details.ifsc,
            branch = branch,
            city = city,
            state = state,
            customerId = if (details.customerId.isBlank()) random.nextCustomerId()
            else details.customerId,
            addressLine1 = addressLine1,
            addressLine2 = addressLine2,
            pincode = pincode,
        )
    }
    // endregion
}
