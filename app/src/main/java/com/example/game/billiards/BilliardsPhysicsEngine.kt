package com.example.game.billiards

import com.example.data.model.AiDifficulty
import com.example.data.model.PoolSubMode
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

enum class BallGroup { NONE, SOLIDS, STRIPES }

data class PoolBall(
    val number: Int, // 0 = cue ball, 1..7 solids, 8 = eight ball, 9..15 stripes
    val x: Float,
    val y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val spinX: Float = 0f, // Side English (-1..1)
    val spinY: Float = 0f, // Back/Top spin (-1..1)
    val pocketed: Boolean = false
) {
    val speed: Float get() = hypot(vx, vy)
    val isCue: Boolean get() = number == 0
    val isSolid: Boolean get() = number in 1..7
    val isStripe: Boolean get() = number in 9..15
    val isEight: Boolean get() = number == 8
    val isNine: Boolean get() = number == 9
}

data class PoolAimPrediction(
    val ghostX: Float,
    val ghostY: Float,
    val targetBallNum: Int?,
    val targetDirX: Float = 0f,
    val targetDirY: Float = 0f,
    val cueDeflectDirX: Float = 0f,
    val cueDeflectDirY: Float = 0f
)

data class PoolShotCommand(
    val angleRad: Float,
    val power: Float, // 0..1
    val spinX: Float = 0f,
    val spinY: Float = 0f
)

data class ReplayFrame(
    val balls: List<Triple<Int, Float, Float>> // (number, x, y)
)

data class PoolStepEvents(
    val ballCollisions: Int = 0,
    val railBounces: Int = 0,
    val maxImpact: Float = 0f,
    val pocketedThisStep: List<PoolBall> = emptyList()
)

data class PoolBoardState(
    val mode: PoolSubMode = PoolSubMode.EIGHT_BALL,
    val balls: List<PoolBall> = emptyList(),
    val isPlayerTurn: Boolean = true,
    val playerGroup: BallGroup = BallGroup.NONE,
    val opponentGroup: BallGroup = BallGroup.NONE,
    val isMoving: Boolean = false,
    val ballInHand: Boolean = false,
    val firstHitBallNum: Int? = null,
    val pocketedInTurn: List<Int> = emptyList(),
    val playerScore: Int = 0,
    val opponentScore: Int = 0,
    val shotsTaken: Int = 0,
    val foulMessage: String? = null,
    val gameOver: Boolean = false,
    val playerWon: Boolean = false,
    val lastReplay: List<ReplayFrame> = emptyList()
)

const val POOL_TABLE_W = 2000f
const val POOL_TABLE_H = 1000f
const val POOL_RAIL = 72f
const val POOL_BALL_R = 27.5f
const val POOL_POCKET_CORNER_R = 54f
const val POOL_POCKET_SIDE_R = 50f

object BilliardsPhysicsEngine {

    val pockets: List<Triple<Float, Float, Float>> = listOf(
        Triple(POOL_RAIL + 10f, POOL_RAIL + 10f, POOL_POCKET_CORNER_R),
        Triple(POOL_TABLE_W / 2f, POOL_RAIL - 4f, POOL_POCKET_SIDE_R),
        Triple(POOL_TABLE_W - POOL_RAIL - 10f, POOL_RAIL + 10f, POOL_POCKET_CORNER_R),
        Triple(POOL_RAIL + 10f, POOL_TABLE_H - POOL_RAIL - 10f, POOL_POCKET_CORNER_R),
        Triple(POOL_TABLE_W / 2f, POOL_TABLE_H - POOL_RAIL + 4f, POOL_POCKET_SIDE_R),
        Triple(POOL_TABLE_W - POOL_RAIL - 10f, POOL_TABLE_H - POOL_RAIL - 10f, POOL_POCKET_CORNER_R)
    )

