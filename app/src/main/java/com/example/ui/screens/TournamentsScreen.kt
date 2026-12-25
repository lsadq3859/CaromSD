package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.catalog.GameCatalog
import com.example.data.i18n.UiStrings
import com.example.data.model.AppScreen
import com.example.data.model.CarromSubMode
import com.example.data.model.GameCategory
import com.example.data.model.LaunchMatchConfig
import com.example.data.model.PlaySource
import com.example.data.model.PoolSubMode
import com.example.data.model.RankTier
import com.example.data.model.TournamentDef
import com.example.ui.AppUiState
import com.example.ui.components.GoldRibbonHeader
import com.example.ui.components.GoldenActionButton
import com.example.ui.components.LuxuryBackground
import com.example.ui.components.LuxuryCard
import com.example.ui.components.RankCrestBadge
import com.example.ui.components.formatNumber
import com.example.ui.theme.ArenaPanelDark
import com.example.ui.theme.ArenaPanelMid
import com.example.ui.theme.ArenaVoid
import com.example.ui.theme.CairoFont
import com.example.ui.theme.GemCyan
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedBlueText
import com.example.ui.theme.RajdhaniFont

@Composable
fun TournamentsScreen(
    initialTab: Int,
    state: AppUiState,
    strings: UiStrings,
    onBack: () -> Unit,
    onEnterTournament: (TournamentDef) -> Boolean,
    onLaunchMatch: (AppScreen) -> Unit,
    onOpenMultiplayerAuth: () -> Unit
) {
    BackHandler(onBack = onBack)
    var tab by remember { mutableIntStateOf(initialTab) }

    LuxuryBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 760.dp)
                .align(Alignment.Center)
        ) {
            GoldRibbonHeader(title = strings.tournaments, onBack = onBack)

            // Tab Switch: Tournaments / Leaderboard
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(strings.bracket to Icons.Default.EmojiEvents, strings.leaderboard to Icons.Default.Leaderboard).forEachIndexed { idx, (label, icon) ->
                    val active = tab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (active) Brush.verticalGradient(listOf(GoldBright, GoldPrimary)) else Brush.verticalGradient(listOf(ArenaPanelMid, ArenaPanelDark)))
                            .border(1.5.dp, if (active) GoldBright else GoldPrimary.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                            .clickable { tab = idx }
                            .testTag("tournaments_tab_$idx"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(icon, contentDescription = label, tint = if (active) ArenaVoid else GoldBright, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(label, color = if (active) ArenaVoid else IvoryText, fontFamily = CairoFont, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
            }

            if (tab == 0) {
                // Iconic 4 Ornate Trophy Cards matching reference screenshot!
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        // 2x2 grid of vertical ornate trophy cards
                        val tours = GameCatalog.tournaments
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                TrophyTournamentCard(tours[0], strings, Modifier.weight(1f)) {
                                    if (onEnterTournament(tours[0])) launchTour(tours[0], onLaunchMatch)
                                }
                                TrophyTournamentCard(tours[1], strings, Modifier.weight(1f)) {
                                    if (onEnterTournament(tours[1])) launchTour(tours[1], onLaunchMatch)
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                TrophyTournamentCard(tours[2], strings, Modifier.weight(1f)) {
                                    if (onEnterTournament(tours[2])) launchTour(tours[2], onLaunchMatch)
                                }
                                TrophyTournamentCard(tours[3], strings, Modifier.weight(1f)) {
                                    if (onEnterTournament(tours[3])) launchTour(tours[3], onLaunchMatch)
                                }
                            }
                        }
                    }

                    // Rank Tiers Showcase
                    item {
                        LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (strings.isRtl) "تصنيفات البطولات" else "League Rank Tiers",
                                    color = GoldBright,
                                    fontFamily = CairoFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                Spacer(Modifier.height(10.dp))
                                val currentTier = RankTier.fromRating(state.player.rating)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    RankTier.entries.forEach { tier ->
                                        RankCrestBadge(tier = tier, size = 44.dp, isActive = tier.ordinal <= currentTier.ordinal)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Global Leaderboard (real Firestore entries when signed in!)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    if (!state.isSignedIn) {
                        LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Default.Leaderboard, contentDescription = null, tint = GoldBright, modifier = Modifier.size(44.dp))
                                Text(
                                    text = if (strings.isRtl) "سجّل الدخول بـ Google لعرض الترتيب العالمي الحقيقي" else "Sign in with Google to view live global rankings",
                                    color = IvoryText,
                                    fontFamily = CairoFont,
                                    fontSize = 14.sp,
                                    textAlign = TextAlign.Center
                                )
                                GoldenActionButton(strings.signInGoogle, onClick = onOpenMultiplayerAuth, modifier = Modifier.fillMaxWidth(), testTag = "lb_signin_button")
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                    }

                    if (state.leaderboard.isNotEmpty()) {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            itemsIndexed(state.leaderboard) { index, entry ->
                                LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(if (index < 3) GoldPrimary else ArenaVoid),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("#${index + 1}", color = if (index < 3) ArenaVoid else GoldBright, fontFamily = RajdhaniFont, fontWeight = FontWeight.Bold)
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(entry.username, color = IvoryText, fontFamily = CairoFont, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                            Text("Lv.${entry.level} • ${entry.wins}W / ${entry.losses}L", color = MutedBlueText, fontFamily = RajdhaniFont, fontSize = 12.sp)
                                        }
                                        Text("${entry.rating}", color = GoldBright, fontFamily = RajdhaniFont, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                    }
                                }
                            }
                        }
                    } else if (state.isSignedIn) {
                        LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = if (strings.isRtl) "أنت أول بطل مسجّل! العب مباراة لتظهر في لوحة المتصدرين." else "No rankings synced yet — win a match to claim #1!",
                                color = IvoryText,
                                fontFamily = CairoFont,
                                modifier = Modifier.padding(20.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.windowInsetsPadding(WindowInsets.navigationBars))
        }
    }
}

