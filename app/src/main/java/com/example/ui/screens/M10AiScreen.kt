package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.domain.model.AiCommandProposal
import com.example.domain.model.AiMessage
import com.example.domain.model.AiRole
import com.example.domain.model.PairedDevice
import com.example.ui.components.M10AmbientBackground
import com.example.ui.components.M10GlassCard
import com.example.ui.components.M10ScreenTopBar
import com.example.ui.theme.M10Amber
import com.example.ui.theme.M10Crimson
import com.example.ui.theme.M10Cyan
import com.example.ui.theme.M10DeepNavy
import com.example.ui.theme.M10Emerald
import com.example.ui.theme.M10Obsidian
import com.example.ui.theme.M10SurfaceBorder
import com.example.ui.theme.M10SurfaceElevated
import com.example.ui.theme.M10TextPrimary
import com.example.ui.theme.M10TextSecondary
import com.example.ui.viewmodel.AiUiState
import java.util.Locale

@Composable
fun M10AiScreen(
    providerName: String,
    messages: List<AiMessage>,
    aiState: AiUiState,
    quickSuggestions: List<String>,
    devices: List<PairedDevice>,
    activeTargetDevice: PairedDevice?,
    voiceOutputEnabled: Boolean,
    lastSpokenText: String?,
    onSelectTargetDevice: (String) -> Unit,
    onToggleVoiceOutput: (Boolean) -> Unit,
    onSendPrompt: (String) -> Unit,
    onConfirmProposal: (String, AiCommandProposal) -> Unit,
    onDeclineProposal: (String) -> Unit,
    onClearSpokenCue: () -> Unit,
    onDismissError: () -> Unit,
    onClearHistory: () -> Unit
) {
    val context = LocalContext.current
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.language = Locale.getDefault()
                ttsReady = true
            }
        }
        engine
    }

    DisposableEffect(Unit) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    LaunchedEffect(lastSpokenText, voiceOutputEnabled, ttsReady) {
        if (!lastSpokenText.isNullOrBlank() && voiceOutputEnabled && ttsReady) {
            tts.speak(lastSpokenText, TextToSpeech.QUEUE_FLUSH, null, "m10_ai_reply")
            onClearSpokenCue()
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                inputText = spoken
                onSendPrompt(spoken)
                inputText = ""
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak a command for M10")
            }
            runCatching { speechLauncher.launch(intent) }
        }
    }

    LaunchedEffect(messages.size, aiState) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    M10AmbientBackground(modifier = Modifier.testTag("m10_ai_screen")) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            M10ScreenTopBar(
                title = "M10 AI",
                subtitle = providerName,
                trailing = {
                    Row {
                        IconButton(
                            onClick = { onToggleVoiceOutput(!voiceOutputEnabled) },
                            modifier = Modifier.testTag("ai_voice_output_toggle")
                        ) {
                            Icon(
                                imageVector = if (voiceOutputEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                                contentDescription = "Toggle voice output",
                                tint = if (voiceOutputEnabled) M10Cyan else M10TextSecondary
                            )
                        }
                        IconButton(
                            onClick = onClearHistory,
                            modifier = Modifier.testTag("ai_clear_history_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = "Clear AI history",
                                tint = M10TextSecondary
                            )
                        }
                    }
                }
            )

            // Device-Aware Context Switcher
            LazyRow(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = activeTargetDevice == null,
                        onClick = {},
                        label = { Text("Android Local") }
                    )
                }
                items(devices, key = { it.id }) { dev ->
                    FilterChip(
                        selected = dev.id == activeTargetDevice?.id,
                        onClick = { onSelectTargetDevice(dev.id) },
                        label = { Text("${dev.displayName} (${dev.platform.name})") }
                    )
                }
            }

            // Messages List
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 840.dp)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        M10GlassCard(highlighted = true) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = M10Cyan
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "M10 AI Orchestrator Ready",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = M10TextPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Ask about Android or Windows status, request multi-device commands with confirmation, or tap a suggestion below.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = M10TextSecondary
                            )
                        }
                    }
                }

                items(messages, key = { it.id }) { msg ->
                    AiMessageBubble(
                        message = msg,
                        onConfirm = { proposal -> onConfirmProposal(msg.id, proposal) },
                        onDecline = { onDeclineProposal(msg.id) }
                    )
                }

                when (aiState) {
                    is AiUiState.Thinking -> {
                        item {
                            M10GlassCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = M10Cyan,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "M10 AI is analyzing device context...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = M10TextSecondary
                                    )
                                }
                            }
                        }
                    }
                    is AiUiState.Streaming -> {
                        item {
                            M10GlassCard(highlighted = true) {
                                Text(
                                    text = "M10 AI • STREAMING",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = M10Cyan
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = aiState.partialText,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = M10TextPrimary
                                )
                            }
                        }
                    }
                    is AiUiState.Error -> {
                        item {
                            M10GlassCard {
                                Text(
                                    text = "AI Service Error",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = M10Crimson
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = aiState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = M10TextSecondary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(onClick = onDismissError) {
                                    Text("Dismiss", color = M10Cyan)
                                }
                            }
                        }
                    }
                    AiUiState.Idle -> Unit
                }
            }

            // Command Suggestions
            LazyRow(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(quickSuggestions) { suggestion ->
                    SuggestionChip(
                        onClick = { onSendPrompt(suggestion) },
                        label = {
                            Text(
                                text = suggestion,
                                maxLines = 1
                            )
                        }
                    )
                }
            }

            // Input Composer
            Row(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(
                                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                )
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to M10 AI")
                            }
                            runCatching { speechLauncher.launch(intent) }
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    modifier = Modifier.testTag("ai_voice_input_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = "Voice input",
                        tint = M10Cyan
                    )
                }
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            text = activeTargetDevice?.let { "Command ${it.displayName} or ask M10..." }
                                ?: "Ask M10 AI...",
                            color = M10TextSecondary
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_prompt_input"),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = M10Cyan,
                        unfocusedBorderColor = M10SurfaceBorder,
                        focusedTextColor = M10TextPrimary,
                        unfocusedTextColor = M10TextPrimary,
                        focusedContainerColor = M10DeepNavy,
                        unfocusedContainerColor = M10DeepNavy
                    )
                )
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(
                    onClick = {
                        if (inputText.isNotBlank()) {
                            onSendPrompt(inputText)
                            inputText = ""
                        }
                    },
                    modifier = Modifier.testTag("ai_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send prompt",
                        tint = M10Cyan
                    )
                }
            }
        }
    }
}

