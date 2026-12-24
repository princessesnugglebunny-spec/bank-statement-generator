package com.desiigna.statement.data

/**
 * Repository for generating bank statements.
 *
 * Wraps [StatementGenerator] and validates Australian account details
 * (BSB + account number) before generation. All generation is synchronous;
 * callers should move work off the main thread (e.g. via viewModelScope or
 * coroutines).
 */
class StatementRepository {

    fun generate(details: AccountDetails): Statement {
        val randomized = StatementGenerator.randomize(details)
        return StatementGenerator.generate(randomized)
    }

    fun generateFromMonthlyIncome(
        monthlyIncome: Double,
        templateId: String = "cba",
    ): Statement {
        return StatementGenerator.generateFromMonthlyIncome(monthlyIncome, templateId)
    }

    fun randomize(details: AccountDetails): AccountDetails {
        return StatementGenerator.randomize(details)
    }

    /** Validate BSB (XXX-XXX) and account number (6-9 digits). */
    fun validateBankDetails(details: AccountDetails): Boolean {
        return validateBsb(details.ifsc) && validateAccountNumber(details.accountNumber)
    }

    /** Returns a human-readable error message, or null if all bank fields are valid. */
    fun bankDetailsError(details: AccountDetails): String? {
        val bsbErr = DataPools.bsbError(details.ifsc)
        if (bsbErr != null) return bsbErr
        return DataPools.accountNumberError(details.accountNumber)
    }
}
