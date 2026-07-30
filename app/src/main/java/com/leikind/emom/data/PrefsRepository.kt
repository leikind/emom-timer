package com.leikind.emom.data

import android.content.Context

class PrefsRepository(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getLastMinutes(): Int = prefs.getInt(KEY_LAST_MINUTES, DEFAULT_MINUTES)

    fun setLastMinutes(minutes: Int) {
        prefs.edit().putInt(KEY_LAST_MINUTES, minutes).apply()
    }

    companion object {
        private const val PREFS_NAME = "emom_prefs"
        private const val KEY_LAST_MINUTES = "last_minutes"
        const val DEFAULT_MINUTES = 20
    }
}
