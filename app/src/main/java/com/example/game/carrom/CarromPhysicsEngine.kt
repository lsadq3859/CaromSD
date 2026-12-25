package com.example.game.carrom

import com.example.data.model.AiDifficulty
import com.example.data.model.CarromSubMode
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

enum class CarromDiscType { WHITE, BLACK, QUEEN, STRIKER }

data class CarromDisc(
    val id: Int,
    val type: CarromDiscType,
    val x: Float,
    val y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val radius: Float = if (type == CarromDiscType.STRIKER) STRIKER_RADIUS else COIN_RADIUS,
    val pocketed: Boolean = false
) {
    val speed: Float get() = hypot(vx, vy)
}

data class CarromAimPrediction(
    val strikerPathEndX: Float,
    val strikerPathEndY: Float,
    val targetDiscId: Int?,
    val targetDirX: Float = 0f,
    val targetDirY: Float = 0f
)

data class CarromShotCommand(
    val strikerX: Float,
    val strikerY: Float,
    val angleRad: Float,
    val power: Float // 0..1
)

data class CarromStepEvents(
    val discCollisions: Int = 0,
    val wallBounces: Int = 0,
    val maxImpact: Float = 0f,
    val pocketedThisStep: List<CarromDisc> = emptyList()
)

data class CarromBoardState(
    val mode: CarromSubMode = CarromSubMode.CLASSIC,
    val discs: List<CarromDisc> = emptyList(),
    val isPlayerTurn: Boolean = true,
    val turnLabelIndex: Int = 0, // For 2v2: 0=You, 1=Opp1, 2=Ally, 3=Opp2
    val isMoving: Boolean = false,
    val playerScore: Int = 0,
    val opponentScore: Int = 0,
    val playerWhiteCount: Int = 0,
    val opponentBlackCount: Int = 0,
    val queenOwner: Int? = null, // null=on board, 1=player, 2=opponent, -1=pending player cover, -2=pending opp cover
    val shotsTaken: Int = 0,
    val pocketedInTurn: List<CarromDiscType> = emptyList(),
    val strikerBaselineT: Float = 0.5f, // 0..1 along baseline
    val strikerValidPos: Boolean = true,
    val foulMessage: String? = null,
    val gameOver: Boolean = false,
    val playerWon: Boolean = false
)

const val BOARD_SIZE = 1000f
const val INNER_MARGIN = 76f
const val COIN_RADIUS = 24f
const val STRIKER_RADIUS = 31f
const val POCKET_RADIUS = 44f
const val BASELINE_MIN_X = 215f
const val BASELINE_MAX_X = 785f
const val PLAYER_BASELINE_Y = 824f
const val OPPONENT_BASELINE_Y = 176f

object CarromPhysicsEngine {

    val pockets = listOf(
        INNER_MARGIN + 22f to INNER_MARGIN + 22f,
        BOARD_SIZE - INNER_MARGIN - 22f to INNER_MARGIN + 22f,
        INNER_MARGIN + 22f to BOARD_SIZE - INNER_MARGIN - 22f,
        BOARD_SIZE - INNER_MARGIN - 22f to BOARD_SIZE - INNER_MARGIN - 22f
    )

