package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.model.M10ProtocolCommands
import com.example.domain.model.PairedDevice
import com.example.ui.components.M10AmbientBackground
import com.example.ui.components.M10DeviceTargetBanner
import com.example.ui.components.M10GlassCard
import com.example.ui.components.M10ScreenTopBar
import com.example.ui.theme.M10Cyan
import com.example.ui.theme.M10Emerald
import com.example.ui.theme.M10Obsidian
import com.example.ui.theme.M10TextPrimary
import com.example.ui.theme.M10TextSecondary

@Composable
fun CameraControlScreen(
    activeTargetDevice: PairedDevice?,
    totalConnectedCount: Int,
    onSwitchDevice: () -> Unit,
    onSendCommand: (String, Map<String, String>) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var useFrontCamera by remember { mutableStateOf(false) }
    var isLocalStreamActive by remember { mutableStateOf(false) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    M10AmbientBackground(modifier = Modifier.testTag("camera_control_screen")) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            M10ScreenTopBar(
                title = "Camera Control",
                subtitle = "Consent-gated Android lens & Windows webcam bridge",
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

                item {
                    M10GlassCard(highlighted = isLocalStreamActive) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Local Android Camera Viewfinder",
                                style = MaterialTheme.typography.titleMedium,
                                color = M10TextPrimary
                            )
                            Text(
                                text = if (isLocalStreamActive) "STREAMING" else "LOCAL PREVIEW",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isLocalStreamActive) M10Emerald else M10Cyan
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(250.dp)
                                .clip(RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (hasCameraPermission) {
                                LocalCameraViewfinder(useFront = useFrontCamera)
                            } else {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.CameraAlt,
                                        contentDescription = "Camera permission required",
                                        tint = M10Cyan,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = "Grant Camera permission to preview or stream",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = M10TextSecondary
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Button(
                                        onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("grant_camera_control_button"),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = M10Cyan,
                                            contentColor = M10Obsidian
                                        )
                                    ) {
                                        Text("Grant Camera Permission")
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { useFrontCamera = !useFrontCamera },
                                enabled = hasCameraPermission,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("flip_camera_lens_button"),
                                border = BorderStroke(1.dp, M10Cyan.copy(alpha = 0.5f))
                            ) {
                                Icon(Icons.Default.Cameraswitch, contentDescription = null, tint = M10Cyan, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (useFrontCamera) "Back Lens" else "Front Lens", color = M10Cyan)
                            }
                            Button(
                                onClick = { isLocalStreamActive = !isLocalStreamActive },
                                enabled = hasCameraPermission && activeTargetDevice != null,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("toggle_android_camera_stream_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = M10Cyan,
                                    contentColor = M10Obsidian
                                )
                            ) {
                                Text(if (isLocalStreamActive) "Stop Stream" else "Bridge to PC")
                            }
                        }
                    }
                }

                item {
                    M10GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Videocam, contentDescription = null, tint = M10Cyan)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Windows Target Camera Control",
                                style = MaterialTheme.typography.titleMedium,
                                color = M10TextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = activeTargetDevice?.let {
                                "Request webcam stream or snapshot from ${it.displayName} over encrypted WSS."
                            } ?: "Pair and select a Windows target to request its camera feed.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = M10TextSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onSendCommand(M10ProtocolCommands.START_CAMERA_STREAM, emptyMap()) },
                                enabled = activeTargetDevice != null,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("request_windows_camera_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = M10Cyan,
                                    contentColor = M10Obsidian
                                )
                            ) {
                                Text("Start PC Feed")
                            }
                            OutlinedButton(
                                onClick = { onSendCommand(M10ProtocolCommands.CAPTURE_SNAPSHOT, emptyMap()) },
                                enabled = activeTargetDevice != null,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("capture_windows_snapshot_button")
                            ) {
                                Text("Snapshot", color = M10Cyan)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LocalCameraViewfinder(useFront: Boolean) {
    val lifecycleOwner = LocalLifecycleOwner.current
    AndroidView(
        factory = { ctx -> PreviewView(ctx) },
        update = { previewView ->
            val cameraProviderFuture = ProcessCameraProvider.getInstance(previewView.context)
            cameraProviderFuture.addListener({
                val provider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val selector = if (useFront) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }
                runCatching {
                    provider.unbindAll()
                    provider.bindToLifecycle(lifecycleOwner, selector, preview)
                }
            }, ContextCompat.getMainExecutor(previewView.context))
        },
        modifier = Modifier.fillMaxSize()
    )
}
