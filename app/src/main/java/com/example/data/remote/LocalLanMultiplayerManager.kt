package com.example.data.remote

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
import java.nio.charset.StandardCharsets
import kotlin.random.Random

/**
 * Pure-Kotlin local Wi-Fi / Mobile Hotspot multiplayer manager.
 * Zero accounts, zero cloud setup, zero external dependencies.
 *
 * Protocol:
 * - TCP ServerSocket on port [LAN_TCP_PORT] with newline-delimited JSON messages.
 * - UDP beacon discovery on port [LAN_UDP_PORT] so nearby friends see open rooms automatically.
 * - Manual IP + 4-digit PIN fallback for hotspots that block UDP broadcast packets.
 * - Emits the existing [CloudMatchRoom] model so Carrom & Billiards screens reuse their exact
 *   real-time shot synchronization loop without duplication.
 */
data class LanDiscoveredRoom(
    val roomCode: String,
    val hostIp: String,
    val port: Int,
    val gameMode: String,
    val hostName: String,
    val hostLevel: Int,
    val lastSeenMs: Long
)

enum class LanStatus {
    IDLE,
    HOSTING_WAITING,
    CONNECTING,
    CONNECTED
}

data class LanSessionState(
    val status: LanStatus = LanStatus.IDLE,
    val isHost: Boolean = false,
    val roomCode: String? = null,
    val hostIp: String? = null,
    val gameMode: String = "POOL_8BALL",
    val opponentName: String? = null,
    val opponentLevel: Int = 1,
    val activeRoom: CloudMatchRoom? = null,
    val discoveredRooms: List<LanDiscoveredRoom> = emptyList(),
    val errorMessage: String? = null,
    val disconnectedEventId: Long = 0L
)

class LocalLanMultiplayerManager {

