package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.i18n.UiStrings
import com.example.ui.components.GoldenActionButton
import com.example.ui.components.LuxuryCard
import com.example.ui.theme.ArenaVoid
import com.example.ui.theme.CairoFont
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedBlueText

@Composable
fun AdPrivacyDialog(
    strings: UiStrings,
    nonPersonalizedAds: Boolean,
    privacyOptionsRequired: Boolean,
    onToggleNonPersonalized: (Boolean) -> Unit,
    onOpenUmpOptions: () -> Unit,
    onAcceptAndClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        LuxuryCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ad_privacy_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.PrivacyTip, null, tint = GoldBright, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (strings.isRtl) "سياسة الخصوصية وموافقة الإعلانات" else "Privacy Policy & Ad Consent",
                        color = GoldBright,
                        fontFamily = CairoFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ArenaVoid.copy(alpha = 0.75f))
                        .border(1.dp, GoldPrimary.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = if (strings.isRtl) {
                            "• تستخدم اللعبة خدمة Google AdMob لعرض إعلانات اختيارية (مكافأة) وإعلانات بانر في القوائم والمتجر وإعلانات بينية محدودة بعد المباريات غير المتصلة فقط.\n" +
                                "• لا تظهر أي إعلانات أثناء التصويب أو اللعب أو المباريات الجماعية الأونلاين.\n" +
                                "• لا تُمنح أي عملات مقابل النقر على الإعلانات، ومشاهدة الإعلانات ليست إجبارية.\n" +
                                "• في الوضع الحالي، جميع المعرفات هي معرفات اختبار رسمية من Google ولا يتم تحقيق دخل حقيقي قبل ربط حساب AdMob.\n" +
                                "• يمكنك تعطيل الإعلانات المخصّصة في أي وقت أو حذف بيانات حسابك بالكامل من الإعدادات."
                        } else {
                            "• This app uses Google AdMob for optional rewarded ads, banners on menus/shop only, and rate-limited interstitials between offline matches.\n" +
                                "• Zero ads ever appear during aiming, active gameplay, or online multiplayer.\n" +
                                "• Clicking ads never grants currency, and watching ads is strictly optional.\n" +
                                "• Currently running strictly with official Google TEST ad IDs (no real ad revenue).\n" +
                                "• You can switch to non-personalized ads anytime or delete your account data in Settings."
                        },
                        color = IvoryText,
                        fontFamily = CairoFont,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (strings.isRtl) "إعلانات غير مخصّصة (NPA)" else "Non-Personalized Ads (NPA)",
                            color = IvoryText,
                            fontFamily = CairoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = if (strings.isRtl) "إيقاف التخصيص حسب الاهتمامات" else "Opt out of personalized targeting",
                            color = MutedBlueText,
                            fontFamily = CairoFont,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = nonPersonalizedAds,
                        onCheckedChange = onToggleNonPersonalized,
                        colors = SwitchDefaults.colors(checkedThumbColor = GoldBright, checkedTrackColor = EmeraldBright),
                        modifier = Modifier.testTag("privacy_npa_switch")
                    )
                }

                if (privacyOptionsRequired) {
                    GoldenActionButton(
                        text = if (strings.isRtl) "إدارة موافقة Google (UMP)" else "Google Privacy Choices (UMP)",
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "privacy_ump_button",
                        onClick = onOpenUmpOptions
                    )
                }

                Spacer(Modifier.height(4.dp))
                GoldenActionButton(
                    text = if (strings.isRtl) "حفظ وموافقة" else "Save & Continue",
                    isGreen = true,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "privacy_accept_button",
                    onClick = onAcceptAndClose
                )
            }
        }
    }
}
