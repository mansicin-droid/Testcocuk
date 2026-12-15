package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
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
import com.example.ui.components.BouncyEmoji
import com.example.ui.components.FloatingMeadowBackground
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
    val guidePrompt: String,
    val ctaLabel: String,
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
            guidePrompt = "Hadi 1'den başlayıp birlikte elmaları sayalım! Hazır mısın?",
            ctaLabel = "1'den Saymaya Başla",
            onClick = onNumbersClick
        ),
        MenuModuleCard(
            tag = "menu_speaking",
            title = "Konuşmayı Öğren",
            subtitle = "Kelimeler ve cümleler",
            emoji = "💬",
            bgColor = CoralJoyContainer,
            accentColor = CoralJoy,
            guidePrompt = "Birlikte yeni kelimeler söyleyip tatlı cümleler kuralım mı?",
            ctaLabel = "Kelimeleri Söyle",
            onClick = onSpeakingClick
        ),
        MenuModuleCard(
            tag = "menu_animals",
            title = "Hayvanları Öğren",
            subtitle = "Seslerini dinle ve tanı",
            emoji = "🦁",
            bgColor = GrassGreenContainer,
            accentColor = GrassGreen,
            guidePrompt = "Miyav ve hav hav! Hayvan seslerini dinleyip hangisi olduğunu bulalım!",
            ctaLabel = "Hayvan Seslerini Keşfet",
            onClick = onAnimalsClick
        ),
        MenuModuleCard(
            tag = "menu_colors",
            title = "Renkler & Şekiller",
            subtitle = "Daire, kare ve renkler",
            emoji = "🎨",
            bgColor = SunnyAmberContainer,
            accentColor = SunnyAmberDark,
            guidePrompt = "Gökkuşağı renklerini ve sevimli şekilleri birlikte tanıyalım!",
            ctaLabel = "Renkleri Tanı",
            onClick = onColorsShapesClick
        ),
        MenuModuleCard(
            tag = "menu_games",
            title = "Eğitici Oyunlar",
            subtitle = "8 eğlenceli oyun",
            emoji = "🎮",
            bgColor = BerryPurpleContainer,
            accentColor = BerryPurple,
            guidePrompt = "Yıldız ve rozet kazanmak için senin için harika bir oyun seçtim!",
            ctaLabel = "Oyuna Gir",
            onClick = onGamesClick
        ),
        MenuModuleCard(
            tag = "menu_talk_minik",
            title = "Minik ile Konuş",
            subtitle = "Sesli yapay zekâ dostun",
            emoji = "🦉",
            bgColor = MinikTurquoiseContainer,
            accentColor = MinikTurquoiseDark,
            guidePrompt = "Bana istediğin her şeyi sorabilir veya benimle sesli sohbet edebilirsin!",
            ctaLabel = "Minik ile Sohbet Et",
            onClick = onTalkToMinikClick
        )
    )

    // Smart adaptive recommendation based on what the child has learned so far
    val defaultRecommendedIdx = remember(
        progress.learnedNumbers.size,
        progress.learnedWords.size,
        progress.learnedAnimals.size,
        progress.learnedColorsAndShapes.size,
        progress.completedGamesCount
    ) {
        when {
            progress.learnedNumbers.size < 3 -> 0 // Sayılar
            progress.learnedWords.size < 3 -> 1   // Konuşmayı Öğren
            progress.learnedAnimals.size < 3 -> 2 // Hayvanlar
            progress.learnedColorsAndShapes.size < 3 -> 3 // Renkler & Şekiller
            progress.completedGamesCount < 2 -> 4 // Eğitici Oyunlar
            else -> 5 // Minik ile Konuş
        }
    }

    var suggestionOffset by remember { mutableIntStateOf(0) }
    val recommendedIdx = (defaultRecommendedIdx + suggestionOffset) % modules.size
    val recommendedModule = modules[recommendedIdx]

    val greeting = "Merhaba arkadaşım! Bugün sana önerim: ${recommendedModule.title}! ${recommendedModule.guidePrompt}"

    LaunchedEffect(recommendedIdx) {
        onSpeakMessage(greeting)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFFE3FAF6), StorybookCream))
            )
    ) {
        FloatingMeadowBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 900.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Clean header with Age chip, Stars, and Parent lock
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
                    tonalElevation = 3.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BouncyEmoji("🌟", fontSize = 18.sp)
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
                        tonalElevation = 3.dp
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
                        tonalElevation = 3.dp,
                        shadowElevation = 3.dp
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
                isCelebrating = true,
                onReplayClick = { onSpeakMessage(greeting) }
            )

            // Proactive Guided Recommendation Spotlight Card!
            GuidedSuggestionSpotlight(
                module = recommendedModule,
                onStartRecommended = recommendedModule.onClick,
                onNextSuggestion = { suggestionOffset += 1 }
            )

            // Reward progress bar (5 stars = 1 badge)
            RewardProgressCard(
                totalStars = progress.settings.totalStars,
                starsTowardNext = progress.starsTowardNextBadge,
                earnedBadgeCount = progress.earnedBadges.size
            )

            // Big vibrant animated menu grid
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val columns = if (maxWidth > 620.dp) 3 else 2
                val rows = modules.chunked(columns)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    rows.forEachIndexed { rIdx, rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEachIndexed { cIdx, item ->
                                val isRecommended = item.tag == recommendedModule.tag
                                BigModuleTile(
                                    item = item,
                                    isRecommended = isRecommended,
                                    animOffsetMs = (rIdx * 2 + cIdx) * 180,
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
private fun GuidedSuggestionSpotlight(
    module: MenuModuleCard,
    onStartRecommended: () -> Unit,
    onNextSuggestion: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "spotlight_pulse")
    val ctaScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.035f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cta_scale"
    )

    AnimatedContent(
        targetState = module,
        transitionSpec = {
            (fadeIn() + scaleIn(initialScale = 0.94f)) togetherWith fadeOut()
        },
        label = "suggestion_card"
    ) { item ->
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("guided_suggestion_card"),
            shape = RoundedCornerShape(30.dp),
            color = item.bgColor,
            border = BorderStroke(2.5.dp, item.accentColor.copy(alpha = 0.65f)),
            tonalElevation = 4.dp,
            shadowElevation = 5.dp
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(66.dp),
                        shape = CircleShape,
                        color = Color.White,
                        shadowElevation = 3.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            BouncyEmoji(item.emoji, fontSize = 34.sp)
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = item.accentColor.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "✨ Minik'in Sıradaki Önerisi",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = item.accentColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = item.accentColor
                        )
                        Text(
                            text = item.guidePrompt,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onStartRecommended,
                        modifier = Modifier
                            .weight(1f)
                            .scale(ctaScale)
                            .height(56.dp)
                            .testTag("guided_start_button"),
                        shape = RoundedCornerShape(26.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = item.accentColor)
                    ) {
                        Text(
                            text = item.ctaLabel,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                    }

                    OutlinedButton(
                        onClick = onNextSuggestion,
                        modifier = Modifier
                            .height(56.dp)
                            .testTag("cycle_suggestion_button"),
                        shape = RoundedCornerShape(26.dp),
                        border = BorderStroke(1.5.dp, item.accentColor.copy(alpha = 0.5f))
                    ) {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = "Başka öneri göster",
                            tint = item.accentColor
                        )
                    }
                }
            }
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
    isRecommended: Boolean,
    animOffsetMs: Int,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "tile_${item.tag}")
    val glowScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = if (isRecommended) 1.03f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tile_scale"
    )

    Surface(
        modifier = modifier
            .scale(glowScale)
            .height(172.dp)
            .testTag(item.tag)
            .clip(RoundedCornerShape(28.dp))
            .clickable(onClick = item.onClick),
        shape = RoundedCornerShape(28.dp),
        color = item.bgColor,
        border = if (isRecommended) BorderStroke(2.5.dp, item.accentColor) else null,
        tonalElevation = if (isRecommended) 6.dp else 3.dp,
        shadowElevation = if (isRecommended) 6.dp else 3.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (isRecommended) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                    shape = RoundedCornerShape(50),
                    color = item.accentColor
                ) {
                    Text(
                        text = "Önerilen ✨",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    modifier = Modifier.size(62.dp),
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.94f),
                    shadowElevation = 2.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        BouncyEmoji(
                            emoji = item.emoji,
                            fontSize = 31.sp,
                            phaseOffsetMs = animOffsetMs
                        )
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
}
