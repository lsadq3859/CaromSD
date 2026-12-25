package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.local.PlayerEntity
import com.example.data.model.RankTier
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class FirestoreRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Google Sign-In required for online features.")

    fun currentUserIdOrNull(): String? = auth.currentUser?.uid?.takeIf { it.isNotBlank() }

    suspend fun syncPlayerToCloud(player: PlayerEntity): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val userPath = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val tier = RankTier.fromRating(player.rating).name
            val safeName = player.username.trim().ifBlank { "ProPlayer" }.take(24)

            if (!snap.exists()) {
                val createPayload = mapOf(
                    "userId" to uid,
                    "username" to safeName,
                    "countryCode" to player.countryCode.take(8),
                    "avatarId" to player.avatarId.take(64),
                    "frameId" to player.frameId.take(64),
                    "level" to player.level.coerceIn(1, 500).toLong(),
                    "xp" to player.xp.coerceIn(0, 1_000_000).toLong(),
                    "coins" to player.coins.coerceIn(0, 999_999_999L),
                    "gems" to player.gems.coerceIn(0, 9_999_999L),
                    "wins" to player.wins.coerceIn(0, 1_000_000).toLong(),
                    "losses" to player.losses.coerceIn(0, 1_000_000).toLong(),
                    "carromStage" to player.carromHighestStage.coerceIn(1, 100).toLong(),
                    "poolStage" to player.poolHighestStage.coerceIn(1, 100).toLong(),
                    "equippedCueId" to player.equippedCueId.take(64),
                    "equippedStrikerId" to player.equippedStrikerId.take(64),
                    "equippedTableId" to player.equippedTableId.take(64),
                    "playerCode" to player.playerCode.take(16),
                    "rankTier" to tier,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(createPayload).await()
            } else {
                val updatePayload = mapOf(
                    "username" to safeName,
                    "countryCode" to player.countryCode.take(8),
                    "avatarId" to player.avatarId.take(64),
                    "frameId" to player.frameId.take(64),
                    "level" to player.level.coerceIn(1, 500).toLong(),
                    "xp" to player.xp.coerceIn(0, 1_000_000).toLong(),
                    "coins" to player.coins.coerceIn(0, 999_999_999L),
                    "gems" to player.gems.coerceIn(0, 9_999_999L),
                    "wins" to player.wins.coerceIn(0, 1_000_000).toLong(),
                    "losses" to player.losses.coerceIn(0, 1_000_000).toLong(),
                    "carromStage" to player.carromHighestStage.coerceIn(1, 100).toLong(),
                    "poolStage" to player.poolHighestStage.coerceIn(1, 100).toLong(),
                    "equippedCueId" to player.equippedCueId.take(64),
                    "equippedStrikerId" to player.equippedStrikerId.take(64),
                    "equippedTableId" to player.equippedTableId.take(64),
                    "playerCode" to player.playerCode.take(16),
                    "rankTier" to tier,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            }

            // Update public non-PII leaderboard entry
            val lbRef = db.collection("leaderboard").document(uid)
            val lbPayload = mapOf(
                "userId" to uid,
                "username" to safeName,
                "countryCode" to player.countryCode.take(8),
                "avatarId" to player.avatarId.take(64),
                "level" to player.level.coerceIn(1, 500).toLong(),
                "wins" to player.wins.coerceIn(0, 1_000_000).toLong(),
                "losses" to player.losses.coerceIn(0, 1_000_000).toLong(),
                "rating" to player.rating.coerceIn(0, 100_000).toLong(),
                "rankTier" to tier,
                "publicVisible" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            lbRef.set(lbPayload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }

    fun observeLeaderboard(): Flow<List<CloudLeaderboardEntry>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("leaderboard")
                .whereEqualTo("publicVisible", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudLeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.rating }
                        .take(50)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "leaderboard")
                    }
                    throw error
                }
        )
    }

    fun observeWaitingRooms(): Flow<List<CloudMatchRoom>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("rooms")
                .whereEqualTo("status", "WAITING")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudMatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "rooms")
                    }
                    throw error
                }
        )
    }

    suspend fun createRoom(
        gameModeKey: String,
        isPrivate: Boolean,
        hostName: String,
        hostLevel: Int
    ): Result<Pair<String, String>> {
        val path = "rooms"
        return try {
            val uid = requireUserId()
            val code = generateRoomCode()
            val docRef = db.collection("rooms").document("room_$code")
            val payload = mapOf(
                "roomCode" to code,
                "hostUid" to uid,
                "hostName" to hostName.trim().ifBlank { "Player" }.take(24),
                "hostLevel" to hostLevel.coerceIn(1, 500).toLong(),
                "memberUids" to listOf(uid),
                "gameMode" to gameModeKey,
                "roomPrivacy" to if (isPrivate) "PRIVATE" else "PUBLIC",
                "status" to "WAITING",
                "turnUid" to uid,
                "shotSeq" to 0L,
                "publicSpectate" to !isPrivate,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id to code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinRoomByCode(
        roomCode: String,
        guestName: String,
        guestLevel: Int
    ): Result<CloudMatchRoom> {
        val cleanCode = roomCode.trim().uppercase().take(6)
        val docId = "room_$cleanCode"
        val docPath = "rooms/$docId"
        return try {
            val uid = requireUserId()
            require(cleanCode.length == 6 && cleanCode.all { it.isLetterOrDigit() }) { "Invalid 6-char room code" }
            val ref = db.collection("rooms").document(docId)
            val snap = ref.get().await()
            val room = snap.toObject(CloudMatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Room not found"))
            if (room.hostUid == uid) return Result.success(room)
            if (room.status != "WAITING") return Result.failure(IllegalStateException("Room already started"))
            ref.update(
                mapOf(
                    "guestUid" to uid,
                    "guestName" to guestName.trim().ifBlank { "Player" }.take(24),
                    "guestLevel" to guestLevel.coerceIn(1, 500).toLong(),
                    "memberUids" to listOf(room.hostUid, uid),
                    "status" to "PLAYING",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val updated = ref.get().await().toObject(CloudMatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: room.copy(status = "PLAYING", guestUid = uid, guestName = guestName, guestLevel = guestLevel.toLong())
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitOnlineShot(
        roomId: String,
        nextTurnUid: String,
        nextShotSeq: Long,
        shotPayload: String,
        boardSnapshot: String?,
        winnerUid: String? = null
    ): Result<Unit> {
        val docPath = "rooms/$roomId"
        return try {
            requireUserId()
            val map = mutableMapOf<String, Any>(
                "turnUid" to nextTurnUid,
                "shotSeq" to nextShotSeq,
                "lastShotPayload" to shotPayload.take(900),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (boardSnapshot != null) map["boardSnapshot"] = boardSnapshot.take(15000)
            if (winnerUid != null) {
                map["status"] = "FINISHED"
                map["winnerUid"] = winnerUid
            }
            db.collection("rooms").document(roomId).update(map).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeRoom(roomId: String): Flow<CloudMatchRoom?> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("rooms").document(roomId)
                .snapshots()
                .map { snap -> snap.toObject(CloudMatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, "rooms/$roomId")
                    }
                    throw error
                }
        )
    }

    suspend fun sendPresetChat(
        roomId: String,
        senderName: String,
        presetKey: String,
        memberUids: List<String>
    ): Result<Unit> {
        val colPath = "rooms/$roomId/messages"
        return try {
            val uid = requireUserId()
            val ref = db.collection("rooms").document(roomId).collection("messages").document()
            ref.set(
                mapOf(
                    "senderUid" to uid,
                    "senderName" to senderName.take(24),
                    "presetKey" to presetKey.take(40),
                    "memberUids" to memberUids.take(2),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, colPath)
            Result.failure(e)
        }
    }

    // Global Clubs
    fun observeClubs(): Flow<List<CloudClub>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("clubs")
                .whereEqualTo("publicJoin", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudClub::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.trophies }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "clubs")
                    }
                    throw error
                }
        )
    }

    suspend fun createClub(
        name: String,
        tag: String,
        emblem: String,
        countryCode: String,
        description: String,
        leaderName: String,
        leaderLevel: Int
    ): Result<CloudClub> {
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(28)
            val cleanTag = tag.trim().uppercase().filter { it.isLetterOrDigit() }.take(5)
            require(cleanName.length >= 3) { "Club name must be at least 3 chars" }
            require(cleanTag.length >= 2) { "Club tag must be 2-5 chars" }
            val docId = "club_${cleanTag}_${System.currentTimeMillis() % 100000}"
            val ref = db.collection("clubs").document(docId)
            val payload = mapOf(
                "name" to cleanName,
                "tag" to cleanTag,
                "emblem" to emblem.take(8),
                "countryCode" to countryCode.take(8),
                "description" to description.trim().take(120),
                "leaderUid" to uid,
                "leaderName" to leaderName.trim().ifBlank { "Leader" }.take(24),
                "memberCount" to 1L,
                "trophies" to 0L,
                "weeklyPoints" to 0L,
                "publicJoin" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            ref.collection("members").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "username" to leaderName.trim().ifBlank { "Leader" }.take(24),
                    "role" to "LEADER",
                    "level" to leaderLevel.coerceIn(1, 500).toLong(),
                    "contribution" to 0L,
                    "joinedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(
                CloudClub(
                    id = docId,
                    name = cleanName,
                    tag = cleanTag,
                    emblem = emblem.take(8),
                    countryCode = countryCode.take(8),
                    description = description.trim().take(120),
                    leaderUid = uid,
                    leaderName = leaderName.take(24),
                    memberCount = 1L
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "clubs")
            Result.failure(e)
        }
    }

    suspend fun joinClub(clubId: String, username: String, level: Int): Result<Unit> {
        return try {
            val uid = requireUserId()
            val memberRef = db.collection("clubs").document(clubId).collection("members").document(uid)
            memberRef.set(
                mapOf(
                    "userId" to uid,
                    "username" to username.trim().ifBlank { "Player" }.take(24),
                    "role" to "MEMBER",
                    "level" to level.coerceIn(1, 500).toLong(),
                    "contribution" to 0L,
                    "joinedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "clubs/$clubId/members")
            Result.failure(e)
        }
    }

    // Live Spectator Rooms (only public rooms currently PLAYING; never exposes private aiming state)
    fun observeSpectatableRooms(): Flow<List<CloudMatchRoom>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("rooms")
                .whereEqualTo("status", "PLAYING")
                .whereEqualTo("publicSpectate", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudMatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "rooms")
                    }
                    throw error
                }
        )
    }

    // Remote Live Operations Config (read-only for players)
    fun observeLiveConfig(): Flow<CloudLiveConfig?> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("liveConfig").document("current")
                .snapshots()
                .map { snap ->
                    snap.toObject(CloudLiveConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, "liveConfig/current")
                    }
                    emit(null)
                }
        )
    }

    // Moderation Reports & Support Tickets (write-only queue)
    suspend fun submitSafetyReport(
        targetName: String,
        reason: String,
        details: String
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("reports").document().set(
                mapOf(
                    "reporterUid" to uid,
                    "targetName" to targetName.trim().ifBlank { "General" }.take(32),
                    "reason" to reason.trim().ifBlank { "OTHER" }.take(32),
                    "details" to details.trim().take(280),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "reports")
            Result.failure(e)
        }
    }

    // GDPR / Play Policy Cloud Account Data Deletion
    suspend fun deleteMyCloudAccountData(): Result<Unit> {
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            val friends = userRef.collection("friends").get().await()
            friends.documents.forEach { it.reference.delete().await() }
            val history = userRef.collection("matchHistory").get().await()
            history.documents.forEach { it.reference.delete().await() }
            db.collection("leaderboard").document(uid).delete().await()
            userRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/self")
            Result.failure(e)
        }
    }

    // Server-issued Gift Inbox (owner reads & marks claimed; only Admin backend can create/delete)
    fun observeGifts(): Flow<List<CloudPlayerGift>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").document(uid).collection("gifts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudPlayerGift::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.claimed }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "users/$uid/gifts")
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun claimGift(giftId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/gifts/$giftId"
        return try {
            db.collection("users").document(uid).collection("gifts").document(giftId)
                .update(
                    mapOf(
                        "claimed" to true,
                        "claimedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { chars[Random.nextInt(chars.length)] }.joinToString("")
    }
}