    val ballColors: Map<Int, Long> = mapOf(
        0 to 0xFFFBF8F0L,
        1 to 0xFFFFC107L,
        2 to 0xFF1565C0L,
        3 to 0xFFD32F2FL,
        4 to 0xFF6A1B9AL,
        5 to 0xFFEF6C00L,
        6 to 0xFF2E7D32L,
        7 to 0xFF7B1F23L,
        8 to 0xFF141418L,
        9 to 0xFFFFC107L,
        10 to 0xFF1565C0L,
        11 to 0xFFD32F2FL,
        12 to 0xFF6A1B9AL,
        13 to 0xFFEF6C00L,
        14 to 0xFF2E7D32L,
        15 to 0xFF7B1F23L
    )

    fun createInitialBoard(
        mode: PoolSubMode = PoolSubMode.EIGHT_BALL,
        trickShotIndex: Int = 0
    ): PoolBoardState {
        val balls = mutableListOf<PoolBall>()
        val cueX = POOL_RAIL + (POOL_TABLE_W - 2 * POOL_RAIL) * 0.25f
        val cy = POOL_TABLE_H / 2f
        val footX = POOL_RAIL + (POOL_TABLE_W - 2 * POOL_RAIL) * 0.72f
        val dx = POOL_BALL_R * 1.78f
        val dy = POOL_BALL_R * 2.04f

        when (mode) {
            PoolSubMode.NINE_BALL -> {
                balls.add(PoolBall(0, cueX, cy))
                val diamondNums = listOf(1, 2, 3, 4, 9, 5, 6, 7, 8)
                val rows = listOf(
                    listOf(0 to 0),
                    listOf(1 to -1, 1 to 1),
                    listOf(2 to -2, 2 to 0, 2 to 2),
                    listOf(3 to -1, 3 to 1),
                    listOf(4 to 0)
                )
                var k = 0
                rows.forEach { row ->
                    row.forEach { (col, rowOff) ->
                        balls.add(
                            PoolBall(
                                diamondNums[k++],
                                footX + col * dx,
                                cy + rowOff * (dy * 0.51f)
                            )
                        )
                    }
                }
            }
            PoolSubMode.TRICK_SHOTS -> {
                // Fun geometric trick shot layouts
                val shift = (trickShotIndex % 4) * 28f
                balls.add(PoolBall(0, cueX + 80f, cy + 120f - shift))
                balls.add(PoolBall(1, POOL_TABLE_W - 240f, POOL_RAIL + 145f))
                balls.add(PoolBall(3, POOL_TABLE_W - 360f, cy + 190f))
                balls.add(PoolBall(7, POOL_TABLE_W / 2f + 120f, POOL_RAIL + 115f))
                balls.add(PoolBall(8, POOL_TABLE_W - 200f, POOL_TABLE_H - POOL_RAIL - 140f))
            }
            PoolSubMode.CHALLENGE -> {
                balls.add(PoolBall(0, cueX, cy))
                val list = listOf(1, 2, 3, 4, 5, 8)
                list.forEachIndexed { idx, num ->
                    val angle = idx * (PI / 3.0)
                    balls.add(PoolBall(num, footX + (cos(angle) * 145f).toFloat(), cy + (sin(angle) * 145f).toFloat()))
                }
            }
            else -> {
                // Standard 15-ball 8-ball triangle with 8 in center
                balls.add(PoolBall(0, cueX, cy))
                val order = listOf(
                    1,
                    9, 2,
                    3, 8, 10,
                    11, 4, 12, 5,
                    6, 13, 14, 7, 15
                )
                var k = 0
                for (col in 0 until 5) {
                    val count = col + 1
                    for (r in 0 until count) {
                        val y = cy + (r - (count - 1) / 2f) * dy
                        val x = footX + col * dx
                        balls.add(PoolBall(order[k++], x, y))
                    }
                }
            }
        }

        return PoolBoardState(
            mode = mode,
            balls = balls,
            isPlayerTurn = true,
            ballInHand = false
        )
    }

