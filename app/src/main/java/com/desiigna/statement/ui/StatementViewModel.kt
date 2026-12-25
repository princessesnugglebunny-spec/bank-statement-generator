package com.desiigna.statement.ui

import androidx.lifecycle.ViewModel
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.desiigna.statement.data.AccountDetails
import com.desiigna.statement.data.Statement
import com.desiigna.statement.data.StatementRepository
import com.desiigna.statement.data.StatementGenerator
import kotlinx.coroutines.launch
import android.net.Uri

/**
 * ViewModel for the statement generation screen.
 *
 * Holds account details, triggers generation via [StatementRepository],
 * and exposes UI state to [MainScreen]. All long-running work is dispatched
 * off the main thread via viewModelScope.
 */
class StatementViewModel(private val repository: StatementRepository) : ViewModel() {

    private val accountDetailsState = mutableStateOf(AccountDetails.initial())
    var details by accountDetailsState

    private val uiStateHolder = mutableStateOf<StatementUiState>(StatementUiState.Empty)
    var uiState by uiStateHolder

    private val errorState = mutableStateOf<String?>(null)
    var bankError by errorState

    private val logoState = mutableStateOf<Uri?>(null)
    var logoUri by logoState

    var options by mutableStateOf(StatementGenerator.GenerationOptions())
        private set

    fun replaceDetails(updated: AccountDetails) {
        details = updated
        bankError = repository.bankDetailsError(updated)
        maybeRealtimePreview()
    }

    fun updateField(update: (AccountDetails) -> AccountDetails) {
        details = update(details)
        bankError = repository.bankDetailsError(details)
        maybeRealtimePreview()
    }

    fun selectLogoUri(uri: Uri?) {
        logoUri = uri
    }

    fun updateOptions(update: (StatementGenerator.GenerationOptions) -> StatementGenerator.GenerationOptions) {
        options = update(options)
        maybeRealtimePreview(force = true)
    }

    private fun maybeRealtimePreview(force: Boolean = false) {
        if (!options.deterministic && !force) return
        val err = repository.bankDetailsError(details)
        if (err != null) return
        runCatching { repository.generate(details, options) }
            .onSuccess { uiState = StatementUiState.Success(it) }
    }

    fun generate() {
        bankError = repository.bankDetailsError(details)
        if (bankError != null) {
            uiState = StatementUiState.Error(bankError!!)
            return
        }
        uiState = StatementUiState.Loading
        viewModelScope.launch {
            try {
                val statement = repository.generate(details, options)
                uiState = StatementUiState.Success(statement)
            } catch (e: Exception) {
                uiState = StatementUiState.Error(e.message ?: "Generation failed")
            }
        }
    }

    fun generateFromMonthlyIncome(monthlyIncome: Double) {
        bankError = null
        uiState = StatementUiState.Loading
        viewModelScope.launch {
            try {
                val statement = repository.generateFromMonthlyIncome(
                    monthlyIncome,
                    details.bankTemplateId,
                    options,
                )
                details = statement.details
                uiState = StatementUiState.Success(statement)
            } catch (e: Exception) {
                uiState = StatementUiState.Error(e.message ?: "Income generation failed")
            }
        }
    }

    fun regenerate() {
        generate()
    }

    sealed class StatementUiState {
        object Empty : StatementUiState()
        object Loading : StatementUiState()
        data class Error(val message: String) : StatementUiState()
        data class Success(val statement: Statement) : StatementUiState()
    }
}
