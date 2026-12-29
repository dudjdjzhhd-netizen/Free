package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.TtsPlaybackState
import com.example.audio.TtsStatus
import com.example.audio.voiceProfile
import com.example.data.ChatPersonality
import com.example.ui.theme.LocalFaruColors
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import kotlin.math.roundToInt

@Composable
fun VoicePlaybackControlBar(
    playbackState: TtsPlaybackState,
    personality: ChatPersonality,
    speechRate: Float,
    volume: Float,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onReplay: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalFaruColors.current
    val isSpeaking = playbackState.status == TtsStatus.SPEAKING
    val isPaused = playbackState.status == TtsStatus.PAUSED
    val voiceProfile = personality.voiceProfile()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF210E3A))
            .border(width = 0.5.dp, color = NeonCyan.copy(alpha = 0.35f))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSpeaking) {
                SpeakingEqualizerBars(barColor = NeonCyan)
            } else {
                Icon(Icons.Filled.Pause, null, tint = NeonPink, modifier = Modifier.size(16.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = buildString {
                        append(if (isSpeaking) "Speaking exact reply" else "Voice paused")
                        if (playbackState.activeLocaleLabel.isNotBlank()) {
                            append(" • ${playbackState.activeLocaleLabel}")
                        }
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isSpeaking) NeonCyan else NeonPink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${voiceProfile.styleLabel} • ${"%.1f".format(speechRate)}x • ${(volume * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = if (isPaused) onResume else onPause,
                modifier = Modifier.testTag("tts_pause_resume_button")
            ) {
                Icon(
                    imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                    contentDescription = if (isPaused) "Resume voice" else "Pause voice",
                    tint = Color.White
                )
            }

            IconButton(
                onClick = onReplay,
                modifier = Modifier.testTag("tts_replay_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Replay,
                    contentDescription = "Replay voice",
                    tint = NeonPink
                )
            }

            IconButton(
                onClick = onStop,
                modifier = Modifier.testTag("tts_stop_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Stop,
                    contentDescription = "Stop voice",
                    tint = NeonCyan
                )
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("tts_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Tune,
                    contentDescription = "Voice speed and volume",
                    tint = colors.textMuted
                )
            }
        }

        if (!playbackState.warningMessage.isNullOrBlank()) {
            Text(
                text = playbackState.warningMessage,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp)
            )
        }
    }
}

@Composable
fun VoiceSettingsDialog(
    personality: ChatPersonality,
    speechRate: Float,
    volume: Float,
    onSpeechRateChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onDismiss: () -> Unit,
    speechPitch: Float = 1.0f,
    voiceStyleName: String = "",
    onSpeechPitchChange: ((Float) -> Unit)? = null,
    onBrowseVoiceCollection: (() -> Unit)? = null
) {
    val colors = LocalFaruColors.current
    val voiceProfile = personality.voiceProfile()
    val speedPresets = listOf(0.8f, 1.0f, 1.2f, 1.5f)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardBg,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.VolumeUp, null, tint = NeonPink)
                Text(
                    text = "Voice Sync Settings",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF281242))
                        .border(1.dp, NeonPurple.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = buildString {
                            if (voiceStyleName.isNotBlank()) {
                                append("Voice: $voiceStyleName\n")
                            }
                            append("${personality.emoji} ${personality.displayName} tone: ${voiceProfile.styleLabel}. Spoken words always match the displayed message exactly.")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White
                    )
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Speaking Speed",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "${"%.2f".format(speechRate)}x",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = NeonPink
                        )
                    }
                    Slider(
                        value = speechRate,
                        onValueChange = onSpeechRateChange,
                        valueRange = 0.6f..1.8f,
                        colors = SliderDefaults.colors(
                            thumbColor = NeonPink,
                            activeTrackColor = NeonPink,
                            inactiveTrackColor = NeonPurple.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.testTag("tts_speed_slider")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        speedPresets.forEach { preset ->
                            val selected = kotlin.math.abs(speechRate - preset) < 0.05f
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) NeonPink.copy(alpha = 0.25f) else colors.assistantBubble)
                                    .border(
                                        1.dp,
                                        if (selected) NeonPink else NeonPurple.copy(alpha = 0.4f),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable { onSpeechRateChange(preset) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${preset}x",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = if (selected) NeonPink else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Voice Volume",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "${(volume * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = NeonCyan
                        )
                    }
                    Slider(
                        value = volume,
                        onValueChange = onVolumeChange,
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = NeonCyan,
                            activeTrackColor = NeonCyan,
                            inactiveTrackColor = NeonPurple.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.testTag("tts_volume_slider")
                    )
                }

                if (onSpeechPitchChange != null) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Speech Pitch",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "${"%.2f".format(speechPitch)}x",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = NeonPurple
                            )
                        }
                        Slider(
                            value = speechPitch,
                            onValueChange = onSpeechPitchChange,
                            valueRange = 0.7f..1.35f,
                            colors = SliderDefaults.colors(
                                thumbColor = NeonPurple,
                                activeTrackColor = NeonPurple,
                                inactiveTrackColor = NeonPurple.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier.testTag("tts_pitch_slider")
                        )
                    }
                }

                if (onBrowseVoiceCollection != null) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onBrowseVoiceCollection()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("tts_open_voice_collection_button")
                    ) {
                        Icon(Icons.Filled.RecordVoiceOver, null, tint = NeonPink, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Browse Voice Collection", color = NeonPink, fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Bangla, English, and mixed Bangla-English responses automatically switch voice language when installed on your device.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textDim
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonPink,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("tts_settings_done_button")
            ) {
                Text("Done")
            }
        }
    )
}