    fun moveCueBall(state: PoolBoardState, targetX: Float, targetY: Float): PoolBoardState {
        if (!state.ballInHand || state.isMoving) return state
        val minX = POOL_RAIL + POOL_BALL_R + 4f
        val maxX = POOL_TABLE_W - POOL_RAIL - POOL_BALL_R - 4f
        val minY = POOL_RAIL + POOL_BALL_R + 4f
        val maxY = POOL_TABLE_H - POOL_RAIL - POOL_BALL_R - 4f
        val x = targetX.coerceIn(minX, maxX)
        val y = targetY.coerceIn(minY, maxY)
        val blocked = state.balls.any { !it.isCue && !it.pocketed && hypot(it.x - x, it.y - y) < POOL_BALL_R * 2.08f }
        if (blocked) return state
        return state.copy(
            balls = state.balls.map { if (it.isCue) it.copy(x = x, y = y, vx = 0f, vy = 0f, pocketed = false) else it }
        )
    }

    fun applyShot(
        state: PoolBoardState,
        shot: PoolShotCommand,
        powerBoost: Float = 1f,
        spinBoost: Float = 1f
    ): PoolBoardState {
        val power = shot.power.coerceIn(0.08f, 1f)
        val speed = (700f + 2650f * power) * powerBoost.coerceIn(0.92f, 1.18f)
        val vx = cos(shot.angleRad) * speed
        val vy = sin(shot.angleRad) * speed
        val sX = (shot.spinX * spinBoost).coerceIn(-1.2f, 1.2f)
        val sY = (shot.spinY * spinBoost).coerceIn(-1.2f, 1.2f)
        return state.copy(
            balls = state.balls.map {
                if (it.isCue) it.copy(vx = vx, vy = vy, spinX = sX, spinY = sY, pocketed = false) else it
            },
            isMoving = true,
            ballInHand = false,
            firstHitBallNum = null,
            pocketedInTurn = emptyList(),
            foulMessage = null,
            shotsTaken = if (state.isPlayerTurn) state.shotsTaken + 1 else state.shotsTaken,
            lastReplay = listOf(ReplayFrame(state.balls.filter { !it.pocketed }.map { Triple(it.number, it.x, it.y) }))
        )
    }

