package com.example.audio

import android.speech.tts.Voice
import java.util.Locale

enum class VoiceStylePreset(
    val id: String,
    val emoji: String,
    val displayName: String,
    val styleDescription: String,
    val languageLabel: String,
    val preferredLanguageTag: String?,
    val pitchMultiplier: Float,
    val rateMultiplier: Float,
    val previewSample: String
) {
    SWEET_GIRL(
        id = "sweet_girl",
        emoji = "🌸",
        displayName = "Sweet Girl Voice",
        styleDescription = "Soft, sweet and gentle",
        languageLabel = "English & বাংলা",
        preferredLanguageTag = null,
        pitchMultiplier = 1.09f,
        rateMultiplier = 0.94f,
        previewSample = "Hello! I am FARU AI, speaking in a soft, sweet, and gentle voice just for you."
    ),
    CUTE_GIRL(
        id = "cute_girl",
        emoji = "💗",
        displayName = "Cute Girl Voice",
        styleDescription = "Cute and cheerful",
        languageLabel = "English & বাংলা",
        preferredLanguageTag = null,
        pitchMultiplier = 1.15f,
        rateMultiplier = 1.04f,
        previewSample = "Hi there! Feeling bright and cheerful today? Let's have a fun chat together!"
    ),
    ELEGANT_GIRL(
        id = "elegant_girl",
        emoji = "👑",
        displayName = "Elegant Girl Voice",
        styleDescription = "Elegant and graceful",
        languageLabel = "English & বাংলা",
        preferredLanguageTag = null,
        pitchMultiplier = 0.98f,
        rateMultiplier = 0.91f,
        previewSample = "Good day. It is always a pleasure assisting you with poise and clarity."
    ),
    CARING_GIRL(
        id = "caring_girl",
        emoji = "🥰",
        displayName = "Caring Girl Voice",
        styleDescription = "Warm and caring",
        languageLabel = "English & বাংলা",
        preferredLanguageTag = null,
        pitchMultiplier = 0.96f,
        rateMultiplier = 0.90f,
        previewSample = "I am right here whenever you need a warm, supportive listener. How are you feeling?"
    ),
    ROMANTIC_STYLE(
        id = "romantic_style",
        emoji = "🎀",
        displayName = "Romantic Style Voice",
        styleDescription = "Gentle and expressive",
        languageLabel = "English & বাংলা",
        preferredLanguageTag = null,
        pitchMultiplier = 0.95f,
        rateMultiplier = 0.88f,
        previewSample = "Hello Sayem! কেমন আছো? Every moment talking with you feels special."
    ),
    FRIENDLY_GIRL(
        id = "friendly_girl",
        emoji = "😊",
        displayName = "Friendly Girl Voice",
        styleDescription = "Natural and friendly",
        languageLabel = "English & বাংলা",
        preferredLanguageTag = null,
        pitchMultiplier = 1.03f,
        rateMultiplier = 1.00f,
        previewSample = "Hey friend! Ready whenever you are—let's get things done together."
    ),
    PROFESSIONAL_FEMALE(
        id = "professional_female",
        emoji = "✨",
        displayName = "Professional Female Voice",
        styleDescription = "Clear and confident",
        languageLabel = "English & বাংলা",
        preferredLanguageTag = null,
        pitchMultiplier = 0.94f,
        rateMultiplier = 0.98f,
        previewSample = "Welcome. I am ready to deliver clear, accurate, and well-structured assistance."
    ),
    SOFT_NIGHT(
        id = "soft_night",
        emoji = "🌙",
        displayName = "Soft Night Voice",
        styleDescription = "Calm and soothing",
        languageLabel = "English & বাংলা",
        preferredLanguageTag = null,
        pitchMultiplier = 0.90f,
        rateMultiplier = 0.84f,
        previewSample = "Take a slow breath and relax. I am speaking softly to help you unwind tonight."
    ),
    BANGLADESHI_FEMALE(
        id = "bangladeshi_female",
        emoji = "🇧🇩",
        displayName = "Bangladeshi Female Voice",
        styleDescription = "Natural Bangla pronunciation",
        languageLabel = "বাংলা (bn-BD)",
        preferredLanguageTag = "bn-BD",
        pitchMultiplier = 1.01f,
        rateMultiplier = 0.96f,
        previewSample = "হ্যালো! আমি ফারু এআই। কেমন আছো তুমি?"
    ),
    ENGLISH_FEMALE(
        id = "english_female",
        emoji = "🇬🇧",
        displayName = "English Female Voice",
        styleDescription = "Clear English pronunciation",
        languageLabel = "English (en-GB)",
        preferredLanguageTag = "en-GB",
        pitchMultiplier = 1.00f,
        rateMultiplier = 0.98f,
        previewSample = "Hello! I am FARU AI, here to assist you with clear English pronunciation."
    );

    companion object {
        fun fromId(raw: String?): VoiceStylePreset =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: FRIENDLY_GIRL
    }
}

