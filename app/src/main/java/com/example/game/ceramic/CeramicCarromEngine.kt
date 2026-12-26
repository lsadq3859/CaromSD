package com.example.game.ceramic

import com.example.data.model.AiDifficulty
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Isolated silky-smooth physics engine for Pakistani/Indian Ceramic Carrom.
 *
 * Key physics traits matching real glossy ceramic tile + boric powder + giant hollow ring:
 * - Very low surface damping (long, effortless glide across the glass-like slab).
 * - Heavy giant ring striker mass (3.2x coin mass) for authoritative breaks & bank follow-through.
 * - High sub-stepping (10 sub-steps per frame) so high-speed rings never tunnel or overlap.
 * - Crisp elastic cushion rebound off the thick wooden rails.
 */
object CeramicCarromEngine {

    private const val SUB_STEPS = 12
    private const val MAX_SHOT_SPEED = 2050f
    private const val CERAMIC_DRAG_PER_60HZ = 0.992f // Ultra-fast silky glide on glazed ceramic tile
    private const val STOP_SPEED_THRESHOLD = 10f
    private const val WALL_RESTITUTION = 0.89f
    private const val DISC_RESTITUTION = 0.95f

    private val minWall = CERAMIC_FRAME_MARGIN
    private val maxWall = CERAMIC_BOARD_SIZE - CERAMIC_FRAME_MARGIN

    val pockets: List<Pair<Float, Float>> = listOf(
        Pair(minWall + 20f, minWall + 20f),
        Pair(maxWall - 20f, minWall + 20f),
        Pair(minWall + 20f, maxWall - 20f),
        Pair(maxWall - 20f, maxWall - 20f)
    )

    fun createInitialState(
        difficulty: AiDifficulty = AiDifficulty.MEDIUM,
        themeId: CeramicThemeId = CeramicThemeId.TEAL_PURPLE
    ): CeramicMatchState {
        val discs = mutableListOf<CeramicDisc>()
        val cx = CERAMIC_BOARD_SIZE / 2f
        val cy = CERAMIC_BOARD_SIZE / 2f
        var id = 1

        // 1. Center Red Queen
        discs.add(CeramicDisc(id = id++, type = CeramicDiscType.QUEEN, x = cx, y = cy))

        // 2. Inner ring (6 alternating cream & dark coins)
        val innerR = CERAMIC_COIN_RADIUS * 2.08f
        for (i in 0 until 6) {
            val angle = i * (PI / 3.0) - PI / 2.0
            val type = if (i % 2 == 0) CeramicDiscType.CREAM else CeramicDiscType.DARK
            discs.add(
                CeramicDisc(
                    id = id++,
                    type = type,
                    x = cx + (cos(angle) * innerR).toFloat(),
                    y = cy + (sin(angle) * innerR).toFloat()
                )
            )
        }

        // 3. Outer ring (12 coins: 6 cream, 6 dark, strictly spaced to prevent overlap)
        val outerR = CERAMIC_COIN_RADIUS * 4.14f
        for (i in 0 until 12) {
            val angle = i * (PI / 6.0) - PI / 2.0
            val type = if (i % 2 == 0) CeramicDiscType.CREAM else CeramicDiscType.DARK
            discs.add(
                CeramicDisc(
                    id = id++,
                    type = type,
                    x = cx + (cos(angle) * outerR).toFloat(),
                    y = cy + (sin(angle) * outerR).toFloat()
                )
            )
        }

        // 4. Giant Hollow Ring Striker (on player's white ceramic baseline)
        discs.add(
            CeramicDisc(
                id = 0,
                type = CeramicDiscType.RING_STRIKER,
                x = cx,
                y = CERAMIC_BASELINE_Y
            )
        )

        return CeramicMatchState(
            discs = discs,
            difficulty = difficulty,
            themeId = themeId,
            strikerSliderT = 0.5f,
            strikerValidPos = isValidStrikerPosition(discs, cx, CERAMIC_BASELINE_Y)
        )
    }

