package com.example.ui.screens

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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.repository.M10AppSettings
import com.example.ui.components.M10AmbientBackground
import com.example.ui.components.M10GlassCard
import com.example.ui.components.M10ScreenTopBar
import com.example.ui.theme.M10Cyan
import com.example.ui.theme.M10Obsidian
import com.example.ui.theme.M10TextPrimary
import com.example.ui.theme.M10TextSecondary

@Composable
fun SettingsScreen(
    settings: M10AppSettings,
    onUpdateLocalName: (String) -> Unit,
    onToggleAutoReconnect: (Boolean) -> Unit,
    onToggleStrictTls: (Boolean) -> Unit,
    onChangeHeartbeat: (Int) -> Unit,
    onToggleVoiceOutput: (Boolean) -> Unit,
    onToggleCommandConfirmation: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    var nameDraft by remember(settings.localDeviceName) { mutableStateOf(settings.localDeviceName) }

    M10AmbientBackground(modifier = Modifier.testTag("settings_screen")) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            M10ScreenTopBar(
                title = "Settings",
                subtitle = "DataStore preferences & protocol configuration",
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
                    M10GlassCard {
                        Text(
                            text = "Device Identity",
                            style = MaterialTheme.typography.titleMedium,
                            color = M10TextPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = nameDraft,
                                onValueChange = { nameDraft = it },
                                singleLine = true,
                                label = { Text("Local Android Name") },
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { onUpdateLocalName(nameDraft) },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("save_device_name_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = M10Cyan,
                                    contentColor = M10Obsidian
                                )
                            ) {
                                Text("Save")
                            }
                        }
                    }
                }

                item {
                    M10GlassCard {
                        Text(
                            text = "Transport & TLS Security",
                            style = MaterialTheme.typography.titleMedium,
                            color = M10TextPrimary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        SettingsToggleRow(
                            title = "Auto-Reconnect Trusted Nodes",
                            subtitle = "Automatically re-establish WSS sessions on startup",
                            checked = settings.autoReconnectEnabled,
                            onCheckedChange = onToggleAutoReconnect
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        SettingsToggleRow(
                            title = "Strict TLS Certificate Pinning",
                            subtitle = "Verify peer SHA-256 certificate fingerprint from QR",
                            checked = settings.strictTlsPinning,
                            onCheckedChange = onToggleStrictTls
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Heartbeat Interval: ${settings.heartbeatIntervalSec}s • Protocol v${settings.protocolVersion}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = M10TextSecondary
                        )
                        Slider(
                            value = settings.heartbeatIntervalSec.toFloat(),
                            onValueChange = { onChangeHeartbeat(it.toInt()) },
                            valueRange = 5f..60f
                        )
                    }
                }

                item {
                    M10GlassCard {
                        Text(
                            text = "M10 AI Preferences",
                            style = MaterialTheme.typography.titleMedium,
                            color = M10TextPrimary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        SettingsToggleRow(
                            title = "Voice Output (TTS)",
                            subtitle = "Speak M10 AI responses aloud when supported",
                            checked = settings.aiVoiceOutputEnabled,
                            onCheckedChange = onToggleVoiceOutput
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        SettingsToggleRow(
                            title = "Require Command Confirmation",
                            subtitle = "Always confirm before AI executes device actions",
                            checked = settings.requireCommandConfirmation,
                            onCheckedChange = onToggleCommandConfirmation
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, color = M10TextPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = M10TextSecondary)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
