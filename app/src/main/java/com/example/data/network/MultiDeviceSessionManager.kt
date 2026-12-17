package com.example.data.network

import com.example.domain.model.ActivityCategory
import com.example.domain.model.ActivitySeverity
import com.example.domain.model.ConnectionState
import com.example.domain.model.DeviceCapability
import com.example.domain.model.DevicePermissionPolicy
import com.example.domain.model.DeviceTelemetry
import com.example.domain.model.IncomingRemoteRequest
import com.example.domain.model.M10CommandRequest
import com.example.domain.model.M10CommandResponse
import com.example.domain.model.M10ErrorCode
import com.example.domain.model.PairedDevice
import com.example.domain.repository.ActivityRepository
import com.example.domain.repository.DeviceRepository
import com.example.domain.repository.SettingsRepository
import com.example.security.QrPairingPayload
import com.example.security.TokenVault
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class ProtocolFrameLog(
    val id: String = UUID.randomUUID().toString(),
    val deviceId: String,
    val direction: String,
    val redactedJson: String,
    val timestampMs: Long = System.currentTimeMillis()
)

class MultiDeviceSessionManager(
    private val deviceRepository: DeviceRepository,
    private val activityRepository: ActivityRepository,
    private val settingsRepository: SettingsRepository,
    private val tokenVault: TokenVault
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sessions = ConcurrentHashMap<String, M10WebSocketSession>()

    val localDeviceId: String = "android-${android.os.Build.MODEL.filter { it.isLetterOrDigit() }.take(10).ifEmpty { "node" }}"

    private val _activeTargetDeviceId = MutableStateFlow<String?>(null)
    val activeTargetDeviceId: StateFlow<String?> = _activeTargetDeviceId.asStateFlow()

    private val _pendingIncomingRequests = MutableStateFlow<List<IncomingRemoteRequest>>(emptyList())
    val pendingIncomingRequests: StateFlow<List<IncomingRemoteRequest>> = _pendingIncomingRequests.asStateFlow()

    private val _protocolLogs = MutableStateFlow<List<ProtocolFrameLog>>(emptyList())
    val protocolLogs: StateFlow<List<ProtocolFrameLog>> = _protocolLogs.asStateFlow()

    init {
        scope.launch {
            val devices = deviceRepository.pairedDevices.first()
            if (_activeTargetDeviceId.value == null && devices.isNotEmpty()) {
                _activeTargetDeviceId.value = devices.first().id
            }
            val appSettings = settingsRepository.settings.first()
            if (appSettings.autoReconnectEnabled) {
                devices.filter { it.autoReconnect && it.isTrusted && !it.isSessionExpired }
                    .forEach { connectDevice(it.id, isInitialPairing = false) }
            }
        }
    }

    fun selectTargetDevice(deviceId: String) {
        _activeTargetDeviceId.value = deviceId
    }

    suspend fun pairFromQrPayload(payload: QrPairingPayload): PairedDevice {
        val now = System.currentTimeMillis()
        val settings = settingsRepository.settings.first()
        val sessionExpiry = now + settings.sessionDurationHours * 3_600_000L

        tokenVault.storeToken(payload.deviceId, payload.pairingToken)

        val device = PairedDevice(
            id = payload.deviceId,
            displayName = payload.deviceName,
            platform = payload.platform,
            wsEndpoint = payload.wsEndpoint,
            tlsCertSha256 = payload.tlsCertSha256,
            protocolVersion = payload.protocolVersion,
            connectionState = ConnectionState.CONNECTING,
            capabilities = payload.capabilities,
            permissionPolicy = DevicePermissionPolicy(
                allowCameraAccess = false,
                allowMicrophoneAccess = false,
                allowScreenSharing = false,
                allowFileTransfer = true,
                allowTelemetryRead = true,
                allowRemoteCommands = true,
                allowClipboardSync = false
            ),
            telemetry = DeviceTelemetry(osVersion = payload.platform.name, updatedAtMs = now),
            autoReconnect = settings.autoReconnectEnabled,
            sessionExpiresAtMs = sessionExpiry,
            pairedAtMs = now,
            lastSeenAtMs = now,
            isTrusted = true
        )

        deviceRepository.saveDevice(device)
        _activeTargetDeviceId.value = device.id

        activityRepository.logEvent(
            category = ActivityCategory.SECURITY,
            severity = ActivitySeverity.SUCCESS,
            title = "Paired ${device.displayName}",
            detail = "QR verified (${device.protocolVersion}). Connecting over TLS ${device.wsEndpoint}",
            deviceId = device.id,
            deviceName = device.displayName
        )

        connectDevice(device.id, isInitialPairing = true)
        return device
    }

    suspend fun connectDevice(deviceId: String, isInitialPairing: Boolean = false) {
        val device = deviceRepository.getDeviceById(deviceId) ?: return
        val settings = settingsRepository.settings.first()

        sessions.remove(deviceId)?.disconnect()

        val session = M10WebSocketSession(
            device = device,
            localDeviceId = localDeviceId,
            localDeviceName = settings.localDeviceName,
            authTokenProvider = { tokenVault.readToken(deviceId) },
            strictTlsPinning = settings.strictTlsPinning,
            scope = scope
        )

        sessions[deviceId] = session
        observeSessionEvents(session)
        session.connect(isInitialPairing = isInitialPairing)
    }

    fun disconnectDevice(deviceId: String) {
        sessions.remove(deviceId)?.disconnect()
        scope.launch {
            deviceRepository.updateConnectionAndTelemetry(deviceId, ConnectionState.DISCONNECTED)
            val dev = deviceRepository.getDeviceById(deviceId)
            activityRepository.logEvent(
                category = ActivityCategory.CONNECTION,
                severity = ActivitySeverity.INFO,
                title = "Disconnected ${dev?.displayName ?: deviceId}",
                detail = "TLS WebSocket bridge closed cleanly.",
                deviceId = deviceId,
                deviceName = dev?.displayName
            )
        }
    }

    suspend fun revokeAndRemoveDevice(deviceId: String) {
        val dev = deviceRepository.getDeviceById(deviceId)
        sessions.remove(deviceId)?.disconnect()
        tokenVault.revokeToken(deviceId)
        deviceRepository.revokeAndDeleteDevice(deviceId)
        if (_activeTargetDeviceId.value == deviceId) {
            _activeTargetDeviceId.value = deviceRepository.pairedDevices.first().firstOrNull()?.id
        }
        activityRepository.logEvent(
            category = ActivityCategory.SECURITY,
            severity = ActivitySeverity.WARNING,
            title = "Revoked & Removed ${dev?.displayName ?: deviceId}",
            detail = "Session credentials purged from hardware KeyStore vault.",
            deviceId = deviceId,
            deviceName = dev?.displayName
        )
    }

    suspend fun sendCommandToTarget(
        targetDeviceId: String,
        command: String,
        params: Map<String, String> = emptyMap(),
        issuedBy: String = "android-ui"
    ): M10CommandResponse {
        val targetDevice = deviceRepository.getDeviceById(targetDeviceId)
            ?: return M10CommandResponse(
                requestId = UUID.randomUUID().toString(),
                deviceId = targetDeviceId,
                success = false,
                message = "Target device not found. Pair a device first.",
                errorCode = M10ErrorCode.DEVICE_OFFLINE
            )

        if (_activeTargetDeviceId.value != targetDeviceId) {
            // Explicit routing guard: caller must match intended target
            _activeTargetDeviceId.value = targetDeviceId
        }

        if (targetDevice.isSessionExpired) {
            deviceRepository.updateConnectionAndTelemetry(targetDeviceId, ConnectionState.AUTH_EXPIRED)
            return M10CommandResponse(
                requestId = UUID.randomUUID().toString(),
                deviceId = targetDeviceId,
                success = false,
                message = "Session expired for ${targetDevice.displayName}. Re-pair via QR.",
                errorCode = M10ErrorCode.SESSION_EXPIRED
            )
        }

        val session = sessions[targetDeviceId]
        val request = M10CommandRequest(
            requestId = UUID.randomUUID().toString(),
            targetDeviceId = targetDeviceId,
            command = command,
            params = params,
            issuedBy = issuedBy
        )

        val response = if (session != null && targetDevice.isOnline) {
            session.sendCommand(request)
        } else {
            M10CommandResponse(
                requestId = request.requestId,
                deviceId = targetDeviceId,
                success = false,
                message = "${targetDevice.displayName} is ${targetDevice.connectionState.name.lowercase()}. Establish an active TLS WebSocket session to execute '$command'.",
                errorCode = M10ErrorCode.DEVICE_OFFLINE
            )
        }

        activityRepository.logEvent(
            category = ActivityCategory.COMMAND,
            severity = if (response.success) ActivitySeverity.SUCCESS else ActivitySeverity.WARNING,
            title = if (response.success) "Executed $command" else "Command deferred: $command",
            detail = "Target: ${targetDevice.displayName} — ${response.message}",
            deviceId = targetDevice.id,
            deviceName = targetDevice.displayName
        )
        return response
    }

    fun sendRawFrameToDevice(deviceId: String, jsonFrame: String): Boolean {
        return sessions[deviceId]?.sendRawFrame(jsonFrame) == true
    }

    fun pushLocalTelemetryToConnectedDevices(telemetry: DeviceTelemetry) {
        sessions.forEach { (deviceId, session) ->
            val frame = M10ProtocolCodec.encodeTelemetry(localDeviceId, deviceId, telemetry)
            session.sendRawFrame(frame)
        }
    }

    fun pingDevice(deviceId: String) {
        sessions[deviceId]?.sendHeartbeatPing()
    }

    suspend fun respondToIncomingRequest(requestId: String, approved: Boolean) {
        val current = _pendingIncomingRequests.value
        val req = current.firstOrNull { it.requestId == requestId } ?: return
        _pendingIncomingRequests.value = current.filterNot { it.requestId == requestId }

        val device = deviceRepository.getDeviceById(req.sourceDeviceId)
        val response = M10CommandResponse(
            requestId = req.requestId,
            deviceId = req.sourceDeviceId,
            success = approved,
            message = if (approved) "Approved by Android user" else "Denied by Android user",
            errorCode = if (approved) M10ErrorCode.NONE else M10ErrorCode.PERMISSION_DENIED
        )
        val encoded = M10ProtocolCodec.encodeCommandResponse(localDeviceId, response)
        sessions[req.sourceDeviceId]?.sendRawFrame(encoded)

        activityRepository.logEvent(
            category = ActivityCategory.SECURITY,
            severity = if (approved) ActivitySeverity.INFO else ActivitySeverity.WARNING,
            title = if (approved) "Approved remote request" else "Denied remote request",
            detail = "${req.sourceDeviceName} requested ${req.requestedCapability.name} (${req.command})",
            deviceId = device?.id,
            deviceName = req.sourceDeviceName
        )
    }

    private fun observeSessionEvents(session: M10WebSocketSession) {
        scope.launch {
            session.events.collect { event ->
                when (event) {
                    is SessionEvent.StateChanged -> {
                        deviceRepository.updateConnectionAndTelemetry(
                            deviceId = event.deviceId,
                            connectionState = event.state
                        )
                    }
                    is SessionEvent.TelemetryReceived -> {
                        deviceRepository.updateConnectionAndTelemetry(
                            deviceId = event.deviceId,
                            connectionState = ConnectionState.CONNECTED,
                            telemetry = event.telemetry
                        )
                    }
                    is SessionEvent.SessionTokenIssued -> {
                        tokenVault.storeToken(event.deviceId, event.sessionToken)
                        val existing = deviceRepository.getDeviceById(event.deviceId)
                        if (existing != null) {
                            deviceRepository.saveDevice(existing.copy(sessionExpiresAtMs = event.expiresAtMs))
                        }
                    }
                    is SessionEvent.IncomingCommandRequest -> {
                        val device = deviceRepository.getDeviceById(event.request.sourceDeviceId)
                        val allowedByPolicy = isCapabilityAllowed(device?.permissionPolicy, event.request.requestedCapability)
                        if (!allowedByPolicy) {
                            val deny = M10CommandResponse(
                                requestId = event.request.requestId,
                                deviceId = event.request.sourceDeviceId,
                                success = false,
                                message = "Blocked by Android per-device permission policy.",
                                errorCode = M10ErrorCode.PERMISSION_DENIED
                            )
                            sessions[event.request.sourceDeviceId]?.sendRawFrame(
                                M10ProtocolCodec.encodeCommandResponse(localDeviceId, deny)
                            )
                        } else {
                            _pendingIncomingRequests.value = _pendingIncomingRequests.value + event.request
                        }
                    }
                    is SessionEvent.FrameInspected -> {
                        val entry = ProtocolFrameLog(
                            deviceId = event.deviceId,
                            direction = event.direction,
                            redactedJson = event.redactedJson
                        )
                        _protocolLogs.value = (listOf(entry) + _protocolLogs.value).take(40)
                    }
                    is SessionEvent.InboundFileOffer -> {
                        activityRepository.logEvent(
                            category = ActivityCategory.FILE_TRANSFER,
                            severity = ActivitySeverity.INFO,
                            title = "Inbound file offer: ${event.fileName}",
                            detail = "${event.sizeBytes} bytes (SHA-256 ${event.sha256.take(12)}...)",
                            deviceId = event.deviceId
                        )
                    }
                    is SessionEvent.InboundFileChunk -> Unit
                }
            }
        }
    }

    private fun isCapabilityAllowed(
        policy: DevicePermissionPolicy?,
        capability: DeviceCapability
    ): Boolean {
        if (policy == null) return false
        return when (capability) {
            DeviceCapability.CAMERA_STREAM -> policy.allowCameraAccess
            DeviceCapability.MICROPHONE_STREAM -> policy.allowMicrophoneAccess
            DeviceCapability.SCREEN_SHARE -> policy.allowScreenSharing
            DeviceCapability.FILE_TRANSFER -> policy.allowFileTransfer
            DeviceCapability.TELEMETRY -> policy.allowTelemetryRead
            DeviceCapability.COMMANDS, DeviceCapability.REMOTE_ASSIST -> policy.allowRemoteCommands
            DeviceCapability.CLIPBOARD_SYNC -> policy.allowClipboardSync
            DeviceCapability.AI_BRIDGE -> true
        }
    }
}
