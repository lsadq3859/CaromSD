package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "player_profile")
data class PlayerEntity(
    @PrimaryKey val id: Int = 1,
    val username: String = "ProPlayer",
    val countryCode: String = "EG",
    val avatarId: String = "champion_1",
    val frameId: String = "frame_default",
    val level: Int = 12,
    val xp: Int = 1450,
    val coins: Long = 125_000L,
    val gems: Long = 2_450L,
    val wins: Int = 48,
    val losses: Int = 16,
    val rating: Int = 1420,
    // Independent competitive skill ratings (Carrom vs Billiards) + Champion of Both
    val carromRating: Int = 1280,
    val billiardsRating: Int = 1320,
    val carromWins: Int = 22,
    val carromLosses: Int = 8,
    val poolWins: Int = 26,
    val poolLosses: Int = 8,
    val championPoints: Int = 240,
    val seasonXp: Int = 920,
    val seasonClaimedFreeTier: Int = 0,
    val activeClubId: String? = null,
    val activeClubName: String? = null,
    val carromHighestStage: Int = 1,
    val poolHighestStage: Int = 1,
    val equippedCueId: String = "cue_classic",
    val equippedStrikerId: String = "striker_classic",
    val equippedTableId: String = "table_classic",
    val equippedBallSetId: String = "balls_pro",
    val equippedTrailId: String = "trail_gold",
    val equippedVictoryFxId: String = "fx_confetti",
    val dailyStreakDay: Int = 0, // 0..6
    val lastDailyClaimDay: Long = 0L,
    val lastChestClaimMillis: Long = 0L,
    val queenPockets: Int = 0,
    val eightBallWins: Int = 0,
    val tournamentsWon: Int = 0,
    val languageCode: String = "ar",
    val musicEnabled: Boolean = true,
    val musicVolume: Float = 0.35f,
    val sfxEnabled: Boolean = true,
    val sfxVolume: Float = 0.8f,
    val vibrationEnabled: Boolean = true,
    val aimGuideEnabled: Boolean = true,
    val graphicsLevel: Int = 3,
    val leftHandedMode: Boolean = false,
    val reducedMotion: Boolean = false,
    val ambientEnabled: Boolean = true,
    val ambientVolume: Float = 0.40f,
    val cameraSensitivity: Float = 1.0f,
    val playerCode: String = "UCB-${(100000..999999).random()}",
    val totalMatchesStarted: Int = 0,
    val totalMatchesCompleted: Int = 0
)

@Entity(tableName = "owned_items")
data class OwnedItemEntity(
    @PrimaryKey val itemId: String,
    val upgradeLevel: Int = 1 // 1..5
)

@Entity(tableName = "career_stars")
data class CareerStarEntity(
    @PrimaryKey val key: String,
    val stars: Int = 0
)

@Entity(tableName = "match_history")
data class MatchHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val gameMode: String,
    val opponentName: String,
    val won: Boolean,
    val playerScore: Int,
    val opponentScore: Int,
    val coinsDelta: Long,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "mission_progress")
data class MissionProgressEntity(
    @PrimaryKey val missionId: String,
    val progress: Int = 0,
    val claimed: Boolean = false
)

@Entity(tableName = "local_friends")
data class LocalFriendEntity(
    @PrimaryKey val friendId: String,
    val username: String,
    val countryCode: String,
    val level: Int,
    val rankTier: String,
    val status: String
)

@Entity(tableName = "blocked_players")
data class BlockedPlayerEntity(
    @PrimaryKey val playerKey: String,
    val displayName: String,
    val blockedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "academy_progress")
data class AcademyProgressEntity(
    @PrimaryKey val lessonId: String,
    val completed: Boolean = false,
    val bestScore: Int = 0
)

@Entity(tableName = "world_tour_progress")
data class WorldTourProgressEntity(
    @PrimaryKey val cityId: String,
    val carromWon: Boolean = false,
    val poolWon: Boolean = false,
    val rewardClaimed: Boolean = false
)

@Entity(tableName = "saved_highlights")
data class SavedHighlightEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val gameMode: String,
    val title: String,
    val summary: String,
    val savedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "analytics_events")
data class AnalyticsEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val eventName: String,
    val category: String,
    val value: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "ad_policy")
data class AdPolicyEntity(
    @PrimaryKey val id: Int = 1,
    val bannerEnabled: Boolean = true,
    val interstitialEnabled: Boolean = true,
    val rewardedEnabled: Boolean = true,
    val interstitialEveryNMatches: Int = 3,
    val interstitialCooldownSec: Int = 90,
    val dailyRewardedCap: Int = 12,
    val nonPersonalizedAds: Boolean = false,
    val privacyConsentAccepted: Boolean = false,
    val rewardedTodayCount: Int = 0,
    val rewardedLastDay: Long = 0L,
    val lastInterstitialMillis: Long = 0L,
    val offlineMatchesSinceAd: Int = 0
)