    fun stepPhysics(state: PoolBoardState, dtSeconds: Float): Pair<PoolBoardState, PoolStepEvents> {
        if (!state.isMoving) return state to PoolStepEvents()
        val subSteps = 10
        val subDt = dtSeconds.coerceIn(0.001f, 0.032f) / subSteps
        val mutable = state.balls.toMutableList()
        var firstHit = state.firstHitBallNum
        var collisions = 0
        var bounces = 0
        var maxImpact = 0f
        val pocketedNow = mutableListOf<PoolBall>()

        val minWallX = POOL_RAIL
        val maxWallX = POOL_TABLE_W - POOL_RAIL
        val minWallY = POOL_RAIL
        val maxWallY = POOL_TABLE_H - POOL_RAIL

        repeat(subSteps) {
            // 1. Move + felt friction
            for (i in mutable.indices) {
                val b = mutable[i]
                if (b.pocketed) continue
                val spd = hypot(b.vx, b.vy)
                if (spd < 6.5f) {
                    mutable[i] = b.copy(vx = 0f, vy = 0f, spinX = 0f, spinY = 0f)
                    continue
                }
                val nx = b.x + b.vx * subDt
                val ny = b.y + b.vy * subDt
                val feltDrag = (1f - 0.66f * subDt).coerceAtLeast(0.88f)
                val rollingDecel = 122f * subDt
                val newSpd = (spd * feltDrag - rollingDecel).coerceAtLeast(0f)
                val scale = if (spd > 0f) newSpd / spd else 0f
                mutable[i] = b.copy(
                    x = nx,
                    y = ny,
                    vx = b.vx * scale,
                    vy = b.vy * scale,
                    spinX = b.spinX * (1f - 0.65f * subDt),
                    spinY = b.spinY * (1f - 0.65f * subDt)
                )
            }

            // 2. Pocket funnels (6 pockets)
            for (i in mutable.indices) {
                val b = mutable[i]
                if (b.pocketed) continue
                val inPocket = pockets.any { (px, py, pr) ->
                    hypot(b.x - px, b.y - py) < pr
                }
                if (inPocket) {
                    val sunk = b.copy(pocketed = true, vx = 0f, vy = 0f, spinX = 0f, spinY = 0f)
                    mutable[i] = sunk
                    pocketedNow.add(sunk)
                }
            }

            // 3. Cushion rebound with side English spin deflection
            for (i in mutable.indices) {
                val b = mutable[i]
                if (b.pocketed) continue
                var x = b.x
                var y = b.y
                var vx = b.vx
                var vy = b.vy
                var sx = b.spinX
                var sy = b.spinY
                var hit = false
                // Skip wall bounce directly inside pocket jaw opening
                val nearSidePocket = kotlin.math.abs(x - POOL_TABLE_W / 2f) < POOL_POCKET_SIDE_R * 0.9f
                val nearCornerX = (x - minWallX) < POOL_POCKET_CORNER_R * 0.95f || (maxWallX - x) < POOL_POCKET_CORNER_R * 0.95f
                val nearCornerY = (y - minWallY) < POOL_POCKET_CORNER_R * 0.95f || (maxWallY - y) < POOL_POCKET_CORNER_R * 0.95f

                if (!nearCornerY && x - POOL_BALL_R < minWallX) {
                    x = minWallX + POOL_BALL_R
                    vx = -vx * 0.88f
                    vy += sx * 190f
                    sx *= 0.45f
                    hit = true
                } else if (!nearCornerY && x + POOL_BALL_R > maxWallX) {
                    x = maxWallX - POOL_BALL_R
                    vx = -vx * 0.88f
                    vy -= sx * 190f
                    sx *= 0.45f
                    hit = true
                }
                if (!nearCornerX && !nearSidePocket && y - POOL_BALL_R < minWallY) {
                    y = minWallY + POOL_BALL_R
                    vy = -vy * 0.88f
                    vx -= sx * 190f
                    sx *= 0.45f
                    hit = true
                } else if (!nearCornerX && !nearSidePocket && y + POOL_BALL_R > maxWallY) {
                    y = maxWallY - POOL_BALL_R
                    vy = -vy * 0.88f
                    vx += sx * 190f
                    sx *= 0.45f
                    hit = true
                }
                if (hit) {
                    bounces++
                    val impact = (hypot(vx, vy) / 1600f).coerceIn(0.1f, 1f)
                    if (impact > maxImpact) maxImpact = impact
                    mutable[i] = b.copy(x = x, y = y, vx = vx, vy = vy, spinX = sx, spinY = sy)
                }
            }

            // 4. Elastic equal-mass ball-to-ball collisions + top/back spin kick
            for (i in 0 until mutable.size) {
                val a = mutable[i]
                if (a.pocketed) continue
                for (j in i + 1 until mutable.size) {
                    val b = mutable[j]
                    if (b.pocketed) continue
                    val dx = b.x - a.x
                    val dy = b.y - a.y
                    val dist = hypot(dx, dy)
                    val minDist = POOL_BALL_R * 2f
                    if (dist < minDist && dist > 0.0001f) {
                        val nx = dx / dist
                        val ny = dy / dist
                        val overlap = (minDist - dist) * 0.5f
                        val ax = a.x - nx * overlap
                        val ay = a.y - ny * overlap
                        val bx = b.x + nx * overlap
                        val by = b.y + ny * overlap

                        val rvx = b.vx - a.vx
                        val rvy = b.vy - a.vy
                        val relNorm = rvx * nx + rvy * ny
                        var avx = a.vx
                        var avy = a.vy
                        var bvx = b.vx
                        var bvy = b.vy
                        var asy = a.spinY
                        var bsy = b.spinY

                        if (relNorm < 0f) {
                            val restitution = 0.96f
                            val jImp = -(1f + restitution) * relNorm * 0.5f
                            avx -= jImp * nx
                            avy -= jImp * ny
                            bvx += jImp * nx
                            bvy += jImp * ny

                            // Record first object ball struck by cue ball
                            if (firstHit == null) {
                                if (a.isCue) firstHit = b.number
                                else if (b.isCue) firstHit = a.number
                            }

                            // Realistic follow / draw (top/back spin) applied on cue ball impact
                            val spinImpulse = (-relNorm) * 0.52f
                            if (a.isCue && kotlin.math.abs(asy) > 0.05f) {
                                avx += nx * asy * spinImpulse
                                avy += ny * asy * spinImpulse
                                asy = 0f
                            } else if (b.isCue && kotlin.math.abs(bsy) > 0.05f) {
                                bvx -= nx * bsy * spinImpulse
                                bvy -= ny * bsy * spinImpulse
                                bsy = 0f
                            }

                            collisions++
                            val impact = (-relNorm / 1400f).coerceIn(0.15f, 1f)
                            if (impact > maxImpact) maxImpact = impact
                        }
                        mutable[i] = a.copy(x = ax, y = ay, vx = avx, vy = avy, spinY = asy)
                        mutable[j] = b.copy(x = bx, y = by, vx = bvx, vy = bvy, spinY = bsy)
                    }
                }
            }
        }

        val allPocketedThisTurn = state.pocketedInTurn + pocketedNow.map { it.number }
        val stillMoving = mutable.any { !it.pocketed && it.speed > 7.5f }
        val newReplay = if (state.lastReplay.size < 180) {
            state.lastReplay + ReplayFrame(mutable.filter { !it.pocketed }.map { Triple(it.number, it.x, it.y) })
        } else state.lastReplay

        var nextState = state.copy(
            balls = mutable,
            isMoving = stillMoving,
            firstHitBallNum = firstHit,
            pocketedInTurn = allPocketedThisTurn,
            lastReplay = newReplay
        )

        if (!stillMoving) {
            nextState = resolveEndOfTurn(nextState)
        }

        return nextState to PoolStepEvents(collisions, bounces, maxImpact, pocketedNow)
    }

