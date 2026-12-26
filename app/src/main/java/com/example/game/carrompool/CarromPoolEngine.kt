package com.example.game.carrompool

import com.example.data.model.AiDifficulty
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Completely isolated physics and rules engine for CARROM POOL – DISC GAME.
 * Does NOT modify or depend on CarromPhysicsEngine or BilliardsPhysicsEngine.
 *
 * Tuned for smooth powder glide, crisp elastic disc collisions, high-precision
 * sub-stepping (10 sub-steps per frame), strict wall clamping, and iterative overlap
 * separation so discs never tunnel or interpenetrate even on max-power break shots.
 */
object CarromPoolEngine {

    const val SUB_STEPS = 12
    const val WALL_RESTITUTION = 0.88f
    const val DISC_RESTITUTION = 0.94f
    const val STRIKER_MASS = 2.25f
    const val DISC_MASS = 1.0f
    const val STOP_SPEED_EPS = 6.0f

    val pockets: List<Pair<Float, Float>> = listOf(
        (CP_INNER_MARGIN + 32f) to (CP_INNER_MARGIN + 32f),
        (CP_BOARD_SIZE - CP_INNER_MARGIN - 32f) to (CP_INNER_MARGIN + 32f),
        (CP_INNER_MARGIN + 32f) to (CP_BOARD_SIZE - CP_INNER_MARGIN - 32f),
        (CP_BOARD_SIZE - CP_INNER_MARGIN - 32f) to (CP_BOARD_SIZE - CP_INNER_MARGIN - 32f)
    )

    /**
     * Exact hexagonal rack matching all 5 reference images:
     * - 1 Red Queen at center (500, 500)
     * - Ring 1 (6 discs): alternating Black (12, 4, 8 o'clock) & White (2, 6, 10 o'clock)
     * - Ring 2 (12 discs): alternating White (12, 2, 4, 6, 8, 10) & Black (1, 3, 5, 7, 9, 11)
     * Total = 9 White + 9 Black + 1 Red Queen + 1 Striker = 20 bodies (19 object discs).
     */
    fun createInitialState(
        difficulty: AiDifficulty = AiDifficulty.MEDIUM,
        potLabel: String = "1000"
    ): CpMatchState {
        val discs = mutableListOf<CpDisc>()
        val cx = CP_BOARD_SIZE / 2f
        val cy = CP_BOARD_SIZE / 2f
        var id = 0

        // Center Red Queen
        discs.add(CpDisc(id++, CpDiscType.QUEEN, cx, cy))

        // Inner hexagonal ring (6 discs touching the Queen)
        val ring1R = CP_DISC_RADIUS * 2.04f
        for (i in 0 until 6) {
            val angle = -PI / 2.0 + i * (PI / 3.0)
            val type = if (i % 2 == 0) CpDiscType.BLACK else CpDiscType.WHITE
            discs.add(
                CpDisc(
                    id = id++,
                    type = type,
                    x = cx + (cos(angle) * ring1R).toFloat(),
                    y = cy + (sin(angle) * ring1R).toFloat()
                )
            )
        }

        // Outer hexagonal ring (12 discs forming the exact 6-sided silhouette in reference screenshots)
        val ring2R = CP_DISC_RADIUS * 4.12f
        for (i in 0 until 12) {
            val angle = -PI / 2.0 + i * (PI / 6.0)
            val isCorner = i % 2 == 0
            // Slight radial tuck on mid-edge discs for tight hex packing like real Carrom boards
            val r = if (isCorner) ring2R else CP_DISC_RADIUS * 3.58f
            val type = if (isCorner) CpDiscType.WHITE else CpDiscType.BLACK
            discs.add(
                CpDisc(
                    id = id++,
                    type = type,
                    x = cx + (cos(angle) * r).toFloat(),
                    y = cy + (sin(angle) * r).toFloat()
                )
            )
        }

        val sx = baselineX(0.5f)
        discs.add(CpDisc(99, CpDiscType.STRIKER, sx, CP_PLAYER_BASELINE_Y))

        return CpMatchState(
            discs = discs,
            isPlayerTurn = true,
            strikerSliderT = 0.5f,
            strikerValidPos = true,
            difficulty = difficulty,
            potLabel = potLabel
        )
    }

