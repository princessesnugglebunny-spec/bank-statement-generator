package com.desiigna.statement.data

import android.content.Context
import com.desiigna.statement.core.AndroidStorage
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
class StatementStore(private val store: LocalJsonStore) {
    constructor(context: Context) : this(
        LocalJsonStore(AndroidStorage(context, "pirax_statements"), "saved_statements_v1"),
    )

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

    fun clear() = store.clear()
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
