package com.desiigna.statement.core

import android.content.Context
import org.json.JSONObject

/** Local JSON store for saved ID card samples. No server, no database. */
class IdCardStore(private val store: LocalJsonStore) {
    constructor(context: Context) : this(
        LocalJsonStore(AndroidStorage(context, "pirax_id_cards"), "saved_cards_v1"),
    )

    fun load(): List<IdCardRecord> = store.load().mapNotNull { runCatching { it.toRecord() }.getOrNull() }

    fun save(record: IdCardRecord) {
        val list = load().toMutableList()
        list.removeAll { it.details.idNumber == record.details.idNumber && it.details.fullName == record.details.fullName }
        list.add(0, record)
        store.save(list.map { it.toJson() })
    }

    fun delete(record: IdCardRecord) {
        val list = load().filterNot {
            it.details.idNumber == record.details.idNumber && it.details.fullName == record.details.fullName
        }
        store.save(list.map { it.toJson() })
    }

    fun clear() = store.clear()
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
    val type = runCatching { IdTemplateType.valueOf(d.optString("templateType")) }
        .getOrDefault(IdTemplateType.AGE_PROOF_18_PLUS)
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
        ),
    )
}
