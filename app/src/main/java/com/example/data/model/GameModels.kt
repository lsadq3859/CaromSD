package com.example.data.model

enum class AppLanguage(val code: String, val displayName: String, val isRtl: Boolean) {
    ARABIC("ar", "العربية", true),
    ENGLISH("en", "English", false)
}

enum class GraphicsQuality(val level: Int, val labelAr: String, val labelEn: String) {
    LOW(0, "منخفضة", "Low"),
    MEDIUM(1, "متوسطة", "Medium"),
    HIGH(2, "عالية", "High"),
    ULTRA(3, "فائقة 3D", "Ultra 3D")
}

enum class AiDifficulty(val labelAr: String, val labelEn: String, val angleNoiseDeg: Float, val powerNoise: Float, val coinMultiplier: Float) {
    EASY("سهل", "Easy", 7.5f, 0.22f, 1.0f),
    MEDIUM("متوسط", "Medium", 3.6f, 0.12f, 1.5f),
    HARD("صعب", "Hard", 1.5f, 0.06f, 2.2f),
    EXPERT("خبير", "Expert", 0.35f, 0.02f, 3.2f)
}

enum class RankTier(val labelAr: String, val labelEn: String, val minRating: Int, val colorHex: Long) {
    BRONZE("برونزي", "Bronze", 0, 0xFFCD7F32),
    SILVER("فضي", "Silver", 600, 0xFFC0CBD9),
    GOLD("ذهبي", "Gold", 1200, 0xFFFFD54F),
    PLATINUM("بلاتيني", "Platinum", 1800, 0xFF4CE0D2),
    DIAMOND("ماسي", "Diamond", 2400, 0xFF53A8FF),
    LEGEND("أسطوري", "Legend", 3000, 0xFFFF5E7E);

    companion object {
        fun fromRating(rating: Int): RankTier = entries.lastOrNull { rating >= it.minRating } ?: BRONZE
        fun safeParse(raw: String?): RankTier = entries.firstOrNull { it.name == raw } ?: BRONZE
    }
}

enum class GameCategory(val labelAr: String, val labelEn: String) {
    CARROM("الكيرم", "Carrom"),
    BILLIARDS("البلياردو", "Billiards")
}

enum class CarromSubMode(val labelAr: String, val labelEn: String, val ruleKey: String) {
    CLASSIC("كلاسيك", "Classic", "CARROM_CLASSIC"),
    FREESTYLE("فري ستايل", "Freestyle", "CARROM_FREESTYLE"),
    DISC_POOL("ديسك بول", "Disc Pool", "CARROM_DISC"),
    ONE_VS_ONE("1 ضد 1", "1 vs 1", "CARROM_CLASSIC"),
    TWO_VS_TWO("2 ضد 2", "2 vs 2", "CARROM_CLASSIC"),
    PRACTICE("تدريب", "Practice", "CARROM_CLASSIC")
}

enum class PoolSubMode(val labelAr: String, val labelEn: String, val ruleKey: String) {
    EIGHT_BALL("8 Ball Pool", "8 Ball Pool", "POOL_8BALL"),
    NINE_BALL("9 Ball Pool", "9 Ball Pool", "POOL_9BALL"),
    PRACTICE("تدريب", "Practice", "POOL_8BALL"),
    CHALLENGE("تحدي", "Challenge", "POOL_8BALL"),
    TRICK_SHOTS("ضربات خادعة", "Trick Shots", "POOL_8BALL")
}

enum class PlaySource {
    OFFLINE_AI,
    PRACTICE,
    CAREER,
    TOURNAMENT,
    ONLINE_ROOM,
    WORLD_TOUR,
    ACADEMY,
    SPECTATOR
}

enum class ShopCategory(val labelAr: String, val labelEn: String) {
    CUES("عصي البلياردو", "Cue Sticks"),
    STRIKERS("مضارب الكيرم", "Strikers"),
    TABLES("الطاولات", "Tables"),
    ACCESSORIES("الكرات والتأثيرات", "Balls & FX")
}

enum class ItemRarity(val labelAr: String, val labelEn: String, val colorHex: Long) {
    COMMON("عادي", "Common", 0xFF9FB4D6),
    RARE("نادر", "Rare", 0xFF47D8FF),
    EPIC("ملحمي", "Epic", 0xFFC06BFF),
    LEGENDARY("أسطوري", "Legendary", 0xFFFFD54F)
}

data class ShopItem(
    val id: String,
    val category: ShopCategory,
    val nameAr: String,
    val nameEn: String,
    val rarity: ItemRarity,
    val coinPrice: Long,
    val gemPrice: Long,
    val primaryColorHex: Long,
    val secondaryColorHex: Long,
    val accentColorHex: Long,
    val power: Int,
    val aim: Int,
    val spin: Int,
    val accuracy: Int,
    val control: Int,
    val subType: String = "EQUIPMENT" // CUE, STRIKER, TABLE, BALL_SET, TRAIL, ARENA, AVATAR, FRAME, VICTORY_FX
)

