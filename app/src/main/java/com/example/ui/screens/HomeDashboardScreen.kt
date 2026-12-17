package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.ActivityEvent
import com.example.domain.model.DeviceTelemetry
import com.example.domain.model.IncomingRemoteRequest
import com.example.domain.model.PairedDevice
import com.example.ui.components.M10ActionTile
import com.example.ui.components.M10AmbientBackground
import com.example.ui.components.M10CoreOrb
import com.example.ui.components.M10DeviceTargetBanner
import com.example.ui.components.M10GlassCard
import com.example.ui.components.M10IncomingConsentCard
import com.example.ui.components.M10MetricBar
import com.example.ui.components.M10SectionHeader
import com.example.ui.components.M10StatusPill
import com.example.ui.navigation.M10Routes
import com.example.ui.theme.M10Amber
import com.example.ui.theme.M10Cyan
import com.example.ui.theme.M10ElectricBlue
import com.example.ui.theme.M10Emerald
import com.example.ui.theme.M10Obsidian
import com.example.ui.theme.M10TextPrimary
import com.example.ui.theme.M10TextSecondary
import com.example.ui.theme.M10Violet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeDashboardScreen(
    localDeviceName: String,
    localTelemetry: DeviceTelemetry,
    devices: List<PairedDevice>,
    activeTargetDevice: PairedDevice?,
    recentActivities: List<ActivityEvent>,
    pendingIncomingRequests: List<IncomingRemoteRequest>,
    onSelectTargetDevice: (String) -> Unit,
    onRespondIncoming: (String, Boolean) -> Unit,
    onNavigate: (String) -> Unit
) {
    val onlineCount = devices.count { it.isOnline }
    val timeFormatter = SimpleDateFormat("HH:mm", Locale.getDefault())

    M10AmbientBackground(modifier = Modifier.testTag("home_dashboard_screen")) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. M10 Identity & Header
            item {
                Row(
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "M10",
                            style = MaterialTheme.typography.headlineLarge,
                            color = M10TextPrimary
                        )
                        Text(
                            text = "BEYOND CONTROL • $localDeviceName",
                            style = MaterialTheme.typography.labelSmall,
                            color = M10Cyan
                        )
                    }
                    IconButton(
                        onClick = { onNavigate(M10Routes.QR_PAIRING) },
                        modifier = Modifier.testTag("home_qr_pair_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCodeScanner,
                            contentDescription = "Scan QR to pair device",
                            tint = M10Cyan
                        )
                    }
                    IconButton(
                        onClick = { onNavigate(M10Routes.NOTIFICATIONS_ACTIVITY) },
                        modifier = Modifier.testTag("home_notifications_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "Notifications and activity history",
                            tint = M10TextPrimary
                        )
                    }
                    IconButton(
                        onClick = { onNavigate(M10Routes.SETTINGS) },
                        modifier = Modifier.testTag("home_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = M10TextSecondary
                        )
                    }
                }
            }

            // Pending Windows->Android consent prompt
            if (pendingIncomingRequests.isNotEmpty()) {
                item {
                    M10IncomingConsentCard(
                        request = pendingIncomingRequests.first(),
                        onApprove = { onRespondIncoming(pendingIncomingRequests.first().requestId, true) },
                        onDeny = { onRespondIncoming(pendingIncomingRequests.first().requestId, false) },
                        modifier = Modifier.widthIn(max = 840.dp)
                    )
                }
            }

            // 2. AI Core Visualization + Talk to M10
            item {
                M10GlassCard(
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxWidth()
                        .testTag("home_ai_core_card"),
                    highlighted = true
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        M10CoreOrb(
                            size = 96.dp,
                            isActive = true,
                            label = "M10"
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "LIVE INTELLIGENCE",
                                style = MaterialTheme.typography.labelSmall,
                                color = M10Cyan
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (onlineCount > 0) {
                                    "$onlineCount node(s) synced over TLS"
                                } else {
                                    "Android Core Autonomous"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = M10TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = activeTargetDevice?.let {
                                    "Target locked: ${it.displayName} (${it.connectionState.name.lowercase()})"
                                } ?: "Scan a Windows QR code anytime to expand your ecosystem.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = M10TextSecondary
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { onNavigate(M10Routes.M10_AI) },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("talk_to_m10_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = M10Cyan,
                                    contentColor = M10Obsidian
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Talk to M10")
                            }
                        }
                    }
                }
            }

            // Active Target Banner
            item {
                M10DeviceTargetBanner(
                    activeDevice = activeTargetDevice,
                    totalConnectedCount = onlineCount,
                    onSwitchDevice = { onNavigate(M10Routes.MULTI_DEVICE_MANAGER) },
                    modifier = Modifier.widthIn(max = 840.dp)
                )
            }

            // 3. Connected Devices Strip
            item {
                Column(modifier = Modifier.widthIn(max = 840.dp)) {
                    M10SectionHeader(
                        title = "Connected Devices",
                        actionLabel = if (devices.isEmpty()) "Pair QR" else "Manage (${devices.size})",
                        onAction = {
                            onNavigate(if (devices.isEmpty()) M10Routes.QR_PAIRING else M10Routes.MULTI_DEVICE_MANAGER)
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    if (devices.isEmpty()) {
                        M10GlassCard(
                            onClick = { onNavigate(M10Routes.QR_PAIRING) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("empty_devices_pair_card")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.QrCodeScanner,
                                    contentDescription = "Pair Windows PC",
                                    tint = M10Cyan,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "No Windows devices paired yet",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = M10TextPrimary
                                    )
                                    Text(
                                        text = "Tap to scan the M10 Windows QR code and link 2+ workstations.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = M10TextSecondary
                                    )
                                }
                            }
                        }
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(devices, key = { it.id }) { dev ->
                                val isSelected = dev.id == activeTargetDevice?.id
                                M10GlassCard(
                                    highlighted = isSelected,
                                    onClick = { onSelectTargetDevice(dev.id) },
                                    modifier = Modifier
                                        .width(236.dp)
                                        .testTag("dashboard_device_card_${dev.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Computer,
                                            contentDescription = dev.platform.name,
                                            tint = if (isSelected) M10Cyan else M10TextSecondary
                                        )
                                        M10StatusPill(state = dev.connectionState)
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = dev.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = M10TextPrimary
                                    )
                                    Text(
                                        text = "${dev.platform.name} • CPU ${dev.telemetry.cpuUsagePercent}% • ${dev.telemetry.latencyMs}ms",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = M10TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. System Overview (Local Android Telemetry + Target Telemetry)
            item {
                M10GlassCard(
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxWidth()
                        .testTag("system_overview_card")
                ) {
                    Text(
                        text = "System Overview • Local Android",
                        style = MaterialTheme.typography.titleLarge,
                        color = M10TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${localTelemetry.osVersion} • ${localTelemetry.networkType} • Uptime ${localTelemetry.uptimeLabel}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = M10TextSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    M10MetricBar(
                        label = if (localTelemetry.isCharging) "Battery (Charging)" else "Battery",
                        valueText = "${localTelemetry.batteryPercent}%",
                        progress = localTelemetry.batteryPercent / 100f,
                        accentColor = M10Emerald
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    val memRatio = if (localTelemetry.memoryTotalGb > 0f) {
                        localTelemetry.memoryUsedGb / localTelemetry.memoryTotalGb
                    } else 0f
                    M10MetricBar(
                        label = "Memory Pressure",
                        valueText = "${"%.1f".format(localTelemetry.memoryUsedGb)} / ${"%.1f".format(localTelemetry.memoryTotalGb)} GB",
                        progress = memRatio,
                        accentColor = M10Cyan
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    val usedStorage = (localTelemetry.storageTotalGb - localTelemetry.storageFreeGb).coerceAtLeast(0f)
                    val storageRatio = if (localTelemetry.storageTotalGb > 0f) {
                        usedStorage / localTelemetry.storageTotalGb
                    } else 0f
                    M10MetricBar(
                        label = "Internal Storage Free",
                        valueText = "${"%.1f".format(localTelemetry.storageFreeGb)} GB free",
                        progress = storageRatio,
                        accentColor = M10ElectricBlue
                    )
                }
            }

            // 5. Quick Actions & M10 Tools Grid
            item {
                Column(modifier = Modifier.widthIn(max = 840.dp)) {
                    M10SectionHeader(
                        title = "Quick Actions & Modules",
                        actionLabel = "All Tools",
                        onAction = { onNavigate(M10Routes.M10_TOOLS) }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        M10ActionTile(
                            title = "Device Control",
                            subtitle = "Commands & power",
                            icon = Icons.Default.Tune,
                            accent = M10Cyan,
                            testTag = "tile_device_control",
                            onClick = { onNavigate(M10Routes.DEVICE_CONTROL) },
                            modifier = Modifier.weight(1f)
                        )
                        M10ActionTile(
                            title = "File Transfer",
                            subtitle = "Encrypted WSS relay",
                            icon = Icons.Default.FolderShared,
                            accent = M10Emerald,
                            testTag = "tile_file_transfer",
                            onClick = { onNavigate(M10Routes.FILE_TRANSFER) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        M10ActionTile(
                            title = "Screen Sharing",
                            subtitle = "MediaProjection & PC",
                            icon = Icons.Default.Cast,
                            accent = M10ElectricBlue,
                            testTag = "tile_screen_sharing",
                            onClick = { onNavigate(M10Routes.SCREEN_SHARING) },
                            modifier = Modifier.weight(1f)
                        )
                        M10ActionTile(
                            title = "Camera Control",
                            subtitle = "Lens & Windows feed",
                            icon = Icons.Default.CameraAlt,
                            accent = M10Violet,
                            testTag = "tile_camera_control",
                            onClick = { onNavigate(M10Routes.CAMERA_CONTROL) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        M10ActionTile(
                            title = "Remote Access",
                            subtitle = "Two-way assistance",
                            icon = Icons.Default.SettingsRemote,
                            accent = M10Amber,
                            testTag = "tile_remote_access",
                            onClick = { onNavigate(M10Routes.REMOTE_ACCESS) },
                            modifier = Modifier.weight(1f)
                        )
                        M10ActionTile(
                            title = "M10 Tools",
                            subtitle = "Inspector & diagnostics",
                            icon = Icons.Default.Build,
                            accent = M10Cyan,
                            testTag = "tile_m10_tools",
                            onClick = { onNavigate(M10Routes.M10_TOOLS) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 6. Recent Activity
            item {
                Column(modifier = Modifier.widthIn(max = 840.dp)) {
                    M10SectionHeader(
                        title = "Recent Activity",
                        actionLabel = "View All",
                        onAction = { onNavigate(M10Routes.NOTIFICATIONS_ACTIVITY) }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    if (recentActivities.isEmpty()) {
                        M10GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Activity log is clean. Actions, pairings, transfers, and security events appear here.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = M10TextSecondary
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            recentActivities.take(4).forEach { event ->
                                M10GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = event.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = M10TextPrimary
                                        )
                                        Text(
                                            text = timeFormatter.format(Date(event.timestampMs)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = M10Cyan
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = event.detail,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = M10TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
