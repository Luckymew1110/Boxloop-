package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BoxloopCatalog
import com.example.model.MusicTrack
import com.example.model.VoiceRoom
import com.example.model.VoiceSeat
import com.example.ui.theme.*

@Composable
fun InviteLinkDialog(
    room: VoiceRoom,
    onDismiss: () -> Unit,
    onCopied: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val link = room.inviteUrl
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GlassSurfaceElevated,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Share, null, tint = BrightGold)
                Text("Invite Friends", fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, color = TextPrimary)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Share this link to bring friends straight into ${room.title} (ID: ${room.id}).",
                    color = TextSecondary,
                    fontSize = 12.5.sp
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(PitchBlack)
                        .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = link,
                        color = SoftLavender,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(link))
                            onCopied()
                        },
                        modifier = Modifier.testTag("copy_room_link_icon")
                    ) {
                        Icon(Icons.Filled.ContentCopy, "Copy link", tint = BrightGold, modifier = Modifier.size(18.dp))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    clipboard.setText(AnnotatedString(link))
                    onCopied()
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple),
                modifier = Modifier.testTag("copy_room_link_button")
            ) {
                Text("Copy Link")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = TextSecondary) }
        }
    )
}

@Composable
fun RoomToolsSheetDialog(
    onDismiss: () -> Unit,
    onRoomSettings: () -> Unit,
    onUploadBg: () -> Unit,
    onMusic: () -> Unit,
    onInvite: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GlassSurfaceElevated,
        title = {
            Text("Room Tools", fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, color = TextPrimary)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToolTile("Settings", Icons.Filled.Settings, NeonViolet, Modifier.weight(1f)) {
                        onDismiss(); onRoomSettings()
                    }
                    ToolTile("Upload BG", Icons.Filled.Wallpaper, BrightGold, Modifier.weight(1f)) {
                        onDismiss(); onUploadBg()
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToolTile("Music", Icons.Filled.MusicNote, CyanFrost, Modifier.weight(1f)) {
                        onDismiss(); onMusic()
                    }
                    ToolTile("Invite Link", Icons.Filled.Link, CpRose, Modifier.weight(1f)) {
                        onDismiss(); onInvite()
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = SoftLavender) }
        }
    )
}

@Composable
private fun ToolTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(GlassSurface)
            .border(1.dp, tint.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, label, tint = tint, modifier = Modifier.size(26.dp))
        Text(label, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun RoomSettingsDialog(
    room: VoiceRoom,
    onDismiss: () -> Unit,
    onSave: (String, String, String?) -> Unit,
    onUploadBg: () -> Unit
) {
    var title by remember { mutableStateOf(room.title) }
    var notice by remember { mutableStateOf(room.announcement) }
    var bgUrl by remember {
        mutableStateOf(room.customBgUri?.takeIf { it.startsWith("http", ignoreCase = true) } ?: "")
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GlassSurfaceElevated,
        title = {
            Text("Room Settings", fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, color = TextPrimary)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Room Title") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notice,
                    onValueChange = { notice = it },
                    label = { Text("Welcome Announcement") },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bgUrl,
                    onValueChange = { bgUrl = it },
                    label = { Text("Background Image URL (optional)") },
                    placeholder = { Text("https://...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_bg_url_input")
                )
                OutlinedButton(
                    onClick = { onUploadBg(); onDismiss() },
                    modifier = Modifier.fillMaxWidth().testTag("settings_upload_bg_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.PhotoLibrary, null, tint = BrightGold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Upload Custom Gallery Background", color = BrightGold, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanedUrl = bgUrl.trim().takeIf { it.startsWith("http", ignoreCase = true) }
                    onSave(title, notice, cleanedUrl)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@Composable
fun MusicPickerDialog(
    currentTrack: MusicTrack?,
    isPlaying: Boolean,
    onDismiss: () -> Unit,
    onSelect: (MusicTrack?) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GlassSurfaceElevated,
        title = {
            Text("Room Music Player", fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, color = TextPrimary)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BoxloopCatalog.musicTracks.forEach { track ->
                    val selected = currentTrack?.id == track.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) ElectricPurple.copy(alpha = 0.28f) else GlassSurface)
                            .border(1.dp, if (selected) NeonViolet else GlassBorderSubtle, RoundedCornerShape(12.dp))
                            .clickable { onSelect(track); onDismiss() }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (selected && isPlaying) Icons.Filled.GraphicEq else Icons.Filled.MusicNote,
                            null,
                            tint = if (selected) BrightGold else SoftLavender,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(track.title, color = TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            Text(track.artist, color = TextMuted, fontSize = 10.5.sp)
                        }
                        Text(track.duration, color = TextSecondary, fontSize = 10.5.sp)
                    }
                }
                TextButton(
                    onClick = { onSelect(null); onDismiss() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Stop Music (No song)", color = CpRose, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = SoftLavender) }
        }
    )
}

@Composable
fun EmotePickerDialog(
    onDismiss: () -> Unit,
    onPick: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GlassSurfaceElevated,
        title = {
            Text("Animated Emotes", fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, color = TextPrimary)
        },
        text = {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.height(180.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(BoxloopCatalog.emoteStickers) { emoji ->
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(GlassSurface)
                            .border(1.dp, GlassBorderSubtle, RoundedCornerShape(14.dp))
                            .clickable { onPick(emoji); onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(emoji, fontSize = 26.sp)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = SoftLavender) }
        }
    )
}

@Composable
fun SeatActionDialog(
    seat: VoiceSeat,
    selfName: String,
    onDismiss: () -> Unit,
    onClaimOrLeave: () -> Unit,
    onGiftOccupant: (String) -> Unit,
    onToggleLock: () -> Unit,
    onKick: () -> Unit
) {
    val label = when {
        seat.isSelfSeated -> "Your Seat (${selfName})"
        seat.occupant != null -> seat.occupant.name
        else -> if (seat.index == 1) "Partner / CP Seat" else "Guest Seat #${seat.index}"
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GlassSurfaceElevated,
        title = {
            Text(label, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, color = TextPrimary)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    seat.isSelfSeated -> {
                        SeatMenuBtn("Send Self-Gift", Icons.Filled.CardGiftcard, BrightGold) {
                            onDismiss(); onGiftOccupant("You")
                        }
                        SeatMenuBtn("Step Down from Mic", Icons.Filled.ExitToApp, CpRose) {
                            onDismiss(); onClaimOrLeave()
                        }
                    }
                    seat.occupant != null -> {
                        SeatMenuBtn("Send Gift to ${seat.occupant.name}", Icons.Filled.CardGiftcard, BrightGold) {
                            onDismiss(); onGiftOccupant(seat.occupant.name)
                        }
                        SeatMenuBtn("Move Off Mic", Icons.Filled.PersonRemove, DangerRed) {
                            onDismiss(); onKick()
                        }
                    }
                    else -> {
                        if (!seat.isLocked) {
                            SeatMenuBtn("Take This Mic Seat", Icons.Filled.Mic, LiveEmerald) {
                                onDismiss(); onClaimOrLeave()
                            }
                        }
                        SeatMenuBtn(
                            if (seat.isLocked) "Unlock Seat" else "Lock Seat",
                            if (seat.isLocked) Icons.Filled.LockOpen else Icons.Filled.Lock,
                            SoftLavender
                        ) {
                            onDismiss(); onToggleLock()
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = TextSecondary) }
        }
    )
}

@Composable
private fun SeatMenuBtn(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(GlassSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
        Text(text, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}
