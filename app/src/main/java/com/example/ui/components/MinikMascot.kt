package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.CoralJoy
import com.example.ui.theme.InkSlate
import com.example.ui.theme.MinikTurquoise
import com.example.ui.theme.MinikTurquoiseContainer
import com.example.ui.theme.MinikTurquoiseDark
import com.example.ui.theme.SunnyAmber
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MinikMascot(
    isSpeaking: Boolean,
    isListening: Boolean,
    isCelebrating: Boolean = false,
    rmsLevel: Float = 0f,
    size: Dp = 156.dp,
    modifier: Modifier = Modifier,
    onTap: (() -> Unit)? = null
) {
    val cd = stringResource(R.string.minik_character_cd)
    val infinite = rememberInfiniteTransition(label = "minik_idle")

    val breathOffset by infinite.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath"
    )

    val mouthPulse by infinite.animateFloat(
        initialValue = 0.15f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(170, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mouth"
    )

    val listenWave by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "listen_wave"
    )

    val headTilt by infinite.animateFloat(
        initialValue = if (isSpeaking || isCelebrating) -4.5f else -1.5f,
        targetValue = if (isSpeaking || isCelebrating) 4.5f else 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isSpeaking) 480 else 2100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "head_tilt"
    )

    val sparkleOrbit by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(6000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sparkle_orbit"
    )

    val celebrateScale by animateFloatAsState(
        targetValue = if (isCelebrating) 1.12f else 1f,
        animationSpec = spring(dampingRatio = 0.4f, stiffness = 300f),
        label = "celebrate"
    )

    var isBlinking by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(3100)
            isBlinking = true
            delay(140)
            isBlinking = false
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                rotationZ = headTilt
            }
            .semantics { contentDescription = cd }
            .then(
                if (onTap != null) {
                    Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onTap)
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width * celebrateScale
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f + breathOffset

            // Speaking or Listening animated ripple rings around Minik
            if (isListening || isSpeaking || isCelebrating) {
                val boost = rmsLevel.coerceIn(0f, 1f) * (w * 0.08f)
                val ringColor = when {
                    isCelebrating -> SunnyAmber
                    isListening -> CoralJoy
                    else -> MinikTurquoise
                }
                val r1 = w * (0.40f + listenWave * 0.14f) + boost
                val r2 = w * (0.36f + ((listenWave + 0.5f) % 1f) * 0.14f) + boost
                drawCircle(
                    color = ringColor.copy(alpha = (1f - listenWave) * 0.42f),
                    radius = r1,
                    center = Offset(cx, cy),
                    style = Stroke(width = w * 0.032f)
                )
                drawCircle(
                    color = SunnyAmber.copy(alpha = (1f - ((listenWave + 0.5f) % 1f)) * 0.38f),
                    radius = r2,
                    center = Offset(cx, cy),
                    style = Stroke(width = w * 0.024f)
                )
            }

            // Orbiting twinkling sparkles when speaking or celebrating
            if (isSpeaking || isCelebrating) {
                for (i in 0 until 3) {
                    val angleRad = (sparkleOrbit + i * 120f) * PI / 180.0
                    val sx = cx + (w * 0.43f * cos(angleRad)).toFloat()
                    val sy = cy + (w * 0.43f * sin(angleRad)).toFloat()
                    drawCircle(
                        color = if (i % 2 == 0) SunnyAmber else CoralJoy,
                        radius = w * 0.032f,
                        center = Offset(sx, sy)
                    )
                }
            }

            // Soft glow halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        if (isListening) SunnyAmber.copy(alpha = 0.25f) else MinikTurquoiseContainer,
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = w * 0.48f
                ),
                radius = w * 0.48f,
                center = Offset(cx, cy)
            )

            val bodyR = w * 0.33f

            // Cute ear tufts
            val leftEar = Path().apply {
                moveTo(cx - bodyR * 0.72f, cy - bodyR * 0.45f)
                lineTo(cx - bodyR * 0.98f, cy - bodyR * 1.05f)
                lineTo(cx - bodyR * 0.32f, cy - bodyR * 0.78f)
                close()
            }
            val rightEar = Path().apply {
                moveTo(cx + bodyR * 0.72f, cy - bodyR * 0.45f)
                lineTo(cx + bodyR * 0.98f, cy - bodyR * 1.05f)
                lineTo(cx + bodyR * 0.32f, cy - bodyR * 0.78f)
                close()
            }
            drawPath(leftEar, color = MinikTurquoiseDark)
            drawPath(rightEar, color = MinikTurquoiseDark)

            // Little wings (flap gently when speaking or celebrating)
            val wingLift = if (isSpeaking || isCelebrating) mouthPulse * bodyR * 0.16f else 0f
            drawOval(
                color = MinikTurquoiseDark,
                topLeft = Offset(cx - bodyR * 1.15f, cy - bodyR * 0.1f - wingLift),
                size = Size(bodyR * 0.42f, bodyR * 0.72f)
            )
            drawOval(
                color = MinikTurquoiseDark,
                topLeft = Offset(cx + bodyR * 0.73f, cy - bodyR * 0.1f - wingLift),
                size = Size(bodyR * 0.42f, bodyR * 0.72f)
            )

            // Main round owl body
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF43D4C6), MinikTurquoise, MinikTurquoiseDark)
                ),
                radius = bodyR,
                center = Offset(cx, cy)
            )

            // Cream belly patch
            drawOval(
                color = Color(0xFFFFF8E8),
                topLeft = Offset(cx - bodyR * 0.54f, cy + bodyR * 0.15f),
                size = Size(bodyR * 1.08f, bodyR * 0.78f)
            )

            // Forehead star emblem
            drawCircle(
                color = SunnyAmber,
                radius = bodyR * 0.14f,
                center = Offset(cx, cy - bodyR * 0.65f)
            )

            // Eye patches (soft cream circles)
            val eyeOffsetX = bodyR * 0.36f
            val eyeY = cy - bodyR * 0.12f
            val eyePatchR = bodyR * 0.32f
            drawCircle(Color(0xFFE6FFFC), radius = eyePatchR, center = Offset(cx - eyeOffsetX, eyeY))
            drawCircle(Color(0xFFE6FFFC), radius = eyePatchR, center = Offset(cx + eyeOffsetX, eyeY))

            // Eyes (happy curved arcs when celebrating, blink, or wide sparkling eyes)
            val pupilR = bodyR * 0.17f
            if (isCelebrating) {
                val arcW = pupilR * 1.15f
                drawArc(
                    color = InkSlate,
                    startAngle = 195f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(cx - eyeOffsetX - arcW, eyeY - arcW * 0.6f),
                    size = Size(arcW * 2f, arcW * 1.3f),
                    style = Stroke(width = bodyR * 0.08f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = InkSlate,
                    startAngle = 195f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(cx + eyeOffsetX - arcW, eyeY - arcW * 0.6f),
                    size = Size(arcW * 2f, arcW * 1.3f),
                    style = Stroke(width = bodyR * 0.08f, cap = StrokeCap.Round)
                )
            } else if (isBlinking) {
                drawLine(
                    color = InkSlate,
                    start = Offset(cx - eyeOffsetX - pupilR, eyeY),
                    end = Offset(cx - eyeOffsetX + pupilR, eyeY),
                    strokeWidth = bodyR * 0.07f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = InkSlate,
                    start = Offset(cx + eyeOffsetX - pupilR, eyeY),
                    end = Offset(cx + eyeOffsetX + pupilR, eyeY),
                    strokeWidth = bodyR * 0.07f,
                    cap = StrokeCap.Round
                )
            } else {
                drawCircle(InkSlate, radius = pupilR, center = Offset(cx - eyeOffsetX, eyeY))
                drawCircle(InkSlate, radius = pupilR, center = Offset(cx + eyeOffsetX, eyeY))
                // Eye sparkles
                val sparkleR = pupilR * 0.38f
                drawCircle(
                    Color.White,
                    radius = sparkleR,
                    center = Offset(cx - eyeOffsetX - pupilR * 0.32f, eyeY - pupilR * 0.32f)
                )
                drawCircle(
                    Color.White,
                    radius = sparkleR,
                    center = Offset(cx + eyeOffsetX - pupilR * 0.32f, eyeY - pupilR * 0.32f)
                )
            }

            // Rosy cheeks
            drawOval(
                color = CoralJoy.copy(alpha = 0.42f),
                topLeft = Offset(cx - bodyR * 0.72f, cy + bodyR * 0.12f),
                size = Size(bodyR * 0.24f, bodyR * 0.14f)
            )
            drawOval(
                color = CoralJoy.copy(alpha = 0.42f),
                topLeft = Offset(cx + bodyR * 0.48f, cy + bodyR * 0.12f),
                size = Size(bodyR * 0.24f, bodyR * 0.14f)
            )

            // Animated Beak / Mouth (opens and closes dynamically when speaking!)
            val beakTopY = cy + bodyR * 0.04f
            val beakW = bodyR * 0.22f
            val upperBeak = Path().apply {
                moveTo(cx - beakW, beakTopY)
                lineTo(cx + beakW, beakTopY)
                lineTo(cx, beakTopY + bodyR * 0.18f)
                close()
            }
            drawPath(upperBeak, color = SunnyAmber)

            val mouthOpen = when {
                isSpeaking -> mouthPulse * bodyR * 0.24f
                isCelebrating -> bodyR * 0.18f
                isListening -> bodyR * 0.06f
                else -> 0f
            }

            if (mouthOpen > 1f) {
                drawRoundRect(
                    color = Color(0xFFD94848),
                    topLeft = Offset(cx - beakW * 0.75f, beakTopY + bodyR * 0.10f),
                    size = Size(beakW * 1.5f, mouthOpen),
                    cornerRadius = CornerRadius(beakW, beakW)
                )
            }
        }
    }
}

