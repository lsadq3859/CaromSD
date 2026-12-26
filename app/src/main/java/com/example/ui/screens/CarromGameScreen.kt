package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.SoundManager
import com.example.data.catalog.GameCatalog
import com.example.data.i18n.UiStrings
import com.example.data.model.LaunchMatchConfig
import com.example.data.model.PlaySource
import com.example.data.model.QUICK_CHAT_PRESETS
import com.example.game.carrom.BASELINE_MAX_X
import com.example.game.carrom.BASELINE_MIN_X
import com.example.game.carrom.BOARD_SIZE
import com.example.game.carrom.CarromBoardState
import com.example.game.carrom.CarromDiscType
import com.example.game.carrom.CarromPhysicsEngine
import com.example.game.carrom.CarromShotCommand
import com.example.game.carrom.INNER_MARGIN
import com.example.game.carrom.OPPONENT_BASELINE_Y
import com.example.game.carrom.PLAYER_BASELINE_Y
import com.example.game.carrom.POCKET_RADIUS
import com.example.game.carrom.STRIKER_RADIUS
import com.example.ui.AppUiState
import com.example.ui.components.GoldenActionButton
import com.example.ui.components.InMatchSettingsOverlay
import com.example.ui.components.LuxuryBackground
import com.example.ui.components.LuxuryCard
import com.example.ui.components.PowerGaugeBar
import com.example.ui.components.StarsRow
import com.example.ui.components.TableCameraToolbar
import com.example.ui.components.animateCameraRig
import com.example.ui.components.rememberTableCameraRig
import com.example.ui.theme.ArenaPanelDark
import com.example.ui.theme.ArenaPanelMid
import com.example.ui.theme.ArenaVoid
import com.example.ui.theme.CairoFont
import com.example.ui.theme.CarromFrameDark
import com.example.ui.theme.CarromFrameMid
import com.example.ui.theme.CarromWoodDark
import com.example.ui.theme.CarromWoodLight
import com.example.ui.theme.CarromWoodMid
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.IvoryText
import com.example.ui.theme.RajdhaniFont
import com.example.ui.theme.RubyDeep
import com.example.ui.theme.RubyRed
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun CarromGameScreen(
    config: LaunchMatchConfig,
    appState: AppUiState,
    strings: UiStrings,
    sound: SoundManager,
    onMatchFinished: (won: Boolean, playerScore: Int, oppScore: Int, pocketed: Int, queenPocketed: Boolean) -> Unit,
    onExit: () -> Unit,
    onNextStage: ((LaunchMatchConfig) -> Unit)? = null,
    onSubmitOnlineShot: ((shotPayload: String, winnerUid: String?) -> Unit)? = null,
    onDoubleWinAd: ((bonusCoins: Long, matchId: String, onRewarded: () -> Unit) -> Unit)? = null,
    onResultExit: (() -> Unit)? = null,
    onAudioChange: ((sfxEnabled: Boolean?, sfxVolume: Float?, musicEnabled: Boolean?, musicVolume: Float?, vibrationEnabled: Boolean?) -> Unit)? = null,
    onAimGuideChange: ((Boolean) -> Unit)? = null,
    onCameraSensitivityChange: ((Float) -> Unit)? = null
) {
    var paused by remember { mutableStateOf(false) }
    var showChat by remember { mutableStateOf(false) }
    var activeChatBubble by remember { mutableStateOf<String?>(null) }
    val isSpectatorInit = config.isSpectator || config.source == PlaySource.SPECTATOR
    var board by remember {
        val initial = CarromPhysicsEngine.createInitialBoard(
            mode = config.carromMode,
            trickShotStage = if (config.careerStage?.isTrickShot == true) config.careerStage.stageNumber else null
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
    var matchSessionId by remember { mutableStateOf("carrom_${System.currentTimeMillis()}") }
    var dragOrigin by remember { mutableStateOf<Offset?>(null) }
    var dragCurrent by remember { mutableStateOf<Offset?>(null) }
    var aimAngle by remember { mutableFloatStateOf((-PI / 2.0).toFloat()) }
    var aimPower by remember { mutableFloatStateOf(0f) }
    var isAiming by remember { mutableStateOf(false) }
    var pocketFlashCount by remember { mutableIntStateOf(0) }
    var queenEverPocketed by remember { mutableStateOf(false) }
    var playerPocketedTotal by remember { mutableIntStateOf(0) }
    var trailPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }

    val strikerItem = appState.equippedStriker
    val strikerLvl = appState.equippedStrikerLevel
    val tableItem = appState.equippedTable
    val trailColor = Color(appState.equippedTrail.primaryColorHex)
    val powerBoost = if (config.fairPlayNormalized) 1.0f else 1f + (strikerItem.power + (strikerLvl - 1) * 4 - 50) * 0.002f

    val isSpectator = config.isSpectator || config.source == PlaySource.SPECTATOR
    val isOnlineRoom = (config.source == PlaySource.ONLINE_ROOM || isSpectator) && config.roomId != null
    val activeRoom = appState.activeRoom
    var lastAppliedShotSeq by remember { mutableStateOf(0L) }
    var lastLocalSentSeq by remember { mutableStateOf(-1L) }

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
                val (next, events) = CarromPhysicsEngine.stepPhysics(board, dt)
                val activeDisc = next.discs.firstOrNull { !it.pocketed && it.speed > 40f }
                val pan = if (activeDisc != null) ((activeDisc.x / BOARD_SIZE) * 2f - 1f).coerceIn(-1f, 1f) else 0f
                val dist = (0.74f + (cameraRig.targetZoom - 0.75f) * 0.34f).coerceIn(0.6f, 1.25f)
                if (events.discCollisions > 0) sound.playCarromClack(events.maxImpact, pan = pan, distanceFactor = dist)
                if (events.wallBounces > 0) sound.playCushionBounce(events.maxImpact, pan = pan, distanceFactor = dist)
                if (events.pocketedThisStep.isNotEmpty()) {
                    val pDisc = events.pocketedThisStep.first()
                    val pocketPan = ((pDisc.x / BOARD_SIZE) * 2f - 1f).coerceIn(-1f, 1f)
                    sound.playPocketDrop(pan = pocketPan, distanceFactor = dist)
                    pocketFlashCount++
                    events.pocketedThisStep.forEach { d ->
                        if (d.type == CarromDiscType.QUEEN) queenEverPocketed = true
                        if (d.type != CarromDiscType.STRIKER && board.isPlayerTurn) playerPocketedTotal++
                    }
                }
                val s = next.discs.firstOrNull { it.type == CarromDiscType.STRIKER && !it.pocketed }
                if (s != null && s.speed > 140f) {
                    trailPoints = (trailPoints + Offset(s.x, s.y)).takeLast(16)
                } else if (!next.isMoving) {
                    trailPoints = emptyList()
                }
                board = next
            }
        }
    }

    // Record match result once game finishes
    LaunchedEffect(board.gameOver) {
        if (board.gameOver && !resultRecorded) {
            resultRecorded = true
            onMatchFinished(
                board.playerWon,
                board.playerScore,
                board.opponentScore,
                playerPocketedTotal,
                queenEverPocketed
            )
        }
    }

    // Clear quick-chat bubble automatically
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
        if (!payload.startsWith("CARROM|")) return@LaunchedEffect
        val parts = payload.split("|")
        if (parts.size < 6) return@LaunchedEffect
        val sx = parts[1].toFloatOrNull() ?: return@LaunchedEffect
        val sy = parts[2].toFloatOrNull() ?: return@LaunchedEffect
        val ang = parts[3].toFloatOrNull() ?: return@LaunchedEffect
        val pwr = parts[4].toFloatOrNull() ?: return@LaunchedEffect
        val boost = parts[5].toFloatOrNull() ?: 1f
        lastAppliedShotSeq = seq
        sound.playCueHit(pwr)
        board = CarromPhysicsEngine.applyShot(board, CarromShotCommand(sx, sy, ang, pwr), powerStatBoost = boost)
    }

    // AI Opponent Turn Execution (disabled in Practice and live Online Rooms)
    LaunchedEffect(board.isPlayerTurn, board.isMoving, board.gameOver, paused, isOnlineRoom) {
        if (paused || board.gameOver || board.isMoving || board.isPlayerTurn ||
            config.source == PlaySource.PRACTICE || isOnlineRoom
        ) {
            return@LaunchedEffect
        }
        delay(850L)
        if (!board.isPlayerTurn && !board.isMoving && !board.gameOver && !paused) {
            val aiShot = CarromPhysicsEngine.chooseAiShot(board, config.difficulty)
            sound.playCueHit(aiShot.power)
            board = CarromPhysicsEngine.applyShot(board, aiShot)
        }
    }

    LuxuryBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Match HUD matching reference!
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                PlayerHudChip(
                    name = appState.player.username,
                    level = appState.player.level,
                    score = board.playerScore,
                    coinsCount = board.playerWhiteCount,
                    isActive = board.isPlayerTurn,
                    accent = GoldPrimary,
                    modifier = Modifier.weight(1f)
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 6.dp)) {
                    Text(
                        text = if (config.careerStage != null) "#${config.careerStage.stageNumber}" else config.carromMode.labelEn.uppercase(),
                        color = GoldBright,
                        fontFamily = RajdhaniFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(
                            onClick = { showChat = !showChat },
                            modifier = Modifier.background(ArenaPanelMid, CircleShape).border(1.dp, GoldPrimary, CircleShape).testTag("carrom_chat_button")
                        ) {
                            Icon(Icons.Default.ChatBubble, contentDescription = "Chat", tint = GoldBright, modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = { paused = true },
                            modifier = Modifier.background(ArenaPanelMid, CircleShape).border(1.dp, GoldPrimary, CircleShape).testTag("carrom_pause_button")
                        ) {
                            Icon(Icons.Default.Pause, contentDescription = "Pause", tint = IvoryText, modifier = Modifier.size(20.dp))
                        }
                    }
                }

                PlayerHudChip(
                    name = if (config.source == PlaySource.PRACTICE) "Solo" else config.opponentName,
                    level = config.opponentLevel,
                    score = board.opponentScore,
                    coinsCount = board.opponentBlackCount,
                    isActive = !board.isPlayerTurn,
                    accent = RubyRed,
                    modifier = Modifier.weight(1f)
                )
            }

            // Status / Turn indicator banner
            val statusText = when {
                board.foulMessage == "SCRATCH" -> strings.scratchFoul
                board.queenOwner == -1 -> strings.queenPocketed
                !board.isPlayerTurn && config.source != PlaySource.PRACTICE -> strings.opponentTurn
                else -> strings.yourTurn
            }
            Text(
                text = statusText,
                color = if (board.foulMessage != null) RubyRed else if (board.isPlayerTurn) GoldBright else IvoryText,
                fontFamily = CairoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                modifier = Modifier.padding(vertical = 3.dp)
            )

            // Active quick chat bubble
            AnimatedVisibility(visible = activeChatBubble != null) {
                Box(
                    modifier = Modifier
                        .padding(bottom = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(GoldBright)
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Text(activeChatBubble.orEmpty(), color = ArenaVoid, fontFamily = CairoFont, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            // Playable Board Row with Side Power Gauge Bar!
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                PowerGaugeBar(
                    power = aimPower,
                    modifier = Modifier
                        .fillMaxHeight(0.62f)
                        .padding(end = 8.dp)
                )

                // Realistic 3D-shaded Carrom Board with free 360° camera & smart touch control
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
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
                            board.gameOver,
                            paused,
                            isSpectator,
                            cameraRig.cameraModeActive,
                            cameraRig.isLocked,
                            appState.player.cameraSensitivity
                        ) {
                            awaitEachGesture {
                                val firstDown = awaitFirstDown(requireUnconsumed = false)
                                val orbitThisGesture = cameraRig.cameraModeActive || isSpectator || !board.isPlayerTurn || board.isMoving || paused
                                var activeAiming = false
                                val origin = firstDown.position
                                var prevPos = firstDown.position

                                if (!orbitThisGesture && board.isPlayerTurn && !board.isMoving && !board.gameOver && !paused && board.strikerValidPos) {
                                    dragOrigin = origin
                                    dragCurrent = origin
                                    isAiming = true
                                    activeAiming = true
                                }

                                do {
                                    val event = awaitPointerEvent()
                                    val pressed = event.changes.filter { it.pressed }
                                    if (pressed.size >= 2) {
                                        // 2-finger pinch zoom never alters shot direction
                                        if (activeAiming) {
                                            activeAiming = false
                                            isAiming = false
                                            aimPower = 0f
                                            dragOrigin = null
                                            dragCurrent = null
                                        }
                                        val zoomDelta = event.calculateZoom()
                                        if (zoomDelta != 1f) {
                                            cameraRig.zoomBy(zoomDelta)
                                        }
                                        event.changes.forEach { it.consume() }
                                    } else if (pressed.size == 1) {
                                        val change = pressed.first()
                                        val pos = change.position
                                        val delta = pos - prevPos
                                        prevPos = pos
                                        if (orbitThisGesture) {
                                            cameraRig.orbitBy(delta.x, delta.y, appState.player.cameraSensitivity)
                                            change.consume()
                                        } else if (activeAiming) {
                                            change.consume()
                                            dragCurrent = pos
                                            val pull = origin - pos
                                            val len = hypot(pull.x, pull.y)
                                            if (len > 6f) {
                                                // Compensate pull vector visually by current camera yaw so shot stays intuitive without altering physics
                                                val rad = (-cam.yaw * PI / 180.0).toFloat()
                                                val worldDx = pull.x * cos(rad) - pull.y * sin(rad)
                                                val worldDy = pull.x * sin(rad) + pull.y * cos(rad)
                                                aimAngle = atan2(worldDy, worldDx)
                                                aimPower = (len / (size.width * 0.25f)).coerceIn(0.08f, 1f)
                                            }
                                        }
                                    }
                                } while (event.changes.any { it.pressed })

                                if (activeAiming && !isSpectator && aimPower >= 0.10f && board.isPlayerTurn && !board.isMoving && board.strikerValidPos) {
                                    val striker = board.discs.first { it.type == CarromDiscType.STRIKER }
                                    val pan = ((striker.x / BOARD_SIZE) * 2f - 1f).coerceIn(-1f, 1f)
                                    sound.playCueHit(aimPower, pan = pan, distanceFactor = distanceFactor)
                                    board = CarromPhysicsEngine.applyShot(
                                        board,
                                        CarromShotCommand(striker.x, striker.y, aimAngle, aimPower),
                                        powerStatBoost = powerBoost
                                    )
                                    if (isOnlineRoom && !isSpectator && activeRoom != null) {
                                        lastLocalSentSeq = activeRoom.shotSeq + 1L
                                        lastAppliedShotSeq = lastLocalSentSeq
                                        onSubmitOnlineShot?.invoke(
                                            "CARROM|${striker.x}|${striker.y}|$aimAngle|$aimPower|$powerBoost",
                                            null
                                        )
                                    }
                                }
                                isAiming = false
                                aimPower = 0f
                                dragOrigin = null
                                dragCurrent = null
                            }
                        }
                        .testTag("carrom_board_canvas")
                ) {
                    val woodTint = if (tableItem.id == "table_classic") CarromWoodMid else Color(tableItem.secondaryColorHex)
                    val frameTint = if (tableItem.id == "table_classic") CarromFrameDark else Color(tableItem.accentColorHex)

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val s = size.minDimension / BOARD_SIZE
                        val ox = (size.width - BOARD_SIZE * s) / 2f
                        val oy = (size.height - BOARD_SIZE * s) / 2f

                        fun tx(x: Float) = ox + x * s
                        fun ty(y: Float) = oy + y * s

                        // Outer wooden shadow & beveled mahogany/teak frame
                        drawRoundRect(
                            color = Color.Black.copy(alpha = 0.65f),
                            topLeft = Offset(ox + 4f, oy + 10f),
                            size = Size(BOARD_SIZE * s, BOARD_SIZE * s),
                            cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx())
                        )
                        drawRoundRect(
                            brush = Brush.linearGradient(listOf(CarromFrameMid, frameTint, Color(0xFF281206))),
                            topLeft = Offset(ox, oy),
                            size = Size(BOARD_SIZE * s, BOARD_SIZE * s),
                            cornerRadius = CornerRadius(22.dp.toPx(), 22.dp.toPx())
                        )
                        // Gold corner brackets
                        drawRoundRect(
                            color = GoldPrimary.copy(alpha = 0.7f),
                            topLeft = Offset(ox + 3f, oy + 3f),
                            size = Size(BOARD_SIZE * s - 6f, BOARD_SIZE * s - 6f),
                            cornerRadius = CornerRadius(21.dp.toPx(), 21.dp.toPx()),
                            style = Stroke(width = 2.5.dp.toPx())
                        )

                        // Playing surface (glossy powder-finished teak wood reacting to camera lighting angle)
                        val lightShiftX = sin(cam.yaw * PI / 180.0).toFloat() * 0.14f
                        val lightShiftY = (cam.pitch / 52f) * 0.10f
                        val m = INNER_MARGIN * s
                        val innerSz = (BOARD_SIZE - INNER_MARGIN * 2) * s
                        drawRoundRect(
                            brush = Brush.radialGradient(
                                colors = listOf(CarromWoodLight, woodTint, CarromWoodDark),
                                center = Offset(tx(BOARD_SIZE * (0.45f + lightShiftX)), ty(BOARD_SIZE * (0.42f - lightShiftY))),
                                radius = innerSz * 0.78f
                            ),
                            topLeft = Offset(ox + m, oy + m),
                            size = Size(innerSz, innerSz),
                            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                        )

                        // Subtle wood grain lines (scaled by graphics quality)
                        val grainLines = when (graphicsLvl) {
                            0 -> 0
                            1 -> 10
                            2 -> 18
                            else -> 26
                        }
                        if (grainLines > 0) {
                            for (g in 1..grainLines) {
                                val gy = oy + m + (innerSz * g / (grainLines + 1f))
                                drawLine(
                                    color = Color(0xFF6B3C14).copy(alpha = 0.08f),
                                    start = Offset(ox + m + 4f, gy),
                                    end = Offset(ox + m + innerSz - 4f, gy),
                                    strokeWidth = 1.5f
                                )
                            }
                        }

                        // Ornate center Carrom compass rose
                        val cx = tx(BOARD_SIZE / 2f)
                        val cy = ty(BOARD_SIZE / 2f)
                        drawCircle(Color(0xFF3E210C), 118f * s, Offset(cx, cy), style = Stroke(3.5f * s))
                        drawCircle(RubyRed.copy(alpha = 0.85f), 108f * s, Offset(cx, cy), style = Stroke(2f * s))
                        for (i in 0 until 8) {
                            val a = (i * PI / 4.0).toFloat()
                            val p = Path().apply {
                                moveTo(cx, cy)
                                lineTo(cx + cos(a - 0.16f) * 42f * s, cy + sin(a - 0.16f) * 42f * s)
                                lineTo(cx + cos(a) * 102f * s, cy + sin(a) * 102f * s)
                                lineTo(cx + cos(a + 0.16f) * 42f * s, cy + sin(a + 0.16f) * 42f * s)
                                close()
                            }
                            drawPath(p, if (i % 2 == 0) Color(0xFF3A1D0A).copy(alpha = 0.72f) else RubyDeep.copy(alpha = 0.78f))
                        }
                        drawCircle(RubyRed, 27f * s, Offset(cx, cy), style = Stroke(2.5f * s))

                        // 4 Baselines with red end-circles
                        val blMin = BASELINE_MIN_X * s
                        val blMax = BASELINE_MAX_X * s
                        val bOffsets = listOf(PLAYER_BASELINE_Y, OPPONENT_BASELINE_Y)
                        bOffsets.forEach { by ->
                            val y = ty(by)
                            drawLine(Color(0xFF3A1D0A), Offset(ox + blMin, y - 22f * s), Offset(ox + blMax, y - 22f * s), 2.5f * s)
                            drawLine(Color(0xFF3A1D0A), Offset(ox + blMin, y + 22f * s), Offset(ox + blMax, y + 22f * s), 2.5f * s)
                            drawCircle(RubyRed, 22f * s, Offset(ox + blMin, y))
                            drawCircle(Color(0xFF3A1D0A), 22f * s, Offset(ox + blMin, y), style = Stroke(2.5f * s))
                            drawCircle(RubyRed, 22f * s, Offset(ox + blMax, y))
                            drawCircle(Color(0xFF3A1D0A), 22f * s, Offset(ox + blMax, y), style = Stroke(2.5f * s))
                        }
                        // Diagonal arrow lines toward pockets
                        val arrows = listOf(
                            Triple(260f, 260f, 130f),
                            Triple(740f, 260f, 870f),
                            Triple(260f, 740f, 130f),
                            Triple(740f, 740f, 870f)
                        )
                        arrows.forEachIndexed { idx, (ax, ay, targetX) ->
                            val targetY = if (idx < 2) 130f else 870f
                            drawLine(Color(0xFF3A1D0A).copy(alpha = 0.7f), Offset(tx(ax), ty(ay)), Offset(tx(targetX), ty(targetY)), 2.5f * s)
                        }

                        // 4 Recessed Corner Pockets with brass rings
                        CarromPhysicsEngine.pockets.forEach { (px, py) ->
                            drawCircle(GoldDeep.copy(alpha = 0.9f), (POCKET_RADIUS + 5f) * s, Offset(tx(px), ty(py)))
                            drawCircle(
                                Brush.radialGradient(
                                    listOf(Color.Black, Color(0xFF1A1008)),
                                    Offset(tx(px), ty(py)),
                                    POCKET_RADIUS * s
                                ),
                                POCKET_RADIUS * s,
                                Offset(tx(px), ty(py))
                            )
                        }

                        // Shot trail sparkles
                        trailPoints.forEachIndexed { idx, pt ->
                            val alpha = (idx + 1f) / trailPoints.size * 0.55f
                            drawCircle(trailColor.copy(alpha = alpha), (6f + idx * 0.8f) * s, Offset(tx(pt.x), ty(pt.y)))
                        }

                        // Aim prediction line + ghost striker
                        if (isAiming && aimPower > 0.05f && appState.player.aimGuideEnabled && board.isPlayerTurn) {
                            val striker = board.discs.firstOrNull { it.type == CarromDiscType.STRIKER && !it.pocketed }
                            if (striker != null) {
                                val pred = CarromPhysicsEngine.predictAim(board, aimAngle)
                                val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                                drawLine(
                                    Color.White.copy(alpha = 0.92f),
                                    Offset(tx(striker.x), ty(striker.y)),
                                    Offset(tx(pred.strikerPathEndX), ty(pred.strikerPathEndY)),
                                    strokeWidth = 3.dp.toPx(),
                                    pathEffect = dash,
                                    cap = StrokeCap.Round
                                )
                                drawCircle(
                                    Color.White.copy(alpha = 0.65f),
                                    STRIKER_RADIUS * s * 0.95f,
                                    Offset(tx(pred.strikerPathEndX), ty(pred.strikerPathEndY)),
                                    style = Stroke(2.dp.toPx())
                                )
                                if (pred.targetDiscId != null) {
                                    val len = 110f + strikerItem.aim * 0.8f
                                    drawLine(
                                        GoldBright,
                                        Offset(tx(pred.strikerPathEndX), ty(pred.strikerPathEndY)),
                                        Offset(tx(pred.strikerPathEndX + pred.targetDirX * len), ty(pred.strikerPathEndY + pred.targetDirY * len)),
                                        strokeWidth = 2.8.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                }
                                // Pull-back power ring around striker
                                drawCircle(
                                    GoldBright.copy(alpha = 0.7f),
                                    (STRIKER_RADIUS + 14f + aimPower * 52f) * s,
                                    Offset(tx(striker.x), ty(striker.y)),
                                    style = Stroke(3.dp.toPx())
                                )
                            }
                        }

                        // Discs & Jeweled Striker with 3D cast shadows and specular shine
                        board.discs.forEach { d ->
                            if (d.pocketed) return@forEach
                            val dx = tx(d.x)
                            val dy = ty(d.y)
                            val r = d.radius * s

                            // Soft cast shadow
                            drawCircle(Color.Black.copy(alpha = 0.42f), r * 1.03f, Offset(dx + 3f * s, dy + 6f * s))

                            when (d.type) {
                                CarromDiscType.WHITE -> {
                                    drawCircle(
                                        Brush.radialGradient(listOf(Color(0xFFFFFDF7), Color(0xFFE3D5BC), Color(0xFFB5A184)), Offset(dx - r * 0.3f, dy - r * 0.3f), r * 1.4f),
                                        r,
                                        Offset(dx, dy)
                                    )
                                    drawCircle(Color(0xFF8C7355), r * 0.68f, Offset(dx, dy), style = Stroke(2f * s))
                                    drawCircle(Color(0xFF8C7355), r * 0.35f, Offset(dx, dy), style = Stroke(1.5f * s))
                                }
                                CarromDiscType.BLACK -> {
                                    drawCircle(
                                        Brush.radialGradient(listOf(Color(0xFF555966), Color(0xFF20222A), Color(0xFF0A0B0F)), Offset(dx - r * 0.3f, dy - r * 0.3f), r * 1.4f),
                                        r,
                                        Offset(dx, dy)
                                    )
                                    drawCircle(Color(0xFF7B8194), r * 0.68f, Offset(dx, dy), style = Stroke(1.8f * s))
                                    drawCircle(Color(0xFF7B8194), r * 0.35f, Offset(dx, dy), style = Stroke(1.4f * s))
                                }
                                CarromDiscType.QUEEN -> {
                                    drawCircle(
                                        Brush.radialGradient(listOf(Color(0xFFFF6B84), RubyRed, RubyDeep), Offset(dx - r * 0.3f, dy - r * 0.3f), r * 1.4f),
                                        r,
                                        Offset(dx, dy)
                                    )
                                    drawCircle(GoldBright, r * 0.68f, Offset(dx, dy), style = Stroke(2.2f * s))
                                    drawCircle(GoldBright, r * 0.25f, Offset(dx, dy))
                                }
                                CarromDiscType.STRIKER -> {
                                    val pColor = if (!board.strikerValidPos) RubyRed else Color(strikerItem.primaryColorHex)
                                    val sColor = Color(strikerItem.secondaryColorHex)
                                    val aColor = Color(strikerItem.accentColorHex)
                                    drawCircle(
                                        Brush.radialGradient(listOf(pColor, sColor), Offset(dx - r * 0.25f, dy - r * 0.25f), r * 1.3f),
                                        r,
                                        Offset(dx, dy)
                                    )
                                    drawCircle(aColor, r * 0.88f, Offset(dx, dy), style = Stroke(2.8f * s))
                                    for (i in 0 until 8) {
                                        val ang = (i * PI / 4.0).toFloat()
                                        drawLine(
                                            aColor,
                                            Offset(dx, dy),
                                            Offset(dx + cos(ang) * r * 0.52f, dy + sin(ang) * r * 0.52f),
                                            strokeWidth = 2f * s
                                        )
                                    }
                                    drawCircle(GoldBright, r * 0.2f, Offset(dx, dy))
                                }
                            }
                            // Camera-reactive glossy PBR specular highlight
                            if (graphicsLvl >= 1) {
                                val specShift = sin(cam.yaw * PI / 180.0).toFloat() * r * 0.16f
                                drawCircle(
                                    Color.White.copy(alpha = if (graphicsLvl >= 3) 0.42f else 0.30f),
                                    r * 0.24f,
                                    Offset(dx - r * 0.30f + specShift, dy - r * 0.32f)
                                )
                            }
                        }
                    }
                }
            }

            // Bottom 360° Camera Toolbar + Striker Baseline Slider
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(top = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TableCameraToolbar(
                    rig = cameraRig,
                    isRtl = strings.isRtl,
                    onCameraAction = { sound.playCameraWhoosh() },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = if (cameraRig.cameraModeActive) {
                        if (strings.isRtl) "وضع الكاميرا: اسحب للتدوير • قرّب بإصبعين" else "Camera Mode: Drag to orbit • Pinch to zoom"
                    } else if (board.isPlayerTurn && !board.isMoving) {
                        strings.slideBaseline + " • " + strings.pullToShoot
                    } else "",
                    color = IvoryText.copy(alpha = 0.82f),
                    fontFamily = CairoFont,
                    fontSize = 11.sp
                )
                val sliderEnabled = board.isPlayerTurn && !board.isMoving && !board.gameOver
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth(0.86f)
                        .height(48.dp)
                        .pointerInput(sliderEnabled) {
                            if (!sliderEnabled) return@pointerInput
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                down.consume()
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val t0 = (down.position.x / w).coerceIn(0f, 1f)
                                sound.playSliderTick((t0 * 2f - 1f).coerceIn(-1f, 1f))
                                board = CarromPhysicsEngine.placeStrikerOnBaseline(board, t0)
                                do {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.pressed }
                                    if (change != null) {
                                        change.consume()
                                        val t = (change.position.x / w).coerceIn(0f, 1f)
                                        sound.playSliderTick((t * 2f - 1f).coerceIn(-1f, 1f))
                                        board = CarromPhysicsEngine.placeStrikerOnBaseline(board, t)
                                    }
                                } while (event.changes.any { it.pressed })
                            }
                        }
                        .testTag("carrom_baseline_slider"),
                    contentAlignment = Alignment.CenterStart
                ) {
                    val knobSize = 36.dp
                    val travel = (maxWidth - knobSize).coerceAtLeast(1.dp)
                    val clampedT = board.strikerBaselineT.coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                            .align(Alignment.Center)
                            .clip(RoundedCornerShape(13.dp))
                            .background(ArenaPanelDark.copy(alpha = 0.92f))
                            .border(1.5.dp, GoldPrimary, RoundedCornerShape(13.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(clampedT.coerceAtLeast(0.02f))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(GoldDeep.copy(alpha = 0.55f), GoldPrimary.copy(alpha = 0.85f))
                                    )
                                )
                        )
                    }
                    Box(
                        modifier = Modifier
                            .offset(x = travel * clampedT)
                            .size(knobSize)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    if (board.strikerValidPos) listOf(GoldBright, GoldPrimary, GoldDeep)
                                    else listOf(Color(0xFFFF8A80), RubyRed, RubyDeep)
                                )
                            )
                            .border(2.dp, IvoryText, CircleShape)
                    )
                }
            }
        }

        // Quick-Chat Safe Preset Picker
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
                        Text(
                            text = if (strings.isRtl) "رسائل سريعة" else "Quick Chat",
                            color = GoldBright,
                            fontFamily = CairoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        QUICK_CHAT_PRESETS.forEach { preset ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ArenaPanelMid)
                                    .clickable {
                                        activeChatBubble = "${preset.emoji} ${if (strings.isRtl) preset.ar else preset.en}"
                                        showChat = false
                                        sound.playButtonClick()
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

        // In-Match Settings & Pause Overlay (preserves turn, board, scores, and camera)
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
                    board = CarromPhysicsEngine.createInitialBoard(config.carromMode)
                    resultRecorded = false
                    paused = false
                },
                onExit = onExit
            )
        }

        // Victory / Defeat Celebration Overlay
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
                    val nextStage = GameCatalog.carromCareerStages.firstOrNull { it.stageNumber == stage.stageNumber + 1 } ?: return@MatchResultOverlay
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
                    board = CarromPhysicsEngine.createInitialBoard(config.carromMode)
                    resultRecorded = false
                    doubleWinClaimed = false
                    matchSessionId = "carrom_${System.currentTimeMillis()}"
                    playerPocketedTotal = 0
                    queenEverPocketed = false
                },
                onExit = onResultExit ?: onExit
            )
        }
    }
}

