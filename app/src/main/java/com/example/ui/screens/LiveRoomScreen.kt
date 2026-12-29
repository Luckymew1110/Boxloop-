package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.MessageKind
import com.example.model.RoomMessage
import com.example.model.SeatRole
import com.example.model.VoiceRoom
import com.example.model.VoiceSeat
import com.example.ui.components.AnimatedAvatar
import com.example.ui.components.GlobalGiftTicker
import com.example.ui.components.RoomAtmosphereBackground
import com.example.ui.components.RoomLevelCrest
import com.example.ui.theme.*
import com.example.viewmodel.BoxloopUiState

@Composable
fun LiveRoomScreen(
    room: VoiceRoom,
    state: BoxloopUiState,
    onBack: () -> Unit,
    onOpenRanking: () -> Unit,
    onOpenGiftDrawer: (String) -> Unit,
    onToggleSpeaker: () -> Unit,
    onToggleMic: () -> Unit,
    onSeatClaim: (Int) -> Unit,
    onSeatLock: (Int) -> Unit,
    onSeatKick: (Int) -> Unit,
    onSendChat: (String) -> Unit,
    onSendEmote: (String) -> Unit,
    onRollDice: () -> Unit,
    onToggleMusic: () -> Unit,
    onSelectTrack: (com.example.model.MusicTrack?) -> Unit,
    onSaveSettings: (String, String, String?) -> Unit,
    onUploadBg: () -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showInviteDialog by remember { mutableStateOf(false) }
    var showToolsDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showMusicDialog by remember { mutableStateOf(false) }
    var showEmoteDialog by remember { mutableStateOf(false) }
    var showChatComposer by remember { mutableStateOf(false) }
    var chatDraft by remember { mutableStateOf("") }
    var selectedSeat by remember { mutableStateOf<VoiceSeat?>(null) }

    val messages = state.activeRoomMessages
    val listState = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    val hostSeat = room.seats.getOrNull(0)
    val partnerSeat = room.seats.getOrNull(1)
    val guestSeatsRow1 = room.seats.drop(2).take(4)
    val guestSeatsRow2 = room.seats.drop(6).take(4)

    // Strict full-screen non-scrolling layout (h-screen overflow-hidden equivalent)
    Box(modifier = modifier.fillMaxSize()) {
        // Full-bleed atmospheric background + optional custom gallery photo
        RoomAtmosphereBackground(
            style = room.themeStyle,
            customUri = room.customBgUri,
            darkVignette = true,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .imePadding()
                .padding(horizontal = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Compact Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("room_back_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Leave room",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                RoomLevelCrest(level = room.level)
                Spacer(Modifier.width(7.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = room.title,
                        color = Color.White,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text("ID:${room.id}", color = SoftLavender, fontSize = 10.sp)
                        if (room.isOwnedByMe) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(GoldShimmerBrush)
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text("Owner", color = PitchBlack, fontSize = 8.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
                IconButton(
                    onClick = onOpenRanking,
                    modifier = Modifier.testTag("room_ranking_button")
                ) {
                    Icon(Icons.Filled.EmojiEvents, "Ranking", tint = BrightGold, modifier = Modifier.size(20.dp))
                }
                IconButton(
                    onClick = { showInviteDialog = true },
                    modifier = Modifier.testTag("room_invite_button")
                ) {
                    Icon(Icons.Filled.PersonAdd, "Invite", tint = SoftLavender, modifier = Modifier.size(19.dp))
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x99120C20))
                        .border(1.dp, GlassBorderSubtle, RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(Icons.Filled.People, null, tint = BrightGold, modifier = Modifier.size(12.dp))
                    Text("${room.onlineCount}", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                }
            }

            // 2. Top Global Gift Announcement Strip + Animated VIP Entry Banner
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                state.currentTicker?.let { ticker ->
                    GlobalGiftTicker(
                        item = ticker,
                        onJoin = { onOpenGiftDrawer("You") },
                        modifier = Modifier.height(32.dp)
                    )
                }
                AnimatedVisibility(
                    visible = state.vipEntryBanner != null,
                    enter = fadeIn() + slideInHorizontally { -it },
                    exit = fadeOut()
                ) {
                    state.vipEntryBanner?.let { banner ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(listOf(Color(0xCC7C3AED), Color(0xCCF5C542), Color(0x00000000)))
                                )
                                .padding(horizontal = 12.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Filled.AutoAwesome, null, tint = BrightGold, modifier = Modifier.size(12.dp))
                            Text(banner, color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Compact PK progress strip if active
            if (room.isPkActive) {
                val total = (room.pkScoreLeft + room.pkScoreRight).coerceAtLeast(1)
                val ratio = room.pkScoreLeft.toFloat() / total.toFloat()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("${room.pkScoreLeft / 1000}K", color = BrightGold, fontSize = 10.sp, fontWeight = FontWeight.Black)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(7.dp)
                            .clip(RoundedCornerShape(50))
                            .background(CpRose.copy(alpha = 0.7f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(ratio.coerceIn(0.15f, 0.85f))
                                .clip(RoundedCornerShape(50))
                                .background(Brush.horizontalGradient(listOf(ElectricPurple, RoyalGold)))
                        )
                    }
                    Text("${room.pkScoreRight / 1000}K", color = CpRose, fontSize = 10.sp, fontWeight = FontWeight.Black)
                }
            }

            // 3. EXACT 10-SEAT STAGE (Compact Fit)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Row: 2 Main Seats (Host Left, Partner/CP Right)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    hostSeat?.let {
                        VoiceSeatNode(
                            seat = it,
                            selfName = state.user.name,
                            selfColorStart = state.user.avatarColorStart,
                            selfColorEnd = state.user.avatarColorEnd,
                            selfUri = state.user.customAvatarUri,
                            circleSize = 62.dp,
                            onClick = { selectedSeat = it }
                        )
                    }
                    partnerSeat?.let {
                        VoiceSeatNode(
                            seat = it,
                            selfName = state.user.name,
                            selfColorStart = state.user.avatarColorStart,
                            selfColorEnd = state.user.avatarColorEnd,
                            selfUri = state.user.customAvatarUri,
                            circleSize = 62.dp,
                            onClick = { selectedSeat = it }
                        )
                    }
                }

                // Bottom Grid: 2 Rows × 4 Seats = 8 Guest Seats
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    guestSeatsRow1.forEach { seat ->
                        VoiceSeatNode(
                            seat = seat,
                            selfName = state.user.name,
                            selfColorStart = state.user.avatarColorStart,
                            selfColorEnd = state.user.avatarColorEnd,
                            selfUri = state.user.customAvatarUri,
                            circleSize = 48.dp,
                            onClick = { selectedSeat = seat }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    guestSeatsRow2.forEach { seat ->
                        VoiceSeatNode(
                            seat = seat,
                            selfName = state.user.name,
                            selfColorStart = state.user.avatarColorStart,
                            selfColorEnd = state.user.avatarColorEnd,
                            selfUri = state.user.customAvatarUri,
                            circleSize = 48.dp,
                            onClick = { selectedSeat = seat }
                        )
                    }
                }
            }

            // 4. Right-aligned Floating Music Pill
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xBB140B24))
                        .border(1.dp, NeonViolet.copy(alpha = 0.5f), RoundedCornerShape(50))
                        .clickable { showMusicDialog = true }
                        .testTag("room_music_pill")
                        .padding(start = 8.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        if (state.isMusicPlaying && state.currentTrack != null) Icons.Filled.GraphicEq else Icons.Filled.MusicNote,
                        contentDescription = "Music player",
                        tint = BrightGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = state.currentTrack?.title ?: "No song",
                        color = Color.White,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 128.dp)
                    )
                    Icon(
                        if (state.isMusicPlaying && state.currentTrack != null) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = "Toggle music",
                        tint = SoftLavender,
                        modifier = Modifier
                            .size(14.dp)
                            .clickable(onClick = onToggleMusic)
                    )
                }
            }

            // 5. Live Chat Area (Compact Translucent Bubbles scrolling cleanly inside remaining space)
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0x66000000))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                "No messages yet — say hi!",
                                color = SoftLavender.copy(alpha = 0.85f),
                                fontSize = 11.sp
                            )
                        }
                    }
                } else {
                    items(messages, key = { it.id }) { msg ->
                        RoomChatBubble(msg = msg)
                    }
                }
            }

            // Quick Inline Chat Input Bar when activated
            AnimatedVisibility(visible = showChatComposer) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xEE18102B))
                        .border(1.dp, NeonViolet, RoundedCornerShape(50))
                        .padding(start = 14.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextField(
                        value = chatDraft,
                        onValueChange = { chatDraft = it },
                        placeholder = { Text("Type message...", color = TextMuted, fontSize = 12.5.sp) },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier.weight(1f).testTag("room_chat_input")
                    )
                    IconButton(
                        onClick = {
                            if (chatDraft.isNotBlank()) {
                                onSendChat(chatDraft)
                                chatDraft = ""
                                showChatComposer = false
                            }
                        },
                        modifier = Modifier.testTag("room_chat_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, "Send", tint = BrightGold, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // 6. Fixed Bottom Toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp, top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onToggleSpeaker,
                    modifier = Modifier.testTag("room_speaker_toggle")
                ) {
                    Icon(
                        if (state.isSpeakerOn) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = "Toggle speaker",
                        tint = if (state.isSpeakerOn) Color.White else TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onToggleMic,
                    modifier = Modifier.testTag("room_mic_toggle")
                ) {
                    Icon(
                        if (state.isMicMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                        contentDescription = "Toggle mic",
                        tint = if (state.isMicMuted) CpRose else LiveEmerald,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x99120C20))
                        .border(1.dp, GlassBorderSubtle, RoundedCornerShape(50))
                        .clickable { showChatComposer = !showChatComposer }
                        .testTag("room_chat_pill")
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text("Chat...", color = TextSecondary, fontSize = 12.sp)
                }
                IconButton(
                    onClick = { showEmoteDialog = true },
                    modifier = Modifier.testTag("room_emote_button")
                ) {
                    Icon(Icons.Filled.EmojiEmotions, "Emotes", tint = BrightGold, modifier = Modifier.size(20.dp))
                }
                // Glowing Gift Box Button
                val giftPulse = rememberInfiniteTransition(label = "gift_btn")
                val gScale by giftPulse.animateFloat(
                    1f, 1.09f,
                    infiniteRepeatable(tween(900), RepeatMode.Reverse),
                    label = "g_scale"
                )
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(40.dp)
                        .scale(gScale)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(ElectricPurple, CpRose, RoyalGold)))
                        .border(1.5.dp, BrightGold, CircleShape)
                        .clickable { onOpenGiftDrawer("You") }
                        .testTag("room_gift_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.CardGiftcard, "Send Gift", tint = Color.White, modifier = Modifier.size(20.dp))
                }
                IconButton(
                    onClick = onRollDice,
                    modifier = Modifier.testTag("room_dice_button")
                ) {
                    Icon(Icons.Filled.Casino, "Roll Dice", tint = SoftLavender, modifier = Modifier.size(20.dp))
                }
                IconButton(
                    onClick = { showToolsDialog = true },
                    modifier = Modifier.testTag("room_tools_button")
                ) {
                    Icon(Icons.Filled.GridView, "Room Tools", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }
    }

    if (showInviteDialog) {
        InviteLinkDialog(room = room, onDismiss = { showInviteDialog = false }) {
            onToast("Copied ${room.inviteUrl}")
        }
    }
    if (showToolsDialog) {
        RoomToolsSheetDialog(
            onDismiss = { showToolsDialog = false },
            onRoomSettings = { showSettingsDialog = true },
            onUploadBg = onUploadBg,
            onMusic = { showMusicDialog = true },
            onInvite = { showInviteDialog = true }
        )
    }
    if (showSettingsDialog) {
        RoomSettingsDialog(
            room = room,
            onDismiss = { showSettingsDialog = false },
            onSave = onSaveSettings,
            onUploadBg = onUploadBg
        )
    }
    if (showMusicDialog) {
        MusicPickerDialog(
            currentTrack = state.currentTrack,
            isPlaying = state.isMusicPlaying,
            onDismiss = { showMusicDialog = false },
            onSelect = onSelectTrack
        )
    }
    if (showEmoteDialog) {
        EmotePickerDialog(
            onDismiss = { showEmoteDialog = false },
            onPick = onSendEmote
        )
    }
    selectedSeat?.let { seat ->
        SeatActionDialog(
            seat = seat,
            selfName = state.user.name,
            onDismiss = { selectedSeat = null },
            onClaimOrLeave = { onSeatClaim(seat.index) },
            onGiftOccupant = { target -> onOpenGiftDrawer(target) },
            onToggleLock = { onSeatLock(seat.index) },
            onKick = { onSeatKick(seat.index) }
        )
    }
}

