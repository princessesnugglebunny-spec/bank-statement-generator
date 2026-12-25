package com.desiigna.statement.core

import android.content.Context

/** SharedPreferences-backed [KeyValueStorage] using synchronous commits for durability. */
class AndroidStorage(context: Context, name: String) : KeyValueStorage {
    private val prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE)

    override fun get(key: String): String? = prefs.getString(key, null)

    override fun put(key: String, value: String) {
        prefs.edit().putString(key, value).commit()
    }

    override fun remove(key: String) {
        prefs.edit().remove(key).commit()
    }
}