@Composable
internal fun PlayerHudChip(
    name: String,
    level: Int,
    score: Int,
    coinsCount: Int,
    isActive: Boolean,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (isActive) ArenaPanelMid else ArenaVoid.copy(alpha = 0.8f))
            .border(if (isActive) 2.dp else 1.dp, if (isActive) accent else Color(0xFF39416B), RoundedCornerShape(14.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(name, color = IvoryText, fontFamily = CairoFont, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
            Text("Lv.$level • ●$coinsCount", color = GoldBright, fontFamily = RajdhaniFont, fontSize = 11.sp)
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.25f))
                .border(1.dp, accent, RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Text("$score", color = GoldBright, fontFamily = RajdhaniFont, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}

@Composable
internal fun MatchPauseOverlay(
    strings: UiStrings,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onExit: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f)),
        contentAlignment = Alignment.Center
    ) {
        LuxuryCard(modifier = Modifier.fillMaxWidth(0.78f)) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(strings.pause, color = GoldBright, fontFamily = CairoFont, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                GoldenActionButton(strings.resume, onClick = onResume, isGreen = true, modifier = Modifier.fillMaxWidth(), testTag = "pause_resume")
                GoldenActionButton(strings.restart, leadingIcon = Icons.Default.Refresh, onClick = onRestart, modifier = Modifier.fillMaxWidth(), testTag = "pause_restart")
                GoldenActionButton(strings.exit, onClick = onExit, modifier = Modifier.fillMaxWidth(), testTag = "pause_exit")
            }
        }
    }
}