    fun isValidStrikerPosition(discs: List<CeramicDisc>, sx: Float, sy: Float): Boolean {
        return discs.none { d ->
            d.type != CeramicDiscType.RING_STRIKER && !d.pocketed &&
                hypot(d.x - sx, d.y - sy) < (CERAMIC_STRIKER_RADIUS + d.radius - 1.5f)
        }
    }

    fun placeStriker(state: CeramicMatchState, sliderT: Float): CeramicMatchState {
        if (state.isMoving || state.gameOver) return state
        val t = sliderT.coerceIn(0f, 1f)
        val sx = CERAMIC_BASELINE_MIN_X + (CERAMIC_BASELINE_MAX_X - CERAMIC_BASELINE_MIN_X) * t
        val sy = if (state.isPlayerTurn) CERAMIC_BASELINE_Y else CERAMIC_OPPONENT_BASELINE_Y
        val updated = state.discs.map { d ->
            if (d.type == CeramicDiscType.RING_STRIKER) d.copy(x = sx, y = sy, vx = 0f, vy = 0f, pocketed = false)
            else d
        }
        return state.copy(
            discs = updated,
            strikerSliderT = t,
            strikerValidPos = isValidStrikerPosition(updated, sx, sy)
        )
    }

    fun applyShot(state: CeramicMatchState, shot: CeramicShotCommand): CeramicMatchState {
        if (state.isMoving || state.gameOver) return state
        val pwr = shot.power.coerceIn(0.08f, 1f)
        val speed = pwr * MAX_SHOT_SPEED
        val vx = cos(shot.angleRad) * speed
        val vy = sin(shot.angleRad) * speed
        val clampedX = shot.strikerX.coerceIn(CERAMIC_BASELINE_MIN_X, CERAMIC_BASELINE_MAX_X)
        val clampedY = if (state.isPlayerTurn) CERAMIC_BASELINE_Y else CERAMIC_OPPONENT_BASELINE_Y

        val updated = state.discs.map { d ->
            if (d.type == CeramicDiscType.RING_STRIKER) {
                d.copy(x = clampedX, y = clampedY, vx = vx, vy = vy, pocketed = false)
            } else d
        }
        return state.copy(
            discs = updated,
            isMoving = true,
            turnPocketedOwn = 0,
            turnPocketedOpponent = 0,
            turnScratched = false,
            foulCode = null
        )
    }

