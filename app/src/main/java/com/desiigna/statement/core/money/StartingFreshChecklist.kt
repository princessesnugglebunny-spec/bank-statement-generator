package com.desiigna.statement.core.money

data class ChecklistItem(val id: String, val label: String, val detail: String)

object StartingFreshChecklist {
    const val FACT_PREFIX = "checklist.starting_fresh."

    val items: List<ChecklistItem> = listOf(
        ChecklistItem("bank_account", "Open a safe bank account", "Choose a bank/branch you can reach; bring ID and ask about fee-free options."),
        ChecklistItem("secure_phone", "Secure your phone and accounts", "New passcode, turn on screen lock, update Apple/Google password, enable 2-step verification."),
        ChecklistItem("id_docs", "Replace key ID documents", "Start with Medicare/bank card/driver licence as needed; keep copies in a safe place."),
        ChecklistItem("income_plan", "Confirm income and Centrelink/MyGov access", "Check myGov/Centrelink/bank details are yours and contact numbers are updated."),
        ChecklistItem("bills_list", "List bills and due dates", "Rent, phone, utilities, debts — note amounts and due dates so nothing surprises you."),
        ChecklistItem("safety_plan", "Make a safety/contact plan", "Trusted person, emergency numbers, and a safe place for important documents."),
    )

    fun isDone(facts: Map<String, String>, id: String): Boolean = facts[FACT_PREFIX + id] == "1"

    fun mark(facts: MutableMap<String, String>, id: String, done: Boolean) {
        facts[FACT_PREFIX + id] = if (done) "1" else "0"
    }

    fun summary(facts: Map<String, String>): String {
        val done = items.count { isDone(facts, it.id) }
        return "$done/${items.size} steps done"
    }
}
