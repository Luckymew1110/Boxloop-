package com.example.viewmodel

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BoxloopRepository
import com.example.data.FsGameRoomState
import com.example.data.FsGiftEvent
import com.example.data.FsRoomMessage
import com.example.data.FsUserProfile
import com.example.data.FsVoiceRoom
import com.example.data.GuestProgressStore
import com.example.data.GuestSavedProgress
import com.example.data.MockData
import com.example.model.*
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.RoyalGold
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.random.Random

data class BoxloopUiState(
    val selectedTab: NavTab = NavTab.HOME,
    val discoverSection: DiscoverSection = DiscoverSection.RANKING,
    val currentUserId: String = "",
    val isGuestMode: Boolean = false,
    val isCloudSyncing: Boolean = false,
    val cloudError: String? = null,
    val user: UserProfile = MockData.currentUser,
    val liveUsers: List<FsUserProfile> = emptyList(),
    val liveRooms: List<FsVoiceRoom> = emptyList(),
    val communityUsers: List<CommunityUser> = MockData.communityUsers,
    val rooms: List<VoiceRoom> = MockData.rooms,
    val activeRoomId: String? = null,
    val roomMessages: Map<String, List<RoomMessage>> = mapOf(
        "ETJ8H" to MockData.initialRoomMessages
    ),
    val gifts: List<GiftItem> = MockData.gifts,
    val tickerIndex: Int = 0,
    val eventSecondsRemaining: Long = 5 * 3600 + 42 * 60 + 18,
    val isSpeakerOn: Boolean = true,
    val isMicMuted: Boolean = false,
    val currentTrack: MusicTrack? = MockData.musicTracks.first(),
    val isMusicPlaying: Boolean = true,
    val vipEntryBanner: String? = "VIP9 Richard entered",
    val activeGiftAnimation: ActiveGiftAnimation? = null,
    val isGiftDrawerOpen: Boolean = false,
    val giftPresetRecipient: String = "You",
    val selectedRankCategory: RankCategory = RankCategory.POPULARITY,
    val selectedRankTime: RankTimeFilter = RankTimeFilter.WEEKLY,
    val selectedFamilyTab: FamilyTab = FamilyTab.PROFILE,
    val donationMode: DonationMode = DonationMode.GOLD,
    val family: FamilyClan = MockData.familyClan,
    val chats: List<ChatThread> = MockData.chatThreads,
    val activeChatId: String? = null,
    val activeGame: ArcadeGame? = null,
    val activeGameState: FsGameRoomState? = null,
    val inventory: List<InventoryItem> = MockData.inventoryItems,
    val showStandaloneRanking: Boolean = false,
    val showStandaloneFamily: Boolean = false,
    val toastMessage: String? = null,
    val gachaRewardText: String? = null,
    val dailyTaskProgress: Float = 0.68f,
    val unreadFriendsCount: Int = 3
) {
    val activeRoom: VoiceRoom?
        get() = rooms.find { it.id == activeRoomId }

    val activeChat: ChatThread?
        get() = chats.find { it.id == activeChatId }

    val totalUnreadChats: Int
        get() = chats.sumOf { it.unreadCount }

    val currentTicker: GlobalTickerItem
        get() = MockData.liveTickerItems[tickerIndex % MockData.liveTickerItems.size]

    val activeRoomMessages: List<RoomMessage>
        get() = activeRoomId?.let { roomMessages[it] } ?: MockData.initialRoomMessages
}

