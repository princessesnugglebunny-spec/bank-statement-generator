package com.desiigna.statement.data

import com.desiigna.statement.core.au.AuAbn
import com.desiigna.statement.core.au.AuDate
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.util.UUID
import kotlin.math.roundToLong

enum class PayslipTemplate(val label: String) {
    GENERIC("Generic"),
    PROFESSIONAL("Professional"),
}

data class Payslip(
    val id: String = UUID.randomUUID().toString(),
    val template: PayslipTemplate = PayslipTemplate.GENERIC,
    val accentHex: String = "#2F6F6A",
    val logoUri: String? = null,

    val employerName: String = "",
    val employerTradingName: String = "",
    val employerAbn: String = "",
    val employerAddress: String = "",
    val employerPhone: String = "",
    val employerEmail: String = "",

    val employeeName: String = "",
    val employeeAddress: String = "",
    val employmentType: String = "Casual",
    val payFrequency: String = "Weekly",

    val periodStart: String = "",
    val periodEnd: String = "",
    val payDate: String = "",

    val hours: Double = 0.0,
    val hourlyRateCents: Long = 0,
    val overtimeHours: Double = 0.0,
    val overtimeRateCents: Long = 0,
    val allowancesCents: Long = 0,
    val otherDeductionsCents: Long = 0,
    val taxWithheldCents: Long = 0,
    val superCents: Long = 0,
    val superFund: String = "",

    val ytdGrossCents: Long = 0,
    val ytdTaxCents: Long = 0,
    val ytdSuperCents: Long = 0,

    val paymentMethod: String = "Bank transfer",
    val bsb: String = "",
    val accountNumber: String = "",
    val paymentReference: String = "",
    val notes: String = "",
) {
    val ordinaryCents: Long get() = (hours * hourlyRateCents).roundToLong()
    val overtimeCents: Long get() = (overtimeHours * overtimeRateCents).roundToLong()
    val grossCents: Long get() = ordinaryCents + overtimeCents + allowancesCents
    val netCents: Long get() = grossCents - otherDeductionsCents - taxWithheldCents

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id); put("template", template.name); put("accentHex", accentHex); put("logoUri", logoUri)
        put("employerName", employerName); put("employerTradingName", employerTradingName); put("employerAbn", employerAbn)
        put("employerAddress", employerAddress); put("employerPhone", employerPhone); put("employerEmail", employerEmail)
        put("employeeName", employeeName); put("employeeAddress", employeeAddress); put("employmentType", employmentType); put("payFrequency", payFrequency)
        put("periodStart", periodStart); put("periodEnd", periodEnd); put("payDate", payDate)
        put("hours", hours); put("hourlyRateCents", hourlyRateCents); put("overtimeHours", overtimeHours); put("overtimeRateCents", overtimeRateCents)
        put("allowancesCents", allowancesCents); put("otherDeductionsCents", otherDeductionsCents); put("taxWithheldCents", taxWithheldCents); put("superCents", superCents); put("superFund", superFund)
        put("ytdGrossCents", ytdGrossCents); put("ytdTaxCents", ytdTaxCents); put("ytdSuperCents", ytdSuperCents)
        put("paymentMethod", paymentMethod); put("bsb", bsb); put("accountNumber", accountNumber); put("paymentReference", paymentReference); put("notes", notes)
    }

    companion object {
        fun fromJson(o: JSONObject): Payslip = Payslip(
            id = o.optString("id", UUID.randomUUID().toString()),
            template = runCatching { PayslipTemplate.valueOf(o.optString("template", "GENERIC")) }.getOrDefault(PayslipTemplate.GENERIC),
            accentHex = o.optString("accentHex", "#2F6F6A"),
            logoUri = o.optString("logoUri").takeIf { it.isNotBlank() },
            employerName = o.optString("employerName"),
            employerTradingName = o.optString("employerTradingName"),
            employerAbn = o.optString("employerAbn"),
            employerAddress = o.optString("employerAddress"),
            employerPhone = o.optString("employerPhone"),
            employerEmail = o.optString("employerEmail"),
            employeeName = o.optString("employeeName"),
            employeeAddress = o.optString("employeeAddress"),
            employmentType = o.optString("employmentType", "Casual"),
            payFrequency = o.optString("payFrequency", "Weekly"),
            periodStart = o.optString("periodStart"),
            periodEnd = o.optString("periodEnd"),
            payDate = o.optString("payDate"),
            hours = o.optDouble("hours", 0.0),
            hourlyRateCents = o.optLong("hourlyRateCents"),
            overtimeHours = o.optDouble("overtimeHours", 0.0),
            overtimeRateCents = o.optLong("overtimeRateCents"),
            allowancesCents = o.optLong("allowancesCents"),
            otherDeductionsCents = o.optLong("otherDeductionsCents"),
            taxWithheldCents = o.optLong("taxWithheldCents"),
            superCents = o.optLong("superCents"),
            superFund = o.optString("superFund"),
            ytdGrossCents = o.optLong("ytdGrossCents"),
            ytdTaxCents = o.optLong("ytdTaxCents"),
            ytdSuperCents = o.optLong("ytdSuperCents"),
            paymentMethod = o.optString("paymentMethod", "Bank transfer"),
            bsb = o.optString("bsb"),
            accountNumber = o.optString("accountNumber"),
            paymentReference = o.optString("paymentRef", o.optString("paymentReference")),
            notes = o.optString("notes"),
        )
    }
}

