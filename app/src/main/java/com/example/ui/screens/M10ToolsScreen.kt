package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.NetworkPing
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.network.ProtocolFrameLog
import com.example.domain.model.DeviceTelemetry
import com.example.domain.model.PairedDevice
import com.example.ui.components.M10ActionTile
import com.example.ui.components.M10AmbientBackground
import com.example.ui.components.M10GlassCard
import com.example.ui.components.M10ScreenTopBar
import com.example.ui.navigation.M10Routes
import com.example.ui.theme.M10Amber
import com.example.ui.theme.M10Cyan
import com.example.ui.theme.M10Emerald
import com.example.ui.theme.M10Obsidian
import com.example.ui.theme.M10TextPrimary
import com.example.ui.theme.M10TextSecondary

@Composable
fun M10ToolsScreen(
    localDeviceId: String,
    localTelemetry: DeviceTelemetry,
    activeTargetDevice: PairedDevice?,
    protocolLogs: List<ProtocolFrameLog>,
    onPushLocalTelemetry: () -> Unit,
    onPingTarget: (String) -> Unit,
    onNavigate: (String) -> Unit
) {
    M10AmbientBackground(modifier = Modifier.testTag("m10_tools_screen")) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            M10ScreenTopBar(
                title = "M10 Tools",
                subtitle = "Telemetry bridge, protocol inspector & shortcuts"
            )

            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        M10ActionTile(
                            title = "Device Control",
                            subtitle = "Power, media, URL",
                            icon = Icons.Default.Build,
                            testTag = "tools_nav_control",
                            onClick = { onNavigate(M10Routes.DEVICE_CONTROL) },
                            modifier = Modifier.weight(1f)
                        )
                        M10ActionTile(
                            title = "Screen Share",
                            subtitle = "Cast or view PC",
                            icon = Icons.Default.Sync,
                            accent = M10Emerald,
                            testTag = "tools_nav_screen",
                            onClick = { onNavigate(M10Routes.SCREEN_SHARING) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    M10GlassCard(highlighted = true) {
                        Text(
                            text = "LOCAL NODE DIAGNOSTICS",
                            style = MaterialTheme.typography.labelSmall,
                            color = M10Cyan
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Node ID: $localDeviceId",
                            style = MaterialTheme.typography.labelMedium,
                            color = M10TextPrimary
                        )
                        Text(
                            text = "${localTelemetry.osVersion} • ${localTelemetry.networkType} (${localTelemetry.networkName})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = M10TextSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onPushLocalTelemetry,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("push_telemetry_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = M10Cyan,
                                    contentColor = M10Obsidian
                                )
                            ) {
                                Text("Sync Telemetry")
                            }
                            OutlinedButton(
                                onClick = { activeTargetDevice?.let { onPingTarget(it.id) } },
                                enabled = activeTargetDevice != null,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("ping_target_button"),
                                border = BorderStroke(1.dp, M10Cyan.copy(alpha = 0.6f))
                            ) {
                                Icon(Icons.Default.NetworkPing, contentDescription = null, tint = M10Cyan)
                                Spacer(Modifier.width(6.dp))
                                Text("Ping Target", color = M10Cyan)
                            }
                        }
                    }
                }

                item {
                    M10GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Terminal, contentDescription = null, tint = M10Amber)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Redacted Protocol Frame Inspector",
                                style = MaterialTheme.typography.titleMedium,
                                color = M10TextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Live JSON frames exchanged with paired Windows nodes. Tokens and secrets are automatically redacted.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = M10TextSecondary
                        )
                    }
                }

                if (protocolLogs.isEmpty()) {
                    item {
                        M10GlassCard {
                            Text(
                                text = "No WebSocket frames captured yet in this session.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = M10TextSecondary
                            )
                        }
                    }
                } else {
                    items(protocolLogs.take(15), key = { it.id }) { frame ->
                        M10GlassCard {
                            Text(
                                text = "${frame.direction} • ${frame.deviceId}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (frame.direction == "OUT") M10Cyan else M10Emerald
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = frame.redactedJson,
                                style = MaterialTheme.typography.labelSmall,
                                color = M10TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