    fun createInitialBoard(
        mode: CarromSubMode = CarromSubMode.CLASSIC,
        trickShotStage: Int? = null
    ): CarromBoardState {
        val discs = mutableListOf<CarromDisc>()
        val cx = BOARD_SIZE / 2f
        val cy = BOARD_SIZE / 2f

        if (trickShotStage != null && trickShotStage > 0) {
            // Specialized trick/challenge setup near pockets for exciting short-shot stages
            val spread = 180f + (trickShotStage % 4) * 35f
            discs.add(CarromDisc(0, CarromDiscType.QUEEN, cx, cy - 60f))
            discs.add(CarromDisc(1, CarromDiscType.WHITE, INNER_MARGIN + spread, INNER_MARGIN + spread * 0.85f))
            discs.add(CarromDisc(2, CarromDiscType.WHITE, BOARD_SIZE - INNER_MARGIN - spread, INNER_MARGIN + spread * 0.85f))
            discs.add(CarromDisc(3, CarromDiscType.WHITE, cx - 90f, cy + 10f))
            discs.add(CarromDisc(4, CarromDiscType.WHITE, cx + 90f, cy + 10f))
            discs.add(CarromDisc(5, CarromDiscType.BLACK, cx, cy - 170f))
            discs.add(CarromDisc(6, CarromDiscType.BLACK, cx - 150f, cy + 110f))
        } else {
            // Authentic hexagonal Carrom rack
            var id = 0
            discs.add(CarromDisc(id++, CarromDiscType.QUEEN, cx, cy))
            val ring1R = COIN_RADIUS * 2.08f
            for (i in 0 until 6) {
                val angle = i * (PI / 3.0)
                val type = if (i % 2 == 0) CarromDiscType.WHITE else CarromDiscType.BLACK
                discs.add(
                    CarromDisc(
                        id++,
                        type,
                        cx + (cos(angle) * ring1R).toFloat(),
                        cy + (sin(angle) * ring1R).toFloat()
                    )
                )
            }
            val ring2R = COIN_RADIUS * 4.02f
            for (i in 0 until 12) {
                val angle = i * (PI / 6.0) + (PI / 12.0)
                val type = if (i % 2 == 0) CarromDiscType.BLACK else CarromDiscType.WHITE
                discs.add(
                    CarromDisc(
                        id++,
                        type,
                        cx + (cos(angle) * ring2R).toFloat(),
                        cy + (sin(angle) * ring2R).toFloat()
                    )
                )
            }
        }

        val strikerX = (BASELINE_MIN_X + BASELINE_MAX_X) / 2f
        discs.add(CarromDisc(99, CarromDiscType.STRIKER, strikerX, PLAYER_BASELINE_Y))

        return CarromBoardState(
            mode = mode,
            discs = discs,
            isPlayerTurn = true,
            strikerBaselineT = 0.5f,
            strikerValidPos = true
        )
    }

    fun baselineX(t: Float): Float = BASELINE_MIN_X + (BASELINE_MAX_X - BASELINE_MIN_X) * t.coerceIn(0f, 1f)

    fun placeStrikerOnBaseline(state: CarromBoardState, t: Float): CarromBoardState {
        val clamped = t.coerceIn(0f, 1f)
        val x = baselineX(clamped)
        val y = if (state.isPlayerTurn) PLAYER_BASELINE_Y else OPPONENT_BASELINE_Y
        val overlaps = state.discs.any {
            it.type != CarromDiscType.STRIKER && !it.pocketed &&
                hypot(it.x - x, it.y - y) < (it.radius + STRIKER_RADIUS + 2f)
        }
        val updated = state.discs.map {
            if (it.type == CarromDiscType.STRIKER) it.copy(x = x, y = y, vx = 0f, vy = 0f, pocketed = false) else it
        }
        return state.copy(discs = updated, strikerBaselineT = clamped, strikerValidPos = !overlaps)
    }

    fun applyShot(state: CarromBoardState, shot: CarromShotCommand, powerStatBoost: Float = 1.0f): CarromBoardState {
        val power = shot.power.coerceIn(0.08f, 1f)
        val speed = (380f + 1380f * power) * powerStatBoost.coerceIn(0.92f, 1.15f)
        val vx = cos(shot.angleRad) * speed
        val vy = sin(shot.angleRad) * speed
        val updated = state.discs.map {
            if (it.type == CarromDiscType.STRIKER) {
                it.copy(x = shot.strikerX, y = shot.strikerY, vx = vx, vy = vy, pocketed = false)
            } else it
        }
        return state.copy(
            discs = updated,
            isMoving = true,
            pocketedInTurn = emptyList(),
            foulMessage = null,
            shotsTaken = if (state.isPlayerTurn) state.shotsTaken + 1 else state.shotsTaken
        )
    }

