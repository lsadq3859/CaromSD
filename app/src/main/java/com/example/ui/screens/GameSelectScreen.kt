package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.i18n.UiStrings
import com.example.data.model.AiDifficulty
import com.example.data.model.AppScreen
import com.example.data.model.CarromSubMode
import com.example.data.model.GameCategory
import com.example.data.model.LaunchMatchConfig
import com.example.data.model.PlaySource
import com.example.data.model.PoolSubMode
import com.example.game.carrompool.CarromPoolThemes
import com.example.game.carrompool.CpThemeId
import com.example.game.ceramic.CeramicThemeId
import com.example.game.ceramic.CeramicThemes
import com.example.ui.components.GlossyMenuTile
import com.example.ui.components.GoldRibbonHeader
import com.example.ui.components.GoldenActionButton
import com.example.ui.components.LuxuryBackground
import com.example.ui.components.LuxuryCard
import com.example.ui.theme.ArenaPanelDark
import com.example.ui.theme.ArenaPanelMid
import com.example.ui.theme.ArenaVoid
import com.example.ui.theme.CairoFont
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.GemCyan
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedBlueText
import com.example.ui.theme.RajdhaniFont

@Composable
fun GameSelectScreen(
    preselectedCategory: GameCategory?,
    strings: UiStrings,
    onBack: () -> Unit,
    onNavigate: (AppScreen) -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedCategory by remember { mutableStateOf(preselectedCategory ?: GameCategory.CARROM) }
    var selectedCarromMode by remember { mutableStateOf(CarromSubMode.CLASSIC) }
    var selectedPoolMode by remember { mutableStateOf(PoolSubMode.EIGHT_BALL) }
    var selectedDifficulty by remember { mutableStateOf(AiDifficulty.MEDIUM) }
    var selectedStake by remember { mutableLongStateOf(500L) }

    LuxuryBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 760.dp)
                .align(Alignment.Center)
        ) {
            GoldRibbonHeader(title = strings.selectGame, onBack = onBack)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp)
                    .windowInsetsPadding(WindowInsets.navigationBars),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Big Side-by-Side Game Selection Cards matching reference
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GameSelectBigCard(
                        titleAr = strings.carrom,
                        titleEn = "Carrom",
                        drawableRes = R.drawable.card_carrom_board_1798152981511,
                        selected = selectedCategory == GameCategory.CARROM,
                        accent = GoldPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("select_carrom_card"),
                        onClick = { selectedCategory = GameCategory.CARROM }
                    )
                    GameSelectBigCard(
                        titleAr = strings.billiards,
                        titleEn = "Billiards",
                        drawableRes = R.drawable.card_billiards_table_1798152981854,
                        selected = selectedCategory == GameCategory.BILLIARDS,
                        accent = EmeraldBright,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("select_billiards_card"),
                        onClick = { selectedCategory = GameCategory.BILLIARDS }
                    )
                }

                // Divider ribbon: "أوضاع اللعب / Game Modes"
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.5.dp)
                            .background(Brush.horizontalGradient(listOf(Color.Transparent, GoldPrimary, Color.Transparent)))
                    )
                    Text(
                        text = strings.gameModes,
                        color = GoldBright,
                        fontFamily = CairoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        modifier = Modifier
                            .background(ArenaVoid.copy(alpha = 0.9f), RoundedCornerShape(12.dp))
                            .border(1.dp, GoldPrimary.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }

                // 4 Main Mode Tiles matching reference image
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlossyMenuTile(
                        icon = Icons.Default.Map,
                        labelAr = "المهنة",
                        labelEn = "Career",
                        iconTint = GoldBright,
                        modifier = Modifier.weight(1f),
                        testTag = "mode_career",
                        onClick = { onNavigate(AppScreen.Career(selectedCategory)) }
                    )
                    GlossyMenuTile(
                        icon = Icons.Default.Public,
                        labelAr = "أونلاين",
                        labelEn = "Online",
                        iconTint = GemCyan,
                        modifier = Modifier.weight(1f),
                        testTag = "mode_online",
                        onClick = { onNavigate(AppScreen.Multiplayer) }
                    )
                    GlossyMenuTile(
                        icon = Icons.Default.SmartToy,
                        labelAr = "أوفلاين AI",
                        labelEn = "Offline",
                        iconTint = EmeraldBright,
                        modifier = Modifier.weight(1f),
                        testTag = "mode_offline",
                        onClick = {
                            val cfg = LaunchMatchConfig(
                                category = selectedCategory,
                                carromMode = selectedCarromMode,
                                poolMode = selectedPoolMode,
                                source = PlaySource.OFFLINE_AI,
                                difficulty = selectedDifficulty,
                                stakeCoins = selectedStake,
                                opponentName = listOf("Ahmed", "Sara", "Omar", "Khalid", "Layla").random()
                            )
                            onNavigate(
                                if (selectedCategory == GameCategory.CARROM) AppScreen.CarromMatch(cfg)
                                else AppScreen.BilliardsMatch(cfg)
                            )
                        }
                    )
                    GlossyMenuTile(
                        icon = Icons.Default.EmojiEvents,
                        labelAr = "البطولات",
                        labelEn = "Cups",
                        iconTint = GoldPrimary,
                        modifier = Modifier.weight(1f),
                        testTag = "mode_tournaments",
                        onClick = { onNavigate(AppScreen.Tournaments(0)) }
                    )
                }

                // Sub-modes Card (Classic/Freestyle/Disc Pool/1v1/2v2 or 8-Ball/9-Ball/Practice/Challenge/Trick Shots)
                LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (selectedCategory == GameCategory.CARROM) {
                                if (strings.isRtl) "طور الكيرم" else "Carrom Mode"
                            } else {
                                if (strings.isRtl) "طور البلياردو" else "Billiards Mode"
                            },
                            color = GoldBright,
                            fontFamily = CairoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (selectedCategory == GameCategory.CARROM) {
                                CarromSubMode.entries.forEach { mode ->
                                    SelectablePill(
                                        text = if (strings.isRtl) mode.labelAr else mode.labelEn,
                                        selected = selectedCarromMode == mode,
                                        onClick = { selectedCarromMode = mode }
                                    )
                                }
                            } else {
                                PoolSubMode.entries.forEach { mode ->
                                    SelectablePill(
                                        text = if (strings.isRtl) mode.labelAr else mode.labelEn,
                                        selected = selectedPoolMode == mode,
                                        onClick = { selectedPoolMode = mode }
                                    )
                                }
                            }
                        }

                        // Difficulty Selector
                        Text(
                            text = strings.difficulty,
                            color = IvoryText,
                            fontFamily = CairoFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AiDifficulty.entries.forEach { diff ->
                                SelectablePill(
                                    text = if (strings.isRtl) diff.labelAr else diff.labelEn,
                                    selected = selectedDifficulty == diff,
                                    modifier = Modifier.weight(1f),
                                    onClick = { selectedDifficulty = diff }
                                )
                            }
                        }

                        // Table Stakes
                        Text(
                            text = if (strings.isRtl) "قيمة الرهان (العملات)" else "Match Stake (Coins)",
                            color = IvoryText,
                            fontFamily = CairoFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(100L to "100", 500L to "500", 2_500L to "2.5K", 10_000L to "10K", 50_000L to "50K").forEach { (valLong, lbl) ->
                                SelectablePill(
                                    text = lbl,
                                    selected = selectedStake == valLong,
                                    onClick = { selectedStake = valLong }
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                GoldenActionButton(
                    text = strings.startMatch,
                    leadingIcon = Icons.Default.PlayArrow,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "start_selected_match_button",
                    onClick = {
                        val isPractice = (selectedCategory == GameCategory.CARROM && selectedCarromMode == CarromSubMode.PRACTICE) ||
                            (selectedCategory == GameCategory.BILLIARDS && selectedPoolMode == PoolSubMode.PRACTICE)
                        val cfg = LaunchMatchConfig(
                            category = selectedCategory,
                            carromMode = selectedCarromMode,
                            poolMode = selectedPoolMode,
                            source = if (isPractice) PlaySource.PRACTICE else PlaySource.OFFLINE_AI,
                            difficulty = selectedDifficulty,
                            stakeCoins = if (isPractice) 0L else selectedStake,
                            opponentName = listOf("Ahmed", "Sara", "Omar", "Youssef", "Noor").random(),
                            opponentLevel = (22..60).random()
                        )
                        onNavigate(
                            if (selectedCategory == GameCategory.CARROM) AppScreen.CarromMatch(cfg)
                            else AppScreen.BilliardsMatch(cfg)
                        )
                    }
                )
                Spacer(Modifier.height(10.dp))

                CarromPoolStandaloneLaunchCard(
                    isRtl = strings.isRtl,
                    onLaunchTheme = { themeId ->
                        onNavigate(AppScreen.CarromPoolMatch(themeId.id))
                    }
                )
                Spacer(Modifier.height(10.dp))

                CeramicCarromStandaloneLaunchCard(
                    isRtl = strings.isRtl,
                    onLaunchTheme = { themeId ->
                        onNavigate(AppScreen.CeramicCarromMatch(themeId.id))
                    }
                )
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun CarromPoolStandaloneLaunchCard(
    isRtl: Boolean,
    onLaunchTheme: (CpThemeId) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF4B0D5C), Color(0xFF280B3B), Color(0xFF141830))
                )
            )
            .border(
                width = 1.8.dp,
                brush = Brush.horizontalGradient(listOf(GoldBright, Color(0xFFAB47BC), GoldPrimary)),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable { onLaunchTheme(CpThemeId.PURPLE) }
            .padding(14.dp)
            .testTag("carrom_pool_disc_game_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "CARROM POOL – DISC GAME",
                    color = GoldBright,
                    fontFamily = RajdhaniFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isRtl) {
                        "نمط مستقل تماماً • 9 أبيض + 9 أسود + الملكة • 5 ثيمات"
                    } else {
                        "Standalone mode • 9W + 9B + Red Queen • 5 themes"
                    },
                    color = IvoryText.copy(alpha = 0.88f),
                    fontFamily = CairoFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(GoldPrimary)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (isRtl) "جديد" else "NEW",
                    color = ArenaVoid,
                    fontFamily = CairoFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CpThemeId.entries.forEach { tId ->
                val theme = CarromPoolThemes.byId(tId)
                Row(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(theme.bgMid.copy(alpha = 0.92f))
                        .border(1.2.dp, theme.frameCornerCap, RoundedCornerShape(12.dp))
                        .clickable { onLaunchTheme(tId) }
                        .padding(horizontal = 12.dp)
                        .testTag("carrom_pool_theme_${tId.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(theme.woodMid)
                            .border(1.5.dp, theme.frameCornerCap, CircleShape)
                    )
                    Text(
                        text = if (isRtl) tId.labelAr else tId.labelEn,
                        color = IvoryText,
                        fontFamily = CairoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun CeramicCarromStandaloneLaunchCard(
    isRtl: Boolean,
    onLaunchTheme: (CeramicThemeId) -> Unit
) {
    val defaultTheme = CeramicThemes.byId(CeramicThemeId.TEAL_PURPLE)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    listOf(defaultTheme.tileMid, defaultTheme.tileDark, Color(0xFF0A1D21))
                )
            )
            .border(
                width = 1.8.dp,
                brush = Brush.horizontalGradient(
                    listOf(defaultTheme.bracketColor, defaultTheme.ringHighlight, defaultTheme.bracketColor)
                ),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable { onLaunchTheme(CeramicThemeId.TEAL_PURPLE) }
            .padding(14.dp)
            .testTag("ceramic_carrom_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Mini glossy ceramic tile + signature hollow purple ring icon
            Canvas(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.linearGradient(listOf(defaultTheme.tileLight, defaultTheme.tileDark))
                    )
                    .border(2.5.dp, defaultTheme.railMid, RoundedCornerShape(10.dp))
            ) {
                val c = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    color = defaultTheme.lineColor.copy(alpha = 0.65f),
                    radius = size.minDimension * 0.36f,
                    center = c,
                    style = Stroke(width = 1.6f)
                )
                val outerR = size.minDimension * 0.30f
                val innerR = size.minDimension * 0.16f
                val ringPath = Path().apply {
                    fillType = PathFillType.EvenOdd
                    addOval(Rect(c.x - outerR, c.y - outerR, c.x + outerR, c.y + outerR))
                    addOval(Rect(c.x - innerR, c.y - innerR, c.x + innerR, c.y + innerR))
                }
                drawPath(path = ringPath, color = defaultTheme.ringBody)
                drawCircle(
                    color = defaultTheme.ringHighlight.copy(alpha = 0.85f),
                    radius = (outerR + innerR) / 2f,
                    center = c,
                    style = Stroke(width = 1.5f)
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isRtl) "الكيرم السيراميك" else "CERAMIC CARROM",
                    color = IvoryText,
                    fontFamily = if (isRtl) CairoFont else RajdhaniFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isRtl) {
                        "بلاط لامع انزلاق سلس • مضرب حلقة كبيرة مفرغة • منفصل تماماً"
                    } else {
                        "Glossy ceramic slab • Giant hollow ring striker • Standalone"
                    },
                    color = IvoryText.copy(alpha = 0.86f),
                    fontFamily = CairoFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.5.sp
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(defaultTheme.ringHighlight)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (isRtl) "منفصل" else "SOLO",
                    color = ArenaVoid,
                    fontFamily = CairoFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CeramicThemeId.entries.forEach { tId ->
                val theme = CeramicThemes.byId(tId)
                Row(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(theme.tileDark.copy(alpha = 0.94f))
                        .border(1.2.dp, theme.ringHighlight.copy(alpha = 0.8f), RoundedCornerShape(12.dp))
                        .clickable { onLaunchTheme(tId) }
                        .padding(horizontal = 12.dp)
                        .testTag("ceramic_theme_${tId.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Canvas(modifier = Modifier.size(18.dp)) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val oR = size.minDimension * 0.48f
                        val iR = size.minDimension * 0.25f
                        val p = Path().apply {
                            fillType = PathFillType.EvenOdd
                            addOval(Rect(c.x - oR, c.y - oR, c.x + oR, c.y + oR))
                            addOval(Rect(c.x - iR, c.y - iR, c.x + iR, c.y + iR))
                        }
                        drawPath(path = p, color = theme.ringBody)
                        drawCircle(
                            color = theme.ringHighlight,
                            radius = (oR + iR) / 2f,
                            center = c,
                            style = Stroke(width = 1.2f)
                        )
                    }
                    Text(
                        text = if (isRtl) tId.labelAr else tId.labelEn,
                        color = IvoryText,
                        fontFamily = CairoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun GameSelectBigCard(
    titleAr: String,
    titleEn: String,
    drawableRes: Int,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(180.dp)
            .clip(RoundedCornerShape(20.dp))
            .border(
                width = if (selected) 3.dp else 1.5.dp,
                brush = Brush.verticalGradient(
                    if (selected) listOf(GoldBright, accent, GoldDeep)
                    else listOf(Color(0xFF47507A), Color(0xFF232844))
                ),
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
    ) {
        val preview = if (LocalInspectionMode.current) painterResource(drawableRes) else null
        AsyncImage(
            model = drawableRes,
            contentDescription = titleEn,
            placeholder = preview,
            error = preview,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to ArenaVoid.copy(alpha = if (selected) 0.72f else 0.86f),
                        0.45f to Color.Transparent,
                        1f to ArenaVoid.copy(alpha = 0.55f)
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = titleAr,
                color = if (selected) GoldBright else IvoryText,
                fontFamily = CairoFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 24.sp
            )
            Text(
                text = titleEn,
                color = if (selected) IvoryText else MutedBlueText,
                fontFamily = RajdhaniFont,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.92f))
                    .padding(horizontal = 12.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "✓",
                    color = ArenaVoid,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
private fun SelectablePill(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) Brush.verticalGradient(listOf(GoldBright, GoldPrimary))
                else Brush.verticalGradient(listOf(ArenaPanelMid, ArenaPanelDark))
            )
            .border(
                1.5.dp,
                if (selected) GoldBright else GoldPrimary.copy(alpha = 0.4f),
                RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (selected) ArenaVoid else IvoryText,
            fontFamily = CairoFont,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
