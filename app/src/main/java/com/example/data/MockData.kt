package com.example.data

import androidx.compose.ui.graphics.Color
import com.example.model.*

object MockData {

    val currentUser = UserProfile(
        id = "u_me",
        name = "Aarav Void",
        handle = "@aarav.box",
        vipLevel = 8,
        age = 24,
        gender = "M",
        country = "India",
        flagEmoji = "🇮🇳",
        bio = "Late-night beats, PK battles & neon vibes. Welcome to the Loop.",
        charmLevel = 27,
        winLevel = 19,
        charmPoints = 482_900L,
        winPoints = 194_300L,
        coins = 2_450_800L,
        followers = 1842,
        following = 294,
        familyName = "VOID REIGN",
        familyLevel = 9,
        cpPartnerName = "Meera Sky",
        avatarColorStart = Color(0xFF7C3AED),
        avatarColorEnd = Color(0xFFEC4899),
        receivedGiftCount = 2418,
        winStreak = 14
    )

    val communityUsers = listOf(
        CommunityUser(
            id = "u_ankit", name = "Ankit", handle = "@ankit.x", vipLevel = 10, charmLevel = 38,
            colorStart = Color(0xFFF59E0B), colorEnd = Color(0xFFEC4899),
            statusText = "Sent Shadow Throne", activeRoomId = "ETJ8H", activeRoomTitle = "Midnight Neon Lounge",
            isSpeaking = true, frameGold = true
        ),
        CommunityUser(
            id = "u_richard", name = "Richard", handle = "@rich.vip", vipLevel = 9, charmLevel = 34,
            colorStart = Color(0xFF7C3AED), colorEnd = Color(0xFF38BDF8),
            statusText = "Hosting PK Match", activeRoomId = "ETJ8H", activeRoomTitle = "Midnight Neon Lounge",
            isSpeaking = true, frameGold = true
        ),
        CommunityUser(
            id = "u_meera", name = "Meera Sky", handle = "@meerasky", vipLevel = 7, charmLevel = 29,
            colorStart = Color(0xFFEC4899), colorEnd = Color(0xFFA855F7),
            statusText = "Chilling in lounge", activeRoomId = "PK902", activeRoomTitle = "Velvet Beats 24/7",
            isSpeaking = false
        ),
        CommunityUser(
            id = "u_zoya", name = "Zoya", handle = "@zoya.fm", vipLevel = 6, charmLevel = 24,
            colorStart = Color(0xFF8B5CF6), colorEnd = Color(0xFFD946EF),
            statusText = "Playing Carrom", activeRoomId = "CRM44", activeRoomTitle = "Carrom Kings Cup",
            isSpeaking = true
        ),
        CommunityUser(
            id = "u_dev", name = "Dev Pulse", handle = "@devpulse", vipLevel = 9, charmLevel = 31,
            colorStart = Color(0xFF06B6D4), colorEnd = Color(0xFF6366F1),
            statusText = "DJing live set", activeRoomId = "SYN88", activeRoomTitle = "Synthwave Rooftop",
            isSpeaking = true, frameGold = true
        ),
        CommunityUser(
            id = "u_kabir", name = "Kabir", handle = "@kabir.gg", vipLevel = 5, charmLevel = 21,
            colorStart = Color(0xFF22C55E), colorEnd = Color(0xFF0EA5E9),
            statusText = "Space Mafia lobby", activeRoomId = "MAF11", activeRoomTitle = "Space Mafia Night",
            isSpeaking = false
        ),
        CommunityUser(
            id = "u_nyra", name = "Nyra Luxe", handle = "@nyra.luxe", vipLevel = 11, charmLevel = 42,
            colorStart = Color(0xFFF5C542), colorEnd = Color(0xFF9333EA),
            statusText = "VIP Party Room", activeRoomId = "BDY21", activeRoomTitle = "Nyra's B'Day Bash",
            isSpeaking = true, frameGold = true
        )
    )

