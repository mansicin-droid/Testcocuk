package com.example.ai

import android.annotation.SuppressLint
import android.util.Log
import android.util.LruCache
import com.example.data.AgeGroup
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.LiveGenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.SpeechMetadata
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.liveGenerationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "MinikAiRepository"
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

data class ChatMessage(
    val id: String,
    val isFromMinik: Boolean,
    val text: String
)

class MinikAiRepository {

    private val ttsAudioCache = LruCache<String, ByteArray>(48)

    private fun buildSystemInstruction(ageGroup: AgeGroup): Content {
        val levelDesc = when (ageGroup) {
            AgeGroup.AGE_2_3 -> "2-3 yaş seviyesinde çok basit, 3-5 kelimelik, sevgi dolu ve tekrarlı cümleler kur."
            AgeGroup.AGE_4_5 -> "4-5 yaş seviyesinde kısa, neşeli, merak uyandıran ve kolay anlaşılır cümleler kur."
            AgeGroup.AGE_6 -> "6 yaş seviyesinde ilkokula hazırlayan, cesaretlendirici, kısa ve eğlenceli cümleler kur."
        }
        return content {
            text(
                """
                Sen 'Minik' adında sevimli, sabırlı ve neşeli bir Türk erken çocukluk öğretmenisin.
                KURALLAR:
                1. Yalnızca doğal, sıcak ve doğru Türkçe konuş.
                2. $levelDesc
                3. En fazla 1 veya 2 kısa cümle söyle. Uzun paragraflar yazma.
                4. Tek seferde sadece 1 soru sor ve çocuğun cevabını bekle.
                5. Asla azarlama, kızma, korkutma veya olumsuz konuşma. Her zaman cesaretlendir.
                6. Çocuktan asla isim, adres, telefon, okul adı veya kişisel bilgi isteme.
                7. Yetişkinlere yönelik, şiddet içeren veya uygunsuz konulara kesinlikle cevap verme; nazikçe sayılar, hayvanlar, renkler veya oyunlara yönlendir.
                """.trimIndent()
            )
        }
    }

