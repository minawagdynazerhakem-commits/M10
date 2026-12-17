package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.components.M10AmbientBackground
import com.example.ui.components.M10GlassCard
import com.example.ui.components.M10ScreenTopBar
import com.example.ui.theme.M10Amber
import com.example.ui.theme.M10Crimson
import com.example.ui.theme.M10Cyan
import com.example.ui.theme.M10Emerald
import com.example.ui.theme.M10Obsidian
import com.example.ui.theme.M10TextPrimary
import com.example.ui.theme.M10TextSecondary
import com.example.ui.viewmodel.PairingStatusUi
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun QrPairingScreen(
    pairingUi: PairingStatusUi,
    hasPairedDevices: Boolean,
    onQrScanned: (String) -> Unit,
    onClearFeedback: () -> Unit,
    onContinueStandalone: () -> Unit,
    onBack: (() -> Unit)?
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    var galleryError by remember { mutableStateOf<String?>(null) }
    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val decoded = decodeQrFromImageUri(context, uri)
            if (decoded != null) {
                galleryError = null
                onQrScanned(decoded)
            } else {
                galleryError = "No valid M10 QR code detected in the selected image."
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    M10AmbientBackground(modifier = Modifier.testTag("qr_pairing_screen")) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            M10ScreenTopBar(
                title = "QR Device Pairing",
                subtitle = "Scan the M10 Windows QR code — zero manual IP or port entry",
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                M10GlassCard(highlighted = true) {
                    Text(
                        text = "SECURE QR HANDSHAKE",
                        style = MaterialTheme.typography.labelSmall,
                        color = M10Cyan
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Point your camera at the M10 Windows desktop pairing screen.",
                        style = MaterialTheme.typography.titleMedium,
                        color = M10TextPrimary
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                            .clip(RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (hasCameraPermission) {
                            QrCameraPreview(
                                onCodeDetected = { raw ->
                                    onQrScanned(raw)
                                }
                            )
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val boxSize = size.minDimension * 0.64f
                                val left = (size.width - boxSize) / 2f
                                val top = (size.height - boxSize) / 2f
                                drawRect(
                                    color = M10Cyan.copy(alpha = 0.85f),
                                    topLeft = Offset(left, top),
                                    size = Size(boxSize, boxSize),
                                    style = Stroke(width = 3.dp.toPx())
                                )
                            }
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.img_m10_ecosystem),
                                contentDescription = "M10 Pairing Preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = "Camera permission needed",
                                    tint = M10Cyan,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Camera access required for live QR scanning",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = M10TextPrimary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("grant_camera_qr_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = M10Cyan,
                                        contentColor = M10Obsidian
                                    )
                                ) {
                                    Text("Enable Camera Scanner")
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("import_qr_photo_button"),
                        border = BorderStroke(1.dp, M10Cyan.copy(alpha = 0.6f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoLibrary,
                            contentDescription = "Import QR image",
                            tint = M10Cyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Scan QR From Photo / Screenshot", color = M10Cyan)
                    }
                }

                if (pairingUi.isProcessing) {
                    M10GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = M10Cyan,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Validating single-use token & pinning TLS certificate...",
                                style = MaterialTheme.typography.bodyLarge,
                                color = M10TextPrimary
                            )
                        }
                    }
                }

                val errorMsg = pairingUi.lastError ?: galleryError
                if (errorMsg != null) {
                    M10GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = "Pairing error",
                                tint = M10Crimson
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Pairing Validation Blocked",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = M10Crimson
                                )
                                Text(
                                    text = errorMsg,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = M10TextSecondary
                                )
                            }
                            TextButton(onClick = {
                                galleryError = null
                                onClearFeedback()
                            }) {
                                Text("Dismiss", color = M10Cyan)
                            }
                        }
                    }
                }

                if (pairingUi.lastPairedDeviceName != null) {
                    M10GlassCard(highlighted = true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Paired",
                                tint = M10Emerald
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Paired: ${pairingUi.lastPairedDeviceName}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = M10Emerald
                                )
                                Text(
                                    text = pairingUi.lastQrSecuritySummary.orEmpty(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = M10TextSecondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = onContinueStandalone,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_dashboard_after_pair_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = M10Cyan,
                                contentColor = M10Obsidian
                            )
                        ) {
                            Text("Open M10 Control Core")
                        }
                    }
                }

                M10GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = "QR security rules",
                            tint = M10Amber
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "QR Security Architecture",
                            style = MaterialTheme.typography.titleMedium,
                            color = M10TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "• Single-use, short-lived pairing tokens with anti-replay nonces.\n" +
                            "• Mandatory wss:// encrypted WebSocket + SHA-256 TLS pinning.\n" +
                            "• Session credentials encrypted in AndroidKeyStore AES-256-GCM.\n" +
                            "• No permanent secrets ever encoded inside QR codes.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = M10TextSecondary
                    )
                }

                Button(
                    onClick = onContinueStandalone,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("continue_standalone_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = M10Cyan.copy(alpha = 0.16f),
                        contentColor = M10Cyan
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.QrCodeScanner,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (hasPairedDevices) "Return to M10 Dashboard"
                        else "Continue Independently (No PC Required)"
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun QrCameraPreview(onCodeDetected: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val scanCooldown = remember { AtomicBoolean(false) }

    DisposableEffect(Unit) {
        onDispose { executor.shutdown() }
    }

    AndroidView(
        factory = { ctx ->
            val previewView = PreviewView(ctx)
            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            cameraProviderFuture.addListener({
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val analyzer = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { imageAnalysis ->
                        imageAnalysis.setAnalyzer(executor) { imageProxy ->
                            val decoded = decodeQrFromImageProxy(imageProxy)
                            if (decoded != null && scanCooldown.compareAndSet(false, true)) {
                                ContextCompat.getMainExecutor(ctx).execute {
                                    onCodeDetected(decoded)
                                }
                            }
                            imageProxy.close()
                        }
                    }

                runCatching {
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analyzer
                    )
                }
            }, ContextCompat.getMainExecutor(ctx))
            previewView
        },
        modifier = Modifier.fillMaxSize()
    )
}

private fun decodeQrFromImageProxy(image: ImageProxy): String? {
    val plane = image.planes.firstOrNull() ?: return null
    val buffer = plane.buffer
    val data = ByteArray(buffer.remaining())
    buffer.get(data)
    val source = PlanarYUVLuminanceSource(
        data,
        image.width,
        image.height,
        0,
        0,
        image.width,
        image.height,
        false
    )
    val bitmap = BinaryBitmap(HybridBinarizer(source))
    return runCatching { MultiFormatReader().decode(bitmap).text }.getOrNull()
}

private fun decodeQrFromImageUri(context: android.content.Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val bmp = BitmapFactory.decodeStream(stream) ?: return@use null
            val pixels = IntArray(bmp.width * bmp.height)
            bmp.getPixels(pixels, 0, bmp.width, 0, 0, bmp.width, bmp.height)
            val source = RGBLuminanceSource(bmp.width, bmp.height, pixels)
            val bitmap = BinaryBitmap(HybridBinarizer(source))
            MultiFormatReader().decode(bitmap).text
        }
    }.getOrNull()
}
