package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FsGameRoomState
import com.example.model.ArcadeGame
import com.example.ui.theme.*

@Composable
fun MultiplayerGameDialog(
    game: ArcadeGame,
    gameState: FsGameRoomState?,
    currentUserId: String,
    onDismiss: () -> Unit,
    onJoinMatch: () -> Unit,
    onRollTurn: () -> Unit,
    onOpenVoiceRoom: () -> Unit
) {
    val players = gameState?.playerUids.orEmpty()
    val isJoined = players.contains(currentUserId)
    val isMyTurn = gameState == null || gameState.turnUid.isEmpty() || gameState.turnUid == currentUserId
    val statusText = gameState?.status ?: "WAITING"
    val turnName = gameState?.let { it.playerNames[it.turnUid] } ?: "You"

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GlassSurfaceElevated,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(game.emoji, fontSize = 24.sp)
                    Column {
                        Text(
                            text = game.title,
                            color = TextPrimary,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (statusText == "PLAYING") LiveEmerald else BrightGold)
                            )
                            Text(
                                text = "$statusText · Live Sync",
                                color = if (statusText == "PLAYING") LiveEmerald else BrightGold,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, "Close game dialog", tint = TextSecondary, modifier = Modifier.size(18.dp))
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Live Turn & Roll Banner
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF1A0D33))
                        .border(1.dp, GoldBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Turn #${gameState?.turnNumber ?: 0}",
                            color = TextMuted,
                            fontSize = 10.sp
                        )
                        Text(
                            text = if (isMyTurn) "Your turn to roll!" else "Waiting on $turnName",
                            color = if (isMyTurn) BrightGold else SoftLavender,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if ((gameState?.lastDiceRoll ?: 0L) > 0L) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(PurpleGoldBrush)
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "🎲 ${gameState?.lastDiceRoll}",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                // Last Action Log
                if (!gameState?.lastAction.isNullOrBlank()) {
                    Text(
                        text = gameState?.lastAction ?: "",
                        color = SoftLavender,
                        fontSize = 11.5.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(GlassSurface)
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }

                // Players & Scores List
                Text(
                    text = "Players (${players.size})",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (players.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(GlassSurface)
                            .padding(14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No active match yet. Tap Join or Start Match to begin!",
                            color = TextMuted,
                            fontSize = 11.5.sp
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        players.sortedByDescending { gameState?.scores?.get(it) ?: 0L }.forEach { uid ->
                            val name = gameState?.playerNames?.get(uid) ?: "Player"
                            val score = gameState?.scores?.get(uid) ?: 0L
                            val activeTurn = gameState?.turnUid == uid
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (activeTurn) ElectricPurple.copy(alpha = 0.25f) else GlassSurface)
                                    .border(
                                        1.dp,
                                        if (activeTurn) BrightGold else GlassBorderSubtle,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        Icons.Filled.SportsEsports,
                                        null,
                                        tint = if (activeTurn) BrightGold else SoftLavender,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (uid == currentUserId) "$name (You)" else name,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "$score pts",
                                    color = BrightGold,
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp
                                )
                            }
                        }
                    }
                }

                // Action Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!isJoined) {
                        OutlinedButton(
                            onClick = onJoinMatch,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("game_join_match_button")
                        ) {
                            Text("Join Match", color = SoftLavender, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Button(
                        onClick = onRollTurn,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("game_roll_turn_button")
                    ) {
                        Icon(Icons.Filled.Casino, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (statusText == "WAITING" || players.isEmpty()) "New Match" else "Roll & Play",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onOpenVoiceRoom,
                modifier = Modifier.testTag("game_open_room_button")
            ) {
                Text("Join Voice Room", color = BrightGold, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = TextSecondary)
            }
        }
    )
}
