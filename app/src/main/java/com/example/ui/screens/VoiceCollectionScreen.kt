package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.ExactTtsController
import com.example.audio.InstalledTtsVoiceInfo
import com.example.audio.InstalledVoiceInspector
import com.example.audio.PresetAvailabilityInfo
import com.example.audio.TtsPlaybackState
import com.example.audio.TtsStatus
import com.example.audio.VoiceGenderHint
import com.example.audio.VoiceStylePreset
import com.example.data.AppPreferences
import com.example.data.ChatPersonality
import com.example.data.SupportedLanguages
import com.example.ui.components.NeonGlassCard
import com.example.ui.components.SpeakingEqualizerBars
import com.example.ui.theme.LocalFaruColors
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonViolet
import kotlin.math.roundToInt

@Composable
fun VoiceCollectionScreen(
    preferences: AppPreferences,
    voiceEnabled: Boolean,
    onBack: () -> Unit,
    onSelectVoiceProfile: (styleId: String, engineVoiceName: String) -> Unit,
    onToggleVoice: (Boolean) -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onSpeechPitchChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSetLanguage: (String) -> Unit,
    onResetDefaultVoice: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalFaruColors.current
    val languageState = rememberUpdatedState(preferences.preferredLanguage)
    val selectedPreset = remember(preferences.selectedVoiceStyleId) {
        VoiceStylePreset.fromId(preferences.selectedVoiceStyleId)
    }

    var playbackState by remember { mutableStateOf(TtsPlaybackState()) }
    var showSettingsPanel by remember { mutableStateOf(true) }

    val ttsController = remember(context) {
        ExactTtsController(
            context = context,
            defaultPreferredLanguage = { languageState.value },
            onStateChanged = { playbackState = it }
        )
    }

    DisposableEffect(ttsController) {
        onDispose {
            ttsController.release()
        }
    }

    LaunchedEffect(
        preferences.ttsSpeechRate,
        preferences.ttsSpeechPitch,
        preferences.ttsVolume,
        selectedPreset,
        preferences.selectedEngineVoiceName
    ) {
        ttsController.updateSettings(
            speed = preferences.ttsSpeechRate,
            volume = preferences.ttsVolume,
            personality = ChatPersonality.FRIENDLY,
            pitch = preferences.ttsSpeechPitch,
            voiceStyle = selectedPreset,
            engineVoiceName = preferences.selectedEngineVoiceName
        )
    }

    val isSpeaking = playbackState.status == TtsStatus.SPEAKING
    val activePreviewId = playbackState.activeMessageId

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.navBarBg.copy(alpha = 0.94f))
                .padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    ttsController.stop()
                    onBack()
                },
                modifier = Modifier.testTag("voice_collection_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Voice Collection",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Natural female style presets & device TTS",
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonPink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isSpeaking) {
                IconButton(
                    onClick = { ttsController.stop() },
                    modifier = Modifier.testTag("voice_collection_stop_all_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Stop,
                        contentDescription = "Stop preview",
                        tint = NeonCyan
                    )
                }
            }
            IconButton(
                onClick = {
                    val refreshed = ttsController.refreshInstalledVoices()
                    Toast.makeText(
                        context,
                        "Loaded ${refreshed.size} installed TTS voices",
                        Toast.LENGTH_SHORT
                    ).show()
                },
                modifier = Modifier.testTag("voice_collection_refresh_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Refresh installed voices",
                    tint = NeonPurple
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Active Voice Summary Card
            item(key = "active_summary") {
                NeonGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    borderColors = listOf(NeonPink, NeonPurple, NeonCyan)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(NeonViolet, NeonPurple, NeonPink))),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(selectedPreset.emoji, fontSize = 22.sp)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ACTIVE VOICE",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp
                                    ),
                                    color = NeonCyan
                                )
                                Text(
                                    text = selectedPreset.displayName,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(selectedPreset.styleDescription)
                                        if (preferences.selectedEngineVoiceName.isNotBlank()) {
                                            append(" • Custom engine voice")
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isSpeaking) {
                                SpeakingEqualizerBars(barColor = NeonCyan)
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (voiceEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                                    contentDescription = null,
                                    tint = if (voiceEnabled) NeonPink else colors.textMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = if (voiceEnabled) "Auto-Speak Chat Replies: ON" else "Auto-Speak Chat Replies: OFF",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Speaks the exact displayed chat text",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textMuted
                                    )
                                }
                            }
                            Switch(
                                checked = voiceEnabled,
                                onCheckedChange = {
                                    if (!it) ttsController.stop()
                                    onToggleVoice(it)
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = NeonPink
                                ),
                                modifier = Modifier.testTag("voice_collection_enable_switch")
                            )
                        }

                        if (!playbackState.warningMessage.isNullOrBlank()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.16f))
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.error.copy(alpha = 0.45f),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.WarningAmber,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = playbackState.warningMessage.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Collapsible Voice Settings Card
            item(key = "voice_settings_panel") {
                NeonGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable { showSettingsPanel = !showSettingsPanel },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Tune, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Voice Settings & Tuning",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (showSettingsPanel) "Hide" else "Show",
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonPink
                            )
                        }

                        AnimatedVisibility(
                            visible = showSettingsPanel,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                // Speed
                                VoiceSliderRow(
                                    label = "Speaking Speed",
                                    valueText = "${"%.2f".format(preferences.ttsSpeechRate)}x",
                                    value = preferences.ttsSpeechRate,
                                    valueRange = 0.6f..1.8f,
                                    accentColor = NeonPink,
                                    testTag = "voice_collection_speed_slider",
                                    onValueChange = onSpeechRateChange
                                )

                                // Pitch
                                VoiceSliderRow(
                                    label = "Speech Pitch",
                                    valueText = "${"%.2f".format(preferences.ttsSpeechPitch)}x",
                                    value = preferences.ttsSpeechPitch,
                                    valueRange = 0.7f..1.35f,
                                    accentColor = NeonPurple,
                                    testTag = "voice_collection_pitch_slider",
                                    onValueChange = onSpeechPitchChange
                                )

                                // Volume
                                VoiceSliderRow(
                                    label = "Voice Volume",
                                    valueText = "${(preferences.ttsVolume * 100).roundToInt()}%",
                                    value = preferences.ttsVolume,
                                    valueRange = 0f..1f,
                                    accentColor = NeonCyan,
                                    testTag = "voice_collection_volume_slider",
                                    onValueChange = onVolumeChange
                                )

                                // Language selection
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Preferred Language",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        SupportedLanguages.forEach { lang ->
                                            val isSelected = preferences.preferredLanguage == lang
                                            Box(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clip(RoundedCornerShape(50))
                                                    .background(
                                                        if (isSelected) NeonPink.copy(alpha = 0.25f)
                                                        else colors.assistantBubble
                                                    )
                                                    .border(
                                                        1.dp,
                                                        if (isSelected) NeonPink else NeonPurple.copy(alpha = 0.45f),
                                                        RoundedCornerShape(50)
                                                    )
                                                    .clickable { onSetLanguage(lang) }
                                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                                                    .testTag("voice_lang_chip_${lang.take(3).lowercase()}"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = lang,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                    ),
                                                    color = if (isSelected) NeonPink else Color.White,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }

                                OutlinedButton(
                                    onClick = {
                                        ttsController.stop()
                                        onResetDefaultVoice()
                                        Toast.makeText(context, "Default voice restored", Toast.LENGTH_SHORT).show()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("voice_collection_reset_button")
                                ) {
                                    Icon(Icons.Filled.RestartAlt, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Reset to Default Voice", color = NeonCyan, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }

            // Honest metadata disclaimer banner
            item(key = "metadata_note") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(NeonPurple.copy(alpha = 0.14f))
                        .border(1.dp, NeonPurple.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Voices are powered by your device's real Text-to-Speech engine. Each style tunes pitch, pace, and matching installed locale voices. Gender and bn-BD badges only claim confirmation when reported by device TTS metadata.",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
                    )
                }
            }

            // Section Title: 10 Female Style Presets
            item(key = "preset_section_header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = NeonPink, modifier = Modifier.size(20.dp))
                    Text(
                        text = "Female Voice Styles (${VoiceStylePreset.entries.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            // 10 Preset Cards
            items(VoiceStylePreset.entries, key = { "preset_${it.id}" }) { preset ->
                val availability = remember(playbackState.installedVoices, preferences.selectedEngineVoiceName, preset) {
                    InstalledVoiceInspector.evaluatePreset(
                        preset = preset,
                        installed = playbackState.installedVoices,
                        preferredEngineVoiceName = if (preset == selectedPreset) preferences.selectedEngineVoiceName else null
                    )
                }
                val isSelected = selectedPreset == preset && preferences.selectedEngineVoiceName.isBlank()
                val isThisPreviewPlaying = isSpeaking && activePreviewId == "preview_preset_${preset.id}"

                VoicePresetCard(
                    preset = preset,
                    availability = availability,
                    isSelected = isSelected,
                    isPlaying = isThisPreviewPlaying,
                    onPlayStop = {
                        if (isThisPreviewPlaying) {
                            ttsController.stop()
                        } else if (!availability.isPlayable && playbackState.isReady && playbackState.installedVoices.isNotEmpty()) {
                            Toast.makeText(
                                context,
                                availability.detailNote ?: "${preset.displayName} is unavailable on this device.",
                                Toast.LENGTH_LONG
                            ).show()
                        } else {
                            ttsController.previewVoice(
                                preset = preset,
                                engineVoiceName = availability.matchedVoiceName,
                                previewText = preset.previewSample
                            )
                        }
                    },
                    onSelect = {
                        if (!availability.isPlayable && playbackState.isReady && playbackState.installedVoices.isNotEmpty()) {
                            Toast.makeText(
                                context,
                                availability.detailNote ?: "This voice pack isn't installed on your device.",
                                Toast.LENGTH_LONG
                            ).show()
                        } else {
                            onSelectVoiceProfile(preset.id, "")
                            Toast.makeText(context, "Selected ${preset.displayName}", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }

            // Installed Device Voices Section
            item(key = "device_voices_header") {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    Text(
                        text = "Installed Device Voices (${playbackState.installedVoices.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Pick an exact voice installed on your phone for maximum control",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
                    )
                }
            }

            if (playbackState.installedVoices.isEmpty()) {
                item(key = "no_device_voices") {
                    NeonGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = if (playbackState.isReady) {
                                "No individual voice entries were exposed by your device's TTS engine. Style presets above will still use your default system voice."
                            } else {
                                "Loading installed Text-to-Speech voices from your device..."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                items(playbackState.installedVoices, key = { "engine_${it.name}" }) { voice ->
                    val isSelectedEngine = preferences.selectedEngineVoiceName == voice.name
                    val isThisPlaying = isSpeaking && activePreviewId == "preview_engine_${voice.name}"
                    val previewText = remember(voice.localeTag) {
                        if (voice.localeTag.startsWith("bn", ignoreCase = true)) {
                            "হ্যালো! আমি ফারু এআই। কেমন আছো তুমি?"
                        } else {
                            "Hello Sayem! This is a preview of your installed device voice."
                        }
                    }
                    InstalledDeviceVoiceCard(
                        voice = voice,
                        isSelected = isSelectedEngine,
                        isPlaying = isThisPlaying,
                        onPlayStop = {
                            if (isThisPlaying) {
                                ttsController.stop()
                            } else {
                                val matchingPreset = if (voice.localeTag.startsWith("bn", ignoreCase = true)) {
                                    VoiceStylePreset.BANGLADESHI_FEMALE
                                } else {
                                    selectedPreset
                                }
                                ttsController.previewVoice(
                                    preset = matchingPreset,
                                    engineVoiceName = voice.name,
                                    previewText = previewText
                                )
                            }
                        },
                        onSelect = {
                            val matchingStyleId = if (voice.localeTag.startsWith("bn", ignoreCase = true)) {
                                VoiceStylePreset.BANGLADESHI_FEMALE.id
                            } else {
                                selectedPreset.id
                            }
                            onSelectVoiceProfile(matchingStyleId, voice.name)
                            Toast.makeText(context, "Selected ${voice.displayLabel}", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun VoiceSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accentColor: Color,
    testTag: String,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = accentColor
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = NeonPurple.copy(alpha = 0.35f)
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun VoicePresetCard(
    preset: VoiceStylePreset,
    availability: PresetAvailabilityInfo,
    isSelected: Boolean,
    isPlaying: Boolean,
    onPlayStop: () -> Unit,
    onSelect: () -> Unit
) {
    val colors = LocalFaruColors.current
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.015f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "preset_scale_${preset.id}"
    )
    val borderColors = when {
        isPlaying -> listOf(NeonCyan, NeonPink)
        isSelected -> listOf(NeonPink, NeonCyan)
        !availability.isPlayable -> listOf(Color(0xFF5D466E), Color(0xFF42314F))
        else -> listOf(NeonPurple.copy(alpha = 0.7f), NeonPink.copy(alpha = 0.5f))
    }

    NeonGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale),
        shape = RoundedCornerShape(20.dp),
        borderColors = borderColors
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSelected) Brush.linearGradient(listOf(NeonPink, NeonPurple))
                            else Brush.linearGradient(listOf(Color(0xFF3A1A5E), Color(0xFF281242)))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(preset.emoji, fontSize = 20.sp)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Selected voice",
                                tint = NeonCyan,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = preset.styleDescription,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(text = preset.languageLabel, accent = NeonPurple)
                        StatusPill(
                            text = availability.badgeText,
                            accent = when {
                                !availability.isPlayable -> MaterialTheme.colorScheme.error
                                availability.isExactLocaleAvailable -> NeonCyan
                                else -> NeonPink
                            }
                        )
                    }
                }
                if (isPlaying) {
                    Spacer(modifier = Modifier.width(6.dp))
                    SpeakingEqualizerBars(barColor = NeonCyan)
                }
            }

            if (!availability.detailNote.isNullOrBlank()) {
                Text(
                    text = availability.detailNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (availability.isPlayable) colors.textDim else MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onPlayStop,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("voice_preview_${preset.id}")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Stop preview" else "Play preview",
                        tint = if (isPlaying) NeonCyan else NeonPink,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isPlaying) "Stop" else "Play Preview",
                        color = if (isPlaying) NeonCyan else Color.White,
                        maxLines = 1,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Button(
                    onClick = onSelect,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelected) NeonCyan.copy(alpha = 0.24f) else NeonPink,
                        contentColor = if (isSelected) NeonCyan else Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("voice_select_${preset.id}")
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = if (isSelected) "Selected" else "Select Voice",
                        maxLines = 1,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun InstalledDeviceVoiceCard(
    voice: InstalledTtsVoiceInfo,
    isSelected: Boolean,
    isPlaying: Boolean,
    onPlayStop: () -> Unit,
    onSelect: () -> Unit
) {
    val colors = LocalFaruColors.current
    NeonGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        borderColors = when {
            isPlaying -> listOf(NeonCyan, NeonPink)
            isSelected -> listOf(NeonPink, NeonCyan)
            else -> listOf(NeonPurple.copy(alpha = 0.45f), NeonPurple.copy(alpha = 0.3f))
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = voice.displayLabel,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${voice.localeTag} • ${voice.genderHint.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = when (voice.genderHint) {
                            VoiceGenderHint.CONFIRMED_FEMALE -> NeonPink
                            VoiceGenderHint.CONFIRMED_MALE -> NeonCyan
                            VoiceGenderHint.UNSPECIFIED -> colors.textMuted
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusPill(
                    text = if (voice.isOffline) "Offline" else "Network",
                    accent = if (voice.isOffline) NeonCyan else NeonPurple
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onPlayStop,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("engine_preview_${voice.name}")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = if (isPlaying) NeonCyan else NeonPink,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isPlaying) "Stop" else "Preview",
                        color = if (isPlaying) NeonCyan else Color.White,
                        maxLines = 1
                    )
                }
                Button(
                    onClick = onSelect,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelected) NeonCyan.copy(alpha = 0.24f) else NeonPurple,
                        contentColor = if (isSelected) NeonCyan else Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("engine_select_${voice.name}")
                ) {
                    Text(
                        text = if (isSelected) "Selected" else "Use Voice",
                        maxLines = 1,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusPill(text: String, accent: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(accent.copy(alpha = 0.16f))
            .border(0.8.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
