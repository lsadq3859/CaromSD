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
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.catalog.GameCatalog
import com.example.data.i18n.UiStrings
import com.example.data.model.RankTier
import com.example.data.remote.CloudPlayerGift
import com.example.ui.AppUiState
import com.example.ui.components.GoldRibbonHeader
import com.example.ui.components.GoldenActionButton
import com.example.ui.components.LuxuryBackground
import com.example.ui.components.LuxuryCard
import com.example.ui.components.RankCrestBadge
import com.example.ui.theme.ArenaPanelDark
import com.example.ui.theme.ArenaPanelMid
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
import com.example.ui.theme.RubyRed

@Composable
fun ProfileScreen(
    state: AppUiState,
    strings: UiStrings,
    onBack: () -> Unit,
    onSaveProfile: (String, String) -> Unit,
    onSyncCloud: () -> Unit,
    onOpenAuth: () -> Unit,
    onClaimGift: (CloudPlayerGift) -> Unit = {},
    onCopyPlayerId: (String) -> Unit = {}
) {
    BackHandler(onBack = onBack)
    val clipboard = LocalClipboardManager.current

    var nameInput by remember(state.player.username) { mutableStateOf(state.player.username) }
    var countryInput by remember(state.player.countryCode) { mutableStateOf(state.player.countryCode) }
    var tab by remember { mutableIntStateOf(0) }

    val p = state.player
    val totalMatches = p.wins + p.losses
    val winRate = if (totalMatches == 0) 0 else (p.wins * 100 / totalMatches)
    val currentTier = RankTier.fromRating(p.rating)
    val flags = listOf("EG" to "🇪🇬", "SA" to "🇸🇦", "AE" to "🇦🇪", "JO" to "🇯🇴", "MA" to "🇲🇦", "US" to "🇺🇸")

    LuxuryBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 760.dp)
                .align(Alignment.Center)
        ) {
            GoldRibbonHeader(title = strings.profile, onBack = onBack)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp)
                    .windowInsetsPadding(WindowInsets.navigationBars),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Hero Profile Card matching reference bottom-center!
                LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            val preview = if (LocalInspectionMode.current) painterResource(R.drawable.avatar_champion_default_1798152981225) else null
                            AsyncImage(
                                model = R.drawable.avatar_champion_default_1798152981225,
                                contentDescription = p.username,
                                placeholder = preview,
                                error = preview,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(86.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(2.5.dp, Brush.verticalGradient(listOf(GoldBright, GoldRich)), RoundedCornerShape(16.dp))
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "${p.username} ${flags.firstOrNull { it.first == p.countryCode }?.second ?: "🌍"}",
                                    color = GoldBright,
                                    fontFamily = CairoFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 20.sp
                                )
                                Text(
                                    text = "Lv.${p.level} • ${if (strings.isRtl) currentTier.labelAr else currentTier.labelEn}",
                                    color = Color(currentTier.colorHex),
                                    fontFamily = CairoFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(ArenaVoid)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth((p.xp / 5000f).coerceIn(0f, 1f))
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(Brush.horizontalGradient(listOf(GoldRich, GoldBright)))
                                    )
                                }
                                Text("${p.xp} / 5000 XP", color = MutedBlueText, fontFamily = RajdhaniFont, fontSize = 11.sp)
                            }
                        }

                        // Stats Panel matching reference (Wins, Win Rate, Global Rank)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(ArenaVoid.copy(alpha = 0.65f))
                                .border(1.dp, GoldPrimary.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatLine(Icons.Default.EmojiEvents, strings.wins, "${p.wins}", GoldBright)
                            StatLine(Icons.Default.Percent, strings.winRate, "$winRate%", EmeraldBright)
                            StatLine(Icons.Default.Public, strings.globalRank, "#${(5000 - p.rating).coerceAtLeast(1)}", GemCyan)
                            StatLine(Icons.Default.EmojiEvents, if (strings.isRtl) "تصنيف الكيرم / البلياردو" else "Carrom / Billiards ELO", "${p.carromRating} / ${p.billiardsRating}", GoldBright)
                            StatLine(Icons.Default.EmojiEvents, "Champion of Both", "${p.championPoints} CP", EmeraldBright)
                            p.activeClubName?.let { clubName ->
                                StatLine(Icons.Default.Public, if (strings.isRtl) "النادي" else "Club", clubName, GemCyan)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (strings.isRtl) "معرّف اللاعب (ID)" else "Player ID",
                                    color = MutedBlueText,
                                    fontFamily = CairoFont,
                                    fontSize = 13.sp
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = p.playerCode,
                                        color = GoldBright,
                                        fontFamily = RajdhaniFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(p.playerCode))
                                            onCopyPlayerId(p.playerCode)
                                        },
                                        modifier = Modifier.testTag("profile_copy_id_button")
                                    ) {
                                        Icon(
                                            Icons.Default.ContentCopy,
                                            contentDescription = "Copy Player ID",
                                            tint = GemCyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Bronze → Legend Rank Crest Strip matching reference!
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

                // Edit Username + Country + Cloud Sync
                LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { if (it.length <= 24) nameInput = it },
                            label = { Text(if (strings.isRtl) "اسم اللاعب" else "Player Name", fontFamily = CairoFont) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = GoldBright,
                                unfocusedBorderColor = GoldPrimary.copy(alpha = 0.5f),
                                focusedTextColor = IvoryText,
                                unfocusedTextColor = IvoryText,
                                focusedLabelColor = GoldBright,
                                unfocusedLabelColor = MutedBlueText
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            flags.forEach { (code, emoji) ->
                                val active = countryInput == code
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) GoldPrimary.copy(alpha = 0.25f) else ArenaVoid)
                                        .border(if (active) 2.dp else 1.dp, if (active) GoldBright else Color(0xFF39416B), RoundedCornerShape(10.dp))
                                        .clickable { countryInput = code },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(emoji, fontSize = 20.sp)
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GoldenActionButton(
                                text = if (strings.isRtl) "حفظ" else "Save",
                                leadingIcon = Icons.Default.Save,
                                isGreen = true,
                                modifier = Modifier.weight(1f),
                                testTag = "profile_save_button",
                                onClick = { onSaveProfile(nameInput, countryInput) }
                            )
                            GoldenActionButton(
                                text = if (state.isSignedIn) strings.cloudSynced else strings.signInGoogle,
                                leadingIcon = Icons.Default.CloudDone,
                                modifier = Modifier.weight(1f),
                                testTag = "profile_cloud_button",
                                onClick = { if (state.isSignedIn) onSyncCloud() else onOpenAuth() }
                            )
                        }
                        state.cloudMessage?.let {
                            Text(it, color = EmeraldBright, fontFamily = CairoFont, fontSize = 12.sp)
                        }
                    }
                }

                // Read-only Server-issued Gift Inbox
                LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CardGiftcard, null, tint = GoldBright, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (strings.isRtl) "صندوق الهدايا الرسمية" else "Official Gift Inbox",
                                color = GoldBright,
                                fontFamily = CairoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                        if (state.gifts.isEmpty()) {
                            Text(
                                text = if (strings.isRtl) {
                                    "لا توجد هدايا معلّقة حالياً. الهدايا المرسلة من الإدارة تظهر هنا تلقائياً عند تسجيل الدخول بـ Google."
                                } else {
                                    "No pending gifts. Server-issued gifts appear here automatically when signed in with Google."
                                },
                                color = MutedBlueText,
                                fontFamily = CairoFont,
                                fontSize = 12.sp
                            )
                        } else {
                            state.gifts.forEach { gift ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ArenaVoid.copy(alpha = 0.7f))
                                        .border(1.dp, if (gift.claimed) Color(0xFF39416B) else GoldPrimary, RoundedCornerShape(12.dp))
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (strings.isRtl) gift.titleAr else gift.titleEn,
                                            color = if (gift.claimed) MutedBlueText else GoldBright,
                                            fontFamily = CairoFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                        Text(
                                            text = "+${gift.rewardCoins} 💰  +${gift.rewardGems} 💎",
                                            color = EmeraldBright,
                                            fontFamily = RajdhaniFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                    if (!gift.claimed) {
                                        GoldenActionButton(
                                            text = if (strings.isRtl) "استلام" else "Claim",
                                            isGreen = true,
                                            testTag = "profile_claim_gift_${gift.id}",
                                            onClick = { onClaimGift(gift) }
                                        )
                                    } else {
                                        Text(
                                            text = if (strings.isRtl) "تم الاستلام" else "Claimed",
                                            color = MutedBlueText,
                                            fontFamily = CairoFont,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Achievements / Match History Tabs
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(strings.achievements to Icons.Default.EmojiEvents, strings.history to Icons.Default.History).forEachIndexed { idx, (lbl, icon) ->
                        val active = tab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) Brush.verticalGradient(listOf(GoldBright, GoldPrimary)) else Brush.verticalGradient(listOf(ArenaPanelMid, ArenaPanelDark)))
                                .border(1.5.dp, if (active) GoldBright else GoldPrimary.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                .clickable { tab = idx },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(icon, null, tint = if (active) ArenaVoid else GoldBright, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(lbl, color = if (active) ArenaVoid else IvoryText, fontFamily = CairoFont, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }

                if (tab == 0) {
                    GameCatalog.achievements.forEach { ach ->
                        val unlocked = when (ach.id) {
                            "ach_first_win" -> p.wins >= 1
                            "ach_queen" -> p.queenPockets >= 1
                            "ach_8ball" -> p.eightBallWins >= 1
                            "ach_collector" -> state.ownedItems.size >= 5
                            "ach_career_10" -> p.carromHighestStage >= 10 || p.poolHighestStage >= 10
                            else -> p.tournamentsWon >= 1
                        }
                        LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.EmojiEvents,
                                    null,
                                    tint = if (unlocked) GoldBright else Color(0xFF4D5475),
                                    modifier = Modifier.size(30.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(if (strings.isRtl) ach.titleAr else ach.titleEn, color = if (unlocked) GoldBright else IvoryText, fontFamily = CairoFont, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text(if (strings.isRtl) ach.descAr else ach.descEn, color = MutedBlueText, fontFamily = CairoFont, fontSize = 12.sp)
                                }
                                Text("+${ach.rewardGems}💎", color = if (unlocked) EmeraldBright else MutedBlueText, fontFamily = RajdhaniFont, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    if (state.matchHistory.isEmpty()) {
                        LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                            Text(strings.noMatchesYet, color = MutedBlueText, fontFamily = CairoFont, modifier = Modifier.padding(18.dp))
                        }
                    } else {
                        state.matchHistory.take(15).forEach { rec ->
                            LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text("${rec.gameMode} vs ${rec.opponentName}", color = IvoryText, fontFamily = CairoFont, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text("${rec.playerScore} - ${rec.opponentScore}", color = MutedBlueText, fontFamily = RajdhaniFont, fontSize = 12.sp)
                                    }
                                    Text(
                                        text = if (rec.won) "+${rec.coinsDelta}" else "${rec.coinsDelta}",
                                        color = if (rec.won) EmeraldBright else RubyRed,
                                        fontFamily = RajdhaniFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun StatLine(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = GoldBright, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, color = IvoryText, fontFamily = CairoFont, fontSize = 14.sp)
        }
        Text(value, color = valueColor, fontFamily = RajdhaniFont, fontWeight = FontWeight.Bold, fontSize = 18.sp)
    }
}
