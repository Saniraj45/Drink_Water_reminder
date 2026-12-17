package com.example.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import com.example.data.RingtoneMode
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

        val powerManager = appContext.getSystemService(PowerManager::class.java)
        val wakeLock = runCatching {
            powerManager?.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "HydroDrop:ReminderWakeLock",
            )?.apply {
                setReferenceCounted(false)
                acquire(9_000L)
            }
        }.getOrNull()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val repository = WaterRepository(appContext)
                when (action) {
                    ACTION_REMINDER -> {
                        val settings = repository.getSettings()
                        val now = ZonedDateTime.now()
                        val nextAt = ReminderScheduler.scheduleNextReminder(appContext, settings, now)
                        repository.updateNextReminderAtMillis(nextAt ?: 0L)

                        val todayMl = repository.getTodayTotal(now.toLocalDate())
                        if (ReminderScheduler.shouldFireReminder(now, settings, todayMl)) {
                            NotificationHelper.showWaterReminder(
                                context = appContext,
                                todayMl = todayMl,
                                goalMl = settings.dailyGoalMl,
                                ringtoneMode = settings.ringtoneMode,
                                customMessage = settings.customReminderMessage,
                                vibrate = settings.vibrateOnReminder,
                                quickAddPrimaryMl = settings.quickAddPrimaryMl,
                            )
                            if (settings.ringtoneMode == RingtoneMode.VOICE_AND_CHIME ||
                                settings.ringtoneMode == RingtoneMode.CHIME_ONLY
                            ) {
                                RingtonePlayer.playForReminder(appContext, settings.ringtoneMode)
                            }
                        }
                    }

                    ACTION_TEST_ALARM -> {
                        val settings = repository.getSettings()
                        val todayMl = repository.getTodayTotal(ZonedDateTime.now().toLocalDate())
                        NotificationHelper.showWaterReminder(
                            context = appContext,
                            todayMl = todayMl,
                            goalMl = settings.dailyGoalMl,
                            ringtoneMode = settings.ringtoneMode,
                            customMessage = settings.customReminderMessage,
                            vibrate = settings.vibrateOnReminder,
                            quickAddPrimaryMl = settings.quickAddPrimaryMl,
                        )
                        if (settings.ringtoneMode == RingtoneMode.VOICE_AND_CHIME ||
                            settings.ringtoneMode == RingtoneMode.CHIME_ONLY
                        ) {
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
                runCatching {
                    if (wakeLock?.isHeld == true) wakeLock.release()
                }
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_REMINDER = "com.example.hydrodrop.ACTION_REMINDER"
        const val ACTION_MIDNIGHT_RESET = "com.example.hydrodrop.ACTION_MIDNIGHT_RESET"
        const val ACTION_TEST_ALARM = "com.example.hydrodrop.ACTION_TEST_ALARM"
    }
}