object PayslipValidator {
    fun validate(p: Payslip): List<String> {
        val errors = mutableListOf<String>()
        if (p.employerName.isBlank()) errors += "Employer name is required"
        if (p.employeeName.isBlank()) errors += "Employee name is required"
        if (p.periodStart.isBlank() || p.periodEnd.isBlank()) errors += "Pay period is required"
        if (AuDate.parse(p.periodStart) == null || AuDate.parse(p.periodEnd) == null) errors += "Pay period dates must be valid AU dates"
        if (p.employerAbn.isNotBlank() && !AuAbn.isValid(p.employerAbn)) errors += "Employer ABN checksum does not match"
        if (p.hours < 0 || p.overtimeHours < 0) errors += "Hours cannot be negative"
        if (p.hourlyRateCents < 0) errors += "Hourly rate cannot be negative"
        if (p.grossCents <= 0) errors += "Gross pay must be greater than $0"
        return errors
    }
}

object PayslipGenerator {
    /** 3 weekly Mon-Sun payslips starting the Monday 3 weeks before the current week's Monday. */
    fun generateThree(
        base: Payslip,
        now: LocalDate = LocalDate.now(),
    ): List<Payslip> {
        val currentMonday = now.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val anchorMonday = currentMonday.minusWeeks(3)
        var ytdGross = base.ytdGrossCents
        var ytdTax = base.ytdTaxCents
        var ytdSuper = base.ytdSuperCents
        return (0..2).map { i ->
            val start = anchorMonday.plusWeeks(i.toLong())
            val end = start.plusDays(6)
            val slip = base.copy(
                id = UUID.randomUUID().toString(),
                periodStart = AuDate.format(start),
                periodEnd = AuDate.format(end),
                payDate = AuDate.format(end),
            )
            ytdGross += slip.grossCents
            ytdTax += slip.taxWithheldCents
            ytdSuper += slip.superCents
            slip.copy(
                ytdGrossCents = ytdGross,
                ytdTaxCents = ytdTax,
                ytdSuperCents = ytdSuper,
                paymentReference = if (base.paymentReference.isBlank()) "PAY-${end.toString().replace("-", "")}" else base.paymentReference,
            )
        }
    }

    fun magicCalc(base: Payslip, superRatePercent: Double = 11.5): Payslip {
        val gross = (base.hours * base.hourlyRateCents).roundToLong() + (base.overtimeHours * base.overtimeRateCents).roundToLong() + base.allowancesCents
        val superCents = ((gross * superRatePercent) / 100.0).roundToLong()
        return base.copy(superCents = superCents)
    }
}
