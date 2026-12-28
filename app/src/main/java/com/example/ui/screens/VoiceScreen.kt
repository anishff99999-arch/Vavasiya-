package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.AppSettings
import com.example.data.local.AssistantEmotion
import com.example.data.local.AvatarStyle
import com.example.system.PermissionManager
import com.example.ui.components.AudioWaveformBars
import com.example.ui.components.BhavishyaPresence
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AuroraTeal
import com.example.ui.theme.CosmicViolet
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LocalBhavishyaColors
import com.example.voice.VoiceState

@Composable
fun VoiceScreen(
    settings: AppSettings,
    voiceState: VoiceState,
    emotion: AssistantEmotion,
    amplitude: Float,
    partialTranscript: String,
    lastReply: String,
    voiceError: String?,
    onStartListening: () -> Unit,
    onStopAll: () -> Unit,
    onReplayVoice: () -> Unit,
    onSwitchAvatarStyle: (AvatarStyle) -> Unit,
    onSetLanguage: (String) -> Unit,
    onSetRate: (Float) -> Unit,
    onSetPitch: (Float) -> Unit,
    onSetContinuous: (Boolean) -> Unit,
    onPermissionDenied: () -> Unit,
) {
    val context = LocalContext.current
    val ext = LocalBhavishyaColors.current

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onStartListening() else onPermissionDenied()
    }

    val statusText = when (voiceState) {
        VoiceState.LISTENING -> "Listening... Speak naturally"
        VoiceState.THINKING -> "Thinking with ${settings.activeProvider.displayName.substringBefore(" ")}..."
        VoiceState.SPEAKING -> "Speaking • Tap stop to interrupt"
        VoiceState.IDLE -> "Tap the mic for natural conversation"
    }
    val statusColor = when (voiceState) {
        VoiceState.LISTENING -> AuroraTeal
        VoiceState.THINKING -> CosmicViolet
        VoiceState.SPEAKING -> ElectricCyan
        VoiceState.IDLE -> ext.cyanGlow
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top bar with Avatar / Orb switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Live Voice",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    StatusPill(label = statusText.take(26), dotColor = statusColor)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = settings.avatarStyle == AvatarStyle.ANIME,
                        onClick = { onSwitchAvatarStyle(AvatarStyle.ANIME) },
                        label = { Text("Avatar") },
                        modifier = Modifier.testTag("voice_mode_anime"),
                    )
                    FilterChip(
                        selected = settings.avatarStyle == AvatarStyle.ORB,
                        onClick = { onSwitchAvatarStyle(AvatarStyle.ORB) },
                        label = { Text("3D Orb") },
                        modifier = Modifier.testTag("voice_mode_orb"),
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            // Large Interactive Animated Avatar / Nova Flow 3D Glowing Orb
            BhavishyaPresence(
                style = settings.avatarStyle,
                voiceState = voiceState,
                emotion = emotion,
                amplitude = amplitude,
                size = 248.dp,
            )

            Spacer(Modifier.height(14.dp))

            AudioWaveformBars(
                amplitude = amplitude,
                isActive = voiceState == VoiceState.LISTENING || voiceState == VoiceState.SPEAKING,
                color = statusColor,
                barCount = 9,
                modifier = Modifier.height(42.dp),
            )

            Spacer(Modifier.height(12.dp))

            // Live Transcript / AI Reply Card
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = statusColor.copy(alpha = 0.4f),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (voiceState == VoiceState.LISTENING) "YOU" else "BHAVISHYA AI • ${emotion.name}",
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                    )
                    IconButton(onClick = onReplayVoice) {
                        Icon(Icons.Rounded.VolumeUp, contentDescription = "Replay voice", tint = statusColor)
                    }
                }
                Text(
                    text = when {
                        voiceState == VoiceState.LISTENING && partialTranscript.isNotBlank() -> partialTranscript
                        !voiceError.isNullOrBlank() && voiceState == VoiceState.IDLE -> voiceError
                        else -> lastReply
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Start,
                )
            }

            Spacer(Modifier.height(20.dp))

            // Main Push-to-Talk / Interrupt Control
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                if (voiceState == VoiceState.SPEAKING || voiceState == VoiceState.LISTENING) {
                    Surface(
                        shape = CircleShape,
                        color = ext.danger.copy(alpha = 0.18f),
                        onClick = onStopAll,
                        modifier = Modifier.size(60.dp).testTag("voice_interrupt_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Stop, contentDescription = "Stop or interrupt", tint = ext.danger, modifier = Modifier.size(28.dp))
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(ElectricCyan, CosmicViolet)
                            )
                        )
                        .testTag("voice_primary_mic_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    IconButton(
                        onClick = {
                            if (voiceState == VoiceState.LISTENING || voiceState == VoiceState.SPEAKING) {
                                onStopAll()
                            } else if (PermissionManager.isGranted(context, Manifest.permission.RECORD_AUDIO)) {
                                onStartListening()
                            } else {
                                micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Icon(
                            imageVector = if (voiceState == VoiceState.LISTENING) Icons.Rounded.AutoAwesome else Icons.Rounded.Mic,
                            contentDescription = "Start voice conversation",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // Quick Bilingual & Voice Tuning Controls
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Voice & Language Controls", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("hi-IN" to "Hindi", "en-IN" to "English (IN)", "en-US" to "English (US)").forEach { (tag, label) ->
                        FilterChip(
                            selected = settings.languageTag == tag,
                            onClick = { onSetLanguage(tag) },
                            label = { Text(label) },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Continuous Conversation", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = settings.continuousVoiceMode, onCheckedChange = onSetContinuous)
                }
                Text("Speech Speed: ${"%.2f".format(settings.speechRate)}x", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(value = settings.speechRate, onValueChange = onSetRate, valueRange = 0.65f..1.6f)
                Text("Voice Pitch (Natural Female Feel): ${"%.2f".format(settings.speechPitch)}x", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(value = settings.speechPitch, onValueChange = onSetPitch, valueRange = 0.75f..1.45f)
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}
