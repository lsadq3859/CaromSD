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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.catalog.ExpansionCatalog
import com.example.data.i18n.UiStrings
import com.example.data.remote.CloudClub
import com.example.ui.AppUiState
import com.example.ui.components.GoldRibbonHeader
import com.example.ui.components.GoldenActionButton
import com.example.ui.components.LuxuryBackground
import com.example.ui.components.LuxuryCard
import com.example.ui.theme.ArenaVoid
import com.example.ui.theme.CairoFont
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedBlueText
import com.example.ui.theme.RajdhaniFont

@Composable
fun ClubsScreen(
    state: AppUiState,
    strings: UiStrings,
    onBack: () -> Unit,
    onCreateClub: (name: String, tag: String, emblem: String, desc: String) -> Unit,
    onJoinClub: (CloudClub) -> Unit,
    onLeaveClub: () -> Unit,
    onOpenAuth: () -> Unit
) {
    BackHandler(onBack = onBack)
    var clubName by remember { mutableStateOf("") }
    var clubTag by remember { mutableStateOf("") }
    var clubDesc by remember { mutableStateOf("") }
    var selectedEmblem by remember { mutableStateOf(ExpansionCatalog.clubEmblems.first()) }
    var showCreateForm by remember { mutableStateOf(false) }

    val textColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = GoldBright,
        unfocusedBorderColor = GoldPrimary.copy(alpha = 0.45f),
        focusedTextColor = IvoryText,
        unfocusedTextColor = IvoryText,
        focusedLabelColor = GoldBright,
        unfocusedLabelColor = MutedBlueText
    )

    LuxuryBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 760.dp)
                .align(Alignment.Center)
        ) {
            GoldRibbonHeader(
                title = if (strings.isRtl) "الأندية العالمية" else "Global Clubs",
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
                // Current Club Banner
                LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Groups, null, tint = GoldBright, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = state.player.activeClubName ?: if (strings.isRtl) "لست منضماً إلى نادٍ بعد" else "Not in a Club yet",
                                    color = GoldBright,
                                    fontFamily = CairoFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp
                                )
                                Text(
                                    text = if (strings.isRtl) "تعاون في البطولات الأسبوعية واكسب الجوائز الموسمية" else "Team up for weekly club tournaments & seasonal chests",
                                    color = MutedBlueText,
                                    fontFamily = CairoFont,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        if (!state.isSignedIn) {
                            GoldenActionButton(
                                text = strings.signInGoogle,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "clubs_signin_button",
                                onClick = onOpenAuth
                            )
                        } else if (state.player.activeClubId != null) {
                            GoldenActionButton(
                                text = if (strings.isRtl) "مغادرة النادي" else "Leave Club",
                                leadingIcon = Icons.Default.Logout,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "clubs_leave_button",
                                onClick = onLeaveClub
                            )
                        } else {
                            GoldenActionButton(
                                text = if (strings.isRtl) "إنشاء نادٍ جديد" else "Create Global Club",
                                leadingIcon = Icons.Default.AddCircle,
                                isGreen = true,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "clubs_toggle_create",
                                onClick = { showCreateForm = !showCreateForm }
                            )
                        }
                    }
                }

                // Create Club Form
                if (showCreateForm && state.isSignedIn) {
                    LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (strings.isRtl) "تأسيس نادٍ عالمي" else "Found Your Club",
                                color = GoldBright,
                                fontFamily = CairoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            OutlinedTextField(
                                value = clubName,
                                onValueChange = { if (it.length <= 28) clubName = it },
                                label = { Text(if (strings.isRtl) "اسم النادي" else "Club Name", fontFamily = CairoFont) },
                                singleLine = true,
                                colors = textColors,
                                modifier = Modifier.fillMaxWidth().testTag("club_name_input")
                            )
                            OutlinedTextField(
                                value = clubTag,
                                onValueChange = { if (it.length <= 5) clubTag = it.uppercase() },
                                label = { Text(if (strings.isRtl) "اختصار النادي (2-5 حروف)" else "Club Tag (2-5 chars)", fontFamily = CairoFont) },
                                singleLine = true,
                                colors = textColors,
                                modifier = Modifier.fillMaxWidth().testTag("club_tag_input")
                            )
                            OutlinedTextField(
                                value = clubDesc,
                                onValueChange = { if (it.length <= 120) clubDesc = it },
                                label = { Text(if (strings.isRtl) "وصف النادي" else "Description", fontFamily = CairoFont) },
                                colors = textColors,
                                modifier = Modifier.fillMaxWidth().testTag("club_desc_input")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                ExpansionCatalog.clubEmblems.forEach { emblem ->
                                    val active = selectedEmblem == emblem
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(if (active) GoldPrimary.copy(alpha = 0.25f) else ArenaVoid)
                                            .border(if (active) 2.dp else 1.dp, if (active) GoldBright else GoldPrimary.copy(alpha = 0.35f), CircleShape)
                                            .clickable { selectedEmblem = emblem },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(emblem, fontSize = 20.sp)
                                    }
                                }
                            }
                            GoldenActionButton(
                                text = if (strings.isRtl) "تأكيد الإنشاء" else "Create Club",
                                isGreen = true,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "club_submit_create",
                                onClick = {
                                    onCreateClub(clubName, clubTag, selectedEmblem, clubDesc)
                                    showCreateForm = false
                                }
                            )
                        }
                    }
                }

                // Live Global Clubs Leaderboard
                Text(
                    text = if (strings.isRtl) "الأندية العالمية المتاحة" else "Global Clubs Directory",
                    color = GoldBright,
                    fontFamily = CairoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )

                if (state.clubs.isEmpty()) {
                    LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (state.isSignedIn) {
                                    if (strings.isRtl) "لا توجد أندية عامة بعد — كن أول من يؤسس نادياً!" else "No public clubs yet — found the first one!"
                                } else {
                                    if (strings.isRtl) "سجّل الدخول بـ Google لعرض والانضمام للأندية العالمية الحقيقية." else "Sign in with Google to browse & join live global clubs."
                                },
                                color = MutedBlueText,
                                fontFamily = CairoFont,
                                fontSize = 13.sp
                            )
                        }
                    }
                } else {
                    state.clubs.forEachIndexed { idx, club ->
                        val isMember = state.player.activeClubId == club.id
                        LuxuryCard(modifier = Modifier.fillMaxWidth().testTag("club_card_${club.tag}")) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(ArenaVoid)
                                        .border(2.dp, GoldPrimary, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(club.emblem, fontSize = 22.sp)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "#${idx + 1} ${club.name} [${club.tag}]",
                                        color = GoldBright,
                                        fontFamily = CairoFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = "${club.leaderName} • ${club.memberCount}/50 • ${club.countryCode}",
                                        color = MutedBlueText,
                                        fontFamily = CairoFont,
                                        fontSize = 11.sp
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.EmojiEvents, null, tint = EmeraldBright, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "${club.trophies} • Weekly: ${club.weeklyPoints}",
                                            color = EmeraldBright,
                                            fontFamily = RajdhaniFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                                if (state.isSignedIn && !isMember) {
                                    GoldenActionButton(
                                        text = if (strings.isRtl) "انضمام" else "Join",
                                        isGreen = true,
                                        testTag = "club_join_${club.tag}",
                                        onClick = { onJoinClub(club) }
                                    )
                                } else if (isMember) {
                                    Text(
                                        text = "✓",
                                        color = EmeraldBright,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 20.sp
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
