package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ActiveGiftAnimation
import com.example.ui.theme.*
import com.example.viewmodel.BoxloopViewModel
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GiftEffectOverlay(
    animation: ActiveGiftAnimation?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = animation != null,
        enter = fadeIn(tween(220)) + scaleIn(spring(dampingRatio = 0.62f, stiffness = 280f), initialScale = 0.72f),
        exit = fadeOut(tween(260)) + scaleOut(targetScale = 1.15f),
        modifier = modifier
    ) {
        animation?.let { anim ->
            val infinite = rememberInfiniteTransition(label = "gift_fx")
            val burstProgress by infinite.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing)),
                label = "burst"
            )
            val pulseScale by infinite.animateFloat(
                initialValue = 0.94f,
                targetValue = 1.1f,
                animationSpec = infiniteRepeatable(
                    tween(650, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "pulse"
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x9905020A))
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                // Full-screen radial shockwave + particle ring
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height * 0.44f)
                    val maxR = size.minDimension * 0.58f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                anim.gift.accentStart.copy(alpha = 0.5f),
                                anim.gift.accentEnd.copy(alpha = 0.22f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = maxR
                        ),
                        center = center,
                        radius = maxR
                    )
                    drawCircle(
                        color = RoyalGold.copy(alpha = (1f - burstProgress) * 0.7f),
                        radius = maxR * (0.28f + burstProgress * 0.7f),
                        center = center,
                        style = Stroke(width = 3.dp.toPx())
                    )
                    drawCircle(
                        color = NeonViolet.copy(alpha = (1f - burstProgress) * 0.8f),
                        radius = maxR * (0.18f + burstProgress * 0.52f),
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                    // Radiating celebratory particles
                    val count = 16
                    for (i in 0 until count) {
                        val angle = (i * (360f / count)) * (Math.PI / 180.0)
                        val dist = maxR * (0.24f + burstProgress * 0.65f)
                        val p = Offset(
                            center.x + (cos(angle) * dist).toFloat(),
                            center.y + (sin(angle) * dist).toFloat()
                        )
                        drawCircle(
                            color = if (i % 2 == 0) BrightGold.copy(alpha = 1f - burstProgress * 0.7f)
                            else anim.gift.accentEnd.copy(alpha = 1f - burstProgress * 0.6f),
                            radius = (4.dp.toPx() + (i % 3) * 2.dp.toPx()),
                            center = p
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 28.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(132.dp)
                            .scale(pulseScale)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(anim.gift.accentStart.copy(alpha = 0.85f), anim.gift.accentEnd.copy(alpha = 0.35f), Color.Transparent)
                                )
                            )
                            .border(2.dp, GoldShimmerBrush, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = anim.gift.emoji, fontSize = 68.sp)
                    }

                    Spacer(Modifier.height(18.dp))

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(GoldShimmerBrush)
                            .padding(horizontal = 16.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = if (anim.isSelfGift) "SELF-GIFT CHARM BOOST" else (anim.gift.badge ?: "LUXURY GIFT"),
                            color = PitchBlack,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = "${anim.gift.name} ×${anim.quantity}",
                        color = Color.White,
                        fontFamily = DisplayFontFamily,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(6.dp))

                    Text(
                        text = if (anim.isSelfGift) {
                            "${anim.senderName} boosted +${BoxloopViewModel.formatCompact(anim.gift.charmBoost * anim.quantity)} Charm!"
                        } else {
                            "${anim.senderName}  →  ${anim.recipientName}"
                        },
                        color = SoftLavender,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(18.dp))

                    Text(
                        text = "Tap anywhere to continue",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}
