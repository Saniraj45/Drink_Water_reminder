package com.example.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import com.example.MainActivity
import com.example.data.WaterSettings
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

object ReminderScheduler {

    private const val REMINDER_REQUEST_CODE = 3001
    private const val MIDNIGHT_REQUEST_CODE = 3002
    private const val TEST_ALARM_REQUEST_CODE = 3003

    fun canScheduleExactAlarms(context: Context): Boolean {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val powerManager = context.getSystemService(PowerManager::class.java) ?: return true
        return powerManager.isIgnoringBatteryOptimizations(context.packageName)
    }

    /**
     * Schedules the next reminder and returns the scheduled trigger timestamp in epoch millis
     * (or null if reminders are disabled).
     */
    fun scheduleNextReminder(
        context: Context,
        settings: WaterSettings,
        now: ZonedDateTime = ZonedDateTime.now(),
    ): Long? {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return null
        val pendingIntent = reminderPendingIntent(context)

        val triggerAtMillis = computeNextReminderTriggerMillis(now, settings)
        if (triggerAtMillis == null) {
            alarmManager.cancel(pendingIntent)
            return null
        }

        scheduleAlarm(
            context = context,
            alarmManager = alarmManager,
            triggerAtMillis = triggerAtMillis,
            pendingIntent = pendingIntent,
            preferAlarmClock = settings.intervalMinutes < 10,
        )
        return triggerAtMillis
    }

    fun scheduleTestAlarmInSeconds(
        context: Context,
        seconds: Long = 10L,
    ): Long {
        val triggerAtMillis = System.currentTimeMillis() + seconds.coerceAtLeast(3L) * 1000L
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return triggerAtMillis
        scheduleAlarm(
            context = context,
            alarmManager = alarmManager,
            triggerAtMillis = triggerAtMillis,
            pendingIntent = testAlarmPendingIntent(context),
            preferAlarmClock = true,
        )
        return triggerAtMillis
    }

    /**
     * Preserves an already-pending future reminder so opening/resuming the app does not
     * continuously reset the countdown timer. Re-arms the alarm if needed.
     */
    fun ensureReminderScheduled(
        context: Context,
        settings: WaterSettings,
        now: ZonedDateTime = ZonedDateTime.now(),
    ): Long? {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return null
        val pendingIntent = reminderPendingIntent(context)

        if (!settings.remindersEnabled) {
            alarmManager.cancel(pendingIntent)
            return null
        }

        val nowMillis = now.toInstant().toEpochMilli()
        val storedTrigger = settings.nextReminderAtMillis
        val maxReasonableDelayMs = if (settings.intervalMinutes == 1) {
            90_000L
        } else {
            settings.intervalMinutes.coerceAtLeast(1) * 60_000L + 24 * 60 * 60_000L
        }
        if (storedTrigger > nowMillis + 5_000L && storedTrigger - nowMillis <= maxReasonableDelayMs) {
            scheduleAlarm(
                context = context,
                alarmManager = alarmManager,
                triggerAtMillis = storedTrigger,
                pendingIntent = pendingIntent,
                preferAlarmClock = settings.intervalMinutes < 10,
            )
            return storedTrigger
        }

        return scheduleNextReminder(context, settings, now)
    }

    fun cancelReminders(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        alarmManager.cancel(reminderPendingIntent(context))
    }

    fun scheduleMidnightReset(
        context: Context,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val nextMidnight = today.plusDays(1).atTime(0, 0, 5).atZone(zoneId).toInstant().toEpochMilli()
        scheduleAlarm(
            context = context,
            alarmManager = alarmManager,
            triggerAtMillis = nextMidnight,
            pendingIntent = midnightPendingIntent(context),
            preferAlarmClock = false,
        )
    }

    private fun scheduleAlarm(
        context: Context,
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent,
        preferAlarmClock: Boolean,
    ) {
        val canExact = canScheduleExactAlarms(context)

        if (canExact && preferAlarmClock) {
            try {
                val showIntent = PendingIntent.getActivity(
                    context,
                    3004,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
                    pendingIntent,
                )
                return
            } catch (_: SecurityException) {
                // Fall through
            }
        }

        if (canExact || isIgnoringBatteryOptimizations(context)) {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent,
                )
                return
            } catch (_: SecurityException) {
                // Fall back to inexact alarm if exact permission was not granted
            }
        }

        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent,
        )
    }

    fun computeNextReminderTriggerMillis(
        now: ZonedDateTime,
        settings: WaterSettings,
    ): Long? {
        if (!settings.remindersEnabled) return null

        val intervalMins = settings.intervalMinutes.coerceAtLeast(1).toLong()
        val candidate = now.plusMinutes(intervalMins)

        // 1-minute debug test mode always fires in 60 seconds regardless of active hours
        if (intervalMins == 1L) {
            return candidate.toInstant().toEpochMilli()
        }

        val startTime = LocalTime.of(settings.startHour, settings.startMinute)
        val endTime = LocalTime.of(settings.endHour, settings.endMinute)
        val todayStart = now.toLocalDate().atTime(startTime).atZone(now.zone)
        val todayEnd = now.toLocalDate().atTime(endTime).atZone(now.zone)

        val triggerTime = if (!startTime.isAfter(endTime)) {
            when {
                now.isBefore(todayStart) -> todayStart
                !candidate.isAfter(todayEnd) -> candidate
                else -> todayStart.plusDays(1)
            }
        } else {
            // Overnight window fallback if user sets endTime earlier than startTime (e.g. 8 AM to 12 AM midnight)
            val currentTime = now.toLocalTime()
            val insideOvernightWindow = !currentTime.isBefore(startTime) || !currentTime.isAfter(endTime)
            if (insideOvernightWindow) {
                candidate
            } else {
                todayStart
            }
        }

        return triggerTime.toInstant().toEpochMilli()
    }

    fun isWithinReminderWindow(
        now: ZonedDateTime,
        settings: WaterSettings,
        toleranceMinutes: Long = 15L,
    ): Boolean {
        val tol = toleranceMinutes.toInt()
        val startMins = settings.startTotalMinutes - tol
        val endMins = settings.endTotalMinutes + tol
        val nowMins = now.hour * 60 + now.minute

        return if (settings.startTotalMinutes <= settings.endTotalMinutes) {
            nowMins in startMins..endMins
        } else {
            nowMins >= startMins || nowMins <= endMins
        }
    }

    fun shouldFireReminder(
        now: ZonedDateTime,
        settings: WaterSettings,
        todayMl: Int,
    ): Boolean {
        if (!settings.remindersEnabled) return false
        if (settings.intervalMinutes == 1) return true
        if (!isWithinReminderWindow(now, settings)) return false
        if (settings.pauseWhenGoalReached && todayMl >= settings.dailyGoalMl) return false
        return true
    }

    private fun reminderPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, WaterAlarmReceiver::class.java).apply {
            action = WaterAlarmReceiver.ACTION_REMINDER
        }
        return PendingIntent.getBroadcast(
            context,
            REMINDER_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun midnightPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, WaterAlarmReceiver::class.java).apply {
            action = WaterAlarmReceiver.ACTION_MIDNIGHT_RESET
        }
        return PendingIntent.getBroadcast(
            context,
            MIDNIGHT_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun testAlarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, WaterAlarmReceiver::class.java).apply {
            action = WaterAlarmReceiver.ACTION_TEST_ALARM
        }
        return PendingIntent.getBroadcast(
            context,
            TEST_ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
