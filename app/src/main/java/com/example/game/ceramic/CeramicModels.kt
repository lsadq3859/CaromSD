package com.example.game.ceramic

import androidx.compose.ui.graphics.Color
import com.example.data.model.AiDifficulty

// Dedicated standalone dimensions for Pakistani/Indian Ceramic Carrom (Giant Hollow Ring Striker)
const val CERAMIC_BOARD_SIZE = 1000f
const val CERAMIC_FRAME_MARGIN = 66f
const val CERAMIC_POCKET_RADIUS = 62f
const val CERAMIC_COIN_RADIUS = 26f // Larger, clearer, realistic lathe-turned coins
const val CERAMIC_STRIKER_RADIUS = 53f // Giant hollow ring striker (~2.04x coin radius, matches video!)
const val CERAMIC_BASELINE_Y = 812f
const val CERAMIC_OPPONENT_BASELINE_Y = 188f
const val CERAMIC_BASELINE_MIN_X = 215f
const val CERAMIC_BASELINE_MAX_X = 785f
const val CERAMIC_TURN_TIMER_SECONDS = 25

// Mass ratio so the heavy giant ring glides powerfully through clusters
const val CERAMIC_COIN_MASS = 1.0f
const val CERAMIC_STRIKER_MASS = 3.2f

enum class CeramicDiscType {
    CREAM,   // Player discs (glossy pale yellow-cream as seen in the reference video)
    DARK,    // Opponent discs (deep charcoal-slate)
    QUEEN,   // Red Queen (+50 on cover)
    RING_STRIKER // Signature giant hollow ring striker
}

enum class CeramicThemeId(
    val id: String,
    val labelAr: String,
    val labelEn: String,
    val ringLabelAr: String,
    val ringLabelEn: String
) {
    TEAL_PURPLE("teal_purple", "سيراميك فيروزي", "Teal Ceramic", "مضرب بنفسجي", "Purple Ring"),
    EMERALD_BLUE("emerald_blue", "زمردي لاهور", "Lahore Emerald", "مضرب أزرق", "Blue Ring"),
    SLATE_RUBY("slate_ruby", "أردوازي كراتشي", "Karachi Slate", "مضرب ياقوتي", "Ruby Ring"),
    INDIGO_GOLD("indigo_gold", "نيلي ملكي", "Royal Indigo", "مضرب ذهبي", "Gold Ring");

    companion object {
        fun fromId(raw: String?): CeramicThemeId =
            entries.firstOrNull { it.id == raw } ?: TEAL_PURPLE
    }
}

data class CeramicTheme(
    val id: CeramicThemeId,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val tileLight: Color,
    val tileMid: Color,
    val tileDark: Color,
    val railHighlight: Color,
    val railMid: Color,
    val railDark: Color,
    val bracketColor: Color,
    val lineColor: Color,
    val ringHighlight: Color,
    val ringBody: Color,
    val ringShadow: Color,
    val sliderTrackTop: Color,
    val sliderTrackBottom: Color,
    val hudAccent: Color
)

data class CeramicDisc(
    val id: Int,
    val type: CeramicDiscType,
    val x: Float,
    val y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val radius: Float = if (type == CeramicDiscType.RING_STRIKER) CERAMIC_STRIKER_RADIUS else CERAMIC_COIN_RADIUS,
    val mass: Float = if (type == CeramicDiscType.RING_STRIKER) CERAMIC_STRIKER_MASS else CERAMIC_COIN_MASS,
    val pocketed: Boolean = false
) {
    val speed: Float get() = kotlin.math.hypot(vx, vy)
}

data class CeramicShotCommand(
    val strikerX: Float,
    val strikerY: Float,
    val angleRad: Float,
    val power: Float // 0.08..1.0
)

data class CeramicStepEvents(
    val discCollisions: Int = 0,
    val wallBounces: Int = 0,
    val pocketedThisStep: List<CeramicDisc> = emptyList(),
    val maxImpact: Float = 0f
)

data class CeramicAimPrediction(
    val endX: Float,
    val endY: Float,
    val targetDiscId: Int?,
    val targetDirX: Float,
    val targetDirY: Float
)

data class CeramicParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val colorHex: Long,
    val life: Float,
    val radius: Float
)

data class CeramicMatchState(
    val discs: List<CeramicDisc>,
    val difficulty: AiDifficulty = AiDifficulty.MEDIUM,
    val themeId: CeramicThemeId = CeramicThemeId.TEAL_PURPLE,
    val isPlayerTurn: Boolean = true,
    val isMoving: Boolean = false,
    val strikerSliderT: Float = 0.5f,
    val strikerValidPos: Boolean = true,
    val turnPocketedOwn: Int = 0,
    val turnPocketedOpponent: Int = 0,
    val turnScratched: Boolean = false,
    val queenOwner: Int = 0, // 0=on board, -1=pending cover, 1=player, 2=AI
    val queenPendingByPlayer: Boolean = false,
    val playerPocketed: Int = 0,
    val opponentPocketed: Int = 0,
    val playerScore: Int = 0,
    val opponentScore: Int = 0,
    val turnCount: Int = 0,
    val foulCode: String? = null,
    val gameOver: Boolean = false,
    val playerWon: Boolean = false
)
