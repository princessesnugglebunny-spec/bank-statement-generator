package com.desiigna.statement.core

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Small local JSON store for saved ID cards. No server, no DB.
 */
class IdCardStore(context: Context) {
    private val prefs = context.getSharedPreferences("pirax_id_cards", Context.MODE_PRIVATE)
    private val key = "saved_cards_v1"

    fun load(): List<IdCardRecord> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.toRecord() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun save(record: IdCardRecord) {
        val list = load().toMutableList()
        list.removeAll { it.details.idNumber == record.details.idNumber && it.details.fullName == record.details.fullName }
        list.add(0, record)
        val arr = JSONArray()
        list.take(50).forEach { arr.put(it.toJson()) }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    fun delete(record: IdCardRecord) {
        val list = load().filterNot { it.details.idNumber == record.details.idNumber && it.details.fullName == record.details.fullName }
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        prefs.edit().putString(key, arr.toString()).apply()
    }
}

private fun IdCardRecord.toJson(): JSONObject = JSONObject().apply {
    put("photoUri", photoUri)
    put("logoUri", logoUri)
    put("qrPayload", qrPayload)
    put("details", JSONObject().apply {
        put("templateType", details.templateType.name)
        put("fullName", details.fullName)
        put("dateOfBirth", details.dateOfBirth)
        put("addressLine1", details.addressLine1)
        put("suburb", details.suburb)
        put("state", details.state)
        put("postcode", details.postcode)
        put("idNumber", details.idNumber)
        put("issueDate", details.issueDate)
        put("expiryDate", details.expiryDate)
        put("organisation", details.organisation)
        put("titleOrRole", details.titleOrRole)
        put("phone", details.phone)
        put("email", details.email)
        put("emergencyContact", details.emergencyContact)
        put("signature", details.signature)
        put("cardColourHex", details.cardColourHex)
        put("showQr", details.showQr)
        put("seed", details.seed)
    })
}

private fun JSONObject.toRecord(): IdCardRecord {
    val d = optJSONObject("details") ?: JSONObject()
    val type = runCatching { IdTemplateType.valueOf(d.optString("templateType")) }.getOrDefault(IdTemplateType.AGE_PROOF_18_PLUS)
    return IdCardRecord(
        photoUri = optString("photoUri").takeIf { it.isNotBlank() && it != "null" },
        logoUri = optString("logoUri").takeIf { it.isNotBlank() && it != "null" },
        qrPayload = optString("qrPayload", ""),
        details = IdCardDetails(
            templateType = type,
            fullName = d.optString("fullName", ""),
            dateOfBirth = d.optString("dateOfBirth", ""),
            addressLine1 = d.optString("addressLine1", ""),
            suburb = d.optString("suburb", ""),
            state = d.optString("state", "NSW"),
            postcode = d.optString("postcode", ""),
            idNumber = d.optString("idNumber", ""),
            issueDate = d.optString("issueDate", ""),
            expiryDate = d.optString("expiryDate", ""),
            organisation = d.optString("organisation", ""),
            titleOrRole = d.optString("titleOrRole", ""),
            phone = d.optString("phone", ""),
            email = d.optString("email", ""),
            emergencyContact = d.optString("emergencyContact", ""),
            signature = d.optString("signature", ""),
            cardColourHex = d.optString("cardColourHex", "#1F4F46"),
            showQr = d.optBoolean("showQr", false),
            seed = d.optLong("seed", 0L),
        )
    )
}
