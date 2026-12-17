package com.example.ui

import android.app.Application
import android.os.PowerManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppThemeMode
import com.example.data.DaySummary
import com.example.data.RingtoneMode
import com.example.data.VolumeUnit
import com.example.data.WaterEntry
import com.example.data.WaterRepository
import com.example.data.WaterSettings
import com.example.reminder.NotificationHelper
import com.example.reminder.ReminderScheduler
import com.example.reminder.RingtonePlayer
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate

data class WaterUiState(
    val todayMl: Int = 0,
    val dailyGoalMl: Int = WaterSettings.DEFAULT_GOAL_ML,
    val lastEntryToday: WaterEntry? = null,
    val history: List<DaySummary> = emptyList(),
    val allDailyTotals: Map<LocalDate, Int> = emptyMap(),
    val settings: WaterSettings = WaterSettings(),
    val hasNotificationPermission: Boolean = true,
    val canScheduleExactAlarms: Boolean = true,
    val isIgnoringBatteryOptimizations: Boolean = true,
    val isPreviewingRingtone: Boolean = false,
    val showCelebrationPopup: Boolean = false,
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
    private val selectedCalendarDateFlow = MutableStateFlow(LocalDate.now())
    private val systemStatusTrigger = MutableStateFlow(0)
    private val isPreviewingFlow = MutableStateFlow(false)
    private val showCelebrationFlow = MutableStateFlow(false)

    private val todayTotalFlow = todayFlow.flatMapLatest { repository.observeTodayTotal(it) }
    private val todayLatestEntryFlow = todayFlow.flatMapLatest { repository.observeTodayLatestEntry(it) }
    private val historyFlow = todayFlow.flatMapLatest { repository.observeLastSevenDays(it) }
    private val allDailyTotalsFlow = repository.observeAllDailyTotals()

    val selectedCalendarDate: StateFlow<LocalDate> = selectedCalendarDateFlow

    val selectedDateEntries: StateFlow<List<WaterEntry>> = selectedCalendarDateFlow
        .flatMapLatest { date -> repository.observeEntriesForDate(date) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    val uiState: StateFlow<WaterUiState> = combine(
        todayTotalFlow,
        todayLatestEntryFlow,
        historyFlow,
        allDailyTotalsFlow,
        repository.settingsFlow,
        systemStatusTrigger,
        isPreviewingFlow,
        showCelebrationFlow,
    ) { values ->
        val todayMl = values[0] as Int
        val lastEntry = values[1] as WaterEntry?
        @Suppress("UNCHECKED_CAST")
        val history = values[2] as List<DaySummary>
        @Suppress("UNCHECKED_CAST")
        val allTotals = values[3] as Map<LocalDate, Int>
        val settings = values[4] as WaterSettings
        val isPreviewing = values[6] as Boolean
        val showCelebration = values[7] as Boolean

        WaterUiState(
            todayMl = todayMl,
            dailyGoalMl = settings.dailyGoalMl,
            lastEntryToday = lastEntry,
            history = history,
            allDailyTotals = allTotals,
            settings = settings,
            hasNotificationPermission = NotificationHelper.hasNotificationPermission(appContext),
            canScheduleExactAlarms = ReminderScheduler.canScheduleExactAlarms(appContext),
            isIgnoringBatteryOptimizations = checkIgnoringBatteryOptimizations(),
            isPreviewingRingtone = isPreviewing,
            showCelebrationPopup = showCelebration,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WaterUiState(),
    )

    init {
        viewModelScope.launch {
            val settings = repository.getSettings()
            val scheduledAt = ReminderScheduler.ensureReminderScheduled(appContext, settings) ?: 0L
            if (scheduledAt != settings.nextReminderAtMillis) {
                repository.updateNextReminderAtMillis(scheduledAt)
            }
            ReminderScheduler.scheduleMidnightReset(appContext)
            RingtonePlayer.ensureRingtoneAssets(
                context = appContext,
                includeVoice = settings.ringtoneMode == RingtoneMode.VOICE_AND_CHIME,
                spokenText = settings.customReminderMessage,
            )
        }
    }

    fun refreshSystemStatus() {
        todayFlow.value = LocalDate.now()
        systemStatusTrigger.value += 1
        viewModelScope.launch {
            val settings = repository.getSettings()
            val scheduledAt = ReminderScheduler.ensureReminderScheduled(appContext, settings) ?: 0L
            if (scheduledAt != settings.nextReminderAtMillis) {
                repository.updateNextReminderAtMillis(scheduledAt)
            }
            ReminderScheduler.scheduleMidnightReset(appContext)
        }
    }

    fun addWater(amountMl: Int, date: LocalDate = LocalDate.now()) {
        if (amountMl <= 0) return
        viewModelScope.launch {
            val today = LocalDate.now()
            val previousTodayTotal = repository.getTodayTotal(today)
            val settings = repository.getSettings()

            repository.logWater(amountMl, date)

            if (date == today) {
                val newTotal = previousTodayTotal + amountMl
                if (previousTodayTotal < settings.dailyGoalMl &&
                    newTotal >= settings.dailyGoalMl &&
                    settings.dailyGoalMl > 0
                ) {
                    repository.markCelebratedDate(today)
                    showCelebrationFlow.value = true
                }
            }
        }
    }

    fun dismissCelebrationPopup() {
        showCelebrationFlow.value = false
    }

    fun selectCalendarDate(date: LocalDate) {
        selectedCalendarDateFlow.value = date
    }

    fun deleteEntryById(entryId: Long) {
        viewModelScope.launch {
            repository.deleteEntry(entryId)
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
            val scheduledAt = ReminderScheduler.scheduleNextReminder(appContext, updated) ?: 0L
            repository.updateNextReminderAtMillis(scheduledAt)
        }
    }

    fun updateStartTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            repository.updateStartTime(hour, minute)
            val updated = repository.getSettings()
            val scheduledAt = ReminderScheduler.scheduleNextReminder(appContext, updated) ?: 0L
            repository.updateNextReminderAtMillis(scheduledAt)
        }
    }

    fun updateEndTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            repository.updateEndTime(hour, minute)
            val updated = repository.getSettings()
            val scheduledAt = ReminderScheduler.scheduleNextReminder(appContext, updated) ?: 0L
            repository.updateNextReminderAtMillis(scheduledAt)
        }
    }

    fun updateActiveHours(startHour: Int, startMinute: Int, endHour: Int, endMinute: Int) {
        viewModelScope.launch {
            repository.updateStartTime(startHour, startMinute)
            repository.updateEndTime(endHour, endMinute)
            val updated = repository.getSettings()
            val scheduledAt = ReminderScheduler.scheduleNextReminder(appContext, updated) ?: 0L
            repository.updateNextReminderAtMillis(scheduledAt)
        }
    }

    fun setRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateRemindersEnabled(enabled)
            val updated = repository.getSettings()
            if (enabled) {
                val scheduledAt = ReminderScheduler.scheduleNextReminder(appContext, updated) ?: 0L
                repository.updateNextReminderAtMillis(scheduledAt)
            } else {
                ReminderScheduler.cancelReminders(appContext)
                repository.updateNextReminderAtMillis(0L)
            }
        }
    }

    fun updateRingtoneMode(mode: RingtoneMode) {
        viewModelScope.launch {
            repository.updateRingtoneMode(mode)
            if (mode == RingtoneMode.VOICE_AND_CHIME) {
                val msg = repository.getSettings().customReminderMessage
                RingtonePlayer.ensureRingtoneAssets(
                    context = appContext,
                    includeVoice = true,
                    spokenText = msg,
                )
            }
        }
    }

    fun updateQuickAddSizes(primaryMl: Int, secondaryMl: Int) {
        viewModelScope.launch {
            repository.updateQuickAddSizes(primaryMl, secondaryMl)
        }
    }

    fun updateVolumeUnit(unit: VolumeUnit) {
        viewModelScope.launch {
            repository.updateVolumeUnit(unit)
        }
    }

    fun updateThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            repository.updateThemeMode(mode)
        }
    }

    fun updateVibrateOnReminder(vibrate: Boolean) {
        viewModelScope.launch {
            repository.updateVibrateOnReminder(vibrate)
        }
    }

    fun updatePauseWhenGoalReached(pause: Boolean) {
        viewModelScope.launch {
            repository.updatePauseWhenGoalReached(pause)
        }
    }

    fun updateCustomReminderMessage(message: String) {
        viewModelScope.launch {
            repository.updateCustomReminderMessage(message)
            val updated = repository.getSettings()
            if (updated.ringtoneMode == RingtoneMode.VOICE_AND_CHIME) {
                RingtonePlayer.ensureRingtoneAssets(
                    context = appContext,
                    includeVoice = true,
                    spokenText = updated.customReminderMessage,
                    forceRebuild = true,
                )
            }
        }
    }

    fun toggleRingtonePreview() {
        if (isPreviewingFlow.value) {
            RingtonePlayer.stop()
            isPreviewingFlow.value = false
            return
        }
        viewModelScope.launch {
            isPreviewingFlow.value = true
            try {
                val settings = uiState.value.settings
                val previewMode = when (settings.ringtoneMode) {
                    RingtoneMode.NOTIFICATION_ONLY, RingtoneMode.SILENT_NOTIFICATION ->
                        RingtoneMode.VOICE_AND_CHIME
                    else -> settings.ringtoneMode
                }
                RingtonePlayer.previewRingtone(
                    context = appContext,
                    mode = previewMode,
                    spokenText = settings.customReminderMessage,
                )
            } finally {
                isPreviewingFlow.value = false
            }
        }
    }

    fun prepareRingtoneForShare(onReady: (File) -> Unit) {
        viewModelScope.launch {
            val settings = uiState.value.settings
            val includeVoice = settings.ringtoneMode != RingtoneMode.CHIME_ONLY
            val file = RingtonePlayer.ensureRingtoneAssets(
                context = appContext,
                includeVoice = includeVoice,
                spokenText = settings.customReminderMessage,
            )
            onReady(file)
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
            ringtoneMode = state.settings.ringtoneMode,
            customMessage = state.settings.customReminderMessage,
            vibrate = state.settings.vibrateOnReminder,
            quickAddPrimaryMl = state.settings.quickAddPrimaryMl,
        )
        if (state.settings.ringtoneMode == RingtoneMode.VOICE_AND_CHIME ||
            state.settings.ringtoneMode == RingtoneMode.CHIME_ONLY
        ) {
            viewModelScope.launch {
                RingtonePlayer.playForReminder(appContext, state.settings.ringtoneMode)
            }
        }
    }

    fun scheduleTenSecondTestAlarm() {
        ReminderScheduler.scheduleTestAlarmInSeconds(appContext, seconds = 10L)
    }

    private fun checkIgnoringBatteryOptimizations(): Boolean {
        return ReminderScheduler.isIgnoringBatteryOptimizations(appContext)
    }

    override fun onCleared() {
        super.onCleared()
        RingtonePlayer.stop()
    }
}
