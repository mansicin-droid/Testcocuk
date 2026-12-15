package com.example.audio

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.PlaybackParams
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.CurriculumCatalog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID
import kotlin.math.min

sealed interface SpeechRecognitionState {
    data object Idle : SpeechRecognitionState
    data object Listening : SpeechRecognitionState
    data object Processing : SpeechRecognitionState
    data class Result(val text: String) : SpeechRecognitionState
    data class Error(val message: String) : SpeechRecognitionState
}

class TurkishVoiceEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingUtterance: Pair<String, (() -> Unit)?>? = null
    private val completionCallbacks = mutableMapOf<String, () -> Unit>()

    private var speechRecognizer: SpeechRecognizer? = null
    private var activeResultCallback: ((String) -> Unit)? = null
    private var pendingListenRunnable: Runnable? = null
    private var speakingFallbackJob: Job? = null
    private var audioPlayJob: Job? = null
    private var activeAudioTrack: AudioTrack? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _speechState = MutableStateFlow<SpeechRecognitionState>(SpeechRecognitionState.Idle)
    val speechState: StateFlow<SpeechRecognitionState> = _speechState.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    init {
        initTts()
    }

    private fun initTts() {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val turkish = Locale.forLanguageTag("tr-TR")
                val result = tts?.setLanguage(turkish)
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    Log.w(TAG, "Turkish TTS locale not fully available, using default fallback.")
                } else {
                    // Prefer highest-quality offline/local Turkish voice without network requirement
                    val bestVoice = tts?.voices
                        ?.filter { it.locale.language == "tr" }
                        ?.sortedByDescending { voice ->
                            var score = voice.quality
                            if (!voice.isNetworkConnectionRequired) score += 200
                            if (voice.name.contains("female", ignoreCase = true) ||
                                voice.name.contains("tfs", ignoreCase = true) ||
                                voice.name.contains("tr-tr-x", ignoreCase = true)
                            ) {
                                score += 50
                            }
                            score
                        }
                        ?.firstOrNull()
                    if (bestVoice != null) {
                        tts?.voice = bestVoice
                    }
                }
                // Cheerful child character pitch & clear speaking pace for offline/fallback voice
                tts?.setPitch(1.45f)
                tts?.setSpeechRate(0.95f)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        speakingFallbackJob?.cancel()
                        _isSpeaking.value = true
                    }

                    override fun onDone(utteranceId: String?) {
                        speakingFallbackJob?.cancel()
                        mainHandler.post {
                            _isSpeaking.value = false
                            utteranceId?.let { id ->
                                completionCallbacks.remove(id)?.invoke()
                            }
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        speakingFallbackJob?.cancel()
                        mainHandler.post {
                            _isSpeaking.value = false
                            utteranceId?.let { id ->
                                completionCallbacks.remove(id)?.invoke()
                            }
                        }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        speakingFallbackJob?.cancel()
                        mainHandler.post {
                            _isSpeaking.value = false
                            utteranceId?.let { id ->
                                completionCallbacks.remove(id)?.invoke()
                            }
                        }
                    }
                })
                ttsReady = true
                pendingUtterance?.let { (text, cb) ->
                    pendingUtterance = null
                    speakLocalTts(text, cb)
                }
            } else {
                Log.w(TAG, "TTS initialization failed with status=$status")
            }
        }
    }

    fun speakLocalTts(text: String, onFinished: (() -> Unit)? = null) {
        val clean = text.trim()
        if (clean.isEmpty()) {
            onFinished?.invoke()
            return
        }

        speakingFallbackJob?.cancel()
        stopAudioPlaybackOnly()

        if (!ttsReady || tts == null) {
            simulateSpeakingDuration(clean, onFinished)
            return
        }

        val utteranceId = UUID.randomUUID().toString()
        if (onFinished != null) {
            completionCallbacks[utteranceId] = onFinished
        }

        val res = tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        if (res != TextToSpeech.SUCCESS) {
            completionCallbacks.remove(utteranceId)
            simulateSpeakingDuration(clean, onFinished)
        } else {
            // Safety timeout in case device/emulator TTS never fires onDone
            speakingFallbackJob?.cancel()
            speakingFallbackJob = scope.launch {
                _isSpeaking.value = true
                val estimatedMs = (clean.length * 75L).coerceIn(1400L, 10000L)
                delay(estimatedMs)
                if (_isSpeaking.value) {
                    _isSpeaking.value = false
                    completionCallbacks.remove(utteranceId)?.invoke()
                }
            }
        }
    }

    fun playWavBytes(wavBytes: ByteArray, onFinished: (() -> Unit)? = null) {
        stopSpeaking()
        audioPlayJob = scope.launch {
            _isSpeaking.value = true
            val played = withContext(Dispatchers.IO) {
                playPcmWavInternal(wavBytes)
            }
            _isSpeaking.value = false
            if (played) {
                onFinished?.invoke()
            } else {
                onFinished?.invoke()
            }
        }
    }

    private fun playPcmWavInternal(wavBytes: ByteArray): Boolean {
        var track: AudioTrack? = null
        return try {
            // Skip 44-byte RIFF/WAV header if present; Gemini TTS returns 24kHz 16-bit mono PCM WAV
            val headerSize = if (
                wavBytes.size > 44 &&
                wavBytes[0] == 'R'.code.toByte() &&
                wavBytes[1] == 'I'.code.toByte() &&
                wavBytes[2] == 'F'.code.toByte() &&
                wavBytes[3] == 'F'.code.toByte()
            ) 44 else 0

            val pcmLength = wavBytes.size - headerSize
            if (pcmLength <= 0) return false

            val sampleRate = 24000
            val minBuffer = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val bufferSize = maxOf(minBuffer, pcmLength)

            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            activeAudioTrack = track
            track.write(wavBytes, headerSize, pcmLength)
            try {
                // Subtle childlike pitch lift without rushing speech tempo
                track.playbackParams = PlaybackParams()
                    .setPitch(1.18f)
                    .setSpeed(0.98f)
            } catch (_: Exception) {
                // Fallback safely if device audio HAL rejects PlaybackParams
            }
            track.play()
            val durationMs = (pcmLength.toLong() * 1000L) / (sampleRate * 2L) + 140L
            Thread.sleep(durationMs.coerceAtMost(15000L))
            true
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            false
        } catch (e: Exception) {
            Log.w(TAG, "Failed to play WAV audio", e)
            false
        } finally {
            try {
                track?.stop()
            } catch (_: Exception) {
            }
            try {
                track?.release()
            } catch (_: Exception) {
            }
            if (activeAudioTrack === track) activeAudioTrack = null
        }
    }

    fun setExternalSpeaking(speaking: Boolean) {
        speakingFallbackJob?.cancel()
        _isSpeaking.value = speaking
    }

    private fun simulateSpeakingDuration(text: String, onFinished: (() -> Unit)?) {
        speakingFallbackJob?.cancel()
        speakingFallbackJob = scope.launch {
            _isSpeaking.value = true
            delay((text.length * 65L).coerceIn(1200L, 6000L))
            _isSpeaking.value = false
            onFinished?.invoke()
        }
    }

    private fun stopAudioPlaybackOnly() {
        audioPlayJob?.cancel()
        audioPlayJob = null
        try {
            activeAudioTrack?.stop()
            activeAudioTrack?.release()
        } catch (_: Exception) {
        }
        activeAudioTrack = null
    }

    fun stopSpeaking() {
        speakingFallbackJob?.cancel()
        completionCallbacks.clear()
        stopAudioPlaybackOnly()
        tts?.stop()
        _isSpeaking.value = false
    }

    fun isSpeechRecognitionSupported(): Boolean {
        return SpeechRecognizer.isRecognitionAvailable(context)
    }

    fun startListening(onRecognized: (String) -> Unit) {
        val wasSpeaking = _isSpeaking.value
        stopSpeaking()
        pendingListenRunnable?.let { mainHandler.removeCallbacks(it) }
        activeResultCallback = onRecognized
        _partialTranscript.value = ""

        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _speechState.value = SpeechRecognitionState.Error(
                "Bu cihazda ses tanıma servisi bulunamadı. Dokunarak devam edebilirsin!"
            )
            return
        }

        val startRunnable = Runnable {
            pendingListenRunnable = null
            try {
                speechRecognizer?.cancel()
                speechRecognizer?.destroy()
                speechRecognizer = null

                val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
                var resultDelivered = false
                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _speechState.value = SpeechRecognitionState.Listening
                    }

                    override fun onBeginningOfSpeech() {
                        _speechState.value = SpeechRecognitionState.Listening
                    }

                    override fun onRmsChanged(rmsdB: Float) {
                        val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                        _rmsLevel.value = normalized
                    }

                    override fun onBufferReceived(buffer: ByteArray?) = Unit

                    override fun onEndOfSpeech() {
                        _rmsLevel.value = 0f
                        _speechState.value = SpeechRecognitionState.Processing
                    }

                    override fun onError(error: Int) {
                        _rmsLevel.value = 0f
                        val partial = _partialTranscript.value.trim()
                        // Rescue partial speech if recognizer timed out right after child spoke a short word
                        if (!resultDelivered &&
                            partial.isNotEmpty() &&
                            (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)
                        ) {
                            resultDelivered = true
                            _speechState.value = SpeechRecognitionState.Result(partial)
                            activeResultCallback?.invoke(partial)
                            return
                        }

                        if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY || error == SpeechRecognizer.ERROR_CLIENT) {
                            try {
                                speechRecognizer?.cancel()
                                speechRecognizer?.destroy()
                            } catch (_: Exception) {
                            }
                            speechRecognizer = null
                        }

                        val msg = when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH,
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                                "Seni tam duyamadım, mikrofon tuşuna basıp bir kez daha söyler misin?"
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                                "Mikrofon izni gerekli."
                            SpeechRecognizer.ERROR_AUDIO ->
                                "Mikrofon sesini alamadı, lütfen tekrar basıp konuş."
                            SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                                "Mikrofon hazırlanıyor, lütfen bir kez daha bas!"
                            SpeechRecognizer.ERROR_NETWORK,
                            SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                                "Ses tanıma için internet bağlantısı gerekiyor."
                            else -> "Seni duyamadım, tekrar deneyelim mi?"
                        }
                        _speechState.value = SpeechRecognitionState.Error(msg)
                    }

                    override fun onResults(results: Bundle?) {
                        _rmsLevel.value = 0f
                        if (resultDelivered) return
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val best = matches?.firstOrNull { it.isNotBlank() }?.trim()
                            ?: _partialTranscript.value.trim()
                        if (best.isNotEmpty()) {
                            resultDelivered = true
                            _speechState.value = SpeechRecognitionState.Result(best)
                            activeResultCallback?.invoke(best)
                        } else {
                            _speechState.value = SpeechRecognitionState.Error(
                                "Seni tam anlayamadım, tekrar dener misin?"
                            )
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull { it.isNotBlank() }
                            .orEmpty()
                        if (partial.isNotBlank()) {
                            _partialTranscript.value = partial
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })
                speechRecognizer = recognizer

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "tr-TR")
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
                    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 3500L)
                    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2600L)
                    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 2200L)
                }
                _speechState.value = SpeechRecognitionState.Listening
                recognizer.startListening(intent)
            } catch (e: Exception) {
                Log.e(TAG, "SpeechRecognizer start failed", e)
                _speechState.value = SpeechRecognitionState.Error("Mikrofon başlatılamadı, tekrar dene.")
            }
        }
        pendingListenRunnable = startRunnable
        // Give audio output hardware ~240ms to release after TTS/WAV stops so mic never catches speaker echo or ERROR_AUDIO
        val delayMs = if (wasSpeaking) 240L else 60L
        _speechState.value = SpeechRecognitionState.Listening
        mainHandler.postDelayed(startRunnable, delayMs)
    }

    fun stopListening() {
        pendingListenRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingListenRunnable = null
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
            } catch (_: Exception) {
            }
            _rmsLevel.value = 0f
            if (_speechState.value is SpeechRecognitionState.Listening) {
                _speechState.value = SpeechRecognitionState.Idle
            }
        }
    }

    fun clearSpeechState() {
        _speechState.value = SpeechRecognitionState.Idle
        _partialTranscript.value = ""
        _rmsLevel.value = 0f
    }

    fun release() {
        pendingListenRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingListenRunnable = null
        speakingFallbackJob?.cancel()
        completionCallbacks.clear()
        stopAudioPlaybackOnly()
        mainHandler.post {
            speechRecognizer?.destroy()
            speechRecognizer = null
        }
        tts?.stop()
        tts?.shutdown()
        tts = null
    }

    companion object {
        private const val TAG = "TurkishVoiceEngine"
    }
}

