package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BoxloopCatalog
import com.example.model.ArcadeGame
import com.example.model.CommunityUser
import com.example.model.VoiceRoom
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.BoxloopUiState

@Composable
fun HomeScreen(
    state: BoxloopUiState,
    onOpenRoom: (String) -> Unit,
    onOpenRoomsLobby: () -> Unit,
    onOpenRanking: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenFriends: () -> Unit,
    onOpenItems: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenGiftDrawer: () -> Unit,
    onOpenArcadeGame: (ArcadeGame) -> Unit,
    onDismissCloudError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hours = state.eventSecondsRemaining / 3600
    val minutes = (state.eventSecondsRemaining % 3600) / 60
    val seconds = state.eventSecondsRemaining % 60
    val timerText = "%02d:%02d:%02d".format(hours, minutes, seconds)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF140826), PitchBlack, PitchBlack)
                )
            ),
        contentPadding = PaddingValues(
            top = 12.dp,
            bottom = 104.dp,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Header: Avatar, Greeting, VIP Badge, Live Coins Pill
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onOpenProfile)
                        .testTag("home_profile_header")
                ) {
                    AnimatedAvatar(
                        name = state.user.name,
                        colorStart = state.user.avatarColorStart,
                        colorEnd = state.user.avatarColorEnd,
                        size = 48.dp,
                        customUri = state.user.customAvatarUri,
                        hasAnimatedFrame = true,
                        goldFrame = state.user.vipLevel >= 8
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Hey, ${state.user.name.substringBefore(" ")}",
                                color = TextPrimary,
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            VipBadge(level = state.user.vipLevel)
                        }
                        Text(
                            text = if (state.user.familyName.isNotBlank()) {
                                "Boxloop Live · ${state.user.familyName}"
                            } else {
                                "Boxloop Live · LV.${state.user.charmLevel}"
                            },
                            color = TextSecondary,
                            fontSize = 11.5.sp
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                CoinPill(
                    coins = state.user.coins,
                    onClick = onOpenGiftDrawer,
                    modifier = Modifier.testTag("home_coin_pill")
                )
            }
        }

        // Floating Live Gift Ticker (shown only on real gift events)
        state.currentTicker?.let { ticker ->
            item {
                GlobalGiftTicker(
                    item = ticker,
                    onJoin = {
                        if (ticker.roomId.isNotBlank()) onOpenRoom(ticker.roomId) else onOpenRoomsLobby()
                    }
                )
            }
        }

        // Subtle Cloud Sync Error Banner (only visible when needed)
        state.cloudError?.let { err ->
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(DangerRed.copy(alpha = 0.14f))
                        .border(1.dp, DangerRed.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .clickable(onClick = onDismissCloudError)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.CloudOff, null, tint = Color(0xFFFCA5A5), modifier = Modifier.size(16.dp))
                    Text(
                        text = err,
                        color = Color(0xFFFCA5A5),
                        fontSize = 11.5.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Filled.Close, "Dismiss", tint = Color(0xFFFCA5A5), modifier = Modifier.size(14.dp))
                }
            }
        }

        // Featured Live Event Banner with Countdown Timer & Mascot
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF3B0764), Color(0xFF6D28D9), Color(0xFF140826))
                        )
                    )
                    .border(1.dp, GoldBorder, RoundedCornerShape(24.dp))
                    .clickable(onClick = onOpenRoomsLobby)
                    .testTag("home_event_banner")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(RoyalGold.copy(alpha = 0.25f), Color.Transparent),
                            center = androidx.compose.ui.geometry.Offset(size.width * 0.85f, size.height * 0.5f),
                            radius = size.height * 1.1f
                        )
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(CpRose)
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text("LIVE HUB", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Black)
                            }
                            if (state.eventSecondsRemaining > 0L) {
                                Text(
                                    text = timerText,
                                    color = BrightGold,
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Start or Join a Room",
                            color = Color.White,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            lineHeight = 23.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Host real-time voice stages & send live gifts",
                            color = SoftLavender,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(GoldShimmerBrush)
                                .padding(horizontal = 14.dp, vertical = 5.dp)
                        ) {
                            Text("Explore Rooms →", color = PitchBlack, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Image(
                        painter = painterResource(R.drawable.boxloop_mascot),
                        contentDescription = "Boxloop Mascot",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(92.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .border(1.5.dp, GoldShimmerBrush, RoundedCornerShape(20.dp))
                    )
                }
            }
        }

        // 4-Icon Quick Grid: Ranking, Tasks (Progress Ring), Friends (Badge), My Items
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    label = "Ranking",
                    modifier = Modifier.weight(1f),
                    testTag = "quick_ranking",
                    onClick = onOpenRanking
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(RoyalGold, AmberGlow))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.EmojiEvents, null, tint = PitchBlack, modifier = Modifier.size(22.dp))
                    }
                }
                QuickActionTile(
                    label = "Tasks",
                    modifier = Modifier.weight(1f),
                    testTag = "quick_tasks",
                    onClick = onOpenTasks
                ) {
                    Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawArc(
                                color = Color(0x33FFFFFF),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                brush = PurpleGoldBrush,
                                startAngle = -90f,
                                sweepAngle = 360f * state.dailyTaskProgress,
                                useCenter = false,
                                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Icon(Icons.Filled.TaskAlt, null, tint = BrightGold, modifier = Modifier.size(20.dp))
                    }
                }
                QuickActionTile(
                    label = "Friends",
                    modifier = Modifier.weight(1f),
                    testTag = "quick_friends",
                    onClick = onOpenFriends
                ) {
                    Box(contentAlignment = Alignment.TopEnd) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(ElectricPurple, CpRose))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.People, null, tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                        if (state.unreadFriendsCount > 0) {
                            Box(
                                modifier = Modifier
                                    .offset(x = 3.dp, y = (-2).dp)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(LiveEmerald)
                                    .border(1.5.dp, PitchBlack, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "${state.unreadFriendsCount}",
                                    color = PitchBlack,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                }
                QuickActionTile(
                    label = "My Items",
                    modifier = Modifier.weight(1f),
                    testTag = "quick_items",
                    onClick = onOpenItems
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(CyanFrost, ElectricPurple))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Inventory2, null, tint = Color.White, modifier = Modifier.size(21.dp))
                    }
                }
            }
        }

        // Popular Rooms Carousel
        item {
            SectionHeader(title = "Popular Voice Rooms", actionText = "SEE ALL", onAction = onOpenRoomsLobby)
            Spacer(Modifier.height(10.dp))
            if (state.rooms.isEmpty()) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = GlassBorderSubtle,
                    onClick = onOpenRoomsLobby
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Filled.Mic, null, tint = SoftLavender, modifier = Modifier.size(28.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "No active voice rooms yet",
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp
                            )
                            Text(
                                "Be the first to create a room and go live.",
                                color = TextSecondary,
                                fontSize = 11.5.sp
                            )
                        }
                        Text("Create", color = BrightGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(state.rooms.take(5), key = { it.id }) { room ->
                        PopularRoomCard(room = room, onClick = { onOpenRoom(room.id) })
                    }
                }
            }
        }

        // Play Together / Arcade Strip
        item {
            SectionHeader(title = "Play Together", actionText = "ARCADE", onAction = onOpenRoomsLobby)
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(BoxloopCatalog.arcadeGames, key = { it.id }) { game ->
                    ArcadeGameChip(game = game, onClick = { onOpenArcadeGame(game) })
                }
            }
        }

        // Online Now List
        item {
            SectionHeader(title = "Online Now", actionText = "${state.communityUsers.size} Live", onAction = null)
        }
        if (state.communityUsers.isEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = GlassBorderSubtle
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.PeopleOutline, null, tint = SoftLavender, modifier = Modifier.size(26.dp))
                        Text("No active users yet", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                        Text("Be the first to join a voice room.", color = TextSecondary, fontSize = 11.5.sp)
                    }
                }
            }
        } else {
            items(state.communityUsers, key = { it.id }) { person ->
                OnlineUserRow(
                    person = person,
                    onJoin = { person.activeRoomId?.let(onOpenRoom) }
                )
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    iconContent: @Composable () -> Unit
) {
    GlassCard(
        modifier = modifier.testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        borderColor = GlassBorderSubtle,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            iconContent()
            Text(
                text = label,
                color = TextPrimary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String, actionText: String, onAction: (() -> Unit)?) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = TextPrimary,
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp
        )
        Text(
            text = actionText,
            color = if (onAction != null) NeonViolet else TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            modifier = if (onAction != null) Modifier.clickable(onClick = onAction) else Modifier
        )
    }
}

