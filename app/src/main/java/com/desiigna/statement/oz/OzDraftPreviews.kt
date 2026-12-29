package com.desiigna.statement.oz

import org.json.JSONObject

/** Pure argument-to-preview formatters for Oz document draft tools. */
internal fun receiptDraftPreview(args: JSONObject): String {
        val amount = ((args.optDouble("amount", 0.0)) * 100).toLong()
        val total = ((args.optDouble("total", args.optDouble("amount", 0.0))) * 100).toLong()
        val receipt = com.desiigna.statement.data.Receipt(
            senderName = args.optString("senderName"),
            senderAbn = args.optString("abn"),
            customerName = args.optString("customerName"),
            description = args.optString("description"),
            amountCents = amount,
            totalCents = total,
        )
        val errs = com.desiigna.statement.data.ReceiptValidator.validate(receipt)
        return if (errs.isNotEmpty()) "Receipt draft invalid: ${errs.joinToString("; ")}" else {
            "RECEIPT DRAFT PREVIEW\nSender: ${receipt.senderName}\nABN: ${receipt.senderAbn.ifBlank { "(none)" }}\nCustomer: ${receipt.customerName}\nDescription: ${receipt.description.ifBlank { "(none)" }}\nAmount: ${com.desiigna.statement.core.au.AuMoney.formatCents(receipt.amountCents)}\nTotal: ${com.desiigna.statement.core.au.AuMoney.formatCents(receipt.totalCents)}\nUse receipt_draft_create to save."
        }
    }

internal fun incomeDraftPreview(args: JSONObject): String {
        val summary = com.desiigna.statement.data.IncomeSummary(
            personName = args.optString("personName"),
            payerName = args.optString("payerName"),
            payerAbn = args.optString("payerAbn"),
            periodFrom = args.optString("periodFrom"),
            periodTo = args.optString("periodTo"),
            grossCents = ((args.optDouble("gross", 0.0)) * 100).toLong(),
            taxCents = ((args.optDouble("tax", 0.0)) * 100).toLong(),
            superCents = ((args.optDouble("superAmount", 0.0)) * 100).toLong(),
        )
        val errs = com.desiigna.statement.data.IncomeSummaryValidator.validate(summary)
        return if (errs.isNotEmpty()) "Income draft invalid: ${errs.joinToString("; ")}" else {
            "INCOME DRAFT PREVIEW\nPerson: ${summary.personName}\nPayer: ${summary.payerName}\nPeriod: ${summary.periodFrom} to ${summary.periodTo}\nGross: ${com.desiigna.statement.core.au.AuMoney.formatCents(summary.grossCents)}\nTax: ${com.desiigna.statement.core.au.AuMoney.formatCents(summary.taxCents)}\nSuper: ${com.desiigna.statement.core.au.AuMoney.formatCents(summary.superCents)}\nNet: ${com.desiigna.statement.core.au.AuMoney.formatCents(summary.netCents)}\nUse income_draft_create to save."
        }
    }

internal fun payslipDraftPreview(args: JSONObject): String {
        val base = com.desiigna.statement.data.Payslip(
            employeeName = args.optString("employeeName"),
            employerName = args.optString("employerName"),
            employerAbn = args.optString("abn"),
            hours = args.optDouble("hours", 0.0),
            hourlyRateCents = ((args.optDouble("hourlyRate", 0.0)) * 100).toLong(),
            taxWithheldCents = ((args.optDouble("tax", 0.0)) * 100).toLong(),
        )
        val calc = com.desiigna.statement.data.PayslipGenerator.magicCalc(base)
        val slips = com.desiigna.statement.data.PayslipGenerator.generateThree(calc)
        val dates = slips.joinToString(separator = ", ", transform = { it.periodEnd })
        return "PAYSLIP DRAFT PREVIEW\nEmployee: ${calc.employeeName}\nEmployer: ${calc.employerName}\nHours: ${calc.hours} @ ${com.desiigna.statement.core.au.AuMoney.formatCents(calc.hourlyRateCents)}/hr\nGross: ${com.desiigna.statement.core.au.AuMoney.formatCents(calc.grossCents)}\nTax: ${com.desiigna.statement.core.au.AuMoney.formatCents(calc.taxWithheldCents)}\nSuper: ${com.desiigna.statement.core.au.AuMoney.formatCents(calc.superCents)}\nNet: ${com.desiigna.statement.core.au.AuMoney.formatCents(calc.netCents)}\nDates: $dates\nUse payslip_draft_create to save 3 weekly payslips."
    }
