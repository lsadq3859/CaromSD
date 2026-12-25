package com.example.ui.screens.carrompool

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.SoundManager
import com.example.data.i18n.UiStrings
import com.example.data.model.AiDifficulty
import com.example.data.model.QUICK_CHAT_PRESETS
import com.example.game.carrompool.CP_BOARD_SIZE
import com.example.game.carrompool.CP_TURN_TIMER_SECONDS
import com.example.game.carrompool.CarromPoolEngine
import com.example.game.carrompool.CarromPoolTheme
import com.example.game.carrompool.CarromPoolThemes
import com.example.game.carrompool.CpDiscType
import com.example.game.carrompool.CpShotCommand
import com.example.game.carrompool.CpThemeId
import com.example.game.carrompool.CpVisualParticle
import com.example.ui.components.GoldenActionButton
import com.example.ui.components.LuxuryCard
import com.example.ui.theme.ArenaVoid
import com.example.ui.theme.CairoFont
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.IvoryText
import com.example.ui.theme.RajdhaniFont
import com.example.ui.theme.RubyRed
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Standalone CARROM POOL – DISC GAME screen (Local Sandbox Mode).
 * Faithfully inspired by the 5 attached reference images without copying any copyrighted
 * logos or proprietary artwork, and completely isolated from Classic Carrom, Pakistani/Iranian/
 * Kurdish variants, Ceramic Table, Billiards, Online Rooms, Tournaments, and Wallet Economy.
 *
 * NOTE: Rendered with layered Jetpack Compose 2D Canvas graphics (NOT a true OpenGL/Filament 3D mesh).
 */
