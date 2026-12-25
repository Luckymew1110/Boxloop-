package com.example.data

import android.content.Context
import android.content.SharedPreferences

data class GuestSavedProgress(
    val name: String = "Guest Star",
    val bio: String = "Exploring Boxloop · Live voice rooms & arcade fun.",
    val avatarUrl: String? = null,
    val coverUrl: String? = null,
    val coins: Long = 10_000L,
    val charm: Long = 0L,
    val winPoints: Long = 0L,
    val level: Int = 1,
    val receivedGiftCount: Int = 0,
    val dailyTaskProgress: Float = 0.25f
)

class GuestProgressStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("boxloop_guest_progress", Context.MODE_PRIVATE)

    fun load(): GuestSavedProgress = GuestSavedProgress(
        name = prefs.getString(KEY_NAME, "Guest Star") ?: "Guest Star",
        bio = prefs.getString(KEY_BIO, "Exploring Boxloop · Live voice rooms & arcade fun.")
            ?: "Exploring Boxloop · Live voice rooms & arcade fun.",
        avatarUrl = prefs.getString(KEY_AVATAR_URL, null),
        coverUrl = prefs.getString(KEY_COVER_URL, null),
        coins = prefs.getLong(KEY_COINS, 10_000L).coerceAtLeast(0L),
        charm = prefs.getLong(KEY_CHARM, 0L).coerceAtLeast(0L),
        winPoints = prefs.getLong(KEY_WIN_POINTS, 0L).coerceAtLeast(0L),
        level = prefs.getInt(KEY_LEVEL, 1).coerceAtLeast(1),
        receivedGiftCount = prefs.getInt(KEY_RECEIVED_GIFTS, 0).coerceAtLeast(0),
        dailyTaskProgress = prefs.getFloat(KEY_TASK_PROGRESS, 0.25f).coerceIn(0f, 1f)
    )

    fun save(progress: GuestSavedProgress) {
        prefs.edit()
            .putString(KEY_NAME, progress.name.take(40))
            .putString(KEY_BIO, progress.bio.take(240))
            .putString(KEY_AVATAR_URL, progress.avatarUrl)
            .putString(KEY_COVER_URL, progress.coverUrl)
            .putLong(KEY_COINS, progress.coins.coerceAtLeast(0L))
            .putLong(KEY_CHARM, progress.charm.coerceAtLeast(0L))
            .putLong(KEY_WIN_POINTS, progress.winPoints.coerceAtLeast(0L))
            .putInt(KEY_LEVEL, progress.level.coerceAtLeast(1))
            .putInt(KEY_RECEIVED_GIFTS, progress.receivedGiftCount.coerceAtLeast(0))
            .putFloat(KEY_TASK_PROGRESS, progress.dailyTaskProgress.coerceIn(0f, 1f))
            .apply()
    }

    private companion object {
        const val KEY_NAME = "guest_name"
        const val KEY_BIO = "guest_bio"
        const val KEY_AVATAR_URL = "guest_avatar_url"
        const val KEY_COVER_URL = "guest_cover_url"
        const val KEY_COINS = "guest_coins"
        const val KEY_CHARM = "guest_charm"
        const val KEY_WIN_POINTS = "guest_win_points"
        const val KEY_LEVEL = "guest_level"
        const val KEY_RECEIVED_GIFTS = "guest_received_gifts"
        const val KEY_TASK_PROGRESS = "guest_task_progress"
    }
}
