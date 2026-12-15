package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.SpeechRecognitionState
import com.example.data.BadgeItem
import com.example.ui.theme.CoralJoy
import com.example.ui.theme.CoralJoyContainer
import com.example.ui.theme.InkSlate
import com.example.ui.theme.MinikTurquoise
import com.example.ui.theme.MinikTurquoiseContainer
import com.example.ui.theme.MinikTurquoiseDark
import com.example.ui.theme.SunnyAmber
import com.example.ui.theme.SunnyAmberContainer
import com.example.ui.theme.SunnyAmberDark

@Composable
fun MinikTopBar(
    title: String,
    stars: Int,
    onBack: (() -> Unit)? = null,
    onParentClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            if (onBack != null) {
                Surface(
                    modifier = Modifier
                        .size(50.dp)
                        .testTag("back_button")
                        .clip(CircleShape)
                        .clickable(onClick = onBack),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    shadowElevation = 2.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.btn_back),
                            tint = InkSlate,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = SunnyAmberContainer,
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = "Yıldız sayısı",
                        tint = SunnyAmber,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "$stars",
                        style = MaterialTheme.typography.titleLarge,
                        color = SunnyAmberDark
                    )
                }
            }

            if (onParentClick != null) {
                Surface(
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("parent_panel_button")
                        .clip(CircleShape)
                        .clickable(onClick = onParentClick),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    shadowElevation = 2.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = stringResource(R.string.parent_panel_title),
                            tint = InkSlate,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun KidVoiceButton(
    isListening: Boolean,
    enabled: Boolean,
    labelIdle: String = "Bas ve Söyle",
    labelListening: String = "Dinleniyor...",
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "voice_btn_pulse")
    val pulse by infinite.animateFloat(
        initialValue = 1f,
        targetValue = if (isListening) 1.045f else 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isListening) 550 else 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .scale(if (enabled) pulse else 1f)
            .height(64.dp)
            .minimumInteractiveComponentSize()
            .testTag("kid_voice_button"),
        shape = RoundedCornerShape(32.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isListening) CoralJoy else MinikTurquoise,
            contentColor = Color.White
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp)
    ) {
        Icon(
            imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
            contentDescription = if (isListening) labelListening else labelIdle,
            modifier = Modifier.size(28.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = if (isListening) labelListening else labelIdle,
            style = MaterialTheme.typography.titleLarge
        )
    }
}

@Composable
fun BadgeCelebrationDialog(
    badge: BadgeItem,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(32.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                ConfettiCelebrationOverlay(
                    visible = true,
                    modifier = Modifier.matchParentSize()
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_reward_star_trophy),
                        contentDescription = stringResource(R.string.reward_trophy_cd),
                        modifier = Modifier
                            .size(134.dp)
                            .clip(RoundedCornerShape(24.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Yeni Rozet Kazandın!",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MinikTurquoiseDark,
                        textAlign = TextAlign.Center
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${badge.emoji} ${badge.title}",
                    style = MaterialTheme.typography.headlineLarge,
                    color = InkSlate,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${badge.requiredStars} yıldıza ulaştın, harikasın!",
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("badge_dialog_ok_button"),
                shape = RoundedCornerShape(24.dp)
            ) {
                Text("Yaşasın!", style = MaterialTheme.typography.titleLarge)
            }
        }
    )
}

@Composable
fun ParentMicConsentDialog(
    onApprove: () -> Unit,
    onDecline: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDecline,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = stringResource(R.string.mic_permission_title),
                style = MaterialTheme.typography.headlineMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Ebeveyn Onayı:",
                    style = MaterialTheme.typography.titleMedium,
                    color = MinikTurquoiseDark
                )
                Text(
                    text = stringResource(R.string.mic_permission_desc),
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = "Dilediğiniz zaman Ebeveyn Paneli üzerinden mikrofonu kapatabilirsiniz.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onApprove,
                modifier = Modifier.testTag("approve_mic_consent_button"),
                shape = RoundedCornerShape(20.dp)
            ) {
                Text("Onaylıyorum", style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDecline,
                modifier = Modifier.testTag("decline_mic_consent_button"),
                shape = RoundedCornerShape(20.dp)
            ) {
                Text("Şimdi Değil", style = MaterialTheme.typography.labelLarge)
            }
        }
    )
}

@Composable
fun ScreenTimeExceededOverlay(
    minutesUsed: Int,
    limitMinutes: Int,
    onOpenParentPanel: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.97f))
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                MinikMascot(
                    isSpeaking = false,
                    isListening = false,
                    size = 120.dp
                )
                Text(
                    text = "Dinlenme Zamanı!",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MinikTurquoiseDark,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Bugün harika öğrendin! Günlük $limitMinutes dakikalık süremiz doldu ($minutesUsed dk kullanıldı). Yarın tekrar görüşelim!",
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onOpenParentPanel,
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("time_limit_parent_button"),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Ebeveyn Süre Ayarı", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun SpeechErrorBanner(
    speechState: SpeechRecognitionState,
    modifier: Modifier = Modifier
) {
    if (speechState is SpeechRecognitionState.Error) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CoralJoyContainer,
            modifier = modifier.fillMaxWidth()
        ) {
            Text(
                text = speechState.message,
                style = MaterialTheme.typography.bodyMedium,
                color = CoralJoy,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
fun OfflineNoticeBanner(
    isOnline: Boolean,
    modifier: Modifier = Modifier
) {
    if (!isOnline) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = SunnyAmberContainer
        ) {
            Text(
                text = "Çevrimdışı Mod: Tüm temel oyunlar ve sesli egzersizler internetsiz çalışıyor!",
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                color = SunnyAmberDark,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}
