package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.catalog.GameCatalog
import com.example.data.i18n.UiStrings
import com.example.ui.AppUiState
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
import com.example.ui.theme.RubyRed

@Composable
fun DailyRewardsScreen(
    state: AppUiState,
    strings: UiStrings,
    onBack: () -> Unit,
    onClaimDaily: () -> Unit,
    onOpenChest: (String) -> Unit,
    onClaimMission: (String) -> Unit,
    onWatchRewardedAd: (() -> Unit)? = null
) {
    BackHandler(onBack = onBack)

    val bounce by rememberInfiniteTransition(label = "gift_bounce").animateFloat(
        initialValue = 1f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "scale"
    )

    LuxuryBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 760.dp)
                .align(Alignment.Center)
        ) {
            GoldRibbonHeader(title = strings.dailyRewards, onBack = onBack)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp)
                    .windowInsetsPadding(WindowInsets.navigationBars),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Hero Daily Gift Box Card matching reference bottom-center-right!
                LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .scale(if (state.canClaimDaily) bounce else 1f)
                                .size(92.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(GoldBright.copy(alpha = 0.55f), RubyRed.copy(alpha = 0.18f), Color.Transparent)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CardGiftcard,
                                contentDescription = strings.dailyRewards,
                                tint = if (state.canClaimDaily) GoldBright else MutedBlueText,
                                modifier = Modifier.size(64.dp)
                            )
                        }

                        Text(
                            text = if (strings.isRtl) "احصل على جائزتك اليومية" else "Claim Your Daily Champion Gift",
                            color = IvoryText,
                            fontFamily = CairoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )

                        // 7-day Streak Strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            GameCatalog.dailyStreakRewards.forEachIndexed { day, (coins, gems) ->
                                val claimed = day < state.player.dailyStreakDay
                                val isToday = day == state.player.dailyStreakDay && state.canClaimDaily
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(66.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            when {
                                                isToday -> Brush.verticalGradient(listOf(GoldBright, GoldPrimary))
                                                claimed -> Brush.verticalGradient(listOf(EmeraldBright.copy(alpha = 0.35f), ArenaVoid))
                                                else -> Brush.verticalGradient(listOf(ArenaPanelMid, ArenaVoid))
                                            }
                                        )
                                        .border(
                                            if (isToday) 2.dp else 1.dp,
                                            if (isToday) GoldBright else if (claimed) EmeraldBright else GoldPrimary.copy(alpha = 0.35f),
                                            RoundedCornerShape(10.dp)
                                        )
                                        .padding(2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            "D${day + 1}",
                                            color = if (isToday) ArenaVoid else GoldBright,
                                            fontFamily = RajdhaniFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        )
                                        if (claimed) {
                                            Icon(Icons.Default.CheckCircle, null, tint = EmeraldBright, modifier = Modifier.size(16.dp))
                                        } else {
                                            Text("${coins / 1000}K", color = if (isToday) ArenaVoid else IvoryText, fontFamily = RajdhaniFont, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                            Text("+$gems💎", color = if (isToday) ArenaVoid else GemCyan, fontFamily = RajdhaniFont, fontSize = 9.sp)
                                        }
                                    }
                                }
                            }
                        }

                        GoldenActionButton(
                            text = if (state.canClaimDaily) strings.claim else strings.claimed,
                            enabled = state.canClaimDaily,
                            modifier = Modifier.fillMaxWidth(0.75f),
                            testTag = "claim_daily_reward_button",
                            onClick = onClaimDaily
                        )
                    }
                }

                // Optional Rewarded Video Ad for +1,500 Gold (never mandatory)
                if (onWatchRewardedAd != null && state.adPolicy.rewardedEnabled) {
                    val remaining = (state.adPolicy.dailyRewardedCap - state.adPolicy.rewardedTodayCount).coerceAtLeast(0)
                    LuxuryCard(modifier = Modifier.fillMaxWidth(), borderColors = listOf(EmeraldBright, GoldPrimary)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.MonetizationOn, null, tint = GoldBright, modifier = Modifier.size(34.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (strings.isRtl) "ذهب مجاني (إعلان اختياري)" else "Free Gold (Optional Ad)",
                                    color = GoldBright,
                                    fontFamily = CairoFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = if (strings.isRtl) "+1,500 عملة • المتبقي اليوم: $remaining" else "+1,500 Coins • Left today: $remaining",
                                    color = IvoryText,
                                    fontFamily = RajdhaniFont,
                                    fontSize = 12.sp
                                )
                            }
                            GoldenActionButton(
                                text = if (strings.isRtl) "مشاهدة" else "Watch",
                                enabled = remaining > 0,
                                isGreen = true,
                                testTag = "daily_watch_ad_button",
                                onClick = onWatchRewardedAd
                            )
                        }
                    }
                }

                // Reward Chests (Free / Gold / Diamond)
                Text(
                    text = strings.chests,
                    color = GoldBright,
                    fontFamily = CairoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChestCard(
                        title = if (strings.isRtl) "مجاني" else "Free",
                        reward = "3K + 15💎",
                        cost = if (state.canClaimFreeChest) "FREE" else "4h",
                        accent = EmeraldBright,
                        enabled = state.canClaimFreeChest,
                        modifier = Modifier.weight(1f),
                        testTag = "chest_free_button",
                        onClick = { onOpenChest("FREE") }
                    )
                    ChestCard(
                        title = if (strings.isRtl) "ذهبي" else "Gold",
                        reward = "22K + 45💎",
                        cost = "15K",
                        accent = GoldPrimary,
                        enabled = state.player.coins >= 15_000L,
                        modifier = Modifier.weight(1f),
                        testTag = "chest_gold_button",
                        onClick = { onOpenChest("GOLD") }
                    )
                    ChestCard(
                        title = if (strings.isRtl) "ماسي" else "Diamond",
                        reward = "65K + 25💎",
                        cost = "80💎",
                        accent = GemCyan,
                        enabled = state.player.gems >= 80L,
                        modifier = Modifier.weight(1f),
                        testTag = "chest_diamond_button",
                        onClick = { onOpenChest("DIAMOND") }
                    )
                }

                // Daily & Weekly Missions
                Text(
                    text = strings.missions,
                    color = GoldBright,
                    fontFamily = CairoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                GameCatalog.missions.forEach { m ->
                    val prog = state.missions[m.id]
                    val current = prog?.progress ?: 0
                    val claimed = prog?.claimed == true
                    val canClaim = !claimed && current >= m.target
                    LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (strings.isRtl) m.titleAr else m.titleEn,
                                    color = IvoryText,
                                    fontFamily = CairoFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(ArenaVoid)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth((current.toFloat() / m.target).coerceIn(0f, 1f))
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Brush.horizontalGradient(listOf(GoldPrimary, EmeraldBright)))
                                    )
                                }
                                Text(
                                    text = "$current / ${m.target}  •  +${m.rewardCoins} 🪙  +${m.rewardGems} 💎",
                                    color = MutedBlueText,
                                    fontFamily = RajdhaniFont,
                                    fontSize = 11.sp
                                )
                            }
                            GoldenActionButton(
                                text = if (claimed) "✓" else strings.claim,
                                enabled = canClaim,
                                isGreen = canClaim,
                                testTag = "claim_mission_${m.id}",
                                onClick = { onClaimMission(m.id) }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun ChestCard(
    title: String,
    reward: String,
    cost: String,
    accent: Color,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    testTag: String,
    onClick: () -> Unit
) {
    LuxuryCard(
        modifier = modifier,
        borderColors = listOf(accent, GoldDeep)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(Icons.Default.Inventory2, contentDescription = title, tint = accent, modifier = Modifier.size(34.dp))
            Text(title, color = IvoryText, fontFamily = CairoFont, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(reward, color = GoldBright, fontFamily = RajdhaniFont, fontWeight = FontWeight.Bold, fontSize = 11.sp, textAlign = TextAlign.Center)
            GoldenActionButton(
                text = cost,
                enabled = enabled,
                isGreen = cost == "FREE",
                modifier = Modifier.fillMaxWidth(),
                testTag = testTag,
                onClick = onClick
            )
        }
    }
}
