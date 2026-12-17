package com.example.domain.model

enum class AiRole {
    USER,
    ASSISTANT,
    SYSTEM
}

enum class AiTargetScope {
    ANDROID_LOCAL,
    WINDOWS_TARGET,
    ALL_CONNECTED,
    NONE
}

data class AiCommandProposal(
    val command: String,
    val targetDeviceId: String?,
    val targetDeviceName: String,
    val targetScope: AiTargetScope,
    val humanSummary: String,
    val params: Map<String, String> = emptyMap(),
    val requiresConfirmation: Boolean = true,
    val isSupportedOnTarget: Boolean = true
)

data class AiMessage(
    val id: String,
    val role: AiRole,
    val content: String,
    val targetScope: AiTargetScope = AiTargetScope.NONE,
    val targetDeviceName: String? = null,
    val proposal: AiCommandProposal? = null,
    val proposalExecuted: Boolean? = null,
    val timestampMs: Long = System.currentTimeMillis()
)

data class AiPromptContext(
    val userPrompt: String,
    val localDeviceName: String,
    val localBatteryPercent: Int,
    val localNetworkStatus: String,
    val selectedTargetDevice: PairedDevice?,
    val allDevices: List<PairedDevice>,
    val history: List<AiMessage>
)

data class AiGenerationResult(
    val replyText: String,
    val proposal: AiCommandProposal? = null
)