    fun stepPhysics(state: CarromBoardState, dtSeconds: Float): Pair<CarromBoardState, CarromStepEvents> {
        if (!state.isMoving) return state to CarromStepEvents()
        val subSteps = 6
        val subDt = (dtSeconds.coerceIn(0.001f, 0.033f)) / subSteps
        val mutable = state.discs.toMutableList()
        var collisions = 0
        var bounces = 0
        var maxImpact = 0f
        val pocketedNow = mutableListOf<CarromDisc>()

        val minWall = INNER_MARGIN
        val maxWall = BOARD_SIZE - INNER_MARGIN

        repeat(subSteps) {
            // 1. Move + apply realistic wood surface friction
            for (i in mutable.indices) {
                val d = mutable[i]
                if (d.pocketed) continue
                val spd = hypot(d.vx, d.vy)
                if (spd < 5.5f) {
                    mutable[i] = d.copy(vx = 0f, vy = 0f)
                    continue
                }
                val nx = d.x + d.vx * subDt
                val ny = d.y + d.vy * subDt
                // Coulomb + rolling drag tuned for smooth glossy carrom powder feel
                val drag = (1f - 1.18f * subDt).coerceAtLeast(0.85f)
                val decel = 148f * subDt
                val newSpd = (spd * drag - decel).coerceAtLeast(0f)
                val scale = if (spd > 0f) newSpd / spd else 0f
                mutable[i] = d.copy(x = nx, y = ny, vx = d.vx * scale, vy = d.vy * scale)
            }

            // 2. Check pocket capture
            for (i in mutable.indices) {
                val d = mutable[i]
                if (d.pocketed) continue
                val inPocket = pockets.any { (px, py) ->
                    hypot(d.x - px, d.y - py) < POCKET_RADIUS * (if (d.type == CarromDiscType.STRIKER) 0.90f else 0.96f)
                }
                if (inPocket) {
                    val sunk = d.copy(pocketed = true, vx = 0f, vy = 0f)
                    mutable[i] = sunk
                    pocketedNow.add(sunk)
                }
            }

            // 3. Wall cushion rebound
            for (i in mutable.indices) {
                val d = mutable[i]
                if (d.pocketed) continue
                var x = d.x
                var y = d.y
                var vx = d.vx
                var vy = d.vy
                var hit = false
                if (x - d.radius < minWall) {
                    x = minWall + d.radius
                    vx = -vx * 0.84f
                    hit = true
                } else if (x + d.radius > maxWall) {
                    x = maxWall - d.radius
                    vx = -vx * 0.84f
                    hit = true
                }
                if (y - d.radius < minWall) {
                    y = minWall + d.radius
                    vy = -vy * 0.84f
                    hit = true
                } else if (y + d.radius > maxWall) {
                    y = maxWall - d.radius
                    vy = -vy * 0.84f
                    hit = true
                }
                if (hit) {
                    bounces++
                    val impact = (hypot(vx, vy) / 1400f).coerceIn(0.1f, 1f)
                    if (impact > maxImpact) maxImpact = impact
                    mutable[i] = d.copy(x = x, y = y, vx = vx, vy = vy)
                }
            }

            // 4. Elastic circle-circle collisions
            for (i in 0 until mutable.size) {
                val a = mutable[i]
                if (a.pocketed) continue
                for (j in i + 1 until mutable.size) {
                    val b = mutable[j]
                    if (b.pocketed) continue
                    val dx = b.x - a.x
                    val dy = b.y - a.y
                    val dist = hypot(dx, dy)
                    val minDist = a.radius + b.radius
                    if (dist < minDist && dist > 0.0001f) {
                        val nx = dx / dist
                        val ny = dy / dist
                        val massA = if (a.type == CarromDiscType.STRIKER) 2.2f else 1.0f
                        val massB = if (b.type == CarromDiscType.STRIKER) 2.2f else 1.0f
                        val overlap = minDist - dist
                        val invSum = 1f / (massA + massB)
                        val ax = a.x - nx * overlap * (massB * invSum)
                        val ay = a.y - ny * overlap * (massB * invSum)
                        val bx = b.x + nx * overlap * (massA * invSum)
                        val by = b.y + ny * overlap * (massA * invSum)

                        val rvx = b.vx - a.vx
                        val rvy = b.vy - a.vy
                        val relNorm = rvx * nx + rvy * ny
                        var avx = a.vx
                        var avy = a.vy
                        var bvx = b.vx
                        var bvy = b.vy
                        if (relNorm < 0f) {
                            val restitution = 0.90f
                            val jImp = -(1f + restitution) * relNorm / (1f / massA + 1f / massB)
                            avx -= (jImp / massA) * nx
                            avy -= (jImp / massA) * ny
                            bvx += (jImp / massB) * nx
                            bvy += (jImp / massB) * ny
                            collisions++
                            val impact = (-relNorm / 1200f).coerceIn(0.15f, 1f)
                            if (impact > maxImpact) maxImpact = impact
                        }
                        mutable[i] = a.copy(x = ax, y = ay, vx = avx, vy = avy)
                        mutable[j] = b.copy(x = bx, y = by, vx = bvx, vy = bvy)
                    }
                }
            }
        }

        val allPocketedThisTurn = state.pocketedInTurn + pocketedNow.map { it.type }
        val stillMoving = mutable.any { !it.pocketed && it.speed > 6.5f }
        var nextState = state.copy(
            discs = mutable,
            isMoving = stillMoving,
            pocketedInTurn = allPocketedThisTurn
        )

        if (!stillMoving) {
            nextState = resolveEndOfTurn(nextState)
        }

        return nextState to CarromStepEvents(collisions, bounces, maxImpact, pocketedNow)
    }

