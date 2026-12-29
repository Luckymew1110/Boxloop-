package com.example.model

import androidx.compose.ui.graphics.Color

enum class NavTab(val label: String) {
    HOME("Home"),
    ROOMS("Rooms"),
    CHAT("Chat"),
    DISCOVER("Discover"),
    PROFILE("Profile")
}

enum class DiscoverSection(val label: String) {
    RANKING("Ranking"),
    FAMILY("Family"),
    EVENTS("Events")
}

enum class RoomThemeStyle {
    NEBULA_STAGE,
    VELVET_LOUNGE,
    CYBER_ROOFTOP,
    AURORA_CASTLE,
    GOLD_ARENA,
    MIDNIGHT_LAGOON
}

enum class SeatRole {
    HOST,
    PARTNER,
    GUEST
}

enum class GiftTab(val label: String) {
    GIFT("Gift"),
    MARKET("Market"),
    MEME("Meme"),
    PACKAGE("Package")
}

enum class RankCategory(val label: String) {
    POPULARITY("Popularity"),
    VIP("VIP"),
    ROOM("Room"),
    BFF("BFF"),
    CP("CP"),
    FAMILY("Family")
}

enum class RankTimeFilter(val label: String) {
    TODAY("Today"),
    YESTERDAY("Yesterday"),
    WEEKLY("Weekly"),
    ANNUAL("Annual"),
    GLOBAL("Global")
}

enum class FamilyTab(val label: String) {
    PROFILE("Profile"),
    TASKS("Tasks"),
    MEMBERS("Members"),
    NEWS("News"),
    MANAGE("Manage")
}

enum class DonationMode(val label: String) {
    GOLD("Gold Donation"),
    ACTIVITY("Activity Donation")
}

enum class MessageKind {
    PINNED_WELCOME,
    ADMIN_NOTICE,
    ENTRY_LOG,
    CHAT,
    EMOTE,
    GIFT_ALERT,
    DICE_ROLL
}

data class UserProfile(
    val id: String,
    val name: String,
    val handle: String,
    val vipLevel: Int,
    val age: Int,
    val gender: String,
    val country: String,
    val flagEmoji: String,
    val bio: String,
    val charmLevel: Int,
    val winLevel: Int,
    val charmPoints: Long,
    val winPoints: Long,
    val coins: Long,
    val followers: Int,
    val following: Int,
    val familyName: String,
    val familyLevel: Int,
    val cpPartnerName: String?,
    val avatarColorStart: Color,
    val avatarColorEnd: Color,
    val customAvatarUri: String? = null,
    val customCoverUri: String? = null,
    val receivedGiftCount: Int = 0,
    val winStreak: Int = 0
)

data class CommunityUser(
    val id: String,
    val name: String,
    val handle: String,
    val vipLevel: Int,
    val charmLevel: Int,
    val colorStart: Color,
    val colorEnd: Color,
    val statusText: String,
    val activeRoomId: String? = null,
    val activeRoomTitle: String? = null,
    val isSpeaking: Boolean = false,
    val isMuted: Boolean = false,
    val frameGold: Boolean = false
)

data class VoiceSeat(
    val index: Int, // 0 = Host, 1 = Partner/CP, 2..9 = Guest seats (exact 10 seats)
    val role: SeatRole,
    val occupant: CommunityUser? = null,
    val isSelfSeated: Boolean = false,
    val isMuted: Boolean = false,
    val isLocked: Boolean = false,
    val isSpeaking: Boolean = false,
    val seatCharm: Long = 0L
)

data class VoiceRoom(
    val id: String,
    val title: String,
    val hostName: String,
    val hostVip: Int,
    val level: Int = 0,
    val roomXp: Long = 0L,
    val onlineCount: Int = 0,
    val category: String,
    val gameType: String,
    val tags: List<String>,
    val isPkActive: Boolean = false,
    val pkScoreLeft: Int = 0,
    val pkScoreRight: Int = 0,
    val themeStyle: RoomThemeStyle,
    val announcement: String,
    val seats: List<VoiceSeat>,
    val customBgUri: String? = null,
    val isOwnedByMe: Boolean = false,
    val isJoined: Boolean = false,
    val inviteUrl: String = "https://boxloop.app/r/$id"
)

