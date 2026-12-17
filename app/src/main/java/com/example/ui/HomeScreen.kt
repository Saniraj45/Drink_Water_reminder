package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.LocalDrink
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DaySummary
import com.example.data.VolumeUnit
import com.example.reminder.ReminderScheduler
import com.example.ui.theme.AquaCyan
import com.example.ui.theme.OceanBlue
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.SuccessTeal
import kotlinx.coroutines.launch
import java.time.ZonedDateTime

@Composable
fun HomeScreen(
    uiState: WaterUiState,
    snackbarHostState: SnackbarHostState,
    onAddWater: (Int) -> Unit,
    onUndoLast: (onUndone: (Int) -> Unit) -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenSettings: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onDismissBatteryPrompt: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showCustomDialog by remember { mutableStateOf(false) }

    val primaryCupMl = uiState.settings.quickAddPrimaryMl
    val secondaryCupMl = uiState.settings.quickAddSecondaryMl
    val unit = uiState.settings.volumeUnit

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background,
                    )
                )
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                HomeTopBar(
                    onOpenCalendar = onOpenCalendar,
                    onOpenSettings = onOpenSettings,
                )

                if (!uiState.hasNotificationPermission) {
                    PermissionBanner(
                        icon = Icons.Outlined.NotificationsOff,
                        title = "Notifications are off",
                        description = "Allow notifications so HydroDrop can remind you to drink water.",
                        actionLabel = "Allow",
                        onAction = onRequestNotificationPermission,
                    )
                }
                if (!uiState.canScheduleExactAlarms && uiState.settings.remindersEnabled) {
                    PermissionBanner(
                        icon = Icons.Outlined.Schedule,
                        title = "Exact alarms recommended",
                        description = "Enable exact alarms so reminders arrive right on schedule.",
                        actionLabel = "Enable",
                        onAction = { openExactAlarmSettings(context) },
                    )
                }
                if (!uiState.isIgnoringBatteryOptimizations && uiState.settings.remindersEnabled) {
                    PermissionBanner(
                        icon = Icons.Outlined.BatteryAlert,
                        title = "Battery optimization is active",
                        description = "Allow unrestricted background use so reminders always fire on time.",
                        actionLabel = "Fix",
                        onAction = { openBatteryOptimizationSettings(context) },
                    )
                }

                val isOutsideActiveHours = remember(uiState.settings) {
                    uiState.settings.remindersEnabled &&
                        uiState.settings.intervalMinutes != 1 &&
                        !ReminderScheduler.isWithinReminderWindow(
                            now = ZonedDateTime.now(),
                            settings = uiState.settings,
                            toleranceMinutes = 0L,
                        )
                }
                val activeHoursRange = "${
                    formatTime12Hour(uiState.settings.startHour, uiState.settings.startMinute)
                } – ${
                    formatTime12Hour(uiState.settings.endHour, uiState.settings.endMinute)
                }"

                ProgressRingCard(
                    todayMl = uiState.todayMl,
                    goalMl = uiState.dailyGoalMl,
                    remainingMl = uiState.remainingMl,
                    percentage = uiState.percentage,
                    progressFraction = uiState.progressFraction,
                    unit = unit,
                    nextReminderAtMillis = if (uiState.settings.remindersEnabled) {
                        uiState.settings.nextReminderAtMillis
                    } else {
                        0L
                    },
                    isOutsideActiveHours = isOutsideActiveHours,
                    activeHoursRange = activeHoursRange,
                    onEditActiveHours = onOpenSettings,
                )

                QuickAddRow(
                    primaryCupMl = primaryCupMl,
                    secondaryCupMl = secondaryCupMl,
                    onAddPrimary = {
                        onAddWater(primaryCupMl)
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar("Added +$primaryCupMl ml")
                        }
                    },
                    onAddSecondary = {
                        onAddWater(secondaryCupMl)
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar("Added +$secondaryCupMl ml")
                        }
                    },
                    onOpenCustom = { showCustomDialog = true },
                )

                AnimatedVisibility(visible = uiState.lastEntryToday != null) {
                    val lastAmount = uiState.lastEntryToday?.amountMl ?: 0
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        OutlinedButton(
                            onClick = {
                                onUndoLast { removedMl ->
                                    scope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        snackbarHostState.showSnackbar("Removed +$removedMl ml")
                                    }
                                }
                            },
                            modifier = Modifier.testTag("undo_button"),
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Undo,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Undo last (+$lastAmount ml)")
                        }
                    }
                }

                SevenDayHistoryCard(
                    history = uiState.history,
                    unit = unit,
                    onOpenCalendar = onOpenCalendar,
                )

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showCustomDialog) {
        CustomAmountDialog(
            onDismiss = { showCustomDialog = false },
            onConfirm = { amount ->
                showCustomDialog = false
                onAddWater(amount)
                scope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar("Added +$amount ml")
                }
            },
        )
    }

    if (uiState.showOneTimeBatteryPrompt) {
        AlertDialog(
            onDismissRequest = onDismissBatteryPrompt,
            icon = {
                Icon(
                    imageVector = Icons.Outlined.BatteryAlert,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            title = {
                Text("Keep reminders reliable")
            },
            text = {
                Text(
                    "Battery optimization can stop water reminders when your screen is off—" +
                        "especially on Xiaomi, Realme, Vivo, and Oppo phones. Please set HydroDrop " +
                        "to \"No restrictions\" or \"Unrestricted\" in Battery settings.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        openBatteryOptimizationSettings(context)
                    },
                ) {
                    Text("Allow Now")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissBatteryPrompt) {
                    Text("Later")
                }
            },
        )
    }
}