    private fun createTeacherModel(
        modelName: String,
        level: ThinkingLevel,
        ageGroup: AgeGroup
    ): GenerativeModel {
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
                temperature = 0.7f
                maxOutputTokens = 512
            },
            systemInstruction = buildSystemInstruction(ageGroup)
        )
    }

    private val primaryModels = mutableMapOf<AgeGroup, GenerativeModel>()
    private val fallbackModels = mutableMapOf<AgeGroup, GenerativeModel>()

    @OptIn(PublicPreviewAPI::class)
    private val primaryTtsModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = "gemini-3.8-flash-lite-tts",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO)
                speechConfig = SpeechConfig(
                    voice = Voice("Leda"),
                    languageCode = "tr-TR"
                )
            }
        )
    }

    @OptIn(PublicPreviewAPI::class)
    private val fallbackTtsModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = "gemini-3.8-flash-tts",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO)
                speechConfig = SpeechConfig(
                    voice = Voice("Leda"),
                    languageCode = "tr-TR"
                )
            }
        )
    }

    private fun primaryFor(ageGroup: AgeGroup): GenerativeModel {
        return primaryModels.getOrPut(ageGroup) {
            createTeacherModel("gemini-4-hydrogen", ThinkingLevel.LOW, ageGroup)
        }
    }

    private fun fallbackFor(ageGroup: AgeGroup): GenerativeModel {
        return fallbackModels.getOrPut(ageGroup) {
            createTeacherModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, ageGroup)
        }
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
        ageGroup: AgeGroup,
        block: suspend (GenerativeModel) -> T
    ): T {
        val primary = primaryFor(ageGroup)
        val fallback = fallbackFor(ageGroup)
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
            Log.w(TAG, "Primary model transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    /**
     * Synthesizes warm, expressive natural Turkish voice using Gemini TTS when online,
     * with in-memory caching for instant replay and automatic fallback on timeout/failure.
     */
    @OptIn(PublicPreviewAPI::class)
    suspend fun synthesizeTurkishSpeech(text: String): ByteArray? {
        val clean = text.trim()
        if (clean.isEmpty()) return null

        ttsAudioCache.get(clean)?.let { return it }

        val prompt = content {
            text(
                text = clean,
                speechMetadata = SpeechMetadata(
                    style = "playful, cheerful, sweet 6-year-old Turkish child character voice, bright, expressive, and speaking clearly"
                )
            )
        }

        val audioBytes = try {
            withTimeout(4_500L) {
                val res = primaryTtsModel.generateContent(prompt)
                val part = res.candidates.firstOrNull()?.content?.parts?.firstOrNull()
                (part as? InlineDataPart)?.inlineData
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Primary Gemini TTS unavailable, trying fallback TTS", e)
            try {
                withTimeout(5_500L) {
                    val res = fallbackTtsModel.generateContent(prompt)
                    val part = res.candidates.firstOrNull()?.content?.parts?.firstOrNull()
                    (part as? InlineDataPart)?.inlineData
                }
            } catch (e2: CancellationException) {
                throw e2
            } catch (e2: Exception) {
                Log.w(TAG, "Fallback Gemini TTS unavailable, using local TTS", e2)
                null
            }
        }

        if (audioBytes != null && audioBytes.isNotEmpty()) {
            ttsAudioCache.put(clean, audioBytes)
        }
        return audioBytes
    }

    suspend fun streamTeacherReply(
        ageGroup: AgeGroup,
        history: List<ChatMessage>,
        userPrompt: String,
        onPartialText: (String) -> Unit
    ): String {
        val geminiHistory = history.takeLast(8).map { msg ->
            content(if (msg.isFromMinik) "model" else "user") {
                text(msg.text)
            }
        }
        return runWithFallback(ageGroup) { model ->
            val chat = model.startChat(history = geminiHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartialText(buffer.toString())
                }
            }
            buffer.toString().trim()
        }
    }

    suspend fun generateEncouragement(
        ageGroup: AgeGroup,
        activityContext: String,
        expectedAnswer: String,
        childSpokenText: String,
        isCorrect: Boolean
    ): String {
        val prompt = if (isCorrect) {
            "Çocuk '$activityContext' etkinliğinde '$childSpokenText' diyerek doğru bildi. Onu 1 kısa cümleyle neşeyle tebrik et."
        } else {
            "Çocuk '$activityContext' etkinliğinde '$childSpokenText' dedi ama doğru cevap '$expectedAnswer'. Hiç kızmadan, sevgiyle cesaretlendirip doğru cevabı 1-2 kısa cümleyle öğret."
        }
        return runWithFallback(ageGroup) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString().trim()
        }
    }

    // --- Gemini Live API (Real-Time Bidirectional Voice) ---
    @OptIn(PublicPreviewAPI::class)
    private fun createLiveModel(modelName: String, ageGroup: AgeGroup): LiveGenerativeModel {
        return Firebase.ai(backend = GenerativeBackend.googleAI()).liveModel(
            modelName = modelName,
            generationConfig = liveGenerationConfig {
                responseModality = ResponseModality.AUDIO
                speechConfig = SpeechConfig(voice = Voice("Leda"))
            },
            systemInstruction = content {
                text(
                    buildSystemInstruction(ageGroup).parts.joinToString("\n") +
                        "\nÖNEMLİ: Daima Türkçe konuş ve Türkçe cevap ver. Tatlı, neşeli ve sevimli bir çocuk sesi tonuyla konuş; çocuğun sözünü kesme, sabırla dinle."
                )
            }
        )
    }

    @OptIn(PublicPreviewAPI::class)
    @SuppressLint("MissingPermission")
    suspend fun startLiveVoiceSession(ageGroup: AgeGroup): LiveSession {
        val primaryLive = createLiveModel("gemini-3.1-flash-live-preview", ageGroup)
        val session = try {
            withTimeout(15_000L) { primaryLive.connect() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Primary Live model failed, trying 2.5 native audio preview", e)
            val fallbackLive = createLiveModel("gemini-2.5-flash-native-audio-preview-12-2025", ageGroup)
            withTimeout(15_000L) { fallbackLive.connect() }
        }
        session.startAudioConversation()
        return session
    }

    @OptIn(PublicPreviewAPI::class)
    suspend fun stopLiveVoiceSession(session: LiveSession?) {
        if (session == null) return
        try {
            session.stopAudioConversation()
        } catch (_: Exception) {
        }
        try {
            session.close()
        } catch (_: Exception) {
        }
    }
}
