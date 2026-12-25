package com.example.viewmodel

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.MockData
import com.example.model.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.random.Random

data class BoxloopUiState(
    val selectedTab: NavTab = NavTab.HOME,
    val discoverSection: DiscoverSection = DiscoverSection.RANKING,
    val user: UserProfile = MockData.currentUser,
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

class BoxloopViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(BoxloopUiState())
    val uiState: StateFlow<BoxloopUiState> = _uiState.asStateFlow()

    init {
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
        _uiState.update { state ->
            val targetRoom = state.rooms.find { it.id == roomId } ?: state.rooms.first()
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
        viewModelScope.launch {
            delay(3600L)
            _uiState.update { it.copy(vipEntryBanner = null) }
        }
    }

    fun leaveRoomScreen() {
        _uiState.update { it.copy(activeRoomId = null) }
    }

    fun createRoom(title: String, category: String, tag: String) {
        val cleanTitle = title.trim().ifEmpty { "${_uiState.value.user.name}'s Lounge" }
        val newId = listOf("BX", "LP", "VX", "NX").random() + (100..999).random()
        val me = _uiState.value.user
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
            themeStyle = RoomThemeStyle.entries.random(),
            announcement = "Welcome to $cleanTitle! Grab a seat and vibe with us.",
            seats = seats,
            isOwnedByMe = true,
            isJoined = true,
            inviteUrl = "https://boxloop.app/r/$newId"
        )
        _uiState.update { it.copy(rooms = listOf(room) + it.rooms) }
        openRoom(newId)
        showToast("Room \"$cleanTitle\" created!")
    }

    fun toggleSpeaker() {
        _uiState.update { it.copy(isSpeakerOn = !it.isSpeakerOn) }
    }

    fun toggleMic() {
        _uiState.update { state ->
            val nextMuted = !state.isMicMuted
            val activeId = state.activeRoomId
            val updatedRooms = if (activeId != null) {
                state.rooms.map { room ->
                    if (room.id == activeId) {
                        room.copy(
                            seats = room.seats.map { seat ->
                                if (seat.isSelfSeated) seat.copy(isMuted = nextMuted, isSpeaking = !nextMuted) else seat
                            }
                        )
                    } else room
                }
            } else state.rooms
            state.copy(isMicMuted = nextMuted, rooms = updatedRooms)
        }
    }

    fun toggleSeatClaim(seatIndex: Int) {
        val roomId = _uiState.value.activeRoomId ?: return
        _uiState.update { state ->
            val updatedRooms = state.rooms.map { room ->
                if (room.id != roomId) room
                else {
                    val target = room.seats.getOrNull(seatIndex) ?: return@map room
                    if (target.isSelfSeated) {
                        // Leave seat
                        room.copy(
                            seats = room.seats.map { if (it.index == seatIndex) it.copy(isSelfSeated = false, isSpeaking = false, isMuted = false) else it }
                        )
                    } else if (target.occupant == null && !target.isLocked) {
                        // Move self from previous seat to this seat
                        room.copy(
                            seats = room.seats.map {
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
                        )
                    } else room
                }
            }
            state.copy(rooms = updatedRooms)
        }
    }

    fun toggleSeatLock(seatIndex: Int) {
        val roomId = _uiState.value.activeRoomId ?: return
        _uiState.update { state ->
            state.copy(
                rooms = state.rooms.map { room ->
                    if (room.id != roomId) room
                    else room.copy(
                        seats = room.seats.map {
                            if (it.index == seatIndex) it.copy(isLocked = !it.isLocked) else it
                        }
                    )
                }
            )
        }
    }

    fun kickSeatOccupant(seatIndex: Int) {
        val roomId = _uiState.value.activeRoomId ?: return
        _uiState.update { state ->
            state.copy(
                rooms = state.rooms.map { room ->
                    if (room.id != roomId) room
                    else room.copy(
                        seats = room.seats.map {
                            if (it.index == seatIndex) it.copy(occupant = null, isSelfSeated = false, isSpeaking = false) else it
                        }
                    )
                }
            )
        }
        showToast("Seat #${seatIndex + 1} cleared")
    }

    fun sendRoomChat(text: String) {
        val clean = text.trim()
        val roomId = _uiState.value.activeRoomId ?: return
        if (clean.isEmpty()) return
        val user = _uiState.value.user
        val msg = RoomMessage(
            id = UUID.randomUUID().toString(),
            senderName = user.name,
            vipLevel = user.vipLevel,
            text = clean,
            kind = MessageKind.CHAT
        )
        appendRoomMessage(roomId, msg)
    }

    fun sendRoomEmote(emoji: String) {
        val roomId = _uiState.value.activeRoomId ?: return
        val user = _uiState.value.user
        val msg = RoomMessage(
            id = UUID.randomUUID().toString(),
            senderName = user.name,
            vipLevel = user.vipLevel,
            text = "sent an emote",
            kind = MessageKind.EMOTE,
            emojiLarge = emoji
        )
        appendRoomMessage(roomId, msg)
    }

    fun rollDiceInRoom() {
        val roomId = _uiState.value.activeRoomId ?: return
        val roll = Random.nextInt(1, 7)
        val user = _uiState.value.user
        val msg = RoomMessage(
            id = UUID.randomUUID().toString(),
            senderName = user.name,
            vipLevel = user.vipLevel,
            text = "rolled a 🎲 $roll!",
            kind = MessageKind.DICE_ROLL
        )
        appendRoomMessage(roomId, msg)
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
            showToast("Need ${formatCompact(totalCost)} coins! Top up or claim tasks.")
            return
        }

        val isSelf = recipientName == "You" || recipientName == state.user.name
        val totalCharm = gift.charmBoost * quantity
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

            val updatedUser = s.user.copy(
                coins = s.user.coins - totalCost,
                charmPoints = s.user.charmPoints + if (isSelf) totalCharm else totalCharm / 5,
                winPoints = s.user.winPoints + totalCharm / 4,
                charmLevel = s.user.charmLevel + if (totalCharm >= 500_000L) 1 else 0,
                receivedGiftCount = s.user.receivedGiftCount + if (isSelf) quantity else 0
            )

            val updatedRooms = s.activeRoomId?.let { rid ->
                s.rooms.map { room ->
                    if (room.id != rid) room
                    else room.copy(
                        pkScoreLeft = if (room.isPkActive) room.pkScoreLeft + (totalCharm / 10).toInt().coerceAtLeast(100) else room.pkScoreLeft
                    )
                }
            } ?: s.rooms

            s.copy(
                user = updatedUser,
                gifts = updatedGifts,
                rooms = updatedRooms,
                isGiftDrawerOpen = false,
                activeGiftAnimation = anim,
                vipEntryBanner = if (gift.isLuxury) "${s.user.name} sent ${gift.name} ×$quantity!" else s.vipEntryBanner
            )
        }

        // Also log in active room chat if inside a room
        _uiState.value.activeRoomId?.let { rid ->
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

        viewModelScope.launch {
            delay(3200L)
            _uiState.update { s ->
                if (s.activeGiftAnimation?.id == animId) s.copy(activeGiftAnimation = null) else s
            }
        }
    }

    fun dismissGiftAnimation() {
        _uiState.update { it.copy(activeGiftAnimation = null) }
    }

    fun updateRoomCustomBg(uriString: String) {
        val roomId = _uiState.value.activeRoomId ?: return
        _uiState.update { state ->
            state.copy(
                rooms = state.rooms.map { if (it.id == roomId) it.copy(customBgUri = uriString) else it }
            )
        }
        showToast("Room background updated!")
    }

    fun updateRoomSettings(title: String, announcement: String) {
        val roomId = _uiState.value.activeRoomId ?: return
        _uiState.update { state ->
            state.copy(
                rooms = state.rooms.map {
                    if (it.id == roomId) it.copy(
                        title = title.trim().ifEmpty { it.title },
                        announcement = announcement.trim().ifEmpty { it.announcement }
                    ) else it
                }
            )
        }
        showToast("Room settings saved")
    }

    fun updateUserAvatar(uriString: String) {
        _uiState.update { it.copy(user = it.user.copy(customAvatarUri = uriString)) }
        showToast("Profile photo updated!")
    }

    fun updateUserCover(uriString: String) {
        _uiState.update { it.copy(user = it.user.copy(customCoverUri = uriString)) }
        showToast("Cover banner updated!")
    }

    fun updateProfileDetails(name: String, bio: String) {
        _uiState.update { state ->
            state.copy(
                user = state.user.copy(
                    name = name.trim().ifEmpty { state.user.name },
                    bio = bio.trim().ifEmpty { state.user.bio }
                )
            )
        }
        showToast("Profile updated!")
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
        showToast("Donated ${formatCompact(amount)} coins to VOID REIGN!")
    }

    fun claimFamilyMilestone(milestoneId: String) {
        _uiState.update { s ->
            val fam = s.family
            val ms = fam.milestones.find { it.id == milestoneId } ?: return@update s
            if (ms.isClaimed || fam.activeness < ms.targetPoints) return@update s
            s.copy(
                user = s.user.copy(coins = s.user.coins + 25_000L),
                family = fam.copy(
                    gachaCards = fam.gachaCards + 2,
                    milestones = fam.milestones.map { if (it.id == milestoneId) it.copy(isClaimed = true) else it }
                )
            )
        }
        showToast("Chest claimed! +25K Coins & +2 Gacha Cards")
    }

    fun claimFamilyTask(taskId: String) {
        val fam = _uiState.value.family
        val task = fam.tasks.find { it.id == taskId } ?: return
        if (task.isClaimed || task.progress < task.target) {
            showToast("Complete this milestone first!")
            return
        }
        _uiState.update { s ->
            s.copy(
                user = s.user.copy(coins = s.user.coins + task.rewardCoins),
                family = s.family.copy(
                    gachaCards = s.family.gachaCards + if (task.rewardLabel.contains("Gacha")) 2 else 0,
                    activeness = (s.family.activeness + 15_000L).coerceAtMost(s.family.activenessTarget),
                    tasks = s.family.tasks.map { if (it.id == taskId) it.copy(isClaimed = true) else it }
                ),
                dailyTaskProgress = (s.dailyTaskProgress + 0.12f).coerceAtMost(1f)
            )
        }
        showToast("Claimed ${task.rewardLabel}!")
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
            s.copy(
                user = s.user.copy(coins = s.user.coins + coins),
                family = s.family.copy(gachaCards = s.family.gachaCards - 1),
                gachaRewardText = label
            )
        }
    }

    fun dismissGachaReward() {
        _uiState.update { it.copy(gachaRewardText = null) }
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

    fun showToast(msg: String) {
        _uiState.update { it.copy(toastMessage = msg) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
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
