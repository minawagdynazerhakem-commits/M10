package com.example.data.network

import android.util.Log
import com.example.domain.model.ConnectionState
import com.example.domain.model.DeviceCapability
import com.example.domain.model.DeviceTelemetry
import com.example.domain.model.IncomingRemoteRequest
import com.example.domain.model.M10CommandRequest
import com.example.domain.model.M10CommandResponse
import com.example.domain.model.M10ErrorCode
import com.example.domain.model.M10MessageType
import com.example.domain.model.PairedDevice
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

private const val TAG = "M10WsSession"

sealed interface SessionEvent {
    data class StateChanged(val deviceId: String, val state: ConnectionState, val reason: String? = null) : SessionEvent
    data class TelemetryReceived(val deviceId: String, val telemetry: DeviceTelemetry) : SessionEvent
    data class SessionTokenIssued(val deviceId: String, val sessionToken: String, val expiresAtMs: Long) : SessionEvent
    data class IncomingCommandRequest(val request: IncomingRemoteRequest) : SessionEvent
    data class FrameInspected(val deviceId: String, val direction: String, val redactedJson: String) : SessionEvent
    data class InboundFileOffer(
        val deviceId: String,
        val transferId: String,
        val fileName: String,
        val mimeType: String,
        val sizeBytes: Long,
        val sha256: String,
        val totalChunks: Int
    ) : SessionEvent
    data class InboundFileChunk(
        val deviceId: String,
        val transferId: String,
        val chunkIndex: Int,
        val totalChunks: Int,
        val dataBase64: String
    ) : SessionEvent
}

