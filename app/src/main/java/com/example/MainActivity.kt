package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.reminder.NotificationHelper
import com.example.ui.HomeScreen
import com.example.ui.SettingsScreen
import com.example.ui.WaterViewModel
import com.example.ui.theme.HydroDropTheme

const val ROUTE_HOME = "home"
const val ROUTE_SETTINGS = "settings"

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper.createNotificationChannel(this)

        setContent {
            HydroDropTheme {
                val viewModel: WaterViewModel = viewModel()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val navController = rememberNavController()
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

                // Request POST_NOTIFICATIONS on first launch on Android 13+
                LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !NotificationHelper.hasNotificationPermission(this@MainActivity)
                    ) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }

                // Refresh date, permissions, and battery status whenever returning to the app
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            viewModel.refreshSystemStatus()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_HOME,
                ) {
                    composable(ROUTE_HOME) {
                        HomeScreen(
                            uiState = uiState,
                            onAddWater = viewModel::addWater,
                            onUndoLast = viewModel::undoLastEntry,
                            onOpenSettings = {
                                if (navController.currentBackStackEntry?.destination?.route == ROUTE_HOME) {
                                    navController.navigate(ROUTE_SETTINGS)
                                }
                            },
                            onRequestNotificationPermission = requestNotifications,
                            onDismissBatteryPrompt = viewModel::dismissBatteryPrompt,
                        )
                    }

                    composable(ROUTE_SETTINGS) {
                        SettingsScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onUpdateGoal = viewModel::updateDailyGoal,
                            onToggleReminders = viewModel::setRemindersEnabled,
                            onUpdateInterval = viewModel::updateIntervalMinutes,
                            onUpdateStartTime = viewModel::updateStartTime,
                            onUpdateEndTime = viewModel::updateEndTime,
                            onUpdateRingtoneMode = viewModel::updateRingtoneMode,
                            onToggleRingtonePreview = viewModel::toggleRingtonePreview,
                            onPrepareRingtoneShare = viewModel::prepareRingtoneForShare,
                            onRequestNotificationPermission = requestNotifications,
                            onSendTestNotification = viewModel::sendTestNotification,
                        )
                    }
                }
            }
        }
    }
}
