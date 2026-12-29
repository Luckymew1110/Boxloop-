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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.BoxloopCatalog
import com.example.ui.components.AnimatedAvatar
import com.example.ui.components.GlassCard
import com.example.ui.components.RoomLevelCrest
import com.example.ui.components.VipBadge
import com.example.ui.theme.*
import com.example.viewmodel.BoxloopUiState
import com.example.viewmodel.BoxloopViewModel

@Composable
fun ProfileScreen(
    state: BoxloopUiState,
    onUploadAvatar: () -> Unit,
    onUploadCover: () -> Unit,
    onSaveProfile: (String, String, String?) -> Unit,
    onOpenFamily: () -> Unit,
    onOpenGiftDrawer: () -> Unit,
    onToggleEquip: (String) -> Unit,
    onSignOut: () -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val user = state.user
    val clipboard = LocalClipboardManager.current
    var showSettings by remember { mutableStateOf(false) }
    var activeQuickSheet by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(PitchBlack),
        contentPadding = PaddingValues(bottom = 108.dp)
    ) {
        // Full-bleed customizable Cover Banner + Overlapping Avatar DP
        item {
            Box(modifier = Modifier.fillMaxWidth().height(234.dp)) {
                // Cover Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(184.dp)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF4C1D95), Color(0xFF7C3AED), Color(0xFF0E081B))
                            )
                        )
                ) {
                    if (!user.customCoverUri.isNullOrBlank()) {
                        AsyncImage(
                            model = user.customCoverUri,
                            contentDescription = "Profile cover banner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    // Dark bottom fade for clean contrast
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(listOf(Color(0x44000000), Color(0xBB000000)))
                            )
                    )
                    // Settings Gear & Cover Camera button
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 8.dp, end = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = onUploadCover,
                            modifier = Modifier.testTag("profile_upload_cover")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xAA000000))
                                    .border(1.dp, GlassBorderSubtle, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.PhotoCamera, "Change cover", tint = Color.White, modifier = Modifier.size(17.dp))
                            }
                        }
                        IconButton(
                            onClick = { showSettings = true },
                            modifier = Modifier.testTag("profile_settings_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xAA000000))
                                    .border(1.dp, GlassBorderSubtle, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Settings, "Profile settings", tint = BrightGold, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                // Overlapping DP Avatar with Camera Icon
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 18.dp)
                ) {
                    AnimatedAvatar(
                        name = user.name,
                        colorStart = user.avatarColorStart,
                        colorEnd = user.avatarColorEnd,
                        size = 92.dp,
                        customUri = user.customAvatarUri,
                        hasAnimatedFrame = true,
                        goldFrame = true
                    )
                    IconButton(
                        onClick = onUploadAvatar,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 6.dp, y = 6.dp)
                            .testTag("profile_upload_avatar")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(ElectricPurple)
                                .border(2.dp, PitchBlack, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.CameraAlt, "Change profile photo", tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                    }
                }

                // Self-Gift / Boost Charm Pill aligned bottom right
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = 10.dp)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .background(GoldShimmerBrush)
                        .clickable(onClick = onOpenGiftDrawer)
                        .testTag("profile_boost_charm_button")
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Boost Charm ✨", color = PitchBlack, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        // Identity Info Section
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = user.name,
                        color = TextPrimary,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 23.sp
                    )
                    VipBadge(level = user.vipLevel)
                    if (state.isGuestMode) {
                        InfoPill("Guest · Local", NeonViolet.copy(alpha = 0.25f), SoftLavender)
                    }
                }
                // @handle with copy button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            clipboard.setText(AnnotatedString(user.handle))
                            onToast("Copied ${user.handle}")
                        }
                        .testTag("profile_copy_handle")
                ) {
                    Text(user.handle, color = SoftLavender, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Icon(Icons.Filled.ContentCopy, "Copy handle", tint = TextMuted, modifier = Modifier.size(13.dp))
                }

                // Badges Row: Age/Gender/Country, Charm/Win level, Family
                LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    if (user.gender.isNotBlank() || user.age > 0) {
                        item {
                            val label = listOfNotNull(
                                user.flagEmoji.takeIf { it.isNotBlank() },
                                user.gender.takeIf { it.isNotBlank() },
                                user.age.takeIf { it > 0 }?.let { "· $it" }
                            ).joinToString(" ")
                            InfoPill(label, GlassSurfaceElevated, TextPrimary)
                        }
                    }
                    item {
                        InfoPill("✨ Charm LV.${user.charmLevel}", ElectricPurple.copy(alpha = 0.28f), SoftLavender)
                    }
                    item {
                        InfoPill("🏆 Win LV.${user.winLevel}", RoyalGold.copy(alpha = 0.2f), BrightGold)
                    }
                    if (user.familyName.isNotBlank()) {
                        item {
                            InfoPill("🛡️ ${user.familyName}", CpRose.copy(alpha = 0.22f), Color(0xFFF9A8D4))
                        }
                    }
                }

                if (user.bio.isNotBlank()) {
                    Text(user.bio, color = TextSecondary, fontSize = 12.5.sp, lineHeight = 18.sp)
                }

                // Stats strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    ProfileStat("Followers", "${user.followers}", Modifier.weight(1f))
                    ProfileStat("Following", "${user.following}", Modifier.weight(1f))
                    ProfileStat("Charm", BoxloopViewModel.formatCompact(user.charmPoints), Modifier.weight(1f))
                    ProfileStat("Coins", BoxloopViewModel.formatCompact(user.coins), Modifier.weight(1f))
                }
            }
        }

        // Achievement Badges Row
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Achievements", color = TextPrimary, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(BoxloopCatalog.achievements, key = { it.id }) { badge ->
                        Column(
                            modifier = Modifier
                                .width(92.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Brush.verticalGradient(listOf(badge.colorStart.copy(alpha = 0.25f), GlassSurface)))
                                .border(1.dp, badge.colorStart.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                                .padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(badge.emoji, fontSize = 24.sp)
                            Text(
                                badge.title,
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 4-Item Quick Menu Card: CP Life, Avatar, My Items, Creator
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(22.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ProfileQuickMenuItem("CP Life", Icons.Filled.Favorite, CpRose) { activeQuickSheet = "CP Life" }
                    ProfileQuickMenuItem("Avatar", Icons.Filled.FaceRetouchingNatural, CyanFrost) { onUploadAvatar() }
                    ProfileQuickMenuItem("My Items", Icons.Filled.Inventory2, BrightGold) { activeQuickSheet = "My Items" }
                    ProfileQuickMenuItem("Creator", Icons.Filled.AutoGraph, NeonViolet) { activeQuickSheet = "Creator" }
                }
            }
        }

        // Family Card
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("profile_family_card"),
                borderColor = GoldBorder,
                onClick = onOpenFamily
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RoomLevelCrest(level = state.family.level, modifier = Modifier.size(width = 44.dp, height = 48.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(state.family.name, color = Color.White, fontFamily = DisplayFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        Text(
                            if (state.family.weeklyRank > 0) {
                                "Rank #${state.family.weeklyRank} Weekly · ${state.family.memberCount}/${state.family.maxMembers} Members"
                            } else {
                                "${state.family.memberCount}/${state.family.maxMembers} Members · Tap to open clan"
                            },
                            color = SoftLavender,
                            fontSize = 11.5.sp
                        )
                    }
                    Icon(Icons.Filled.ChevronRight, "Open family", tint = BrightGold)
                }
            }
        }
    }

    if (showSettings) {
        ProfileSettingsDialog(
            user = user,
            isGuestMode = state.isGuestMode,
            onDismiss = { showSettings = false },
            onSave = { name, bio, avatarUrl ->
                onSaveProfile(name, bio, avatarUrl)
                showSettings = false
            },
            onSignOut = {
                showSettings = false
                onSignOut()
            }
        )
    }

    activeQuickSheet?.let { sheetName ->
        AlertDialog(
            onDismissRequest = { activeQuickSheet = null },
            containerColor = GlassSurfaceElevated,
            title = { Text(sheetName, color = TextPrimary, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold) },
            text = {
                when (sheetName) {
                    "My Items" -> if (state.inventory.isEmpty()) {
                        Text("No items in your bag yet.", color = TextSecondary, fontSize = 13.sp)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            state.inventory.forEach { inv ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(GlassSurface)
                                        .clickable { onToggleEquip(inv.id) }
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(inv.emoji, fontSize = 22.sp)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(inv.name, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                        Text("${inv.type} · ${inv.expiry}", color = TextMuted, fontSize = 10.5.sp)
                                    }
                                    Text(
                                        if (inv.equipped) "Equipped" else "Use",
                                        color = if (inv.equipped) LiveEmerald else BrightGold,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    "CP Life" -> Text(
                        if (!user.cpPartnerName.isNullOrBlank()) {
                            "Bonded with ${user.cpPartnerName}."
                        } else {
                            "No CP partner bonded yet."
                        },
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                    else -> Text(
                        "Creator Hub · ${user.receivedGiftCount} gifts received · Win streak: ${user.winStreak}.",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { activeQuickSheet = null }) { Text("Done", color = BrightGold) }
            }
        )
    }
}

@Composable
private fun InfoPill(text: String, bg: Color, fg: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(0.6.dp, fg.copy(alpha = 0.35f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(text, color = fg, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ProfileStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(GlassSurface)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, color = Color.White, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text(label, color = TextMuted, fontSize = 10.5.sp)
    }
}

@Composable
private fun ProfileQuickMenuItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, label, tint = tint, modifier = Modifier.size(21.dp))
        }
        Text(label, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ProfileSettingsDialog(
    user: com.example.model.UserProfile,
    isGuestMode: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String?) -> Unit,
    onSignOut: () -> Unit
) {
    var name by remember { mutableStateOf(user.name) }
    var bio by remember { mutableStateOf(user.bio) }
    var avatarUrl by remember {
        mutableStateOf(user.customAvatarUri?.takeIf { it.startsWith("http", ignoreCase = true) } ?: "")
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GlassSurfaceElevated,
        title = { Text("Profile & Stats Settings", color = TextPrimary, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(GlassSurface)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Received Gifts", color = TextMuted, fontSize = 10.sp)
                        Text("${user.receivedGiftCount}", color = BrightGold, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Win Points / Streak", color = TextMuted, fontSize = 10.sp)
                        Text("${BoxloopViewModel.formatCompact(user.winPoints)} · ${user.winStreak}W", color = LiveEmerald, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("Bio") },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = avatarUrl,
                    onValueChange = { avatarUrl = it },
                    label = { Text("Avatar Image URL (optional)") },
                    placeholder = { Text("https://...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_avatar_url_input")
                )
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_sign_out_button")
                ) {
                    Icon(Icons.Filled.Logout, null, tint = DangerRed, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (isGuestMode) "Exit Guest / Sign In" else "Sign Out",
                        color = DangerRed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanedUrl = avatarUrl.trim().takeIf { it.startsWith("http", ignoreCase = true) }
                    onSave(name, bio, cleanedUrl)
                },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = TextSecondary) }
        }
    )
}
