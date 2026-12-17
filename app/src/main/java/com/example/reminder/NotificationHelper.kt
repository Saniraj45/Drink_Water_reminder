package com.example.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.RingtoneMode
import com.example.data.WaterSettings

object NotificationHelper {

    const val CHANNEL_ID_DEFAULT = "water_reminders"
    const val CHANNEL_ID_CUSTOM_AUDIO = "water_reminders_custom_audio"
    const val CHANNEL_ID_SILENT = "water_reminders_silent"
    const val NOTIFICATION_ID = 1001

    fun createNotificationChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val notificationSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val notificationAudioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val defaultChannel = NotificationChannel(
            CHANNEL_ID_DEFAULT,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.notification_channel_description)
            setSound(notificationSoundUri, notificationAudioAttrs)
            enableVibration(true)
            enableLights(true)
        }

        // Channel without system sound so RingtonePlayer can play voice/chime without double-beeping,
        // while keeping IMPORTANCE_HIGH for heads-up banner alerts.
        val customAudioChannel = NotificationChannel(
            CHANNEL_ID_CUSTOM_AUDIO,
            "${context.getString(R.string.notification_channel_name)} (Voice & Chime)",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.notification_channel_description)
            setSound(null, null)
            enableVibration(true)
            enableLights(true)
        }

        val silentBannerChannel = NotificationChannel(
            CHANNEL_ID_SILENT,
            "${context.getString(R.string.notification_channel_name)} (Silent)",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Quiet hydration notification banners without sound."
            setSound(null, null)
            enableVibration(false)
        }

        manager.createNotificationChannel(defaultChannel)
        manager.createNotificationChannel(customAudioChannel)
        manager.createNotificationChannel(silentBannerChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showWaterReminder(
        context: Context,
        todayMl: Int,
        goalMl: Int,
        ringtoneMode: RingtoneMode = RingtoneMode.NOTIFICATION_ONLY,
        customMessage: String = WaterSettings.DEFAULT_REMINDER_MESSAGE,
        vibrate: Boolean = true,
        quickAddPrimaryMl: Int = WaterSettings.DEFAULT_CUP_1_ML,
    ) {
        createNotificationChannel(context)
        if (!hasNotificationPermission(context)) return

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            100,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val drankIntent = Intent(context, ReminderActionReceiver::class.java).apply {
            action = ReminderActionReceiver.ACTION_DRANK_250
            putExtra(ReminderActionReceiver.EXTRA_AMOUNT_ML, quickAddPrimaryMl)
        }
        val drankPendingIntent = PendingIntent.getBroadcast(
            context,
            200,
            drankIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val remainingMl = (goalMl - todayMl).coerceAtLeast(0)
        val progressLine = if (remainingMl == 0) {
            "Today: %,d ml / %,d ml — Daily goal reached!".format(todayMl, goalMl)
        } else {
            "Today: %,d ml / %,d ml — %,d ml left".format(todayMl, goalMl, remainingMl)
        }
        val displayMessage = customMessage.ifBlank { WaterSettings.DEFAULT_REMINDER_MESSAGE }
        val fullMessage = "$displayMessage\n$progressLine"

        val channelId = when (ringtoneMode) {
            RingtoneMode.NOTIFICATION_ONLY -> CHANNEL_ID_DEFAULT
            RingtoneMode.SILENT_NOTIFICATION -> CHANNEL_ID_SILENT
            RingtoneMode.VOICE_AND_CHIME, RingtoneMode.CHIME_ONLY -> CHANNEL_ID_CUSTOM_AUDIO
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_water_drop)
            .setContentTitle(context.getString(R.string.notification_title))
            .setContentText(displayMessage)
            .setStyle(NotificationCompat.BigTextStyle().bigText(fullMessage))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setWhen(System.currentTimeMillis())
            .setShowWhen(true)
            .setOnlyAlertOnce(false)
            .setPriority(
                if (ringtoneMode == RingtoneMode.SILENT_NOTIFICATION) {
                    NotificationCompat.PRIORITY_DEFAULT
                } else {
                    NotificationCompat.PRIORITY_HIGH
                }
            )
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent)
            .addAction(
                R.drawable.ic_water_drop,
                "I drank $quickAddPrimaryMl ml",
                drankPendingIntent,
            )

        if (!vibrate || ringtoneMode == RingtoneMode.SILENT_NOTIFICATION) {
            builder.setVibrate(longArrayOf(0L))
        }
        if (ringtoneMode == RingtoneMode.SILENT_NOTIFICATION) {
            builder.setSilent(true)
        }

        try {
            val compatManager = NotificationManagerCompat.from(context)
            compatManager.cancel(NOTIFICATION_ID)
            compatManager.notify(NOTIFICATION_ID, builder.build())
        } catch (_: SecurityException) {
            // Permission was revoked between check and notify
        }
    }

    fun cancelReminder(context: Context) {
        NotificationManagerCompat.from(context).cancelAll()
    }
}
