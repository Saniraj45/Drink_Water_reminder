package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.AppThemeMode
import com.example.data.RingtoneMode
import com.example.data.VolumeUnit
import com.example.data.WaterSettings
import com.example.reminder.ReminderScheduler
import kotlinx.coroutines.launch
import java.io.File
import java.time.ZonedDateTime

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: WaterUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onUpdateGoal: (Int) -> Unit,
    onToggleReminders: (Boolean) -> Unit,
    onUpdateInterval: (Int) -> Unit,
    onUpdateStartTime: (Int, Int) -> Unit,
    onUpdateEndTime: (Int, Int) -> Unit,
    onUpdateActiveHours: (Int, Int, Int, Int) -> Unit,
    onUpdateRingtoneMode: (RingtoneMode) -> Unit,
    onUpdateQuickAddSizes: (Int, Int) -> Unit,
    onUpdateVolumeUnit: (VolumeUnit) -> Unit,
    onUpdateThemeMode: (AppThemeMode) -> Unit,
    onUpdateVibrateOnReminder: (Boolean) -> Unit,
    onUpdatePauseWhenGoalReached: (Boolean) -> Unit,
    onUpdateCustomReminderMessage: (String) -> Unit,
    onToggleRingtonePreview: () -> Unit,
    onPrepareRingtoneShare: (onReady: (File) -> Unit) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onSendTestNotification: () -> Unit,
    onScheduleTestAlarm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var goalInput by remember(uiState.dailyGoalMl) {
        mutableStateOf(uiState.dailyGoalMl.toString())
    }
    var customMsgInput by remember(uiState.settings.customReminderMessage) {
        mutableStateOf(uiState.settings.customReminderMessage)
    }
    var pickingStartTime by remember { mutableStateOf(false) }
    var pickingEndTime by remember { mutableStateOf(false) }

    val parsedGoal = goalInput.trim().toIntOrNull()
    val goalIsValid = parsedGoal != null && parsedGoal in 500..15000

    val intervalOptions = remember {
        if (BuildConfig.DEBUG) listOf(1, 15, 30, 45, 60, 90) else listOf(15, 30, 45, 60, 90)
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.settings_title)) },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.nav_back),
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
            ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Daily Goal Card
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Daily Water Goal",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "Default is 5,000 ml (5 litres). Pick a preset or enter a custom goal.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            listOf(3000, 4000, 5000, 6000).forEach { preset ->
                                FilterChip(
                                    selected = uiState.dailyGoalMl == preset,
                                    onClick = {
                                        goalInput = preset.toString()
                                        onUpdateGoal(preset)
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Goal set to ${formatMl(preset)}")
                                        }
                                    },
                                    label = { Text("${preset / 1000} L") },
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedTextField(
                                value = goalInput,
                                onValueChange = { value ->
                                    if (value.all { it.isDigit() } && value.length <= 5) {
                                        goalInput = value
                                    }
                                },
                                label = { Text("Goal (ml)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                isError = !goalIsValid && goalInput.isNotEmpty(),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("goal_input"),
                            )
                            Button(
                                onClick = {
                                    parsedGoal?.let {
                                        onUpdateGoal(it)
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Goal saved: ${formatMl(it)}")
                                        }
                                    }
                                },
                                enabled = goalIsValid,
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("save_goal_button"),
                            ) {
                                Text("Save")
                            }
                        }
                    }
                }

                // Reminder Sound & Notification Style Card
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.MusicNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Reminder Sound & Style",
                                style = MaterialTheme.typography.titleLarge,
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            RingtoneMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = uiState.settings.ringtoneMode == mode,
                                    onClick = {
                                        onUpdateRingtoneMode(mode)
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Mode: ${mode.label}")
                                        }
                                    },
                                    label = { Text(mode.label) },
                                    modifier = Modifier.testTag("ringtone_mode_${mode.name.lowercase()}"),
                                )
                            }
                        }

                        Text(
                            text = when (uiState.settings.ringtoneMode) {
                                RingtoneMode.VOICE_AND_CHIME ->
                                    "Plays the water-drop chime plus spoken voice reminder."
                                RingtoneMode.CHIME_ONLY ->
                                    "Plays a short, refreshing water-droplet chime."
                                RingtoneMode.NOTIFICATION_ONLY ->
                                    "Standard app notification (like WhatsApp) using your phone's default notification sound."
                                RingtoneMode.SILENT_NOTIFICATION ->
                                    "Shows a silent notification banner with no sound."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "\"${uiState.settings.customReminderMessage}\"",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontStyle = FontStyle.Italic,
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(12.dp),
                            )
                        }

                        OutlinedTextField(
                            value = customMsgInput,
                            onValueChange = { if (it.length <= 140) customMsgInput = it },
                            label = { Text("Custom reminder message") },
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    onUpdateCustomReminderMessage(customMsgInput)
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Reminder message updated")
                                    }
                                },
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Text("Save Message")
                            }
                            TextButton(
                                onClick = {
                                    customMsgInput = WaterSettings.DEFAULT_REMINDER_MESSAGE
                                    onUpdateCustomReminderMessage(WaterSettings.DEFAULT_REMINDER_MESSAGE)
                                },
                                modifier = Modifier.height(48.dp),
                            ) {
                                Text("Reset")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            FilledTonalButton(
                                onClick = onToggleRingtonePreview,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("preview_ringtone_button"),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(
                                    imageVector = if (uiState.isPreviewingRingtone) {
                                        Icons.Outlined.Stop
                                    } else {
                                        Icons.Outlined.PlayArrow
                                    },
                                    contentDescription = null,
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (uiState.isPreviewingRingtone) "Stop" else "Preview")
                            }

                            OutlinedButton(
                                onClick = {
                                    onPrepareRingtoneShare { file ->
                                        shareRingtoneWavFile(context, file)
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("share_ringtone_button"),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Share,
                                    contentDescription = null,
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share .wav")
                            }
                        }
                    }
                }

                // Reminders Schedule Card
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Water Reminders",
                                    style = MaterialTheme.typography.titleLarge,
                                )
                                val nextLabel = if (uiState.settings.remindersEnabled &&
                                    uiState.settings.nextReminderAtMillis > 0L
                                ) {
                                    "Next: ${formatEpochTime12Hour(uiState.settings.nextReminderAtMillis)}"
                                } else {
                                    "Repeats automatically after reboots"
                                }
                                Text(
                                    text = nextLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = uiState.settings.remindersEnabled,
                                onCheckedChange = onToggleReminders,
                                modifier = Modifier.testTag("reminders_switch"),
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

                        Text(
                            text = "Reminder Interval",
                            style = MaterialTheme.typography.titleMedium,
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            intervalOptions.forEach { mins ->
                                val label = if (mins == 1) "1 min (Test)" else "$mins min"
                                FilterChip(
                                    selected = uiState.settings.intervalMinutes == mins,
                                    enabled = uiState.settings.remindersEnabled,
                                    onClick = {
                                        onUpdateInterval(mins)
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Reminder interval: $label")
                                        }
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("interval_chip_$mins"),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Vibrate on Reminder",
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Switch(
                                checked = uiState.settings.vibrateOnReminder,
                                onCheckedChange = onUpdateVibrateOnReminder,
                                enabled = uiState.settings.remindersEnabled,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Pause After Goal Reached",
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                                Text(
                                    text = "Stop reminders once today's target is met",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = uiState.settings.pauseWhenGoalReached,
                                onCheckedChange = onUpdatePauseWhenGoalReached,
                                enabled = uiState.settings.remindersEnabled,
                            )
                        }

                        Text(
                            text = "Active Hours",
                            style = MaterialTheme.typography.titleMedium,
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            val is7to22 = uiState.settings.startHour == 7 && uiState.settings.startMinute == 0 &&
                                uiState.settings.endHour == 22 && uiState.settings.endMinute == 0
                            val is8to23 = uiState.settings.startHour == 8 && uiState.settings.startMinute == 0 &&
                                uiState.settings.endHour == 23 && uiState.settings.endMinute == 0
                            val isAllDay = uiState.settings.startHour == 0 && uiState.settings.startMinute == 0 &&
                                uiState.settings.endHour == 23 && uiState.settings.endMinute == 59

                            FilterChip(
                                selected = is7to22,
                                enabled = uiState.settings.remindersEnabled,
                                onClick = { onUpdateActiveHours(7, 0, 22, 0) },
                                label = { Text("7 AM – 10 PM") },
                            )
                            FilterChip(
                                selected = is8to23,
                                enabled = uiState.settings.remindersEnabled,
                                onClick = { onUpdateActiveHours(8, 0, 23, 0) },
                                label = { Text("8 AM – 11 PM") },
                            )
                            FilterChip(
                                selected = isAllDay,
                                enabled = uiState.settings.remindersEnabled,
                                onClick = { onUpdateActiveHours(0, 0, 23, 59) },
                                label = { Text("All Day (24h)") },
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OutlinedButton(
                                onClick = { pickingStartTime = true },
                                enabled = uiState.settings.remindersEnabled,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(58.dp)
                                    .testTag("start_time_button"),
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "Start",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = formatTime12Hour(
                                            uiState.settings.startHour,
                                            uiState.settings.startMinute,
                                        ),
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = { pickingEndTime = true },
                                enabled = uiState.settings.remindersEnabled,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(58.dp)
                                    .testTag("end_time_button"),
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "End",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = formatTime12Hour(
                                            uiState.settings.endHour,
                                            uiState.settings.endMinute,
                                        ),
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
                            }
                        }

                        val outsideActiveWindow = remember(uiState.settings) {
                            uiState.settings.remindersEnabled &&
                                uiState.settings.intervalMinutes != 1 &&
                                !ReminderScheduler.isWithinReminderWindow(
                                    now = ZonedDateTime.now(),
                                    settings = uiState.settings,
                                    toleranceMinutes = 0L,
                                )
                        }
                        if (outsideActiveWindow) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "Current time is outside active hours. Scheduled reminders will resume at " +
                                        "${formatTime12Hour(uiState.settings.startHour, uiState.settings.startMinute)} " +
                                        "(note: 12:00 PM is noon, 12:00 AM is midnight). 1 min (Test) always fires anytime.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }
                    }
                }

                // Personalize & Customizations Card
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Customizations",
                                style = MaterialTheme.typography.titleLarge,
                            )
                        }

                        Text(
                            text = "Glass Button Size",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            listOf(200, 250, 300, 350).forEach { ml ->
                                FilterChip(
                                    selected = uiState.settings.quickAddPrimaryMl == ml,
                                    onClick = {
                                        onUpdateQuickAddSizes(ml, uiState.settings.quickAddSecondaryMl)
                                    },
                                    label = { Text("$ml ml") },
                                )
                            }
                        }

                        Text(
                            text = "Bottle Button Size",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            listOf(500, 750, 1000).forEach { ml ->
                                FilterChip(
                                    selected = uiState.settings.quickAddSecondaryMl == ml,
                                    onClick = {
                                        onUpdateQuickAddSizes(uiState.settings.quickAddPrimaryMl, ml)
                                    },
                                    label = { Text("$ml ml") },
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                        Text(
                            text = "Display Unit",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            VolumeUnit.entries.forEach { unit ->
                                FilterChip(
                                    selected = uiState.settings.volumeUnit == unit,
                                    onClick = { onUpdateVolumeUnit(unit) },
                                    label = { Text(unit.label) },
                                )
                            }
                        }

                        Text(
                            text = "App Theme",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AppThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = uiState.settings.themeMode == mode,
                                    onClick = { onUpdateThemeMode(mode) },
                                    label = { Text(mode.label) },
                                )
                            }
                        }
                    }
                }

                // Reliability & Testing Card
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Reliability & Testing",
                            style = MaterialTheme.typography.titleLarge,
                        )

                        ReliabilityRow(
                            title = "Notification Permission",
                            status = if (uiState.hasNotificationPermission) "Allowed" else "Needed",
                            isReady = uiState.hasNotificationPermission,
                            actionLabel = "Allow",
                            onAction = onRequestNotificationPermission,
                        )

                        ReliabilityRow(
                            title = "Exact Alarm Permission",
                            status = if (uiState.canScheduleExactAlarms) "Allowed" else "Inexact fallback",
                            isReady = uiState.canScheduleExactAlarms,
                            actionLabel = "Enable",
                            onAction = { openExactAlarmSettings(context) },
                        )

                        ReliabilityRow(
                            title = "Battery Optimization",
                            status = if (uiState.isIgnoringBatteryOptimizations) {
                                "Unrestricted"
                            } else {
                                "Optimized (tap Allow to fix)"
                            },
                            isReady = uiState.isIgnoringBatteryOptimizations,
                            actionLabel = if (uiState.isIgnoringBatteryOptimizations) "App Info" else "Allow",
                            alwaysShowAction = true,
                            onAction = { openBatteryOptimizationSettings(context) },
                        )

                        Text(
                            text = "Tip for Xiaomi, Realme, Vivo, and Oppo: open App Info below, set Battery " +
                                "to \"Unrestricted\" / \"No restrictions\", and enable Autostart.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        OutlinedButton(
                            onClick = { openAppInfoSettings(context) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("app_info_settings_button"),
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            Text("Open App Info (Battery & Autostart)")
                        }

                        FilledTonalButton(
                            onClick = {
                                if (!uiState.hasNotificationPermission) {
                                    onRequestNotificationPermission()
                                } else {
                                    onSendTestNotification()
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Test reminder notification sent!")
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("test_notification_button"),
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Send Test Reminder Now")
                        }

                        OutlinedButton(
                            onClick = {
                                if (!uiState.hasNotificationPermission) {
                                    onRequestNotificationPermission()
                                } else {
                                    onScheduleTestAlarm()
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Background test alarm set for 10 seconds!")
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("test_alarm_10s_button"),
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            Text("Test Background Alarm (10 sec)")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (pickingStartTime) {
        TimePickerDialogWrapper(
            title = "Start reminders at",
            initialHour = uiState.settings.startHour,
            initialMinute = uiState.settings.startMinute,
            onDismiss = { pickingStartTime = false },
            onConfirm = { hour, minute ->
                pickingStartTime = false
                onUpdateStartTime(hour, minute)
            },
        )
    }

    if (pickingEndTime) {
        TimePickerDialogWrapper(
            title = "Stop reminders at",
            initialHour = uiState.settings.endHour,
            initialMinute = uiState.settings.endMinute,
            onDismiss = { pickingEndTime = false },
            onConfirm = { hour, minute ->
                pickingEndTime = false
                onUpdateEndTime(hour, minute)
            },
        )
    }
}

@Composable
private fun ReliabilityRow(
    title: String,
    status: String,
    isReady: Boolean,
    actionLabel: String,
    alwaysShowAction: Boolean = false,
    onAction: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = status,
                style = MaterialTheme.typography.labelMedium,
                color = if (isReady) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.error
                },
            )
        }
        if (!isReady || alwaysShowAction) {
            TextButton(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerDialogWrapper(
    title: String,
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit,
) {
    val state = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = false,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { TimePicker(state = state) },
        confirmButton = {
            Button(onClick = { onConfirm(state.hour, state.minute) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
