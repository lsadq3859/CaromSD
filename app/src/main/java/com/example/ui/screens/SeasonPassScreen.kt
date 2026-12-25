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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Event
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
import com.example.ui.AppUiState
import com.example.ui.components.GoldRibbonHeader
import com.example.ui.components.GoldenActionButton
import com.example.ui.components.LuxuryBackground
import com.example.ui.components.LuxuryCard
import com.example.ui.theme.ArenaVoid
import com.example.ui.theme.CairoFont
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.GemCyan
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedBlueText
import com.example.ui.theme.RajdhaniFont

@Composable
fun SeasonPassScreen(
    state: AppUiState,
    strings: UiStrings,
    onBack: () -> Unit,
    onClaimFreeTier: (Int) -> Unit
) {
    BackHandler(onBack = onBack)
    val p = state.player
    val maxXp = ExpansionCatalog.seasonPassTiers.last().requiredXp
    val remoteCfg = state.liveConfig
    val seasonTitle = if (strings.isRtl) {
        remoteCfg?.seasonTitleAr ?: "الموسم 1: تحدي الأبطال"
    } else {
        remoteCfg?.seasonTitleEn ?: "Season 1: Champions Challenge"
    }

    LuxuryBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 760.dp)
                .align(Alignment.Center)
        ) {
            GoldRibbonHeader(
                title = if (strings.isRtl) "تذكرة الموسم والفعاليات" else "Season Pass & Events",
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
                // Season Progress Header (Fair Play — cosmetic only!)
                LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(seasonTitle, color = GoldBright, fontFamily = CairoFont, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Verified, null, tint = EmeraldBright, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (strings.isRtl) "جوائز تجميلية فقط — بدون أي أفضلية تنافسية للمشتريات" else "Cosmetic rewards only — zero pay-to-win stats",
                                color = EmeraldBright,
                                fontFamily = CairoFont,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(ArenaVoid)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth((p.seasonXp.toFloat() / maxXp).coerceIn(0f, 1f))
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Brush.horizontalGradient(listOf(GemCyan, GoldBright)))
                            )
                        }
                        Text(
                            text = "Season XP: ${p.seasonXp} / $maxXp  •  ${if (strings.isRtl) "المستلم: ${p.seasonClaimedFreeTier}/20" else "Claimed: ${p.seasonClaimedFreeTier}/20"}",
                            color = MutedBlueText,
                            fontFamily = RajdhaniFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }

                // Remote-ready Limited Time Live Events
                Text(
                    text = if (strings.isRtl) "الفعاليات الحية المحدودة" else "Limited-Time Live Events",
                    color = GoldBright,
                    fontFamily = CairoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                ExpansionCatalog.defaultLiveEvents.forEachIndexed { idx, ev ->
                    val title = if (idx == 0 && remoteCfg != null) {
                        if (strings.isRtl) remoteCfg.eventTitleAr else remoteCfg.eventTitleEn
                    } else {
                        if (strings.isRtl) ev.titleAr else ev.titleEn
                    }
                    LuxuryCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColors = listOf(Color(ev.accentHex), GoldPrimary)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Event, null, tint = Color(ev.accentHex), modifier = Modifier.size(30.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(title, color = GoldBright, fontFamily = CairoFont, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(if (strings.isRtl) ev.subtitleAr else ev.subtitleEn, color = IvoryText.copy(alpha = 0.85f), fontFamily = CairoFont, fontSize = 11.sp)
                                Text("${ev.remainingLabel} • +${ev.rewardCoins}🪙 +${ev.rewardGems}💎", color = GemCyan, fontFamily = RajdhaniFont, fontSize = 12.sp)
                            }
                        }
                    }
                }

                // 20-Tier Dual Track (Free Claimable + Cosmetic Premium Preview)
                Text(
                    text = if (strings.isRtl) "مسارات جوائز الموسم (20 مستوى)" else "Season Reward Tracks (20 Tiers)",
                    color = GoldBright,
                    fontFamily = CairoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                ExpansionCatalog.seasonPassTiers.forEach { tier ->
                    val unlocked = p.seasonXp >= tier.requiredXp
                    val claimed = p.seasonClaimedFreeTier >= tier.tier
                    LuxuryCard(modifier = Modifier.fillMaxWidth().testTag("season_tier_${tier.tier}")) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (unlocked) GoldPrimary.copy(alpha = 0.25f) else ArenaVoid)
                                    .border(1.5.dp, if (unlocked) GoldBright else Color(0xFF424760), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("T${tier.tier}", color = GoldBright, fontFamily = RajdhaniFont, fontWeight = FontWeight.ExtraBold)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = (if (strings.isRtl) "مجاني: " else "Free: ") + (if (strings.isRtl) tier.freeLabelAr else tier.freeLabelEn),
                                    color = IvoryText,
                                    fontFamily = CairoFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = (if (strings.isRtl) "تجميلي مميز: " else "Cosmetic Pass: ") + (if (strings.isRtl) tier.premiumCosmeticAr else tier.premiumCosmeticEn),
                                    color = Color(tier.rarity.colorHex),
                                    fontFamily = CairoFont,
                                    fontSize = 11.sp
                                )
                                Text("${tier.requiredXp} XP", color = MutedBlueText, fontFamily = RajdhaniFont, fontSize = 11.sp)
                            }
                            if (claimed) {
                                Icon(Icons.Default.CheckCircle, null, tint = EmeraldBright, modifier = Modifier.size(26.dp))
                            } else if (unlocked) {
                                GoldenActionButton(
                                    text = if (strings.isRtl) "استلام" else "Claim",
                                    leadingIcon = Icons.Default.CardGiftcard,
                                    isGreen = true,
                                    testTag = "season_claim_${tier.tier}",
                                    onClick = { onClaimFreeTier(tier.tier) }
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}
