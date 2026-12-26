package com.desiigna.statement.ui

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.desiigna.statement.data.AccountDetails
import com.desiigna.statement.data.Statement
import com.desiigna.statement.data.StatementRecord
import com.desiigna.statement.data.StatementRepository
import com.desiigna.statement.data.StatementStore
import com.desiigna.statement.data.StatementGenerator
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Holds statement editing state, realtime preview, and the local statement library. */
class StatementViewModel(
    private val repository: StatementRepository,
    private val store: StatementStore,
) : ViewModel() {

    var details by mutableStateOf(AccountDetails.initial())
        private set

    var uiState by mutableStateOf<StatementUiState>(StatementUiState.Empty)
        private set

    var bankError by mutableStateOf<String?>(null)
        private set

    var logoUri by mutableStateOf<Uri?>(null)
        private set

    var options by mutableStateOf(StatementGenerator.GenerationOptions())
        private set

    var monthlyIncomeText by mutableStateOf("")
        private set

    var openingBalanceText by mutableStateOf("0.00")
        private set

    var realtimePreview by mutableStateOf(true)
        private set

    var savedRecords by mutableStateOf<List<StatementRecord>>(emptyList())
        private set

    var ozMerchantPool by mutableStateOf<List<String>>(emptyList())
        private set

    private var activeIncome by mutableStateOf<Double?>(null)
    private var previewJob: Job? = null

    fun setSaved(records: List<StatementRecord>) {
        savedRecords = records
    }

    fun restoreDraft() {
        val draft = store.loadDraft() ?: return
        details = draft.first
        openingBalanceText = formatBalanceInput(details.openingBalance)
        monthlyIncomeText = draft.second
        realtimePreview = draft.third
        bankError = repository.bankDetailsError(details)
        scheduleRealtimePreview(force = true, delayMs = 0)
    }

    fun saveCurrent(): StatementRecord? {
        val statement = (uiState as? StatementUiState.Success)?.statement ?: return null
        val record = store.save(statement)
        savedRecords = store.load()
        return record
    }

    fun deleteRecord(record: StatementRecord) {
        store.delete(record)
        savedRecords = store.load()
    }

    fun duplicateRecord(record: StatementRecord) {
        store.save(record.statement)
        savedRecords = store.load()
    }

    fun clearSaved() = store.clear().also { savedRecords = emptyList() }

    fun loadRecord(record: StatementRecord) {
        details = record.statement.details
        openingBalanceText = formatBalanceInput(details.openingBalance)
        uiState = StatementUiState.Success(record.statement)
        activeIncome = null
        monthlyIncomeText = ""
        bankError = repository.bankDetailsError(details)
        persistDraft()
    }

    fun setOpeningBalance(raw: String) {
        openingBalanceText = raw
        val parsed = raw.replace(",", "").replace("$", "").trim().toDoubleOrNull() ?: 0.0
        details = details.copy(openingBalance = parsed)
        bankError = repository.bankDetailsError(details)
        persistDraft()
        scheduleRealtimePreview()
    }

    fun toggleRealtimePreview(enabled: Boolean) {
        realtimePreview = enabled
        persistDraft()
        if (enabled) scheduleRealtimePreview(force = true, delayMs = 0)
    }

    fun updateField(update: (AccountDetails) -> AccountDetails) {
        details = update(details)
        openingBalanceText = formatBalanceInput(details.openingBalance)
        bankError = repository.bankDetailsError(details)
        persistDraft()
        scheduleRealtimePreview()
    }

    fun selectLogoUri(uri: Uri?) {
        logoUri = uri
    }

    fun updateOptions(update: (StatementGenerator.GenerationOptions) -> StatementGenerator.GenerationOptions) {
        options = update(options)
        persistDraft()
        scheduleRealtimePreview(force = true)
    }

    fun setMonthlyIncome(raw: String) {
        monthlyIncomeText = raw
        val income = raw.toDoubleOrNull()
        if (income != null && income > 0) {
            activeIncome = income
            persistDraft()
            scheduleRealtimePreview(force = true)
        }
    }

    fun importParsedStatement(statement: Statement) {
        details = statement.details
        openingBalanceText = formatBalanceInput(details.openingBalance)
        uiState = StatementUiState.Success(statement)
        activeIncome = null
        monthlyIncomeText = ""
        bankError = repository.bankDetailsError(details)
        persistDraft()
    }

    fun applyOzMerchantPool(pool: List<String>) {
        if (ozMerchantPool == pool) return
        ozMerchantPool = pool
        if (realtimePreview) scheduleRealtimePreview(force = true)
    }

    private fun effectiveOptions(): StatementGenerator.GenerationOptions =
        options.copy(merchantPool = ozMerchantPool.takeIf { it.isNotEmpty() })

    private fun scheduleRealtimePreview(force: Boolean = false, delayMs: Long = 350) {
        if (!realtimePreview || (!options.deterministic && !force)) return
        if (repository.bankDetailsError(details) != null) return
        previewJob?.cancel()
        previewJob = viewModelScope.launch {
            delay(delayMs)
            val opts = effectiveOptions()
            val result = activeIncome?.let { income ->
                runCatching {
                    repository.generateFromMonthlyIncome(income, details.bankTemplateId, opts)
                        .copy(details = details)
                }
            } ?: runCatching { repository.generate(details, opts) }
            result.onSuccess { uiState = StatementUiState.Success(it) }
        }
    }

    fun generate() {
        previewJob?.cancel()
        activeIncome = null
        monthlyIncomeText = ""
        bankError = repository.bankDetailsError(details)
        val err = bankError
        if (err != null) {
            uiState = StatementUiState.Error(err)
            return
        }
        uiState = StatementUiState.Loading
        viewModelScope.launch {
            try {
                uiState = StatementUiState.Success(repository.generate(details, effectiveOptions()))
            } catch (e: Exception) {
                uiState = StatementUiState.Error(e.message ?: "Generation failed")
            }
        }
    }

    fun generateFromMonthlyIncome(monthlyIncome: Double) {
        previewJob?.cancel()
        activeIncome = monthlyIncome
        monthlyIncomeText = monthlyIncome.toInt().toString()
        bankError = null
        uiState = StatementUiState.Loading
        viewModelScope.launch {
            try {
                val statement = repository.generateFromMonthlyIncome(
                    monthlyIncome,
                    details.bankTemplateId,
                    effectiveOptions(),
                )
                details = statement.details
                uiState = StatementUiState.Success(statement)
            } catch (e: Exception) {
                uiState = StatementUiState.Error(e.message ?: "Income generation failed")
            }
        }
    }

    fun regenerate() = generate()

    private fun persistDraft() {
        runCatching { store.saveDraft(details, monthlyIncomeText, realtimePreview) }
    }

    private fun formatBalanceInput(value: Double): String =
        if (value == value.toLong().toDouble()) value.toLong().toString() else value.toString()

    sealed class StatementUiState {
        object Empty : StatementUiState()
        object Loading : StatementUiState()
        data class Error(val message: String) : StatementUiState()
        data class Success(val statement: Statement) : StatementUiState()
    }
}
