package com.example

import com.example.data.model.AiDifficulty
import com.example.game.ceramic.CERAMIC_BASELINE_MAX_X
import com.example.game.ceramic.CERAMIC_BASELINE_MIN_X
import com.example.game.ceramic.CERAMIC_BASELINE_Y
import com.example.game.ceramic.CERAMIC_BOARD_SIZE
import com.example.game.ceramic.CERAMIC_COIN_MASS
import com.example.game.ceramic.CERAMIC_COIN_RADIUS
import com.example.game.ceramic.CERAMIC_FRAME_MARGIN
import com.example.game.ceramic.CERAMIC_OPPONENT_BASELINE_Y
import com.example.game.ceramic.CERAMIC_STRIKER_MASS
import com.example.game.ceramic.CERAMIC_STRIKER_RADIUS
import com.example.game.ceramic.CeramicCarromEngine
import com.example.game.ceramic.CeramicDisc
import com.example.game.ceramic.CeramicDiscType
import com.example.game.ceramic.CeramicShotCommand
import com.example.game.ceramic.CeramicThemeId
import com.example.game.ceramic.CeramicThemes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.hypot

class CeramicCarromEngineTest {

    @Test
    fun initialState_hasExact19CoinsAndGiantRingWithZeroOverlap() {
        val state = CeramicCarromEngine.createInitialState()
        val creams = state.discs.filter { it.type == CeramicDiscType.CREAM }
        val darks = state.discs.filter { it.type == CeramicDiscType.DARK }
        val queens = state.discs.filter { it.type == CeramicDiscType.QUEEN }
        val strikers = state.discs.filter { it.type == CeramicDiscType.RING_STRIKER }

        assertEquals(9, creams.size)
        assertEquals(9, darks.size)
        assertEquals(1, queens.size)
        assertEquals(1, strikers.size)
        assertEquals(20, state.discs.size)
        assertTrue(state.strikerValidPos)

        // Ensure zero pairwise overlap across all 20 pieces
        for (i in state.discs.indices) {
            for (j in i + 1 until state.discs.size) {
                val a = state.discs[i]
                val b = state.discs[j]
                val dist = hypot(a.x - b.x, a.y - b.y)
                assertTrue(
                    "Initial overlap between disc ${a.id} and ${b.id}: dist=$dist < min=${a.radius + b.radius}",
                    dist >= a.radius + b.radius - 0.5f
                )
            }
        }
    }

    @Test
    fun giantHollowRing_exceeds2xRadiusAnd25xMassOfCoins() {
        assertTrue(CERAMIC_STRIKER_RADIUS > CERAMIC_COIN_RADIUS * 2.0f)
        assertTrue(CERAMIC_STRIKER_MASS > CERAMIC_COIN_MASS * 2.5f)
        val state = CeramicCarromEngine.createInitialState()
        val striker = state.discs.first { it.type == CeramicDiscType.RING_STRIKER }
        val coin = state.discs.first { it.type == CeramicDiscType.CREAM }
        assertEquals(CERAMIC_STRIKER_RADIUS, striker.radius, 0.001f)
        assertEquals(CERAMIC_STRIKER_MASS, striker.mass, 0.001f)
        assertEquals(CERAMIC_COIN_RADIUS, coin.radius, 0.001f)
        assertEquals(CERAMIC_COIN_MASS, coin.mass, 0.001f)
    }

    @Test
    fun ceramicGlide_maintainsHighSmoothMomentumAfterHalfSecond() {
        val base = CeramicCarromEngine.createInitialState()
        // Keep only the giant ring striker so nothing blocks its glide along the slab
        val isolated = base.copy(
            discs = listOf(
                CeramicDisc(
                    id = 0,
                    type = CeramicDiscType.RING_STRIKER,
                    x = CERAMIC_BASELINE_MIN_X + 40f,
                    y = CERAMIC_BASELINE_Y
                )
            )
        )
        var state = CeramicCarromEngine.applyShot(
            isolated,
            CeramicShotCommand(
                strikerX = CERAMIC_BASELINE_MIN_X + 40f,
                strikerY = CERAMIC_BASELINE_Y,
                angleRad = 0f,
                power = 0.65f
            )
        )
        val startSpeed = state.discs.first().speed
        assertTrue(startSpeed > 500f)

        // Advance 30 frames at 60Hz (~0.5 seconds)
        repeat(30) {
            state = CeramicCarromEngine.stepPhysics(state, 1f / 60f).first
        }
        val speedAfterHalfSec = state.discs.first().speed
        // With CERAMIC_DRAG_PER_60HZ = 0.9905, 0.9905^30 ~= 0.751 (silky long glide!)
        assertTrue(
            "Expected silky glide >= 68% speed after 0.5s, got ${speedAfterHalfSec / startSpeed}",
            speedAfterHalfSec >= startSpeed * 0.68f
        )
    }

