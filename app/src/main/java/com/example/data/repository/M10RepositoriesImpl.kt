package com.example.data.repository

import com.example.data.local.db.ActivityDao
import com.example.data.local.db.ActivityEventEntity
import com.example.data.local.db.AiHistoryDao
import com.example.data.local.db.AiMessageEntity
import com.example.data.local.db.DeviceDao
import com.example.data.local.db.DeviceEntity
import com.example.data.local.db.TransferDao
import com.example.data.local.db.TransferEntity
import com.example.domain.model.ActivityCategory
import com.example.domain.model.ActivityEvent
import com.example.domain.model.ActivitySeverity
import com.example.domain.model.AiCommandProposal
import com.example.domain.model.AiMessage
import com.example.domain.model.AiRole
import com.example.domain.model.AiTargetScope
import com.example.domain.model.ConnectionState
import com.example.domain.model.DeviceCapability
import com.example.domain.model.DevicePermissionPolicy
import com.example.domain.model.DevicePlatform
import com.example.domain.model.DeviceTelemetry
import com.example.domain.model.FileTransferItem
import com.example.domain.model.PairedDevice
import com.example.domain.model.TransferDirection
import com.example.domain.model.TransferStatus
import com.example.domain.repository.ActivityRepository
import com.example.domain.repository.AiHistoryRepository
import com.example.domain.repository.DeviceRepository
import com.example.domain.repository.TransferRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.util.UUID

class DeviceRepositoryImpl(private val dao: DeviceDao) : DeviceRepository {

    override val pairedDevices: Flow<List<PairedDevice>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getDeviceById(deviceId: String): PairedDevice? =
        dao.getById(deviceId)?.toDomain()

    override suspend fun saveDevice(device: PairedDevice) {
        dao.upsert(device.toEntity())
    }

    override suspend fun renameDevice(deviceId: String, newName: String) {
        val clean = newName.trim().take(48)
        if (clean.isNotEmpty()) {
            dao.rename(deviceId, clean)
        }
    }

    override suspend fun updateAutoReconnect(deviceId: String, enabled: Boolean) {
        dao.updateAutoReconnect(deviceId, enabled)
    }

    override suspend fun updatePermissionPolicy(deviceId: String, policy: DevicePermissionPolicy) {
        val existing = dao.getById(deviceId) ?: return
        dao.upsert(
            existing.copy(
                allowCameraAccess = policy.allowCameraAccess,
                allowMicrophoneAccess = policy.allowMicrophoneAccess,
                allowScreenSharing = policy.allowScreenSharing,
                allowFileTransfer = policy.allowFileTransfer,
                allowTelemetryRead = policy.allowTelemetryRead,
                allowRemoteCommands = policy.allowRemoteCommands,
                allowClipboardSync = policy.allowClipboardSync
            )
        )
    }

    override suspend fun updateConnectionAndTelemetry(
        deviceId: String,
        connectionState: ConnectionState,
        telemetry: DeviceTelemetry?,
        lastSeenAtMs: Long
    ) {
        val existing = dao.getById(deviceId) ?: return
        dao.upsert(
            existing.copy(
                connectionState = connectionState.name,
                lastSeenAtMs = lastSeenAtMs,
                batteryPercent = telemetry?.batteryPercent ?: existing.batteryPercent,
                isCharging = telemetry?.isCharging ?: existing.isCharging,
                cpuUsagePercent = telemetry?.cpuUsagePercent ?: existing.cpuUsagePercent,
                memoryUsedGb = telemetry?.memoryUsedGb ?: existing.memoryUsedGb,
                memoryTotalGb = telemetry?.memoryTotalGb ?: existing.memoryTotalGb,
                storageFreeGb = telemetry?.storageFreeGb ?: existing.storageFreeGb,
                storageTotalGb = telemetry?.storageTotalGb ?: existing.storageTotalGb,
                networkType = telemetry?.networkType ?: existing.networkType,
                networkName = telemetry?.networkName ?: existing.networkName,
                latencyMs = telemetry?.latencyMs ?: existing.latencyMs,
                osVersion = telemetry?.osVersion ?: existing.osVersion,
                uptimeLabel = telemetry?.uptimeLabel ?: existing.uptimeLabel,
                telemetryUpdatedAtMs = telemetry?.updatedAtMs ?: existing.telemetryUpdatedAtMs
            )
        )
    }

    override suspend fun revokeAndDeleteDevice(deviceId: String) {
        dao.deleteById(deviceId)
    }
}

class ActivityRepositoryImpl(private val dao: ActivityDao) : ActivityRepository {
    override val recentActivities: Flow<List<ActivityEvent>> =
        dao.observeRecent().map { list -> list.map { it.toDomain() } }

