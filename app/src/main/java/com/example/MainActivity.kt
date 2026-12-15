package com.example

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.configureAppCheck
import com.example.ui.components.BadgeCelebrationDialog
import com.example.ui.components.ParentMicConsentDialog
import com.example.ui.components.ScreenTimeExceededOverlay
import com.example.ui.screens.AgeSelectionScreen
import com.example.ui.screens.AnimalsScreen
import com.example.ui.screens.ColorsShapesScreen
import com.example.ui.screens.GamesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NumbersScreen
import com.example.ui.screens.ParentPanelScreen
import com.example.ui.screens.SpeakingWordsScreen
import com.example.ui.screens.SplashWelcomeScreen
import com.example.ui.screens.TalkToMinikScreen
import com.example.ui.theme.MinikZekaTheme
import kotlinx.coroutines.launch

object Routes {
    const val WELCOME = "welcome"
    const val AGE_SELECT = "age_select"
    const val HOME = "home"
    const val NUMBERS = "numbers"
    const val SPEAKING = "speaking"
    const val COLORS_SHAPES = "colors_shapes"
    const val ANIMALS = "animals"
    const val GAMES = "games"
    const val TALK_MINIK = "talk_minik"
    const val PARENT_PANEL = "parent_panel"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            MinikZekaTheme {
                MinikZekaApp()
            }
        }
    }
}

