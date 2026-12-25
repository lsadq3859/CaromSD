package com.example.data.catalog

import com.example.data.model.AchievementDef
import com.example.data.model.AiDifficulty
import com.example.data.model.CareerStage
import com.example.data.model.GameCategory
import com.example.data.model.ItemRarity
import com.example.data.model.MissionDef
import com.example.data.model.ShopCategory
import com.example.data.model.ShopItem
import com.example.data.model.TournamentDef

object GameCatalog {

    private data class ArenaZone(val nameAr: String, val nameEn: String)

    private val arenas = listOf(
        ArenaZone("صالة القاهرة", "Cairo Lounge"),
        ArenaZone("دبي رويال", "Dubai Royale"),
        ArenaZone("أرينا الرياض", "Riyadh Arena"),
        ArenaZone("قصر إسطنبول", "Istanbul Palace"),
        ArenaZone("صالون باريس", "Paris Salon"),
        ArenaZone("طوكيو نيون", "Tokyo Neon"),
        ArenaZone("نادي لندن", "London Club"),
        ArenaZone("نيويورك لوفت", "New York Loft"),
        ArenaZone("يخت موناكو", "Monaco Yacht"),
        ArenaZone("قاعة الأبطال", "Champions Grand Hall")
    )

    // 55+ Collectible & Upgradable Cue Sticks
    val cues: List<ShopItem> = buildList {
        val prefixes = listOf(
            "كلاسيك" to "Classic",
            "ملكي" to "Royal",
            "ذهبي" to "Golden",
            "ياقوتي" to "Ruby",
            "زمردي" to "Emerald",
            "صفير" to "Sapphire",
            "بركاني" to "Volcanic",
            "نيون" to "Neon",
            "أسطوري" to "Mythic",
            "أبنوس" to "Obsidian",
            "سماوي" to "Celestial"
        )
        val styles = listOf(
            "القيقب" to "Maple",
            "الأبطال" to "Champion",
            "التنين" to "Dragon",
            "الشبح" to "Phantom",
            "السلطان" to "Sovereign"
        )
        val palettes = listOf(
            Triple(0xFF9C6639L, 0xFF3E2210L, 0xFFEED3A2L),
            Triple(0xFF1A2A5EL, 0xFF0A1026L, 0xFFFFD54FL),
            Triple(0xFF6B1020L, 0xFF28050BL, 0xFFFFA726L),
            Triple(0xFF0C5B36L, 0xFF042B18L, 0xFF5CE6A0L),
            Triple(0xFF281748L, 0xFF0E081BL, 0xFF47D8FFL),
            Triple(0xFF1F1F28L, 0xFF08080DL, 0xFFFFC107L)
        )
        var idx = 0
        for (p in prefixes) {
            for (s in styles) {
                idx++
                val tier = (idx - 1) / 14
                val rarity = when (tier) {
                    0 -> ItemRarity.COMMON
                    1 -> ItemRarity.RARE
                    2 -> ItemRarity.EPIC
                    else -> ItemRarity.LEGENDARY
                }
                val pal = palettes[(idx - 1) % palettes.size]
                val baseStat = (42 + idx * 1).coerceAtMost(96)
                val coinPrice = if (idx == 1) 0L else (5000L + (idx * idx * 120L)).coerceAtMost(280000L)
                val gemPrice = if (rarity == ItemRarity.LEGENDARY) (120L + idx * 8L) else 0L
                add(
                    ShopItem(
                        id = if (idx == 1) "cue_classic" else "cue_$idx",
                        category = ShopCategory.CUES,
                        nameAr = "عصا ${p.first} ${s.first}",
                        nameEn = "${p.second} ${s.second} Cue",
                        rarity = rarity,
                        coinPrice = coinPrice,
                        gemPrice = gemPrice,
                        primaryColorHex = pal.first,
                        secondaryColorHex = pal.second,
                        accentColorHex = pal.third,
                        power = (baseStat + (idx % 5)).coerceAtMost(100),
                        aim = (baseStat - 3 + ((idx * 3) % 7)).coerceAtMost(100),
                        spin = (baseStat - 4 + ((idx * 2) % 8)).coerceAtMost(100),
                        accuracy = (baseStat - 2 + (idx % 6)).coerceAtMost(100),
                        control = (baseStat - 1 + ((idx * 4) % 5)).coerceAtMost(100),
                        subType = "CUE"
                    )
                )
            }
        }
    }

