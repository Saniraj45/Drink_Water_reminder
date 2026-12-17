package com.example.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.data.VolumeUnit
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@SuppressLint("BatteryLife")
fun openBatteryOptimizationSettings(context: Context) {
    val powerManager = context.getSystemService(PowerManager::class.java)
    val isAlreadyIgnored = powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true

    if (!isAlreadyIgnored) {
        val directRequestIntent = Intent(
            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
            Uri.parse("package:${context.packageName}"),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launchedDirect = runCatching {
            context.startActivity(directRequestIntent)
            true
        }.getOrDefault(false)
        if (launchedDirect) return
    }

    if (openAppInfoSettings(context)) return

    val batteryListIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(batteryListIntent) }
}

fun openAppInfoSettings(context: Context): Boolean {
    val appDetailsIntent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null),
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching {
        context.startActivity(appDetailsIntent)
        true
    }.getOrDefault(false)
}

fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val exactIntent = Intent(
            Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
            Uri.fromParts("package", context.packageName, null),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(exactIntent)
        }.onFailure {
            openAppInfoSettings(context)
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

fun formatEpochTime12Hour(epochMillis: Long): String {
    if (epochMillis <= 0L) return ""
    val localDateTime = Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalDateTime()
    val formatter = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
    val timeStr = localDateTime.toLocalTime().format(formatter)
    return if (localDateTime.toLocalDate() == LocalDate.now()) {
        "Today at $timeStr"
    } else {
        "Tomorrow at $timeStr"
    }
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
