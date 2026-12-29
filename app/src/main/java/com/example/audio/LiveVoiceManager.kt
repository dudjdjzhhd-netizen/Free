package com.example.audio

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import java.util.concurrent.atomic.AtomicLong

private const val TAG = "LiveVoiceManager"

/**
 * Explicit state machine for continuous two-way live voice conversation.
 */
enum class LiveVoiceState(val label: String) {
    IDLE("IDLE"),
    LISTENING("LISTENING"),
    PROCESSING("PROCESSING"),
    SPEAKING("SPEAKING"),
    STOPPED("STOPPED")
}

enum class LiveVoiceLanguage(
    val displayName: String,
    val shortCode: String,
    val bcp47Tag: String
) {
    ENGLISH("English", "EN", "en-US"),
    BANGLA("বাংলা (BD)", "BN", "bn-BD"),
    ENGLISH_UK("English (UK)", "UK", "en-GB");

    companion object {
        fun fromPreferredLanguage(preferred: String, activePreset: VoiceStylePreset): LiveVoiceLanguage =
            when {
                activePreset == VoiceStylePreset.BANGLADESHI_FEMALE -> BANGLA
                activePreset == VoiceStylePreset.ENGLISH_FEMALE -> ENGLISH_UK
                preferred.startsWith("বাংলা") -> BANGLA
                else -> ENGLISH
            }
    }
}

/**
 * Curated natural conversational female voice options highlighted in the Live Voice drawer.
 * Each maps directly to a real VoiceStylePreset tuned on Android TextToSpeech.
 */
val FeaturedLiveVoicePresets: List<VoiceStylePreset> = listOf(
    VoiceStylePreset.SWEET_GIRL,
    VoiceStylePreset.FRIENDLY_GIRL,
    VoiceStylePreset.CUTE_GIRL,
    VoiceStylePreset.BANGLADESHI_FEMALE,
    VoiceStylePreset.PROFESSIONAL_FEMALE,
    VoiceStylePreset.SOFT_NIGHT
)

/**
 * Manages transient audio focus so the live voice assistant cooperates cleanly with
 * phone calls, alarms, and media apps across API 24+.
 */
class LiveVoiceAudioFocusHelper(
    context: Context,
    private val onAudioFocusLost: () -> Unit
) {
    private val audioManager = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var focusRequest: AudioFocusRequest? = null
    private var hasFocus = false

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                hasFocus = false
                onAudioFocusLost()
            }
        }
    }

    fun requestFocus(): Boolean {
        if (hasFocus) return true
        val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANT)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(attrs)
                .setAcceptsDelayedFocusGain(false)
                .setOnAudioFocusChangeListener(focusChangeListener)
                .build()
            focusRequest = request
            audioManager.requestAudioFocus(request)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                focusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
            )
        }
        hasFocus = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        return hasFocus
    }

    fun abandonFocus() {
        if (!hasFocus && focusRequest == null) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
                focusRequest = null
            } else {
                @Suppress("DEPRECATION")
                audioManager.abandonAudioFocus(focusChangeListener)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Audio focus abandon failed", e)
        } finally {
            hasFocus = false
        }
    }
}

/**
 * Safely wraps Android SpeechRecognizer for continuous turn-taking:
 * - Always runs recognizer operations on the main thread.
 * - Uses monotonic listen tokens so stale callbacks cannot trigger duplicate requests.
 * - Handles silence/no-match/timeout seamlessly by scheduling safe automatic restarts.
 * - Destroys and recreates the recognizer after BUSY/CLIENT errors.
 * - Never restarts while TTS is speaking or after explicit stop/mute.
 */
