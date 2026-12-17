package com.example.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.VolumeUnit
import com.example.ui.theme.AquaCyan
import com.example.ui.theme.OceanBlue
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.SuccessTeal
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiPiece(
    val fromLeft: Boolean,
    val angleRad: Float,
    val speed: Float,
    val sizeDp: Float,
    val color: Color,
    val spinSpeed: Float,
    val isCircle: Boolean,
)

@Composable
fun GoalCelebrationDialog(
    todayMl: Int,
    goalMl: Int,
    unit: VolumeUnit,
    onDismiss: () -> Unit,
) {
    val burstProgress = remember { Animatable(0f) }
    val cardScale by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "celebration_card_scale",
    )

    val confettiColors = remember {
        listOf(
            OceanBlue,
            AquaCyan,
            SuccessTeal,
            Color(0xFFF59E0B), // Gold
            Color(0xFFEC4899), // Pink
            Color(0xFF8B5CF6), // Violet
            Color(0xFF10B981), // Emerald
        )
    }

    val confettiPieces = remember {
        val rng = Random(42)
        List(64) { index ->
            val fromLeft = index % 2 == 0
            val baseAngle = if (fromLeft) -65.0 else -115.0
            val spread = rng.nextDouble(-28.0, 28.0)
            ConfettiPiece(
                fromLeft = fromLeft,
                angleRad = Math.toRadians(baseAngle + spread).toFloat(),
                speed = rng.nextFloat() * 0.65f + 0.55f,
                sizeDp = rng.nextFloat() * 7f + 6f,
                color = confettiColors[index % confettiColors.size],
                spinSpeed = rng.nextFloat() * 540f - 270f,
                isCircle = index % 3 == 0,
            )
        }
    }

    LaunchedEffect(Unit) {
        burstProgress.snapTo(0f)
        burstProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2200, easing = LinearEasing),
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            // Animated party poppers & confetti burst across the overlay
            Canvas(modifier = Modifier.fillMaxSize()) {
                val t = burstProgress.value
                val gravity = size.height * 0.85f
                val maxLaunch = size.height * 1.15f

                confettiPieces.forEach { piece ->
                    val startX = if (piece.fromLeft) size.width * 0.10f else size.width * 0.90f
                    val startY = size.height * 0.72f
                    val vx = cos(piece.angleRad) * maxLaunch * piece.speed * 0.65f
                    val vy = sin(piece.angleRad) * maxLaunch * piece.speed

                    val x = startX + vx * t
                    val y = startY + vy * t + 0.5f * gravity * t * t
                    val alpha = (1f - (t - 0.65f).coerceAtLeast(0f) / 0.35f).coerceIn(0f, 1f)
                    val pxSize = piece.sizeDp.dp.toPx()

                    if (alpha > 0f) {
                        rotate(
                            degrees = piece.spinSpeed * t,
                            pivot = Offset(x, y),
                        ) {
                            if (piece.isCircle) {
                                drawCircle(
                                    color = piece.color.copy(alpha = alpha),
                                    radius = pxSize * 0.55f,
                                    center = Offset(x, y),
                                )
                            } else {
                                drawRect(
                                    color = piece.color.copy(alpha = alpha),
                                    topLeft = Offset(x - pxSize / 2f, y - pxSize * 0.35f),
                                    size = Size(pxSize, pxSize * 0.65f),
                                )
                            }
                        }
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .scale(cardScale)
                    .testTag("goal_celebration_dialog"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = SuccessMint,
                        modifier = Modifier.size(84.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "\uD83C\uDF89",
                                fontSize = 42.sp,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(text = "\uD83E\uDD73", fontSize = 22.sp)
                        Text(
                            text = "Congratulations!",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(text = "\uD83C\uDF8A", fontSize = 22.sp)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "You have completed the daily drinking target!",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    ) {
                        Text(
                            text = "\uD83D\uDCA7 ${formatVolume(todayMl, unit)} / ${formatVolume(goalMl, unit)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("celebration_dismiss_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SuccessTeal,
                            contentColor = Color.White,
                        ),
                    ) {
                        Text(
                            text = "Awesome! Keep Hydrated",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}
