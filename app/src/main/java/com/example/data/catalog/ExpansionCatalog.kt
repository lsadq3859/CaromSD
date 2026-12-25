package com.example.data.catalog

import com.example.data.model.AcademyLesson
import com.example.data.model.AiDifficulty
import com.example.data.model.GameCategory
import com.example.data.model.ItemRarity
import com.example.data.model.LiveEventDef
import com.example.data.model.SeasonPassTier
import com.example.data.model.WorldTourCity

object ExpansionCatalog {

    val worldTourCities: List<WorldTourCity> = listOf(
        WorldTourCity(
            id = "wt_cairo",
            nameAr = "القاهرة",
            nameEn = "Cairo",
            venueAr = "صالون النيل الملكي",
            venueEn = "Royal Nile Salon",
            requiredChampionPoints = 0,
            tableColorHex = 0xFF0E743D,
            accentColorHex = 0xFFF6C244,
            carromDifficulty = AiDifficulty.EASY,
            poolDifficulty = AiDifficulty.EASY,
            rewardCoins = 4_000L,
            rewardGems = 20L,
            championPointsReward = 150,
            challengeAr = "فُز بمباراة كيرم وبلياردو لفتح تاج القاهرة",
            challengeEn = "Win a Carrom & Billiards match to claim the Cairo Crown"
        ),
        WorldTourCity(
            id = "wt_dubai",
            nameAr = "دبي",
            nameEn = "Dubai",
            venueAr = "أرينا البرج الذهبي",
            venueEn = "Golden Spire Arena",
            requiredChampionPoints = 150,
            tableColorHex = 0xFF0D5C63,
            accentColorHex = 0xFFFFD54F,
            carromDifficulty = AiDifficulty.MEDIUM,
            poolDifficulty = AiDifficulty.MEDIUM,
            rewardCoins = 8_500L,
            rewardGems = 40L,
            championPointsReward = 220,
            challengeAr = "بطولة المهارة المزدوجة تحت أضواء دبي",
            challengeEn = "Dual-skill showdown under the Dubai skyline"
        ),
        WorldTourCity(
            id = "wt_istanbul",
            nameAr = "إسطنبول",
            nameEn = "Istanbul",
            venueAr = "قصر البوسفور",
            venueEn = "Bosphorus Palace",
            requiredChampionPoints = 350,
            tableColorHex = 0xFF6B1020,
            accentColorHex = 0xFFFFB74D,
            carromDifficulty = AiDifficulty.MEDIUM,
            poolDifficulty = AiDifficulty.HARD,
            rewardCoins = 14_000L,
            rewardGems = 65L,
            championPointsReward = 280,
            challengeAr = "أتقن ضربات الارتداد في قصر البوسفور",
            challengeEn = "Master cushion rebounds at Bosphorus Palace"
        ),
        WorldTourCity(
            id = "wt_paris",
            nameAr = "باريس",
            nameEn = "Paris",
            venueAr = "صالون الإليزيه الكلاسيكي",
            venueEn = "Champs-Élysées Lounge",
            requiredChampionPoints = 600,
            tableColorHex = 0xFF1A2A5E,
            accentColorHex = 0xFF47D8FF,
            carromDifficulty = AiDifficulty.HARD,
            poolDifficulty = AiDifficulty.HARD,
            rewardCoins = 22_000L,
            rewardGems = 90L,
            championPointsReward = 350,
            challengeAr = "تحدي الدقة الكلاسيكية في باريس",
            challengeEn = "Precision grandmaster challenge in Paris"
        ),
        WorldTourCity(
            id = "wt_tokyo",
            nameAr = "طوكيو",
            nameEn = "Tokyo",
            venueAr = "نادي النيون الإمبراطوري",
            venueEn = "Imperial Neon Club",
            requiredChampionPoints = 900,
            tableColorHex = 0xFF281748,
            accentColorHex = 0xFFC06BFF,
            carromDifficulty = AiDifficulty.HARD,
            poolDifficulty = AiDifficulty.EXPERT,
            rewardCoins = 35_000L,
            rewardGems = 130L,
            championPointsReward = 450,
            challengeAr = "مواجهة الأبطال السريعة في طوكيو",
            challengeEn = "High-speed pro duel in Imperial Tokyo"
        ),
        WorldTourCity(
            id = "wt_monaco",
            nameAr = "موناكو",
            nameEn = "Monaco",
            venueAr = "يخت الأبطال العالمي",
            venueEn = "Champions Grand Yacht",
            requiredChampionPoints = 1300,
            tableColorHex = 0xFF0A3A2A,
            accentColorHex = 0xFFFFE694,
            carromDifficulty = AiDifficulty.EXPERT,
            poolDifficulty = AiDifficulty.EXPERT,
            rewardCoins = 75_000L,
            rewardGems = 250L,
            championPointsReward = 650,
            challengeAr = "نهائي CHAMPION OF BOTH العالمي",
            challengeEn = "Global CHAMPION OF BOTH Grand Final"
        )
    )

