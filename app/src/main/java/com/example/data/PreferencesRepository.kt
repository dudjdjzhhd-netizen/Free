package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "faru_preferences")

data class GuestSession(
    val isActive: Boolean = false,
    val guestId: String = "",
    val displayName: String = "Guest",
    val selectedPersonalityId: String = ChatPersonality.FRIENDLY.id,
    val customPersonalityPrompt: String = "",
    val voiceEnabled: Boolean = false
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val DARK_THEME = booleanPreferencesKey("is_dark_theme")
        val PREFERRED_LANGUAGE = stringPreferencesKey("preferred_language")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak_responses")
        val TTS_SPEECH_RATE = floatPreferencesKey("tts_speech_rate")
        val TTS_SPEECH_PITCH = floatPreferencesKey("tts_speech_pitch")
        val TTS_VOLUME = floatPreferencesKey("tts_volume")
        val VOICE_STYLE_ID = stringPreferencesKey("voice_style_id")
        val ENGINE_VOICE_NAME = stringPreferencesKey("engine_voice_name")
        val PENDING_GIFT_ID = stringPreferencesKey("pending_gift_id")
        val IS_GUEST_MODE = booleanPreferencesKey("is_guest_mode")
        val GUEST_SESSION_ID = stringPreferencesKey("guest_session_id")
        val GUEST_DISPLAY_NAME = stringPreferencesKey("guest_display_name")
        val GUEST_PERSONALITY = stringPreferencesKey("guest_personality")
        val GUEST_CUSTOM_PROMPT = stringPreferencesKey("guest_custom_prompt")
        val GUEST_VOICE_ENABLED = booleanPreferencesKey("guest_voice_enabled")
    }

    val preferencesFlow: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        AppPreferences(
            isDarkTheme = prefs[Keys.DARK_THEME] ?: true,
            preferredLanguage = prefs[Keys.PREFERRED_LANGUAGE] ?: "English",
            autoSpeakResponses = prefs[Keys.AUTO_SPEAK] ?: true,
            ttsSpeechRate = (prefs[Keys.TTS_SPEECH_RATE] ?: 1.0f).coerceIn(0.6f, 1.8f),
            ttsSpeechPitch = (prefs[Keys.TTS_SPEECH_PITCH] ?: 1.0f).coerceIn(0.7f, 1.35f),
            ttsVolume = (prefs[Keys.TTS_VOLUME] ?: 1.0f).coerceIn(0f, 1f),
            selectedVoiceStyleId = prefs[Keys.VOICE_STYLE_ID]?.takeIf { it.isNotBlank() } ?: "friendly_girl",
            selectedEngineVoiceName = prefs[Keys.ENGINE_VOICE_NAME].orEmpty()
        )
    }

    fun userPreferencesFlow(userKey: String): Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        val safeKey = userKey.ifBlank { "default" }
        val styleKey = stringPreferencesKey("voice_style_$safeKey")
        val engineKey = stringPreferencesKey("engine_voice_$safeKey")
        val pitchKey = floatPreferencesKey("tts_pitch_$safeKey")
        val rateKey = floatPreferencesKey("tts_rate_$safeKey")
        val volKey = floatPreferencesKey("tts_vol_$safeKey")
        AppPreferences(
            isDarkTheme = prefs[Keys.DARK_THEME] ?: true,
            preferredLanguage = prefs[Keys.PREFERRED_LANGUAGE] ?: "English",
            autoSpeakResponses = prefs[Keys.AUTO_SPEAK] ?: true,
            ttsSpeechRate = (prefs[rateKey] ?: prefs[Keys.TTS_SPEECH_RATE] ?: 1.0f).coerceIn(0.6f, 1.8f),
            ttsSpeechPitch = (prefs[pitchKey] ?: prefs[Keys.TTS_SPEECH_PITCH] ?: 1.0f).coerceIn(0.7f, 1.35f),
            ttsVolume = (prefs[volKey] ?: prefs[Keys.TTS_VOLUME] ?: 1.0f).coerceIn(0f, 1f),
            selectedVoiceStyleId = (prefs[styleKey] ?: prefs[Keys.VOICE_STYLE_ID])?.takeIf { it.isNotBlank() } ?: "friendly_girl",
            selectedEngineVoiceName = prefs[engineKey] ?: prefs[Keys.ENGINE_VOICE_NAME].orEmpty()
        )
    }

    val pendingGiftIdFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.PENDING_GIFT_ID].orEmpty()
    }

    val guestSessionFlow: Flow<GuestSession> = context.dataStore.data.map { prefs ->
        GuestSession(
            isActive = prefs[Keys.IS_GUEST_MODE] ?: false,
            guestId = prefs[Keys.GUEST_SESSION_ID].orEmpty(),
            displayName = prefs[Keys.GUEST_DISPLAY_NAME]?.takeIf { it.isNotBlank() } ?: "Guest",
            selectedPersonalityId = prefs[Keys.GUEST_PERSONALITY] ?: ChatPersonality.FRIENDLY.id,
            customPersonalityPrompt = prefs[Keys.GUEST_CUSTOM_PROMPT].orEmpty(),
            voiceEnabled = prefs[Keys.GUEST_VOICE_ENABLED] ?: false
        )
    }

    suspend fun enterGuestMode(customGuestId: String = ""): String {
        var assignedId = ""
        context.dataStore.edit { prefs ->
            val normalizedCustom = GiftIdUtils.normalize(customGuestId)
            val existingId = prefs[Keys.GUEST_SESSION_ID].orEmpty()
            assignedId = when {
                GiftIdUtils.isValid(normalizedCustom) -> normalizedCustom
                GiftIdUtils.isValid(existingId) -> existingId
                else -> GiftIdUtils.generate()
            }
            prefs[Keys.GUEST_SESSION_ID] = assignedId
            prefs[Keys.IS_GUEST_MODE] = true
            if (prefs[Keys.GUEST_DISPLAY_NAME].isNullOrBlank()) {
                prefs[Keys.GUEST_DISPLAY_NAME] = "Guest"
            }
        }
        return assignedId
    }

    suspend fun exitGuestMode() {
        context.dataStore.edit { prefs ->
            prefs[Keys.IS_GUEST_MODE] = false
        }
    }

    suspend fun setGuestDisplayName(name: String) {
        context.dataStore.edit { prefs ->
            val cleaned = name.trim().take(80)
            prefs[Keys.GUEST_DISPLAY_NAME] = cleaned.ifBlank { "Guest" }
        }
    }

    suspend fun setGuestPersonality(personalityId: String, customPrompt: String? = null) {
        context.dataStore.edit { prefs ->
            prefs[Keys.GUEST_PERSONALITY] = personalityId
            if (customPrompt != null) {
                prefs[Keys.GUEST_CUSTOM_PROMPT] = customPrompt.trim().take(500)
            }
        }
    }

    suspend fun setGuestVoiceEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.GUEST_VOICE_ENABLED] = enabled
        }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setPreferredLanguage(language: String) {
        context.dataStore.edit { it[Keys.PREFERRED_LANGUAGE] = language }
    }

    suspend fun setAutoSpeak(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun setTtsSpeechRate(rate: Float, userKey: String? = null) {
        val clamped = rate.coerceIn(0.6f, 1.8f)
        context.dataStore.edit {
            it[Keys.TTS_SPEECH_RATE] = clamped
            if (!userKey.isNullOrBlank()) {
                it[floatPreferencesKey("tts_rate_$userKey")] = clamped
            }
        }
    }

    suspend fun setTtsSpeechPitch(pitch: Float, userKey: String? = null) {
        val clamped = pitch.coerceIn(0.7f, 1.35f)
        context.dataStore.edit {
            it[Keys.TTS_SPEECH_PITCH] = clamped
            if (!userKey.isNullOrBlank()) {
                it[floatPreferencesKey("tts_pitch_$userKey")] = clamped
            }
        }
    }

    suspend fun setTtsVolume(volume: Float, userKey: String? = null) {
        val clamped = volume.coerceIn(0f, 1f)
        context.dataStore.edit {
            it[Keys.TTS_VOLUME] = clamped
            if (!userKey.isNullOrBlank()) {
                it[floatPreferencesKey("tts_vol_$userKey")] = clamped
            }
        }
    }

    suspend fun setSelectedVoiceProfile(
        styleId: String,
        engineVoiceName: String = "",
        userKey: String? = null
    ) {
        context.dataStore.edit {
            it[Keys.VOICE_STYLE_ID] = styleId
            it[Keys.ENGINE_VOICE_NAME] = engineVoiceName
            if (!userKey.isNullOrBlank()) {
                it[stringPreferencesKey("voice_style_$userKey")] = styleId
                it[stringPreferencesKey("engine_voice_$userKey")] = engineVoiceName
            }
        }
    }

    suspend fun resetVoiceToDefault(userKey: String? = null) {
        context.dataStore.edit {
            it[Keys.VOICE_STYLE_ID] = "friendly_girl"
            it[Keys.ENGINE_VOICE_NAME] = ""
            it[Keys.TTS_SPEECH_RATE] = 1.0f
            it[Keys.TTS_SPEECH_PITCH] = 1.0f
            it[Keys.TTS_VOLUME] = 1.0f
            if (!userKey.isNullOrBlank()) {
                it[stringPreferencesKey("voice_style_$userKey")] = "friendly_girl"
                it[stringPreferencesKey("engine_voice_$userKey")] = ""
                it[floatPreferencesKey("tts_rate_$userKey")] = 1.0f
                it[floatPreferencesKey("tts_pitch_$userKey")] = 1.0f
                it[floatPreferencesKey("tts_vol_$userKey")] = 1.0f
            }
        }
    }

    suspend fun setPendingGiftId(giftId: String) {
        context.dataStore.edit { prefs ->
            val cleaned = giftId.trim().uppercase()
            if (cleaned.isEmpty()) prefs.remove(Keys.PENDING_GIFT_ID)
            else prefs[Keys.PENDING_GIFT_ID] = cleaned
        }
    }
}
