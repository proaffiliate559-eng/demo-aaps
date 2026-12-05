package com.arrowlock.game.data

import android.content.Context
import android.content.SharedPreferences

/** [KeyValueStore] backed by SharedPreferences: progress is saved on the device only. */
class SharedPrefsStore(private val prefs: SharedPreferences) : KeyValueStore {
    constructor(context: Context) : this(context.getSharedPreferences("arrowlock", Context.MODE_PRIVATE))

    override fun getInt(key: String, def: Int) = prefs.getInt(key, def)
    override fun getString(key: String): String? = prefs.getString(key, null)
    override fun getBoolean(key: String, def: Boolean) = prefs.getBoolean(key, def)
    override fun edit(block: KeyValueStore.Editor.() -> Unit) {
        val e = prefs.edit()
        object : KeyValueStore.Editor {
            override fun putInt(key: String, value: Int) { e.putInt(key, value) }
            override fun putString(key: String, value: String?) { if (value == null) e.remove(key) else e.putString(key, value) }
            override fun putBoolean(key: String, value: Boolean) { e.putBoolean(key, value) }
            override fun clear() { e.clear() }
        }.block()
        e.apply()
    }
}
