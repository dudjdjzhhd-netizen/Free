package com.example.audio

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.example.data.ChatPersonality
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

enum class TtsStatus {
    IDLE,
    SPEAKING,
    PAUSED
}

data class TtsPlaybackState(
    val status: TtsStatus = TtsStatus.IDLE,
    val activeMessageId: String? = null,
    val activeText: String = "",
    val activeLocaleLabel: String = "",
    val currentSegmentIndex: Int = 0,
    val totalSegments: Int = 0,
    val isReady: Boolean = false,
    val warningMessage: String? = null,
    val activeVoiceName: String = "",
    val installedVoices: List<InstalledTtsVoiceInfo> = emptyList()
)

data class PersonalityVoiceProfile(
    val pitch: Float,
    val rateFactor: Float,
    val styleLabel: String
)

fun ChatPersonality.voiceProfile(): PersonalityVoiceProfile = when (this) {
    ChatPersonality.ROMANTIC -> PersonalityVoiceProfile(pitch = 0.96f, rateFactor = 0.92f, styleLabel = "Warm & gentle")
    ChatPersonality.SWEET -> PersonalityVoiceProfile(pitch = 1.08f, rateFactor = 0.96f, styleLabel = "Soft & friendly")
    ChatPersonality.FLIRTING -> PersonalityVoiceProfile(pitch = 0.99f, rateFactor = 0.93f, styleLabel = "Smooth & playful")
    ChatPersonality.FUNNY -> PersonalityVoiceProfile(pitch = 1.10f, rateFactor = 1.05f, styleLabel = "Cheerful")
    ChatPersonality.FRIENDLY -> PersonalityVoiceProfile(pitch = 1.02f, rateFactor = 1.00f, styleLabel = "Conversational")
    ChatPersonality.PROFESSIONAL -> PersonalityVoiceProfile(pitch = 0.95f, rateFactor = 0.97f, styleLabel = "Clear & formal")
    ChatPersonality.CARING -> PersonalityVoiceProfile(pitch = 0.97f, rateFactor = 0.91f, styleLabel = "Gentle & soothing")
    ChatPersonality.SAVAGE -> PersonalityVoiceProfile(pitch = 1.00f, rateFactor = 1.06f, styleLabel = "Crisp & confident")
    ChatPersonality.SECRET_KEEPER -> PersonalityVoiceProfile(pitch = 0.92f, rateFactor = 0.92f, styleLabel = "Calm & discreet")
    ChatPersonality.STORYTELLER -> PersonalityVoiceProfile(pitch = 1.03f, rateFactor = 0.94f, styleLabel = "Expressive")
    ChatPersonality.MOTIVATIONAL -> PersonalityVoiceProfile(pitch = 1.07f, rateFactor = 1.08f, styleLabel = "Energetic")
    ChatPersonality.CUSTOM -> PersonalityVoiceProfile(pitch = 1.00f, rateFactor = 1.00f, styleLabel = "Balanced")
}

private enum class ScriptKind {
    BANGLA,
    HINDI,
    ARABIC,
    LATIN
}

private data class SpeechSegment(
    val text: String,
    val script: ScriptKind
)

/**
 * Synchronizes Android TextToSpeech directly to the exact displayed AI chat response.
 * - Preserves exact sentence and word order (strips only non-speakable emojis & markdown tokens).
 * - Automatically detects Bangla, English, Hindi, Arabic, and mixed Bangla-English text.
 * - Speaks one script-coherent segment at a time so locale switching never scrambles audio.
 * - Supports Play, Pause (exact word/character offset), Resume, Stop, Replay, Speed, Volume.
 * - Applies subtle pitch/rate personality delivery without changing a single spoken word.
 * - Guards against duplicate speech with generation tokens and message IDs.
 */
