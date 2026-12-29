package com.example.data

import androidx.compose.ui.graphics.Color
import com.example.model.*

/**
 * Static feature catalogs only (gifts, emotes, mini-games, music tracks).
 * Contains ZERO fake users, bots, dummy messages, fake rooms, fake rankings, or fake seat occupants.
 */
object BoxloopCatalog {

    val defaultNewUser = UserProfile(
        id = "",
        name = "Boxloop User",
        handle = "@user.box",
        vipLevel = 0,
        age = 0,
        gender = "",
        country = "",
        flagEmoji = "",
        bio = "",
        charmLevel = 0,
        winLevel = 0,
        charmPoints = 0L,
        winPoints = 0L,
        coins = 10_000L,
        followers = 0,
        following = 0,
        familyName = "",
        familyLevel = 0,
        cpPartnerName = null,
        avatarColorStart = Color(0xFF7C3AED),
        avatarColorEnd = Color(0xFFEC4899),
        receivedGiftCount = 0,
        winStreak = 0
    )

    val emptyFamilyClan = FamilyClan(
        name = "No Family Yet",
        tag = "—",
        level = 0,
        memberCount = 0,
        maxMembers = 120,
        weeklyRank = 0,
        activeness = 0L,
        activenessTarget = 50_000L,
        treasuryCoins = 0L,
        gachaCards = 0,
        motto = "Create or join a real family clan with your friends.",
        milestones = listOf(
            FamilyMilestone("ms1", "50K", 50_000L, "10K Coins", isClaimed = false),
            FamilyMilestone("ms2", "100K", 100_000L, "25K + Frame", isClaimed = false),
            FamilyMilestone("ms3", "500K", 500_000L, "Gacha ×2", isClaimed = false)
        ),
        members = emptyList(),
        tasks = listOf(
            FamilyTask("ft1", "Send First Gift", "Send 1 gift inside any live voice room", 0, 1, "2K Coins", 2_000L, isClaimed = false),
            FamilyTask("ft2", "Join a Voice Room", "Enter a room and take a mic seat", 0, 1, "1K Coins", 1_000L, isClaimed = false),
            FamilyTask("ft3", "Play a Mini-Game", "Complete 1 round in Arcade", 0, 1, "1K Coins", 1_000L, isClaimed = false)
        ),
        news = emptyList()
    )

    val arcadeGames = listOf(
        ArcadeGame("g1", "Space Mafia", "Multiplayer", "GAME", Color(0xFF4C1D95), Color(0xFFEC4899), "🛸", ""),
        ArcadeGame("g2", "Taal Rush", "Rhythm", "MUSIC", Color(0xFF6D28D9), Color(0xFF38BDF8), "🎵", ""),
        ArcadeGame("g3", "Carrom", "Classic", "BOARD", Color(0xFF92400E), Color(0xFFF5C542), "🎯", ""),
        ArcadeGame("g4", "Ludo", "2–4 Players", "DICE", Color(0xFF1E3A8A), Color(0xFF8B5CF6), "🎲", ""),
        ArcadeGame("g5", "Chess", "Tactics", "PRO", Color(0xFF1F2937), Color(0xFFA855F7), "♟️", "")
    )

    val musicTracks = listOf(
        MusicTrack("m1", "Neon Drift (Lo-Fi Mix)", "Ambient Queue", "3:18"),
        MusicTrack("m2", "Midnight Loop Theme", "Room Audio", "2:54"),
        MusicTrack("m3", "Purple Rain Synth", "Synthwave", "4:02"),
        MusicTrack("m4", "Velvet Bassline", "Chill Mix", "3:41")
    )

