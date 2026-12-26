package com.desiigna.statement.data

import android.content.Context
import com.desiigna.statement.core.AndroidStorage
import com.desiigna.statement.core.LocalJsonStore
import org.json.JSONArray

/** Local JSON libraries for receipts and income summaries (same contract as statements). */
class ReceiptStore(private val store: LocalJsonStore) {
    constructor(context: Context) : this(LocalJsonStore(AndroidStorage(context, "pirax_receipts"), "saved_receipts_v1"))

    fun load(): List<Receipt> = store.load().mapNotNull { runCatching { Receipt.fromJson(it) }.getOrNull() }
    fun save(receipt: Receipt): Receipt {
        store.save((listOf(receipt) + load()).take(50).map { it.toJson() })
        return receipt
    }
    fun delete(receipt: Receipt) = store.save(load().filterNot { it.id == receipt.id }.map { it.toJson() })
    fun clear() = store.clear()
    fun exportJson(): String = JSONArray(load().map { it.toJson() }).toString()
    fun importJson(raw: String) {
        val arr = JSONArray(raw)
        val imported = (0 until arr.length()).mapNotNull { i -> runCatching { Receipt.fromJson(arr.getJSONObject(i)) }.getOrNull() }
        store.save((imported + load()).distinctBy { it.id }.take(50).map { it.toJson() })
    }
}

class IncomeSummaryStore(private val store: LocalJsonStore) {
    constructor(context: Context) : this(LocalJsonStore(AndroidStorage(context, "pirax_income"), "saved_income_v1"))

    fun load(): List<IncomeSummary> = store.load().mapNotNull { runCatching { IncomeSummary.fromJson(it) }.getOrNull() }
    fun save(summary: IncomeSummary): IncomeSummary {
        store.save((listOf(summary) + load()).take(50).map { it.toJson() })
        return summary
    }
    fun delete(summary: IncomeSummary) = store.save(load().filterNot { it.id == summary.id }.map { it.toJson() })
    fun clear() = store.clear()
    fun exportJson(): String = JSONArray(load().map { it.toJson() }).toString()
    fun importJson(raw: String) {
        val arr = JSONArray(raw)
        val imported = (0 until arr.length()).mapNotNull { i -> runCatching { IncomeSummary.fromJson(arr.getJSONObject(i)) }.getOrNull() }
        store.save((imported + load()).distinctBy { it.id }.take(50).map { it.toJson() })
    }
}
