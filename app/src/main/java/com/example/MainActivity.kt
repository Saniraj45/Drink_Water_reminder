package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.AppThemeMode
import com.example.reminder.NotificationHelper
import com.example.ui.CalendarScreen
import com.example.ui.GoalCelebrationDialog
import com.example.ui.HomeScreen
import com.example.ui.SettingsScreen
import com.example.ui.WaterViewModel
import com.example.ui.theme.HydroDropTheme

const val ROUTE_HOME = "home"
const val ROUTE_CALENDAR = "calendar"
const val ROUTE_SETTINGS = "settings"

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper.createNotificationChannel(this)

        setContent {
            val viewModel: WaterViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val selectedCalendarDate by viewModel.selectedCalendarDate.collectAsStateWithLifecycle()
            val selectedDateEntries by viewModel.selectedDateEntries.collectAsStateWithLifecycle()

            val darkTheme = when (uiState.settings.themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            HydroDropTheme(darkTheme = darkTheme) {
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_HOME
                val snackbarHostState = remember { SnackbarHostState() }
                val lifecycleOwner = LocalLifecycleOwner.current

                val notificationPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission(),
                ) {
                    viewModel.refreshSystemStatus()
                }

                val requestNotifications = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }

                LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !NotificationHelper.hasNotificationPermission(this@MainActivity)
                    ) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }

                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            viewModel.refreshSystemStatus()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                val navigateToTab: (String) -> Unit = { route ->
                    navController.navigate(route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    containerColor = MaterialTheme.colorScheme.background,
                    bottomBar = {
                        NavigationBar {
                            NavigationBarItem(
                                selected = currentRoute == ROUTE_HOME,
                                onClick = { navigateToTab(ROUTE_HOME) },
                                icon = {
                                    Icon(
                                        imageVector = if (currentRoute == ROUTE_HOME) {
                                            Icons.Filled.WaterDrop
                                        } else {
                                            Icons.Outlined.WaterDrop
                                        },
                                        contentDescription = "Today",
                                    )
                                },
                                label = { Text("Today") },
                                modifier = Modifier.testTag("nav_today"),
                            )
                            NavigationBarItem(
                                selected = currentRoute == ROUTE_CALENDAR,
                                onClick = { navigateToTab(ROUTE_CALENDAR) },
                                icon = {
                                    Icon(
                                        imageVector = if (currentRoute == ROUTE_CALENDAR) {
                                            Icons.Filled.CalendarMonth
                                        } else {
                                            Icons.Outlined.CalendarMonth
                                        },
                                        contentDescription = "Calendar",
                                    )
                                },
                                label = { Text("Calendar") },
                                modifier = Modifier.testTag("nav_calendar"),
                            )
                            NavigationBarItem(
                                selected = currentRoute == ROUTE_SETTINGS,
                                onClick = { navigateToTab(ROUTE_SETTINGS) },
                                icon = {
                                    Icon(
                                        imageVector = if (currentRoute == ROUTE_SETTINGS) {
                                            Icons.Filled.Settings
                                        } else {
                                            Icons.Outlined.Settings
                                        },
                                        contentDescription = "Settings",
                                    )
                                },
                                label = { Text("Settings") },
                                modifier = Modifier.testTag("nav_settings"),
                            )
                        }
                    },
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_HOME,
                        modifier = Modifier.padding(innerPadding),
                    ) {
                        composable(ROUTE_HOME) {
                            HomeScreen(
                                uiState = uiState,
                                snackbarHostState = snackbarHostState,
                                onAddWater = { amount -> viewModel.addWater(amount) },
                                onUndoLast = viewModel::undoLastEntry,
                                onOpenCalendar = { navigateToTab(ROUTE_CALENDAR) },
                                onOpenSettings = { navigateToTab(ROUTE_SETTINGS) },
                                onRequestNotificationPermission = requestNotifications,
                                onDismissBatteryPrompt = viewModel::dismissBatteryPrompt,
                            )
                        }

                        composable(ROUTE_CALENDAR) {
                            CalendarScreen(
                                uiState = uiState,
                                selectedDate = selectedCalendarDate,
                                selectedDateEntries = selectedDateEntries,
                                onSelectDate = viewModel::selectCalendarDate,
                                onAddWaterForDate = { amount, date ->
                                    viewModel.addWater(amount, date)
                                },
                                onDeleteEntry = viewModel::deleteEntryById,
                            )
                        }

                        composable(ROUTE_SETTINGS) {
                            SettingsScreen(
                                uiState = uiState,
                                snackbarHostState = snackbarHostState,
                                onBack = { navigateToTab(ROUTE_HOME) },
                                onUpdateGoal = viewModel::updateDailyGoal,
                                onToggleReminders = viewModel::setRemindersEnabled,
                                onUpdateInterval = viewModel::updateIntervalMinutes,
                                onUpdateStartTime = viewModel::updateStartTime,
                                onUpdateEndTime = viewModel::updateEndTime,
                                onUpdateActiveHours = viewModel::updateActiveHours,
                                onUpdateRingtoneMode = viewModel::updateRingtoneMode,
                                onUpdateQuickAddSizes = viewModel::updateQuickAddSizes,
                                onUpdateVolumeUnit = viewModel::updateVolumeUnit,
                                onUpdateThemeMode = viewModel::updateThemeMode,
                                onUpdateVibrateOnReminder = viewModel::updateVibrateOnReminder,
                                onUpdatePauseWhenGoalReached = viewModel::updatePauseWhenGoalReached,
                                onUpdateCustomReminderMessage = viewModel::updateCustomReminderMessage,
                                onToggleRingtonePreview = viewModel::toggleRingtonePreview,
                                onPrepareRingtoneShare = viewModel::prepareRingtoneForShare,
                                onRequestNotificationPermission = requestNotifications,
                                onSendTestNotification = viewModel::sendTestNotification,
                                onScheduleTestAlarm = viewModel::scheduleTenSecondTestAlarm,
                            )
                        }
                    }
                }

                if (uiState.showCelebrationPopup) {
                    GoalCelebrationDialog(
                        todayMl = uiState.todayMl,
                        goalMl = uiState.dailyGoalMl,
                        unit = uiState.settings.volumeUnit,
                        onDismiss = viewModel::dismissCelebrationPopup,
                    )
                }
            }
        }
    }
}
