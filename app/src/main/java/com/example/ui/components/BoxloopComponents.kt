package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.GlobalTickerItem
import com.example.model.NavTab
import com.example.model.RoomThemeStyle
import com.example.ui.theme.*
import com.example.viewmodel.BoxloopViewModel
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    borderColor: Color = GlassBorder,
    borderWidth: Dp = 1.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Column(
        modifier = modifier
            .clip(shape)
            .background(GlassCardBrush)
            .border(BorderStroke(borderWidth, borderColor), shape)
            .then(clickMod),
        content = content
    )
}

@Composable
fun AnimatedAvatar(
    name: String,
    colorStart: Color,
    colorEnd: Color,
    size: Dp = 48.dp,
    customUri: String? = null,
    hasAnimatedFrame: Boolean = false,
    goldFrame: Boolean = false,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "avatar_glow")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing)
        ),
        label = "ring_rotation"
    )
    val framePad = if (hasAnimatedFrame) 3.dp else 1.5.dp
    val initials = name.trim().split(" ")
        .filter { it.isNotEmpty() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "B" }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        if (hasAnimatedFrame) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val colors = if (goldFrame) {
                    listOf(RoyalGold, ElectricPurple, BrightGold, NeonViolet, RoyalGold)
                } else {
                    listOf(NeonViolet, CpRose, CyanFrost, ElectricPurple, NeonViolet)
                }
                val rad = Math.toRadians(angle.toDouble())
                val start = Offset(
                    this.size.width / 2f + (cos(rad) * this.size.width / 2f).toFloat(),
                    this.size.height / 2f + (sin(rad) * this.size.height / 2f).toFloat()
                )
                val end = Offset(
                    this.size.width / 2f - (cos(rad) * this.size.width / 2f).toFloat(),
                    this.size.height / 2f - (sin(rad) * this.size.height / 2f).toFloat()
                )
                drawCircle(
                    brush = Brush.linearGradient(colors, start = start, end = end),
                    radius = this.size.minDimension / 2f - 1.5.dp.toPx(),
                    style = Stroke(width = 2.6.dp.toPx())
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(framePad)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(colorStart, colorEnd))),
            contentAlignment = Alignment.Center
        ) {
            if (!customUri.isNullOrBlank()) {
                AsyncImage(
                    model = customUri,
                    contentDescription = "$name avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = initials,
                    color = Color.White,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (size.value * 0.34f).sp
                )
            }
        }
    }
}

@Composable
fun VipBadge(level: Int, modifier: Modifier = Modifier) {
    val bgBrush = if (level >= 9) GoldShimmerBrush else PurplePrimaryBrush
    val textColor = if (level >= 9) PitchBlack else Color.White
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bgBrush)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.WorkspacePremium,
            contentDescription = null,
            tint = textColor,
            modifier = Modifier.size(10.dp)
        )
        Text(
            text = "VIP$level",
            color = textColor,
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.2.sp
        )
    }
}

@Composable
fun CoinPill(coins: Long, onClick: (() -> Unit)? = null, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0xCC18102B))
            .border(1.dp, GoldBorder, RoundedCornerShape(50))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(CircleShape)
                .background(GoldShimmerBrush),
            contentAlignment = Alignment.Center
        ) {
            Text("¢", color = PitchBlack, fontSize = 10.sp, fontWeight = FontWeight.Black)
        }
        Text(
            text = BoxloopViewModel.formatCompact(coins),
            color = BrightGold,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = DisplayFontFamily
        )
    }
}

@Composable
fun RoomLevelCrest(level: Int, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.size(width = 38.dp, height = 40.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val shield = Path().apply {
                moveTo(w / 2f, 0f)
                lineTo(w * 0.94f, h * 0.18f)
                lineTo(w * 0.88f, h * 0.68f)
                lineTo(w / 2f, h)
                lineTo(w * 0.12f, h * 0.68f)
                lineTo(w * 0.06f, h * 0.18f)
                close()
            }
            drawPath(
                path = shield,
                brush = Brush.verticalGradient(listOf(ElectricPurple, DeepIndigo, Color(0xFF140724)))
            )
            drawPath(
                path = shield,
                brush = Brush.linearGradient(listOf(RoyalGold, NeonViolet, BrightGold)),
                style = Stroke(width = 2.dp.toPx())
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "LV",
                color = BrightGold,
                fontSize = 7.sp,
                lineHeight = 7.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "$level",
                color = Color.White,
                fontSize = 12.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = DisplayFontFamily
            )
        }
    }
}

