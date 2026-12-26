package com.example.ui.screens.ceramic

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
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.SoundManager
import com.example.data.i18n.UiStrings
import com.example.data.model.AiDifficulty
import com.example.game.ceramic.CERAMIC_BOARD_SIZE
import com.example.game.ceramic.CERAMIC_TURN_TIMER_SECONDS
import com.example.game.ceramic.CeramicCarromEngine
import com.example.game.ceramic.CeramicDiscType
import com.example.game.ceramic.CeramicParticle
import com.example.game.ceramic.CeramicShotCommand
import com.example.game.ceramic.CeramicTheme
import com.example.game.ceramic.CeramicThemeId
import com.example.game.ceramic.CeramicThemes
import com.example.ui.components.GoldenActionButton
import com.example.ui.components.InMatchSettingsOverlay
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
 * 100% Standalone Pakistani / Indian Ceramic Carrom screen (Giant Hollow Ring Striker).
 * Completely isolated from Classic Carrom, Carrom Pool – Disc Game, Billiards,
 * Online Multiplayer, Tournaments, Firestore, and Wallet Economy.
 */
@Composable
fun CeramicCarromScreen(
    playerName: String,
    playerLevel: Int,
    initialThemeId: CeramicThemeId = CeramicThemeId.TEAL_PURPLE,
    initialDifficulty: AiDifficulty = AiDifficulty.MEDIUM,
    strings: UiStrings,
    sound: SoundManager,
    sfxEnabled: Boolean = true,
    sfxVolume: Float = 0.8f,
    musicEnabled: Boolean = true,
    musicVolume: Float = 0.35f,
    vibrationEnabled: Boolean = true,
    initialAimGuideEnabled: Boolean = true,
    onAudioChange: ((sfxEnabled: Boolean?, sfxVolume: Float?, musicEnabled: Boolean?, musicVolume: Float?, vibrationEnabled: Boolean?) -> Unit)? = null,
    onAimGuideChange: ((Boolean) -> Unit)? = null,
    onExit: () -> Unit
) {
    var themeId by remember { mutableStateOf(initialThemeId) }
    val theme = CeramicThemes.byId(themeId)
    var difficulty by remember { mutableStateOf(initialDifficulty) }
    var state by remember { mutableStateOf(CeramicCarromEngine.createInitialState(difficulty, themeId)) }
    var aimGuideEnabled by remember(initialAimGuideEnabled) { mutableStateOf(initialAimGuideEnabled) }
    var showMenu by remember { mutableStateOf(false) }
    var turnTimerSec by remember { mutableIntStateOf(CERAMIC_TURN_TIMER_SECONDS) }

    var isAiming by remember { mutableStateOf(false) }
    var aimAngle by remember { mutableFloatStateOf((-PI / 2.0).toFloat()) }
    var aimPower by remember { mutableFloatStateOf(0f) }
    var trailPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var particles by remember { mutableStateOf<List<CeramicParticle>>(emptyList()) }
    var lastTickBucket by remember { mutableIntStateOf(10) }

    val opponentName = remember(themeId, strings.isRtl) {
        when (themeId) {
            CeramicThemeId.TEAL_PURPLE -> if (strings.isRtl) "أستاذ لاهور" else "Lahore Pro"
            CeramicThemeId.EMERALD_BLUE -> if (strings.isRtl) "بطل كراتشي" else "Karachi Ace"
            CeramicThemeId.SLATE_RUBY -> if (strings.isRtl) "معلم السيراميك" else "Tile Master"
            CeramicThemeId.INDIGO_GOLD -> if (strings.isRtl) "سلطان الحلقة" else "Ring Sultan"
        }
    }

    BackHandler {
        if (showMenu) showMenu = false else showMenu = true
    }

    // Silky 60fps ceramic physics loop + low-latency SoundPool spatial SFX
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
                val (next, events) = CeramicCarromEngine.stepPhysics(state, dt)

                val mover = next.discs.firstOrNull { !it.pocketed && it.speed > 40f }
                val pan = if (mover != null) ((mover.x / CERAMIC_BOARD_SIZE) * 2f - 1f).coerceIn(-1f, 1f) else 0f
                if (events.discCollisions > 0) sound.playCarromClack(events.maxImpact, pan = pan)
                if (events.wallBounces > 0) sound.playCushionBounce(events.maxImpact, pan = pan)
                if (events.pocketedThisStep.isNotEmpty()) {
                    val first = events.pocketedThisStep.first()
                    val pPan = ((first.x / CERAMIC_BOARD_SIZE) * 2f - 1f).coerceIn(-1f, 1f)
                    sound.playPocketDrop(pan = pPan)
                    val burst = events.pocketedThisStep.flatMap { disc ->
                        val cHex = when (disc.type) {
                            CeramicDiscType.QUEEN -> 0xFFFF5252L
                            CeramicDiscType.CREAM -> 0xFFFFF59DL
                            CeramicDiscType.DARK -> 0xFF90A4AEL
                            CeramicDiscType.RING_STRIKER -> 0xFFD18CFFL
                        }
                        List(14) { i ->
                            val a = (i * 2.0 * PI / 14.0 + Random.nextDouble() * 0.25).toFloat()
                            val sp = 95f + Random.nextFloat() * 195f
                            CeramicParticle(disc.x, disc.y, cos(a) * sp, sin(a) * sp, cHex, life = 1f, radius = 5f + Random.nextFloat() * 5f)
                        }
                    }
                    particles = (particles + burst).takeLast(70)
                }

                // Trailing silky boric powder ribbon behind fast giant hollow ring
                val striker = next.discs.firstOrNull { it.type == CeramicDiscType.RING_STRIKER && !it.pocketed }
                trailPoints = if (striker != null && striker.speed > 120f) {
                    (trailPoints + Offset(striker.x, striker.y)).takeLast(18)
                } else if (!next.isMoving) {
                    emptyList()
                } else trailPoints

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

    // Finish decaying residual sparkles after board settles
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

    // Turn timer (pauses cleanly when menu is open)
    LaunchedEffect(state.turnCount, state.isPlayerTurn, state.isMoving, state.gameOver, showMenu) {
        if (state.gameOver || state.isMoving || showMenu) return@LaunchedEffect
        turnTimerSec = CERAMIC_TURN_TIMER_SECONDS
        while (turnTimerSec > 0 && !state.isMoving && !state.gameOver && !showMenu) {
            delay(1000L)
            turnTimerSec--
        }
        if (turnTimerSec == 0 && !state.isMoving && !state.gameOver && !showMenu) {
            state = CeramicCarromEngine.expireTurnOnTimeout(state)
        }
    }

    // Local AI opponent shot
    LaunchedEffect(state.isPlayerTurn, state.isMoving, state.gameOver, showMenu) {
        if (showMenu || state.gameOver || state.isMoving || state.isPlayerTurn) return@LaunchedEffect
        delay(900L)
        if (!state.isPlayerTurn && !state.isMoving && !state.gameOver && !showMenu) {
            val aiShot = CeramicCarromEngine.chooseAiShot(state)
            sound.playCueHit(aiShot.power)
            state = CeramicCarromEngine.applyShot(state, aiShot)
        }
    }

    LaunchedEffect(state.gameOver) {
        if (state.gameOver) {
            if (state.playerWon) sound.playVictoryFanfare() else sound.playDefeatTone()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(theme.bgTop, theme.bgMid, theme.bgBottom)))
            .testTag("ceramic_carrom_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // ===== TOP MATCH HUD =====
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                CeramicHudPlayer(
                    name = playerName.take(10),
                    level = playerLevel,
                    pocketed = state.playerPocketed,
                    isCream = true,
                    active = state.isPlayerTurn && !state.gameOver,
                    timerFraction = if (state.isPlayerTurn) turnTimerSec / CERAMIC_TURN_TIMER_SECONDS.toFloat() else 0f,
                    alignLeft = true,
                    accent = theme.hudAccent
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    Text(
                        text = if (strings.isRtl) "سيراميك" else "CERAMIC",
                        color = theme.ringHighlight,
                        fontFamily = RajdhaniFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    )
                    Text(
                        text = "${state.playerScore} - ${state.opponentScore}",
                        color = Color.White,
                        fontFamily = RajdhaniFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                    Text(
                        text = "إعداد وتطوير صادق الظاهري",
                        color = GoldBright.copy(alpha = 0.85f),
                        fontFamily = CairoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }

                CeramicHudPlayer(
                    name = opponentName,
                    level = 28 + difficulty.ordinal * 5,
                    pocketed = state.opponentPocketed,
                    isCream = false,
                    active = !state.isPlayerTurn && !state.gameOver,
                    timerFraction = if (!state.isPlayerTurn) turnTimerSec / CERAMIC_TURN_TIMER_SECONDS.toFloat() else 0f,
                    alignLeft = false,
                    accent = theme.hudAccent
                )
            }

            // Status banner (Queen cover / scratch / turn)
            val statusText = when (state.foulCode) {
                "QUEEN_PENDING" -> if (strings.isRtl) "🔴 غطّ الملكة الحمراء بقرصك الكريمي!" else "🔴 Cover the Red Queen!"
                "QUEEN_SECURED" -> if (strings.isRtl) "👑 تم تأمين الملكة (+50)" else "👑 Queen Secured (+50)"
                "QUEEN_RETURNED" -> if (strings.isRtl) "↩️ عادت الملكة للمركز" else "↩️ Queen Returned"
                "SCRATCH" -> if (strings.isRtl) "⚠️ خطأ! سقوط المضرب الكبير" else "⚠️ Giant Ring Scratch!"
                else -> if (!state.isPlayerTurn && !state.gameOver) {
                    if (strings.isRtl) "دور الخصم..." else "Opponent's Turn..."
                } else null
            }
            Box(modifier = Modifier.height(26.dp), contentAlignment = Alignment.Center) {
                androidx.compose.animation.AnimatedVisibility(visible = statusText != null, enter = fadeIn(), exit = fadeOut()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.56f))
                            .border(1.dp, theme.ringHighlight.copy(alpha = 0.72f), RoundedCornerShape(12.dp))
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

            // ===== GLOSSY CERAMIC SQUARE BOARD =====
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
                                    if (len > 6f) {
                                        aimAngle = atan2(pull.y, pull.x)
                                        aimPower = (len / (size.width * 0.25f)).coerceIn(0.08f, 1f)
                                    } else {
                                        aimPower = 0f
                                    }
                                }
                            } while (ev.changes.any { it.pressed })

                            if (aimPower >= 0.10f && state.isPlayerTurn && !state.isMoving && state.strikerValidPos) {
                                val striker = state.discs.first { it.type == CeramicDiscType.RING_STRIKER }
                                val pan = ((striker.x / CERAMIC_BOARD_SIZE) * 2f - 1f).coerceIn(-1f, 1f)
                                sound.playCueHit(aimPower, pan = pan)
                                state = CeramicCarromEngine.applyShot(
                                    state,
                                    CeramicShotCommand(striker.x, striker.y, aimAngle, aimPower)
                                )
                            }
                            isAiming = false
                            aimPower = 0f
                        }
                    }
                    .testTag("ceramic_carrom_board")
            ) {
                CeramicBoardCanvas(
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

            // ===== ZERO-SLOP GIANT HOLLOW RING BASELINE SLIDER =====
            CeramicRingSliderBar(
                sliderT = state.strikerSliderT,
                theme = theme,
                enabled = state.isPlayerTurn && !state.isMoving && !state.gameOver,
                invalid = !state.strikerValidPos,
                onSlide = { t ->
                    if (state.isPlayerTurn && !state.isMoving && !state.gameOver) {
                        val bucket = (t * 14).toInt()
                        if (bucket != lastTickBucket) {
                            lastTickBucket = bucket
                            sound.playSliderTick((t * 2f - 1f).coerceIn(-1f, 1f))
                        }
                        state = CeramicCarromEngine.placeStriker(state, t)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth(0.80f)
                    .padding(vertical = 8.dp)
            )

            // ===== BOTTOM BAR: RING COLOR QUICK-CHIPS + MENU BUTTON =====
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CeramicThemes.all.forEach { t ->
                        val selected = t.id == themeId
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (selected) t.ringBody.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.25f))
                                .border(
                                    width = if (selected) 2.5.dp else 1.2.dp,
                                    color = if (selected) t.ringHighlight else Color.White.copy(alpha = 0.35f),
                                    shape = CircleShape
                                )
                                .clickable {
                                    themeId = t.id
                                    state = state.copy(themeId = t.id)
                                    sound.playButtonClick()
                                }
                                .testTag("ceramic_ring_switch_${t.id.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.size(28.dp)) {
                                drawGiantHollowRingStriker(
                                    cx = size.width / 2f,
                                    cy = size.height / 2f,
                                    outerR = size.minDimension * 0.48f,
                                    theme = t
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .shadow(8.dp, CircleShape, ambientColor = theme.ringHighlight, spotColor = theme.ringHighlight)
                        .clip(CircleShape)
                        .background(Brush.radialGradient(listOf(theme.ringHighlight, theme.ringBody, theme.ringShadow)))
                        .border(2.5.dp, Color.White.copy(alpha = 0.78f), CircleShape)
                        .clickable {
                            showMenu = true
                            sound.playButtonClick()
                        }
                        .testTag("ceramic_menu_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Menu, contentDescription = "Settings Menu", tint = Color.White, modifier = Modifier.size(28.dp))
                }
            }
        }

        // Shared In-Match Settings Modal (Theme/Ring switcher + AI difficulty + Audio/Vibration/AimGuide)
        if (showMenu && !state.gameOver) {
            InMatchSettingsOverlay(
                title = if (strings.isRtl) "الكيرم السيراميك" else "CERAMIC CARROM",
                strings = strings,
                sfxEnabled = sfxEnabled,
                sfxVolume = sfxVolume,
                musicEnabled = musicEnabled,
                musicVolume = musicVolume,
                vibrationEnabled = vibrationEnabled,
                aimGuideEnabled = aimGuideEnabled,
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
                onAimGuideChange = { enabled ->
                    aimGuideEnabled = enabled
                    onAimGuideChange?.invoke(enabled)
                },
                onResume = { showMenu = false },
                onRestart = {
                    state = CeramicCarromEngine.createInitialState(difficulty, themeId)
                    trailPoints = emptyList()
                    particles = emptyList()
                    showMenu = false
                },
                onExit = onExit,
                extraContent = {
                    Text(
                        text = if (strings.isRtl) "اختر لون السيراميك والمضرب الكبير" else "Select Ceramic Tile & Ring Color",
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
                        CeramicThemes.all.forEach { t ->
                            val selected = t.id == themeId
                            Box(
                                modifier = Modifier
                                    .size(width = 68.dp, height = 62.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Brush.verticalGradient(listOf(t.tileLight, t.tileDark)))
                                    .border(
                                        if (selected) 3.dp else 1.5.dp,
                                        if (selected) t.ringHighlight else Color.White.copy(alpha = 0.45f),
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        themeId = t.id
                                        state = state.copy(themeId = t.id)
                                        sound.playButtonClick()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.size(34.dp)) {
                                    drawGiantHollowRingStriker(size.width / 2f, size.height / 2f, size.minDimension * 0.45f, t)
                                }
                            }
                        }
                    }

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

                    Text(
                        text = if (strings.isRtl) {
                            "طاولة سيراميك فائقة الانسيابية • مضرب دائري كبير مفرّغ • 9 كريمي (أنت) + 9 داكن (الخصم) + ملكة حمراء (+50). وضع محلي مستقل لا يؤثر على المحفظة."
                        } else {
                            "Glazed ceramic low-friction slab • Giant hollow ring striker • 9 Cream (You) + 9 Dark (AI) + Red Queen (+50). Standalone local mode."
                        },
                        color = IvoryText.copy(alpha = 0.78f),
                        fontFamily = CairoFont,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )
                }
            )
        }

        // Local Victory / Defeat Overlay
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
                            text = if (strings.isRtl) "نتيجة محلية مستقلة (لا تغيّر رصيد المحفظة)" else "Local Sandbox Result (wallet unchanged)",
                            color = GoldBright.copy(alpha = 0.85f),
                            fontFamily = CairoFont,
                            fontSize = 11.sp
                        )
                        GoldenActionButton(
                            text = strings.playAgain,
                            isGreen = true,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "ceramic_play_again_btn",
                            onClick = {
                                state = CeramicCarromEngine.createInitialState(difficulty, themeId)
                                trailPoints = emptyList()
                                particles = emptyList()
                            }
                        )
                        GoldenActionButton(
                            text = strings.exit,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "ceramic_result_exit_btn",
                            onClick = onExit
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CeramicHudPlayer(
    name: String,
    level: Int,
    pocketed: Int,
    isCream: Boolean,
    active: Boolean,
    timerFraction: Float,
    alignLeft: Boolean,
    accent: Color
) {
    Column(horizontalAlignment = if (alignLeft) Alignment.Start else Alignment.End) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!alignLeft) {
                Text(
                    text = name,
                    color = Color.White,
                    fontFamily = CairoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(end = 6.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF2B4349), Color(0xFF132226))))
                    .border(
                        width = if (active) 3.dp else 1.5.dp,
                        color = if (active) accent else Color.White.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Person, contentDescription = name, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(30.dp))
                if (active) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth(timerFraction.coerceIn(0f, 1f))
                            .height(4.dp)
                            .background(if (timerFraction < 0.25f) RubyRed else EmeraldBright)
                    )
                }
            }
            if (alignLeft) {
                Text(
                    text = name,
                    color = Color.White,
                    fontFamily = CairoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            if (alignLeft) {
                Text("$pocketed/9", color = Color.White, fontFamily = RajdhaniFont, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
                Canvas(modifier = Modifier.size(20.dp)) {
                    if (isCream) drawCeramicCreamDisc(size.width / 2f, size.height / 2f, size.minDimension * 0.45f)
                    else drawCeramicDarkDisc(size.width / 2f, size.height / 2f, size.minDimension * 0.45f)
                }
                Text("Lv.$level", color = accent, fontFamily = RajdhaniFont, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            } else {
                Text("Lv.$level", color = accent, fontFamily = RajdhaniFont, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                Canvas(modifier = Modifier.size(20.dp)) {
                    if (isCream) drawCeramicCreamDisc(size.width / 2f, size.height / 2f, size.minDimension * 0.45f)
                    else drawCeramicDarkDisc(size.width / 2f, size.height / 2f, size.minDimension * 0.45f)
                }
                Text("$pocketed/9", color = Color.White, fontFamily = RajdhaniFont, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
            }
        }
    }
}

@Composable
private fun CeramicRingSliderBar(
    sliderT: Float,
    theme: CeramicTheme,
    enabled: Boolean,
    invalid: Boolean,
    onSlide: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .height(54.dp)
            .testTag("ceramic_ring_slider"),
        contentAlignment = Alignment.CenterStart
    ) {
        val knobSize = 50.dp
        val travel = (maxWidth - knobSize).coerceAtLeast(1.dp)

        // Recessed wood & ceramic slider track
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
                .align(Alignment.Center)
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.verticalGradient(listOf(theme.sliderTrackTop, theme.sliderTrackBottom, theme.sliderTrackTop)))
                .border(2.5.dp, theme.bracketColor.copy(alpha = 0.85f), RoundedCornerShape(16.dp))
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        onSlide((down.position.x / w).coerceIn(0f, 1f))
                        do {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.pressed }
                            if (change != null) {
                                change.consume()
                                onSlide((change.position.x / w).coerceIn(0f, 1f))
                            }
                        } while (event.changes.any { it.pressed })
                    }
                }
        )

        // Matching giant hollow ring knob gliding smoothly along the track
        Canvas(
            modifier = Modifier
                .offset(x = travel * sliderT.coerceIn(0f, 1f))
                .size(knobSize)
        ) {
            drawGiantHollowRingStriker(
                cx = size.width / 2f,
                cy = size.height / 2f,
                outerR = size.minDimension * 0.46f,
                theme = theme,
                invalid = invalid
            )
        }
    }
}