    val academyLessons: List<AcademyLesson> = listOf(
        AcademyLesson(
            id = "ac_carrom_aim",
            order = 1,
            category = GameCategory.CARROM,
            skillArea = "AIM",
            titleAr = "أساسيات التصويب في الكيرم",
            titleEn = "Carrom Aim Fundamentals",
            descAr = "اضبط موقع المضرب على الخط واضرب الأقراص بدقة نحو الجيوب.",
            descEn = "Position the striker on the baseline and guide coins cleanly to corner pockets.",
            objectiveAr = "أدخل 3 أقراص خلال التدريب",
            objectiveEn = "Pocket 3 discs cleanly during the drill",
            difficulty = AiDifficulty.EASY,
            rewardCoins = 1_500L,
            rewardGems = 10L,
            badgeLabelAr = "قناص الكيرم",
            badgeLabelEn = "Carrom Marksman"
        ),
        AcademyLesson(
            id = "ac_carrom_break",
            order = 2,
            category = GameCategory.CARROM,
            skillArea = "BREAK",
            titleAr = "ضربة البداية القوية",
            titleEn = "Power Break Mastery",
            descAr = "وزّع الأقراص بضربة بداية محسوبة لفتح زوايا التسجيل.",
            descEn = "Scatter the hexagonal rack with controlled force to open clear pocket lanes.",
            objectiveAr = "نفذ ضربة بداية وتجاوز 40 نقطة",
            objectiveEn = "Win the opening practice duel",
            difficulty = AiDifficulty.EASY,
            rewardCoins = 2_000L,
            rewardGems = 15L,
            badgeLabelAr = "ملك الكسر",
            badgeLabelEn = "Break Specialist"
        ),
        AcademyLesson(
            id = "ac_carrom_queen",
            order = 3,
            category = GameCategory.CARROM,
            skillArea = "QUEEN",
            titleAr = "إدخال وتغطية الملكة",
            titleEn = "Queen Capture & Cover",
            descAr = "أدخل القرص الأحمر ثم أتبعه بقرص من لونك لتثبيت النقاط.",
            descEn = "Pocket the red Queen and immediately follow with a covering coin.",
            objectiveAr = "أنهِ تحدي الملكة بنجاح",
            objectiveEn = "Complete the Queen cover challenge",
            difficulty = AiDifficulty.MEDIUM,
            rewardCoins = 3_000L,
            rewardGems = 20L,
            badgeLabelAr = "حارس الملكة",
            badgeLabelEn = "Queen Guardian",
            isTrickShot = true
        ),
        AcademyLesson(
            id = "ac_carrom_rebound",
            order = 4,
            category = GameCategory.CARROM,
            skillArea = "REBOUND",
            titleAr = "ضربات الارتداد والزوايا",
            titleEn = "Carrom Rebound Angles",
            descAr = "استخدم الجدران الخشبية للوصول إلى الأقراص المحجوبة.",
            descEn = "Use wooden cushion bounces to reach blocked discs.",
            objectiveAr = "اجتز تحدي الارتداد",
            objectiveEn = "Pass the cushion rebound drill",
            difficulty = AiDifficulty.HARD,
            rewardCoins = 4_000L,
            rewardGems = 25L,
            badgeLabelAr = "مهندس الزوايا",
            badgeLabelEn = "Angle Architect",
            isTrickShot = true
        ),
        AcademyLesson(
            id = "ac_pool_aim",
            order = 5,
            category = GameCategory.BILLIARDS,
            skillArea = "ANGLE",
            titleAr = "زوايا القطع في البلياردو",
            titleEn = "Pool Cut-Shot Angles",
            descAr = "تعلم خط التصويب ومسار الكرة الهدف بعد الاصطدام.",
            descEn = "Read the ghost-ball aim line and target path after contact.",
            objectiveAr = "أكمل مواجهة 8-Ball التدريبية",
            objectiveEn = "Finish the 8-Ball angle drill",
            difficulty = AiDifficulty.EASY,
            rewardCoins = 1_800L,
            rewardGems = 12L,
            badgeLabelAr = "عين الصقر",
            badgeLabelEn = "Eagle Eye"
        ),
        AcademyLesson(
            id = "ac_pool_spin",
            order = 6,
            category = GameCategory.BILLIARDS,
            skillArea = "SPIN",
            titleAr = "التحكم بالدوران (Spin / English)",
            titleEn = "Spin & English Control",
            descAr = "استخدم أداة الدوران لإيقاف الكرة البيضاء أو سحبها للخلف.",
            descEn = "Use the cue-ball English dial to draw back, follow through, or add side spin.",
            objectiveAr = "تغلب على الخصم باستخدام الدوران",
            objectiveEn = "Complete the English control match",
            difficulty = AiDifficulty.MEDIUM,
            rewardCoins = 2_800L,
            rewardGems = 20L,
            badgeLabelAr = "سيد الدوران",
            badgeLabelEn = "Spin Tactician"
        ),
        AcademyLesson(
            id = "ac_pool_combo",
            order = 7,
            category = GameCategory.BILLIARDS,
            skillArea = "COMBO",
            titleAr = "ترتيب الضربات في 9-Ball",
            titleEn = "9-Ball Run-Out Strategy",
            descAr = "استهدف أقل كرة رقماً وجهّز موقع الكرة البيضاء للضربة التالية.",
            descEn = "Strike the lowest numbered ball first and shape position for the next shot.",
            objectiveAr = "فُز في تحدي 9-Ball",
            objectiveEn = "Win the 9-Ball strategy challenge",
            difficulty = AiDifficulty.HARD,
            rewardCoins = 4_200L,
            rewardGems = 30L,
            badgeLabelAr = "مخطط الطاولة",
            badgeLabelEn = "Table Tactician"
        ),
        AcademyLesson(
            id = "ac_pro_exam",
            order = 8,
            category = GameCategory.BILLIARDS,
            skillArea = "EXAM",
            titleAr = "الاختبار الاحترافي الشامل",
            titleEn = "Pro Mastery Exam",
            descAr = "مواجهة رسمية بقواعد اللعب العادل لتقييم جاهزيتك العالمية.",
            descEn = "Official Fair-Play exam to certify your competitive readiness.",
            objectiveAr = "اهزم الممتحن بمستوى خبير",
            objectiveEn = "Defeat the Expert examiner",
            difficulty = AiDifficulty.EXPERT,
            rewardCoins = 10_000L,
            rewardGems = 60L,
            badgeLabelAr = "أستاذ معتمد",
            badgeLabelEn = "Certified Pro"
        )
    )

