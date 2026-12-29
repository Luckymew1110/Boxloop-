package com.example.viewmodel

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BoxloopCatalog
import com.example.data.BoxloopRepository
import com.example.data.FsGameRoomState
import com.example.data.FsGiftEvent
import com.example.data.FsRoomMessage
import com.example.data.FsUserProfile
import com.example.data.FsVoiceRoom
import com.example.data.GuestProgressStore
import com.example.data.GuestSavedProgress
import com.example.model.*
import com.example.ui.screens.detectAuthProvider
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.RoyalGold
import com.example.voice.NoOpVoiceAudioController
import com.example.voice.VoiceAudioState
import com.example.voice.VoiceRoomAudioController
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
    val authProvider: String = "guest",
    val isCloudSyncing: Boolean = false,
    val cloudError: String? = null,
    val user: UserProfile = BoxloopCatalog.defaultNewUser,
    val liveUsers: List<FsUserProfile> = emptyList(),
    val liveRooms: List<FsVoiceRoom> = emptyList(),
    val communityUsers: List<CommunityUser> = emptyList(),
    val rooms: List<VoiceRoom> = emptyList(),
    val activeRoomId: String? = null,
    val roomMessages: Map<String, List<RoomMessage>> = emptyMap(),
    val gifts: List<GiftItem> = BoxloopCatalog.gifts,
    val liveTickerItems: List<GlobalTickerItem> = emptyList(),
    val tickerIndex: Int = 0,
    val eventSecondsRemaining: Long = 0L,
    val isSpeakerOn: Boolean = true,
    val isMicMuted: Boolean = true,
    val voiceAudioState: VoiceAudioState = VoiceAudioState(),
    val currentTrack: MusicTrack? = null,
    val isMusicPlaying: Boolean = false,
    val vipEntryBanner: String? = null,
    val activeGiftAnimation: ActiveGiftAnimation? = null,
    val isGiftDrawerOpen: Boolean = false,
    val giftPresetRecipient: String = "You",
    val selectedRankCategory: RankCategory = RankCategory.POPULARITY,
    val selectedRankTime: RankTimeFilter = RankTimeFilter.WEEKLY,
    val selectedFamilyTab: FamilyTab = FamilyTab.PROFILE,
    val donationMode: DonationMode = DonationMode.GOLD,
    val family: FamilyClan = BoxloopCatalog.emptyFamilyClan,
    val chats: List<ChatThread> = emptyList(),
    val activeChatId: String? = null,
    val activeGame: ArcadeGame? = null,
    val activeGameState: FsGameRoomState? = null,
    val inventory: List<InventoryItem> = emptyList(),
    val showStandaloneRanking: Boolean = false,
    val showStandaloneFamily: Boolean = false,
    val toastMessage: String? = null,
    val gachaRewardText: String? = null,
    val dailyTaskProgress: Float = 0f,
    val unreadFriendsCount: Int = 0
) {
    val activeRoom: VoiceRoom?
        get() = rooms.find { it.id == activeRoomId }

    val activeChat: ChatThread?
        get() = chats.find { it.id == activeChatId }

    val totalUnreadChats: Int
        get() = chats.sumOf { it.unreadCount }

    val currentTicker: GlobalTickerItem?
        get() = if (liveTickerItems.isEmpty()) null else liveTickerItems[tickerIndex % liveTickerItems.size]

    val activeRoomMessages: List<RoomMessage>
        get() = activeRoomId?.let { roomMessages[it] } ?: emptyList()
}

