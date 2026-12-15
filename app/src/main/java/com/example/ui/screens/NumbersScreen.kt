package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SpeechRecognitionState
import com.example.audio.TurkishSpeechMatcher
import com.example.data.CurriculumCatalog
import com.example.data.NumberStage
import com.example.ui.components.BouncyEmoji
import com.example.ui.components.ConfettiCelebrationOverlay
import com.example.ui.components.FloatingMeadowBackground
import com.example.ui.components.KidVoiceButton
import com.example.ui.components.ListeningWaveBar
import com.example.ui.components.MinikSpeechCard
import com.example.ui.components.MinikTopBar
import com.example.ui.theme.CoralJoy
import com.example.ui.theme.CoralJoyContainer
import com.example.ui.theme.GrassGreen
import com.example.ui.theme.GrassGreenContainer
import com.example.ui.theme.MinikTurquoise
import com.example.ui.theme.MinikTurquoiseContainer
import com.example.ui.theme.MinikTurquoiseDark
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SkyBlueContainer
import com.example.ui.theme.SunnyAmber
import com.example.ui.theme.SunnyAmberContainer
import com.example.ui.theme.SunnyAmberDark
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

private enum class NumbersTab { GUIDED_COUNTING, VOICE_QUIZ }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NumbersScreen(
    stars: Int,
    maxUnlockedStage: Int,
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
    onNumberLearned: (Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var activeTab by remember { mutableStateOf(NumbersTab.GUIDED_COUNTING) }

    // Guided Sequential Mode: ALWAYS starts automatically at 1 (no number grid selection!)
    var currentNumber by remember { mutableIntStateOf(1) }
    var tappedCount by remember { mutableIntStateOf(0) }
    var lastHeard by remember { mutableStateOf("") }
    var isCelebrating by remember { mutableStateOf(false) }
    var isTransitioning by remember { mutableStateOf(false) }

    // Quiz Mode state
    var quizTarget by remember { mutableIntStateOf(2) }
    var quizEmoji by remember { mutableStateOf("🍎") }
    var quizOptions by remember { mutableStateOf(listOf(1, 2, 4)) }

    var minikMessage by remember {
        mutableStateOf("Hadi 1'den başlayalım! Şimdi sen 'bir' de!")
    }

    val currentStage = when {
        currentNumber <= 10 -> NumberStage.UP_TO_10
        currentNumber <= 20 -> NumberStage.UP_TO_20
        currentNumber <= 50 -> NumberStage.UP_TO_50
        else -> NumberStage.UP_TO_100
    }

    fun handleGuidedSpeechResult(spoken: String) {
        if (isTransitioning) return
        lastHeard = spoken
        val expectedWord = CurriculumCatalog.numberInTurkish(currentNumber)
        val parsed = TurkishSpeechMatcher.extractNumber(spoken)
        val isCorrect = parsed == currentNumber || TurkishSpeechMatcher.matchesWord(spoken, expectedWord)

        if (isCorrect) {
            isTransitioning = true
            isCelebrating = true
            onNumberLearned(currentNumber)
            val nextNumber = if (currentNumber < 100) currentNumber + 1 else 1
            val praise = if (currentNumber < 100) {
                "Aferin sana! Harikasın, '$expectedWord' dedin! Şimdi sıradaki sayıya geçiyoruz!"
            } else {
                "Muhteşemsin! 100'e kadar tüm sayıları tamamladın!"
            }
            minikMessage = praise
            onEvaluateWithMinik(
                "Sıralı sayı öğrenme",
                "$currentNumber ($expectedWord)",
                spoken,
                true,
                praise,
                { reply -> minikMessage = reply },
                {
                    scope.launch {
                        delay(450L)
                        currentNumber = nextNumber
                        tappedCount = 0
                        lastHeard = ""
                        isCelebrating = false
                        isTransitioning = false
                    }
                }
            )
        } else {
            isCelebrating = false
            val retryMsg = "Sen '$spoken' dedin. Çok yaklaştın! Bu sayı $currentNumber, hadi tekrar '$expectedWord' diyelim!"
            minikMessage = retryMsg
            onEvaluateWithMinik(
                "Sıralı sayı öğrenme",
                "$currentNumber ($expectedWord)",
                spoken,
                false,
                retryMsg,
                { reply -> minikMessage = reply },
                {
                    if (isAutoListenReady && activeTab == NumbersTab.GUIDED_COUNTING && !isTransitioning) {
                        onRequestMicListen(::handleGuidedSpeechResult)
                    }
                }
            )
        }
    }

    fun advanceGuidedBySuccess() {
        if (isTransitioning) return
        isTransitioning = true
        isCelebrating = true
        onNumberLearned(currentNumber)
        val expectedWord = CurriculumCatalog.numberInTurkish(currentNumber)
        val nextNumber = if (currentNumber < 100) currentNumber + 1 else 1
        val praise = "Aferin sana! Tam $currentNumber, yani '$expectedWord'! Sıradaki sayıya geçiyoruz!"
        minikMessage = praise
        onSpeak(praise) {
            scope.launch {
                delay(400L)
                currentNumber = nextNumber
                tappedCount = 0
                lastHeard = ""
                isCelebrating = false
                isTransitioning = false
            }
        }
    }

    fun startQuizRound(autoListenAfter: Boolean = true) {
        val maxQuiz = when {
            maxUnlockedStage >= 2 -> 12
            else -> 9
        }
        val target = Random.nextInt(1, maxQuiz + 1)
        val distractors = (1..maxQuiz).filter { it != target }.shuffled().take(2)
        quizTarget = target
        quizEmoji = CurriculumCatalog.countingEmojis.random()
        quizOptions = (distractors + target).shuffled()
        isCelebrating = false
        isTransitioning = false
        lastHeard = ""
        val q = "Burada kaç tane var? Sayıp sesli söyle veya rakama dokun!"
        minikMessage = q
        onSpeak(q) {
            if (autoListenAfter && isAutoListenReady && activeTab == NumbersTab.VOICE_QUIZ) {
                onRequestMicListen { spoken ->
                    lastHeard = spoken
                    val parsed = TurkishSpeechMatcher.extractNumber(spoken)
                    val ok = parsed == quizTarget
                    if (ok) {
                        isTransitioning = true
                        isCelebrating = true
                        onNumberLearned(quizTarget)
                        val praise = "Aferin! Tam $quizTarget tane var! Yeni soruya geçiyoruz!"
                        minikMessage = praise
                        onEvaluateWithMinik(
                            "Sayı sayma oyunu",
                            "$quizTarget",
                            spoken,
                            true,
                            praise,
                            { minikMessage = it },
                            {
                                scope.launch {
                                    delay(450L)
                                    startQuizRound(autoListenAfter = true)
                                }
                            }
                        )
                    } else {
                        isCelebrating = false
                        val gentle = "Sen '$spoken' dedin. Birlikte sayalım, doğru cevap $quizTarget! Tekrar dene."
                        minikMessage = gentle
                        onSpeak(gentle) {
                            if (isAutoListenReady && activeTab == NumbersTab.VOICE_QUIZ) {
                                onRequestMicListen { retrySpoken ->
                                    if (TurkishSpeechMatcher.extractNumber(retrySpoken) == quizTarget) {
                                        isCelebrating = true
                                        onNumberLearned(quizTarget)
                                        onSpeak("Aferin! Doğru bildin!") {
                                            scope.launch {
                                                delay(400L)
                                                startQuizRound(autoListenAfter = true)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Automatically introduce currentNumber whenever it advances (starts automatically at 1!)
    LaunchedEffect(currentNumber, activeTab) {
        if (activeTab == NumbersTab.GUIDED_COUNTING && !isTransitioning) {
            val word = CurriculumCatalog.numberInTurkish(currentNumber)
            val prompt = if (currentNumber == 1) {
                "Hadi 1'den başlayalım! Bak burada bir tane elma var. Şimdi sen yüksek sesle 'bir' de!"
            } else {
                "Sıradaki sayımız $currentNumber! Yani '$word'. Şimdi sen '$word' de!"
            }
            minikMessage = prompt
            onSpeak(prompt) {
                if (isAutoListenReady && activeTab == NumbersTab.GUIDED_COUNTING && !isTransitioning) {
                    onRequestMicListen(::handleGuidedSpeechResult)
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onStopAllVoice()
        }
    }

    val celebrateScale by animateFloatAsState(
        targetValue = if (isCelebrating) 1.07f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "num_celebrate"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        FloatingMeadowBackground(tintColor = SkyBlue)

        Column(modifier = Modifier.fillMaxSize()) {
            MinikTopBar(
                title = "Sayıları Öğren",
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
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MinikSpeechCard(
                message = minikMessage,
                isSpeaking = isSpeaking,
                isListening = speechState is SpeechRecognitionState.Listening,
                isCelebrating = isCelebrating,
                rmsLevel = rmsLevel,
                onReplayClick = {
                    val word = CurriculumCatalog.numberInTurkish(currentNumber)
                    onSpeak("Bu sayı $currentNumber, yani $word. Hadi sen de '$word' de!") {
                        if (isAutoListenReady && activeTab == NumbersTab.GUIDED_COUNTING) {
                            onRequestMicListen(::handleGuidedSpeechResult)
                        }
                    }
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterChip(
                    selected = activeTab == NumbersTab.GUIDED_COUNTING,
                    onClick = {
                        activeTab = NumbersTab.GUIDED_COUNTING
                        isTransitioning = false
                        isCelebrating = false
                    },
                    label = { Text("Sırayla Say (1-100)", style = MaterialTheme.typography.labelLarge) },
                    modifier = Modifier.weight(1f).testTag("tab_numbers_learn"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SkyBlueContainer,
                        selectedLabelColor = SkyBlue
                    )
                )
                FilterChip(
                    selected = activeTab == NumbersTab.VOICE_QUIZ,
                    onClick = {
                        activeTab = NumbersTab.VOICE_QUIZ
                        startQuizRound()
                    },
                    label = { Text("Kaç Tane Var?", style = MaterialTheme.typography.labelLarge) },
                    modifier = Modifier.weight(1f).testTag("tab_numbers_quiz"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SunnyAmberContainer,
                        selectedLabelColor = SunnyAmberDark
                    )
                )
            }

            if (activeTab == NumbersTab.GUIDED_COUNTING) {
                // Stage progress indicator (automatic progression 1->10->20->50->100)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SkyBlueContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Aşama: ${currentStage.title} (${currentStage.subtitle})",
                                style = MaterialTheme.typography.labelLarge,
                                color = SkyBlue
                            )
                            Text(
                                text = "Sayı $currentNumber / ${currentStage.range.last}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MinikTurquoiseDark
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        val stageSize = (currentStage.range.last - currentStage.range.first + 1).toFloat()
                        val stageOffset = (currentNumber - currentStage.range.first + 1).toFloat()
                        LinearProgressIndicator(
                            progress = { (stageOffset / stageSize).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape),
                            color = SkyBlue,
                            trackColor = Color.White
                        )
                    }
                }

                // Giant Focused Automatic Number Stage (NO cluttered selection grid!)
                AnimatedContent(
                    targetState = currentNumber,
                    transitionSpec = {
                        (fadeIn() + scaleIn(initialScale = 0.9f)) togetherWith fadeOut()
                    },
                    label = "number_stage"
                ) { number ->
                    val numberWord = CurriculumCatalog.numberInTurkish(number)
                        .replaceFirstChar { it.uppercase() }

                    Surface(
                        shape = RoundedCornerShape(34.dp),
                        color = if (isCelebrating) GrassGreenContainer else MaterialTheme.colorScheme.surface,
                        tonalElevation = 5.dp,
                        shadowElevation = 5.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .scale(celebrateScale)
                            .testTag("active_number_card_$number")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(28.dp),
                                    color = SkyBlueContainer
                                ) {
                                    Text(
                                        text = "$number",
                                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 68.sp),
                                        color = SkyBlue,
                                        modifier = Modifier.padding(horizontal = 32.dp, vertical = 8.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Surface(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            onSpeak(CurriculumCatalog.numberInTurkish(number), null)
                                        },
                                    shape = CircleShape,
                                    color = MinikTurquoiseContainer
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                            contentDescription = "Sayıyı dinle",
                                            tint = MinikTurquoiseDark,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = numberWord,
                                style = MaterialTheme.typography.displayMedium,
                                color = if (isCelebrating) GrassGreen else MinikTurquoiseDark
                            )

                            // Visual countable items (for 1..15)
                            if (number <= 15) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(vertical = 4.dp)
                                ) {
                                    repeat(number) { idx ->
                                        val counted = idx < tappedCount
                                        Surface(
                                            modifier = Modifier
                                                .size(54.dp)
                                                .clip(CircleShape)
                                                .clickable {
                                                    tappedCount = (idx + 1).coerceAtLeast(tappedCount)
                                                    val spokenNum = CurriculumCatalog.numberInTurkish(tappedCount)
                                                    if (tappedCount >= number) {
                                                        advanceGuidedBySuccess()
                                                    } else {
                                                        onSpeak(spokenNum, null)
                                                    }
                                                },
                                            shape = CircleShape,
                                            color = if (counted) GrassGreenContainer else SunnyAmberContainer
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                BouncyEmoji(
                                                    emoji = if (counted) "✅" else "🍎",
                                                    fontSize = 26.sp,
                                                    phaseOffsetMs = idx * 140
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = "Sayıyı sesli söyle veya elmalara dokunup say!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            } else {
                                Text(
                                    text = "Mikrofona '$numberWord' de!",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (lastHeard.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isCelebrating) GrassGreenContainer else SkyBlueContainer
                                ) {
                                    Text(
                                        text = "Duyulan: \"$lastHeard\"",
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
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

                if (speechState is SpeechRecognitionState.Error) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CoralJoyContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = speechState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CoralJoy,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                KidVoiceButton(
                    isListening = speechState is SpeechRecognitionState.Listening,
                    enabled = canUseMic && !isTransitioning,
                    labelIdle = "Dinle ve '${CurriculumCatalog.numberInTurkish(currentNumber)}' De",
                    labelListening = "'${CurriculumCatalog.numberInTurkish(currentNumber)}' diyorum...",
                    onClick = {
                        onRequestMicListen(::handleGuidedSpeechResult)
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { advanceGuidedBySuccess() },
                        enabled = !isTransitioning,
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("number_confirm_next_button"),
                        shape = RoundedCornerShape(26.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = GrassGreen)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Söyledim, Sıradaki!", style = MaterialTheme.typography.labelLarge)
                    }

                    if (currentNumber > 1) {
                        OutlinedButton(
                            onClick = {
                                isTransitioning = false
                                isCelebrating = false
                                tappedCount = 0
                                lastHeard = ""
                                currentNumber = 1
                            },
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("number_restart_button"),
                            shape = RoundedCornerShape(26.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "1'den başla")
                        }
                    }
                }
            } else {
                // Interactive "Kaç Tane Var?" Quiz with auto-listen & auto-advance on correct answer
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Sence burada kaç tane var?",
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            repeat(quizTarget) {
                                Text(text = quizEmoji, fontSize = 44.sp)
                            }
                        }
                    }
                }

                ListeningWaveBar(
                    isListening = speechState is SpeechRecognitionState.Listening,
                    rmsLevel = rmsLevel,
                    partialText = partialTranscript
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    quizOptions.forEach { option ->
                        Button(
                            onClick = {
                                if (isTransitioning) return@Button
                                if (option == quizTarget) {
                                    isTransitioning = true
                                    isCelebrating = true
                                    onNumberLearned(quizTarget)
                                    val praise = "Aferin! Tam $quizTarget tane var! Yeni soruya geçiyoruz!"
                                    minikMessage = praise
                                    onSpeak(praise) {
                                        scope.launch {
                                            delay(450L)
                                            startQuizRound(autoListenAfter = true)
                                        }
                                    }
                                } else {
                                    isCelebrating = false
                                    val gentle = "Çok yaklaştın! Haydi tekrar sayalım, burada $quizTarget tane var."
                                    minikMessage = gentle
                                    onSpeak(gentle, null)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(74.dp)
                                .testTag("quiz_option_$option"),
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SkyBlueContainer,
                                contentColor = SkyBlue
                            )
                        ) {
                            Text(
                                text = "$option",
                                style = MaterialTheme.typography.displayMedium
                            )
                        }
                    }
                }

                KidVoiceButton(
                    isListening = speechState is SpeechRecognitionState.Listening,
                    enabled = canUseMic && !isTransitioning,
                    labelIdle = "Sesli Cevap Ver",
                    labelListening = "Sayıyı Söyle...",
                    onClick = {
                        onRequestMicListen { spoken ->
                            val parsed = TurkishSpeechMatcher.extractNumber(spoken)
                            val ok = parsed == quizTarget
                            if (ok) {
                                isTransitioning = true
                                isCelebrating = true
                                onNumberLearned(quizTarget)
                                val praise = "Aferin! $quizTarget dediğini duydum! Yeni soruya geçiyoruz!"
                                minikMessage = praise
                                onEvaluateWithMinik(
                                    "Sayı sayma oyunu",
                                    "$quizTarget",
                                    spoken,
                                    true,
                                    praise,
                                    { minikMessage = it },
                                    {
                                        scope.launch {
                                            delay(450L)
                                            startQuizRound(autoListenAfter = true)
                                        }
                                    }
                                )
                            } else {
                                isCelebrating = false
                                val retry = "Sen '$spoken' dedin. Burada $quizTarget tane var, tekrar deneyelim!"
                                minikMessage = retry
                                onEvaluateWithMinik(
                                    "Sayı sayma oyunu",
                                    "$quizTarget",
                                    spoken,
                                    false,
                                    retry,
                                    { minikMessage = it },
                                    null
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = { startQuizRound(autoListenAfter = false) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("next_number_quiz_button"),
                    shape = RoundedCornerShape(26.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Yeni Soru Getir", style = MaterialTheme.typography.titleMedium)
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