    val seasonPassTiers: List<SeasonPassTier> = (1..20).map { tier ->
        val rarity = when {
            tier >= 18 -> ItemRarity.LEGENDARY
            tier >= 12 -> ItemRarity.EPIC
            tier >= 6 -> ItemRarity.RARE
            else -> ItemRarity.COMMON
        }
        SeasonPassTier(
            tier = tier,
            requiredXp = tier * 350,
            freeLabelAr = if (tier % 5 == 0) "${tier * 5} جوهرة" else "${tier * 1200} عملة",
            freeLabelEn = if (tier % 5 == 0) "${tier * 5} Gems" else "${tier * 1200} Coins",
            freeCoins = if (tier % 5 == 0) 0L else tier * 1200L,
            freeGems = if (tier % 5 == 0) tier * 5L else 0L,
            premiumCosmeticAr = when (tier) {
                5 -> "إطار الموسم الملكي"
                10 -> "أثر مضرب الشهب"
                15 -> "مضرب السفير (تجميلي)"
                20 -> "عصا بطل العالم (تجميلية)"
                else -> "شارة وملصق موسمي #$tier"
            },
            premiumCosmeticEn = when (tier) {
                5 -> "Royal Season Frame"
                10 -> "Meteor Trail FX"
                15 -> "Envoy Striker (Cosmetic)"
                20 -> "World Champ Cue (Cosmetic)"
                else -> "Season Sticker & Crest #$tier"
            },
            rarity = rarity
        )
    }

    val defaultLiveEvents: List<LiveEventDef> = listOf(
        LiveEventDef(
            id = "ev_dual_festival",
            titleAr = "مهرجان بطل اللعبتين",
            titleEn = "Champion of Both Festival",
            subtitleAr = "اكسب نقاط مضاعفة في الكيرم والبلياردو هذا الأسبوع",
            subtitleEn = "Double Champion Points across Carrom & Billiards this week",
            remainingLabel = "4d 12h",
            accentHex = 0xFFFFD54F,
            rewardCoins = 25_000L,
            rewardGems = 80L,
            category = GameCategory.CARROM
        ),
        LiveEventDef(
            id = "ev_royal_9ball",
            titleAr = "سهرة 9-Ball الذهبية",
            titleEn = "Golden 9-Ball Night",
            subtitleAr = "مباريات تنافسية متوازنة بدون أفضلية للعصي",
            subtitleEn = "Fair-Play normalized competitive 9-Ball showcase",
            remainingLabel = "2d 06h",
            accentHex = 0xFF47D8FF,
            rewardCoins = 30_000L,
            rewardGems = 100L,
            category = GameCategory.BILLIARDS
        )
    )

    val clubEmblems: List<String> = listOf("🦁", "🦅", "👑", "⚔️", "🔥", "💎", "🌙", "⭐")

    val presetStickers: List<Pair<String, String>> = listOf(
        "stk_clap" to "👏🔥",
        "stk_crown" to "👑✨",
        "stk_cool" to "😎🎯",
        "stk_gg" to "🤝🏆"
    )
}
