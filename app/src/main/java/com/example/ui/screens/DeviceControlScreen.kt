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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeMute
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.ContentPasteGo
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.DevicePlatform
import com.example.domain.model.M10CommandResponse
import com.example.domain.model.M10ProtocolCommands
import com.example.domain.model.PairedDevice
import com.example.ui.components.M10AmbientBackground
import com.example.ui.components.M10DeviceTargetBanner
import com.example.ui.components.M10GlassCard
import com.example.ui.components.M10ScreenTopBar
import com.example.ui.theme.M10Amber
import com.example.ui.theme.M10Crimson
import com.example.ui.theme.M10Cyan
import com.example.ui.theme.M10Emerald
import com.example.ui.theme.M10Obsidian
import com.example.ui.theme.M10TextPrimary
import com.example.ui.theme.M10TextSecondary

@Composable
fun DeviceControlScreen(
    activeTargetDevice: PairedDevice?,
    totalConnectedCount: Int,
    lastCommandFeedback: M10CommandResponse?,
    onSwitchDevice: () -> Unit,
    onSendCommand: (String, Map<String, String>) -> Unit,
    onBack: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var urlToOpen by remember { mutableStateOf("https://") }
    val isWindowsTarget = activeTargetDevice?.platform == DevicePlatform.WINDOWS

    M10AmbientBackground(modifier = Modifier.testTag("device_control_screen")) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            M10ScreenTopBar(
                title = "Device Control",
                subtitle = "Targeted cross-device command dispatch",
                onBack = onBack
            )

            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    M10DeviceTargetBanner(
                        activeDevice = activeTargetDevice,
                        totalConnectedCount = totalConnectedCount,
                        onSwitchDevice = onSwitchDevice
                    )
                }

                if (lastCommandFeedback != null) {
                    item {
                        M10GlassCard(highlighted = true) {
                            Text(
                                text = if (lastCommandFeedback.success) "COMMAND EXECUTED" else "COMMAND STATUS (${lastCommandFeedback.errorCode.code})",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (lastCommandFeedback.success) M10Emerald else M10Amber
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = lastCommandFeedback.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = M10TextPrimary
                            )
                        }
                    }
                }

                item {
                    M10GlassCard {
                        Text(
                            text = "Power & Session",
                            style = MaterialTheme.typography.titleMedium,
                            color = M10TextPrimary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        if (activeTargetDevice != null && !isWindowsTarget) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.WarningAmber, contentDescription = null, tint = M10Amber)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "OS Protection: Remote lock/sleep is blocked on peer Android targets unless device-owner policy is provisioned.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = M10Amber
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onSendCommand(M10ProtocolCommands.LOCK_WORKSTATION, emptyMap()) },
                                enabled = activeTargetDevice != null && isWindowsTarget,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("cmd_lock_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = M10Cyan,
                                    contentColor = M10Obsidian
                                )
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Lock PC")
                            }
                            OutlinedButton(
                                onClick = { onSendCommand(M10ProtocolCommands.SLEEP_WORKSTATION, emptyMap()) },
                                enabled = activeTargetDevice != null && isWindowsTarget,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("cmd_sleep_button"),
                                border = BorderStroke(1.dp, M10Crimson.copy(alpha = 0.6f))
                            ) {
                                Icon(Icons.Default.Bedtime, contentDescription = null, tint = M10Crimson, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Sleep", color = M10Crimson)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { onSendCommand(M10ProtocolCommands.REFRESH_TELEMETRY, emptyMap()) },
                            enabled = activeTargetDevice != null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("cmd_refresh_telemetry_button"),
                            border = BorderStroke(1.dp, M10Cyan.copy(alpha = 0.5f))
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = M10Cyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Refresh Target Telemetry", color = M10Cyan)
                        }
                    }
                }

                item {
                    M10GlassCard {
                        Text(
                            text = "Media & Audio Transport",
                            style = MaterialTheme.typography.titleMedium,
                            color = M10TextPrimary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onSendCommand(M10ProtocolCommands.MEDIA_PREVIOUS, emptyMap()) },
                                enabled = activeTargetDevice != null,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("cmd_media_prev")
                            ) {
                                Icon(Icons.Default.SkipPrevious, contentDescription = "Previous track", tint = M10Cyan)
                            }
                            Button(
                                onClick = { onSendCommand(M10ProtocolCommands.MEDIA_PLAY_PAUSE, emptyMap()) },
                                enabled = activeTargetDevice != null,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("cmd_media_play_pause"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = M10Cyan,
                                    contentColor = M10Obsidian
                                )
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = "Play or pause")
                            }
                            OutlinedButton(
                                onClick = { onSendCommand(M10ProtocolCommands.MEDIA_NEXT, emptyMap()) },
                                enabled = activeTargetDevice != null,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("cmd_media_next")
                            ) {
                                Icon(Icons.Default.SkipNext, contentDescription = "Next track", tint = M10Cyan)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onSendCommand(M10ProtocolCommands.VOLUME_DOWN, emptyMap()) },
                                enabled = activeTargetDevice != null,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("cmd_vol_down")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeDown, contentDescription = "Volume down", tint = M10TextPrimary)
                            }
                            OutlinedButton(
                                onClick = { onSendCommand(M10ProtocolCommands.VOLUME_MUTE, emptyMap()) },
                                enabled = activeTargetDevice != null,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("cmd_vol_mute")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeMute, contentDescription = "Mute toggle", tint = M10Amber)
                            }
                            OutlinedButton(
                                onClick = { onSendCommand(M10ProtocolCommands.VOLUME_UP, emptyMap()) },
                                enabled = activeTargetDevice != null,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("cmd_vol_up")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Volume up", tint = M10TextPrimary)
                            }
                        }
                    }
                }

                item {
                    M10GlassCard {
                        Text(
                            text = "Clipboard & URL Handoff",
                            style = MaterialTheme.typography.titleMedium,
                            color = M10TextPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                val text = clipboard.getText()?.text.orEmpty()
                                onSendCommand(M10ProtocolCommands.CLIPBOARD_PUSH, mapOf("text" to text))
                            },
                            enabled = activeTargetDevice != null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("cmd_clipboard_push")
                        ) {
                            Icon(Icons.Default.ContentPasteGo, contentDescription = null, tint = M10Cyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Push Android Clipboard to Target", color = M10Cyan)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = urlToOpen,
                                onValueChange = { urlToOpen = it },
                                singleLine = true,
                                label = { Text("URL to Open on Target") },
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    onSendCommand(M10ProtocolCommands.OPEN_URL, mapOf("url" to urlToOpen.trim()))
                                },
                                enabled = activeTargetDevice != null && urlToOpen.startsWith("http"),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("cmd_open_url"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = M10Cyan,
                                    contentColor = M10Obsidian
                                )
                            ) {
                                Icon(Icons.Default.OpenInBrowser, contentDescription = "Open URL")
                            }
                        }
                    }
                }
            }
        }
    }
}
