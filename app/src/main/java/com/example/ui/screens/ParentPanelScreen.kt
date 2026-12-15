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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.AgeGroup
import com.example.data.ChildProgressSummary
import com.example.data.MicPolicy
import com.example.ui.components.MinikTopBar
import com.example.ui.theme.CoralJoy
import com.example.ui.theme.CoralJoyContainer
import com.example.ui.theme.GrassGreen
import com.example.ui.theme.GrassGreenContainer
import com.example.ui.theme.MinikTurquoiseContainer
import com.example.ui.theme.MinikTurquoiseDark
import com.example.ui.theme.SkyBlueContainer
import com.example.ui.theme.SunnyAmberContainer
import kotlin.math.roundToInt
import kotlin.random.Random

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ParentPanelScreen(
    progress: ChildProgressSummary,
    onUpdateAgeGroup: (AgeGroup) -> Unit,
    onUpdateScreenLimit: (Int) -> Unit,
    onUpdateMicPolicy: (MicPolicy) -> Unit,
    onUpdateMicConsent: (Boolean) -> Unit,
    onResetProgress: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var unlocked by remember { mutableStateOf(false) }
    val challenge = remember {
        val a = Random.nextInt(4, 9)
        val b = Random.nextInt(4, 9)
        val sum = a + b
        val opts = listOf(sum, sum + 2, sum - 1).shuffled()
        Triple("$a + $b = ?", sum, opts)
    }
    var gateError by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        MinikTopBar(
            title = "Ebeveyn Paneli",
            stars = progress.settings.totalStars,
            onBack = onBack
        )

        if (!unlocked) {
            // Adult Gate
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                    modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MinikTurquoiseDark
                        )
                        Text(
                            text = "Ebeveyn Doğrulaması",
                            style = MaterialTheme.typography.headlineMedium,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Ayarlara girmek için soruyu yanıtlayın:",
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = challenge.first,
                            style = MaterialTheme.typography.displayMedium,
                            color = MinikTurquoiseDark
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            challenge.third.forEach { opt ->
                                Button(
                                    onClick = {
                                        if (opt == challenge.second) {
                                            unlocked = true
                                            gateError = false
                                        } else {
                                            gateError = true
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(58.dp)
                                        .testTag("parent_gate_opt_$opt"),
                                    shape = RoundedCornerShape(20.dp)
                                ) {
                                    Text("$opt", style = MaterialTheme.typography.titleLarge)
                                }
                            }
                        }
                        if (gateError) {
                            Text(
                                text = "Yanlış cevap, lütfen tekrar deneyin.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CoralJoy
                            )
                        }
                    }
                }
            }
        } else {
            var sliderValue by remember(progress.settings.dailyScreenLimitMinutes) {
                mutableFloatStateOf(progress.settings.dailyScreenLimitMinutes.toFloat())
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 800.dp)
                    .align(Alignment.CenterHorizontally)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Daily Usage & Stats Summary
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatCard(
                        title = "Bugünkü Süre",
                        value = "${progress.minutesUsedToday} dk",
                        subtitle = "Sınır: ${progress.settings.dailyScreenLimitMinutes} dk",
                        bgColor = SkyBlueContainer,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "Tamamlanan Oyun",
                        value = "${progress.completedGamesCount}",
                        subtitle = "${progress.earnedBadges.size} rozet kazanıldı",
                        bgColor = SunnyAmberContainer,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Learned Numbers
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Öğrenilen Sayılar (${progress.learnedNumbers.size})",
                            style = MaterialTheme.typography.titleLarge
                        )
                        if (progress.learnedNumbers.isEmpty()) {
                            Text(
                                text = "Henüz sayı pratiği yapılmadı.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                progress.learnedNumbers.take(30).forEach { item ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = SkyBlueContainer
                                    ) {
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Learned Words
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Öğrenilen Kelimeler (${progress.learnedWords.size})",
                            style = MaterialTheme.typography.titleLarge
                        )
                        if (progress.learnedWords.isEmpty()) {
                            Text(
                                text = "Henüz kelime pratiği yapılmadı.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                progress.learnedWords.take(24).forEach { item ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MinikTurquoiseContainer
                                    ) {
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Screen Time Limit Control
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Günlük Ekran Süresi Sınırı: ${sliderValue.roundToInt()} dakika",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Slider(
                            value = sliderValue,
                            onValueChange = { sliderValue = it },
                            onValueChangeFinished = {
                                onUpdateScreenLimit(sliderValue.roundToInt())
                            },
                            valueRange = 10f..120f,
                            steps = 10,
                            modifier = Modifier.testTag("screen_limit_slider")
                        )
                    }
                }

                // Age Group Control
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Çocuk Yaş Grubu", style = MaterialTheme.typography.titleLarge)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AgeGroup.entries.forEach { age ->
                                FilterChip(
                                    selected = progress.settings.selectedAgeGroup == age,
                                    onClick = { onUpdateAgeGroup(age) },
                                    label = { Text(age.shortLabel) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Microphone & Privacy Controls
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Mikrofon Kullanım Kontrolü", style = MaterialTheme.typography.titleLarge)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Ebeveyn Mikrofon Onayı",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Çocuğun sesli etkinliklerde mikrofonu kullanmasına izin ver.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = progress.settings.micConsentGrantedByParent,
                                onCheckedChange = onUpdateMicConsent,
                                modifier = Modifier.testTag("parent_mic_consent_switch")
                            )
                        }

                        MicPolicy.entries.forEach { policy ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onUpdateMicPolicy(policy) }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = progress.settings.micPolicy == policy,
                                    onClick = { onUpdateMicPolicy(policy) }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(policy.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        policy.subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Child Privacy & Safety Assurance Card
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = GrassGreenContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = GrassGreen
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Çocuk Güvenliği ve Gizlilik",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = GrassGreen
                            )
                            Text(
                                text = "Ses kayıtları varsayılan olarak saklanmaz. Reklam, satın alma veya kişisel bilgi toplama yoktur.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = { showResetConfirm = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("reset_progress_button"),
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralJoy)
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("İlerlemeyi Sıfırla", style = MaterialTheme.typography.titleMedium)
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("İlerleme Sıfırlansın mı?") },
            text = { Text("Yıldızlar, rozetler ve öğrenilen öğeler sıfırlanacaktır.") },
            confirmButton = {
                Button(
                    onClick = {
                        onResetProgress()
                        showResetConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralJoy)
                ) {
                    Text("Sıfırla")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showResetConfirm = false }) {
                    Text("Vazgeç")
                }
            }
        )
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    subtitle: String,
    bgColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = bgColor
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.headlineLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
