package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.LeaderboardEntry
import com.example.model.RankCategory
import com.example.model.RankTimeFilter
import com.example.ui.components.AnimatedAvatar
import com.example.ui.components.GlassCard
import com.example.ui.components.VipBadge
import com.example.ui.theme.*
import com.example.viewmodel.BoxloopUiState
import com.example.viewmodel.BoxloopViewModel

@Composable
fun RankingScreen(
    state: BoxloopUiState,
    showBackButton: Boolean = false,
    onBack: (() -> Unit)? = null,
    onSelectCategory: (RankCategory) -> Unit,
    onSelectTime: (RankTimeFilter) -> Unit,
    onGetGifts: () -> Unit,
    modifier: Modifier = Modifier
) {
    val entries = remember(state.selectedRankCategory, state.selectedRankTime, state.liveUsers, state.liveRooms) {
        val palettes = listOf(
            Color(0xFFF5C542) to Color(0xFFD97706),
            Color(0xFFC084FC) to Color(0xFF7C3AED),
            Color(0xFFEC4899) to Color(0xFF9333EA),
            Color(0xFF38BDF8) to Color(0xFF6366F1),
            Color(0xFF22C55E) to Color(0xFF0EA5E9),
            Color(0xFFF97316) to Color(0xFFEC4899)
        )
        val liveEntries = when (state.selectedRankCategory) {
            RankCategory.POPULARITY, RankCategory.BFF -> state.liveUsers
                .sortedByDescending { it.charm }
                .mapIndexed { idx, fs ->
                    val pal = palettes[idx % palettes.size]
                    LeaderboardEntry(
                        rank = idx + 1,
                        name = fs.effectiveName(),
                        subtitle = if (fs.effectiveUid() == state.currentUserId) "You · LV.${fs.level}" else "Live · LV.${fs.level}",
                        vipLevel = fs.vipLevel.toInt().coerceAtLeast(0),
                        points = fs.charm,
                        delta = if (fs.online) "LIVE" else "Active",
                        colorStart = pal.first,
                        colorEnd = pal.second,
                        badgeText = when (idx) { 0 -> "CROWN"; 1 -> "ELITE"; 2 -> "RISING"; else -> null }
                    )
                }
            RankCategory.VIP -> state.liveUsers
                .sortedByDescending { it.vipLevel * 100_000L + it.winPoints }
                .mapIndexed { idx, fs ->
                    val pal = palettes[idx % palettes.size]
                    LeaderboardEntry(
                        rank = idx + 1,
                        name = fs.effectiveName(),
                        subtitle = "VIP ${fs.vipLevel} · Win ${BoxloopViewModel.formatCompact(fs.winPoints)}",
                        vipLevel = fs.vipLevel.toInt().coerceAtLeast(0),
                        points = fs.winPoints + fs.charm / 2L,
                        delta = if (fs.online) "LIVE" else "Active",
                        colorStart = pal.first,
                        colorEnd = pal.second
                    )
                }
            RankCategory.ROOM -> state.liveRooms
                .sortedByDescending { it.onlineCount * 1000L + it.pkScoreLeft + it.pkScoreRight }
                .mapIndexed { idx, r ->
                    val pal = palettes[idx % palettes.size]
                    LeaderboardEntry(
                        rank = idx + 1,
                        name = r.title.ifEmpty { "Live Room" },
                        subtitle = "ID: ${r.roomId} · LV.${r.roomLevel}",
                        vipLevel = r.hostVip.toInt().coerceAtLeast(0),
                        points = (r.onlineCount * 1000L) + r.pkScoreLeft + r.pkScoreRight,
                        delta = "${r.onlineCount} online",
                        colorStart = pal.first,
                        colorEnd = pal.second
                    )
                }
            RankCategory.CP -> state.liveUsers
                .filter { !it.cpPartnerName.isNullOrBlank() }
                .sortedByDescending { it.charm }
                .mapIndexed { idx, fs ->
                    val pal = palettes[idx % palettes.size]
                    LeaderboardEntry(
                        rank = idx + 1,
                        name = "${fs.effectiveName()} & ${fs.cpPartnerName}",
                        subtitle = "Live CP Bond · LV.${fs.level}",
                        vipLevel = fs.vipLevel.toInt().coerceAtLeast(0),
                        points = fs.charm,
                        delta = "LIVE",
                        colorStart = pal.first,
                        colorEnd = pal.second
                    )
                }
            RankCategory.FAMILY -> state.liveUsers
                .filter { it.familyName.isNotBlank() }
                .groupBy { it.familyName }
                .entries
                .map { (famName, members) ->
                    Triple(famName, "${members.size} Live Members", members.sumOf { it.charm + it.winPoints })
                }
                .sortedByDescending { it.third }
                .mapIndexed { idx, (famName, sub, pts) ->
                    val pal = palettes[idx % palettes.size]
                    LeaderboardEntry(
                        rank = idx + 1,
                        name = famName,
                        subtitle = sub,
                        vipLevel = 0,
                        points = pts,
                        delta = "LIVE",
                        colorStart = pal.first,
                        colorEnd = pal.second
                    )
                }
        }
        liveEntries
    }
    val myRankNumber = remember(entries, state.user.name) {
        entries.indexOfFirst { it.name == state.user.name || it.subtitle.startsWith("You") }
            .takeIf { it >= 0 }?.plus(1)
    }
    val top3 = entries.take(3)
    val rest = entries.drop(3)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1A0A33), PitchBlack, PitchBlack)))
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = if (showBackButton) 8.dp else 4.dp,
                bottom = if (showBackButton) 108.dp else 178.dp,
                start = 16.dp,
                end = 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (showBackButton) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { onBack?.invoke() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
                        }
                        Text(
                            "Ranking & Leaderboards",
                            color = TextPrimary,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                    }
                }
            }

            // Category Tabs: Popularity, VIP, Room, BFF, CP, Family
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(RankCategory.entries) { cat ->
                        val active = cat == state.selectedRankCategory
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .background(if (active) ElectricPurple else GlassSurface)
                                .border(1.dp, if (active) BrightGold else GlassBorderSubtle, RoundedCornerShape(50))
                                .clickable { onSelectCategory(cat) }
                                .testTag("rank_cat_${cat.name.lowercase()}")
                                .padding(horizontal = 15.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = cat.label,
                                color = if (active) Color.White else TextSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Time Filters: Today, Yesterday, Weekly, Annual, Global
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(GlassSurface)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    RankTimeFilter.entries.forEach { tf ->
                        val active = tf == state.selectedRankTime
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (active) Color(0x33F5C542) else Color.Transparent)
                                .clickable { onSelectTime(tf) }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tf.label,
                                color = if (active) BrightGold else TextMuted,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Empty State or Glowing Top 3 Podium + Ranked List
            if (entries.isEmpty()) {
                item {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        borderColor = GlassBorderSubtle
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.EmojiEvents, null, tint = SoftLavender, modifier = Modifier.size(38.dp))
                            Text(
                                "No ranked entries yet",
                                color = TextPrimary,
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Text(
                                "Be the first to join and earn Charm points!",
                                color = TextSecondary,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else if (top3.size >= 3) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF2E1065), Color(0xFF120822), Color(0xFF0A0514))
                                )
                            )
                            .border(1.dp, GoldBorder, RoundedCornerShape(24.dp))
                            .padding(horizontal = 12.dp, vertical = 18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            PodiumColumn(entry = top3[1], rank = 2, heightDp = 76, modifier = Modifier.weight(1f))
                            PodiumColumn(entry = top3[0], rank = 1, heightDp = 100, modifier = Modifier.weight(1.1f))
                            PodiumColumn(entry = top3[2], rank = 3, heightDp = 64, modifier = Modifier.weight(1f))
                        }
                    }
                }
                items(rest, key = { "${state.selectedRankCategory}_${it.rank}_${it.name}" }) { entry ->
                    RankRowCard(entry = entry)
                }
            } else {
                items(entries, key = { "${state.selectedRankCategory}_${it.rank}_${it.name}" }) { entry ->
                    RankRowCard(entry = entry)
                }
            }
        }

        // Sticky Bottom Bar showing User's Own Rank & "Get Gifts" button
        val bottomOffset = if (showBackButton) 12.dp else 86.dp
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 14.dp)
                .padding(bottom = bottomOffset)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xF0170E2B))
                .border(1.dp, GoldBorder, RoundedCornerShape(22.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = myRankNumber?.let { "#$it" } ?: "#—",
                color = BrightGold,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Black,
                fontSize = 16.sp
            )
            Spacer(Modifier.width(10.dp))
            AnimatedAvatar(
                name = state.user.name,
                colorStart = state.user.avatarColorStart,
                colorEnd = state.user.avatarColorEnd,
                size = 38.dp,
                customUri = state.user.customAvatarUri,
                hasAnimatedFrame = true,
                goldFrame = true
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.user.name,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1
                )
                Text(
                    text = "${BoxloopViewModel.formatCompact(state.user.charmPoints)} Charm pts",
                    color = SoftLavender,
                    fontSize = 11.sp
                )
            }
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .background(GoldShimmerBrush)
                    .clickable(onClick = onGetGifts)
                    .testTag("ranking_get_gifts_button")
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(Icons.Filled.CardGiftcard, null, tint = PitchBlack, modifier = Modifier.size(15.dp))
                Text("Get Gifts", color = PitchBlack, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun PodiumColumn(
    entry: LeaderboardEntry,
    rank: Int,
    heightDp: Int,
    modifier: Modifier = Modifier
) {
    val crownColor = when (rank) {
        1 -> BrightGold
        2 -> Color(0xFFE2E8F0)
        else -> Color(0xFFFB923C)
    }
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (rank == 1) {
            Text("👑", fontSize = 22.sp)
        } else {
            Icon(Icons.Filled.EmojiEvents, null, tint = crownColor, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(4.dp))
        AnimatedAvatar(
            name = entry.name,
            colorStart = entry.colorStart,
            colorEnd = entry.colorEnd,
            size = if (rank == 1) 66.dp else 52.dp,
            hasAnimatedFrame = true,
            goldFrame = rank == 1
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = entry.name,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = if (rank == 1) 13.sp else 11.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = BoxloopViewModel.formatCompact(entry.points),
            color = crownColor,
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 11.5.sp
        )
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .height((heightDp * 0.45f).dp)
                .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(crownColor.copy(alpha = 0.35f), Color(0x33000000))
                    )
                )
                .border(1.dp, crownColor.copy(alpha = 0.55f), RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "#$rank",
                color = crownColor,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Black,
                fontSize = 16.sp
            )
        }
    }
}

@Composable
private fun RankRowCard(entry: LeaderboardEntry) {
    GlassCard(
        shape = RoundedCornerShape(18.dp),
        borderColor = GlassBorderSubtle
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${entry.rank}",
                color = TextSecondary,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                modifier = Modifier.width(24.dp),
                textAlign = TextAlign.Center
            )
            AnimatedAvatar(
                name = entry.name,
                colorStart = entry.colorStart,
                colorEnd = entry.colorEnd,
                size = 42.dp
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = entry.name,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    VipBadge(level = entry.vipLevel)
                }
                Text(entry.subtitle, color = TextMuted, fontSize = 11.sp, maxLines = 1)
            }
            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Icon(Icons.Filled.AutoAwesome, null, tint = BrightGold, modifier = Modifier.size(12.dp))
                    Text(
                        text = BoxloopViewModel.formatCompact(entry.points),
                        color = BrightGold,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
                Text(entry.delta, color = LiveEmerald, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
