package com.example.ui.viewmodel

import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.hardware.AndroidTelemetryProvider
import com.example.data.hardware.FileTransferEngine
import com.example.data.hardware.MediaProjectionController
import com.example.data.hardware.ScreenShareState
import com.example.data.network.MultiDeviceSessionManager
import com.example.data.network.ProtocolFrameLog
import com.example.domain.model.ActivityCategory
import com.example.domain.model.ActivityEvent
import com.example.domain.model.ActivitySeverity
import com.example.domain.model.DevicePermissionPolicy
import com.example.domain.model.DeviceTelemetry
import com.example.domain.model.FileTransferItem
import com.example.domain.model.IncomingRemoteRequest
import com.example.domain.model.M10CommandResponse
import com.example.domain.model.PairedDevice
import com.example.domain.model.TransferDirection
import com.example.domain.repository.ActivityRepository
import com.example.domain.repository.DeviceRepository
import com.example.domain.repository.M10AppSettings
import com.example.domain.repository.SettingsRepository
import com.example.domain.repository.TransferRepository
import com.example.security.QrPairingParser
import com.example.security.QrValidationResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PairingStatusUi(
    val isProcessing: Boolean = false,
    val lastError: String? = null,
    val lastPairedDeviceName: String? = null,
    val lastQrSecuritySummary: String? = null
)