    val liveTickerItems = listOf(
        GlobalTickerItem("t1", "Ankit", "Shadow Throne", "👑", "ETJ8H", "1.2M"),
        GlobalTickerItem("t2", "Nyra Luxe", "Galaxy Castle", "🏰", "BDY21", "1.0M"),
        GlobalTickerItem("t3", "VIP9 Richard", "Cyber Dragon", "🐉", "ETJ8H", "500K"),
        GlobalTickerItem("t4", "Dev Pulse", "Snow Globe", "🔮", "SYN88", "50K"),
        GlobalTickerItem("t5", "Meera Sky", "Frost Potion", "🧪", "PK902", "10K")
    )

    val arcadeGames = listOf(
        ArcadeGame("g1", "Space Mafia", "4.2K live", "HOT", Color(0xFF4C1D95), Color(0xFFEC4899), "🛸", "MAF11"),
        ArcadeGame("g2", "Taal Rush", "2.8K live", "MUSIC", Color(0xFF6D28D9), Color(0xFF38BDF8), "🎵", "SYN88"),
        ArcadeGame("g3", "Carrom", "5.1K live", "LIVE", Color(0xFF92400E), Color(0xFFF5C542), "🎯", "CRM44"),
        ArcadeGame("g4", "Ludo", "6.4K live", "2v2", Color(0xFF1E3A8A), Color(0xFF8B5CF6), "🎲", "LDO77"),
        ArcadeGame("g5", "Chess", "1.9K live", "PRO", Color(0xFF1F2937), Color(0xFFA855F7), "♟️", "CHS55")
    )

    val musicTracks = listOf(
        MusicTrack("m1", "Neon Drift (Lo-Fi Mix)", "Kairo Beats", "3:18"),
        MusicTrack("m2", "Midnight Loop Anthem", "Boxloop Radio", "2:54"),
        MusicTrack("m3", "Purple Rain Synth", "Vespera", "4:02"),
        MusicTrack("m4", "Velvet Bassline", "AURA.wav", "3:41")
    )

    private fun buildDefaultTenSeats(
        host: CommunityUser,
        partner: CommunityUser? = null,
        guestIndices: Map<Int, CommunityUser> = emptyMap(),
        isSelfHost: Boolean = false
    ): List<VoiceSeat> = (0..9).map { idx ->
        when (idx) {
            0 -> VoiceSeat(
                index = 0,
                role = SeatRole.HOST,
                occupant = if (isSelfHost) null else host,
                isSelfSeated = isSelfHost,
                isSpeaking = true,
                seatCharm = 148_200L
            )
            1 -> VoiceSeat(
                index = 1,
                role = SeatRole.PARTNER,
                occupant = partner,
                isSpeaking = partner?.isSpeaking == true,
                seatCharm = if (partner != null) 86_400L else 0L
            )
            else -> VoiceSeat(
                index = idx,
                role = SeatRole.GUEST,
                occupant = guestIndices[idx],
                isSpeaking = guestIndices[idx]?.isSpeaking == true,
                isMuted = guestIndices[idx]?.isMuted == true,
                seatCharm = if (guestIndices[idx] != null) (idx * 3200L) else 0L
            )
        }
    }

