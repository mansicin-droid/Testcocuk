package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.runtime.mutableStateListOf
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
import com.example.data.GameType
import com.example.ui.components.BouncyEmoji
import com.example.ui.components.ConfettiCelebrationOverlay
import com.example.ui.components.FloatingMeadowBackground
import com.example.ui.components.KidVoiceButton
import com.example.ui.components.ListeningWaveBar
import com.example.ui.components.MinikSpeechCard
import com.example.ui.components.MinikTopBar
import com.example.ui.components.SpeechErrorBanner
import com.example.ui.theme.BerryPurple
import com.example.ui.theme.GrassGreen
import com.example.ui.theme.GrassGreenContainer
import com.example.ui.theme.MinikTurquoise
import com.example.ui.theme.MinikTurquoiseContainer
import com.example.ui.theme.SkyBlueContainer
import com.example.ui.theme.SunnyAmberContainer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

@Composable
fun GamesScreen(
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
    onGameCompleted: (gameId: String, gameTitle: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedGame by remember { mutableStateOf<GameType?>(null) }

    BackHandler(enabled = selectedGame != null) {
        onStopAllVoice()
        selectedGame = null
    }

    DisposableEffect(Unit) {
        onDispose { onStopAllVoice() }
    }

    if (selectedGame == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            FloatingMeadowBackground(tintColor = BerryPurple)

            Column(modifier = Modifier.fillMaxSize()) {
                MinikTopBar(
                    title = "Eğitici Oyunlar",
                    stars = stars,
                    onBack = {
                        onStopAllVoice()
                        onBack()
                    }
                )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 820.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val intro = "Hangi oyunu oynamak istersin? Her oyunda yıldız kazanabilirsin!"
                MinikSpeechCard(
                    message = intro,
                    isSpeaking = isSpeaking,
                    isListening = false,
                    onReplayClick = { onSpeak(intro, null) }
                )

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 158.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(GameType.entries) { game ->
                        Surface(
                            modifier = Modifier
                                .height(160.dp)
                                .testTag("game_card_${game.id}")
                                .clip(RoundedCornerShape(28.dp))
                                .clickable { selectedGame = game },
                            shape = RoundedCornerShape(28.dp),
                            color = game.accentColor.copy(alpha = 0.14f),
                            tonalElevation = 3.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Surface(
                                    modifier = Modifier.size(56.dp),
                                    shape = CircleShape,
                                    color = Color.White
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        BouncyEmoji(game.emoji, fontSize = 28.sp)
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = game.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = game.accentColor,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = game.subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
            }
            }
        }
    } else {
        GamePlayArena(
            game = selectedGame!!,
            stars = stars,
            isSpeaking = isSpeaking,
            speechState = speechState,
            rmsLevel = rmsLevel,
            partialTranscript = partialTranscript,
            canUseMic = canUseMic,
            isAutoListenReady = isAutoListenReady,
            onSpeak = onSpeak,
            onPlayAnimalSound = onPlayAnimalSound,
            onRequestMicListen = onRequestMicListen,
            onWin = { onGameCompleted(selectedGame!!.id, selectedGame!!.title) },
            onBackToHub = {
                onStopAllVoice()
                selectedGame = null
            },
            modifier = modifier
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GamePlayArena(
    game: GameType,
    stars: Int,
    isSpeaking: Boolean,
    speechState: SpeechRecognitionState,
    rmsLevel: Float,
    partialTranscript: String,
    canUseMic: Boolean,
    isAutoListenReady: Boolean,
    onSpeak: (text: String, onFinished: (() -> Unit)?) -> Unit,
    onPlayAnimalSound: (AnimalSoundKind) -> Unit,
    onRequestMicListen: (onRecognized: (String) -> Unit) -> Unit,
    onWin: () -> Unit,
    onBackToHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var roundSeed by remember(game) { mutableIntStateOf(0) }
    var isCelebrating by remember(game) { mutableStateOf(false) }
    var isTransitioning by remember(game, roundSeed) { mutableStateOf(false) }
    var minikMessage by remember(game) { mutableStateOf("Hadi oynayalım!") }

    fun celebrateAndAdvance(praise: String) {
        if (isTransitioning) return
        isTransitioning = true
        isCelebrating = true
        onWin()
        minikMessage = praise
        onSpeak(praise) {
            scope.launch {
                delay(450L)
                isCelebrating = false
                roundSeed++
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        FloatingMeadowBackground(tintColor = game.accentColor)

        Column(modifier = Modifier.fillMaxSize()) {
            MinikTopBar(
                title = game.title,
                stars = stars,
                onBack = onBackToHub
            )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.CenterHorizontally)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MinikSpeechCard(
                message = minikMessage,
                isSpeaking = isSpeaking,
                isListening = speechState is SpeechRecognitionState.Listening,
                isCelebrating = isCelebrating,
                rmsLevel = rmsLevel,
                onReplayClick = { onSpeak(minikMessage, null) }
            )

            when (game) {
                GameType.COUNT_OBJECTS -> {
                    val target = remember(roundSeed) { Random.nextInt(1, 9) }
                    val emoji = remember(roundSeed) { CurriculumCatalog.countingEmojis.random() }
                    val options = remember(roundSeed) {
                        val other = (1..9).filter { it != target }.shuffled().take(2)
                        (other + target).shuffled()
                    }
                    fun handleCountObjectsSpeech(spoken: String) {
                        if (isTransitioning) return
                        if (TurkishSpeechMatcher.extractNumber(spoken) == target) {
                            celebrateAndAdvance("Aferin! Tam $target tane var!")
                        } else {
                            minikMessage = "Sen '$spoken' dedin. Burada $target tane var! Şimdi sen '$target' de!"
                            onSpeak(minikMessage) {
                                if (isAutoListenReady && !isTransitioning) {
                                    onRequestMicListen(::handleCountObjectsSpeech)
                                }
                            }
                        }
                    }
                    LaunchedEffect(roundSeed) {
                        isCelebrating = false
                        minikMessage = "Resimde kaç tane var? Sayıp söyle veya rakama dokun!"
                        onSpeak(minikMessage) {
                            if (isAutoListenReady && !isTransitioning) {
                                onRequestMicListen(::handleCountObjectsSpeech)
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FlowRow(
                            modifier = Modifier.padding(24.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            repeat(target) { Text(emoji, fontSize = 44.sp) }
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
                        options.forEach { opt ->
                            Button(
                                onClick = {
                                    if (opt == target) {
                                        celebrateAndAdvance("Aferin! Tam $target tane var!")
                                    } else {
                                        isCelebrating = false
                                        minikMessage = "Çok yaklaştın! Doğru cevap $target."
                                        onSpeak(minikMessage, null)
                                    }
                                },
                                modifier = Modifier.weight(1f).height(70.dp),
                                shape = RoundedCornerShape(24.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SkyBlueContainer,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                )
                            ) {
                                Text("$opt", style = MaterialTheme.typography.displayMedium)
                            }
                        }
                    }

                    KidVoiceButton(
                        isListening = speechState is SpeechRecognitionState.Listening,
                        enabled = canUseMic && !isTransitioning,
                        labelIdle = "Kaç Tane Olduğunu Söyle",
                        labelListening = "Dinliyorum...",
                        onClick = { onRequestMicListen(::handleCountObjectsSpeech) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                GameType.FIND_NUMBER -> {
                    val target = remember(roundSeed) { Random.nextInt(1, 11) }
                    val options = remember(roundSeed) {
                        val other = (1..10).filter { it != target }.shuffled().take(3)
                        (other + target).shuffled()
                    }
                    LaunchedEffect(roundSeed) {
                        isCelebrating = false
                        val word = CurriculumCatalog.numberInTurkish(target)
                        minikMessage = "'$word' rakamını bulabilir misin? ($target)"
                        onSpeak("$word rakamına dokun bakalım!", null)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        options.forEach { opt ->
                            Button(
                                onClick = {
                                    if (opt == target) {
                                        celebrateAndAdvance("Aferin! $target rakamını hemen buldun!")
                                    } else {
                                        isCelebrating = false
                                        minikMessage = "Bu $opt. Biz $target rakamını arıyoruz!"
                                        onSpeak(minikMessage, null)
                                    }
                                },
                                modifier = Modifier.weight(1f).height(82.dp),
                                shape = RoundedCornerShape(24.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SunnyAmberContainer,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                )
                            ) {
                                Text("$opt", style = MaterialTheme.typography.displayMedium)
                            }
                        }
                    }
                }

                GameType.WHICH_COLOR -> {
                    val target = remember(roundSeed) { CurriculumCatalog.colors.random() }
                    val options = remember(roundSeed) {
                        val other = CurriculumCatalog.colors.filter { it.id != target.id }.shuffled().take(2)
                        (other + target).shuffled()
                    }
                    fun handleWhichColorSpeech(spoken: String) {
                        if (isTransitioning) return
                        if (TurkishSpeechMatcher.matchesWord(spoken, target.name)) {
                            celebrateAndAdvance("Aferin! Bu renk ${target.name}!")
                        } else {
                            minikMessage = "Sen '$spoken' dedin. Bu renk ${target.name}! Hadi '${target.name}' de!"
                            onSpeak(minikMessage) {
                                if (isAutoListenReady && !isTransitioning) {
                                    onRequestMicListen(::handleWhichColorSpeech)
                                }
                            }
                        }
                    }
                    LaunchedEffect(roundSeed) {
                        isCelebrating = false
                        minikMessage = "Bu daire hangi renk? Söyle veya dokun!"
                        onSpeak(minikMessage) {
                            if (isAutoListenReady && !isTransitioning) {
                                onRequestMicListen(::handleWhichColorSpeech)
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(130.dp)
                            .clip(CircleShape)
                            .background(target.color),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(target.emoji, fontSize = 54.sp)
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
                        options.forEach { opt ->
                            Button(
                                onClick = {
                                    if (opt.id == target.id) {
                                        celebrateAndAdvance("Aferin! Bu renk ${target.name}!")
                                    } else {
                                        isCelebrating = false
                                        minikMessage = "Çok yaklaştın! Bu renk ${target.name}."
                                        onSpeak(minikMessage, null)
                                    }
                                },
                                modifier = Modifier.weight(1f).height(64.dp),
                                shape = RoundedCornerShape(22.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = opt.color.copy(alpha = 0.25f),
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                )
                            ) {
                                Text(opt.name, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }

                    KidVoiceButton(
                        isListening = speechState is SpeechRecognitionState.Listening,
                        enabled = canUseMic && !isTransitioning,
                        labelIdle = "Rengi Söyle",
                        labelListening = "Dinliyorum...",
                        onClick = { onRequestMicListen(::handleWhichColorSpeech) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                GameType.GUESS_ANIMAL -> {
                    val target = remember(roundSeed) { CurriculumCatalog.animals.random() }
                    val options = remember(roundSeed) {
                        val other = CurriculumCatalog.animals.filter { it.id != target.id }.shuffled().take(2)
                        (other + target).shuffled()
                    }
                    fun handleGuessAnimalSpeech(spoken: String) {
                        if (isTransitioning) return
                        if (TurkishSpeechMatcher.matchesWord(spoken, target.name)) {
                            celebrateAndAdvance("Aferin! Bu bir ${target.name}!")
                        } else {
                            minikMessage = "Sen '$spoken' dedin. Bu hayvan ${target.name}! Hadi '${target.name}' de!"
                            onSpeak(minikMessage) {
                                if (isAutoListenReady && !isTransitioning) {
                                    onRequestMicListen(::handleGuessAnimalSpeech)
                                }
                            }
                        }
                    }
                    LaunchedEffect(roundSeed) {
                        isCelebrating = false
                        minikMessage = "Sesi dinle! '${target.soundWord}' diyen hayvan hangisi?"
                        onPlayAnimalSound(target.soundKind)
                        onSpeak("Sesi dinle ve hayvanı söyle!") {
                            if (isAutoListenReady && !isTransitioning) {
                                onRequestMicListen(::handleGuessAnimalSpeech)
                            }
                        }
                    }

                    Button(
                        onClick = { onPlayAnimalSound(target.soundKind) },
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = GrassGreen)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sesi Tekrar Dinle", style = MaterialTheme.typography.titleMedium)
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
                        options.forEach { opt ->
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(124.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .clickable {
                                        if (opt.id == target.id) {
                                            celebrateAndAdvance("Aferin! Bu bir ${target.name}!")
                                        } else {
                                            isCelebrating = false
                                            minikMessage = "Güzel tahmin! Doğru hayvan ${target.name}."
                                            onSpeak(minikMessage, null)
                                        }
                                    },
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 3.dp
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(opt.emoji, fontSize = 44.sp)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(opt.name, style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        }
                    }

                    KidVoiceButton(
                        isListening = speechState is SpeechRecognitionState.Listening,
                        enabled = canUseMic && !isTransitioning,
                        labelIdle = "Hayvanı Söyle",
                        labelListening = "Dinliyorum...",
                        onClick = { onRequestMicListen(::handleGuessAnimalSpeech) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                GameType.COMPLETE_WORD -> {
                    val template = remember(roundSeed) { CurriculumCatalog.sentences.random() }
                    var filledWord by remember(roundSeed) { mutableStateOf<String?>(null) }

                    fun handleCompleteWordSpeech(spoken: String) {
                        if (isTransitioning) return
                        if (TurkishSpeechMatcher.matchesWord(spoken, template.correctWord)) {
                            filledWord = template.correctWord
                            celebrateAndAdvance("Aferin! '${template.fullSentence}'!")
                        } else {
                            minikMessage = "Sen '$spoken' dedin. Bu cümlede '${template.correctWord}' olacak! Hadi '${template.correctWord}' de!"
                            onSpeak(minikMessage) {
                                if (isAutoListenReady && !isTransitioning) {
                                    onRequestMicListen(::handleCompleteWordSpeech)
                                }
                            }
                        }
                    }

                    LaunchedEffect(roundSeed) {
                        isCelebrating = false
                        val choicesSpoken = template.options.joinToString(", ")
                        minikMessage = "${template.prefix} ... ${template.suffix} Sence hangisi: $choicesSpoken?"
                        onSpeak(minikMessage) {
                            if (isAutoListenReady && !isTransitioning) {
                                onRequestMicListen(::handleCompleteWordSpeech)
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = if (filledWord != null) GrassGreenContainer else MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(template.emoji, fontSize = 56.sp)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "${template.prefix} ${filledWord ?: "____"} ${template.suffix}",
                                style = MaterialTheme.typography.headlineMedium,
                                textAlign = TextAlign.Center
                            )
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
                        template.options.forEach { opt ->
                            val wordObj = CurriculumCatalog.words.firstOrNull {
                                it.word.equals(opt, ignoreCase = true)
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(92.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .clickable {
                                        if (opt == template.correctWord) {
                                            filledWord = opt
                                            celebrateAndAdvance("Aferin! '${template.fullSentence}'!")
                                        } else {
                                            isCelebrating = false
                                            minikMessage = "Bu '$opt'. Resme göre doğrusu '${template.correctWord}'!"
                                            onSpeak(minikMessage, null)
                                        }
                                    },
                                shape = RoundedCornerShape(22.dp),
                                color = SkyBlueContainer
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(wordObj?.emoji ?: "💬", fontSize = 26.sp)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(opt, style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        }
                    }

                    KidVoiceButton(
                        isListening = speechState is SpeechRecognitionState.Listening,
                        enabled = canUseMic && !isTransitioning,
                        labelIdle = "Eksik Kelimeyi Söyle",
                        labelListening = "Dinliyorum...",
                        onClick = { onRequestMicListen(::handleCompleteWordSpeech) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                GameType.BIG_OR_SMALL -> {
                    val askBig = remember(roundSeed) { Random.nextBoolean() }
                    val pair = remember(roundSeed) {
                        listOf("🐘" to "🐭", "🦁" to "🐥", "🐳" to "🐟", "🌳" to "🌸").random()
                    }
                    val leftIsBig = remember(roundSeed) { Random.nextBoolean() }
                    val leftEmoji = if (leftIsBig) pair.first else pair.second
                    val rightEmoji = if (leftIsBig) pair.second else pair.first

                    LaunchedEffect(roundSeed) {
                        isCelebrating = false
                        minikMessage = if (askBig) "Hangisi daha BÜYÜK? Dokun!" else "Hangisi daha KÜÇÜK? Dokun!"
                        onSpeak(minikMessage, null)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        listOf(true to leftEmoji, false to rightEmoji).forEach { (isLeft, emoji) ->
                            val isBigCard = (isLeft && leftIsBig) || (!isLeft && !leftIsBig)
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(172.dp)
                                    .clip(RoundedCornerShape(28.dp))
                                    .clickable {
                                        val correct = if (askBig) isBigCard else !isBigCard
                                        if (correct) {
                                            celebrateAndAdvance("Aferin! Doğru olanı buldun!")
                                        } else {
                                            isCelebrating = false
                                            minikMessage = if (askBig) {
                                                "Bir daha bakalım! Daha büyük olanı seçelim."
                                            } else {
                                                "Bir daha bakalım! Daha küçük olanı seçelim."
                                            }
                                            onSpeak(minikMessage, null)
                                        }
                                    },
                                shape = RoundedCornerShape(28.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 4.dp
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = emoji,
                                        fontSize = if (isBigCard) 76.sp else 36.sp
                                    )
                                }
                            }
                        }
                    }
                }

                GameType.MEMORY_MATCH -> {
                    MemoryMatchMiniGame(
                        roundSeed = roundSeed,
                        onSpeak = { onSpeak(it, null) },
                        onUpdateMessage = { minikMessage = it },
                        onCelebrate = { isCelebrating = it },
                        onWin = { celebrateAndAdvance("Müthiş! Tüm kartları eşleştirdin!") }
                    )
                }

                GameType.VOICE_QUIZ -> {
                    val questions = remember {
                        listOf(
                            Triple("Güneş hangi renktir?", "Sarı", listOf("Sarı", "Mavi", "Yeşil")),
                            Triple("Miyav diyen hayvan hangisi?", "Kedi", listOf("Kedi", "İnek", "Fil")),
                            Triple("Bir elimizde kaç parmak var?", "5", listOf("3", "5", "8")),
                            Triple("Gökyüzü gündüz hangi renktir?", "Mavi", listOf("Mavi", "Turuncu", "Mor"))
                        )
                    }
                    val q = questions[roundSeed % questions.size]

                    fun handleVoiceQuizSpeech(spoken: String) {
                        if (isTransitioning) return
                        val ok = TurkishSpeechMatcher.matchesWord(spoken, q.second) ||
                            (q.second == "5" && TurkishSpeechMatcher.extractNumber(spoken) == 5)
                        if (ok) {
                            celebrateAndAdvance("Aferin! '${q.second}' diyerek doğru bildin!")
                        } else {
                            isCelebrating = false
                            minikMessage = "Sen '$spoken' dedin! Doğru cevap ${q.second}. Hadi '${q.second}' de!"
                            onSpeak(minikMessage) {
                                if (isAutoListenReady && !isTransitioning) {
                                    onRequestMicListen(::handleVoiceQuizSpeech)
                                }
                            }
                        }
                    }

                    LaunchedEffect(roundSeed) {
                        isCelebrating = false
                        minikMessage = q.first
                        onSpeak(q.first) {
                            if (isAutoListenReady && !isTransitioning) {
                                onRequestMicListen(::handleVoiceQuizSpeech)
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
                        q.third.forEach { opt ->
                            Button(
                                onClick = {
                                    if (opt == q.second) {
                                        celebrateAndAdvance("Aferin! Doğru cevap ${q.second}!")
                                    } else {
                                        isCelebrating = false
                                        minikMessage = "Çok güzel deneme! Doğru cevap ${q.second}."
                                        onSpeak(minikMessage, null)
                                    }
                                },
                                modifier = Modifier.weight(1f).height(62.dp),
                                shape = RoundedCornerShape(22.dp)
                            ) {
                                Text(opt, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }

                    KidVoiceButton(
                        isListening = speechState is SpeechRecognitionState.Listening,
                        enabled = canUseMic && !isTransitioning,
                        labelIdle = "Sesli Yarış!",
                        labelListening = "Cevabını Söyle...",
                        onClick = { onRequestMicListen(::handleVoiceQuizSpeech) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            OutlinedButton(
                onClick = { roundSeed++ },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("game_next_round_button"),
                shape = RoundedCornerShape(26.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Yeni Tur", style = MaterialTheme.typography.titleMedium)
            }
        }
        }

        ConfettiCelebrationOverlay(
            visible = isCelebrating,
            modifier = Modifier.fillMaxSize()
        )
    }
}

private data class MemoryCardState(
    val id: Int,
    val emoji: String,
    val isFaceUp: Boolean = false,
    val isMatched: Boolean = false
)

@Composable
private fun MemoryMatchMiniGame(
    roundSeed: Int,
    onSpeak: (String) -> Unit,
    onUpdateMessage: (String) -> Unit,
    onCelebrate: (Boolean) -> Unit,
    onWin: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val cards = remember(roundSeed) {
        val emojis = listOf("🍎", "🐶", "⭐").flatMap { listOf(it, it) }.shuffled()
        mutableStateListOf<MemoryCardState>().apply {
            emojis.forEachIndexed { idx, e -> add(MemoryCardState(idx, e)) }
        }
    }
    var firstFlippedIndex by remember(roundSeed) { mutableStateOf<Int?>(null) }
    var isBusy by remember(roundSeed) { mutableStateOf(false) }

    LaunchedEffect(roundSeed) {
        onCelebrate(false)
        val msg = "Kartlara dokun ve aynı resimleri eşleştir!"
        onUpdateMessage(msg)
        onSpeak(msg)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        cards.chunked(3).forEachIndexed { rowIdx, rowCards ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowCards.forEachIndexed { colIdx, card ->
                    val index = rowIdx * 3 + colIdx
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(104.dp)
                            .testTag("memory_card_$index")
                            .clip(RoundedCornerShape(24.dp))
                            .clickable(enabled = !isBusy && !card.isFaceUp && !card.isMatched) {
                                cards[index] = card.copy(isFaceUp = true)
                                val prev = firstFlippedIndex
                                if (prev == null) {
                                    firstFlippedIndex = index
                                } else {
                                    firstFlippedIndex = null
                                    if (cards[prev].emoji == cards[index].emoji) {
                                        cards[prev] = cards[prev].copy(isMatched = true)
                                        cards[index] = cards[index].copy(isMatched = true)
                                        if (cards.all { it.isMatched }) {
                                            onWin()
                                        } else {
                                            onUpdateMessage("Harika eşleşme!")
                                        }
                                    } else {
                                        isBusy = true
                                        scope.launch {
                                            delay(700L)
                                            cards[prev] = cards[prev].copy(isFaceUp = false)
                                            cards[index] = cards[index].copy(isFaceUp = false)
                                            isBusy = false
                                        }
                                    }
                                }
                            },
                        shape = RoundedCornerShape(24.dp),
                        color = when {
                            card.isMatched -> GrassGreenContainer
                            card.isFaceUp -> SunnyAmberContainer
                            else -> MinikTurquoiseContainer
                        },
                        tonalElevation = 3.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (card.isFaceUp || card.isMatched) card.emoji else "❓",
                                fontSize = 38.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
