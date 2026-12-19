package com.example.myassistant

import android.content.Context
import android.content.SharedPreferences

/** Saved settings, shared by the screen and the hands-free service. */
class Prefs(ctx: Context) {

    private val p: SharedPreferences = ctx.getSharedPreferences("assistant", Context.MODE_PRIVATE)

    /** What the user typed: one or more names separated by commas. */
    var names: String
        get() = p.getString(KEY_NAME, DEFAULT_NAME) ?: DEFAULT_NAME
        set(v) {
            p.edit().putString(KEY_NAME, v).apply()
        }

    var langIndex: Int
        get() = p.getInt(KEY_LANG, 0).coerceIn(0, LANGUAGES.size - 1)
        set(v) {
            p.edit().putInt(KEY_LANG, v).apply()
        }

    var handsFree: Boolean
        get() = p.getBoolean(KEY_HANDS, false)
        set(v) {
            p.edit().putBoolean(KEY_HANDS, v).apply()
        }

    val lang: Lang
        get() = LANGUAGES[langIndex]

    val nameList: List<String>
        get() = names.split(',', '،', ';')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty { listOf(DEFAULT_NAME) }

    companion object {
        const val DEFAULT_NAME = "Assistant"
        private const val KEY_NAME = "assistant_name"
        private const val KEY_LANG = "language_index"
        private const val KEY_HANDS = "hands_free"
    }
}
