package com.example.ai

import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import kotlinx.coroutines.TimeoutCancellationException
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

data class ImageGenFailure(
    val codeLabel: String,
    val userMessage: String,
    val technicalDetail: String,
    val requiresBillingAction: Boolean = false
)

object ImageGenErrorMapper {

    private val HTTP_400 = Regex("\\b400\\b")
    private val HTTP_401 = Regex("\\b401\\b")
    private val HTTP_403 = Regex("\\b403\\b")
    private val HTTP_429 = Regex("\\b429\\b")
    private val HTTP_5XX = Regex("\\b5\\d{2}\\b")

    fun isBillingOrHardQuotaError(error: Throwable): Boolean {
        val lower = collectMessages(error).lowercase()
        return lower.contains("billing") ||
            lower.contains("blaze") ||
            lower.contains("payment") ||
            lower.contains("free tier") ||
            lower.contains("limit: 0") ||
            lower.contains("limit=0") ||
            lower.contains("limit:0") ||
            lower.contains("insufficient credit") ||
            lower.contains("credits")
    }

    fun map(error: Throwable): ImageGenFailure {
        val raw = collectMessages(error).trim().ifBlank {
            error::class.simpleName ?: "Unknown error"
        }
        val lower = raw.lowercase()
        val sanitizedDetail = raw
            .replace(Regex("AIza[0-9A-Za-z_\\-]{20,}"), "[REDACTED]")
            .take(500)

        return when {
            isNetworkFailure(error) -> ImageGenFailure(
                codeLabel = "Network Error",
                userMessage = "Could not reach the image generation service. Please check your internet connection and tap Retry Generation.",
                technicalDetail = sanitizedDetail
            )

            error is TimeoutCancellationException || error is RequestTimeoutException || lower.contains("deadline exceeded") -> ImageGenFailure(
                codeLabel = "Timeout",
                userMessage = "The image request timed out before finishing (60s limit). Please tap Retry Generation or try a shorter prompt.",
                technicalDetail = sanitizedDetail
            )

            isBillingOrHardQuotaError(error) -> ImageGenFailure(
                codeLabel = "Billing Required • HTTP 429",
                userMessage = "Gemini image generation requires an active Firebase Blaze (pay-as-you-go) billing plan with available credits. No image was generated because the project's billing account or free-tier image limit (0) is blocking this request.",
                technicalDetail = sanitizedDetail,
                requiresBillingAction = true
            )

            error is QuotaExceededException || HTTP_429.containsMatchIn(lower) ||
                lower.contains("resource_exhausted") ||
                lower.contains("resource exhausted") ||
                lower.contains("quota") ||
                lower.contains("rate limit") ||
                lower.contains("too many requests") -> ImageGenFailure(
                codeLabel = "HTTP 429 • Quota Exceeded",
                userMessage = "Image generation quota or rate limit has been reached. Wait a moment and tap Retry Generation—or check that Firebase Blaze billing and API quotas are active on your project.",
                technicalDetail = sanitizedDetail,
                requiresBillingAction = true
            )

            HTTP_403.containsMatchIn(lower) ||
                lower.contains("app check") ||
                lower.contains("permission_denied") ||
                lower.contains("permission denied") ||
                lower.contains("forbidden") -> ImageGenFailure(
                codeLabel = "HTTP 403 • Access Denied",
                userMessage = if (lower.contains("app check")) {
                    "Firebase App Check verification failed. Reopen the app or ensure your debug token / release reCAPTCHA configuration is valid for this build."
                } else {
                    "Access to the image generation API was denied (HTTP 403). Check Firebase AI Logic permissions and API enablement for your project."
                },
                technicalDetail = sanitizedDetail
            )

            HTTP_401.containsMatchIn(lower) ||
                lower.contains("unauthenticated") ||
                lower.contains("unauthorized") -> ImageGenFailure(
                codeLabel = "HTTP 401 • Unauthorized",
                userMessage = "Authentication with the Firebase AI backend failed (HTTP 401). Please reopen the app and verify your Firebase project configuration.",
                technicalDetail = sanitizedDetail
            )

            HTTP_400.containsMatchIn(lower) ||
                lower.contains("invalid_argument") ||
                lower.contains("invalid argument") ||
                lower.contains("bad request") -> ImageGenFailure(
                codeLabel = "HTTP 400 • Invalid Request",
                userMessage = "The image request was rejected (HTTP 400). Try rephrasing your prompt in plain English or Bangla and retry.",
                technicalDetail = sanitizedDetail
            )

            error is ServerException || HTTP_5XX.containsMatchIn(lower) ||
                lower.contains("internal") ||
                lower.contains("unavailable") ||
                lower.contains("overloaded") -> ImageGenFailure(
                codeLabel = if (HTTP_5XX.containsMatchIn(lower)) {
                    "HTTP ${HTTP_5XX.find(lower)?.value} • Server Error"
                } else {
                    "HTTP 500 • Server Error"
                },
                userMessage = "The image generation server encountered a temporary error. Please wait a few seconds and tap Retry Generation.",
                technicalDetail = sanitizedDetail
            )

            else -> ImageGenFailure(
                codeLabel = "Generation Error",
                userMessage = sanitizedDetail.ifBlank { "Image generation failed. Please try again." },
                technicalDetail = sanitizedDetail
            )
        }
    }

    private fun isNetworkFailure(error: Throwable): Boolean =
        generateSequence(error) { it.cause }.any { cause ->
            cause is UnknownHostException ||
                cause is ConnectException ||
                cause is NoRouteToHostException ||
                cause is SocketTimeoutException ||
                (cause is IOException && error !is ServerException && error !is QuotaExceededException)
        }

    private fun collectMessages(error: Throwable): String =
        generateSequence(error) { it.cause }
            .mapNotNull { it.message?.takeIf(String::isNotBlank) }
            .distinct()
            .joinToString(" | ")
}
