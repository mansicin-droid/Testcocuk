package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ChatAiUiState
import com.example.LiveVoiceUiState
import com.example.ai.ChatMessage
import com.example.audio.SpeechRecognitionState
import com.example.ui.components.KidVoiceButton
import com.example.ui.components.ListeningWaveBar
import com.example.ui.components.MinikMascot
import com.example.ui.components.MinikTopBar
import com.example.ui.components.OfflineNoticeBanner
import com.example.ui.components.SpeechErrorBanner
import com.example.ui.theme.CoralJoy
import com.example.ui.theme.CoralJoyContainer
import com.example.ui.theme.GrassGreen
import com.example.ui.theme.MinikTurquoise
import com.example.ui.theme.MinikTurquoiseContainer
import com.example.ui.theme.MinikTurquoiseDark
import com.example.ui.theme.SunnyAmberContainer
import com.example.ui.theme.SunnyAmberDark

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TalkToMinikScreen(
    stars: Int,
    isOnline: Boolean,
    isSpeaking: Boolean,
    speechState: SpeechRecognitionState,
    rmsLevel: Float,
    partialTranscript: String,
    canUseMic: Boolean,
    isAutoListenReady: Boolean,
    chatMessages: List<ChatMessage>,
    chatAiState: ChatAiUiState,
    liveVoiceState: LiveVoiceUiState,
    onSpeak: (text: String, onFinished: (() -> Unit)?) -> Unit,
    onStopAllVoice: () -> Unit,
    onRequestMicListen: (onRecognized: (String) -> Unit) -> Unit,
    onSendChatMessage: (text: String, onFinishedSpeaking: (() -> Unit)?) -> Unit,
    onToggleLiveVoice: () -> Unit,
    onStopLiveVoice: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var typedInput by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val quickTopics = listOf(
        "Bana kısa bir masal anlat",
        "Birlikte 10'a kadar sayalım",
        "Bana bir hayvan bilmecesi sor",
        "Yeni bir kelime öğret"
    )

    var isScreenActive by remember { mutableStateOf(true) }

    fun sendAndAutoReopenMic(spokenText: String) {
        lateinit var loopListen: () -> Unit
        loopListen = {
            if (isScreenActive && isAutoListenReady && liveVoiceState == LiveVoiceUiState.Idle) {
                onRequestMicListen { nextSpoken ->
                    onSendChatMessage(nextSpoken) { loopListen() }
                }
            }
        }
        onSendChatMessage(spokenText) { loopListen() }
    }

    LaunchedEffect(Unit) {
        onSpeak("Merhaba! Ben Minik. Benimle konuşmak için söylemen yeterli, seni dinliyorum!") {
            if (isScreenActive && isAutoListenReady && liveVoiceState == LiveVoiceUiState.Idle) {
                onRequestMicListen { spoken -> sendAndAutoReopenMic(spoken) }
            }
        }
    }

    LaunchedEffect(chatMessages.size, chatAiState) {
        if (chatMessages.isNotEmpty()) {
            listState.animateScrollToItem(chatMessages.lastIndex)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            isScreenActive = false
            onStopAllVoice()
            onStopLiveVoice()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFFE7FAF7), MaterialTheme.colorScheme.background))
            )
    ) {
        MinikTopBar(
            title = "Minik ile Konuş",
            stars = stars,
            onBack = {
                onStopAllVoice()
                onStopLiveVoice()
                onBack()
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OfflineNoticeBanner(isOnline = isOnline)

            // Center Animated Minik Mascot + Gemini Live API Toggle
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MinikMascot(
                        isSpeaking = isSpeaking || liveVoiceState == LiveVoiceUiState.Active,
                        isListening = speechState is SpeechRecognitionState.Listening ||
                            liveVoiceState == LiveVoiceUiState.Active,
                        rmsLevel = rmsLevel,
                        size = 132.dp,
                        onTap = {
                            chatMessages.lastOrNull { it.isFromMinik }?.let { onSpeak(it.text, null) }
                        }
                    )

                    // Gemini Live API Real-Time Bidirectional Voice Button
                    Button(
                        onClick = onToggleLiveVoice,
                        enabled = canUseMic,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("gemini_live_voice_button"),
                        shape = RoundedCornerShape(26.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = when (liveVoiceState) {
                                LiveVoiceUiState.Active -> CoralJoy
                                LiveVoiceUiState.Connecting -> SunnyAmberDark
                                else -> GrassGreen
                            },
                            contentColor = Color.White
                        )
                    ) {
                        when (liveVoiceState) {
                            LiveVoiceUiState.Connecting -> {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Canlı Bağlantı Kuruluyor...", style = MaterialTheme.typography.labelLarge)
                            }
                            LiveVoiceUiState.Active -> {
                                Icon(Icons.Rounded.Stop, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Canlı Sesli Sohbet Açık (Durdur)", style = MaterialTheme.typography.labelLarge)
                            }
                            else -> {
                                Icon(Icons.Rounded.GraphicEq, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Gemini Live ile Canlı Konuş", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    if (liveVoiceState is LiveVoiceUiState.Error) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CoralJoyContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = liveVoiceState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = CoralJoy,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }

            // Chat conversation history
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(chatMessages, key = { it.id }) { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.isFromMinik) Arrangement.Start else Arrangement.End
                    ) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = if (msg.isFromMinik) {
                                MinikTurquoiseContainer
                            } else {
                                SunnyAmberContainer
                            },
                            modifier = Modifier
                                .widthIn(max = 520.dp)
                                .clickable(enabled = msg.isFromMinik) { onSpeak(msg.text, null) }
                        ) {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                        }
                    }
                }

                if (chatAiState is ChatAiUiState.Loading) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MinikTurquoiseContainer
                        ) {
                            Text(
                                text = "Minik düşünüyor...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MinikTurquoiseDark,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                } else if (chatAiState is ChatAiUiState.Streaming) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MinikTurquoiseContainer
                        ) {
                            Text(
                                text = chatAiState.partial,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                } else if (chatAiState is ChatAiUiState.Error) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = CoralJoyContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = chatAiState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = CoralJoy,
                                modifier = Modifier.padding(12.dp)
                            )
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

            // Quick kid-friendly prompt chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickTopics.forEach { topic ->
                    Surface(
                        modifier = Modifier
                            .testTag("quick_topic_${topic.hashCode()}")
                            .clip(RoundedCornerShape(50))
                            .clickable { sendAndAutoReopenMic(topic) },
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        Text(
                            text = topic,
                            style = MaterialTheme.typography.labelMedium,
                            color = MinikTurquoiseDark,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Voice push-to-talk + text bar
            KidVoiceButton(
                isListening = speechState is SpeechRecognitionState.Listening,
                enabled = canUseMic,
                labelIdle = "Bas ve Minik'le Konuş",
                labelListening = "Seni Dinliyorum...",
                onClick = {
                    onRequestMicListen { spoken ->
                        sendAndAutoReopenMic(spoken)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = typedInput,
                    onValueChange = { typedInput = it },
                    placeholder = { Text("İstersen buraya da yazabilirsin...") },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_text_input")
                )
                IconButton(
                    onClick = {
                        if (typedInput.isNotBlank()) {
                            sendAndAutoReopenMic(typedInput)
                            typedInput = ""
                        }
                    },
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(MinikTurquoise)
                        .testTag("chat_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Gönder",
                        tint = Color.White
                    )
                }
            }
        }
    }
}