class M10MainViewModel(
    private val deviceRepository: DeviceRepository,
    private val activityRepository: ActivityRepository,
    private val transferRepository: TransferRepository,
    private val settingsRepository: SettingsRepository,
    private val telemetryProvider: AndroidTelemetryProvider,
    private val sessionManager: MultiDeviceSessionManager,
    private val fileTransferEngine: FileTransferEngine,
    private val mediaProjectionController: MediaProjectionController
) : ViewModel() {

    val pairedDevices: StateFlow<List<PairedDevice>> = deviceRepository.pairedDevices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeTargetDeviceId: StateFlow<String?> = sessionManager.activeTargetDeviceId

    val activeTargetDevice: StateFlow<PairedDevice?> = combine(
        pairedDevices,
        activeTargetDeviceId
    ) { devices, activeId ->
        devices.firstOrNull { it.id == activeId } ?: devices.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val localTelemetry: StateFlow<DeviceTelemetry> = telemetryProvider.observeTelemetry(5_000L)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            telemetryProvider.captureSnapshot()
        )

    val activities: StateFlow<List<ActivityEvent>> = activityRepository.recentActivities
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transfers: StateFlow<List<FileTransferItem>> = transferRepository.transfers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<M10AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), M10AppSettings())

    val pendingIncomingRequests: StateFlow<List<IncomingRemoteRequest>> = sessionManager.pendingIncomingRequests
    val protocolLogs: StateFlow<List<ProtocolFrameLog>> = sessionManager.protocolLogs
    val screenShareState: StateFlow<ScreenShareState> = mediaProjectionController.state

    private val _pairingUi = MutableStateFlow(PairingStatusUi())
    val pairingUi: StateFlow<PairingStatusUi> = _pairingUi.asStateFlow()

    private val _lastCommandFeedback = MutableStateFlow<M10CommandResponse?>(null)
    val lastCommandFeedback: StateFlow<M10CommandResponse?> = _lastCommandFeedback.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    val localDeviceId: String get() = sessionManager.localDeviceId

    fun processScannedQr(rawQrContent: String, onSuccess: (PairedDevice) -> Unit = {}) {
        viewModelScope.launch {
            _pairingUi.value = PairingStatusUi(isProcessing = true)
            when (val validation = QrPairingParser.parseAndValidate(rawQrContent)) {
                is QrValidationResult.Invalid -> {
                    _pairingUi.value = PairingStatusUi(
                        isProcessing = false,
                        lastError = "${validation.reason} (${validation.errorCode})"
                    )
                    activityRepository.logEvent(
                        category = ActivityCategory.SECURITY,
                        severity = ActivitySeverity.WARNING,
                        title = "Rejected QR Pairing",
                        detail = "${validation.reason} [${validation.errorCode}]"
                    )
                }
                is QrValidationResult.Valid -> {
                    val payload = validation.payload
                    val paired = sessionManager.pairFromQrPayload(payload)
                    _pairingUi.value = PairingStatusUi(
                        isProcessing = false,
                        lastPairedDeviceName = paired.displayName,
                        lastQrSecuritySummary = "TLS pin ${payload.tlsCertSha256.take(18)}... • Single-use token verified"
                    )
                    onSuccess(paired)
                }
            }
        }
    }

    fun clearPairingFeedback() {
        _pairingUi.value = PairingStatusUi()
    }

    fun selectTargetDevice(deviceId: String) {
        sessionManager.selectTargetDevice(deviceId)
    }

    fun connectDevice(deviceId: String) {
        viewModelScope.launch {
            sessionManager.connectDevice(deviceId, isInitialPairing = false)
        }
    }

    fun disconnectDevice(deviceId: String) {
        sessionManager.disconnectDevice(deviceId)
    }

    fun renameDevice(deviceId: String, newName: String) {
        viewModelScope.launch {
            deviceRepository.renameDevice(deviceId, newName)
            activityRepository.logEvent(
                category = ActivityCategory.CONNECTION,
                severity = ActivitySeverity.INFO,
                title = "Renamed device",
                detail = "Device $deviceId renamed to $newName",
                deviceId = deviceId,
                deviceName = newName
            )
        }
    }

    fun updateDeviceAutoReconnect(deviceId: String, enabled: Boolean) {
        viewModelScope.launch {
            deviceRepository.updateAutoReconnect(deviceId, enabled)
        }
    }

    fun updatePermissionPolicy(deviceId: String, policy: DevicePermissionPolicy) {
        viewModelScope.launch {
            deviceRepository.updatePermissionPolicy(deviceId, policy)
            val dev = deviceRepository.getDeviceById(deviceId)
            activityRepository.logEvent(
                category = ActivityCategory.SECURITY,
                severity = ActivitySeverity.INFO,
                title = "Updated permissions for ${dev?.displayName ?: deviceId}",
                detail = "Camera=${policy.allowCameraAccess}, Mic=${policy.allowMicrophoneAccess}, Screen=${policy.allowScreenSharing}, Files=${policy.allowFileTransfer}",
                deviceId = deviceId,
                deviceName = dev?.displayName
            )
        }
    }

    fun revokeAndRemoveDevice(deviceId: String) {
        viewModelScope.launch {
            sessionManager.revokeAndRemoveDevice(deviceId)
            _statusBanner.value = "Device access revoked and credentials wiped."
        }
    }

    fun sendCommandToActiveTarget(command: String, params: Map<String, String> = emptyMap()) {
        val target = activeTargetDevice.value
        if (target == null) {
            _statusBanner.value = "No paired target device selected. Scan a Windows QR code first."
            return
        }
        sendCommandToDevice(target.id, command, params)
    }

    fun sendCommandToDevice(deviceId: String, command: String, params: Map<String, String> = emptyMap()) {
        viewModelScope.launch {
            val response = sessionManager.sendCommandToTarget(deviceId, command, params, issuedBy = "android-control")
            _lastCommandFeedback.value = response
            _statusBanner.value = response.message
        }
    }

    fun pingDevice(deviceId: String) {
        sessionManager.pingDevice(deviceId)
        _statusBanner.value = "Sent TLS heartbeat ping"
    }

    fun pushLocalTelemetry() {
        val snap = telemetryProvider.captureSnapshot()
        sessionManager.pushLocalTelemetryToConnectedDevices(snap)
        _statusBanner.value = "Synced local Android telemetry to connected peers"
    }

    fun sendFileUriToDevice(
        uri: Uri,
        targetDevice: PairedDevice,
        direction: TransferDirection = TransferDirection.OUTBOUND
    ) {
        viewModelScope.launch {
            val result = fileTransferEngine.sendUriToDevice(uri, targetDevice, direction)
            _statusBanner.value = "Transfer ${result.status.name.lowercase()}: ${result.fileName}"
        }
    }

    fun onMediaProjectionGranted(resultCode: Int, data: Intent?) {
        val target = activeTargetDevice.value
        mediaProjectionController.onMediaProjectionGranted(
            resultCode = resultCode,
            data = data,
            targetDeviceId = target?.id,
            targetName = target?.displayName
        )
        viewModelScope.launch {
            activityRepository.logEvent(
                category = ActivityCategory.MEDIA,
                severity = ActivitySeverity.INFO,
                title = "Started Android Screen Sharing",
                detail = "MediaProjection consent granted for ${target?.displayName ?: "local preview"}",
                deviceId = target?.id,
                deviceName = target?.displayName
            )
        }
    }

    fun onMediaProjectionDenied() {
        mediaProjectionController.onMediaProjectionDenied()
        _statusBanner.value = "Android MediaProjection consent declined."
    }

    fun stopLocalScreenShare() {
        mediaProjectionController.stopLocalScreenShare()
        _statusBanner.value = "Android screen sharing stopped."
    }

    fun toggleRemoteWindowsScreenView(enable: Boolean) {
        val target = activeTargetDevice.value
        mediaProjectionController.setRemoteViewingState(enable, target?.displayName)
        if (target != null) {
            sendCommandToDevice(
                target.id,
                if (enable) "media.screen_share.start" else "media.screen_share.stop"
            )
        }
    }

    fun respondToIncomingRequest(requestId: String, approved: Boolean) {
        viewModelScope.launch {
            sessionManager.respondToIncomingRequest(requestId, approved)
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun clearActivityLogs() {
        viewModelScope.launch { activityRepository.clearAll() }
    }

    fun clearCompletedTransfers() {
        viewModelScope.launch { transferRepository.clearCompleted() }
    }

    fun updateLocalDeviceName(name: String) {
        viewModelScope.launch { settingsRepository.updateLocalDeviceName(name) }
    }

    fun setAutoReconnectGlobal(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAutoReconnect(enabled) }
    }

    fun setStrictTlsPinning(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setStrictTlsPinning(enabled) }
    }

    fun setHeartbeatIntervalSec(seconds: Int) {
        viewModelScope.launch { settingsRepository.setHeartbeatIntervalSec(seconds) }
    }

    fun setAiVoiceOutput(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAiVoiceOutput(enabled) }
    }

    fun setRequireCommandConfirmation(required: Boolean) {
        viewModelScope.launch { settingsRepository.setRequireCommandConfirmation(required) }
    }
}