    companion object {
        const val LAN_TCP_PORT = 38945
        const val LAN_UDP_PORT = 38946
        const val LAN_ROOM_PREFIX = "lan_"
        const val HOST_UID = "lan_host"
        const val GUEST_UID = "lan_guest"
        private const val MAX_LINE_LENGTH = 2048
        private const val MAX_SHOT_PAYLOAD = 1000
        private const val ROOM_EXPIRY_MS = 5000L
        private val ALLOWED_MODES = setOf("CARROM_CLASSIC", "POOL_8BALL", "POOL_9BALL")

        fun isLanRoomId(roomId: String?): Boolean = roomId?.startsWith(LAN_ROOM_PREFIX) == true

        fun detectLocalIpv4Address(): String? {
            return try {
                val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
                val candidates = mutableListOf<String>()
                for (ni in interfaces) {
                    if (!ni.isUp || ni.isLoopback) continue
                    for (addr in ni.inetAddresses) {
                        if (addr is Inet4Address && !addr.isLoopbackAddress) {
                            val ip = addr.hostAddress ?: continue
                            if (ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172.")) {
                                candidates.add(ip)
                            }
                        }
                    }
                }
                // Prefer typical hotspot/Wi-Fi addresses first
                candidates.firstOrNull { it.startsWith("192.168.") }
                    ?: candidates.firstOrNull()
            } catch (_: Exception) {
                null
            }
        }

        private fun isValidRoomCode(code: String): Boolean =
            code.length == 4 && code.all { it.isDigit() }

        private fun isValidIpv4(ip: String): Boolean {
            val parts = ip.trim().split(".")
            if (parts.size != 4) return false
            return parts.all { part ->
                val v = part.toIntOrNull() ?: return false
                v in 0..255
            }
        }

        private fun sanitizeName(raw: String?): String =
            raw?.trim()?.take(24)?.ifBlank { "Player" } ?: "Player"

        private fun readBoundedLine(reader: BufferedReader): String? {
            val sb = StringBuilder()
            while (sb.length < MAX_LINE_LENGTH) {
                val ch = reader.read()
                if (ch == -1) return if (sb.isEmpty()) null else sb.toString()
                if (ch == '\n'.code) return sb.toString().trimEnd('\r')
                sb.append(ch.toChar())
            }
            return null
        }

        private fun broadcastAddresses(): List<InetAddress> {
            val targets = mutableSetOf<InetAddress>()
            try {
                targets.add(InetAddress.getByName("255.255.255.255"))
                val interfaces = NetworkInterface.getNetworkInterfaces() ?: return targets.toList()
                for (ni in interfaces) {
                    if (!ni.isUp || ni.isLoopback) continue
                    for (ia in ni.interfaceAddresses) {
                        ia.broadcast?.let { targets.add(it) }
                    }
                }
            } catch (_: Exception) {
                // Keep best-effort broadcast list
            }
            return targets.toList()
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(LanSessionState())
    val state: StateFlow<LanSessionState> = _state.asStateFlow()

    @Volatile
    private var serverSocket: ServerSocket? = null

    @Volatile
    private var peerSocket: Socket? = null

    @Volatile
    private var peerWriter: BufferedWriter? = null

    private var discoverySocket: DatagramSocket? = null
    private var hostJob: Job? = null
    private var beaconJob: Job? = null
    private var clientJob: Job? = null
    private var readerJob: Job? = null
    private var discoveryJob: Job? = null
    private val writeLock = Any()

    fun startDiscovery() {
        if (discoveryJob?.isActive == true) return
        discoveryJob = scope.launch {
            var socket: DatagramSocket? = null
            try {
                socket = DatagramSocket(null).apply {
                    reuseAddress = true
                    bind(InetSocketAddress(LAN_UDP_PORT))
                    soTimeout = 1000
                }
                discoverySocket = socket
                val buffer = ByteArray(1024)
                while (isActive) {
                    try {
                        val packet = DatagramPacket(buffer, buffer.size)
                        socket.receive(packet)
                        val senderIp = packet.address?.hostAddress ?: continue
                        val raw = String(packet.data, 0, packet.length, StandardCharsets.UTF_8)
                        if (raw.length > 600) continue
                        val json = JSONObject(raw)
                        if (json.optString("type") != "BEACON") continue
                        val code = json.optString("code")
                        val mode = json.optString("mode")
                        val port = json.optInt("port", LAN_TCP_PORT)
                        if (!isValidRoomCode(code) || mode !in ALLOWED_MODES || port !in 1024..65535) continue
                        val hostName = sanitizeName(json.optString("host"))
                        val hostLevel = json.optInt("level", 1).coerceIn(1, 500)
                        val now = System.currentTimeMillis()
                        val currentCode = _state.value.roomCode
                        if (_state.value.isHost && currentCode == code) continue

                        val room = LanDiscoveredRoom(
                            roomCode = code,
                            hostIp = senderIp,
                            port = port,
                            gameMode = mode,
                            hostName = hostName,
                            hostLevel = hostLevel,
                            lastSeenMs = now
                        )
                        _state.update { s ->
                            val fresh = s.discoveredRooms
                                .filter { now - it.lastSeenMs < ROOM_EXPIRY_MS }
                                .filterNot { it.hostIp == senderIp && it.roomCode == code }
                            s.copy(discoveredRooms = (listOf(room) + fresh).take(10))
                        }
                    } catch (_: SocketTimeoutException) {
                        pruneExpiredRooms()
                    } catch (_: Exception) {
                        if (!isActive) break
                    }
                }
            } catch (_: Exception) {
                // UDP port unavailable on restricted device; manual IP+PIN still works
            } finally {
                try {
                    socket?.close()
                } catch (_: Exception) {
                }
                discoverySocket = null
            }
        }
    }

    private fun pruneExpiredRooms() {
        val now = System.currentTimeMillis()
        _state.update { s ->
            val kept = s.discoveredRooms.filter { now - it.lastSeenMs < ROOM_EXPIRY_MS }
            if (kept.size == s.discoveredRooms.size) s else s.copy(discoveredRooms = kept)
        }
    }

    fun stopDiscovery() {
        discoveryJob?.cancel()
        discoveryJob = null
        try {
            discoverySocket?.close()
        } catch (_: Exception) {
        }
        discoverySocket = null
    }

    fun hostRoom(gameModeKey: String, hostName: String, hostLevel: Int) {
        val safeMode = if (gameModeKey in ALLOWED_MODES) gameModeKey else "POOL_8BALL"
        val safeName = sanitizeName(hostName)
        val safeLevel = hostLevel.coerceIn(1, 500)
        stopSessionKeepDiscovery()

        val roomCode = Random.nextInt(1000, 10000).toString()
        val hostIp = detectLocalIpv4Address() ?: "192.168.43.1"

        _state.update {
            it.copy(
                status = LanStatus.HOSTING_WAITING,
                isHost = true,
                roomCode = roomCode,
                hostIp = hostIp,
                gameMode = safeMode,
                opponentName = null,
                activeRoom = null,
                errorMessage = null
            )
        }

        // Start UDP broadcast beacon
        beaconJob = scope.launch {
            var udp: DatagramSocket? = null
            try {
                udp = DatagramSocket().apply { broadcast = true }
                val payload = JSONObject()
                    .put("type", "BEACON")
                    .put("code", roomCode)
                    .put("mode", safeMode)
                    .put("host", safeName)
                    .put("level", safeLevel)
                    .put("port", LAN_TCP_PORT)
                    .toString()
                    .toByteArray(StandardCharsets.UTF_8)

                while (isActive && _state.value.status == LanStatus.HOSTING_WAITING) {
                    val targets = broadcastAddresses()
                    for (target in targets) {
                        try {
                            udp.send(DatagramPacket(payload, payload.size, target, LAN_UDP_PORT))
                        } catch (_: Exception) {
                        }
                    }
                    delay(1200L)
                }
            } catch (_: Exception) {
                // Beacon failure is non-fatal; guest can still join with manual IP + PIN
            } finally {
                try {
                    udp?.close()
                } catch (_: Exception) {
                }
            }
        }

        // Wait for one guest TCP connection
        hostJob = scope.launch {
            var srv: ServerSocket? = null
            try {
                srv = ServerSocket().apply {
                    reuseAddress = true
                    bind(InetSocketAddress(LAN_TCP_PORT))
                }
                serverSocket = srv

                while (isActive && _state.value.status == LanStatus.HOSTING_WAITING) {
                    val client = try {
                        srv.accept()
                    } catch (_: Exception) {
                        break
                    }
                    client.soTimeout = 6000
                    val reader = BufferedReader(InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8))
                    val writer = BufferedWriter(OutputStreamWriter(client.getOutputStream(), StandardCharsets.UTF_8))
                    val helloRaw = try {
                        readBoundedLine(reader)
                    } catch (_: Exception) {
                        null
                    }
                    val hello = helloRaw?.let { runCatching { JSONObject(it) }.getOrNull() }
                    if (hello == null ||
                        hello.optString("type") != "JOIN" ||
                        hello.optString("code") != roomCode
                    ) {
                        try {
                            val err = JSONObject().put("type", "ERROR").put("reason", "INVALID_CODE").toString()
                            writer.write(err)
                            writer.newLine()
                            writer.flush()
                        } catch (_: Exception) {
                        }
                        try {
                            client.close()
                        } catch (_: Exception) {
                        }
                        continue
                    }

                    val guestName = sanitizeName(hello.optString("name"))
                    val guestLevel = hello.optInt("level", 1).coerceIn(1, 500)
                    val roomId = "${LAN_ROOM_PREFIX}$roomCode"

                    val welcome = JSONObject()
                        .put("type", "WELCOME")
                        .put("roomId", roomId)
                        .put("code", roomCode)
                        .put("mode", safeMode)
                        .put("hostName", safeName)
                        .put("hostLevel", safeLevel)
                        .toString()

                    synchronized(writeLock) {
                        writer.write(welcome)
                        writer.newLine()
                        writer.flush()
                    }

                    client.soTimeout = 0
                    peerSocket = client
                    peerWriter = writer
                    beaconJob?.cancel()
                    try {
                        srv.close()
                    } catch (_: Exception) {
                    }
                    serverSocket = null

                    val room = CloudMatchRoom(
                        id = roomId,
                        roomCode = roomCode,
                        hostUid = HOST_UID,
                        hostName = safeName,
                        hostLevel = safeLevel.toLong(),
                        guestUid = GUEST_UID,
                        guestName = guestName,
                        guestLevel = guestLevel.toLong(),
                        memberUids = listOf(HOST_UID, GUEST_UID),
                        gameMode = safeMode,
                        roomPrivacy = "PRIVATE",
                        status = "PLAYING",
                        turnUid = HOST_UID,
                        shotSeq = 0L,
                        lastShotPayload = null,
                        publicSpectate = false
                    )

                    _state.update {
                        it.copy(
                            status = LanStatus.CONNECTED,
                            opponentName = guestName,
                            opponentLevel = guestLevel,
                            activeRoom = room,
                            errorMessage = null
                        )
                    }
                    startPeerReader(reader)
                    break
                }
            } catch (e: Exception) {
                if (isActive && _state.value.status == LanStatus.HOSTING_WAITING) {
                    _state.update {
                        it.copy(
                            status = LanStatus.IDLE,
                            errorMessage = e.localizedMessage ?: "LAN_HOST_ERROR"
                        )
                    }
                }
            } finally {
                try {
                    srv?.close()
                } catch (_: Exception) {
                }
                if (serverSocket === srv) serverSocket = null
            }
        }
    }

    fun joinRoom(
        hostIp: String,
        roomCode: String,
        guestName: String,
        guestLevel: Int,
        port: Int = LAN_TCP_PORT
    ) {
        val cleanIp = hostIp.trim()
        val cleanCode = roomCode.trim()
        if (!isValidIpv4(cleanIp)) {
            _state.update { it.copy(errorMessage = "INVALID_IP") }
            return
        }
        if (!isValidRoomCode(cleanCode)) {
            _state.update { it.copy(errorMessage = "INVALID_CODE") }
            return
        }
        stopSessionKeepDiscovery()
        _state.update {
            it.copy(
                status = LanStatus.CONNECTING,
                isHost = false,
                hostIp = cleanIp,
                roomCode = cleanCode,
                errorMessage = null
            )
        }

        clientJob = scope.launch {
            var socket: Socket? = null
            try {
                socket = Socket()
                socket.connect(InetSocketAddress(cleanIp, port.coerceIn(1024, 65535)), 5000)
                socket.soTimeout = 6000
                val reader = BufferedReader(InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))
                val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8))

                val joinJson = JSONObject()
                    .put("type", "JOIN")
                    .put("code", cleanCode)
                    .put("name", sanitizeName(guestName))
                    .put("level", guestLevel.coerceIn(1, 500))
                    .toString()
                synchronized(writeLock) {
                    writer.write(joinJson)
                    writer.newLine()
                    writer.flush()
                }

                val respRaw = readBoundedLine(reader) ?: throw IllegalStateException("NO_RESPONSE")
                val resp = JSONObject(respRaw)
                if (resp.optString("type") != "WELCOME") {
                    val reason = resp.optString("reason", "INVALID_CODE")
                    throw IllegalStateException(reason)
                }

                val roomId = resp.optString("roomId", "${LAN_ROOM_PREFIX}$cleanCode")
                val mode = resp.optString("mode", "POOL_8BALL").let { if (it in ALLOWED_MODES) it else "POOL_8BALL" }
                val hostName = sanitizeName(resp.optString("hostName"))
                val hostLevel = resp.optInt("hostLevel", 1).coerceIn(1, 500)

                socket.soTimeout = 0
                peerSocket = socket
                peerWriter = writer

                val room = CloudMatchRoom(
                    id = roomId,
                    roomCode = cleanCode,
                    hostUid = HOST_UID,
                    hostName = hostName,
                    hostLevel = hostLevel.toLong(),
                    guestUid = GUEST_UID,
                    guestName = sanitizeName(guestName),
                    guestLevel = guestLevel.coerceIn(1, 500).toLong(),
                    memberUids = listOf(HOST_UID, GUEST_UID),
                    gameMode = mode,
                    roomPrivacy = "PRIVATE",
                    status = "PLAYING",
                    turnUid = HOST_UID,
                    shotSeq = 0L,
                    lastShotPayload = null,
                    publicSpectate = false
                )

                _state.update {
                    it.copy(
                        status = LanStatus.CONNECTED,
                        gameMode = mode,
                        opponentName = hostName,
                        opponentLevel = hostLevel,
                        activeRoom = room,
                        errorMessage = null
                    )
                }
                startPeerReader(reader)
            } catch (e: Exception) {
                try {
                    socket?.close()
                } catch (_: Exception) {
                }
                _state.update {
                    it.copy(
                        status = LanStatus.IDLE,
                        errorMessage = e.message ?: "CONNECT_FAILED"
                    )
                }
            }
        }
    }

    private fun startPeerReader(reader: BufferedReader) {
        readerJob?.cancel()
        readerJob = scope.launch {
            try {
                while (isActive) {
                    val line = readBoundedLine(reader) ?: break
                    val json = runCatching { JSONObject(line) }.getOrNull() ?: continue
                    when (json.optString("type")) {
                        "SHOT" -> {
                            val payload = json.optString("payload")
                            if (payload.length > MAX_SHOT_PAYLOAD) continue
                            if (!payload.startsWith("CARROM|") && !payload.startsWith("POOL|")) continue
                            val seq = json.optLong("seq", -1L)
                            val winner = json.optString("winner").ifBlank { null }
                            _state.update { s ->
                                val room = s.activeRoom ?: return@update s
                                if (seq <= room.shotSeq) return@update s
                                val myUid = if (s.isHost) HOST_UID else GUEST_UID
                                s.copy(
                                    activeRoom = room.copy(
                                        shotSeq = seq,
                                        lastShotPayload = payload,
                                        turnUid = myUid,
                                        winnerUid = winner,
                                        status = if (winner != null) "FINISHED" else "PLAYING"
                                    )
                                )
                            }
                        }
                        "LEAVE" -> break
                    }
                }
            } catch (_: Exception) {
                // Socket closed or lost connection
            } finally {
                val wasConnected = _state.value.status == LanStatus.CONNECTED
                stopSessionKeepDiscovery()
                if (wasConnected) {
                    _state.update {
                        it.copy(disconnectedEventId = it.disconnectedEventId + 1L)
                    }
                }
            }
        }
    }

    fun sendShot(payload: String, winnerUid: String? = null) {
        if (payload.length > MAX_SHOT_PAYLOAD) return
        if (!payload.startsWith("CARROM|") && !payload.startsWith("POOL|")) return
        val current = _state.value
        val room = current.activeRoom ?: return
        val nextSeq = room.shotSeq + 1L
        val oppUid = if (current.isHost) GUEST_UID else HOST_UID

        // Optimistically update local sequence so echo/replay guards match Firestore behavior
        _state.update {
            it.copy(
                activeRoom = room.copy(
                    shotSeq = nextSeq,
                    lastShotPayload = payload,
                    turnUid = oppUid,
                    winnerUid = winnerUid,
                    status = if (winnerUid != null) "FINISHED" else "PLAYING"
                )
            )
        }

        val json = JSONObject()
            .put("type", "SHOT")
            .put("seq", nextSeq)
            .put("payload", payload)
            .apply {
                if (!winnerUid.isNullOrBlank()) put("winner", winnerUid)
            }
            .toString()

        scope.launch {
            try {
                synchronized(writeLock) {
                    val w = peerWriter ?: return@synchronized
                    w.write(json)
                    w.newLine()
                    w.flush()
                }
            } catch (_: Exception) {
                val wasConnected = _state.value.status == LanStatus.CONNECTED
                stopSessionKeepDiscovery()
                if (wasConnected) {
                    _state.update {
                        it.copy(disconnectedEventId = it.disconnectedEventId + 1L)
                    }
                }
            }
        }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun stopSessionKeepDiscovery() {
        val currentWriter = peerWriter
        if (currentWriter != null) {
            try {
                synchronized(writeLock) {
                    currentWriter.write(JSONObject().put("type", "LEAVE").toString())
                    currentWriter.newLine()
                    currentWriter.flush()
                }
            } catch (_: Exception) {
            }
        }
        readerJob?.cancel()
        readerJob = null
        beaconJob?.cancel()
        beaconJob = null
        hostJob?.cancel()
        hostJob = null
        clientJob?.cancel()
        clientJob = null
        peerWriter = null
        try {
            peerSocket?.close()
        } catch (_: Exception) {
        }
        peerSocket = null
        try {
            serverSocket?.close()
        } catch (_: Exception) {
        }
        serverSocket = null
        _state.update {
            it.copy(
                status = LanStatus.IDLE,
                isHost = false,
                roomCode = null,
                opponentName = null,
                activeRoom = null
            )
        }
    }

    fun stopAll() {
        stopSessionKeepDiscovery()
        stopDiscovery()
    }
}
