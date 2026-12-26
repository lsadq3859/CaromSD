package com.example

import com.example.data.remote.LanStatus
import com.example.data.remote.LocalLanMultiplayerManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LocalLanMultiplayerTest {

    @Test
    fun lanRoomIdPrefixDetectedCorrectly() {
        assertTrue(LocalLanMultiplayerManager.isLanRoomId("lan_4821"))
        assertFalse(LocalLanMultiplayerManager.isLanRoomId("cloud_abc123"))
        assertFalse(LocalLanMultiplayerManager.isLanRoomId(null))
    }

    @Test
    fun invalidIpAndPinRejectedWithoutConnecting() {
        val manager = LocalLanMultiplayerManager()
        try {
            manager.joinRoom("not-an-ip", "1234", "Ali", 5)
            assertEquals("INVALID_IP", manager.state.value.errorMessage)

            manager.joinRoom("192.168.43.1", "12", "Ali", 5)
            assertEquals("INVALID_CODE", manager.state.value.errorMessage)
        } finally {
            manager.stopAll()
        }
    }

    @Test
    fun hostAndGuestConnectAndExchangeShotsOverLoopback() = runBlocking {
        val host = LocalLanMultiplayerManager()
        val guest = LocalLanMultiplayerManager()
        try {
            host.hostRoom("POOL_8BALL", "Sadq", 12)
            var waitCount = 0
            while (host.state.value.status != LanStatus.HOSTING_WAITING && waitCount < 30) {
                delay(50L)
                waitCount++
            }
            val code = host.state.value.roomCode
            assertNotNull(code)
            assertEquals(LanStatus.HOSTING_WAITING, host.state.value.status)

            // Reject wrong PIN cleanly
            guest.joinRoom("127.0.0.1", if (code == "9999") "8888" else "9999", "Omar", 8)
            waitCount = 0
            while (guest.state.value.status == LanStatus.CONNECTING && waitCount < 40) {
                delay(50L)
                waitCount++
            }
            assertEquals(LanStatus.IDLE, guest.state.value.status)
            assertEquals(LanStatus.HOSTING_WAITING, host.state.value.status)

            // Valid PIN connects both peers
            guest.joinRoom("127.0.0.1", code!!, "Omar", 8)
            waitCount = 0
            while ((host.state.value.status != LanStatus.CONNECTED || guest.state.value.status != LanStatus.CONNECTED) && waitCount < 60) {
                delay(50L)
                waitCount++
            }
            assertEquals(LanStatus.CONNECTED, host.state.value.status)
            assertEquals(LanStatus.CONNECTED, guest.state.value.status)
            assertEquals("Omar", host.state.value.opponentName)
            assertEquals("Sadq", guest.state.value.opponentName)

            // Host sends valid pool shot -> guest receives exact payload and seq 1
            val shotPayload = "POOL|0.42|0.75|0.1|0.0|1.0|1.0"
            host.sendShot(shotPayload)
            waitCount = 0
            while ((guest.state.value.activeRoom?.shotSeq ?: 0L) < 1L && waitCount < 40) {
                delay(50L)
                waitCount++
            }
            assertEquals(1L, guest.state.value.activeRoom?.shotSeq)
            assertEquals(shotPayload, guest.state.value.activeRoom?.lastShotPayload)
            assertEquals(LocalLanMultiplayerManager.GUEST_UID, guest.state.value.activeRoom?.turnUid)
        } finally {
            host.stopAll()
            guest.stopAll()
        }
    }
}
