package com.example.data.hardware

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import com.example.domain.model.DeviceTelemetry
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.util.Locale

class AndroidTelemetryProvider(private val context: Context) {

    fun observeTelemetry(intervalMs: Long = 5_000L): Flow<DeviceTelemetry> = flow {
        while (true) {
            emit(captureSnapshot())
            delay(intervalMs)
        }
    }

    fun captureSnapshot(): DeviceTelemetry {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 100
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val actManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        actManager?.getMemoryInfo(memInfo)
        val totalMemGb = (memInfo.totalMem / (1024f * 1024f * 1024f))
        val availMemGb = (memInfo.availMem / (1024f * 1024f * 1024f))
        val usedMemGb = (totalMemGb - availMemGb).coerceAtLeast(0f)
        val ramPct = if (totalMemGb > 0f) ((usedMemGb / totalMemGb) * 100f).toInt().coerceIn(0, 100) else 0

        val statFs = StatFs(Environment.getDataDirectory().path)
        val totalStorageGb = (statFs.totalBytes / (1024f * 1024f * 1024f))
        val freeStorageGb = (statFs.availableBytes / (1024f * 1024f * 1024f))

        val (netType, netName) = readNetworkSummary()
        val uptimeMinutes = SystemClock.elapsedRealtime() / 60_000L
        val uptimeHours = uptimeMinutes / 60L
        val uptimeRemMin = uptimeMinutes % 60L
        val uptimeLabel = String.format(Locale.US, "%dh %02dm", uptimeHours, uptimeRemMin)

        return DeviceTelemetry(
            batteryPercent = batteryPct,
            isCharging = isCharging,
            cpuUsagePercent = ramPct,
            memoryUsedGb = usedMemGb,
            memoryTotalGb = totalMemGb,
            storageFreeGb = freeStorageGb,
            storageTotalGb = totalStorageGb,
            networkType = netType,
            networkName = netName,
            latencyMs = 0,
            osVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            uptimeLabel = uptimeLabel,
            updatedAtMs = System.currentTimeMillis()
        )
    }

    private fun readNetworkSummary(): Pair<String, String> {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return "Unknown" to "Unavailable"
        val network = cm.activeNetwork ?: return "Offline" to "No active link"
        val caps = cm.getNetworkCapabilities(network) ?: return "Offline" to "No capabilities"
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi" to "Encrypted WLAN"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet" to "Wired Link"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular" to "Mobile Data"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN" to "Tunnel Active"
            else -> "Online" to "Connected"
        }
    }
}
