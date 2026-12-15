package com.example.ui.screens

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SpeechRecognitionState
import com.example.audio.TurkishSpeechMatcher
import com.example.data.AnimalSoundKind
import com.example.data.CurriculumCatalog
import com.example.ui.components.BouncyEmoji
import com.example.ui.components.ConfettiCelebrationOverlay
import com.example.ui.components.FloatingMeadowBackground
import com.example.ui.components.KidVoiceButton
import com.example.ui.components.ListeningWaveBar
import com.example.ui.components.MinikSpeechCard
import com.example.ui.components.MinikTopBar
import com.example.ui.components.SpeechErrorBanner
import com.example.ui.theme.GrassGreen
import com.example.ui.theme.GrassGreenContainer
import com.example.ui.theme.MinikTurquoise
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

private enum class AnimalsMode { EXPLORE, FIND_GAME }

@Composable
fun AnimalsScreen(
    stars: Int,
    isSpeaking: Boolean,
    speechState: SpeechRecognitionState,
    rmsLevel: Float,
    partialTranscript: String,
    canUseMic: Boolean,
    isAutoListenReady: Boolean,
    onSpeak: (text: String, onFinished: (() -> Unit)?) -> Unit,
    onStopAllVoice: () -> Unit,
    onPlayAnimalSound: (AnimalSoundKind) -> Unit,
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
    onAnimalLearned: (id: String, name: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf(AnimalsMode.EXPLORE) }
    var isCelebrating by remember { mutableStateOf(false) }
    var isTransitioning by remember { mutableStateOf(false) }
    var minikMessage by remember {
        mutableStateOf("Bir hayvana dokun ve sesini dinle!")
    }

    var targetIdx by remember { mutableIntStateOf(0) }
    val targetAnimal = CurriculumCatalog.animals[targetIdx]
    val quizOptions = remember(targetIdx) {
        val others = CurriculumCatalog.animals.filter { it.id != targetAnimal.id }.shuffled().take(2)
        (others + targetAnimal).shuffled()
    }

    fun handleAnimalSpeech(spoken: String) {
        if (isTransitioning) return
        val target = CurriculumCatalog.animals[targetIdx]
        val ok = TurkishSpeechMatcher.matchesWord(spoken, target.name)
        if (ok) {
            isTransitioning = true
            isCelebrating = true
            onAnimalLearned(target.id, target.name)
            val fallback = "Aferin! Doğru bildin, bu bir ${target.name}! Sıradaki hayvan geliyor!"
            minikMessage = fallback
            onEvaluateWithMinik(
                "Hayvan tanıma oyunu",
                target.name,
                spoken,
                true,
                fallback,
                { minikMessage = it },
                {
                    scope.launch {
                        delay(450L)
                        targetIdx = Random.nextInt(CurriculumCatalog.animals.size)
                        val nextAnimal = CurriculumCatalog.animals[targetIdx]
                        isCelebrating = false
                        isTransitioning = false
                        minikMessage = "Sesi dinle! Sence '${nextAnimal.soundWord}' diyen bu hayvan hangisi?"
                        onPlayAnimalSound(nextAnimal.soundKind)
                        onSpeak("Sence ${nextAnimal.soundWord} diyen bu hayvan hangisi?") {
                            if (isAutoListenReady && mode == AnimalsMode.FIND_GAME && !isTransitioning) {
                                onRequestMicListen(::handleAnimalSpeech)
                            }
                        }
                    }
                }
            )
        } else {
            isCelebrating = false
            val fallback = "Çok iyi deneme! Bu hayvanın adı ${target.name}. Hadi tekrar söyle!"
            minikMessage = fallback
            onEvaluateWithMinik(
                "Hayvan tanıma oyunu",
                target.name,
                spoken,
                false,
                fallback,
                { minikMessage = it },
                {
                    if (isAutoListenReady && mode == AnimalsMode.FIND_GAME && !isTransitioning) {
                        onRequestMicListen(::handleAnimalSpeech)
                    }
                }
            )
        }
    }

    fun startFindRound(autoListenAfter: Boolean = true) {
        targetIdx = Random.nextInt(CurriculumCatalog.animals.size)
        val animal = CurriculumCatalog.animals[targetIdx]
        isCelebrating = false
        isTransitioning = false
        minikMessage = "Sesi dinle! Sence '${animal.soundWord}' diyen bu hayvan hangisi?"
        onPlayAnimalSound(animal.soundKind)
        onSpeak("Sence ${animal.soundWord} diyen bu hayvan hangisi?") {
            if (autoListenAfter && isAutoListenReady && mode == AnimalsMode.FIND_GAME && !isTransitioning) {
                onRequestMicListen(::handleAnimalSpeech)
            }
        }
    }

    LaunchedEffect(Unit) {
        onSpeak(minikMessage, null)
    }

    DisposableEffect(Unit) {
        onDispose { onStopAllVoice() }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        FloatingMeadowBackground(tintColor = GrassGreen)

        Column(modifier = Modifier.fillMaxSize()) {
            MinikTopBar(
                title = "Hayvanları Öğren",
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
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MinikSpeechCard(
                message = minikMessage,
                isSpeaking = isSpeaking,
                isListening = speechState is SpeechRecognitionState.Listening,
                isCelebrating = isCelebrating,
                rmsLevel = rmsLevel,
                onReplayClick = { onSpeak(minikMessage, null) }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterChip(
                    selected = mode == AnimalsMode.EXPLORE,
                    onClick = {
                        onStopAllVoice()
                        mode = AnimalsMode.EXPLORE
                        isCelebrating = false
                        isTransitioning = false
                        minikMessage = "Hayvanlara dokun, seslerini ve isimlerini öğren!"
                        onSpeak(minikMessage, null)
                    },
                    label = { Text("Hayvanları Tanı", style = MaterialTheme.typography.labelLarge) },
                    modifier = Modifier.weight(1f).testTag("tab_animals_explore")
                )
                FilterChip(
                    selected = mode == AnimalsMode.FIND_GAME,
                    onClick = {
                        onStopAllVoice()
                        mode = AnimalsMode.FIND_GAME
                        startFindRound()
                    },
                    label = { Text("Hayvan Bulmaca", style = MaterialTheme.typography.labelLarge) },
                    modifier = Modifier.weight(1f).testTag("tab_animals_game")
                )
            }

            if (mode == AnimalsMode.EXPLORE) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 152.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(CurriculumCatalog.animals) { animal ->
                        Surface(
                            modifier = Modifier
                                .height(166.dp)
                                .testTag("animal_card_${animal.id}")
                                .clip(RoundedCornerShape(28.dp))
                                .clickable {
                                    isCelebrating = true
                                    onPlayAnimalSound(animal.soundKind)
                                    val msg = "${animal.name}! ${animal.soundWord} ${animal.friendlyFact}"
                                    minikMessage = msg
                                    onSpeak(msg, null)
                                    onAnimalLearned(animal.id, animal.name)
                                },
                            shape = RoundedCornerShape(28.dp),
                            color = animal.accentColor.copy(alpha = 0.15f),
                            tonalElevation = 2.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Surface(
                                    modifier = Modifier.size(68.dp),
                                    shape = CircleShape,
                                    color = Color.White
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        BouncyEmoji(animal.emoji, fontSize = 38.sp)
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = animal.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = animal.soundWord,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = animal.accentColor
                                )
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = RoundedCornerShape(30.dp),
                        color = GrassGreenContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Hangi Hayvan Bu?",
                                style = MaterialTheme.typography.headlineMedium,
                                color = GrassGreen
                            )
                            Text(
                                text = "\"${targetAnimal.soundWord}\"",
                                style = MaterialTheme.typography.displayMedium
                            )
                            Button(
                                onClick = { onPlayAnimalSound(targetAnimal.soundKind) },
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("play_mystery_animal_sound"),
                                shape = RoundedCornerShape(26.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = GrassGreen)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Hayvan Sesini Dinle", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }

                    ListeningWaveBar(
                        isListening = speechState is SpeechRecognitionState.Listening,
                        rmsLevel = rmsLevel,
                        partialText = partialTranscript
                    )
                    SpeechErrorBanner(speechState = speechState)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        quizOptions.forEach { option ->
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(126.dp)
                                    .testTag("animal_quiz_opt_${option.id}")
                                    .clip(RoundedCornerShape(26.dp))
                                    .clickable {
                                        if (isTransitioning) return@clickable
                                        if (option.id == targetAnimal.id) {
                                            isTransitioning = true
                                            isCelebrating = true
                                            val praise = "Aferin! Bu bir ${targetAnimal.name}! Sıradaki hayvan geliyor!"
                                            minikMessage = praise
                                            onAnimalLearned(targetAnimal.id, targetAnimal.name)
                                            onSpeak(praise) {
                                                scope.launch {
                                                    delay(450L)
                                                    startFindRound(autoListenAfter = true)
                                                }
                                            }
                                        } else {
                                            isCelebrating = false
                                            val gentle = "Çok yaklaştın! O sesi çıkaran hayvan: ${targetAnimal.name}."
                                            minikMessage = gentle
                                            onSpeak(gentle, null)
                                        }
                                    },
                                shape = RoundedCornerShape(26.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 3.dp
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(option.emoji, fontSize = 44.sp)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = option.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    KidVoiceButton(
                        isListening = speechState is SpeechRecognitionState.Listening,
                        enabled = canUseMic && !isTransitioning,
                        labelIdle = "Hayvanın Adını Söyle",
                        labelListening = "Dinliyorum...",
                        onClick = {
                            onRequestMicListen(::handleAnimalSpeech)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedButton(
                        onClick = { startFindRound(autoListenAfter = false) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("next_animal_quiz_button"),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Yeni Hayvan Sesi", style = MaterialTheme.typography.titleMedium)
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
