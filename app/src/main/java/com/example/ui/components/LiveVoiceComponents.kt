package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.FeaturedLiveVoicePresets
import com.example.audio.InstalledTtsVoiceInfo
import com.example.audio.InstalledVoiceInspector
import com.example.audio.LiveVoiceLanguage
import com.example.audio.LiveVoiceState
import com.example.audio.VoiceStylePreset
import com.example.ui.theme.LocalFaruColors
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonViolet
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun LiveVoiceStatusStrip(
    state: LiveVoiceState,
    isMicMuted: Boolean,
    selectedLanguage: LiveVoiceLanguage,
    onCycleLanguage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val stateAccent = when (state) {
        LiveVoiceState.LISTENING -> NeonPink
        LiveVoiceState.PROCESSING -> NeonViolet
        LiveVoiceState.SPEAKING -> NeonCyan
        LiveVoiceState.STOPPED -> Color(0xFFFF6B8B)
        LiveVoiceState.IDLE -> NeonPurple
    }

    val micLabel = when {
        isMicMuted -> "Mic Muted"
        state == LiveVoiceState.LISTENING -> "Mic Live"
        state == LiveVoiceState.SPEAKING -> "Mic Paused"
        state == LiveVoiceState.PROCESSING -> "Mic Waiting"
        else -> "Mic Off"
    }
    val micColor = when {
        isMicMuted -> Color(0xFFFFB74D)
        state == LiveVoiceState.LISTENING -> NeonCyan
        else -> Color.White.copy(alpha = 0.7f)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Explicit state machine pill
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(stateAccent.copy(alpha = 0.18f))
                .border(1.dp, stateAccent.copy(alpha = 0.65f), RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .testTag("live_voice_state_badge"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(stateAccent)
            )
            Text(
                text = state.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp
                ),
                color = stateAccent
            )
        }

        // Mic status badge
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.08f))
                .border(1.dp, micColor.copy(alpha = 0.45f), RoundedCornerShape(50))
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .testTag("live_voice_mic_status"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (isMicMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                contentDescription = null,
                tint = micColor,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = micLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = micColor
            )
        }

        // Quick BN / EN / UK language toggle chip
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(50))
                .background(NeonPurple.copy(alpha = 0.25f))
                .border(1.dp, NeonPink.copy(alpha = 0.55f), RoundedCornerShape(50))
                .clickable(onClick = onCycleLanguage)
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .testTag("live_voice_language_chip"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = selectedLanguage.shortCode,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }
    }
}

