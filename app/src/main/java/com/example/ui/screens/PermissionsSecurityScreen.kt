package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.domain.model.DevicePermissionPolicy
import com.example.domain.model.PairedDevice
import com.example.service.M10RemoteAssistAccessibilityService
import com.example.ui.components.M10AmbientBackground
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
fun PermissionsSecurityScreen(
    devices: List<PairedDevice>,
    onUpdatePolicy: (String, DevicePermissionPolicy) -> Unit,
    onRevokeDevice: (String) -> Unit
) {
    val context = LocalContext.current
    var permissionVersion by remember { mutableIntStateOf(0) }
    val accessibilityEnabled by M10RemoteAssistAccessibilityService.isEnabled.collectAsState()

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        permissionVersion++
    }

    val camGranted = remember(permissionVersion) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    }
    val micGranted = remember(permissionVersion) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    }
    val notifGranted = remember(permissionVersion) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true
    }

    M10AmbientBackground(modifier = Modifier.testTag("permissions_security_screen")) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            M10ScreenTopBar(
                title = "Security & Permissions",
                subtitle = "Zero-trust hardware gates & per-device revocation"
            )

            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    M10GlassCard(highlighted = true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.GppGood, contentDescription = null, tint = M10Cyan)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Android Runtime Permission Matrix",
                                style = MaterialTheme.typography.titleMedium,
                                color = M10TextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        PermissionStatusRow("Camera (QR & Camera Control)", camGranted)
                        PermissionStatusRow("Microphone (M10 AI Voice & Bridge)", micGranted)
                        PermissionStatusRow("Notifications (Session & Security Alerts)", notifGranted)
                        PermissionStatusRow("Optional Accessibility Helper", accessibilityEnabled)
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                val toRequest = buildList {
                                    add(Manifest.permission.CAMERA)
                                    add(Manifest.permission.RECORD_AUDIO)
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        add(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                }.toTypedArray()
                                launcher.launch(toRequest)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("request_runtime_permissions_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = M10Cyan,
                                contentColor = M10Obsidian
                            )
                        ) {
                            Text("Review / Grant Runtime Permissions")
                        }
                    }
                }

                if (devices.isEmpty()) {
                    item {
                        M10GlassCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Security, contentDescription = null, tint = M10Amber)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "No Paired Windows Nodes",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = M10TextPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Once paired via QR, each Windows device gets independent access toggles (Camera, Mic, Screen Share, File Transfer) and instant credential revocation.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = M10TextSecondary
                            )
                        }
                    }
                } else {
                    items(devices, key = { it.id }) { dev ->
                        val p = dev.permissionPolicy
                        M10GlassCard {
                            Text(
                                text = "${dev.displayName} • ${dev.platform.name}",
                                style = MaterialTheme.typography.titleMedium,
                                color = M10TextPrimary
                            )
                            Text(
                                text = "TLS Pin: ${dev.tlsCertSha256.take(24)}...",
                                style = MaterialTheme.typography.labelSmall,
                                color = M10Cyan
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            PolicySwitch("Allow Camera Requests", p.allowCameraAccess) {
                                onUpdatePolicy(dev.id, p.copy(allowCameraAccess = it))
                            }
                            PolicySwitch("Allow Microphone Requests", p.allowMicrophoneAccess) {
                                onUpdatePolicy(dev.id, p.copy(allowMicrophoneAccess = it))
                            }
                            PolicySwitch("Allow Screen Share Requests", p.allowScreenSharing) {
                                onUpdatePolicy(dev.id, p.copy(allowScreenSharing = it))
                            }
                            PolicySwitch("Allow File Transfers", p.allowFileTransfer) {
                                onUpdatePolicy(dev.id, p.copy(allowFileTransfer = it))
                            }
                            PolicySwitch("Allow Remote Commands", p.allowRemoteCommands) {
                                onUpdatePolicy(dev.id, p.copy(allowRemoteCommands = it))
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { onRevokeDevice(dev.id) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("revoke_access_${dev.id}"),
                                border = BorderStroke(1.dp, M10Crimson)
                            ) {
                                Text("Revoke Session & Wipe KeyStore Token", color = M10Crimson)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionStatusRow(label: String, granted: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = M10TextSecondary)
        Text(
            text = if (granted) "GRANTED" else "NOT GRANTED",
            style = MaterialTheme.typography.labelSmall,
            color = if (granted) M10Emerald else M10Amber
        )
    }
}

@Composable
private fun PolicySwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = M10TextPrimary)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
