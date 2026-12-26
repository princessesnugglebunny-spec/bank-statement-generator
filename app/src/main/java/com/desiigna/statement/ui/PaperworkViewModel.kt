package com.desiigna.statement.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.desiigna.statement.core.au.AuMoney
import com.desiigna.statement.data.IncomeSummary
import com.desiigna.statement.data.IncomeSummaryStore
import com.desiigna.statement.data.IncomeSummaryValidator
import com.desiigna.statement.data.Receipt
import com.desiigna.statement.data.ReceiptStatus
import com.desiigna.statement.data.ReceiptStore
import com.desiigna.statement.data.ProfileFillMapper
import com.desiigna.statement.data.ProfileVault
import com.desiigna.statement.data.ReceiptValidator

/** Holds receipt + income-summary form state and their local libraries. */
class PaperworkViewModel(
    private val receiptStore: ReceiptStore,
    private val incomeStore: IncomeSummaryStore,
) : ViewModel() {
    var savedReceipts by mutableStateOf<List<Receipt>>(emptyList())
        private set
    var savedIncome by mutableStateOf<List<IncomeSummary>>(emptyList())
        private set

    // Receipt form
    var receiptSender by mutableStateOf("")
    var receiptSenderAbn by mutableStateOf("")
    var receiptCustomer by mutableStateOf("")
    var receiptType by mutableStateOf("Payment")
    var receiptStatus by mutableStateOf(ReceiptStatus.COMPLETED)
    var receiptDescription by mutableStateOf("")
    var receiptAmountText by mutableStateOf("")
    var receiptTotalText by mutableStateOf("")
    var receiptError by mutableStateOf<String?>(null)
        private set

    // Income form
    var incomeName by mutableStateOf("")
    var incomePayer by mutableStateOf("")
    var incomePayerAbn by mutableStateOf("")
    var incomeFrom by mutableStateOf("")
    var incomeTo by mutableStateOf("")
    var incomeGrossText by mutableStateOf("")
    var incomeTaxText by mutableStateOf("")
    var incomeSuperText by mutableStateOf("")
    var incomeYtdText by mutableStateOf("")
    var incomeRef by mutableStateOf("")
    var incomeError by mutableStateOf<String?>(null)
        private set

    fun load() {
        savedReceipts = receiptStore.load()
        savedIncome = incomeStore.load()
    }

    fun buildReceipt(): Receipt {
        val amount = parseMoney(receiptAmountText)
        val total = parseMoney(receiptTotalText).takeIf { it > 0 } ?: amount
        return Receipt(
            status = receiptStatus,
            senderName = receiptSender.trim(),
            senderAbn = receiptSenderAbn.trim(),
            customerName = receiptCustomer.trim(),
            type = receiptType,
            description = receiptDescription.trim(),
            amountCents = amount,
            totalCents = total,
        )
    }

    fun saveReceipt(): Receipt? {
        val receipt = buildReceipt()
        val errors = ReceiptValidator.validate(receipt)
        receiptError = errors.firstOrNull()
        val saved = if (errors.isEmpty()) {
            receiptStore.save(receipt)
            load()
            receipt
        } else {
            null
        }
        return saved
    }

    fun deleteReceipt(receipt: Receipt) {
        receiptStore.delete(receipt)
        load()
    }

    fun buildIncome(): IncomeSummary = IncomeSummary(
        personName = incomeName.trim(),
        payerName = incomePayer.trim(),
        payerAbn = incomePayerAbn.trim(),
        periodFrom = incomeFrom.trim(),
        periodTo = incomeTo.trim(),
        grossCents = parseMoney(incomeGrossText),
        taxCents = parseMoney(incomeTaxText),
        superCents = parseMoney(incomeSuperText),
        ytdGrossCents = parseMoney(incomeYtdText),
        paymentRef = incomeRef.trim(),
    )

    fun saveIncome(): IncomeSummary? {
        val summary = buildIncome()
        val errors = IncomeSummaryValidator.validate(summary)
        incomeError = errors.firstOrNull()
        val saved = if (errors.isEmpty()) {
            incomeStore.save(summary)
            load()
            summary
        } else {
            null
        }
        return saved
    }

    fun deleteIncome(summary: IncomeSummary) {
        incomeStore.delete(summary)
        load()
    }

    fun fillReceiptFromVault(vault: ProfileVault) {
        val filled = ProfileFillMapper.applyToReceipt(vault, buildReceipt())
        receiptSender = filled.senderName
        receiptSenderAbn = filled.senderAbn
        receiptCustomer = filled.customerName
    }

    fun fillIncomeFromVault(vault: ProfileVault) {
        val filled = ProfileFillMapper.applyToIncome(vault, buildIncome())
        incomeName = filled.personName
        incomePayer = filled.payerName
        incomePayerAbn = filled.payerAbn
    }

    private fun parseMoney(text: String): Long = AuMoney.parseCents(text) ?: 0L
}
