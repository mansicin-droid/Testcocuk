package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SpeechRecognitionState
import com.example.audio.TurkishSpeechMatcher
import com.example.data.CurriculumCatalog
import com.example.ui.components.BouncyEmoji
import com.example.ui.components.ConfettiCelebrationOverlay
import com.example.ui.components.FloatingMeadowBackground
import com.example.ui.components.KidVoiceButton
import com.example.ui.components.ListeningWaveBar
import com.example.ui.components.MinikSpeechCard
import com.example.ui.components.MinikTopBar
import com.example.ui.components.SpeechErrorBanner
import com.example.ui.theme.CoralJoy
import com.example.ui.theme.CoralJoyContainer
import com.example.ui.theme.GrassGreen
import com.example.ui.theme.GrassGreenContainer
import com.example.ui.theme.MinikTurquoise
import com.example.ui.theme.MinikTurquoiseContainer
import com.example.ui.theme.MinikTurquoiseDark
import com.example.ui.theme.SkyBlueContainer
import com.example.ui.theme.SunnyAmberContainer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class SpeakingTab { WORDS, SENTENCES }

@Composable
fun SpeakingWordsScreen(
    stars: Int,
    isSpeaking: Boolean,
    speechState: SpeechRecognitionState,
    rmsLevel: Float,
    partialTranscript: String,
    canUseMic: Boolean,
    isAutoListenReady: Boolean,
    onSpeak: (text: String, onFinished: (() -> Unit)?) -> Unit,
    onStopAllVoice: () -> Unit,
    onRequestMicListen: (onRecognized: (String) -> Unit) -> Unit,
    onEvaluateWithMinik: (
        activityContext: String,
        expectedAnswer: String,
        spokenText: String,
        isCorrect: Boolean,
        fallbackReply: String,
        onReply: (String) -> Unit,
        onFinishedSpeaking: (() -> Unit)?
    ) -> Unit,
    onWordLearned: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var activeTab by remember { mutableStateOf(SpeakingTab.WORDS) }
    var wordIndex by remember { mutableIntStateOf(0) }
    var sentenceIndex by remember { mutableIntStateOf(0) }
    var lastHeard by remember { mutableStateOf("") }
    var isCelebrating by remember { mutableStateOf(false) }
    var isTransitioning by remember { mutableStateOf(false) }

    // Sentence 2-step state: step 1 = complete missing word, step 2 = repeat full sentence aloud
    var completedWordInSentence by remember(sentenceIndex) { mutableStateOf<String?>(null) }

    val currentWord = CurriculumCatalog.words[wordIndex]
    val currentSentence = CurriculumCatalog.sentences[sentenceIndex]

    var minikMessage by remember {
        mutableStateOf("Bu kelime: ${currentWord.word}! Hadi sen de '${currentWord.word}' de!")
    }

    fun handleWordSpeech(spoken: String) {
        if (isTransitioning) return
        lastHeard = spoken
        val ok = TurkishSpeechMatcher.matchesWord(spoken, currentWord.word)
        if (ok) {
            isTransitioning = true
            isCelebrating = true
            onWordLearned(currentWord.word)
            val praise = "Aferin sana! '${currentWord.word}' kelimesini harika söyledin! Sıradaki kelimeye geçiyoruz!"
            minikMessage = praise
            onEvaluateWithMinik(
                "Kelime tekrar etme",
                currentWord.word,
                spoken,
                true,
                praise,
                { minikMessage = it },
                {
                    scope.launch {
                        delay(450L)
                        wordIndex = (wordIndex + 1) % CurriculumCatalog.words.size
                        lastHeard = ""
                        isCelebrating = false
                        isTransitioning = false
                    }
                }
            )
        } else {
            isCelebrating = false
            val retry = "Sen '$spoken' dedin. Çok güzel deneme! Hadi birlikte bir daha '${currentWord.word}' diyelim!"
            minikMessage = retry
            onEvaluateWithMinik(
                "Kelime tekrar etme",
                currentWord.word,
                spoken,
                false,
                retry,
                { minikMessage = it },
                {
                    if (isAutoListenReady && activeTab == SpeakingTab.WORDS && !isTransitioning) {
                        onRequestMicListen(::handleWordSpeech)
                    }
                }
            )
        }
    }

    fun handleSentenceSpeech(spoken: String) {
        if (isTransitioning) return
        lastHeard = spoken
        if (completedWordInSentence == null) {
            // Step 1: Child spoke the missing word directly!
            val ok = TurkishSpeechMatcher.matchesWord(spoken, currentSentence.correctWord)
            if (ok) {
                completedWordInSentence = currentSentence.correctWord
                isCelebrating = true
                onWordLearned(currentSentence.correctWord)
                val step2Msg = "Aferin! '${currentSentence.fullSentence}' oldu! Şimdi bütün cümleyi sesli tekrar et!"
                minikMessage = step2Msg
                onSpeak(step2Msg) {
                    if (isAutoListenReady && activeTab == SpeakingTab.SENTENCES && !isTransitioning) {
                        onRequestMicListen(::handleSentenceSpeech)
                    }
                }
            } else {
                isCelebrating = false
                val retry = "Sen '$spoken' dedin. Bu resim için doğru kelime '${currentSentence.correctWord}'. Hadi '${currentSentence.correctWord}' de!"
                minikMessage = retry
                onSpeak(retry) {
                    if (isAutoListenReady && activeTab == SpeakingTab.SENTENCES && !isTransitioning) {
                        onRequestMicListen(::handleSentenceSpeech)
                    }
                }
            }
        } else {
            // Step 2: Child repeats the full sentence!
            val ok = TurkishSpeechMatcher.matchesWord(spoken, currentSentence.fullSentence) ||
                TurkishSpeechMatcher.matchesWord(spoken, currentSentence.correctWord)
            if (ok) {
                isTransitioning = true
                isCelebrating = true
                onWordLearned(currentSentence.correctWord)
                val praise = "Harika konuştun! '${currentSentence.fullSentence}' cümlesini çok güzel söyledin! Sıradaki cümleye geçiyoruz!"
                minikMessage = praise
                onEvaluateWithMinik(
                    "Basit cümle kurma",
                    currentSentence.fullSentence,
                    spoken,
                    true,
                    praise,
                    { minikMessage = it },
                    {
                        scope.launch {
                            delay(450L)
                            sentenceIndex = (sentenceIndex + 1) % CurriculumCatalog.sentences.size
                            lastHeard = ""
                            isCelebrating = false
                            isTransitioning = false
                        }
                    }
                )
            } else {
                isCelebrating = false
                val retry = "Neredeyse oldu! Birlikte söyleyelim: ${currentSentence.fullSentence}"
                minikMessage = retry
                onSpeak(retry) {
                    if (isAutoListenReady && activeTab == SpeakingTab.SENTENCES && !isTransitioning) {
                        onRequestMicListen(::handleSentenceSpeech)
                    }
                }
            }
        }
    }

    // Auto-speak + auto-listen whenever word changes in WORDS tab
    LaunchedEffect(wordIndex, activeTab) {
        if (activeTab == SpeakingTab.WORDS && !isTransitioning) {
            val w = CurriculumCatalog.words[wordIndex]
            val prompt = "Bu kelime ${w.word}! ${w.exampleSentence} Şimdi sen '${w.word}' de!"
            minikMessage = prompt
            onSpeak(prompt) {
                if (isAutoListenReady && activeTab == SpeakingTab.WORDS && !isTransitioning) {
                    onRequestMicListen(::handleWordSpeech)
                }
            }
        }
    }

    // Auto-speak + auto-listen whenever sentence changes in SENTENCES tab
    LaunchedEffect(sentenceIndex, activeTab) {
        if (activeTab == SpeakingTab.SENTENCES && !isTransitioning) {
            val s = CurriculumCatalog.sentences[sentenceIndex]
            val choicesSpoken = s.options.joinToString(", ")
            val prompt = "Cümleyi tamamlayalım! ${s.prefix} ... ${s.suffix}. Sence hangisi? $choicesSpoken?"
            minikMessage = prompt
            onSpeak(prompt) {
                if (isAutoListenReady && activeTab == SpeakingTab.SENTENCES && !isTransitioning) {
                    onRequestMicListen(::handleSentenceSpeech)
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onStopAllVoice()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        FloatingMeadowBackground(tintColor = CoralJoy)

        Column(modifier = Modifier.fillMaxSize()) {
            MinikTopBar(
                title = "Konuşmayı Öğren",
                stars = stars,
                onBack = {
                    onStopAllVoice()
                    onBack()
                }
            )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.CenterHorizontally)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MinikSpeechCard(
                message = minikMessage,
                isSpeaking = isSpeaking,
                isListening = speechState is SpeechRecognitionState.Listening,
                isCelebrating = isCelebrating,
                rmsLevel = rmsLevel,
                onReplayClick = {
                    onSpeak(minikMessage) {
                        if (isAutoListenReady) {
                            if (activeTab == SpeakingTab.WORDS) {
                                onRequestMicListen(::handleWordSpeech)
                            } else {
                                onRequestMicListen(::handleSentenceSpeech)
                            }
                        }
                    }
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterChip(
                    selected = activeTab == SpeakingTab.WORDS,
                    onClick = {
                        activeTab = SpeakingTab.WORDS
                        isCelebrating = false
                        isTransitioning = false
                        lastHeard = ""
                    },
                    label = { Text("Günlük Kelimeler", style = MaterialTheme.typography.labelLarge) },
                    modifier = Modifier.weight(1f).testTag("tab_words"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CoralJoyContainer,
                        selectedLabelColor = CoralJoy
                    )
                )
                FilterChip(
                    selected = activeTab == SpeakingTab.SENTENCES,
                    onClick = {
                        activeTab = SpeakingTab.SENTENCES
                        isCelebrating = false
                        isTransitioning = false
                        lastHeard = ""
                    },
                    label = { Text("Cümle Kuralım", style = MaterialTheme.typography.labelLarge) },
                    modifier = Modifier.weight(1f).testTag("tab_sentences"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MinikTurquoiseContainer,
                        selectedLabelColor = MinikTurquoiseDark
                    )
                )
            }

            if (activeTab == SpeakingTab.WORDS) {
                LinearProgressIndicator(
                    progress = { (wordIndex + 1f) / CurriculumCatalog.words.size.toFloat() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape),
                    color = CoralJoy,
                    trackColor = CoralJoyContainer
                )

                AnimatedContent(
                    targetState = wordIndex,
                    transitionSpec = {
                        (fadeIn() + scaleIn(initialScale = 0.92f)) togetherWith fadeOut()
                    },
                    label = "word_stage"
                ) { idx ->
                    val word = CurriculumCatalog.words[idx]
                    Surface(
                        shape = RoundedCornerShape(32.dp),
                        color = if (isCelebrating) GrassGreenContainer else MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp,
                        shadowElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                modifier = Modifier.size(118.dp),
                                shape = CircleShape,
                                color = word.accentColor.copy(alpha = 0.14f)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    BouncyEmoji(emoji = word.emoji, fontSize = 58.sp)
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = word.word,
                                style = MaterialTheme.typography.displayMedium,
                                color = word.accentColor
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = word.exampleSentence,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )

                            if (lastHeard.isNotBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isCelebrating) GrassGreenContainer else SkyBlueContainer
                                ) {
                                    Text(
                                        text = "Duyulan: \"$lastHeard\"",
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onSpeak("${word.word}. ${word.exampleSentence}", null)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp)
                                        .testTag("listen_word_button"),
                                    shape = RoundedCornerShape(26.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Dinle", style = MaterialTheme.typography.titleMedium)
                                }

                                Button(
                                    onClick = {
                                        if (isTransitioning) return@Button
                                        isTransitioning = true
                                        isCelebrating = true
                                        onWordLearned(word.word)
                                        val praise = "Aferin! '${word.word}' kelimesini öğrendin! Sıradaki kelime geliyor!"
                                        minikMessage = praise
                                        onSpeak(praise) {
                                            scope.launch {
                                                delay(400L)
                                                wordIndex = (wordIndex + 1) % CurriculumCatalog.words.size
                                                lastHeard = ""
                                                isCelebrating = false
                                                isTransitioning = false
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp)
                                        .testTag("next_word_button"),
                                    shape = RoundedCornerShape(26.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = GrassGreen)
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Söyledim!", style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        }
                    }
                }

                ListeningWaveBar(
                    isListening = speechState is SpeechRecognitionState.Listening,
                    rmsLevel = rmsLevel,
                    partialText = partialTranscript
                )
                SpeechErrorBanner(speechState = speechState)

                KidVoiceButton(
                    isListening = speechState is SpeechRecognitionState.Listening,
                    enabled = canUseMic && !isTransitioning,
                    labelIdle = "Kelimeyi Tekrar Et",
                    labelListening = "\"${currentWord.word}\" de...",
                    onClick = { onRequestMicListen(::handleWordSpeech) },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                // Rich 2-Step Interactive Sentence Builder & Speech Practice
                LinearProgressIndicator(
                    progress = { (sentenceIndex + 1f) / CurriculumCatalog.sentences.size.toFloat() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape),
                    color = MinikTurquoise,
                    trackColor = MinikTurquoiseContainer
                )

                Surface(
                    shape = RoundedCornerShape(32.dp),
                    color = if (isCelebrating) GrassGreenContainer else MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        BouncyEmoji(currentSentence.emoji, fontSize = 58.sp)

                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = if (completedWordInSentence != null) GrassGreenContainer else SunnyAmberContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val phrase = if (completedWordInSentence != null) {
                                        currentSentence.fullSentence
                                    } else {
                                        "${currentSentence.prefix} ... ${currentSentence.suffix}"
                                    }
                                    onSpeak(phrase, null)
                                }
                        ) {
                            val displayBlank = completedWordInSentence ?: "......"
                            Text(
                                text = "${currentSentence.prefix} $displayBlank ${currentSentence.suffix}",
                                style = MaterialTheme.typography.headlineLarge,
                                color = if (completedWordInSentence != null) GrassGreen else MinikTurquoiseDark,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                            )
                        }

                        Text(
                            text = if (completedWordInSentence == null) {
                                "1. Adım: Eksik kelimeyi söyle veya kartına dokun!"
                            } else {
                                "2. Adım: Şimdi bütün cümleyi yüksek sesle söyle!"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MinikTurquoiseDark,
                            textAlign = TextAlign.Center
                        )

                        // Illustrated audio-enabled word option cards
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            currentSentence.options.forEach { opt ->
                                val matchingWordCard = CurriculumCatalog.words.firstOrNull {
                                    it.word.equals(opt, ignoreCase = true)
                                }
                                val picked = completedWordInSentence == opt
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(92.dp)
                                        .testTag("sentence_opt_$opt")
                                        .clip(RoundedCornerShape(22.dp))
                                        .clickable(enabled = !isTransitioning) {
                                            if (opt == currentSentence.correctWord) {
                                                completedWordInSentence = opt
                                                isCelebrating = true
                                                onWordLearned(currentSentence.correctWord)
                                                val step2 = "Aferin! '${currentSentence.fullSentence}' oldu! Şimdi bu cümleyi sen söyle!"
                                                minikMessage = step2
                                                onSpeak(step2) {
                                                    if (isAutoListenReady && activeTab == SpeakingTab.SENTENCES && !isTransitioning) {
                                                        onRequestMicListen(::handleSentenceSpeech)
                                                    }
                                                }
                                            } else {
                                                isCelebrating = false
                                                val hint = "Bu kelime '$opt'. Resme bakalım, sanki '${currentSentence.correctWord}' daha güzel uyuyor!"
                                                minikMessage = hint
                                                onSpeak(hint, null)
                                            }
                                        },
                                    shape = RoundedCornerShape(22.dp),
                                    color = if (picked) MinikTurquoise else SkyBlueContainer,
                                    tonalElevation = 2.dp
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize().padding(8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(matchingWordCard?.emoji ?: "💬", fontSize = 28.sp)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = opt.replaceFirstChar { it.uppercase() },
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (picked) Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        if (lastHeard.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = SkyBlueContainer
                            ) {
                                Text(
                                    text = "Duyulan: \"$lastHeard\"",
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }

                        ListeningWaveBar(
                            isListening = speechState is SpeechRecognitionState.Listening,
                            rmsLevel = rmsLevel,
                            partialText = partialTranscript
                        )
                        SpeechErrorBanner(speechState = speechState)

                        KidVoiceButton(
                            isListening = speechState is SpeechRecognitionState.Listening,
                            enabled = canUseMic && !isTransitioning,
                            labelIdle = if (completedWordInSentence == null) {
                                "Eksik Kelimeyi Söyle"
                            } else {
                                "Cümleyi Sesli Söyle"
                            },
                            labelListening = "\"${currentSentence.fullSentence}\"",
                            onClick = { onRequestMicListen(::handleSentenceSpeech) },
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedButton(
                            onClick = {
                                isTransitioning = false
                                isCelebrating = false
                                lastHeard = ""
                                sentenceIndex = (sentenceIndex + 1) % CurriculumCatalog.sentences.size
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("next_sentence_button"),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sonraki Cümle", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        }
        }

        ConfettiCelebrationOverlay(
            visible = isCelebrating,
            modifier = Modifier.fillMaxSize()
        )
    }
}