    private fun resolveEndOfTurn(state: PoolBoardState): PoolBoardState {
        val sunk = state.pocketedInTurn
        val cueScratched = sunk.contains(0)
        val sunkObjects = sunk.filter { it != 0 }
        val isPlayer = state.isPlayerTurn

        var pGroup = state.playerGroup
        var oGroup = state.opponentGroup
        var pScore = state.playerScore
        var oScore = state.opponentScore
        var keepTurn = false
        var foulMsg: String? = null
        var gameOver = false
        var playerWon = false
        var ballInHand = false

        val mutable = state.balls.toMutableList()
        if (cueScratched) {
            foulMsg = "SCRATCH"
            ballInHand = true
            val cueIdx = mutable.indexOfFirst { it.isCue }
            val cueX = POOL_RAIL + (POOL_TABLE_W - 2 * POOL_RAIL) * 0.25f
            if (cueIdx >= 0) mutable[cueIdx] = mutable[cueIdx].copy(x = cueX, y = POOL_TABLE_H / 2f, vx = 0f, vy = 0f, pocketed = false)
        }

        if (state.mode == PoolSubMode.NINE_BALL) {
            val sunkPts = sunkObjects.sumOf { it * 10 }
            if (isPlayer) pScore += sunkPts else oScore += sunkPts
            if (sunkObjects.contains(9)) {
                if (cueScratched) {
                    // Respot 9-ball on foul
                    val idx9 = mutable.indexOfFirst { it.number == 9 }
                    if (idx9 >= 0) mutable[idx9] = mutable[idx9].copy(x = POOL_TABLE_W * 0.72f, y = POOL_TABLE_H / 2f, pocketed = false)
                } else {
                    gameOver = true
                    playerWon = isPlayer
                }
            } else if (sunkObjects.isNotEmpty() && !cueScratched) {
                keepTurn = true
            }
        } else {
            // 8-Ball, Practice, Challenge, Trick Shots
            val sunk8 = sunkObjects.contains(8)
            val sunkSolids = sunkObjects.count { it in 1..7 }
            val sunkStripes = sunkObjects.count { it in 9..15 }
            if (isPlayer) pScore += sunkObjects.size * 25 else oScore += sunkObjects.size * 25

            // Assign groups on first legal object ball pocket
            if (state.mode == PoolSubMode.EIGHT_BALL && pGroup == BallGroup.NONE && !cueScratched) {
                if (sunkSolids > 0 && sunkStripes == 0) {
                    pGroup = if (isPlayer) BallGroup.SOLIDS else BallGroup.STRIPES
                    oGroup = if (isPlayer) BallGroup.STRIPES else BallGroup.SOLIDS
                } else if (sunkStripes > 0 && sunkSolids == 0) {
                    pGroup = if (isPlayer) BallGroup.STRIPES else BallGroup.SOLIDS
                    oGroup = if (isPlayer) BallGroup.SOLIDS else BallGroup.STRIPES
                }
            }

            if (sunk8) {
                val activeGroup = if (isPlayer) pGroup else oGroup
                val remainingOwn = when (activeGroup) {
                    BallGroup.SOLIDS -> mutable.count { it.isSolid && !it.pocketed }
                    BallGroup.STRIPES -> mutable.count { it.isStripe && !it.pocketed }
                    BallGroup.NONE -> mutable.count { !it.isCue && !it.isEight && !it.pocketed }
                }
                gameOver = true
                playerWon = if (remainingOwn == 0 && !cueScratched) isPlayer else !isPlayer
            } else if (state.mode == PoolSubMode.PRACTICE || state.mode == PoolSubMode.TRICK_SHOTS || state.mode == PoolSubMode.CHALLENGE) {
                val remaining = mutable.count { !it.isCue && !it.pocketed }
                if (remaining == 0) {
                    gameOver = true
                    playerWon = true
                }
                keepTurn = true
            } else if (!cueScratched) {
                val activeGroup = if (isPlayer) pGroup else oGroup
                keepTurn = when (activeGroup) {
                    BallGroup.SOLIDS -> sunkSolids > 0
                    BallGroup.STRIPES -> sunkStripes > 0
                    BallGroup.NONE -> sunkObjects.isNotEmpty()
                }
            }
        }

        val nextIsPlayer = if (state.mode == PoolSubMode.PRACTICE || state.mode == PoolSubMode.TRICK_SHOTS || state.mode == PoolSubMode.CHALLENGE) {
            true
        } else if (keepTurn) isPlayer else !isPlayer

        return state.copy(
            balls = mutable,
            isPlayerTurn = nextIsPlayer,
            playerGroup = pGroup,
            opponentGroup = oGroup,
            isMoving = false,
            ballInHand = ballInHand && !gameOver,
            playerScore = pScore,
            opponentScore = oScore,
            pocketedInTurn = emptyList(),
            foulMessage = foulMsg,
            gameOver = gameOver,
            playerWon = playerWon
        )
    }