@Composable
fun RoomAtmosphereBackground(
    style: RoomThemeStyle,
    customUri: String? = null,
    darkVignette: Boolean = true,
    modifier: Modifier = Modifier
) {
    val palette = when (style) {
        RoomThemeStyle.NEBULA_STAGE -> Triple(Color(0xFF0A0318), Color(0xFF4C1D95), Color(0xFFEC4899))
        RoomThemeStyle.VELVET_LOUNGE -> Triple(Color(0xFF0D0412), Color(0xFF831843), Color(0xFF7C3AED))
        RoomThemeStyle.CYBER_ROOFTOP -> Triple(Color(0xFF030A18), Color(0xFF1D4ED8), Color(0xFFA855F7))
        RoomThemeStyle.AURORA_CASTLE -> Triple(Color(0xFF040A16), Color(0xFF0F766E), Color(0xFF9333EA))
        RoomThemeStyle.GOLD_ARENA -> Triple(Color(0xFF100A04), Color(0xFF92400E), Color(0xFF7C3AED))
        RoomThemeStyle.MIDNIGHT_LAGOON -> Triple(Color(0xFF030612), Color(0xFF312E81), Color(0xFF06B6D4))
    }

    Box(modifier = modifier.background(palette.first)) {
        if (!customUri.isNullOrBlank()) {
            AsyncImage(
                model = customUri,
                contentDescription = "Custom room background",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                // Deep stage aurora orbs
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.second.copy(alpha = 0.65f), Color.Transparent),
                        center = Offset(w * 0.22f, h * 0.18f),
                        radius = w * 0.9f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.third.copy(alpha = 0.42f), Color.Transparent),
                        center = Offset(w * 0.85f, h * 0.34f),
                        radius = w * 0.78f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ElectricPurple.copy(alpha = 0.35f), Color.Transparent),
                        center = Offset(w * 0.5f, h * 0.78f),
                        radius = w * 0.85f
                    )
                )
                // Stage spotlight arcs
                for (i in 1..3) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.055f),
                        radius = w * (0.28f * i),
                        center = Offset(w * 0.5f, h * 0.24f),
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                }
                // Subtle diagonal neon laser streaks
                drawLine(
                    brush = Brush.linearGradient(
                        listOf(Color.Transparent, NeonViolet.copy(alpha = 0.22f), Color.Transparent),
                        start = Offset(0f, h * 0.12f),
                        end = Offset(w, h * 0.45f)
                    ),
                    start = Offset(0f, h * 0.12f),
                    end = Offset(w, h * 0.45f),
                    strokeWidth = 2.dp.toPx()
                )
                // Floating stardust dots
                val seeds = listOf(
                    0.12f to 0.14f, 0.78f to 0.11f, 0.35f to 0.29f, 0.91f to 0.27f,
                    0.18f to 0.48f, 0.68f to 0.42f, 0.52f to 0.08f, 0.08f to 0.70f,
                    0.84f to 0.62f, 0.44f to 0.58f
                )
                seeds.forEachIndexed { idx, (px, py) ->
                    drawCircle(
                        color = if (idx % 3 == 0) BrightGold.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.35f),
                        radius = if (idx % 2 == 0) 2.5.dp.toPx() else 1.5.dp.toPx(),
                        center = Offset(w * px, h * py)
                    )
                }
            }
        }
        if (darkVignette) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x99000000),
                                Color(0x3305020A),
                                Color(0x88000000),
                                Color(0xEE000000)
                            )
                        )
                    )
            )
        }
    }
}

@Composable
fun GlobalGiftTicker(
    item: GlobalTickerItem,
    onJoin: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xE62E1065), Color(0xE64C1D95), Color(0xE61E1030))
                )
            )
            .border(1.dp, GoldBorder, RoundedCornerShape(50))
            .padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.Campaign,
            contentDescription = "Global gift ticker",
            tint = RoyalGold,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(6.dp))
        AnimatedContent(
            targetState = item,
            transitionSpec = {
                (slideInVertically { it } + fadeIn()) togetherWith (slideOutVertically { -it } + fadeOut())
            },
            label = "ticker_anim",
            modifier = Modifier.weight(1f)
        ) { ticker ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${ticker.senderName} sent ${ticker.giftEmoji} ${ticker.giftName}",
                    color = Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(50))
                .background(GoldShimmerBrush)
                .clickable(onClick = onJoin)
                .testTag("ticker_join_button")
                .padding(horizontal = 12.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Join",
                color = PitchBlack,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
fun FloatingBottomNavBar(
    selectedTab: NavTab,
    unreadChats: Int,
    onSelect: (NavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .height(64.dp)
                .clip(RoundedCornerShape(32.dp))
                .background(Color(0xEB0D0819))
                .border(
                    1.dp,
                    Brush.horizontalGradient(listOf(GlassBorder, Color(0x557C3AED), GlassBorder)),
                    RoundedCornerShape(32.dp)
                )
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val activeIcon = when (tab) {
                    NavTab.HOME -> Icons.Filled.Home
                    NavTab.ROOMS -> Icons.Filled.GraphicEq
                    NavTab.CHAT -> Icons.Filled.ChatBubble
                    NavTab.DISCOVER -> Icons.Filled.Explore
                    NavTab.PROFILE -> Icons.Filled.Person
                }
                val inactiveIcon = when (tab) {
                    NavTab.HOME -> Icons.Outlined.Home
                    NavTab.ROOMS -> Icons.Outlined.GraphicEq
                    NavTab.CHAT -> Icons.Outlined.ChatBubbleOutline
                    NavTab.DISCOVER -> Icons.Outlined.Explore
                    NavTab.PROFILE -> Icons.Outlined.Person
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .then(
                            if (isSelected) {
                                Modifier
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(ElectricPurple.copy(alpha = 0.42f), NeonViolet.copy(alpha = 0.16f))
                                        )
                                    )
                                    .border(1.dp, NeonViolet.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                            } else Modifier
                        )
                        .clickable { onSelect(tab) }
                        .testTag("nav_tab_${tab.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(
                                imageVector = if (isSelected) activeIcon else inactiveIcon,
                                contentDescription = tab.label,
                                tint = if (isSelected) BrightGold else TextSecondary,
                                modifier = Modifier.size(21.dp)
                            )
                            if (tab == NavTab.CHAT && unreadChats > 0) {
                                Box(
                                    modifier = Modifier
                                        .offset(x = 6.dp, y = (-3).dp)
                                        .size(15.dp)
                                        .clip(CircleShape)
                                        .background(CpRose),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (unreadChats > 9) "9+" else "$unreadChats",
                                        color = Color.White,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            color = if (isSelected) TextPrimary else TextMuted,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