@Composable
fun MinikZekaApp(
    viewModel: MinikViewModel = viewModel()
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val speechState by viewModel.speechState.collectAsStateWithLifecycle()
    val rmsLevel by viewModel.rmsLevel.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.partialTranscript.collectAsStateWithLifecycle()
    val newlyUnlockedBadge by viewModel.newlyUnlockedBadge.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val chatAiState by viewModel.chatAiState.collectAsStateWithLifecycle()
    val liveVoiceState by viewModel.liveVoiceState.collectAsStateWithLifecycle()

    val currentBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStack?.destination?.route

    LaunchedEffect(currentRoute) {
        viewModel.setUsageTrackingPaused(currentRoute == Routes.PARENT_PANEL)
    }

    // System Voice Dialog fallback when OEM background SpeechRecognizer service is unavailable
    val systemSpeechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { activityResult ->
        if (activityResult.resultCode == Activity.RESULT_OK) {
            val spoken = activityResult.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull { it.isNotBlank() }
                .orEmpty()
            viewModel.deliverExternalSpeechResult(spoken)
        } else {
            viewModel.clearSpeechState()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.systemSpeechFallbackRequests.collect {
            try {
                systemSpeechLauncher.launch(viewModel.buildSystemSpeechIntent())
            } catch (_: Exception) {
                scope.launch {
                    snackbarHostState.showSnackbar("Bu cihazda ses tanıma açılamadı. Dokunarak devam edebilirsin!")
                }
            }
        }
    }

    // Mic Permission + Parental Consent Orchestration
    var hasAudioPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasPromptedMicOnLaunch by remember { mutableStateOf(false) }
    var pendingMicAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var showParentMicConsentDialog by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPerm = granted
        if (granted) {
            pendingMicAction?.invoke()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Mikrofon izni verilmedi. Dokunarak oynamaya devam edebilirsin!")
            }
        }
        pendingMicAction = null
    }

    LaunchedEffect(progress.settings.micConsentGrantedByParent) {
        if (!hasAudioPerm && !hasPromptedMicOnLaunch && progress.settings.micConsentGrantedByParent) {
            hasPromptedMicOnLaunch = true
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun isMicAutoListenReady(isChatOrSpeakingModule: Boolean): Boolean {
        return hasAudioPerm &&
            progress.settings.micConsentGrantedByParent &&
            viewModel.canUseMicFor(isChatOrSpeakingModule) &&
            viewModel.voiceEngine.isSpeechRecognitionSupported()
    }

    fun requestMicAction(isChatOrSpeakingModule: Boolean, action: () -> Unit) {
        if (!viewModel.canUseMicFor(isChatOrSpeakingModule)) {
            scope.launch {
                snackbarHostState.showSnackbar("Mikrofon Ebeveyn Paneli üzerinden bu etkinlik için kapalı.")
            }
            return
        }
        if (!progress.settings.micConsentGrantedByParent) {
            pendingMicAction = action
            showParentMicConsentDialog = true
            return
        }
        val permGrantedNow = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        hasAudioPerm = permGrantedNow
        if (permGrantedNow) {
            action()
        } else {
            pendingMicAction = action
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = Routes.HOME
            ) {
                composable(Routes.WELCOME) {
                    SplashWelcomeScreen(
                        isSpeaking = isSpeaking,
                        onSpeakGreeting = {
                            viewModel.speak("Merhaba! Ben Minik. Birlikte sayıları ve kelimeleri eğlenerek öğrenelim!")
                        },
                        onContinueClick = {
                            navController.navigate(Routes.HOME) {
                                popUpTo(Routes.WELCOME) { inclusive = true }
                            }
                        }
                    )
                }

                composable(Routes.AGE_SELECT) {
                    AgeSelectionScreen(
                        currentAge = progress.settings.selectedAgeGroup,
                        isSpeaking = isSpeaking,
                        onSpeakPrompt = { viewModel.speak(it) },
                        onAgeSelected = { age ->
                            viewModel.selectAgeGroup(age)
                            navController.popBackStack()
                        }
                    )
                }

                composable(Routes.HOME) {
                    fun navigateFromHome(route: String) {
                        viewModel.stopSpeaking()
                        viewModel.clearSpeechState()
                        navController.navigate(route)
                    }
                    HomeScreen(
                        progress = progress,
                        isOnline = isOnline,
                        isSpeaking = isSpeaking,
                        onSpeakMessage = { viewModel.speak(it) },
                        onNumbersClick = { navigateFromHome(Routes.NUMBERS) },
                        onSpeakingClick = { navigateFromHome(Routes.SPEAKING) },
                        onColorsShapesClick = { navigateFromHome(Routes.COLORS_SHAPES) },
                        onAnimalsClick = { navigateFromHome(Routes.ANIMALS) },
                        onGamesClick = { navigateFromHome(Routes.GAMES) },
                        onTalkToMinikClick = { navigateFromHome(Routes.TALK_MINIK) },
                        onParentPanelClick = { navigateFromHome(Routes.PARENT_PANEL) },
                        onChangeAgeClick = { navigateFromHome(Routes.AGE_SELECT) }
                    )
                }

                composable(Routes.NUMBERS) {
                    NumbersScreen(
                        stars = progress.settings.totalStars,
                        maxUnlockedStage = progress.settings.maxUnlockedNumberStage,
                        isSpeaking = isSpeaking,
                        speechState = speechState,
                        rmsLevel = rmsLevel,
                        partialTranscript = partialTranscript,
                        canUseMic = viewModel.canUseMicFor(isChatOrSpeakingModule = true),
                        isAutoListenReady = isMicAutoListenReady(isChatOrSpeakingModule = true),
                        onSpeak = { text, onFinished -> viewModel.speak(text, onFinished = onFinished) },
                        onStopAllVoice = {
                            viewModel.stopSpeaking()
                            viewModel.stopSpeechCapture()
                        },
                        onRequestMicListen = { onRecognized ->
                            requestMicAction(isChatOrSpeakingModule = true) {
                                viewModel.startSpeechCapture(onRecognized)
                            }
                        },
                        onEvaluateWithMinik = { ctx, exp, spoken, ok, fallback, cb, onDone ->
                            viewModel.evaluateSpokenAnswerWithMinik(ctx, exp, spoken, ok, fallback, cb, onDone)
                        },
                        onNumberLearned = { num ->
                            viewModel.recordLearned("num_$num", "number", "$num", awardStar = true)
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.SPEAKING) {
                    SpeakingWordsScreen(
                        stars = progress.settings.totalStars,
                        isSpeaking = isSpeaking,
                        speechState = speechState,
                        rmsLevel = rmsLevel,
                        partialTranscript = partialTranscript,
                        canUseMic = viewModel.canUseMicFor(isChatOrSpeakingModule = true),
                        isAutoListenReady = isMicAutoListenReady(isChatOrSpeakingModule = true),
                        onSpeak = { text, onFinished -> viewModel.speak(text, onFinished = onFinished) },
                        onStopAllVoice = {
                            viewModel.stopSpeaking()
                            viewModel.stopSpeechCapture()
                        },
                        onRequestMicListen = { onRecognized ->
                            requestMicAction(isChatOrSpeakingModule = true) {
                                viewModel.startSpeechCapture(onRecognized)
                            }
                        },
                        onEvaluateWithMinik = { ctx, exp, spoken, ok, fallback, cb, onDone ->
                            viewModel.evaluateSpokenAnswerWithMinik(ctx, exp, spoken, ok, fallback, cb, onDone)
                        },
                        onWordLearned = { word ->
                            viewModel.recordLearned("word_${word.lowercase()}", "word", word, awardStar = true)
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.COLORS_SHAPES) {
                    ColorsShapesScreen(
                        stars = progress.settings.totalStars,
                        isSpeaking = isSpeaking,
                        speechState = speechState,
                        rmsLevel = rmsLevel,
                        partialTranscript = partialTranscript,
                        canUseMic = viewModel.canUseMicFor(isChatOrSpeakingModule = false),
                        isAutoListenReady = isMicAutoListenReady(isChatOrSpeakingModule = false),
                        onSpeak = { text, onFinished -> viewModel.speak(text, onFinished = onFinished) },
                        onStopAllVoice = {
                            viewModel.stopSpeaking()
                            viewModel.stopSpeechCapture()
                        },
                        onRequestMicListen = { onRecognized ->
                            requestMicAction(isChatOrSpeakingModule = false) {
                                viewModel.startSpeechCapture(onRecognized)
                            }
                        },
                        onEvaluateWithMinik = { ctx, exp, spoken, ok, fallback, cb, onDone ->
                            viewModel.evaluateSpokenAnswerWithMinik(ctx, exp, spoken, ok, fallback, cb, onDone)
                        },
                        onColorOrShapeLearned = { id, cat, label ->
                            viewModel.recordLearned(id, cat, label, awardStar = true)
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.ANIMALS) {
                    AnimalsScreen(
                        stars = progress.settings.totalStars,
                        isSpeaking = isSpeaking,
                        speechState = speechState,
                        rmsLevel = rmsLevel,
                        partialTranscript = partialTranscript,
                        canUseMic = viewModel.canUseMicFor(isChatOrSpeakingModule = false),
                        isAutoListenReady = isMicAutoListenReady(isChatOrSpeakingModule = false),
                        onSpeak = { text, onFinished -> viewModel.speak(text, onFinished = onFinished) },
                        onStopAllVoice = {
                            viewModel.stopSpeaking()
                            viewModel.stopSpeechCapture()
                        },
                        onPlayAnimalSound = { viewModel.playAnimalSound(it) },
                        onRequestMicListen = { onRecognized ->
                            requestMicAction(isChatOrSpeakingModule = false) {
                                viewModel.startSpeechCapture(onRecognized)
                            }
                        },
                        onEvaluateWithMinik = { ctx, exp, spoken, ok, fallback, cb, onDone ->
                            viewModel.evaluateSpokenAnswerWithMinik(ctx, exp, spoken, ok, fallback, cb, onDone)
                        },
                        onAnimalLearned = { id, name ->
                            viewModel.recordLearned(id, "animal", name, awardStar = true)
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.GAMES) {
                    GamesScreen(
                        stars = progress.settings.totalStars,
                        isSpeaking = isSpeaking,
                        speechState = speechState,
                        rmsLevel = rmsLevel,
                        partialTranscript = partialTranscript,
                        canUseMic = viewModel.canUseMicFor(isChatOrSpeakingModule = false),
                        isAutoListenReady = isMicAutoListenReady(isChatOrSpeakingModule = false),
                        onSpeak = { text, onFinished -> viewModel.speak(text, onFinished = onFinished) },
                        onStopAllVoice = {
                            viewModel.stopSpeaking()
                            viewModel.stopSpeechCapture()
                        },
                        onPlayAnimalSound = { viewModel.playAnimalSound(it) },
                        onRequestMicListen = { onRecognized ->
                            requestMicAction(isChatOrSpeakingModule = false) {
                                viewModel.startSpeechCapture(onRecognized)
                            }
                        },
                        onGameCompleted = { gameId, title ->
                            viewModel.recordLearned("game_$gameId", "game", title, awardStar = true)
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.TALK_MINIK) {
                    TalkToMinikScreen(
                        stars = progress.settings.totalStars,
                        isOnline = isOnline,
                        isSpeaking = isSpeaking,
                        speechState = speechState,
                        rmsLevel = rmsLevel,
                        partialTranscript = partialTranscript,
                        canUseMic = viewModel.canUseMicFor(isChatOrSpeakingModule = true),
                        isAutoListenReady = isMicAutoListenReady(isChatOrSpeakingModule = true),
                        chatMessages = chatMessages,
                        chatAiState = chatAiState,
                        liveVoiceState = liveVoiceState,
                        onSpeak = { text, onFinished -> viewModel.speak(text, onFinished = onFinished) },
                        onStopAllVoice = {
                            viewModel.stopSpeaking()
                            viewModel.stopSpeechCapture()
                        },
                        onRequestMicListen = { onRecognized ->
                            requestMicAction(isChatOrSpeakingModule = true) {
                                viewModel.startSpeechCapture(onRecognized)
                            }
                        },
                        onSendChatMessage = { text, onDone ->
                            viewModel.sendChatMessageToMinik(text, onFinishedSpeaking = onDone)
                        },
                        onToggleLiveVoice = {
                            requestMicAction(isChatOrSpeakingModule = true) {
                                viewModel.toggleLiveVoiceConversation()
                            }
                        },
                        onStopLiveVoice = { viewModel.stopLiveVoiceConversation() },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.PARENT_PANEL) {
                    ParentPanelScreen(
                        progress = progress,
                        onUpdateAgeGroup = { viewModel.selectAgeGroup(it) },
                        onUpdateScreenLimit = { viewModel.updateScreenLimit(it) },
                        onUpdateMicPolicy = { viewModel.updateMicPolicy(it) },
                        onUpdateMicConsent = { viewModel.grantParentMicConsent(it) },
                        onResetProgress = { viewModel.resetAllProgress() },
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            if (progress.isScreenTimeExceeded && currentRoute != Routes.PARENT_PANEL) {
                ScreenTimeExceededOverlay(
                    minutesUsed = progress.minutesUsedToday,
                    limitMinutes = progress.settings.dailyScreenLimitMinutes,
                    onOpenParentPanel = { navController.navigate(Routes.PARENT_PANEL) }
                )
            }
        }
    }

    if (showParentMicConsentDialog) {
        ParentMicConsentDialog(
            onApprove = {
                showParentMicConsentDialog = false
                viewModel.grantParentMicConsent(true)
                val permGrantedNow = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                hasAudioPerm = permGrantedNow
                if (permGrantedNow) {
                    pendingMicAction?.invoke()
                    pendingMicAction = null
                } else {
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            },
            onDecline = {
                showParentMicConsentDialog = false
                pendingMicAction = null
            }
        )
    }

    newlyUnlockedBadge?.let { badge ->
        BadgeCelebrationDialog(
            badge = badge,
            onDismiss = { viewModel.dismissBadgeDialog() }
        )
    }
}
