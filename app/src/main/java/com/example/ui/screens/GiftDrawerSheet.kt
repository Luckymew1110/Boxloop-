package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GiftItem
import com.example.model.GiftTab
import com.example.ui.components.CoinPill
import com.example.ui.theme.*
import com.example.viewmodel.BoxloopUiState
import com.example.viewmodel.BoxloopViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GiftDrawerSheet(
    state: BoxloopUiState,
    onDismiss: () -> Unit,
    onSendGift: (GiftItem, Int, String) -> Unit
) {
    var selectedTab by remember { mutableStateOf(GiftTab.GIFT) }
    var selectedQty by remember { mutableStateOf(1) }
    val recipients = remember(state.activeRoom, state.user) {
        val micUsers = state.activeRoom?.seats
            ?.mapNotNull { it.occupant?.name }
            ?.distinct()
            ?: listOf("Ankit", "Richard", "Meera Sky")
        listOf("You") + micUsers
    }
    var selectedRecipient by remember(state.giftPresetRecipient) {
        mutableStateOf(
            if (recipients.contains(state.giftPresetRecipient)) state.giftPresetRecipient else "You"
        )
    }

    val filteredGifts = remember(state.gifts, selectedTab) {
        state.gifts.filter { it.category == selectedTab }
    }
    var selectedGift by remember(selectedTab, filteredGifts) {
        mutableStateOf(filteredGifts.firstOrNull { it.name == "Frost Potion" } ?: filteredGifts.firstOrNull())
    }
    val quantities = listOf(1, 10, 99, 520)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0E081B),
        scrimColor = Color(0xAA000000),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header + Coins + Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Send Gift",
                    color = Color.White,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CoinPill(coins = state.user.coins)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, "Close Gift Drawer", tint = TextSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Recipient Selector (including "You" Self-Gifting!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("To:", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    items(recipients) { name ->
                        val active = name == selectedRecipient
                        val isSelf = name == "You"
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (active) (if (isSelf) GoldShimmerBrush else PurplePrimaryBrush)
                                    else Brush.linearGradient(listOf(GlassSurface, GlassSurface))
                                )
                                .border(
                                    1.dp,
                                    if (active) Color.Transparent else GlassBorderSubtle,
                                    RoundedCornerShape(50)
                                )
                                .clickable { selectedRecipient = name }
                                .testTag("gift_recipient_${name.lowercase().replace(" ", "_")}")
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (active) {
                                Icon(
                                    Icons.Filled.Check,
                                    null,
                                    tint = if (isSelf) PitchBlack else Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            Text(
                                text = if (isSelf) "You (Self-Gift)" else name,
                                color = if (active) (if (isSelf) PitchBlack else Color.White) else TextSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Tabs: Gift, Market, Meme, Package
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(GlassSurface)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                GiftTab.entries.forEach { tab ->
                    val active = tab == selectedTab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) ElectricPurple else Color.Transparent)
                            .clickable { selectedTab = tab }
                            .testTag("gift_tab_${tab.name.lowercase()}")
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.label,
                            color = if (active) Color.White else TextMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Gift Grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredGifts, key = { it.id }) { gift ->
                    val isSelected = selectedGift?.id == gift.id
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (isSelected) Brush.verticalGradient(
                                    listOf(gift.accentStart.copy(alpha = 0.4f), Color(0xFF1C1330))
                                ) else Brush.verticalGradient(listOf(GlassSurface, Color(0xFF0A0614)))
                            )
                            .border(
                                width = if (isSelected) 1.5.dp else 0.8.dp,
                                color = if (isSelected) RoyalGold else GlassBorderSubtle,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { selectedGift = gift }
                            .testTag("gift_item_${gift.id}")
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            gift.badge?.let { badge ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (gift.isLuxury) RoyalGold else ElectricPurple)
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = badge,
                                        color = if (gift.isLuxury) PitchBlack else Color.White,
                                        fontSize = 7.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            } ?: Spacer(Modifier.height(10.dp))
                            Spacer(Modifier.height(2.dp))
                            Text(gift.emoji, fontSize = 26.sp)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = gift.name,
                                color = TextPrimary,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = if (gift.category == GiftTab.PACKAGE) "Owned ×${gift.ownedCount}"
                                else BoxloopViewModel.formatComma(gift.price),
                                color = if (gift.isLuxury) BrightGold else SoftLavender,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Charm Boost hint + Quantity + Send button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(GlassSurface)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    quantities.forEach { q ->
                        val active = q == selectedQty
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (active) NeonViolet else Color.Transparent)
                                .clickable { selectedQty = q }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                "×$q",
                                color = if (active) Color.White else TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        selectedGift?.let { gift ->
                            onSendGift(gift, selectedQty, selectedRecipient)
                        }
                    },
                    enabled = selectedGift != null,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    contentPadding = PaddingValues(0.dp),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.testTag("gift_send_button")
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(PurpleGoldBrush)
                            .padding(horizontal = 24.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Send",
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
            selectedGift?.let { g ->
                val boost = g.charmBoost * selectedQty
                Text(
                    text = if (selectedRecipient == "You") {
                        "Self-gift boost: +${BoxloopViewModel.formatComma(boost)} Charm & +${BoxloopViewModel.formatCompact(boost / 4)} Win XP"
                    } else {
                        "Sends to $selectedRecipient · Total: ${BoxloopViewModel.formatComma(g.price * selectedQty)} coins"
                    },
                    color = SoftLavender,
                    fontSize = 10.5.sp,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }
    }
}
