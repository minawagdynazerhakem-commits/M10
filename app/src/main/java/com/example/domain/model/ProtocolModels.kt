package com.example.domain.model

enum class M10MessageType {
    HELLO,
    AUTH_CHALLENGE,
    AUTH_VERIFY,
    COMMAND_REQUEST,
    COMMAND_RESPONSE,
    TELEMETRY_UPDATE,
    FILE_OFFER,
    FILE_CHUNK,
    FILE_ACK,
    MEDIA_OFFER,
    MEDIA_STOP,
    HEARTBEAT_PING,
    HEARTBEAT_PONG,
    ERROR
}

enum class M10ErrorCode(val code: String) {
    NONE("OK"),
    UNAUTHORIZED("M10_401_UNAUTHORIZED"),
    SESSION_EXPIRED("M10_401_SESSION_EXPIRED"),
    PERMISSION_DENIED("M10_403_PERMISSION_DENIED"),
    UNSUPPORTED_COMMAND("M10_400_UNSUPPORTED"),
    DEVICE_OFFLINE("M10_503_DEVICE_OFFLINE"),
    TLS_PIN_MISMATCH("M10_495_TLS_PIN_MISMATCH"),
    INVALID_PAYLOAD("M10_400_INVALID_PAYLOAD"),
    TIMEOUT("M10_504_TIMEOUT")
}

data class M10CommandRequest(
    val requestId: String,
    val targetDeviceId: String,
    val command: String,
    val params: Map<String, String> = emptyMap(),
    val issuedBy: String = "android-local",
    val timestampMs: Long = System.currentTimeMillis()
)

data class M10CommandResponse(
    val requestId: String,
    val deviceId: String,
    val success: Boolean,
    val message: String,
    val errorCode: M10ErrorCode = M10ErrorCode.NONE,
    val payload: Map<String, String> = emptyMap(),
    val timestampMs: Long = System.currentTimeMillis()
)

data class IncomingRemoteRequest(
    val requestId: String,
    val sourceDeviceId: String,
    val sourceDeviceName: String,
    val requestedCapability: DeviceCapability,
    val command: String,
    val summary: String,
    val receivedAtMs: Long = System.currentTimeMillis()
)

object M10ProtocolCommands {
    const val LOCK_WORKSTATION = "system.lock"
    const val SLEEP_WORKSTATION = "system.sleep"
    const val MEDIA_PLAY_PAUSE = "media.play_pause"
    const val MEDIA_NEXT = "media.next"
    const val MEDIA_PREVIOUS = "media.previous"
    const val VOLUME_UP = "audio.volume_up"
    const val VOLUME_DOWN = "audio.volume_down"
    const val VOLUME_MUTE = "audio.mute_toggle"
    const val REFRESH_TELEMETRY = "telemetry.refresh"
    const val CLIPBOARD_PUSH = "clipboard.push"
    const val OPEN_URL = "shell.open_url"
    const val START_SCREEN_SHARE = "media.screen_share.start"
    const val STOP_SCREEN_SHARE = "media.screen_share.stop"
    const val START_CAMERA_STREAM = "media.camera.start"
    const val STOP_CAMERA_STREAM = "media.camera.stop"
    const val CAPTURE_SNAPSHOT = "media.camera.snapshot"
    const val PING_DIAGNOSTIC = "system.ping"
}
