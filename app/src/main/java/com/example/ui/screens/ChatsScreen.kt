package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ChatThread
import com.example.ui.components.AnimatedAvatar
import com.example.ui.components.GlassCard
import com.example.ui.theme.*
import com.example.viewmodel.BoxloopUiState

@Composable
fun ChatsScreen(
    state: BoxloopUiState,
    onOpenChat: (String) -> Unit,
    onCloseChat: () -> Unit,
    onSendMessage: (String, String) -> Unit,
    onAddFriend: (String) -> Unit,
    onOpenRoom: (String) -> Unit,
    onOpenGiftDrawer: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeChat = state.activeChat
    if (activeChat != null) {
        BackHandler(onBack = onCloseChat)
        ChatThreadScreen(
            thread = activeChat,
            onBack = onCloseChat,
            onSend = { onSendMessage(activeChat.id, it) },
            onOpenRoom = onOpenRoom,
            onSendGift = { onOpenGiftDrawer(activeChat.title) },
            modifier = modifier
        )
        return
    }

    var searchVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var groupsOnly by remember { mutableStateOf(false) }
    var showAddFriend by remember { mutableStateOf(false) }

    val filteredChats = remember(state.chats, searchQuery, groupsOnly) {
        state.chats.filter { t ->
            val matchQ = searchQuery.isBlank() ||
                t.title.contains(searchQuery, ignoreCase = true) ||
                t.lastMessage.contains(searchQuery, ignoreCase = true)
            val matchG = !groupsOnly || t.isGroup
            matchQ && matchG
        }.sortedByDescending { it.isPinnedFamily }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF140826), PitchBlack, PitchBlack)))
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 12.dp, bottom = 104.dp, start = 16.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header + Top Icons (Add Friend, Search, Groups)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Chats",
                            color = TextPrimary,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp
                        )
                        Text(
                            text = "${state.totalUnreadChats} unread messages",
                            color = TextSecondary,
                            fontSize = 11.5.sp
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { showAddFriend = true },
                            modifier = Modifier.testTag("chats_add_friend")
                        ) {
                            Icon(Icons.Filled.PersonAdd, "Add Friend", tint = SoftLavender, modifier = Modifier.size(20.dp))
                        }
                        IconButton(
                            onClick = { searchVisible = !searchVisible },
                            modifier = Modifier.testTag("chats_search_toggle")
                        ) {
                            Icon(Icons.Filled.Search, "Search Chats", tint = if (searchVisible) BrightGold else SoftLavender, modifier = Modifier.size(20.dp))
                        }
                        IconButton(
                            onClick = { groupsOnly = !groupsOnly },
                            modifier = Modifier.testTag("chats_groups_toggle")
                        ) {
                            Icon(Icons.Filled.Groups, "Groups Only", tint = if (groupsOnly) BrightGold else SoftLavender, modifier = Modifier.size(21.dp))
                        }
                    }
                }
            }

            if (searchVisible) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search friends or groups...", color = TextMuted, fontSize = 13.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (filteredChats.isEmpty()) {
                item {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                        borderColor = GlassBorderSubtle
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.ChatBubbleOutline, null, tint = SoftLavender, modifier = Modifier.size(34.dp))
                            Text(
                                if (state.chats.isEmpty()) "No conversations yet" else "No matching chats",
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                if (state.chats.isEmpty()) "Tap the + icon above to start chatting." else "Try another search term.",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            } else {
                items(filteredChats, key = { it.id }) { thread ->
                    ChatInboxRow(
                        thread = thread,
                        onClick = { onOpenChat(thread.id) },
                        onJoinRoom = { thread.liveRoomId?.let(onOpenRoom) }
                    )
                }
            }
        }
    }

    if (showAddFriend) {
        var friendName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddFriend = false },
            containerColor = GlassSurfaceElevated,
            title = { Text("Add Friend", color = TextPrimary, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = friendName,
                    onValueChange = { friendName = it },
                    label = { Text("Username or @handle") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = friendName.trim()
                        if (trimmed.isNotEmpty()) {
                            onAddFriend(trimmed)
                            showAddFriend = false
                        }
                    },
                    enabled = friendName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)
                ) {
                    Text("Start Chat")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddFriend = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}

