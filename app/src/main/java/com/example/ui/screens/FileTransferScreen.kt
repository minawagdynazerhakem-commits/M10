package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.FileTransferItem
import com.example.domain.model.PairedDevice
import com.example.domain.model.TransferDirection
import com.example.domain.model.TransferStatus
import com.example.ui.components.M10AmbientBackground
import com.example.ui.components.M10GlassCard
import com.example.ui.components.M10ScreenTopBar
import com.example.ui.theme.M10Amber
import com.example.ui.theme.M10Crimson
import com.example.ui.theme.M10Cyan
import com.example.ui.theme.M10Emerald
import com.example.ui.theme.M10Obsidian
import com.example.ui.theme.M10SurfaceElevated
import com.example.ui.theme.M10TextPrimary
import com.example.ui.theme.M10TextSecondary

@Composable
fun FileTransferScreen(
    devices: List<PairedDevice>,
    activeTargetDevice: PairedDevice?,
    transfers: List<FileTransferItem>,
    onSelectTargetDevice: (String) -> Unit,
    onSendFileUri: (Uri, PairedDevice, TransferDirection) -> Unit,
    onClearCompleted: () -> Unit,
    onBack: () -> Unit
) {
    var relayMode by remember { mutableStateOf(false) }

    val docPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val target = activeTargetDevice
        if (uri != null && target != null) {
            val dir = if (relayMode) TransferDirection.DEVICE_TO_DEVICE_RELAY else TransferDirection.OUTBOUND
            onSendFileUri(uri, target, dir)
        }
    }

    val mediaPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        val target = activeTargetDevice
        if (uri != null && target != null) {
            val dir = if (relayMode) TransferDirection.DEVICE_TO_DEVICE_RELAY else TransferDirection.OUTBOUND
            onSendFileUri(uri, target, dir)
        }
    }

    M10AmbientBackground(modifier = Modifier.testTag("file_transfer_screen")) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            M10ScreenTopBar(
                title = "File Transfer",
                subtitle = "Zero-permission Photo Picker & SAF • SHA-256 verified",
                onBack = onBack,
                trailing = {
                    IconButton(
                        onClick = onClearCompleted,
                        modifier = Modifier.testTag("clear_transfers_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = "Clear completed transfers",
                            tint = M10TextSecondary
                        )
                    }
                }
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
                        Text(
                            text = "SELECT TARGET NODE",
                            style = MaterialTheme.typography.labelSmall,
                            color = M10Cyan
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        if (devices.isEmpty()) {
                            Text(
                                text = "Pair a Windows or peer M10 device via QR to unlock encrypted WSS transfers.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = M10TextSecondary
                            )
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(devices, key = { it.id }) { dev ->
                                    FilterChip(
                                        selected = dev.id == activeTargetDevice?.id,
                                        onClick = { onSelectTargetDevice(dev.id) },
                                        label = { Text("${dev.displayName} (${dev.connectionState.name})") }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !relayMode,
                                onClick = { relayMode = false },
                                label = { Text("Android -> Target") }
                            )
                            FilterChip(
                                selected = relayMode,
                                onClick = { relayMode = true },
                                leadingIcon = { Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text("Device-to-Device Relay") }
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { docPicker.launch(arrayOf("*/*")) },
                                enabled = activeTargetDevice != null,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("pick_document_transfer_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = M10Cyan,
                                    contentColor = M10Obsidian
                                )
                            ) {
                                Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Send File")
                            }
                            OutlinedButton(
                                onClick = {
                                    mediaPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                    )
                                },
                                enabled = activeTargetDevice != null,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("pick_media_transfer_button"),
                                border = BorderStroke(1.dp, M10Cyan.copy(alpha = 0.6f))
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = M10Cyan, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Photo / Video", color = M10Cyan)
                            }
                        }
                    }
                }

                if (transfers.isEmpty()) {
                    item {
                        M10GlassCard {
                            Text(
                                text = "No Transfers Yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = M10TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Selected files are hashed locally with SHA-256 and transmitted over chunked TLS WebSocket frames.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = M10TextSecondary
                            )
                        }
                    }
                }

                items(transfers, key = { it.id }) { item ->
                    val statusColor = when (item.status) {
                        TransferStatus.COMPLETED -> M10Emerald
                        TransferStatus.TRANSFERRING -> M10Cyan
                        TransferStatus.FAILED -> M10Crimson
                        else -> M10Amber
                    }
                    M10GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = item.fileName,
                                style = MaterialTheme.typography.titleMedium,
                                color = M10TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = item.status.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${item.sourceDeviceName} -> ${item.targetDeviceName} • ${item.sizeBytes} B",
                            style = MaterialTheme.typography.bodyMedium,
                            color = M10TextSecondary
                        )
                        Text(
                            text = "SHA-256: ${item.sha256Checksum.take(24)}...",
                            style = MaterialTheme.typography.labelSmall,
                            color = M10TextSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { item.progressPercent / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp),
                            color = statusColor,
                            trackColor = M10SurfaceElevated
                        )
                    }
                }
            }
        }
    }
}