    // 32+ Collectible & Upgradable Carrom Strikers
    val strikers: List<ShopItem> = buildList {
        val names = listOf(
            "عاجي كلاسيك" to "Ivory Classic",
            "نجمة البحرية" to "Navy Star",
            "تاج الياقوت" to "Ruby Crown",
            "زهرة الزمرد" to "Emerald Lotus",
            "نصل الأبنوس" to "Obsidian Blade",
            "شمس الذهب" to "Solar Gold",
            "عاصفة الرعد" to "Thunder Strike",
            "لهب العنقاء" to "Phoenix Flame",
            "جليد القطب" to "Arctic Ice",
            "درع الفرسان" to "Knight Shield",
            "قمر الليل" to "Midnight Moon",
            "تاج الإمبراطور" to "Emperor Crest",
            "جوهرة النيل" to "Nile Jewel",
            "سهم الفضاء" to "Cosmic Arrow",
            "نمر الصحراء" to "Desert Tiger",
            "صقر الرياض" to "Riyadh Falcon",
            "بريق الألماس" to "Diamond Prism",
            "قلب المحيط" to "Ocean Heart",
            "حارس المجرة" to "Galaxy Guard",
            "السيف الملكي" to "Royal Saber",
            "نجم الفجر" to "Dawn Star",
            "سحر الشرق" to "Orient Mystic",
            "رمح النور" to "Light Spear",
            "قوة التيتان" to "Titan Force",
            "نسر الذهب" to "Golden Eagle",
            "ياقوتة دبي" to "Dubai Ruby",
            "شهاب الأبطال" to "Champion Comet",
            "درع الملوك" to "Kings Aegis",
            "طيف البرق" to "Volt Phantom",
            "ملك الكيرم" to "Carrom King",
            "التاج الأبدي" to "Eternal Crown",
            "أسطورة الماستر" to "Master Legend"
        )
        val palettes = listOf(
            Triple(0xFF14357AL, 0xFFF6C244L, 0xFFE3F2FDL),
            Triple(0xFFB71C1CL, 0xFFFFD54FL, 0xFFFFCDD2L),
            Triple(0xFF0E6B3CL, 0xFFFFE082L, 0xFFC8E6C9L),
            Triple(0xFF261C4CL, 0xFF47D8FFL, 0xFFEDE7F6L),
            Triple(0xFF3E2723L, 0xFFFFB300L, 0xFFFFECB3L),
            Triple(0xFF121218L, 0xFFFF5E7EL, 0xFFFFD54FL)
        )
        names.forEachIndexed { index, pair ->
            val i = index + 1
            val rarity = when {
                i <= 8 -> ItemRarity.COMMON
                i <= 16 -> ItemRarity.RARE
                i <= 24 -> ItemRarity.EPIC
                else -> ItemRarity.LEGENDARY
            }
            val pal = palettes[index % palettes.size]
            val base = (44 + i * 1.6f).toInt().coerceAtMost(96)
            add(
                ShopItem(
                    id = if (i == 1) "striker_classic" else "striker_$i",
                    category = ShopCategory.STRIKERS,
                    nameAr = pair.first,
                    nameEn = pair.second,
                    rarity = rarity,
                    coinPrice = if (i == 1) 0L else (4000L + i * i * 160L),
                    gemPrice = if (rarity == ItemRarity.LEGENDARY) (90L + i * 6L) else 0L,
                    primaryColorHex = pal.first,
                    secondaryColorHex = pal.second,
                    accentColorHex = pal.third,
                    power = (base + (i % 5)).coerceAtMost(100),
                    aim = (base - 2 + ((i * 3) % 6)).coerceAtMost(100),
                    spin = (base - 5 + (i % 7)).coerceAtMost(100),
                    accuracy = (base - 1 + ((i * 2) % 5)).coerceAtMost(100),
                    control = (base + ((i * 3) % 4)).coerceAtMost(100),
                    subType = "STRIKER"
                )
            )
        }
    }

