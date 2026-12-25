package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AdEventEntity
import com.example.data.local.AdPolicyEntity
import com.example.data.local.GameDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/**
 * Verifies that upgrading an existing v3 SQLite database to Room v4 using
 * GameDatabase.ALL_MIGRATIONS preserves 100% of old user profile data, owned items,
 * career stars, and match history without falling back to destructive wipe.
 */
@RunWith(RobolectricTestRunner::class)
class DatabaseMigrationTest {

    private fun createLegacyV3Database(context: Context, dbName: String): File {
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()
        if (dbFile.exists()) dbFile.delete()

        val raw = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        raw.version = 3
        raw.execSQL(
            """
            CREATE TABLE `player_profile` (
                `id` INTEGER NOT NULL,
                `username` TEXT NOT NULL,
                `countryCode` TEXT NOT NULL,
                `avatarId` TEXT NOT NULL,
                `frameId` TEXT NOT NULL,
                `level` INTEGER NOT NULL,
                `xp` INTEGER NOT NULL,
                `coins` INTEGER NOT NULL,
                `gems` INTEGER NOT NULL,
                `wins` INTEGER NOT NULL,
                `losses` INTEGER NOT NULL,
                `rating` INTEGER NOT NULL,
                `carromRating` INTEGER NOT NULL,
                `billiardsRating` INTEGER NOT NULL,
                `carromWins` INTEGER NOT NULL,
                `carromLosses` INTEGER NOT NULL,
                `poolWins` INTEGER NOT NULL,
                `poolLosses` INTEGER NOT NULL,
                `championPoints` INTEGER NOT NULL,
                `seasonXp` INTEGER NOT NULL,
                `seasonClaimedFreeTier` INTEGER NOT NULL,
                `activeClubId` TEXT,
                `activeClubName` TEXT,
                `carromHighestStage` INTEGER NOT NULL,
                `poolHighestStage` INTEGER NOT NULL,
                `equippedCueId` TEXT NOT NULL,
                `equippedStrikerId` TEXT NOT NULL,
                `equippedTableId` TEXT NOT NULL,
                `equippedBallSetId` TEXT NOT NULL,
                `equippedTrailId` TEXT NOT NULL,
                `equippedVictoryFxId` TEXT NOT NULL,
                `dailyStreakDay` INTEGER NOT NULL,
                `lastDailyClaimDay` INTEGER NOT NULL,
                `lastChestClaimMillis` INTEGER NOT NULL,
                `queenPockets` INTEGER NOT NULL,
                `eightBallWins` INTEGER NOT NULL,
                `tournamentsWon` INTEGER NOT NULL,
                `languageCode` TEXT NOT NULL,
                `musicEnabled` INTEGER NOT NULL,
                `musicVolume` REAL NOT NULL,
                `sfxEnabled` INTEGER NOT NULL,
                `sfxVolume` REAL NOT NULL,
                `vibrationEnabled` INTEGER NOT NULL,
                `aimGuideEnabled` INTEGER NOT NULL,
                `graphicsLevel` INTEGER NOT NULL,
                `leftHandedMode` INTEGER NOT NULL,
                `reducedMotion` INTEGER NOT NULL,
                `ambientEnabled` INTEGER NOT NULL,
                `ambientVolume` REAL NOT NULL,
                `cameraSensitivity` REAL NOT NULL,
                `playerCode` TEXT NOT NULL,
                `totalMatchesStarted` INTEGER NOT NULL,
                `totalMatchesCompleted` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
        raw.execSQL(
            """
            INSERT INTO `player_profile` VALUES (
                1, 'OldHero', 'SA', 'champion_2', 'frame_gold', 25, 4200,
                77777, 1350, 91, 19, 1680, 1590, 1640, 44, 9, 47, 10,
                510, 1800, 3, 'club_legacy', 'Legacy Kings', 14, 19,
                'cue_gold', 'striker_ruby', 'table_emerald', 'balls_pro',
                'trail_gold', 'fx_confetti', 4, 20001, 900001, 12, 18, 2,
                'ar', 1, 0.4, 1, 0.85, 1, 1, 3, 0, 0, 1, 0.35, 1.2,
                'UCB-777777', 110, 105
            )
            """.trimIndent()
        )
        raw.execSQL("CREATE TABLE `owned_items` (`itemId` TEXT NOT NULL, `upgradeLevel` INTEGER NOT NULL, PRIMARY KEY(`itemId`))")
        raw.execSQL("INSERT INTO `owned_items` VALUES ('striker_ruby', 4)")
        raw.execSQL("CREATE TABLE `career_stars` (`key` TEXT NOT NULL, `stars` INTEGER NOT NULL, PRIMARY KEY(`key`))")
        raw.execSQL("INSERT INTO `career_stars` VALUES ('carrom_14', 3)")
        raw.execSQL(
            """
            CREATE TABLE `match_history` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `gameMode` TEXT NOT NULL,
                `opponentName` TEXT NOT NULL,
                `won` INTEGER NOT NULL,
                `playerScore` INTEGER NOT NULL,
                `opponentScore` INTEGER NOT NULL,
                `coinsDelta` INTEGER NOT NULL,
                `timestampMillis` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        raw.execSQL("INSERT INTO `match_history` (`gameMode`, `opponentName`, `won`, `playerScore`, `opponentScore`, `coinsDelta`, `timestampMillis`) VALUES ('CARROM_CLASSIC', 'Karim', 1, 25, 10, 1500, 1700000000000)")
        raw.execSQL("CREATE TABLE `mission_progress` (`missionId` TEXT NOT NULL, `progress` INTEGER NOT NULL, `claimed` INTEGER NOT NULL, PRIMARY KEY(`missionId`))")
        raw.execSQL("CREATE TABLE `local_friends` (`friendId` TEXT NOT NULL, `username` TEXT NOT NULL, `countryCode` TEXT NOT NULL, `level` INTEGER NOT NULL, `rankTier` TEXT NOT NULL, `status` TEXT NOT NULL, PRIMARY KEY(`friendId`))")
        raw.execSQL("CREATE TABLE `blocked_players` (`playerKey` TEXT NOT NULL, `displayName` TEXT NOT NULL, `blockedAtMillis` INTEGER NOT NULL, PRIMARY KEY(`playerKey`))")
        raw.execSQL("CREATE TABLE `academy_progress` (`lessonId` TEXT NOT NULL, `completed` INTEGER NOT NULL, `bestScore` INTEGER NOT NULL, PRIMARY KEY(`lessonId`))")
        raw.execSQL("CREATE TABLE `world_tour_progress` (`cityId` TEXT NOT NULL, `carromWon` INTEGER NOT NULL, `poolWon` INTEGER NOT NULL, `rewardClaimed` INTEGER NOT NULL, PRIMARY KEY(`cityId`))")
        raw.execSQL("CREATE TABLE `saved_highlights` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `gameMode` TEXT NOT NULL, `title` TEXT NOT NULL, `summary` TEXT NOT NULL, `savedAtMillis` INTEGER NOT NULL)")
        raw.execSQL("CREATE TABLE `analytics_events` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `eventName` TEXT NOT NULL, `category` TEXT NOT NULL, `value` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
        raw.close()
        return dbFile
    }

    @Test
    fun migration3To4PreservesExistingPlayerAndCreatesAdTables() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_test_v3_to_v4.db"
        createLegacyV3Database(context, dbName)

        // Open through Room v4 strictly with explicit migrations (NO destructive fallback)
        val roomDb = Room.databaseBuilder(context, GameDatabase::class.java, dbName)
            .addMigrations(*GameDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()

        try {
            val dao = roomDb.gameDao()
            val player = dao.getPlayer()
            assertNotNull("Legacy v3 player must survive v3->v4 migration", player)
            assertEquals("OldHero", player!!.username)
            assertEquals("SA", player.countryCode)
            assertEquals(25, player.level)
            assertEquals(77777L, player.coins)
            assertEquals(1350L, player.gems)
            assertEquals(91, player.wins)
            assertEquals(14, player.carromHighestStage)
            assertEquals(19, player.poolHighestStage)
            assertEquals("UCB-777777", player.playerCode)

            // Verify legacy rows in other tables survived untouched
            val rawCheck = roomDb.openHelper.readableDatabase
            rawCheck.query("SELECT `upgradeLevel` FROM `owned_items` WHERE `itemId` = 'striker_ruby'").use { c ->
                assertEquals(true, c.moveToFirst())
                assertEquals(4, c.getInt(0))
            }
            rawCheck.query("SELECT `stars` FROM `career_stars` WHERE `key` = 'carrom_14'").use { c ->
                assertEquals(true, c.moveToFirst())
                assertEquals(3, c.getInt(0))
            }
            rawCheck.query("SELECT `opponentName`, `coinsDelta` FROM `match_history`").use { c ->
                assertEquals(true, c.moveToFirst())
                assertEquals("Karim", c.getString(0))
                assertEquals(1500L, c.getLong(1))
            }

            // Verify new v4 tables work cleanly
            dao.saveAdPolicy(AdPolicyEntity(id = 1, bannerEnabled = false, rewardedTodayCount = 2))
            val savedPolicy = dao.getAdPolicy()
            assertNotNull(savedPolicy)
            assertEquals(false, savedPolicy!!.bannerEnabled)
            assertEquals(2, savedPolicy.rewardedTodayCount)

            dao.insertAdEvent(AdEventEntity(format = "BANNER", placement = "HOME_BANNER", eventType = "IMPRESSION"))
            rawCheck.query("SELECT COUNT(*) FROM `ad_events`").use { c ->
                assertEquals(true, c.moveToFirst())
                assertEquals(1, c.getInt(0))
            }
        } finally {
            roomDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun migration1To4AddsMissingColumnsAndPreservesLegacyRow() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_test_v1_to_v4.db"
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()
        if (dbFile.exists()) dbFile.delete()

        val raw = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        raw.version = 1
        // Minimal v1 player_profile without newer expansion columns
        raw.execSQL(
            """
            CREATE TABLE `player_profile` (
                `id` INTEGER NOT NULL,
                `username` TEXT NOT NULL,
                `countryCode` TEXT NOT NULL,
                `avatarId` TEXT NOT NULL,
                `level` INTEGER NOT NULL,
                `xp` INTEGER NOT NULL,
                `coins` INTEGER NOT NULL,
                `gems` INTEGER NOT NULL,
                `wins` INTEGER NOT NULL,
                `losses` INTEGER NOT NULL,
                `rating` INTEGER NOT NULL,
                `carromHighestStage` INTEGER NOT NULL,
                `poolHighestStage` INTEGER NOT NULL,
                `equippedCueId` TEXT NOT NULL,
                `equippedStrikerId` TEXT NOT NULL,
                `equippedTableId` TEXT NOT NULL,
                `dailyStreakDay` INTEGER NOT NULL,
                `lastDailyClaimDay` INTEGER NOT NULL,
                `lastChestClaimMillis` INTEGER NOT NULL,
                `queenPockets` INTEGER NOT NULL,
                `eightBallWins` INTEGER NOT NULL,
                `tournamentsWon` INTEGER NOT NULL,
                `languageCode` TEXT NOT NULL,
                `musicEnabled` INTEGER NOT NULL,
                `musicVolume` REAL NOT NULL,
                `sfxEnabled` INTEGER NOT NULL,
                `sfxVolume` REAL NOT NULL,
                `vibrationEnabled` INTEGER NOT NULL,
                `aimGuideEnabled` INTEGER NOT NULL,
                `graphicsLevel` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
        raw.execSQL(
            """
            INSERT INTO `player_profile` VALUES (
                1, 'VeteranV1', 'EG', 'champion_1', 18, 900, 55555, 420,
                37, 11, 1390, 9, 7, 'cue_classic', 'striker_classic', 'table_classic',
                2, 19900, 1000, 5, 8, 1, 'ar', 1, 0.35, 1, 0.8, 1, 1, 2
            )
            """.trimIndent()
        )
        raw.execSQL("CREATE TABLE `owned_items` (`itemId` TEXT NOT NULL, `upgradeLevel` INTEGER NOT NULL, PRIMARY KEY(`itemId`))")
        raw.execSQL("CREATE TABLE `career_stars` (`key` TEXT NOT NULL, `stars` INTEGER NOT NULL, PRIMARY KEY(`key`))")
        raw.execSQL("CREATE TABLE `match_history` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `gameMode` TEXT NOT NULL, `opponentName` TEXT NOT NULL, `won` INTEGER NOT NULL, `playerScore` INTEGER NOT NULL, `opponentScore` INTEGER NOT NULL, `coinsDelta` INTEGER NOT NULL, `timestampMillis` INTEGER NOT NULL)")
        raw.execSQL("CREATE TABLE `mission_progress` (`missionId` TEXT NOT NULL, `progress` INTEGER NOT NULL, `claimed` INTEGER NOT NULL, PRIMARY KEY(`missionId`))")
        raw.execSQL("CREATE TABLE `local_friends` (`friendId` TEXT NOT NULL, `username` TEXT NOT NULL, `countryCode` TEXT NOT NULL, `level` INTEGER NOT NULL, `rankTier` TEXT NOT NULL, `status` TEXT NOT NULL, PRIMARY KEY(`friendId`))")
        raw.close()

        val roomDb = Room.databaseBuilder(context, GameDatabase::class.java, dbName)
            .addMigrations(*GameDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()

        try {
            val player = roomDb.gameDao().getPlayer()
            assertNotNull("Legacy v1 player must survive v1->v4 migration", player)
            assertEquals("VeteranV1", player!!.username)
            assertEquals(55555L, player.coins)
            assertEquals(420L, player.gems)
            assertEquals(18, player.level)
            assertEquals(9, player.carromHighestStage)
            assertEquals(1.0f, player.cameraSensitivity, 0.001f)
            assertEquals("balls_pro", player.equippedBallSetId)
        } finally {
            roomDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
