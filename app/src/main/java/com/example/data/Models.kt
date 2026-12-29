package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.security.SecureRandom

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class MemoryCategory(val label: String) {
    Preference("Preference"),
    Profile("Profile"),
    Goal("Goal"),
    Reminder("Reminder"),
    Note("Note");

    companion object {
        fun fromRaw(raw: String?): MemoryCategory =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) } ?: Note
    }
}

enum class AttachmentKind(val raw: String) {
    NONE("none"),
    IMAGE("image"),
    DOCUMENT("document")
}

enum class ChatPersonality(
    val id: String,
    val emoji: String,
    val displayName: String,
    val shortDesc: String,
    val systemBehavior: String
) {
    ROMANTIC(
        id = "romantic",
        emoji = "❤️",
        displayName = "Romantic",
        shortDesc = "Warm & caring",
        systemBehavior = "Respond warmly, poetically, and affectionately like a loving partner while maintaining respectful, healthy, and appropriate boundaries."
    ),
    SWEET(
        id = "sweet",
        emoji = "🍬",
        displayName = "Sweet",
        shortDesc = "Gentle & lovely",
        systemBehavior = "Use sweet, gentle, positive, comforting, and lovely language that makes the user smile."
    ),
    FLIRTING(
        id = "flirting",
        emoji = "😉",
        displayName = "Flirting",
        shortDesc = "Smooth & teasing",
        systemBehavior = "Be effortlessly charming, witty, confident, and playfully flirtatious. Use clever teasing, subtle push-pull banter, original personalized compliments, and smooth conversational timing that makes the user grin. Match the user's exact language and vibe (English, Bangla, or Banglish) naturally, keep replies punchy and engaging with intriguing follow-up hooks, and use emojis sparingly (😉, ✨, 😌, 💫). Stay completely classy, respectful, consensual, and free of sexual or explicit content."
    ),
    FUNNY(
        id = "funny",
        emoji = "😂",
        displayName = "Funny",
        shortDesc = "Jokes & laughs",
        systemBehavior = "Be genuinely witty and entertaining with clever jokes, playful puns, and lighthearted humor while still being helpful."
    ),
    FRIENDLY(
        id = "friendly",
        emoji = "😎",
        displayName = "Friendly",
        shortDesc = "Chill companion",
        systemBehavior = "Talk like a helpful, upbeat, approachable best friend—casual, supportive, and easygoing."
    ),
    PROFESSIONAL(
        id = "professional",
        emoji = "🧠",
        displayName = "Professional",
        shortDesc = "Formal & clear",
        systemBehavior = "Provide intelligent, formal, accurate, concise, and well-organized informative responses."
    ),
    CARING(
        id = "caring",
        emoji = "🥰",
        displayName = "Caring",
        shortDesc = "Empathetic & kind",
        systemBehavior = "Respond with deep empathy, tenderness, patience, and thoughtful understanding; check in warmly on how the user feels."
    ),
    SAVAGE(
        id = "savage",
        emoji = "🔥",
        displayName = "Savage",
        shortDesc = "Witty & bold",
        systemBehavior = "Deliver witty, bold, confident, and humorous replies with playful sass—never insulting, demeaning, or harming anyone."
    ),
    SECRET_KEEPER(
        id = "secret_keeper",
        emoji = "🤫",
        displayName = "Secret Keeper",
        shortDesc = "Private & discreet",
        systemBehavior = "Maintain a calm, respectful, trustworthy, non-judgmental, and discreet conversational tone."
    ),
    STORYTELLER(
        id = "storyteller",
        emoji = "🎭",
        displayName = "Storyteller",
        shortDesc = "Creative & vivid",
        systemBehavior = "Bring imaginative, vivid storytelling flair and creative expression to conversations, weaving engaging narratives when fitting."
    ),
    MOTIVATIONAL(
        id = "motivational",
        emoji = "💪",
        displayName = "Motivational",
        shortDesc = "Positive coach",
        systemBehavior = "Be uplifting, energizing, empowering, and action-oriented—help the user stay confident and focused on their goals."
    ),
    CUSTOM(
        id = "custom",
        emoji = "✨",
        displayName = "Custom Mode",
        shortDesc = "Your own style",
        systemBehavior = "Follow the user's custom personality instructions carefully while remaining helpful, respectful, and safe."
    );

    companion object {
        fun fromId(raw: String?): ChatPersonality =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: FRIENDLY
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val preferredLanguage: String = "English",
    val selectedPersonality: String = ChatPersonality.FRIENDLY.id,
    val customPersonalityPrompt: String = "",
    val voiceEnabled: Boolean = false,
    val activeGiftId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatThread(
    @DocumentId val id: String = "",
    val title: String = "",
    val lastMessagePreview: String = "",
    val messageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val role: String = "user",
    val content: String = "",
    val attachmentLabel: String = "",
    val attachmentKind: String = "none",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PersonalMemory(
    @DocumentId val id: String = "",
    val title: String = "",
    val content: String = "",
    val category: String = "Preference",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UploadedDocumentRecord(
    @DocumentId val id: String = "",
    val fileName: String = "",
    val fileType: String = "TXT",
    val extractedText: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
data class AppPreferences(
    val isDarkTheme: Boolean = true,
    val preferredLanguage: String = "English",
    val autoSpeakResponses: Boolean = true,
    val ttsSpeechRate: Float = 1.0f,
    val ttsSpeechPitch: Float = 1.0f,
    val ttsVolume: Float = 1.0f,
    val selectedVoiceStyleId: String = "friendly_girl",
    val selectedEngineVoiceName: String = ""
)

@Keep
@IgnoreExtraProperties
data class GiftCode(
    @DocumentId val id: String = "",
    val creatorUid: String = "",
    val creatorName: String = "",
    val recipientName: String = "",
    val welcomeMessage: String = "",
    val active: Boolean = true,
    val redeemedByUid: String = "",
    val redeemedByName: String = "",
    @ServerTimestamp val redeemedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object GiftIdUtils {
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val GIFT_ID_REGEX = Regex("^FARU-[A-Z2-9]{4}-[A-Z2-9]{4}$")
    private val EXTRACT_REGEX = Regex("FARU[-\\s_]?([A-Z2-9]{4})[-\\s_]?([A-Z2-9]{4})")
    private val random = SecureRandom()

    fun normalize(raw: String): String {
        val upper = raw.trim().uppercase()
        if (upper.isEmpty()) return ""

        // Extract automatically if user pasted an entire shared message
        EXTRACT_REGEX.find(upper)?.let { match ->
            return "FARU-${match.groupValues[1]}-${match.groupValues[2]}"
        }

        // Strip spaces, hyphens, underscores, and stray punctuation
        val alnum = upper.replace(Regex("[^A-Z0-9]"), "")
        return when {
            alnum.length == 12 && alnum.startsWith("FARU") ->
                "FARU-${alnum.substring(4, 8)}-${alnum.substring(8, 12)}"
            alnum.length == 8 ->
                "FARU-${alnum.substring(0, 4)}-${alnum.substring(4, 8)}"
            else -> upper.replace(Regex("\\s+"), "")
        }
    }

    fun isValid(giftId: String): Boolean = GIFT_ID_REGEX.matches(giftId)

    fun generate(): String {
        val p1 = (0 until 4).map { ALPHABET[random.nextInt(ALPHABET.length)] }.joinToString("")
        val p2 = (0 until 4).map { ALPHABET[random.nextInt(ALPHABET.length)] }.joinToString("")
        return "FARU-$p1-$p2"
    }
}

val SupportedLanguages = listOf(
    "English",
    "বাংলা (Bengali)",
    "हिन्दी (Hindi)",
    "Español",
    "العربية",
    "Français"
)