enum class VoiceGenderHint(val label: String) {
    CONFIRMED_FEMALE("Metadata: Female"),
    CONFIRMED_MALE("Metadata: Male"),
    UNSPECIFIED("Gender not specified by device TTS")
}

data class InstalledTtsVoiceInfo(
    val name: String,
    val displayLabel: String,
    val localeTag: String,
    val languageDisplayName: String,
    val country: String,
    val qualityScore: Int,
    val isOffline: Boolean,
    val genderHint: VoiceGenderHint
)

data class PresetAvailabilityInfo(
    val isPlayable: Boolean,
    val isExactLocaleAvailable: Boolean,
    val badgeText: String,
    val detailNote: String?,
    val matchedVoiceName: String? = null
)

object InstalledVoiceInspector {

    fun detectGenderHint(voice: Voice): VoiceGenderHint {
        val rawName = voice.name.lowercase(Locale.ROOT)
        val featureText = voice.features.orEmpty().joinToString(" ").lowercase(Locale.ROOT)
        val combined = "$rawName $featureText"

        // Check explicit metadata keywords first (avoid matching "male" inside "female")
        if (combined.contains("female") || combined.contains("gender=female") || combined.contains("gender:female")) {
            return VoiceGenderHint.CONFIRMED_FEMALE
        }
        if (Regex("\\bmale\\b").containsMatchIn(combined) || combined.contains("gender=male") || combined.contains("gender:male")) {
            return VoiceGenderHint.CONFIRMED_MALE
        }
        // Only classify when clearly marked as female/male by provider/engine feature strings
        return VoiceGenderHint.UNSPECIFIED
    }

    fun inspectAll(voices: Set<Voice>?): List<InstalledTtsVoiceInfo> {
        if (voices.isNullOrEmpty()) return emptyList()
        return voices
            .filter { it.locale != null }
            .map { voice ->
                val locale = voice.locale
                val gender = detectGenderHint(voice)
                val friendlyLang = buildString {
                    append(locale.getDisplayLanguage(Locale.ENGLISH).replaceFirstChar { it.uppercase() })
                    if (locale.country.isNotBlank()) {
                        append(" (${locale.country.uppercase(Locale.ROOT)})")
                    }
                }
                val shortId = voice.name
                    .substringAfterLast("#")
                    .substringAfterLast("-")
                    .replaceFirstChar { it.uppercase() }
                    .take(18)
                val label = "$friendlyLang • $shortId"
                InstalledTtsVoiceInfo(
                    name = voice.name,
                    displayLabel = label,
                    localeTag = locale.toLanguageTag(),
                    languageDisplayName = friendlyLang,
                    country = locale.country.uppercase(Locale.ROOT),
                    qualityScore = voice.quality,
                    isOffline = !voice.isNetworkConnectionRequired,
                    genderHint = gender
                )
            }
            .sortedWith(
                compareByDescending<InstalledTtsVoiceInfo> { it.localeTag.startsWith("bn") || it.localeTag.startsWith("en") }
                    .thenByDescending { it.genderHint == VoiceGenderHint.CONFIRMED_FEMALE }
                    .thenByDescending { it.isOffline }
                    .thenByDescending { it.qualityScore }
                    .thenBy { it.languageDisplayName }
            )
    }

