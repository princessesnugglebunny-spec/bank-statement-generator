package com.desiigna.statement.core

import org.json.JSONArray
import org.json.JSONObject

/** Key-value boundary for [LocalJsonStore], swappable for deterministic tests. */
interface KeyValueStorage {
    fun get(key: String): String?
    fun put(key: String, value: String)
    fun remove(key: String)
}

/**
 * Versioned, bounded JSON record store.
 *
 * Corrupt data is backed up under a separate key before the active key is
 * cleared, so a damaged record never silently poisons every subsequent launch
 * and the raw bytes remain recoverable.
 */
class LocalJsonStore(
    private val storage: KeyValueStorage,
    private val key: String,
    private val version: Int = 1,
    private val maxRecords: Int = 50,
) {
    class CorruptDataException(message: String) : Exception(message)

    fun load(): List<JSONObject> {
        val raw = storage.get(key) ?: return emptyList()
        return when (storage.get(versionKey)?.toIntOrNull()) {
            null -> {
                val legacy = parseOrReset(raw)
                storage.put(versionKey, version.toString())
                legacy
            }
            version -> parseOrReset(raw)
            else -> {
                storage.remove(key)
                storage.put(versionKey, version.toString())
                emptyList()
            }
        }
    }

    fun save(records: List<JSONObject>) {
        val arr = JSONArray()
        records.take(maxRecords).forEach { arr.put(it) }
        storage.put(key, arr.toString())
        storage.put(versionKey, version.toString())
    }

    fun clear() {
        storage.remove(key)
        storage.put(versionKey, version.toString())
    }

    private fun parseOrReset(raw: String): List<JSONObject> = try {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }
    } catch (e: Exception) {
        storage.put("${key}_corrupt_backup", raw)
        storage.remove(key)
        throw CorruptDataException("Saved data was damaged and has been reset (raw backup retained).")
    }

    private val versionKey: String get() = "${key}_schema_version"
}