    fun predictAim(state: PoolBoardState, angleRad: Float): PoolAimPrediction {
        val cue = state.balls.firstOrNull { it.isCue && !it.pocketed } ?: return PoolAimPrediction(POOL_TABLE_W / 2f, POOL_TABLE_H / 2f, null)
        val dx = cos(angleRad)
        val dy = sin(angleRad)
        val minX = POOL_RAIL + POOL_BALL_R
        val maxX = POOL_TABLE_W - POOL_RAIL - POOL_BALL_R
        val minY = POOL_RAIL + POOL_BALL_R
        val maxY = POOL_TABLE_H - POOL_RAIL - POOL_BALL_R
        var bestT = 1800f
        if (dx < -0.001f) bestT = min(bestT, (minX - cue.x) / dx)
        if (dx > 0.001f) bestT = min(bestT, (maxX - cue.x) / dx)
        if (dy < -0.001f) bestT = min(bestT, (minY - cue.y) / dy)
        if (dy > 0.001f) bestT = min(bestT, (maxY - cue.y) / dy)

        var hitBall: PoolBall? = null
        state.balls.forEach { b ->
            if (b.isCue || b.pocketed) return@forEach
            val fx = cue.x - b.x
            val fy = cue.y - b.y
            val r = POOL_BALL_R * 2f
            val bb = 2f * (fx * dx + fy * dy)
            val c = fx * fx + fy * fy - r * r
            val disc = bb * bb - 4f * c
            if (disc >= 0f) {
                val t = (-bb - sqrt(disc)) / 2f
                if (t in 2f..bestT) {
                    bestT = t
                    hitBall = b
                }
            }
        }

        val gx = cue.x + dx * bestT
        val gy = cue.y + dy * bestT
        val target = hitBall
        if (target != null) {
            val ndx = target.x - gx
            val ndy = target.y - gy
            val len = hypot(ndx, ndy).coerceAtLeast(0.001f)
            val nx = ndx / len
            val ny = ndy / len
            // Cue ball tangent deflection perpendicular to impact normal
            val dot = dx * nx + dy * ny
            val cdx = dx - dot * nx
            val cdy = dy - dot * ny
            val cLen = hypot(cdx, cdy).coerceAtLeast(0.001f)
            return PoolAimPrediction(gx, gy, target.number, nx, ny, cdx / cLen, cdy / cLen)
        }
        return PoolAimPrediction(gx, gy, null)
    }

