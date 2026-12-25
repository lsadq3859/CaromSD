package com.example

import com.example.data.model.AiDifficulty
import com.example.game.carrompool.CP_BASELINE_MAX
import com.example.game.carrompool.CP_BASELINE_MIN
import com.example.game.carrompool.CP_BOARD_SIZE
import com.example.game.carrompool.CP_INNER_MARGIN
import com.example.game.carrompool.CP_OPPONENT_BASELINE_Y
import com.example.game.carrompool.CP_PLAYER_BASELINE_Y
import com.example.game.carrompool.CarromPoolEngine
import com.example.game.carrompool.CarromPoolThemes
import com.example.game.carrompool.CpDiscType
import com.example.game.carrompool.CpShotCommand
import com.example.game.carrompool.CpThemeId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.hypot

class CarromPoolEngineTest {

    @Test
    fun initialRackHasExact19DiscsPlusStrikerWithoutOverlap() {
        val state = CarromPoolEngine.createInitialState()
        val whites = state.discs.count { it.type == CpDiscType.WHITE && !it.pocketed }
        val blacks = state.discs.count { it.type == CpDiscType.BLACK && !it.pocketed }
        val queens = state.discs.count { it.type == CpDiscType.QUEEN && !it.pocketed }
        val strikers = state.discs.count { it.type == CpDiscType.STRIKER && !it.pocketed }

        assertEquals(9, whites)
        assertEquals(9, blacks)
        assertEquals(1, queens)
        assertEquals(1, strikers)
        assertEquals(20, state.discs.size)

        val queen = state.discs.first { it.type == CpDiscType.QUEEN }
        assertEquals(CP_BOARD_SIZE / 2f, queen.x, 0.01f)
        assertEquals(CP_BOARD_SIZE / 2f, queen.y, 0.01f)

        for (i in 0 until state.discs.size) {
            for (j in i + 1 until state.discs.size) {
                val a = state.discs[i]
                val b = state.discs[j]
                val dist = hypot(a.x - b.x, a.y - b.y)
                assertTrue(
                    "Initial overlap between disc ${a.id} (${a.type}) and ${b.id} (${b.type}): dist=$dist < ${a.radius + b.radius}",
                    dist >= a.radius + b.radius - 0.5f
                )
            }
        }
    }

    @Test
    fun highPowerBreakShotSettlesWithinBoundsWithoutOverlap() {
        var state = CarromPoolEngine.createInitialState()
        val striker = state.discs.first { it.type == CpDiscType.STRIKER }
        state = CarromPoolEngine.applyShot(
            state,
            CpShotCommand(
                strikerX = striker.x,
                strikerY = striker.y,
                angleRad = (-PI / 2.0).toFloat(),
                power = 1.0f
            )
        )
        assertTrue(state.isMoving)

        var totalCollisions = 0
        var frames = 0
        while (state.isMoving && frames < 1200) {
            val (next, events) = CarromPoolEngine.stepPhysics(state, 1f / 60f)
            state = next
            totalCollisions += events.discCollisions
            frames++

            state.discs.filter { !it.pocketed }.forEach { d ->
                assertTrue(
                    "Disc ${d.id} escaped X bounds: ${d.x}",
                    d.x >= CP_INNER_MARGIN + d.radius - 0.5f && d.x <= CP_BOARD_SIZE - CP_INNER_MARGIN - d.radius + 0.5f
                )
                assertTrue(
                    "Disc ${d.id} escaped Y bounds: ${d.y}",
                    d.y >= CP_INNER_MARGIN + d.radius - 0.5f && d.y <= CP_BOARD_SIZE - CP_INNER_MARGIN - d.radius + 0.5f
                )
            }
        }

        assertFalse("Physics should settle cleanly within 20s", state.isMoving)
        assertTrue("Break shot must trigger collisions", totalCollisions > 0)

        val active = state.discs.filter { !it.pocketed }
        for (i in 0 until active.size) {
            for (j in i + 1 until active.size) {
                val a = active[i]
                val b = active[j]
                val dist = hypot(a.x - b.x, a.y - b.y)
                assertTrue(
                    "Settled overlap between ${a.id} and ${b.id}: dist=$dist < ${a.radius + b.radius}",
                    dist >= a.radius + b.radius - 1.5f
                )
            }
        }
    }

    @Test
    fun placeStrikerClampsSliderAndFlagsOverlap() {
        val base = CarromPoolEngine.createInitialState()
        val left = CarromPoolEngine.placeStriker(base, -0.5f)
        val right = CarromPoolEngine.placeStriker(base, 1.8f)

        assertEquals(0f, left.strikerSliderT, 0.001f)
        assertEquals(CP_BASELINE_MIN, left.discs.first { it.type == CpDiscType.STRIKER }.x, 0.01f)
        assertEquals(1f, right.strikerSliderT, 0.001f)
        assertEquals(CP_BASELINE_MAX, right.discs.first { it.type == CpDiscType.STRIKER }.x, 0.01f)
        assertTrue(left.strikerValidPos)

        // Move a white disc directly onto the center of player's baseline to verify overlap flag
        val blocked = base.copy(
            discs = base.discs.map {
                if (it.type == CpDiscType.WHITE && it.id == 2) it.copy(x = CP_BOARD_SIZE / 2f, y = CP_PLAYER_BASELINE_Y)
                else it
            }
        )
        val checked = CarromPoolEngine.placeStriker(blocked, 0.5f)
        assertFalse(checked.strikerValidPos)
    }

