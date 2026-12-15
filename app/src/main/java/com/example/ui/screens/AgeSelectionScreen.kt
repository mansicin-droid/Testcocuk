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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AgeGroup
import com.example.ui.components.MinikSpeechCard
import com.example.ui.theme.CoralJoy
import com.example.ui.theme.CoralJoyContainer
import com.example.ui.theme.MinikTurquoise
import com.example.ui.theme.MinikTurquoiseContainer
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SkyBlueContainer
import com.example.ui.theme.StorybookCream
import com.example.ui.theme.SunnyAmber
import com.example.ui.theme.SunnyAmberContainer

@Composable
fun AgeSelectionScreen(
    currentAge: AgeGroup,
    isSpeaking: Boolean,
    onSpeakPrompt: (String) -> Unit,
    onAgeSelected: (AgeGroup) -> Unit,
    modifier: Modifier = Modifier
) {
    var selected by remember(currentAge) { mutableStateOf(currentAge) }
    val promptText = "Kaç yaşındasın? Sana en uygun oyunları hazırlayayım!"

    LaunchedEffect(Unit) {
        onSpeakPrompt(promptText)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(StorybookCream, Color(0xFFFFF4DC)))
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            MinikSpeechCard(
                message = promptText,
                isSpeaking = isSpeaking,
                isListening = false,
                onReplayClick = { onSpeakPrompt(promptText) }
            )

            Text(
                text = "Yaşını Seç",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )

            AgeOptionCard(
                emoji = "🐣",
                ageGroup = AgeGroup.AGE_2_3,
                containerColor = SunnyAmberContainer,
                accentColor = SunnyAmber,
                isSelected = selected == AgeGroup.AGE_2_3,
                onClick = {
                    selected = AgeGroup.AGE_2_3
                    onSpeakPrompt("Harika! 2-3 yaş için kolay ve eğlenceli kelimeler seçtik.")
                }
            )

            AgeOptionCard(
                emoji = "🦊",
                ageGroup = AgeGroup.AGE_4_5,
                containerColor = MinikTurquoiseContainer,
                accentColor = MinikTurquoise,
                isSelected = selected == AgeGroup.AGE_4_5,
                onClick = {
                    selected = AgeGroup.AGE_4_5
                    onSpeakPrompt("Süper! 4-5 yaş için sayılar, renkler ve oyunlar hazır.")
                }
            )

            AgeOptionCard(
                emoji = "🚀",
                ageGroup = AgeGroup.AGE_6,
                containerColor = SkyBlueContainer,
                accentColor = SkyBlue,
                isSelected = selected == AgeGroup.AGE_6,
                onClick = {
                    selected = AgeGroup.AGE_6
                    onSpeakPrompt("Harika! 6 yaş için büyük sayılar ve cümle kurma oyunları hazır.")
                }
            )

            Spacer(modifier = Modifier.height(6.dp))

            Button(
                onClick = { onAgeSelected(selected) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .testTag("confirm_age_button"),
                shape = RoundedCornerShape(32.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CoralJoy,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = "Oyunlara Başla!",
                    style = MaterialTheme.typography.headlineMedium
                )
            }
        }
    }
}

@Composable
private fun AgeOptionCard(
    emoji: String,
    ageGroup: AgeGroup,
    containerColor: Color,
    accentColor: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("age_card_${ageGroup.id}")
            .clip(RoundedCornerShape(28.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(28.dp),
        color = if (isSelected) containerColor else MaterialTheme.colorScheme.surface,
        tonalElevation = if (isSelected) 6.dp else 2.dp,
        shadowElevation = if (isSelected) 6.dp else 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(64.dp),
                shape = CircleShape,
                color = if (isSelected) Color.White else CoralJoyContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(text = emoji, fontSize = 32.sp)
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = ageGroup.label,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = ageGroup.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isSelected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Seçildi",
                    tint = accentColor,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
    }
}