    val rooms = listOf(
        VoiceRoom(
            id = "ETJ8H",
            title = "Midnight Neon Lounge",
            hostName = "Aarav Void",
            hostVip = 8,
            level = 11,
            onlineCount = 148,
            category = "Online",
            gameType = "Parties",
            tags = listOf("18+", "PK", "Music"),
            isPkActive = true,
            pkScoreLeft = 84200,
            pkScoreRight = 71900,
            themeStyle = RoomThemeStyle.NEBULA_STAGE,
            announcement = "Welcome to Boxloop's flagship Midnight Lounge! Respect hosts, drop emotes & claim a mic seat.",
            seats = buildDefaultTenSeats(
                host = communityUsers[1],
                partner = null,
                guestIndices = mapOf(
                    2 to communityUsers[0],
                    4 to communityUsers[3]
                ),
                isSelfHost = true
            ),
            isOwnedByMe = true,
            isJoined = true,
            inviteUrl = "https://boxloop.app/r/ETJ8H"
        ),
        VoiceRoom(
            id = "BDY21",
            title = "Nyra's B'Day Bash ✨",
            hostName = "Nyra Luxe",
            hostVip = 11,
            level = 14,
            onlineCount = 312,
            category = "Events",
            gameType = "Parties",
            tags = listOf("Birthday", "VIP", "Gift Rain"),
            isPkActive = true,
            pkScoreLeft = 192400,
            pkScoreRight = 165800,
            themeStyle = RoomThemeStyle.GOLD_ARENA,
            announcement = "Birthday gift rain at top of the hour! Galaxy Castle unlocks custom room frame.",
            seats = buildDefaultTenSeats(
                host = communityUsers[6],
                partner = communityUsers[0],
                guestIndices = mapOf(2 to communityUsers[2], 3 to communityUsers[1], 5 to communityUsers[4])
            ),
            isJoined = true
        ),
        VoiceRoom(
            id = "PK902",
            title = "Velvet Beats 24/7",
            hostName = "Meera Sky",
            hostVip = 7,
            level = 9,
            onlineCount = 96,
            category = "Recents",
            gameType = "Parties",
            tags = listOf("CP", "Chill", "18+"),
            isPkActive = false,
            themeStyle = RoomThemeStyle.VELVET_LOUNGE,
            announcement = "Late night acoustic & R&B requests open on mic 2–9.",
            seats = buildDefaultTenSeats(
                host = communityUsers[2],
                partner = null,
                guestIndices = mapOf(3 to communityUsers[5])
            ),
            isJoined = true
        ),
        VoiceRoom(
            id = "CRM44",
            title = "Carrom Kings Cup",
            hostName = "Zoya",
            hostVip = 6,
            level = 8,
            onlineCount = 204,
            category = "Games",
            gameType = "Carrom",
            tags = listOf("Carrom", "Tournament"),
            isPkActive = true,
            pkScoreLeft = 45000,
            pkScoreRight = 48200,
            themeStyle = RoomThemeStyle.CYBER_ROOFTOP,
            announcement = "Best of 3 striker battles! Winner takes 50K family treasury coins.",
            seats = buildDefaultTenSeats(
                host = communityUsers[3],
                partner = communityUsers[5],
                guestIndices = mapOf(2 to communityUsers[4])
            )
        ),
        VoiceRoom(
            id = "MAF11",
            title = "Space Mafia Night",
            hostName = "Kabir",
            hostVip = 5,
            level = 10,
            onlineCount = 175,
            category = "Games",
            gameType = "Draw & Guess",
            tags = listOf("Mafia", "Voice", "18+"),
            themeStyle = RoomThemeStyle.MIDNIGHT_LAGOON,
            announcement = "Round 4 starting soon! Mic required for emergency meetings.",
            seats = buildDefaultTenSeats(
                host = communityUsers[5],
                partner = null,
                guestIndices = mapOf(2 to communityUsers[1], 6 to communityUsers[2])
            )
        ),
        VoiceRoom(
            id = "SYN88",
            title = "Synthwave Rooftop",
            hostName = "Dev Pulse",
            hostVip = 9,
            level = 12,
            onlineCount = 129,
            category = "Online",
            gameType = "Ludo",
            tags = listOf("CP", "DJ Set", "Ludo"),
            themeStyle = RoomThemeStyle.AURORA_CASTLE,
            announcement = "High-energy DJ set + chill Ludo side-tables.",
            seats = buildDefaultTenSeats(
                host = communityUsers[4],
                partner = communityUsers[6],
                guestIndices = mapOf(3 to communityUsers[0])
            )
        )
    )

