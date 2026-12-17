package com.example.ui.navigation

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ui.screens.CameraControlScreen
import com.example.ui.screens.DeviceControlScreen
import com.example.ui.screens.FileTransferScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.M10AiScreen
import com.example.ui.screens.M10ToolsScreen
import com.example.ui.screens.MultiDeviceManagerScreen
import com.example.ui.screens.NotificationsActivityScreen
import com.example.ui.screens.PermissionsSecurityScreen
import com.example.ui.screens.QrPairingScreen
import com.example.ui.screens.RemoteAccessScreen
import com.example.ui.screens.ScreenSharingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.M10Cyan
import com.example.ui.theme.M10DeepNavy
import com.example.ui.theme.M10Obsidian
import com.example.ui.theme.M10SurfaceElevated
import com.example.ui.theme.M10TextMuted
import com.example.ui.theme.M10TextPrimary
import com.example.ui.viewmodel.M10AiViewModel
import com.example.ui.viewmodel.M10MainViewModel

private data class PrimaryNavItem(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector
)

private val primaryNavItems = listOf(
    PrimaryNavItem(M10Routes.HOME_DASHBOARD, R.string.nav_home, Icons.Default.Home),
    PrimaryNavItem(M10Routes.MULTI_DEVICE_MANAGER, R.string.nav_devices, Icons.Default.Devices),
    PrimaryNavItem(M10Routes.M10_AI, R.string.nav_ai, Icons.Default.AutoAwesome),
    PrimaryNavItem(M10Routes.M10_TOOLS, R.string.nav_tools, Icons.Default.Build),
    PrimaryNavItem(M10Routes.PERMISSIONS_SECURITY, R.string.nav_security, Icons.Default.Shield)
)

