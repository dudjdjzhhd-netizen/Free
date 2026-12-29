package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.audio.ExactTtsController
import com.example.audio.TtsPlaybackState
import com.example.audio.TtsStatus
import com.example.audio.VoiceStylePreset
import com.example.data.ChatMessage
import com.example.data.ChatPersonality
import com.example.data.UiState
import com.example.ui.PendingChatSpeech
import com.example.ui.components.CustomPersonalityDialog
import com.example.ui.components.FaruAvatar
import com.example.ui.components.NeonGlassCard
import com.example.ui.components.PersonalitySelectorStrip
import com.example.ui.components.SpeakingEqualizerBars
import com.example.ui.components.TypingIndicator
import com.example.ui.components.VoicePlaybackControlBar
import com.example.ui.components.VoiceSettingsDialog
import com.example.ui.theme.LocalFaruColors
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonViolet
import com.example.util.LoadedDocument
import com.example.util.decodeSampledBitmap
import com.example.util.loadDocumentFromUri
import com.google.firebase.Timestamp
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun ChatScreen(
    displayName: String,
    messagesState: UiState<List<ChatMessage>>,
    isSending: Boolean,
    streamingReply: String?,
    chatError: String?,
    selectedPersonality: ChatPersonality,
    customPersonalityPrompt: String,
    voiceEnabled: Boolean,
    ttsSpeechRate: Float,
    ttsVolume: Float,
    preferredLanguage: String,
    pendingSpeech: PendingChatSpeech?,
    onBack: () -> Unit,
    onNewChat: () -> Unit,
    onClearChat: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenImageGen: () -> Unit,
    onSelectPersonality: (ChatPersonality) -> Unit,
    onSaveCustomPersonality: (String) -> Unit,
    onToggleVoice: (Boolean) -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onReplySpoken: () -> Unit,
    onSendMessage: (String, Bitmap?, String?, LoadedDocument?) -> Unit,
    onRegenerateLast: () -> Unit,
    onDismissError: () -> Unit,
    ttsSpeechPitch: Float = 1.0f,
    selectedVoiceStyleId: String = "friendly_girl",
    selectedEngineVoiceName: String = "",
    onSpeechPitchChange: (Float) -> Unit = {},
    onOpenVoiceCollection: () -> Unit = {}
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val colors = LocalFaruColors.current
    val currentLanguageState = rememberUpdatedState(preferredLanguage)
    val firstName = displayName.trim().substringBefore(" ").ifBlank { "Friend" }

    var draft by remember { mutableStateOf("") }
    var imageAttachment by remember { mutableStateOf<Bitmap?>(null) }
    var docAttachment by remember { mutableStateOf<LoadedDocument?>(null) }
    var topMenuOpen by remember { mutableStateOf(false) }
    var attachMenuOpen by remember { mutableStateOf(false) }
    var showPersonalityStrip by remember { mutableStateOf(true) }
    var showCustomDialog by remember { mutableStateOf(false) }
    var showVoiceSettingsDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    // Exact synchronized Text-to-Speech controller
    var playbackState by remember { mutableStateOf(TtsPlaybackState()) }
    val ttsController = remember(context) {
        ExactTtsController(
            context = context,
            defaultPreferredLanguage = { currentLanguageState.value },
            onStateChanged = { playbackState = it }
        )
    }

    DisposableEffect(ttsController) {
        onDispose {
            ttsController.release()
        }
    }

    val activeVoicePreset = remember(selectedVoiceStyleId) {
        VoiceStylePreset.fromId(selectedVoiceStyleId)
    }

    // Keep speech rate, pitch, volume, voice preset, and personality delivery synchronized without altering words
    LaunchedEffect(ttsSpeechRate, ttsSpeechPitch, ttsVolume, selectedPersonality, activeVoicePreset, selectedEngineVoiceName) {
        ttsController.updateSettings(
            speed = ttsSpeechRate,
            volume = ttsVolume,
            personality = selectedPersonality,
            pitch = ttsSpeechPitch,
            voiceStyle = activeVoicePreset,
            engineVoiceName = selectedEngineVoiceName
        )
    }

    // Stop previous speech immediately when Voice is turned OFF
    LaunchedEffect(voiceEnabled) {
        if (!voiceEnabled) {
            ttsController.stop()
        }
    }

    // Stop previous speech when a new response starts generating
    LaunchedEffect(isSending) {
        if (isSending) {
            ttsController.stop()
        }
    }

    // Speak the EXACT newly saved AI response ONCE when Voice ON and TTS engine is ready
    LaunchedEffect(pendingSpeech, voiceEnabled, playbackState.isReady) {
        val pending = pendingSpeech ?: return@LaunchedEffect
        if (!voiceEnabled) {
            onReplySpoken()
            return@LaunchedEffect
        }
        if (playbackState.isReady) {
            ttsController.speakNewAiResponseOnce(
                messageId = pending.messageId,
                exactMessageText = pending.exactText,
                voiceEnabled = true
            )
            onReplySpoken()
        }
    }

    val isSpeaking = playbackState.status == TtsStatus.SPEAKING
    val isPaused = playbackState.status == TtsStatus.PAUSED

    // Speech Recognition (Microphone input)
    var isListening by remember { mutableStateOf(false) }
    var liveTranscript by remember { mutableStateOf("") }

    val speechLocale = remember(preferredLanguage) {
        when {
            preferredLanguage.startsWith("বাংলা") -> Locale("bn", "BD")
            preferredLanguage.startsWith("हिन्दी") -> Locale("hi", "IN")
            preferredLanguage.startsWith("Español") -> Locale("es", "ES")
            preferredLanguage.startsWith("العربية") -> Locale("ar", "SA")
            preferredLanguage.startsWith("Français") -> Locale("fr", "FR")
            else -> Locale.US
        }
    }

    val speechRecognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else {
            null
        }
    }

    DisposableEffect(speechRecognizer) {
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
                liveTranscript = ""
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                isListening = false
            }

            override fun onError(error: Int) {
                isListening = false
                liveTranscript = ""
                if (error != SpeechRecognizer.ERROR_NO_MATCH && error != SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                    Toast.makeText(context, "Couldn't hear clearly. Please try again.", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onResults(results: Bundle?) {
                isListening = false
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                liveTranscript = ""
                if (spoken.isNotBlank()) {
                    draft = if (draft.isBlank()) spoken else "$draft $spoken"
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (partial.isNotBlank()) {
                    liveTranscript = partial
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        onDispose {
            speechRecognizer?.destroy()
        }
    }

    val startListening: () -> Unit = {
        if (speechRecognizer == null) {
            Toast.makeText(context, "Speech recognition isn't available on this device.", Toast.LENGTH_SHORT).show()
        } else {
            ttsController.stop()
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, speechLocale.toLanguageTag())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            }
            try {
                speechRecognizer.startListening(intent)
            } catch (_: Exception) {
                isListening = false
                Toast.makeText(context, "Could not start microphone. Please try again.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startListening()
        } else {
            Toast.makeText(context, "Microphone permission is needed for voice input.", Toast.LENGTH_SHORT).show()
        }
    }

    val scrollState = rememberLazyListState()
    val itemsList = (messagesState as? UiState.Success)?.data.orEmpty()

    val mediaLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                decodeSampledBitmap(context, uri).onSuccess { bmp ->
                    imageAttachment = bmp
                    docAttachment = null
                }.onFailure { err ->
                    Toast.makeText(context, err.message ?: "Image error", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val fileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                loadDocumentFromUri(context, uri).onSuccess { loaded ->
                    docAttachment = loaded
                    imageAttachment = null
                }.onFailure { err ->
                    Toast.makeText(context, err.message ?: "Document error", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    LaunchedEffect(itemsList.size, streamingReply?.length) {
        val count = itemsList.size + if (streamingReply != null || isSending) 1 else 0
        if (count > 0) scrollState.animateScrollToItem(count - 1)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Header Bar with active personality pill + Voice ON/OFF + Speed/Volume
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.navBarBg.copy(alpha = 0.94f))
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    ttsController.stop()
                    onBack()
                },
                modifier = Modifier.testTag("chat_back_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = MaterialTheme.colorScheme.onBackground)
            }
            FaruAvatar(size = 38.dp, showRing = true)
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        "FARU AI",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1
                    )
                    Icon(Icons.Filled.Favorite, null, tint = NeonPink, modifier = Modifier.size(13.dp))
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    when {
                        isSpeaking -> {
                            SpeakingEqualizerBars(barColor = NeonCyan)
                            Text("Speaking...", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                        }
                        isPaused -> {
                            Icon(Icons.Filled.Pause, null, tint = NeonPink, modifier = Modifier.size(12.dp))
                            Text("Paused", style = MaterialTheme.typography.labelSmall, color = NeonPink)
                        }
                        else -> {
                            Box(
                                Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (isListening) NeonPink else colors.onlineGreen)
                            )
                            Text(
                                when {
                                    isListening -> "Listening..."
                                    isSending -> "Typing..."
                                    else -> "Online"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(NeonPurple.copy(alpha = 0.25f))
                            .border(1.dp, NeonPink.copy(alpha = 0.55f), RoundedCornerShape(50))
                            .clickable { showPersonalityStrip = !showPersonalityStrip }
                            .padding(horizontal = 7.dp, vertical = 1.dp)
                            .testTag("chat_header_personality_badge")
                    ) {
                        Text(
                            text = "${selectedPersonality.emoji} ${selectedPersonality.displayName}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            IconButton(
                onClick = { onToggleVoice(!voiceEnabled) },
                modifier = Modifier.testTag("chat_voice_toggle_button")
            ) {
                Icon(
                    imageVector = if (voiceEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                    contentDescription = if (voiceEnabled) "Voice ON — auto-speak exact text" else "Voice OFF — text only",
                    tint = if (voiceEnabled) NeonPink else colors.textMuted
                )
            }

            Box {
                IconButton(
                    onClick = { topMenuOpen = true },
                    modifier = Modifier.testTag("chat_menu_button")
                ) {
                    Icon(Icons.Filled.MoreVert, "Menu", tint = MaterialTheme.colorScheme.onBackground)
                }
                DropdownMenu(
                    expanded = topMenuOpen,
                    onDismissRequest = { topMenuOpen = false },
                    modifier = Modifier.background(colors.cardBg)
                ) {
                    DropdownMenuItem(
                        text = { Text("New Chat", color = MaterialTheme.colorScheme.onSurface) },
                        leadingIcon = { Icon(Icons.Filled.AddComment, null, tint = NeonPink) },
                        onClick = {
                            topMenuOpen = false
                            ttsController.stop()
                            ttsController.resetSeenMessages()
                            onNewChat()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Voice Collection", color = MaterialTheme.colorScheme.onSurface) },
                        leadingIcon = { Icon(Icons.Filled.RecordVoiceOver, null, tint = NeonPink) },
                        onClick = {
                            topMenuOpen = false
                            ttsController.stop()
                            onOpenVoiceCollection()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Voice Speed & Volume", color = MaterialTheme.colorScheme.onSurface) },
                        leadingIcon = { Icon(Icons.Filled.Tune, null, tint = NeonCyan) },
                        onClick = { topMenuOpen = false; showVoiceSettingsDialog = true }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (showPersonalityStrip) "Hide Personalities" else "Show Personalities",
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        },
                        leadingIcon = { Icon(Icons.Filled.AutoAwesome, null, tint = NeonPurple) },
                        onClick = { topMenuOpen = false; showPersonalityStrip = !showPersonalityStrip }
                    )
                    DropdownMenuItem(
                        text = { Text("Custom Mode Prompt", color = MaterialTheme.colorScheme.onSurface) },
                        leadingIcon = { Icon(Icons.Filled.Edit, null, tint = NeonCyan) },
                        onClick = { topMenuOpen = false; showCustomDialog = true }
                    )
                    DropdownMenuItem(
                        text = { Text("Clear Conversation", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = { Icon(Icons.Filled.DeleteSweep, null, tint = MaterialTheme.colorScheme.error) },
                        enabled = itemsList.isNotEmpty(),
                        onClick = { topMenuOpen = false; showClearConfirm = true }
                    )
                    DropdownMenuItem(
                        text = { Text("Image Generator", color = MaterialTheme.colorScheme.onSurface) },
                        leadingIcon = { Icon(Icons.Filled.Image, null, tint = NeonPurple) },
                        onClick = { topMenuOpen = false; onOpenImageGen() }
                    )
                    DropdownMenuItem(
                        text = { Text("Chat History", color = MaterialTheme.colorScheme.onSurface) },
                        leadingIcon = { Icon(Icons.Filled.Description, null, tint = colors.textMuted) },
                        onClick = { topMenuOpen = false; onOpenHistory() }
                    )
                }
            }
        }

        // Messages List
        LazyColumn(
            state = scrollState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (itemsList.isEmpty() && streamingReply == null && !isSending) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        FaruAvatar(size = 72.dp, showRing = true)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            "Hey $firstName!",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "${selectedPersonality.emoji} ${selectedPersonality.displayName} mode is active",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NeonPink
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        if (selectedPersonality == ChatPersonality.FLIRTING) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                            ) {
                                SuggestionTag("Smooth line 😉") {
                                    draft = "Give me your smoothest, most original compliment — no cheesy pickup lines."
                                }
                                SuggestionTag("Playful tease") {
                                    draft = "Playfully tease me and challenge me to a witty comeback."
                                }
                                SuggestionTag("Banglish flirt") {
                                    draft = "Tumi ki Banglish-e ektu smooth flirt korte paro? Show me your best line 😉"
                                }
                                SuggestionTag("Truth or tease") {
                                    draft = "Let's play a fun, charming round of Truth or Tease!"
                                }
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SuggestionTag("Daily ideas") { draft = "Give me 3 creative ideas for today." }
                                SuggestionTag("Create art") { onOpenImageGen() }
                            }
                        }
                    }
                }
            }

            itemsIndexed(itemsList, key = { idx, m -> m.id.ifBlank { "msg_$idx" } }) { idx, msg ->
                val isLatestAssistant = msg.role == "assistant" && idx == itemsList.lastIndex && !isSending
                val isThisActive = playbackState.activeMessageId == msg.id && msg.id.isNotBlank()
                val isThisSpeaking = isThisActive && isSpeaking
                val isThisPaused = isThisActive && isPaused
                MessageBubble(
                    message = msg,
                    allowRegenerate = isLatestAssistant,
                    isThisSpeaking = isThisSpeaking,
                    isThisPaused = isThisPaused,
                    onCopy = {
                        clipboard.setText(AnnotatedString(msg.content))
                        Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                    },
                    onPlayPause = {
                        when {
                            isThisSpeaking -> ttsController.pause()
                            isThisPaused -> ttsController.resume()
                            else -> ttsController.speakExact(msg.id.ifBlank { "msg_$idx" }, msg.content)
                        }
                    },
                    onReplayVoice = {
                        ttsController.speakExact(msg.id.ifBlank { "msg_$idx" }, msg.content)
                    },
                    onRegenerate = onRegenerateLast
                )
            }

            if (isSending || streamingReply != null) {
                item(key = "live_stream") {
                    Row(verticalAlignment = Alignment.Top) {
                        FaruAvatar(size = 34.dp, showRing = true)
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .widthIn(max = 280.dp)
                                .clip(RoundedCornerShape(6.dp, 20.dp, 20.dp, 20.dp))
                                .background(colors.assistantBubble)
                                .border(1.dp, NeonPurple.copy(alpha = 0.55f), RoundedCornerShape(6.dp, 20.dp, 20.dp, 20.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            if (streamingReply.isNullOrEmpty()) TypingIndicator()
                            else Text(streamingReply, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }

            if (!chatError.isNullOrBlank()) {
                item(key = "error_card") {
                    NeonGlassCard(
                        borderColors = listOf(MaterialTheme.colorScheme.error, NeonPink),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                chatError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onDismissError) {
                                Icon(Icons.Filled.Close, "Dismiss", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }

        // Exact TTS Playback Bar (Play/Pause/Resume/Stop/Replay/Settings)
        AnimatedVisibility(
            visible = isSpeaking || isPaused || !playbackState.warningMessage.isNullOrBlank(),
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            VoicePlaybackControlBar(
                playbackState = playbackState,
                personality = selectedPersonality,
                speechRate = ttsSpeechRate,
                volume = ttsVolume,
                onPause = { ttsController.pause() },
                onResume = { ttsController.resume() },
                onStop = { ttsController.stop() },
                onReplay = { ttsController.replay() },
                onOpenSettings = { showVoiceSettingsDialog = true }
            )
        }

        // Live Listening Banner
        AnimatedVisibility(visible = isListening) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF2B1347))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SpeakingEqualizerBars(barColor = NeonPink)
                Text(
                    text = liveTranscript.ifBlank { "Listening... speak now" },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Personality Selector Cards directly above composer
        AnimatedVisibility(
            visible = showPersonalityStrip,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            PersonalitySelectorStrip(
                selectedPersonality = selectedPersonality,
                customPrompt = customPersonalityPrompt,
                onSelectPersonality = onSelectPersonality,
                onEditCustomMode = { showCustomDialog = true }
            )
        }

        // Attachment Preview Strip
        if (imageAttachment != null || docAttachment != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.cardBg)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val activeImage = imageAttachment
                val activeDoc = docAttachment
                if (activeImage != null) {
                    Image(
                        bitmap = activeImage.asImageBitmap(),
                        contentDescription = "Selected photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Image ready", color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                } else if (activeDoc != null) {
                    Icon(Icons.Filled.Description, null, tint = NeonPink)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        activeDoc.fileName,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                IconButton(onClick = { imageAttachment = null; docAttachment = null }) {
                    Icon(Icons.Filled.Close, "Clear attachment", tint = colors.textMuted)
                }
            }
        }

        // Message Input Composer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.navBarBg.copy(alpha = 0.96f))
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                IconButton(
                    onClick = { attachMenuOpen = true },
                    modifier = Modifier.testTag("chat_attach_button")
                ) {
                    Icon(Icons.Filled.AttachFile, "Attach", tint = NeonPink)
                }
                DropdownMenu(
                    expanded = attachMenuOpen,
                    onDismissRequest = { attachMenuOpen = false },
                    modifier = Modifier.background(colors.cardBg)
                ) {
                    DropdownMenuItem(
                        text = { Text("Attach Photo", color = MaterialTheme.colorScheme.onSurface) },
                        leadingIcon = { Icon(Icons.Filled.Image, null, tint = NeonPurple) },
                        onClick = {
                            attachMenuOpen = false
                            mediaLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Attach PDF / TXT", color = MaterialTheme.colorScheme.onSurface) },
                        leadingIcon = { Icon(Icons.Filled.Description, null, tint = NeonPink) },
                        onClick = {
                            attachMenuOpen = false
                            fileLauncher.launch(arrayOf("application/pdf", "text/plain"))
                        }
                    )
                }
            }

            IconButton(
                onClick = { showPersonalityStrip = !showPersonalityStrip },
                modifier = Modifier.testTag("chat_personality_toggle_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = "Toggle personalities",
                    tint = if (showPersonalityStrip) NeonPink else colors.textMuted
                )
            }

            TextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("Type a message...", color = colors.textDim) },
                maxLines = 4,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = colors.assistantBubble,
                    unfocusedContainerColor = colors.assistantBubble,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = NeonPink
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .weight(1f)
                    .border(1.dp, NeonPurple.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                    .testTag("chat_message_input")
            )

            Spacer(modifier = Modifier.width(4.dp))

            IconButton(
                onClick = {
                    if (isListening) {
                        speechRecognizer?.stopListening()
                        isListening = false
                    } else {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) startListening()
                        else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                modifier = Modifier.testTag("chat_mic_button")
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Filled.Stop else Icons.Filled.Mic,
                    contentDescription = if (isListening) "Stop listening" else "Voice input",
                    tint = if (isListening) NeonCyan else NeonPink
                )
            }

            val ready = !isSending && (draft.isNotBlank() || imageAttachment != null || docAttachment != null)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (ready) Brush.linearGradient(listOf(NeonViolet, NeonPurple, NeonPink))
                        else Brush.linearGradient(listOf(Color(0xFF392354), Color(0xFF392354)))
                    )
                    .clickable(enabled = ready) {
                        ttsController.stop()
                        val txt = draft
                        val bmp = imageAttachment
                        val doc = docAttachment
                        draft = ""
                        imageAttachment = null
                        docAttachment = null
                        onSendMessage(txt, bmp, if (bmp != null) "Image attached" else null, doc)
                    }
                    .testTag("chat_send_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, "Send", tint = Color.White, modifier = Modifier.size(21.dp))
            }
        }
    }

    if (showCustomDialog) {
        CustomPersonalityDialog(
            initialPrompt = customPersonalityPrompt,
            onDismiss = { showCustomDialog = false },
            onSave = { prompt ->
                showCustomDialog = false
                onSaveCustomPersonality(prompt)
            }
        )
    }

    if (showVoiceSettingsDialog) {
        VoiceSettingsDialog(
            personality = selectedPersonality,
            speechRate = ttsSpeechRate,
            volume = ttsVolume,
            speechPitch = ttsSpeechPitch,
            voiceStyleName = "${activeVoicePreset.emoji} ${activeVoicePreset.displayName}",
            onSpeechRateChange = onSpeechRateChange,
            onSpeechPitchChange = onSpeechPitchChange,
            onVolumeChange = onVolumeChange,
            onBrowseVoiceCollection = {
                ttsController.stop()
                onOpenVoiceCollection()
            },
            onDismiss = { showVoiceSettingsDialog = false }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = colors.cardBg,
            title = {
                Text("Clear Conversation?", color = MaterialTheme.colorScheme.onSurface)
            },
            text = {
                Text(
                    "All messages in this chat will be permanently removed.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        ttsController.stop()
                        ttsController.resetSeenMessages()
                        onClearChat()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("confirm_clear_chat_button")
                ) {
                    Text("Clear")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Cancel", color = colors.textMuted)
                }
            }
        )
    }
}

@Composable
private fun MessageBubble(
    message: ChatMessage,
    allowRegenerate: Boolean,
    isThisSpeaking: Boolean,
    isThisPaused: Boolean,
    onCopy: () -> Unit,
    onPlayPause: () -> Unit,
    onReplayVoice: () -> Unit,
    onRegenerate: () -> Unit
) {
    val colors = LocalFaruColors.current
    val fromUser = message.role == "user"
    val timeText = remember(message.createdAt) {
        SimpleDateFormat("h:mm a", Locale.getDefault()).format((message.createdAt ?: Timestamp.now()).toDate())
    }
    val bubbleShape = if (fromUser) RoundedCornerShape(20.dp, 6.dp, 20.dp, 20.dp)
    else RoundedCornerShape(6.dp, 20.dp, 20.dp, 20.dp)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (fromUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        if (!fromUser) {
            FaruAvatar(size = 34.dp, showRing = true)
            Spacer(modifier = Modifier.width(8.dp))
        }
        Column(
            horizontalAlignment = if (fromUser) Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 295.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(bubbleShape)
                    .background(
                        if (fromUser) Brush.linearGradient(listOf(colors.userBubbleStart, colors.userBubbleEnd))
                        else Brush.linearGradient(listOf(colors.assistantBubble, colors.assistantBubble))
                    )
                    .border(
                        width = if (fromUser) 0.dp else 1.dp,
                        color = when {
                            fromUser -> Color.Transparent
                            isThisSpeaking -> NeonCyan
                            isThisPaused -> NeonPink
                            else -> NeonPurple.copy(alpha = 0.45f)
                        },
                        shape = bubbleShape
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Column {
                    if (message.attachmentLabel.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .padding(bottom = 6.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black.copy(alpha = 0.25f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                if (message.attachmentKind == "image") Icons.Filled.Image else Icons.Filled.Description,
                                null,
                                tint = NeonPink,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(message.attachmentLabel, style = MaterialTheme.typography.labelSmall, color = Color.White, maxLines = 1)
                        }
                    }
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.5.sp),
                        color = if (fromUser) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (fromUser) Color.White.copy(alpha = 0.7f) else colors.textDim,
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }
            if (!fromUser) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BubbleActionChip(
                        icon = when {
                            isThisSpeaking -> Icons.Filled.Pause
                            isThisPaused -> Icons.Filled.PlayArrow
                            else -> Icons.Filled.PlayArrow
                        },
                        label = when {
                            isThisSpeaking -> "Pause"
                            isThisPaused -> "Resume"
                            else -> "Play"
                        },
                        tint = if (isThisSpeaking || isThisPaused) NeonCyan else NeonPink,
                        onClick = onPlayPause
                    )
                    BubbleActionChip(Icons.Filled.Replay, "Replay", NeonPink, onReplayVoice)
                    BubbleActionChip(Icons.Filled.ContentCopy, "Copy", NeonPurple, onCopy)
                    if (allowRegenerate) {
                        BubbleActionChip(Icons.Filled.Refresh, "Retry", NeonPurple, onRegenerate)
                    }
                }
            }
        }
    }
}

@Composable
private fun BubbleActionChip(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    val colors = LocalFaruColors.current
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .background(colors.cardBg)
            .border(1.dp, tint.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(icon, label, tint = tint, modifier = Modifier.size(13.dp))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp), color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun SuggestionTag(label: String, onClick: () -> Unit) {
    val colors = LocalFaruColors.current
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .background(colors.cardBg)
            .border(1.dp, NeonPink.copy(alpha = 0.6f), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}
