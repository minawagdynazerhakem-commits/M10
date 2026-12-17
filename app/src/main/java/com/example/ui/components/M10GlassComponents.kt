package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.ConnectionState
import com.example.domain.model.DevicePlatform
import com.example.domain.model.IncomingRemoteRequest
import com.example.domain.model.PairedDevice
import com.example.ui.theme.M10Amber
import com.example.ui.theme.M10CobaltGlow
import com.example.ui.theme.M10Crimson
import com.example.ui.theme.M10Cyan
import com.example.ui.theme.M10DeepNavy
import com.example.ui.theme.M10ElectricBlue
import com.example.ui.theme.M10Emerald
import com.example.ui.theme.M10Obsidian
import com.example.ui.theme.M10SurfaceBorder
import com.example.ui.theme.M10SurfaceBorderStrong
import com.example.ui.theme.M10SurfaceElevated
import com.example.ui.theme.M10SurfaceGlass
import com.example.ui.theme.M10TextMuted
import com.example.ui.theme.M10TextPrimary
import com.example.ui.theme.M10TextSecondary

@Composable
fun M10AmbientBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(M10Obsidian)
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            M10CobaltGlow.copy(alpha = 0.22f),
                            M10DeepNavy.copy(alpha = 0.45f),
                            M10Obsidian
                        ),
                        center = Offset(size.width * 0.82f, size.height * 0.14f),
                        radius = size.maxDimension * 0.72f
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            M10Cyan.copy(alpha = 0.11f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.15f, size.height * 0.86f),
                        radius = size.maxDimension * 0.55f
                    )
                )
            }
    ) {
        content()
    }
}

@Composable
fun M10GlassCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    val borderColor = if (highlighted) M10SurfaceBorderStrong else M10SurfaceBorder
    val containerColor = if (highlighted) M10SurfaceElevated.copy(alpha = 0.88f) else M10SurfaceGlass

    Surface(
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 4.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun M10ScreenTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("top_bar_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Navigate back",
                    tint = M10Cyan
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = M10TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = M10TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun M10StatusPill(
    state: ConnectionState,
    modifier: Modifier = Modifier
) {
    val (label, dotColor) = when (state) {
        ConnectionState.CONNECTED -> "CONNECTED" to M10Emerald
        ConnectionState.CONNECTING -> "HANDSHAKE" to M10Cyan
        ConnectionState.RECONNECTING -> "RECONNECT" to M10Amber
        ConnectionState.AUTH_EXPIRED -> "EXPIRED" to M10Crimson
        ConnectionState.REVOKED -> "REVOKED" to M10Crimson
        ConnectionState.DISCONNECTED -> "OFFLINE" to M10TextMuted
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(dotColor.copy(alpha = 0.14f))
            .border(1.dp, dotColor.copy(alpha = 0.45f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = dotColor
        )
    }
}

@Composable
fun M10DeviceTargetBanner(
    activeDevice: PairedDevice?,
    totalConnectedCount: Int,
    onSwitchDevice: () -> Unit,
    modifier: Modifier = Modifier
) {
    M10GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("active_target_device_banner"),
        highlighted = activeDevice != null,
        onClick = onSwitchDevice
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        if (activeDevice?.isOnline == true) M10Cyan.copy(alpha = 0.16f)
                        else M10SurfaceElevated
                    )
                    .border(
                        1.dp,
                        if (activeDevice?.isOnline == true) M10Cyan else M10SurfaceBorder,
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (activeDevice?.platform) {
                        DevicePlatform.WINDOWS -> Icons.Default.Computer
                        DevicePlatform.ANDROID -> Icons.Default.PhoneAndroid
                        else -> Icons.Default.Devices
                    },
                    contentDescription = "Active target device",
                    tint = if (activeDevice?.isOnline == true) M10Cyan else M10TextSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ACTIVE TARGET DEVICE • $totalConnectedCount ONLINE",
                    style = MaterialTheme.typography.labelSmall,
                    color = M10Cyan
                )
                Text(
                    text = activeDevice?.displayName ?: "Standalone Android Mode (No Target)",
                    style = MaterialTheme.typography.titleMedium,
                    color = M10TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (activeDevice != null) {
                        "${activeDevice.platform.name} • TLS ${activeDevice.protocolVersion} • ${activeDevice.telemetry.latencyMs} ms"
                    } else {
                        "Tap to pair a Windows device via QR or manage nodes"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = M10TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (activeDevice != null) {
                M10StatusPill(state = activeDevice.connectionState)
            } else {
                Icon(
                    imageVector = Icons.Default.SwapHoriz,
                    contentDescription = "Switch device",
                    tint = M10Cyan
                )
            }
        }
    }
}

@Composable
fun M10CoreOrb(
    size: Dp = 112.dp,
    isActive: Boolean = true,
    label: String = "M10"
) {
    val transition = rememberInfiniteTransition(label = "m10_core_orb")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_rotation"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )

    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_m10_core_aura),
            contentDescription = "M10 AI Core visual",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeW = 2.5.dp.toPx()
            drawArc(
                color = if (isActive) M10Cyan.copy(alpha = 0.85f * pulse) else M10TextMuted,
                startAngle = rotation,
                sweepAngle = 110f,
                useCenter = false,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
            drawArc(
                color = M10ElectricBlue.copy(alpha = 0.75f),
                startAngle = rotation + 180f,
                sweepAngle = 95f,
                useCenter = false,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = M10TextPrimary
        )
    }
}

@Composable
fun M10SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = M10TextPrimary
        )
        if (actionLabel != null && onAction != null) {
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onAction),
                color = M10Cyan.copy(alpha = 0.12f),
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = M10Cyan,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
fun M10MetricBar(
    label: String,
    valueText: String,
    progress: Float,
    accentColor: Color = M10Cyan,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = M10TextSecondary
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = M10TextPrimary
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50)),
            color = accentColor,
            trackColor = M10SurfaceElevated
        )
    }
}

@Composable
fun M10IncomingConsentCard(
    request: IncomingRemoteRequest,
    onApprove: () -> Unit,
    onDeny: () -> Unit,
    modifier: Modifier = Modifier
) {
    M10GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("incoming_consent_card"),
        highlighted = true
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Shield,
                contentDescription = "Remote permission request",
                tint = M10Amber,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "INCOMING WINDOWS ACCESS REQUEST",
                    style = MaterialTheme.typography.labelSmall,
                    color = M10Amber
                )
                Text(
                    text = "${request.sourceDeviceName} wants ${request.requestedCapability.name}",
                    style = MaterialTheme.typography.titleMedium,
                    color = M10TextPrimary
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = request.summary,
            style = MaterialTheme.typography.bodyMedium,
            color = M10TextSecondary
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onDeny,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("deny_remote_request_button"),
                border = BorderStroke(1.dp, M10Crimson.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = M10Crimson)
            ) {
                Text("Deny")
            }
            Button(
                onClick = onApprove,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("approve_remote_request_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = M10Cyan,
                    contentColor = M10Obsidian
                )
            ) {
                Text("Allow Once")
            }
        }
    }
}

@Composable
fun M10ActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color = M10Cyan,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    M10GlassCard(
        modifier = modifier
            .testTag(testTag),
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = M10TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = M10TextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
