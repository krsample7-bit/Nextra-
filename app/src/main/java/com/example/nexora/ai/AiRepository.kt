package com.example.nexora.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "NexoraAiRepo"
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
    "deadline exceeded"
)

data class ChatTurn(
    val role: String,
    val text: String
)

data class AiBrainReply(
    val textBn: String,
    val isPlaceholderResponse: Boolean = false,
    val isError: Boolean = false
)

interface AiRepository {
    val isLiveCloudAiConnected: Boolean

    suspend fun generateAssistantReply(
        prompt: String,
        history: List<ChatTurn>,
        ownerName: String,
        isOnline: Boolean
    ): AiBrainReply
}

class FirebaseAiRepository : AiRepository {
    override val isLiveCloudAiConnected: Boolean = true

    private val systemPrompt: Content = content {
        text(
            """
            You are NEXORA AI, a private, friendly, intelligent, and respectful personal Android voice assistant.
            Always reply primarily in natural, polite Bengali (Bangla). Keep answers concise and helpful for voice output.
            Never claim you executed a device action, sent a message, or placed a call unless the Android app confirms it.
            Never ask for or store banking passwords, OTPs, PINs, or payment credentials.
            """.trimIndent()
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPrompt
        )

    private val primaryModel: GenerativeModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel: GenerativeModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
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

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    override suspend fun generateAssistantReply(
        prompt: String,
        history: List<ChatTurn>,
        ownerName: String,
        isOnline: Boolean
    ): AiBrainReply {
        if (!isOnline) {
            return AiBrainReply(
                textBn = "ইন্টারনেট সংযোগ নেই, তাই অনলাইন Gemini AI ব্যবহার করা যাচ্ছে না।",
                isError = true
            )
        }

        val chatHistory = history
            .filter { it.role == "USER" || it.role == "ASSISTANT" }
            .map { turn ->
                val roleName = if (turn.role == "USER") "user" else "model"
                content(roleName) { text(turn.text) }
            }

        return try {
            val replyText = runWithFallback { model ->
                val chat = model.startChat(history = chatHistory)
                val accumulatedText = StringBuilder()
                chat.sendMessageStream("[মালিকের নাম: $ownerName]\n$prompt").collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulatedText.append(delta)
                    }
                }
                accumulatedText.toString().trim()
            }
            if (replyText.isNotBlank()) {
                AiBrainReply(textBn = replyText, isPlaceholderResponse = false, isError = false)
            } else {
                AiBrainReply(
                    textBn = "AI মডেল থেকে কোনো উত্তর পাওয়া যায়নি। অনুগ্রহ করে আবার চেষ্টা করুন।",
                    isError = true
                )
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini generation timed out after fallback attempt", e)
            AiBrainReply(
                textBn = "AI উত্তর পেতে সময় শেষ হয়েছে (Timeout)। অনুগ্রহ করে আবার চেষ্টা করুন।",
                isError = true
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI Logic generation failed", e)
            AiBrainReply(
                textBn = "অনলাইন AI ত্রুটি: ${e.localizedMessage ?: "সার্ভিস সংযোগ ব্যর্থ হয়েছে।"}",
                isError = true
            )
        }
    }
}
