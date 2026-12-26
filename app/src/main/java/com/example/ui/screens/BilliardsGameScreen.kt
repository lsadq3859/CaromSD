package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.SoundManager
import com.example.data.i18n.UiStrings
import com.example.data.model.LaunchMatchConfig
import com.example.data.model.PlaySource
import com.example.data.model.QUICK_CHAT_PRESETS
import com.example.game.billiards.BallGroup
import com.example.game.billiards.BilliardsPhysicsEngine
import com.example.game.billiards.POOL_BALL_R
import com.example.game.billiards.POOL_RAIL
import com.example.game.billiards.POOL_TABLE_H
import com.example.game.billiards.POOL_TABLE_W
import com.example.game.billiards.PoolBoardState
import com.example.game.billiards.PoolShotCommand
import com.example.game.billiards.ReplayFrame
import com.example.data.catalog.GameCatalog
import com.example.ui.AppUiState
import com.example.ui.components.InMatchSettingsOverlay
import com.example.ui.components.LuxuryBackground
import com.example.ui.components.LuxuryCard
import com.example.ui.components.PowerGaugeBar
import com.example.ui.components.TableCameraToolbar
import com.example.ui.components.animateCameraRig
import com.example.ui.components.rememberTableCameraRig
import com.example.ui.theme.ArenaPanelDark
import com.example.ui.theme.ArenaPanelMid
import com.example.ui.theme.ArenaVoid
import com.example.ui.theme.CairoFont
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldFeel
import com.example.ui.theme.GemCyan
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldRich
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MahoganyDark
import com.example.ui.theme.MahoganyHighlight
import com.example.ui.theme.MahoganyMid
import com.example.ui.theme.RajdhaniFont
import com.example.ui.theme.RubyRed
import kotlinx.coroutines.delay
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun BilliardsGameScreen(
    config: LaunchMatchConfig,
    appState: AppUiState,
    strings: UiStrings,
    sound: SoundManager,
    onMatchFinished: (won: Boolean, playerScore: Int, oppScore: Int, pocketed: Int) -> Unit,
    onExit: () -> Unit,
    onNextStage: ((LaunchMatchConfig) -> Unit)? = null,
    onSubmitOnlineShot: ((shotPayload: String, winnerUid: String?) -> Unit)? = null,
    onSaveHighlight: ((gameMode: String, title: String, summary: String) -> Unit)? = null,
    onDoubleWinAd: ((bonusCoins: Long, matchId: String, onRewarded: () -> Unit) -> Unit)? = null,
    onResultExit: (() -> Unit)? = null,
    onAudioChange: ((sfxEnabled: Boolean?, sfxVolume: Float?, musicEnabled: Boolean?, musicVolume: Float?, vibrationEnabled: Boolean?) -> Unit)? = null,
    onAimGuideChange: ((Boolean) -> Unit)? = null,
    onCameraSensitivityChange: ((Float) -> Unit)? = null
) {
    var paused by remember { mutableStateOf(false) }
    var showChat by remember { mutableStateOf(false) }
    var activeChatBubble by remember { mutableStateOf<String?>(null) }
    var showSpinPicker by remember { mutableStateOf(false) }
    var showControlsDrawer by remember { mutableStateOf(false) }
    var cameraMode by remember { mutableIntStateOf(0) } // 0 = 2D Pro, 1 = 3D Arena Tilt, 2 = Zoomed Focus
    var isReplaying by remember { mutableStateOf(false) }
    var replayFrame by remember { mutableStateOf<ReplayFrame?>(null) }

    val isSpectatorInit = config.isSpectator || config.source == PlaySource.SPECTATOR
    var board by remember {
        val initial = BilliardsPhysicsEngine.createInitialBoard(
            mode = config.poolMode,
            trickShotIndex = config.careerStage?.stageNumber ?: 0
        )
        mutableStateOf(
            if (config.source == PlaySource.ONLINE_ROOM && !isSpectatorInit && config.roomId != null && !config.isHost) {
                initial.copy(isPlayerTurn = false)
            } else {
                initial
            }
        )
    }
    var resultRecorded by remember { mutableStateOf(false) }
    var doubleWinClaimed by remember { mutableStateOf(false) }
    var matchSessionId by remember { mutableStateOf("pool_${System.currentTimeMillis()}") }
    var dragOrigin by remember { mutableStateOf<Offset?>(null) }
    var aimAngle by remember { mutableFloatStateOf(0f) }
    var aimPower by remember { mutableFloatStateOf(0f) }
    var isAiming by remember { mutableStateOf(false) }
    var spinX by remember { mutableFloatStateOf(0f) } // Left/Right English
    var spinY by remember { mutableFloatStateOf(0f) } // Draw(-)/Follow(+)
    var playerPocketedTotal by remember { mutableIntStateOf(0) }
    var trailPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }

    val cueItem = appState.equippedCue
    val cueLvl = appState.equippedCueLevel
    val tableItem = appState.equippedTable
    val trailColor = Color(appState.equippedTrail.primaryColorHex)
    val powerBoost = if (config.fairPlayNormalized) 1.0f else 1f + (cueItem.power + (cueLvl - 1) * 4 - 50) * 0.0022f
    val spinBoost = if (config.fairPlayNormalized) 1.0f else 1f + (cueItem.spin + (cueLvl - 1) * 3 - 50) * 0.0025f

    val isSpectator = config.isSpectator || config.source == PlaySource.SPECTATOR
    val isOnlineRoom = (config.source == PlaySource.ONLINE_ROOM || isSpectator) && config.roomId != null
    val activeRoom = appState.activeRoom
    var lastAppliedShotSeq by remember { mutableStateOf(0L) }
    var lastLocalSentSeq by remember { mutableStateOf(-1L) }
    var replaySpeed by remember { mutableFloatStateOf(1f) }
    val context = androidx.compose.ui.platform.LocalContext.current

    val cameraRig = rememberTableCameraRig()
    val cam = animateCameraRig(cameraRig, appState.player.reducedMotion)
    val distanceFactor = (0.74f + (cam.zoom - 0.75f) * 0.34f).coerceIn(0.6f, 1.25f)
    val graphicsLvl = appState.graphics.level

    BackHandler { paused = !paused }

    // 60fps real physics step loop with spatial stereo audio panning
    LaunchedEffect(board.isMoving, paused) {
        if (!board.isMoving || paused) return@LaunchedEffect
        var lastNanos = 0L
        while (board.isMoving && !paused) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.032f)
                lastNanos = nanos
                val (next, events) = BilliardsPhysicsEngine.stepPhysics(board, dt)
                val movingBall = next.balls.firstOrNull { !it.pocketed && it.speed > 50f }
                val pan = if (movingBall != null) (1f - (movingBall.y / POOL_TABLE_H) * 2f).coerceIn(-1f, 1f) else 0f
                val dist = (0.74f + (cameraRig.targetZoom - 0.75f) * 0.34f).coerceIn(0.6f, 1.25f)
                if (events.ballCollisions > 0) sound.playBallCollision(events.maxImpact, pan = pan, distanceFactor = dist)
                if (events.railBounces > 0) sound.playCushionBounce(events.maxImpact, pan = pan, distanceFactor = dist)
                if (events.pocketedThisStep.isNotEmpty()) {
                    val pBall = events.pocketedThisStep.first()
                    val pocketPan = (1f - (pBall.y / POOL_TABLE_H) * 2f).coerceIn(-1f, 1f)
                    sound.playPocketDrop(pan = pocketPan, distanceFactor = dist)
                    events.pocketedThisStep.forEach { b ->
                        if (!b.isCue && board.isPlayerTurn) playerPocketedTotal++
                    }
                }
                val cue = next.balls.firstOrNull { it.isCue && !it.pocketed }
                if (cue != null && cue.speed > 180f) {
                    trailPoints = (trailPoints + Offset(cue.x, cue.y)).takeLast(14)
                } else if (!next.isMoving) {
                    trailPoints = emptyList()
                }
                board = next
            }
        }
    }

    // Replay playback coroutine
    LaunchedEffect(isReplaying) {
        if (!isReplaying) return@LaunchedEffect
        val frames = board.lastReplay
        if (frames.isEmpty()) {
            isReplaying = false
            return@LaunchedEffect
        }
        frames.forEach { frame ->
            replayFrame = frame
            delay((20f / replaySpeed).toLong().coerceAtLeast(8L))
        }
        replayFrame = null
        isReplaying = false
    }

    // Match Result Recorder
    LaunchedEffect(board.gameOver) {
        if (board.gameOver && !resultRecorded) {
            resultRecorded = true
            onMatchFinished(board.playerWon, board.playerScore, board.opponentScore, playerPocketedTotal)
        }
    }

    LaunchedEffect(activeChatBubble) {
        if (activeChatBubble != null) {
            delay(2500L)
            activeChatBubble = null
        }
    }

    // Receive remote online opponent shot from Firestore room
    LaunchedEffect(activeRoom?.shotSeq, activeRoom?.lastShotPayload) {
        if (!isOnlineRoom || activeRoom == null) return@LaunchedEffect
        val seq = activeRoom.shotSeq
        val payload = activeRoom.lastShotPayload ?: return@LaunchedEffect
        if (seq <= lastAppliedShotSeq || seq == lastLocalSentSeq) return@LaunchedEffect
        if (!payload.startsWith("POOL|")) return@LaunchedEffect
        val parts = payload.split("|")
        if (parts.size < 7) return@LaunchedEffect
        val ang = parts[1].toFloatOrNull() ?: return@LaunchedEffect
        val pwr = parts[2].toFloatOrNull() ?: return@LaunchedEffect
        val sx = parts[3].toFloatOrNull() ?: 0f
        val sy = parts[4].toFloatOrNull() ?: 0f
        val pBoost = parts[5].toFloatOrNull() ?: 1f
        val sBoost = parts[6].toFloatOrNull() ?: 1f
        lastAppliedShotSeq = seq
        sound.playCueHit(pwr)
        board = BilliardsPhysicsEngine.applyShot(
            board,
            PoolShotCommand(ang, pwr, sx, sy),
            powerBoost = pBoost,
            spinBoost = sBoost
        )
    }

    // AI Opponent Turn (disabled in Practice and live Online Rooms)
    LaunchedEffect(board.isPlayerTurn, board.isMoving, board.gameOver, paused, isReplaying, isOnlineRoom) {
        if (paused || isReplaying || board.gameOver || board.isMoving || board.isPlayerTurn ||
            config.source == PlaySource.PRACTICE || isOnlineRoom
        ) {
            return@LaunchedEffect
        }
        delay(950L)
        if (!board.isPlayerTurn && !board.isMoving && !board.gameOver && !paused) {
            val aiShot = BilliardsPhysicsEngine.chooseAiShot(board, config.difficulty)
            sound.playCueHit(aiShot.power)
            board = BilliardsPhysicsEngine.applyShot(board, aiShot)
        }
    }

    val feltPrimary = if (tableItem.id == "table_classic") EmeraldFeel else Color(tableItem.primaryColorHex)
    val feltDark = if (tableItem.id == "table_classic") EmeraldDeep else feltPrimary.copy(red = feltPrimary.red * 0.55f, green = feltPrimary.green * 0.55f, blue = feltPrimary.blue * 0.55f)
    val railColor = if (tableItem.id == "table_classic") MahoganyMid else Color(tableItem.accentColorHex)

    LuxuryBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Ultra-slim collapsible top bar — reserves minimal vertical height so table fills screen cleanly
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Compact score pill (player vs opponent)
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .background(ArenaPanelDark.copy(alpha = 0.86f))
                            .border(1.dp, GoldPrimary.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
                            .clickable { showControlsDrawer = !showControlsDrawer; sound.playButtonClick() }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (board.isPlayerTurn) EmeraldBright else Color.Gray.copy(alpha = 0.45f))
                        )
                        Text(
                            text = "${board.playerScore}",
                            color = if (board.isPlayerTurn) EmeraldBright else IvoryText,
                            fontFamily = RajdhaniFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = ":",
                            color = GoldPrimary,
                            fontFamily = RajdhaniFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "${board.opponentScore}",
                            color = if (!board.isPlayerTurn) RubyRed else IvoryText,
                            fontFamily = RajdhaniFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (!board.isPlayerTurn) RubyRed else Color.Gray.copy(alpha = 0.45f))
                        )
                    }

                    // Show status badge only when critical (foul, ball in hand, replay, spectator)
                    val criticalStatus = when {
                        isSpectator -> if (strings.isRtl) "مشاهدة" else "LIVE"
                        isReplaying -> "${replaySpeed}x"
                        board.ballInHand -> strings.ballInHand
                        board.foulMessage == "SCRATCH" -> strings.scratchFoul
                        else -> null
                    }
                    if (criticalStatus != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(ArenaPanelDark.copy(alpha = 0.9f))
                                .border(1.dp, if (board.foulMessage != null || board.ballInHand) RubyRed else GemCyan, RoundedCornerShape(14.dp))
                                .padding(horizontal = 10.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = criticalStatus,
                                color = if (board.foulMessage != null || board.ballInHand) RubyRed else GemCyan,
                                fontFamily = CairoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                    }

                    // Compact collapsed action buttons (Expand Controls Drawer + Pause)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { showControlsDrawer = !showControlsDrawer; sound.playButtonClick() },
                            modifier = Modifier
                                .background(
                                    if (showControlsDrawer) GoldPrimary else ArenaPanelDark.copy(alpha = 0.86f),
                                    CircleShape
                                )
                                .border(1.dp, GoldPrimary.copy(alpha = 0.8f), CircleShape)
                                .testTag("pool_controls_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (showControlsDrawer) Icons.Default.Close else Icons.Default.Tune,
                                contentDescription = if (strings.isRtl) "أدوات الطاولة" else "Table Controls",
                                tint = if (showControlsDrawer) ArenaVoid else GoldBright,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = { paused = true },
                            modifier = Modifier
                                .background(ArenaPanelDark.copy(alpha = 0.86f), CircleShape)
                                .border(1.dp, GoldPrimary.copy(alpha = 0.8f), CircleShape)
                                .testTag("pool_pause_button")
                        ) {
                            Icon(Icons.Default.Pause, contentDescription = "Pause", tint = IvoryText, modifier = Modifier.size(20.dp))
                        }
                    }
                }

                // Full-screen Playable Billiards Table — guaranteed ZERO rail or pocket clipping
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp, vertical = 2.dp)
                        .graphicsLayer {
                            rotationX = cam.pitch
                            rotationZ = cam.yaw
                            scaleX = cam.zoom
                            scaleY = cam.zoom
                            cameraDistance = 20f * density
                        }
                        .pointerInput(
                            board.isPlayerTurn,
                            board.isMoving,
                            board.ballInHand,
                            board.gameOver,
                            paused,
                            isReplaying,
                            isSpectator,
                            cameraRig.cameraModeActive,
                            cameraRig.isLocked,
                            appState.player.cameraSensitivity
                        ) {
                            awaitEachGesture {
                                val firstDown = awaitFirstDown(requireUnconsumed = false)
                                val orbitThisGesture = cameraRig.cameraModeActive || isSpectator || !board.isPlayerTurn || board.isMoving || paused || isReplaying
                                val origin = firstDown.position
                                var prevPos = firstDown.position
                                var activeAiming = false
                                var activeBallInHand = false

                                if (!orbitThisGesture && board.isPlayerTurn && !board.isMoving && !board.gameOver && !paused && !isReplaying) {
                                    dragOrigin = origin
                                    if (board.ballInHand) activeBallInHand = true else {
                                        isAiming = true
                                        activeAiming = true
                                    }
                                }

                                do {
                                    val event = awaitPointerEvent()
                                    val pressed = event.changes.filter { it.pressed }
                                    if (pressed.size >= 2) {
                                        if (activeAiming) {
                                            activeAiming = false
                                            isAiming = false
                                            aimPower = 0f
                                            dragOrigin = null
                                        }
                                        val zoomDelta = event.calculateZoom()
                                        if (zoomDelta != 1f) cameraRig.zoomBy(zoomDelta)
                                        event.changes.forEach { it.consume() }
                                    } else if (pressed.size == 1) {
                                        val change = pressed.first()
                                        val pos = change.position
                                        val delta = pos - prevPos
                                        prevPos = pos
                                        if (orbitThisGesture) {
                                            cameraRig.orbitBy(delta.x, delta.y, appState.player.cameraSensitivity)
                                            change.consume()
                                        } else if (activeBallInHand && !board.isMoving) {
                                            change.consume()
                                            val normX = (pos.x / size.width).coerceIn(0f, 1f)
                                            val normY = (pos.y / size.height).coerceIn(0f, 1f)
                                            board = BilliardsPhysicsEngine.moveCueBall(
                                                board,
                                                targetX = normY * POOL_TABLE_W,
                                                targetY = (1f - normX) * POOL_TABLE_H
                                            )
                                        } else if (activeAiming) {
                                            change.consume()
                                            val pull = origin - pos
                                            val len = hypot(pull.x, pull.y)
                                            if (len > 6f) {
                                                // Compensate pull vector by current yaw so aiming always feels natural without camera altering shots
                                                val rad = (-cam.yaw * kotlin.math.PI / 180.0).toFloat()
                                                val rotPx = pull.x * cos(rad) - pull.y * sin(rad)
                                                val rotPy = pull.x * sin(rad) + pull.y * cos(rad)
                                                val tableDx = rotPy
                                                val tableDy = -rotPx
                                                aimAngle = atan2(tableDy, tableDx)
                                                aimPower = (len / (size.height * 0.20f)).coerceIn(0.08f, 1f)
                                            }
                                        }
                                    }
                                } while (event.changes.any { it.pressed })

                                if (!isSpectator && activeAiming && aimPower >= 0.10f && board.isPlayerTurn && !board.isMoving && !board.ballInHand) {
                                    val cue = board.balls.firstOrNull { it.isCue }
                                    val cuePan = if (cue != null) (1f - (cue.y / POOL_TABLE_H) * 2f).coerceIn(-1f, 1f) else 0f
                                    sound.playCueHit(aimPower, pan = cuePan, distanceFactor = distanceFactor)
                                    board = BilliardsPhysicsEngine.applyShot(
                                        board,
                                        PoolShotCommand(aimAngle, aimPower, spinX, spinY),
                                        powerBoost = powerBoost,
                                        spinBoost = spinBoost
                                    )
                                    if (isOnlineRoom && !isSpectator && activeRoom != null) {
                                        lastLocalSentSeq = activeRoom.shotSeq + 1L
                                        lastAppliedShotSeq = lastLocalSentSeq
                                        onSubmitOnlineShot?.invoke(
                                            "POOL|$aimAngle|$aimPower|$spinX|$spinY|$powerBoost|$spinBoost",
                                            null
                                        )
                                    }
                                    spinX = 0f
                                    spinY = 0f
                                }
                                isAiming = false
                                aimPower = 0f
                                dragOrigin = null
                            }
                        }
                        .testTag("billiards_table_canvas")
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Draw physics table rotated 90° clockwise so portrait screens get a huge crisp table!
                        val s = minOf(size.width / POOL_TABLE_H, size.height / POOL_TABLE_W)
                        val ox = (size.width - POOL_TABLE_H * s) / 2f
                        val oy = (size.height - POOL_TABLE_W * s) / 2f

                        // Transform physics (px in 0..2000, py in 0..1000) -> screen (sx, sy)
                        fun sx(px: Float, py: Float) = ox + (POOL_TABLE_H - py) * s
                        fun sy(px: Float, py: Float) = oy + px * s

                        // Outer shadow & Mahogany rail frame
                        drawRoundRect(
                            Color.Black.copy(alpha = 0.65f),
                            Offset(ox + 6f, oy + 10f),
                            Size(POOL_TABLE_H * s, POOL_TABLE_W * s),
                            CornerRadius(24.dp.toPx(), 24.dp.toPx())
                        )
                        drawRoundRect(
                            Brush.linearGradient(listOf(MahoganyHighlight, railColor, MahoganyDark)),
                            Offset(ox, oy),
                            Size(POOL_TABLE_H * s, POOL_TABLE_W * s),
                            CornerRadius(22.dp.toPx(), 22.dp.toPx())
                        )
                        // Gold bevel rim
                        drawRoundRect(
                            GoldPrimary.copy(alpha = 0.72f),
                            Offset(ox + 2.5f, oy + 2.5f),
                            Size(POOL_TABLE_H * s - 5f, POOL_TABLE_W * s - 5f),
                            CornerRadius(21.dp.toPx(), 21.dp.toPx()),
                            style = Stroke(2.dp.toPx())
                        )

                        // Velvet Emerald Felt with camera-reactive overhead lamp sheen
                        val lightShiftX = sin(cam.yaw * kotlin.math.PI / 180.0).toFloat() * 0.14f
                        val lightShiftY = (cam.pitch / 52f) * 0.08f
                        val railPx = POOL_RAIL * s
                        drawRoundRect(
                            Brush.radialGradient(
                                listOf(feltPrimary.copy(alpha = 1f), feltPrimary, feltDark),
                                Offset(
                                    ox + POOL_TABLE_H * s * (0.5f + lightShiftX),
                                    oy + POOL_TABLE_W * s * (0.48f - lightShiftY)
                                ),
                                POOL_TABLE_W * s * 0.55f
                            ),
                            Offset(ox + railPx, oy + railPx),
                            Size((POOL_TABLE_H - 2 * POOL_RAIL) * s, (POOL_TABLE_W - 2 * POOL_RAIL) * s),
                            CornerRadius(10.dp.toPx(), 10.dp.toPx())
                        )

                        // Diamond rail sights
                        listOf(0.25f, 0.5f, 0.75f).forEach { f ->
                            val yLong = oy + POOL_TABLE_W * s * f
                            drawCircle(GoldBright, 3.dp.toPx(), Offset(ox + railPx * 0.46f, yLong))
                            drawCircle(GoldBright, 3.dp.toPx(), Offset(ox + POOL_TABLE_H * s - railPx * 0.46f, yLong))
                        }
                        // Break line & foot spot
                        val headY = oy + (POOL_RAIL + (POOL_TABLE_W - 2 * POOL_RAIL) * 0.25f) * s
                        drawLine(Color.White.copy(alpha = 0.22f), Offset(ox + railPx + 8f, headY), Offset(ox + POOL_TABLE_H * s - railPx - 8f, headY), 2f)
                        val footY = oy + (POOL_RAIL + (POOL_TABLE_W - 2 * POOL_RAIL) * 0.72f) * s
                        drawCircle(Color.White.copy(alpha = 0.35f), 4.dp.toPx(), Offset(ox + POOL_TABLE_H * s / 2f, footY))

                        // 6 Leather & Brass Pockets
                        BilliardsPhysicsEngine.pockets.forEach { (px, py, pr) ->
                            val pCenter = Offset(sx(px, py), sy(px, py))
                            drawCircle(GoldRich, (pr + 9f) * s, pCenter)
                            drawCircle(Color(0xFF0A0908), pr * s, pCenter)
                        }

                        // Cue ball motion trail
                        trailPoints.forEachIndexed { i, pt ->
                            val a = (i + 1f) / trailPoints.size * 0.45f
                            drawCircle(trailColor.copy(alpha = a), (8f + i * 0.9f) * s, Offset(sx(pt.x, pt.y), sy(pt.x, pt.y)))
                        }

                        // Aiming Ghost-Ball + Deflection Guide + Animated Cue Stick
                        val cueBall = board.balls.firstOrNull { it.isCue && !it.pocketed }
                        if (cueBall != null && isAiming && appState.player.aimGuideEnabled && board.isPlayerTurn && !board.isMoving && !isReplaying) {
                            val pred = BilliardsPhysicsEngine.predictAim(board, aimAngle)
                            val csx = sx(cueBall.x, cueBall.y)
                            val csy = sy(cueBall.x, cueBall.y)
                            val gsx = sx(pred.ghostX, pred.ghostY)
                            val gsy = sy(pred.ghostX, pred.ghostY)
                            val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                            drawLine(Color.White.copy(alpha = 0.92f), Offset(csx, csy), Offset(gsx, gsy), 2.5.dp.toPx(), pathEffect = dash)
                            drawCircle(Color.White.copy(alpha = 0.8f), POOL_BALL_R * s, Offset(gsx, gsy), style = Stroke(2.dp.toPx()))
                            if (pred.targetBallNum != null) {
                                val tLen = 180f + cueItem.aim * 2.2f
                                drawLine(
                                    GoldBright,
                                    Offset(gsx, gsy),
                                    Offset(sx(pred.ghostX + pred.targetDirX * tLen, pred.ghostY + pred.targetDirY * tLen), sy(pred.ghostX + pred.targetDirX * tLen, pred.ghostY + pred.targetDirY * tLen)),
                                    2.8.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                                drawLine(
                                    GemCyan.copy(alpha = 0.72f),
                                    Offset(gsx, gsy),
                                    Offset(sx(pred.ghostX + pred.cueDeflectDirX * 120f, pred.ghostY + pred.cueDeflectDirY * 120f), sy(pred.ghostX + pred.cueDeflectDirX * 120f, pred.ghostY + pred.cueDeflectDirY * 120f)),
                                    2.dp.toPx(),
                                    pathEffect = dash
                                )
                            }

                            // Equipped Cue Stick pulled back behind cue ball!
                            val pullback = 42f + aimPower * 165f
                            val cueLen = 580f
                            val dx = cos(aimAngle)
                            val dy = sin(aimAngle)
                            val tipX = cueBall.x - dx * pullback
                            val tipY = cueBall.y - dy * pullback
                            val buttX = tipX - dx * cueLen
                            val buttY = tipY - dy * cueLen
                            val pTip = Offset(sx(tipX, tipY), sy(tipX, tipY))
                            val pButt = Offset(sx(buttX, buttY), sy(buttX, buttY))
                            drawLine(Color.Black.copy(alpha = 0.4f), pTip + Offset(4f, 6f), pButt + Offset(4f, 6f), 8.dp.toPx(), StrokeCap.Round)
                            drawLine(
                                Brush.linearGradient(listOf(Color(cueItem.accentColorHex), Color(cueItem.primaryColorHex), Color(cueItem.secondaryColorHex)), pTip, pButt),
                                pTip,
                                pButt,
                                6.5.dp.toPx(),
                                StrokeCap.Round
                            )
                            drawCircle(Color(0xFF42A5F5), 4.dp.toPx(), pTip)
                        }

                        // Render either live balls or replay frame
                        val ballsToDraw = replayFrame?.balls?.map { (num, bx, by) -> Triple(num, bx, by) }
                            ?: board.balls.filter { !it.pocketed }.map { Triple(it.number, it.x, it.y) }

                        val numberPaint = android.graphics.Paint().apply {
                            isAntiAlias = true
                            textAlign = android.graphics.Paint.Align.CENTER
                            color = android.graphics.Color.BLACK
                            typeface = android.graphics.Typeface.DEFAULT_BOLD
                        }

                        ballsToDraw.forEach { (num, bx, by) ->
                            val cx = sx(bx, by)
                            val cy = sy(bx, by)
                            val r = POOL_BALL_R * s
                            val baseColor = Color(BilliardsPhysicsEngine.ballColors[num] ?: 0xFFFFFFFFL)

                            // Contact shadow
                            drawCircle(Color.Black.copy(alpha = 0.48f), r * 1.05f, Offset(cx + 3f * s, cy + 5f * s))

                            if (num in 9..15) {
                                // Striped ball: ivory sphere + bold colored band
                                drawCircle(Color(0xFFFAF6EE), r, Offset(cx, cy))
                                drawRoundRect(
                                    baseColor,
                                    Offset(cx - r * 0.94f, cy - r * 0.46f),
                                    Size(r * 1.88f, r * 0.92f),
                                    CornerRadius(r * 0.45f, r * 0.45f)
                                )
                            } else {
                                drawCircle(
                                    Brush.radialGradient(
                                        listOf(
                                            Color.lerpSafe(baseColor, Color.White, 0.35f),
                                            baseColor,
                                            Color.lerpSafe(baseColor, Color.Black, 0.42f)
                                        ),
                                        Offset(cx - r * 0.3f, cy - r * 0.3f),
                                        r * 1.4f
                                    ),
                                    r,
                                    Offset(cx, cy)
                                )
                            }

                            // Number badge on object balls
                            if (num > 0) {
                                drawCircle(Color(0xFFFAF6EE), r * 0.44f, Offset(cx, cy))
                                numberPaint.textSize = r * 0.58f
                                drawContext.canvas.nativeCanvas.drawText(
                                    num.toString(),
                                    cx,
                                    cy + r * 0.2f,
                                    numberPaint
                                )
                            } else if (kotlin.math.abs(spinX) > 0.05f || kotlin.math.abs(spinY) > 0.05f) {
                                // Show active red spin contact dot on cue ball
                                drawCircle(RubyRed, r * 0.18f, Offset(cx + spinX * r * 0.55f, cy - spinY * r * 0.55f))
                            }

                            // Camera-reactive studio PBR specular highlight
                            if (graphicsLvl >= 1) {
                                val specShift = sin(cam.yaw * kotlin.math.PI / 180.0).toFloat() * r * 0.16f
                                drawCircle(
                                    Color.White.copy(alpha = if (graphicsLvl >= 3) 0.52f else 0.36f),
                                    r * 0.25f,
                                    Offset(cx - r * 0.32f + specShift, cy - r * 0.34f)
                                )
                            }
                        }
                    }
                }
            }

            // Floating active chat bubble (only appears briefly when sent)
            AnimatedVisibility(
                visible = activeChatBubble != null,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 56.dp),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(GoldBright)
                        .padding(horizontal = 14.dp, vertical = 5.dp)
                ) {
                    Text(activeChatBubble.orEmpty(), color = ArenaVoid, fontFamily = CairoFont, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            // Auto-hiding Power Gauge — appears sleekly on edge ONLY while actively pulling a shot
            AnimatedVisibility(
                visible = isAiming && aimPower > 0.02f,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 6.dp),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                PowerGaugeBar(
                    power = aimPower,
                    modifier = Modifier.fillMaxHeight(0.48f)
                )
            }

            // Collapsible Floating Controls Drawer (hidden by default so the entire screen belongs to the table!)
            AnimatedVisibility(
                visible = showControlsDrawer,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(ArenaPanelDark.copy(alpha = 0.94f))
                        .border(1.2.dp, GoldPrimary.copy(alpha = 0.72f), RoundedCornerShape(20.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Full Player Names, Levels & Groups
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlayerHudChip(
                            name = appState.player.username + when (board.playerGroup) {
                                BallGroup.SOLIDS -> " (1-7)"
                                BallGroup.STRIPES -> " (9-15)"
                                BallGroup.NONE -> ""
                            },
                            level = appState.player.level,
                            score = board.playerScore,
                            coinsCount = board.balls.count { !it.isCue && it.pocketed },
                            isActive = board.isPlayerTurn,
                            accent = EmeraldBright,
                            modifier = Modifier.weight(1f)
                        )
                        PlayerHudChip(
                            name = if (config.source == PlaySource.PRACTICE) "Practice" else config.opponentName,
                            level = config.opponentLevel,
                            score = board.opponentScore,
                            coinsCount = board.balls.count { !it.isCue && !it.pocketed },
                            isActive = !board.isPlayerTurn,
                            accent = RubyRed,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    TableCameraToolbar(
                        rig = cameraRig,
                        isRtl = strings.isRtl,
                        onCameraAction = { sound.playCameraWhoosh() },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!isSpectator) {
                            ControlPillButton(
                                icon = null,
                                label = "${strings.spin} (${if (spinY > 0.2f) "↑" else if (spinY < -0.2f) "↓" else "•"})",
                                onClick = { showSpinPicker = true; showControlsDrawer = false; sound.playButtonClick() },
                                modifier = Modifier.weight(1f),
                                testTag = "pool_spin_button"
                            )
                        }
                        ControlPillButton(
                            icon = Icons.Default.Replay,
                            label = "${replaySpeed}x",
                            enabled = board.lastReplay.isNotEmpty() && !board.isMoving && !isReplaying,
                            onClick = {
                                replaySpeed = when (replaySpeed) { 1f -> 0.5f; 0.5f -> 2f; else -> 1f }
                                isReplaying = true
                                showControlsDrawer = false
                                sound.playButtonClick()
                            },
                            modifier = Modifier.weight(0.9f),
                            testTag = "pool_replay_button"
                        )
                        ControlPillButton(
                            icon = Icons.Default.ChatBubble,
                            label = if (strings.isRtl) "رسائل" else "Chat",
                            onClick = { showChat = true; showControlsDrawer = false; sound.playButtonClick() },
                            modifier = Modifier.weight(0.85f),
                            testTag = "pool_chat_button"
                        )
                        ControlPillButton(
                            icon = null,
                            label = if (strings.isRtl) "مشاركة" else "Share",
                            enabled = board.lastReplay.isNotEmpty(),
                            onClick = {
                                val title = "${config.poolMode.labelEn} Highlight"
                                val summary = "${appState.player.username} scored ${board.playerScore} vs ${config.opponentName} (${board.opponentScore})"
                                onSaveHighlight?.invoke(config.poolMode.ruleKey, title, summary)
                                val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(android.content.Intent.EXTRA_TEXT, "$title — $summary #UltimateCarromBilliards")
                                }
                                context.startActivity(android.content.Intent.createChooser(shareIntent, title))
                            },
                            modifier = Modifier.weight(0.9f),
                            testTag = "pool_share_highlight_button"
                        )
                    }
                }
            }
        }

        // Interactive Cue Ball Spin English Picker
        if (showSpinPicker) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable { showSpinPicker = false },
                contentAlignment = Alignment.Center
            ) {
                LuxuryCard(modifier = Modifier.padding(24.dp)) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(strings.spin, color = GoldBright, fontFamily = CairoFont, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Box(
                            modifier = Modifier
                                .size(150.dp)
                                .pointerInput(Unit) {
                                    detectDragGestures { change, _ ->
                                        change.consume()
                                        val cx = size.width / 2f
                                        val cy = size.height / 2f
                                        val r = size.width * 0.42f
                                        val dx = (change.position.x - cx) / r
                                        val dy = -(change.position.y - cy) / r
                                        val mag = hypot(dx, dy)
                                        if (mag <= 1f) {
                                            spinX = dx
                                            spinY = dy
                                        } else {
                                            spinX = dx / mag
                                            spinY = dy / mag
                                        }
                                    }
                                }
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val r = size.minDimension * 0.46f
                                drawCircle(Brush.radialGradient(listOf(Color.White, Color(0xFFDAD4C8)), center - Offset(r * 0.25f, r * 0.25f), r * 1.4f), r)
                                drawCircle(GoldPrimary, r, style = Stroke(3.dp.toPx()))
                                drawLine(Color.Gray.copy(alpha = 0.4f), Offset(center.x - r, center.y), Offset(center.x + r, center.y), 1.dp.toPx())
                                drawLine(Color.Gray.copy(alpha = 0.4f), Offset(center.x, center.y - r), Offset(center.x, center.y + r), 1.dp.toPx())
                                drawCircle(RubyRed, 10.dp.toPx(), Offset(center.x + spinX * r * 0.72f, center.y - spinY * r * 0.72f))
                            }
                        }
                        Text(
                            text = "Top/Back: ${"%.2f".format(spinY)}  |  Side: ${"%.2f".format(spinX)}",
                            color = IvoryText,
                            fontFamily = RajdhaniFont,
                            fontSize = 13.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ControlPillButton(null, "Reset", { spinX = 0f; spinY = 0f }, Modifier.width(96.dp), testTag = "spin_reset")
                            ControlPillButton(null, "OK", { showSpinPicker = false }, Modifier.width(96.dp), testTag = "spin_ok")
                        }
                    }
                }
            }
        }

        // Quick-Chat overlay
        if (showChat) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable { showChat = false },
                contentAlignment = Alignment.Center
            ) {
                LuxuryCard(modifier = Modifier.padding(24.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (strings.isRtl) "رسائل سريعة" else "Quick Chat", color = GoldBright, fontFamily = CairoFont, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        QUICK_CHAT_PRESETS.forEach { preset ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ArenaPanelMid)
                                    .clickable {
                                        activeChatBubble = "${preset.emoji} ${if (strings.isRtl) preset.ar else preset.en}"
                                        showChat = false
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(preset.emoji, fontSize = 18.sp)
                                Spacer(Modifier.width(10.dp))
                                Text(if (strings.isRtl) preset.ar else preset.en, color = IvoryText, fontFamily = CairoFont, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        if (paused && !board.gameOver) {
            InMatchSettingsOverlay(
                title = strings.pause,
                strings = strings,
                sfxEnabled = appState.player.sfxEnabled,
                sfxVolume = appState.player.sfxVolume,
                musicEnabled = appState.player.musicEnabled,
                musicVolume = appState.player.musicVolume,
                vibrationEnabled = appState.player.vibrationEnabled,
                aimGuideEnabled = appState.player.aimGuideEnabled,
                cameraSensitivity = appState.player.cameraSensitivity,
                onSfxChange = { enabled, vol ->
                    sound.sfxEnabled = enabled
                    sound.sfxVolume = vol
                    onAudioChange?.invoke(enabled, vol, null, null, null)
                },
                onMusicChange = { enabled, vol ->
                    sound.updateMusicState(enabled, vol)
                    onAudioChange?.invoke(null, null, enabled, vol, null)
                },
                onVibrationChange = { enabled ->
                    sound.vibrationEnabled = enabled
                    onAudioChange?.invoke(null, null, null, null, enabled)
                },
                onAimGuideChange = onAimGuideChange,
                onCameraSensitivityChange = onCameraSensitivityChange,
                onResetCamera = {
                    cameraRig.reset()
                    sound.playCameraWhoosh()
                },
                onResume = { paused = false },
                onRestart = {
                    board = BilliardsPhysicsEngine.createInitialBoard(config.poolMode)
                    resultRecorded = false
                    paused = false
                },
                onExit = onExit
            )
        }

        if (board.gameOver) {
            val baseReward = if (board.playerWon) (config.careerStage?.rewardCoins ?: (config.stakeCoins * config.difficulty.coinMultiplier).toLong()) else 0L
            val allowDoubleAd = board.playerWon && baseReward > 0L && !isOnlineRoom && !isSpectator && onDoubleWinAd != null
            MatchResultOverlay(
                won = board.playerWon,
                playerScore = board.playerScore,
                oppScore = board.opponentScore,
                rewardCoins = baseReward,
                strings = strings,
                hasNextStage = config.careerStage != null && config.careerStage.stageNumber < 100 && board.playerWon && onNextStage != null,
                onNextStage = {
                    val stage = config.careerStage ?: return@MatchResultOverlay
                    val nextStage = GameCatalog.billiardsCareerStages.firstOrNull { it.stageNumber == stage.stageNumber + 1 } ?: return@MatchResultOverlay
                    onNextStage?.invoke(config.copy(careerStage = nextStage, difficulty = nextStage.difficulty, stakeCoins = nextStage.rewardCoins))
                },
                doubleWinClaimed = doubleWinClaimed,
                onDoubleWinAd = if (allowDoubleAd) {
                    {
                        onDoubleWinAd?.invoke(baseReward, matchSessionId) {
                            doubleWinClaimed = true
                        }
                    }
                } else null,
                onRematch = {
                    board = BilliardsPhysicsEngine.createInitialBoard(config.poolMode)
                    resultRecorded = false
                    doubleWinClaimed = false
                    matchSessionId = "pool_${System.currentTimeMillis()}"
                    playerPocketedTotal = 0
                },
                onExit = onResultExit ?: onExit
            )
        }
    }
}

private fun Color.Companion.lerpSafe(start: Color, stop: Color, fraction: Float): Color {
    val t = fraction.coerceIn(0f, 1f)
    return Color(
        red = start.red + (stop.red - start.red) * t,
        green = start.green + (stop.green - start.green) * t,
        blue = start.blue + (stop.blue - start.blue) * t,
        alpha = start.alpha + (stop.alpha - start.alpha) * t
    )
}

@Composable
private fun ControlPillButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTag: String
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (enabled) Brush.verticalGradient(listOf(ArenaPanelMid, ArenaPanelDark)) else Brush.verticalGradient(listOf(Color(0xFF282C40), Color(0xFF1A1C2A))))
            .border(1.5.dp, if (enabled) GoldPrimary.copy(alpha = 0.85f) else Color(0xFF424760), RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, contentDescription = label, tint = if (enabled) GoldBright else Color.Gray, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text(label, color = if (enabled) IvoryText else Color.Gray, fontFamily = CairoFont, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
        }
    }
}
