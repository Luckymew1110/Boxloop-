package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class BoxloopRepository(
    private val db: FirebaseFirestore
) {
    private val auth get() = try { Firebase.auth } catch (_: Exception) { null }

    private fun requireUserId(): String {
        return auth?.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")
    }

    fun observeMyProfile(uid: String): Flow<FsUserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(FsUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeLeaderboardUsers(uid: String): Flow<List<FsUserProfile>> = flow {
        val path = "users"
        emitAll(
            db.collection("users")
                .whereGreaterThanOrEqualTo("charm", 0L)
                .orderBy("charm", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeRooms(uid: String): Flow<List<FsVoiceRoom>> = flow {
        val path = "rooms"
        emitAll(
            db.collection("rooms")
                .whereGreaterThanOrEqualTo("roomLevel", 0L)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsVoiceRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.onlineCount }
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeRoomMessages(roomId: String, uid: String): Flow<List<FsRoomMessage>> = flow {
        val path = "rooms/$roomId/messages"
        emitAll(
            db.collection("rooms").document(roomId).collection("messages")
                .whereGreaterThanOrEqualTo("createdAt", Timestamp(0, 0))
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limitToLast(80)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsRoomMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeGiftEvents(roomId: String, uid: String): Flow<List<FsGiftEvent>> = flow {
        val path = "rooms/$roomId/giftEvents"
        emitAll(
            db.collection("rooms").document(roomId).collection("giftEvents")
                .whereGreaterThanOrEqualTo("createdAt", Timestamp(0, 0))
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(5)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsGiftEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeGameState(gameId: String, uid: String): Flow<FsGameRoomState?> = flow {
        val path = "games/$gameId"
        emitAll(
            db.collection("games").document(gameId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(FsGameRoomState::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        displayName: String?,
        photoUrl: String?,
        authProvider: String
    ): Result<Unit> = runCatchingMutation(OperationType.WRITE, "users") {
        val uid = requireUserId()
        val ref = db.collection("users").document(uid)
        val snap = ref.get().await()
        val cleanProvider = authProvider.trim().lowercase()
            .takeIf { it in setOf("phone", "facebook", "google") } ?: "google"

        if (!snap.exists()) {
            val safeName = displayName?.trim()?.take(40).orEmpty().ifEmpty { "Boxloop User" }
            val safeHandle = "@" + safeName.lowercase()
                .replace(Regex("[^a-z0-9]"), "")
                .take(18)
                .ifEmpty { "user" } + ".box"
            val payload = mutableMapOf<String, Any?>(
                "uid" to uid,
                "userId" to uid,
                "displayName" to safeName,
                "name" to safeName,
                "handle" to safeHandle,
                "bio" to "",
                "photoUrl" to photoUrl?.take(500),
                "avatarUrl" to photoUrl?.take(500),
                "authProvider" to cleanProvider,
                "coins" to 10_000L,
                "charm" to 0L,
                "winPoints" to 0L,
                "level" to 0L,
                "vipLevel" to 0L,
                "familyName" to "",
                "receivedGiftCount" to 0L,
                "online" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
                "lastSeen" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            ref.set(payload).await()
        } else {
            val updates = mutableMapOf<String, Any>(
                "uid" to uid,
                "authProvider" to cleanProvider,
                "online" to true,
                "updatedAt" to FieldValue.serverTimestamp(),
                "lastSeen" to FieldValue.serverTimestamp()
            )
            if (snap.getString("displayName").isNullOrBlank()) {
                val fallback = snap.getString("name").orEmpty().ifBlank { displayName.orEmpty() }.ifBlank { "Boxloop User" }
                updates["displayName"] = fallback.take(40)
            }
            val existingPhoto = snap.getString("photoUrl") ?: snap.getString("avatarUrl")
            if (existingPhoto.isNullOrBlank() && !photoUrl.isNullOrBlank()) {
                updates["photoUrl"] = photoUrl.take(500)
                updates["avatarUrl"] = photoUrl.take(500)
            }
            ref.update(updates).await()
        }
    }

    suspend fun setUserOnline(uid: String, online: Boolean): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "users/$uid") {
            val current = requireUserId()
            check(current == uid) { "Cannot update another user's presence." }
            db.collection("users").document(uid).update(
                mapOf(
                    "online" to online,
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "lastSeen" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun updateUserProfile(
        name: String,
        bio: String,
        avatarUrl: String? = null,
        coverUrl: String? = null
    ): Result<Unit> = runCatchingMutation(OperationType.UPDATE, "users") {
        val uid = requireUserId()
        val safeName = name.trim().take(40).ifEmpty { "Boxloop User" }
        val updates = mutableMapOf<String, Any?>(
            "displayName" to safeName,
            "name" to safeName,
            "bio" to bio.trim().take(240),
            "photoUrl" to avatarUrl?.take(500),
            "avatarUrl" to avatarUrl?.take(500),
            "coverUrl" to coverUrl?.take(500),
            "updatedAt" to FieldValue.serverTimestamp(),
            "lastSeen" to FieldValue.serverTimestamp()
        ).filterValues { it != null } as Map<String, Any>
        db.collection("users").document(uid).update(updates).await()
    }

    suspend fun awardRewards(
        coinDelta: Long,
        charmDelta: Long = 0L,
        winDelta: Long = 0L
    ): Result<Unit> = runCatchingMutation(OperationType.UPDATE, "users") {
        val uid = requireUserId()
        val ref = db.collection("users").document(uid)
        val snap = ref.get().await()
        val currentCoins = snap.getLong("coins") ?: 10_000L
        val currentCharm = snap.getLong("charm") ?: 0L
        val currentWin = snap.getLong("winPoints") ?: 0L
        val nextCoins = (currentCoins + coinDelta).coerceIn(0L, 1_000_000_000L)
        val nextCharm = (currentCharm + charmDelta).coerceIn(0L, 1_000_000_000L)
        val nextWin = (currentWin + winDelta).coerceIn(0L, 1_000_000_000L)
        val nextLevel = ((nextCharm / 25_000L) + (nextWin / 10_000L)).coerceIn(0L, 200L)
        ref.update(
            mapOf(
                "coins" to nextCoins,
                "charm" to nextCharm,
                "winPoints" to nextWin,
                "level" to nextLevel,
                "updatedAt" to FieldValue.serverTimestamp(),
                "lastSeen" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun createRoom(
        roomId: String,
        title: String,
        hostName: String,
        hostVip: Long,
        category: String,
        gameType: String,
        tags: List<String>,
        themeStyle: String,
        announcement: String
    ): Result<Unit> = runCatchingMutation(OperationType.CREATE, "rooms/$roomId") {
        val uid = requireUserId()
        val payload = mapOf(
            "roomId" to roomId,
            "title" to title.trim().take(60).ifEmpty { "$hostName's Room" },
            "hostId" to uid,
            "hostName" to hostName.take(40),
            "hostVip" to hostVip.coerceIn(0L, 15L),
            "roomLevel" to 0L,
            "roomXp" to 0L,
            "category" to category.take(30),
            "gameType" to gameType.take(30),
            "announcement" to announcement.take(300),
            "themeStyle" to themeStyle.take(40),
            "onlineCount" to 0L,
            "pkScoreLeft" to 0L,
            "pkScoreRight" to 0L,
            "pkActive" to false,
            "tags" to tags.take(6),
            "seats" to emptyMap<String, Map<String, Any?>>(),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("rooms").document(roomId).set(payload).await()
    }

    suspend fun updateRoomSeats(
        roomId: String,
        seats: Map<String, Map<String, Any?>>
    ): Result<Unit> = runCatchingMutation(OperationType.UPDATE, "rooms/$roomId") {
        requireUserId()
        val sanitizedSeats = seats.filterKeys { it.toIntOrNull() in 0..9 }.mapValues { (_, v) ->
            v.filterValues { it != null }
        }
        val activeCount = sanitizedSeats.count { (_, v) -> v["userId"] != null }.toLong().coerceAtLeast(0L)
        db.collection("rooms").document(roomId).update(
            mapOf(
                "seats" to sanitizedSeats,
                "onlineCount" to activeCount,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun updateRoomSettings(
        roomId: String,
        title: String,
        announcement: String,
        backgroundUrl: String? = null
    ): Result<Unit> = runCatchingMutation(OperationType.UPDATE, "rooms/$roomId") {
        requireUserId()
        val updates = mutableMapOf<String, Any?>(
            "title" to title.trim().take(60),
            "announcement" to announcement.trim().take(300),
            "backgroundUrl" to backgroundUrl?.take(500),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null } as Map<String, Any>
        db.collection("rooms").document(roomId).update(updates).await()
    }

    suspend fun sendRoomMessage(
        roomId: String,
        senderName: String,
        vipLevel: Long,
        text: String,
        kind: String,
        emojiLarge: String? = null,
        giftValue: Long? = null
    ): Result<Unit> = runCatchingMutation(OperationType.CREATE, "rooms/$roomId/messages") {
        val uid = requireUserId()
        val payload = mutableMapOf<String, Any?>(
            "senderId" to uid,
            "senderName" to senderName.take(40),
            "vipLevel" to vipLevel.coerceIn(0L, 15L),
            "text" to text.trim().take(400),
            "kind" to kind,
            "emojiLarge" to emojiLarge?.take(32),
            "giftValue" to giftValue,
            "createdAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null } as Map<String, Any>
        db.collection("rooms").document(roomId).collection("messages").add(payload).await()
    }

    suspend fun sendGiftRealtime(
        roomId: String?,
        senderName: String,
        senderVip: Long,
        recipientId: String,
        recipientName: String,
        giftId: String,
        giftName: String,
        giftEmoji: String,
        unitPrice: Long,
        unitCharmBoost: Long,
        quantity: Long
    ): Result<Unit> = runCatchingMutation(OperationType.WRITE, "rooms/${roomId ?: "global"}/giftEvents") {
        val senderUid = requireUserId()
        val totalCost = (unitPrice * quantity).coerceAtLeast(0L)
        val totalCharm = (unitCharmBoost * quantity).coerceAtLeast(0L)
        val isSelf = recipientId == senderUid || recipientName == "You"
        val targetUid = if (isSelf) senderUid else recipientId

        val senderRef = db.collection("users").document(senderUid)
        val senderSnap = senderRef.get().await()
        val senderCoins = senderSnap.getLong("coins") ?: 0L
        if (totalCost > 0L && senderCoins < totalCost) {
            throw IllegalStateException("Not enough coins ($senderCoins available, need $totalCost).")
        }

        if (isSelf) {
            val currentCharm = senderSnap.getLong("charm") ?: 0L
            val currentWin = senderSnap.getLong("winPoints") ?: 0L
            val currentGifts = senderSnap.getLong("receivedGiftCount") ?: 0L
            val nextCharm = currentCharm + totalCharm
            val nextWin = currentWin + totalCharm / 4L
            val nextLevel = ((nextCharm / 25_000L) + (nextWin / 10_000L)).coerceIn(0L, 200L)
            senderRef.update(
                mapOf(
                    "coins" to (senderCoins - totalCost).coerceAtLeast(0L),
                    "charm" to nextCharm,
                    "winPoints" to nextWin,
                    "receivedGiftCount" to (currentGifts + quantity),
                    "level" to nextLevel,
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "lastSeen" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            val currentWin = senderSnap.getLong("winPoints") ?: 0L
            val nextWin = currentWin + totalCharm / 4L
            val currentCharm = senderSnap.getLong("charm") ?: 0L
            val nextLevel = ((currentCharm / 25_000L) + (nextWin / 10_000L)).coerceIn(0L, 200L)
            senderRef.update(
                mapOf(
                    "coins" to (senderCoins - totalCost).coerceAtLeast(0L),
                    "winPoints" to nextWin,
                    "level" to nextLevel,
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "lastSeen" to FieldValue.serverTimestamp()
                )
            ).await()
            val receiverRef = db.collection("users").document(targetUid)
            val receiverSnap = receiverRef.get().await()
            if (receiverSnap.exists()) {
                val rCharm = receiverSnap.getLong("charm") ?: 0L
                val rGifts = receiverSnap.getLong("receivedGiftCount") ?: 0L
                receiverRef.update(
                    mapOf(
                        "charm" to (rCharm + totalCharm),
                        "receivedGiftCount" to (rGifts + quantity),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

        if (!roomId.isNullOrBlank()) {
            val eventPayload = mapOf(
                "senderId" to senderUid,
                "senderName" to senderName.take(40),
                "recipientId" to targetUid,
                "recipientName" to (if (isSelf) senderName else recipientName).take(40),
                "giftId" to giftId.take(64),
                "giftName" to giftName.take(64),
                "giftEmoji" to giftEmoji.take(16),
                "price" to unitPrice.coerceAtLeast(0L),
                "charmBoost" to unitCharmBoost.coerceAtLeast(0L),
                "quantity" to quantity.coerceIn(1L, 9999L),
                "selfGift" to isSelf,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("rooms").document(roomId).collection("giftEvents").add(eventPayload).await()

            try {
                val roomRef = db.collection("rooms").document(roomId)
                val roomSnap = roomRef.get().await()
                if (roomSnap.exists()) {
                    val leftScore = roomSnap.getLong("pkScoreLeft") ?: 0L
                    val currentXp = roomSnap.getLong("roomXp") ?: 0L
                    val xpGain = totalCharm.coerceAtLeast(50L)
                    val nextXp = currentXp + xpGain
                    val nextRoomLevel = (nextXp / 100_000L).coerceIn(0L, 100L)
                    roomRef.update(
                        mapOf(
                            "pkScoreLeft" to (leftScore + (totalCharm / 10L).coerceAtLeast(10L)),
                            "roomXp" to nextXp,
                            "roomLevel" to nextRoomLevel,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Non-fatal if host-only room level update is restricted
            }

            val chatText = if (isSelf) {
                "self-gifted $giftEmoji $giftName ×$quantity (+$totalCharm Charm)"
            } else {
                "sent $giftEmoji $giftName ×$quantity to $recipientName"
            }
            sendRoomMessage(
                roomId = roomId,
                senderName = senderName,
                vipLevel = senderVip,
                text = chatText,
                kind = "GIFT_ALERT",
                giftValue = if (totalCost > 0L) totalCost else totalCharm
            )
        }
    }

    suspend fun joinOrPlayGame(
        gameId: String,
        gameType: String,
        playerName: String,
        takeTurn: Boolean
    ): Result<Unit> = runCatchingMutation(OperationType.WRITE, "games/$gameId") {
        val uid = requireUserId()
        val ref = db.collection("games").document(gameId)
        val snap = ref.get().await()
        if (!snap.exists() || snap.getString("status") == "FINISHED") {
            val payload = mapOf(
                "gameId" to gameId,
                "gameType" to gameType,
                "status" to "PLAYING",
                "turnUid" to uid,
                "turnNumber" to 1L,
                "lastDiceRoll" to (if (takeTurn) Random.nextInt(1, 7).toLong() else 0L),
                "playerUids" to listOf(uid),
                "playerNames" to mapOf(uid to playerName.take(40)),
                "scores" to mapOf(uid to 0L),
                "lastAction" to "$playerName started $gameType",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
        } else {
            val existing = snap.toObject(FsGameRoomState::class.java) ?: return@runCatchingMutation
            val players = (existing.playerUids + uid).distinct().take(8)
            val names = existing.playerNames.toMutableMap().apply { put(uid, playerName.take(40)) }
            val scores = existing.scores.toMutableMap().apply { putIfAbsent(uid, 0L) }
            val roll = if (takeTurn) Random.nextInt(1, 7).toLong() else existing.lastDiceRoll
            if (takeTurn) {
                scores[uid] = (scores[uid] ?: 0L) + roll
            }
            val nextIdx = (players.indexOf(uid) + 1) % players.size.coerceAtLeast(1)
            val nextTurnUid = if (takeTurn) players[nextIdx] else existing.turnUid.ifEmpty { uid }
            val action = if (takeTurn) {
                "$playerName rolled $roll (+$roll pts)"
            } else {
                "$playerName joined the match"
            }
            ref.update(
                mapOf(
                    "status" to "PLAYING",
                    "turnUid" to nextTurnUid,
                    "turnNumber" to (existing.turnNumber + if (takeTurn) 1L else 0L),
                    "lastDiceRoll" to roll,
                    "playerUids" to players,
                    "playerNames" to names,
                    "scores" to scores,
                    "lastAction" to action.take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    private fun unwrapAndLog(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth?.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    private suspend inline fun runCatchingMutation(
        op: OperationType,
        path: String,
        crossinline block: suspend () -> Unit
    ): Result<Unit> = try {
        block()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }
}
