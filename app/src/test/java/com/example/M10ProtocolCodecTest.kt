package com.example

import com.example.data.network.M10ProtocolCodec
import com.example.domain.model.M10CommandRequest
import com.example.domain.model.M10MessageType
import com.example.domain.model.M10ProtocolCommands
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class M10ProtocolCodecTest {

    @Test
    fun `encode and decode command request preserves target device`() {
        val req = M10CommandRequest(
            requestId = "req-101",
            targetDeviceId = "win-node-alpha",
            command = M10ProtocolCommands.LOCK_WORKSTATION,
            params = mapOf("reason" to "user_request"),
            issuedBy = "android-test"
        )
        val json = M10ProtocolCodec.encodeCommandRequest("android-local", req)
        val decoded = M10ProtocolCodec.decodeEnvelope(json)

        assertNotNull(decoded)
        assertEquals(M10MessageType.COMMAND_REQUEST, decoded!!.type)
        assertEquals("win-node-alpha", decoded.targetDeviceId)
        assertEquals("system.lock", decoded.payload["command"])
    }

    @Test
    fun `redaction strips pairing and session tokens from logs`() {
        val frame = M10ProtocolCodec.encodeAuthVerify(
            sourceDeviceId = "android-1",
            targetDeviceId = "win-1",
            localDeviceName = "Pixel",
            token = "super_secret_token_999",
            isInitialPairing = true
        )
        val redacted = M10ProtocolCodec.redactForInspection(frame)
        assertFalse(redacted.contains("super_secret_token_999"))
        assertTrue(redacted.contains("***REDACTED***"))
    }
}