@Composable
fun M10AppShell(
    mainViewModel: M10MainViewModel,
    aiViewModel: M10AiViewModel
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val devices by mainViewModel.pairedDevices.collectAsStateWithLifecycle()
    val activeTargetDevice by mainViewModel.activeTargetDevice.collectAsStateWithLifecycle()
    val activeTargetId by mainViewModel.activeTargetDeviceId.collectAsStateWithLifecycle()
    val localTelemetry by mainViewModel.localTelemetry.collectAsStateWithLifecycle()
    val activities by mainViewModel.activities.collectAsStateWithLifecycle()
    val transfers by mainViewModel.transfers.collectAsStateWithLifecycle()
    val settings by mainViewModel.settings.collectAsStateWithLifecycle()
    val pendingIncoming by mainViewModel.pendingIncomingRequests.collectAsStateWithLifecycle()
    val protocolLogs by mainViewModel.protocolLogs.collectAsStateWithLifecycle()
    val screenShareState by mainViewModel.screenShareState.collectAsStateWithLifecycle()
    val pairingUi by mainViewModel.pairingUi.collectAsStateWithLifecycle()
    val lastCommandFeedback by mainViewModel.lastCommandFeedback.collectAsStateWithLifecycle()
    val statusBanner by mainViewModel.statusBanner.collectAsStateWithLifecycle()

    val aiMessages by aiViewModel.messages.collectAsStateWithLifecycle()
    val aiState by aiViewModel.aiState.collectAsStateWithLifecycle()
    val lastSpokenText by aiViewModel.lastSpokenText.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            mainViewModel.clearBanner()
        }
    }

    val showChrome = currentRoute in M10Routes.primaryTabs
    val onlineCount = devices.count { it.isOnline }

    val navigateTo: (String) -> Unit = { route ->
        if (route in M10Routes.primaryTabs) {
            navController.navigate(route) {
                popUpTo(M10Routes.HOME_DASHBOARD) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        } else {
            navController.navigate(route) { launchSingleTop = true }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = M10Obsidian,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showChrome && !useRail) {
                    NavigationBar(containerColor = M10DeepNavy) {
                        primaryNavItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = M10Cyan,
                                    selectedTextColor = M10Cyan,
                                    indicatorColor = M10SurfaceElevated,
                                    unselectedIconColor = M10TextMuted,
                                    unselectedTextColor = M10TextMuted
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showChrome && useRail) {
                    NavigationRail(containerColor = M10DeepNavy) {
                        primaryNavItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = M10Cyan,
                                    selectedTextColor = M10Cyan,
                                    indicatorColor = M10SurfaceElevated,
                                    unselectedIconColor = M10TextMuted,
                                    unselectedTextColor = M10TextMuted
                                )
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = M10Routes.SPLASH,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(M10Routes.SPLASH) {
                        SplashScreen(
                            hasPairedDevices = devices.isNotEmpty(),
                            onContinueToQrPairing = {
                                navController.navigate(M10Routes.QR_PAIRING) {
                                    popUpTo(M10Routes.SPLASH) { inclusive = true }
                                }
                            },
                            onContinueToDashboard = {
                                navController.navigate(M10Routes.HOME_DASHBOARD) {
                                    popUpTo(M10Routes.SPLASH) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(M10Routes.QR_PAIRING) {
                        QrPairingScreen(
                            pairingUi = pairingUi,
                            hasPairedDevices = devices.isNotEmpty(),
                            onQrScanned = { raw -> mainViewModel.processScannedQr(raw) },
                            onClearFeedback = { mainViewModel.clearPairingFeedback() },
                            onContinueStandalone = {
                                navController.navigate(M10Routes.HOME_DASHBOARD) {
                                    popUpTo(navController.graph.findStartDestination().id) { inclusive = true }
                                    launchSingleTop = true
                                }
                            },
                            onBack = if (navController.previousBackStackEntry != null) {
                                { navController.popBackStack() }
                            } else null
                        )
                    }

                    composable(M10Routes.HOME_DASHBOARD) {
                        HomeDashboardScreen(
                            localDeviceName = settings.localDeviceName,
                            localTelemetry = localTelemetry,
                            devices = devices,
                            activeTargetDevice = activeTargetDevice,
                            recentActivities = activities,
                            pendingIncomingRequests = pendingIncoming,
                            onSelectTargetDevice = { mainViewModel.selectTargetDevice(it) },
                            onRespondIncoming = { id, ok -> mainViewModel.respondToIncomingRequest(id, ok) },
                            onNavigate = navigateTo
                        )
                    }

                    composable(M10Routes.M10_AI) {
                        M10AiScreen(
                            providerName = aiViewModel.providerName,
                            messages = aiMessages,
                            aiState = aiState,
                            quickSuggestions = aiViewModel.quickSuggestions,
                            devices = devices,
                            activeTargetDevice = activeTargetDevice,
                            voiceOutputEnabled = settings.aiVoiceOutputEnabled,
                            lastSpokenText = lastSpokenText,
                            onSelectTargetDevice = { mainViewModel.selectTargetDevice(it) },
                            onToggleVoiceOutput = { mainViewModel.setAiVoiceOutput(it) },
                            onSendPrompt = { prompt ->
                                aiViewModel.sendUserPrompt(prompt, activeTargetDevice?.id)
                            },
                            onConfirmProposal = { msgId, prop -> aiViewModel.confirmProposal(msgId, prop) },
                            onDeclineProposal = { msgId -> aiViewModel.declineProposal(msgId) },
                            onClearSpokenCue = { aiViewModel.clearSpokenCue() },
                            onDismissError = { aiViewModel.dismissError() },
                            onClearHistory = { aiViewModel.clearHistory() }
                        )
                    }

                    composable(M10Routes.MULTI_DEVICE_MANAGER) {
                        MultiDeviceManagerScreen(
                            devices = devices,
                            activeTargetDeviceId = activeTargetId,
                            onSelectTarget = { mainViewModel.selectTargetDevice(it) },
                            onConnect = { mainViewModel.connectDevice(it) },
                            onDisconnect = { mainViewModel.disconnectDevice(it) },
                            onRename = { id, name -> mainViewModel.renameDevice(id, name) },
                            onToggleAutoReconnect = { id, en -> mainViewModel.updateDeviceAutoReconnect(id, en) },
                            onRevokeAndRemove = { mainViewModel.revokeAndRemoveDevice(it) },
                            onAddDeviceViaQr = { navigateTo(M10Routes.QR_PAIRING) },
                            onOpenControl = {
                                mainViewModel.selectTargetDevice(it)
                                navigateTo(M10Routes.DEVICE_CONTROL)
                            }
                        )
                    }

                    composable(M10Routes.DEVICE_CONTROL) {
                        DeviceControlScreen(
                            activeTargetDevice = activeTargetDevice,
                            totalConnectedCount = onlineCount,
                            lastCommandFeedback = lastCommandFeedback,
                            onSwitchDevice = { navigateTo(M10Routes.MULTI_DEVICE_MANAGER) },
                            onSendCommand = { cmd, params -> mainViewModel.sendCommandToActiveTarget(cmd, params) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(M10Routes.SCREEN_SHARING) {
                        ScreenSharingScreen(
                            activeTargetDevice = activeTargetDevice,
                            totalConnectedCount = onlineCount,
                            screenShareState = screenShareState,
                            onSwitchDevice = { navigateTo(M10Routes.MULTI_DEVICE_MANAGER) },
                            onMediaProjectionGranted = { code, data ->
                                mainViewModel.onMediaProjectionGranted(code, data)
                            },
                            onMediaProjectionDenied = { mainViewModel.onMediaProjectionDenied() },
                            onStopLocalShare = { mainViewModel.stopLocalScreenShare() },
                            onToggleRemoteWindowsView = { mainViewModel.toggleRemoteWindowsScreenView(it) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(M10Routes.CAMERA_CONTROL) {
                        CameraControlScreen(
                            activeTargetDevice = activeTargetDevice,
                            totalConnectedCount = onlineCount,
                            onSwitchDevice = { navigateTo(M10Routes.MULTI_DEVICE_MANAGER) },
                            onSendCommand = { cmd, params -> mainViewModel.sendCommandToActiveTarget(cmd, params) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(M10Routes.FILE_TRANSFER) {
                        FileTransferScreen(
                            devices = devices,
                            activeTargetDevice = activeTargetDevice,
                            transfers = transfers,
                            onSelectTargetDevice = { mainViewModel.selectTargetDevice(it) },
                            onSendFileUri = { uri, dev, dir -> mainViewModel.sendFileUriToDevice(uri, dev, dir) },
                            onClearCompleted = { mainViewModel.clearCompletedTransfers() },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(M10Routes.REMOTE_ACCESS) {
                        RemoteAccessScreen(
                            activeTargetDevice = activeTargetDevice,
                            totalConnectedCount = onlineCount,
                            pendingIncomingRequests = pendingIncoming,
                            onSwitchDevice = { navigateTo(M10Routes.MULTI_DEVICE_MANAGER) },
                            onRespondIncoming = { id, ok -> mainViewModel.respondToIncomingRequest(id, ok) },
                            onSendCommand = { cmd, params -> mainViewModel.sendCommandToActiveTarget(cmd, params) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(M10Routes.M10_TOOLS) {
                        M10ToolsScreen(
                            localDeviceId = mainViewModel.localDeviceId,
                            localTelemetry = localTelemetry,
                            activeTargetDevice = activeTargetDevice,
                            protocolLogs = protocolLogs,
                            onPushLocalTelemetry = { mainViewModel.pushLocalTelemetry() },
                            onPingTarget = { mainViewModel.pingDevice(it) },
                            onNavigate = navigateTo
                        )
                    }

                    composable(M10Routes.NOTIFICATIONS_ACTIVITY) {
                        NotificationsActivityScreen(
                            activities = activities,
                            onClearAll = { mainViewModel.clearActivityLogs() },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(M10Routes.SETTINGS) {
                        SettingsScreen(
                            settings = settings,
                            onUpdateLocalName = { mainViewModel.updateLocalDeviceName(it) },
                            onToggleAutoReconnect = { mainViewModel.setAutoReconnectGlobal(it) },
                            onToggleStrictTls = { mainViewModel.setStrictTlsPinning(it) },
                            onChangeHeartbeat = { mainViewModel.setHeartbeatIntervalSec(it) },
                            onToggleVoiceOutput = { mainViewModel.setAiVoiceOutput(it) },
                            onToggleCommandConfirmation = { mainViewModel.setRequireCommandConfirmation(it) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(M10Routes.PERMISSIONS_SECURITY) {
                        PermissionsSecurityScreen(
                            devices = devices,
                            onUpdatePolicy = { id, policy -> mainViewModel.updatePermissionPolicy(id, policy) },
                            onRevokeDevice = { mainViewModel.revokeAndRemoveDevice(it) }
                        )
                    }
                }
            }
        }
    }
}