@Composable
fun CarromPoolScreen(
    playerName: String,
    playerLevel: Int,
    initialThemeId: CpThemeId = CpThemeId.PURPLE,
    initialDifficulty: AiDifficulty = AiDifficulty.MEDIUM,
    strings: UiStrings,
    sound: SoundManager,
    onExit: () -> Unit
) {
    var themeId by remember { mutableStateOf(initialThemeId) }
    val theme = CarromPoolThemes.byId(themeId)
    var difficulty by remember { mutableStateOf(initialDifficulty) }
    var state by remember { mutableStateOf(CarromPoolEngine.createInitialState(difficulty, theme.id.potLabel)) }
    var aimGuideEnabled by remember { mutableStateOf(true) }
    var showMenu by remember { mutableStateOf(false) }
    var showChat by remember { mutableStateOf(false) }
    var activeChatBubble by remember { mutableStateOf<String?>(null) }
    var turnTimerSec by remember { mutableIntStateOf(CP_TURN_TIMER_SECONDS) }

    var isAiming by remember { mutableStateOf(false) }
    var aimAngle by remember { mutableFloatStateOf((-PI / 2.0).toFloat()) }
    var aimPower by remember { mutableFloatStateOf(0f) }
    var trailPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var particles by remember { mutableStateOf<List<CpVisualParticle>>(emptyList()) }
    var lastTickBucket by remember { mutableIntStateOf(10) }

    val opponentName = remember(themeId) {
        when (themeId) {
            CpThemeId.PURPLE -> if (strings.isRtl) "كريم" else "Karim"
            CpThemeId.RED -> if (strings.isRtl) "ليلى" else "Layla"
            CpThemeId.BLUE -> if (strings.isRtl) "طارق" else "Tariq"
            CpThemeId.EMERALD -> if (strings.isRtl) "رامي" else "Rami"
            CpThemeId.GOLD -> if (strings.isRtl) "البطل" else "Champion"
        }
    }

    BackHandler {
        when {
            showChat -> showChat = false
            showMenu -> showMenu = false
            else -> showMenu = true
        }
    }

    // 60fps isolated physics loop + spatial stereo audio + pocket particle bursts
    LaunchedEffect(state.isMoving, showMenu) {
        if (!state.isMoving || showMenu) return@LaunchedEffect
        var lastNanos = 0L
        while (state.isMoving && !showMenu) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.032f)
                lastNanos = nanos
                val (next, events) = CarromPoolEngine.stepPhysics(state, dt)

                val mover = next.discs.firstOrNull { !it.pocketed && it.speed > 45f }
                val pan = if (mover != null) ((mover.x / CP_BOARD_SIZE) * 2f - 1f).coerceIn(-1f, 1f) else 0f
                if (events.discCollisions > 0) sound.playCarromClack(events.maxImpact, pan = pan)
                if (events.wallBounces > 0) sound.playCushionBounce(events.maxImpact, pan = pan)
                if (events.pocketedThisStep.isNotEmpty()) {
                    val first = events.pocketedThisStep.first()
                    val pPan = ((first.x / CP_BOARD_SIZE) * 2f - 1f).coerceIn(-1f, 1f)
                    sound.playPocketDrop(pan = pPan)
                    val burst = events.pocketedThisStep.flatMap { disc ->
                        val cHex = when (disc.type) {
                            CpDiscType.QUEEN -> 0xFFFF4D5AL
                            CpDiscType.WHITE -> 0xFFFFF8E1L
                            CpDiscType.BLACK -> 0xFFFFD54FL
                            CpDiscType.STRIKER -> 0xFFFF5252L
                        }
                        List(14) { i ->
                            val a = (i * 2.0 * PI / 14.0 + Random.nextDouble() * 0.25).toFloat()
                            val sp = 90f + Random.nextFloat() * 190f
                            CpVisualParticle(disc.x, disc.y, cos(a) * sp, sin(a) * sp, cHex, life = 1f, radius = 5f + Random.nextFloat() * 5f)
                        }
                    }
                    particles = (particles + burst).takeLast(70)
                }

                // Update striker borax trail
                val s = next.discs.firstOrNull { it.type == CpDiscType.STRIKER && !it.pocketed }
                trailPoints = if (s != null && s.speed > 130f) {
                    (trailPoints + Offset(s.x, s.y)).takeLast(16)
                } else if (!next.isMoving) {
                    emptyList()
                } else trailPoints

                // Decay burst particles
                if (particles.isNotEmpty()) {
                    particles = particles.mapNotNull { p ->
                        val nl = p.life - dt * 1.9f
                        if (nl <= 0f) null else p.copy(x = p.x + p.vx * dt, y = p.y + p.vy * dt, life = nl)
                    }
                }
                state = next
            }
        }
    }

    // Finish decaying residual pocket sparkles even after board settles
    LaunchedEffect(particles.isNotEmpty(), state.isMoving) {
        if (state.isMoving || particles.isEmpty()) return@LaunchedEffect
        var last = 0L
        while (particles.isNotEmpty() && !state.isMoving) {
            withFrameNanos { nanos ->
                if (last == 0L) {
                    last = nanos
                    return@withFrameNanos
                }
                val dt = ((nanos - last) / 1_000_000_000f).coerceIn(0.001f, 0.032f)
                last = nanos
                particles = particles.mapNotNull { p ->
                    val nl = p.life - dt * 2.1f
                    if (nl <= 0f) null else p.copy(x = p.x + p.vx * dt, y = p.y + p.vy * dt, life = nl)
                }
            }
        }
    }

    // Turn timer countdown (25s per turn, visual progress ring on active player)
    LaunchedEffect(state.turnCount, state.isPlayerTurn, state.isMoving, state.gameOver, showMenu) {
        if (state.gameOver || state.isMoving || showMenu) return@LaunchedEffect
        turnTimerSec = CP_TURN_TIMER_SECONDS
        while (turnTimerSec > 0 && !state.isMoving && !state.gameOver && !showMenu) {
            delay(1000L)
            turnTimerSec--
        }
        if (turnTimerSec == 0 && !state.isMoving && !state.gameOver && !showMenu) {
            state = CarromPoolEngine.expireTurnOnTimeout(state)
        }
    }

    // Local AI Opponent turn
    LaunchedEffect(state.isPlayerTurn, state.isMoving, state.gameOver, showMenu) {
        if (showMenu || state.gameOver || state.isMoving || state.isPlayerTurn) return@LaunchedEffect
        delay(950L)
        if (!state.isPlayerTurn && !state.isMoving && !state.gameOver && !showMenu) {
            val aiShot = CarromPoolEngine.chooseAiShot(state)
            sound.playCueHit(aiShot.power)
            state = CarromPoolEngine.applyShot(state, aiShot)
        }
    }

    // Victory / Defeat fanfare
    LaunchedEffect(state.gameOver) {
        if (state.gameOver) {
            if (state.playerWon) sound.playVictoryFanfare() else sound.playDefeatTone()
        }
    }

    LaunchedEffect(activeChatBubble) {
        if (activeChatBubble != null) {
            delay(2400L)
            activeChatBubble = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(theme.bgTop, theme.bgMid, theme.bgBottom))
            )
            .testTag("carrom_pool_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // ===== TOP MATCH HUD (matches all 4 reference images!) =====
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                CpPlayerHudBlock(
                    name = playerName.take(10),
                    level = playerLevel,
                    pocketedCount = state.playerPocketed,
                    isWhite = true,
                    isActiveTurn = state.isPlayerTurn && !state.gameOver,
                    timerFraction = if (state.isPlayerTurn) turnTimerSec / CP_TURN_TIMER_SECONDS.toFloat() else 0f,
                    alignLeft = true,
                    badgeColor = theme.hudBadgeAccent
                )

                // Center stacked golden coins pot
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    StackedGoldCoinsGraphic(modifier = Modifier.size(62.dp, 46.dp))
                    Text(
                        text = theme.id.potLabel,
                        color = Color.White,
                        fontFamily = RajdhaniFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 23.sp
                    )
                }

                CpPlayerHudBlock(
                    name = opponentName,
                    level = 23 + difficulty.ordinal * 4,
                    pocketedCount = state.opponentPocketed,
                    isWhite = false,
                    isActiveTurn = !state.isPlayerTurn && !state.gameOver,
                    timerFraction = if (!state.isPlayerTurn) turnTimerSec / CP_TURN_TIMER_SECONDS.toFloat() else 0f,
                    alignLeft = false,
                    badgeColor = theme.hudBadgeAccent
                )
            }

            // Brief subtle rule event badge (Queen cover / Scratch / Quick Chat)
            val statusText = when (state.foulCode) {
                "QUEEN_PENDING" -> if (strings.isRtl) "🔴 غطّ الملكة الحمراء بقرصك!" else "🔴 Cover the Red Queen!"
                "QUEEN_SECURED" -> if (strings.isRtl) "👑 تم تأمين الملكة (+50)" else "👑 Queen Secured (+50)"
                "QUEEN_RETURNED" -> if (strings.isRtl) "↩️ عادت الملكة للمركز" else "↩️ Queen Returned to Center"
                "SCRATCH" -> if (strings.isRtl) "⚠️ خطأ! سقوط المضرب" else "⚠️ Scratch Foul!"
                else -> activeChatBubble
            }
            Box(modifier = Modifier.height(24.dp), contentAlignment = Alignment.Center) {
                androidx.compose.animation.AnimatedVisibility(visible = statusText != null, enter = fadeIn(), exit = fadeOut()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.55f))
                            .border(1.dp, GoldBright.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = statusText.orEmpty(),
                            color = GoldBright,
                            fontFamily = CairoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // ===== SQUARE CARROM POOL BOARD =====
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
                    .aspectRatio(1f)
                    .pointerInput(state.isPlayerTurn, state.isMoving, state.gameOver, showMenu, state.strikerValidPos) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            if (showMenu || state.gameOver || state.isMoving || !state.isPlayerTurn || !state.strikerValidPos) return@awaitEachGesture
                            val origin = down.position
                            isAiming = true
                            aimPower = 0f
                            do {
                                val ev = awaitPointerEvent()
                                val c = ev.changes.firstOrNull { it.pressed }
                                if (c != null) {
                                    c.consume()
                                    val pull = origin - c.position
                                    val len = hypot(pull.x, pull.y)
                                    if (len > 10f) {
                                        aimAngle = atan2(pull.y, pull.x)
                                        aimPower = (len / (size.width * 0.34f)).coerceIn(0.08f, 1f)
                                    } else {
                                        aimPower = 0f
                                    }
                                }
                            } while (ev.changes.any { it.pressed })

                            if (aimPower >= 0.10f && state.isPlayerTurn && !state.isMoving && state.strikerValidPos) {
                                val striker = state.discs.first { it.type == CpDiscType.STRIKER }
                                val pan = ((striker.x / CP_BOARD_SIZE) * 2f - 1f).coerceIn(-1f, 1f)
                                sound.playCueHit(aimPower, pan = pan)
                                state = CarromPoolEngine.applyShot(
                                    state,
                                    CpShotCommand(striker.x, striker.y, aimAngle, aimPower)
                                )
                            }
                            isAiming = false
                            aimPower = 0f
                        }
                    }
                    .testTag("carrom_pool_board")
            ) {
                CarromPoolBoardCanvas(
                    state = state,
                    theme = theme,
                    isAiming = isAiming,
                    aimAngle = aimAngle,
                    aimPower = aimPower,
                    aimGuideEnabled = aimGuideEnabled,
                    trailPoints = trailPoints,
                    particles = particles,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // ===== RECESSED WOODEN STRIKER SLIDER BAR =====
            CpStrikerSliderBar(
                sliderT = state.strikerSliderT,
                theme = theme,
                enabled = state.isPlayerTurn && !state.isMoving && !state.gameOver,
                invalid = !state.strikerValidPos,
                onSlide = { t ->
                    if (state.isPlayerTurn && !state.isMoving && !state.gameOver) {
                        val bucket = (t * 10).toInt()
                        if (bucket != lastTickBucket) {
                            lastTickBucket = bucket
                            sound.playButtonClick()
                        }
                        state = CarromPoolEngine.placeStriker(state, t)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .padding(vertical = 8.dp)
            )

            // ===== BOTTOM GLOWING GOLD CHAT & MENU BUTTONS =====
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlowingGoldCircleButton(
                    icon = Icons.Default.ChatBubble,
                    contentDescription = "Quick Chat",
                    testTag = "carrom_pool_chat_btn",
                    onClick = { showChat = true; sound.playButtonClick() }
                )

                // Subtle local sandbox mode label
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "CARROM POOL",
                        color = Color.White.copy(alpha = 0.72f),
                        fontFamily = RajdhaniFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    Text(
                        text = if (strings.isRtl) "${theme.id.labelAr} • محلي" else "${theme.id.labelEn} • Local",
                        color = GoldBright.copy(alpha = 0.78f),
                        fontFamily = CairoFont,
                        fontSize = 10.sp
                    )
                }

                GlowingGoldCircleButton(
                    icon = Icons.Default.Menu,
                    contentDescription = "Menu",
                    testTag = "carrom_pool_menu_btn",
                    onClick = { showMenu = true; sound.playButtonClick() }
                )
            }
        }

        // Quick Chat Preset Overlay
        if (showChat) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.62f))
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
                                    .background(ArenaVoid.copy(alpha = 0.85f))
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

        // In-Match Menu + 5-Theme Switcher + Settings + Documented Rules
        if (showMenu && !state.gameOver) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.76f))
                    .clickable { showMenu = false },
                contentAlignment = Alignment.Center
            ) {
                LuxuryCard(
                    modifier = Modifier
                        .fillMaxWidth(0.90f)
                        .clickable(enabled = false) {}
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "CARROM POOL – DISC GAME",
                            color = GoldBright,
                            fontFamily = RajdhaniFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 19.sp
                        )
                        Text(
                            text = if (strings.isRtl) "اختر ثيم الطاولة (5 ألوان)" else "Select Board Theme (5 Themes)",
                            color = IvoryText,
                            fontFamily = CairoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CarromPoolThemes.all.forEach { t ->
                                val selected = t.id == themeId
                                Box(
                                    modifier = Modifier
                                        .size(width = 58.dp, height = 58.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Brush.verticalGradient(listOf(t.bgTop, t.bgMid)))
                                        .border(if (selected) 3.dp else 1.5.dp, if (selected) GoldBright else Color.White.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                        .clickable {
                                            themeId = t.id
                                            state = state.copy(potLabel = t.id.potLabel)
                                            sound.playButtonClick()
                                        }
                                        .testTag("cp_theme_${t.id.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (strings.isRtl) t.id.labelAr.split(" ").first() else t.id.name.take(4),
                                        color = Color.White,
                                        fontFamily = CairoFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        // Difficulty switch
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AiDifficulty.entries.forEach { diff ->
                                val active = difficulty == diff
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) GoldPrimary else ArenaVoid)
                                        .border(1.dp, GoldPrimary, RoundedCornerShape(10.dp))
                                        .clickable {
                                            difficulty = diff
                                            state = state.copy(difficulty = diff)
                                            sound.playButtonClick()
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (strings.isRtl) diff.labelAr else diff.labelEn,
                                        color = if (active) ArenaVoid else IvoryText,
                                        fontFamily = CairoFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (strings.isRtl) "خط إرشاد التصويب" else "Aim Prediction Guide",
                                color = IvoryText,
                                fontFamily = CairoFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                            Switch(
                                checked = aimGuideEnabled,
                                onCheckedChange = { aimGuideEnabled = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = GoldBright, checkedTrackColor = EmeraldBright)
                            )
                        }

                        Text(
                            text = if (strings.isRtl) {
                                "القواعد: 9 أبيض (أنت) • 9 أسود (الخصم) • 1 ملكة حمراء (+50 عند تغطيتها بقرصك). وضع محلي مستقل تماماً."
                            } else {
                                "Rules: 9 White (You) • 9 Black (AI) • 1 Red Queen (+50 on cover). Standalone local sandbox."
                            },
                            color = IvoryText.copy(alpha = 0.78f),
                            fontFamily = CairoFont,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center
                        )

                        GoldenActionButton(
                            text = strings.resume,
                            isGreen = true,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "cp_resume_btn",
                            onClick = { showMenu = false }
                        )
                        GoldenActionButton(
                            text = strings.restart,
                            leadingIcon = Icons.Default.Refresh,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "cp_restart_btn",
                            onClick = {
                                state = CarromPoolEngine.createInitialState(difficulty, theme.id.potLabel)
                                trailPoints = emptyList()
                                particles = emptyList()
                                showMenu = false
                            }
                        )
                        GoldenActionButton(
                            text = strings.exit,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "cp_exit_btn",
                            onClick = onExit
                        )
                    }
                }
            }
        }

        // Local Victory / Defeat Celebration Overlay
        if (state.gameOver) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center
            ) {
                LuxuryCard(
                    modifier = Modifier.fillMaxWidth(0.84f),
                    borderColors = if (state.playerWon) listOf(GoldBright, GoldPrimary) else listOf(RubyRed, Color(0xFF6B0000))
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = if (state.playerWon) GoldBright else RubyRed,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = if (state.playerWon) strings.victory else strings.defeat,
                            color = if (state.playerWon) GoldBright else RubyRed,
                            fontFamily = CairoFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 26.sp
                        )
                        Text(
                            text = "${state.playerPocketed}/9  -  ${state.opponentPocketed}/9",
                            color = IvoryText,
                            fontFamily = RajdhaniFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 26.sp
                        )
                        Text(
                            text = if (strings.isRtl) "نتيجة محلية تجريبية (لا تغيّر رصيد المحفظة)" else "Local Sandbox Result (wallet unchanged)",
                            color = GoldBright.copy(alpha = 0.85f),
                            fontFamily = CairoFont,
                            fontSize = 11.sp
                        )
                        GoldenActionButton(
                            text = strings.playAgain,
                            isGreen = true,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "cp_play_again_btn",
                            onClick = {
                                state = CarromPoolEngine.createInitialState(difficulty, theme.id.potLabel)
                                trailPoints = emptyList()
                                particles = emptyList()
                            }
                        )
                        GoldenActionButton(
                            text = strings.exit,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "cp_result_exit_btn",
                            onClick = onExit
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CpPlayerHudBlock(
    name: String,
    level: Int,
    pocketedCount: Int,
    isWhite: Boolean,
    isActiveTurn: Boolean,
    timerFraction: Float,
    alignLeft: Boolean,
    badgeColor: Color
) {
    Column(horizontalAlignment = if (alignLeft) Alignment.Start else Alignment.End) {
        Row(verticalAlignment = Alignment.Top) {
            if (!alignLeft) {
                Text(
                    text = name,
                    color = Color.White,
                    fontFamily = CairoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(end = 6.dp, top = 4.dp)
                )
            }
            Box(modifier = Modifier.size(62.dp)) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .align(Alignment.BottomCenter)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF455A64), Color(0xFF1C262B))))
                        .border(
                            width = if (isActiveTurn) 3.dp else 1.8.dp,
                            color = if (isActiveTurn) GoldBright else Color(0xFF9C7B47),
                            shape = RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = name,
                        tint = Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.size(34.dp)
                    )
                    if (isActiveTurn) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth(timerFraction.coerceIn(0f, 1f))
                                .height(4.dp)
                                .background(if (timerFraction < 0.25f) RubyRed else EmeraldBright)
                        )
                    }
                }
                // Gold 5-point Star Level Badge overlapping top corner (just like reference images!)
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .align(if (alignLeft) Alignment.TopStart else Alignment.TopEnd)
                        .offset(x = if (alignLeft) (-4).dp else 4.dp, y = (-4).dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val o = size.minDimension * 0.50f
                        val inn = o * 0.56f
                        val p = Path()
                        for (i in 0 until 10) {
                            val r = if (i % 2 == 0) o else inn
                            val a = -PI / 2.0 + i * (PI / 5.0)
                            val x = cx + (cos(a) * r).toFloat()
                            val y = cy + (sin(a) * r).toFloat()
                            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                        }
                        p.close()
                        drawPath(p, badgeColor)
                        drawPath(p, Color(0xFF7A4B00), style = Stroke(1.5f))
                    }
                    Text(
                        text = "$level",
                        color = Color(0xFF2E1A00),
                        fontFamily = RajdhaniFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.sp
                    )
                }
            }
            if (alignLeft) {
                Text(
                    text = name,
                    color = Color.White,
                    fontFamily = CairoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(start = 6.dp, top = 4.dp)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            if (alignLeft) {
                Text("$pocketedCount", color = Color.White, fontFamily = RajdhaniFont, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)
                MiniDiscIcon(isWhite = isWhite, modifier = Modifier.size(24.dp))
            } else {
                MiniDiscIcon(isWhite = isWhite, modifier = Modifier.size(24.dp))
                Text("$pocketedCount", color = Color.White, fontFamily = RajdhaniFont, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)
            }
        }
    }
}