@Composable
internal fun MatchResultOverlay(
    won: Boolean,
    playerScore: Int,
    oppScore: Int,
    rewardCoins: Long,
    strings: UiStrings,
    hasNextStage: Boolean = false,
    onNextStage: (() -> Unit)? = null,
    doubleWinClaimed: Boolean = false,
    onDoubleWinAd: (() -> Unit)? = null,
    onRematch: () -> Unit,
    onExit: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f)),
        contentAlignment = Alignment.Center
    ) {
        LuxuryCard(
            modifier = Modifier.fillMaxWidth(0.84f),
            borderColors = if (won) listOf(GoldBright, GoldPrimary, GoldDeep) else listOf(RubyRed, RubyDeep)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = if (won) GoldBright else RubyRed,
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = if (won) strings.victory else strings.defeat,
                    color = if (won) GoldBright else RubyRed,
                    fontFamily = CairoFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 26.sp
                )
                if (won) StarsRow(stars = 3, starSize = 28.dp)
                Text(
                    text = "$playerScore  -  $oppScore",
                    color = IvoryText,
                    fontFamily = RajdhaniFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 28.sp
                )
                if (won && rewardCoins > 0L) {
                    Text(
                        text = "+$rewardCoins Coins",
                        color = EmeraldBright,
                        fontFamily = RajdhaniFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                }
                Text(
                    text = if (won) strings.youWon else strings.youLost,
                    color = IvoryText.copy(alpha = 0.85f),
                    fontFamily = CairoFont,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                if (won && rewardCoins > 0L && onDoubleWinAd != null && !doubleWinClaimed) {
                    GoldenActionButton(
                        text = if (strings.isRtl) "مضاعفة الجائزة (+$rewardCoins) • إعلان" else "2x Reward (+$rewardCoins) • Ad",
                        onClick = onDoubleWinAd,
                        isGreen = true,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "result_double_win_ad"
                    )
                } else if (won && doubleWinClaimed) {
                    Text(
                        text = if (strings.isRtl) "✓ تمت مضاعفة الجائزة" else "✓ Reward Doubled",
                        color = EmeraldBright,
                        fontFamily = CairoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
                if (hasNextStage && onNextStage != null) {
                    GoldenActionButton(strings.nextStage, onClick = onNextStage, isGreen = true, modifier = Modifier.fillMaxWidth(), testTag = "result_next_stage")
                }
                GoldenActionButton(strings.playAgain, onClick = onRematch, modifier = Modifier.fillMaxWidth(), testTag = "result_rematch")
                GoldenActionButton(strings.exit, onClick = onExit, modifier = Modifier.fillMaxWidth(), testTag = "result_exit")
            }
        }
    }
}