@Composable
fun MinikSpeechCard(
    message: String,
    isSpeaking: Boolean,
    isListening: Boolean,
    onReplayClick: () -> Unit,
    modifier: Modifier = Modifier,
    isCelebrating: Boolean = false,
    rmsLevel: Float = 0f
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MinikMascot(
                isSpeaking = isSpeaking,
                isListening = isListening,
                isCelebrating = isCelebrating,
                rmsLevel = rmsLevel,
                size = 86.dp,
                onTap = onReplayClick
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isListening) "Minik Dinliyor..." else "Minik",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isListening) CoralJoy else MinikTurquoiseDark
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                modifier = Modifier
                    .size(48.dp)
                    .testTag("minik_replay_audio_button")
                    .clip(CircleShape)
                    .clickable(onClick = onReplayClick),
                color = MinikTurquoiseContainer,
                shape = CircleShape
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = stringResource(R.string.btn_listen),
                        tint = MinikTurquoiseDark,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ListeningWaveBar(
    isListening: Boolean,
    rmsLevel: Float,
    partialText: String,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = isListening,
        enter = fadeIn() + scaleIn(),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MinikTurquoiseContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val infinite = rememberInfiniteTransition(label = "bars")
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.height(34.dp)
                ) {
                    repeat(7) { index ->
                        val anim by infinite.animateFloat(
                            initialValue = 0.25f,
                            targetValue = 1f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(360 + index * 55, easing = FastOutSlowInEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "bar_$index"
                        )
                        val heightFraction = (anim * 0.65f + rmsLevel * 0.55f).coerceIn(0.2f, 1f)
                        Box(
                            modifier = Modifier
                                .width(8.dp)
                                .height((32f * heightFraction).dp)
                                .clip(CircleShape)
                                .background(if (index % 2 == 0) MinikTurquoise else SunnyAmber)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (partialText.isNotBlank()) "\"$partialText\"" else "Seni dinliyorum, konuşabilirsin...",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MinikTurquoiseDark,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