class BoxloopViewModel(
    private val repository: BoxloopRepository?,
    private val currentUserId: String,
    private val isGuestMode: Boolean = false,
    private val guestStore: GuestProgressStore? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        BoxloopUiState(
            currentUserId = currentUserId,
            isGuestMode = isGuestMode,
            isCloudSyncing = !isGuestMode && repository != null
        )
    )
    val uiState: StateFlow<BoxloopUiState> = _uiState.asStateFlow()

    private var profileJob: Job? = null
    private var leaderboardJob: Job? = null
    private var roomsJob: Job? = null
    private var roomMessagesJob: Job? = null
    private var roomGiftsJob: Job? = null
    private var gameStateJob: Job? = null

    private val seenGiftEventIds = mutableSetOf<String>()
    private var hasPrimedGiftEvents = false
    private val localRoomBgCache = mutableMapOf<String, String>()
    private val roomHostIds = mutableMapOf<String, String>()
    private var hasAttemptedDefaultRoom = false

    init {
        if (isGuestMode || repository == null) {
            val saved = guestStore?.load() ?: GuestSavedProgress()
            _uiState.update { s ->
                s.copy(
                    isGuestMode = true,
                    isCloudSyncing = false,
                    user = s.user.copy(
                        id = currentUserId,
                        name = saved.name,
                        handle = "@guest.box",
                        bio = saved.bio,
                        coins = saved.coins,
                        charmPoints = saved.charm,
                        winPoints = saved.winPoints,
                        charmLevel = saved.level.coerceAtLeast(computeLevel(saved.charm, saved.winPoints)),
                        receivedGiftCount = saved.receivedGiftCount,
                        customAvatarUri = saved.avatarUrl,
                        customCoverUri = saved.coverUrl
                    ),
                    dailyTaskProgress = saved.dailyTaskProgress
                )
            }
        } else {
            val fbUser = try { Firebase.auth.currentUser } catch (_: Exception) { null }
            val initialDisplayName = fbUser?.displayName?.takeIf { it.isNotBlank() } ?: "Boxloop Star"
            val initialPhotoUrl = fbUser?.photoUrl?.toString()

            _uiState.update { s ->
                s.copy(
                    user = s.user.copy(
                        id = currentUserId,
                        name = initialDisplayName,
                        coins = 10_000L,
                        charmPoints = 0L,
                        winPoints = 0L,
                        charmLevel = 1,
                        customAvatarUri = initialPhotoUrl
                    )
                )
            }

            // Bootstrap cloud profile & start real-time listeners safely
            viewModelScope.launch {
                try {
                    val ensureResult = repository.ensureUserProfile(
                        displayName = initialDisplayName,
                        photoUrl = initialPhotoUrl
                    )
                    ensureResult.onFailure { error ->
                        _uiState.update { it.copy(isCloudSyncing = false, cloudError = userFriendlyError(error)) }
                    }
                    startCoreListeners(initialDisplayName, initialPhotoUrl)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _uiState.update { it.copy(isCloudSyncing = false, cloudError = userFriendlyError(e)) }
                }
            }
        }

        // Rotate global live gift ticker and tick event countdown timer
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                _uiState.update { state ->
                    val nextSeconds = if (state.eventSecondsRemaining > 0) {
                        state.eventSecondsRemaining - 1
                    } else {
                        6 * 3600L
                    }
                    val nextTicker = if (nextSeconds % 5L == 0L) {
                        (state.tickerIndex + 1) % MockData.liveTickerItems.size
                    } else {
                        state.tickerIndex
                    }
                    state.copy(
                        eventSecondsRemaining = nextSeconds,
                        tickerIndex = nextTicker
                    )
                }
            }
        }
    }

    private fun startCoreListeners(fallbackName: String, fallbackPhoto: String?) {
        val repo = repository ?: return
        profileJob?.cancel()
        profileJob = viewModelScope.launch {
            repo.observeMyProfile(currentUserId)
                .catch { error -> handleStreamError(error) }
                .collect { fsProfile ->
                    if (fsProfile != null) {
                        _uiState.update { s ->
                            val remoteAvatar = fsProfile.avatarUrl?.takeIf { it.isNotBlank() }
                            val remoteCover = fsProfile.coverUrl?.takeIf { it.isNotBlank() }
                            s.copy(
                                isCloudSyncing = false,
                                cloudError = null,
                                user = s.user.copy(
                                    id = fsProfile.userId.ifEmpty { currentUserId },
                                    name = fsProfile.name.ifEmpty { fallbackName },
                                    handle = fsProfile.handle.ifEmpty { s.user.handle },
                                    bio = fsProfile.bio.ifEmpty { s.user.bio },
                                    coins = fsProfile.coins,
                                    charmPoints = fsProfile.charm,
                                    winPoints = fsProfile.winPoints,
                                    charmLevel = fsProfile.level.toInt().coerceAtLeast(1),
                                    vipLevel = fsProfile.vipLevel.toInt().coerceAtLeast(1),
                                    familyName = fsProfile.familyName.ifEmpty { s.user.familyName },
                                    cpPartnerName = fsProfile.cpPartnerName ?: s.user.cpPartnerName,
                                    receivedGiftCount = fsProfile.receivedGiftCount.toInt(),
                                    customAvatarUri = remoteAvatar ?: s.user.customAvatarUri,
                                    customCoverUri = remoteCover ?: s.user.customCoverUri
                                )
                            )
                        }
                    } else {
                        _uiState.update { it.copy(isCloudSyncing = false) }
                    }
                }
        }

        leaderboardJob?.cancel()
        leaderboardJob = viewModelScope.launch {
            repository.observeLeaderboardUsers(currentUserId)
                .catch { error -> handleStreamError(error) }
                .collect { users ->
                    _uiState.update { s ->
                        val mappedCommunity = users
                            .filter { it.userId != currentUserId }
                            .take(12)
                            .mapIndexed { idx, fs ->
                                val pal = avatarPalette(idx)
                                CommunityUser(
                                    id = fs.userId,
                                    name = fs.name.ifEmpty { "Player" },
                                    handle = fs.handle.ifEmpty { "@boxloop" },
                                    vipLevel = fs.vipLevel.toInt().coerceAtLeast(1),
                                    charmLevel = fs.level.toInt().coerceAtLeast(1),
                                    colorStart = pal.first,
                                    colorEnd = pal.second,
                                    statusText = if (fs.online) "Online · LV.${fs.level}" else "Away",
                                    activeRoomId = s.rooms.firstOrNull()?.id ?: "ETJ8H",
                                    activeRoomTitle = s.rooms.firstOrNull()?.title ?: "Midnight Neon Lounge",
                                    isSpeaking = fs.online,
                                    frameGold = fs.vipLevel >= 8L
                                )
                            }
                        s.copy(
                            liveUsers = users,
                            communityUsers = if (mappedCommunity.isNotEmpty()) mappedCommunity else MockData.communityUsers
                        )
                    }
                }
        }

        roomsJob?.cancel()
        roomsJob = viewModelScope.launch {
            repository.observeRooms(currentUserId)
                .catch { error -> handleStreamError(error) }
                .collect { fsRooms ->
                    if (fsRooms.isEmpty() && !hasAttemptedDefaultRoom) {
                        hasAttemptedDefaultRoom = true
                        viewModelScope.launch {
                            val me = _uiState.value.user
                            repository.ensureDefaultRoomExists(
                                hostName = me.name,
                                hostVip = me.vipLevel.toLong(),
                                avatarUrl = me.customAvatarUri?.takeIf { it.startsWith("http") } ?: fallbackPhoto
                            )
                        }
                    }

                    val mappedLiveRooms = fsRooms.map { fs ->
                        roomHostIds[fs.roomId] = fs.hostId
                        mapFsRoomToUi(fs)
                    }
                    _uiState.update { s ->
                        val liveIds = mappedLiveRooms.map { it.id }.toSet()
                        val merged = mappedLiveRooms + MockData.rooms.filterNot { it.id in liveIds }
                        s.copy(
                            liveRooms = fsRooms,
                            rooms = merged,
                            isCloudSyncing = false
                        )
                    }
                }
        }
    }

    private fun handleStreamError(error: Throwable) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val message = userFriendlyError(firestoreError ?: error)
        _uiState.update { it.copy(isCloudSyncing = false, cloudError = message) }
    }

    private fun userFriendlyError(error: Throwable): String {
        val msg = error.message.orEmpty()
        return when {
            msg.contains("PERMISSION_DENIED", ignoreCase = true) ->
                "Action blocked by security rules. Sign in or check host permissions."
            msg.contains("Not enough coins", ignoreCase = true) -> msg
            msg.contains("UNAVAILABLE", ignoreCase = true) ->
                "Cloud sync paused — retrying when connection returns."
            else -> msg.take(120).ifEmpty { "Could not sync with Boxloop cloud." }
        }
    }

    private fun mapFsRoomToUi(fs: FsVoiceRoom): VoiceRoom {
        val style = RoomThemeStyle.entries.find { it.name == fs.themeStyle } ?: RoomThemeStyle.NEBULA_STAGE
        val seats = (0..9).map { idx ->
            val seatData = fs.seats[idx.toString()]
            val seatUid = seatData?.get("userId") as? String
            val seatName = seatData?.get("name") as? String
            val seatVip = (seatData?.get("vipLevel") as? Number)?.toInt() ?: 1
            val muted = (seatData?.get("muted") as? Boolean) ?: false
            val locked = (seatData?.get("locked") as? Boolean) ?: false
            val speaking = (seatData?.get("speaking") as? Boolean) ?: false
            val isSelf = !seatUid.isNullOrBlank() && seatUid == currentUserId
            val pal = avatarPalette(idx)
            val occupant = if (!seatUid.isNullOrBlank() && !isSelf) {
                CommunityUser(
                    id = seatUid,
                    name = seatName ?: "Guest",
                    handle = "@${(seatName ?: "guest").lowercase().replace(" ", "")}",
                    vipLevel = seatVip,
                    charmLevel = 1,
                    colorStart = pal.first,
                    colorEnd = pal.second,
                    statusText = "On mic",
                    activeRoomId = fs.roomId,
                    activeRoomTitle = fs.title,
                    isSpeaking = speaking,
                    isMuted = muted,
                    frameGold = seatVip >= 8
                )
            } else null

            VoiceSeat(
                index = idx,
                role = when (idx) {
                    0 -> SeatRole.HOST
                    1 -> SeatRole.PARTNER
                    else -> SeatRole.GUEST
                },
                occupant = occupant,
                isSelfSeated = isSelf,
                isMuted = muted,
                isLocked = locked,
                isSpeaking = speaking,
                seatCharm = 0L
            )
        }
        val bgUri = fs.backgroundUrl?.takeIf { it.isNotBlank() } ?: localRoomBgCache[fs.roomId]
        return VoiceRoom(
            id = fs.roomId,
            title = fs.title.ifEmpty { "Live Voice Room" },
            hostName = fs.hostName.ifEmpty { "Host" },
            hostVip = fs.hostVip.toInt().coerceAtLeast(1),
            level = fs.roomLevel.toInt().coerceAtLeast(1),
            onlineCount = fs.onlineCount.toInt().coerceAtLeast(1),
            category = fs.category.ifEmpty { "Online" },
            gameType = fs.gameType.ifEmpty { "Parties" },
            tags = fs.tags.ifEmpty { listOf("Live") },
            isPkActive = fs.pkActive,
            pkScoreLeft = fs.pkScoreLeft.toInt(),
            pkScoreRight = fs.pkScoreRight.toInt(),
            themeStyle = style,
            announcement = fs.announcement.ifEmpty { "Welcome to ${fs.title}!" },
            seats = seats,
            customBgUri = bgUri,
            isOwnedByMe = fs.hostId == currentUserId,
            isJoined = true,
            inviteUrl = "https://boxloop.app/r/${fs.roomId}"
        )
    }

    private fun buildSeatsPayload(seats: List<VoiceSeat>, self: UserProfile): Map<String, Map<String, Any?>> {
        val result = mutableMapOf<String, Map<String, Any?>>()
        seats.forEach { seat ->
            if (seat.isSelfSeated) {
                result[seat.index.toString()] = mapOf(
                    "userId" to currentUserId,
                    "name" to self.name.take(40),
                    "avatarUrl" to self.customAvatarUri?.takeIf { it.startsWith("http") },
                    "vipLevel" to self.vipLevel.toLong(),
                    "muted" to seat.isMuted,
                    "locked" to seat.isLocked,
                    "speaking" to seat.isSpeaking
                )
            } else if (seat.occupant != null) {
                result[seat.index.toString()] = mapOf(
                    "userId" to seat.occupant.id,
                    "name" to seat.occupant.name.take(40),
                    "avatarUrl" to null,
                    "vipLevel" to seat.occupant.vipLevel.toLong(),
                    "muted" to seat.isMuted,
                    "locked" to seat.isLocked,
                    "speaking" to seat.isSpeaking
                )
            } else if (seat.isLocked) {
                result[seat.index.toString()] = mapOf(
                    "muted" to false,
                    "locked" to true,
                    "speaking" to false
                )
            }
        }
        return result
    }

    private fun isLiveRoom(roomId: String): Boolean = _uiState.value.liveRooms.any { it.roomId == roomId }

    fun selectTab(tab: NavTab) {
        _uiState.update {
            it.copy(
                selectedTab = tab,
                showStandaloneRanking = false,
                showStandaloneFamily = false,
                activeChatId = null
            )
        }
    }

    fun setDiscoverSection(section: DiscoverSection) {
        _uiState.update { it.copy(discoverSection = section) }
    }

    fun openRankingStandalone() {
        _uiState.update { it.copy(showStandaloneRanking = true, showStandaloneFamily = false, activeRoomId = null) }
    }

    fun openFamilyStandalone() {
        _uiState.update { it.copy(showStandaloneFamily = true, showStandaloneRanking = false, activeRoomId = null) }
    }

    fun closeStandaloneOverlays() {
        _uiState.update { it.copy(showStandaloneRanking = false, showStandaloneFamily = false) }
    }

    fun openRoom(roomId: String) {
        val targetRoom = _uiState.value.rooms.find { it.id == roomId } ?: _uiState.value.rooms.first()
        _uiState.update { state ->
            val existingMsgs = state.roomMessages[targetRoom.id] ?: listOf(
                RoomMessage(
                    id = "w_${targetRoom.id}",
                    senderName = "Room Welcome",
                    vipLevel = 0,
                    text = targetRoom.announcement,
                    kind = MessageKind.PINNED_WELCOME
                ),
                RoomMessage(
                    id = "a_${targetRoom.id}",
                    senderName = "Boxloop Official",
                    vipLevel = 0,
                    text = "Keep voice rooms welcoming and safe. Never share passwords or payment PINs.",
                    kind = MessageKind.ADMIN_NOTICE
                )
            )
            val entryMsg = RoomMessage(
                id = UUID.randomUUID().toString(),
                senderName = "VIP${state.user.vipLevel} ${state.user.name}",
                vipLevel = state.user.vipLevel,
                text = "entered the room",
                kind = MessageKind.ENTRY_LOG
            )
            state.copy(
                activeRoomId = targetRoom.id,
                activeChatId = null,
                showStandaloneRanking = false,
                showStandaloneFamily = false,
                vipEntryBanner = "VIP${state.user.vipLevel} ${state.user.name} entered",
                roomMessages = state.roomMessages + (targetRoom.id to (existingMsgs + entryMsg).takeLast(60)),
                rooms = state.rooms.map { if (it.id == targetRoom.id) it.copy(isJoined = true) else it }
            )
        }

        // Start real-time Firestore message & giftEvent listeners for this room
        startRoomListeners(targetRoom.id, targetRoom.announcement)

        viewModelScope.launch {
            delay(3600L)
            _uiState.update { it.copy(vipEntryBanner = null) }
        }
    }

    private fun startRoomListeners(roomId: String, announcement: String) {
        roomMessagesJob?.cancel()
        roomGiftsJob?.cancel()
        hasPrimedGiftEvents = false
        seenGiftEventIds.clear()
        val repo = repository ?: return
        if (isGuestMode) return

        roomMessagesJob = viewModelScope.launch {
            repo.observeRoomMessages(roomId, currentUserId)
                .catch { error -> handleStreamError(error) }
                .collect { fsMsgs ->
                    if (fsMsgs.isEmpty()) return@collect
                    val pinnedHeader = listOf(
                        RoomMessage(
                            id = "w_$roomId",
                            senderName = "Room Welcome",
                            vipLevel = 0,
                            text = announcement,
                            kind = MessageKind.PINNED_WELCOME
                        ),
                        RoomMessage(
                            id = "a_$roomId",
                            senderName = "Boxloop Official",
                            vipLevel = 0,
                            text = "Keep voice rooms welcoming and safe. Never share passwords or payment PINs.",
                            kind = MessageKind.ADMIN_NOTICE
                        )
                    )
                    val mapped = fsMsgs.map { mapFsMessageToUi(it) }
                    _uiState.update { s ->
                        s.copy(roomMessages = s.roomMessages + (roomId to (pinnedHeader + mapped).takeLast(80)))
                    }
                }
        }

        roomGiftsJob = viewModelScope.launch {
            repo.observeGiftEvents(roomId, currentUserId)
                .catch { error -> handleStreamError(error) }
                .collect { events ->
                    if (!hasPrimedGiftEvents) {
                        events.forEach { if (it.docId.isNotEmpty()) seenGiftEventIds.add(it.docId) }
                        hasPrimedGiftEvents = true
                        return@collect
                    }
                    val fresh = events.firstOrNull { it.docId.isNotEmpty() && it.docId !in seenGiftEventIds }
                    events.forEach { if (it.docId.isNotEmpty()) seenGiftEventIds.add(it.docId) }
                    if (fresh != null) {
                        triggerGiftOverlayFromEvent(fresh)
                    }
                }
        }
    }

    private fun triggerGiftOverlayFromEvent(event: FsGiftEvent) {
        val matchedGift = _uiState.value.gifts.find { it.id == event.giftId }
            ?: GiftItem(
                id = event.giftId.ifEmpty { "gift_live" },
                name = event.giftName.ifEmpty { "Gift" },
                price = event.price,
                charmBoost = event.charmBoost,
                emoji = event.giftEmoji.ifEmpty { "🎁" },
                badge = "LIVE",
                category = GiftTab.GIFT,
                accentStart = ElectricPurple,
                accentEnd = RoyalGold,
                isLuxury = event.price >= 10_000L
            )
        val animId = System.currentTimeMillis()
        val anim = ActiveGiftAnimation(
            id = animId,
            senderName = event.senderName,
            recipientName = event.recipientName,
            gift = matchedGift,
            quantity = event.quantity.toInt().coerceAtLeast(1),
            isSelfGift = event.selfGift
        )
        _uiState.update { s ->
            s.copy(
                activeGiftAnimation = anim,
                vipEntryBanner = if (matchedGift.isLuxury) {
                    "${event.senderName} sent ${matchedGift.name} ×${event.quantity}!"
                } else s.vipEntryBanner
            )
        }
        viewModelScope.launch {
            delay(3200L)
            _uiState.update { s ->
                if (s.activeGiftAnimation?.id == animId) s.copy(activeGiftAnimation = null) else s
            }
        }
    }

    private fun mapFsMessageToUi(fs: FsRoomMessage): RoomMessage {
        val kind = MessageKind.entries.find { it.name == fs.kind } ?: MessageKind.CHAT
        return RoomMessage(
            id = fs.docId.ifEmpty { UUID.randomUUID().toString() },
            senderName = fs.senderName.ifEmpty { "User" },
            vipLevel = fs.vipLevel.toInt(),
            text = fs.text,
            kind = kind,
            giftValue = fs.giftValue,
            emojiLarge = fs.emojiLarge
        )
    }

    fun leaveRoomScreen() {
        roomMessagesJob?.cancel()
        roomGiftsJob?.cancel()
        hasPrimedGiftEvents = false
        seenGiftEventIds.clear()
        _uiState.update { it.copy(activeRoomId = null) }
    }

    fun createRoom(title: String, category: String, tag: String) {
        val cleanTitle = title.trim().ifEmpty { "${_uiState.value.user.name}'s Lounge" }
        val newId = listOf("BX", "LP", "VX", "NX").random() + (100..999).random()
        val me = _uiState.value.user
        val theme = RoomThemeStyle.entries.random()
        val announcement = "Welcome to $cleanTitle! Grab a seat and vibe with us."
        val seats = (0..9).map { idx ->
            when (idx) {
                0 -> VoiceSeat(0, SeatRole.HOST, isSelfSeated = true, isSpeaking = true, seatCharm = 12_000L)
                1 -> VoiceSeat(1, SeatRole.PARTNER)
                else -> VoiceSeat(idx, SeatRole.GUEST)
            }
        }
        val room = VoiceRoom(
            id = newId,
            title = cleanTitle,
            hostName = me.name,
            hostVip = me.vipLevel,
            level = 1,
            onlineCount = 1,
            category = category,
            gameType = if (category == "Games") tag else "Parties",
            tags = listOf(tag, "New"),
            themeStyle = theme,
            announcement = announcement,
            seats = seats,
            isOwnedByMe = true,
            isJoined = true,
            inviteUrl = "https://boxloop.app/r/$newId"
        )
        roomHostIds[newId] = currentUserId
        _uiState.update { it.copy(rooms = listOf(room) + it.rooms) }
        openRoom(newId)

        val repo = repository
        if (repo != null && !isGuestMode) {
            showToast("Creating \"$cleanTitle\" live...")
            viewModelScope.launch {
                repo.createRoom(
                    roomId = newId,
                    title = cleanTitle,
                    hostName = me.name,
                    hostVip = me.vipLevel.toLong(),
                    roomLevel = 1L,
                    category = category,
                    gameType = if (category == "Games") tag else "Parties",
                    tags = listOf(tag, "New"),
                    themeStyle = theme.name,
                    announcement = announcement,
                    hostSeatAvatarUrl = me.customAvatarUri?.takeIf { it.startsWith("http") }
                ).onFailure { showToast(userFriendlyError(it)) }
                    .onSuccess { showToast("Room \"$cleanTitle\" is live!") }
            }
        } else {
            showToast("Room \"$cleanTitle\" created!")
        }
    }

    fun toggleSpeaker() {
        _uiState.update { it.copy(isSpeakerOn = !it.isSpeakerOn) }
    }

    fun toggleMic() {
        val activeId = _uiState.value.activeRoomId
        var updatedSeats: List<VoiceSeat>? = null
        _uiState.update { state ->
            val nextMuted = !state.isMicMuted
            val updatedRooms = if (activeId != null) {
                state.rooms.map { room ->
                    if (room.id == activeId) {
                        val nextSeats = room.seats.map { seat ->
                            if (seat.isSelfSeated) seat.copy(isMuted = nextMuted, isSpeaking = !nextMuted) else seat
                        }
                        updatedSeats = nextSeats
                        room.copy(seats = nextSeats)
                    } else room
                }
            } else state.rooms
            state.copy(isMicMuted = nextMuted, rooms = updatedRooms)
        }
        if (activeId != null && updatedSeats != null && isLiveRoom(activeId)) {
            syncSeatsToFirestore(activeId, updatedSeats!!)
        }
    }

    fun toggleSeatClaim(seatIndex: Int) {
        val roomId = _uiState.value.activeRoomId ?: return
        var updatedSeats: List<VoiceSeat>? = null
        _uiState.update { state ->
            val updatedRooms = state.rooms.map { room ->
                if (room.id != roomId) room
                else {
                    val target = room.seats.getOrNull(seatIndex) ?: return@map room
                    val nextSeats = if (target.isSelfSeated) {
                        room.seats.map {
                            if (it.index == seatIndex) it.copy(isSelfSeated = false, isSpeaking = false, isMuted = false) else it
                        }
                    } else if (target.occupant == null && !target.isLocked) {
                        room.seats.map {
                            when {
                                it.index == seatIndex -> it.copy(
                                    isSelfSeated = true,
                                    isMuted = state.isMicMuted,
                                    isSpeaking = !state.isMicMuted
                                )
                                it.isSelfSeated -> it.copy(isSelfSeated = false, isSpeaking = false)
                                else -> it
                            }
                        }
                    } else room.seats
                    updatedSeats = nextSeats
                    room.copy(seats = nextSeats)
                }
            }
            state.copy(rooms = updatedRooms)
        }
        updatedSeats?.let { syncSeatsToFirestore(roomId, it) }
    }

    fun toggleSeatLock(seatIndex: Int) {
        val roomId = _uiState.value.activeRoomId ?: return
        var updatedSeats: List<VoiceSeat>? = null
        _uiState.update { state ->
            state.copy(
                rooms = state.rooms.map { room ->
                    if (room.id != roomId) room
                    else {
                        val nextSeats = room.seats.map {
                            if (it.index == seatIndex) it.copy(isLocked = !it.isLocked) else it
                        }
                        updatedSeats = nextSeats
                        room.copy(seats = nextSeats)
                    }
                }
            )
        }
        updatedSeats?.let { syncSeatsToFirestore(roomId, it) }
    }

    fun kickSeatOccupant(seatIndex: Int) {
        val roomId = _uiState.value.activeRoomId ?: return
        var updatedSeats: List<VoiceSeat>? = null
        _uiState.update { state ->
            state.copy(
                rooms = state.rooms.map { room ->
                    if (room.id != roomId) room
                    else {
                        val nextSeats = room.seats.map {
                            if (it.index == seatIndex) it.copy(occupant = null, isSelfSeated = false, isSpeaking = false) else it
                        }
                        updatedSeats = nextSeats
                        room.copy(seats = nextSeats)
                    }
                }
            )
        }
        updatedSeats?.let { syncSeatsToFirestore(roomId, it) }
        showToast("Seat #${seatIndex + 1} cleared")
    }

    private fun syncSeatsToFirestore(roomId: String, seats: List<VoiceSeat>) {
        val repo = repository ?: return
        if (isGuestMode || !isLiveRoom(roomId)) return
        val self = _uiState.value.user
        val payload = buildSeatsPayload(seats, self)
        viewModelScope.launch {
            repo.updateRoomSeats(roomId, payload)
                .onFailure { showToast(userFriendlyError(it)) }
        }
    }

    fun sendRoomChat(text: String) {
        val clean = text.trim()
        val roomId = _uiState.value.activeRoomId ?: return
        if (clean.isEmpty()) return
        val user = _uiState.value.user
        bumpDailyTaskProgress(0.03f)
        val repo = repository
        if (repo == null || isGuestMode || !isLiveRoom(roomId)) {
            appendRoomMessage(
                roomId,
                RoomMessage(
                    id = UUID.randomUUID().toString(),
                    senderName = user.name,
                    vipLevel = user.vipLevel,
                    text = clean,
                    kind = MessageKind.CHAT
                )
            )
            return
        }
        viewModelScope.launch {
            repo.sendRoomMessage(
                roomId = roomId,
                senderName = user.name,
                vipLevel = user.vipLevel.toLong(),
                text = clean,
                kind = MessageKind.CHAT.name
            ).onFailure { showToast(userFriendlyError(it)) }
        }
    }

    fun sendRoomEmote(emoji: String) {
        val roomId = _uiState.value.activeRoomId ?: return
        val user = _uiState.value.user
        bumpDailyTaskProgress(0.02f)
        val repo = repository
        if (repo == null || isGuestMode || !isLiveRoom(roomId)) {
            appendRoomMessage(
                roomId,
                RoomMessage(
                    id = UUID.randomUUID().toString(),
                    senderName = user.name,
                    vipLevel = user.vipLevel,
                    text = "sent an emote",
                    kind = MessageKind.EMOTE,
                    emojiLarge = emoji
                )
            )
            return
        }
        viewModelScope.launch {
            repo.sendRoomMessage(
                roomId = roomId,
                senderName = user.name,
                vipLevel = user.vipLevel.toLong(),
                text = "sent an emote",
                kind = MessageKind.EMOTE.name,
                emojiLarge = emoji
            ).onFailure { showToast(userFriendlyError(it)) }
        }
    }

    fun rollDiceInRoom() {
        val roomId = _uiState.value.activeRoomId ?: return
        val roll = Random.nextInt(1, 7)
        val user = _uiState.value.user
        val text = "rolled a 🎲 $roll!"
        bumpDailyTaskProgress(0.02f)
        val repo = repository
        if (repo == null || isGuestMode || !isLiveRoom(roomId)) {
            appendRoomMessage(
                roomId,
                RoomMessage(
                    id = UUID.randomUUID().toString(),
                    senderName = user.name,
                    vipLevel = user.vipLevel,
                    text = text,
                    kind = MessageKind.DICE_ROLL
                )
            )
            return
        }
        viewModelScope.launch {
            repo.sendRoomMessage(
                roomId = roomId,
                senderName = user.name,
                vipLevel = user.vipLevel.toLong(),
                text = text,
                kind = MessageKind.DICE_ROLL.name
            ).onFailure { showToast(userFriendlyError(it)) }
        }
    }

    private fun appendRoomMessage(roomId: String, msg: RoomMessage) {
        _uiState.update { state ->
            val current = state.roomMessages[roomId] ?: MockData.initialRoomMessages
            state.copy(roomMessages = state.roomMessages + (roomId to (current + msg).takeLast(60)))
        }
    }

    fun selectTrack(track: MusicTrack?) {
        _uiState.update { it.copy(currentTrack = track, isMusicPlaying = track != null) }
    }

    fun toggleMusicPlayback() {
        _uiState.update { state ->
            if (state.currentTrack == null) {
                state.copy(currentTrack = MockData.musicTracks.first(), isMusicPlaying = true)
            } else {
                state.copy(isMusicPlaying = !state.isMusicPlaying)
            }
        }
    }

    fun openGiftDrawer(presetRecipient: String = "You") {
        _uiState.update { it.copy(isGiftDrawerOpen = true, giftPresetRecipient = presetRecipient) }
    }

    fun closeGiftDrawer() {
        _uiState.update { it.copy(isGiftDrawerOpen = false) }
    }

    fun sendGift(gift: GiftItem, quantity: Int, recipientName: String) {
        val isPackage = gift.category == GiftTab.PACKAGE
        val totalCost = if (isPackage) 0L else gift.price * quantity
        val state = _uiState.value

        if (isPackage && gift.ownedCount < quantity) {
            showToast("Not enough ${gift.name} in package!")
            return
        }
        if (!isPackage && state.user.coins < totalCost) {
            showToast("Need ${formatCompact(totalCost)} coins! Claim tasks or earn rewards.")
            return
        }

        val isSelf = recipientName == "You" || recipientName == state.user.name
        val totalCharm = gift.charmBoost * quantity
        if (!isSelf && totalCharm > 15_000_000L) {
            showToast("Try a smaller quantity (max 15M charm boost per send).")
            return
        }

        val targetUid = if (isSelf) {
            currentUserId
        } else {
            state.activeRoom?.seats?.firstOrNull { it.occupant?.name == recipientName }?.occupant?.id
                ?: state.liveUsers.firstOrNull { it.name == recipientName }?.userId
                ?: "u_${recipientName.lowercase().replace(" ", "_")}"
        }

        val animId = System.currentTimeMillis()
        val anim = ActiveGiftAnimation(
            id = animId,
            senderName = state.user.name,
            recipientName = if (isSelf) state.user.name else recipientName,
            gift = gift,
            quantity = quantity,
            isSelfGift = isSelf
        )

        _uiState.update { s ->
            val updatedGifts = if (isPackage) {
                s.gifts.map { if (it.id == gift.id) it.copy(ownedCount = (it.ownedCount - quantity).coerceAtLeast(0)) else it }
            } else s.gifts

            val nextCoins = (s.user.coins - totalCost).coerceAtLeast(0L)
            val nextCharm = s.user.charmPoints + if (isSelf) totalCharm else (totalCharm / 4L).coerceAtLeast(20L)
            val nextWin = s.user.winPoints + (totalCharm / 4L).coerceAtLeast(10L)
            val nextLevel = computeLevel(nextCharm, nextWin)
            val updatedUser = s.user.copy(
                coins = nextCoins,
                charmPoints = nextCharm,
                winPoints = nextWin,
                charmLevel = nextLevel,
                receivedGiftCount = s.user.receivedGiftCount + if (isSelf) quantity else 0
            )

            val updatedRooms = s.activeRoomId?.let { rid ->
                s.rooms.map { room ->
                    if (room.id != rid) room
                    else {
                        val pkAdd = (totalCharm / 10L).toInt().coerceAtLeast(100)
                        val newLeft = if (room.isPkActive) room.pkScoreLeft + pkAdd else room.pkScoreLeft
                        val levelUps = (newLeft / 100_000) - (room.pkScoreLeft / 100_000)
                        room.copy(
                            pkScoreLeft = newLeft,
                            level = (room.level + levelUps.coerceAtLeast(0)).coerceAtLeast(1)
                        )
                    }
                }
            } ?: s.rooms

            s.copy(
                user = updatedUser,
                gifts = updatedGifts,
                rooms = updatedRooms,
                dailyTaskProgress = (s.dailyTaskProgress + 0.08f).coerceAtMost(1f),
                isGiftDrawerOpen = false,
                activeGiftAnimation = anim,
                vipEntryBanner = if (gift.isLuxury) "${s.user.name} sent ${gift.name} ×$quantity!" else s.vipEntryBanner
            )
        }
        persistGuestIfNeeded()

        val roomId = state.activeRoomId?.takeIf { isLiveRoom(it) }
        val repo = repository
        if (repo == null || isGuestMode || roomId == null) {
            state.activeRoomId?.let { rid ->
                appendRoomMessage(
                    rid,
                    RoomMessage(
                        id = UUID.randomUUID().toString(),
                        senderName = state.user.name,
                        vipLevel = state.user.vipLevel,
                        text = if (isSelf) {
                            "self-gifted ${gift.emoji} ${gift.name} ×$quantity (+${formatCompact(totalCharm)} Charm)"
                        } else {
                            "sent ${gift.emoji} ${gift.name} ×$quantity to $recipientName"
                        },
                        kind = MessageKind.GIFT_ALERT,
                        giftValue = if (isPackage) totalCharm else totalCost
                    )
                )
            }
        }

        viewModelScope.launch {
            delay(3200L)
            _uiState.update { s ->
                if (s.activeGiftAnimation?.id == animId) s.copy(activeGiftAnimation = null) else s
            }
        }

        if (repo != null && !isGuestMode) {
            viewModelScope.launch {
                repo.sendGiftRealtime(
                    roomId = roomId,
                    senderName = state.user.name,
                    senderVip = state.user.vipLevel.toLong(),
                    recipientId = targetUid,
                    recipientName = if (isSelf) state.user.name else recipientName,
                    giftId = gift.id,
                    giftName = gift.name,
                    giftEmoji = gift.emoji,
                    unitPrice = if (isPackage) 0L else gift.price,
                    unitCharmBoost = gift.charmBoost,
                    quantity = quantity.toLong()
                ).onFailure { error ->
                    showToast(userFriendlyError(error))
                }
            }
        }
    }

    fun dismissGiftAnimation() {
        _uiState.update { it.copy(activeGiftAnimation = null) }
    }

    fun updateRoomCustomBg(uriString: String) {
        val roomId = _uiState.value.activeRoomId ?: return
        localRoomBgCache[roomId] = uriString
        _uiState.update { state ->
            state.copy(
                rooms = state.rooms.map { if (it.id == roomId) it.copy(customBgUri = uriString) else it }
            )
        }
        val repo = repository
        if (uriString.startsWith("http", ignoreCase = true) && repo != null && !isGuestMode && isLiveRoom(roomId)) {
            val room = _uiState.value.rooms.find { it.id == roomId }
            if (room != null) {
                viewModelScope.launch {
                    repo.updateRoomSettings(roomId, room.title, room.announcement, uriString)
                        .onFailure { showToast(userFriendlyError(it)) }
                }
            }
        }
        showToast("Room background updated!")
    }

    fun updateRoomSettings(title: String, announcement: String, backgroundUrl: String? = null) {
        val roomId = _uiState.value.activeRoomId ?: return
        val existing = _uiState.value.rooms.find { it.id == roomId } ?: return
        val cleanTitle = title.trim().ifEmpty { existing.title }
        val cleanNotice = announcement.trim().ifEmpty { existing.announcement }
        val cleanBg = backgroundUrl?.trim()?.takeIf { it.isNotEmpty() }

        if (cleanBg != null) {
            localRoomBgCache[roomId] = cleanBg
        }
        _uiState.update { state ->
            state.copy(
                rooms = state.rooms.map {
                    if (it.id == roomId) it.copy(
                        title = cleanTitle,
                        announcement = cleanNotice,
                        customBgUri = cleanBg ?: it.customBgUri
                    ) else it
                }
            )
        }
        val repo = repository
        if (repo != null && !isGuestMode && isLiveRoom(roomId)) {
            viewModelScope.launch {
                repo.updateRoomSettings(roomId, cleanTitle, cleanNotice, cleanBg)
                    .onSuccess { showToast("Room settings saved live!") }
                    .onFailure { showToast(userFriendlyError(it)) }
            }
        } else {
            showToast("Room settings saved")
        }
    }

    fun updateUserAvatar(uriString: String) {
        _uiState.update { it.copy(user = it.user.copy(customAvatarUri = uriString)) }
        persistGuestIfNeeded()
        val repo = repository
        if (uriString.startsWith("http", ignoreCase = true) && repo != null && !isGuestMode) {
            val me = _uiState.value.user
            viewModelScope.launch {
                repo.updateUserProfile(me.name, me.bio, avatarUrl = uriString)
                    .onFailure { showToast(userFriendlyError(it)) }
            }
        }
        showToast("Profile photo updated!")
    }

    fun updateUserCover(uriString: String) {
        _uiState.update { it.copy(user = it.user.copy(customCoverUri = uriString)) }
        persistGuestIfNeeded()
        val repo = repository
        if (uriString.startsWith("http", ignoreCase = true) && repo != null && !isGuestMode) {
            val me = _uiState.value.user
            viewModelScope.launch {
                repo.updateUserProfile(me.name, me.bio, coverUrl = uriString)
                    .onFailure { showToast(userFriendlyError(it)) }
            }
        }
        showToast("Cover banner updated!")
    }

    fun updateProfileDetails(name: String, bio: String, avatarUrl: String? = null) {
        val current = _uiState.value.user
        val cleanName = name.trim().ifEmpty { current.name }
        val cleanBio = bio.trim().ifEmpty { current.bio }
        val cleanAvatar = avatarUrl?.trim()?.takeIf { it.isNotEmpty() }

        _uiState.update { state ->
            state.copy(
                user = state.user.copy(
                    name = cleanName,
                    bio = cleanBio,
                    customAvatarUri = cleanAvatar ?: state.user.customAvatarUri
                )
            )
        }
        persistGuestIfNeeded()
        val repo = repository
        if (repo != null && !isGuestMode) {
            viewModelScope.launch {
                repo.updateUserProfile(
                    name = cleanName,
                    bio = cleanBio,
                    avatarUrl = cleanAvatar
                ).onSuccess { showToast("Profile synced to cloud!") }
                    .onFailure { showToast(userFriendlyError(it)) }
            }
        } else {
            showToast("Profile saved locally!")
        }
    }

    fun toggleEquipItem(itemId: String) {
        _uiState.update { state ->
            state.copy(
                inventory = state.inventory.map {
                    if (it.id == itemId) it.copy(equipped = !it.equipped) else it
                }
            )
        }
    }

    fun selectRankCategory(category: RankCategory) {
        _uiState.update { it.copy(selectedRankCategory = category) }
    }

    fun selectRankTime(time: RankTimeFilter) {
        _uiState.update { it.copy(selectedRankTime = time) }
    }

    fun selectFamilyTab(tab: FamilyTab) {
        _uiState.update { it.copy(selectedFamilyTab = tab) }
    }

    fun selectDonationMode(mode: DonationMode) {
        _uiState.update { it.copy(donationMode = mode) }
    }

    fun donateToFamily(amount: Long = 10_000L) {
        val state = _uiState.value
        if (state.user.coins < amount) {
            showToast("Insufficient coins to donate!")
            return
        }
        _uiState.update { s ->
            val fam = s.family
            val updatedMembers = fam.members.map {
                if (it.id == "fm1") it.copy(
                    weeklyGold = it.weeklyGold + amount,
                    totalGold = it.totalGold + amount,
                    weeklyActivity = it.weeklyActivity + 500,
                    totalActivity = it.totalActivity + 500
                ) else it
            }
            val newNews = FamilyNewsItem(
                UUID.randomUUID().toString(),
                "${s.user.name} donated ${formatCompact(amount)} coins to treasury!",
                "Just now",
                "FUND"
            )
            s.copy(
                user = s.user.copy(coins = s.user.coins - amount),
                family = fam.copy(
                    activeness = (fam.activeness + amount * 2).coerceAtMost(fam.activenessTarget),
                    treasuryCoins = fam.treasuryCoins + amount,
                    members = updatedMembers,
                    news = (listOf(newNews) + fam.news).take(12)
                )
            )
        }
        val repo = repository
        if (repo != null && !isGuestMode) {
            viewModelScope.launch { repo.awardRewards(-amount, charmDelta = amount / 4L, winDelta = 500L) }
        }
        persistGuestIfNeeded()
        showToast("Donated ${formatCompact(amount)} coins to VOID REIGN!")
    }

    fun claimFamilyMilestone(milestoneId: String) {
        var rewardGranted = false
        _uiState.update { s ->
            val fam = s.family
            val ms = fam.milestones.find { it.id == milestoneId } ?: return@update s
            if (ms.isClaimed || fam.activeness < ms.targetPoints) return@update s
            rewardGranted = true
            val nextCharm = s.user.charmPoints + 5_000L
            val nextWin = s.user.winPoints + 2_500L
            s.copy(
                user = s.user.copy(
                    coins = s.user.coins + 25_000L,
                    charmPoints = nextCharm,
                    winPoints = nextWin,
                    charmLevel = computeLevel(nextCharm, nextWin)
                ),
                family = fam.copy(
                    gachaCards = fam.gachaCards + 2,
                    milestones = fam.milestones.map { if (it.id == milestoneId) it.copy(isClaimed = true) else it }
                )
            )
        }
        if (rewardGranted) {
            val repo = repository
            if (repo != null && !isGuestMode) {
                viewModelScope.launch { repo.awardRewards(25_000L, 5_000L, 2_500L) }
            }
            persistGuestIfNeeded()
            showToast("Chest claimed! +25K Coins & +5K Charm")
        }
    }

    fun claimFamilyTask(taskId: String) {
        val fam = _uiState.value.family
        val task = fam.tasks.find { it.id == taskId } ?: return
        if (task.isClaimed || task.progress < task.target) {
            showToast("Complete this milestone first!")
            return
        }
        _uiState.update { s ->
            val nextCharm = s.user.charmPoints + 2_000L
            val nextWin = s.user.winPoints + 1_500L
            s.copy(
                user = s.user.copy(
                    coins = s.user.coins + task.rewardCoins,
                    charmPoints = nextCharm,
                    winPoints = nextWin,
                    charmLevel = computeLevel(nextCharm, nextWin)
                ),
                family = s.family.copy(
                    gachaCards = s.family.gachaCards + if (task.rewardLabel.contains("Gacha")) 2 else 0,
                    activeness = (s.family.activeness + 15_000L).coerceAtMost(s.family.activenessTarget),
                    tasks = s.family.tasks.map { if (it.id == taskId) it.copy(isClaimed = true) else it }
                ),
                dailyTaskProgress = (s.dailyTaskProgress + 0.15f).coerceAtMost(1f)
            )
        }
        val repo = repository
        if (repo != null && !isGuestMode) {
            viewModelScope.launch { repo.awardRewards(task.rewardCoins, 2_000L, 1_500L) }
        }
        persistGuestIfNeeded()
        showToast("Claimed ${task.rewardLabel} (+2K Charm)!")
    }

    fun spinFamilyGacha() {
        val fam = _uiState.value.family
        if (fam.gachaCards <= 0) {
            showToast("Claim Family Tasks to earn more Gacha Cards!")
            return
        }
        val rewards = listOf(
            "50,000 Coins" to 50_000L,
            "10,000 Coins" to 10_000L,
            "100,000 Jackpot Coins" to 100_000L,
            "25,000 Coins + Aura" to 25_000L
        )
        val (label, coins) = rewards.random()
        _uiState.update { s ->
            val nextCharm = s.user.charmPoints + 1_000L
            s.copy(
                user = s.user.copy(
                    coins = s.user.coins + coins,
                    charmPoints = nextCharm,
                    charmLevel = computeLevel(nextCharm, s.user.winPoints)
                ),
                family = s.family.copy(gachaCards = s.family.gachaCards - 1),
                gachaRewardText = label
            )
        }
        val repo = repository
        if (repo != null && !isGuestMode) {
            viewModelScope.launch { repo.awardRewards(coins, 1_000L, 500L) }
        }
        persistGuestIfNeeded()
    }

    fun dismissGachaReward() {
        _uiState.update { it.copy(gachaRewardText = null) }
    }

    fun awardGameReward(coinDelta: Long, charmDelta: Long, winDelta: Long, message: String) {
        _uiState.update { s ->
            val nextCoins = (s.user.coins + coinDelta).coerceAtLeast(0L)
            val nextCharm = s.user.charmPoints + charmDelta
            val nextWin = s.user.winPoints + winDelta
            s.copy(
                user = s.user.copy(
                    coins = nextCoins,
                    charmPoints = nextCharm,
                    winPoints = nextWin,
                    charmLevel = computeLevel(nextCharm, nextWin)
                ),
                dailyTaskProgress = (s.dailyTaskProgress + 0.05f).coerceAtMost(1f)
            )
        }
        persistGuestIfNeeded()
        val repo = repository
        if (repo != null && !isGuestMode) {
            viewModelScope.launch {
                repo.awardRewards(coinDelta, charmDelta, winDelta)
                    .onFailure { showToast(userFriendlyError(it)) }
            }
        }
        showToast(message)
    }

    // Real-time Multiplayer Arcade Game Listener (/games/{gameId})
    fun openArcadeGame(game: ArcadeGame) {
        _uiState.update { it.copy(activeGame = game, activeGameState = null) }
        gameStateJob?.cancel()
        val repo = repository
        if (repo == null || isGuestMode) return
        gameStateJob = viewModelScope.launch {
            repo.observeGameState(game.id, currentUserId)
                .catch { error -> handleStreamError(error) }
                .collect { fsGame ->
                    _uiState.update { it.copy(activeGameState = fsGame) }
                }
        }
    }

    fun closeArcadeGame() {
        gameStateJob?.cancel()
        _uiState.update { it.copy(activeGame = null, activeGameState = null) }
    }

    fun playArcadeTurn(takeTurn: Boolean) {
        val game = _uiState.value.activeGame ?: return
        val repo = repository
        if (repo == null || isGuestMode) return
        val playerName = _uiState.value.user.name
        viewModelScope.launch {
            repo.joinOrPlayGame(
                gameId = game.id,
                gameType = game.title.uppercase().replace(" ", "_"),
                playerName = playerName,
                takeTurn = takeTurn
            ).onFailure { showToast(userFriendlyError(it)) }
        }
    }

    fun openChat(chatId: String) {
        _uiState.update { state ->
            state.copy(
                activeChatId = chatId,
                chats = state.chats.map { if (it.id == chatId) it.copy(unreadCount = 0) else it }
            )
        }
    }

    fun closeChat() {
        _uiState.update { it.copy(activeChatId = null) }
    }

    fun sendDirectMessage(chatId: String, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val me = _uiState.value.user
        val newMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            senderName = me.name,
            text = clean,
            timestamp = "Now",
            isMe = true
        )
        _uiState.update { state ->
            state.copy(
                chats = state.chats.map { thread ->
                    if (thread.id == chatId) {
                        thread.copy(
                            lastMessage = clean,
                            timestamp = "Now",
                            messages = thread.messages + newMsg
                        )
                    } else thread
                }
            )
        }
    }

    fun addFriendChat(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val id = "ch_${System.currentTimeMillis()}"
        val thread = ChatThread(
            id = id,
            title = clean,
            lastMessage = "Say hi to your new friend!",
            timestamp = "Now",
            unreadCount = 0,
            colorStart = Color(0xFF7C3AED),
            colorEnd = Color(0xFF38BDF8),
            messages = listOf(
                ChatMessage(UUID.randomUUID().toString(), clean, "Hey! Just added you on Boxloop.", "Now", false)
            )
        )
        _uiState.update { it.copy(chats = listOf(thread) + it.chats, activeChatId = id) }
        showToast("Added $clean to Chats!")
    }

    fun updateFamilyMotto(motto: String) {
        _uiState.update { it.copy(family = it.family.copy(motto = motto.trim().ifEmpty { it.family.motto })) }
        showToast("Clan motto updated!")
    }

    suspend fun onSignOutPrepare() {
        profileJob?.cancel()
        leaderboardJob?.cancel()
        roomsJob?.cancel()
        roomMessagesJob?.cancel()
        roomGiftsJob?.cancel()
        gameStateJob?.cancel()
        persistGuestIfNeeded()
        val repo = repository ?: return
        if (isGuestMode) return
        withContext(NonCancellable) {
            try {
                repo.setUserOnline(currentUserId, false)
            } catch (_: Exception) {
                // Best-effort offline update
            }
        }
    }

    private fun computeLevel(charm: Long, win: Long): Int =
        ((charm / 25_000L) + (win / 10_000L) + 1L).toInt().coerceIn(1, 200)

    private fun bumpDailyTaskProgress(delta: Float) {
        _uiState.update { s ->
            s.copy(dailyTaskProgress = (s.dailyTaskProgress + delta).coerceAtMost(1f))
        }
        persistGuestIfNeeded()
    }

    private fun persistGuestIfNeeded() {
        if (!isGuestMode) return
        val s = _uiState.value
        guestStore?.save(
            GuestSavedProgress(
                name = s.user.name,
                bio = s.user.bio,
                avatarUrl = s.user.customAvatarUri,
                coverUrl = s.user.customCoverUri,
                coins = s.user.coins,
                charm = s.user.charmPoints,
                winPoints = s.user.winPoints,
                level = s.user.charmLevel,
                receivedGiftCount = s.user.receivedGiftCount,
                dailyTaskProgress = s.dailyTaskProgress
            )
        )
    }

    fun showToast(msg: String) {
        _uiState.update { it.copy(toastMessage = msg) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun clearCloudError() {
        _uiState.update { it.copy(cloudError = null) }
    }

    private fun avatarPalette(index: Int): Pair<Color, Color> {
        val palettes = listOf(
            Color(0xFF7C3AED) to Color(0xFFEC4899),
            Color(0xFFF59E0B) to Color(0xFFEC4899),
            Color(0xFF06B6D4) to Color(0xFF6366F1),
            Color(0xFFF5C542) to Color(0xFF9333EA),
            Color(0xFF22C55E) to Color(0xFF0EA5E9),
            Color(0xFF8B5CF6) to Color(0xFFD946EF)
        )
        return palettes[index % palettes.size]
    }

    override fun onCleared() {
        profileJob?.cancel()
        leaderboardJob?.cancel()
        roomsJob?.cancel()
        roomMessagesJob?.cancel()
        roomGiftsJob?.cancel()
        gameStateJob?.cancel()
        super.onCleared()
    }

    companion object {
        fun formatCompact(value: Long): String = when {
            value >= 1_000_000L -> {
                val m = value / 100_000L
                if (m % 10L == 0L) "${m / 10}M" else "${m / 10}.${m % 10}M"
            }
            value >= 1_000L -> {
                val k = value / 100L
                if (k % 10L == 0L) "${k / 10}K" else "${k / 10}.${k % 10}K"
            }
            else -> value.toString()
        }

        fun formatComma(value: Long): String = "%,d".format(value)
    }
}