data class RoomMessage(
    val id: String,
    val senderName: String,
    val vipLevel: Int,
    val text: String,
    val kind: MessageKind,
    val badgeColor: Color? = null,
    val giftValue: Long? = null,
    val emojiLarge: String? = null
)

data class GiftItem(
    val id: String,
    val name: String,
    val price: Long,
    val charmBoost: Long,
    val emoji: String,
    val badge: String?,
    val category: GiftTab,
    val accentStart: Color,
    val accentEnd: Color,
    val isLuxury: Boolean = false,
    val ownedCount: Int = 0
)

data class ActiveGiftAnimation(
    val id: Long,
    val senderName: String,
    val recipientName: String,
    val gift: GiftItem,
    val quantity: Int,
    val isSelfGift: Boolean
)

data class GlobalTickerItem(
    val id: String,
    val senderName: String,
    val giftName: String,
    val giftEmoji: String,
    val roomId: String,
    val valueText: String
)

data class ArcadeGame(
    val id: String,
    val title: String,
    val playersOnline: String,
    val tag: String,
    val colorStart: Color,
    val colorEnd: Color,
    val emoji: String,
    val roomId: String
)

data class MusicTrack(
    val id: String,
    val title: String,
    val artist: String,
    val duration: String
)

data class LeaderboardEntry(
    val rank: Int,
    val name: String,
    val subtitle: String,
    val vipLevel: Int,
    val points: Long,
    val delta: String,
    val colorStart: Color,
    val colorEnd: Color,
    val badgeText: String? = null
)

data class FamilyMilestone(
    val id: String,
    val targetLabel: String,
    val targetPoints: Long,
    val rewardText: String,
    val isClaimed: Boolean = false
)

data class FamilyMember(
    val id: String,
    val name: String,
    val role: String, // Leader, Deputy, Admin, Member
    val vipLevel: Int,
    val weeklyGold: Long,
    val totalGold: Long,
    val weeklyActivity: Long,
    val totalActivity: Long,
    val colorStart: Color,
    val colorEnd: Color,
    val isOnline: Boolean
)

data class FamilyTask(
    val id: String,
    val title: String,
    val subtitle: String,
    val progress: Int,
    val target: Int,
    val rewardLabel: String,
    val rewardCoins: Long,
    val isClaimed: Boolean = false
)

data class FamilyNewsItem(
    val id: String,
    val title: String,
    val timeAgo: String,
    val badge: String
)

data class FamilyClan(
    val name: String,
    val tag: String,
    val level: Int,
    val memberCount: Int,
    val maxMembers: Int,
    val weeklyRank: Int,
    val activeness: Long,
    val activenessTarget: Long,
    val treasuryCoins: Long,
    val gachaCards: Int,
    val motto: String,
    val milestones: List<FamilyMilestone>,
    val members: List<FamilyMember>,
    val tasks: List<FamilyTask>,
    val news: List<FamilyNewsItem>
)

data class ChatMessage(
    val id: String,
    val senderName: String,
    val text: String,
    val timestamp: String,
    val isMe: Boolean,
    val roomInviteId: String? = null,
    val roomInviteTitle: String? = null,
    val isGiftLog: Boolean = false
)

data class ChatThread(
    val id: String,
    val title: String,
    val lastMessage: String,
    val timestamp: String,
    val unreadCount: Int,
    val isPinnedFamily: Boolean = false,
    val isGroup: Boolean = false,
    val hasGiftLog: Boolean = false,
    val roomInviteTag: String? = null,
    val liveRoomId: String? = null,
    val liveRoomTitle: String? = null,
    val colorStart: Color,
    val colorEnd: Color,
    val messages: List<ChatMessage>
)

data class AchievementBadge(
    val id: String,
    val title: String,
    val emoji: String,
    val description: String,
    val colorStart: Color,
    val colorEnd: Color,
    val unlocked: Boolean = true
)

data class InventoryItem(
    val id: String,
    val name: String,
    val type: String,
    val emoji: String,
    val expiry: String,
    val equipped: Boolean = false
)
