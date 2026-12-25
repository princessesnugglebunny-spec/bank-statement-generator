package com.desiigna.statement.core

import android.content.Context
import org.json.JSONObject

/** Local JSON store for saved ID card samples. No server, no database. */
class IdCardStore(private val store: LocalJsonStore, private val layoutStore: LocalJsonStore) {
    constructor(context: Context) : this(
        LocalJsonStore(AndroidStorage(context, "pirax_id_cards"), "saved_cards_v1"),
        LocalJsonStore(AndroidStorage(context, "pirax_id_cards"), "saved_layout_v1", maxRecords = 1),
    )
    constructor(store: LocalJsonStore) : this(
        store,
        LocalJsonStore(object : KeyValueStorage {
            private val map = mutableMapOf<String, String>()
            override fun get(key: String): String? = map[key]
            override fun put(key: String, value: String) { map[key] = value }
            override fun remove(key: String) { map.remove(key) }
        }, "saved_layout_v1", maxRecords = 1),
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

    fun clear() = store.clear().also { layoutStore.clear() }

    fun saveLayout(layout: IdLayout) {
        fun o(p: IdElementPos) = org.json.JSONObject().apply { put("x", p.x.toDouble()); put("y", p.y.toDouble()); put("w", p.w.toDouble()); put("h", p.h.toDouble()) }
        layoutStore.save(listOf(org.json.JSONObject().apply {
            put("photo", o(layout.photo)); put("name", o(layout.name)); put("dob", o(layout.dob)); put("idNumber", o(layout.idNumber))
            put("address", o(layout.address)); put("role", o(layout.role)); put("issueExpiry", o(layout.issueExpiry)); put("qr", o(layout.qr))
        }))
    }

    fun loadLayout(): IdLayout? {
        val obj = layoutStore.load().firstOrNull() ?: return null
        fun pos(key: String, def: IdElementPos): IdElementPos {
            val p = obj.optJSONObject(key) ?: return def
            return IdElementPos(p.optDouble("x", def.x.toDouble()).toFloat(), p.optDouble("y", def.y.toDouble()).toFloat(), p.optDouble("w", def.w.toDouble()).toFloat(), p.optDouble("h", def.h.toDouble()).toFloat())
        }
        val def = IdLayout()
        return IdLayout(pos("photo", def.photo), pos("name", def.name), pos("dob", def.dob), pos("idNumber", def.idNumber), pos("address", def.address), pos("role", def.role), pos("issueExpiry", def.issueExpiry), pos("qr", def.qr))
    }

    fun exportJson(): String = org.json.JSONArray(load().map { it.toJson() }).toString(2)

    fun importJson(raw: String) {
        val arr = org.json.JSONArray(raw)
        val imported = (0 until arr.length()).mapNotNull { i ->
            runCatching { arr.getJSONObject(i).toRecord() }.getOrNull()
        }
        val merged = (imported + load()).distinctBy { it.details.idNumber + "|" + it.details.fullName + "|" + it.details.dateOfBirth }.take(50)
        store.save(merged.map { it.toJson() })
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
        details.layout?.let { l ->
            put("layout", JSONObject().apply {
                fun putPos(key: String, p: IdElementPos) = put(key, JSONObject().apply {
                    put("x", p.x.toDouble()); put("y", p.y.toDouble()); put("w", p.w.toDouble()); put("h", p.h.toDouble())
                })
                putPos("photo", l.photo); putPos("name", l.name); putPos("dob", l.dob); putPos("idNumber", l.idNumber)
                putPos("address", l.address); putPos("role", l.role); putPos("issueExpiry", l.issueExpiry); putPos("qr", l.qr)
            })
        }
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
            layout = d.optJSONObject("layout")?.let { l ->
                fun pos(key: String, def: IdElementPos): IdElementPos {
                    val o = l.optJSONObject(key) ?: return def
                    return IdElementPos(o.optDouble("x", def.x.toDouble()).toFloat(), o.optDouble("y", def.y.toDouble()).toFloat(), o.optDouble("w", def.w.toDouble()).toFloat(), o.optDouble("h", def.h.toDouble()).toFloat())
                }
                val def = IdLayout()
                val oldDetails = l.optJSONObject("details")
                val baseName = if (oldDetails != null) pos("details", def.name) else pos("name", def.name)
                IdLayout(
                    photo = pos("photo", def.photo),
                    name = baseName,
                    dob = pos("dob", def.dob),
                    idNumber = pos("idNumber", def.idNumber),
                    address = pos("address", def.address),
                    role = pos("role", def.role),
                    issueExpiry = pos("issueExpiry", def.issueExpiry),
                    qr = pos("qr", def.qr),
                )
            },
        ),
    )
}
