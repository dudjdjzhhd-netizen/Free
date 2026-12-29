package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.audio.ExactTtsController
import com.example.audio.LiveSpeechController
import com.example.audio.LiveVoiceAudioFocusHelper
import com.example.audio.LiveVoiceLanguage
import com.example.audio.LiveVoiceState
import com.example.audio.TtsPlaybackState
import com.example.audio.TtsStatus
import com.example.audio.VoiceStylePreset
import com.example.data.ChatPersonality
import com.example.ui.VoiceTurn
import com.example.ui.VoiceUiState
import com.example.ui.components.FaruAvatar
import com.example.ui.components.LiveVoicePickerSheet
import com.example.ui.components.LiveVoiceStatusStrip
import com.example.ui.components.LiveVoiceWaveform
import com.example.ui.components.NeonBrandTitle
import com.example.ui.components.NeonGlassCard
import com.example.ui.components.TypingIndicator
import com.example.ui.theme.LocalFaruColors
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonViolet

private const val POST_TTS_ECHO_GUARD_MS = 400L
private const val BARGE_IN_DELAY_MS = 180L
private const val ERROR_RESUME_DELAY_MS = 1400L

private class LiveVoiceRefs {
    var speechController: LiveSpeechController? = null
    var ttsController: ExactTtsController? = null
    var audioFocusHelper: LiveVoiceAudioFocusHelper? = null
    var pendingResumeRunnable: Runnable? = null
    var awaitingReplySpeechFinish: Boolean = false
    var isTtsSpeaking: Boolean = false
}

