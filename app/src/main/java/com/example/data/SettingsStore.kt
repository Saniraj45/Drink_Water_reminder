package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "hydro_settings")

enum class RingtoneMode(val label: String) {
    VOICE_AND_CHIME("Voice + Chime"),
    CHIME_ONLY("Water Chime"),
    SYSTEM_DEFAULT("Phone Default");

    companion object {
        fun fromStored(value: String?): RingtoneMode =
            entries.firstOrNull { it.name == value } ?: VOICE_AND_CHIME
    }
}

data class WaterSettings(
    val dailyGoalMl: Int = DEFAULT_GOAL_ML,
    val intervalMinutes: Int = DEFAULT_INTERVAL_MINUTES,
    val startHour: Int = DEFAULT_START_HOUR,
    val startMinute: Int = DEFAULT_START_MINUTE,
    val endHour: Int = DEFAULT_END_HOUR,
    val endMinute: Int = DEFAULT_END_MINUTE,
    val remindersEnabled: Boolean = true,
    val batteryPromptDismissed: Boolean = false,
    val ringtoneMode: RingtoneMode = RingtoneMode.VOICE_AND_CHIME,
) {
    val startTotalMinutes: Int
        get() = startHour * 60 + startMinute

    val endTotalMinutes: Int
        get() = endHour * 60 + endMinute

    companion object {
        const val DEFAULT_GOAL_ML = 5000
        const val DEFAULT_INTERVAL_MINUTES = 60
        const val DEFAULT_START_HOUR = 7
        const val DEFAULT_START_MINUTE = 0
        const val DEFAULT_END_HOUR = 22
        const val DEFAULT_END_MINUTE = 0
    }
}

class SettingsStore(private val context: Context) {

    private object Keys {
        val DAILY_GOAL_ML = intPreferencesKey("daily_goal_ml")
        val INTERVAL_MINUTES = intPreferencesKey("interval_minutes")
        val START_HOUR = intPreferencesKey("start_hour")
        val START_MINUTE = intPreferencesKey("start_minute")
        val END_HOUR = intPreferencesKey("end_hour")
        val END_MINUTE = intPreferencesKey("end_minute")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val BATTERY_PROMPT_DISMISSED = booleanPreferencesKey("battery_prompt_dismissed")
        val RINGTONE_MODE = stringPreferencesKey("ringtone_mode")
    }

    val settingsFlow: Flow<WaterSettings> = context.dataStore.data.map { prefs ->
        WaterSettings(
            dailyGoalMl = prefs[Keys.DAILY_GOAL_ML] ?: WaterSettings.DEFAULT_GOAL_ML,
            intervalMinutes = prefs[Keys.INTERVAL_MINUTES] ?: WaterSettings.DEFAULT_INTERVAL_MINUTES,
            startHour = prefs[Keys.START_HOUR] ?: WaterSettings.DEFAULT_START_HOUR,
            startMinute = prefs[Keys.START_MINUTE] ?: WaterSettings.DEFAULT_START_MINUTE,
            endHour = prefs[Keys.END_HOUR] ?: WaterSettings.DEFAULT_END_HOUR,
            endMinute = prefs[Keys.END_MINUTE] ?: WaterSettings.DEFAULT_END_MINUTE,
            remindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: true,
            batteryPromptDismissed = prefs[Keys.BATTERY_PROMPT_DISMISSED] ?: false,
            ringtoneMode = RingtoneMode.fromStored(prefs[Keys.RINGTONE_MODE]),
        )
    }

    suspend fun getSettings(): WaterSettings = settingsFlow.first()

    suspend fun setDailyGoalMl(goalMl: Int) {
        val clamped = goalMl.coerceIn(500, 15000)
        context.dataStore.edit { it[Keys.DAILY_GOAL_ML] = clamped }
    }

    suspend fun setIntervalMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(1, 360)
        context.dataStore.edit { it[Keys.INTERVAL_MINUTES] = clamped }
    }

    suspend fun setStartTime(hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.START_HOUR] = hour.coerceIn(0, 23)
            it[Keys.START_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setEndTime(hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.END_HOUR] = hour.coerceIn(0, 23)
            it[Keys.END_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setRemindersEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REMINDERS_ENABLED] = enabled }
    }

    suspend fun setBatteryPromptDismissed(dismissed: Boolean) {
        context.dataStore.edit { it[Keys.BATTERY_PROMPT_DISMISSED] = dismissed }
    }

    suspend fun setRingtoneMode(mode: RingtoneMode) {
        context.dataStore.edit { it[Keys.RINGTONE_MODE] = mode.name }
    }
}