@Composable
private fun AiMessageBubble(
    message: AiMessage,
    onConfirm: (AiCommandProposal) -> Unit,
    onDecline: () -> Unit
) {
    val isUser = message.role == AiRole.USER
    val isSystem = message.role == AiRole.SYSTEM

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    when {
                        isUser -> M10Cyan.copy(alpha = 0.16f)
                        isSystem -> M10SurfaceElevated
                        else -> M10DeepNavy.copy(alpha = 0.92f)
                    }
                )
                .padding(14.dp)
        ) {
            Column {
                Text(
                    text = when (message.role) {
                        AiRole.USER -> "YOU"
                        AiRole.SYSTEM -> "EXECUTION LOG"
                        AiRole.ASSISTANT -> "M10 AI • ${message.targetScope.name}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = when (message.role) {
                        AiRole.USER -> M10Cyan
                        AiRole.SYSTEM -> M10Emerald
                        AiRole.ASSISTANT -> M10Amber
                    }
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = M10TextPrimary
                )

                val proposal = message.proposal
                if (proposal != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    M10GlassCard(highlighted = true) {
                        Text(
                            text = "PROPOSED ACTION • ${proposal.targetDeviceName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = M10Cyan
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = proposal.humanSummary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = M10TextPrimary
                        )
                        Text(
                            text = "Command: ${proposal.command}",
                            style = MaterialTheme.typography.labelMedium,
                            color = M10TextSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        when (message.proposalExecuted) {
                            true -> Text("Confirmed & Executed", style = MaterialTheme.typography.labelLarge, color = M10Emerald)
                            false -> Text("Cancelled / Blocked", style = MaterialTheme.typography.labelLarge, color = M10Crimson)
                            null -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = onDecline,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("decline_ai_command_button"),
                                    border = BorderStroke(1.dp, M10Crimson.copy(alpha = 0.6f))
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = null, tint = M10Crimson, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Cancel", color = M10Crimson)
                                }
                                Button(
                                    onClick = { onConfirm(proposal) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("confirm_ai_command_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = M10Cyan,
                                        contentColor = M10Obsidian
                                    )
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Execute")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
