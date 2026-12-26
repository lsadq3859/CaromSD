package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.i18n.UiStrings
import com.example.data.model.AppScreen
import com.example.data.model.CarromSubMode
import com.example.data.model.GameCategory
import com.example.data.model.LaunchMatchConfig
import com.example.data.model.PlaySource
import com.example.data.model.PoolSubMode
import com.example.data.model.ShopCategory
import com.example.ui.AppUiState
import com.example.ui.components.GlossyMenuTile
import com.example.ui.components.LuxuryBackground
import com.example.ui.components.TopHudBar
import com.example.ui.theme.ArenaPanelDark
import com.example.ui.theme.ArenaPanelMid
import com.example.ui.theme.ArenaVoid
import com.example.ui.theme.CairoFont
import com.example.ui.theme.CinzelFont
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.GemCyan
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldRich
import com.example.ui.theme.IvoryText
import com.example.ui.theme.RajdhaniFont
import com.example.ui.theme.RubyRed

@Composable
fun HomeScreen(
    state: AppUiState,
    strings: UiStrings,
    onNavigate: (AppScreen) -> Unit,
    adBanner: (@Composable () -> Unit)? = null
) {
    val pulse by rememberInfiniteTransition(label = "play_pulse").animateFloat(
        initialValue = 1f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "scale"
    )

    LuxuryBackground(showArenaImage = true) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 760.dp)
                .align(Alignment.Center)
        ) {
            TopHudBar(
                username = state.player.username,
                level = state.player.level,
                xp = state.player.xp,
                coins = state.player.coins,
                gems = state.player.gems,
                hasDailyBadge = state.canClaimDaily || state.canClaimFreeChest,
                onProfileClick = { onNavigate(AppScreen.Profile) },
                onCoinsClick = { onNavigate(AppScreen.DailyRewards) },
                onGemsClick = { onNavigate(AppScreen.Shop(ShopCategory.CUES)) },
                onSettingsClick = { onNavigate(AppScreen.Settings) }
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Status pill (Online / Offline Ready)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(ArenaVoid.copy(alpha = 0.72f))
                        .border(1.dp, if (state.isSignedIn) EmeraldBright else GoldPrimary.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
                        .clickable { onNavigate(AppScreen.Multiplayer) }
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (state.isSignedIn) Icons.Default.CloudDone else Icons.Default.SmartToy,
                        contentDescription = null,
                        tint = if (state.isSignedIn) EmeraldBright else GoldBright,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (state.isSignedIn) strings.cloudSynced else strings.offlineReady,
                        color = IvoryText,
                        fontFamily = CairoFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp
                    )
                }

                Spacer(Modifier.height(6.dp))

                // Royal Crown Crest
                RoyalCrownEmblem(modifier = Modifier.size(width = 76.dp, height = 42.dp))

                // Main Title matching reference typography
                Text(
                    text = "ULTIMATE",
                    color = IvoryText,
                    fontFamily = CinzelFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    letterSpacing = 3.sp
                )
                Text(
                    text = "CARROM & BILLIARDS",
                    color = GoldBright,
                    fontFamily = CinzelFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 27.sp,
                    lineHeight = 30.sp,
                    textAlign = TextAlign.Center,
                    letterSpacing = 1.sp
                )

                // Golden Ribbon Tagline
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Brush.horizontalGradient(listOf(GoldDeep, GoldPrimary, GoldBright, GoldPrimary, GoldDeep)))
                        .padding(horizontal = 18.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = strings.appTagline,
                        color = ArenaVoid,
                        fontFamily = RajdhaniFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 0.8.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.height(14.dp))

                // Dual 3D Game Showcase Cards (Carrom & Billiards)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ShowcaseGameCard(
                        titleAr = strings.carrom,
                        titleEn = "Classic • Freestyle",
                        drawableRes = R.drawable.card_carrom_board_1798152981511,
                        borderColor = GoldPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_carrom_card"),
                        onClick = { onNavigate(AppScreen.GameSelect(GameCategory.CARROM)) }
                    )
                    ShowcaseGameCard(
                        titleAr = strings.billiards,
                        titleEn = "8 Ball • 9 Ball",
                        drawableRes = R.drawable.card_billiards_table_1798152981854,
                        borderColor = EmeraldBright,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_billiards_card"),
                        onClick = { onNavigate(AppScreen.GameSelect(GameCategory.BILLIARDS)) }
                    )
                }

                Spacer(Modifier.height(14.dp))

                // Iconic Glowing Golden PLAY Button
                Box(
                    modifier = Modifier
                        .scale(pulse)
                        .fillMaxWidth(0.76f)
                        .height(58.dp)
                        .shadow(16.dp, RoundedCornerShape(18.dp), ambientColor = GoldPrimary, spotColor = GoldPrimary)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF452408), Color(0xFF1F1004))))
                        .border(
                            3.dp,
                            Brush.verticalGradient(listOf(GoldBright, GoldPrimary, GoldRich)),
                            RoundedCornerShape(18.dp)
                        )
                        .clickable { onNavigate(AppScreen.GameSelect(null)) }
                        .testTag("home_play_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = strings.playNow,
                            tint = GoldBright,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = strings.playNow,
                            color = GoldBright,
                            fontFamily = CairoFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 22.sp
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Quick Game Mode Row (8-Ball, 9-Ball, Career, Online, Offline, Daily)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickModeChip("8 Ball", GoldPrimary, Modifier.weight(1f), "quick_8ball") {
                        onNavigate(
                            AppScreen.BilliardsMatch(
                                LaunchMatchConfig(GameCategory.BILLIARDS, poolMode = PoolSubMode.EIGHT_BALL, source = PlaySource.OFFLINE_AI)
                            )
                        )
                    }
                    QuickModeChip("9 Ball", GemCyan, Modifier.weight(1f), "quick_9ball") {
                        onNavigate(
                            AppScreen.BilliardsMatch(
                                LaunchMatchConfig(GameCategory.BILLIARDS, poolMode = PoolSubMode.NINE_BALL, source = PlaySource.OFFLINE_AI)
                            )
                        )
                    }
                    QuickModeChip("Carrom", EmeraldBright, Modifier.weight(1f), "quick_carrom") {
                        onNavigate(
                            AppScreen.CarromMatch(
                                LaunchMatchConfig(GameCategory.CARROM, carromMode = CarromSubMode.CLASSIC, source = PlaySource.OFFLINE_AI)
                            )
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Feature Shortcuts: Career, Online, Offline, Daily Rewards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactFeatureBanner(
                        icon = Icons.Default.Map,
                        title = strings.career,
                        subtitle = strings.stagesCount,
                        tint = GoldBright,
                        modifier = Modifier.weight(1f),
                        testTag = "home_career_button",
                        onClick = { onNavigate(AppScreen.Career(GameCategory.CARROM)) }
                    )
                    CompactFeatureBanner(
                        icon = Icons.Default.Public,
                        title = strings.online,
                        subtitle = "PvP Rooms",
                        tint = GemCyan,
                        modifier = Modifier.weight(1f),
                        testTag = "home_online_button",
                        onClick = { onNavigate(AppScreen.Multiplayer) }
                    )
                    CompactFeatureBanner(
                        icon = Icons.Default.CardGiftcard,
                        title = strings.dailyRewards,
                        subtitle = if (state.canClaimDaily) strings.claim else "Bonus",
                        tint = if (state.canClaimDaily) RubyRed else GoldPrimary,
                        showDot = state.canClaimDaily || state.canClaimFreeChest,
                        modifier = Modifier.weight(1f),
                        testTag = "home_daily_button",
                        onClick = { onNavigate(AppScreen.DailyRewards) }
                    )
                }

                Spacer(Modifier.height(8.dp))

                // Global Competitive Expansion Hub (World Tour, Clubs, Academy, Season Pass)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CompactFeatureBanner(
                        icon = Icons.Default.Public,
                        title = if (strings.isRtl) "جولة العالم" else "World Tour",
                        subtitle = "${state.player.championPoints} CP",
                        tint = GoldBright,
                        modifier = Modifier.weight(1f),
                        testTag = "home_world_tour_button",
                        onClick = { onNavigate(AppScreen.WorldTour) }
                    )
                    CompactFeatureBanner(
                        icon = Icons.Default.Groups,
                        title = if (strings.isRtl) "الأندية" else "Clubs",
                        subtitle = if (state.player.activeClubName != null) "Joined" else "Global",
                        tint = EmeraldBright,
                        modifier = Modifier.weight(1f),
                        testTag = "home_clubs_button",
                        onClick = { onNavigate(AppScreen.Clubs) }
                    )
                    CompactFeatureBanner(
                        icon = Icons.Default.School,
                        title = if (strings.isRtl) "الأكاديمية" else "Academy",
                        subtitle = "${state.academyProgress.values.count { it.completed }}/8",
                        tint = GemCyan,
                        modifier = Modifier.weight(1f),
                        testTag = "home_academy_button",
                        onClick = { onNavigate(AppScreen.Academy) }
                    )
                    CompactFeatureBanner(
                        icon = Icons.Default.Star,
                        title = if (strings.isRtl) "الموسم" else "Season",
                        subtitle = "Pass",
                        tint = RubyRed,
                        modifier = Modifier.weight(1f),
                        testTag = "home_season_button",
                        onClick = { onNavigate(AppScreen.SeasonPass) }
                    )
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = "إعداد وتطوير صادق الظاهري",
                    color = GoldBright.copy(alpha = 0.90f),
                    fontFamily = CairoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ArenaVoid.copy(alpha = 0.60f))
                        .border(1.dp, GoldPrimary.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                        .testTag("developer_credit_home")
                )

                Spacer(Modifier.height(8.dp))
            }

            // Signature Bottom 5 Glossy Blue-Gold Tiles (matching reference image!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                GlossyMenuTile(
                    icon = Icons.Default.Storefront,
                    labelAr = "المتجر",
                    labelEn = "Shop",
                    iconTint = GoldBright,
                    modifier = Modifier.weight(1f),
                    testTag = "nav_shop",
                    onClick = { onNavigate(AppScreen.Shop(ShopCategory.CUES)) }
                )
                GlossyMenuTile(
                    icon = Icons.Default.EmojiEvents,
                    labelAr = "البطولات",
                    labelEn = "Cups",
                    iconTint = GoldPrimary,
                    modifier = Modifier.weight(1f),
                    testTag = "nav_tournaments",
                    onClick = { onNavigate(AppScreen.Tournaments(0)) }
                )
                GlossyMenuTile(
                    icon = Icons.Default.Groups,
                    labelAr = "الأصدقاء",
                    labelEn = "Friends",
                    iconTint = IvoryText,
                    modifier = Modifier.weight(1f),
                    testTag = "nav_friends",
                    onClick = { onNavigate(AppScreen.Multiplayer) }
                )
                GlossyMenuTile(
                    icon = Icons.Default.Person,
                    labelAr = "الملف",
                    labelEn = "Profile",
                    iconTint = GemCyan,
                    modifier = Modifier.weight(1f),
                    testTag = "nav_profile",
                    onClick = { onNavigate(AppScreen.Profile) }
                )
                GlossyMenuTile(
                    icon = Icons.Default.Settings,
                    labelAr = "الإعدادات",
                    labelEn = "Settings",
                    iconTint = GoldBright,
                    modifier = Modifier.weight(1f),
                    testTag = "nav_settings",
                    onClick = { onNavigate(AppScreen.Settings) }
                )
            }
            adBanner?.invoke()
        }
    }
}