    private fun resolveEndOfTurn(state: CarromBoardState): CarromBoardState {
        val sunk = state.pocketedInTurn
        val strikerScratched = sunk.contains(CarromDiscType.STRIKER)
        val sunkCoins = sunk.filter { it != CarromDiscType.STRIKER }
        val isPlayer = state.isPlayerTurn

        var pScore = state.playerScore
        var oScore = state.opponentScore
        var qOwner = state.queenOwner
        var foulMsg: String? = null
        val updatedDiscs = state.discs.toMutableList()
        var keepTurn = false

        // Score coins based on mode
        val whiteSunk = sunkCoins.count { it == CarromDiscType.WHITE }
        val blackSunk = sunkCoins.count { it == CarromDiscType.BLACK }
        val queenSunk = sunkCoins.contains(CarromDiscType.QUEEN)

        if (queenSunk) {
            qOwner = if (isPlayer) -1 else -2
            if (whiteSunk > 0 || blackSunk > 0) {
                qOwner = if (isPlayer) 1 else 2
                if (isPlayer) pScore += 50 else oScore += 50
            } else {
                keepTurn = true
            }
        } else if (qOwner == -1 && isPlayer) {
            if (whiteSunk > 0 || (state.mode == CarromSubMode.FREESTYLE && blackSunk > 0)) {
                qOwner = 1
                pScore += 50
            } else {
                qOwner = null
                // Return queen to center
                val qIdx = updatedDiscs.indexOfFirst { it.type == CarromDiscType.QUEEN }
                if (qIdx >= 0) updatedDiscs[qIdx] = updatedDiscs[qIdx].copy(x = BOARD_SIZE / 2f, y = BOARD_SIZE / 2f, vx = 0f, vy = 0f, pocketed = false)
            }
        } else if (qOwner == -2 && !isPlayer) {
            if (blackSunk > 0 || (state.mode == CarromSubMode.FREESTYLE && whiteSunk > 0)) {
                qOwner = 2
                oScore += 50
            } else {
                qOwner = null
                val qIdx = updatedDiscs.indexOfFirst { it.type == CarromDiscType.QUEEN }
                if (qIdx >= 0) updatedDiscs[qIdx] = updatedDiscs[qIdx].copy(x = BOARD_SIZE / 2f, y = BOARD_SIZE / 2f, vx = 0f, vy = 0f, pocketed = false)
            }
        }

        when (state.mode) {
            CarromSubMode.FREESTYLE -> {
                val pts = whiteSunk * 20 + blackSunk * 10
                if (isPlayer) pScore += pts else oScore += pts
                if (pts > 0 && !strikerScratched) keepTurn = true
            }
            CarromSubMode.DISC_POOL, CarromSubMode.CLASSIC, CarromSubMode.ONE_VS_ONE, CarromSubMode.TWO_VS_TWO, CarromSubMode.PRACTICE -> {
                pScore += whiteSunk * 20
                oScore += blackSunk * 20
                val scoredOwn = if (isPlayer) whiteSunk > 0 else blackSunk > 0
                if (scoredOwn && !strikerScratched) keepTurn = true
            }
        }

        if (strikerScratched) {
            foulMsg = "SCRATCH"
            keepTurn = false
            if (isPlayer && pScore >= 10) pScore -= 10
            if (!isPlayer && oScore >= 10) oScore -= 10
        }

        val whiteRemaining = updatedDiscs.count { it.type == CarromDiscType.WHITE && !it.pocketed }
        val blackRemaining = updatedDiscs.count { it.type == CarromDiscType.BLACK && !it.pocketed }
        val pWhiteTotal = 9 - whiteRemaining
        val oBlackTotal = 9 - blackRemaining

        val gameOver = when (state.mode) {
            CarromSubMode.PRACTICE -> whiteRemaining == 0 && blackRemaining == 0
            CarromSubMode.FREESTYLE -> (whiteRemaining == 0 && blackRemaining == 0) || pScore >= 160 || oScore >= 160
            else -> whiteRemaining == 0 || blackRemaining == 0
        }
        val playerWon = if (gameOver) {
            when {
                whiteRemaining == 0 && blackRemaining > 0 -> true
                blackRemaining == 0 && whiteRemaining > 0 -> false
                else -> pScore >= oScore
            }
        } else false

        val nextIsPlayer = if (state.mode == CarromSubMode.PRACTICE) true else if (keepTurn) isPlayer else !isPlayer
        val nextTurnIdx = if (state.mode == CarromSubMode.TWO_VS_TWO && !keepTurn) (state.turnLabelIndex + 1) % 4 else state.turnLabelIndex

        val resetStrikerY = if (nextIsPlayer) PLAYER_BASELINE_Y else OPPONENT_BASELINE_Y
        val resetStrikerX = baselineX(0.5f)
        val finalDiscs = updatedDiscs.map {
            if (it.type == CarromDiscType.STRIKER) it.copy(x = resetStrikerX, y = resetStrikerY, vx = 0f, vy = 0f, pocketed = false) else it
        }

        return state.copy(
            discs = finalDiscs,
            isPlayerTurn = nextIsPlayer,
            turnLabelIndex = nextTurnIdx,
            isMoving = false,
            playerScore = pScore,
            opponentScore = oScore,
            playerWhiteCount = pWhiteTotal.coerceAtLeast(0),
            opponentBlackCount = oBlackTotal.coerceAtLeast(0),
            queenOwner = qOwner,
            pocketedInTurn = emptyList(),
            strikerBaselineT = 0.5f,
            strikerValidPos = true,
            foulMessage = foulMsg,
            gameOver = gameOver,
            playerWon = playerWon
        )
    }

