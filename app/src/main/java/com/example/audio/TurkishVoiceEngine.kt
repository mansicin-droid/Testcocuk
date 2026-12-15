package com.example.audio

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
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
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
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
    private var ttsFailedPermanently = false
    private var triedGoogleEngineFallback = false
    private var triedDefaultAfterGoogleFailure = false
    private var pendingUtterance: Pair<String, (() -> Unit)?>? = null
    private val completionCallbacks = mutableMapOf<String, () -> Unit>()
    private val utteranceTextMap = mutableMapOf<String, String>()

    private var speechRecognizer: SpeechRecognizer? = null
    private var recognizerIsOnDevice = false
    private var activeResultCallback: ((String) -> Unit)? = null
    private var silentRetryCount = 0
    private var pendingListenRunnable: Runnable? = null
    private var readyTimeoutRunnable: Runnable? = null
    private var speakingFallbackJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null
    private var mediaFallbackJob: Job? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _speechState = MutableStateFlow<SpeechRecognitionState>(SpeechRecognitionState.Idle)
    val speechState: StateFlow<SpeechRecognitionState> = _speechState.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _systemSpeechFallbackRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val systemSpeechFallbackRequests: SharedFlow<Unit> = _systemSpeechFallbackRequests.asSharedFlow()

    init {
        initTts(enginePackage = null)
    }

    private fun initTts(enginePackage: String?) {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        ttsReady = false

        val listener = TextToSpeech.OnInitListener { status ->
            mainHandler.post {
                val engine = tts ?: return@post
                if (status == TextToSpeech.SUCCESS) {
                    engine.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    val turkish = Locale.forLanguageTag("tr-TR")
                    val result = engine.setLanguage(turkish)

                    if ((result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) &&
                        !triedGoogleEngineFallback &&
                        enginePackage != GOOGLE_TTS_PACKAGE
                    ) {
                        triedGoogleEngineFallback = true
                        Log.w(TAG, "Default TTS engine missing Turkish; trying Google TTS engine.")
                        initTts(GOOGLE_TTS_PACKAGE)
                        return@post
                    }

                    if (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED) {
                        val bestVoice = try {
                            engine.voices
                                ?.filter { voice ->
                                    voice.locale.language == "tr" &&
                                        voice.features?.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) != true
                                }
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
                        } catch (_: Exception) {
                            null
                        }
                        if (bestVoice != null) {
                            try {
                                engine.voice = bestVoice
                            } catch (_: Exception) {
                            }
                        }
                    } else {
                        Log.w(TAG, "Turkish TTS not installed on device; using default locale fallback.")
                        try {
                            engine.setLanguage(Locale.getDefault())
                        } catch (_: Exception) {
                        }
                    }

                    // Distinctly cute, high-pitched cheerful child character voice
                    engine.setPitch(1.72f)
                    engine.setSpeechRate(0.97f)
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            mainHandler.post {
                                _isSpeaking.value = true
                                speakingFallbackJob?.cancel()
                                val textLen = utteranceId?.let { utteranceTextMap[it]?.length } ?: 40
                                val watchdogMs = (textLen * 110L + 3500L).coerceIn(4500L, 16000L)
                                speakingFallbackJob = scope.launch {
                                    delay(watchdogMs)
                                    if (_isSpeaking.value) {
                                        _isSpeaking.value = false
                                        utteranceId?.let { id ->
                                            utteranceTextMap.remove(id)
                                            completionCallbacks.remove(id)?.invoke()
                                        }
                                    }
                                }
                            }
                        }

                        override fun onDone(utteranceId: String?) {
                            speakingFallbackJob?.cancel()
                            mainHandler.post {
                                _isSpeaking.value = false
                                utteranceId?.let { id ->
                                    utteranceTextMap.remove(id)
                                    completionCallbacks.remove(id)?.invoke()
                                }
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            handleTtsError(utteranceId, -1)
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            handleTtsError(utteranceId, errorCode)
                        }
                    })
                    ttsReady = true
                    ttsFailedPermanently = false
                    pendingUtterance?.let { (text, cb) ->
                        pendingUtterance = null
                        speakLocalTts(text, cb)
                    }
                } else if (!triedGoogleEngineFallback && enginePackage != GOOGLE_TTS_PACKAGE) {
                    triedGoogleEngineFallback = true
                    Log.w(TAG, "Default TTS init failed ($status); trying Google TTS engine.")
                    initTts(GOOGLE_TTS_PACKAGE)
                } else if (enginePackage == GOOGLE_TTS_PACKAGE && !triedDefaultAfterGoogleFailure) {
                    triedDefaultAfterGoogleFailure = true
                    Log.w(TAG, "Google TTS unavailable ($status); falling back to device default TTS engine.")
                    initTts(null)
                } else {
                    Log.w(TAG, "TTS initialization failed permanently with status=$status")
                    ttsFailedPermanently = true
                    pendingUtterance?.let { (text, cb) ->
                        pendingUtterance = null
                        simulateSpeakingDuration(text, cb)
                    }
                }
            }
        }

        tts = if (enginePackage != null) {
            TextToSpeech(context.applicationContext, listener, enginePackage)
        } else {
            TextToSpeech(context.applicationContext, listener)
        }
    }

    private fun handleTtsError(utteranceId: String?, errorCode: Int) {
        speakingFallbackJob?.cancel()
        mainHandler.post {
            Log.w(TAG, "TTS utterance error ($errorCode) for id=$utteranceId")
            val text = utteranceId?.let { utteranceTextMap.remove(it) }
            val cb = utteranceId?.let { completionCallbacks.remove(it) }
            _isSpeaking.value = false
            // Reset to default Turkish language without custom voice override if a specific voice failed
            if (text != null && errorCode != -99) {
                try {
                    tts?.setLanguage(Locale.forLanguageTag("tr-TR"))
                    tts?.setPitch(1.72f)
                    tts?.setSpeechRate(0.97f)
                    val retryId = UUID.randomUUID().toString()
                    if (cb != null) completionCallbacks[retryId] = cb
                    val params = Bundle().apply {
                        putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, android.media.AudioManager.STREAM_MUSIC)
                    }
                    tts?.speak(text, TextToSpeech.QUEUE_FLUSH, params, retryId)
                    return@post
                } catch (_: Exception) {
                }
            }
            cb?.invoke()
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

        if (ttsFailedPermanently) {
            simulateSpeakingDuration(clean, onFinished)
            return
        }

        if (!ttsReady || tts == null) {
            // Queue until TextToSpeech finishes binding (~300ms on cold start) so first greeting actually speaks!
            pendingUtterance = clean to onFinished
            return
        }

        val utteranceId = UUID.randomUUID().toString()
        utteranceTextMap[utteranceId] = clean
        if (onFinished != null) {
            completionCallbacks[utteranceId] = onFinished
        }

        val params = Bundle().apply {
            putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, android.media.AudioManager.STREAM_MUSIC)
        }
        val res = tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        if (res != TextToSpeech.SUCCESS) {
            utteranceTextMap.remove(utteranceId)
            completionCallbacks.remove(utteranceId)
            simulateSpeakingDuration(clean, onFinished)
        } else {
            _isSpeaking.value = true
            // Safety timeout in case OEM TTS engine never calls onDone
            speakingFallbackJob = scope.launch {
                val estimatedMs = (clean.length * 85L).coerceIn(2000L, 12000L)
                delay(estimatedMs)
                if (_isSpeaking.value) {
                    _isSpeaking.value = false
                    utteranceTextMap.remove(utteranceId)
                    completionCallbacks.remove(utteranceId)?.invoke()
                }
            }
        }
    }

    fun playWavBytes(
        wavBytes: ByteArray,
        onPlaybackFailed: (() -> Unit)? = null,
        onFinished: (() -> Unit)? = null
    ) {
        stopSpeaking()
        if (wavBytes.size < 44) {
            if (onPlaybackFailed != null) {
                onPlaybackFailed.invoke()
            } else {
                onFinished?.invoke()
            }
            return
        }
        try {
            val wavFile = File(context.cacheDir, "minik_tts_clip.wav")
            wavFile.writeBytes(wavBytes)

            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(wavFile.absolutePath)
                setOnCompletionListener { mp ->
                    mediaFallbackJob?.cancel()
                    mainHandler.post {
                        _isSpeaking.value = false
                        try {
                            mp.release()
                        } catch (_: Exception) {
                        }
                        if (mediaPlayer === mp) mediaPlayer = null
                        onFinished?.invoke()
                    }
                }
                setOnErrorListener { mp, what, extra ->
                    Log.w(TAG, "MediaPlayer WAV error what=$what extra=$extra")
                    mediaFallbackJob?.cancel()
                    mainHandler.post {
                        _isSpeaking.value = false
                        try {
                            mp.release()
                        } catch (_: Exception) {
                        }
                        if (mediaPlayer === mp) mediaPlayer = null
                        if (onPlaybackFailed != null) {
                            onPlaybackFailed.invoke()
                        } else {
                            onFinished?.invoke()
                        }
                    }
                    true
                }
                prepare()
                try {
                    playbackParams = playbackParams.setPitch(1.16f).setSpeed(1.02f)
                } catch (_: Exception) {
                }
                start()
            }
            mediaPlayer = player
            _isSpeaking.value = true
            val durationMs = player.duration.toLong().coerceIn(800L, 15000L)
            mediaFallbackJob = scope.launch {
                delay(durationMs + 400L)
                if (_isSpeaking.value && mediaPlayer === player) {
                    stopAudioPlaybackOnly()
                    _isSpeaking.value = false
                    onFinished?.invoke()
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to play WAV via MediaPlayer", e)
            _isSpeaking.value = false
            if (onPlaybackFailed != null) {
                onPlaybackFailed.invoke()
            } else {
                onFinished?.invoke()
            }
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
            delay((text.length * 65L).coerceIn(1200L, 5000L))
            _isSpeaking.value = false
            onFinished?.invoke()
        }
    }

    private fun stopAudioPlaybackOnly() {
        mediaFallbackJob?.cancel()
        mediaFallbackJob = null
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }

    fun stopSpeaking() {
        pendingUtterance = null
        speakingFallbackJob?.cancel()
        completionCallbacks.clear()
        utteranceTextMap.clear()
        stopAudioPlaybackOnly()
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        _isSpeaking.value = false
    }

    fun isSpeechRecognitionSupported(): Boolean {
        val onDeviceOk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
        return SpeechRecognizer.isRecognitionAvailable(context) || onDeviceOk || hasSystemSpeechActivity()
    }

    private fun hasSystemSpeechActivity(): Boolean {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        return intent.resolveActivity(context.packageManager) != null
    }

    fun deliverExternalSpeechResult(text: String) {
        val clean = text.trim()
        if (clean.isNotEmpty()) {
            silentRetryCount = 0
            _rmsLevel.value = 0f
            _partialTranscript.value = clean
            _speechState.value = SpeechRecognitionState.Result(clean)
            activeResultCallback?.invoke(clean)
        } else {
            _speechState.value = SpeechRecognitionState.Error("Seni tam duyamadım, tekrar dener misin?")
        }
    }

    fun buildSystemSpeechIntent(): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "tr-TR")
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Minik seni dinliyor...")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
        }
    }

    fun startListening(onRecognized: (String) -> Unit) {
        startListeningInternal(onRecognized = onRecognized, resetRetryCounter = true)
    }

    private fun startListeningInternal(
        onRecognized: (String) -> Unit,
        resetRetryCounter: Boolean
    ) {
        if (resetRetryCounter) {
            silentRetryCount = 0
        }
        val wasSpeaking = _isSpeaking.value
        stopSpeaking()
        pendingListenRunnable?.let { mainHandler.removeCallbacks(it) }
        readyTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        activeResultCallback = onRecognized
        _partialTranscript.value = ""

        val bgAvailable = SpeechRecognizer.isRecognitionAvailable(context)
        val onDeviceAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context)

        if (!bgAvailable && !onDeviceAvailable) {
            if (hasSystemSpeechActivity()) {
                _systemSpeechFallbackRequests.tryEmit(Unit)
            } else {
                _speechState.value = SpeechRecognitionState.Error(
                    "Bu cihazda ses tanıma servisi bulunamadı. Dokunarak devam edebilirsin!"
                )
            }
            return
        }

        val startRunnable = Runnable {
            pendingListenRunnable = null
            try {
                val useOnDevice = !bgAvailable && onDeviceAvailable
                val recognizer = if (speechRecognizer != null && recognizerIsOnDevice == useOnDevice) {
                    speechRecognizer!!.apply {
                        try { cancel() } catch (_: Exception) {}
                    }
                } else {
                    try {
                        speechRecognizer?.destroy()
                    } catch (_: Exception) {
                    }
                    recognizerIsOnDevice = useOnDevice
                    if (bgAvailable) {
                        SpeechRecognizer.createSpeechRecognizer(context)
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
                    } else {
                        SpeechRecognizer.createSpeechRecognizer(context)
                    }
                }

                var resultDelivered = false
                var readyReceived = false

                val timeoutRunnable = Runnable {
                    if (!readyReceived && !resultDelivered) {
                        Log.w(TAG, "SpeechRecognizer bind timed out; switching to system speech dialog.")
                        try {
                            speechRecognizer?.cancel()
                            speechRecognizer?.destroy()
                        } catch (_: Exception) {
                        }
                        speechRecognizer = null
                        if (hasSystemSpeechActivity()) {
                            _speechState.value = SpeechRecognitionState.Idle
                            _systemSpeechFallbackRequests.tryEmit(Unit)
                        } else {
                            _speechState.value = SpeechRecognitionState.Error(
                                "Mikrofon hazırlanırken gecikti, lütfen tekrar bas!"
                            )
                        }
                    }
                }
                readyTimeoutRunnable = timeoutRunnable
                mainHandler.postDelayed(timeoutRunnable, 2200L)

                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        readyReceived = true
                        readyTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
                        readyTimeoutRunnable = null
                        _speechState.value = SpeechRecognitionState.Listening
                    }

                    override fun onBeginningOfSpeech() {
                        readyReceived = true
                        readyTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
                        readyTimeoutRunnable = null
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
                        readyTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
                        readyTimeoutRunnable = null
                        _rmsLevel.value = 0f
                        val partial = _partialTranscript.value.trim()
                        if (!resultDelivered &&
                            partial.isNotEmpty() &&
                            (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)
                        ) {
                            resultDelivered = true
                            silentRetryCount = 0
                            _speechState.value = SpeechRecognitionState.Result(partial)
                            activeResultCallback?.invoke(partial)
                            return
                        }

                        // If a young child hesitated or wasn't heard clearly, gently prompt and auto-reopen mic!
                        val cb = activeResultCallback
                        if ((error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) &&
                            cb != null &&
                            silentRetryCount < MAX_SILENT_RETRIES
                        ) {
                            silentRetryCount++
                            _speechState.value = SpeechRecognitionState.Listening
                            speakLocalTts("Seni tam duyamadım tatlım, bir daha söyle!") {
                                if (activeResultCallback === cb) {
                                    startListeningInternal(onRecognized = cb, resetRetryCounter = false)
                                }
                            }
                            return
                        }

                        val shouldFallbackToSystemDialog =
                            error == SpeechRecognizer.ERROR_CLIENT ||
                                error == SpeechRecognizer.ERROR_AUDIO ||
                                error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ||
                                error == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED ||
                                error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY ||
                                error == SpeechRecognizer.ERROR_SERVER_DISCONNECTED ||
                                error == SpeechRecognizer.ERROR_TOO_MANY_REQUESTS

                        if (shouldFallbackToSystemDialog) {
                            try {
                                speechRecognizer?.cancel()
                                speechRecognizer?.destroy()
                            } catch (_: Exception) {
                            }
                            speechRecognizer = null
                            if (hasSystemSpeechActivity()) {
                                _speechState.value = SpeechRecognitionState.Idle
                                _systemSpeechFallbackRequests.tryEmit(Unit)
                                return
                            }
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
                        readyReceived = true
                        readyTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
                        readyTimeoutRunnable = null
                        _rmsLevel.value = 0f
                        if (resultDelivered) return
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val best = matches?.firstOrNull { it.isNotBlank() }?.trim()
                            ?: _partialTranscript.value.trim()
                        if (best.isNotEmpty()) {
                            resultDelivered = true
                            silentRetryCount = 0
                            _speechState.value = SpeechRecognitionState.Result(best)
                            activeResultCallback?.invoke(best)
                        } else {
                            val cb = activeResultCallback
                            if (cb != null && silentRetryCount < MAX_SILENT_RETRIES) {
                                silentRetryCount++
                                _speechState.value = SpeechRecognitionState.Listening
                                speakLocalTts("Seni tam anlayamadım tatlım, tekrar söyler misin?") {
                                    if (activeResultCallback === cb) {
                                        startListeningInternal(onRecognized = cb, resetRetryCounter = false)
                                    }
                                }
                            } else {
                                _speechState.value = SpeechRecognitionState.Error(
                                    "Seni tam anlayamadım, tekrar dener misin?"
                                )
                            }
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
                    putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
                    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2600L)
                    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 2200L)
                }
                _speechState.value = SpeechRecognitionState.Listening
                recognizer.startListening(intent)
            } catch (e: Exception) {
                Log.e(TAG, "SpeechRecognizer start failed", e)
                readyTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
                readyTimeoutRunnable = null
                if (hasSystemSpeechActivity()) {
                    _systemSpeechFallbackRequests.tryEmit(Unit)
                } else {
                    _speechState.value = SpeechRecognitionState.Error("Mikrofon başlatılamadı, tekrar dene.")
                }
            }
        }
        pendingListenRunnable = startRunnable
        val delayMs = if (wasSpeaking) 260L else 60L
        _speechState.value = SpeechRecognitionState.Listening
        mainHandler.postDelayed(startRunnable, delayMs)
    }

    fun stopListening() {
        activeResultCallback = null
        pendingListenRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingListenRunnable = null
        readyTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        readyTimeoutRunnable = null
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
        activeResultCallback = null
        silentRetryCount = 0
        _speechState.value = SpeechRecognitionState.Idle
        _partialTranscript.value = ""
        _rmsLevel.value = 0f
    }

    fun release() {
        pendingListenRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingListenRunnable = null
        readyTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        readyTimeoutRunnable = null
        pendingUtterance = null
        speakingFallbackJob?.cancel()
        completionCallbacks.clear()
        utteranceTextMap.clear()
        stopAudioPlaybackOnly()
        mainHandler.post {
            try {
                speechRecognizer?.destroy()
            } catch (_: Exception) {
            }
            speechRecognizer = null
        }
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
    }

    companion object {
        private const val TAG = "TurkishVoiceEngine"
        private const val GOOGLE_TTS_PACKAGE = "com.google.android.tts"
        private const val MAX_SILENT_RETRIES = 3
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