    val initialRoomMessages = listOf(
        RoomMessage(
            id = "rm1",
            senderName = "Room Welcome",
            vipLevel = 0,
            text = "Welcome to Midnight Neon Lounge (LV.11)! Tap any empty + seat to speak, or drop a gift to boost your Charm.",
            kind = MessageKind.PINNED_WELCOME
        ),
        RoomMessage(
            id = "rm2",
            senderName = "Boxloop Official",
            vipLevel = 0,
            text = "Keep voice rooms welcoming and safe. Never share passwords, payment PINs, or private links.",
            kind = MessageKind.ADMIN_NOTICE
        ),
        RoomMessage(
            id = "rm3",
            senderName = "VIP9 Richard",
            vipLevel = 9,
            text = "entered the room on a Void Cruiser ✨",
            kind = MessageKind.ENTRY_LOG
        ),
        RoomMessage(
            id = "rm4",
            senderName = "Ankit",
            vipLevel = 10,
            text = "Yo everyone! Who's ready for the midnight PK round?",
            kind = MessageKind.CHAT
        ),
        RoomMessage(
            id = "rm5",
            senderName = "Ankit",
            vipLevel = 10,
            text = "sent Frost Potion ×1 to Host",
            kind = MessageKind.GIFT_ALERT,
            giftValue = 10_000L
        ),
        RoomMessage(
            id = "rm6",
            senderName = "Zoya",
            vipLevel = 6,
            text = "Drop beats and let's climb Rank #1 tonight!",
            kind = MessageKind.CHAT
        )
    )

    val gifts = listOf(
        // Gift tab (featuring exact requested high-value gifts)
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

        // Package (Inventory gifts with ownedCount)
        GiftItem("pk_potion", "Frost Potion", 0L, 12_000L, "🧪", "FREE", GiftTab.PACKAGE, Color(0xFF38BDF8), Color(0xFF7C3AED), isLuxury = true, ownedCount = 3),
        GiftItem("pk_heart", "Pixel Heart", 0L, 200L, "💜", "BAG", GiftTab.PACKAGE, Color(0xFFA855F7), Color(0xFFEC4899), ownedCount = 12),
        GiftItem("pk_globe", "Snow Globe", 0L, 62_000L, "🔮", "BAG", GiftTab.PACKAGE, Color(0xFF818CF8), Color(0xFFC084FC), isLuxury = true, ownedCount = 1)
    )

    val emoteStickers = listOf(
        "🐱", "😸", "😻", "😹", "🙀", "🐾",
        "🔥", "💜", "😂", "👑", "🎉", "🫶",
        "🚀", "💎", "😎", "🎵", "⚡", "🥳"
    )

