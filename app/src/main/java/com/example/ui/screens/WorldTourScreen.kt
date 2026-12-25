package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.catalog.ExpansionCatalog
import com.example.data.i18n.UiStrings
import com.example.data.model.AppScreen
import com.example.data.model.CarromSubMode
import com.example.data.model.GameCategory
import com.example.data.model.LaunchMatchConfig
import com.example.data.model.PlaySource
import com.example.data.model.PoolSubMode
import com.example.data.model.RankTier
import com.example.ui.AppUiState
import com.example.ui.components.GoldRibbonHeader
import com.example.ui.components.GoldenActionButton
import com.example.ui.components.LuxuryBackground
import com.example.ui.components.LuxuryCard
import com.example.ui.components.formatNumber
import com.example.ui.theme.ArenaVoid
import com.example.ui.theme.CairoFont
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.GemCyan
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldRich
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedBlueText
import com.example.ui.theme.RajdhaniFont

@Composable
fun WorldTourScreen(
    state: AppUiState,
    strings: UiStrings,
    onBack: () -> Unit,
    onClaimCityCrown: (String) -> Unit,
    onLaunchMatch: (AppScreen) -> Unit
) {
    BackHandler(onBack = onBack)
    val p = state.player
    val carromTier = RankTier.fromRating(p.carromRating)
    val poolTier = RankTier.fromRating(p.billiardsRating)

    LuxuryBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 760.dp)
                .align(Alignment.Center)
        ) {
            GoldRibbonHeader(
                title = if (strings.isRtl) "الجولة العالمية" else "World Tour",
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp)
                    .windowInsetsPadding(WindowInsets.navigationBars),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // CHAMPION OF BOTH Dual-Skill Leaderboard Card
                LuxuryCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColors = listOf(GoldBright, GoldPrimary, GoldRich)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.EmojiEvents, null, tint = GoldBright, modifier = Modifier.size(30.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "CHAMPION OF BOTH",
                                    color = GoldBright,
                                    fontFamily = RajdhaniFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp
                                )
                                Text(
                                    text = if (strings.isRtl) "ترتيب مستقل لكل لعبة ونقاط موحدة للبطل الشامل" else "Separate skill ELO per game + combined Champion Points",
                                    color = MutedBlueText,
                                    fontFamily = CairoFont,
                                    fontSize = 11.sp
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(GoldPrimary.copy(alpha = 0.2f))
                                    .border(1.dp, GoldBright, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "${p.championPoints} CP",
                                    color = GoldBright,
                                    fontFamily = RajdhaniFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RatingBadgeCard(
                                label = if (strings.isRtl) "تصنيف الكيرم" else "Carrom ELO",
                                rating = p.carromRating,
                                record = "${p.carromWins}W / ${p.carromLosses}L",
                                color = Color(carromTier.colorHex),
                                modifier = Modifier.weight(1f)
                            )
                            RatingBadgeCard(
                                label = if (strings.isRtl) "تصنيف البلياردو" else "Billiards ELO",
                                rating = p.billiardsRating,
                                record = "${p.poolWins}W / ${p.poolLosses}L",
                                color = Color(poolTier.colorHex),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Verified, null, tint = EmeraldBright, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (strings.isRtl) "قواعد اللعب العادل: قوة متساوية لجميع اللاعبين" else "Fair Play Active: Normalized equipment stats",
                                color = EmeraldBright,
                                fontFamily = CairoFont,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // 6 Iconic World Tour Cities
                ExpansionCatalog.worldTourCities.forEach { city ->
                    val unlocked = p.championPoints >= city.requiredChampionPoints
                    val prog = state.worldTourProgress[city.id]
                    val carromDone = prog?.carromWon == true
                    val poolDone = prog?.poolWon == true
                    val claimed = prog?.rewardClaimed == true
                    val accent = Color(city.accentColorHex)
                    val tableTint = Color(city.tableColorHex)

                    LuxuryCard(
                        modifier = Modifier.fillMaxWidth().testTag("world_tour_city_${city.id}"),
                        borderColors = if (unlocked) listOf(accent, GoldPrimary) else listOf(Color(0xFF424760), Color(0xFF282C40))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(Brush.radialGradient(listOf(tableTint, ArenaVoid)))
                                        .border(2.dp, accent, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (unlocked) Icons.Default.Public else Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = if (unlocked) accent else Color.Gray,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (strings.isRtl) "${city.nameAr} • ${city.venueAr}" else "${city.nameEn} • ${city.venueEn}",
                                        color = if (unlocked) GoldBright else MutedBlueText,
                                        fontFamily = CairoFont,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = if (strings.isRtl) city.challengeAr else city.challengeEn,
                                        color = IvoryText.copy(alpha = 0.8f),
                                        fontFamily = CairoFont,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = if (unlocked) {
                                            "${formatNumber(city.rewardCoins)} 🪙 • ${city.rewardGems} 💎 • +${city.championPointsReward} CP"
                                        } else {
                                            if (strings.isRtl) "يتطلب ${city.requiredChampionPoints} نقطة بطل" else "Requires ${city.requiredChampionPoints} CP"
                                        },
                                        color = if (unlocked) GemCyan else MutedBlueText,
                                        fontFamily = RajdhaniFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }

                            if (unlocked) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    GoldenActionButton(
                                        text = (if (carromDone) "✓ " else "") + strings.carrom,
                                        leadingIcon = if (carromDone) Icons.Default.CheckCircle else Icons.Default.SportsEsports,
                                        isGreen = carromDone,
                                        modifier = Modifier.weight(1f),
                                        testTag = "wt_play_carrom_${city.id}",
                                        onClick = {
                                            onLaunchMatch(
                                                AppScreen.CarromMatch(
                                                    LaunchMatchConfig(
                                                        category = GameCategory.CARROM,
                                                        carromMode = CarromSubMode.CLASSIC,
                                                        source = PlaySource.WORLD_TOUR,
                                                        difficulty = city.carromDifficulty,
                                                        opponentName = "${city.nameEn} Master",
                                                        opponentLevel = 20 + city.carromDifficulty.ordinal * 12,
                                                        stakeCoins = city.rewardCoins / 2,
                                                        worldTourCityId = city.id,
                                                        fairPlayNormalized = true
                                                    )
                                                )
                                            )
                                        }
                                    )
                                    GoldenActionButton(
                                        text = (if (poolDone) "✓ " else "") + strings.billiards,
                                        leadingIcon = if (poolDone) Icons.Default.CheckCircle else Icons.Default.SportsEsports,
                                        isGreen = poolDone,
                                        modifier = Modifier.weight(1f),
                                        testTag = "wt_play_pool_${city.id}",
                                        onClick = {
                                            onLaunchMatch(
                                                AppScreen.BilliardsMatch(
                                                    LaunchMatchConfig(
                                                        category = GameCategory.BILLIARDS,
                                                        poolMode = PoolSubMode.EIGHT_BALL,
                                                        source = PlaySource.WORLD_TOUR,
                                                        difficulty = city.poolDifficulty,
                                                        opponentName = "${city.nameEn} Ace",
                                                        opponentLevel = 22 + city.poolDifficulty.ordinal * 12,
                                                        stakeCoins = city.rewardCoins / 2,
                                                        worldTourCityId = city.id,
                                                        fairPlayNormalized = true
                                                    )
                                                )
                                            )
                                        }
                                    )
                                }

                                if (carromDone && poolDone && !claimed) {
                                    GoldenActionButton(
                                        text = if (strings.isRtl) "استلام تاج المدينة" else "Claim City Crown",
                                        leadingIcon = Icons.Default.EmojiEvents,
                                        isGreen = true,
                                        modifier = Modifier.fillMaxWidth(),
                                        testTag = "wt_claim_${city.id}",
                                        onClick = { onClaimCityCrown(city.id) }
                                    )
                                } else if (claimed) {
                                    Text(
                                        text = if (strings.isRtl) "✓ تم فتح تاج المدينة بالكامل" else "✓ City Crown Claimed",
                                        color = EmeraldBright,
                                        fontFamily = CairoFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun RatingBadgeCard(
    label: String,
    rating: Int,
    record: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(ArenaVoid.copy(alpha = 0.72f))
            .border(1.2.dp, color.copy(alpha = 0.75f), RoundedCornerShape(12.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, color = MutedBlueText, fontFamily = CairoFont, fontSize = 11.sp)
        Text("$rating", color = color, fontFamily = RajdhaniFont, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
        Text(record, color = IvoryText.copy(alpha = 0.8f), fontFamily = RajdhaniFont, fontSize = 11.sp)
    }
}