@Composable
private fun RoyalCrownEmblem(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.14f, h * 0.85f)
            lineTo(w * 0.08f, h * 0.28f)
            lineTo(w * 0.30f, h * 0.52f)
            lineTo(w * 0.50f, h * 0.08f)
            lineTo(w * 0.70f, h * 0.52f)
            lineTo(w * 0.92f, h * 0.28f)
            lineTo(w * 0.86f, h * 0.85f)
            close()
        }
        drawPath(path, Brush.verticalGradient(listOf(GoldBright, GoldPrimary, GoldDeep)))
        drawCircle(GoldBright, 4.dp.toPx(), Offset(w * 0.50f, h * 0.08f))
        drawCircle(GoldBright, 3.dp.toPx(), Offset(w * 0.08f, h * 0.28f))
        drawCircle(GoldBright, 3.dp.toPx(), Offset(w * 0.92f, h * 0.28f))
        drawCircle(RubyRed, 3.2.dp.toPx(), Offset(w * 0.50f, h * 0.65f))
    }
}

@Composable
private fun ShowcaseGameCard(
    titleAr: String,
    titleEn: String,
    drawableRes: Int,
    borderColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(142.dp)
            .shadow(10.dp, RoundedCornerShape(18.dp), spotColor = borderColor.copy(alpha = 0.45f))
            .clip(RoundedCornerShape(18.dp))
            .border(2.2.dp, Brush.verticalGradient(listOf(GoldBright, borderColor, GoldDeep)), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        val preview = if (LocalInspectionMode.current) painterResource(drawableRes) else null
        AsyncImage(
            model = drawableRes,
            contentDescription = titleAr,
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
                        0f to ArenaVoid.copy(alpha = 0.72f),
                        0.45f to Color.Transparent,
                        1f to ArenaVoid.copy(alpha = 0.68f)
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = titleAr,
                color = GoldBright,
                fontFamily = CairoFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
                lineHeight = 20.sp
            )
            Text(
                text = titleEn,
                color = IvoryText,
                fontFamily = RajdhaniFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun QuickModeChip(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(listOf(ArenaPanelMid, ArenaPanelDark)))
            .border(1.5.dp, accent.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(3.dp))
            Text(
                text = label,
                color = IvoryText,
                fontFamily = RajdhaniFont,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
private fun CompactFeatureBanner(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    showDot: Boolean = false,
    modifier: Modifier = Modifier,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(64.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(listOf(ArenaPanelMid.copy(alpha = 0.94f), ArenaVoid.copy(alpha = 0.94f))))
            .border(1.5.dp, GoldPrimary.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box {
                Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(20.dp))
                if (showDot) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .align(Alignment.TopEnd)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(RubyRed)
                    )
                }
            }
            Text(
                text = title,
                color = IvoryText,
                fontFamily = CairoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = GoldBright.copy(alpha = 0.85f),
                fontFamily = RajdhaniFont,
                fontSize = 10.sp,
                lineHeight = 11.sp,
                maxLines = 1
            )
        }
    }
}