    // 10 Luxury Wooden, Emerald, Sapphire & Golden Tables
    val tables: List<ShopItem> = listOf(
        ShopItem("table_classic", ShopCategory.TABLES, "خشب التيك الكلاسيكي", "Classic Teak & Emerald", ItemRarity.COMMON, 0L, 0L, 0xFF0E743DL, 0xFFC98A49L, 0xFF6B2D17L, 50, 50, 50, 50, 50, "TABLE"),
        ShopItem("table_mahogany", ShopCategory.TABLES, "ماهوجني ملكي", "Royal Mahogany", ItemRarity.RARE, 18000L, 0L, 0xFF0A6647L, 0xFFB8743AL, 0xFF4A180BL, 58, 60, 55, 62, 60, "TABLE"),
        ShopItem("table_sapphire", ShopCategory.TABLES, "صفير المحيط", "Arctic Sapphire", ItemRarity.RARE, 28000L, 0L, 0xFF0F4C81L, 0xFFD9A66CL, 0xFF1A2954L, 62, 65, 60, 64, 66, "TABLE"),
        ShopItem("table_crimson", ShopCategory.TABLES, "مخمل الياقوت", "Crimson Palace", ItemRarity.EPIC, 45000L, 0L, 0xFF7A1929L, 0xFFE3B178L, 0xFF3E1019L, 68, 70, 68, 70, 72, "TABLE"),
        ShopItem("table_amethyst", ShopCategory.TABLES, "جمشت منتصف الليل", "Midnight Amethyst", ItemRarity.EPIC, 65000L, 80L, 0xFF3A236BL, 0xFFCCA072L, 0xFF1E1138L, 74, 75, 72, 74, 76, "TABLE"),
        ShopItem("table_carbon", ShopCategory.TABLES, "كربون المحترفين", "Carbon Pro Arena", ItemRarity.EPIC, 80000L, 100L, 0xFF1E2A38L, 0xFF8E9BA8L, 0xFF0E141BL, 78, 80, 78, 82, 80, "TABLE"),
        ShopItem("table_oasis", ShopCategory.TABLES, "واحة الصحراء الذهبية", "Desert Gold Oasis", ItemRarity.LEGENDARY, 110000L, 160L, 0xFF126B5CL, 0xFFEAB768L, 0xFF8F5A0AL, 85, 84, 82, 86, 85, "TABLE"),
        ShopItem("table_obsidian", ShopCategory.TABLES, "أوبسيديان نيون", "Obsidian Neon", ItemRarity.LEGENDARY, 135000L, 200L, 0xFF0D2F4FL, 0xFF47D8FFL, 0xFF090C1AL, 88, 88, 86, 88, 90, "TABLE"),
        ShopItem("table_sovereign", ShopCategory.TABLES, "طاولة السلطان الذهبية", "Sovereign Gold", ItemRarity.LEGENDARY, 180000L, 280L, 0xFF0E5E36L, 0xFFFFD54FL, 0xFF6A4005L, 92, 92, 90, 94, 93, "TABLE"),
        ShopItem("table_champions", ShopCategory.TABLES, "طاولة نهائي الأبطال", "Champions Final", ItemRarity.LEGENDARY, 250000L, 400L, 0xFF1B144FL, 0xFFFFE694L, 0xFF8F5A0AL, 98, 96, 95, 97, 98, "TABLE")
    )

