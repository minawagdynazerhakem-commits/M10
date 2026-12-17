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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.PairedDevice
import com.example.ui.components.M10AmbientBackground
import com.example.ui.components.M10GlassCard
import com.example.ui.components.M10ScreenTopBar
import com.example.ui.components.M10StatusPill
import com.example.ui.theme.M10Crimson
import com.example.ui.theme.M10Cyan
import com.example.ui.theme.M10Obsidian
import com.example.ui.theme.M10TextPrimary
import com.example.ui.theme.M10TextSecondary

@Composable
fun MultiDeviceManagerScreen(
    devices: List<PairedDevice>,
    activeTargetDeviceId: String?,
    onSelectTarget: (String) -> Unit,
    onConnect: (String) -> Unit,
    onDisconnect: (String) -> Unit,
    onRename: (String, String) -> Unit,
    onToggleAutoReconnect: (String, Boolean) -> Unit,
    onRevokeAndRemove: (String) -> Unit,
    onAddDeviceViaQr: () -> Unit,
    onOpenControl: (String) -> Unit
) {
    var renameTarget by remember { mutableStateOf<PairedDevice?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var revokeTarget by remember { mutableStateOf<PairedDevice?>(null) }

    M10AmbientBackground(modifier = Modifier.testTag("multi_device_manager_screen")) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            M10ScreenTopBar(
                title = "Multi-Device Mesh",
                subtitle = "${devices.count { it.isOnline }} online • ${devices.size} paired node(s)",
                trailing = {
                    Button(
                        onClick = onAddDeviceViaQr,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("add_device_qr_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = M10Cyan,
                            contentColor = M10Obsidian
                        )
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pair QR")
                    }
                }
            )

            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (devices.isEmpty()) {
                    item {
                        M10GlassCard(highlighted = true) {
                            Icon(
                                imageVector = Icons.Default.QrCodeScanner,
                                contentDescription = "No paired devices",
                                tint = M10Cyan,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Multi-Device Architecture Ready",
                                style = MaterialTheme.typography.titleLarge,
                                color = M10TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "M10 supports 2+ simultaneous Windows and peer connections with isolated TLS sessions, individual target selection, and device-to-device file relay.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = M10TextSecondary
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = onAddDeviceViaQr,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("empty_manager_scan_qr_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = M10Cyan,
                                    contentColor = M10Obsidian
                                )
                            ) {
                                Text("Scan Windows QR Code")
                            }
                        }
                    }
                }

                items(devices, key = { it.id }) { dev ->
                    val isTarget = dev.id == activeTargetDeviceId
                    M10GlassCard(
                        highlighted = isTarget,
                        onClick = { onSelectTarget(dev.id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manager_device_card_${dev.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Computer,
                                contentDescription = dev.platform.name,
                                tint = if (isTarget) M10Cyan else M10TextSecondary,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = dev.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = M10TextPrimary
                                    )
                                    if (isTarget) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "ACTIVE TARGET",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = M10Cyan
                                        )
                                    }
                                }
                                Text(
                                    text = "${dev.platform.name} • ${dev.wsEndpoint}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = M10TextSecondary
                                )
                            }
                            M10StatusPill(state = dev.connectionState)
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Battery ${dev.telemetry.batteryPercent}% • CPU ${dev.telemetry.cpuUsagePercent}% • RAM ${"%.1f".format(dev.telemetry.memoryUsedGb)}/${"%.1f".format(dev.telemetry.memoryTotalGb)} GB • RTT ${dev.telemetry.latencyMs}ms",
                            style = MaterialTheme.typography.bodyMedium,
                            color = M10TextSecondary
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Auto-reconnect",
                                style = MaterialTheme.typography.bodyMedium,
                                color = M10TextPrimary
                            )
                            Switch(
                                checked = dev.autoReconnect,
                                onCheckedChange = { onToggleAutoReconnect(dev.id, it) }
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    onSelectTarget(dev.id)
                                    onOpenControl(dev.id)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("control_device_${dev.id}"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = M10Cyan,
                                    contentColor = M10Obsidian
                                )
                            ) {
                                Text("Control")
                            }
                            OutlinedButton(
                                onClick = {
                                    if (dev.isOnline) onDisconnect(dev.id) else onConnect(dev.id)
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("toggle_connect_${dev.id}"),
                                border = BorderStroke(1.dp, M10Cyan.copy(alpha = 0.5f))
                            ) {
                                Icon(
                                    imageVector = if (dev.isOnline) Icons.Default.LinkOff else Icons.Default.Link,
                                    contentDescription = if (dev.isOnline) "Disconnect" else "Connect",
                                    tint = M10Cyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (dev.isOnline) "Disconnect" else "Connect", color = M10Cyan)
                            }
                            IconButton(
                                onClick = {
                                    renameTarget = dev
                                    renameDraft = dev.displayName
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Rename device",
                                    tint = M10TextSecondary
                                )
                            }
                            IconButton(
                                onClick = { revokeTarget = dev }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteForever,
                                    contentDescription = "Revoke and remove device",
                                    tint = M10Crimson
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    renameTarget?.let { dev ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Device") },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    singleLine = true,
                    label = { Text("Device Display Name") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRename(dev.id, renameDraft)
                    renameTarget = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            }
        )
    }

    revokeTarget?.let { dev ->
        AlertDialog(
            onDismissRequest = { revokeTarget = null },
            title = { Text("Revoke & Remove ${dev.displayName}?") },
            text = {
                Text("This immediately closes the TLS session and wipes the paired credential from AndroidKeyStore.")
            },
            confirmButton = {
                TextButton(onClick = {
                    onRevokeAndRemove(dev.id)
                    revokeTarget = null
                }) { Text("Revoke", color = M10Crimson) }
            },
            dismissButton = {
                TextButton(onClick = { revokeTarget = null }) { Text("Cancel") }
            }
        )
    }
}