    /**
     * Geometric AI opponent selecting legal balls against all 6 pockets.
     */
    fun chooseAiShot(state: PoolBoardState, difficulty: AiDifficulty): PoolShotCommand {
        val cue = state.balls.firstOrNull { it.isCue && !it.pocketed } ?: return PoolShotCommand(0f, 0.7f)
        val targets = when (state.mode) {
            PoolSubMode.NINE_BALL -> {
                val lowest = state.balls.filter { !it.isCue && !it.pocketed }.minByOrNull { it.number }
                listOfNotNull(lowest)
            }
            else -> when (state.opponentGroup) {
                BallGroup.SOLIDS -> state.balls.filter { it.isSolid && !it.pocketed }.ifEmpty { state.balls.filter { it.isEight && !it.pocketed } }
                BallGroup.STRIPES -> state.balls.filter { it.isStripe && !it.pocketed }.ifEmpty { state.balls.filter { it.isEight && !it.pocketed } }
                BallGroup.NONE -> state.balls.filter { !it.isCue && !it.isEight && !it.pocketed }
            }
        }

        var bestScore = Float.NEGATIVE_INFINITY
        var bestShot = PoolShotCommand(0f, 0.68f)
        for (target in targets) {
            for ((px, py, _) in pockets) {
                val pdx = px - target.x
                val pdy = py - target.y
                val pDist = hypot(pdx, pdy).coerceAtLeast(1f)
                val gx = target.x - (pdx / pDist) * (POOL_BALL_R * 2f)
                val gy = target.y - (pdy / pDist) * (POOL_BALL_R * 2f)
                val sdx = gx - cue.x
                val sdy = gy - cue.y
                val sDist = hypot(sdx, sdy).coerceAtLeast(1f)
                val align = (sdx * pdx + sdy * pdy) / (sDist * pDist)
                if (align < 0.25f) continue
                val score = align * 2.5f - (sDist + pDist) / 2200f
                if (score > bestScore) {
                    bestScore = score
                    bestShot = PoolShotCommand(
                        angleRad = atan2(sdy, sdx),
                        power = ((sDist + pDist) / 1850f).coerceIn(0.42f, 0.96f)
                    )
                }
            }
        }
        val noise = ((Random.nextFloat() * 2f - 1f) * difficulty.angleNoiseDeg * PI / 180.0).toFloat()
        val pNoise = (Random.nextFloat() * 2f - 1f) * difficulty.powerNoise
        return bestShot.copy(
            angleRad = bestShot.angleRad + noise,
            power = (bestShot.power + pNoise).coerceIn(0.35f, 1f)
        )
    }

    fun encodeSnapshot(state: PoolBoardState): String {
        val ballsPart = state.balls.joinToString(";") {
            "${it.number},${"%.1f".format(it.x)},${"%.1f".format(it.y)},${if (it.pocketed) 1 else 0}"
        }
        return "${state.playerScore}|${state.opponentScore}|${if (state.isPlayerTurn) 1 else 0}|$ballsPart"
    }
}
