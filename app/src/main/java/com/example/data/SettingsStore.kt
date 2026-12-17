package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.longPreferencesKey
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
    NOTIFICATION_ONLY("Notification Only"),
    SILENT_NOTIFICATION("Silent");

    companion object {
        fun fromStored(value: String?): RingtoneMode = when (value) {
            "SYSTEM_DEFAULT" -> NOTIFICATION_ONLY
            else -> entries.firstOrNull { it.name == value } ?: NOTIFICATION_ONLY
        }
    }
}

enum class VolumeUnit(val label: String) {
    MILLILITERS("ml"),
    LITERS("Liters");

    companion object {
        fun fromStored(value: String?): VolumeUnit =
            entries.firstOrNull { it.name == value } ?: MILLILITERS
    }
}

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromStored(value: String?): AppThemeMode =
            entries.firstOrNull { it.name == value } ?: SYSTEM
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
    val ringtoneMode: RingtoneMode = RingtoneMode.NOTIFICATION_ONLY,
    val quickAddPrimaryMl: Int = DEFAULT_CUP_1_ML,
    val quickAddSecondaryMl: Int = DEFAULT_CUP_2_ML,
    val volumeUnit: VolumeUnit = VolumeUnit.MILLILITERS,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val vibrateOnReminder: Boolean = true,
    val customReminderMessage: String = DEFAULT_REMINDER_MESSAGE,
    val lastCelebratedDate: String = "",
    val pauseWhenGoalReached: Boolean = false,
    val nextReminderAtMillis: Long = 0L,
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
        const val DEFAULT_CUP_1_ML = 250
        const val DEFAULT_CUP_2_ML = 500
        const val DEFAULT_REMINDER_MESSAGE =
            "Hey there! \uD83D\uDCA7 Drink some water. Stay hydrated and keep smiling!"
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
        val QUICK_ADD_PRIMARY_ML = intPreferencesKey("quick_add_primary_ml")
        val QUICK_ADD_SECONDARY_ML = intPreferencesKey("quick_add_secondary_ml")
        val VOLUME_UNIT = stringPreferencesKey("volume_unit")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val VIBRATE_ON_REMINDER = booleanPreferencesKey("vibrate_on_reminder")
        val CUSTOM_REMINDER_MESSAGE = stringPreferencesKey("custom_reminder_message")
        val LAST_CELEBRATED_DATE = stringPreferencesKey("last_celebrated_date")
        val PAUSE_WHEN_GOAL_REACHED = booleanPreferencesKey("pause_when_goal_reached")
        val NEXT_REMINDER_AT_MILLIS = longPreferencesKey("next_reminder_at_millis")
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
            quickAddPrimaryMl = prefs[Keys.QUICK_ADD_PRIMARY_ML] ?: WaterSettings.DEFAULT_CUP_1_ML,
            quickAddSecondaryMl = prefs[Keys.QUICK_ADD_SECONDARY_ML] ?: WaterSettings.DEFAULT_CUP_2_ML,
            volumeUnit = VolumeUnit.fromStored(prefs[Keys.VOLUME_UNIT]),
            themeMode = AppThemeMode.fromStored(prefs[Keys.THEME_MODE]),
            vibrateOnReminder = prefs[Keys.VIBRATE_ON_REMINDER] ?: true,
            customReminderMessage = prefs[Keys.CUSTOM_REMINDER_MESSAGE]
                ?.takeIf { it.isNotBlank() }
                ?: WaterSettings.DEFAULT_REMINDER_MESSAGE,
            lastCelebratedDate = prefs[Keys.LAST_CELEBRATED_DATE] ?: "",
            pauseWhenGoalReached = prefs[Keys.PAUSE_WHEN_GOAL_REACHED] ?: false,
            nextReminderAtMillis = prefs[Keys.NEXT_REMINDER_AT_MILLIS] ?: 0L,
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

    suspend fun setQuickAddSizes(primaryMl: Int, secondaryMl: Int) {
        context.dataStore.edit {
            it[Keys.QUICK_ADD_PRIMARY_ML] = primaryMl.coerceIn(50, 2000)
            it[Keys.QUICK_ADD_SECONDARY_ML] = secondaryMl.coerceIn(50, 3000)
        }
    }

    suspend fun setVolumeUnit(unit: VolumeUnit) {
        context.dataStore.edit { it[Keys.VOLUME_UNIT] = unit.name }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setVibrateOnReminder(vibrate: Boolean) {
        context.dataStore.edit { it[Keys.VIBRATE_ON_REMINDER] = vibrate }
    }

    suspend fun setCustomReminderMessage(message: String) {
        val cleaned = message.trim().ifBlank { WaterSettings.DEFAULT_REMINDER_MESSAGE }
        context.dataStore.edit { it[Keys.CUSTOM_REMINDER_MESSAGE] = cleaned }
    }

    suspend fun setLastCelebratedDate(dateKey: String) {
        context.dataStore.edit { it[Keys.LAST_CELEBRATED_DATE] = dateKey }
    }

    suspend fun setPauseWhenGoalReached(pause: Boolean) {
        context.dataStore.edit { it[Keys.PAUSE_WHEN_GOAL_REACHED] = pause }
    }

    suspend fun setNextReminderAtMillis(triggerAtMillis: Long) {
        context.dataStore.edit { it[Keys.NEXT_REMINDER_AT_MILLIS] = triggerAtMillis }
    }
}
