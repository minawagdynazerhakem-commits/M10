package com.example

import com.example.security.QrPairingParser
import com.example.security.QrValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QrPairingParserTest {

    @Test
    fun `valid QR payload passes validation`() {
        val raw = QrPairingParser.buildSampleProtocolJson(
            deviceId = "win-studio-01",
            deviceName = "M10 Studio",
            wsEndpoint = "wss://192.168.1.50:9443/m10/v1/ws",
            ttlMillis = 120_000L
        )
        val result = QrPairingParser.parseAndValidate(raw)
        assertTrue(result is QrValidationResult.Valid)
        val payload = (result as QrValidationResult.Valid).payload
        assertEquals("win-studio-01", payload.deviceId)
        assertEquals("M10 Studio", payload.deviceName)
        assertEquals("1.0", payload.protocolVersion)
    }

    @Test
    fun `expired pairing token is rejected`() {
        val now = System.currentTimeMillis()
        val raw = """
            {
              "ecosystem": "M10",
              "protocolVersion": "1.0",
              "deviceId": "win-studio-01",
              "deviceName": "M10 Studio",
              "platform": "WINDOWS",
              "wsEndpoint": "wss://192.168.1.50:9443/m10/v1/ws",
              "pairingToken": "m10_once_1234567890abcdef",
              "tlsCertSha256": "sha256/47DEQpj8HBSa+/TImW+5JCeuQeRkm5NMpJWZG3hSuFU=",
              "expiresAtEpochMs": ${now - 5_000L},
              "nonce": "nc_valid_1234"
            }
        """.trimIndent()

        val result = QrPairingParser.parseAndValidate(raw, nowMs = now)
        assertTrue(result is QrValidationResult.Invalid)
        assertEquals("ERR_PAIRING_TOKEN_EXPIRED", (result as QrValidationResult.Invalid).errorCode)
    }

    @Test
    fun `unencrypted ws endpoint is rejected`() {
        val raw = QrPairingParser.buildSampleProtocolJson(
            wsEndpoint = "ws://192.168.1.50:9443/m10/v1/ws"
        )
        val result = QrPairingParser.parseAndValidate(raw)
        assertTrue(result is QrValidationResult.Invalid)
        assertEquals("ERR_TLS_REQUIRED", (result as QrValidationResult.Invalid).errorCode)
    }

    @Test
    fun `missing anti-replay nonce is rejected`() {
        val now = System.currentTimeMillis()
        val raw = """
            {
              "ecosystem": "M10",
              "protocolVersion": "1.0",
              "deviceId": "win-studio-01",
              "deviceName": "M10 Studio",
              "platform": "WINDOWS",
              "wsEndpoint": "wss://192.168.1.50:9443/m10/v1/ws",
              "pairingToken": "m10_once_1234567890abcdef",
              "tlsCertSha256": "sha256/47DEQpj8HBSa+/TImW+5JCeuQeRkm5NMpJWZG3hSuFU=",
              "expiresAtEpochMs": ${now + 60_000L},
              "nonce": "123"
            }
        """.trimIndent()
        val result = QrPairingParser.parseAndValidate(raw, nowMs = now)
        assertTrue(result is QrValidationResult.Invalid)
        assertEquals("ERR_INVALID_NONCE", (result as QrValidationResult.Invalid).errorCode)
    }
}
