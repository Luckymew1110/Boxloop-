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
import com.example.model.DonationMode
import com.example.model.FamilyTab
import com.example.ui.components.AnimatedAvatar
import com.example.ui.components.GlassCard
import com.example.ui.components.RoomLevelCrest
import com.example.ui.components.VipBadge
import com.example.ui.theme.*
import com.example.viewmodel.BoxloopUiState
import com.example.viewmodel.BoxloopViewModel

@Composable
fun FamilyDashboardScreen(
    state: BoxloopUiState,
    showBackButton: Boolean = false,
    onBack: (() -> Unit)? = null,
    onSelectTab: (FamilyTab) -> Unit,
    onSelectDonationMode: (DonationMode) -> Unit,
    onDonate: () -> Unit,
    onClaimMilestone: (String) -> Unit,
    onClaimTask: (String) -> Unit,
    onSpinGacha: () -> Unit,
    onDismissGacha: () -> Unit,
    onUpdateMotto: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val fam = state.family
    var mottoDraft by remember(fam.motto) { mutableStateOf(fam.motto) }
    val activenessRatio = (fam.activeness.toFloat() / fam.activenessTarget.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1A0A33), PitchBlack, PitchBlack))),
        contentPadding = PaddingValues(
            top = if (showBackButton) 8.dp else 4.dp,
            bottom = 108.dp,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (showBackButton) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onBack?.invoke() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
                    }
                    Text(
                        "Family / Clan",
                        color = TextPrimary,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                }
            }
        }

        // Clan Hero Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF3B0764), Color(0xFF581C87), Color(0xFF140824))))
                    .border(1.dp, GoldBorder, RoundedCornerShape(24.dp))
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RoomLevelCrest(level = fam.level, modifier = Modifier.size(width = 52.dp, height = 56.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = fam.name,
                                    color = Color.White,
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 19.sp
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(GoldShimmerBrush)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        if (fam.weeklyRank > 0) "RANK #${fam.weeklyRank}" else "UNRANKED",
                                        color = PitchBlack,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                            Text(
                                text = "Members ${fam.memberCount}/${fam.maxMembers} · [${fam.tag}]",
                                color = SoftLavender,
                                fontSize = 11.5.sp
                            )
                        }
                    }

                    // Activeness bar + Donate button
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Activeness ${BoxloopViewModel.formatCompact(fam.activeness)} / ${BoxloopViewModel.formatCompact(fam.activenessTarget)}",
                                color = BrightGold,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .background(GoldShimmerBrush)
                                    .clickable(onClick = onDonate)
                                    .testTag("family_donate_button")
                                    .padding(horizontal = 12.dp, vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Donate 10K", color = PitchBlack, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0x55000000))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(activenessRatio)
                                    .clip(RoundedCornerShape(50))
                                    .background(PurpleGoldBrush)
                            )
                        }
                    }

                    // Treasury & Gacha Strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0x66000000))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.AccountBalance, null, tint = BrightGold, modifier = Modifier.size(16.dp))
                            Column {
                                Text("Treasury", color = TextMuted, fontSize = 9.5.sp)
                                Text(
                                    BoxloopViewModel.formatCompact(fam.treasuryCoins),
                                    color = Color.White,
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.horizontalGradient(listOf(ElectricPurple, CpRose)))
                                .clickable(onClick = onSpinGacha)
                                .testTag("family_gacha_button")
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Gacha Spin", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                                Text("${fam.gachaCards} cards left", color = BrightGold, fontSize = 9.5.sp)
                            }
                            Icon(Icons.Filled.Casino, null, tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }

        // Tabs: Profile, Tasks, Members, News, Manage
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(FamilyTab.entries) { tab ->
                    val active = tab == state.selectedFamilyTab
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .background(if (active) ElectricPurple else GlassSurface)
                            .border(1.dp, if (active) NeonViolet else GlassBorderSubtle, RoundedCornerShape(50))
                            .clickable { onSelectTab(tab) }
                            .testTag("family_tab_${tab.name.lowercase()}")
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.label,
                            color = if (active) Color.White else TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        when (state.selectedFamilyTab) {
            FamilyTab.PROFILE -> {
                item {
                    Text(
                        "Weekly Milestone Chests",
                        color = TextPrimary,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(fam.milestones, key = { it.id }) { ms ->
                            val unlocked = fam.activeness >= ms.targetPoints
                            GlassCard(
                                modifier = Modifier.width(104.dp),
                                shape = RoundedCornerShape(18.dp),
                                borderColor = if (unlocked && !ms.isClaimed) RoyalGold else GlassBorderSubtle,
                                onClick = { if (unlocked && !ms.isClaimed) onClaimMilestone(ms.id) }
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(if (ms.isClaimed) "✅" else if (unlocked) "🎁" else "🔒", fontSize = 24.sp)
                                    Text(ms.targetLabel, color = BrightGold, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(ms.rewardText, color = TextSecondary, fontSize = 9.5.sp, maxLines = 1)
                                    Text(
                                        text = when {
                                            ms.isClaimed -> "Claimed"
                                            unlocked -> "Claim!"
                                            else -> "Locked"
                                        },
                                        color = if (unlocked && !ms.isClaimed) LiveEmerald else TextMuted,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Clan Motto", color = SoftLavender, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(fam.motto, color = TextPrimary, fontSize = 13.5.sp)
                        }
                    }
                }
            }

            FamilyTab.TASKS -> {
                if (fam.tasks.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = GlassBorderSubtle) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("No active tasks yet", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                                Text("Check back once clan quests go live.", color = TextSecondary, fontSize = 11.5.sp)
                            }
                        }
                    }
                } else {
                items(fam.tasks, key = { it.id }) { task ->
                    val ready = task.progress >= task.target && !task.isClaimed
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = if (ready) RoyalGold else GlassBorderSubtle
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(task.title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                Text(task.subtitle, color = TextSecondary, fontSize = 11.sp)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    LinearProgressIndicator(
                                        progress = { (task.progress.toFloat() / task.target.toFloat()).coerceIn(0f, 1f) },
                                        color = if (ready) RoyalGold else NeonViolet,
                                        trackColor = Color(0x33FFFFFF),
                                        modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(50))
                                    )
                                    Text("${task.progress}/${task.target}", color = BrightGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                                Text("Reward: ${task.rewardLabel}", color = SoftLavender, fontSize = 10.5.sp)
                            }
                            Spacer(Modifier.width(10.dp))
                            Button(
                                onClick = { onClaimTask(task.id) },
                                enabled = ready,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (ready) RoyalGold else GlassSurfaceElevated,
                                    contentColor = if (ready) PitchBlack else TextMuted
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("claim_task_${task.id}")
                            ) {
                                Text(
                                    text = if (task.isClaimed) "Done" else if (ready) "Claim" else "Go",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
                }
            }

            FamilyTab.MEMBERS -> {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(GlassSurface)
                            .padding(4.dp)
                    ) {
                        DonationMode.entries.forEach { mode ->
                            val active = mode == state.donationMode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (active) ElectricPurple else Color.Transparent)
                                    .clickable { onSelectDonationMode(mode) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(mode.label, color = if (active) Color.White else TextMuted, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                val sorted = if (state.donationMode == DonationMode.GOLD) {
                    fam.members.sortedByDescending { it.weeklyGold }
                } else {
                    fam.members.sortedByDescending { it.weeklyActivity }
                }
                if (sorted.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = GlassBorderSubtle) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.Groups, null, tint = SoftLavender, modifier = Modifier.size(30.dp))
                                Text("No members yet", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                                Text("Be the first to join and build your clan.", color = TextSecondary, fontSize = 11.5.sp)
                            }
                        }
                    }
                } else {
                items(sorted, key = { it.id }) { m ->
                    val roleColor = when (m.role) {
                        "Leader" -> RoyalGold
                        "Deputy" -> CpRose
                        "Admin" -> CyanFrost
                        else -> TextSecondary
                    }
                    GlassCard(borderColor = GlassBorderSubtle) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(contentAlignment = Alignment.BottomEnd) {
                                AnimatedAvatar(m.name, m.colorStart, m.colorEnd, size = 40.dp)
                                if (m.isOnline) {
                                    Box(Modifier.size(10.dp).clip(CircleShape).background(LiveEmerald).border(1.5.dp, PitchBlack, CircleShape))
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(m.name, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(roleColor.copy(alpha = 0.2f))
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    ) {
                                        Text(m.role, color = roleColor, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                    VipBadge(m.vipLevel)
                                }
                                Text(
                                    text = if (state.donationMode == DonationMode.GOLD)
                                        "Total Gold: ${BoxloopViewModel.formatCompact(m.totalGold)}"
                                    else "Total Act.: ${BoxloopViewModel.formatCompact(m.totalActivity)}",
                                    color = TextMuted,
                                    fontSize = 10.5.sp
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (state.donationMode == DonationMode.GOLD)
                                        BoxloopViewModel.formatCompact(m.weeklyGold)
                                    else BoxloopViewModel.formatCompact(m.weeklyActivity),
                                    color = BrightGold,
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp
                                )
                                Text("This week", color = TextMuted, fontSize = 9.5.sp)
                            }
                        }
                    }
                }
                }
            }

            FamilyTab.NEWS -> {
                if (fam.news.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = GlassBorderSubtle) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.Newspaper, null, tint = SoftLavender, modifier = Modifier.size(30.dp))
                                Text("No clan news yet", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                                Text("Activity and announcements will appear here.", color = TextSecondary, fontSize = 11.5.sp)
                            }
                        }
                    }
                } else {
                items(fam.news, key = { it.id }) { item ->
                    GlassCard(borderColor = GlassBorderSubtle) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(ElectricPurple.copy(alpha = 0.28f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(item.badge, color = BrightGold, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, color = TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                Text(item.timeAgo, color = TextMuted, fontSize = 10.sp)
                            }
                        }
                    }
                }
                }
            }

            FamilyTab.MANAGE -> {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Clan Management", color = TextPrimary, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            OutlinedTextField(
                                value = mottoDraft,
                                onValueChange = { mottoDraft = it },
                                label = { Text("Family Motto") },
                                maxLines = 2,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = { onUpdateMotto(mottoDraft) },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Save Motto")
                            }
                        }
                    }
                }
            }
        }
    }

    state.gachaRewardText?.let { reward ->
        AlertDialog(
            onDismissRequest = onDismissGacha,
            containerColor = GlassSurfaceElevated,
            title = { Text("🎉 Gacha Reward!", color = BrightGold, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold) },
            text = { Text("You won $reward from the Boxloop Vault!", color = TextPrimary, fontSize = 14.sp) },
            confirmButton = {
                Button(onClick = onSpinGacha, colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)) {
                    Text("Spin Again")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissGacha) {
                    Text("Close", color = TextSecondary)
                }
            }
        )
    }
}
