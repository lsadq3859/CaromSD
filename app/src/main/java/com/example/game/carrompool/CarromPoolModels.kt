package com.example.game.carrompool

import com.example.data.model.AiDifficulty
import kotlin.math.hypot

/**
 * Isolated data models and documented rules for the standalone
 * CARROM POOL – DISC GAME mode.
 *
 * Rules (Local Sandbox — isolated from Classic Carrom, Pakistani/Iranian/Kurdish variants,
 * Ceramic Table, Billiards, Online Rooms, Tournaments, and Wallet Economy):
 * 1. Exact standard hexagonal rack: 9 WHITE + 9 BLACK + 1 RED QUEEN in center (19 discs total).
 * 2. Player targets WHITE discs; Local AI Opponent targets BLACK discs.
 * 3. Red Queen Cover Rule:
 *    - Pocketing the Red Queen enters "pending cover" state and grants a follow-up shot.
 *    - Pocketing your own disc in the same turn or next turn secures/covers the Queen (+50 pts).
 *    - Failing to cover returns the Queen to the board center (nearest non-overlapping spot).
 * 4. Extra Turn: Pocketing one or more of your own discs without a scratch grants another turn.
 * 5. Scratch Foul: Pocketing the striker forfeits the turn and returns 1 pocketed own disc
 *    (if any) to the center to keep the board balanced and authentic.
 * 6. Victory: First player to clear all 9 of their own color discs wins the local match pot.
 */
enum class CpDiscType { WHITE, BLACK, QUEEN, STRIKER }

enum class CpThemeId(
    val id: String,
    val labelAr: String,
    val labelEn: String,
    val potLabel: String
) {
    PURPLE("purple", "البنفسجي الملكي", "Royal Purple", "1000"),
    RED("red", "الأحمر الكريمسون", "Crimson Arena", "500k"),
    BLUE("blue", "الأزرق الملكي", "Cobalt Classic", "100k"),
    EMERALD("emerald", "الأخضر الزمردي", "Emerald Teal", "20 000"),
    GOLD("gold", "الذهبي الإمبراطوري", "Imperial Gold", "1M");

    companion object {
        fun fromId(id: String?): CpThemeId = entries.firstOrNull { it.id == id } ?: PURPLE
    }
}

enum class CpStrikerDesign {
    WHITE_RED_STAR,
    MANDALA_CRIMSON,
    LOTUS_GOLD_INDIGO,
    WHITE_SKY_STAR,
    IMPERIAL_SUNBURST
}

enum class CpCenterOrnament {
    TRIANGLE_RING,
    LATTICE_WEB,
    FLORAL_MANDALA,
    CLEAN_COMPASS,
    ROYAL_SUNBURST
}

enum class CpFrameStyle {
    GOLD_CAPS_DARK_RAIL,
    TRICOLOR_SPORT,
    BEVELED_SKY_GOLD,
    GOLD_CAPS_TEAL_RAIL,
    IMPERIAL_BRONZE_GOLD
}

enum class CpArrowStyle {
    NONE,
    OUTWARD_THIN,
    INWARD_SPEARHEAD,
    DOT_GUIDE,
    ROYAL_DIAMOND
}

data class CpDisc(
    val id: Int,
    val type: CpDiscType,
    val x: Float,
    val y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val radius: Float = if (type == CpDiscType.STRIKER) CP_STRIKER_RADIUS else CP_DISC_RADIUS,
    val pocketed: Boolean = false
) {
    val speed: Float get() = hypot(vx, vy)
}

data class CpAimPrediction(
    val strikerEndX: Float,
    val strikerEndY: Float,
    val targetDiscId: Int?,
    val targetDirX: Float = 0f,
    val targetDirY: Float = 0f,
    val bounceDirX: Float = 0f,
    val bounceDirY: Float = 0f
)

data class CpShotCommand(
    val strikerX: Float,
    val strikerY: Float,
    val angleRad: Float,
    val power: Float // 0..1
)

data class CpStepEvents(
    val discCollisions: Int = 0,
    val wallBounces: Int = 0,
    val maxImpact: Float = 0f,
    val pocketedThisStep: List<CpDisc> = emptyList()
)

data class CpMatchState(
    val discs: List<CpDisc> = emptyList(),
    val isPlayerTurn: Boolean = true,
    val isMoving: Boolean = false,
    val playerPocketed: Int = 0,
    val opponentPocketed: Int = 0,
    val playerScore: Int = 0,
    val opponentScore: Int = 0,
    // null = on board, 1 = player secured, 2 = opp secured, -1 = pending player cover, -2 = pending opp cover
    val queenOwner: Int? = null,
    val strikerSliderT: Float = 0.5f,
    val strikerValidPos: Boolean = true,
    val pocketedInTurn: List<CpDiscType> = emptyList(),
    val turnCount: Int = 1,
    val foulCode: String? = null, // "SCRATCH" | "QUEEN_RETURNED" | "QUEEN_SECURED" | "QUEEN_PENDING"
    val gameOver: Boolean = false,
    val playerWon: Boolean = false,
    val difficulty: AiDifficulty = AiDifficulty.MEDIUM,
    val potLabel: String = "1000"
)

data class CpVisualParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val colorHex: Long,
    val life: Float = 1f,
    val radius: Float = 6f
)

const val CP_BOARD_SIZE = 1000f
const val CP_INNER_MARGIN = 62f
const val CP_DISC_RADIUS = 24f
const val CP_STRIKER_RADIUS = 30.5f
const val CP_POCKET_RADIUS = 46f
const val CP_BASELINE_MIN = 232f
const val CP_BASELINE_MAX = 768f
const val CP_PLAYER_BASELINE_Y = 834f
const val CP_OPPONENT_BASELINE_Y = 166f
const val CP_SIDE_LEFT_X = 166f
const val CP_SIDE_RIGHT_X = 834f
const val CP_TURN_TIMER_SECONDS = 25