@Composable
private fun VoiceSeatNode(
    seat: VoiceSeat,
    selfName: String,
    selfColorStart: Color,
    selfColorEnd: Color,
    selfUri: String?,
    circleSize: Dp,
    onClick: () -> Unit
) {
    val isOccupied = seat.isSelfSeated || seat.occupant != null
    val displayName = when {
        seat.isSelfSeated -> selfName.substringBefore(" ")
        seat.occupant != null -> seat.occupant.name.substringBefore(" ")
        seat.role == SeatRole.PARTNER -> "Partner"
        seat.role == SeatRole.HOST -> "Host"
        else -> "${seat.index}"
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .width(circleSize + 18.dp)
            .clickable(onClick = onClick)
            .testTag("voice_seat_${seat.index}")
    ) {
        Box(
            modifier = Modifier.size(circleSize),
            contentAlignment = Alignment.Center
        ) {
            if (isOccupied) {
                AnimatedAvatar(
                    name = if (seat.isSelfSeated) selfName else seat.occupant!!.name,
                    colorStart = if (seat.isSelfSeated) selfColorStart else seat.occupant!!.colorStart,
                    colorEnd = if (seat.isSelfSeated) selfColorEnd else seat.occupant!!.colorEnd,
                    size = circleSize,
                    customUri = if (seat.isSelfSeated) selfUri else null,
                    hasAnimatedFrame = seat.isSpeaking || seat.role == SeatRole.HOST,
                    goldFrame = seat.role == SeatRole.HOST || seat.occupant?.frameGold == true
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(if (seat.isMuted) CpRose else LiveEmerald)
                        .border(1.5.dp, PitchBlack, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (seat.isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                        contentDescription = null,
                        tint = PitchBlack,
                        modifier = Modifier.size(9.dp)
                    )
                }
            } else {
                // Clean dashed circular empty seat
                val strokeColor = if (seat.role == SeatRole.PARTNER) CpRose.copy(alpha = 0.78f) else SoftLavender.copy(alpha = 0.55f)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(color = Color(0x55120C20))
                    drawCircle(
                        color = strokeColor,
                        style = Stroke(
                            width = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        )
                    )
                }
                Icon(
                    imageVector = if (seat.isLocked) Icons.Filled.Lock else Icons.Filled.Add,
                    contentDescription = "Empty seat ${seat.index}",
                    tint = if (seat.role == SeatRole.PARTNER) CpRose else SoftLavender,
                    modifier = Modifier.size(if (circleSize >= 56.dp) 22.dp else 18.dp)
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = displayName,
            color = when {
                seat.role == SeatRole.HOST -> BrightGold
                seat.role == SeatRole.PARTNER && !isOccupied -> Color(0xFFF9A8D4)
                isOccupied -> Color.White
                else -> TextSecondary
            },
            fontSize = if (seat.role == SeatRole.HOST || seat.role == SeatRole.PARTNER) 10.5.sp else 9.5.sp,
            fontWeight = if (isOccupied || seat.role != SeatRole.GUEST) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun RoomChatBubble(msg: RoomMessage) {
    when (msg.kind) {
        MessageKind.PINNED_WELCOME -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x992E1065))
                    .border(0.8.dp, NeonViolet.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Filled.PushPin, null, tint = BrightGold, modifier = Modifier.size(13.dp))
                Text(msg.text, color = Color(0xFFE9D5FF), fontSize = 11.sp, lineHeight = 14.sp)
            }
        }
        MessageKind.ADMIN_NOTICE -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x8818102B))
                    .border(0.8.dp, GoldBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Filled.VerifiedUser, null, tint = BrightGold, modifier = Modifier.size(13.dp))
                Text(
                    "${msg.senderName}: ${msg.text}",
                    color = Color(0xFFFDE68A),
                    fontSize = 10.5.sp,
                    lineHeight = 13.5.sp
                )
            }
        }
        MessageKind.GIFT_ALERT -> {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(Color(0xBB7C3AED), Color(0xBBEC4899))))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text("🎁", fontSize = 12.sp)
                Text(
                    "${msg.senderName} ${msg.text}",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        MessageKind.EMOTE -> {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x880D0819))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(msg.senderName, color = BrightGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text(msg.emojiLarge ?: "🔥", fontSize = 22.sp)
            }
        }
        MessageKind.ENTRY_LOG, MessageKind.DICE_ROLL -> {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x802E1065))
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(
                    "${msg.senderName} ${msg.text}",
                    color = SoftLavender,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        MessageKind.CHAT -> {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x88000000))
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (msg.vipLevel > 0) {
                    Text(
                        "V${msg.vipLevel}",
                        color = PitchBlack,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(GoldShimmerBrush)
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
                Text(
                    "${msg.senderName}:",
                    color = SoftLavender,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(msg.text, color = Color.White, fontSize = 11.sp)
            }
        }
    }
}
