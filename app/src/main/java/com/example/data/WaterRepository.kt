package com.example.data

import android.content.Context
import com.example.widget.WaterWidget
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class WaterRepository(
    private val context: Context,
    private val dao: WaterDao = HydroDatabase.getInstance(context).waterDao(),
    private val settingsStore: SettingsStore = SettingsStore(context),
) {
    val settingsFlow: Flow<WaterSettings> = settingsStore.settingsFlow

    fun observeTodayTotal(today: LocalDate = LocalDate.now()): Flow<Int> =
        dao.observeTotalForDate(today.toString())

    fun observeTodayLatestEntry(today: LocalDate = LocalDate.now()): Flow<WaterEntry?> =
        dao.observeLatestEntryForDate(today.toString())

    fun observeEntriesForDate(date: LocalDate): Flow<List<WaterEntry>> =
        dao.observeEntriesForDate(date.toString())

    fun observeAllDailyTotals(): Flow<Map<LocalDate, Int>> =
        dao.observeAllDailyTotals().map { rows ->
            rows.mapNotNull { row ->
                runCatching { LocalDate.parse(row.dateKey) to row.totalMl }.getOrNull()
            }.toMap()
        }

    fun observeLastSevenDays(today: LocalDate = LocalDate.now()): Flow<List<DaySummary>> {
        val startDate = today.minusDays(6)
        return combine(
            dao.observeDailyTotalsSince(startDate.toString()),
            settingsStore.settingsFlow,
        ) { totals, settings ->
            val totalsByDate = totals.associate { it.dateKey to it.totalMl }
            (0L..6L).map { offset ->
                val date = today.minusDays(offset)
                DaySummary(
                    date = date,
                    totalMl = totalsByDate[date.toString()] ?: 0,
                    goalMl = settings.dailyGoalMl,
                )
            }
        }
    }

    suspend fun getTodayTotal(today: LocalDate = LocalDate.now()): Int =
        dao.getTotalForDate(today.toString())

    suspend fun getSettings(): WaterSettings = settingsStore.getSettings()

    suspend fun logWater(amountMl: Int, date: LocalDate = LocalDate.now()) {
        if (amountMl <= 0) return
        dao.insert(
            WaterEntry(
                amountMl = amountMl,
                dateKey = date.toString(),
                timestampMillis = System.currentTimeMillis(),
            )
        )
        WaterWidget.refreshAll(context)
    }

    suspend fun deleteEntry(entryId: Long) {
        dao.deleteById(entryId)
        WaterWidget.refreshAll(context)
    }

    suspend fun undoLastToday(today: LocalDate = LocalDate.now()): WaterEntry? {
        val deleted = dao.deleteLatestForDate(today.toString())
        if (deleted != null) {
            WaterWidget.refreshAll(context)
        }
        return deleted
    }

    suspend fun updateDailyGoal(goalMl: Int) {
        settingsStore.setDailyGoalMl(goalMl)
        WaterWidget.refreshAll(context)
    }

    suspend fun updateIntervalMinutes(minutes: Int) {
        settingsStore.setIntervalMinutes(minutes)
    }

    suspend fun updateStartTime(hour: Int, minute: Int) {
        settingsStore.setStartTime(hour, minute)
    }

    suspend fun updateEndTime(hour: Int, minute: Int) {
        settingsStore.setEndTime(hour, minute)
    }

    suspend fun updateRemindersEnabled(enabled: Boolean) {
        settingsStore.setRemindersEnabled(enabled)
    }

    suspend fun dismissBatteryPrompt() {
        settingsStore.setBatteryPromptDismissed(true)
    }

    suspend fun updateRingtoneMode(mode: RingtoneMode) {
        settingsStore.setRingtoneMode(mode)
    }

    suspend fun updateQuickAddSizes(primaryMl: Int, secondaryMl: Int) {
        settingsStore.setQuickAddSizes(primaryMl, secondaryMl)
    }

    suspend fun updateVolumeUnit(unit: VolumeUnit) {
        settingsStore.setVolumeUnit(unit)
    }

    suspend fun updateThemeMode(mode: AppThemeMode) {
        settingsStore.setThemeMode(mode)
    }

    suspend fun updateVibrateOnReminder(vibrate: Boolean) {
        settingsStore.setVibrateOnReminder(vibrate)
    }

    suspend fun updateCustomReminderMessage(message: String) {
        settingsStore.setCustomReminderMessage(message)
    }

    suspend fun markCelebratedDate(date: LocalDate) {
        settingsStore.setLastCelebratedDate(date.toString())
    }

    suspend fun updatePauseWhenGoalReached(pause: Boolean) {
        settingsStore.setPauseWhenGoalReached(pause)
    }

    suspend fun updateNextReminderAtMillis(triggerAtMillis: Long) {
        settingsStore.setNextReminderAtMillis(triggerAtMillis)
    }
}