class BoxloopViewModel(
    private val repository: BoxloopRepository?,
    private val currentUserId: String,
    private val isGuestMode: Boolean = false,
    private val guestStore: GuestProgressStore? = null,
    private val audioController: VoiceRoomAudioController = NoOpVoiceAudioController()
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
    private var audioStateJob: Job? = null

    private val seenGiftEventIds = mutableSetOf<String>()
    private var hasPrimedGiftEvents = false
    private val localRoomBgCache = mutableMapOf<String, String>()
    private val roomHostIds = mutableMapOf<String, String>()

    init {
        audioStateJob = viewModelScope.launch {
            audioController.audioState.collect { audio ->
                _uiState.update { it.copy(voiceAudioState = audio) }
            }
        }

        if (isGuestMode || repository == null) {
            val saved = guestStore?.load() ?: GuestSavedProgress()
            _uiState.update { s ->
                s.copy(
                    isGuestMode = true,
                    authProvider = "guest",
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
                        winLevel = computeLevel(0L, saved.winPoints),
                        receivedGiftCount = saved.receivedGiftCount,
                        customAvatarUri = saved.avatarUrl,
                        customCoverUri = saved.coverUrl
                    ),
                    dailyTaskProgress = saved.dailyTaskProgress
                )
            }
        } else {
            val fbUser = try { Firebase.auth.currentUser } catch (_: Exception) { null }
            val provider = detectAuthProvider(fbUser)
            val initialDisplayName = fbUser?.displayName?.takeIf { it.isNotBlank() }
                ?: if (provider == "phone") "Boxloop Player" else "Boxloop User"
            val initialPhotoUrl = fbUser?.photoUrl?.toString()

            _uiState.update { s ->
                s.copy(
                    authProvider = provider,
                    user = s.user.copy(
                        id = currentUserId,
                        name = initialDisplayName,
                        coins = 10_000L,
                        charmPoints = 0L,
                        winPoints = 0L,
                        charmLevel = 0,
                        winLevel = 0,
                        vipLevel = 0,
                        receivedGiftCount = 0,
                        customAvatarUri = initialPhotoUrl
                    )
                )
            }

            viewModelScope.launch {
                try {
                    val ensureResult = repository.ensureUserProfile(
                        displayName = initialDisplayName,
                        photoUrl = initialPhotoUrl,
                        authProvider = provider
                    )
                    ensureResult.onFailure { error ->
                        _uiState.update { it.copy(isCloudSyncing = false, cloudError = userFriendlyError(error)) }
                    }
                    startCoreListeners(initialDisplayName)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _uiState.update { it.copy(isCloudSyncing = false, cloudError = userFriendlyError(e)) }
                }
            }
        }
    }

    private fun startCoreListeners(fallbackName: String) {
        val repo = repository ?: return
        profileJob?.cancel()
        profileJob = viewModelScope.launch {
            repo.observeMyProfile(currentUserId)
                .catch { error -> handleStreamError(error) }
                .collect { fsProfile ->
                    if (fsProfile != null) {
                        _uiState.update { s ->
                            val remoteAvatar = fsProfile.effectivePhotoUrl()
                            val remoteCover = fsProfile.coverUrl?.takeIf { it.isNotBlank() }
                            val level = fsProfile.level.toInt().coerceAtLeast(0)
                            s.copy(
                                isCloudSyncing = false,
                                cloudError = null,
                                authProvider = fsProfile.authProvider.ifBlank { s.authProvider },
                                user = s.user.copy(
                                    id = fsProfile.effectiveUid().ifEmpty { currentUserId },
                                    name = fsProfile.effectiveName().ifEmpty { fallbackName },
                                    handle = fsProfile.handle.ifEmpty { s.user.handle },
                                    bio = fsProfile.bio,
                                    coins = fsProfile.coins,
                                    charmPoints = fsProfile.charm,
                                    winPoints = fsProfile.winPoints,
                                    charmLevel = level,
                                    winLevel = computeLevel(0L, fsProfile.winPoints),
                                    vipLevel = fsProfile.vipLevel.toInt().coerceAtLeast(0),
                                    familyName = fsProfile.familyName,
                                    cpPartnerName = fsProfile.cpPartnerName,
                                    receivedGiftCount = fsProfile.receivedGiftCount.toInt().coerceAtLeast(0),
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
            repo.observeLeaderboardUsers(currentUserId)
                .catch { error -> handleStreamError(error) }
                .collect { users ->
                    _uiState.update { s ->
                        val mappedOnline = users
                            .filter { it.effectiveUid() != currentUserId && it.online }
                            .take(20)
                            .mapIndexed { idx, fs ->
                                val pal = avatarPalette(idx)
                                val activeRoom = s.rooms.firstOrNull { room ->
                                    room.seats.any { it.occupant?.id == fs.effectiveUid() }
                                }
                                CommunityUser(
                                    id = fs.effectiveUid(),
                                    name = fs.effectiveName(),
                                    handle = fs.handle.ifEmpty { "@boxloop" },
                                    vipLevel = fs.vipLevel.toInt().coerceAtLeast(0),
                                    charmLevel = fs.level.toInt().coerceAtLeast(0),
                                    colorStart = pal.first,
                                    colorEnd = pal.second,
                                    statusText = "Online · LV.${fs.level}",
                                    activeRoomId = activeRoom?.id,
                                    activeRoomTitle = activeRoom?.title,
                                    isSpeaking = false,
                                    frameGold = fs.vipLevel >= 8L
                                )
                            }
                        s.copy(
                            liveUsers = users,
                            communityUsers = mappedOnline
                        )
                    }
                }
        }

        roomsJob?.cancel()
        roomsJob = viewModelScope.launch {
            repo.observeRooms(currentUserId)
                .catch { error -> handleStreamError(error) }
                .collect { fsRooms ->
                    val mappedLiveRooms = fsRooms.map { fs ->
                        roomHostIds[fs.roomId] = fs.hostId
                        mapFsRoomToUi(fs)
                    }
                    _uiState.update { s ->
                        s.copy(
                            liveRooms = fsRooms,
                            rooms = mappedLiveRooms,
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
                "Action blocked by security rules. Sign in or check permissions."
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
            val seatVip = (seatData?.get("vipLevel") as? Number)?.toInt() ?: 0
            val muted = (seatData?.get("muted") as? Boolean) ?: false
            val locked = (seatData?.get("locked") as? Boolean) ?: false
            val speaking = (seatData?.get("speaking") as? Boolean) ?: false
            val isSelf = !seatUid.isNullOrBlank() && seatUid == currentUserId
            val pal = avatarPalette(idx)
            val occupant = if (!seatUid.isNullOrBlank() && !isSelf) {
                CommunityUser(
                    id = seatUid,
                    name = seatName ?: "User",
                    handle = "@${(seatName ?: "user").lowercase().replace(" ", "")}",
                    vipLevel = seatVip,
                    charmLevel = 0,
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
        val realOccupiedCount = seats.count { it.isSelfSeated || it.occupant != null }
        val bgUri = fs.backgroundUrl?.takeIf { it.isNotBlank() } ?: localRoomBgCache[fs.roomId]
        return VoiceRoom(
            id = fs.roomId,
            title = fs.title.ifEmpty { "Voice Room" },
            hostName = fs.hostName.ifEmpty { "Host" },
            hostVip = fs.hostVip.toInt().coerceAtLeast(0),
            level = fs.roomLevel.toInt().coerceAtLeast(0),
            roomXp = fs.roomXp.coerceAtLeast(0L),
            onlineCount = realOccupiedCount,
            category = fs.category.ifEmpty { "Online" },
            gameType = fs.gameType.ifEmpty { "Parties" },
            tags = fs.tags,
            isPkActive = fs.pkActive,
            pkScoreLeft = fs.pkScoreLeft.toInt(),
            pkScoreRight = fs.pkScoreRight.toInt(),
            themeStyle = style,
            announcement = fs.announcement,
            seats = seats,
            customBgUri = bgUri,
            isOwnedByMe = fs.hostId == currentUserId,
            isJoined = seats.any { it.isSelfSeated },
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
                    "vipLevel" to self.vipLevel.toLong().coerceAtLeast(0L),
                    "muted" to seat.isMuted,
                    "locked" to seat.isLocked,
                    "speaking" to seat.isSpeaking
                )
            } else if (seat.occupant != null) {
                result[seat.index.toString()] = mapOf(
                    "userId" to seat.occupant.id,
                    "name" to seat.occupant.name.take(40),
                    "avatarUrl" to null,
                    "vipLevel" to seat.occupant.vipLevel.toLong().coerceAtLeast(0L),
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
        if (roomId.isBlank()) return
        val targetRoom = _uiState.value.rooms.find { it.id == roomId } ?: run {
            showToast("Room not found or no longer active.")
            return
        }
        _uiState.update { state ->
            state.copy(
                activeRoomId = targetRoom.id,
                activeChatId = null,
                showStandaloneRanking = false,
                showStandaloneFamily = false,
                vipEntryBanner = null,
                isMicMuted = true
            )
        }

        viewModelScope.launch {
            audioController.joinChannel(
                roomId = targetRoom.id,
                localUserId = currentUserId,
                initialSeatIndex = targetRoom.seats.firstOrNull { it.isSelfSeated }?.index
            )
        }

        startRoomListeners(targetRoom.id)
    }

    private fun startRoomListeners(roomId: String) {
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
                    val mapped = fsMsgs.map { mapFsMessageToUi(it) }
                    _uiState.update { s ->
                        s.copy(roomMessages = s.roomMessages + (roomId to mapped))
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
                        triggerGiftOverlayFromEvent(roomId, fresh)
                    }
                }
        }
    }

    private fun triggerGiftOverlayFromEvent(roomId: String, event: FsGiftEvent) {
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
        val ticker = GlobalTickerItem(
            id = event.docId.ifEmpty { animId.toString() },
            senderName = event.senderName,
            giftName = event.giftName,
            giftEmoji = event.giftEmoji,
            roomId = roomId,
            valueText = formatCompact(event.price * event.quantity)
        )
        _uiState.update { s ->
            val updatedTickers = (listOf(ticker) + s.liveTickerItems).take(10)
            s.copy(
                activeGiftAnimation = anim,
                liveTickerItems = updatedTickers,
                tickerIndex = 0,
                vipEntryBanner = if (matchedGift.isLuxury) {
                    "${event.senderName} sent ${matchedGift.name} ×${event.quantity}"
                } else null
            )
        }
        viewModelScope.launch {
            delay(3200L)
            _uiState.update { s ->
                if (s.activeGiftAnimation?.id == animId) s.copy(activeGiftAnimation = null, vipEntryBanner = null) else s
            }
        }
    }

    private fun mapFsMessageToUi(fs: FsRoomMessage): RoomMessage {
        val kind = MessageKind.entries.find { it.name == fs.kind } ?: MessageKind.CHAT
        return RoomMessage(
            id = fs.docId.ifEmpty { UUID.randomUUID().toString() },
            senderName = fs.senderName.ifEmpty { "User" },
            vipLevel = fs.vipLevel.toInt().coerceAtLeast(0),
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
        viewModelScope.launch { audioController.leaveChannel() }
        _uiState.update { it.copy(activeRoomId = null, vipEntryBanner = null) }
    }

    fun createRoom(title: String, category: String, tag: String) {
        val cleanTitle = title.trim().ifEmpty { "${_uiState.value.user.name}'s Room" }
        val newId = listOf("BX", "LP", "VX", "NX").random() + (100..999).random()
        val me = _uiState.value.user
        val theme = RoomThemeStyle.entries.random()
        val announcement = "Welcome to $cleanTitle! Tap any + seat to join."
        val room = VoiceRoom(
            id = newId,
            title = cleanTitle,
            hostName = me.name,
            hostVip = me.vipLevel,
            level = 0,
            roomXp = 0L,
            onlineCount = 0,
            category = category,
            gameType = if (category == "Games") tag else "Parties",
            tags = listOf(tag),
            themeStyle = theme,
            announcement = announcement,
            seats = BoxloopCatalog.emptyTenSeats(),
            isOwnedByMe = true,
            isJoined = false,
            inviteUrl = "https://boxloop.app/r/$newId"
        )
        roomHostIds[newId] = currentUserId
        _uiState.update { it.copy(rooms = listOf(room) + it.rooms) }
        openRoom(newId)

        val repo = repository
        if (repo != null && !isGuestMode) {
            viewModelScope.launch {
                repo.createRoom(
                    roomId = newId,
                    title = cleanTitle,
                    hostName = me.name,
                    hostVip = me.vipLevel.toLong().coerceAtLeast(0L),
                    category = category,
                    gameType = if (category == "Games") tag else "Parties",
                    tags = listOf(tag),
                    themeStyle = theme.name,
                    announcement = announcement
                ).onFailure { showToast(userFriendlyError(it)) }
                    .onSuccess { showToast("Room \"$cleanTitle\" is live!") }
            }
        } else {
            showToast("Room \"$cleanTitle\" created locally (Guest mode)")
        }
    }

    fun toggleSpeaker() {
        val next = !_uiState.value.isSpeakerOn
        _uiState.update { it.copy(isSpeakerOn = next) }
        viewModelScope.launch { audioController.setSpeakerOn(next) }
    }

    fun toggleMic() {
        val activeId = _uiState.value.activeRoomId
        var updatedSeats: List<VoiceSeat>? = null
        var nextMuted = true
        _uiState.update { state ->
            nextMuted = !state.isMicMuted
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
        viewModelScope.launch { audioController.setMicMuted(nextMuted) }
        if (activeId != null && updatedSeats != null && isLiveRoom(activeId)) {
            syncSeatsToFirestore(activeId, updatedSeats!!)
        }
    }

    fun toggleSeatClaim(seatIndex: Int) {
        val roomId = _uiState.value.activeRoomId ?: return
        var updatedSeats: List<VoiceSeat>? = null
        var newSeatIdx: Int? = null
        _uiState.update { state ->
            val updatedRooms = state.rooms.map { room ->
                if (room.id != roomId) room
                else {
                    val target = room.seats.getOrNull(seatIndex) ?: return@map room
                    val nextSeats = if (target.isSelfSeated) {
                        newSeatIdx = null
                        room.seats.map {
                            if (it.index == seatIndex) it.copy(isSelfSeated = false, isSpeaking = false, isMuted = false) else it
                        }
                    } else if (target.occupant == null && !target.isLocked) {
                        newSeatIdx = seatIndex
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
                    room.copy(
                        seats = nextSeats,
                        onlineCount = nextSeats.count { it.isSelfSeated || it.occupant != null },
                        isJoined = nextSeats.any { it.isSelfSeated }
                    )
                }
            }
            state.copy(rooms = updatedRooms)
        }
        viewModelScope.launch { audioController.switchSeat(newSeatIdx) }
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
                        room.copy(
                            seats = nextSeats,
                            onlineCount = nextSeats.count { it.isSelfSeated || it.occupant != null }
                        )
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
        bumpDailyTaskProgress(0.05f)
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
        bumpDailyTaskProgress(0.03f)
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
            val current = state.roomMessages[roomId] ?: emptyList()
            state.copy(roomMessages = state.roomMessages + (roomId to (current + msg).takeLast(80)))
        }
    }

    fun selectTrack(track: MusicTrack?) {
        _uiState.update { it.copy(currentTrack = track, isMusicPlaying = track != null) }
    }

    fun toggleMusicPlayback() {
        _uiState.update { state ->
            if (state.currentTrack == null) {
                state.copy(currentTrack = BoxloopCatalog.musicTracks.first(), isMusicPlaying = true)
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
            showToast("Need ${formatCompact(totalCost)} coins!")
            return
        }

        val isSelf = recipientName == "You" || recipientName == state.user.name
        val totalCharm = gift.charmBoost * quantity
        val targetUid = if (isSelf) {
            currentUserId
        } else {
            state.activeRoom?.seats?.firstOrNull { it.occupant?.name == recipientName }?.occupant?.id
                ?: state.liveUsers.firstOrNull { it.effectiveName() == recipientName }?.effectiveUid()
                ?: run {
                    showToast("Recipient is not online.")
                    return
                }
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
            val nextCharm = s.user.charmPoints + if (isSelf) totalCharm else 0L
            val nextWin = s.user.winPoints + (totalCharm / 4L).coerceAtLeast(0L)
            val nextLevel = computeLevel(nextCharm, nextWin)
            val updatedUser = s.user.copy(
                coins = nextCoins,
                charmPoints = nextCharm,
                winPoints = nextWin,
                charmLevel = nextLevel,
                winLevel = computeLevel(0L, nextWin),
                receivedGiftCount = s.user.receivedGiftCount + if (isSelf) quantity else 0
            )

            val updatedRooms = s.activeRoomId?.let { rid ->
                s.rooms.map { room ->
                    if (room.id != rid) room
                    else {
                        val nextXp = room.roomXp + totalCharm.coerceAtLeast(50L)
                        room.copy(
                            roomXp = nextXp,
                            level = (nextXp / 100_000L).toInt().coerceIn(0, 100),
                            pkScoreLeft = if (room.isPkActive) room.pkScoreLeft + (totalCharm / 10L).toInt() else room.pkScoreLeft
                        )
                    }
                }
            } ?: s.rooms

            val ticker = GlobalTickerItem(
                id = animId.toString(),
                senderName = s.user.name,
                giftName = gift.name,
                giftEmoji = gift.emoji,
                roomId = s.activeRoomId.orEmpty(),
                valueText = formatCompact(totalCost)
            )

            s.copy(
                user = updatedUser,
                gifts = updatedGifts,
                rooms = updatedRooms,
                liveTickerItems = (listOf(ticker) + s.liveTickerItems).take(10),
                dailyTaskProgress = (s.dailyTaskProgress + 0.1f).coerceAtMost(1f),
                isGiftDrawerOpen = false,
                activeGiftAnimation = anim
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
        val cleanNotice = announcement.trim()
        val cleanBg = backgroundUrl?.trim()?.takeIf { it.isNotEmpty() }

        if (cleanBg != null) localRoomBgCache[roomId] = cleanBg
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
                    .onSuccess { showToast("Room settings saved!") }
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
        val cleanBio = bio.trim()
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
                repo.updateUserProfile(cleanName, cleanBio, avatarUrl = cleanAvatar)
                    .onSuccess { showToast("Profile synced!") }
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
        showToast("Create or join a real family clan first.")
    }

    fun claimFamilyMilestone(milestoneId: String) {
        showToast("Reach the milestone with real clan activity first.")
    }

    fun claimFamilyTask(taskId: String) {
        val task = _uiState.value.family.tasks.find { it.id == taskId } ?: return
        if (task.isClaimed || task.progress < task.target) {
            showToast("Complete this task first!")
            return
        }
        _uiState.update { s ->
            val nextWin = s.user.winPoints + 500L
            s.copy(
                user = s.user.copy(
                    coins = s.user.coins + task.rewardCoins,
                    winPoints = nextWin,
                    charmLevel = computeLevel(s.user.charmPoints, nextWin),
                    winLevel = computeLevel(0L, nextWin)
                ),
                family = s.family.copy(
                    tasks = s.family.tasks.map { if (it.id == taskId) it.copy(isClaimed = true) else it }
                ),
                dailyTaskProgress = (s.dailyTaskProgress + 0.25f).coerceAtMost(1f)
            )
        }
        val repo = repository
        if (repo != null && !isGuestMode) {
            viewModelScope.launch { repo.awardRewards(task.rewardCoins, 0L, 500L) }
        }
        persistGuestIfNeeded()
        showToast("Claimed ${task.rewardLabel}!")
    }

    fun spinFamilyGacha() {
        showToast("No gacha cards available yet.")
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
                    charmLevel = computeLevel(nextCharm, nextWin),
                    winLevel = computeLevel(0L, nextWin)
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
            lastMessage = "No messages yet",
            timestamp = "Now",
            unreadCount = 0,
            colorStart = Color(0xFF7C3AED),
            colorEnd = Color(0xFF38BDF8),
            messages = emptyList()
        )
        _uiState.update { it.copy(chats = listOf(thread) + it.chats, activeChatId = id) }
    }

    fun updateFamilyMotto(motto: String) {
        _uiState.update { it.copy(family = it.family.copy(motto = motto.trim())) }
        showToast("Motto updated")
    }

    suspend fun onSignOutPrepare() {
        profileJob?.cancel()
        leaderboardJob?.cancel()
        roomsJob?.cancel()
        roomMessagesJob?.cancel()
        roomGiftsJob?.cancel()
        gameStateJob?.cancel()
        audioController.leaveChannel()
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
        ((charm / 25_000L) + (win / 10_000L)).toInt().coerceIn(0, 200)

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
        audioStateJob?.cancel()
        audioController.release()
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