data class CareerStage(
    val stageNumber: Int,
    val category: GameCategory,
    val arenaNameAr: String,
    val arenaNameEn: String,
    val titleAr: String,
    val titleEn: String,
    val objectiveAr: String,
    val objectiveEn: String,
    val targetScore: Int,
    val maxShots: Int,
    val difficulty: AiDifficulty,
    val rewardCoins: Long,
    val rewardGems: Long,
    val rewardXp: Int,
    val isTrickShot: Boolean = false
)

data class TournamentDef(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val prizeLabel: String,
    val prizeCoins: Long,
    val prizeGems: Long,
    val entryFee: Long,
    val timerLabel: String,
    val tierColorHex: Long,
    val trophyType: String, // BRONZE, SILVER, GOLD, DIAMOND
    val category: GameCategory,
    val difficulty: AiDifficulty,
    val rounds: Int
)

data class MissionDef(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val isWeekly: Boolean,
    val target: Int,
    val rewardCoins: Long,
    val rewardGems: Long
)

data class AchievementDef(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val descAr: String,
    val descEn: String,
    val rewardGems: Long,
    val iconKey: String
)

data class WorldTourCity(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val venueAr: String,
    val venueEn: String,
    val requiredChampionPoints: Int,
    val tableColorHex: Long,
    val accentColorHex: Long,
    val carromDifficulty: AiDifficulty,
    val poolDifficulty: AiDifficulty,
    val rewardCoins: Long,
    val rewardGems: Long,
    val championPointsReward: Int,
    val challengeAr: String,
    val challengeEn: String
)

data class AcademyLesson(
    val id: String,
    val order: Int,
    val category: GameCategory,
    val skillArea: String, // AIM, ANGLE, SPIN, REBOUND, BREAK, QUEEN, COMBO, EXAM
    val titleAr: String,
    val titleEn: String,
    val descAr: String,
    val descEn: String,
    val objectiveAr: String,
    val objectiveEn: String,
    val difficulty: AiDifficulty,
    val rewardCoins: Long,
    val rewardGems: Long,
    val badgeLabelAr: String,
    val badgeLabelEn: String,
    val isTrickShot: Boolean = false
)

data class SeasonPassTier(
    val tier: Int,
    val requiredXp: Int,
    val freeLabelAr: String,
    val freeLabelEn: String,
    val freeCoins: Long,
    val freeGems: Long,
    val premiumCosmeticAr: String,
    val premiumCosmeticEn: String,
    val rarity: ItemRarity
)

data class LiveEventDef(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val subtitleAr: String,
    val subtitleEn: String,
    val remainingLabel: String,
    val accentHex: Long,
    val rewardCoins: Long,
    val rewardGems: Long,
    val category: GameCategory
)

data class LaunchMatchConfig(
    val category: GameCategory,
    val carromMode: CarromSubMode = CarromSubMode.CLASSIC,
    val poolMode: PoolSubMode = PoolSubMode.EIGHT_BALL,
    val source: PlaySource = PlaySource.OFFLINE_AI,
    val difficulty: AiDifficulty = AiDifficulty.MEDIUM,
    val careerStage: CareerStage? = null,
    val tournament: TournamentDef? = null,
    val tournamentRound: Int = 1,
    val roomId: String? = null,
    val roomCode: String? = null,
    val opponentName: String = "Ahmed",
    val opponentLevel: Int = 38,
    val stakeCoins: Long = 500L,
    val isHost: Boolean = true,
    val worldTourCityId: String? = null,
    val academyLessonId: String? = null,
    val fairPlayNormalized: Boolean = false,
    val isSpectator: Boolean = false
)

sealed interface AppScreen {
    data object Home : AppScreen
    data class GameSelect(val preselectedCategory: GameCategory? = null) : AppScreen
    data class Career(val category: GameCategory = GameCategory.CARROM) : AppScreen
    data class Tournaments(val initialTab: Int = 0) : AppScreen
    data class Shop(val initialCategory: ShopCategory = ShopCategory.CUES) : AppScreen
    data object DailyRewards : AppScreen
    data object Profile : AppScreen
    data object Multiplayer : AppScreen
    data object Settings : AppScreen
    data object WorldTour : AppScreen
    data object Clubs : AppScreen
    data object Academy : AppScreen
    data object SeasonPass : AppScreen
    data object OwnerAdDashboard : AppScreen
    data class CarromMatch(val config: LaunchMatchConfig) : AppScreen
    data class BilliardsMatch(val config: LaunchMatchConfig) : AppScreen
    data class CarromPoolMatch(val initialThemeId: String = "purple") : AppScreen
    data class CeramicCarromMatch(val initialThemeId: String = "teal_purple") : AppScreen
}

data class QuickChatPreset(
    val key: String,
    val ar: String,
    val en: String,
    val emoji: String
)

val QUICK_CHAT_PRESETS = listOf(
    QuickChatPreset("chat_good_luck", "حظاً موفقاً!", "Good luck!", "🍀"),
    QuickChatPreset("chat_nice_shot", "ضربة رائعة!", "Nice shot!", "🔥"),
    QuickChatPreset("chat_well_played", "لعب ممتاز!", "Well played!", "👏"),
    QuickChatPreset("chat_rematch", "مباراة إعادة؟", "Rematch?", "🔄"),
    QuickChatPreset("chat_wow", "مذهل!", "Amazing!", "😮"),
    QuickChatPreset("chat_thanks", "شكراً!", "Thanks!", "🤝")
)