@Composable
fun LiveVoiceWaveform(
    state: LiveVoiceState,
    audioLevel: Float,
    modifier: Modifier = Modifier
) {
    val smoothedLevel by animateFloatAsState(
        targetValue = audioLevel.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 90),
        label = "waveform_level"
    )
    val phaseTransition = rememberInfiniteTransition(label = "waveform_phase")
    val phase by phaseTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (state) {
                    LiveVoiceState.SPEAKING -> 1100
                    LiveVoiceState.PROCESSING -> 1400
                    LiveVoiceState.LISTENING -> 900
                    else -> 2800
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    val startColor = when (state) {
        LiveVoiceState.SPEAKING -> NeonCyan
        LiveVoiceState.PROCESSING -> NeonViolet
        LiveVoiceState.STOPPED -> Color(0xFFFF5C8A)
        else -> NeonPurple
    }
    val endColor = when (state) {
        LiveVoiceState.SPEAKING -> NeonPurple
        LiveVoiceState.LISTENING -> NeonPink
        LiveVoiceState.PROCESSING -> NeonPink
        LiveVoiceState.STOPPED -> NeonPurple.copy(alpha = 0.55f)
        else -> NeonPink.copy(alpha = 0.6f)
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
    ) {
        val barCount = 29
        val spacing = size.width / (barCount * 1.45f)
        val barWidth = (size.width - spacing * (barCount - 1)) / barCount
        val centerY = size.height / 2f
        val maxBarHeight = size.height * 0.9f
        val brush = Brush.horizontalGradient(listOf(startColor, endColor, startColor))

        for (i in 0 until barCount) {
            val normalizedPos = (i - barCount / 2f) / (barCount / 2f)
            val envelope = (1f - normalizedPos * normalizedPos * 0.72f).coerceIn(0.22f, 1f)
            val wave = abs(sin(phase + i * 0.42f))
            val amplitudeFraction = when (state) {
                LiveVoiceState.LISTENING -> {
                    val liveBoost = 0.2f + smoothedLevel * 0.8f
                    (0.14f + wave * 0.72f * liveBoost) * envelope
                }
                LiveVoiceState.SPEAKING -> {
                    val secondary = abs(sin(phase * 1.7f - i * 0.28f))
                    (0.18f + (wave * 0.5f + secondary * 0.36f)) * envelope
                }
                LiveVoiceState.PROCESSING -> {
                    (0.18f + wave * 0.34f) * envelope
                }
                LiveVoiceState.IDLE, LiveVoiceState.STOPPED -> {
                    0.12f + 0.06f * envelope
                }
            }.coerceIn(0.1f, 0.98f)

            val barH = maxBarHeight * amplitudeFraction
            val x = i * (barWidth + spacing)
            drawRoundRect(
                brush = brush,
                topLeft = Offset(x, centerY - barH / 2f),
                size = Size(barWidth.coerceAtLeast(2.dp.toPx()), barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveVoicePickerSheet(
    selectedPreset: VoiceStylePreset,
    selectedEngineVoiceName: String,
    installedVoices: List<InstalledTtsVoiceInfo>,
    speechRate: Float,
    activePreviewPresetId: String?,
    onPreviewPreset: (VoiceStylePreset, String?) -> Unit,
    onStopPreview: () -> Unit,
    onSelectPreset: (VoiceStylePreset) -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onOpenFullCollection: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalFaruColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val speedChips = listOf(0.8f, 1.0f, 1.2f, 1.5f)

    ModalBottomSheet(
        onDismissRequest = {
            onStopPreview()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = colors.cardBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = NeonPink)
                Column {
                    Text(
                        text = "Live Voice & Speed",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = "Preview & select natural conversational female styles",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
                    )
                }
            }

            // Speaking Speed Control
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.05f))
                    .border(1.dp, NeonPurple.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Speaking Speed",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                    Text(
                        text = "${"%.2f".format(speechRate)}x",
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
                    modifier = Modifier.testTag("live_voice_speed_slider")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    speedChips.forEach { presetSpeed ->
                        val active = abs(speechRate - presetSpeed) < 0.05f
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) NeonPink.copy(alpha = 0.25f) else colors.assistantBubble)
                                .border(
                                    1.dp,
                                    if (active) NeonPink else NeonPurple.copy(alpha = 0.35f),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { onSpeechRateChange(presetSpeed) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${presetSpeed}x",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (active) NeonPink else Color.White
                            )
                        }
                    }
                }
            }

            // 6 Featured Conversational Female Voices
            FeaturedLiveVoicePresets.forEach { preset ->
                val availability = remember(installedVoices, selectedEngineVoiceName, preset) {
                    InstalledVoiceInspector.evaluatePreset(
                        preset = preset,
                        installed = installedVoices,
                        preferredEngineVoiceName = if (preset == selectedPreset) selectedEngineVoiceName else null
                    )
                }
                val isSelected = selectedPreset == preset && selectedEngineVoiceName.isBlank()
                val isPreviewing = activePreviewPresetId == preset.id

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (isSelected) NeonPurple.copy(alpha = 0.26f)
                            else Color.White.copy(alpha = 0.04f)
                        )
                        .border(
                            1.dp,
                            when {
                                isPreviewing -> NeonCyan
                                isSelected -> NeonPink
                                else -> NeonPurple.copy(alpha = 0.35f)
                            },
                            RoundedCornerShape(16.dp)
                        )
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(preset.emoji, fontSize = 22.sp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = preset.displayName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (isSelected) {
                                Icon(Icons.Filled.CheckCircle, null, tint = NeonCyan, modifier = Modifier.size(15.dp))
                            }
                        }
                        Text(
                            text = "${preset.styleDescription} • ${availability.badgeText}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (availability.isPlayable) colors.textMuted else MaterialTheme.colorScheme.error,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Preview button (48.dp target)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable {
                                if (isPreviewing) onStopPreview()
                                else onPreviewPreset(preset, availability.matchedVoiceName)
                            }
                            .testTag("live_voice_preview_${preset.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isPreviewing) NeonCyan.copy(alpha = 0.25f)
                                    else NeonPink.copy(alpha = 0.18f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPreviewing) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                contentDescription = if (isPreviewing) "Stop preview" else "Preview ${preset.displayName}",
                                tint = if (isPreviewing) NeonCyan else NeonPink,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Button(
                        onClick = { onSelectPreset(preset) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSelected) NeonCyan.copy(alpha = 0.22f) else NeonPink,
                            contentColor = if (isSelected) NeonCyan else Color.White
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("live_voice_select_${preset.id}")
                    ) {
                        Text(
                            text = if (isSelected) "Active" else "Use",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    onStopPreview()
                    onDismiss()
                    onOpenFullCollection()
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("live_voice_open_full_collection")
            ) {
                Icon(Icons.Filled.RecordVoiceOver, null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Browse All 10 Voices & Device TTS", color = NeonCyan, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
