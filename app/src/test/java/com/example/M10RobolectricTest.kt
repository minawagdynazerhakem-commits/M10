package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.db.M10Database
import com.example.data.repository.DeviceRepositoryImpl
import com.example.domain.model.ConnectionState
import com.example.domain.model.DeviceCapability
import com.example.domain.model.DevicePermissionPolicy
import com.example.domain.model.DevicePlatform
import com.example.domain.model.DeviceTelemetry
import com.example.domain.model.PairedDevice
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.theme.M10Theme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class M10RobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var db: M10Database
    private lateinit var deviceRepository: DeviceRepositoryImpl

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, M10Database::class.java)
            .allowMainThreadQueries()
            .build()
        deviceRepository = DeviceRepositoryImpl(db.deviceDao())
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `multi-device repository supports saving, renaming, and revoking 2+ devices`() = runTest {
        val now = System.currentTimeMillis()
        val win1 = sampleDevice("win-1", "Studio PC", now)
        val win2 = sampleDevice("win-2", "Surface Laptop", now + 10)

        deviceRepository.saveDevice(win1)
        deviceRepository.saveDevice(win2)

        val stored = deviceRepository.pairedDevices.first()
        assertEquals(2, stored.size)

        deviceRepository.renameDevice("win-1", "Main Workstation")
        assertEquals("Main Workstation", deviceRepository.getDeviceById("win-1")?.displayName)

        deviceRepository.revokeAndDeleteDevice("win-2")
        assertNull(deviceRepository.getDeviceById("win-2"))
        assertEquals(1, deviceRepository.pairedDevices.first().size)
    }

    @Test
    fun `home dashboard renders core orb, active banner, and talk to M10 CTA`() {
        val dev = sampleDevice("win-1", "Workstation Alpha", System.currentTimeMillis())
        composeTestRule.setContent {
            M10Theme {
                HomeDashboardScreen(
                    localDeviceName = "M10 Pixel",
                    localTelemetry = DeviceTelemetry(batteryPercent = 85, osVersion = "Android 15"),
                    devices = listOf(dev),
                    activeTargetDevice = dev,
                    recentActivities = emptyList(),
                    pendingIncomingRequests = emptyList(),
                    onSelectTargetDevice = {},
                    onRespondIncoming = { _, _ -> },
                    onNavigate = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_dashboard_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_ai_core_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("talk_to_m10_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("active_target_device_banner").assertIsDisplayed()
    }

    private fun sampleDevice(id: String, name: String, now: Long) = PairedDevice(
        id = id,
        displayName = name,
        platform = DevicePlatform.WINDOWS,
        wsEndpoint = "wss://192.168.1.42:9443/m10/v1/ws",
        tlsCertSha256 = "sha256/47DEQpj8HBSa+/TImW+5JCeuQeRkm5NMpJWZG3hSuFU=",
        protocolVersion = "1.0",
        connectionState = ConnectionState.CONNECTED,
        capabilities = setOf(DeviceCapability.COMMANDS, DeviceCapability.TELEMETRY),
        permissionPolicy = DevicePermissionPolicy(),
        telemetry = DeviceTelemetry(batteryPercent = 90, cpuUsagePercent = 18, latencyMs = 9),
        autoReconnect = true,
        sessionExpiresAtMs = now + 86_400_000L,
        pairedAtMs = now,
        lastSeenAtMs = now,
        isTrusted = true
    )
}