    fun leaderboardFor(category: RankCategory, time: RankTimeFilter): List<LeaderboardEntry> {
        val multiplier = when (time) {
            RankTimeFilter.TODAY -> 1L
            RankTimeFilter.YESTERDAY -> 2L
            RankTimeFilter.WEEKLY -> 7L
            RankTimeFilter.ANNUAL -> 38L
            RankTimeFilter.GLOBAL -> 95L
        }
        val base = when (category) {
            RankCategory.POPULARITY -> listOf(
                Triple("Nyra Luxe", "Voice Queen · LV.42", 1_420_000L),
                Triple("Ankit", "VIP10 · Shadow King", 1_180_500L),
                Triple("Richard", "VIP9 · PK Captain", 984_200L),
                Triple("Meera Sky", "Velvet Host", 812_000L),
                Triple("Dev Pulse", "Synth DJ", 698_400L),
                Triple("Zoya", "Carrom Queen", 542_100L),
                Triple("Aarav Void", "You · LV.27", 482_900L),
                Triple("Kabir", "Mafia Master", 390_600L)
            )
            RankCategory.VIP -> listOf(
                Triple("Nyra Luxe", "VIP 11 Sovereign", 2_890_000L),
                Triple("Ankit", "VIP 10 Emperor", 2_310_000L),
                Triple("Richard", "VIP 9 Noble", 1_940_000L),
                Triple("Dev Pulse", "VIP 9 Noble", 1_710_000L),
                Triple("Aarav Void", "VIP 8 Elite", 1_240_000L),
                Triple("Meera Sky", "VIP 7 Star", 980_000L)
            )
            RankCategory.ROOM -> listOf(
                Triple("Nyra's B'Day Bash", "ID: BDY21 · LV.14", 3_120_000L),
                Triple("Midnight Neon Lounge", "ID: ETJ8H · LV.11", 2_640_000L),
                Triple("Synthwave Rooftop", "ID: SYN88 · LV.12", 1_910_000L),
                Triple("Carrom Kings Cup", "ID: CRM44 · LV.8", 1_420_000L),
                Triple("Space Mafia Night", "ID: MAF11 · LV.10", 1_150_000L),
                Triple("Velvet Beats 24/7", "ID: PK902 · LV.9", 980_000L)
            )
            RankCategory.BFF -> listOf(
                Triple("Ankit × Richard", "Day-One Squad", 840_000L),
                Triple("Aarav × Dev", "Studio Duo", 692_000L),
                Triple("Zoya × Kabir", "Game Partners", 580_000L),
                Triple("Nyra × Meera", "Starlight BFFs", 520_000L)
            )
            RankCategory.CP -> listOf(
                Triple("Nyra & Ankit", "Galaxy Ring LV.12", 2_140_000L),
                Triple("Aarav & Meera", "Nebula Ring LV.8", 1_460_000L),
                Triple("Zoya & Kabir", "Aurora Ring LV.6", 980_000L),
                Triple("Dev & Riya", "Pulse Ring LV.5", 740_000L)
            )
            RankCategory.FAMILY -> listOf(
                Triple("VOID REIGN", "LV.9 · 30/120 Members", 4_820_000L),
                Triple("AURA SYNDICATE", "LV.11 · 98/120 Members", 4_390_000L),
                Triple("NEON DYNASTY", "LV.8 · 76/120 Members", 3_810_000L),
                Triple("MIDNIGHT CLUB", "LV.7 · 64/120 Members", 2_940_000L)
            )
        }
        val palettes = listOf(
            Color(0xFFF5C542) to Color(0xFFD97706),
            Color(0xFFC084FC) to Color(0xFF7C3AED),
            Color(0xFFEC4899) to Color(0xFF9333EA),
            Color(0xFF38BDF8) to Color(0xFF6366F1),
            Color(0xFF22C55E) to Color(0xFF0EA5E9),
            Color(0xFFF97316) to Color(0xFFEC4899)
        )
        return base.mapIndexed { idx, (name, sub, pts) ->
            val pal = palettes[idx % palettes.size]
            LeaderboardEntry(
                rank = idx + 1,
                name = name,
                subtitle = sub,
                vipLevel = (11 - idx).coerceAtLeast(4),
                points = pts * multiplier,
                delta = if (idx % 2 == 0) "+${(idx + 2) * 3}%" else "Hot",
                colorStart = pal.first,
                colorEnd = pal.second,
                badgeText = when (idx) {
                    0 -> "CROWN"
                    1 -> "ELITE"
                    2 -> "RISING"
                    else -> null
                }
            )
        }
    }