object TurkishSpeechMatcher {
    private val trLocale = Locale.forLanguageTag("tr-TR")

    fun normalize(input: String): String {
        return input.lowercase(trLocale)
            .replace("â", "a")
            .replace("î", "i")
            .replace("û", "u")
            .replace(Regex("[^a-zçğıöşü0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun matchesWord(spoken: String, target: String): Boolean {
        val s = normalize(spoken)
        val t = normalize(target)
        if (s.isEmpty() || t.isEmpty()) return false
        if (s == t || s.contains(t) || t.contains(s)) return true

        val spokenTokens = s.split(" ")
        val targetTokens = t.split(" ")
        if (targetTokens.size == 1) {
            return spokenTokens.any { token -> levenshtein(token, t) <= if (t.length <= 3) 1 else 2 }
        }
        val matchedCount = targetTokens.count { targetWord ->
            spokenTokens.any { token ->
                token == targetWord || levenshtein(token, targetWord) <= 1
            }
        }
        return matchedCount >= (targetTokens.size + 1) / 2
    }

    fun extractNumber(spoken: String): Int? {
        val norm = normalize(spoken)
        Regex("\\b\\d{1,3}\\b").find(norm)?.value?.toIntOrNull()?.let { return it }

        for (n in 100 downTo 1) {
            val word = normalize(CurriculumCatalog.numberInTurkish(n))
            if (norm == word || Regex("(^| )${Regex.escape(word)}( |$)").containsMatchIn(norm)) {
                return n
            }
        }

        val aliases = mapOf(
            "bir" to 1, "bi" to 1, "biri" to 1,
            "iki" to 2, "ikisi" to 2,
            "uc" to 3, "üç" to 3,
            "dort" to 4, "dört" to 4,
            "bes" to 5, "beş" to 5,
            "alti" to 6, "altı" to 6,
            "yedi" to 7,
            "sekiz" to 8,
            "dokuz" to 9,
            "on" to 10
        )
        norm.split(" ").forEach { token ->
            aliases[token]?.let { return it }
        }
        return null
    }

    private fun levenshtein(a: String, b: String): Int {
        val dp = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) dp[i][0] = i
        for (j in 0..b.length) dp[0][j] = j
        for (i in 1..a.length) {
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[i][j] = min(
                    min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                    dp[i - 1][j - 1] + cost
                )
            }
        }
        return dp[a.length][b.length]
    }
}