    fun stepPhysics(state: CeramicMatchState, dtSec: Float): Pair<CeramicMatchState, CeramicStepEvents> {
        if (!state.isMoving) return state to CeramicStepEvents()

        val clampedDt = dtSec.coerceIn(0.001f, 0.032f)
        val subDt = clampedDt / SUB_STEPS
        val drag = Math.pow(CERAMIC_DRAG_PER_60HZ.toDouble(), (subDt * 60f).toDouble()).toFloat()

        val discs = state.discs.toMutableList()
        val pocketedNow = mutableListOf<CeramicDisc>()
        var discCollisions = 0
        var wallBounces = 0
        var maxImpact = 0f

        repeat(SUB_STEPS) {
            // 1. Move & apply ultra-smooth ceramic damping
            for (i in discs.indices) {
                val d = discs[i]
                if (d.pocketed) continue
                val nx = d.x + d.vx * subDt
                val ny = d.y + d.vy * subDt
                discs[i] = d.copy(x = nx, y = ny, vx = d.vx * drag, vy = d.vy * drag)
            }

            // 2. Check wide corner pocket capture BEFORE wall bounce
            for (i in discs.indices) {
                val d = discs[i]
                if (d.pocketed) continue
                val captureRadius = if (d.type == CeramicDiscType.RING_STRIKER) {
                    // Giant hollow ring can only scratch if its center dives deeply into pocket mouth
                    CERAMIC_POCKET_RADIUS * 0.72f
                } else {
                    CERAMIC_POCKET_RADIUS - d.radius * 0.12f
                }
                val sunk = pockets.any { (px, py) -> hypot(d.x - px, d.y - py) < captureRadius }
                if (sunk) {
                    val captured = d.copy(vx = 0f, vy = 0f, pocketed = true)
                    discs[i] = captured
                    pocketedNow.add(captured)
                }
            }

            // 3. Thick wooden rail elastic bounce (strict containment)
            for (i in discs.indices) {
                val d = discs[i]
                if (d.pocketed) continue
                var x = d.x
                var y = d.y
                var vx = d.vx
                var vy = d.vy
                var bounced = false
                val lo = minWall + d.radius
                val hi = maxWall - d.radius

                if (x < lo) {
                    x = lo
                    if (vx < 0f) {
                        maxImpact = maxOf(maxImpact, -vx / MAX_SHOT_SPEED)
                        vx = -vx * WALL_RESTITUTION
                        bounced = true
                    }
                } else if (x > hi) {
                    x = hi
                    if (vx > 0f) {
                        maxImpact = maxOf(maxImpact, vx / MAX_SHOT_SPEED)
                        vx = -vx * WALL_RESTITUTION
                        bounced = true
                    }
                }

                if (y < lo) {
                    y = lo
                    if (vy < 0f) {
                        maxImpact = maxOf(maxImpact, -vy / MAX_SHOT_SPEED)
                        vy = -vy * WALL_RESTITUTION
                        bounced = true
                    }
                } else if (y > hi) {
                    y = hi
                    if (vy > 0f) {
                        maxImpact = maxOf(maxImpact, vy / MAX_SHOT_SPEED)
                        vy = -vy * WALL_RESTITUTION
                        bounced = true
                    }
                }

                if (bounced) wallBounces++
                discs[i] = d.copy(x = x, y = y, vx = vx, vy = vy)
            }

            // 4. Mass-weighted elastic collisions + positional separation (zero overlap!)
            for (i in 0 until discs.size) {
                val a = discs[i]
                if (a.pocketed) continue
                for (j in i + 1 until discs.size) {
                    val b = discs[j]
                    if (b.pocketed) continue
                    val dx = b.x - a.x
                    val dy = b.y - a.y
                    val dist = hypot(dx, dy)
                    val minDist = a.radius + b.radius
                    if (dist < minDist && dist > 0.0001f) {
                        val nx = dx / dist
                        val ny = dy / dist
                        val overlap = minDist - dist

                        val invMa = 1f / a.mass
                        val invMb = 1f / b.mass
                        val invSum = invMa + invMb

                        // Separate proportionally by inverse mass
                        val ax = a.x - nx * overlap * (invMa / invSum)
                        val ay = a.y - ny * overlap * (invMa / invSum)
                        val bx = b.x + nx * overlap * (invMb / invSum)
                        val by = b.y + ny * overlap * (invMb / invSum)

                        val rvx = b.vx - a.vx
                        val rvy = b.vy - a.vy
                        val velAlongNormal = rvx * nx + rvy * ny

                        var avx = a.vx
                        var avy = a.vy
                        var bvx = b.vx
                        var bvy = b.vy

                        if (velAlongNormal < 0f) {
                            val impulse = -(1f + DISC_RESTITUTION) * velAlongNormal / invSum
                            avx -= impulse * invMa * nx
                            avy -= impulse * invMa * ny
                            bvx += impulse * invMb * nx
                            bvy += impulse * invMb * ny
                            discCollisions++
                            maxImpact = maxOf(maxImpact, -velAlongNormal / MAX_SHOT_SPEED)
                        }

                        discs[i] = a.copy(
                            x = ax.coerceIn(minWall + a.radius, maxWall - a.radius),
                            y = ay.coerceIn(minWall + a.radius, maxWall - a.radius),
                            vx = avx,
                            vy = avy
                        )
                        discs[j] = b.copy(
                            x = bx.coerceIn(minWall + b.radius, maxWall - b.radius),
                            y = by.coerceIn(minWall + b.radius, maxWall - b.radius),
                            vx = bvx,
                            vy = bvy
                        )
                    }
                }
            }
        }

        // Stop tiny jitter velocities
        var anyMoving = false
        for (i in discs.indices) {
            val d = discs[i]
            if (d.pocketed) continue
            if (d.speed < STOP_SPEED_THRESHOLD) {
                discs[i] = d.copy(vx = 0f, vy = 0f)
            } else {
                anyMoving = true
            }
        }

        var next = state.copy(discs = discs, isMoving = anyMoving)

        // Track events pocketed during this step
        if (pocketedNow.isNotEmpty()) {
            val ownType = if (next.isPlayerTurn) CeramicDiscType.CREAM else CeramicDiscType.DARK
            var ownInc = 0
            var oppInc = 0
            var scratch = next.turnScratched
            var qOwner = next.queenOwner
            var qPendingByPlayer = next.queenPendingByPlayer
            var foul = next.foulCode

            pocketedNow.forEach { d ->
                when (d.type) {
                    CeramicDiscType.RING_STRIKER -> {
                        scratch = true
                        foul = "SCRATCH"
                    }
                    CeramicDiscType.QUEEN -> {
                        if (qOwner == 0) {
                            qOwner = -1
                            qPendingByPlayer = next.isPlayerTurn
                            foul = "QUEEN_PENDING"
                        }
                    }
                    ownType -> ownInc++
                    else -> oppInc++
                }
            }
            next = next.copy(
                turnPocketedOwn = next.turnPocketedOwn + ownInc,
                turnPocketedOpponent = next.turnPocketedOpponent + oppInc,
                turnScratched = scratch,
                queenOwner = qOwner,
                queenPendingByPlayer = qPendingByPlayer,
                foulCode = foul
            )
        }

        // End-of-turn rule resolution when board settles
        if (!anyMoving) {
            next = resolveTurnEnd(next)
        }

        return next to CeramicStepEvents(
            discCollisions = discCollisions,
            wallBounces = wallBounces,
            pocketedThisStep = pocketedNow,
            maxImpact = maxImpact.coerceIn(0f, 1f)
        )
    }

