package com.example.data.network

import com.example.domain.model.DeviceTelemetry
import com.example.domain.model.M10CommandRequest
import com.example.domain.model.M10CommandResponse
import com.example.domain.model.M10ErrorCode
import com.example.domain.model.M10MessageType
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.util.UUID

data class DecodedProtocolMessage(
    val protocolVersion: String,
    val messageId: String,
    val type: M10MessageType,
    val sourceDeviceId: String,
    val targetDeviceId: String?,
    val timestampMs: Long,
    val payload: Map<String, Any?>
)

object M10ProtocolCodec {

    const val CURRENT_PROTOCOL_VERSION = "1.0"
    private val SENSITIVE_KEYS = setOf("pairingToken", "sessionToken", "token", "secret", "privateKey", "authHeader")

    private val moshi = Moshi.Builder().build()
    private val mapAdapter = moshi.adapter<Map<String, Any?>>(
        Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
    )
    private val prettyAdapter = mapAdapter.indent("  ")

    fun encodeEnvelope(
        type: M10MessageType,
        sourceDeviceId: String,
        targetDeviceId: String?,
        payload: Map<String, Any?>,
        messageId: String = UUID.randomUUID().toString(),
        protocolVersion: String = CURRENT_PROTOCOL_VERSION
    ): String {
        val root = linkedMapOf<String, Any?>(
            "ecosystem" to "M10",
            "protocolVersion" to protocolVersion,
            "messageId" to messageId,
            "type" to type.name,
            "sourceDeviceId" to sourceDeviceId,
            "timestampMs" to System.currentTimeMillis(),
            "payload" to payload
        )
        if (!targetDeviceId.isNullOrBlank()) {
            root["targetDeviceId"] = targetDeviceId
        }
        return mapAdapter.toJson(root)
    }

    fun encodeAuthVerify(
        sourceDeviceId: String,
        targetDeviceId: String,
        localDeviceName: String,
        token: String,
        isInitialPairing: Boolean
    ): String {
        val payload = linkedMapOf<String, Any?>(
            "deviceName" to localDeviceName,
            "platform" to "ANDROID",
            (if (isInitialPairing) "pairingToken" else "sessionToken") to token,
            "requestedCapabilities" to listOf("TELEMETRY", "COMMANDS", "FILE_TRANSFER", "SCREEN_SHARE", "CAMERA_STREAM")
        )
        return encodeEnvelope(M10MessageType.AUTH_VERIFY, sourceDeviceId, targetDeviceId, payload)
    }

    fun encodeCommandRequest(
        sourceDeviceId: String,
        request: M10CommandRequest
    ): String {
        val payload = linkedMapOf<String, Any?>(
            "requestId" to request.requestId,
            "command" to request.command,
            "params" to request.params,
            "issuedBy" to request.issuedBy
        )
        return encodeEnvelope(
            type = M10MessageType.COMMAND_REQUEST,
            sourceDeviceId = sourceDeviceId,
            targetDeviceId = request.targetDeviceId,
            payload = payload,
            messageId = request.requestId
        )
    }

    fun encodeCommandResponse(
        sourceDeviceId: String,
        response: M10CommandResponse
    ): String {
        val payload = linkedMapOf<String, Any?>(
            "requestId" to response.requestId,
            "success" to response.success,
            "message" to response.message,
            "errorCode" to response.errorCode.code,
            "data" to response.payload
        )
        return encodeEnvelope(
            type = M10MessageType.COMMAND_RESPONSE,
            sourceDeviceId = sourceDeviceId,
            targetDeviceId = response.deviceId,
            payload = payload
        )
    }

    fun encodeTelemetry(
        sourceDeviceId: String,
        targetDeviceId: String,
        telemetry: DeviceTelemetry
    ): String {
        val payload = linkedMapOf<String, Any?>(
            "batteryPercent" to telemetry.batteryPercent,
            "isCharging" to telemetry.isCharging,
            "cpuUsagePercent" to telemetry.cpuUsagePercent,
            "memoryUsedGb" to telemetry.memoryUsedGb.toDouble(),
            "memoryTotalGb" to telemetry.memoryTotalGb.toDouble(),
            "storageFreeGb" to telemetry.storageFreeGb.toDouble(),
            "storageTotalGb" to telemetry.storageTotalGb.toDouble(),
            "networkType" to telemetry.networkType,
            "networkName" to telemetry.networkName,
            "latencyMs" to telemetry.latencyMs,
            "osVersion" to telemetry.osVersion,
            "uptimeLabel" to telemetry.uptimeLabel
        )
        return encodeEnvelope(M10MessageType.TELEMETRY_UPDATE, sourceDeviceId, targetDeviceId, payload)
    }

    fun encodeFileOffer(
        sourceDeviceId: String,
        targetDeviceId: String,
        transferId: String,
        fileName: String,
        mimeType: String,
        sizeBytes: Long,
        sha256: String,
        totalChunks: Int
    ): String {
        val payload = linkedMapOf<String, Any?>(
            "transferId" to transferId,
            "fileName" to fileName,
            "mimeType" to mimeType,
            "sizeBytes" to sizeBytes,
            "sha256" to sha256,
            "totalChunks" to totalChunks
        )
        return encodeEnvelope(M10MessageType.FILE_OFFER, sourceDeviceId, targetDeviceId, payload)
    }