    fun predictAim(state: CarromBoardState, angleRad: Float): CarromAimPrediction {
        val striker = state.discs.firstOrNull { it.type == CarromDiscType.STRIKER } ?: return CarromAimPrediction(500f, 500f, null)
        val dx = cos(angleRad)
        val dy = sin(angleRad)
        val maxLen = 920f
        var bestT = maxLen
        var hitDisc: CarromDisc? = null
        val minWall = INNER_MARGIN + STRIKER_RADIUS
        val maxWall = BOARD_SIZE - INNER_MARGIN - STRIKER_RADIUS

        // Wall intersection limit
        if (dx < -0.001f) bestT = min(bestT, (minWall - striker.x) / dx)
        if (dx > 0.001f) bestT = min(bestT, (maxWall - striker.x) / dx)
        if (dy < -0.001f) bestT = min(bestT, (minWall - striker.y) / dy)
        if (dy > 0.001f) bestT = min(bestT, (maxWall - striker.y) / dy)

        // Disc circle intersection
        state.discs.forEach { d ->
            if (d.type == CarromDiscType.STRIKER || d.pocketed) return@forEach
            val fx = striker.x - d.x
            val fy = striker.y - d.y
            val r = striker.radius + d.radius
            val b = 2f * (fx * dx + fy * dy)
            val c = fx * fx + fy * fy - r * r
            val disc = b * b - 4f * c
            if (disc >= 0f) {
                val t = (-b - sqrt(disc)) / 2f
                if (t in 2f..bestT) {
                    bestT = t
                    hitDisc = d
                }
            }
        }

        val endX = striker.x + dx * bestT
        val endY = striker.y + dy * bestT
        val hit = hitDisc
        if (hit != null) {
            val ndx = hit.x - endX
            val ndy = hit.y - endY
            val len = hypot(ndx, ndy).coerceAtLeast(0.001f)
            return CarromAimPrediction(endX, endY, hit.id, ndx / len, ndy / len)
        }
        return CarromAimPrediction(endX, endY, null)
    }

