package com.example.data.ai

import android.util.Log
import com.example.domain.ai.M10AiService
import com.example.domain.model.AiCommandProposal
import com.example.domain.model.AiGenerationResult
import com.example.domain.model.AiPromptContext
import com.example.domain.model.AiRole
import com.example.domain.model.AiTargetScope
import com.example.domain.model.M10ProtocolCommands
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "FirebaseAiM10Service"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class FirebaseAiM10Service : M10AiService {

    override val providerName: String = "M10 Core (Firebase AI Logic)"

    private val responseSchema = Schema.obj(
        properties = mapOf(
            "replyText" to Schema.string(description = "Clear, concise assistant response for the user"),
            "targetScope" to Schema.enumeration(
                values = listOf("ANDROID_LOCAL", "WINDOWS_TARGET", "ALL_CONNECTED", "NONE"),
                description = "Which device scope the response or proposed command targets"
            ),
            "hasCommandProposal" to Schema.boolean(description = "True if the user requested a concrete device action"),
            "proposedCommand" to Schema.string(
                description = "One of M10 protocol commands or android.info / android.battery / android.storage",
                nullable = true
            ),
            "humanSummary" to Schema.string(
                description = "Short confirmation prompt explaining the action and target device",
                nullable = true
            ),
            "isSupportedOnTarget" to Schema.boolean(
                description = "False if the action is blocked by Android restrictions or unsupported on the target"
            )
        ),
        optionalProperties = listOf("proposedCommand", "humanSummary")
    )

    private val systemPromptContent: Content = content {
        text(
            """
            You are M10 AI, the intelligent multi-device orchestrator of the M10 — Beyond Control ecosystem.
            You distinguish clearly between:
            1. ANDROID_LOCAL: this local Android handset/tablet (battery, storage, network telemetry, camera, screen sharing via MediaProjection consent). Note: Android cannot silently lock/sleep/shutdown or bypass OS permissions.
            2. WINDOWS_TARGET: the currently selected paired Windows device (supports ${M10ProtocolCommands.LOCK_WORKSTATION}, ${M10ProtocolCommands.SLEEP_WORKSTATION}, ${M10ProtocolCommands.MEDIA_PLAY_PAUSE}, ${M10ProtocolCommands.MEDIA_NEXT}, ${M10ProtocolCommands.MEDIA_PREVIOUS}, ${M10ProtocolCommands.VOLUME_UP}, ${M10ProtocolCommands.VOLUME_DOWN}, ${M10ProtocolCommands.VOLUME_MUTE}, ${M10ProtocolCommands.REFRESH_TELEMETRY}, ${M10ProtocolCommands.START_SCREEN_SHARE}, ${M10ProtocolCommands.START_CAMERA_STREAM}, ${M10ProtocolCommands.PING_DIAGNOSTIC}).
            3. ALL_CONNECTED: ecosystem-wide telemetry or status summaries.
            4. NONE: general questions.

            Always name the exact target device when proposing a command. Never invent fake hardware results; use only the live context provided. Keep replies crisp, technical, and helpful.
            """.trimIndent()
        )
    }

    private fun buildModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPromptContent,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = this@FirebaseAiM10Service.responseSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel: GenerativeModel by lazy {
        buildModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackModel: GenerativeModel by lazy {
        buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    override fun streamAssist(context: AiPromptContext): Flow<M10AiService.StreamChunk> = flow {
        val prompt = buildContextualPrompt(context)
        val historyContent = context.history.takeLast(8).map { msg ->
            content(if (msg.role == AiRole.USER) "user" else "model") {
                text(msg.content)
            }
        }

        try {
            val jsonString = runWithFallback { model ->
                val chat = model.startChat(history = historyContent)
                val buffer = StringBuilder()
                chat.sendMessageStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        val partialReply = extractPartialReply(buffer.toString())
                        if (!partialReply.isNullOrBlank()) {
                            emit(M10AiService.StreamChunk.Delta(partialReply))
                        }
                    }
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                emit(M10AiService.StreamChunk.Error("M10 AI returned an empty response."))
                return@flow
            }

            val parsed = parseStructuredResult(jsonString, context)
            emit(M10AiService.StreamChunk.Completed(parsed))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "M10 AI timed out after fallback", e)
            emit(M10AiService.StreamChunk.Error("M10 AI timed out waiting for cloud response. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "M10 AI inference failed", e)
            emit(M10AiService.StreamChunk.Error(e.localizedMessage ?: "M10 AI request failed."))
        }
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private fun buildContextualPrompt(ctx: AiPromptContext): String {
        val targetDesc = ctx.selectedTargetDevice?.let { dev ->
            "Selected Target: ${dev.displayName} (id=${dev.id}, platform=${dev.platform}, state=${dev.connectionState}, battery=${dev.telemetry.batteryPercent}%, cpu=${dev.telemetry.cpuUsagePercent}%, latency=${dev.telemetry.latencyMs}ms)"
        } ?: "Selected Target: NONE (no paired Windows/peer device currently selected)"

        val allDevicesSummary = if (ctx.allDevices.isEmpty()) {
            "No paired devices stored."
        } else {
            ctx.allDevices.joinToString("; ") { "${it.displayName} [${it.platform}, ${it.connectionState}]" }
        }

        return """
            [ECOSYSTEM TELEMETRY CONTEXT]
            Local Android: ${ctx.localDeviceName} (battery=${ctx.localBatteryPercent}%, network=${ctx.localNetworkStatus})
            $targetDesc
            All Paired Devices (${ctx.allDevices.size}): $allDevicesSummary

            [USER REQUEST]
            ${ctx.userPrompt}
        """.trimIndent()
    }

    private fun parseStructuredResult(rawJson: String, ctx: AiPromptContext): AiGenerationResult {
        val json = JSONObject(rawJson)
        val replyText = json.optString("replyText").ifBlank { "Ready." }
        val scope = runCatching {
            AiTargetScope.valueOf(json.optString("targetScope", "NONE"))
        }.getOrDefault(AiTargetScope.NONE)

        val hasProposal = json.optBoolean("hasCommandProposal", false)
        val proposedCmd = json.optString("proposedCommand", "").takeIf { it.isNotBlank() && it != "null" }
        val summary = json.optString("humanSummary", "").takeIf { it.isNotBlank() && it != "null" }
        val supported = json.optBoolean("isSupportedOnTarget", true)

        val proposal = if (hasProposal && proposedCmd != null) {
            val targetDevice = when (scope) {
                AiTargetScope.WINDOWS_TARGET -> ctx.selectedTargetDevice
                AiTargetScope.ANDROID_LOCAL -> null
                else -> ctx.selectedTargetDevice
            }
            val targetName = when (scope) {
                AiTargetScope.ANDROID_LOCAL -> ctx.localDeviceName
                AiTargetScope.ALL_CONNECTED -> "All Connected Nodes"
                else -> targetDevice?.displayName ?: "No Target Selected"
            }
            AiCommandProposal(
                command = proposedCmd,
                targetDeviceId = targetDevice?.id,
                targetDeviceName = targetName,
                targetScope = scope,
                humanSummary = summary ?: "Run $proposedCmd on $targetName",
                requiresConfirmation = true,
                isSupportedOnTarget = supported
            )
        } else null

        return AiGenerationResult(replyText = replyText, proposal = proposal)
    }

    private fun extractPartialReply(partialJson: String): String? {
        val key = "\"replyText\":\""
        val start = partialJson.indexOf(key)
        if (start < 0) return null
        val contentStart = start + key.length
        val sb = StringBuilder()
        var escaped = false
        for (i in contentStart until partialJson.length) {
            val c = partialJson[i]
            if (escaped) {
                when (c) {
                    'n' -> sb.append('\n')
                    't' -> sb.append('\t')
                    '"' -> sb.append('"')
                    '\\' -> sb.append('\\')
                    else -> sb.append(c)
                }
                escaped = false
            } else {
                when (c) {
                    '\\' -> escaped = true
                    '"' -> return sb.toString()
                    else -> sb.append(c)
                }
            }
        }
        return sb.toString()
    }
}