    // Balls/Discs skins, Shot Trails, Arenas, Frames, Victory FX
    val accessories: List<ShopItem> = listOf(
        ShopItem("balls_pro", ShopCategory.ACCESSORIES, "كرات برو كلاسيك", "Pro Glossy Balls", ItemRarity.COMMON, 0L, 0L, 0xFFFFFFFFL, 0xFFFFD54FL, 0xFF11153AL, 50, 50, 50, 50, 50, "BALL_SET"),
        ShopItem("balls_crystal", ShopCategory.ACCESSORIES, "كرات الكريستال", "Crystal Prism Set", ItemRarity.RARE, 22000L, 0L, 0xFF47D8FFL, 0xFF1181E8L, 0xFFFFFFFFL, 62, 60, 62, 65, 64, "BALL_SET"),
        ShopItem("balls_gold", ShopCategory.ACCESSORIES, "أقراص وكرات الذهب", "Imperial Gold Set", ItemRarity.LEGENDARY, 95000L, 150L, 0xFFFFD54FL, 0xFFD9951EL, 0xFFFFF8E1L, 84, 82, 84, 86, 85, "BALL_SET"),
        ShopItem("trail_gold", ShopCategory.ACCESSORIES, "أثر الشرر الذهبي", "Golden Spark Trail", ItemRarity.RARE, 15000L, 0L, 0xFFFFD54FL, 0xFFFF9800L, 0xFFFFF3CDL, 60, 55, 65, 60, 60, "TRAIL"),
        ShopItem("trail_plasma", ShopCategory.ACCESSORIES, "أثر البلازما الزرقاء", "Cyan Plasma Trail", ItemRarity.EPIC, 35000L, 60L, 0xFF47D8FFL, 0xFF1181E8L, 0xFFE1F5FEL, 72, 68, 74, 70, 72, "TRAIL"),
        ShopItem("trail_phoenix", ShopCategory.ACCESSORIES, "أثر نار العنقاء", "Phoenix Fire Trail", ItemRarity.LEGENDARY, 75000L, 120L, 0xFFFF5252L, 0xFFFFAB40L, 0xFFFFF8E1L, 86, 80, 88, 84, 84, "TRAIL"),
        ShopItem("frame_gold", ShopCategory.ACCESSORIES, "إطار الذهب الملكي", "Royal Gold Frame", ItemRarity.RARE, 12000L, 0L, 0xFFFFD54FL, 0xFF8F5A0AL, 0xFFFFE694L, 50, 50, 50, 50, 50, "FRAME"),
        ShopItem("frame_diamond", ShopCategory.ACCESSORIES, "إطار الألماس الأسطوري", "Diamond Legend Frame", ItemRarity.LEGENDARY, 60000L, 110L, 0xFF53A8FFL, 0xFF1A237EL, 0xFFE3F2FDL, 50, 50, 50, 50, 50, "FRAME"),
        ShopItem("fx_confetti", ShopCategory.ACCESSORIES, "انفجار التتويج الذهبي", "Golden Trophy Burst", ItemRarity.EPIC, 40000L, 70L, 0xFFFFD54FL, 0xFF42DC46L, 0xFFE62E4DL, 50, 50, 50, 50, 50, "VICTORY_FX"),
        ShopItem("fx_lightning", ShopCategory.ACCESSORIES, "صاعقة النصر", "Champion Lightning", ItemRarity.LEGENDARY, 85000L, 140L, 0xFF47D8FFL, 0xFFFFD54FL, 0xFFFFFFFFL, 50, 50, 50, 50, 50, "VICTORY_FX")
    )

    val allShopItems: List<ShopItem> = cues + strikers + tables + accessories

    fun findItem(id: String): ShopItem? = allShopItems.firstOrNull { it.id == id }

