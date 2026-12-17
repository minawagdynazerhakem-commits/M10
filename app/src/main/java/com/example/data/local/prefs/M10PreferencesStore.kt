package com.example.data.local.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.repository.M10AppSettings
import com.example.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.m10DataStore: DataStore<Preferences> by preferencesDataStore(name = "m10_settings")

class M10PreferencesStore(private val context: Context) : SettingsRepository {

    private object Keys {
        val LOCAL_DEVICE_NAME = stringPreferencesKey("local_device_name")
        val AUTO_RECONNECT = booleanPreferencesKey("auto_reconnect")
        val STRICT_TLS_PINNING = booleanPreferencesKey("strict_tls_pinning")
        val PROTOCOL_VERSION = stringPreferencesKey("protocol_version")
        val HEARTBEAT_INTERVAL_SEC = intPreferencesKey("heartbeat_interval_sec")
        val SESSION_DURATION_HOURS = intPreferencesKey("session_duration_hours")
        val AI_VOICE_OUTPUT = booleanPreferencesKey("ai_voice_output")
        val REQUIRE_CMD_CONFIRMATION = booleanPreferencesKey("require_cmd_confirmation")
    }

    override val settings: Flow<M10AppSettings> = context.m10DataStore.data.map { prefs ->
        M10AppSettings(
            localDeviceName = prefs[Keys.LOCAL_DEVICE_NAME] ?: android.os.Build.MODEL.ifBlank { "M10 Android" },
            autoReconnectEnabled = prefs[Keys.AUTO_RECONNECT] ?: true,
            strictTlsPinning = prefs[Keys.STRICT_TLS_PINNING] ?: true,
            protocolVersion = prefs[Keys.PROTOCOL_VERSION] ?: "1.0",
            heartbeatIntervalSec = prefs[Keys.HEARTBEAT_INTERVAL_SEC] ?: 15,
            sessionDurationHours = prefs[Keys.SESSION_DURATION_HOURS] ?: 24,
            aiVoiceOutputEnabled = prefs[Keys.AI_VOICE_OUTPUT] ?: true,
            requireCommandConfirmation = prefs[Keys.REQUIRE_CMD_CONFIRMATION] ?: true
        )
    }

    override suspend fun updateLocalDeviceName(name: String) {
        val sanitized = name.trim().take(40).ifEmpty { "M10 Android" }
        context.m10DataStore.edit { it[Keys.LOCAL_DEVICE_NAME] = sanitized }
    }

    override suspend fun setAutoReconnect(enabled: Boolean) {
        context.m10DataStore.edit { it[Keys.AUTO_RECONNECT] = enabled }
    }

    override suspend fun setStrictTlsPinning(enabled: Boolean) {
        context.m10DataStore.edit { it[Keys.STRICT_TLS_PINNING] = enabled }
    }

    override suspend fun setHeartbeatIntervalSec(seconds: Int) {
        context.m10DataStore.edit { it[Keys.HEARTBEAT_INTERVAL_SEC] = seconds.coerceIn(5, 120) }
    }

    override suspend fun setAiVoiceOutput(enabled: Boolean) {
        context.m10DataStore.edit { it[Keys.AI_VOICE_OUTPUT] = enabled }
    }

    override suspend fun setRequireCommandConfirmation(required: Boolean) {
        context.m10DataStore.edit { it[Keys.REQUIRE_CMD_CONFIRMATION] = required }
    }
}
