package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.i18n.UiStrings
import com.example.data.model.AppLanguage
import com.example.data.model.GraphicsQuality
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
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedBlueText
import com.example.ui.theme.RubyRed

@Composable
fun SettingsScreen(
    state: AppUiState,
    strings: UiStrings,
    onBack: () -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onAudioChange: (musicOn: Boolean?, musicVol: Float?, sfxOn: Boolean?, sfxVol: Float?, vib: Boolean?, ambientOn: Boolean?, ambientVol: Float?) -> Unit,
    onGameplayChange: (graphics: GraphicsQuality?, aimGuide: Boolean?) -> Unit,
    onResetProgress: () -> Unit,
    onAccessibilityChange: (leftHanded: Boolean?, reducedMotion: Boolean?) -> Unit = { _, _ -> },
    onCameraSensitivityChange: (Float) -> Unit = {},
    onSubmitSupport: (reason: String, details: String) -> Unit = { _, _ -> },
    onDeleteAccount: () -> Unit = {},
    onOpenPrivacyConsent: () -> Unit = {},
    onOpenOwnerDashboard: () -> Unit = {}
) {
    BackHandler(onBack = onBack)
    var confirmReset by remember { mutableStateOf(false) }
    var confirmDeleteAccount by remember { mutableStateOf(false) }
    var supportNote by remember { mutableStateOf("") }

    LuxuryBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 760.dp)
                .align(Alignment.Center)
        ) {
            GoldRibbonHeader(title = strings.settings, onBack = onBack)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp)
                    .windowInsetsPadding(WindowInsets.navigationBars),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Audio Panel matching reference bottom-right!
                LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Music Slider
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.MusicNote, null, tint = GoldBright, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.music, color = IvoryText, fontFamily = CairoFont, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Switch(
                                checked = state.player.musicEnabled,
                                onCheckedChange = { onAudioChange(it, null, null, null, null, null, null) },
                                colors = SwitchDefaults.colors(checkedThumbColor = GoldBright, checkedTrackColor = EmeraldBright),
                                modifier = Modifier.testTag("settings_music_switch")
                            )
                        }
                        Slider(
                            value = state.player.musicVolume,
                            onValueChange = { onAudioChange(null, it, null, null, null, null, null) },
                            colors = SliderDefaults.colors(thumbColor = GoldBright, activeTrackColor = GoldPrimary, inactiveTrackColor = ArenaVoid)
                        )

                        // SFX Slider
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, null, tint = GoldBright, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.sfx, color = IvoryText, fontFamily = CairoFont, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Switch(
                                checked = state.player.sfxEnabled,
                                onCheckedChange = { onAudioChange(null, null, it, null, null, null, null) },
                                colors = SwitchDefaults.colors(checkedThumbColor = GoldBright, checkedTrackColor = EmeraldBright),
                                modifier = Modifier.testTag("settings_sfx_switch")
                            )
                        }
                        Slider(
                            value = state.player.sfxVolume,
                            onValueChange = { onAudioChange(null, null, null, it, null, null, null) },
                            colors = SliderDefaults.colors(thumbColor = GoldBright, activeTrackColor = GoldPrimary, inactiveTrackColor = ArenaVoid)
                        )

                        // Ambient Salon Audio Channel
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = if (strings.isRtl) "أجواء الصالة (صوت محيطي)" else "Salon Ambience",
                                color = IvoryText,
                                fontFamily = CairoFont,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = state.player.ambientEnabled,
                                onCheckedChange = { onAudioChange(null, null, null, null, null, it, null) },
                                colors = SwitchDefaults.colors(checkedThumbColor = GoldBright, checkedTrackColor = EmeraldBright),
                                modifier = Modifier.testTag("settings_ambient_switch")
                            )
                        }
                        Slider(
                            value = state.player.ambientVolume,
                            onValueChange = { onAudioChange(null, null, null, null, null, null, it) },
                            colors = SliderDefaults.colors(thumbColor = GoldBright, activeTrackColor = GoldPrimary, inactiveTrackColor = ArenaVoid)
                        )

                        // Vibration toggle
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text(strings.vibration, color = IvoryText, fontFamily = CairoFont, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Switch(
                                checked = state.player.vibrationEnabled,
                                onCheckedChange = { onAudioChange(null, null, null, null, it, null, null) },
                                colors = SwitchDefaults.colors(checkedThumbColor = GoldBright, checkedTrackColor = EmeraldBright)
                            )
                        }
                    }
                }

                // Language Switch (العربية RTL / English LTR)
                LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Language, null, tint = GoldBright, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.language, color = GoldBright, fontFamily = CairoFont, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AppLanguage.entries.forEach { lang ->
                                val active = state.language == lang
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (active) Brush.verticalGradient(listOf(GoldBright, GoldPrimary)) else Brush.verticalGradient(listOf(ArenaPanelMid, ArenaPanelDark)))
                                        .border(1.5.dp, if (active) GoldBright else GoldPrimary.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                        .clickable { onLanguageChange(lang) }
                                        .testTag("settings_lang_${lang.code}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = lang.displayName,
                                        color = if (active) ArenaVoid else IvoryText,
                                        fontFamily = CairoFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // Graphics Quality & Aim Guide
                LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(strings.graphics, color = GoldBright, fontFamily = CairoFont, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            GraphicsQuality.entries.forEach { q ->
                                val active = state.graphics == q
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (active) Brush.verticalGradient(listOf(GoldBright, GoldPrimary)) else Brush.verticalGradient(listOf(ArenaPanelMid, ArenaPanelDark)))
                                        .border(1.2.dp, if (active) GoldBright else GoldPrimary.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                        .clickable { onGameplayChange(q, null) }
                                        .testTag("settings_graphics_${q.name.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (strings.isRtl) q.labelAr else q.labelEn,
                                        color = if (active) ArenaVoid else IvoryText,
                                        fontFamily = CairoFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text(strings.aimGuide, color = IvoryText, fontFamily = CairoFont, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Switch(
                                checked = state.player.aimGuideEnabled,
                                onCheckedChange = { onGameplayChange(null, it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = GoldBright, checkedTrackColor = EmeraldBright)
                            )
                        }
                    }
                }

                // Accessibility & Ergonomics (Left-Handed Controls & Reduced Motion)
                LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (strings.isRtl) "إمكانية الوصول والتحكم" else "Accessibility & Controls",
                            color = GoldBright,
                            fontFamily = CairoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = if (strings.isRtl) "وضع اليد اليسرى" else "Left-Handed Controls",
                                color = IvoryText,
                                fontFamily = CairoFont,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = state.player.leftHandedMode,
                                onCheckedChange = { onAccessibilityChange(it, null) },
                                colors = SwitchDefaults.colors(checkedThumbColor = GoldBright, checkedTrackColor = EmeraldBright),
                                modifier = Modifier.testTag("settings_left_handed_switch")
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = if (strings.isRtl) "تقليل المؤثرات الحركية" else "Reduced Motion",
                                color = IvoryText,
                                fontFamily = CairoFont,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = state.player.reducedMotion,
                                onCheckedChange = { onAccessibilityChange(null, it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = GoldBright, checkedTrackColor = EmeraldBright)
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = if (strings.isRtl) "حساسية حركة الكاميرا 3D" else "3D Camera Sensitivity",
                                color = IvoryText,
                                fontFamily = CairoFont,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${"%.1f".format(state.player.cameraSensitivity)}x",
                                color = GoldBright,
                                fontFamily = CairoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                        Slider(
                            value = state.player.cameraSensitivity,
                            valueRange = 0.4f..2.0f,
                            onValueChange = onCameraSensitivityChange,
                            colors = SliderDefaults.colors(thumbColor = GoldBright, activeTrackColor = GoldPrimary, inactiveTrackColor = ArenaVoid),
                            modifier = Modifier.testTag("settings_camera_sensitivity_slider")
                        )
                    }
                }

                // Safety, Fair Play, Privacy & Support Ticket
                LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (strings.isRtl) "الأمان والخصوصية والدعم الفني" else "Safety, Privacy & Support",
                            color = GoldBright,
                            fontFamily = CairoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = if (strings.isRtl) {
                                "الخصوصية: يتم حفظ حسابك بأمان وحماية بياناتك دون مشاركة أو رهانات مالية. القواعد العادلة تمنع أي أفضلية للعصي المدفوعة في المنافسات. المحظورون: ${state.blockedPlayers.size}"
                            } else {
                                "Privacy & Fair Play: Zero real-money wagering, zero pay-to-win stats in ranked play, cloud-protected profiles, and safe preset chat. Blocked: ${state.blockedPlayers.size}"
                            },
                            color = MutedBlueText,
                            fontFamily = CairoFont,
                            fontSize = 11.sp
                        )
                        androidx.compose.material3.OutlinedTextField(
                            value = supportNote,
                            onValueChange = { if (it.length <= 240) supportNote = it },
                            label = { Text(if (strings.isRtl) "إرسال بلاغ أو رسالة للدعم" else "Send Support / Safety Report", fontFamily = CairoFont, fontSize = 12.sp) },
                            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = GoldBright,
                                unfocusedBorderColor = GoldPrimary.copy(alpha = 0.45f),
                                focusedTextColor = IvoryText,
                                unfocusedTextColor = IvoryText
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("settings_support_input")
                        )
                        GoldenActionButton(
                            text = if (strings.isRtl) "إرسال للدعم" else "Submit Report",
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "settings_support_submit",
                            onClick = {
                                if (supportNote.trim().isNotEmpty()) {
                                    onSubmitSupport("SUPPORT_OR_SAFETY", supportNote.trim())
                                    supportNote = ""
                                }
                            }
                        )
                    }
                }

                // Local Performance & Session Diagnostics
                LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                    val started = state.player.totalMatchesStarted.coerceAtLeast(state.player.totalMatchesCompleted)
                    val completed = state.player.totalMatchesCompleted
                    val rate = if (started == 0) 100 else (completed * 100 / started).coerceIn(0, 100)
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (strings.isRtl) "تحليلات الجلسة والأداء (محلياً)" else "Local Analytics & Health",
                            color = GoldBright,
                            fontFamily = CairoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Matches: $started started • $completed completed ($rate%) • Highlights: ${state.highlights.size}",
                            color = MutedBlueText,
                            fontFamily = CairoFont,
                            fontSize = 11.sp
                        )
                    }
                }

                // Ads Privacy, Consent & Owner Dashboard
                LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (strings.isRtl) "الخصوصية وإدارة الإعلانات" else "Ad Privacy & Owner Controls",
                            color = GoldBright,
                            fontFamily = CairoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = if (strings.isRtl) {
                                "حالة الإعلانات: وضع الاختبار الرسمي (Google Test IDs) • إعلانات غير مخصّصة: ${if (state.adPolicy.nonPersonalizedAds) "مفعّل" else "معطّل"}"
                            } else {
                                "Ads Mode: Official Google TEST IDs • Non-Personalized: ${if (state.adPolicy.nonPersonalizedAds) "ON" else "OFF"}"
                            },
                            color = MutedBlueText,
                            fontFamily = CairoFont,
                            fontSize = 11.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GoldenActionButton(
                                text = if (strings.isRtl) "الخصوصية والموافقة" else "Ad Privacy",
                                modifier = Modifier.weight(1f),
                                testTag = "settings_ad_privacy_button",
                                onClick = onOpenPrivacyConsent
                            )
                            GoldenActionButton(
                                text = if (strings.isRtl) "لوحة المالك" else "Owner Panel",
                                isGreen = true,
                                modifier = Modifier.weight(1f),
                                testTag = "settings_owner_dashboard_button",
                                onClick = onOpenOwnerDashboard
                            )
                        }
                    }
                }

                // Reset Local Data & Full Account Deletion (Play Policy Compliant)
                LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (strings.isRtl) "إدارة الحساب والبيانات" else "Account & Data Management",
                            color = MutedBlueText,
                            fontFamily = CairoFont,
                            fontSize = 13.sp
                        )
                        if (!confirmReset) {
                            GoldenActionButton(
                                text = if (strings.isRtl) "إعادة ضبط التقدم المحلي" else "Reset Local Progress",
                                leadingIcon = Icons.Default.RestartAlt,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "settings_reset_button",
                                onClick = { confirmReset = true }
                            )
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GoldenActionButton(
                                    text = if (strings.isRtl) "تأكيد الحذف" else "Confirm Reset",
                                    modifier = Modifier.weight(1f),
                                    testTag = "settings_reset_confirm",
                                    onClick = { onResetProgress(); confirmReset = false }
                                )
                                GoldenActionButton(
                                    text = if (strings.isRtl) "إلغاء" else "Cancel",
                                    isGreen = true,
                                    modifier = Modifier.weight(1f),
                                    testTag = "settings_reset_cancel",
                                    onClick = { confirmReset = false }
                                )
                            }
                        }
                        if (!confirmDeleteAccount) {
                            GoldenActionButton(
                                text = if (strings.isRtl) "حذف الحساب والبيانات نهائياً" else "Delete Account & Cloud Data",
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "settings_delete_account_button",
                                onClick = { confirmDeleteAccount = true }
                            )
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GoldenActionButton(
                                    text = if (strings.isRtl) "نعم، احذف نهائياً" else "Yes, Delete All",
                                    modifier = Modifier.weight(1f),
                                    testTag = "settings_delete_account_confirm",
                                    onClick = { onDeleteAccount(); confirmDeleteAccount = false }
                                )
                                GoldenActionButton(
                                    text = if (strings.isRtl) "تراجع" else "Keep Account",
                                    isGreen = true,
                                    modifier = Modifier.weight(1f),
                                    onClick = { confirmDeleteAccount = false }
                                )
                            }
                        }
                    }
                }

                // Dedicated About the Game card
                LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (strings.isRtl) "حول اللعبة" else "About the Game",
                            color = GoldBright,
                            fontFamily = CairoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Version 2.0 • Carrom & Billiards",
                            color = if (state.isSignedIn) EmeraldBright else MutedBlueText,
                            fontFamily = CairoFont,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "إعداد وتطوير صادق الظاهري",
                            color = GoldBright,
                            fontFamily = CairoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            modifier = Modifier.testTag("developer_credit_about")
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}