@Composable
private fun HomeTopBar(
    onOpenCalendar: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.WaterDrop,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Daily Hydration Tracker",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onOpenCalendar,
                modifier = Modifier.testTag("calendar_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarMonth,
                    contentDescription = "Calendar",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(24.dp),
                )
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("settings_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.nav_settings),
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

@Composable
private fun PermissionBanner(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            FilledTonalButton(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
private fun ProgressRingCard(
    todayMl: Int,
    goalMl: Int,
    remainingMl: Int,
    percentage: Int,
    progressFraction: Float,
    unit: VolumeUnit,
    nextReminderAtMillis: Long,
    isOutsideActiveHours: Boolean,
    activeHoursRange: String,
    onEditActiveHours: () -> Unit,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "water_ring_progress",
    )

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val goalReached = todayMl >= goalMl && goalMl > 0

    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(228.dp),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 20.dp.toPx()
                    val diameter = size.minDimension - strokeWidth
                    val topLeft = Offset(
                        x = (size.width - diameter) / 2f,
                        y = (size.height - diameter) / 2f,
                    )
                    val arcSize = Size(diameter, diameter)

                    drawArc(
                        color = trackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )

                    if (animatedProgress > 0f) {
                        val sweep = (animatedProgress * 360f).coerceIn(2f, 360f)
                        drawArc(
                            brush = Brush.linearGradient(
                                colors = if (goalReached) {
                                    listOf(OceanBlue, AquaCyan, SuccessTeal)
                                } else {
                                    listOf(OceanBlue, SkyBlue, AquaCyan)
                                }
                            ),
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (goalReached) SuccessMint else MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = "$percentage%",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (goalReached) SuccessTeal else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = formatVolume(todayMl, unit),
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("today_total_text"),
                    )
                    Text(
                        text = "of ${formatVolume(goalMl, unit)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (goalReached) SuccessMint else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.WaterDrop,
                        contentDescription = null,
                        tint = if (goalReached) SuccessTeal else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (goalReached) {
                            "\uD83C\uDF89 Daily target completed!"
                        } else {
                            "${formatVolume(remainingMl, unit)} left today"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (goalReached) SuccessTeal else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            if (nextReminderAtMillis > 0L) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Next reminder: ${formatEpochTime12Hour(nextReminderAtMillis)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                        }
                        if (isOutsideActiveHours) {
                            Spacer(modifier = Modifier.height(4.dp))
                            TextButton(
                                onClick = onEditActiveHours,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            ) {
                                Text(
                                    text = "Outside active hours ($activeHoursRange) • Edit",
                                    style = MaterialTheme.typography.labelMedium,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickAddRow(
    primaryCupMl: Int,
    secondaryCupMl: Int,
    onAddPrimary: () -> Unit,
    onAddSecondary: () -> Unit,
    onOpenCustom: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(
            onClick = onAddPrimary,
            modifier = Modifier
                .weight(1f)
                .height(68.dp)
                .testTag("quick_add_250"),
            shape = RoundedCornerShape(18.dp),
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.LocalDrink,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "+$primaryCupMl ml",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "Glass",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }

        FilledTonalButton(
            onClick = onAddSecondary,
            modifier = Modifier
                .weight(1f)
                .height(68.dp)
                .testTag("quick_add_500"),
            shape = RoundedCornerShape(18.dp),
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.WaterDrop,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "+$secondaryCupMl ml",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "Bottle",
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }

        OutlinedButton(
            onClick = onOpenCustom,
            modifier = Modifier
                .weight(1f)
                .height(68.dp)
                .testTag("quick_add_custom"),
            shape = RoundedCornerShape(18.dp),
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Custom",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun SevenDayHistoryCard(
    history: List<DaySummary>,
    unit: VolumeUnit,
    onOpenCalendar: () -> Unit,
) {
    val goalsMetCount = history.count { it.reachedGoal }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Last 7 Days",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = "$goalsMetCount/${history.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
                TextButton(onClick = onOpenCalendar) {
                    Text("Calendar")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (history.isEmpty()) {
                Text(
                    text = "Log your first glass of water to start tracking your week.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            } else {
                history.forEachIndexed { index, day ->
                    HistoryDayRow(day = day, unit = unit)
                    if (index < history.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 10.dp),
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryDayRow(day: DaySummary, unit: VolumeUnit) {
    val progress = if (day.goalMl <= 0) 0f else (day.totalMl.toFloat() / day.goalMl.toFloat()).coerceIn(0f, 1f)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = formatHistoryDate(day.date),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (indexIsToday(day)) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(96.dp),
        )

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = if (day.reachedGoal) SuccessTeal else MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )

        Spacer(modifier = Modifier.width(12.dp))

        Text(
            text = formatVolume(day.totalMl, unit),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.widthIn(min = 74.dp),
        )

        Spacer(modifier = Modifier.width(6.dp))

        Box(
            modifier = Modifier.width(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (day.reachedGoal) {
                Text(
                    text = "✅",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

private fun indexIsToday(day: DaySummary): Boolean =
    day.date == java.time.LocalDate.now()

@Composable
private fun CustomAmountDialog(
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var inputText by remember { mutableStateOf("350") }
    val presets = listOf(150, 300, 750, 1000)
    val parsedAmount = inputText.trim().toIntOrNull()
    val isValid = parsedAmount != null && parsedAmount in 10..5000

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add custom amount") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                presets.chunked(2).forEach { rowPresets ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowPresets.forEach { preset ->
                            FilterChip(
                                selected = parsedAmount == preset,
                                onClick = { inputText = preset.toString() },
                                label = {
                                    Box(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "$preset ml",
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { value ->
                        if (value.all { it.isDigit() } && value.length <= 4) {
                            inputText = value
                        }
                    },
                    label = { Text("Amount (ml)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = {
                        if (!isValid && inputText.isNotEmpty()) {
                            Text("Enter between 10 and 5000 ml")
                        }
                    },
                    isError = !isValid && inputText.isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_amount_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { parsedAmount?.let(onConfirm) },
                enabled = isValid,
                modifier = Modifier.testTag("custom_amount_confirm"),
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
