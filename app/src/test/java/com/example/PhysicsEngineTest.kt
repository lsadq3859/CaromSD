package com.example

import com.example.data.catalog.GameCatalog
import com.example.data.model.AiDifficulty
import com.example.data.model.CarromSubMode
import com.example.data.model.PoolSubMode
import com.example.game.billiards.BilliardsPhysicsEngine
import com.example.game.billiards.PoolShotCommand
import com.example.game.carrom.CarromDiscType
import com.example.game.carrom.CarromPhysicsEngine
import com.example.game.carrom.CarromShotCommand
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

class PhysicsEngineTest {

    @Test
    fun catalog_meetsFullScaleRequirements() {
        assertEquals(100, GameCatalog.carromCareerStages.size)
        assertEquals(100, GameCatalog.billiardsCareerStages.size)
        assertTrue("Expected 55+ cues, got ${GameCatalog.cues.size}", GameCatalog.cues.size >= 55)
        assertTrue("Expected 32+ strikers, got ${GameCatalog.strikers.size}", GameCatalog.strikers.size >= 32)
        assertTrue("Expected 10+ tables, got ${GameCatalog.tables.size}", GameCatalog.tables.size >= 10)
        assertEquals(4, GameCatalog.tournaments.size)
    }

    @Test
    fun carrom_initialRackAndShotSettlesCleanly() {
        val board = CarromPhysicsEngine.createInitialBoard(CarromSubMode.CLASSIC)
        assertEquals(1, board.discs.count { it.type == CarromDiscType.QUEEN })
        assertEquals(9, board.discs.count { it.type == CarromDiscType.WHITE })
        assertEquals(9, board.discs.count { it.type == CarromDiscType.BLACK })
        assertEquals(1, board.discs.count { it.type == CarromDiscType.STRIKER })

        val striker = board.discs.first { it.type == CarromDiscType.STRIKER }
        var state = CarromPhysicsEngine.applyShot(
            board,
            CarromShotCommand(striker.x, striker.y, (-PI / 2.0).toFloat(), 0.85f)
        )
        assertTrue(state.isMoving)

        var totalCollisions = 0
        var steps = 0
        while (state.isMoving && steps < 600) {
            val (next, events) = CarromPhysicsEngine.stepPhysics(state, 0.016f)
            totalCollisions += events.discCollisions
            state = next
            steps++
        }
        assertFalse("Board should settle within 600 steps", state.isMoving)
        assertTrue("Straight center shot must collide with rack", totalCollisions > 0)
    }

    @Test
    fun carrom_aiReturnsValidShotForAllDifficulties() {
        val board = CarromPhysicsEngine.createInitialBoard(CarromSubMode.FREESTYLE)
        AiDifficulty.entries.forEach { diff ->
            val shot = CarromPhysicsEngine.chooseAiShot(board, diff)
            assertTrue(shot.power in 0.08f..1.0f)
            assertTrue(shot.angleRad.isFinite())
            assertTrue(shot.strikerX.isFinite())
        }
    }

    @Test
    fun billiards_8BallAnd9BallRackAndBreakWork() {
        val eightBall = BilliardsPhysicsEngine.createInitialBoard(PoolSubMode.EIGHT_BALL)
        assertEquals(16, eightBall.balls.size)
        val nineBall = BilliardsPhysicsEngine.createInitialBoard(PoolSubMode.NINE_BALL)
        assertEquals(10, nineBall.balls.size)

        var state = BilliardsPhysicsEngine.applyShot(
            eightBall,
            PoolShotCommand(angleRad = 0f, power = 0.95f, spinX = 0f, spinY = 0.3f)
        )
        assertTrue(state.isMoving)

        var totalCollisions = 0
        var steps = 0
        while (state.isMoving && steps < 900) {
            val (next, events) = BilliardsPhysicsEngine.stepPhysics(state, 0.016f)
            totalCollisions += events.ballCollisions
            state = next
            steps++
        }
        assertFalse("Pool board should settle within 900 steps", state.isMoving)
        assertTrue("Break shot must strike rack balls", totalCollisions > 0)
        assertNotNull(state.balls.firstOrNull { it.isCue })
    }

    @Test
    fun billiards_aiReturnsValidShotForAllDifficulties() {
        val board = BilliardsPhysicsEngine.createInitialBoard(PoolSubMode.EIGHT_BALL)
        AiDifficulty.entries.forEach { diff ->
            val shot = BilliardsPhysicsEngine.chooseAiShot(board, diff)
            assertTrue(shot.power in 0.08f..1.0f)
            assertTrue(shot.angleRad.isFinite())
        }
    }
}
