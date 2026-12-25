package com.desiigna.statement.data

import android.content.Context
import com.desiigna.statement.core.AndroidStorage
import com.desiigna.statement.core.KeyValueStorage
import com.desiigna.statement.core.LocalJsonStore
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** A locally saved statement snapshot. */
data class StatementRecord(
    val id: String,
    val savedAtEpochMs: Long,
    val statement: Statement,
)

/** Local JSON library for generated statements (50-record cap, same contract as saved ID cards). */
class StatementStore(
    private val store: LocalJsonStore,
    private val draftStore: LocalJsonStore,
) {
    constructor(context: Context) : this(
        LocalJsonStore(AndroidStorage(context, "pirax_statements"), "saved_statements_v1"),
        LocalJsonStore(AndroidStorage(context, "pirax_statements"), "draft_statement_v1", maxRecords = 1),
    )
    constructor(store: LocalJsonStore) : this(store, LocalJsonStore(InMemoryKeyValueStorage(), "draft_statement_v1", maxRecords = 1))

    fun load(): List<StatementRecord> = store.load().mapNotNull { runCatching { it.toStatementRecord() }.getOrNull() }

    fun save(statement: Statement): StatementRecord {
        val record = StatementRecord(UUID.randomUUID().toString(), System.currentTimeMillis(), statement)
        val list = listOf(record) + load()
        store.save(list.map { it.toJson() })
        return record
    }

    fun delete(record: StatementRecord) {
        store.save(load().filterNot { it.id == record.id }.map { it.toJson() })
    }

    fun exportJson(): String = org.json.JSONArray(load().map { it.toJson() }).toString(2)

    fun importJson(raw: String) {
        val arr = org.json.JSONArray(raw)
        val imported = (0 until arr.length()).mapNotNull { i ->
            runCatching { arr.getJSONObject(i).toStatementRecord() }.getOrNull()
        }
        val merged = (imported + load()).distinctBy { it.id }.take(50)
        store.save(merged.map { it.toJson() })
    }

    fun clear() {
        store.clear()
        draftStore.clear()
    }

    fun saveDraft(details: AccountDetails, monthlyIncome: String, realtime: Boolean) {
        runCatching { draftStore.save(listOf(details.toDraftJson(monthlyIncome, realtime))) }
    }

    fun loadDraft(): Triple<AccountDetails, String, Boolean>? = runCatching {
        val obj = draftStore.load().firstOrNull() ?: return null
        Triple(obj.toDraftDetails(), obj.optString("monthlyIncome", ""), obj.optBoolean("realtimePreview", true))
    }.getOrNull()
}

private fun AccountDetails.toDraftJson(monthlyIncome: String, realtime: Boolean): JSONObject = JSONObject().apply {
    put("monthlyIncome", monthlyIncome)
    put("realtimePreview", realtime)
    put("bankTemplateId", bankTemplateId)
    put("accountHolder", accountHolder)
    put("accountNumber", accountNumber)
    put("bsb", bsb)
    put("branch", branch)
    put("city", city)
    put("state", state)
    put("customerId", customerId)
    put("addressLine1", addressLine1)
    put("addressLine2", addressLine2)
    put("postcode", postcode)
    put("fromDate", fromDate)
    put("toDate", toDate)
    put("openingBalance", openingBalance)
    put("accountType", accountType)
    put("statementNumber", statementNumber)
    put("customerPhone", customerPhone)
    put("customerEmail", customerEmail)
    put("issueDate", issueDate)
}

private fun JSONObject.toDraftDetails(): AccountDetails = AccountDetails(
    bankTemplateId = optString("bankTemplateId", "cba"),
    accountHolder = optString("accountHolder", ""),
    accountNumber = optString("accountNumber", ""),
    bsb = optString("bsb", ""),
    branch = optString("branch", ""),
    city = optString("city", ""),
    state = optString("state", ""),
    customerId = optString("customerId", ""),
    addressLine1 = optString("addressLine1", ""),
    addressLine2 = optString("addressLine2", ""),
    postcode = optString("postcode", ""),
    fromDate = optString("fromDate", ""),
    toDate = optString("toDate", ""),
    openingBalance = optDouble("openingBalance", 0.0),
    accountType = optString("accountType", "Everyday"),
    statementNumber = optString("statementNumber", ""),
    customerPhone = optString("customerPhone", ""),
    customerEmail = optString("customerEmail", ""),
)

