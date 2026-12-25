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

    fun generate(details: AccountDetails, options: StatementGenerator.GenerationOptions = StatementGenerator.GenerationOptions()): Statement {
        return StatementGenerator.generate(details, options = options)
    }

    fun generateFromMonthlyIncome(
        monthlyIncome: Double,
        templateId: String = "cba",
        options: StatementGenerator.GenerationOptions = StatementGenerator.GenerationOptions(),
    ): Statement {
        return StatementGenerator.generateFromMonthlyIncome(monthlyIncome, templateId, options = options)
    }

    fun randomize(details: AccountDetails): AccountDetails {
        return StatementGenerator.randomize(details)
    }

    /** Validate BSB (XXX-XXX) and account number (6-9 digits). */
    fun validateBankDetails(details: AccountDetails): Boolean {
        return validateBsb(details.bsb) && validateAccountNumber(details.accountNumber)
    }

    /** Returns a human-readable error message, or null if all bank fields are valid. */
    fun bankDetailsError(details: AccountDetails): String? {
        val bsbErr = bsbError(details.bsb)
        if (bsbErr != null) return bsbErr
        return accountNumberError(details.accountNumber)
    }
}