    val gifts = listOf(
        // Gift tab
        GiftItem("g_pixel", "Pixel Heart", 200L, 200L, "💜", "HOT", GiftTab.GIFT, Color(0xFFA855F7), Color(0xFFEC4899)),
        GiftItem("g_rose", "Neon Rose", 500L, 520L, "🌹", "CP", GiftTab.GIFT, Color(0xFFEC4899), Color(0xFFF43F5E)),
        GiftItem("g_mic", "Golden Mic", 2_500L, 2_800L, "🎤", "VOICE", GiftTab.GIFT, Color(0xFFF5C542), Color(0xFF7C3AED)),
        GiftItem("g_frost", "Frost Potion", 10_000L, 12_000L, "🧪", "EVENT", GiftTab.GIFT, Color(0xFF38BDF8), Color(0xFF7C3AED), isLuxury = true),
        GiftItem("g_snow", "Snow Globe", 50_000L, 62_000L, "🔮", "LUXURY", GiftTab.GIFT, Color(0xFF818CF8), Color(0xFFC084FC), isLuxury = true),
        GiftItem("g_throne", "Shadow Throne", 150_000L, 180_000L, "👑", "EPIC", GiftTab.GIFT, Color(0xFF7C3AED), Color(0xFFF5C542), isLuxury = true),
        GiftItem("g_dragon", "Cyber Dragon", 500_000L, 650_000L, "🐉", "MYTHIC", GiftTab.GIFT, Color(0xFFD946EF), Color(0xFFF5C542), isLuxury = true),
        GiftItem("g_castle", "Galaxy Castle", 1_000_000L, 1_400_000L, "🏰", "LEGEND", GiftTab.GIFT, Color(0xFF6366F1), Color(0xFFF5C542), isLuxury = true),

        // Market tab
        GiftItem("mk_frame", "Void Halo Frame", 15_000L, 15_000L, "🪐", "7 DAYS", GiftTab.MARKET, Color(0xFF7C3AED), Color(0xFF38BDF8)),
        GiftItem("mk_car", "Hyper Coupe", 80_000L, 95_000L, "🏎️", "ENTRY", GiftTab.MARKET, Color(0xFFEC4899), Color(0xFFF59E0B), isLuxury = true),
        GiftItem("mk_crown", "Imperial Crest", 40_000L, 48_000L, "🛡️", "VIP", GiftTab.MARKET, Color(0xFFF5C542), Color(0xFFD97706)),
        GiftItem("mk_wings", "Astral Wings", 120_000L, 140_000L, "🪽", "RARE", GiftTab.MARKET, Color(0xFFC084FC), Color(0xFF818CF8), isLuxury = true),

        // Meme tab
        GiftItem("mm_fire", "Lit Mic", 100L, 100L, "🔥", "MEME", GiftTab.MEME, Color(0xFFF97316), Color(0xFFEF4444)),
        GiftItem("mm_clown", "Plot Twist", 150L, 150L, "🤡", "FUN", GiftTab.MEME, Color(0xFFEC4899), Color(0xFFA855F7)),
        GiftItem("mm_sung", "Boss Mode", 300L, 300L, "😎", "SWAG", GiftTab.MEME, Color(0xFF7C3AED), Color(0xFF06B6D4)),
        GiftItem("mm_gg", "Instant GG", 250L, 250L, "🎮", "GAME", GiftTab.MEME, Color(0xFF22C55E), Color(0xFF7C3AED)),

        // Package (starts empty at 0 owned for new accounts)
        GiftItem("pk_potion", "Frost Potion", 0L, 12_000L, "🧪", "BAG", GiftTab.PACKAGE, Color(0xFF38BDF8), Color(0xFF7C3AED), isLuxury = true, ownedCount = 0),
        GiftItem("pk_heart", "Pixel Heart", 0L, 200L, "💜", "BAG", GiftTab.PACKAGE, Color(0xFFA855F7), Color(0xFFEC4899), ownedCount = 0),
        GiftItem("pk_globe", "Snow Globe", 0L, 62_000L, "🔮", "BAG", GiftTab.PACKAGE, Color(0xFF818CF8), Color(0xFFC084FC), isLuxury = true, ownedCount = 0)
    )

    val emoteStickers = listOf(
        "🐱", "😸", "😻", "😹", "🙀", "🐾",
        "🔥", "💜", "😂", "👑", "🎉", "🫶",
        "🚀", "💎", "😎", "🎵", "⚡", "🥳"
    )

    val achievements = listOf(
        AchievementBadge("a1", "First Room", "🎙️", "Host your first live voice room", Color(0xFF7C3AED), Color(0xFFA855F7), unlocked = false),
        AchievementBadge("a2", "Rising Charm", "✨", "Reach 10,000 Charm points", Color(0xFFC084FC), Color(0xFFEC4899), unlocked = false),
        AchievementBadge("a3", "VIP Starter", "👑", "Unlock VIP Level 1+", Color(0xFFF5C542), Color(0xFFD97706), unlocked = false),
        AchievementBadge("a4", "Arcade Pro", "🎮", "Win a multiplayer game match", Color(0xFF38BDF8), Color(0xFF6366F1), unlocked = false)
    )

    fun emptyTenSeats(): List<VoiceSeat> = (0..9).map { idx ->
        VoiceSeat(
            index = idx,
            role = when (idx) {
                0 -> SeatRole.HOST
                1 -> SeatRole.PARTNER
                else -> SeatRole.GUEST
            }
        )
    }
}
