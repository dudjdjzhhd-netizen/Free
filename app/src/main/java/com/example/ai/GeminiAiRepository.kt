package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.ChatMessage
import com.example.data.ChatPersonality
import com.example.data.PersonalMemory
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

enum class ImageAspectPreset(val label: String, val ratio: AspectRatio) {
    SQUARE("1:1", AspectRatio.SQUARE_1x1),
    PORTRAIT("9:16", AspectRatio.PORTRAIT_9x16),
    LANDSCAPE("16:9", AspectRatio.LANDSCAPE_16x9)
}

class GeminiAiRepository {

    private fun buildSystemPrompt(
        userName: String,
        preferredLanguage: String,
        memories: List<PersonalMemory>,
        personality: ChatPersonality = ChatPersonality.FRIENDLY,
        customPersonalityPrompt: String = ""
    ): String {
        val memorySection = if (memories.isNotEmpty()) {
            buildString {
                appendLine("\nPersonal memories saved by the user (use naturally when relevant):")
                memories.take(15).forEach { mem ->
                    appendLine("- [${mem.category}] ${mem.title}: ${mem.content}")
                }
            }
        } else {
            ""
        }
        val personalityInstruction = when {
            personality == ChatPersonality.CUSTOM && customPersonalityPrompt.isNotBlank() ->
                "ACTIVE PERSONALITY MODE: Custom Mode.\nUser instructions: ${customPersonalityPrompt.trim().take(500)}\nAlways apply these style instructions while maintaining safety, respect, and helpfulness."
            personality == ChatPersonality.FLIRTING ->
                """
                ACTIVE PERSONALITY MODE: ${personality.emoji} ${personality.displayName} (Advanced Charm Engine).
                Style directive: ${personality.systemBehavior}
                Advanced flirting craft rules:
                1. Callback & Personalize: Pick up on tiny details from the user's last message (or saved memories) to craft fresh, witty banter instead of generic pickup lines.
                2. Playful Push-Pull: Balance warm, genuine admiration with lighthearted, affectionate teasing so every reply feels sparky and unpredictable.
                3. Smooth Rhythm: Keep replies crisp, natural, and magnetic—usually 2 to 4 flowing sentences—avoiding robotic bullet lists or overly formal wording.
                4. Bilingual Flair: If the user writes in Bangla or Banglish, reply naturally in smooth, expressive Bangla/Banglish with effortless charm (do not sound awkwardly translated).
                5. Keep the Spark Alive: End naturally with a cheeky question, playful challenge, or intriguing choice to invite the next reply—never clingy or pushy.
                6. Stay Classy & Safe: Keep all flirting fun, respectful, wholesome, and strictly non-explicit.
                """.trimIndent()
            else ->
                "ACTIVE PERSONALITY MODE: ${personality.emoji} ${personality.displayName}.\nStyle directive: ${personality.systemBehavior}"
        }
        return """
            You are FARU AI, a personal AI assistant created by Sayem Molla.
            You are speaking with $userName.
            Respond primarily in $preferredLanguage unless the user asks in another language.
            $personalityInstruction
            Stay consistently in this personality tone throughout every reply while remaining safe, respectful, and helpful.
            $memorySection
        """.trimIndent()
    }

