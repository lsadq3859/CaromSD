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
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.example.core.ads.AdConfig
import com.example.core.ads.AdFormat
import com.example.data.i18n.UiStrings
import com.example.data.local.AdPolicyEntity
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
import com.example.ui.theme.RubyRed
import java.util.Locale

@Composable
fun OwnerAdDashboardScreen(
    state: AppUiState,
    strings: UiStrings,
    onBack: () -> Unit,
    onUpdatePolicy: (AdPolicyEntity) -> Unit,
    onClearAdLogs: () -> Unit
) {
    BackHandler(onBack = onBack)

    val policy = state.adPolicy
    val events = state.adEvents

    val impressions = events.count { it.eventType == "IMPRESSION" }
    val rewardedDone = events.count { it.eventType == "REWARDED_COMPLETE" }
    val clicks = events.count { it.eventType == "CLICK" }
    val blockedCount = events.count { it.eventType == "BLOCKED" }
    val bannerCount = events.count { it.format == AdFormat.BANNER.name && it.eventType == "IMPRESSION" }
    val interstitialCount = events.count { it.format == AdFormat.INTERSTITIAL.name && it.eventType == "IMPRESSION" }
    val rewardedImprCount = events.count { it.format == AdFormat.REWARDED.name && it.eventType == "IMPRESSION" }
    val testEstUsd = events.sumOf { it.estimatedTestMicros } / 1_000_000.0
    val coinsGrantedViaAds = events.sumOf { it.rewardCoinsGranted }

    // Country breakdown across local player + cloud leaderboard + ad events
    val countryCounts = mutableMapOf<String, Int>()
    events.filter { it.eventType == "IMPRESSION" }.forEach {
        val cc = it.countryCode.ifBlank { state.player.countryCode }
        countryCounts[cc] = (countryCounts[cc] ?: 0) + 1
    }
    if (countryCounts.isEmpty()) {
        countryCounts[state.player.countryCode] = 0
    }
    val topCountries = countryCounts.entries.sortedByDescending { it.value }.take(6)
    val maxCountry = (topCountries.maxOfOrNull { it.value } ?: 1).coerceAtLeast(1)
    val activePlayersCount = (1 + state.leaderboard.size).coerceAtLeast(1)

    LuxuryBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 780.dp)
                .align(Alignment.Center)
        ) {
            GoldRibbonHeader(
                title = if (strings.isRtl) "لوحة تحكم المالك والإعلانات" else "Owner Ad Dashboard",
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
                // Honest Test Mode Disclosure Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF3E2A08))
                        .border(1.5.dp, GoldBright, RoundedCornerShape(14.dp))
                        .padding(12.dp)
                        .testTag("owner_test_mode_banner")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Security, null, tint = GoldBright, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (strings.isRtl) "وضع الاختبار مفعّل (Test Ads Only)" else "TEST MODE ACTIVE (Official Google Test IDs)",
                                color = GoldBright,
                                fontFamily = CairoFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = if (strings.isRtl) {
                                    "الأرباح الحقيقية الحالية: $0.00. لا تتحقق أرباح فعلية إلا بعد ربط حساب AdMob واعتماد التطبيق في Google Play."
                                } else {
                                    "Real revenue right now: $0.00. Live earnings only begin after linking & approving your Google AdMob account."
                                },
                                color = IvoryText,
                                fontFamily = CairoFont,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                // KPI Grid
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiCard(
                        icon = Icons.Default.MonetizationOn,
                        title = if (strings.isRtl) "أرباح حقيقية" else "Real Revenue",
                        value = "$0.00",
                        sub = if (strings.isRtl) "تقديري اختباري: $${String.format(Locale.US, "%.4f", testEstUsd)}" else "Test Est: $${String.format(Locale.US, "%.4f", testEstUsd)}",
                        accent = EmeraldBright,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        icon = Icons.Default.Visibility,
                        title = if (strings.isRtl) "إجمالي المشاهدات" else "Impressions",
                        value = "$impressions",
                        sub = if (strings.isRtl) "مكتمل: $rewardedDone • نقرات: $clicks" else "Done: $rewardedDone • Clicks: $clicks",
                        accent = GoldBright,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiCard(
                        icon = Icons.Default.Groups,
                        title = if (strings.isRtl) "اللاعبون" else "Players",
                        value = "$activePlayersCount",
                        sub = if (strings.isRtl) "عملات المكافآت: $coinsGrantedViaAds" else "Ad coins: $coinsGrantedViaAds",
                        accent = GemCyan,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        icon = Icons.Default.Security,
                        title = if (strings.isRtl) "حظر التكرار" else "Blocked Fraud",
                        value = "$blockedCount",
                        sub = if (strings.isRtl) "صفر عملات مقابل النقر" else "0 coins per click",
                        accent = RubyRed,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Breakdown by Ad Format
                LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Analytics, null, tint = GoldBright, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (strings.isRtl) "توزيع أنواع الإعلانات" else "Ad Format Breakdown",
                                color = GoldBright,
                                fontFamily = CairoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                        val maxFmt = maxOf(bannerCount, interstitialCount, rewardedImprCount, 1)
                        FormatBar(if (strings.isRtl) "بانر (القوائم والمتجر)" else "Banner (Menus/Shop)", bannerCount, maxFmt, GemCyan)
                        FormatBar(if (strings.isRtl) "بيني (بين المباريات أوفلاين)" else "Interstitial (Offline)", interstitialCount, maxFmt, GoldBright)
                        FormatBar(if (strings.isRtl) "مكافأة (اختياري)" else "Rewarded (Opt-in)", rewardedImprCount, maxFmt, EmeraldBright)
                    }
                }

                // Breakdown by Country
                LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Public, null, tint = GemCyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (strings.isRtl) "توزيع الدول (محلي)" else "Country Breakdown",
                                color = GoldBright,
                                fontFamily = CairoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                        topCountries.forEach { (cc, count) ->
                            FormatBar(cc, count, maxCountry, GoldPrimary)
                        }
                    }
                }

                // Owner Ad Controls (Toggle Formats + Frequency Capping)
                LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (strings.isRtl) "التحكم في الإعلانات والتكرار" else "Ad Controls & Frequency Caps",
                            color = GoldBright,
                            fontFamily = CairoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        ToggleLine(
                            label = if (strings.isRtl) "إعلانات البانر (القوائم والمتجر فقط)" else "Banner Ads (Home & Shop Only)",
                            checked = policy.bannerEnabled,
                            testTag = "owner_toggle_banner"
                        ) { onUpdatePolicy(policy.copy(bannerEnabled = it)) }

                        ToggleLine(
                            label = if (strings.isRtl) "الإعلانات البينية (بين المباريات)" else "Interstitial Ads (Between Offline Matches)",
                            checked = policy.interstitialEnabled,
                            testTag = "owner_toggle_interstitial"
                        ) { onUpdatePolicy(policy.copy(interstitialEnabled = it)) }

                        ToggleLine(
                            label = if (strings.isRtl) "إعلانات المكافأة (الذهب والمضاعفة)" else "Rewarded Ads (Gold & 2x Win)",
                            checked = policy.rewardedEnabled,
                            testTag = "owner_toggle_rewarded"
                        ) { onUpdatePolicy(policy.copy(rewardedEnabled = it)) }

                        Text(
                            text = if (strings.isRtl) {
                                "إعلان بيني كل ${policy.interstitialEveryNMatches} مباريات أوفلاين"
                            } else {
                                "Interstitial every ${policy.interstitialEveryNMatches} offline matches"
                            },
                            color = IvoryText,
                            fontFamily = CairoFont,
                            fontSize = 13.sp
                        )
                        Slider(
                            value = policy.interstitialEveryNMatches.toFloat(),
                            valueRange = 1f..6f,
                            steps = 4,
                            onValueChange = { onUpdatePolicy(policy.copy(interstitialEveryNMatches = it.toInt())) },
                            colors = SliderDefaults.colors(thumbColor = GoldBright, activeTrackColor = GoldPrimary, inactiveTrackColor = ArenaVoid),
                            modifier = Modifier.testTag("owner_freq_slider")
                        )

                        Text(
                            text = if (strings.isRtl) {
                                "الفاصل الزمني الأدنى: ${policy.interstitialCooldownSec} ثانية"
                            } else {
                                "Min cooldown: ${policy.interstitialCooldownSec}s"
                            },
                            color = IvoryText,
                            fontFamily = CairoFont,
                            fontSize = 13.sp
                        )
                        Slider(
                            value = policy.interstitialCooldownSec.toFloat(),
                            valueRange = 30f..240f,
                            steps = 6,
                            onValueChange = { onUpdatePolicy(policy.copy(interstitialCooldownSec = it.toInt())) },
                            colors = SliderDefaults.colors(thumbColor = GoldBright, activeTrackColor = GoldPrimary, inactiveTrackColor = ArenaVoid)
                        )

                        Text(
                            text = if (strings.isRtl) {
                                "الحد اليومي لإعلانات المكافأة: ${policy.dailyRewardedCap} / يوم (${policy.rewardedTodayCount} مستخدم اليوم)"
                            } else {
                                "Daily rewarded cap: ${policy.dailyRewardedCap}/day (${policy.rewardedTodayCount} used today)"
                            },
                            color = IvoryText,
                            fontFamily = CairoFont,
                            fontSize = 13.sp
                        )
                        Slider(
                            value = policy.dailyRewardedCap.toFloat(),
                            valueRange = 3f..30f,
                            steps = 8,
                            onValueChange = { onUpdatePolicy(policy.copy(dailyRewardedCap = it.toInt())) },
                            colors = SliderDefaults.colors(thumbColor = EmeraldBright, activeTrackColor = EmeraldBright, inactiveTrackColor = ArenaVoid)
                        )

                        Text(
                            text = "App ID (Test): ${AdConfig.TEST_APP_ID}\nStatus: ${if (AdConfig.IS_LIVE_ACCOUNT_LINKED) "LIVE" else "SANDBOX TEST ONLY"}",
                            color = MutedBlueText,
                            fontFamily = RajdhaniFont,
                            fontSize = 11.sp
                        )

                        GoldenActionButton(
                            text = if (strings.isRtl) "تصفير سجل الاختبار المحلي" else "Reset Local Test Metrics",
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "owner_reset_metrics_button",
                            onClick = onClearAdLogs
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun KpiCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    LuxuryCard(modifier = modifier, borderColors = listOf(accent.copy(alpha = 0.8f), GoldPrimary.copy(alpha = 0.4f))) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text(title, color = MutedBlueText, fontFamily = CairoFont, fontSize = 11.sp, maxLines = 1)
            }
            Text(value, color = accent, fontFamily = RajdhaniFont, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)
            Text(sub, color = IvoryText.copy(alpha = 0.82f), fontFamily = CairoFont, fontSize = 10.sp, maxLines = 1)
        }
    }
}

@Composable
private fun FormatBar(label: String, count: Int, maxCount: Int, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = IvoryText, fontFamily = CairoFont, fontSize = 12.sp)
            Text("$count", color = color, fontFamily = RajdhaniFont, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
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
                    .fillMaxWidth((count.toFloat() / maxCount.coerceAtLeast(1)).coerceIn(0.02f, 1f))
                    .clip(RoundedCornerShape(4.dp))
                    .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.65f), color)))
            )
        }
    }
}

@Composable
private fun ToggleLine(label: String, checked: Boolean, testTag: String, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, color = IvoryText, fontFamily = CairoFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedThumbColor = GoldBright, checkedTrackColor = EmeraldBright),
            modifier = Modifier.testTag(testTag)
        )
    }
}
