package com.leikind.emom.data

import android.content.Context
import kotlin.math.roundToInt

class PrefsRepository(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getLastMinutes(): Int = prefs.getInt(KEY_LAST_MINUTES, DEFAULT_MINUTES)

    fun setLastMinutes(minutes: Int) {
        prefs.edit().putInt(KEY_LAST_MINUTES, minutes).apply()
    }

    fun getLastRoundSeconds(): Int = prefs.getInt(KEY_LAST_ROUND_SECONDS, DEFAULT_ROUND_SECONDS)

    fun setLastRoundSeconds(seconds: Int) {
        prefs.edit().putInt(KEY_LAST_ROUND_SECONDS, seconds).apply()
    }

    fun isSoundEnabled(): Boolean = prefs.getBoolean(KEY_SOUND_ENABLED, true)

    fun setSoundEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SOUND_ENABLED, enabled).apply()
    }

    fun getTotalWorkouts(): Int = prefs.getInt(KEY_TOTAL_WORKOUTS, 0)

    fun getTotalMinutes(): Int = prefs.getInt(KEY_TOTAL_MINUTES, 0)

    fun recordCompletedWorkout(totalSeconds: Int) {
        val minutes = (totalSeconds / 60f).roundToInt()
        prefs.edit()
            .putInt(KEY_TOTAL_WORKOUTS, getTotalWorkouts() + 1)
            .putInt(KEY_TOTAL_MINUTES, getTotalMinutes() + minutes)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "emom_prefs"
        private const val KEY_LAST_MINUTES = "last_minutes"
        private const val KEY_LAST_ROUND_SECONDS = "last_round_seconds"
        private const val KEY_SOUND_ENABLED = "sound_enabled"
        private const val KEY_TOTAL_WORKOUTS = "total_workouts"
        private const val KEY_TOTAL_MINUTES = "total_minutes"
        const val DEFAULT_MINUTES = 20
        const val DEFAULT_ROUND_SECONDS = 60
    }
}