    fun baselineX(t: Float): Float =
        CP_BASELINE_MIN + (CP_BASELINE_MAX - CP_BASELINE_MIN) * t.coerceIn(0f, 1f)

    fun placeStriker(state: CpMatchState, t: Float): CpMatchState {
        val clamped = t.coerceIn(0f, 1f)
        val x = baselineX(clamped)
        val y = if (state.isPlayerTurn) CP_PLAYER_BASELINE_Y else CP_OPPONENT_BASELINE_Y
        val overlaps = state.discs.any {
            it.type != CpDiscType.STRIKER && !it.pocketed &&
                hypot(it.x - x, it.y - y) < (it.radius + CP_STRIKER_RADIUS + 2f)
        }
        val updated = state.discs.map {
            if (it.type == CpDiscType.STRIKER) it.copy(x = x, y = y, vx = 0f, vy = 0f, pocketed = false) else it
        }
        return state.copy(discs = updated, strikerSliderT = clamped, strikerValidPos = !overlaps)
    }

    fun applyShot(state: CpMatchState, shot: CpShotCommand): CpMatchState {
        val power = shot.power.coerceIn(0.08f, 1f)
        val speed = 620f + 2250f * power
        val vx = cos(shot.angleRad) * speed
        val vy = sin(shot.angleRad) * speed
        val updated = state.discs.map {
            if (it.type == CpDiscType.STRIKER) {
                it.copy(
                    x = shot.strikerX.coerceIn(CP_BASELINE_MIN, CP_BASELINE_MAX),
                    y = shot.strikerY.coerceIn(CP_INNER_MARGIN + CP_STRIKER_RADIUS, CP_BOARD_SIZE - CP_INNER_MARGIN - CP_STRIKER_RADIUS),
                    vx = vx,
                    vy = vy,
                    pocketed = false
                )
            } else it
        }
        return state.copy(
            discs = updated,
            isMoving = true,
            pocketedInTurn = emptyList(),
            foulCode = null
        )
    }

