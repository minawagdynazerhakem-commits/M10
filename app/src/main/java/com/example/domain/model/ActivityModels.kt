package com.example.domain.model

enum class ActivityCategory {
    CONNECTION,
    COMMAND,
    FILE_TRANSFER,
    SECURITY,
    MEDIA,
    AI_ASSISTANT
}

enum class ActivitySeverity {
    INFO,
    SUCCESS,
    WARNING,
    ERROR
}

data class ActivityEvent(
    val id: String,
    val category: ActivityCategory,
    val severity: ActivitySeverity,
    val title: String,
    val detail: String,
    val deviceId: String? = null,
    val deviceName: String? = null,
    val timestampMs: Long = System.currentTimeMillis()
)

enum class TransferDirection {
    OUTBOUND,
    INBOUND,
    DEVICE_TO_DEVICE_RELAY
}

enum class TransferStatus {
    QUEUED,
    TRANSFERRING,
    COMPLETED,
    FAILED,
    CANCELLED
}

data class FileTransferItem(
    val id: String,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val sha256Checksum: String,
    val direction: TransferDirection,
    val sourceDeviceName: String,
    val targetDeviceId: String,
    val targetDeviceName: String,
    val progressPercent: Int,
    val status: TransferStatus,
    val localUriOrPath: String? = null,
    val createdAtMs: Long = System.currentTimeMillis()
)
