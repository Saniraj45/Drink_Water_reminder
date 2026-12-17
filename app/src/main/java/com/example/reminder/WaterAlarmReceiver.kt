package com.example.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.WaterRepository
import com.example.widget.WaterWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.ZonedDateTime

class WaterAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val action = intent?.action

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val repository = WaterRepository(appContext)
                when (action) {
                    ACTION_REMINDER -> {
                        val settings = repository.getSettings()
                        val now = ZonedDateTime.now()
                        ReminderScheduler.scheduleNextReminder(appContext, settings, now)
                        if (settings.remindersEnabled &&
                            ReminderScheduler.isWithinReminderWindow(now, settings)
                        ) {
                            val todayMl = repository.getTodayTotal(now.toLocalDate())
                            NotificationHelper.showWaterReminder(
                                context = appContext,
                                todayMl = todayMl,
                                goalMl = settings.dailyGoalMl,
                                ringtoneMode = settings.ringtoneMode,
                                customMessage = settings.customReminderMessage,
                                vibrate = settings.vibrateOnReminder,
                            )
                            RingtonePlayer.playForReminder(appContext, settings.ringtoneMode)
                        }
                    }

                    ACTION_MIDNIGHT_RESET -> {
                        NotificationHelper.cancelReminder(appContext)
                        WaterWidget.refreshAll(appContext)
                        ReminderScheduler.scheduleMidnightReset(appContext)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_REMINDER = "com.example.hydrodrop.ACTION_REMINDER"
        const val ACTION_MIDNIGHT_RESET = "com.example.hydrodrop.ACTION_MIDNIGHT_RESET"
    }
}
