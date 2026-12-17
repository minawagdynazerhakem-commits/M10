package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.M10AmbientBackground
import com.example.ui.components.M10CoreOrb
import com.example.ui.theme.M10Cyan
import com.example.ui.theme.M10SurfaceElevated
import com.example.ui.theme.M10TextMuted
import com.example.ui.theme.M10TextPrimary
import com.example.ui.theme.M10TextSecondary
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    hasPairedDevices: Boolean,
    onContinueToQrPairing: () -> Unit,
    onContinueToDashboard: () -> Unit
) {
    val alphaAnim = remember { Animatable(0f) }
    val progressAnim = remember { Animatable(0f) }

    LaunchedEffect(hasPairedDevices) {
        alphaAnim.animateTo(1f, animationSpec = tween(550, easing = FastOutSlowInEasing))
        progressAnim.animateTo(1f, animationSpec = tween(1100, easing = FastOutSlowInEasing))
        delay(200)
        if (hasPairedDevices) {
            onContinueToDashboard()
        } else {
            onContinueToQrPairing()
        }
    }

    M10AmbientBackground(modifier = Modifier.testTag("splash_screen")) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp)
                .alpha(alphaAnim.value),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            M10CoreOrb(size = 148.dp, isActive = true, label = "M10")
            Spacer(modifier = Modifier.height(28.dp))
            Text(
                text = "M10",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 6.sp
                ),
                color = M10TextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "BEYOND CONTROL",
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 4.sp),
                color = M10Cyan
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Encrypted Multi-Device Intelligence",
                style = MaterialTheme.typography.bodyMedium,
                color = M10TextSecondary
            )
            Spacer(modifier = Modifier.height(36.dp))
            LinearProgressIndicator(
                progress = { progressAnim.value },
                modifier = Modifier
                    .widthIn(max = 220.dp)
                    .height(4.dp),
                color = M10Cyan,
                trackColor = M10SurfaceElevated
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "INITIALIZING TLS BRIDGE & KEYSTORE VAULT",
                style = MaterialTheme.typography.labelSmall,
                color = M10TextMuted
            )
        }
    }
}
