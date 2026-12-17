package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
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
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.IncomingRemoteRequest
import com.example.domain.model.M10ProtocolCommands
import com.example.domain.model.PairedDevice
import com.example.service.M10RemoteAssistAccessibilityService
import com.example.ui.components.M10AmbientBackground
import com.example.ui.components.M10DeviceTargetBanner
import com.example.ui.components.M10GlassCard
import com.example.ui.components.M10IncomingConsentCard
import com.example.ui.components.M10ScreenTopBar
import com.example.ui.theme.M10Amber
import com.example.ui.theme.M10Cyan
import com.example.ui.theme.M10Emerald
import com.example.ui.theme.M10Obsidian
import com.example.ui.theme.M10TextPrimary
import com.example.ui.theme.M10TextSecondary

@Composable
fun RemoteAccessScreen(
    activeTargetDevice: PairedDevice?,
    totalConnectedCount: Int,
    pendingIncomingRequests: List<IncomingRemoteRequest>,
    onSwitchDevice: () -> Unit,
    onRespondIncoming: (String, Boolean) -> Unit,
    onSendCommand: (String, Map<String, String>) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val accessibilityActive by M10RemoteAssistAccessibilityService.isEnabled.collectAsState()
    val lastObservedPkg by M10RemoteAssistAccessibilityService.lastObservedPackage.collectAsState()

    M10AmbientBackground(modifier = Modifier.testTag("remote_access_screen")) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            M10ScreenTopBar(
                title = "Remote Access",
                subtitle = "Two-way assistance & transparent Android consent",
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

                if (pendingIncomingRequests.isNotEmpty()) {
                    items(pendingIncomingRequests, key = { it.requestId }) { req ->
                        M10IncomingConsentCard(
                            request = req,
                            onApprove = { onRespondIncoming(req.requestId, true) },
                            onDeny = { onRespondIncoming(req.requestId, false) }
                        )
                    }
                } else {
                    item {
                        M10GlassCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = M10Emerald)
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "No Pending Windows-to-Android Requests",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = M10TextPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "When a paired Windows PC requests Android camera, screen share, or diagnostics, an explicit Allow/Deny prompt appears here and on the dashboard.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = M10TextSecondary
                            )
                        }
                    }
                }

                item {
                    M10GlassCard(highlighted = accessibilityActive) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AccessibilityNew,
                                contentDescription = null,
                                tint = if (accessibilityActive) M10Emerald else M10Amber
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Optional Remote Assistance Service",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = M10TextPrimary
                                )
                                Text(
                                    text = if (accessibilityActive) "ENABLED BY USER" else "DISABLED (DEFAULT)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (accessibilityActive) M10Emerald else M10Amber
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Transparent Disclosure: M10's optional AccessibilityService shares only the active foreground app package name during remote support. It does not read window text, passwords, or inject silent gestures." +
                                (lastObservedPkg?.let { "\nLast observed package: $it" } ?: ""),
                            style = MaterialTheme.typography.bodyMedium,
                            color = M10TextSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_accessibility_settings_button"),
                            border = BorderStroke(1.dp, M10Cyan.copy(alpha = 0.6f))
                        ) {
                            Text("Review in Android Accessibility Settings", color = M10Cyan)
                        }
                    }
                }

                item {
                    M10GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.SettingsRemote, contentDescription = null, tint = M10Cyan)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Android -> Windows Remote Diagnostics",
                                style = MaterialTheme.typography.titleMedium,
                                color = M10TextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { onSendCommand(M10ProtocolCommands.PING_DIAGNOSTIC, emptyMap()) },
                            enabled = activeTargetDevice != null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("remote_ping_diagnostic_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = M10Cyan,
                                contentColor = M10Obsidian
                            )
                        ) {
                            Text("Run Remote Latency & Bridge Check")
                        }
                    }
                }
            }
        }
    }
}