    @Test
    fun maxPowerBreak_settlesCleanlyWithinRailsWithoutOverlap() {
        var state = CeramicCarromEngine.createInitialState()
        val striker = state.discs.first { it.type == CeramicDiscType.RING_STRIKER }
        state = CeramicCarromEngine.applyShot(
            state,
            CeramicShotCommand(
                strikerX = striker.x,
                strikerY = striker.y,
                angleRad = (-PI / 2.0).toFloat(),
                power = 1.0f
            )
        )

        var frames = 0
        var totalCollisions = 0
        while (state.isMoving && frames < 900) {
            val (next, events) = CeramicCarromEngine.stepPhysics(state, 1f / 60f)
            state = next
            totalCollisions += events.discCollisions
            frames++
        }

        assertFalse("Break shot should settle within 15s of sim time", state.isMoving)
        assertTrue("Break shot should cause disc collisions", totalCollisions > 0)

        val lo = CERAMIC_FRAME_MARGIN
        val hi = CERAMIC_BOARD_SIZE - CERAMIC_FRAME_MARGIN
        val active = state.discs.filter { !it.pocketed }
        for (d in active) {
            assertTrue("Disc ${d.id} x out of rails: ${d.x}", d.x >= lo + d.radius - 0.5f && d.x <= hi - d.radius + 0.5f)
            assertTrue("Disc ${d.id} y out of rails: ${d.y}", d.y >= lo + d.radius - 0.5f && d.y <= hi - d.radius + 0.5f)
        }
        for (i in active.indices) {
            for (j in i + 1 until active.indices.count()) {
                val a = active[i]
                val b = active[j]
                val dist = hypot(a.x - b.x, a.y - b.y)
                assertTrue(
                    "Post-break overlap between ${a.id} and ${b.id}: dist=$dist < min=${a.radius + b.radius}",
                    dist >= a.radius + b.radius - 2.0f
                )
            }
        }
    }

    @Test
    fun placeStriker_clampsToBaselineAndDetectsCoinOverlap() {
        var state = CeramicCarromEngine.createInitialState()
        state = CeramicCarromEngine.placeStriker(state, -0.5f)
        var s = state.discs.first { it.type == CeramicDiscType.RING_STRIKER }
        assertEquals(CERAMIC_BASELINE_MIN_X, s.x, 0.01f)
        assertEquals(CERAMIC_BASELINE_Y, s.y, 0.01f)

        state = CeramicCarromEngine.placeStriker(state, 1.5f)
        s = state.discs.first { it.type == CeramicDiscType.RING_STRIKER }
        assertEquals(CERAMIC_BASELINE_MAX_X, s.x, 0.01f)

        // Move a coin directly onto the baseline center to trigger overlap check
        val blocked = state.copy(
            discs = state.discs.map {
                if (it.id == 2) it.copy(x = 500f, y = CERAMIC_BASELINE_Y, pocketed = false) else it
            }
        )
        val afterCenter = CeramicCarromEngine.placeStriker(blocked, 0.5f)
        assertFalse(afterCenter.strikerValidPos)
    }

    @Test
    fun queenCoverRule_securesPlus50OnCoverAndReturnsIfUncovered() {
        val base = CeramicCarromEngine.createInitialState()

        // 1. Covered by player: Queen pocketed + own cream coin pocketed without scratch -> +50
        val pendingCovered = base.copy(
            discs = base.discs.map { d ->
                when (d.type) {
                    CeramicDiscType.QUEEN -> d.copy(pocketed = true, vx = 0f, vy = 0f)
                    CeramicDiscType.CREAM -> if (d.id == 2) d.copy(pocketed = true, vx = 0f, vy = 0f) else d.copy(vx = 0f, vy = 0f)
                    else -> d.copy(vx = 0f, vy = 0f)
                }
            },
            isPlayerTurn = true,
            isMoving = true,
            turnPocketedOwn = 1,
            turnScratched = false,
            queenOwner = -1,
            queenPendingByPlayer = true
        )
        val (secured, _) = CeramicCarromEngine.stepPhysics(pendingCovered, 1f / 60f)
        assertEquals(1, secured.queenOwner)
        assertEquals(70, secured.playerScore) // 1 cream (20) + queen (50)
        assertTrue("Player retains turn after covering Queen with own coin", secured.isPlayerTurn)
        assertEquals("QUEEN_SECURED", secured.foulCode)

        // 2. Uncovered: Queen pocketed without own coin -> returned to center and turn passes
        val pendingUncovered = base.copy(
            discs = base.discs.map { d ->
                if (d.type == CeramicDiscType.QUEEN) d.copy(pocketed = true, vx = 0f, vy = 0f)
                else d.copy(vx = 0f, vy = 0f)
            },
            isPlayerTurn = true,
            isMoving = true,
            turnPocketedOwn = 0,
            turnScratched = false,
            queenOwner = -1,
            queenPendingByPlayer = true
        )
        val (returned, _) = CeramicCarromEngine.stepPhysics(pendingUncovered, 1f / 60f)
        assertEquals(0, returned.queenOwner)
        assertFalse(returned.discs.first { it.type == CeramicDiscType.QUEEN }.pocketed)
        assertFalse("Turn passes when Queen is not covered", returned.isPlayerTurn)
        assertEquals("QUEEN_RETURNED", returned.foulCode)
    }

