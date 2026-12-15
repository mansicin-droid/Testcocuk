package com.example

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.ChatMessage
import com.example.ai.MinikAiRepository
import com.example.audio.AnimalSoundPlayer
import com.example.audio.SpeechRecognitionState
import com.example.audio.TurkishSpeechMatcher
import com.example.audio.TurkishVoiceEngine
import com.example.data.AgeGroup
import com.example.data.AnimalSoundKind
import com.example.data.BadgeItem
import com.example.data.ChildProgressSummary
import com.example.data.MicPolicy
import com.example.data.MinikProgressRepository
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed interface LiveVoiceUiState {
    data object Idle : LiveVoiceUiState
    data object Connecting : LiveVoiceUiState
    data object Active : LiveVoiceUiState
    data class Error(val message: String) : LiveVoiceUiState
}

sealed interface ChatAiUiState {
    data object Idle : ChatAiUiState
    data object Loading : ChatAiUiState
    data class Streaming(val partial: String) : ChatAiUiState
    data class Error(val message: String) : ChatAiUiState
}

class MinikViewModel(application: Application) : AndroidViewModel(application) {

    private val progressRepository = MinikProgressRepository(application)
    private val aiRepository = MinikAiRepository()
    val voiceEngine = TurkishVoiceEngine(application)
    val soundPlayer = AnimalSoundPlayer()