class ExactTtsController(
    context: Context,
    private val defaultPreferredLanguage: () -> String,
    private val onStateChanged: (TtsPlaybackState) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val tokenCounter = AtomicLong(0L)

    @Volatile
    private var ttsReady = false

    @Volatile
    private var activeToken = 0L

    private var speechRate: Float = 1.0f
    private var speechPitch: Float = 1.0f
    private var speechVolume: Float = 1.0f
    private var activePersonality: ChatPersonality = ChatPersonality.FRIENDLY
    private var activeVoiceStyle: VoiceStylePreset = VoiceStylePreset.FRIENDLY_GIRL
    private var preferredEngineVoiceName: String = ""
    private var overridePreviewPreset: VoiceStylePreset? = null
    private var overridePreviewEngineVoice: String? = null

    private var currentMessageId: String? = null
    private var currentOriginalText: String = ""
    private var currentSegments: List<SpeechSegment> = emptyList()
    private var currentSegmentIndex: Int = 0
    private var currentSegmentCharOffset: Int = 0
    private var lastObservedRangeStart: Int = 0
    private var currentStatus: TtsStatus = TtsStatus.IDLE
    private var currentWarning: String? = null
    private var currentLocaleLabel: String = ""
    private var installedVoicesSnapshot: List<InstalledTtsVoiceInfo> = emptyList()

    private val spokenMessageIds = mutableSetOf<String>()
    private val voiceCache = mutableMapOf<String, Voice?>()

    private val tts: TextToSpeech = TextToSpeech(context.applicationContext) { status ->
        if (status == TextToSpeech.SUCCESS) {
            ttsReady = true
            configureListener()
            refreshInstalledVoices()
            applyLocaleForScript(defaultScriptFromLanguage(defaultPreferredLanguage()))
            emitState()
        } else {
            ttsReady = false
            currentWarning = "Text-to-Speech engine failed to initialize on this device."
            emitState()
        }
    }

    fun refreshInstalledVoices(): List<InstalledTtsVoiceInfo> {
        if (!ttsReady) return emptyList()
        installedVoicesSnapshot = try {
            InstalledVoiceInspector.inspectAll(tts.voices)
        } catch (_: Exception) {
            emptyList()
        }
        voiceCache.clear()
        return installedVoicesSnapshot
    }

    private fun configureListener() {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                val parsedToken = parseToken(utteranceId) ?: return
                if (parsedToken != activeToken) return
                mainHandler.post {
                    if (parsedToken == activeToken && currentStatus != TtsStatus.PAUSED) {
                        currentStatus = TtsStatus.SPEAKING
                        emitState()
                    }
                }
            }

            override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                val parsedToken = parseToken(utteranceId) ?: return
                if (parsedToken != activeToken) return
                lastObservedRangeStart = (currentSegmentCharOffset + start).coerceAtLeast(0)
            }

            override fun onDone(utteranceId: String?) {
                val parsedToken = parseToken(utteranceId) ?: return
                if (parsedToken != activeToken) return
                mainHandler.post {
                    if (parsedToken != activeToken || currentStatus == TtsStatus.PAUSED) return@post
                    val nextIndex = currentSegmentIndex + 1
                    if (nextIndex < currentSegments.size) {
                        currentSegmentIndex = nextIndex
                        currentSegmentCharOffset = 0
                        lastObservedRangeStart = 0
                        speakActiveSegment(parsedToken)
                    } else {
                        overridePreviewPreset = null
                        overridePreviewEngineVoice = null
                        currentStatus = TtsStatus.IDLE
                        currentSegmentIndex = 0
                        currentSegmentCharOffset = 0
                        lastObservedRangeStart = 0
                        emitState()
                    }
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                handleSegmentError(utteranceId)
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                handleSegmentError(utteranceId)
            }
        })
    }

    private fun handleSegmentError(utteranceId: String?) {
        val parsedToken = parseToken(utteranceId) ?: return
        if (parsedToken != activeToken) return
        mainHandler.post {
            if (parsedToken != activeToken) return@post
            overridePreviewPreset = null
            overridePreviewEngineVoice = null
            currentStatus = TtsStatus.IDLE
            currentWarning = "Unable to play speech for this response."
            emitState()
        }
    }

    private fun parseToken(utteranceId: String?): Long? {
        if (utteranceId == null || !utteranceId.startsWith(UTTERANCE_PREFIX)) return null
        return utteranceId.removePrefix(UTTERANCE_PREFIX).substringBefore("_").toLongOrNull()
    }

    fun updateSettings(
        speed: Float,
        volume: Float,
        personality: ChatPersonality,
        pitch: Float = speechPitch,
        voiceStyle: VoiceStylePreset = activeVoiceStyle,
        engineVoiceName: String = preferredEngineVoiceName
    ) {
        speechRate = speed.coerceIn(0.6f, 1.8f)
        speechPitch = pitch.coerceIn(0.7f, 1.35f)
        speechVolume = volume.coerceIn(0f, 1f)
        activePersonality = personality
        activeVoiceStyle = voiceStyle
        if (preferredEngineVoiceName != engineVoiceName) {
            preferredEngineVoiceName = engineVoiceName
            voiceCache.clear()
        }
        if (ttsReady) {
            applyDeliveryParams()
        }
    }

    /**
     * Plays a real TTS preview for a voice preset or specific installed device voice.
     * Always stops any prior preview/speech immediately so voices never overlap.
     */
    fun previewVoice(
        preset: VoiceStylePreset,
        engineVoiceName: String? = null,
        previewText: String = preset.previewSample
    ) {
        if (!ttsReady) {
            currentWarning = "Voice engine is still starting up. Please try again in a moment."
            emitState()
            return
        }
        val previewId = if (!engineVoiceName.isNullOrBlank()) {
            "preview_engine_$engineVoiceName"
        } else {
            "preview_preset_${preset.id}"
        }
        overridePreviewPreset = preset
        overridePreviewEngineVoice = engineVoiceName?.takeIf { it.isNotBlank() }
        voiceCache.clear()
        speakExact(messageId = previewId, rawText = previewText)
    }

    fun hasSpokenMessage(messageId: String): Boolean =
        messageId.isNotBlank() && spokenMessageIds.contains(messageId)

    fun markMessageSeenWithoutSpeaking(messageId: String) {
        if (messageId.isNotBlank()) {
            spokenMessageIds.add(messageId)
        }
    }

    fun resetSeenMessages() {
        spokenMessageIds.clear()
    }

    /**
     * Automatically speaks a newly arrived AI message once, preventing duplicate speech.
     */
    fun speakNewAiResponseOnce(
        messageId: String,
        exactMessageText: String,
        voiceEnabled: Boolean
    ) {
        if (!voiceEnabled) return
        if (messageId.isNotBlank() && spokenMessageIds.contains(messageId)) return
        if (exactMessageText.isBlank()) return
        if (messageId.isNotBlank()) spokenMessageIds.add(messageId)
        speakExact(messageId = messageId.ifBlank { null }, rawText = exactMessageText)
    }

    /**
     * Immediately stops any previous speech and speaks the exact displayed message from word 1.
     */
    fun speakExact(messageId: String?, rawText: String) {
        if (!ttsReady) {
            currentWarning = "Voice engine is still starting up. Please try again in a moment."
            emitState()
            return
        }
        val exactText = prepareExactSpokenText(rawText)
        if (exactText.isEmpty()) {
            currentWarning = "No speakable text in this message."
            emitState()
            return
        }

        // Always stop any previous playback first so utterances never overlap
        val newToken = tokenCounter.incrementAndGet()
        activeToken = newToken
        tts.stop()

        if (!messageId.isNullOrBlank()) {
            spokenMessageIds.add(messageId)
        }

        if (messageId?.startsWith("preview_") != true) {
            overridePreviewPreset = null
            overridePreviewEngineVoice = null
            voiceCache.clear()
        }
        currentMessageId = messageId
        currentOriginalText = exactText
        currentSegments = segmentByScript(exactText, defaultScriptFromLanguage(defaultPreferredLanguage()))
        currentSegmentIndex = 0
        currentSegmentCharOffset = 0
        lastObservedRangeStart = 0
        currentWarning = null
        currentStatus = TtsStatus.SPEAKING

        speakActiveSegment(newToken)
    }

    fun pause() {
        if (currentStatus != TtsStatus.SPEAKING) return
        // Advance token first so tts.stop() callbacks cannot trigger IDLE or next segment
        activeToken = tokenCounter.incrementAndGet()
        currentSegmentCharOffset = lastObservedRangeStart
        tts.stop()
        currentStatus = TtsStatus.PAUSED
        emitState()
    }

    fun resume() {
        if (!ttsReady || currentStatus != TtsStatus.PAUSED || currentSegments.isEmpty()) return
        val newToken = tokenCounter.incrementAndGet()
        activeToken = newToken
        currentStatus = TtsStatus.SPEAKING
        currentWarning = null
        speakActiveSegment(newToken)
    }

    fun replay() {
        if (currentOriginalText.isNotBlank()) {
            speakExact(currentMessageId, currentOriginalText)
        }
    }

    fun stop() {
        activeToken = tokenCounter.incrementAndGet()
        overridePreviewPreset = null
        overridePreviewEngineVoice = null
        if (ttsReady) {
            tts.stop()
        }
        currentStatus = TtsStatus.IDLE
        currentMessageId = null
        currentSegmentIndex = 0
        currentSegmentCharOffset = 0
        lastObservedRangeStart = 0
        currentLocaleLabel = ""
        emitState()
    }

    fun release() {
        activeToken = tokenCounter.incrementAndGet()
        try {
            tts.stop()
            tts.shutdown()
        } catch (_: Exception) {
            // Engine already released
        }
    }

    private fun speakActiveSegment(token: Long) {
        if (!ttsReady || currentSegmentIndex !in currentSegments.indices) {
            currentStatus = TtsStatus.IDLE
            emitState()
            return
        }

        val segment = currentSegments[currentSegmentIndex]
        val fullSegmentText = segment.text
        val startOffset = currentSegmentCharOffset.coerceIn(0, fullSegmentText.length)
        var textToSpeak = fullSegmentText.substring(startOffset)

        // Snap backward only if mid-word isn't blank so we don't slice a word awkwardly
        if (startOffset > 0 && textToSpeak.isNotEmpty() && !textToSpeak.first().isWhitespace() && !fullSegmentText[startOffset - 1].isWhitespace()) {
            val prevBoundary = fullSegmentText.lastIndexOf(' ', startOffset - 1)
            val wordStart = if (prevBoundary >= 0) prevBoundary + 1 else 0
            currentSegmentCharOffset = wordStart
            textToSpeak = fullSegmentText.substring(wordStart)
        }

        if (textToSpeak.isBlank()) {
            val nextIndex = currentSegmentIndex + 1
            if (nextIndex < currentSegments.size) {
                currentSegmentIndex = nextIndex
                currentSegmentCharOffset = 0
                lastObservedRangeStart = 0
                speakActiveSegment(token)
            } else {
                currentStatus = TtsStatus.IDLE
                emitState()
            }
            return
        }

        applyLocaleForScript(segment.script)
        applyDeliveryParams()

        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, speechVolume.coerceIn(0f, 1f))
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "$UTTERANCE_PREFIX${token}_$currentSegmentIndex")
        }
        val utteranceId = "$UTTERANCE_PREFIX${token}_$currentSegmentIndex"
        val result = tts.speak(textToSpeak, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        if (result == TextToSpeech.ERROR) {
            currentStatus = TtsStatus.IDLE
            currentWarning = "Could not start speech playback."
        }
        emitState()
    }

    private fun applyDeliveryParams() {
        val style = overridePreviewPreset ?: activeVoiceStyle
        val profile = activePersonality.voiceProfile()
        // For previews, use the preset directly without personality shift so the user hears the exact style.
        val isPreview = overridePreviewPreset != null
        val effectiveRate = if (isPreview) {
            (speechRate * style.rateMultiplier).coerceIn(0.55f, 1.9f)
        } else {
            (speechRate * style.rateMultiplier * profile.rateFactor).coerceIn(0.55f, 1.9f)
        }
        val effectivePitch = if (isPreview) {
            (speechPitch * style.pitchMultiplier).coerceIn(0.70f, 1.40f)
        } else {
            (speechPitch * style.pitchMultiplier * ((profile.pitch + 1.0f) / 2f)).coerceIn(0.70f, 1.40f)
        }
        tts.setSpeechRate(effectiveRate)
        tts.setPitch(effectivePitch)
    }

    private fun applyLocaleForScript(script: ScriptKind) {
        val effectiveStyle = overridePreviewPreset ?: activeVoiceStyle
        val explicitVoiceName = overridePreviewEngineVoice ?: preferredEngineVoiceName.takeIf { it.isNotBlank() }

        // If user explicitly picked a real installed device voice compatible with the segment script, honor it first
        if (!explicitVoiceName.isNullOrBlank()) {
            val matched = try {
                tts.voices.orEmpty().firstOrNull { it.name == explicitVoiceName }
            } catch (_: Exception) {
                null
            }
            val scriptMatches = when (script) {
                ScriptKind.BANGLA -> matched?.locale?.language.equals("bn", ignoreCase = true)
                ScriptKind.HINDI -> matched?.locale?.language.equals("hi", ignoreCase = true)
                ScriptKind.ARABIC -> matched?.locale?.language.equals("ar", ignoreCase = true)
                ScriptKind.LATIN -> matched?.locale?.language.equals("en", ignoreCase = true) ||
                    matched?.locale?.language.equals("es", ignoreCase = true) ||
                    matched?.locale?.language.equals("fr", ignoreCase = true)
            }
            if (matched != null && scriptMatches) {
                tts.language = matched.locale
                tts.voice = matched
                currentLocaleLabel = matched.locale.toLanguageTag()
                return
            }
        }

        val candidates: List<Locale> = when (script) {
            ScriptKind.BANGLA -> listOf(Locale("bn", "BD"), Locale("bn", "IN"))
            ScriptKind.HINDI -> listOf(Locale("hi", "IN"))
            ScriptKind.ARABIC -> listOf(Locale("ar", "SA"), Locale("ar"))
            ScriptKind.LATIN -> if (effectiveStyle == VoiceStylePreset.ENGLISH_FEMALE) {
                listOf(Locale.UK, Locale.US, Locale.ENGLISH)
            } else {
                listOf(Locale.US, Locale.UK, Locale.ENGLISH)
            }
        }

        for (candidate in candidates) {
            val availability = tts.isLanguageAvailable(candidate)
            if (availability >= TextToSpeech.LANG_AVAILABLE) {
                tts.language = candidate
                pickBestVoice(candidate)?.let { tts.voice = it }
                currentLocaleLabel = when (script) {
                    ScriptKind.BANGLA -> if (candidate.country.equals("BD", ignoreCase = true)) "বাংলা (BD)" else "বাংলা (${candidate.country})"
                    ScriptKind.HINDI -> "हिन्दी"
                    ScriptKind.ARABIC -> "العربية"
                    ScriptKind.LATIN -> if (candidate.country.equals("GB", ignoreCase = true)) "English (UK)" else "English"
                }
                return
            }
        }

        // Graceful fallback if device lacks e.g. Bangla voice pack
        currentLocaleLabel = when (script) {
            ScriptKind.BANGLA -> "Bangla voice unavailable"
            ScriptKind.HINDI -> "Hindi voice unavailable"
            ScriptKind.ARABIC -> "Arabic voice unavailable"
            ScriptKind.LATIN -> "English"
        }
        if (script == ScriptKind.BANGLA && currentWarning == null) {
            currentWarning = "Bangla voice pack is not installed on this device. Install Bangla in Android Settings → Text-to-Speech."
        }
        if (tts.isLanguageAvailable(Locale.US) >= TextToSpeech.LANG_AVAILABLE) {
            tts.language = Locale.US
            pickBestVoice(Locale.US)?.let { tts.voice = it }
        }
    }

    private fun pickBestVoice(locale: Locale): Voice? {
        val key = locale.toLanguageTag()
        if (voiceCache.containsKey(key)) return voiceCache[key]
        val best = try {
            val voices = tts.voices.orEmpty()
            voices
                .filter { v ->
                    v.locale != null &&
                        v.locale.language.equals(locale.language, ignoreCase = true) &&
                        !v.isNetworkConnectionRequired
                }
                .sortedWith(
                    compareByDescending<Voice> { it.locale.country.equals(locale.country, ignoreCase = true) }
                        .thenByDescending { InstalledVoiceInspector.detectGenderHint(it) == VoiceGenderHint.CONFIRMED_FEMALE }
                        .thenByDescending { it.name.contains("neural", ignoreCase = true) || it.name.contains("natural", ignoreCase = true) }
                        .thenByDescending { it.quality }
                        .thenBy { it.latency }
                )
                .firstOrNull()
        } catch (_: Exception) {
            null
        }
        voiceCache[key] = best
        return best
    }

    private fun emitState() {
        val activeName = try {
            if (ttsReady) tts.voice?.name.orEmpty() else ""
        } catch (_: Exception) {
            ""
        }
        val snapshot = TtsPlaybackState(
            status = currentStatus,
            activeMessageId = currentMessageId,
            activeText = currentOriginalText,
            activeLocaleLabel = currentLocaleLabel,
            currentSegmentIndex = currentSegmentIndex,
            totalSegments = currentSegments.size,
            isReady = ttsReady,
            warningMessage = currentWarning,
            activeVoiceName = activeName,
            installedVoices = installedVoicesSnapshot
        )
        mainHandler.post { onStateChanged(snapshot) }
    }

    companion object {
        private const val UTTERANCE_PREFIX = "FARU_AI_RESPONSE_"

        /**
         * Preserves the EXACT sentence structure, word order, and punctuation of the displayed
         * AI message while stripping only non-speakable emojis and markdown formatting symbols.
         */
        fun prepareExactSpokenText(rawText: String): String {
            if (rawText.isBlank()) return ""
            val sb = StringBuilder(rawText.length)
            var i = 0
            while (i < rawText.length) {
                val cp = rawText.codePointAt(i)
                val charCount = Character.charCount(cp)
                if (!isEmojiOrNonSpeakableSymbol(cp)) {
                    sb.appendCodePoint(cp)
                }
                i += charCount
            }

            // Strip markdown formatting characters without changing any words or punctuation order
            return sb.toString()
                .replace(Regex("```[a-zA-Z0-9]*"), "")
                .replace("`", "")
                .replace(Regex("\\*{1,3}"), "")
                .replace(Regex("(?m)^#{1,6}\\s+"), "")
                .replace(Regex("\\r?\\n+"), ". ")
                .replace(Regex("\\.\\.\\.+"), "…")
                .replace(Regex("\\.\\s+\\."), ".")
                .replace(Regex("[ \\t]+"), " ")
                .trim()
        }

        private fun isEmojiOrNonSpeakableSymbol(cp: Int): Boolean {
            // Variation selectors, ZWJ, skin-tone modifiers, regional indicators
            if (cp == 0xFE0F || cp == 0xFE0E || cp == 0x200D || cp == 0x20E3) return true
            if (cp in 0x1F1E6..0x1F1FF) return true // Flags
            if (cp in 0x1F3FB..0x1F3FF) return true // Skin tones
            if (cp in 0x1F000..0x1FAFF) return true // Core emoji blocks (faces, hearts, objects)
            if (cp in 0x2600..0x27BF) return true   // Misc symbols & dingbats (❤️, ✨, ☀️)
            if (cp in 0x2B00..0x2BFF) return true   // Arrows / stars
            if (cp in 0x2300..0x23FF) return true   // Clocks / UI symbols
            if (cp in 0x2190..0x21FF) return true   // Arrows
            return false
        }

        private fun defaultScriptFromLanguage(lang: String): ScriptKind = when {
            lang.startsWith("বাংলা") -> ScriptKind.BANGLA
            lang.startsWith("हिन्दी") -> ScriptKind.HINDI
            lang.startsWith("العربية") -> ScriptKind.ARABIC
            else -> ScriptKind.LATIN
        }

        private fun detectCharScript(ch: Char): ScriptKind? = when (ch) {
            in '\u0980'..'\u09FF' -> ScriptKind.BANGLA
            in '\u0900'..'\u097F' -> ScriptKind.HINDI
            in '\u0600'..'\u06FF' -> ScriptKind.ARABIC
            in 'A'..'Z', in 'a'..'z' -> ScriptKind.LATIN
            else -> null
        }

        /**
         * Splits text into script-coherent contiguous segments while preserving
         * exact word order, digits, punctuation, and natural pauses.
         */
        private fun segmentByScript(text: String, defaultScript: ScriptKind): List<SpeechSegment> {
            val segments = mutableListOf<SpeechSegment>()
            val buffer = StringBuilder()
            var currentScript: ScriptKind? = null

            for (ch in text) {
                val detected = detectCharScript(ch)
                if (detected == null) {
                    // Neutral char (space, digit, punctuation, danda ।): keep attached to current segment
                    buffer.append(ch)
                } else {
                    if (currentScript == null) {
                        currentScript = detected
                        buffer.append(ch)
                    } else if (detected == currentScript) {
                        buffer.append(ch)
                    } else {
                        // Script switch (e.g. English -> Bangla or Bangla -> English)
                        val flushed = buffer.toString()
                        if (flushed.isNotBlank()) {
                            segments.add(SpeechSegment(flushed, currentScript))
                        }
                        buffer.clear()
                        buffer.append(ch)
                        currentScript = detected
                    }
                }
            }

            if (buffer.isNotEmpty()) {
                val tail = buffer.toString()
                if (tail.isNotBlank()) {
                    segments.add(SpeechSegment(tail, currentScript ?: defaultScript))
                }
            }

            return if (segments.isEmpty()) listOf(SpeechSegment(text, defaultScript)) else segments
        }
    }
}