@Composable
fun VoiceAssistantScreen(
    voiceUiState: VoiceUiState,
    voiceTurns: List<VoiceTurn>,
    lastReplyToSpeak: String?,
    autoSpeakEnabled: Boolean,
    preferredLanguage: String,
    onBack: () -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onVoiceInputRecognized: (String) -> Unit,
    onVoiceStateChange: (VoiceUiState) -> Unit,
    onReplySpoken: () -> Unit,
    onClearHistory: () -> Unit,
    selectedPersonality: ChatPersonality = ChatPersonality.FRIENDLY,
    voiceStyleId: String = "friendly_girl",
    engineVoiceName: String = "",
    ttsSpeechRate: Float = 1.0f,
    ttsSpeechPitch: Float = 1.0f,
    ttsVolume: Float = 1.0f,
    onOpenVoiceCollection: () -> Unit = {},
    onCancelVoiceRequest: () -> Unit = {},
    onSelectVoiceProfile: (styleId: String, engineVoiceName: String) -> Unit = { _, _ -> },
    onSpeechRateChange: (Float) -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = LocalFaruColors.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val listState = rememberLazyListState()
    val refs = remember { LiveVoiceRefs() }

    val activeVoicePreset = remember(voiceStyleId) { VoiceStylePreset.fromId(voiceStyleId) }
    var selectedLiveLanguage by remember {
        mutableStateOf(LiveVoiceLanguage.fromPreferredLanguage(preferredLanguage, activeVoicePreset))
    }

    // Keep voice recognition language aligned when user selects Bangladeshi/English female preset
    LaunchedEffect(activeVoicePreset) {
        when (activeVoicePreset) {
            VoiceStylePreset.BANGLADESHI_FEMALE -> selectedLiveLanguage = LiveVoiceLanguage.BANGLA
            VoiceStylePreset.ENGLISH_FEMALE -> selectedLiveLanguage = LiveVoiceLanguage.ENGLISH_UK
            else -> Unit
        }
    }

    // Explicit continuous state machine
    var liveState by remember { mutableStateOf(LiveVoiceState.IDLE) }
    var isSessionActive by remember { mutableStateOf(false) }
    var isMicMuted by remember { mutableStateOf(false) }
    var livePartialText by remember { mutableStateOf("") }
    var audioLevel by remember { mutableFloatStateOf(0f) }
    var transientNotice by remember { mutableStateOf<String?>(null) }
    var showVoicePickerSheet by remember { mutableStateOf(false) }
    var playbackState by remember { mutableStateOf(TtsPlaybackState()) }

    val currentLanguageState = rememberUpdatedState(preferredLanguage)
    val liveLangState = rememberUpdatedState(selectedLiveLanguage)
    val isSessionActiveState = rememberUpdatedState(isSessionActive)
    val isMicMutedState = rememberUpdatedState(isMicMuted)
    val liveStateRef = rememberUpdatedState(liveState)
    val onVoiceStateChangeRef = rememberUpdatedState(onVoiceStateChange)
    val onVoiceInputRef = rememberUpdatedState(onVoiceInputRecognized)
    val onCancelRequestRef = rememberUpdatedState(onCancelVoiceRequest)

    fun cancelScheduledResume() {
        refs.pendingResumeRunnable?.let { mainHandler.removeCallbacks(it) }
        refs.pendingResumeRunnable = null
    }

    fun scheduleListenIfActive(delayMs: Long) {
        cancelScheduledResume()
        val runnable = Runnable {
            refs.pendingResumeRunnable = null
            if (isSessionActiveState.value &&
                !isMicMutedState.value &&
                liveStateRef.value != LiveVoiceState.STOPPED &&
                liveStateRef.value != LiveVoiceState.PROCESSING &&
                !refs.awaitingReplySpeechFinish
            ) {
                liveState = LiveVoiceState.LISTENING
                onVoiceStateChangeRef.value(VoiceUiState.Listening)
                refs.speechController?.startListening(liveLangState.value.bcp47Tag)
            }
        }
        refs.pendingResumeRunnable = runnable
        if (delayMs <= 0L) {
            mainHandler.post(runnable)
        } else {
            mainHandler.postDelayed(runnable, delayMs)
        }
    }

    fun stopLiveSessionCompletely(targetState: LiveVoiceState = LiveVoiceState.STOPPED, notice: String? = null) {
        cancelScheduledResume()
        isSessionActive = false
        isMicMuted = false
        refs.awaitingReplySpeechFinish = false
        refs.isTtsSpeaking = false
        livePartialText = ""
        audioLevel = 0f
        transientNotice = notice
        liveState = targetState
        onCancelRequestRef.value()
        refs.speechController?.stopAndCancel()
        refs.ttsController?.stop()
        refs.audioFocusHelper?.abandonFocus()
        if (targetState == LiveVoiceState.IDLE) {
            onVoiceStateChangeRef.value(VoiceUiState.Idle)
        } else {
            onVoiceStateChangeRef.value(VoiceUiState.Stopped)
        }
    }

    fun interruptAndListenNow() {
        if (!isSessionActive) return
        cancelScheduledResume()
        refs.awaitingReplySpeechFinish = false
        refs.isTtsSpeaking = false
        livePartialText = ""
        transientNotice = null
        refs.ttsController?.stop()
        onCancelRequestRef.value()
        if (isMicMuted) {
            liveState = LiveVoiceState.IDLE
            onVoiceStateChangeRef.value(VoiceUiState.Idle)
            return
        }
        liveState = LiveVoiceState.LISTENING
        onVoiceStateChangeRef.value(VoiceUiState.Listening)
        scheduleListenIfActive(BARGE_IN_DELAY_MS)
    }

    val audioFocusHelper = remember(context) {
        LiveVoiceAudioFocusHelper(context) {
            mainHandler.post {
                if (isSessionActiveState.value) {
                    stopLiveSessionCompletely(
                        targetState = LiveVoiceState.STOPPED,
                        notice = "Paused — another app took audio focus."
                    )
                }
            }
        }.also { refs.audioFocusHelper = it }
    }

    val ttsController = remember(context) {
        ExactTtsController(
            context = context,
            defaultPreferredLanguage = { currentLanguageState.value },
            onStateChanged = { next ->
                val wasSpeaking = refs.isTtsSpeaking
                refs.isTtsSpeaking = next.status == TtsStatus.SPEAKING
                playbackState = next

                val isPreview = next.activeMessageId?.startsWith("preview_") == true
                val ttsFinishedOrFailed = (wasSpeaking && next.status == TtsStatus.IDLE) ||
                    (next.status == TtsStatus.IDLE && !next.warningMessage.isNullOrBlank())
                if (!isPreview && ttsFinishedOrFailed && refs.awaitingReplySpeechFinish) {
                    refs.awaitingReplySpeechFinish = false
                    if (!next.warningMessage.isNullOrBlank()) {
                        transientNotice = next.warningMessage
                    }
                    if (isSessionActiveState.value && liveStateRef.value != LiveVoiceState.STOPPED) {
                        if (!isMicMutedState.value) {
                            // Continuous loop: automatically resume listening after TTS tail guard
                            scheduleListenIfActive(POST_TTS_ECHO_GUARD_MS)
                        } else {
                            liveState = LiveVoiceState.IDLE
                            onVoiceStateChangeRef.value(VoiceUiState.Idle)
                        }
                    }
                }
            }
        ).also { refs.ttsController = it }
    }

    val speechController = remember(context) {
        LiveSpeechController(
            context = context,
            canListenNow = {
                isSessionActiveState.value &&
                    !isMicMutedState.value &&
                    liveStateRef.value == LiveVoiceState.LISTENING
            },
            isTtsCurrentlySpeaking = {
                refs.isTtsSpeaking || refs.awaitingReplySpeechFinish
            },
            onListeningStarted = {
                if (isSessionActiveState.value && liveStateRef.value == LiveVoiceState.LISTENING) {
                    onVoiceStateChangeRef.value(VoiceUiState.Listening)
                }
            },
            onPartialText = { partial ->
                if (liveStateRef.value == LiveVoiceState.LISTENING) {
                    livePartialText = partial
                }
            },
            onFinalText = { spoken ->
                if (!isSessionActiveState.value || liveStateRef.value != LiveVoiceState.LISTENING) {
                    return@LiveSpeechController
                }
                livePartialText = spoken
                transientNotice = null
                liveState = LiveVoiceState.PROCESSING
                onVoiceStateChangeRef.value(VoiceUiState.Thinking)
                onVoiceInputRef.value(spoken)
            },
            onAudioLevelChanged = { level ->
                audioLevel = level
            },
            onTransientNotice = { msg ->
                transientNotice = msg
            },
            onFatalMicError = { msg ->
                stopLiveSessionCompletely(LiveVoiceState.STOPPED, notice = msg)
            }
        ).also { refs.speechController = it }
    }

    // Sync TTS voice preset, pitch, speed, volume, and personality
    LaunchedEffect(ttsSpeechRate, ttsSpeechPitch, ttsVolume, selectedPersonality, activeVoicePreset, engineVoiceName) {
        ttsController.updateSettings(
            speed = ttsSpeechRate,
            volume = ttsVolume,
            personality = selectedPersonality,
            pitch = ttsSpeechPitch,
            voiceStyle = activeVoicePreset,
            engineVoiceName = engineVoiceName
        )
    }

    // Handle AI reply arriving -> speak exact text -> loop back to LISTENING automatically
    LaunchedEffect(lastReplyToSpeak, autoSpeakEnabled, playbackState.isReady) {
        val reply = lastReplyToSpeak ?: return@LaunchedEffect
        if (reply.isBlank()) {
            onReplySpoken()
            return@LaunchedEffect
        }
        if (!isSessionActive || liveState == LiveVoiceState.STOPPED) {
            onReplySpoken()
            return@LaunchedEffect
        }
        livePartialText = ""
        if (autoSpeakEnabled && ExactTtsController.prepareExactSpokenText(reply).isNotEmpty()) {
            if (!playbackState.isReady) {
                return@LaunchedEffect
            }
            speechController.stopAndCancel()
            refs.awaitingReplySpeechFinish = true
            liveState = LiveVoiceState.SPEAKING
            onVoiceStateChange(VoiceUiState.Speaking)
            ttsController.speakExact(
                messageId = "live_reply_${System.currentTimeMillis()}",
                rawText = reply
            )
            onReplySpoken()
        } else {
            onReplySpoken()
            if (!isMicMuted) {
                scheduleListenIfActive(POST_TTS_ECHO_GUARD_MS)
            } else {
                liveState = LiveVoiceState.IDLE
                onVoiceStateChange(VoiceUiState.Idle)
            }
        }
    }

    // Recover gracefully on AI network/timeout error without breaking the live session
    LaunchedEffect(voiceUiState) {
        if (voiceUiState is VoiceUiState.Error && isSessionActive && liveState == LiveVoiceState.PROCESSING) {
            transientNotice = voiceUiState.message
            livePartialText = ""
            if (!isMicMuted) {
                liveState = LiveVoiceState.LISTENING
                scheduleListenIfActive(ERROR_RESUME_DELAY_MS)
            } else {
                liveState = LiveVoiceState.IDLE
            }
        }
    }

    // Auto-scroll transcript as new turns arrive or partial speech updates
    LaunchedEffect(voiceTurns.size, livePartialText, liveState) {
        val total = voiceTurns.size + if (livePartialText.isNotBlank() || liveState == LiveVoiceState.PROCESSING) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    // Stop active mic/TTS safely if the app moves to background
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && isSessionActiveState.value) {
                stopLiveSessionCompletely(LiveVoiceState.STOPPED)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Full resource cleanup when leaving this screen
    DisposableEffect(Unit) {
        onDispose {
            cancelScheduledResume()
            onCancelVoiceRequest()
            speechController.release()
            ttsController.release()
            audioFocusHelper.abandonFocus()
        }
    }

    fun startLiveSession() {
        if (!speechController.isAvailable()) {
            transientNotice = "Speech recognition service is not available on this device."
            liveState = LiveVoiceState.STOPPED
            onVoiceStateChange(VoiceUiState.Error("Speech recognition is not available on this device."))
            return
        }
        cancelScheduledResume()
        ttsController.stop()
        refs.awaitingReplySpeechFinish = false
        transientNotice = null
        livePartialText = ""
        isMicMuted = false
        audioFocusHelper.requestFocus()
        isSessionActive = true
        liveState = LiveVoiceState.LISTENING
        onVoiceStateChange(VoiceUiState.Listening)
        speechController.startListening(selectedLiveLanguage.bcp47Tag)
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startLiveSession()
        } else {
            transientNotice = "Microphone permission is required to start live voice."
            liveState = LiveVoiceState.STOPPED
            onVoiceStateChange(VoiceUiState.Error("Microphone permission is required for live voice."))
        }
    }

    fun requestStartLiveSession() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) startLiveSession()
        else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    val orbPulse = rememberInfiniteTransition(label = "live_orb_pulse")
    val orbScale by orbPulse.animateFloat(
        initialValue = 1f,
        targetValue = when (liveState) {
            LiveVoiceState.LISTENING -> 1.16f
            LiveVoiceState.SPEAKING -> 1.12f
            LiveVoiceState.PROCESSING -> 1.07f
            else -> 1.02f
        },
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (liveState == LiveVoiceState.LISTENING) 650 else 900,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_scale"
    )

    val statusSubtitle = when {
        isSessionActive && isMicMuted -> "Microphone muted — tap Unmute to continue"
        liveState == LiveVoiceState.LISTENING -> "Listening in ${selectedLiveLanguage.displayName}... speak naturally"
        liveState == LiveVoiceState.PROCESSING -> "Thinking of your reply..."
        liveState == LiveVoiceState.SPEAKING -> "Speaking reply — tap orb or Interrupt to talk"
        liveState == LiveVoiceState.STOPPED -> "Conversation stopped — tap START VOICE anytime"
        else -> "Tap START VOICE for hands-free Bangla & English chat"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header with FARU AI Logo + Voice Picker + Speaker + Clear
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.navBarBg.copy(alpha = 0.9f))
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    stopLiveSessionCompletely(LiveVoiceState.IDLE)
                    onBack()
                },
                modifier = Modifier.testTag("voice_back_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = MaterialTheme.colorScheme.onBackground)
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                NeonBrandTitle(fontSize = 20.sp, showHeart = true)
                Text(
                    text = "${activeVoicePreset.emoji} ${activeVoicePreset.displayName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonPink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = {
                    if (liveState == LiveVoiceState.LISTENING) speechController.stopAndCancel()
                    showVoicePickerSheet = true
                },
                modifier = Modifier.testTag("voice_open_picker_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.RecordVoiceOver,
                    contentDescription = "Select voice & speed",
                    tint = NeonCyan
                )
            }
            IconButton(
                onClick = {
                    val next = !autoSpeakEnabled
                    if (!next) {
                        ttsController.stop()
                        if (refs.awaitingReplySpeechFinish) {
                            refs.awaitingReplySpeechFinish = false
                            if (isSessionActive && !isMicMuted) {
                                scheduleListenIfActive(POST_TTS_ECHO_GUARD_MS)
                            }
                        }
                    }
                    onToggleAutoSpeak(next)
                },
                modifier = Modifier.testTag("voice_autospeak_toggle")
            ) {
                Icon(
                    imageVector = if (autoSpeakEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                    contentDescription = if (autoSpeakEnabled) "Mute AI speaker" else "Unmute AI speaker",
                    tint = if (autoSpeakEnabled) NeonPink else colors.textMuted
                )
            }
            if (voiceTurns.isNotEmpty()) {
                IconButton(
                    onClick = {
                        stopLiveSessionCompletely(LiveVoiceState.IDLE)
                        onClearHistory()
                    },
                    modifier = Modifier.testTag("voice_clear_button")
                ) {
                    Icon(Icons.Filled.DeleteOutline, "Clear transcript", tint = colors.textMuted)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Live State Machine + Mic Status + Language Strip
        LiveVoiceStatusStrip(
            state = liveState,
            isMicMuted = isMicMuted,
            selectedLanguage = selectedLiveLanguage,
            onCycleLanguage = {
                val next = when (selectedLiveLanguage) {
                    LiveVoiceLanguage.ENGLISH -> LiveVoiceLanguage.BANGLA
                    LiveVoiceLanguage.BANGLA -> LiveVoiceLanguage.ENGLISH_UK
                    LiveVoiceLanguage.ENGLISH_UK -> LiveVoiceLanguage.ENGLISH
                }
                selectedLiveLanguage = next
                Toast.makeText(context, "Listening language: ${next.displayName}", Toast.LENGTH_SHORT).show()
                if (isSessionActive && !isMicMuted && liveState == LiveVoiceState.LISTENING) {
                    speechController.stopAndCancel()
                    scheduleListenIfActive(200L)
                }
            }
        )

        // Central Glowing Orb + Live Audio Waveform Stage
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(138.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(132.dp)
                        .scale(orbScale)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    when (liveState) {
                                        LiveVoiceState.SPEAKING -> NeonCyan.copy(alpha = 0.42f)
                                        LiveVoiceState.LISTENING -> NeonPink.copy(alpha = 0.45f)
                                        LiveVoiceState.PROCESSING -> NeonViolet.copy(alpha = 0.4f)
                                        else -> NeonPurple.copy(alpha = 0.24f)
                                    },
                                    Color.Transparent
                                )
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .shadow(
                            elevation = 16.dp,
                            shape = CircleShape,
                            ambientColor = NeonPink,
                            spotColor = NeonCyan
                        )
                        .clip(CircleShape)
                        .background(
                            when (liveState) {
                                LiveVoiceState.SPEAKING -> Brush.linearGradient(listOf(NeonCyan, NeonPurple))
                                LiveVoiceState.LISTENING -> Brush.linearGradient(listOf(NeonPink, NeonPurple))
                                LiveVoiceState.PROCESSING -> Brush.linearGradient(listOf(NeonViolet, NeonPink))
                                else -> Brush.linearGradient(listOf(Color(0xFF3E1F63), Color(0xFF281242)))
                            }
                        )
                        .border(2.dp, Color.White.copy(alpha = 0.65f), CircleShape)
                        .clickable {
                            when {
                                !isSessionActive -> requestStartLiveSession()
                                liveState == LiveVoiceState.SPEAKING || liveState == LiveVoiceState.PROCESSING -> {
                                    interruptAndListenNow()
                                }
                                isMicMuted -> {
                                    isMicMuted = false
                                    scheduleListenIfActive(150L)
                                }
                                else -> interruptAndListenNow()
                            }
                        }
                        .testTag("live_voice_orb_button"),
                    contentAlignment = Alignment.Center
                ) {
                    if (liveState == LiveVoiceState.IDLE || liveState == LiveVoiceState.STOPPED) {
                        FaruAvatar(size = 86.dp, showRing = false)
                    } else {
                        Icon(
                            imageVector = when (liveState) {
                                LiveVoiceState.SPEAKING -> Icons.Filled.GraphicEq
                                LiveVoiceState.PROCESSING -> Icons.Filled.RecordVoiceOver
                                else -> if (isMicMuted) Icons.Filled.MicOff else Icons.Filled.Mic
                            },
                            contentDescription = "Live voice status orb",
                            tint = Color.White,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }
            }

            LiveVoiceWaveform(
                state = liveState,
                audioLevel = audioLevel,
                modifier = Modifier.padding(horizontal = 24.dp)
            )

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = statusSubtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = colors.textMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
        }

        // Transient error/network notice banner
        AnimatedVisibility(
            visible = !transientNotice.isNullOrBlank(),
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.16f))
                    .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.WarningAmber, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                Text(
                    text = transientNotice.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
            }
        }

        // Live Conversation Transcript
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (voiceTurns.isEmpty() && livePartialText.isBlank() && liveState != LiveVoiceState.PROCESSING) {
                item(key = "empty_prompt") {
                    NeonGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        borderColors = listOf(NeonPurple.copy(alpha = 0.5f), NeonPink.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Continuous Two-Way Voice",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = NeonCyan
                            )
                            Text(
                                text = "Press START VOICE once to talk back and forth in Bangla, English, or mixed Banglish. FARU AI listens again automatically after every reply until you press STOP.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            items(voiceTurns, key = { it.id }) { turn ->
                NeonGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.Top) {
                            Text(
                                "You: ",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = NeonCyan
                            )
                            Text(
                                turn.userText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "FARU: ",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = NeonPink
                            )
                            Text(
                                turn.aiText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    if (playbackState.isReady) {
                                        speechController.stopAndCancel()
                                        if (isSessionActive) {
                                            refs.awaitingReplySpeechFinish = true
                                            liveState = LiveVoiceState.SPEAKING
                                        }
                                        ttsController.speakExact("replay_${turn.id}", turn.aiText)
                                    }
                                }
                            ) {
                                Icon(Icons.Filled.VolumeUp, "Replay reply", tint = NeonPurple, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // Live partial speech bubble
            if (livePartialText.isNotBlank() && liveState == LiveVoiceState.LISTENING) {
                item(key = "live_partial_user") {
                    NeonGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        borderColors = listOf(NeonCyan.copy(alpha = 0.7f), NeonPurple.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Hearing: ",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = NeonCyan
                            )
                            Text(
                                text = "\"$livePartialText\"",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            if (liveState == LiveVoiceState.PROCESSING) {
                item(key = "live_processing") {
                    NeonGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        borderColors = listOf(NeonViolet, NeonPink)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TypingIndicator()
                            Text(
                                text = "FARU AI is preparing a reply...",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Bottom Live Voice Control Deck
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.navBarBg.copy(alpha = 0.96f))
                .border(0.8.dp, NeonPurple.copy(alpha = 0.4f))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // MUTE / UNMUTE control
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (isMicMuted) Color(0xFFFFB74D).copy(alpha = 0.2f)
                        else Color.White.copy(alpha = 0.08f)
                    )
                    .border(
                        1.dp,
                        if (isMicMuted) Color(0xFFFFB74D) else NeonPurple.copy(alpha = 0.45f),
                        RoundedCornerShape(14.dp)
                    )
                    .clickable(enabled = isSessionActive) {
                        val nextMuted = !isMicMuted
                        isMicMuted = nextMuted
                        if (nextMuted) {
                            cancelScheduledResume()
                            speechController.stopAndCancel()
                            if (liveState == LiveVoiceState.LISTENING) {
                                liveState = LiveVoiceState.IDLE
                                onVoiceStateChange(VoiceUiState.Idle)
                            }
                        } else if (isSessionActive && !refs.awaitingReplySpeechFinish && liveState != LiveVoiceState.PROCESSING) {
                            scheduleListenIfActive(150L)
                        }
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("live_voice_mute_button")
            ) {
                Icon(
                    imageVector = if (isMicMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                    contentDescription = if (isMicMuted) "Unmute microphone" else "Mute microphone",
                    tint = if (isMicMuted) Color(0xFFFFB74D) else if (isSessionActive) NeonCyan else colors.textDim,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = if (isMicMuted) "Unmute" else "Mute",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = if (isMicMuted) Color(0xFFFFB74D) else if (isSessionActive) Color.White else colors.textDim
                )
            }

            // Large Primary START VOICE / STOP VOICE button
            Button(
                onClick = {
                    if (isSessionActive) {
                        stopLiveSessionCompletely(LiveVoiceState.STOPPED)
                    } else {
                        requestStartLiveSession()
                    }
                },
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isSessionActive) Color(0xFFE11D48) else NeonPink,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(58.dp)
                    .shadow(
                        elevation = 14.dp,
                        shape = RoundedCornerShape(20.dp),
                        ambientColor = if (isSessionActive) Color(0xFFE11D48) else NeonPink,
                        spotColor = NeonPurple
                    )
                    .testTag("live_voice_start_stop_button")
            ) {
                Icon(
                    imageVector = if (isSessionActive) Icons.Filled.Stop else Icons.Filled.Mic,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isSessionActive) "STOP VOICE" else "START VOICE",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp
                    ),
                    maxLines = 1
                )
            }

            // Interrupt AI button while SPEAKING, or Voice Picker button otherwise
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (liveState == LiveVoiceState.SPEAKING) NeonCyan.copy(alpha = 0.22f)
                        else Color.White.copy(alpha = 0.08f)
                    )
                    .border(
                        1.dp,
                        if (liveState == LiveVoiceState.SPEAKING) NeonCyan else NeonPurple.copy(alpha = 0.45f),
                        RoundedCornerShape(14.dp)
                    )
                    .clickable {
                        if (liveState == LiveVoiceState.SPEAKING) {
                            interruptAndListenNow()
                        } else {
                            if (liveState == LiveVoiceState.LISTENING) speechController.stopAndCancel()
                            showVoicePickerSheet = true
                        }
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag(
                        if (liveState == LiveVoiceState.SPEAKING) "live_voice_interrupt_button"
                        else "live_voice_voices_button"
                    )
            ) {
                Icon(
                    imageVector = if (liveState == LiveVoiceState.SPEAKING) Icons.Filled.Mic else Icons.Filled.RecordVoiceOver,
                    contentDescription = if (liveState == LiveVoiceState.SPEAKING) "Interrupt AI and speak" else "Choose voice",
                    tint = if (liveState == LiveVoiceState.SPEAKING) NeonCyan else NeonPink,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = if (liveState == LiveVoiceState.SPEAKING) "Interrupt" else "Voice",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = if (liveState == LiveVoiceState.SPEAKING) NeonCyan else Color.White
                )
            }
        }
    }

    if (showVoicePickerSheet) {
        val activePreviewPresetId = if (playbackState.status == TtsStatus.SPEAKING &&
            playbackState.activeMessageId?.startsWith("preview_preset_") == true
        ) {
            playbackState.activeMessageId?.removePrefix("preview_preset_")
        } else {
            null
        }
        LiveVoicePickerSheet(
            selectedPreset = activeVoicePreset,
            selectedEngineVoiceName = engineVoiceName,
            installedVoices = playbackState.installedVoices,
            speechRate = ttsSpeechRate,
            activePreviewPresetId = activePreviewPresetId,
            onPreviewPreset = { preset, matchedVoice ->
                speechController.stopAndCancel()
                ttsController.previewVoice(
                    preset = preset,
                    engineVoiceName = matchedVoice,
                    previewText = preset.previewSample
                )
            },
            onStopPreview = { ttsController.stop() },
            onSelectPreset = { preset ->
                onSelectVoiceProfile(preset.id, "")
                Toast.makeText(context, "Selected ${preset.displayName}", Toast.LENGTH_SHORT).show()
            },
            onSpeechRateChange = onSpeechRateChange,
            onOpenFullCollection = {
                stopLiveSessionCompletely(LiveVoiceState.IDLE)
                onOpenVoiceCollection()
            },
            onDismiss = {
                showVoicePickerSheet = false
                if (isSessionActive && !isMicMuted && !refs.awaitingReplySpeechFinish && liveState == LiveVoiceState.LISTENING) {
                    scheduleListenIfActive(250L)
                }
            }
        )
    }
}