    @Test
    fun scratchFoul_returnsOneOwnCoinAndSwitchesTurn() {
        val base = CeramicCarromEngine.createInitialState()
        val withPocketedCream = base.copy(
            discs = base.discs.map { d ->
                if (d.id == 2 && d.type == CeramicDiscType.CREAM) d.copy(pocketed = true, vx = 0f, vy = 0f)
                else d.copy(vx = 0f, vy = 0f)
            },
            isPlayerTurn = true,
            isMoving = true,
            turnPocketedOwn = 1,
            turnScratched = true
        )
        val (resolved, _) = CeramicCarromEngine.stepPhysics(withPocketedCream, 1f / 60f)
        assertEquals("SCRATCH", resolved.foulCode)
        assertFalse("Turn switches to AI after scratch", resolved.isPlayerTurn)
        assertEquals(0, resolved.playerPocketed)
        assertEquals(0, resolved.playerScore)
        val striker = resolved.discs.first { it.type == CeramicDiscType.RING_STRIKER }
        assertFalse(striker.pocketed)
        assertEquals(CERAMIC_OPPONENT_BASELINE_Y, striker.y, 0.01f)
    }

    @Test
    fun turnTimeout_switchesTurnAndResetsGiantRing() {
        val state = CeramicCarromEngine.createInitialState()
        val timedOut = CeramicCarromEngine.expireTurnOnTimeout(state)
        assertFalse(timedOut.isPlayerTurn)
        assertEquals(state.turnCount + 1, timedOut.turnCount)
        val striker = timedOut.discs.first { it.type == CeramicDiscType.RING_STRIKER }
        assertEquals(CERAMIC_BOARD_SIZE / 2f, striker.x, 0.01f)
        assertEquals(CERAMIC_OPPONENT_BASELINE_Y, striker.y, 0.01f)
    }

    @Test
    fun predictAim_hitsClusterWhenAimedStraightUp() {
        val state = CeramicCarromEngine.createInitialState()
        val aim = CeramicCarromEngine.predictAim(state, (-PI / 2.0).toFloat())
        assertNotNull("Straight-up break shot should predict a coin collision", aim.targetDiscId)
        assertTrue(aim.endY < CERAMIC_BASELINE_Y)
    }

    @Test
    fun chooseAiShot_returnsValidShotForAllDifficulties() {
        val aiTurnState = CeramicCarromEngine.createInitialState().copy(isPlayerTurn = false)
        for (diff in AiDifficulty.entries) {
            val s = aiTurnState.copy(difficulty = diff)
            val shot = CeramicCarromEngine.chooseAiShot(s)
            assertTrue(shot.strikerX in CERAMIC_BASELINE_MIN_X..CERAMIC_BASELINE_MAX_X)
            assertEquals(CERAMIC_OPPONENT_BASELINE_Y, shot.strikerY, 0.01f)
            assertTrue(shot.power in 0.45f..0.96f)
            assertFalse(shot.angleRad.isNaN())
        }
    }

    @Test
    fun ceramicThemes_hasFourUniqueThemesWithTealPurpleDefault() {
        assertEquals(4, CeramicThemes.all.size)
        val ids = CeramicThemes.all.map { it.id }.toSet()
        assertEquals(4, ids.size)
        assertEquals(CeramicThemeId.TEAL_PURPLE, CeramicThemeId.fromId(null))
        assertEquals(CeramicThemeId.TEAL_PURPLE, CeramicThemeId.fromId("unknown"))
        assertEquals(CeramicThemeId.INDIGO_GOLD, CeramicThemeId.fromId("indigo_gold"))
    }
}
