package com.example.data.network

import okhttp3.CertificatePinner
import okhttp3.ConnectionSpec
import okhttp3.OkHttpClient
import okhttp3.TlsVersion
import okio.ByteString.Companion.toByteString
import java.net.URI
import java.util.concurrent.TimeUnit

object TlsPinningFactory {

    fun createClient(
        wsEndpoint: String,
        tlsCertSha256: String,
        strictPinning: Boolean
    ): OkHttpClient {
        val tlsSpec = ConnectionSpec.Builder(ConnectionSpec.MODERN_TLS)
            .tlsVersions(TlsVersion.TLS_1_3, TlsVersion.TLS_1_2)
            .build()

        val builder = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.MILLISECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .pingInterval(15, TimeUnit.SECONDS)
            .connectionSpecs(listOf(tlsSpec))

        if (strictPinning) {
            val host = runCatching { URI(wsEndpoint).host }.getOrNull()
            val normalizedPin = normalizePin(tlsCertSha256)
            if (!host.isNullOrBlank() && normalizedPin != null) {
                val pinner = CertificatePinner.Builder()
                    .add(host, normalizedPin)
                    .build()
                builder.certificatePinner(pinner)
            }
        }

        return builder.build()
    }

    fun normalizePin(rawPin: String): String? {
        val trimmed = rawPin.trim()
        if (trimmed.isEmpty()) return null
        return if (trimmed.startsWith("sha256/")) {
            trimmed
        } else if (trimmed.length == 64 && trimmed.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) {
            val bytes = ByteArray(32) { i ->
                trimmed.substring(i * 2, i * 2 + 2).toInt(16).toByte()
            }
            "sha256/" + bytes.toByteString().base64()
        } else {
            "sha256/$trimmed"
        }
    }
}
