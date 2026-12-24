package com.desiigna.statement.data

import com.desiigna.statement.data.DataPools.nextElement
import com.desiigna.statement.data.DataPools.nextAmount
import com.desiigna.statement.data.DataPools.nextCustomerId
import com.desiigna.statement.data.DataPools.nextIFSC
import com.desiigna.statement.data.DataPools.nextPincode
import com.desiigna.statement.data.DataPools.nextAccount
import kotlin.random.Random

object StatementGenerator {

    private fun Random.nextDateInRange(from: java.time.LocalDate, to: java.time.LocalDate): String {
        val days = java.time.temporal.ChronoUnit.DAYS.between(from, to).toInt() + 1
        val d = from.plusDays(nextInt(days))
        return java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy").format(d)
    }

    fun generate(details: AccountDetails, random: Random = Random): Statement {
        val from = java.time.LocalDate.parse(
            details.fromDate, java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"))
        val to = java.time.LocalDate.parse(
            details.toDate, java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"))

        val dayCount = java.time.temporal.ChronoUnit.DAYS.between(from, to).toInt() + 1
        val txnCount = random.nextInt(dayCount / 3 + 1, dayCount / 2 + 2).coerceAtLeast(3)
        val dates = mutableListOf<java.time.LocalDate>()
        var cursor = from
        while (dates.size < txnCount && !cursor.isAfter(to)) {
            if (random.nextBoolean()) dates.add(cursor)
            cursor = cursor.plusDays(1)
        }
        dates = dates.sorted()

        var balance = details.openingBalance
        var totalDebit = 0.0
        var totalCredit = 0.0
        val transactions = mutableListOf<Transaction>()

        for (i in dates.indices) {
            val date = dates[i]
            val dateStr = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy").format(date)
            val isCredit = random.nextBoolean() && i > 0 || i == 0 && random.nextBoolean()

            val particulars: String
            val refNo: String
            var debit: Double? = null
            var credit: Double? = null

            when {
                isCredit -> {
                    particulars = Descriptors.Credit.nextElement(random)
                    credit = nextAmount(500, 40000)
                    balance += credit!!
                    totalCredit += credit!!
                }
                random.nextBoolean() -> {
                    particulars = Merchants.UPI.nextElement(random)
                    debit = nextAmount(50, 3000)
                    balance -= debit!!
                    totalDebit += debit!!
                }
                random.nextBoolean() -> {
                    particulars = Merchants.POS.nextElement(random)
                    debit = nextAmount(100, 5000)
                    balance -= debit!!
                    totalDebit += debit!!
                }
                random.nextBoolean() -> {
                    particulars = Merchants.ATM.nextElement(random)
                    debit = nextAmount(500, 10000)
                    balance -= debit!!
                    totalDebit += debit!!
                }
                else -> {
                    particulars = Descriptors.Debit.nextElement(random)
                    debit = nextAmount(200, 8000)
                    balance -= debit!!
                    totalDebit += debit!!
                }
            }

            refNo = when {
                particulars.contains("UPI") -> "UPI${random.nextInt(100000000, 999999999)}"
                particulars.contains("ATM") -> "ATM${random.nextInt(100000, 999999)}"
                particulars.contains("NEFT") -> "NEFT${random.nextInt(1000000, 9999999)}"
                else -> "REF${random.nextInt(100000, 999999)}"
            }

            transactions.add(Transaction(dateStr, particulars, refNo, debit, credit, balance))
        }

        return Statement(
            details = details,
            transactions = transactions,
            closingBalance = balance,
            totalDebit = totalDebit,
            totalCredit = totalCredit,
        )
    }

    fun randomize(details: AccountDetails): AccountDetails {
        val random = Random
        val template = findTemplate(details.bankTemplateId)
        val holder = if (details.accountHolder.isBlank()) {
            "${Names.First.nextElement(random)} ${Names.Last.nextElement(random)}"
        } else details.accountHolder
        val city = if (details.city.isBlank()) template.defaultCity else details.city
        val state = if (details.state.isBlank()) template.defaultState else details.state
        val branch = if (details.branch.isBlank()) template.defaultBranch else details.branch
        val area = Locations.Areas.nextElement(random)
        return details.copy(
            bankTemplateId = template.id,
            accountHolder = holder,
            accountNumber = if (details.accountNumber.isBlank()) nextAccount(template.accountPrefix)
            else details.accountNumber,
            ifsc = if (details.ifsc.isBlank()) nextIFSC(template.ifscPrefix) else details.ifsc,
            branch = branch,
            city = city,
            state = state,
            customerId = if (details.customerId.isBlank()) nextCustomerId() else details.customerId,
            addressLine1 = if (details.addressLine1.isBlank()) "$area, ${random.nextInt(1, 200)} Main Road"
            else details.addressLine1,
            addressLine2 = if (details.addressLine2.isBlank()) "${Locations.Cities.nextElement(random)}, $city"
            else details.addressLine2,
            pincode = if (details.pincode.isBlank()) nextPincode() else details.pincode,
        )
    }
}