@Composable
private fun MiniDiscIcon(isWhite: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val r = size.minDimension * 0.46f
        if (isWhite) drawWhiteDisc(size.width / 2f, size.height / 2f, r)
        else drawBlackDisc(size.width / 2f, size.height / 2f, r)
    }
}

@Composable
private fun StackedGoldCoinsGraphic(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val coinW = w * 0.44f
        val coinH = h * 0.22f
        val goldGrad = Brush.linearGradient(listOf(Color(0xFFFFF176), Color(0xFFFFC107), Color(0xFFE68900)))
        val rim = Color(0xFF9C5D00)
        // Left stack
        for (i in 0..2) {
            val y = h * 0.62f - i * h * 0.14f
            drawOval(rim, Offset(w * 0.08f, y + 3f), androidx.compose.ui.geometry.Size(coinW, coinH))
            drawOval(goldGrad, Offset(w * 0.08f, y), androidx.compose.ui.geometry.Size(coinW, coinH))
        }
        // Center taller stack
        for (i in 0..3) {
            val y = h * 0.56f - i * h * 0.14f
            drawOval(rim, Offset(w * 0.28f, y + 3f), androidx.compose.ui.geometry.Size(coinW, coinH))
            drawOval(goldGrad, Offset(w * 0.28f, y), androidx.compose.ui.geometry.Size(coinW, coinH))
        }
        // Tilted front coin with crown dot
        drawCircle(rim, h * 0.28f, Offset(w * 0.72f, h * 0.66f + 2f))
        drawCircle(goldGrad, h * 0.27f, Offset(w * 0.72f, h * 0.66f))
        drawCircle(Color(0xFFCB7D00), h * 0.20f, Offset(w * 0.72f, h * 0.66f), style = Stroke(2f))
    }
}