    fun encodeFileChunk(
        sourceDeviceId: String,
        targetDeviceId: String,
        transferId: String,
        chunkIndex: Int,
        totalChunks: Int,
        base64Data: String
    ): String {
        val payload = linkedMapOf<String, Any?>(
            "transferId" to transferId,
            "chunkIndex" to chunkIndex,
            "totalChunks" to totalChunks,
            "dataBase64" to base64Data
        )
        return encodeEnvelope(M10MessageType.FILE_CHUNK, sourceDeviceId, targetDeviceId, payload)
    }

    @Suppress("UNCHECKED_CAST")
    fun decodeEnvelope(rawJson: String): DecodedProtocolMessage? {
        if (rawJson.isBlank() || rawJson.length > 2_000_000) return null
        return runCatching {
            val root = mapAdapter.fromJson(rawJson) ?: return null
            if (root["ecosystem"] != "M10") return null
            val typeStr = (root["type"] as? String).orEmpty()
            val type = M10MessageType.valueOf(typeStr)
            val payloadMap = (root["payload"] as? Map<String, Any?>) ?: emptyMap()
            DecodedProtocolMessage(
                protocolVersion = (root["protocolVersion"] as? String) ?: CURRENT_PROTOCOL_VERSION,
                messageId = (root["messageId"] as? String) ?: UUID.randomUUID().toString(),
                type = type,
                sourceDeviceId = (root["sourceDeviceId"] as? String).orEmpty(),
                targetDeviceId = (root["targetDeviceId"] as? String)?.takeIf { it.isNotBlank() },
                timestampMs = (root["timestampMs"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                payload = payloadMap
            )
        }.getOrNull()
    }

    fun decodeTelemetry(payload: Map<String, Any?>): DeviceTelemetry {
        return DeviceTelemetry(
            batteryPercent = payload.int("batteryPercent", 0).coerceIn(0, 100),
            isCharging = payload.bool("isCharging", false),
            cpuUsagePercent = payload.int("cpuUsagePercent", 0).coerceIn(0, 100),
            memoryUsedGb = payload.dbl("memoryUsedGb", 0.0).toFloat(),
            memoryTotalGb = payload.dbl("memoryTotalGb", 0.0).toFloat(),
            storageFreeGb = payload.dbl("storageFreeGb", 0.0).toFloat(),
            storageTotalGb = payload.dbl("storageTotalGb", 0.0).toFloat(),
            networkType = payload.str("networkType", "LAN"),
            networkName = payload.str("networkName", "M10 Bridge"),
            latencyMs = payload.int("latencyMs", 0).coerceAtLeast(0),
            osVersion = payload.str("osVersion", "Windows"),
            uptimeLabel = payload.str("uptimeLabel", "--"),
            updatedAtMs = System.currentTimeMillis()
        )
    }

    @Suppress("UNCHECKED_CAST")
    fun decodeCommandResponse(deviceId: String, payload: Map<String, Any?>): M10CommandResponse {
        val codeStr = payload.str("errorCode", M10ErrorCode.NONE.code)
        val errorCode = M10ErrorCode.entries.firstOrNull { it.code == codeStr } ?: M10ErrorCode.NONE
        val dataMap = (payload["data"] as? Map<String, Any?>)
            ?.mapValues { (_, v) -> v?.toString().orEmpty() }
            ?: emptyMap()
        return M10CommandResponse(
            requestId = payload.str("requestId", ""),
            deviceId = deviceId,
            success = payload.bool("success", false),
            message = payload.str("message", ""),
            errorCode = errorCode,
            payload = dataMap
        )
    }

    /**
     * Strips sensitive fields before displaying or logging protocol messages.
     */
    fun redactForInspection(rawJson: String): String {
        return runCatching {
            val map = mapAdapter.fromJson(rawJson) ?: return "[Unparseable M10 frame]"
            prettyAdapter.toJson(redactMap(map))
        }.getOrElse { "[Unparseable M10 frame]" }
    }

    @Suppress("UNCHECKED_CAST")
    private fun redactMap(source: Map<String, Any?>): Map<String, Any?> {
        val out = linkedMapOf<String, Any?>()
        for ((k, v) in source) {
            out[k] = when {
                SENSITIVE_KEYS.contains(k) -> "***REDACTED***"
                v is Map<*, *> -> redactMap(v as Map<String, Any?>)
                else -> v
            }
        }
        return out
    }
}

fun Map<String, Any?>.str(key: String, default: String = ""): String =
    (this[key] as? String) ?: default

fun Map<String, Any?>.int(key: String, default: Int = 0): Int =
    (this[key] as? Number)?.toInt() ?: default

fun Map<String, Any?>.long(key: String, default: Long = 0L): Long =
    (this[key] as? Number)?.toLong() ?: default

fun Map<String, Any?>.dbl(key: String, default: Double = 0.0): Double =
    (this[key] as? Number)?.toDouble() ?: default

fun Map<String, Any?>.bool(key: String, default: Boolean = false): Boolean =
    (this[key] as? Boolean) ?: default