    private fun resolveTurnEnd(state: CeramicMatchState): CeramicMatchState {
        val discs = state.discs.toMutableList()
        var qOwner = state.queenOwner
        var foul = state.foulCode

        val ownType = if (state.isPlayerTurn) CeramicDiscType.CREAM else CeramicDiscType.DARK

        // Scratch penalty: return 1 own pocketed disc to center if available
        if (state.turnScratched) {
            val returnIdx = discs.indexOfFirst { it.type == ownType && it.pocketed }
            if (returnIdx >= 0) {
                val spot = findFreeCenterSpot(discs, discs[returnIdx].radius)
                discs[returnIdx] = discs[returnIdx].copy(x = spot.first, y = spot.second, vx = 0f, vy = 0f, pocketed = false)
            }
            foul = "SCRATCH"
        }

        // Queen cover rule: must pocket an own coin without scratching to secure Queen (+50)
        if (qOwner == -1) {
            if (state.turnPocketedOwn > 0 && !state.turnScratched && state.queenPendingByPlayer == state.isPlayerTurn) {
                qOwner = if (state.isPlayerTurn) 1 else 2
                foul = "QUEEN_SECURED"
            } else if (state.turnPocketedOwn == 0 || state.turnScratched || state.queenPendingByPlayer != state.isPlayerTurn) {
                val qIdx = discs.indexOfFirst { it.type == CeramicDiscType.QUEEN }
                if (qIdx >= 0) {
                    val spot = findFreeCenterSpot(discs, CERAMIC_COIN_RADIUS)
                    discs[qIdx] = discs[qIdx].copy(x = spot.first, y = spot.second, vx = 0f, vy = 0f, pocketed = false)
                }
                qOwner = 0
                foul = "QUEEN_RETURNED"
            }
        }

        val creamPocketed = discs.count { it.type == CeramicDiscType.CREAM && it.pocketed }
        val darkPocketed = discs.count { it.type == CeramicDiscType.DARK && it.pocketed }
        val pScore = creamPocketed * 20 + if (qOwner == 1) 50 else 0
        val oScore = darkPocketed * 20 + if (qOwner == 2) 50 else 0

        val gameOver = creamPocketed == 9 || darkPocketed == 9
        val playerWon = when {
            creamPocketed == 9 -> true
            darkPocketed == 9 -> false
            else -> pScore >= oScore
        }

        val keepTurn = !gameOver && !state.turnScratched && state.turnPocketedOwn > 0
        val nextPlayerTurn = if (gameOver) state.isPlayerTurn else if (keepTurn) state.isPlayerTurn else !state.isPlayerTurn

        // Reposition giant hollow ring on active player's baseline
        val strikerIdx = discs.indexOfFirst { it.type == CeramicDiscType.RING_STRIKER }
        val targetY = if (nextPlayerTurn) CERAMIC_BASELINE_Y else CERAMIC_OPPONENT_BASELINE_Y
        val targetX = CERAMIC_BOARD_SIZE / 2f
        if (strikerIdx >= 0) {
            discs[strikerIdx] = discs[strikerIdx].copy(x = targetX, y = targetY, vx = 0f, vy = 0f, pocketed = false)
        }

        return state.copy(
            discs = discs,
            isPlayerTurn = nextPlayerTurn,
            isMoving = false,
            strikerSliderT = 0.5f,
            strikerValidPos = isValidStrikerPosition(discs, targetX, targetY),
            turnPocketedOwn = 0,
            turnPocketedOpponent = 0,
            turnScratched = false,
            queenOwner = qOwner,
            playerPocketed = creamPocketed,
            opponentPocketed = darkPocketed,
            playerScore = pScore,
            opponentScore = oScore,
            turnCount = state.turnCount + 1,
            foulCode = foul,
            gameOver = gameOver,
            playerWon = playerWon
        )
    }