    /**
     * Geometric AI shot calculator evaluating live discs against all 4 corner pockets.
     */
    fun chooseAiShot(state: CarromBoardState, difficulty: AiDifficulty): CarromShotCommand {
        val preferred = if (state.mode == CarromSubMode.FREESTYLE) {
            state.discs.filter { !it.pocketed && it.type != CarromDiscType.STRIKER }
        } else {
            val blacks = state.discs.filter { !it.pocketed && it.type == CarromDiscType.BLACK }
            val queen = state.discs.filter { !it.pocketed && it.type == CarromDiscType.QUEEN }
            (queen + blacks).ifEmpty { state.discs.filter { !it.pocketed && it.type != CarromDiscType.STRIKER } }
        }

        var bestScore = Float.NEGATIVE_INFINITY
        var bestShot = CarromShotCommand(baselineX(0.5f), OPPONENT_BASELINE_Y, (PI / 2f).toFloat(), 0.72f)

        val candidateTs = listOf(0.15f, 0.30f, 0.45f, 0.50f, 0.65f, 0.80f, 0.90f)
        for (target in preferred) {
            for ((px, py) in pockets) {
                val pDx = px - target.x
                val pDy = py - target.y
                val pDist = hypot(pDx, pDy).coerceAtLeast(1f)
                val ghostX = target.x - (pDx / pDist) * (COIN_RADIUS + STRIKER_RADIUS)
                val ghostY = target.y - (pDy / pDist) * (COIN_RADIUS + STRIKER_RADIUS)
                for (t in candidateTs) {
                    val sx = baselineX(t)
                    val sy = OPPONENT_BASELINE_Y
                    if (state.discs.any { !it.pocketed && it.type != CarromDiscType.STRIKER && hypot(it.x - sx, it.y - sy) < it.radius + STRIKER_RADIUS + 4f }) continue
                    val shotDx = ghostX - sx
                    val shotDy = ghostY - sy
                    val shotDist = hypot(shotDx, shotDy).coerceAtLeast(1f)
                    if (shotDy < 40f) continue // Only shoot forward from top baseline
                    val align = (shotDx * pDx + shotDy * pDy) / (shotDist * pDist)
                    if (align < 0.2f) continue
                    val bonus = if (target.type == CarromDiscType.QUEEN) 0.45f else 0f
                    val score = align * 2.2f - (shotDist + pDist) / 1600f + bonus
                    if (score > bestScore) {
                        bestScore = score
                        val power = ((shotDist + pDist) / 1150f).coerceIn(0.45f, 0.98f)
                        bestShot = CarromShotCommand(sx, sy, atan2(shotDy, shotDx), power)
                    }
                }
            }
        }

        val angleNoise = ((Random.nextFloat() * 2f - 1f) * difficulty.angleNoiseDeg * PI / 180.0).toFloat()
        val powerNoise = (Random.nextFloat() * 2f - 1f) * difficulty.powerNoise
        return bestShot.copy(
            angleRad = bestShot.angleRad + angleNoise,
            power = (bestShot.power + powerNoise).coerceIn(0.32f, 1.0f)
        )
    }

    fun encodeSnapshot(state: CarromBoardState): String {
        val discsPart = state.discs.joinToString(";") {
            "${it.id},${it.type.ordinal},${"%.1f".format(it.x)},${"%.1f".format(it.y)},${if (it.pocketed) 1 else 0}"
        }
        return "${state.playerScore}|${state.opponentScore}|${if (state.isPlayerTurn) 1 else 0}|$discsPart"
    }
}