@Composable
private fun CpStrikerSliderBar(
    sliderT: Float,
    theme: CarromPoolTheme,
    enabled: Boolean,
    invalid: Boolean,
    onSlide: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .height(50.dp)
            .testTag("carrom_pool_slider"),
        contentAlignment = Alignment.CenterStart
    ) {
        val trackW = maxWidth
        val knobSize = 46.dp
        val travel = (trackW - knobSize).coerceAtLeast(1.dp)

        // Recessed wooden pill track
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .align(Alignment.Center)
                .clip(RoundedCornerShape(17.dp))
                .background(Brush.verticalGradient(listOf(theme.sliderWoodEnd, theme.sliderWoodStart, theme.sliderWoodEnd)))
                .border(3.dp, theme.sliderTrim, RoundedCornerShape(17.dp))
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectTapGestures { offset ->
                        onSlide((offset.x / size.width).coerceIn(0f, 1f))
                    }
                }
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        onSlide((change.position.x / size.width).coerceIn(0f, 1f))
                    }
                }
        )

        // Matching ornate Striker Knob sliding along the wood track
        Canvas(
            modifier = Modifier
                .offset(x = travel * sliderT.coerceIn(0f, 1f))
                .size(knobSize)
        ) {
            drawCircle(Color.Black.copy(alpha = 0.45f), size.minDimension * 0.48f, Offset(size.width / 2f, size.height / 2f + 3f))
            drawStrikerGraphic(
                cx = size.width / 2f,
                cy = size.height / 2f,
                r = size.minDimension * 0.46f,
                design = theme.strikerDesign,
                invalid = invalid
            )
        }
    }
}

@Composable
private fun GlowingGoldCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(62.dp)
            .shadow(10.dp, CircleShape, ambientColor = GoldBright, spotColor = GoldBright)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(Color(0xFFFFF59D), Color(0xFFFFC107), Color(0xFFCB7D00))
                )
            )
            .border(3.dp, Color(0xFFFFE57F), CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color(0xFF5A3100),
            modifier = Modifier.size(30.dp)
        )
    }
}
