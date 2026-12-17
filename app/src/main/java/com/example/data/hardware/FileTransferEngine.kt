package com.example.data.hardware

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import com.example.data.network.M10ProtocolCodec
import com.example.data.network.MultiDeviceSessionManager
import com.example.domain.model.ActivityCategory
import com.example.domain.model.ActivitySeverity
import com.example.domain.model.FileTransferItem
import com.example.domain.model.PairedDevice
import com.example.domain.model.TransferDirection
import com.example.domain.model.TransferStatus
import com.example.domain.repository.ActivityRepository
import com.example.domain.repository.TransferRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.util.UUID

class FileTransferEngine(
    private val context: Context,
    private val sessionManager: MultiDeviceSessionManager,
    private val transferRepository: TransferRepository,
    private val activityRepository: ActivityRepository
) {
    suspend fun sendUriToDevice(
        uri: Uri,
        targetDevice: PairedDevice,
        direction: TransferDirection = TransferDirection.OUTBOUND
    ): FileTransferItem = withContext(Dispatchers.IO) {
        val (fileName, fileSize) = queryFileMetadata(uri)
        val mimeType = context.contentResolver.getType(uri) ?: "application/octet-stream"
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
        val actualSize = if (fileSize > 0L) fileSize else bytes.size.toLong()
        val sha256 = sha256Hex(bytes)
        val transferId = UUID.randomUUID().toString()

        val chunkSize = 48 * 1024
        val totalChunks = ((bytes.size + chunkSize - 1) / chunkSize).coerceAtLeast(1)

        var item = FileTransferItem(
            id = transferId,
            fileName = fileName,
            mimeType = mimeType,
            sizeBytes = actualSize,
            sha256Checksum = sha256,
            direction = direction,
            sourceDeviceName = "M10 Android",
            targetDeviceId = targetDevice.id,
            targetDeviceName = targetDevice.displayName,
            progressPercent = 0,
            status = TransferStatus.QUEUED,
            localUriOrPath = uri.toString()
        )
        transferRepository.upsertTransfer(item)

        if (!targetDevice.isOnline) {
            item = item.copy(status = TransferStatus.FAILED, progressPercent = 0)
            transferRepository.upsertTransfer(item)
            activityRepository.logEvent(
                category = ActivityCategory.FILE_TRANSFER,
                severity = ActivitySeverity.WARNING,
                title = "Transfer queued/offline: $fileName",
                detail = "${targetDevice.displayName} is offline. Connect over TLS WSS before sending.",
                deviceId = targetDevice.id,
                deviceName = targetDevice.displayName
            )
            return@withContext item
        }

        item = item.copy(status = TransferStatus.TRANSFERRING, progressPercent = 5)
        transferRepository.upsertTransfer(item)

        val offerJson = M10ProtocolCodec.encodeFileOffer(
            sourceDeviceId = sessionManager.localDeviceId,
            targetDeviceId = targetDevice.id,
            transferId = transferId,
            fileName = fileName,
            mimeType = mimeType,
            sizeBytes = actualSize,
            sha256 = sha256,
            totalChunks = totalChunks
        )
        val offerSent = sessionManager.sendRawFrameToDevice(targetDevice.id, offerJson)
        if (!offerSent) {
            item = item.copy(status = TransferStatus.FAILED)
            transferRepository.upsertTransfer(item)
            return@withContext item
        }

        for (index in 0 until totalChunks) {
            val start = index * chunkSize
            val end = minOf(start + chunkSize, bytes.size)
            val slice = if (start < end) bytes.copyOfRange(start, end) else ByteArray(0)
            val b64 = Base64.encodeToString(slice, Base64.NO_WRAP)
            val chunkFrame = M10ProtocolCodec.encodeFileChunk(
                sourceDeviceId = sessionManager.localDeviceId,
                targetDeviceId = targetDevice.id,
                transferId = transferId,
                chunkIndex = index,
                totalChunks = totalChunks,
                base64Data = b64
            )
            val sent = sessionManager.sendRawFrameToDevice(targetDevice.id, chunkFrame)
            if (!sent) {
                item = item.copy(status = TransferStatus.FAILED)
                transferRepository.upsertTransfer(item)
                return@withContext item
            }
            val pct = (((index + 1).toFloat() / totalChunks.toFloat()) * 100f).toInt().coerceIn(5, 100)
            item = item.copy(progressPercent = pct)
            transferRepository.upsertTransfer(item)
        }

        item = item.copy(progressPercent = 100, status = TransferStatus.COMPLETED)
        transferRepository.upsertTransfer(item)
        activityRepository.logEvent(
            category = ActivityCategory.FILE_TRANSFER,
            severity = ActivitySeverity.SUCCESS,
            title = "Sent $fileName",
            detail = "Delivered $actualSize bytes to ${targetDevice.displayName} (SHA-256 ${sha256.take(10)}...)",
            deviceId = targetDevice.id,
            deviceName = targetDevice.displayName
        )
        item
    }

    private fun queryFileMetadata(uri: Uri): Pair<String, Long> {
        var name = "m10_payload.bin"
        var size = 0L
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (cursor.moveToFirst()) {
                if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
                if (sizeIdx >= 0) size = cursor.getLong(sizeIdx)
            }
        }
        return name to size
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }
}
