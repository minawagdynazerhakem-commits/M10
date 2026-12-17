package com.example.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "paired_devices")
data class DeviceEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val platform: String,
    val wsEndpoint: String,
    val tlsCertSha256: String,
    val protocolVersion: String,
    val connectionState: String,
    val capabilitiesCsv: String,
    val allowCameraAccess: Boolean,
    val allowMicrophoneAccess: Boolean,
    val allowScreenSharing: Boolean,
    val allowFileTransfer: Boolean,
    val allowTelemetryRead: Boolean,
    val allowRemoteCommands: Boolean,
    val allowClipboardSync: Boolean,
    val batteryPercent: Int,
    val isCharging: Boolean,
    val cpuUsagePercent: Int,
    val memoryUsedGb: Float,
    val memoryTotalGb: Float,
    val storageFreeGb: Float,
    val storageTotalGb: Float,
    val networkType: String,
    val networkName: String,
    val latencyMs: Int,
    val osVersion: String,
    val uptimeLabel: String,
    val telemetryUpdatedAtMs: Long,
    val autoReconnect: Boolean,
    val sessionExpiresAtMs: Long,
    val pairedAtMs: Long,
    val lastSeenAtMs: Long,
    val isTrusted: Boolean
)

@Entity(tableName = "activity_events")
data class ActivityEventEntity(
    @PrimaryKey val id: String,
    val category: String,
    val severity: String,
    val title: String,
    val detail: String,
    val deviceId: String?,
    val deviceName: String?,
    val timestampMs: Long
)

@Entity(tableName = "ai_messages")
data class AiMessageEntity(
    @PrimaryKey val id: String,
    val role: String,
    val content: String,
    val targetScope: String,
    val targetDeviceName: String?,
    val proposalCommand: String?,
    val proposalTargetDeviceId: String?,
    val proposalTargetDeviceName: String?,
    val proposalHumanSummary: String?,
    val proposalParamsJson: String?,
    val proposalSupported: Boolean,
    val proposalExecuted: Boolean?,
    val timestampMs: Long
)

@Entity(tableName = "file_transfers")
data class TransferEntity(
    @PrimaryKey val id: String,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val sha256Checksum: String,
    val direction: String,
    val sourceDeviceName: String,
    val targetDeviceId: String,
    val targetDeviceName: String,
    val progressPercent: Int,
    val status: String,
    val localUriOrPath: String?,
    val createdAtMs: Long
)