internal class InMemoryKeyValueStorage : KeyValueStorage {
    private val map = mutableMapOf<String, String>()
    override fun get(key: String): String? = map[key]
    override fun put(key: String, value: String) { map[key] = value }
    override fun remove(key: String) { map.remove(key) }
}

private fun StatementRecord.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("savedAtEpochMs", savedAtEpochMs)
    put("statement", JSONObject().apply {
        val d = statement.details
        put("details", JSONObject().apply {
            put("bankTemplateId", d.bankTemplateId)
            put("accountHolder", d.accountHolder)
            put("accountNumber", d.accountNumber)
            put("bsb", d.bsb)
            put("branch", d.branch)
            put("city", d.city)
            put("state", d.state)
            put("customerId", d.customerId)
            put("addressLine1", d.addressLine1)
            put("addressLine2", d.addressLine2)
            put("postcode", d.postcode)
            put("fromDate", d.fromDate)
            put("toDate", d.toDate)
            put("openingBalance", d.openingBalance)
            put("accountType", d.accountType)
            put("statementNumber", d.statementNumber)
            put("customerPhone", d.customerPhone)
            put("customerEmail", d.customerEmail)
            put("issueDate", d.issueDate)
        })
        val arr = JSONArray()
        statement.transactions.forEach { t ->
            arr.put(JSONObject().apply {
                put("date", t.date)
                put("particulars", t.particulars)
                put("refNo", t.refNo)
                if (t.debit != null) put("debit", t.debit)
                if (t.credit != null) put("credit", t.credit)
                put("balance", t.balance)
            })
        }
        put("transactions", arr)
        put("closingBalance", statement.closingBalance)
        put("totalDebit", statement.totalDebit)
        put("totalCredit", statement.totalCredit)
    })
}

private fun JSONObject.toStatementRecord(): StatementRecord {
    val s = optJSONObject("statement") ?: JSONObject()
    val d = s.optJSONObject("details") ?: JSONObject()
    val details = AccountDetails(
        bankTemplateId = d.optString("bankTemplateId", "cba"),
        accountHolder = d.optString("accountHolder", ""),
        accountNumber = d.optString("accountNumber", ""),
        bsb = d.optString("bsb", ""),
        branch = d.optString("branch", ""),
        city = d.optString("city", ""),
        state = d.optString("state", ""),
        customerId = d.optString("customerId", ""),
        addressLine1 = d.optString("addressLine1", ""),
        addressLine2 = d.optString("addressLine2", ""),
        postcode = d.optString("postcode", ""),
        fromDate = d.optString("fromDate", ""),
        toDate = d.optString("toDate", ""),
        openingBalance = d.optDouble("openingBalance", 0.0),
        accountType = d.optString("accountType", "Everyday"),
        statementNumber = d.optString("statementNumber", ""),
        customerPhone = d.optString("customerPhone", ""),
        customerEmail = d.optString("customerEmail", ""),
        issueDate = d.optString("issueDate", d.optString("toDate", "")),
    )
    val arr = s.optJSONArray("transactions") ?: JSONArray()
    val transactions = (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }.map { t ->
        Transaction(
            date = t.optString("date", ""),
            particulars = t.optString("particulars", ""),
            refNo = t.optString("refNo", ""),
            debit = if (t.has("debit")) t.optDouble("debit") else null,
            credit = if (t.has("credit")) t.optDouble("credit") else null,
            balance = t.optDouble("balance", 0.0),
        )
    }
    return StatementRecord(
        id = optString("id").ifBlank { UUID.randomUUID().toString() },
        savedAtEpochMs = optLong("savedAtEpochMs", 0L),
        statement = Statement(
            details = details,
            transactions = transactions,
            closingBalance = s.optDouble("closingBalance", 0.0),
            totalDebit = s.optDouble("totalDebit", 0.0),
            totalCredit = s.optDouble("totalCredit", 0.0),
        ),
    )
}
