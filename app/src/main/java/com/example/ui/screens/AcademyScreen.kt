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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.example.ui.theme.GoldRich
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedBlueText
import com.example.ui.theme.RajdhaniFont

@Composable
fun AcademyScreen(
    state: AppUiState,
    strings: UiStrings,
    onBack: () -> Unit,
    onLaunchLesson: (AppScreen) -> Unit
) {
    BackHandler(onBack = onBack)
    val lessons = ExpansionCatalog.academyLessons
    val completedCount = lessons.count { state.academyProgress[it.id]?.completed == true }
    val masteryPct = (completedCount * 100 / lessons.size)

    LuxuryBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 760.dp)
                .align(Alignment.Center)
        ) {
            GoldRibbonHeader(
                title = if (strings.isRtl) "أكاديمية الأبطال" else "Champions Academy",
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
                // Skill Assessment Summary Card
                LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.School, null, tint = GoldBright, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (strings.isRtl) "تقييم المهارة الاحترافي" else "Pro Skill Assessment",
                                    color = GoldBright,
                                    fontFamily = CairoFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp
                                )
                                Text(
                                    text = "$completedCount / ${lessons.size} • $masteryPct%",
                                    color = EmeraldBright,
                                    fontFamily = RajdhaniFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }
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
                                    .fillMaxWidth((completedCount.toFloat() / lessons.size).coerceIn(0f, 1f))
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Brush.horizontalGradient(listOf(EmeraldBright, GoldBright)))
                            )
                        }
                    }
                }

                // 8 Playable Lessons
                lessons.forEach { lesson ->
                    val done = state.academyProgress[lesson.id]?.completed == true
                    val isCarrom = lesson.category == GameCategory.CARROM
                    LuxuryCard(
                        modifier = Modifier.fillMaxWidth().testTag("academy_lesson_${lesson.id}"),
                        borderColors = if (done) listOf(EmeraldBright, GoldBright) else listOf(GoldPrimary, GoldRich)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(if (done) EmeraldBright.copy(alpha = 0.2f) else ArenaVoid)
                                        .border(1.8.dp, if (done) EmeraldBright else GoldPrimary, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (done) {
                                        Icon(Icons.Default.CheckCircle, null, tint = EmeraldBright, modifier = Modifier.size(24.dp))
                                    } else {
                                        Text("${lesson.order}", color = GoldBright, fontFamily = RajdhaniFont, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (strings.isRtl) lesson.titleAr else lesson.titleEn,
                                        color = GoldBright,
                                        fontFamily = CairoFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = "${lesson.skillArea} • ${if (isCarrom) strings.carrom else strings.billiards} • ${if (strings.isRtl) lesson.badgeLabelAr else lesson.badgeLabelEn}",
                                        color = GemCyan,
                                        fontFamily = CairoFont,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Text(
                                text = if (strings.isRtl) lesson.descAr else lesson.descEn,
                                color = IvoryText.copy(alpha = 0.85f),
                                fontFamily = CairoFont,
                                fontSize = 12.sp
                            )
                            Text(
                                text = (if (strings.isRtl) "الهدف: ${lesson.objectiveAr}" else "Objective: ${lesson.objectiveEn}") +
                                    "  (+${lesson.rewardCoins} 🪙, +${lesson.rewardGems} 💎)",
                                color = MutedBlueText,
                                fontFamily = CairoFont,
                                fontSize = 11.sp
                            )
                            GoldenActionButton(
                                text = if (done) {
                                    if (strings.isRtl) "إعادة التدريب" else "Replay Drill"
                                } else {
                                    if (strings.isRtl) "بدء الدرس التفاعلي" else "Start Interactive Drill"
                                },
                                leadingIcon = Icons.Default.PlayArrow,
                                isGreen = !done,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "academy_start_${lesson.id}",
                                onClick = {
                                    val cfg = LaunchMatchConfig(
                                        category = lesson.category,
                                        carromMode = if (lesson.skillArea == "QUEEN") CarromSubMode.CLASSIC else CarromSubMode.FREESTYLE,
                                        poolMode = if (lesson.skillArea == "COMBO") PoolSubMode.NINE_BALL else PoolSubMode.EIGHT_BALL,
                                        source = PlaySource.ACADEMY,
                                        difficulty = lesson.difficulty,
                                        opponentName = if (strings.isRtl) "المدرب" else "Coach",
                                        opponentLevel = 15 + lesson.order * 5,
                                        stakeCoins = 0L,
                                        academyLessonId = lesson.id,
                                        fairPlayNormalized = true
                                    )
                                    onLaunchLesson(
                                        if (isCarrom) AppScreen.CarromMatch(cfg) else AppScreen.BilliardsMatch(cfg)
                                    )
                                }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}