    // 100 Career Stages for Carrom
    val carromCareerStages: List<CareerStage> = (1..100).map { stage ->
        val zone = arenas[((stage - 1) / 10).coerceIn(0, arenas.lastIndex)]
        val difficulty = when {
            stage <= 20 -> AiDifficulty.EASY
            stage <= 45 -> AiDifficulty.MEDIUM
            stage <= 75 -> AiDifficulty.HARD
            else -> AiDifficulty.EXPERT
        }
        val targetScore = (40 + stage * 4).coerceAtMost(260)
        val isTrick = stage % 7 == 0
        CareerStage(
            stageNumber = stage,
            category = GameCategory.CARROM,
            arenaNameAr = zone.nameAr,
            arenaNameEn = zone.nameEn,
            titleAr = if (isTrick) "تحدي الكيرم #$stage" else "المرحلة $stage",
            titleEn = if (isTrick) "Carrom Challenge #$stage" else "Stage $stage",
            objectiveAr = if (isTrick) "أدخل الملكة والأقراص خلال ${6 + (stage % 5)} ضربات" else "تغلب على الخصم وأدخل الأقراص ($targetScore نقطة)",
            objectiveEn = if (isTrick) "Pocket discs & Queen within ${6 + (stage % 5)} shots" else "Beat opponent & score $targetScore pts",
            targetScore = targetScore,
            maxShots = if (isTrick) 6 + (stage % 5) else 25,
            difficulty = difficulty,
            rewardCoins = 800L + stage * 220L,
            rewardGems = if (stage % 5 == 0) 15L + (stage / 5) * 3L else 0L,
            rewardXp = 120 + stage * 12,
            isTrickShot = isTrick
        )
    }

    // 100 Career Stages for Billiards
    val billiardsCareerStages: List<CareerStage> = (1..100).map { stage ->
        val zone = arenas[((stage - 1) / 10).coerceIn(0, arenas.lastIndex)]
        val difficulty = when {
            stage <= 20 -> AiDifficulty.EASY
            stage <= 45 -> AiDifficulty.MEDIUM
            stage <= 75 -> AiDifficulty.HARD
            else -> AiDifficulty.EXPERT
        }
        val isTrick = stage % 6 == 0
        CareerStage(
            stageNumber = stage,
            category = GameCategory.BILLIARDS,
            arenaNameAr = zone.nameAr,
            arenaNameEn = zone.nameEn,
            titleAr = if (isTrick) "ضربة خادعة #$stage" else "المرحلة $stage",
            titleEn = if (isTrick) "Trick Shot #$stage" else "Stage $stage",
            objectiveAr = if (isTrick) "أدخل الكرة الهدف في أقل من ${5 + (stage % 4)} ضربات" else "اهزم الخصم في ${if (stage % 2 == 0) "9 Ball" else "8 Ball"}",
            objectiveEn = if (isTrick) "Clear target balls in ${5 + (stage % 4)} shots" else "Win the ${if (stage % 2 == 0) "9-Ball" else "8-Ball"} match",
            targetScore = 100 + stage * 10,
            maxShots = if (isTrick) 5 + (stage % 4) else 30,
            difficulty = difficulty,
            rewardCoins = 1000L + stage * 260L,
            rewardGems = if (stage % 5 == 0) 20L + (stage / 5) * 4L else 0L,
            rewardXp = 140 + stage * 14,
            isTrickShot = isTrick
        )
    }