private fun launchTour(t: TournamentDef, onLaunchMatch: (AppScreen) -> Unit) {
    val cfg = LaunchMatchConfig(
        category = t.category,
        carromMode = CarromSubMode.CLASSIC,
        poolMode = if (t.id == "tour_weekly") PoolSubMode.NINE_BALL else PoolSubMode.EIGHT_BALL,
        source = PlaySource.TOURNAMENT,
        difficulty = t.difficulty,
        tournament = t,
        tournamentRound = 1,
        opponentName = listOf("Tariq", "Mona", "Karim", "Rami").random(),
        opponentLevel = 30 + t.difficulty.ordinal * 12,
        stakeCoins = t.entryFee
    )
    onLaunchMatch(if (t.category == GameCategory.CARROM) AppScreen.CarromMatch(cfg) else AppScreen.BilliardsMatch(cfg))
}

@Composable
private fun TrophyTournamentCard(
    tournament: TournamentDef,
    strings: UiStrings,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tierColor = Color(tournament.tierColorHex)
    Box(
        modifier = modifier
            .height(225.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    listOf(tierColor.copy(alpha = 0.28f), ArenaPanelMid, ArenaVoid)
                )
            )
            .border(2.2.dp, Brush.verticalGradient(listOf(tierColor, GoldDeep, tierColor)), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
            .testTag("tournament_card_${tournament.id}")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(tierColor.copy(alpha = 0.55f), Color.Transparent))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (tournament.trophyType == "DIAMOND") Icons.Default.Diamond else Icons.Default.EmojiEvents,
                    contentDescription = tournament.titleEn,
                    tint = tierColor,
                    modifier = Modifier.size(46.dp)
                )
            }

            Text(
                text = if (strings.isRtl) tournament.titleAr else tournament.titleEn,
                color = IvoryText,
                fontFamily = CairoFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                lineHeight = 19.sp,
                textAlign = TextAlign.Center
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${strings.prizePool} ${tournament.prizeLabel}",
                    color = GoldBright,
                    fontFamily = RajdhaniFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(ArenaVoid.copy(alpha = 0.85f))
                        .border(1.dp, tierColor.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = IvoryText, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(tournament.timerLabel, color = IvoryText, fontFamily = RajdhaniFont, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${strings.enter}: ${formatNumber(tournament.entryFee)}",
                    color = GemCyan,
                    fontFamily = RajdhaniFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }
    }
}