@Entity(tableName = "ad_events")
data class AdEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val format: String,           // BANNER, INTERSTITIAL, REWARDED
    val placement: String,        // AdPlacement.key
    val eventType: String,        // IMPRESSION, REWARDED_COMPLETE, CLICK, BLOCKED
    val countryCode: String = "EG",
    val estimatedTestMicros: Long = 0L, // Simulated test eCPM only — NEVER real AdMob revenue
    val rewardCoinsGranted: Long = 0L,
    val isTestMode: Boolean = true,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Dao
interface GameDao {
    @Query("SELECT * FROM player_profile WHERE id = 1")
    fun observePlayer(): Flow<PlayerEntity?>

    @Query("SELECT * FROM player_profile WHERE id = 1")
    suspend fun getPlayer(): PlayerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun savePlayer(player: PlayerEntity)

    @Query("SELECT * FROM owned_items")
    fun observeOwnedItems(): Flow<List<OwnedItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOwnedItem(item: OwnedItemEntity)

    @Query("SELECT * FROM career_stars")
    fun observeCareerStars(): Flow<List<CareerStarEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCareerStar(star: CareerStarEntity)

    @Query("SELECT * FROM match_history ORDER BY timestampMillis DESC LIMIT 50")
    fun observeMatchHistory(): Flow<List<MatchHistoryEntity>>

    @Insert
    suspend fun insertMatchHistory(record: MatchHistoryEntity)

    @Query("SELECT * FROM mission_progress")
    fun observeMissions(): Flow<List<MissionProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMission(mission: MissionProgressEntity)

    @Query("SELECT * FROM local_friends ORDER BY level DESC")
    fun observeFriends(): Flow<List<LocalFriendEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFriend(friend: LocalFriendEntity)

    @Query("DELETE FROM local_friends WHERE friendId = :id")
    suspend fun deleteFriend(id: String)

    @Query("SELECT * FROM blocked_players ORDER BY blockedAtMillis DESC")
    fun observeBlockedPlayers(): Flow<List<BlockedPlayerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBlockedPlayer(player: BlockedPlayerEntity)

    @Query("DELETE FROM blocked_players WHERE playerKey = :key")
    suspend fun unblockPlayer(key: String)

    @Query("SELECT * FROM academy_progress")
    fun observeAcademyProgress(): Flow<List<AcademyProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAcademyProgress(progress: AcademyProgressEntity)

    @Query("SELECT * FROM world_tour_progress")
    fun observeWorldTourProgress(): Flow<List<WorldTourProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorldTourProgress(progress: WorldTourProgressEntity)

    @Query("SELECT * FROM saved_highlights ORDER BY savedAtMillis DESC LIMIT 20")
    fun observeHighlights(): Flow<List<SavedHighlightEntity>>

    @Insert
    suspend fun insertHighlight(highlight: SavedHighlightEntity)

    @Query("SELECT * FROM analytics_events ORDER BY createdAtMillis DESC LIMIT 40")
    fun observeAnalytics(): Flow<List<AnalyticsEventEntity>>

    @Insert
    suspend fun insertAnalytics(event: AnalyticsEventEntity)

    @Query("DELETE FROM career_stars")
    suspend fun clearCareerStars()

    @Query("DELETE FROM match_history")
    suspend fun clearMatchHistory()

    @Query("DELETE FROM mission_progress")
    suspend fun clearMissions()

    @Query("DELETE FROM academy_progress")
    suspend fun clearAcademyProgress()

    @Query("DELETE FROM world_tour_progress")
    suspend fun clearWorldTourProgress()

    @Query("DELETE FROM saved_highlights")
    suspend fun clearHighlights()

    @Query("DELETE FROM blocked_players")
    suspend fun clearBlockedPlayers()

    @Query("DELETE FROM analytics_events")
    suspend fun clearAnalytics()

    @Query("SELECT * FROM ad_policy WHERE id = 1")
    fun observeAdPolicy(): Flow<AdPolicyEntity?>

    @Query("SELECT * FROM ad_policy WHERE id = 1")
    suspend fun getAdPolicy(): AdPolicyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveAdPolicy(policy: AdPolicyEntity)

    @Query("SELECT * FROM ad_events ORDER BY timestampMillis DESC LIMIT 500")
    fun observeAdEvents(): Flow<List<AdEventEntity>>

    @Insert
    suspend fun insertAdEvent(event: AdEventEntity)

    @Query("DELETE FROM ad_events")
    suspend fun clearAdEvents()
}

@Database(
    entities = [
        PlayerEntity::class,
        OwnedItemEntity::class,
        CareerStarEntity::class,
        MatchHistoryEntity::class,
        MissionProgressEntity::class,
        LocalFriendEntity::class,
        BlockedPlayerEntity::class,
        AcademyProgressEntity::class,
        WorldTourProgressEntity::class,
        SavedHighlightEntity::class,
        AnalyticsEventEntity::class,
        AdPolicyEntity::class,
        AdEventEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class GameDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao

    companion object {
        @Volatile
        private var INSTANCE: GameDatabase? = null

        fun getInstance(context: Context): GameDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GameDatabase::class.java,
                    "carrom_billiards_db"
                ).fallbackToDestructiveMigration(true).build().also { INSTANCE = it }
            }
        }
    }
}