    private fun findFreeCenterSpot(discs: List<CeramicDisc>, radius: Float): Pair<Float, Float> {
        val cx = CERAMIC_BOARD_SIZE / 2f
        val cy = CERAMIC_BOARD_SIZE / 2f
        if (discs.none { !it.pocketed && it.type != CeramicDiscType.RING_STRIKER && hypot(it.x - cx, it.y - cy) < it.radius + radius + 2f }) {
            return cx to cy
        }
        var dist = radius * 2.2f
        while (dist < 240f) {
            for (step in 0 until 12) {
                val a = step * (PI / 6.0)
                val tx = cx + (cos(a) * dist).toFloat()
                val ty = cy + (sin(a) * dist).toFloat()
                if (discs.none { !it.pocketed && hypot(it.x - tx, it.y - ty) < it.radius + radius + 2f }) {
                    return tx to ty
                }
            }
            dist += radius * 1.4f
        }
        return cx to cy
    }

    fun expireTurnOnTimeout(state: CeramicMatchState): CeramicMatchState {
        if (state.gameOver || state.isMoving) return state
        val nextTurn = !state.isPlayerTurn
        val targetY = if (nextTurn) CERAMIC_BASELINE_Y else CERAMIC_OPPONENT_BASELINE_Y
        val targetX = CERAMIC_BOARD_SIZE / 2f
        val discs = state.discs.map { d ->
            if (d.type == CeramicDiscType.RING_STRIKER) d.copy(x = targetX, y = targetY, vx = 0f, vy = 0f, pocketed = false)
            else d
        }
        return state.copy(
            discs = discs,
            isPlayerTurn = nextTurn,
            strikerSliderT = 0.5f,
            strikerValidPos = isValidStrikerPosition(discs, targetX, targetY),
            foulCode = null,
            turnCount = state.turnCount + 1
        )
    }