    @Test
    fun queenCoverAndReturnRulesWorkCorrectly() {
        val base = CarromPoolEngine.createInitialState()
        val pocket = CarromPoolEngine.pockets.first()

        // 1. Pocketing Queen alone sets pending cover (-1) and keeps player's turn
        val afterQueenOnly = base.copy(
            isMoving = true,
            isPlayerTurn = true,
            discs = base.discs.map {
                when (it.type) {
                    CpDiscType.QUEEN -> it.copy(pocketed = true, x = pocket.first, y = pocket.second)
                    CpDiscType.STRIKER -> it.copy(vx = 0f, vy = 0f)
                    else -> it.copy(vx = 0f, vy = 0f)
                }
            },
            pocketedInTurn = listOf(CpDiscType.QUEEN)
        )
        val (pendingState, _) = CarromPoolEngine.stepPhysics(afterQueenOnly, 1f / 60f)
        assertEquals(-1, pendingState.queenOwner)
        assertTrue(pendingState.isPlayerTurn)
        assertEquals("QUEEN_PENDING", pendingState.foulCode)

        // 2. Failing to cover on follow-up shot returns Queen to board
        val missedCover = pendingState.copy(isMoving = true, pocketedInTurn = emptyList())
        val (returnedState, _) = CarromPoolEngine.stepPhysics(missedCover, 1f / 60f)
        assertNull(returnedState.queenOwner)
        assertFalse(returnedState.discs.first { it.type == CpDiscType.QUEEN }.pocketed)
        assertEquals("QUEEN_RETURNED", returnedState.foulCode)

        // 3. Covering Queen with own WHITE disc secures Queen (+50 pts + 20 for white)
        val whiteId = pendingState.discs.first { it.type == CpDiscType.WHITE && !it.pocketed }.id
        val coveredShot = pendingState.copy(
            isMoving = true,
            discs = pendingState.discs.map { if (it.id == whiteId) it.copy(pocketed = true) else it },
            pocketedInTurn = listOf(CpDiscType.WHITE)
        )
        val (securedState, _) = CarromPoolEngine.stepPhysics(coveredShot, 1f / 60f)
        assertEquals(1, securedState.queenOwner)
        assertEquals(70, securedState.playerScore)
        assertEquals("QUEEN_SECURED", securedState.foulCode)
        assertTrue(securedState.isPlayerTurn)
    }

    @Test
    fun scratchFoulReturnsPocketedOwnDiscAndSwitchesTurn() {
        val base = CarromPoolEngine.createInitialState()
        val firstWhiteId = base.discs.first { it.type == CpDiscType.WHITE }.id
        val scratched = base.copy(
            isMoving = true,
            isPlayerTurn = true,
            playerScore = 20,
            discs = base.discs.map {
                when {
                    it.id == firstWhiteId -> it.copy(pocketed = true)
                    it.type == CpDiscType.STRIKER -> it.copy(pocketed = true, vx = 0f, vy = 0f)
                    else -> it.copy(vx = 0f, vy = 0f)
                }
            },
            pocketedInTurn = listOf(CpDiscType.STRIKER)
        )
        val (afterScratch, _) = CarromPoolEngine.stepPhysics(scratched, 1f / 60f)
        assertEquals("SCRATCH", afterScratch.foulCode)
        assertFalse(afterScratch.isPlayerTurn)
        assertEquals(0, afterScratch.playerPocketed)
        assertEquals(0, afterScratch.playerScore)
        assertFalse(afterScratch.discs.first { it.id == firstWhiteId }.pocketed)
        assertFalse(afterScratch.discs.first { it.type == CpDiscType.STRIKER }.pocketed)
        assertEquals(CP_OPPONENT_BASELINE_Y, afterScratch.discs.first { it.type == CpDiscType.STRIKER }.y, 0.01f)
    }

    @Test
    fun turnTimeoutSwitchesTurnAndResetsStriker() {
        val base = CarromPoolEngine.createInitialState()
        val next = CarromPoolEngine.expireTurnOnTimeout(base)
        assertFalse(next.isPlayerTurn)
        assertEquals(base.turnCount + 1, next.turnCount)
        assertEquals(CP_OPPONENT_BASELINE_Y, next.discs.first { it.type == CpDiscType.STRIKER }.y, 0.01f)
    }

    @Test
    fun aimPredictionAndAiShotWorkAcrossAllDifficulties() {
        val base = CarromPoolEngine.createInitialState()
        val pred = CarromPoolEngine.predictAim(base, (-PI / 2.0).toFloat())
        assertNotNull("Straight-up break aim must intersect center rack", pred.targetDiscId)

        AiDifficulty.entries.forEach { diff ->
            val aiState = base.copy(isPlayerTurn = false, difficulty = diff)
            val shot = CarromPoolEngine.chooseAiShot(aiState)
            assertTrue(shot.strikerX.isFinite() && shot.strikerX in CP_BASELINE_MIN..CP_BASELINE_MAX)
            assertEquals(CP_OPPONENT_BASELINE_Y, shot.strikerY, 0.01f)
            assertTrue(shot.angleRad.isFinite())
            assertTrue(shot.power in 0.3f..1.0f)
        }
    }

    @Test
    fun allFiveThemesExistWithUniqueIdsAndPotLabels() {
        assertEquals(5, CarromPoolThemes.all.size)
        assertEquals(5, CpThemeId.entries.map { it.id }.toSet().size)
        assertEquals("1000", CarromPoolThemes.byId(CpThemeId.PURPLE).id.potLabel)
        assertEquals("500k", CarromPoolThemes.byId(CpThemeId.RED).id.potLabel)
        assertEquals("100k", CarromPoolThemes.byId(CpThemeId.BLUE).id.potLabel)
        assertEquals("20 000", CarromPoolThemes.byId(CpThemeId.EMERALD).id.potLabel)
        assertEquals("1M", CarromPoolThemes.byId(CpThemeId.GOLD).id.potLabel)
    }
}
