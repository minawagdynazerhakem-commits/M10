package com.example.data.hardware

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.example.service.M10ScreenShareService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ScreenShareState(
    val isSharingLocalAndroidScreen: Boolean = false,
    val isViewingRemoteWindowsScreen: Boolean = false,
    val targetDeviceId: String? = null,
    val resolutionLabel: String = "1080p • 30 FPS",
    val statusMessage: String = "Idle — Android MediaProjection consent required before capture."
)

class MediaProjectionController(private val context: Context) {

    private val _state = MutableStateFlow(ScreenShareState())
    val state: StateFlow<ScreenShareState> = _state.asStateFlow()

    fun onMediaProjectionGranted(resultCode: Int, data: Intent?, targetDeviceId: String?, targetName: String?) {
        if (data == null) {
            _state.value = _state.value.copy(
                isSharingLocalAndroidScreen = false,
                statusMessage = "MediaProjection intent data unavailable."
            )
            return
        }
        val serviceIntent = Intent(context, M10ScreenShareService::class.java).apply {
            action = M10ScreenShareService.ACTION_START
            putExtra(M10ScreenShareService.EXTRA_RESULT_CODE, resultCode)
            putExtra(M10ScreenShareService.EXTRA_DATA_INTENT, data)
            putExtra(M10ScreenShareService.EXTRA_TARGET_NAME, targetName ?: "Paired Device")
        }
        ContextCompat.startForegroundService(context, serviceIntent)
        _state.value = _state.value.copy(
            isSharingLocalAndroidScreen = true,
            targetDeviceId = targetDeviceId,
            statusMessage = "Active MediaProjection session sharing to ${targetName ?: "paired node"}"
        )
    }

    fun onMediaProjectionDenied() {
        _state.value = _state.value.copy(
            isSharingLocalAndroidScreen = false,
            statusMessage = "Screen sharing consent was declined by user."
        )
    }

    fun stopLocalScreenShare() {
        val stopIntent = Intent(context, M10ScreenShareService::class.java).apply {
            action = M10ScreenShareService.ACTION_STOP
        }
        context.startService(stopIntent)
        _state.value = _state.value.copy(
            isSharingLocalAndroidScreen = false,
            statusMessage = "Screen sharing stopped cleanly."
        )
    }

    fun setRemoteViewingState(active: Boolean, deviceName: String?) {
        _state.value = _state.value.copy(
            isViewingRemoteWindowsScreen = active,
            statusMessage = if (active) {
                "Requesting encrypted frame stream from ${deviceName ?: "Windows"}"
            } else {
                "Remote desktop stream closed."
            }
        )
    }
}
