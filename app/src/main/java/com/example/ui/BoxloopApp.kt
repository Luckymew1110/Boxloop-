package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.DiscoverSection
import com.example.model.FamilyTab
import com.example.model.NavTab
import com.example.ui.components.FloatingBottomNavBar
import com.example.ui.components.GiftEffectOverlay
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.viewmodel.BoxloopViewModel
import kotlinx.coroutines.delay

@Composable
fun BoxloopApp(vm: BoxloopViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()

    // Zero-permission Android Photo Picker launchers (Google Play Policy compliant)
    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { vm.updateUserAvatar(it.toString()) }
    }
    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { vm.updateUserCover(it.toString()) }
    }
    val roomBgPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { vm.updateRoomCustomBg(it.toString()) }
    }

    val imagePickerRequest = remember {
        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
    }

    // Auto-dismiss transient toast pills
    LaunchedEffect(state.toastMessage) {
        if (state.toastMessage != null) {
            delay(2400L)
            vm.clearToast()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PitchBlack)
    ) {
        val activeRoom = state.activeRoom
        when {
            // Full-screen Exact 10-Seat Live Voice Room (No Bottom Nav Bar)
            activeRoom != null -> {
                BackHandler(onBack = vm::leaveRoomScreen)
                LiveRoomScreen(
                    room = activeRoom,
                    state = state,
                    onBack = vm::leaveRoomScreen,
                    onOpenRanking = vm::openRankingStandalone,
                    onOpenGiftDrawer = vm::openGiftDrawer,
                    onToggleSpeaker = vm::toggleSpeaker,
                    onToggleMic = vm::toggleMic,
                    onSeatClaim = vm::toggleSeatClaim,
                    onSeatLock = vm::toggleSeatLock,
                    onSeatKick = vm::kickSeatOccupant,
                    onSendChat = vm::sendRoomChat,
                    onSendEmote = vm::sendRoomEmote,
                    onRollDice = vm::rollDiceInRoom,
                    onToggleMusic = vm::toggleMusicPlayback,
                    onSelectTrack = vm::selectTrack,
                    onSaveSettings = vm::updateRoomSettings,
                    onUploadBg = { roomBgPicker.launch(imagePickerRequest) },
                    onToast = vm::showToast
                )
            }

            // Standalone Ranking Screen (from Home / Room Trophy)
            state.showStandaloneRanking -> {
                BackHandler(onBack = vm::closeStandaloneOverlays)
                RankingScreen(
                    state = state,
                    showBackButton = true,
                    onBack = vm::closeStandaloneOverlays,
                    onSelectCategory = vm::selectRankCategory,
                    onSelectTime = vm::selectRankTime,
                    onGetGifts = { vm.openGiftDrawer("You") },
                    modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)
                )
            }

            // Standalone Family Dashboard (from Home Tasks / Profile Family Card)
            state.showStandaloneFamily -> {
                BackHandler(onBack = vm::closeStandaloneOverlays)
                FamilyDashboardScreen(
                    state = state,
                    showBackButton = true,
                    onBack = vm::closeStandaloneOverlays,
                    onSelectTab = vm::selectFamilyTab,
                    onSelectDonationMode = vm::selectDonationMode,
                    onDonate = { vm.donateToFamily(10_000L) },
                    onClaimMilestone = vm::claimFamilyMilestone,
                    onClaimTask = vm::claimFamilyTask,
                    onSpinGacha = vm::spinFamilyGacha,
                    onDismissGacha = vm::dismissGachaReward,
                    onUpdateMotto = vm::updateFamilyMotto,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)
                )
            }

            // Main 5-Tab Shell
            else -> {
                val contentModifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)

                when (state.selectedTab) {
                    NavTab.HOME -> HomeScreen(
                        state = state,
                        onOpenRoom = vm::openRoom,
                        onOpenRanking = vm::openRankingStandalone,
                        onOpenTasks = {
                            vm.selectFamilyTab(FamilyTab.TASKS)
                            vm.openFamilyStandalone()
                        },
                        onOpenFriends = { vm.selectTab(NavTab.CHAT) },
                        onOpenItems = { vm.selectTab(NavTab.PROFILE) },
                        onOpenProfile = { vm.selectTab(NavTab.PROFILE) },
                        onOpenGiftDrawer = { vm.openGiftDrawer("You") },
                        modifier = contentModifier
                    )

                    NavTab.ROOMS -> RoomsLobbyScreen(
                        state = state,
                        onOpenRoom = vm::openRoom,
                        onCreateRoom = vm::createRoom,
                        modifier = contentModifier
                    )

                    NavTab.CHAT -> ChatsScreen(
                        state = state,
                        onOpenChat = vm::openChat,
                        onCloseChat = vm::closeChat,
                        onSendMessage = vm::sendDirectMessage,
                        onAddFriend = vm::addFriendChat,
                        onOpenRoom = vm::openRoom,
                        onOpenGiftDrawer = vm::openGiftDrawer,
                        modifier = contentModifier
                    )

                    NavTab.DISCOVER -> DiscoverScreen(
                        state = state,
                        onSelectSection = vm::setDiscoverSection,
                        onSelectRankCategory = vm::selectRankCategory,
                        onSelectRankTime = vm::selectRankTime,
                        onGetGifts = { vm.openGiftDrawer("You") },
                        onSelectFamilyTab = vm::selectFamilyTab,
                        onSelectDonationMode = vm::selectDonationMode,
                        onDonate = { vm.donateToFamily(10_000L) },
                        onClaimMilestone = vm::claimFamilyMilestone,
                        onClaimTask = vm::claimFamilyTask,
                        onSpinGacha = vm::spinFamilyGacha,
                        onDismissGacha = vm::dismissGachaReward,
                        onUpdateMotto = vm::updateFamilyMotto,
                        onOpenRoom = vm::openRoom,
                        modifier = contentModifier
                    )

                    NavTab.PROFILE -> ProfileScreen(
                        state = state,
                        onUploadAvatar = { avatarPicker.launch(imagePickerRequest) },
                        onUploadCover = { coverPicker.launch(imagePickerRequest) },
                        onSaveProfile = vm::updateProfileDetails,
                        onOpenFamily = {
                            vm.setDiscoverSection(DiscoverSection.FAMILY)
                            vm.selectTab(NavTab.DISCOVER)
                        },
                        onOpenGiftDrawer = { vm.openGiftDrawer("You") },
                        onToggleEquip = vm::toggleEquipItem,
                        onToast = vm::showToast,
                        modifier = contentModifier
                    )
                }

                // Persistent Floating 5-Tab Dark-Glass Bottom Nav Bar (hidden inside active DM thread)
                if (state.activeChatId == null) {
                    FloatingBottomNavBar(
                        selectedTab = state.selectedTab,
                        unreadChats = state.totalUnreadChats,
                        onSelect = vm::selectTab,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }

        // Global Gift Drawer Modal Bottom Sheet
        if (state.isGiftDrawerOpen) {
            GiftDrawerSheet(
                state = state,
                onDismiss = vm::closeGiftDrawer,
                onSendGift = vm::sendGift
            )
        }

        // Flashy Full-Screen Gift Celebration Animation Overlay
        GiftEffectOverlay(
            animation = state.activeGiftAnimation,
            onDismiss = vm::dismissGiftAnimation,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle Floating Toast Feedback Pill
        state.toastMessage?.let { msg ->
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = 56.dp, start = 24.dp, end = 24.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xEE1C1330))
                    .border(1.dp, GoldBorder, RoundedCornerShape(50))
                    .padding(horizontal = 16.dp, vertical = 9.dp)
            ) {
                Text(
                    text = msg,
                    color = BrightGold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
