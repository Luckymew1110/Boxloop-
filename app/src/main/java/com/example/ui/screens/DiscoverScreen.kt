package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BoxloopCatalog
import com.example.model.ArcadeGame
import com.example.model.DiscoverSection
import com.example.model.DonationMode
import com.example.model.FamilyTab
import com.example.model.RankCategory
import com.example.model.RankTimeFilter
import com.example.ui.components.GlassCard
import com.example.ui.theme.*
import com.example.viewmodel.BoxloopUiState

@Composable
fun DiscoverScreen(
    state: BoxloopUiState,
    onSelectSection: (DiscoverSection) -> Unit,
    onSelectRankCategory: (RankCategory) -> Unit,
    onSelectRankTime: (RankTimeFilter) -> Unit,
    onGetGifts: () -> Unit,
    onSelectFamilyTab: (FamilyTab) -> Unit,
    onSelectDonationMode: (DonationMode) -> Unit,
    onDonate: () -> Unit,
    onClaimMilestone: (String) -> Unit,
    onClaimTask: (String) -> Unit,
    onSpinGacha: () -> Unit,
    onDismissGacha: () -> Unit,
    onUpdateMotto: (String) -> Unit,
    onOpenRoom: (String) -> Unit,
    onOpenRoomsLobby: () -> Unit,
    onOpenArcadeGame: (ArcadeGame) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1A0A33), PitchBlack, PitchBlack)))
    ) {
        // Segmented Header Switcher: Ranking / Family / Events
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Discover",
                color = TextPrimary,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(GlassSurface)
                    .border(1.dp, GlassBorderSubtle, RoundedCornerShape(16.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                DiscoverSection.entries.forEach { sec ->
                    val active = sec == state.discoverSection
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) PurplePrimaryBrush else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent)))
                            .clickable { onSelectSection(sec) }
                            .testTag("discover_tab_${sec.name.lowercase()}")
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = sec.label,
                            color = if (active) Color.White else TextSecondary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        when (state.discoverSection) {
            DiscoverSection.RANKING -> RankingScreen(
                state = state,
                showBackButton = false,
                onSelectCategory = onSelectRankCategory,
                onSelectTime = onSelectRankTime,
                onGetGifts = onGetGifts,
                modifier = Modifier.weight(1f)
            )
            DiscoverSection.FAMILY -> FamilyDashboardScreen(
                state = state,
                showBackButton = false,
                onSelectTab = onSelectFamilyTab,
                onSelectDonationMode = onSelectDonationMode,
                onDonate = onDonate,
                onClaimMilestone = onClaimMilestone,
                onClaimTask = onClaimTask,
                onSpinGacha = onSpinGacha,
                onDismissGacha = onDismissGacha,
                onUpdateMotto = onUpdateMotto,
                modifier = Modifier.weight(1f)
            )
            DiscoverSection.EVENTS -> EventsFeedList(
                onOpenRoomsLobby = onOpenRoomsLobby,
                onOpenArcadeGame = onOpenArcadeGame,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun EventsFeedList(
    onOpenRoomsLobby: () -> Unit,
    onOpenArcadeGame: (ArcadeGame) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = GoldBorder,
                onClick = onOpenRoomsLobby
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("LIVE EVENTS", color = CpRose, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                    Text("No live events yet", color = Color.White, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("Create a voice room to host an event or play Arcade games below.", color = TextSecondary, fontSize = 12.sp)
                }
            }
        }
        items(BoxloopCatalog.arcadeGames, key = { it.id }) { game ->
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = GlassBorderSubtle,
                onClick = { onOpenArcadeGame(game) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(game.emoji, fontSize = 30.sp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${game.title} Tournament", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("${game.playersOnline} · Win treasury rewards", color = TextSecondary, fontSize = 11.5.sp)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(PurplePrimaryBrush)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Play", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(90.dp)) }
    }
}
