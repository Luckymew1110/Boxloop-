package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FsGameRoomState
import com.example.model.ArcadeGame
import com.example.ui.theme.*
import kotlin.random.Random

@Composable
fun MultiplayerGameDialog(
    game: ArcadeGame,
    gameState: FsGameRoomState?,
    currentUserId: String,
    isGuestMode: Boolean,
    onDismiss: () -> Unit,
    onJoinMatch: () -> Unit,
    onRollTurn: () -> Unit,
    onGameReward: (coinDelta: Long, charmDelta: Long, winDelta: Long, label: String) -> Unit,
    onOpenVoiceRoom: () -> Unit
) {
    val players = gameState?.playerUids.orEmpty()
    val isJoined = isGuestMode || players.contains(currentUserId)
    val statusText = if (isGuestMode) "SOLO / LOCAL" else (gameState?.status ?: "WAITING")

    // Interactive mini-game local state per opened game
    var localScore by remember(game.id) { mutableIntStateOf(0) }
    var lastResult by remember(game.id) { mutableStateOf("Pick an action to earn coins & level XP!") }
    var lastRoll by remember(game.id) { mutableIntStateOf(0) }
    var roundCount by remember(game.id) { mutableIntStateOf(0) }

    // Taal Rush beat target (0 = LEFT, 1 = BEAT, 2 = RIGHT)
    var targetBeat by remember(game.id) { mutableIntStateOf(Random.nextInt(0, 3)) }
    var streak by remember(game.id) { mutableIntStateOf(0) }

    // Space Mafia secret impostor index (0..3)
    var impostorIdx by remember(game.id) { mutableIntStateOf(Random.nextInt(0, 4)) }

    // Chess puzzle correct move index
    val chessPuzzles = remember {
        listOf(
            Triple("Fork King & Rook!", listOf("Knight f7+", "Pawn h3", "Rook a1", "Bishop e2"), 0),
            Triple("Back-Rank Checkmate!", listOf("Queen g4", "Rook d8#", "King h1", "Pawn c3"), 1),
            Triple("Pin the Queen!", listOf("Pawn a4", "Knight d2", "Bishop g5", "King g2"), 2),
            Triple("Protect Your King!", listOf("Pawn f4", "Queen h5", "Rook f1", "Castle O-O"), 3)
        )
    }
    val chessPuzzle = chessPuzzles[roundCount % chessPuzzles.size]

    val gameKey = game.title.lowercase()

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
                                    .background(if (statusText.contains("PLAY") || isGuestMode) LiveEmerald else BrightGold)
                            )
                            Text(
                                text = "$statusText · Coins & XP",
                                color = if (statusText.contains("PLAY") || isGuestMode) LiveEmerald else BrightGold,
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
                // Score & Status Banner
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
                        Text("Session Score", color = TextMuted, fontSize = 10.sp)
                        Text(
                            text = "$localScore pts · Round ${roundCount + 1}",
                            color = BrightGold,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    if (lastRoll > 0 || (gameState?.lastDiceRoll ?: 0L) > 0L) {
                        val shownRoll = if (lastRoll > 0) lastRoll else (gameState?.lastDiceRoll ?: 0L).toInt()
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(PurpleGoldBrush)
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("🎲 $shownRoll", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                        }
                    }
                }

                // Result Toast Box inside modal
                Text(
                    text = lastResult,
                    color = SoftLavender,
                    fontSize = 11.5.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(GlassSurface)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                )

                // Interactive Controls Tailored to Each Arcade Game
                when {
                    gameKey.contains("carrom") -> {
                        Text("Choose striker shot:", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                Triple("Light", 40, 250L),
                                Triple("Cut Shot", 65, 450L),
                                Triple("Power", 90, 700L)
                            ).forEach { (label, chance, reward) ->
                                MiniGameChoiceButton(
                                    text = label,
                                    highlight = label == "Power",
                                    modifier = Modifier.weight(1f)
                                ) {
                                    roundCount++
                                    val roll = Random.nextInt(1, 101)
                                    val pocketedQueen = roll <= 18
                                    val hit = roll <= chance
                                    if (pocketedQueen) {
                                        localScore += 50
                                        lastResult = "RED QUEEN! +50 pts · +1,500 Coins & +800 Charm"
                                        onGameReward(1_500L, 800L, 1_200L, "Carrom Red Queen! +1,500 Coins")
                                    } else if (hit) {
                                        localScore += 15
                                        lastResult = "Clean $label pocket! +15 pts · +$reward Coins"
                                        onGameReward(reward, reward / 2, 400L, "Carrom pocket! +$reward Coins")
                                    } else {
                                        localScore += 5
                                        lastResult = "Close miss — consolation +100 Coins & +80 XP"
                                        onGameReward(100L, 80L, 100L, "Keep aiming! +100 Coins")
                                    }
                                    if (!isGuestMode) onRollTurn()
                                }
                            }
                        }
                    }

                    gameKey.contains("mafia") -> {
                        val suspects = listOf("Nova", "Pulse", "Vex", "Echo")
                        Text("Find the impostor for +1,200 Coins:", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            suspects.chunked(2).forEachIndexed { rowIdx, pair ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    pair.forEachIndexed { colIdx, name ->
                                        val idx = rowIdx * 2 + colIdx
                                        MiniGameChoiceButton(
                                            text = "Vote $name",
                                            highlight = false,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            roundCount++
                                            if (idx == impostorIdx) {
                                                localScore += 40
                                                lastResult = "GOTCHA! $name was the impostor! +1,200 Coins"
                                                onGameReward(1_200L, 900L, 1_000L, "Impostor caught! +1,200 Coins")
                                            } else {
                                                localScore += 5
                                                lastResult = "$name was innocent! (${suspects[impostorIdx]} escaped) +150 Coins"
                                                onGameReward(150L, 100L, 150L, "Round done! +150 Coins")
                                            }
                                            impostorIdx = Random.nextInt(0, 4)
                                            if (!isGuestMode) onRollTurn()
                                        }
                                    }
                                }
                            }
                        }
                    }

                    gameKey.contains("taal") -> {
                        val labels = listOf("LEFT", "BEAT", "RIGHT")
                        Text(
                            text = "Tap glowing pad: ${labels[targetBeat]} (Streak: $streak)",
                            color = BrightGold,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            labels.forEachIndexed { idx, label ->
                                MiniGameChoiceButton(
                                    text = if (idx == targetBeat) "♪ $label" else label,
                                    highlight = idx == targetBeat,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    roundCount++
                                    if (idx == targetBeat) {
                                        streak++
                                        val reward = (300L + streak * 100L).coerceAtMost(1_500L)
                                        localScore += 10 * streak.coerceAtMost(5)
                                        lastResult = "PERFECT! Combo ×$streak · +$reward Coins"
                                        onGameReward(reward, 350L, 450L, "Taal combo ×$streak! +$reward Coins")
                                    } else {
                                        streak = 0
                                        lastResult = "Missed beat! Streak reset (+80 Coins)"
                                        onGameReward(80L, 50L, 80L, "Keep tapping! +80 Coins")
                                    }
                                    targetBeat = Random.nextInt(0, 3)
                                    if (!isGuestMode) onRollTurn()
                                }
                            }
                        }
                    }

                    gameKey.contains("chess") -> {
                        Text("Puzzle: ${chessPuzzle.first}", color = BrightGold, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            chessPuzzle.second.chunked(2).forEachIndexed { rowIdx, pair ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    pair.forEachIndexed { colIdx, move ->
                                        val idx = rowIdx * 2 + colIdx
                                        MiniGameChoiceButton(
                                            text = move,
                                            highlight = false,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            roundCount++
                                            if (idx == chessPuzzle.third) {
                                                localScore += 35
                                                lastResult = "BRILLIANT! $move won the puzzle! +1,000 Coins"
                                                onGameReward(1_000L, 650L, 1_100L, "Checkmate bonus! +1,000 Coins")
                                            } else {
                                                localScore += 5
                                                lastResult = "Not quite — best move was ${chessPuzzle.second[chessPuzzle.third]} (+120 Coins)"
                                                onGameReward(120L, 80L, 100L, "Nice try! +120 Coins")
                                            }
                                            if (!isGuestMode) onRollTurn()
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        // Ludo (Interactive Dice Race to 30 pts)
                        val goal = 30
                        val progress = (localScore.toFloat() / goal).coerceIn(0f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Race to $goal pts", color = TextSecondary, fontSize = 11.sp)
                                Text("${localScore.coerceAtMost(goal)}/$goal", color = BrightGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                color = BrightGold,
                                trackColor = Color(0x33FFFFFF),
                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50))
                            )
                            Button(
                                onClick = {
                                    roundCount++
                                    val roll = Random.nextInt(1, 7)
                                    lastRoll = roll
                                    val next = localScore + roll
                                    if (next >= goal) {
                                        localScore = 0
                                        lastResult = "Rolled $roll — VICTORY! +2,000 Coins & +1,200 Charm"
                                        onGameReward(2_000L, 1_200L, 1_500L, "Ludo Victory! +2,000 Coins")
                                    } else {
                                        localScore = next
                                        val coins = roll * 100L
                                        lastResult = "Rolled a $roll! +$coins Coins & +${roll * 60} Charm"
                                        onGameReward(coins, roll * 60L, roll * 90L, "Rolled $roll! +$coins Coins")
                                    }
                                    if (!isGuestMode) onRollTurn()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.fillMaxWidth().testTag("game_roll_turn_button")
                            ) {
                                Icon(Icons.Filled.Casino, null, tint = Color.White, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(7.dp))
                                Text("Roll Ludo Dice", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Live Multiplayer Players Strip (shown when synced with Firestore)
                if (!isGuestMode && players.isNotEmpty()) {
                    Text("Live Lobby (${players.size})", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        players.sortedByDescending { gameState?.scores?.get(it) ?: 0L }.take(4).forEach { uid ->
                            val name = gameState?.playerNames?.get(uid) ?: "Player"
                            val score = gameState?.scores?.get(uid) ?: 0L
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(GlassSurface)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Icon(Icons.Filled.SportsEsports, null, tint = BrightGold, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = if (uid == currentUserId) "$name (You)" else name,
                                        color = TextPrimary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Text("$score pts", color = BrightGold, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                if (!isJoined) {
                    OutlinedButton(
                        onClick = onJoinMatch,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth().testTag("game_join_match_button")
                    ) {
                        Text("Join Live Match", color = SoftLavender, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onOpenVoiceRoom, modifier = Modifier.testTag("game_open_room_button")) {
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

@Composable
private fun MiniGameChoiceButton(
    text: String,
    highlight: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .background(if (highlight) ElectricPurple else GlassSurface)
            .border(1.dp, if (highlight) BrightGold else GlassBorderSubtle, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (highlight) Color.White else SoftLavender,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
