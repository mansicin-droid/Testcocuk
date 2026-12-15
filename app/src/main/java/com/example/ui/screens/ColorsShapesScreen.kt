package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SpeechRecognitionState
import com.example.audio.TurkishSpeechMatcher
import com.example.data.CurriculumCatalog
import com.example.data.ShapeKind
import com.example.ui.components.BouncyEmoji
import com.example.ui.components.ConfettiCelebrationOverlay
import com.example.ui.components.FloatingMeadowBackground
import com.example.ui.components.KidVoiceButton
import com.example.ui.components.ListeningWaveBar
import com.example.ui.components.MinikSpeechCard
import com.example.ui.components.MinikTopBar
import com.example.ui.components.SpeechErrorBanner
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private enum class ColorShapeMode { COLORS, SHAPES, QUIZ }

@Composable
fun ColorsShapesScreen(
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
    onColorOrShapeLearned: (id: String, category: String, label: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf(ColorShapeMode.COLORS) }
    var isCelebrating by remember { mutableStateOf(false) }
    var isTransitioning by remember { mutableStateOf(false) }
    var minikMessage by remember {
        mutableStateOf("Bir renge dokun, adını birlikte söyleyelim!")
    }

    var quizIsColor by remember { mutableStateOf(true) }
    var quizColorIdx by remember { mutableIntStateOf(0) }
    var quizShapeIdx by remember { mutableIntStateOf(0) }

    fun handleQuizSpeech(spoken: String, expectedName: String, id: String, category: String) {
        if (isTransitioning) return
        val ok = TurkishSpeechMatcher.matchesWord(spoken, expectedName)
        if (ok) {
            isTransitioning = true
            isCelebrating = true
            onColorOrShapeLearned(id, category, expectedName)
            val fallback = "Aferin! '$expectedName' diyerek doğru bildin! Yeni soruya geçiyoruz!"
            minikMessage = fallback
            onEvaluateWithMinik(
                if (quizIsColor) "Renk tanıma" else "Şekil tanıma",
                expectedName,
                spoken,
                true,
                fallback,
                { minikMessage = it },
                {
                    scope.launch {
                        delay(450L)
                        quizIsColor = Random.nextBoolean()
                        isCelebrating = false
                        isTransitioning = false
                        if (quizIsColor) {
                            quizColorIdx = Random.nextInt(CurriculumCatalog.colors.size)
                            val c = CurriculumCatalog.colors[quizColorIdx]
                            minikMessage = "Bu ${c.exampleLabel.lowercase()} hangi renk? Söyle veya seç!"
                        } else {
                            quizShapeIdx = Random.nextInt(CurriculumCatalog.shapes.size)
                            val s = CurriculumCatalog.shapes[quizShapeIdx]
                            minikMessage = "Bu nesne hangi şekil? (${s.exampleLabel})"
                        }
                        onSpeak(minikMessage) {
                            if (isAutoListenReady && mode == ColorShapeMode.QUIZ && !isTransitioning) {
                                val nextExp = if (quizIsColor) CurriculumCatalog.colors[quizColorIdx].name else CurriculumCatalog.shapes[quizShapeIdx].name
                                val nextId = if (quizIsColor) CurriculumCatalog.colors[quizColorIdx].id else CurriculumCatalog.shapes[quizShapeIdx].id
                                val nextCat = if (quizIsColor) "color" else "shape"
                                onRequestMicListen { sp -> handleQuizSpeech(sp, nextExp, nextId, nextCat) }
                            }
                        }
                    }
                }
            )
        } else {
            isCelebrating = false
            val fallback = "Sen '$spoken' dedin. Doğrusu $expectedName olacak! Bir daha söyler misin?"
            minikMessage = fallback
            onEvaluateWithMinik(
                if (quizIsColor) "Renk tanıma" else "Şekil tanıma",
                expectedName,
                spoken,
                false,
                fallback,
                { minikMessage = it },
                {
                    if (isAutoListenReady && mode == ColorShapeMode.QUIZ && !isTransitioning) {
                        onRequestMicListen { sp -> handleQuizSpeech(sp, expectedName, id, category) }
                    }
                }
            )
        }
    }

    fun nextQuizQuestion(autoListenAfter: Boolean = true) {
        quizIsColor = Random.nextBoolean()
        isCelebrating = false
        isTransitioning = false
        if (quizIsColor) {
            quizColorIdx = Random.nextInt(CurriculumCatalog.colors.size)
            val c = CurriculumCatalog.colors[quizColorIdx]
            minikMessage = "Bu ${c.exampleLabel.lowercase()} hangi renk? Söyle veya seç!"
        } else {
            quizShapeIdx = Random.nextInt(CurriculumCatalog.shapes.size)
            val s = CurriculumCatalog.shapes[quizShapeIdx]
            minikMessage = "Bu nesne hangi şekil? (${s.exampleLabel})"
        }
        onSpeak(minikMessage) {
            if (autoListenAfter && isAutoListenReady && mode == ColorShapeMode.QUIZ && !isTransitioning) {
                val exp = if (quizIsColor) CurriculumCatalog.colors[quizColorIdx].name else CurriculumCatalog.shapes[quizShapeIdx].name
                val id = if (quizIsColor) CurriculumCatalog.colors[quizColorIdx].id else CurriculumCatalog.shapes[quizShapeIdx].id
                val cat = if (quizIsColor) "color" else "shape"
                onRequestMicListen { sp -> handleQuizSpeech(sp, exp, id, cat) }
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
        FloatingMeadowBackground()

        Column(modifier = Modifier.fillMaxSize()) {
            MinikTopBar(
                title = "Renkler & Şekiller",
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
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = mode == ColorShapeMode.COLORS,
                    onClick = {
                        onStopAllVoice()
                        mode = ColorShapeMode.COLORS
                        isCelebrating = false
                        isTransitioning = false
                        minikMessage = "Renklere dokun ve sesli dinle!"
                        onSpeak(minikMessage, null)
                    },
                    label = { Text("Renkler", style = MaterialTheme.typography.labelLarge) },
                    modifier = Modifier.weight(1f).testTag("tab_colors")
                )
                FilterChip(
                    selected = mode == ColorShapeMode.SHAPES,
                    onClick = {
                        onStopAllVoice()
                        mode = ColorShapeMode.SHAPES
                        isCelebrating = false
                        isTransitioning = false
                        minikMessage = "Şekillere dokun ve isimlerini öğren!"
                        onSpeak(minikMessage, null)
                    },
                    label = { Text("Şekiller", style = MaterialTheme.typography.labelLarge) },
                    modifier = Modifier.weight(1f).testTag("tab_shapes")
                )
                FilterChip(
                    selected = mode == ColorShapeMode.QUIZ,
                    onClick = {
                        onStopAllVoice()
                        mode = ColorShapeMode.QUIZ
                        nextQuizQuestion()
                    },
                    label = { Text("Soru-Cevap", style = MaterialTheme.typography.labelLarge) },
                    modifier = Modifier.weight(1f).testTag("tab_color_shape_quiz")
                )
            }

            when (mode) {
                ColorShapeMode.COLORS -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 148.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(CurriculumCatalog.colors) { item ->
                            Surface(
                                modifier = Modifier
                                    .height(142.dp)
                                    .testTag("color_card_${item.id}")
                                    .clip(RoundedCornerShape(26.dp))
                                    .clickable {
                                        isCelebrating = true
                                        val msg = "${item.name}! Örneğin ${item.exampleLabel.lowercase()}."
                                        minikMessage = msg
                                        onSpeak(msg, null)
                                        onColorOrShapeLearned(item.id, "color", item.name)
                                    },
                                shape = RoundedCornerShape(26.dp),
                                color = item.color.copy(alpha = 0.18f),
                                tonalElevation = 2.dp
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(item.color),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        BouncyEmoji(item.emoji, fontSize = 26.sp)
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = item.exampleLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                ColorShapeMode.SHAPES -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 148.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(CurriculumCatalog.shapes) { shape ->
                            Surface(
                                modifier = Modifier
                                    .height(152.dp)
                                    .testTag("shape_card_${shape.id}")
                                    .clip(RoundedCornerShape(26.dp))
                                    .clickable {
                                        isCelebrating = true
                                        val msg = "Bu bir ${shape.name}! Tıpkı ${shape.exampleLabel.lowercase()} gibi."
                                        minikMessage = msg
                                        onSpeak(msg, null)
                                        onColorOrShapeLearned(shape.id, "shape", shape.name)
                                    },
                                shape = RoundedCornerShape(26.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 3.dp
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    GeometricShapeIcon(
                                        kind = shape.kind,
                                        color = shape.color,
                                        size = 64.dp
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = shape.name,
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    Text(
                                        text = shape.exampleLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                ColorShapeMode.QUIZ -> {
                    val targetColor = CurriculumCatalog.colors[quizColorIdx]
                    val targetShape = CurriculumCatalog.shapes[quizShapeIdx]
                    val expectedName = if (quizIsColor) targetColor.name else targetShape.name

                    val options = remember(quizIsColor, quizColorIdx, quizShapeIdx) {
                        if (quizIsColor) {
                            val others = CurriculumCatalog.colors.filter { it.id != targetColor.id }.shuffled().take(2)
                            (others + targetColor).shuffled().map { it.name to it.color }
                        } else {
                            val others = CurriculumCatalog.shapes.filter { it.id != targetShape.id }.shuffled().take(2)
                            (others + targetShape).shuffled().map { it.name to it.color }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = RoundedCornerShape(30.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 4.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (quizIsColor) {
                                    Box(
                                        modifier = Modifier
                                            .size(106.dp)
                                            .clip(CircleShape)
                                            .background(targetColor.color),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(targetColor.emoji, fontSize = 52.sp)
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "Bu hangi renk?",
                                        style = MaterialTheme.typography.headlineMedium
                                    )
                                } else {
                                    GeometricShapeIcon(
                                        kind = targetShape.kind,
                                        color = targetShape.color,
                                        size = 104.dp
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "Bu hangi şekil?",
                                        style = MaterialTheme.typography.headlineMedium
                                    )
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
                            options.forEach { (name, optColor) ->
                                Button(
                                    onClick = {
                                        if (isTransitioning) return@Button
                                        if (name == expectedName) {
                                            isTransitioning = true
                                            isCelebrating = true
                                            val praise = "Aferin! Doğru bildin, bu $expectedName! Sıradaki geliyor!"
                                            minikMessage = praise
                                            onColorOrShapeLearned(
                                                if (quizIsColor) targetColor.id else targetShape.id,
                                                if (quizIsColor) "color" else "shape",
                                                expectedName
                                            )
                                            onSpeak(praise) {
                                                scope.launch {
                                                    delay(450L)
                                                    nextQuizQuestion(autoListenAfter = true)
                                                }
                                            }
                                        } else {
                                            isCelebrating = false
                                            val gentle = "Harika bir denemeydi! Doğru cevap $expectedName."
                                            minikMessage = gentle
                                            onSpeak(gentle, null)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(62.dp)
                                        .testTag("cs_quiz_opt_$name"),
                                    shape = RoundedCornerShape(22.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = optColor.copy(alpha = 0.22f),
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    )
                                ) {
                                    Text(
                                        text = name,
                                        style = MaterialTheme.typography.titleMedium,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        KidVoiceButton(
                            isListening = speechState is SpeechRecognitionState.Listening,
                            enabled = canUseMic && !isTransitioning,
                            labelIdle = "Sesli Söyle",
                            labelListening = "Dinliyorum...",
                            onClick = {
                                val id = if (quizIsColor) targetColor.id else targetShape.id
                                val cat = if (quizIsColor) "color" else "shape"
                                onRequestMicListen { spoken ->
                                    handleQuizSpeech(spoken, expectedName, id, cat)
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedButton(
                            onClick = { nextQuizQuestion(autoListenAfter = false) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("next_cs_quiz_button"),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sonraki Soru", style = MaterialTheme.typography.titleMedium)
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

@Composable
fun GeometricShapeIcon(
    kind: ShapeKind,
    color: Color,
    size: Dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        when (kind) {
            ShapeKind.CIRCLE -> {
                drawCircle(color = color, radius = w * 0.42f)
            }
            ShapeKind.SQUARE -> {
                val side = w * 0.76f
                drawRoundRect(
                    color = color,
                    topLeft = Offset((w - side) / 2f, (h - side) / 2f),
                    size = Size(side, side),
                    cornerRadius = CornerRadius(14f, 14f)
                )
            }
            ShapeKind.RECTANGLE -> {
                val rw = w * 0.88f
                val rh = h * 0.56f
                drawRoundRect(
                    color = color,
                    topLeft = Offset((w - rw) / 2f, (h - rh) / 2f),
                    size = Size(rw, rh),
                    cornerRadius = CornerRadius(14f, 14f)
                )
            }
            ShapeKind.TRIANGLE -> {
                val p = Path().apply {
                    moveTo(w / 2f, h * 0.12f)
                    lineTo(w * 0.88f, h * 0.86f)
                    lineTo(w * 0.12f, h * 0.86f)
                    close()
                }
                drawPath(p, color = color)
            }
            ShapeKind.STAR -> {
                val cx = w / 2f
                val cy = h / 2f
                val outerR = w * 0.45f
                val innerR = w * 0.20f
                val p = Path()
                for (i in 0 until 10) {
                    val angle = -PI / 2.0 + i * PI / 5.0
                    val r = if (i % 2 == 0) outerR else innerR
                    val x = cx + (r * cos(angle)).toFloat()
                    val y = cy + (r * sin(angle)).toFloat()
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                p.close()
                drawPath(p, color = color)
            }
            ShapeKind.HEART -> {
                val p = Path().apply {
                    moveTo(w / 2f, h * 0.85f)
                    cubicTo(w * 0.08f, h * 0.56f, w * 0.08f, h * 0.18f, w * 0.34f, h * 0.20f)
                    cubicTo(w * 0.44f, h * 0.21f, w * 0.50f, h * 0.31f, w * 0.50f, h * 0.34f)
                    cubicTo(w * 0.50f, h * 0.31f, w * 0.56f, h * 0.21f, w * 0.66f, h * 0.20f)
                    cubicTo(w * 0.92f, h * 0.18f, w * 0.92f, h * 0.56f, w / 2f, h * 0.85f)
                    close()
                }
                drawPath(p, color = color)
            }
        }
    }
}
