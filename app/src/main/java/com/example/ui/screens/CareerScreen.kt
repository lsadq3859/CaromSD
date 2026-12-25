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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.catalog.GameCatalog
import com.example.data.i18n.UiStrings
import com.example.data.model.AppScreen
import com.example.data.model.CareerStage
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
import com.example.ui.components.StarsRow
import com.example.ui.theme.ArenaPanelDark
import com.example.ui.theme.ArenaPanelMid
import com.example.ui.theme.ArenaVoid
import com.example.ui.theme.CairoFont
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedBlueText
import com.example.ui.theme.RajdhaniFont

@Composable
fun CareerScreen(
    initialCategory: GameCategory,
    state: AppUiState,
    strings: UiStrings,
    onBack: () -> Unit,
    onLaunchStage: (AppScreen) -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedCategory by remember { mutableStateOf(initialCategory) }
    val stages = remember(selectedCategory) {
        if (selectedCategory == GameCategory.CARROM) GameCatalog.carromCareerStages else GameCatalog.billiardsCareerStages
    }
    val highestUnlocked = if (selectedCategory == GameCategory.CARROM) state.player.carromHighestStage else state.player.poolHighestStage
    var pickedStage by remember { mutableStateOf<CareerStage?>(null) }

    val totalStars = stages.sumOf { state.careerStars["${selectedCategory.name}_${it.stageNumber}"] ?: 0 }

    LuxuryBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 760.dp)
                .align(Alignment.Center)
        ) {
            GoldRibbonHeader(title = strings.career, onBack = onBack)

            // Category Switch Tabs (Carrom 100 / Billiards 100)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GameCategory.entries.forEach { cat ->
                    val active = selectedCategory == cat
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (active) Brush.verticalGradient(listOf(GoldBright, GoldPrimary)) else Brush.verticalGradient(listOf(ArenaPanelMid, ArenaPanelDark)))
                            .border(1.5.dp, if (active) GoldBright else GoldPrimary.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                            .clickable { selectedCategory = cat }
                            .testTag("career_tab_${cat.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${if (strings.isRtl) cat.labelAr else cat.labelEn} (100)",
                            color = if (active) ArenaVoid else IvoryText,
                            fontFamily = CairoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            // Progress summary strip
            LuxuryCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = if (strings.isRtl) "المرحلة المفتوحة: $highestUnlocked / 100" else "Unlocked Stage: $highestUnlocked / 100",
                            color = GoldBright,
                            fontFamily = CairoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        val zone = stages.getOrNull((highestUnlocked - 1).coerceIn(0, 99))
                        Text(
                            text = if (strings.isRtl) zone?.arenaNameAr.orEmpty() else zone?.arenaNameEn.orEmpty(),
                            color = IvoryText.copy(alpha = 0.8f),
                            fontFamily = CairoFont,
                            fontSize = 12.sp
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = GoldBright, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("$totalStars / 300", color = IvoryText, fontFamily = RajdhaniFont, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }

            // 100 Stages Grid
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 68.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
                contentPadding = PaddingValues(top = 6.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(stages, key = { "${it.category}_${it.stageNumber}" }) { stage ->
                    val unlocked = stage.stageNumber <= highestUnlocked
                    val stars = state.careerStars["${stage.category.name}_${stage.stageNumber}"] ?: 0
                    val isCurrent = stage.stageNumber == highestUnlocked
                    Box(
                        modifier = Modifier
                            .height(68.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                when {
                                    isCurrent -> Brush.verticalGradient(listOf(GoldBright, GoldPrimary, GoldDeep))
                                    unlocked -> Brush.verticalGradient(listOf(ArenaPanelMid, ArenaPanelDark))
                                    else -> Brush.verticalGradient(listOf(Color(0xFF1A1D30), Color(0xFF0E101D)))
                                }
                            )
                            .border(
                                width = if (isCurrent) 2.5.dp else 1.2.dp,
                                color = when {
                                    isCurrent -> GoldBright
                                    stage.isTrickShot && unlocked -> EmeraldBright
                                    unlocked -> GoldPrimary.copy(alpha = 0.7f)
                                    else -> Color(0xFF333952)
                                },
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable(enabled = unlocked) { pickedStage = stage }
                            .testTag("career_stage_${stage.stageNumber}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (unlocked) {
                                Text(
                                    text = "${stage.stageNumber}",
                                    color = if (isCurrent) ArenaVoid else IvoryText,
                                    fontFamily = RajdhaniFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )
                                StarsRow(stars = stars, starSize = 11.dp)
                            } else {
                                Icon(Icons.Default.Lock, contentDescription = "Locked", tint = Color(0xFF5D6585), modifier = Modifier.size(18.dp))
                                Text("${stage.stageNumber}", color = Color(0xFF5D6585), fontFamily = RajdhaniFont, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.windowInsetsPadding(WindowInsets.navigationBars))
        }

        // Stage Objective Dialog
        val stage = pickedStage
        if (stage != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f))
                    .clickable { pickedStage = null },
                contentAlignment = Alignment.Center
            ) {
                LuxuryCard(
                    modifier = Modifier
                        .fillMaxWidth(0.86f)
                        .clickable(enabled = false) {}
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(Brush.radialGradient(listOf(GoldBright, GoldDeep))),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("${stage.stageNumber}", color = ArenaVoid, fontFamily = RajdhaniFont, fontWeight = FontWeight.Bold, fontSize = 24.sp)
                        }
                        Text(
                            text = if (strings.isRtl) "${stage.titleAr} • ${stage.arenaNameAr}" else "${stage.titleEn} • ${stage.arenaNameEn}",
                            color = GoldBright,
                            fontFamily = CairoFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (strings.isRtl) stage.objectiveAr else stage.objectiveEn,
                            color = IvoryText,
                            fontFamily = CairoFont,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "+${stage.rewardCoins} Coins  •  +${stage.rewardXp} XP" + if (stage.rewardGems > 0) "  •  +${stage.rewardGems} 💎" else "",
                            color = EmeraldBright,
                            fontFamily = RajdhaniFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "${strings.difficulty}: ${if (strings.isRtl) stage.difficulty.labelAr else stage.difficulty.labelEn}",
                            color = MutedBlueText,
                            fontFamily = CairoFont,
                            fontSize = 12.sp
                        )
                        GoldenActionButton(
                            text = strings.startMatch,
                            leadingIcon = Icons.Default.PlayArrow,
                            isGreen = true,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "launch_career_stage_button",
                            onClick = {
                                pickedStage = null
                                val cfg = LaunchMatchConfig(
                                    category = stage.category,
                                    carromMode = CarromSubMode.CLASSIC,
                                    poolMode = if (stage.isTrickShot) PoolSubMode.TRICK_SHOTS else if (stage.stageNumber % 2 == 0) PoolSubMode.NINE_BALL else PoolSubMode.EIGHT_BALL,
                                    source = PlaySource.CAREER,
                                    difficulty = stage.difficulty,
                                    careerStage = stage,
                                    opponentName = if (strings.isRtl) "بطل ${stage.arenaNameAr}" else "${stage.arenaNameEn} Pro",
                                    opponentLevel = 8 + stage.stageNumber / 2,
                                    stakeCoins = 0L
                                )
                                onLaunchStage(
                                    if (stage.category == GameCategory.CARROM) AppScreen.CarromMatch(cfg)
                                    else AppScreen.BilliardsMatch(cfg)
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}
