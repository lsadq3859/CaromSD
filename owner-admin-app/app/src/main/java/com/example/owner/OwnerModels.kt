package com.example.owner

const val OWNER_EMAIL = "alzwahrysadq@gmail.com"
const val MAX_GIFT_COINS = 1_000_000L
const val MAX_GIFT_GEMS = 50_000L
const val MAX_TITLE_LEN = 80
const val MAX_NOTE_LEN = 200
const val MAX_TARGET_NAME_LEN = 40
private val VALID_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{1,128}$")

fun isValidFirestoreId(id: String): Boolean = VALID_ID_REGEX.matches(id.trim())

data class PlayerSummary(
    val uid: String,
    val username: String,
    val playerCode: String,
    val level: Long,
    val coins: Long,
    val gems: Long,
    val wins: Long,
    val losses: Long,
    val rankTier: String,
    val countryCode: String
)

data class GiftRecord(
    val id: String,
    val targetUid: String,
    val titleAr: String,
    val titleEn: String,
    val rewardCoins: Long,
    val rewardGems: Long,
    val note: String,
    val claimed: Boolean,
    val issuedBy: String,
    val createdAtMillis: Long?,
    val claimedAtMillis: Long?
)

data class AuditLogRecord(
    val id: String,
    val adminUid: String,
    val action: String,
    val targetUid: String,
    val targetName: String,
    val coins: Long,
    val gems: Long,
    val note: String,
    val createdAtMillis: Long?
)

data class GiftPreset(
    val id: String,
    val labelAr: String,
    val coins: Long,
    val gems: Long,
    val titleAr: String,
    val titleEn: String
)

val DEFAULT_GIFT_PRESETS = listOf(
    GiftPreset("c500", "500 عملة", 500L, 0L, "هدية ترحيبية", "Welcome Gift"),
    GiftPreset("c2500", "2,500 عملة", 2_500L, 0L, "مكافأة الإدارة", "Owner Bonus"),
    GiftPreset("c10000", "10,000 عملة", 10_000L, 0L, "هدية خاصة", "Special Gift"),
    GiftPreset("g100", "100 جوهرة", 0L, 100L, "هدية جواهر", "Gems Gift"),
    GiftPreset("g500", "500 جوهرة", 0L, 500L, "جواهر ملكية", "Royal Gems"),
    GiftPreset("vip", "باقة ملكية", 25_000L, 250L, "الباقة الملكية", "Royal Bundle")
)

enum class OwnerTab(val titleAr: String) {
    SEND("منح هدية"),
    GIFTS("الهدايا"),
    LOGS("السجل")
}

sealed interface AuthGateState {
    data object Checking : AuthGateState
    data class FirebaseMissing(val messageAr: String) : AuthGateState
    data class SignedOut(val errorAr: String? = null) : AuthGateState
    data class Authorized(val uid: String, val email: String) : AuthGateState
}

data class OwnerUiState(
    val authState: AuthGateState = AuthGateState.Checking,
    val activeTab: OwnerTab = OwnerTab.SEND,
    val isBusy: Boolean = false,
    val isRefreshingPlayers: Boolean = false,
    val isRefreshingGifts: Boolean = false,
    val isRefreshingLogs: Boolean = false,
    val players: List<PlayerSummary> = emptyList(),
    val searchQuery: String = "",
    val selectedPlayer: PlayerSummary? = null,
    val manualTargetUid: String = "",
    val coinsInput: String = "2500",
    val gemsInput: String = "0",
    val titleArInput: String = "هدية من الإدارة",
    val titleEnInput: String = "Admin Gift",
    val noteInput: String = "",
    val playerGifts: List<GiftRecord> = emptyList(),
    val auditLogs: List<AuditLogRecord> = emptyList(),
    val statusMessageAr: String? = null,
    val isStatusError: Boolean = false
)
