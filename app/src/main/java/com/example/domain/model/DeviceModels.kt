package com.example.domain.model

enum class DevicePlatform {
    ANDROID,
    WINDOWS,
    LINUX,
    MACOS
}

enum class ConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    RECONNECTING,
    REVOKED,
    AUTH_EXPIRED
}

enum class DeviceCapability {
    TELEMETRY,
    COMMANDS,
    FILE_TRANSFER,
    SCREEN_SHARE,
    CAMERA_STREAM,
    MICROPHONE_STREAM,
    CLIPBOARD_SYNC,
    REMOTE_ASSIST,
    AI_BRIDGE
}

data class DeviceTelemetry(
    val batteryPercent: Int = 0,
    val isCharging: Boolean = false,
    val cpuUsagePercent: Int = 0,
    val memoryUsedGb: Float = 0f,
    val memoryTotalGb: Float = 0f,
    val storageFreeGb: Float = 0f,
    val storageTotalGb: Float = 0f,
    val networkType: String = "Unknown",
    val networkName: String = "Offline",
    val latencyMs: Int = 0,
    val osVersion: String = "",
    val uptimeLabel: String = "--",
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class DevicePermissionPolicy(
    val allowCameraAccess: Boolean = false,
    val allowMicrophoneAccess: Boolean = false,
    val allowScreenSharing: Boolean = false,
    val allowFileTransfer: Boolean = true,
    val allowTelemetryRead: Boolean = true,
    val allowRemoteCommands: Boolean = true,
    val allowClipboardSync: Boolean = false
)

data class PairedDevice(
    val id: String,
    val displayName: String,
    val platform: DevicePlatform,
    val wsEndpoint: String,
    val tlsCertSha256: String,
    val protocolVersion: String,
    val connectionState: ConnectionState,
    val capabilities: Set<DeviceCapability>,
    val permissionPolicy: DevicePermissionPolicy,
    val telemetry: DeviceTelemetry,
    val autoReconnect: Boolean = true,
    val sessionExpiresAtMs: Long,
    val pairedAtMs: Long,
    val lastSeenAtMs: Long,
    val isTrusted: Boolean = true
) {
    val isOnline: Boolean
        get() = connectionState == ConnectionState.CONNECTED

    val isSessionExpired: Boolean
        get() = System.currentTimeMillis() >= sessionExpiresAtMs
}
