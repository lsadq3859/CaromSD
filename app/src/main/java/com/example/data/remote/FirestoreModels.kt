package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudPlayerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "ProPlayer",
    val countryCode: String = "EG",
    val avatarId: String = "champion_1",
    val frameId: String = "frame_default",
    val level: Long = 1L,
    val xp: Long = 0L,
    val coins: Long = 0L,
    val gems: Long = 0L,
    val wins: Long = 0L,
    val losses: Long = 0L,
    val carromStage: Long = 1L,
    val poolStage: Long = 1L,
    val equippedCueId: String = "cue_classic",
    val equippedStrikerId: String = "striker_classic",
    val equippedTableId: String = "table_classic",
    val rankTier: String = "BRONZE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudLeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "Champion",
    val countryCode: String = "EG",
    val avatarId: String = "champion_1",
    val level: Long = 1L,
    val wins: Long = 0L,
    val losses: Long = 0L,
    val rating: Long = 1000L,
    val rankTier: String = "BRONZE",
    val publicVisible: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudMatchRoom(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val hostUid: String = "",
    val hostName: String = "",
    val hostLevel: Long = 1L,
    val guestUid: String? = null,
    val guestName: String? = null,
    val guestLevel: Long? = null,
    val memberUids: List<String> = emptyList(),
    val gameMode: String = "POOL_8BALL",
    val roomPrivacy: String = "PUBLIC",
    val status: String = "WAITING",
    val turnUid: String = "",
    val shotSeq: Long = 0L,
    val lastShotPayload: String? = null,
    val boardSnapshot: String? = null,
    val winnerUid: String? = null,
    val publicSpectate: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudChatMessage(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val presetKey: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudClub(
    @DocumentId val id: String = "",
    val name: String = "",
    val tag: String = "",
    val emblem: String = "👑",
    val countryCode: String = "EG",
    val description: String = "",
    val leaderUid: String = "",
    val leaderName: String = "",
    val memberCount: Long = 1L,
    val trophies: Long = 0L,
    val weeklyPoints: Long = 0L,
    val publicJoin: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudClubMember(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val role: String = "MEMBER", // LEADER, CO_LEADER, MEMBER
    val level: Long = 1L,
    val contribution: Long = 0L,
    @ServerTimestamp val joinedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudPlayerGift(
    @DocumentId val id: String = "",
    val titleAr: String = "هدية ملكية",
    val titleEn: String = "Royal Gift",
    val messageAr: String = "",
    val messageEn: String = "",
    val rewardCoins: Long = 0L,
    val rewardGems: Long = 0L,
    val claimed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val claimedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudLiveConfig(
    @DocumentId val id: String = "",
    val seasonTitleAr: String = "الموسم 1: تحدي الأبطال",
    val seasonTitleEn: String = "Season 1: Champions Challenge",
    val eventTitleAr: String = "مهرجان بطل اللعبتين",
    val eventTitleEn: String = "Champion of Both Festival",
    val bonusMultiplier: Long = 2L,
    val maintenanceNotice: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)
