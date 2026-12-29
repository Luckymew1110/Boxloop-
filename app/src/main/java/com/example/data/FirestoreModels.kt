package com.example.data

import android.util.Log
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = try { FirebaseAuth.getInstance() } catch (_: Exception) { null }
    val currentUser = auth?.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("hasDisplayName", !provider.displayName.isNullOrBlank())
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

@Keep
@IgnoreExtraProperties
data class FsUserProfile(
    val uid: String = "",
    val userId: String = "",
    val displayName: String = "",
    val name: String = "",
    val handle: String = "",
    val bio: String = "",
    val photoUrl: String? = null,
    val avatarUrl: String? = null,
    val coverUrl: String? = null,
    val authProvider: String = "google",
    val coins: Long = 10_000L,
    val charm: Long = 0L,
    val winPoints: Long = 0L,
    val level: Long = 0L,
    val vipLevel: Long = 0L,
    val familyName: String = "",
    val cpPartnerName: String? = null,
    val receivedGiftCount: Long = 0L,
    val online: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    @ServerTimestamp val lastSeen: Timestamp? = null
) {
    fun effectiveUid(): String = uid.ifBlank { userId }
    fun effectiveName(): String = displayName.ifBlank { name }.ifBlank { "Boxloop User" }
    fun effectivePhotoUrl(): String? = photoUrl?.takeIf { it.isNotBlank() } ?: avatarUrl?.takeIf { it.isNotBlank() }
}

@Keep
@IgnoreExtraProperties
data class FsVoiceRoom(
    val roomId: String = "",
    val title: String = "",
    val hostId: String = "",
    val hostName: String = "",
    val hostVip: Long = 0L,
    val backgroundUrl: String? = null,
    val roomLevel: Long = 0L,
    val roomXp: Long = 0L,
    val category: String = "Online",
    val gameType: String = "Parties",
    val announcement: String = "",
    val themeStyle: String = "NEBULA_STAGE",
    val onlineCount: Long = 0L,
    val pkScoreLeft: Long = 0L,
    val pkScoreRight: Long = 0L,
    val pkActive: Boolean = false,
    val tags: List<String> = emptyList(),
    val seats: Map<String, Map<String, Any?>> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsRoomMessage(
    @DocumentId val docId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val vipLevel: Long = 0L,
    val text: String = "",
    val kind: String = "CHAT",
    val emojiLarge: String? = null,
    val giftValue: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsGiftEvent(
    @DocumentId val docId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val recipientId: String = "",
    val recipientName: String = "",
    val giftId: String = "",
    val giftName: String = "",
    val giftEmoji: String = "🎁",
    val price: Long = 0L,
    val charmBoost: Long = 0L,
    val quantity: Long = 1L,
    val selfGift: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsGameRoomState(
    val gameId: String = "",
    val gameType: String = "LUDO",
    val status: String = "WAITING",
    val turnUid: String = "",
    val turnNumber: Long = 0L,
    val lastDiceRoll: Long = 0L,
    val playerUids: List<String> = emptyList(),
    val playerNames: Map<String, String> = emptyMap(),
    val scores: Map<String, Long> = emptyMap(),
    val lastAction: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