    val progress: StateFlow<ChildProgressSummary> = progressRepository.progressFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ChildProgressSummary()
        )

    val isSpeaking: StateFlow<Boolean> = voiceEngine.isSpeaking
    val speechState: StateFlow<SpeechRecognitionState> = voiceEngine.speechState
    val rmsLevel: StateFlow<Float> = voiceEngine.rmsLevel
    val partialTranscript: StateFlow<String> = voiceEngine.partialTranscript
    val systemSpeechFallbackRequests = voiceEngine.systemSpeechFallbackRequests

    private val _isOnline = MutableStateFlow(progressRepository.isOnline())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _newlyUnlockedBadge = MutableStateFlow<BadgeItem?>(null)
    val newlyUnlockedBadge: StateFlow<BadgeItem?> = _newlyUnlockedBadge.asStateFlow()

    private val _chatMessages = MutableStateFlow(
        listOf(
            ChatMessage(
                id = "welcome_msg",
                isFromMinik = true,
                text = "Merhaba arkadaşım! Ben Minik. Bugün birlikte oyun oynayıp yeni şeyler öğrenelim mi?"
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _chatAiState = MutableStateFlow<ChatAiUiState>(ChatAiUiState.Idle)
    val chatAiState: StateFlow<ChatAiUiState> = _chatAiState.asStateFlow()

    private val _liveVoiceState = MutableStateFlow<LiveVoiceUiState>(LiveVoiceUiState.Idle)
    val liveVoiceState: StateFlow<LiveVoiceUiState> = _liveVoiceState.asStateFlow()

    @OptIn(PublicPreviewAPI::class)
    private var activeLiveSession: LiveSession? = null

    private var usageTrackingActive = true
    private var speakJob: Job? = null
    private var evaluateJob: Job? = null

    init {
        startUsageAndConnectivityTicker()
    }

    private fun startUsageAndConnectivityTicker() {
        viewModelScope.launch {
            while (isActive) {
                delay(5_000L)
                _isOnline.value = progressRepository.isOnline()
                if (usageTrackingActive && progress.value.settings.hasCompletedOnboarding) {
                    progressRepository.addUsageSeconds(5)
                }
            }
        }
    }

    fun setUsageTrackingPaused(paused: Boolean) {
        usageTrackingActive = !paused
    }

    /**
     * Speaks Turkish text warmly using Gemini Neural TTS when online (with caching)
     * and seamless fallback to the best local Turkish TTS voice.
     * Fires [onFinished] right after playback ends so conversational listening can begin automatically.
     */
    fun speak(
        text: String,
        useNeuralVoice: Boolean = true,
        onFinished: (() -> Unit)? = null
    ) {
        val clean = text.trim()
        if (clean.isEmpty()) {
            onFinished?.invoke()
            return
        }
        speakJob?.cancel()
        voiceEngine.stopSpeaking()

        if (!useNeuralVoice || !progressRepository.isOnline()) {
            voiceEngine.speakLocalTts(clean, onFinished)
            return
        }

        speakJob = viewModelScope.launch {
            val wavBytes = try {
                aiRepository.synthesizeTurkishSpeech(clean)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }

            if (wavBytes != null) {
                voiceEngine.playWavBytes(
                    wavBytes = wavBytes,
                    onPlaybackFailed = { voiceEngine.speakLocalTts(clean, onFinished) },
                    onFinished = onFinished
                )
            } else {
                voiceEngine.speakLocalTts(clean, onFinished)
            }
        }
    }

    fun stopSpeaking() {
        evaluateJob?.cancel()
        speakJob?.cancel()
        voiceEngine.stopSpeaking()
    }

    fun playAnimalSound(kind: AnimalSoundKind) {
        soundPlayer.playAnimalSound(kind)
    }

    fun playSuccessChime() {
        soundPlayer.playSuccessChime()
    }

    fun canUseMicFor(isChatOrSpeakingModule: Boolean): Boolean {
        val policy = progress.value.settings.micPolicy
        return when (policy) {
            MicPolicy.ALWAYS_ALLOWED -> true
            MicPolicy.ONLY_SPEECH_AND_CHAT -> isChatOrSpeakingModule
            MicPolicy.DISABLED -> false
        }
    }

    fun isMicReadyWithoutPrompt(isChatOrSpeakingModule: Boolean): Boolean {
        val ctx = getApplication<Application>()
        if (!canUseMicFor(isChatOrSpeakingModule)) return false
        if (!progress.value.settings.micConsentGrantedByParent) return false
        if (!voiceEngine.isSpeechRecognitionSupported()) return false
        return ContextCompat.checkSelfPermission(
            ctx,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun startSpeechCapture(onRecognized: (String) -> Unit) {
        evaluateJob?.cancel()
        speakJob?.cancel()
        voiceEngine.startListening(onRecognized)
    }

    fun stopSpeechCapture() {
        voiceEngine.stopListening()
    }

    fun clearSpeechState() {
        voiceEngine.clearSpeechState()
    }

    fun deliverExternalSpeechResult(text: String) {
        voiceEngine.deliverExternalSpeechResult(text)
    }

    fun buildSystemSpeechIntent() = voiceEngine.buildSystemSpeechIntent()

    fun selectAgeGroup(ageGroup: AgeGroup) {
        viewModelScope.launch {
            progressRepository.selectAgeGroup(ageGroup)
        }
    }

    fun recordLearned(
        id: String,
        category: String,
        label: String,
        awardStar: Boolean = true
    ) {
        viewModelScope.launch {
            val badge = progressRepository.recordLearnedItem(id, category, label, awardStar)
            if (awardStar) {
                soundPlayer.playSuccessChime()
            }
            if (badge != null) {
                soundPlayer.playBadgeFanfare()
                _newlyUnlockedBadge.value = badge
            }
        }
    }

    fun dismissBadgeDialog() {
        _newlyUnlockedBadge.value = null
    }

    fun grantParentMicConsent(granted: Boolean) {
        viewModelScope.launch {
            progressRepository.grantParentMicConsent(granted)
        }
    }

    fun updateScreenLimit(minutes: Int) {
        viewModelScope.launch {
            progressRepository.updateScreenLimit(minutes)
        }
    }

    fun updateMicPolicy(policy: MicPolicy) {
        viewModelScope.launch {
            progressRepository.updateMicPolicy(policy)
        }
    }

    fun resetAllProgress() {
        viewModelScope.launch {
            progressRepository.resetAllProgress()
        }
    }

    fun evaluateSpokenAnswerWithMinik(
        activityContext: String,
        expectedAnswer: String,
        childSpokenText: String,
        isCorrect: Boolean,
        fallbackReply: String,
        onReplyReady: (String) -> Unit,
        onFinishedSpeaking: (() -> Unit)? = null
    ) {
        if (!progressRepository.isOnline()) {
            onReplyReady(fallbackReply)
            speak(fallbackReply, useNeuralVoice = false, onFinished = onFinishedSpeaking)
            return
        }

        evaluateJob?.cancel()
        evaluateJob = viewModelScope.launch {
            val replyText = try {
                val aiReply = aiRepository.generateEncouragement(
                    ageGroup = progress.value.settings.selectedAgeGroup,
                    activityContext = activityContext,
                    expectedAnswer = expectedAnswer,
                    childSpokenText = childSpokenText,
                    isCorrect = isCorrect
                )
                aiReply.ifBlank { fallbackReply }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "AI encouragement skipped, using offline feedback", e)
                fallbackReply
            }
            onReplyReady(replyText)
            speak(replyText, onFinished = onFinishedSpeaking)
        }
    }

    fun sendChatMessageToMinik(
        userText: String,
        onFinishedSpeaking: (() -> Unit)? = null
    ) {
        val trimmed = userText.trim()
        if (trimmed.isEmpty()) return

        val userMsg = ChatMessage(
            id = "u_${System.currentTimeMillis()}",
            isFromMinik = false,
            text = trimmed
        )
        val currentHistory = _chatMessages.value
        _chatMessages.value = currentHistory + userMsg

        if (!progressRepository.isOnline()) {
            val offlineReply = offlineMinikChatReply(trimmed)
            _chatMessages.value = _chatMessages.value + ChatMessage(
                id = "m_${System.currentTimeMillis()}",
                isFromMinik = true,
                text = offlineReply
            )
            speak(offlineReply, onFinished = onFinishedSpeaking)
            return
        }

        viewModelScope.launch {
            _chatAiState.value = ChatAiUiState.Loading
            try {
                val reply = aiRepository.streamTeacherReply(
                    ageGroup = progress.value.settings.selectedAgeGroup,
                    history = currentHistory,
                    userPrompt = trimmed,
                    onPartialText = { partial ->
                        _chatAiState.value = ChatAiUiState.Streaming(partial)
                    }
                )
                val finalText = reply.ifBlank {
                    "Çok güzel söyledin! Birlikte bir oyun oynayalım mı?"
                }
                _chatMessages.value = _chatMessages.value + ChatMessage(
                    id = "m_${System.currentTimeMillis()}",
                    isFromMinik = true,
                    text = finalText
                )
                _chatAiState.value = ChatAiUiState.Idle
                speak(finalText, onFinished = onFinishedSpeaking)
                recordLearned("chat_${System.currentTimeMillis() / 60000}", "word", "Sohbet", awardStar = true)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out", e)
                _chatAiState.value = ChatAiUiState.Error("Minik şu an biraz düşündü, tekrar deneyelim mi?")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat failed", e)
                _chatAiState.value = ChatAiUiState.Error(
                    e.localizedMessage ?: "Minik ile bağlantı kurulamadı."
                )
            }
        }
    }

    @OptIn(PublicPreviewAPI::class)
    fun toggleLiveVoiceConversation() {
        if (_liveVoiceState.value == LiveVoiceUiState.Active ||
            _liveVoiceState.value == LiveVoiceUiState.Connecting
        ) {
            stopLiveVoiceConversation()
            return
        }

        if (!progressRepository.isOnline()) {
            _liveVoiceState.value = LiveVoiceUiState.Error(
                "Canlı sesli sohbet için internet bağlantısı gerekiyor. İnternetsizken alttaki mikrofon veya butonlarla konuşabilirsin!"
            )
            return
        }

        viewModelScope.launch {
            voiceEngine.stopSpeaking()
            _liveVoiceState.value = LiveVoiceUiState.Connecting
            try {
                val session = aiRepository.startLiveVoiceSession(
                    ageGroup = progress.value.settings.selectedAgeGroup
                )
                activeLiveSession = session
                _liveVoiceState.value = LiveVoiceUiState.Active
                voiceEngine.setExternalSpeaking(true)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini Live connection timed out", e)
                _liveVoiceState.value = LiveVoiceUiState.Error("Canlı bağlantı zaman aşımına uğradı. Tekrar dene!")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini Live failed", e)
                _liveVoiceState.value = LiveVoiceUiState.Error(
                    e.localizedMessage ?: "Canlı sesli oturum başlatılamadı."
                )
            }
        }
    }

    @OptIn(PublicPreviewAPI::class)
    fun stopLiveVoiceConversation() {
        val session = activeLiveSession
        activeLiveSession = null
        voiceEngine.setExternalSpeaking(false)
        _liveVoiceState.value = LiveVoiceUiState.Idle
        viewModelScope.launch {
            aiRepository.stopLiveVoiceSession(session)
        }
    }

    private fun offlineMinikChatReply(userText: String): String {
        val norm = TurkishSpeechMatcher.normalize(userText)
        return when {
            "say" in norm || "rakam" in norm ->
                "Hadi birlikte 1, 2, 3 diye sayalım! Sence 3'ten sonra hangi sayı gelir?"
            "hayvan" in norm || "kedi" in norm || "kopek" in norm ->
                "Kediler miyav der, köpekler hav hav der! Senin en sevdiğin hayvan hangisi?"
            "masal" in norm || "hikaye" in norm ->
                "Bir varmış bir yokmuş, gökyüzünde parlayan minik bir yıldız varmış! Yıldız hangi renk parlıyormuş?"
            "renk" in norm ->
                "Gökkuşağında kırmızı, sarı, mavi ve yeşil var! Senin en sevdiğin renk hangisi?"
            else ->
                "Harikasın! Şu an internet yok ama birlikte sayılar, renkler ve hayvanları oynayabiliriz!"
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopLiveVoiceConversation()
        voiceEngine.release()
    }

    companion object {
        private const val TAG = "MinikViewModel"
    }
}