    override suspend fun logEvent(
        category: ActivityCategory,
        severity: ActivitySeverity,
        title: String,
        detail: String,
        deviceId: String?,
        deviceName: String?
    ) {
        dao.insert(
            ActivityEventEntity(
                id = UUID.randomUUID().toString(),
                category = category.name,
                severity = severity.name,
                title = title,
                detail = detail,
                deviceId = deviceId,
                deviceName = deviceName,
                timestampMs = System.currentTimeMillis()
            )
        )
    }

    override suspend fun clearAll() = dao.clearAll()
}

class TransferRepositoryImpl(private val dao: TransferDao) : TransferRepository {
    override val transfers: Flow<List<FileTransferItem>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun upsertTransfer(item: FileTransferItem) {
        dao.upsert(item.toEntity())
    }

    override suspend fun clearCompleted() = dao.deleteCompleted()
}

class AiHistoryRepositoryImpl(private val dao: AiHistoryDao) : AiHistoryRepository {
    override val messages: Flow<List<AiMessage>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun saveMessage(message: AiMessage) {
        dao.upsert(message.toEntity())
    }

    override suspend fun markProposalExecuted(messageId: String, executed: Boolean) {
        dao.updateProposalExecuted(messageId, executed)
    }

    override suspend fun clearHistory() = dao.clearAll()
}

private fun DeviceEntity.toDomain(): PairedDevice = PairedDevice(
    id = id,
    displayName = displayName,
    platform = runCatching { DevicePlatform.valueOf(platform) }.getOrDefault(DevicePlatform.WINDOWS),
    wsEndpoint = wsEndpoint,
    tlsCertSha256 = tlsCertSha256,
    protocolVersion = protocolVersion,
    connectionState = runCatching { ConnectionState.valueOf(connectionState) }
        .getOrDefault(ConnectionState.DISCONNECTED),
    capabilities = capabilitiesCsv.split(",")
        .mapNotNull { raw -> runCatching { DeviceCapability.valueOf(raw.trim()) }.getOrNull() }
        .toSet(),
    permissionPolicy = DevicePermissionPolicy(
        allowCameraAccess = allowCameraAccess,
        allowMicrophoneAccess = allowMicrophoneAccess,
        allowScreenSharing = allowScreenSharing,
        allowFileTransfer = allowFileTransfer,
        allowTelemetryRead = allowTelemetryRead,
        allowRemoteCommands = allowRemoteCommands,
        allowClipboardSync = allowClipboardSync
    ),
    telemetry = DeviceTelemetry(
        batteryPercent = batteryPercent,
        isCharging = isCharging,
        cpuUsagePercent = cpuUsagePercent,
        memoryUsedGb = memoryUsedGb,
        memoryTotalGb = memoryTotalGb,
        storageFreeGb = storageFreeGb,
        storageTotalGb = storageTotalGb,
        networkType = networkType,
        networkName = networkName,
        latencyMs = latencyMs,
        osVersion = osVersion,
        uptimeLabel = uptimeLabel,
        updatedAtMs = telemetryUpdatedAtMs
    ),
    autoReconnect = autoReconnect,
    sessionExpiresAtMs = sessionExpiresAtMs,
    pairedAtMs = pairedAtMs,
    lastSeenAtMs = lastSeenAtMs,
    isTrusted = isTrusted
)

private fun PairedDevice.toEntity(): DeviceEntity = DeviceEntity(
    id = id,
    displayName = displayName,
    platform = platform.name,
    wsEndpoint = wsEndpoint,
    tlsCertSha256 = tlsCertSha256,
    protocolVersion = protocolVersion,
    connectionState = connectionState.name,
    capabilitiesCsv = capabilities.joinToString(",") { it.name },
    allowCameraAccess = permissionPolicy.allowCameraAccess,
    allowMicrophoneAccess = permissionPolicy.allowMicrophoneAccess,
    allowScreenSharing = permissionPolicy.allowScreenSharing,
    allowFileTransfer = permissionPolicy.allowFileTransfer,
    allowTelemetryRead = permissionPolicy.allowTelemetryRead,
    allowRemoteCommands = permissionPolicy.allowRemoteCommands,
    allowClipboardSync = permissionPolicy.allowClipboardSync,
    batteryPercent = telemetry.batteryPercent,
    isCharging = telemetry.isCharging,
    cpuUsagePercent = telemetry.cpuUsagePercent,
    memoryUsedGb = telemetry.memoryUsedGb,
    memoryTotalGb = telemetry.memoryTotalGb,
    storageFreeGb = telemetry.storageFreeGb,
    storageTotalGb = telemetry.storageTotalGb,
    networkType = telemetry.networkType,
    networkName = telemetry.networkName,
    latencyMs = telemetry.latencyMs,
    osVersion = telemetry.osVersion,
    uptimeLabel = telemetry.uptimeLabel,
    telemetryUpdatedAtMs = telemetry.updatedAtMs,
    autoReconnect = autoReconnect,
    sessionExpiresAtMs = sessionExpiresAtMs,
    pairedAtMs = pairedAtMs,
    lastSeenAtMs = lastSeenAtMs,
    isTrusted = isTrusted
)

