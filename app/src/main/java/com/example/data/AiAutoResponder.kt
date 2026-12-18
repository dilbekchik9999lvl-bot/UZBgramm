package com.example.data

import android.util.Log
import com.example.model.AiTone
import com.example.model.ChatMessage
import com.example.model.UserProfile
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val AI_TAG = "AiAutoResponder"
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

class AiAutoResponder {

    private fun createModel(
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

    private val assistantSystemPrompt =
        "Sen UZBgram messenjerining aqlli AI yordamchisisiz. Foydalanuvchilarga o'zbek tilida (yoki foydalanuvchi yozgan tilda) aniq, samimiy va foydali javob ber."

    private val primaryAssistantModel by lazy {
        createModel("gemini-4-hydrogen", ThinkingLevel.LOW, assistantSystemPrompt)
    }

    private val fallbackAssistantModel by lazy {
        createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, assistantSystemPrompt)
    }

    private val autoReplySystemPrompt =
        "Sen UZBgram foydalanuvchisi hozir ilovada bo'lmagan (band) paytida uning nomidan chatlarga avtomatik javob yozuvchi AI kotibsan. Tabiiy, qisqa va vaziyatga mos javob yoz. Hozir foydalanuvchi ilovada yo'qligini muloyimlik bilan bildirib, kelgan xabarga mazmunli javob qaytar."

    private val primaryAutoReplyModel by lazy {
        createModel("gemini-4-hydrogen", ThinkingLevel.LOW, autoReplySystemPrompt)
    }

    private val fallbackAutoReplyModel by lazy {
        createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, autoReplySystemPrompt)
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

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(AI_TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun streamAssistantReply(
        historyMessages: List<ChatMessage>,
        myUid: String,
        newPrompt: String
    ): Flow<String> = flow {
        val chatHistory: List<Content> = historyMessages.takeLast(12).map { msg ->
            val role = if (msg.senderId == myUid) "user" else "model"
            content(role) { text(msg.text) }
        }
        val accumulated = StringBuilder()
        runWithFallback(primaryAssistantModel, fallbackAssistantModel) { model ->
            val chat = model.startChat(history = chatHistory)
            chat.sendMessageStream(newPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    emit(accumulated.toString())
                }
            }
        }
    }

    suspend fun generateAwayAutoReply(
        userProfile: UserProfile,
        peerName: String,
        recentMessages: List<ChatMessage>,
        incomingMessage: ChatMessage
    ): String {
        val tone = userProfile.resolvedTone()
        val recentContext = recentMessages.takeLast(6).joinToString("\n") { msg ->
            val who = if (msg.senderId == userProfile.userId) userProfile.displayName else peerName
            "$who: ${msg.text}"
        }
        val customNote = if (userProfile.aiPersonaPrompt.isNotBlank()) {
            "\nQo'shimcha ko'rsatma: ${userProfile.aiPersonaPrompt}"
        } else {
            ""
        }
        val prompt = """
            Foydalanuvchi ismi: ${userProfile.displayName} (@${userProfile.username})
            Suhbatdosh: $peerName
            Ohang talabi: ${tone.promptHint}$customNote
            Oxirgi xabarlar:
            $recentContext
            Yangi kelgan xabar: "${incomingMessage.text}"
            
            Shu xabarga ${userProfile.displayName} nomidan tabiiy va foydali avtomatik javob yoz (faqat xabar matnini qaytar, qo'shtirnoqsiz).
        """.trimIndent()

        val result = runWithFallback(primaryAutoReplyModel, fallbackAutoReplyModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString().trim()
        }
        return result.ifBlank {
            throw IllegalStateException("AI bo'sh javob qaytardi")
        }
    }

    suspend fun generateDemoIncomingMessage(
        peerName: String,
        recentMessages: List<ChatMessage>,
        myUid: String
    ): String {
        val contextLines = recentMessages.takeLast(5).joinToString("\n") { msg ->
            val who = if (msg.senderId == myUid) "Foydalanuvchi" else peerName
            "$who: ${msg.text}"
        }
        val prompt = """
            Sen $peerName ismli do'st rolidasan va UZBgramda do'stingga qisqa tabiiy xabar yozmoqdasan.
            Oldingi suhbat:
            $contextLines
            
            O'zbek tilida bitta yangi qisqa kiruvchi xabar yoki savol yoz (faqat xabar matnini qaytar).
        """.trimIndent()

        val result = runWithFallback(primaryAssistantModel, fallbackAssistantModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString().trim()
        }
        return result.ifBlank {
            throw IllegalStateException("Demo xabar yaratishda bo'sh javob qaytdi")
        }
    }
}
