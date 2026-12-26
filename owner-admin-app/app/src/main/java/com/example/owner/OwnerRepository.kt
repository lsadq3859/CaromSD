package com.example.owner

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.tasks.await
import java.util.UUID

class OwnerRepository(context: Context) {
    private val databaseId = context.applicationContext.getString(R.string.firestore_database_id)

    private fun db(): FirebaseFirestore = Firebase.firestore(databaseId)

    suspend fun loadPlayers(limitCount: Long = 100L): List<PlayerSummary> {
        val snapshot = db().collection("users")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(limitCount)
            .get()
            .await()

        return snapshot.documents.mapNotNull { doc ->
            val uid = doc.id.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            PlayerSummary(
                uid = uid,
                username = doc.getString("username").orEmpty().ifBlank { "لاعب" },
                playerCode = doc.getString("playerCode").orEmpty(),
                level = doc.getLong("level") ?: 1L,
                coins = doc.getLong("coins") ?: 0L,
                gems = doc.getLong("gems") ?: 0L,
                wins = doc.getLong("wins") ?: 0L,
                losses = doc.getLong("losses") ?: 0L,
                rankTier = doc.getString("rankTier").orEmpty().ifBlank { "BRONZE" },
                countryCode = doc.getString("countryCode").orEmpty()
            )
        }
    }

    suspend fun loadPlayerGifts(targetUid: String, limitCount: Long = 50L): List<GiftRecord> {
        val safeUid = targetUid.trim()
        require(isValidFirestoreId(safeUid)) { "معرف اللاعب غير صالح" }

        val snapshot = db().collection("users")
            .document(safeUid)
            .collection("gifts")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limitCount)
            .get()
            .await()

        return snapshot.documents.map { doc ->
            GiftRecord(
                id = doc.id,
                targetUid = safeUid,
                titleAr = doc.getString("titleAr").orEmpty(),
                titleEn = doc.getString("titleEn").orEmpty(),
                rewardCoins = doc.getLong("rewardCoins") ?: 0L,
                rewardGems = doc.getLong("rewardGems") ?: 0L,
                note = doc.getString("note").orEmpty(),
                claimed = doc.getBoolean("claimed") ?: false,
                issuedBy = doc.getString("issuedBy").orEmpty(),
                createdAtMillis = (doc.get("createdAt") as? Timestamp)?.toDate()?.time,
                claimedAtMillis = (doc.get("claimedAt") as? Timestamp)?.toDate()?.time
            )
        }
    }

    suspend fun loadAuditLogs(limitCount: Long = 60L): List<AuditLogRecord> {
        val snapshot = db().collection("adminAuditLogs")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limitCount)
            .get()
            .await()

        return snapshot.documents.map { doc ->
            AuditLogRecord(
                id = doc.id,
                adminUid = doc.getString("adminUid").orEmpty(),
                action = doc.getString("action").orEmpty(),
                targetUid = doc.getString("targetUid").orEmpty(),
                targetName = doc.getString("targetName").orEmpty(),
                coins = doc.getLong("coins") ?: 0L,
                gems = doc.getLong("gems") ?: 0L,
                note = doc.getString("note").orEmpty(),
                createdAtMillis = (doc.get("createdAt") as? Timestamp)?.toDate()?.time
            )
        }
    }

    suspend fun sendGiftAndLog(
        adminUid: String,
        targetUid: String,
        targetName: String,
        coins: Long,
        gems: Long,
        titleAr: String,
        titleEn: String,
        note: String
    ) {
        val safeTargetUid = targetUid.trim()
        require(isValidFirestoreId(safeTargetUid)) { "معرف اللاعب غير صالح" }
        require(coins in 0L..MAX_GIFT_COINS) { "عدد العملات خارج الحد المسموح" }
        require(gems in 0L..MAX_GIFT_GEMS) { "عدد الجواهر خارج الحد المسموح" }
        require(coins > 0L || gems > 0L) { "يجب إدخال عملات أو جواهر أكبر من صفر" }

        val cleanTitleAr = titleAr.trim().ifBlank { "هدية من الإدارة" }.take(MAX_TITLE_LEN)
        val cleanTitleEn = titleEn.trim().ifBlank { "Admin Gift" }.take(MAX_TITLE_LEN)
        val cleanNote = note.trim().take(MAX_NOTE_LEN)
        val cleanTargetName = targetName.trim().take(MAX_TARGET_NAME_LEN)

        val giftId = "gift_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        val logId = "log_${UUID.randomUUID().toString().replace("-", "").take(20)}"

        val giftPayload = mutableMapOf<String, Any>(
            "titleAr" to cleanTitleAr,
            "titleEn" to cleanTitleEn,
            "rewardCoins" to coins,
            "rewardGems" to gems,
            "claimed" to false,
            "issuedBy" to adminUid,
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (cleanNote.isNotEmpty()) {
            giftPayload["note"] = cleanNote
        }

        val logPayload = mutableMapOf<String, Any>(
            "adminUid" to adminUid,
            "action" to "SEND_GIFT",
            "targetUid" to safeTargetUid,
            "coins" to coins,
            "gems" to gems,
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (cleanTargetName.isNotEmpty()) {
            logPayload["targetName"] = cleanTargetName
        }
        if (cleanNote.isNotEmpty()) {
            logPayload["note"] = cleanNote
        }

        val firestore = db()
        val giftRef = firestore.collection("users").document(safeTargetUid)
            .collection("gifts").document(giftId)
        val logRef = firestore.collection("adminAuditLogs").document(logId)

        firestore.runBatch { batch ->
            batch.set(giftRef, giftPayload)
            batch.set(logRef, logPayload)
        }.await()
    }

    suspend fun cancelUnclaimedGiftAndLog(
        adminUid: String,
        gift: GiftRecord,
        targetName: String
    ) {
        require(!gift.claimed) { "لا يمكن إلغاء هدية تم استلامها" }
        require(isValidFirestoreId(gift.targetUid)) { "معرف اللاعب غير صالح" }
        require(isValidFirestoreId(gift.id)) { "معرف الهدية غير صالح" }

        val cleanTargetName = targetName.trim().take(MAX_TARGET_NAME_LEN)
        val cleanNote = "إلغاء هدية غير مستلمة".take(MAX_NOTE_LEN)
        val logId = "log_${UUID.randomUUID().toString().replace("-", "").take(20)}"

        val logPayload = mutableMapOf<String, Any>(
            "adminUid" to adminUid,
            "action" to "CANCEL_GIFT",
            "targetUid" to gift.targetUid,
            "coins" to gift.rewardCoins.coerceIn(0L, MAX_GIFT_COINS),
            "gems" to gift.rewardGems.coerceIn(0L, MAX_GIFT_GEMS),
            "note" to cleanNote,
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (cleanTargetName.isNotEmpty()) {
            logPayload["targetName"] = cleanTargetName
        }

        val firestore = db()
        val giftRef = firestore.collection("users").document(gift.targetUid)
            .collection("gifts").document(gift.id)
        val logRef = firestore.collection("adminAuditLogs").document(logId)

        firestore.runBatch { batch ->
            batch.delete(giftRef)
            batch.set(logRef, logPayload)
        }.await()
    }
}