    // Tournaments matching reference screenshot!
    val tournaments: List<TournamentDef> = listOf(
        TournamentDef(
            id = "tour_daily",
            titleAr = "بطولة\nيومية",
            titleEn = "Daily\nCup",
            prizeLabel = "10K",
            prizeCoins = 10_000L,
            prizeGems = 25L,
            entryFee = 1_000L,
            timerLabel = "2h",
            tierColorHex = 0xFFCD7F32L,
            trophyType = "BRONZE",
            category = GameCategory.CARROM,
            difficulty = AiDifficulty.EASY,
            rounds = 3
        ),
        TournamentDef(
            id = "tour_weekly",
            titleAr = "بطولة\nأسبوعية",
            titleEn = "Weekly\nOpen",
            prizeLabel = "100K",
            prizeCoins = 100_000L,
            prizeGems = 100L,
            entryFee = 5_000L,
            timerLabel = "3d",
            tierColorHex = 0xFFC0CBD9L,
            trophyType = "SILVER",
            category = GameCategory.BILLIARDS,
            difficulty = AiDifficulty.MEDIUM,
            rounds = 3
        ),
        TournamentDef(
            id = "tour_world",
            titleAr = "بطولة\nعالمية",
            titleEn = "World\nSeries",
            prizeLabel = "1M",
            prizeCoins = 1_000_000L,
            prizeGems = 400L,
            entryFee = 25_000L,
            timerLabel = "7d",
            tierColorHex = 0xFFFFD54FL,
            trophyType = "GOLD",
            category = GameCategory.BILLIARDS,
            difficulty = AiDifficulty.HARD,
            rounds = 4
        ),
        TournamentDef(
            id = "tour_champions",
            titleAr = "بطولة\nالأبطال",
            titleEn = "Champions\nDiamond",
            prizeLabel = "5M",
            prizeCoins = 5_000_000L,
            prizeGems = 1_200L,
            entryFee = 100_000L,
            timerLabel = "14d",
            tierColorHex = 0xFF53A8FFL,
            trophyType = "DIAMOND",
            category = GameCategory.CARROM,
            difficulty = AiDifficulty.EXPERT,
            rounds = 4
        )
    )

    val missions: List<MissionDef> = listOf(
        MissionDef("m_win_1", "اربح مباراة واحدة اليوم", "Win 1 match today", false, 1, 2500L, 15L),
        MissionDef("m_pocket_10", "أدخل 10 كرات أو أقراص", "Pocket 10 balls or discs", false, 10, 4000L, 25L),
        MissionDef("m_play_3", "العب 3 مباريات بأي وضع", "Play 3 matches in any mode", false, 3, 3500L, 20L),
        MissionDef("mw_win_10", "اربح 10 مباريات هذا الأسبوع", "Win 10 matches this week", true, 10, 25000L, 120L),
        MissionDef("mw_upgrade", "طوّر عصا أو مضرباً مرة واحدة", "Upgrade any cue or striker", true, 1, 15000L, 75L)
    )

    val achievements: List<AchievementDef> = listOf(
        AchievementDef("ach_first_win", "أول انتصار", "First Victory", "اربح مباراتك الأولى", "Win your first match", 30L, "trophy"),
        AchievementDef("ach_queen", "صائد الملكة", "Queen Hunter", "أدخل قرص الملكة في الكيرم", "Pocket the Carrom Queen", 50L, "star"),
        AchievementDef("ach_8ball", "ملك الثمانية", "8-Ball Monarch", "اربح مباراة 8 Ball Pool", "Win an 8-Ball Pool match", 50L, "circle"),
        AchievementDef("ach_collector", "جامع الأساطير", "Legend Collector", "امتلك 5 أدوات في المتجر", "Own 5 items from the shop", 80L, "bag"),
        AchievementDef("ach_career_10", "بطل المراحل", "Career Rising", "تجاوز 10 مراحل في طور المهنة", "Complete 10 Career stages", 100L, "map"),
        AchievementDef("ach_champion", "بطل البطولة", "Tournament Champ", "اربح بطولة كاملة", "Win a full tournament", 250L, "crown")
    )

    val dailyStreakRewards: List<Pair<Long, Long>> = listOf(
        2_500L to 10L,
        4_000L to 15L,
        6_000L to 25L,
        9_000L to 35L,
        12_000L to 50L,
        18_000L to 75L,
        35_000L to 150L
    )
}