class M10WebSocketSession(
    private val device: PairedDevice,
    private val localDeviceId: String,
    private val localDeviceName: String,
    private val authTokenProvider: () -> String?,
    private val strictTlsPinning: Boolean,
    private val scope: CoroutineScope
) {
    private val _events = MutableSharedFlow<SessionEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<SessionEvent> = _events.asSharedFlow()

    private val pendingCommands = ConcurrentHashMap<String, CompletableDeferred<M10CommandResponse>>()
    private val reconnectAttempts = AtomicInteger(0)

    @Volatile
    private var webSocket: WebSocket? = null

    @Volatile
    private var manuallyClosed = false

    private var reconnectJob: Job? = null
    private var lastPingSentAtMs: Long = 0L

    fun connect(isInitialPairing: Boolean = false) {
        if (device.connectionState == ConnectionState.REVOKED) {
            _events.tryEmit(SessionEvent.StateChanged(device.id, ConnectionState.REVOKED, "Device access revoked"))
            return
        }
        if (device.isSessionExpired) {
            _events.tryEmit(SessionEvent.StateChanged(device.id, ConnectionState.AUTH_EXPIRED, "Session expired — re-pair via QR"))
            return
        }

        manuallyClosed = false
        reconnectJob?.cancel()
        _events.tryEmit(SessionEvent.StateChanged(device.id, ConnectionState.CONNECTING))

        val client = TlsPinningFactory.createClient(
            wsEndpoint = device.wsEndpoint,
            tlsCertSha256 = device.tlsCertSha256,
            strictPinning = strictTlsPinning
        )

        val request = try {
            Request.Builder()
                .url(device.wsEndpoint)
                .addHeader("X-M10-Protocol", device.protocolVersion)
                .addHeader("X-M10-Device-Id", localDeviceId)
                .build()
        } catch (e: Exception) {
            Log.e(TAG, "Invalid endpoint for device ${device.id}", e)
            _events.tryEmit(SessionEvent.StateChanged(device.id, ConnectionState.DISCONNECTED, "Invalid WSS endpoint"))
            return
        }

        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                reconnectAttempts.set(0)
                val token = authTokenProvider()
                if (token.isNullOrBlank()) {
                    _events.tryEmit(SessionEvent.StateChanged(device.id, ConnectionState.AUTH_EXPIRED, "Missing session credential"))
                    webSocket.close(1008, "Missing token")
                    return
                }
                val authFrame = M10ProtocolCodec.encodeAuthVerify(
                    sourceDeviceId = localDeviceId,
                    targetDeviceId = device.id,
                    localDeviceName = localDeviceName,
                    token = token,
                    isInitialPairing = isInitialPairing
                )
                webSocket.send(authFrame)
                _events.tryEmit(SessionEvent.FrameInspected(device.id, "OUT", M10ProtocolCodec.redactForInspection(authFrame)))
                _events.tryEmit(SessionEvent.StateChanged(device.id, ConnectionState.CONNECTED))
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                _events.tryEmit(SessionEvent.FrameInspected(device.id, "IN", M10ProtocolCodec.redactForInspection(text)))
                val decoded = M10ProtocolCodec.decodeEnvelope(text) ?: return
                handleDecodedMessage(decoded)
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(code, reason)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                if (!manuallyClosed && device.autoReconnect) {
                    scheduleReconnect("Socket closed ($code)")
                } else {
                    _events.tryEmit(SessionEvent.StateChanged(device.id, ConnectionState.DISCONNECTED, reason.ifBlank { "Disconnected" }))
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                val isPinFailure = t.message?.contains("Certificate pinning", ignoreCase = true) == true
                if (isPinFailure) {
                    Log.e(TAG, "TLS certificate pin mismatch for ${device.id}")
                    _events.tryEmit(
                        SessionEvent.StateChanged(
                            device.id,
                            ConnectionState.DISCONNECTED,
                            "TLS pin mismatch (${M10ErrorCode.TLS_PIN_MISMATCH.code})"
                        )
                    )
                    return
                }
                if (!manuallyClosed && device.autoReconnect) {
                    scheduleReconnect(t.localizedMessage ?: "Peer unreachable")
                } else {
                    _events.tryEmit(SessionEvent.StateChanged(device.id, ConnectionState.DISCONNECTED, t.localizedMessage))
                }
            }
        })
    }

    private fun handleDecodedMessage(msg: DecodedProtocolMessage) {
        when (msg.type) {
            M10MessageType.AUTH_CHALLENGE -> {
                val rotatedToken = msg.payload.str("sessionToken", "")
                val expiresAt = msg.payload.long("expiresAtEpochMs", device.sessionExpiresAtMs)
                if (rotatedToken.isNotBlank()) {
                    _events.tryEmit(SessionEvent.SessionTokenIssued(device.id, rotatedToken, expiresAt))
                }
            }
            M10MessageType.TELEMETRY_UPDATE -> {
                val telemetry = M10ProtocolCodec.decodeTelemetry(msg.payload)
                _events.tryEmit(SessionEvent.TelemetryReceived(device.id, telemetry))
            }
            M10MessageType.COMMAND_RESPONSE -> {
                val resp = M10ProtocolCodec.decodeCommandResponse(device.id, msg.payload)
                pendingCommands.remove(resp.requestId)?.complete(resp)
            }
            M10MessageType.COMMAND_REQUEST -> {
                val reqId = msg.payload.str("requestId", msg.messageId)
                val cmd = msg.payload.str("command", "")
                val capStr = msg.payload.str("requiredCapability", "REMOTE_ASSIST")
                val cap = runCatching { DeviceCapability.valueOf(capStr.uppercase()) }
                    .getOrDefault(DeviceCapability.REMOTE_ASSIST)
                val summary = msg.payload.str("summary", "Remote request: $cmd")
                _events.tryEmit(
                    SessionEvent.IncomingCommandRequest(
                        IncomingRemoteRequest(
                            requestId = reqId,
                            sourceDeviceId = device.id,
                            sourceDeviceName = device.displayName,
                            requestedCapability = cap,
                            command = cmd,
                            summary = summary
                        )
                    )
                )
            }
            M10MessageType.HEARTBEAT_PONG -> {
                val rtt = (System.currentTimeMillis() - lastPingSentAtMs).toInt().coerceAtLeast(1)
                _events.tryEmit(
                    SessionEvent.TelemetryReceived(
                        device.id,
                        device.telemetry.copy(latencyMs = rtt, updatedAtMs = System.currentTimeMillis())
                    )
                )
            }
            M10MessageType.FILE_OFFER -> {
                _events.tryEmit(
                    SessionEvent.InboundFileOffer(
                        deviceId = device.id,
                        transferId = msg.payload.str("transferId"),
                        fileName = msg.payload.str("fileName", "received_file.bin"),
                        mimeType = msg.payload.str("mimeType", "application/octet-stream"),
                        sizeBytes = msg.payload.long("sizeBytes", 0L),
                        sha256 = msg.payload.str("sha256", ""),
                        totalChunks = msg.payload.int("totalChunks", 1)
                    )
                )
            }
            M10MessageType.FILE_CHUNK -> {
                _events.tryEmit(
                    SessionEvent.InboundFileChunk(
                        deviceId = device.id,
                        transferId = msg.payload.str("transferId"),
                        chunkIndex = msg.payload.int("chunkIndex", 0),
                        totalChunks = msg.payload.int("totalChunks", 1),
                        dataBase64 = msg.payload.str("dataBase64", "")
                    )
                )
            }
            else -> Unit
        }
    }

    private fun scheduleReconnect(reason: String) {
        if (manuallyClosed || !device.autoReconnect) return
        val attempt = reconnectAttempts.incrementAndGet()
        if (attempt > 6) {
            _events.tryEmit(SessionEvent.StateChanged(device.id, ConnectionState.DISCONNECTED, "Offline: $reason"))
            return
        }
        val backoffMs = (2_000L * (1 shl (attempt - 1).coerceAtMost(4))).coerceAtMost(30_000L)
        _events.tryEmit(SessionEvent.StateChanged(device.id, ConnectionState.RECONNECTING, "Retry $attempt in ${backoffMs / 1000}s"))
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            delay(backoffMs)
            if (!manuallyClosed) {
                connect(isInitialPairing = false)
            }
        }
    }

    suspend fun sendCommand(request: M10CommandRequest, timeoutMs: Long = 8_000L): M10CommandResponse {
        val socket = webSocket ?: return M10CommandResponse(
            requestId = request.requestId,
            deviceId = device.id,
            success = false,
            message = "Device '${device.displayName}' is not connected over WSS.",
            errorCode = M10ErrorCode.DEVICE_OFFLINE
        )
        val deferred = CompletableDeferred<M10CommandResponse>()
        pendingCommands[request.requestId] = deferred
        val frame = M10ProtocolCodec.encodeCommandRequest(localDeviceId, request)
        val sent = socket.send(frame)
        _events.tryEmit(SessionEvent.FrameInspected(device.id, "OUT", M10ProtocolCodec.redactForInspection(frame)))
        if (!sent) {
            pendingCommands.remove(request.requestId)
            return M10CommandResponse(
                requestId = request.requestId,
                deviceId = device.id,
                success = false,
                message = "WebSocket transmit buffer unavailable.",
                errorCode = M10ErrorCode.DEVICE_OFFLINE
            )
        }
        return withTimeoutOrNull(timeoutMs) { deferred.await() } ?: run {
            pendingCommands.remove(request.requestId)
            M10CommandResponse(
                requestId = request.requestId,
                deviceId = device.id,
                success = false,
                message = "Timed out waiting for response from ${device.displayName}.",
                errorCode = M10ErrorCode.TIMEOUT
            )
        }
    }

    fun sendRawFrame(jsonFrame: String): Boolean {
        val sent = webSocket?.send(jsonFrame) == true
        if (sent) {
            _events.tryEmit(SessionEvent.FrameInspected(device.id, "OUT", M10ProtocolCodec.redactForInspection(jsonFrame)))
        }
        return sent
    }

    fun sendHeartbeatPing() {
        lastPingSentAtMs = System.currentTimeMillis()
        val pingFrame = M10ProtocolCodec.encodeEnvelope(
            type = M10MessageType.HEARTBEAT_PING,
            sourceDeviceId = localDeviceId,
            targetDeviceId = device.id,
            payload = mapOf("sentAtMs" to lastPingSentAtMs)
        )
        webSocket?.send(pingFrame)
    }

    fun disconnect() {
        manuallyClosed = true
        reconnectJob?.cancel()
        pendingCommands.values.forEach { it.cancel() }
        pendingCommands.clear()
        webSocket?.close(1000, "User disconnected")
        webSocket = null
        _events.tryEmit(SessionEvent.StateChanged(device.id, ConnectionState.DISCONNECTED, "Disconnected by user"))
    }
}
