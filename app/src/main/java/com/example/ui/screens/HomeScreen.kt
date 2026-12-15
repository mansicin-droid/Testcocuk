package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ChildProgressSummary
import com.example.data.CurriculumCatalog
import com.example.ui.components.MinikSpeechCard
import com.example.ui.components.OfflineNoticeBanner
import com.example.ui.theme.BerryPurple
import com.example.ui.theme.BerryPurpleContainer
import com.example.ui.theme.CoralJoy
import com.example.ui.theme.CoralJoyContainer
import com.example.ui.theme.GrassGreen
import com.example.ui.theme.GrassGreenContainer
import com.example.ui.theme.MinikTurquoise
import com.example.ui.theme.MinikTurquoiseContainer
import com.example.ui.theme.MinikTurquoiseDark
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SkyBlueContainer
import com.example.ui.theme.StorybookCream
import com.example.ui.theme.SunnyAmber
import com.example.ui.theme.SunnyAmberContainer
import com.example.ui.theme.SunnyAmberDark
import com.example.ui.theme.Tangerine
import com.example.ui.theme.TangerineContainer

private data class MenuModuleCard(
    val tag: String,
    val title: String,
    val subtitle: String,
    val emoji: String,
    val bgColor: Color,
    val accentColor: Color,
    val onClick: () -> Unit
)

@Composable
fun HomeScreen(
    progress: ChildProgressSummary,
    isOnline: Boolean,
    isSpeaking: Boolean,
    onSpeakMessage: (String) -> Unit,
    onNumbersClick: () -> Unit,
    onSpeakingClick: () -> Unit,
    onColorsShapesClick: () -> Unit,
    onAnimalsClick: () -> Unit,
    onGamesClick: () -> Unit,
    onTalkToMinikClick: () -> Unit,
    onParentPanelClick: () -> Unit,
    onChangeAgeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val modules = listOf(
        MenuModuleCard(
            tag = "menu_numbers",
            title = "Sayıları Öğren",
            subtitle = "1'den 100'e sayalım",
            emoji = "🔢",
            bgColor = SkyBlueContainer,
            accentColor = SkyBlue,
            onClick = onNumbersClick
        ),
        MenuModuleCard(
            tag = "menu_speaking",
            title = "Konuşmayı Öğren",
            subtitle = "Kelimeler ve cümleler",
            emoji = "💬",
            bgColor = CoralJoyContainer,
            accentColor = CoralJoy,
            onClick = onSpeakingClick
        ),
        MenuModuleCard(
            tag = "menu_colors",
            title = "Renkler & Şekiller",
            subtitle = "Daire, kare ve renkler",
            emoji = "🎨",
            bgColor = SunnyAmberContainer,
            accentColor = SunnyAmberDark,
            onClick = onColorsShapesClick
        ),
        MenuModuleCard(
            tag = "menu_animals",
            title = "Hayvanları Öğren",
            subtitle = "Seslerini dinle ve tanı",
            emoji = "🦁",
            bgColor = GrassGreenContainer,
            accentColor = GrassGreen,
            onClick = onAnimalsClick
        ),
        MenuModuleCard(
            tag = "menu_games",
            title = "Eğitici Oyunlar",
            subtitle = "8 eğlenceli oyun",
            emoji = "🎮",
            bgColor = BerryPurpleContainer,
            accentColor = BerryPurple,
            onClick = onGamesClick
        ),
        MenuModuleCard(
            tag = "menu_talk_minik",
            title = "Minik ile Konuş",
            subtitle = "Sesli yapay zekâ dostun",
            emoji = "🦉",
            bgColor = MinikTurquoiseContainer,
            accentColor = MinikTurquoiseDark,
            onClick = onTalkToMinikClick
        )
    )

    val greeting = "Merhaba! Bugün ne öğrenmek istersin? Bir kart seç!"

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFFE9FAF7), StorybookCream))
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 900.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Simple clean header with Stars, Age chip, and Parent lock
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .testTag("age_badge_button")
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onChangeAgeClick),
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🌟", fontSize = 18.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = progress.settings.selectedAgeGroup.shortLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MinikTurquoiseDark
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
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
                                contentDescription = "Yıldızlar",
                                tint = SunnyAmber,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${progress.settings.totalStars}",
                                style = MaterialTheme.typography.titleLarge,
                                color = SunnyAmberDark
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_parent_button")
                            .clip(CircleShape)
                            .clickable(onClick = onParentPanelClick),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        shadowElevation = 2.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = stringResource(R.string.parent_panel_title),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            OfflineNoticeBanner(isOnline = isOnline)

            MinikSpeechCard(
                message = greeting,
                isSpeaking = isSpeaking,
                isListening = false,
                onReplayClick = { onSpeakMessage(greeting) }
            )

            // Reward progress bar (5 stars = 1 badge)
            RewardProgressCard(
                totalStars = progress.settings.totalStars,
                starsTowardNext = progress.starsTowardNextBadge,
                earnedBadgeCount = progress.earnedBadges.size
            )

            // Big uncluttered menu grid (2 cols on phones, 3 cols on tablets)
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val columns = if (maxWidth > 620.dp) 3 else 2
                val rows = modules.chunked(columns)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { item ->
                                BigModuleTile(
                                    item = item,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowItems.size < columns) {
                                repeat(columns - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun RewardProgressCard(
    totalStars: Int,
    starsTowardNext: Int,
    earnedBadgeCount: Int
) {
    val nextBadge = CurriculumCatalog.badges.firstOrNull { it.requiredStars > totalStars }
    val progressFraction = if (nextBadge == null) 1f else starsTowardNext / 5f

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = TangerineContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Tangerine,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Rozetlerim: $earnedBadgeCount",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = if (nextBadge != null) {
                        "Sonraki rozete ${5 - starsTowardNext} ⭐"
                    } else {
                        "Tüm rozetler açıldı! 🏆"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = SunnyAmberDark
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progressFraction.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape),
                color = SunnyAmber,
                trackColor = Color.White
            )
        }
    }
}

@Composable
private fun BigModuleTile(
    item: MenuModuleCard,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(166.dp)
            .testTag(item.tag)
            .clip(RoundedCornerShape(28.dp))
            .clickable(onClick = item.onClick),
        shape = RoundedCornerShape(28.dp),
        color = item.bgColor,
        tonalElevation = 3.dp,
        shadowElevation = 3.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                modifier = Modifier.size(60.dp),
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.9f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(text = item.emoji, fontSize = 30.sp)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleLarge,
                color = item.accentColor,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = item.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}