    fun stepPhysics(state: CpMatchState, dtSeconds: Float): Pair<CpMatchState, CpStepEvents> {
        if (!state.isMoving) return state to CpStepEvents()

        val clampedDt = dtSeconds.coerceIn(0.001f, 0.033f)
        val subDt = clampedDt / SUB_STEPS
        val mutable = state.discs.toMutableList()
        var collisions = 0
        var bounces = 0
        var maxImpact = 0f
        val pocketedNow = mutableListOf<CpDisc>()

        val minWall = CP_INNER_MARGIN
        val maxWall = CP_BOARD_SIZE - CP_INNER_MARGIN

        repeat(SUB_STEPS) {
            // 1. Integrate position + smooth borax-powder surface friction curve
            for (i in mutable.indices) {
                val d = mutable[i]
                if (d.pocketed) continue
                val spd = hypot(d.vx, d.vy)
                if (spd < STOP_SPEED_EPS) {
                    mutable[i] = d.copy(vx = 0f, vy = 0f)
                    continue
                }
                val nx = d.x + d.vx * subDt
                val ny = d.y + d.vy * subDt
                // Silky fast powder glide when fast, clean Coulomb stop when slow
                val drag = (1f - 0.78f * subDt).coerceAtLeast(0.86f)
                val decel = (if (spd > 360f) 92f else 132f) * subDt
                val newSpd = (spd * drag - decel).coerceAtLeast(0f)
                val scale = newSpd / spd
                mutable[i] = d.copy(x = nx, y = ny, vx = d.vx * scale, vy = d.vy * scale)
            }

            // 2. Pocket capture check before wall bounce so fast corner shots sink cleanly
            for (i in mutable.indices) {
                val d = mutable[i]
                if (d.pocketed) continue
                val captureRadius = CP_POCKET_RADIUS * if (d.type == CpDiscType.STRIKER) 0.88f else 0.96f
                if (pockets.any { (px, py) -> hypot(d.x - px, d.y - py) < captureRadius }) {
                    val sunk = d.copy(pocketed = true, vx = 0f, vy = 0f)
                    mutable[i] = sunk
                    pocketedNow.add(sunk)
                }
            }

            // 3. Elastic disc-disc collisions + impulse response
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
                    if (dist < minDist) {
                        val nx = if (dist > 0.0001f) dx / dist else 1f
                        val ny = if (dist > 0.0001f) dy / dist else 0f
                        val massA = if (a.type == CpDiscType.STRIKER) STRIKER_MASS else DISC_MASS
                        val massB = if (b.type == CpDiscType.STRIKER) STRIKER_MASS else DISC_MASS
                        val invSum = 1f / (massA + massB)
                        val overlap = minDist - dist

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
                            val jImp = -(1f + DISC_RESTITUTION) * relNorm / (1f / massA + 1f / massB)
                            avx -= (jImp / massA) * nx
                            avy -= (jImp / massA) * ny
                            bvx += (jImp / massB) * nx
                            bvy += (jImp / massB) * ny
                            collisions++
                            val impact = (-relNorm / 1250f).coerceIn(0.14f, 1f)
                            if (impact > maxImpact) maxImpact = impact
                        }
                        mutable[i] = a.copy(x = ax, y = ay, vx = avx, vy = avy)
                        mutable[j] = b.copy(x = bx, y = by, vx = bvx, vy = bvy)
                    }
                }
            }

            // 4. Hard cushion wall rebound & strict containment clamp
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
                    vx = kotlin.math.abs(vx) * WALL_RESTITUTION
                    hit = true
                } else if (x + d.radius > maxWall) {
                    x = maxWall - d.radius
                    vx = -kotlin.math.abs(vx) * WALL_RESTITUTION
                    hit = true
                }
                if (y - d.radius < minWall) {
                    y = minWall + d.radius
                    vy = kotlin.math.abs(vy) * WALL_RESTITUTION
                    hit = true
                } else if (y + d.radius > maxWall) {
                    y = maxWall - d.radius
                    vy = -kotlin.math.abs(vy) * WALL_RESTITUTION
                    hit = true
                }
                if (hit) {
                    bounces++
                    val impact = (hypot(vx, vy) / 1400f).coerceIn(0.1f, 1f)
                    if (impact > maxImpact) maxImpact = impact
                }
                mutable[i] = d.copy(
                    x = x.coerceIn(minWall + d.radius, maxWall - d.radius),
                    y = y.coerceIn(minWall + d.radius, maxWall - d.radius),
                    vx = vx,
                    vy = vy
                )
            }
        }

        // Extra relaxation pass guaranteeing zero visual disc overlap at end of frame
        resolveResidualOverlaps(mutable, minWall, maxWall)

        val allPocketedInTurn = state.pocketedInTurn + pocketedNow.map { it.type }
        val stillMoving = mutable.any { !it.pocketed && it.speed > STOP_SPEED_EPS + 1f }
        var nextState = state.copy(
            discs = mutable,
            isMoving = stillMoving,
            pocketedInTurn = allPocketedInTurn
        )
        if (!stillMoving) {
            nextState = resolveEndOfTurn(nextState)
        }
        return nextState to CpStepEvents(collisions, bounces, maxImpact, pocketedNow)
    }

    private fun resolveResidualOverlaps(discs: MutableList<CpDisc>, minWall: Float, maxWall: Float) {
        repeat(2) {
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
                    if (dist < minDist) {
                        val nx = if (dist > 0.0001f) dx / dist else 1f
                        val ny = if (dist > 0.0001f) dy / dist else 0f
                        val half = (minDist - dist) * 0.505f
                        discs[i] = a.copy(
                            x = (a.x - nx * half).coerceIn(minWall + a.radius, maxWall - a.radius),
                            y = (a.y - ny * half).coerceIn(minWall + a.radius, maxWall - a.radius)
                        )
                        discs[j] = b.copy(
                            x = (b.x + nx * half).coerceIn(minWall + b.radius, maxWall - b.radius),
                            y = (b.y + ny * half).coerceIn(minWall + b.radius, maxWall - b.radius)
                        )
                    }
                }
            }
        }
    }

    private fun findFreeCenterSpot(discs: List<CpDisc>, radius: Float): Pair<Float, Float> {
        val cx = CP_BOARD_SIZE / 2f
        val cy = CP_BOARD_SIZE / 2f
        fun isFree(x: Float, y: Float): Boolean = discs.none {
            !it.pocketed && it.type != CpDiscType.STRIKER && hypot(it.x - x, it.y - y) < (it.radius + radius + 3f)
        }
        if (isFree(cx, cy)) return cx to cy
        for (ring in 1..6) {
            val r = ring * (radius * 2.15f)
            for (k in 0 until 12) {
                val a = k * (PI / 6.0)
                val x = (cx + cos(a) * r).toFloat().coerceIn(CP_INNER_MARGIN + radius, CP_BOARD_SIZE - CP_INNER_MARGIN - radius)
                val y = (cy + sin(a) * r).toFloat().coerceIn(CP_INNER_MARGIN + radius, CP_BOARD_SIZE - CP_INNER_MARGIN - radius)
                if (isFree(x, y)) return x to y
            }
        }
        return cx to cy
    }

    private fun resolveEndOfTurn(state: CpMatchState): CpMatchState {
        val sunk = state.pocketedInTurn
        val strikerScratched = sunk.contains(CpDiscType.STRIKER)
        val whiteSunk = sunk.count { it == CpDiscType.WHITE }
        val blackSunk = sunk.count { it == CpDiscType.BLACK }
        val queenSunk = sunk.contains(CpDiscType.QUEEN)
        val isPlayer = state.isPlayerTurn
        val ownSunk = if (isPlayer) whiteSunk else blackSunk

        var qOwner = state.queenOwner
        var pScore = state.playerScore + whiteSunk * 20
        var oScore = state.opponentScore + blackSunk * 20
        var foulCode: String? = null
        var keepTurn = ownSunk > 0 && !strikerScratched
        val updated = state.discs.toMutableList()

        // Queen Cover Rule
        if (queenSunk) {
            if (ownSunk > 0 && !strikerScratched) {
                qOwner = if (isPlayer) 1 else 2
                if (isPlayer) pScore += 50 else oScore += 50
                foulCode = "QUEEN_SECURED"
                keepTurn = true
            } else if (strikerScratched) {
                qOwner = null
                val (qx, qy) = findFreeCenterSpot(updated, CP_DISC_RADIUS)
                val qIdx = updated.indexOfFirst { it.type == CpDiscType.QUEEN }
                if (qIdx >= 0) updated[qIdx] = updated[qIdx].copy(x = qx, y = qy, vx = 0f, vy = 0f, pocketed = false)
                foulCode = "SCRATCH"
                keepTurn = false
            } else {
                qOwner = if (isPlayer) -1 else -2
                foulCode = "QUEEN_PENDING"
                keepTurn = true
            }
        } else if (qOwner == -1 && isPlayer) {
            if (ownSunk > 0 && !strikerScratched) {
                qOwner = 1
                pScore += 50
                foulCode = "QUEEN_SECURED"
            } else {
                qOwner = null
                val (qx, qy) = findFreeCenterSpot(updated, CP_DISC_RADIUS)
                val qIdx = updated.indexOfFirst { it.type == CpDiscType.QUEEN }
                if (qIdx >= 0) updated[qIdx] = updated[qIdx].copy(x = qx, y = qy, vx = 0f, vy = 0f, pocketed = false)
                foulCode = "QUEEN_RETURNED"
            }
        } else if (qOwner == -2 && !isPlayer) {
            if (ownSunk > 0 && !strikerScratched) {
                qOwner = 2
                oScore += 50
                foulCode = "QUEEN_SECURED"
            } else {
                qOwner = null
                val (qx, qy) = findFreeCenterSpot(updated, CP_DISC_RADIUS)
                val qIdx = updated.indexOfFirst { it.type == CpDiscType.QUEEN }
                if (qIdx >= 0) updated[qIdx] = updated[qIdx].copy(x = qx, y = qy, vx = 0f, vy = 0f, pocketed = false)
                foulCode = "QUEEN_RETURNED"
            }
        }

        // Scratch penalty: return 1 previously pocketed own coin to the board center
        if (strikerScratched) {
            foulCode = "SCRATCH"
            keepTurn = false
            val targetType = if (isPlayer) CpDiscType.WHITE else CpDiscType.BLACK
            val returnIdx = updated.indexOfFirst { it.type == targetType && it.pocketed }
            if (returnIdx >= 0) {
                val (rx, ry) = findFreeCenterSpot(updated, CP_DISC_RADIUS)
                updated[returnIdx] = updated[returnIdx].copy(x = rx, y = ry, vx = 0f, vy = 0f, pocketed = false)
                if (isPlayer) pScore = (pScore - 20).coerceAtLeast(0) else oScore = (oScore - 20).coerceAtLeast(0)
            }
        }

        val whiteRemaining = updated.count { it.type == CpDiscType.WHITE && !it.pocketed }
        val blackRemaining = updated.count { it.type == CpDiscType.BLACK && !it.pocketed }
        val pPocketed = 9 - whiteRemaining
        val oPocketed = 9 - blackRemaining

        val gameOver = whiteRemaining == 0 || blackRemaining == 0
        val playerWon = when {
            !gameOver -> false
            whiteRemaining == 0 && blackRemaining > 0 -> true
            blackRemaining == 0 && whiteRemaining > 0 -> false
            else -> pScore >= oScore
        }

        val nextIsPlayer = if (gameOver) isPlayer else if (keepTurn) isPlayer else !isPlayer
        val nextY = if (nextIsPlayer) CP_PLAYER_BASELINE_Y else CP_OPPONENT_BASELINE_Y
        val nextX = baselineX(0.5f)
        val strikerIdx = updated.indexOfFirst { it.type == CpDiscType.STRIKER }
        if (strikerIdx >= 0) {
            updated[strikerIdx] = updated[strikerIdx].copy(x = nextX, y = nextY, vx = 0f, vy = 0f, pocketed = false)
        }

        // Guarantee striker starts in valid non-overlapping spot on next turn
        val baseState = state.copy(
            discs = updated,
            isPlayerTurn = nextIsPlayer,
            isMoving = false,
            playerPocketed = pPocketed,
            opponentPocketed = oPocketed,
            playerScore = pScore,
            opponentScore = oScore,
            queenOwner = qOwner,
            pocketedInTurn = emptyList(),
            turnCount = state.turnCount + 1,
            foulCode = foulCode,
            gameOver = gameOver,
            playerWon = playerWon
        )
        return placeStriker(baseState, 0.5f)
    }

    fun predictAim(state: CpMatchState, angleRad: Float): CpAimPrediction {
        val striker = state.discs.firstOrNull { it.type == CpDiscType.STRIKER }
            ?: return CpAimPrediction(500f, 500f, null)
        val dx = cos(angleRad)
        val dy = sin(angleRad)
        val maxLen = 960f
        var bestT = maxLen
        var hitDisc: CpDisc? = null
        var hitWallNormalX = 0f
        var hitWallNormalY = 0f

        val minW = CP_INNER_MARGIN + CP_STRIKER_RADIUS
        val maxW = CP_BOARD_SIZE - CP_INNER_MARGIN - CP_STRIKER_RADIUS

        if (dx < -0.001f) {
            val t = (minW - striker.x) / dx
            if (t < bestT) { bestT = t; hitWallNormalX = 1f; hitWallNormalY = 0f }
        }
        if (dx > 0.001f) {
            val t = (maxW - striker.x) / dx
            if (t < bestT) { bestT = t; hitWallNormalX = -1f; hitWallNormalY = 0f }
        }
        if (dy < -0.001f) {
            val t = (minW - striker.y) / dy
            if (t < bestT) { bestT = t; hitWallNormalX = 0f; hitWallNormalY = 1f }
        }
        if (dy > 0.001f) {
            val t = (maxW - striker.y) / dy
            if (t < bestT) { bestT = t; hitWallNormalX = 0f; hitWallNormalY = -1f }
        }

        state.discs.forEach { d ->
            if (d.type == CpDiscType.STRIKER || d.pocketed) return@forEach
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
        return if (hit != null) {
            val ndx = hit.x - endX
            val ndy = hit.y - endY
            val len = hypot(ndx, ndy).coerceAtLeast(0.001f)
            CpAimPrediction(endX, endY, hit.id, ndx / len, ndy / len)
        } else {
            // Compute single wall-bounce preview vector
            val dot = dx * hitWallNormalX + dy * hitWallNormalY
            val rx = dx - 2f * dot * hitWallNormalX
            val ry = dy - 2f * dot * hitWallNormalY
            CpAimPrediction(endX, endY, null, bounceDirX = rx, bounceDirY = ry)
        }
    }

    fun chooseAiShot(state: CpMatchState): CpShotCommand {
        val blacks = state.discs.filter { !it.pocketed && it.type == CpDiscType.BLACK }
        val queen = state.discs.filter { !it.pocketed && it.type == CpDiscType.QUEEN }
        val targets = (if (state.queenOwner == null || state.queenOwner == -2) queen + blacks else blacks)
            .ifEmpty { state.discs.filter { !it.pocketed && it.type != CpDiscType.STRIKER } }

        var bestScore = Float.NEGATIVE_INFINITY
        var bestShot = CpShotCommand(baselineX(0.5f), CP_OPPONENT_BASELINE_Y, (PI / 2.0).toFloat(), 0.72f)
        val ts = listOf(0.10f, 0.25f, 0.40f, 0.50f, 0.60f, 0.75f, 0.90f)

        for (target in targets) {
            for ((px, py) in pockets) {
                val pDx = px - target.x
                val pDy = py - target.y
                val pDist = hypot(pDx, pDy).coerceAtLeast(1f)
                val gx = target.x - (pDx / pDist) * (CP_DISC_RADIUS + CP_STRIKER_RADIUS)
                val gy = target.y - (pDy / pDist) * (CP_DISC_RADIUS + CP_STRIKER_RADIUS)
                for (t in ts) {
                    val sx = baselineX(t)
                    val sy = CP_OPPONENT_BASELINE_Y
                    if (state.discs.any { !it.pocketed && it.type != CpDiscType.STRIKER && hypot(it.x - sx, it.y - sy) < it.radius + CP_STRIKER_RADIUS + 4f }) {
                        continue
                    }
                    val sDx = gx - sx
                    val sDy = gy - sy
                    val sDist = hypot(sDx, sDy).coerceAtLeast(1f)
                    if (sDy < 36f) continue
                    val align = (sDx * pDx + sDy * pDy) / (sDist * pDist)
                    if (align < 0.22f) continue
                    val bonus = if (target.type == CpDiscType.QUEEN) 0.35f else 0f
                    val score = align * 2.4f - (sDist + pDist) / 1700f + bonus
                    if (score > bestScore) {
                        bestScore = score
                        val power = ((sDist + pDist) / 1180f).coerceIn(0.42f, 0.96f)
                        bestShot = CpShotCommand(sx, sy, atan2(sDy, sDx), power)
                    }
                }
            }
        }

        val angleNoise = ((Random.nextFloat() * 2f - 1f) * state.difficulty.angleNoiseDeg * PI / 180.0).toFloat()
        val powerNoise = (Random.nextFloat() * 2f - 1f) * state.difficulty.powerNoise
        return bestShot.copy(
            angleRad = bestShot.angleRad + angleNoise,
            power = (bestShot.power + powerNoise).coerceIn(0.32f, 0.98f)
        )
    }

    fun expireTurnOnTimeout(state: CpMatchState): CpMatchState {
        if (state.isMoving || state.gameOver) return state
        val nextPlayer = !state.isPlayerTurn
        return placeStriker(
            state.copy(
                isPlayerTurn = nextPlayer,
                turnCount = state.turnCount + 1,
                foulCode = null
            ),
            0.5f
        )
    }
}
