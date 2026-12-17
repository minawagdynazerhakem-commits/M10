package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.hardware.AndroidTelemetryProvider
import com.example.data.network.MultiDeviceSessionManager
import com.example.domain.ai.M10AiService
import com.example.domain.model.AiCommandProposal
import com.example.domain.model.AiMessage
import com.example.domain.model.AiPromptContext
import com.example.domain.model.AiRole
import com.example.domain.model.AiTargetScope
import com.example.domain.repository.AiHistoryRepository
import com.example.domain.repository.DeviceRepository
import com.example.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Thinking : AiUiState
    data class Streaming(val partialText: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

class M10AiViewModel(
    private val aiService: M10AiService,
    private val aiHistoryRepository: AiHistoryRepository,
    private val deviceRepository: DeviceRepository,
    private val settingsRepository: SettingsRepository,
    private val telemetryProvider: AndroidTelemetryProvider,
    private val sessionManager: MultiDeviceSessionManager
) : ViewModel() {

    val providerName: String = aiService.providerName

    val messages: StateFlow<List<AiMessage>> = aiHistoryRepository.messages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()

    private val _lastSpokenText = MutableStateFlow<String?>(null)
    val lastSpokenText: StateFlow<String?> = _lastSpokenText.asStateFlow()

    val quickSuggestions: List<String> = listOf(
        "Check battery, RAM, and network on my Android & Windows devices",
        "Lock my active Windows workstation",
        "Pause media playback on the selected Windows PC",
        "Start a secure screen share check on my active device",
        "What can Windows do on my Android device right now?"
    )

    fun sendUserPrompt(rawPrompt: String, selectedTargetDeviceId: String?) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty() || _aiState.value is AiUiState.Thinking || _aiState.value is AiUiState.Streaming) {
            return
        }

        viewModelScope.launch {
            val devices = deviceRepository.pairedDevices.first()
            val targetDevice = devices.firstOrNull { it.id == selectedTargetDeviceId } ?: devices.firstOrNull()
            val appSettings = settingsRepository.settings.first()
            val localSnap = telemetryProvider.captureSnapshot()

            val userMsg = AiMessage(
                id = UUID.randomUUID().toString(),
                role = AiRole.USER,
                content = prompt,
                targetScope = if (targetDevice != null) AiTargetScope.WINDOWS_TARGET else AiTargetScope.ANDROID_LOCAL,
                targetDeviceName = targetDevice?.displayName ?: appSettings.localDeviceName
            )
            aiHistoryRepository.saveMessage(userMsg)
            _aiState.value = AiUiState.Thinking

            val currentHistory = aiHistoryRepository.messages.first()
            val ctx = AiPromptContext(
                userPrompt = prompt,
                localDeviceName = appSettings.localDeviceName,
                localBatteryPercent = localSnap.batteryPercent,
                localNetworkStatus = "${localSnap.networkType} (${localSnap.networkName})",
                selectedTargetDevice = targetDevice,
                allDevices = devices,
                history = currentHistory
            )

            aiService.streamAssist(ctx).collect { chunk ->
                when (chunk) {
                    is M10AiService.StreamChunk.Delta -> {
                        _aiState.value = AiUiState.Streaming(chunk.accumulatedText)
                    }
                    is M10AiService.StreamChunk.Completed -> {
                        val result = chunk.result
                        val assistantMsg = AiMessage(
                            id = UUID.randomUUID().toString(),
                            role = AiRole.ASSISTANT,
                            content = result.replyText,
                            targetScope = result.proposal?.targetScope ?: AiTargetScope.NONE,
                            targetDeviceName = result.proposal?.targetDeviceName,
                            proposal = result.proposal,
                            proposalExecuted = null
                        )
                        aiHistoryRepository.saveMessage(assistantMsg)
                        _aiState.value = AiUiState.Idle
                        if (appSettings.aiVoiceOutputEnabled) {
                            _lastSpokenText.value = result.replyText
                        }

                        // If confirmation is disabled in Settings and proposal is safe & supported, auto-execute
                        if (result.proposal != null &&
                            !appSettings.requireCommandConfirmation &&
                            result.proposal.isSupportedOnTarget
                        ) {
                            confirmProposal(assistantMsg.id, result.proposal)
                        }
                    }
                    is M10AiService.StreamChunk.Error -> {
                        _aiState.value = AiUiState.Error(chunk.message)
                    }
                }
            }
        }
    }

    fun confirmProposal(messageId: String, proposal: AiCommandProposal) {
        viewModelScope.launch {
            if (!proposal.isSupportedOnTarget) {
                aiHistoryRepository.markProposalExecuted(messageId, false)
                aiHistoryRepository.saveMessage(
                    AiMessage(
                        id = UUID.randomUUID().toString(),
                        role = AiRole.SYSTEM,
                        content = "Blocked: '${proposal.command}' is not supported on ${proposal.targetDeviceName} due to platform security restrictions."
                    )
                )
                return@launch
            }

            if (proposal.targetScope == AiTargetScope.ANDROID_LOCAL) {
                val snap = telemetryProvider.captureSnapshot()
                aiHistoryRepository.markProposalExecuted(messageId, true)
                aiHistoryRepository.saveMessage(
                    AiMessage(
                        id = UUID.randomUUID().toString(),
                        role = AiRole.SYSTEM,
                        content = "Local Android check completed: Battery ${snap.batteryPercent}%, Free Storage ${"%.1f".format(snap.storageFreeGb)} GB, Network ${snap.networkType}."
                    )
                )
                return@launch
            }

            val targetId = proposal.targetDeviceId
            if (targetId.isNullOrBlank()) {
                aiHistoryRepository.markProposalExecuted(messageId, false)
                aiHistoryRepository.saveMessage(
                    AiMessage(
                        id = UUID.randomUUID().toString(),
                        role = AiRole.SYSTEM,
                        content = "Cannot execute '${proposal.command}': no paired target device is selected."
                    )
                )
                return@launch
            }

            val resp = sessionManager.sendCommandToTarget(
                targetDeviceId = targetId,
                command = proposal.command,
                params = proposal.params,
                issuedBy = "m10-ai"
            )
            aiHistoryRepository.markProposalExecuted(messageId, resp.success)
            aiHistoryRepository.saveMessage(
                AiMessage(
                    id = UUID.randomUUID().toString(),
                    role = AiRole.SYSTEM,
                    content = if (resp.success) {
                        "Executed '${proposal.command}' on ${proposal.targetDeviceName}: ${resp.message}"
                    } else {
                        "Failed on ${proposal.targetDeviceName} [${resp.errorCode.code}]: ${resp.message}"
                    }
                )
            )
        }
    }

    fun declineProposal(messageId: String) {
        viewModelScope.launch {
            aiHistoryRepository.markProposalExecuted(messageId, false)
        }
    }

    fun clearSpokenCue() {
        _lastSpokenText.value = null
    }

    fun dismissError() {
        _aiState.value = AiUiState.Idle
    }

    fun clearHistory() {
        viewModelScope.launch { aiHistoryRepository.clearHistory() }
    }
}