private fun ActivityEventEntity.toDomain(): ActivityEvent = ActivityEvent(
    id = id,
    category = runCatching { ActivityCategory.valueOf(category) }.getOrDefault(ActivityCategory.COMMAND),
    severity = runCatching { ActivitySeverity.valueOf(severity) }.getOrDefault(ActivitySeverity.INFO),
    title = title,
    detail = detail,
    deviceId = deviceId,
    deviceName = deviceName,
    timestampMs = timestampMs
)

private fun TransferEntity.toDomain(): FileTransferItem = FileTransferItem(
    id = id,
    fileName = fileName,
    mimeType = mimeType,
    sizeBytes = sizeBytes,
    sha256Checksum = sha256Checksum,
    direction = runCatching { TransferDirection.valueOf(direction) }
        .getOrDefault(TransferDirection.OUTBOUND),
    sourceDeviceName = sourceDeviceName,
    targetDeviceId = targetDeviceId,
    targetDeviceName = targetDeviceName,
    progressPercent = progressPercent,
    status = runCatching { TransferStatus.valueOf(status) }.getOrDefault(TransferStatus.QUEUED),
    localUriOrPath = localUriOrPath,
    createdAtMs = createdAtMs
)

private fun FileTransferItem.toEntity(): TransferEntity = TransferEntity(
    id = id,
    fileName = fileName,
    mimeType = mimeType,
    sizeBytes = sizeBytes,
    sha256Checksum = sha256Checksum,
    direction = direction.name,
    sourceDeviceName = sourceDeviceName,
    targetDeviceId = targetDeviceId,
    targetDeviceName = targetDeviceName,
    progressPercent = progressPercent,
    status = status.name,
    localUriOrPath = localUriOrPath,
    createdAtMs = createdAtMs
)

private fun AiMessageEntity.toDomain(): AiMessage {
    val proposal = if (!proposalCommand.isNullOrBlank()) {
        val paramsMap = mutableMapOf<String, String>()
        if (!proposalParamsJson.isNullOrBlank()) {
            runCatching {
                val obj = JSONObject(proposalParamsJson)
                obj.keys().forEach { key -> paramsMap[key] = obj.optString(key) }
            }
        }
        AiCommandProposal(
            command = proposalCommand,
            targetDeviceId = proposalTargetDeviceId,
            targetDeviceName = proposalTargetDeviceName ?: "Target Device",
            targetScope = runCatching { AiTargetScope.valueOf(targetScope) }
                .getOrDefault(AiTargetScope.WINDOWS_TARGET),
            humanSummary = proposalHumanSummary ?: proposalCommand,
            params = paramsMap,
            requiresConfirmation = true,
            isSupportedOnTarget = proposalSupported
        )
    } else null

    return AiMessage(
        id = id,
        role = runCatching { AiRole.valueOf(role) }.getOrDefault(AiRole.ASSISTANT),
        content = content,
        targetScope = runCatching { AiTargetScope.valueOf(targetScope) }.getOrDefault(AiTargetScope.NONE),
        targetDeviceName = targetDeviceName,
        proposal = proposal,
        proposalExecuted = proposalExecuted,
        timestampMs = timestampMs
    )
}

private fun AiMessage.toEntity(): AiMessageEntity {
    val paramsJson = if (proposal?.params?.isNotEmpty() == true) {
        JSONObject(proposal.params).toString()
    } else null

    return AiMessageEntity(
        id = id,
        role = role.name,
        content = content,
        targetScope = targetScope.name,
        targetDeviceName = targetDeviceName,
        proposalCommand = proposal?.command,
        proposalTargetDeviceId = proposal?.targetDeviceId,
        proposalTargetDeviceName = proposal?.targetDeviceName,
        proposalHumanSummary = proposal?.humanSummary,
        proposalParamsJson = paramsJson,
        proposalSupported = proposal?.isSupportedOnTarget ?: true,
        proposalExecuted = proposalExecuted,
        timestampMs = timestampMs
    )
}