    /** Predicts giant hollow ring travel and first hit coin direction for smooth visual aim line. */
    fun predictAim(state: CeramicMatchState, angleRad: Float): CeramicAimPrediction {
        val striker = state.discs.firstOrNull { it.type == CeramicDiscType.RING_STRIKER && !it.pocketed }
            ?: return CeramicAimPrediction(CERAMIC_BOARD_SIZE / 2f, CERAMIC_BOARD_SIZE / 2f, null, 0f, 0f)
        val dx = cos(angleRad)
        val dy = sin(angleRad)
        var bestT = 860f
        var hitDisc: CeramicDisc? = null

        // Check rail wall distance
        val lo = minWall + CERAMIC_STRIKER_RADIUS
        val hi = maxWall - CERAMIC_STRIKER_RADIUS
        if (dx < -0.001f) bestT = minOf(bestT, (lo - striker.x) / dx)
        if (dx > 0.001f) bestT = minOf(bestT, (hi - striker.x) / dx)
        if (dy < -0.001f) bestT = minOf(bestT, (lo - striker.y) / dy)
        if (dy > 0.001f) bestT = minOf(bestT, (hi - striker.y) / dy)

        // Check closest coin collision along ray
        for (d in state.discs) {
            if (d.pocketed || d.type == CeramicDiscType.RING_STRIKER) continue
            val ocX = striker.x - d.x
            val ocY = striker.y - d.y
            val rSum = CERAMIC_STRIKER_RADIUS + d.radius
            val b = ocX * dx + ocY * dy
            val c = ocX * ocX + ocY * ocY - rSum * rSum
            val disc = b * b - c
            if (disc >= 0f) {
                val t = -b - kotlin.math.sqrt(disc)
                if (t > 1f && t < bestT) {
                    bestT = t
                    hitDisc = d
                }
            }
        }

        val endX = (striker.x + dx * bestT).coerceIn(lo, hi)
        val endY = (striker.y + dy * bestT).coerceIn(lo, hi)

        return if (hitDisc != null) {
            val tx = hitDisc.x - endX
            val ty = hitDisc.y - endY
            val tLen = hypot(tx, ty).coerceAtLeast(0.001f)
            CeramicAimPrediction(endX, endY, hitDisc.id, tx / tLen, ty / tLen)
        } else {
            CeramicAimPrediction(endX, endY, null, 0f, 0f)
        }
    }

    /** Local AI opponent targeting dark coins (or Queen if uncovered) with authentic difficulty noise. */
    fun chooseAiShot(state: CeramicMatchState): CeramicShotCommand {
        val diff = state.difficulty
        val candidates = state.discs.filter {
            !it.pocketed && (it.type == CeramicDiscType.DARK || (it.type == CeramicDiscType.QUEEN && state.queenOwner == 0))
        }.ifEmpty {
            state.discs.filter { !it.pocketed && it.type != CeramicDiscType.RING_STRIKER }
        }
        val target = candidates.minByOrNull { d ->
            pockets.minOf { (px, py) -> hypot(px - d.x, py - d.y) }
        } ?: return CeramicShotCommand(CERAMIC_BOARD_SIZE / 2f, CERAMIC_OPPONENT_BASELINE_Y, (PI / 2.0).toFloat(), 0.72f)

        val sx = target.x.coerceIn(CERAMIC_BASELINE_MIN_X, CERAMIC_BASELINE_MAX_X)
        val sy = CERAMIC_OPPONENT_BASELINE_Y
        val safeSx = if (isValidStrikerPosition(state.discs, sx, sy)) sx else CERAMIC_BOARD_SIZE / 2f

        val baseAngle = atan2(target.y - sy, target.x - safeSx)
        val noiseRad = ((Random.nextFloat() * 2f - 1f) * diff.angleNoiseDeg * PI / 180.0).toFloat()
        val power = (0.70f + (Random.nextFloat() * 2f - 1f) * diff.powerNoise).coerceIn(0.45f, 0.96f)

        return CeramicShotCommand(safeSx, sy, baseAngle + noiseRad, power)
    }
}
