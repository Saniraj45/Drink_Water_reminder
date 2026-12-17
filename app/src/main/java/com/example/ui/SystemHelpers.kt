package com.example.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.data.VolumeUnit
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

fun openBatteryOptimizationSettings(context: Context) {
    val batteryIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
    val fallbackIntent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null),
    )
    runCatching {
        context.startActivity(batteryIntent)
    }.onFailure {
        runCatching { context.startActivity(fallbackIntent) }
    }
}

fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val exactIntent = Intent(
            Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
            Uri.fromParts("package", context.packageName, null),
        )
        runCatching {
            context.startActivity(exactIntent)
        }.onFailure {
            val appDetails = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null),
            )
            runCatching { context.startActivity(appDetails) }
        }
    }
}

fun shareRingtoneWavFile(context: Context, file: File) {
    if (!file.exists()) return
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file,
    )
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "audio/wav"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "HydroDrop Water Reminder Ringtone")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(shareIntent, "Share Water Reminder Ringtone"))
}

fun formatTime12Hour(hour: Int, minute: Int): String {
    val formatter = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
    return LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59)).format(formatter)
}

fun formatHistoryDate(date: LocalDate, today: LocalDate = LocalDate.now()): String {
    return when (date) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> date.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()))
    }
}

fun formatMl(ml: Int): String = String.format(Locale.getDefault(), "%,d ml", ml)

fun formatLitersShort(ml: Int): String {
    val liters = ml / 1000.0
    val formatted = String.format(Locale.US, "%.2f", liters)
        .trimEnd('0')
        .trimEnd('.')
    return "$formatted L"
}

fun formatVolume(ml: Int, unit: VolumeUnit): String {
    return when (unit) {
        VolumeUnit.MILLILITERS -> formatMl(ml)
        VolumeUnit.LITERS -> formatLitersShort(ml)
    }
}