    val familyClan = FamilyClan(
        name = "VOID REIGN",
        tag = "VOID",
        level = 9,
        memberCount = 30,
        maxMembers = 120,
        weeklyRank = 1,
        activeness = 620_000L,
        activenessTarget = 1_000_000L,
        treasuryCoins = 4_280_000L,
        gachaCards = 6,
        motto = "Own the night. Dominate every voice room & weekly PK crown.",
        milestones = listOf(
            FamilyMilestone("ms1", "50K", 50_000L, "10K Coins", isClaimed = true),
            FamilyMilestone("ms2", "100K", 100_000L, "25K + Frame", isClaimed = true),
            FamilyMilestone("ms3", "500K", 500_000L, "Gacha ×2", isClaimed = false),
            FamilyMilestone("ms4", "3M", 3_000_000L, "150K Coins", isClaimed = false),
            FamilyMilestone("ms5", "10M", 10_000_000L, "Dragon Crest", isClaimed = false)
        ),
        members = listOf(
            FamilyMember("fm1", "Aarav Void", "Leader", 8, 240_000L, 1_840_000L, 9200L, 48_000L, Color(0xFF7C3AED), Color(0xFFEC4899), true),
            FamilyMember("fm2", "Ankit", "Deputy", 10, 310_000L, 2_120_000L, 8400L, 52_100L, Color(0xFFF59E0B), Color(0xFFEC4899), true),
            FamilyMember("fm3", "Nyra Luxe", "Deputy", 11, 285_000L, 1_960_000L, 7900L, 44_300L, Color(0xFFF5C542), Color(0xFF9333EA), true),
            FamilyMember("fm4", "Richard", "Admin", 9, 198_000L, 1_240_000L, 6800L, 33_800L, Color(0xFF7C3AED), Color(0xFF38BDF8), true),
            FamilyMember("fm5", "Dev Pulse", "Admin", 9, 142_000L, 890_000L, 6100L, 28_400L, Color(0xFF06B6D4), Color(0xFF6366F1), true),
            FamilyMember("fm6", "Meera Sky", "Member", 7, 94_000L, 620_000L, 5400L, 22_900L, Color(0xFFEC4899), Color(0xFFA855F7), true),
            FamilyMember("fm7", "Zoya", "Member", 6, 72_000L, 410_000L, 4900L, 19_200L, Color(0xFF8B5CF6), Color(0xFFD946EF), false),
            FamilyMember("fm8", "Kabir", "Member", 5, 58_000L, 310_000L, 4100L, 14_700L, Color(0xFF22C55E), Color(0xFF0EA5E9), true)
        ),
        tasks = listOf(
            FamilyTask("ft1", "Daily Activity Gift · 20", "Send or receive 20 activity gifts", 20, 20, "10K Coins", 10_000L, isClaimed = false),
            FamilyTask("ft2", "Daily Activity Gift · 60", "Keep the room energy peaking", 48, 60, "2 Gacha Cards", 0L, isClaimed = false),
            FamilyTask("ft3", "Daily Activity Gift · 100", "Unlock elite clan aura bonus", 100, 100, "25K + 120 Act.", 25_000L, isClaimed = false),
            FamilyTask("ft4", "Clan Fund Contribution", "Donate gold to VOID treasury", 1, 1, "10K Coins", 10_000L, isClaimed = true)
        ),
        news = listOf(
            FamilyNewsItem("fn1", "Ankit donated 100,000 coins to Clan Treasury!", "12m ago", "FUND"),
            FamilyNewsItem("fn2", "VOID REIGN climbed to #1 Weekly Family Rank!", "1h ago", "RANK"),
            FamilyNewsItem("fn3", "500K Weekly Milestone Chest is now unlockable!", "2h ago", "CHEST"),
            FamilyNewsItem("fn4", "Richard opened a Midnight Neon Lounge PK challenge.", "4h ago", "PK")
        )
    )