class LiveSpeechController(
    context: Context,
    private val canListenNow: () -> Boolean,
    private val isTtsCurrentlySpeaking: () -> Boolean,
    private val onListeningStarted: () -> Unit,
    private val onPartialText: (String) -> Unit,
    private val onFinalText: (String) -> Unit,
    private val onAudioLevelChanged: (Float) -> Unit,
    private val onTransientNotice: (String?) -> Unit,
    private val onFatalMicError: (String) -> Unit
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val tokenCounter = AtomicLong(0L)

    @Volatile
    private var activeToken = 0L

    private var recognizer: SpeechRecognizer? = null
    private var isListeningCallActive = false
    private var consecutiveHardErrors = 0
    private var pendingRestartRunnable: Runnable? = null
    private var currentLanguageTag: String = "en-US"

    fun isAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(appContext)

    fun startListening(languageTag: String, delayMs: Long = 0L) {
        currentLanguageTag = languageTag
        cancelScheduledRestart()

        if (!isAvailable()) {
            onFatalMicError("Speech recognition is not available on this device.")
            return
        }

        if (delayMs > 0L) {
            val runnable = Runnable {
                pendingRestartRunnable = null
                startListeningInternal()
            }
            pendingRestartRunnable = runnable
            mainHandler.postDelayed(runnable, delayMs)
        } else {
            mainHandler.post { startListeningInternal() }
        }
    }

    private fun startListeningInternal() {
        if (!canListenNow()) return
        if (isTtsCurrentlySpeaking()) {
            // Never open the mic while TTS speaker output is still active
            return
        }
        if (isListeningCallActive) return

        val token = tokenCounter.incrementAndGet()
        activeToken = token

        try {
            val activeRecognizer = ensureRecognizer()
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, currentLanguageTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, currentLanguageTag)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1200L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 400L)
            }
            isListeningCallActive = true
            activeRecognizer.startListening(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start SpeechRecognizer", e)
            isListeningCallActive = false
            recreateRecognizer()
            scheduleRestartAfterError(isSilence = false, message = "Microphone restarting...")
        }
    }

    fun stopAndCancel() {
        activeToken = tokenCounter.incrementAndGet()
        cancelScheduledRestart()
        isListeningCallActive = false
        consecutiveHardErrors = 0
        mainHandler.post {
            try {
                recognizer?.cancel()
            } catch (_: Exception) {
                // Safe ignore during teardown
            }
            onAudioLevelChanged(0f)
        }
    }

    fun release() {
        stopAndCancel()
        mainHandler.post {
            destroyRecognizer()
        }
    }

    private fun cancelScheduledRestart() {
        pendingRestartRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingRestartRunnable = null
    }

    private fun ensureRecognizer(): SpeechRecognizer {
        recognizer?.let { return it }
        val created = SpeechRecognizer.createSpeechRecognizer(appContext)
        created.setRecognitionListener(createListener())
        recognizer = created
        return created
    }

    private fun recreateRecognizer() {
        destroyRecognizer()
        if (isAvailable()) {
            val created = SpeechRecognizer.createSpeechRecognizer(appContext)
            created.setRecognitionListener(createListener())
            recognizer = created
        }
    }

    private fun destroyRecognizer() {
        try {
            recognizer?.cancel()
            recognizer?.destroy()
        } catch (_: Exception) {
            // Already destroyed
        } finally {
            recognizer = null
            isListeningCallActive = false
        }
    }

    private fun scheduleRestartAfterError(isSilence: Boolean, message: String?) {
        if (!canListenNow() || isTtsCurrentlySpeaking()) return

        if (isSilence) {
            onTransientNotice(null)
            // Keep looping gently during pauses/silence without counting as an error
            startListening(currentLanguageTag, delayMs = 420L)
            return
        }

        consecutiveHardErrors += 1
        if (consecutiveHardErrors > MAX_CONSECUTIVE_ERRORS) {
            consecutiveHardErrors = 0
            onFatalMicError(
                message ?: "Microphone paused after repeated connection errors. Tap START VOICE to retry."
            )
            return
        }

        onTransientNotice(message)
        val backoffMs = 900L * consecutiveHardErrors
        startListening(currentLanguageTag, delayMs = backoffMs)
    }

    private fun createListener(): RecognitionListener {
        return object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                val token = activeToken
                if (!canListenNow() || token != activeToken) return
                onTransientNotice(null)
                onListeningStarted()
            }

            override fun onBeginningOfSpeech() {
                if (!canListenNow()) return
                onTransientNotice(null)
            }

            override fun onRmsChanged(rmsdB: Float) {
                if (!canListenNow() || !isListeningCallActive) return
                // Android SpeechRecognizer typically outputs roughly -2 dB (quiet) to 10+ dB (loud)
                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                onAudioLevelChanged(normalized)
            }

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                onAudioLevelChanged(0f)
            }

            override fun onError(error: Int) {
                val token = activeToken
                isListeningCallActive = false
                onAudioLevelChanged(0f)
                if (!canListenNow() || token != activeToken) return

                when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                        scheduleRestartAfterError(isSilence = true, message = null)
                    }
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY,
                    SpeechRecognizer.ERROR_CLIENT -> {
                        recreateRecognizer()
                        scheduleRestartAfterError(isSilence = true, message = null)
                    }
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                        onFatalMicError("Microphone permission is required for live voice.")
                    }
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> {
                        scheduleRestartAfterError(
                            isSilence = false,
                            message = "Network issue during listening — retrying..."
                        )
                    }
                    SpeechRecognizer.ERROR_AUDIO -> {
                        recreateRecognizer()
                        scheduleRestartAfterError(
                            isSilence = false,
                            message = "Audio input interrupted — retrying mic..."
                        )
                    }
                    SpeechRecognizer.ERROR_SERVER -> {
                        scheduleRestartAfterError(
                            isSilence = false,
                            message = "Speech service busy — retrying..."
                        )
                    }
                    else -> {
                        scheduleRestartAfterError(isSilence = true, message = null)
                    }
                }
            }

            override fun onResults(results: Bundle?) {
                val token = activeToken
                isListeningCallActive = false
                onAudioLevelChanged(0f)
                if (!canListenNow() || token != activeToken) return

                val spoken = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()

                consecutiveHardErrors = 0
                onTransientNotice(null)

                if (spoken.isNotEmpty()) {
                    activeToken = tokenCounter.incrementAndGet()
                    onFinalText(spoken)
                } else {
                    scheduleRestartAfterError(isSilence = true, message = null)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                if (!canListenNow() || !isListeningCallActive) return
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (partial.isNotEmpty()) {
                    onPartialText(partial)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        }
    }

    companion object {
        private const val MAX_CONSECUTIVE_ERRORS = 3
    }
}
