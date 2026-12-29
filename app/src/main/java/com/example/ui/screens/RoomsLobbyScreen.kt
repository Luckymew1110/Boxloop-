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
import com.example.model.VoiceRoom
import com.example.ui.components.GlassCard
import com.example.ui.components.RoomAtmosphereBackground
import com.example.ui.components.RoomLevelCrest
import com.example.ui.theme.*
import com.example.viewmodel.BoxloopUiState

@Composable
fun RoomsLobbyScreen(
    state: BoxloopUiState,
    onOpenRoom: (String) -> Unit,
    onCreateRoom: (String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("Online") }
    var selectedGamePill by remember { mutableStateOf("All") }
    var showCreateDialog by remember { mutableStateOf(false) }

    val filterTabs = listOf("Recents", "Online", "Joined", "Games", "Events")
    val gamePills = listOf("All", "Parties", "Carrom", "Ludo", "Draw & Guess")

    val myRoom = state.rooms.firstOrNull { it.isOwnedByMe }

    val filteredRooms = remember(state.rooms, searchQuery, selectedFilter, selectedGamePill) {
        state.rooms.filter { room ->
            val matchesQuery = searchQuery.isBlank() ||
                room.title.contains(searchQuery, ignoreCase = true) ||
                room.hostName.contains(searchQuery, ignoreCase = true) ||
                room.id.contains(searchQuery, ignoreCase = true) ||
                room.tags.any { it.contains(searchQuery, ignoreCase = true) }

            val matchesTab = when (selectedFilter) {
                "Online" -> true
                "Joined" -> room.isJoined
                "Recents" -> room.category == "Recents" || room.isJoined
                "Games" -> room.category == "Games" || room.gameType != "Parties"
                "Events" -> room.category == "Events" || room.isPkActive
                else -> true
            }

            val matchesGame = selectedGamePill == "All" ||
                room.gameType.equals(selectedGamePill, ignoreCase = true) ||
                room.tags.any { it.equals(selectedGamePill, ignoreCase = true) }

            matchesQuery && matchesTab && matchesGame
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF140826), PitchBlack, PitchBlack))
            )
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 12.dp,
                bottom = 104.dp,
                start = 16.dp,
                end = 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header + Create Button
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Voice Rooms",
                            color = TextPrimary,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp
                        )
                        Text(
                            text = "${state.rooms.sumOf { it.onlineCount }} listeners vibing live",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .background(PurplePrimaryBrush)
                            .border(1.dp, SoftLavender.copy(alpha = 0.5f), RoundedCornerShape(50))
                            .clickable { showCreateDialog = true }
                            .testTag("create_room_button")
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.Add, "Create Room", tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("Create", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Search Bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search rooms, ID, or tags...", color = TextMuted, fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Filled.Search, null, tint = SoftLavender, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, "Clear search", tint = TextSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = GlassSurface,
                        unfocusedContainerColor = GlassSurface,
                        focusedBorderColor = NeonViolet,
                        unfocusedBorderColor = GlassBorderSubtle,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rooms_search_input")
                )
            }

            // "Your Room" Quick-Enter Banner or Create Room CTA
            item {
                if (myRoom != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF2E1065), Color(0xFF581C87), Color(0xFF1E1030))
                                )
                            )
                            .border(1.dp, GoldBorder, RoundedCornerShape(20.dp))
                            .clickable { onOpenRoom(myRoom.id) }
                            .testTag("your_room_banner")
                            .padding(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            RoomLevelCrest(level = myRoom.level)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        "YOUR ROOM",
                                        color = BrightGold,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 0.8.sp
                                    )
                                    Text("ID: ${myRoom.id}", color = SoftLavender, fontSize = 10.sp)
                                }
                                Text(
                                    text = myRoom.title,
                                    color = Color.White,
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${myRoom.onlineCount} online · Tap to enter stage",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(GoldShimmerBrush)
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("Enter", color = PitchBlack, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF2E1065), Color(0xFF581C87), Color(0xFF1E1030))
                                )
                            )
                            .border(1.dp, GoldBorder, RoundedCornerShape(20.dp))
                            .clickable { showCreateDialog = true }
                            .testTag("create_room_banner")
                            .padding(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Color(0x44000000))
                                    .border(1.dp, GoldBorder, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Add, null, tint = BrightGold, modifier = Modifier.size(22.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "CREATE YOUR VOICE ROOM",
                                    color = BrightGold,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.8.sp
                                )
                                Text(
                                    text = "Start live at Level 0",
                                    color = Color.White,
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = "All 10 seats open for real users",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(GoldShimmerBrush)
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("Go Live", color = PitchBlack, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }

            // Filter Tabs: Recents, Online, Joined, Games, Events
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filterTabs) { tab ->
                        val active = tab == selectedFilter
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .background(if (active) ElectricPurple else GlassSurface)
                                .border(1.dp, if (active) NeonViolet else GlassBorderSubtle, RoundedCornerShape(50))
                                .clickable { selectedFilter = tab }
                                .padding(horizontal = 15.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tab,
                                color = if (active) Color.White else TextSecondary,
                                fontSize = 12.5.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // Game Pills: All, Parties, Carrom, Ludo, Draw & Guess
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(gamePills) { pill ->
                        val active = pill == selectedGamePill
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) Color(0x33F5C542) else Color.Transparent)
                                .border(
                                    1.dp,
                                    if (active) RoyalGold else GlassBorderSubtle,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { selectedGamePill = pill }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = pill,
                                color = if (active) BrightGold else TextMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            if (filteredRooms.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp)) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                if (state.rooms.isEmpty()) Icons.Filled.MicOff else Icons.Filled.SearchOff,
                                null,
                                tint = SoftLavender,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                if (state.rooms.isEmpty()) "No active voice rooms yet" else "No rooms match your filter",
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                if (state.rooms.isEmpty()) "Be the first to create a room and go live!" else "Try another tag or create your own room!",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            } else {
                items(filteredRooms, key = { it.id }) { room ->
                    RoomLobbyCard(room = room, onClick = { onOpenRoom(room.id) })
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateRoomDialog(
            onDismiss = { showCreateDialog = false },
            onConfirm = { title, category, tag ->
                onCreateRoom(title, category, tag)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun RoomLobbyCard(room: VoiceRoom, onClick: () -> Unit) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("room_list_item_${room.id}"),
        shape = RoundedCornerShape(20.dp),
        borderColor = if (room.isPkActive) GoldBorder else GlassBorderSubtle,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(width = 86.dp, height = 86.dp)
                    .clip(RoundedCornerShape(16.dp))
            ) {
                RoomAtmosphereBackground(
                    style = room.themeStyle,
                    customUri = room.customBgUri,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xCC000000))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text("LV.${room.level}", color = BrightGold, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                }
                if (room.isPkActive) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Brush.horizontalGradient(listOf(CpRose, RoyalGold)))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        Text("PK", color = PitchBlack, fontSize = 9.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = room.title,
                    color = TextPrimary,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "Host: ${room.hostName} · ID ${room.id}",
                    color = TextSecondary,
                    fontSize = 11.5.sp,
                    maxLines = 1
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    room.tags.take(3).forEach { tag ->
                        val tagColor = when {
                            tag.contains("18+") -> CpRose
                            tag.contains("Birthday", ignoreCase = true) -> RoyalGold
                            tag.equals("CP", ignoreCase = true) -> NeonViolet
                            else -> SoftLavender
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(tagColor.copy(alpha = 0.18f))
                                .border(0.5.dp, tagColor.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(tag, color = tagColor, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(LiveEmerald))
                    Text(
                        "${room.onlineCount}",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
                Icon(
                    Icons.Filled.GraphicEq,
                    contentDescription = "Live audio",
                    tint = NeonViolet,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun CreateRoomDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Online") }
    var tag by remember { mutableStateOf("Music") }
    val categories = listOf("Online", "Games", "Events")
    val tags = listOf("Music", "CP", "18+", "Birthday", "Carrom", "Ludo")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GlassSurfaceElevated,
        titleContentColor = TextPrimary,
        title = {
            Text("Create Voice Room", fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Room Title") },
                    placeholder = { Text("Neon Midnight Hangout") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("create_room_title_input")
                )
                Text("Category", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.forEach { cat ->
                        val active = cat == category
                        FilterChip(
                            selected = active,
                            onClick = { category = cat },
                            label = { Text(cat, fontSize = 11.sp) }
                        )
                    }
                }
                Text("Primary Tag", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(tags) { t ->
                        FilterChip(
                            selected = t == tag,
                            onClick = { tag = t },
                            label = { Text(t, fontSize = 11.sp) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, category, tag) },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple),
                modifier = Modifier.testTag("confirm_create_room")
            ) {
                Text("Go Live")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}
