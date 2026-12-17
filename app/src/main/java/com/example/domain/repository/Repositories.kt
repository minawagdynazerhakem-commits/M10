package com.example.domain.repository

import com.example.domain.model.ActivityCategory
import com.example.domain.model.ActivityEvent
import com.example.domain.model.ActivitySeverity
import com.example.domain.model.AiMessage
import com.example.domain.model.DevicePermissionPolicy
import com.example.domain.model.DeviceTelemetry
import com.example.domain.model.FileTransferItem
import com.example.domain.model.PairedDevice
import kotlinx.coroutines.flow.Flow

interface DeviceRepository {
    val pairedDevices: Flow<List<PairedDevice>>
    suspend fun getDeviceById(deviceId: String): PairedDevice?
    suspend fun saveDevice(device: PairedDevice)
    suspend fun renameDevice(deviceId: String, newName: String)
    suspend fun updateAutoReconnect(deviceId: String, enabled: Boolean)
    suspend fun updatePermissionPolicy(deviceId: String, policy: DevicePermissionPolicy)
    suspend fun updateConnectionAndTelemetry(
        deviceId: String,
        connectionState: com.example.domain.model.ConnectionState,
        telemetry: DeviceTelemetry? = null,
        lastSeenAtMs: Long = System.currentTimeMillis()
    )
    suspend fun revokeAndDeleteDevice(deviceId: String)
}

interface ActivityRepository {
    val recentActivities: Flow<List<ActivityEvent>>
    suspend fun logEvent(
        category: ActivityCategory,
        severity: ActivitySeverity,
        title: String,
        detail: String,
        deviceId: String? = null,
        deviceName: String? = null
    )
    suspend fun clearAll()
}

interface TransferRepository {
    val transfers: Flow<List<FileTransferItem>>
    suspend fun upsertTransfer(item: FileTransferItem)
    suspend fun clearCompleted()
}

interface AiHistoryRepository {
    val messages: Flow<List<AiMessage>>
    suspend fun saveMessage(message: AiMessage)
    suspend fun markProposalExecuted(messageId: String, executed: Boolean)
    suspend fun clearHistory()
}

data class M10AppSettings(
    val localDeviceName: String = "M10 Android",
    val autoReconnectEnabled: Boolean = true,
    val strictTlsPinning: Boolean = true,
    val protocolVersion: String = "1.0",
    val heartbeatIntervalSec: Int = 15,
    val sessionDurationHours: Int = 24,
    val aiVoiceOutputEnabled: Boolean = true,
    val requireCommandConfirmation: Boolean = true
)

interface SettingsRepository {
    val settings: Flow<M10AppSettings>
    suspend fun updateLocalDeviceName(name: String)
    suspend fun setAutoReconnect(enabled: Boolean)
    suspend fun setStrictTlsPinning(enabled: Boolean)
    suspend fun setHeartbeatIntervalSec(seconds: Int)
    suspend fun setAiVoiceOutput(enabled: Boolean)
    suspend fun setRequireCommandConfirmation(required: Boolean)
}
