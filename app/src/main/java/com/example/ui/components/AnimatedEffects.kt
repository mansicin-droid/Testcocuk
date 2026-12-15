package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BerryPurple
import com.example.ui.theme.CoralJoy
import com.example.ui.theme.GrassGreen
import com.example.ui.theme.MinikTurquoise
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SunnyAmber
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lively animated background with drifting pastel clouds, rising bubbles,
 * and twinkling stars so every screen feels playful and alive.
 */
@Composable
fun FloatingMeadowBackground(
    modifier: Modifier = Modifier,
    tintColor: Color = MinikTurquoise
) {
    val infinite = rememberInfiniteTransition(label = "meadow_bg")

    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "drift"
    )

    val twinkle by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "twinkle"
    )

    val bubbles = remember {
        listOf(
            BubbleSpec(0.12f, 0.18f, 26f, SkyBlue, 0.14f, 0.8f),
            BubbleSpec(0.84f, 0.14f, 34f, SunnyAmber, 0.16f, 1.1f),
            BubbleSpec(0.25f, 0.56f, 22f, CoralJoy, 0.12f, 0.9f),
            BubbleSpec(0.76f, 0.68f, 30f, GrassGreen, 0.13f, 1.2f),
            BubbleSpec(0.50f, 0.35f, 20f, BerryPurple, 0.11f, 0.7f),
            BubbleSpec(0.90f, 0.42f, 24f, tintColor, 0.15f, 1.0f),
            BubbleSpec(0.08f, 0.82f, 32f, SunnyAmber, 0.14f, 0.85f)
        )
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // Soft drifting pastel clouds across top area
        val cloud1X = ((drift * 1.2f) % 1.3f - 0.15f) * w
        val cloud2X = (((drift + 0.55f) * 1.1f) % 1.3f - 0.15f) * w
        drawCloud(Offset(cloud1X, h * 0.08f), w * 0.20f, Color.White.copy(alpha = 0.65f))
        drawCloud(Offset(cloud2X, h * 0.17f), w * 0.15f, Color.White.copy(alpha = 0.50f))

        // Floating pastel bubbles
        bubbles.forEachIndexed { idx, b ->
            val phase = (drift * b.speed + idx * 0.17f) % 1f
            val y = ((b.yFraction - phase + 1f) % 1f) * h
            val x = b.xFraction * w + sin(phase * 2.0 * PI).toFloat() * 18f
            drawCircle(
                color = b.color.copy(alpha = b.alpha),
                radius = b.radius,
                center = Offset(x, y)
            )
            drawCircle(
                color = Color.White.copy(alpha = b.alpha * 1.4f),
                radius = b.radius * 0.28f,
                center = Offset(x - b.radius * 0.3f, y - b.radius * 0.3f)
            )
        }

        // Twinkling little stars
        val starCoords = listOf(
            Offset(w * 0.15f, h * 0.28f),
            Offset(w * 0.86f, h * 0.25f),
            Offset(w * 0.12f, h * 0.66f),
            Offset(w * 0.88f, h * 0.78f)
        )
        starCoords.forEachIndexed { i, pos ->
            val alpha = if (i % 2 == 0) twinkle else (1.35f - twinkle).coerceIn(0.3f, 1f)
            rotate(degrees = drift * 360f * if (i % 2 == 0) 1f else -1f, pivot = pos) {
                drawTinyStar(
                    center = pos,
                    outerR = 12f,
                    color = SunnyAmber.copy(alpha = alpha * 0.55f)
                )
            }
        }
    }
}

private data class BubbleSpec(
    val xFraction: Float,
    val yFraction: Float,
    val radius: Float,
    val color: Color,
    val alpha: Float,
    val speed: Float
)

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCloud(
    center: Offset,
    width: Float,
    color: Color
) {
    val r = width * 0.28f
    drawCircle(color = color, radius = r, center = center)
    drawCircle(color = color, radius = r * 0.78f, center = Offset(center.x - r * 0.9f, center.y + r * 0.2f))
    drawCircle(color = color, radius = r * 0.82f, center = Offset(center.x + r * 0.9f, center.y + r * 0.18f))
    drawRoundRect(
        color = color,
        topLeft = Offset(center.x - r * 1.4f, center.y + r * 0.05f),
        size = Size(r * 2.8f, r * 0.92f)
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTinyStar(
    center: Offset,
    outerR: Float,
    color: Color
) {
    val innerR = outerR * 0.45f
    val path = Path()
    for (i in 0 until 8) {
        val angle = i * PI / 4.0
        val r = if (i % 2 == 0) outerR else innerR
        val x = center.x + (r * cos(angle)).toFloat()
        val y = center.y + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = color)
}

private data class ConfettiPiece(
    val xFraction: Float,
    val startY: Float,
    val speed: Float,
    val swayAmplitude: Float,
    val size: Float,
    val color: Color,
    val isStar: Boolean,
    val spinSpeed: Float
)

/**
 * Celebratory confetti and golden star burst shown whenever the child gets
 * an answer right or unlocks a star/badge!
 */
@Composable
fun ConfettiCelebrationOverlay(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(350)),
        modifier = modifier
    ) {
        val infinite = rememberInfiniteTransition(label = "confetti")
        val progress by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "confetti_fall"
        )

        val pieces = remember {
            val palette = listOf(SunnyAmber, CoralJoy, MinikTurquoise, SkyBlue, GrassGreen, BerryPurple)
            val rng = Random(42)
            List(28) { idx ->
                ConfettiPiece(
                    xFraction = rng.nextFloat(),
                    startY = rng.nextFloat() * 0.3f,
                    speed = 0.7f + rng.nextFloat() * 0.65f,
                    swayAmplitude = 14f + rng.nextFloat() * 26f,
                    size = 10f + rng.nextFloat() * 10f,
                    color = palette[idx % palette.size],
                    isStar = idx % 3 == 0,
                    spinSpeed = if (idx % 2 == 0) 360f else -360f
                )
            }
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            pieces.forEachIndexed { idx, p ->
                val t = (progress * p.speed + p.startY) % 1f
                val y = t * h * 0.95f
                val x = p.xFraction * w + sin((t * 4f + idx) * PI).toFloat() * p.swayAmplitude
                val alpha = (1f - t * 0.65f).coerceIn(0.2f, 0.95f)
                rotate(degrees = progress * p.spinSpeed + idx * 25f, pivot = Offset(x, y)) {
                    if (p.isStar) {
                        drawTinyStar(Offset(x, y), p.size * 0.95f, p.color.copy(alpha = alpha))
                    } else {
                        drawRoundRect(
                            color = p.color.copy(alpha = alpha),
                            topLeft = Offset(x - p.size * 0.5f, y - p.size * 0.35f),
                            size = Size(p.size, p.size * 0.65f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Playful floating/bobbing emoji animation for cards, animals, numbers, and icons.
 */
@Composable
fun BouncyEmoji(
    emoji: String,
    fontSize: TextUnit = 32.sp,
    phaseOffsetMs: Int = 0,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "emoji_bounce_$emoji")
    val bob by infinite.animateFloat(
        initialValue = -3.5f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200 + (phaseOffsetMs % 400), easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bob"
    )
    val tilt by infinite.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600 + (phaseOffsetMs % 300), easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tilt"
    )

    Box(
        modifier = modifier.graphicsLayer {
            translationY = bob
            rotationZ = tilt
        }
    ) {
        Text(text = emoji, fontSize = fontSize)
    }
}
