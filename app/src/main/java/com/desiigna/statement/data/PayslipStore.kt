package com.desiigna.statement.data

import android.content.Context
import com.desiigna.statement.core.AndroidStorage
import com.desiigna.statement.core.LocalJsonStore
import org.json.JSONArray

class PayslipStore(private val store: LocalJsonStore) {
    constructor(context: Context) : this(LocalJsonStore(AndroidStorage(context, "pirax_payslips"), "saved_payslips_v1"))

    fun load(): List<Payslip> = store.load().mapNotNull { runCatching { Payslip.fromJson(it) }.getOrNull() }
    fun save(slip: Payslip): Payslip {
        store.save((listOf(slip) + load()).take(100).map { it.toJson() })
        return slip
    }
    fun saveAll(slips: List<Payslip>) {
        val merged = (slips + load()).distinctBy { it.id }.take(100)
        store.save(merged.map { it.toJson() })
    }
    fun delete(slip: Payslip) = store.save(load().filterNot { it.id == slip.id }.map { it.toJson() })
    fun clear() = store.clear()
    fun exportJson(): String = JSONArray(load().map { it.toJson() }).toString()
    fun importJson(raw: String) {
        val arr = JSONArray(raw)
        val imported = (0 until arr.length()).mapNotNull { i -> runCatching { Payslip.fromJson(arr.getJSONObject(i)) }.getOrNull() }
        store.save((imported + load()).distinctBy { it.id }.take(100).map { it.toJson() })
    }
}