    val chatThreads = listOf(
        ChatThread(
            id = "ch_family",
            title = "VOID REIGN Family",
            lastMessage = "Ankit: Midnight PK battle in 10 mins! Drop in.",
            timestamp = "Now",
            unreadCount = 5,
            isPinnedFamily = true,
            isGroup = true,
            liveRoomId = "ETJ8H",
            liveRoomTitle = "Midnight Neon Lounge",
            colorStart = Color(0xFF7C3AED),
            colorEnd = Color(0xFFF5C542),
            messages = listOf(
                ChatMessage("fm_1", "Nyra Luxe", "Welcome new clan members! Claim your 500K chest soon.", "10:12 PM", false),
                ChatMessage("fm_2", "Ankit", "Midnight PK battle in 10 mins! Drop in ETJ8H.", "10:18 PM", false, roomInviteId = "ETJ8H", roomInviteTitle = "Midnight Neon Lounge"),
                ChatMessage("fm_3", "Aarav Void", "On my way with Frost Potions!", "10:19 PM", true)
            )
        ),
        ChatThread(
            id = "ch_meera",
            title = "Meera Sky",
            lastMessage = "Sent a gift · Neon Rose ×10",
            timestamp = "3m",
            unreadCount = 2,
            hasGiftLog = true,
            roomInviteTag = "Room Invite",
            liveRoomId = "PK902",
            liveRoomTitle = "Velvet Beats 24/7",
            colorStart = Color(0xFFEC4899),
            colorEnd = Color(0xFFA855F7),
            messages = listOf(
                ChatMessage("cm_1", "Meera Sky", "Sent a gift · Neon Rose ×10", "10:14 PM", false, isGiftLog = true),
                ChatMessage("cm_2", "Meera Sky", "Come co-host Velvet Beats tonight?", "10:15 PM", false, roomInviteId = "PK902", roomInviteTitle = "Velvet Beats 24/7")
            )
        ),
        ChatThread(
            id = "ch_ankit",
            title = "Ankit",
            lastMessage = "Shadow Throne looked insane on stage!",
            timestamp = "14m",
            unreadCount = 1,
            liveRoomId = "ETJ8H",
            liveRoomTitle = "Midnight Neon Lounge",
            colorStart = Color(0xFFF59E0B),
            colorEnd = Color(0xFFEC4899),
            messages = listOf(
                ChatMessage("ca_1", "Ankit", "Shadow Throne looked insane on stage!", "10:05 PM", false),
                ChatMessage("ca_2", "Aarav Void", "Bro we crushed that PK lead!", "10:06 PM", true)
            )
        ),
        ChatThread(
            id = "ch_nyra",
            title = "Nyra Luxe",
            lastMessage = "Sent a gift · Snow Globe ×1",
            timestamp = "42m",
            unreadCount = 0,
            hasGiftLog = true,
            roomInviteTag = "Birthday VIP",
            liveRoomId = "BDY21",
            liveRoomTitle = "Nyra's B'Day Bash",
            colorStart = Color(0xFFF5C542),
            colorEnd = Color(0xFF9333EA),
            messages = listOf(
                ChatMessage("cn_1", "Nyra Luxe", "Sent a gift · Snow Globe ×1", "9:40 PM", false, isGiftLog = true),
                ChatMessage("cn_2", "Nyra Luxe", "Saved a front-row seat for you!", "9:41 PM", false, roomInviteId = "BDY21", roomInviteTitle = "Nyra's B'Day Bash")
            )
        ),
        ChatThread(
            id = "ch_dev",
            title = "Dev Pulse",
            lastMessage = "New lo-fi synth track loaded in queue.",
            timestamp = "2h",
            unreadCount = 0,
            liveRoomId = "SYN88",
            liveRoomTitle = "Synthwave Rooftop",
            colorStart = Color(0xFF06B6D4),
            colorEnd = Color(0xFF6366F1),
            messages = listOf(
                ChatMessage("cd_1", "Dev Pulse", "New lo-fi synth track loaded in queue.", "8:10 PM", false)
            )
        )
    )

    val achievements = listOf(
        AchievementBadge("a1", "VIP Member", "👑", "Reached VIP Tier 8+", Color(0xFFF5C542), Color(0xFFD97706)),
        AchievementBadge("a2", "Voice King", "🎤", "100+ hours hosting live rooms", Color(0xFF7C3AED), Color(0xFFA855F7)),
        AchievementBadge("a3", "Loyal Partner", "💜", "CP Ring LV.8 active", Color(0xFFEC4899), Color(0xFF9333EA)),
        AchievementBadge("a4", "Love Surrounds", "✨", "Received 2,000+ gifts", Color(0xFFC084FC), Color(0xFFEC4899)),
        AchievementBadge("a5", "Explorer", "🚀", "Joined 25+ arcade & party rooms", Color(0xFF38BDF8), Color(0xFF6366F1))
    )

    val inventoryItems = listOf(
        InventoryItem("inv1", "Neon Void Frame", "Avatar Frame", "🪐", "24 days left", equipped = true),
        InventoryItem("inv2", "Void Cruiser Entry", "Entry Vehicle", "🏎️", "12 days left", equipped = true),
        InventoryItem("inv3", "Galaxy Chat Bubble", "Bubble Skin", "💬", "Permanent", equipped = false),
        InventoryItem("inv4", "Royal Mic Ring", "Mic Glow", "🎙️", "6 days left", equipped = false)
    )
}