@Composable
private fun PopularRoomCard(room: VoiceRoom, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .width(172.dp)
            .height(148.dp)
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, if (room.isPkActive) GoldBorder else GlassBorder, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("popular_room_${room.id}")
    ) {
        RoomAtmosphereBackground(
            style = room.themeStyle,
            customUri = room.customBgUri,
            modifier = Modifier.fillMaxSize()
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(11.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xCC000000))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(LiveEmerald))
                    Text("LIVE", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                }
                if (room.isPkActive) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Brush.horizontalGradient(listOf(CpRose, RoyalGold)))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text("VS PK", color = PitchBlack, fontSize = 9.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
            Column {
                Text(
                    text = room.title,
                    color = Color.White,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = room.hostName,
                        color = SoftLavender,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(Icons.Filled.Headphones, null, tint = BrightGold, modifier = Modifier.size(12.dp))
                        Text("${room.onlineCount}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ArcadeGameChip(game: ArcadeGame, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(106.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.verticalGradient(listOf(game.colorStart, Color(0xFF0E091A))))
            .border(1.dp, game.colorEnd.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("arcade_${game.id}")
            .padding(10.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(game.emoji, fontSize = 24.sp)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0x55000000))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text(game.tag, color = BrightGold, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = game.title,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 12.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = game.playersOnline,
            color = TextSecondary,
            fontSize = 10.sp
        )
    }
}

@Composable
private fun OnlineUserRow(person: CommunityUser, onJoin: () -> Unit) {
    GlassCard(
        shape = RoundedCornerShape(18.dp),
        borderColor = GlassBorderSubtle,
        onClick = onJoin
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                AnimatedAvatar(
                    name = person.name,
                    colorStart = person.colorStart,
                    colorEnd = person.colorEnd,
                    size = 44.dp,
                    hasAnimatedFrame = person.frameGold,
                    goldFrame = person.frameGold
                )
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(LiveEmerald)
                        .border(2.dp, PitchBlack, CircleShape)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = person.name,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        maxLines = 1
                    )
                    VipBadge(level = person.vipLevel)
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = person.activeRoomTitle ?: person.statusText,
                    color = SoftLavender,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .background(PurplePrimaryBrush)
                    .clickable(onClick = onJoin)
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Join", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