@Composable
private fun ChatInboxRow(
    thread: ChatThread,
    onClick: () -> Unit,
    onJoinRoom: () -> Unit
) {
    GlassCard(
        shape = RoundedCornerShape(20.dp),
        borderColor = if (thread.isPinnedFamily) GoldBorder else GlassBorderSubtle,
        onClick = onClick,
        modifier = Modifier.testTag("chat_thread_${thread.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                AnimatedAvatar(
                    name = thread.title,
                    colorStart = thread.colorStart,
                    colorEnd = thread.colorEnd,
                    size = 48.dp,
                    hasAnimatedFrame = thread.isPinnedFamily,
                    goldFrame = thread.isPinnedFamily
                )
                if (thread.liveRoomId != null) {
                    Box(
                        modifier = Modifier
                            .size(13.dp)
                            .clip(CircleShape)
                            .background(LiveEmerald)
                            .border(2.dp, PitchBlack, CircleShape)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (thread.isPinnedFamily) {
                            Icon(Icons.Filled.PushPin, null, tint = BrightGold, modifier = Modifier.size(12.dp))
                        }
                        Text(
                            text = thread.title,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(thread.timestamp, color = TextMuted, fontSize = 10.5.sp)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = thread.lastMessage,
                        color = if (thread.hasGiftLog) BrightGold else TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (thread.unreadCount > 0) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(19.dp)
                                .clip(CircleShape)
                                .background(CpRose),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("${thread.unreadCount}", color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                // Live clickable "In Voice Room" status pill + Room invite tag
                if (thread.liveRoomId != null || thread.roomInviteTag != null) {
                    Spacer(Modifier.height(2.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        thread.liveRoomId?.let {
                            Row(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .background(LiveEmerald.copy(alpha = 0.16f))
                                    .border(0.8.dp, LiveEmerald.copy(alpha = 0.55f), RoundedCornerShape(50))
                                    .clickable(onClick = onJoinRoom)
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.GraphicEq, null, tint = LiveEmerald, modifier = Modifier.size(11.dp))
                                Text("In Voice Room", color = LiveEmerald, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        thread.roomInviteTag?.let { tag ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(ElectricPurple.copy(alpha = 0.25f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(tag, color = SoftLavender, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatThreadScreen(
    thread: ChatThread,
    onBack: () -> Unit,
    onSend: (String) -> Unit,
    onOpenRoom: (String) -> Unit,
    onSendGift: () -> Unit,
    modifier: Modifier = Modifier
) {
    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    LaunchedEffect(thread.messages.size) {
        if (thread.messages.isNotEmpty()) listState.animateScrollToItem(thread.messages.size - 1)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PitchBlack)
            .imePadding()
    ) {
        // Thread Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(GlassSurface)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
            }
            AnimatedAvatar(thread.title, thread.colorStart, thread.colorEnd, size = 36.dp)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(thread.title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
                thread.liveRoomTitle?.let {
                    Text(
                        "Live in $it",
                        color = LiveEmerald,
                        fontSize = 11.sp,
                        modifier = Modifier.clickable { thread.liveRoomId?.let(onOpenRoom) }
                    )
                }
            }
            IconButton(onClick = onSendGift) {
                Icon(Icons.Filled.CardGiftcard, "Send Gift", tint = BrightGold)
            }
        }

        // Messages
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (thread.messages.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "No messages yet — say hi!",
                            color = TextMuted,
                            fontSize = 12.5.sp
                        )
                    }
                }
            } else {
                items(thread.messages, key = { it.id }) { m ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (m.isMe) Alignment.End else Alignment.Start
                ) {
                    if (!m.isMe && thread.isGroup) {
                        Text(m.senderName, color = SoftLavender, fontSize = 10.sp, modifier = Modifier.padding(start = 4.dp, bottom = 2.dp))
                    }
                    Box(
                        modifier = Modifier
                            .widthIn(max = 270.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                when {
                                    m.isGiftLog -> Brush.horizontalGradient(listOf(ElectricPurple, CpRose))
                                    m.isMe -> PurplePrimaryBrush
                                    else -> Brush.linearGradient(listOf(GlassSurfaceElevated, GlassSurface))
                                }
                            )
                            .border(
                                0.8.dp,
                                if (m.roomInviteId != null) GoldBorder else GlassBorderSubtle,
                                RoundedCornerShape(16.dp)
                            )
                            .clickable(enabled = m.roomInviteId != null) {
                                m.roomInviteId?.let(onOpenRoom)
                            }
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(m.text, color = Color.White, fontSize = 13.sp)
                            m.roomInviteTitle?.let { rt ->
                                Text("Tap to join → $rt", color = BrightGold, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Text(m.timestamp, color = TextMuted, fontSize = 9.sp, modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp))
                }
                }
            }
        }

        // Composer Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .background(GlassSurface)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("Write a message...", color = TextMuted, fontSize = 13.sp) },
                singleLine = true,
                shape = RoundedCornerShape(50),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = PitchBlack,
                    unfocusedContainerColor = PitchBlack,
                    focusedBorderColor = NeonViolet,
                    unfocusedBorderColor = GlassBorderSubtle,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    if (draft.isNotBlank()) {
                        onSend(draft)
                        draft = ""
                    }
                },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(ElectricPurple)
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, "Send", tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }
    }
}
