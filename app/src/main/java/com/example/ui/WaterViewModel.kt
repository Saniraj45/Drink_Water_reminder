package com.example.ui

import android.app.Application
import android.os.PowerManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DaySummary
import com.example.data.WaterEntry
import com.example.data.WaterRepository
import com.example.data.WaterSettings
import com.example.reminder.NotificationHelper
import com.example.reminder.ReminderScheduler
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class WaterUiState(
    val todayMl: Int = 0,
    val dailyGoalMl: Int = WaterSettings.DEFAULT_GOAL_ML,
    val lastEntryToday: WaterEntry? = null,
    val history: List<DaySummary> = emptyList(),
    val settings: WaterSettings = WaterSettings(),
    val hasNotificationPermission: Boolean = true,
    val canScheduleExactAlarms: Boolean = true,
    val isIgnoringBatteryOptimizations: Boolean = true,
) {
    val remainingMl: Int
        get() = (dailyGoalMl - todayMl).coerceAtLeast(0)

    val progressFraction: Float
        get() = if (dailyGoalMl <= 0) 0f else (todayMl.toFloat() / dailyGoalMl.toFloat()).coerceIn(0f, 1f)

    val percentage: Int
        get() = if (dailyGoalMl <= 0) 0 else ((todayMl.toFloat() / dailyGoalMl.toFloat()) * 100f).toInt()

    val showOneTimeBatteryPrompt: Boolean
        get() = !settings.batteryPromptDismissed && !isIgnoringBatteryOptimizations
}

@OptIn(ExperimentalCoroutinesApi::class)
class WaterViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = WaterRepository(appContext)
    private val todayFlow = MutableStateFlow(LocalDate.now())
    private val systemStatusTrigger = MutableStateFlow(0)

    private val todayTotalFlow = todayFlow.flatMapLatest { repository.observeTodayTotal(it) }
    private val todayLatestEntryFlow = todayFlow.flatMapLatest { repository.observeTodayLatestEntry(it) }
    private val historyFlow = todayFlow.flatMapLatest { repository.observeLastSevenDays(it) }

    val uiState: StateFlow<WaterUiState> = combine(
        todayTotalFlow,
        todayLatestEntryFlow,
        historyFlow,
        repository.settingsFlow,
        systemStatusTrigger,
    ) { todayMl, lastEntry, history, settings, _ ->
        WaterUiState(
            todayMl = todayMl,
            dailyGoalMl = settings.dailyGoalMl,
            lastEntryToday = lastEntry,
            history = history,
            settings = settings,
            hasNotificationPermission = NotificationHelper.hasNotificationPermission(appContext),
            canScheduleExactAlarms = ReminderScheduler.canScheduleExactAlarms(appContext),
            isIgnoringBatteryOptimizations = checkIgnoringBatteryOptimizations(),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WaterUiState(),
    )

    init {
        viewModelScope.launch {
            val settings = repository.getSettings()
            ReminderScheduler.scheduleNextReminder(appContext, settings)
            ReminderScheduler.scheduleMidnightReset(appContext)
        }
    }

    fun refreshSystemStatus() {
        todayFlow.value = LocalDate.now()
        systemStatusTrigger.value += 1
        viewModelScope.launch {
            val settings = repository.getSettings()
            ReminderScheduler.scheduleNextReminder(appContext, settings)
            ReminderScheduler.scheduleMidnightReset(appContext)
        }
    }

    fun addWater(amountMl: Int) {
        if (amountMl <= 0) return
        viewModelScope.launch {
            repository.logWater(amountMl, LocalDate.now())
        }
    }

    fun undoLastEntry(onUndone: (Int) -> Unit = {}) {
        viewModelScope.launch {
            val removed = repository.undoLastToday(LocalDate.now())
            if (removed != null) {
                onUndone(removed.amountMl)
            }
        }
    }

    fun updateDailyGoal(goalMl: Int) {
        viewModelScope.launch {
            repository.updateDailyGoal(goalMl)
        }
    }

    fun updateIntervalMinutes(minutes: Int) {
        viewModelScope.launch {
            repository.updateIntervalMinutes(minutes)
            val updated = repository.getSettings()
            ReminderScheduler.scheduleNextReminder(appContext, updated)
        }
    }

    fun updateStartTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            repository.updateStartTime(hour, minute)
            val updated = repository.getSettings()
            ReminderScheduler.scheduleNextReminder(appContext, updated)
        }
    }

    fun updateEndTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            repository.updateEndTime(hour, minute)
            val updated = repository.getSettings()
            ReminderScheduler.scheduleNextReminder(appContext, updated)
        }
    }

    fun setRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateRemindersEnabled(enabled)
            val updated = repository.getSettings()
            if (enabled) {
                ReminderScheduler.scheduleNextReminder(appContext, updated)
            } else {
                ReminderScheduler.cancelReminders(appContext)
            }
        }
    }

    fun dismissBatteryPrompt() {
        viewModelScope.launch {
            repository.dismissBatteryPrompt()
        }
    }

    fun sendTestNotification() {
        val state = uiState.value
        NotificationHelper.showWaterReminder(
            context = appContext,
            todayMl = state.todayMl,
            goalMl = state.dailyGoalMl,
        )
    }

    private fun checkIgnoringBatteryOptimizations(): Boolean {
        val powerManager = appContext.getSystemService(PowerManager::class.java) ?: return true
        return powerManager.isIgnoringBatteryOptimizations(appContext.packageName)
    }
}
