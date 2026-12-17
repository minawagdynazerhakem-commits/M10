package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.ScreenShare
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.StopScreenShare
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.hardware.ScreenShareState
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
fun ScreenSharingScreen(
    activeTargetDevice: PairedDevice?,
    totalConnectedCount: Int,
    screenShareState: ScreenShareState,
    onSwitchDevice: () -> Unit,
    onMediaProjectionGranted: (Int, Intent?) -> Unit,
    onMediaProjectionDenied: () -> Unit,
    onStopLocalShare: () -> Unit,
    onToggleRemoteWindowsView: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val projectionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            onMediaProjectionGranted(result.resultCode, result.data)
        } else {
            onMediaProjectionDenied()
        }
    }

    M10AmbientBackground(modifier = Modifier.testTag("screen_sharing_screen")) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            M10ScreenTopBar(
                title = "Screen Sharing",
                subtitle = "MediaProjection Android cast & Windows desktop stream",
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

                // Android -> Windows MediaProjection
                item {
                    M10GlassCard(highlighted = screenShareState.isSharingLocalAndroidScreen) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.ScreenShare,
                                contentDescription = null,
                                tint = if (screenShareState.isSharingLocalAndroidScreen) M10Emerald else M10Cyan
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Share Android Screen to Target",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = M10TextPrimary
                                )
                                Text(
                                    text = screenShareState.resolutionLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = M10Cyan
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = screenShareState.statusMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = M10TextSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        if (screenShareState.isSharingLocalAndroidScreen) {
                            OutlinedButton(
                                onClick = onStopLocalShare,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("stop_screen_share_button"),
                                border = BorderStroke(1.dp, M10Crimson)
                            ) {
                                Icon(Icons.Default.StopScreenShare, contentDescription = null, tint = M10Crimson)
                                Spacer(Modifier.width(8.dp))
                                Text("Stop MediaProjection Session", color = M10Crimson)
                            }
                        } else {
                            Button(
                                onClick = {
                                    val mgr = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                                    projectionLauncher.launch(mgr.createScreenCaptureIntent())
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("start_screen_share_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = M10Cyan,
                                    contentColor = M10Obsidian
                                )
                            ) {
                                Icon(Icons.Default.Cast, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Request MediaProjection Consent & Share")
                            }
                        }
                    }
                }

                // Windows -> Android Screen Viewer
                item {
                    M10GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.DesktopWindows, contentDescription = null, tint = M10Cyan)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "View Windows Screen on Android",
                                style = MaterialTheme.typography.titleMedium,
                                color = M10TextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .clip(RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_m10_ecosystem),
                                contentDescription = "Windows stream viewport",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Text(
                                text = when {
                                    activeTargetDevice == null -> "Pair & select a Windows target to request desktop frames"
                                    !activeTargetDevice.isOnline -> "${activeTargetDevice.displayName} is offline — connect over TLS WSS first"
                                    screenShareState.isViewingRemoteWindowsScreen -> "Awaiting encoded H.264/WebRTC frames from ${activeTargetDevice.displayName}"
                                    else -> "Ready to request stream from ${activeTargetDevice.displayName}"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = M10TextPrimary,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                onToggleRemoteWindowsView(!screenShareState.isViewingRemoteWindowsScreen)
                            },
                            enabled = activeTargetDevice != null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("request_windows_screen_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = M10Cyan.copy(alpha = 0.2f),
                                contentColor = M10Cyan
                            )
                        ) {
                            Text(
                                if (screenShareState.isViewingRemoteWindowsScreen) "Stop Windows Desktop Stream"
                                else "Request Windows Screen Stream"
                            )
                        }
                    }
                }

                item {
                    M10GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = M10Amber)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Android Privacy Guarantee",
                                style = MaterialTheme.typography.titleMedium,
                                color = M10TextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Android enforces explicit system MediaProjection consent for every capture session and displays a persistent status-bar indicator whenever screen sharing is active.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = M10TextSecondary
                        )
                    }
                }
            }
        }
    }
}