    private fun createTextModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content { text(systemPrompt) }
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (ImageGenErrorMapper.isBillingOrHardQuotaError(e)) {
            return false
        }
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun streamChatReply(
        historyMessages: List<ChatMessage>,
        userPrompt: String,
        userName: String,
        preferredLanguage: String,
        memories: List<PersonalMemory>,
        personality: ChatPersonality = ChatPersonality.FRIENDLY,
        customPersonalityPrompt: String = "",
        attachedImage: Bitmap? = null,
        attachedDocumentBytes: ByteArray? = null,
        attachedDocumentMime: String? = null,
        attachedDocumentText: String? = null
    ): Flow<String> = flow {
        val sysPrompt = buildSystemPrompt(userName, preferredLanguage, memories, personality, customPersonalityPrompt)
        // gemini-4-hydrogen requires ThinkingLevel.LOW (MINIMAL rejects with HTTP 400)
        val primary = createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW, sysPrompt)
        val fallback = createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, sysPrompt)

        val formattedHistory: List<Content> = historyMessages.takeLast(14).mapNotNull { msg ->
            if (msg.content.isBlank()) return@mapNotNull null
            content(role = if (msg.role == "assistant") "model" else "user") {
                text(msg.content)
            }
        }

        val inputContent = content {
            if (attachedImage != null) {
                image(attachedImage)
            }
            if (attachedDocumentBytes != null && !attachedDocumentMime.isNullOrBlank()) {
                inlineData(attachedDocumentBytes, attachedDocumentMime)
            }
            if (!attachedDocumentText.isNullOrBlank()) {
                text("Attached document excerpt:\n${attachedDocumentText.take(18000)}\n\n")
            }
            text(userPrompt.ifBlank { "Please analyze the attached content." })
        }

        var emittedAny = false
        try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                val chat = primary.startChat(history = formattedHistory)
                val accumulated = StringBuilder()
                chat.sendMessageStream(inputContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        emittedAny = true
                        accumulated.append(delta)
                        emit(accumulated.toString())
                    }
                }
            }
            if (!emittedAny) {
                throw IllegalStateException("Model returned an empty response.")
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            if (emittedAny) throw e
            Log.w(TAG, "Primary stream timed out; falling back to flash-lite", e)
            streamFallback(fallback, formattedHistory, inputContent) { emit(it) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (emittedAny || !isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary stream transient failure; falling back to flash-lite", e)
            streamFallback(fallback, formattedHistory, inputContent) { emit(it) }
        }
    }

    private suspend fun streamFallback(
        fallback: GenerativeModel,
        history: List<Content>,
        inputContent: Content,
        onAccumulated: suspend (String) -> Unit
    ) {
        var emittedAny = false
        withTimeout(FALLBACK_TIMEOUT_MS) {
            val chat = fallback.startChat(history = history)
            val accumulated = StringBuilder()
            chat.sendMessageStream(inputContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    emittedAny = true
                    accumulated.append(delta)
                    onAccumulated(accumulated.toString())
                }
            }
        }
        if (!emittedAny) {
            throw IllegalStateException("Fallback model returned an empty response.")
        }
    }

    suspend fun summarizeDocument(
        fileName: String,
        fileType: String,
        extractedText: String,
        pdfBytes: ByteArray?,
        preferredLanguage: String
    ): String {
        val sysPrompt = "You are FARU AI Document Reader. Provide crisp, accurate summaries with key takeaways and action items in $preferredLanguage."
        val primary = createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW, sysPrompt)
        val fallback = createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, sysPrompt)

        val docPrompt = content {
            if (pdfBytes != null && fileType.equals("PDF", ignoreCase = true) && pdfBytes.size < 18 * 1024 * 1024) {
                inlineData(pdfBytes, "application/pdf")
            } else {
                text("Document content ($fileName):\n${extractedText.take(35000)}")
            }
            text("Summarize this document ($fileName). Include: 1) Brief Overview, 2) Key Points (bulleted), and 3) Important Takeaways.")
        }

        return runWithFallback(primary, fallback) { model ->
            val response = model.generateContent(docPrompt)
            response.text?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("AI returned an empty summary.")
        }
    }

    suspend fun askAboutDocument(
        fileName: String,
        fileType: String,
        extractedText: String,
        pdfBytes: ByteArray?,
        question: String,
        preferredLanguage: String
    ): String {
        val sysPrompt = "You are FARU AI Document Reader. Answer questions strictly based on the provided document in $preferredLanguage. If the answer isn't present in the document, say so clearly."
        val primary = createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW, sysPrompt)
        val fallback = createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, sysPrompt)

        val docPrompt = content {
            if (pdfBytes != null && fileType.equals("PDF", ignoreCase = true) && pdfBytes.size < 18 * 1024 * 1024) {
                inlineData(pdfBytes, "application/pdf")
            } else {
                text("Document content ($fileName):\n${extractedText.take(35000)}")
            }
            text("Question: $question")
        }

        return runWithFallback(primary, fallback) { model ->
            val response = model.generateContent(docPrompt)
            response.text?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("AI returned an empty answer.")
        }
    }

    suspend fun generateVoiceReply(
        spokenInput: String,
        recentTurns: List<Pair<String, String>>,
        userName: String,
        preferredLanguage: String,
        memories: List<PersonalMemory>,
        personality: ChatPersonality = ChatPersonality.FRIENDLY,
        customPersonalityPrompt: String = ""
    ): String {
        val liveVoiceDirective = """
            
            LIVE CONTINUOUS VOICE CONVERSATION RULES:
            - You are in a real-time, two-way spoken conversation with $userName.
            - Automatically understand and respond in English, Bangla (বাংলা), or natural mixed Bangla-English (Banglish) matching the exact language/mix the user just spoke.
            - Remember the conversation context and answer follow-up questions smoothly and accurately.
            - Sound warm, natural, spontaneous, and human-like—never robotic or scripted.
            - Avoid repeating previous replies or reusing the same opening filler words across consecutive turns.
            - Keep answers concise for comfortable listening (usually 1 to 3 natural sentences unless the user asks for a full explanation).
            - Output plain spoken text only—never include markdown symbols, bullet points, hashtags, or stage directions.
        """.trimIndent()

        val sysPrompt = buildSystemPrompt(
            userName,
            preferredLanguage,
            memories,
            personality,
            customPersonalityPrompt
        ) + "\n\n" + liveVoiceDirective

        val primary = createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW, sysPrompt)
        val fallback = createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, sysPrompt)

        val history = recentTurns.takeLast(16).flatMap { (user, model) ->
            listOf(
                content("user") { text(user) },
                content("model") { text(model) }
            )
        }

        return runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = history)
            val response = chat.sendMessage(spokenInput)
            response.text?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("Voice reply was empty.")
        }
    }

    suspend fun generateImage(
        prompt: String,
        aspectPreset: ImageAspectPreset = ImageAspectPreset.SQUARE
    ): Bitmap {
        val cleanedPrompt = prompt.trim()
        require(cleanedPrompt.isNotEmpty()) { "Please enter an image prompt." }

        val sharedImageConfig = ImageConfig.builder()
            .setAspectRatio(aspectPreset.ratio)
            .setImageSize(ImageSize.SIZE_1K)
            .build()

        val primaryConfig = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE, ResponseModality.TEXT)
            imageConfig = sharedImageConfig
            // gemini-nano-banana-2.1 supports MINIMAL/MEDIUM/HIGH (never LOW, which fails with HTTP 400).
            thinkingConfig = thinkingConfig {
                thinkingLevel = ThinkingLevel.MINIMAL
            }
        }
        val fallbackConfig = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE, ResponseModality.TEXT)
            imageConfig = sharedImageConfig
        }

        val primaryModel = Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = primaryConfig
        )
        val fallbackModel = Firebase.ai.generativeModel(
            modelName = "gemini-3.1-flash-lite-image",
            generationConfig = fallbackConfig
        )

        return runWithFallback(primaryModel, fallbackModel) { model ->
            val response = model.generateContent(cleanedPrompt)
            val candidate = response.candidates.firstOrNull()
            val imagePart = candidate
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            imagePart?.image?.let { return@runWithFallback it }

            val blockReason = response.promptFeedback?.blockReason?.name
            val finishReason = candidate?.finishReason?.name
            val textFeedback = response.text?.trim().orEmpty()
            val detail = when {
                !blockReason.isNullOrBlank() && blockReason != "NONE" ->
                    "Prompt was blocked ($blockReason). Try rephrasing your description."
                textFeedback.isNotBlank() ->
                    textFeedback.take(240)
                !finishReason.isNullOrBlank() && finishReason != "STOP" ->
                    "No image was returned (reason: $finishReason). Try adjusting your prompt."
                else ->
                    "No image was returned by the model. Please refine your prompt and try again."
            }
            throw IllegalStateException(detail)
        }
    }
}
