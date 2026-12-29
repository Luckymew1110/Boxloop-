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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.BoxloopRepository
import com.example.data.GuestProgressStore
import com.example.model.DiscoverSection
import com.example.model.FamilyTab
import com.example.model.NavTab
import com.example.ui.components.FloatingBottomNavBar
import com.example.ui.components.GiftEffectOverlay
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.viewmodel.BoxloopViewModel
import com.example.voice.NoOpVoiceAudioController
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

private fun safeAuthStateFlow(auth: FirebaseAuth?): Flow<FirebaseUser?> {
    if (auth == null) return flowOf(null)
    return callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
        try {
            auth.addAuthStateListener(listener)
        } catch (_: Exception) {
            trySend(null)
        }
        awaitClose {
            try {
                auth.removeAuthStateListener(listener)
            } catch (_: Exception) {
            }
        }
    }
}

@Composable
fun BoxloopApp() {
    val auth = remember {
        try {
            Firebase.auth
        } catch (_: Exception) {
            null
        }
    }
    val initialUser = remember(auth) {
        try {
            auth?.currentUser
        } catch (_: Exception) {
            null
        }
    }
    val authFlow = remember(auth) { safeAuthStateFlow(auth) }
    val currentUser by authFlow.collectAsStateWithLifecycle(initialValue = initialUser)
    var isGuestMode by remember { mutableStateOf(false) }

    val user = currentUser
    when {
        user != null -> {
            key(user.uid) {
                BoxloopAuthenticatedApp(
                    currentUserId = user.uid,
                    isGuestMode = false,
                    onExitGuest = { isGuestMode = false }
                )
            }
        }

        isGuestMode -> {
            key("guest_local") {
                BoxloopAuthenticatedApp(
                    currentUserId = "guest_local",
                    isGuestMode = true,
                    onExitGuest = { isGuestMode = false }
                )
            }
        }

        else -> {
            BoxloopAuthScreen(
                onAuthSuccess = { isGuestMode = false },
                onContinueAsGuest = { isGuestMode = true }
            )
        }
    }
}

@Composable
private fun BoxloopAuthenticatedApp(
    currentUserId: String,
    isGuestMode: Boolean,
    onExitGuest: () -> Unit
) {
    val vm: BoxloopViewModel = viewModel(
        key = if (isGuestMode) "guest_local" else currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val guestStore = GuestProgressStore(app)
                val repo = if (!isGuestMode) {
                    try {
                        val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                        BoxloopRepository(db)
                    } catch (_: Exception) {
                        null
                    }
                } else {
                    null
                }
                BoxloopViewModel(
                    repository = repo,
                    currentUserId = currentUserId,
                    isGuestMode = isGuestMode || repo == null,
                    guestStore = guestStore,
                    audioController = NoOpVoiceAudioController()
                )
            }
        }
    )
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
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

    val handleSignOut: () -> Unit = {
        scope.launch {
            vm.onSignOutPrepare()
            if (isGuestMode) {
                onExitGuest()
            } else {
                boxloopSignOut(credentialManager = credentialManager, scope = scope)
            }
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
                    onSaveSettings = { title, notice, bgUrl ->
                        vm.updateRoomSettings(title, notice, bgUrl)
                    },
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
                        onOpenRoomsLobby = { vm.selectTab(NavTab.ROOMS) },
                        onOpenRanking = vm::openRankingStandalone,
                        onOpenTasks = {
                            vm.selectFamilyTab(FamilyTab.TASKS)
                            vm.openFamilyStandalone()
                        },
                        onOpenFriends = { vm.selectTab(NavTab.CHAT) },
                        onOpenItems = { vm.selectTab(NavTab.PROFILE) },
                        onOpenProfile = { vm.selectTab(NavTab.PROFILE) },
                        onOpenGiftDrawer = { vm.openGiftDrawer("You") },
                        onOpenArcadeGame = vm::openArcadeGame,
                        onDismissCloudError = vm::clearCloudError,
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
                        onOpenRoomsLobby = { vm.selectTab(NavTab.ROOMS) },
                        onOpenArcadeGame = vm::openArcadeGame,
                        modifier = contentModifier
                    )

                    NavTab.PROFILE -> ProfileScreen(
                        state = state,
                        onUploadAvatar = { avatarPicker.launch(imagePickerRequest) },
                        onUploadCover = { coverPicker.launch(imagePickerRequest) },
                        onSaveProfile = { name, bio, avatarUrl ->
                            vm.updateProfileDetails(name, bio, avatarUrl)
                        },
                        onOpenFamily = {
                            vm.setDiscoverSection(DiscoverSection.FAMILY)
                            vm.selectTab(NavTab.DISCOVER)
                        },
                        onOpenGiftDrawer = { vm.openGiftDrawer("You") },
                        onToggleEquip = vm::toggleEquipItem,
                        onSignOut = handleSignOut,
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

        // Real-time Multiplayer Arcade Game Modal (/games/{gameId})
        state.activeGame?.let { game ->
            MultiplayerGameDialog(
                game = game,
                gameState = state.activeGameState,
                currentUserId = currentUserId,
                isGuestMode = state.isGuestMode,
                onDismiss = vm::closeArcadeGame,
                onJoinMatch = { vm.playArcadeTurn(takeTurn = false) },
                onRollTurn = { vm.playArcadeTurn(takeTurn = true) },
                onGameReward = vm::awardGameReward,
                onOpenVoiceRoom = {
                    val roomId = game.roomId
                    vm.closeArcadeGame()
                    if (roomId.isNotBlank() && state.rooms.any { it.id == roomId }) {
                        vm.openRoom(roomId)
                    } else {
                        vm.selectTab(NavTab.ROOMS)
                    }
                }
            )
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