    fun evaluatePreset(
        preset: VoiceStylePreset,
        installed: List<InstalledTtsVoiceInfo>,
        preferredEngineVoiceName: String?
    ): PresetAvailabilityInfo {
        if (installed.isEmpty()) {
            return PresetAvailabilityInfo(
                isPlayable = false,
                isExactLocaleAvailable = false,
                badgeText = "Loading / Unavailable",
                detailNote = "No installed TTS voices detected yet on this device."
            )
        }

        val customVoice = preferredEngineVoiceName?.takeIf { it.isNotBlank() }?.let { name ->
            installed.firstOrNull { it.name == name }
        }

        if (preset == VoiceStylePreset.BANGLADESHI_FEMALE) {
            val exactBd = installed.firstOrNull { it.localeTag.equals("bn-BD", ignoreCase = true) }
            val anyBn = installed.firstOrNull { it.localeTag.startsWith("bn", ignoreCase = true) }
            return when {
                exactBd != null -> {
                    val genderConfirmed = exactBd.genderHint == VoiceGenderHint.CONFIRMED_FEMALE
                    PresetAvailabilityInfo(
                        isPlayable = true,
                        isExactLocaleAvailable = true,
                        badgeText = if (genderConfirmed) "bn-BD • Female" else "bn-BD • Style Applied",
                        detailNote = if (genderConfirmed) null else "Bangla (BD) voice installed. Gender metadata is not confirmed by this device engine.",
                        matchedVoiceName = exactBd.name
                    )
                }
                anyBn != null -> PresetAvailabilityInfo(
                    isPlayable = true,
                    isExactLocaleAvailable = false,
                    badgeText = "${anyBn.localeTag} Fallback",
                    detailNote = "bn-BD voice not installed. Using ${anyBn.languageDisplayName} voice; install Bangla (Bangladesh) in device TTS settings for native bn-BD.",
                    matchedVoiceName = anyBn.name
                )
                else -> PresetAvailabilityInfo(
                    isPlayable = false,
                    isExactLocaleAvailable = false,
                    badgeText = "Bangla Pack Missing",
                    detailNote = "No Bangla voice pack is installed on this device. Install Bangla in Android Settings → Text-to-Speech."
                )
            }
        }

        if (preset == VoiceStylePreset.ENGLISH_FEMALE) {
            val exactUk = installed.firstOrNull { it.localeTag.equals("en-GB", ignoreCase = true) }
            val anyEn = installed.firstOrNull { it.localeTag.startsWith("en", ignoreCase = true) }
            return when {
                exactUk != null -> {
                    val genderConfirmed = exactUk.genderHint == VoiceGenderHint.CONFIRMED_FEMALE
                    PresetAvailabilityInfo(
                        isPlayable = true,
                        isExactLocaleAvailable = true,
                        badgeText = if (genderConfirmed) "en-GB • Female" else "en-GB • Style Applied",
                        detailNote = if (genderConfirmed) null else "English (UK) voice installed. Gender metadata is not confirmed by this device engine.",
                        matchedVoiceName = exactUk.name
                    )
                }
                anyEn != null -> PresetAvailabilityInfo(
                    isPlayable = true,
                    isExactLocaleAvailable = false,
                    badgeText = "${anyEn.localeTag} Fallback",
                    detailNote = "en-GB voice not installed. Using ${anyEn.languageDisplayName}.",
                    matchedVoiceName = anyEn.name
                )
                else -> PresetAvailabilityInfo(
                    isPlayable = false,
                    isExactLocaleAvailable = false,
                    badgeText = "English Pack Missing",
                    detailNote = "No English voice pack is installed on this device."
                )
            }
        }

        val chosen = customVoice
            ?: installed.firstOrNull { it.localeTag.startsWith("en", ignoreCase = true) && it.genderHint == VoiceGenderHint.CONFIRMED_FEMALE }
            ?: installed.firstOrNull { it.localeTag.startsWith("en", ignoreCase = true) }
            ?: installed.firstOrNull()

        val genderConfirmed = chosen?.genderHint == VoiceGenderHint.CONFIRMED_FEMALE
        return PresetAvailabilityInfo(
            isPlayable = chosen != null,
            isExactLocaleAvailable = chosen != null,
            badgeText = if (genderConfirmed) "Device Female Voice" else "TTS Style Preset",
            detailNote = if (genderConfirmed || chosen == null) null
            else "Uses device voice (${chosen.localeTag}) with tuned pitch & speed; gender metadata is not confirmed by this engine.",
            matchedVoiceName = chosen?.name
        )
    }
}
