package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.MonetizationOn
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.catalog.GameCatalog
import com.example.data.i18n.UiStrings
import com.example.data.model.ShopCategory
import com.example.data.model.ShopItem
import com.example.ui.AppUiState
import com.example.ui.components.GoldRibbonHeader
import com.example.ui.components.GoldenActionButton
import com.example.ui.components.LuxuryBackground
import com.example.ui.components.LuxuryCard
import com.example.ui.components.ShopItemArtwork
import com.example.ui.components.StatBarRow
import com.example.ui.components.formatNumber
import com.example.ui.theme.ArenaPanelDark
import com.example.ui.theme.ArenaPanelMid
import com.example.ui.theme.ArenaVoid
import com.example.ui.theme.CairoFont
import com.example.ui.theme.GemCyan
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedBlueText
import com.example.ui.theme.RajdhaniFont

@Composable
fun ShopScreen(
    initialCategory: ShopCategory,
    state: AppUiState,
    strings: UiStrings,
    onBack: () -> Unit,
    onBuy: (ShopItem) -> Unit,
    onEquip: (ShopItem) -> Unit,
    onUpgrade: (ShopItem) -> Unit,
    onWatchRewardedAd: (() -> Unit)? = null,
    adBanner: (@Composable () -> Unit)? = null
) {
    BackHandler(onBack = onBack)

    var selectedCategory by remember { mutableStateOf(initialCategory) }
    val items = remember(selectedCategory) {
        when (selectedCategory) {
            ShopCategory.CUES -> GameCatalog.cues
            ShopCategory.STRIKERS -> GameCatalog.strikers
            ShopCategory.TABLES -> GameCatalog.tables
            ShopCategory.ACCESSORIES -> GameCatalog.accessories
        }
    }
    var selectedItem by remember(selectedCategory) { mutableStateOf(items.first()) }

    val ownedLevel = state.ownedItems[selectedItem.id]
    val isEquipped = when (selectedItem.subType) {
        "CUE" -> state.player.equippedCueId == selectedItem.id
        "STRIKER" -> state.player.equippedStrikerId == selectedItem.id
        "TABLE" -> state.player.equippedTableId == selectedItem.id
        "BALL_SET" -> state.player.equippedBallSetId == selectedItem.id
        "TRAIL" -> state.player.equippedTrailId == selectedItem.id
        "FRAME" -> state.player.frameId == selectedItem.id
        "VICTORY_FX" -> state.player.equippedVictoryFxId == selectedItem.id
        else -> false
    }
    val upgradeBonus = ((ownedLevel ?: 1) - 1) * 4

    LuxuryBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 760.dp)
                .align(Alignment.Center)
        ) {
            GoldRibbonHeader(
                title = strings.shop,
                onBack = onBack,
                trailing = {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(ArenaVoid.copy(alpha = 0.85f))
                            .border(1.dp, GoldPrimary, RoundedCornerShape(14.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.MonetizationOn, null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(formatNumber(state.player.coins), color = GoldBright, fontFamily = RajdhaniFont, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            )

            // Category Pills (matching reference: عصي البلياردو, مضارب الكيرم, الطاولات, القطع)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ShopCategory.entries.forEach { cat ->
                    val active = selectedCategory == cat
                    val count = when (cat) {
                        ShopCategory.CUES -> GameCatalog.cues.size
                        ShopCategory.STRIKERS -> GameCatalog.strikers.size
                        ShopCategory.TABLES -> GameCatalog.tables.size
                        ShopCategory.ACCESSORIES -> GameCatalog.accessories.size
                    }
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (active) Brush.verticalGradient(listOf(GoldBright, GoldPrimary)) else Brush.verticalGradient(listOf(ArenaPanelMid, ArenaPanelDark)))
                            .border(1.5.dp, if (active) GoldBright else GoldPrimary.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                            .clickable { selectedCategory = cat }
                            .padding(horizontal = 14.dp)
                            .testTag("shop_tab_${cat.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${if (strings.isRtl) cat.labelAr else cat.labelEn} ($count)",
                            color = if (active) ArenaVoid else IvoryText,
                            fontFamily = CairoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            if (onWatchRewardedAd != null && state.adPolicy.rewardedEnabled) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 2.dp)
                ) {
                    GoldenActionButton(
                        text = if (strings.isRtl) {
                            "شاهد إعلان اختياري • +1,500 ذهب (${state.adPolicy.rewardedTodayCount}/${state.adPolicy.dailyRewardedCap})"
                        } else {
                            "Optional Ad • +1,500 Gold (${state.adPolicy.rewardedTodayCount}/${state.adPolicy.dailyRewardedCap})"
                        },
                        isGreen = true,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "shop_watch_ad_button",
                        onClick = onWatchRewardedAd
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .windowInsetsPadding(WindowInsets.navigationBars),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Hero Preview Stage + Stats matching reference right side
                LuxuryCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    borderColors = listOf(Color(selectedItem.rarity.colorHex), GoldPrimary, GoldDeep)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (strings.isRtl) selectedItem.rarity.labelAr else selectedItem.rarity.labelEn,
                                    color = Color(selectedItem.rarity.colorHex),
                                    fontFamily = CairoFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = if (strings.isRtl) selectedItem.nameAr else selectedItem.nameEn,
                                    color = GoldBright,
                                    fontFamily = CairoFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 20.sp
                                )
                            }
                            if (ownedLevel != null) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ArenaVoid)
                                        .border(1.dp, GoldBright, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text("Lv.$ownedLevel / 5", color = GoldBright, fontFamily = RajdhaniFont, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Live Canvas 3D-shaded artwork stage
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(136.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.radialGradient(
                                        listOf(Color(selectedItem.rarity.colorHex).copy(alpha = 0.25f), ArenaVoid)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            ShopItemArtwork(
                                item = selectedItem,
                                verticalCue = false,
                                modifier = Modifier.fillMaxSize().padding(12.dp)
                            )
                        }

                        // 5 Upgradeable Stat Bars
                        StatBarRow(strings.power, selectedItem.power, upgradeBonus, Color(0xFFFFB300))
                        StatBarRow(strings.aim, selectedItem.aim, upgradeBonus, Color(0xFF47D8FF))
                        StatBarRow(strings.spin, selectedItem.spin, upgradeBonus, Color(0xFFC06BFF))
                        StatBarRow(strings.accuracy, selectedItem.accuracy, upgradeBonus, Color(0xFF42DC46))
                        StatBarRow(strings.control, selectedItem.control, upgradeBonus, Color(0xFFFF5E7E))

                        // Price & Action Buttons (Green BUY / EQUIP / UPGRADE matching reference!)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            when {
                                ownedLevel == null -> {
                                    GoldenActionButton(
                                        text = "${strings.buy} • ${formatNumber(selectedItem.coinPrice)}" +
                                            if (selectedItem.gemPrice > 0) " + ${selectedItem.gemPrice}💎" else "",
                                        isGreen = true,
                                        modifier = Modifier.weight(1f),
                                        testTag = "shop_buy_button",
                                        onClick = { onBuy(selectedItem) }
                                    )
                                }
                                isEquipped -> {
                                    GoldenActionButton(
                                        text = strings.equipped,
                                        leadingIcon = Icons.Default.Check,
                                        enabled = false,
                                        modifier = Modifier.weight(1f),
                                        testTag = "shop_equipped_button",
                                        onClick = {}
                                    )
                                    if (ownedLevel < 5 && selectedItem.subType in listOf("CUE", "STRIKER")) {
                                        val upCost = 3500L * ownedLevel * ownedLevel
                                        GoldenActionButton(
                                            text = "${strings.upgrade} (${formatNumber(upCost)})",
                                            leadingIcon = Icons.Default.ArrowUpward,
                                            modifier = Modifier.weight(1f),
                                            testTag = "shop_upgrade_button",
                                            onClick = { onUpgrade(selectedItem) }
                                        )
                                    }
                                }
                                else -> {
                                    GoldenActionButton(
                                        text = strings.equip,
                                        isGreen = true,
                                        modifier = Modifier.weight(1f),
                                        testTag = "shop_equip_button",
                                        onClick = { onEquip(selectedItem) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Horizontal Scrollable Golden Cards Shelf matching reference!
                Text(
                    text = if (strings.isRtl) "اختر العنصر للتصفح" else "Browse Collection",
                    color = GoldBright,
                    fontFamily = CairoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(items, key = { it.id }) { item ->
                        val isSelected = selectedItem.id == item.id
                        val isOwned = state.ownedItems.containsKey(item.id)
                        Box(
                            modifier = Modifier
                                .width(106.dp)
                                .height(164.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.verticalGradient(
                                        if (isSelected) listOf(Color(0xFF4A360D), ArenaPanelMid, ArenaVoid)
                                        else listOf(ArenaPanelMid, ArenaVoid)
                                    )
                                )
                                .border(
                                    width = if (isSelected) 2.8.dp else 1.4.dp,
                                    color = if (isSelected) GoldBright else Color(item.rarity.colorHex).copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable { selectedItem = item }
                                .padding(8.dp)
                                .testTag("shop_item_${item.id}")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                ShopItemArtwork(item = item, verticalCue = true, modifier = Modifier.weight(1f).fillMaxWidth())
                                Text(
                                    text = if (strings.isRtl) item.nameAr else item.nameEn,
                                    color = IvoryText,
                                    fontFamily = CairoFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(2.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(ArenaVoid.copy(alpha = 0.9f))
                                        .padding(vertical = 3.dp, horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isOwned) {
                                        Text(
                                            text = "Lv.${state.ownedItems[item.id]}",
                                            color = GoldBright,
                                            fontFamily = RajdhaniFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    } else {
                                        Icon(
                                            if (item.coinPrice > 0) Icons.Default.MonetizationOn else Icons.Default.Diamond,
                                            contentDescription = null,
                                            tint = if (item.coinPrice > 0) GoldPrimary else GemCyan,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(Modifier.width(3.dp))
                                        Text(
                                            text = if (item.coinPrice >= 1000) "${item.coinPrice / 1000}K" else "${item.coinPrice}",
                                            color = IvoryText,
                                            fontFamily = RajdhaniFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            adBanner?.invoke()
        }
    }
}
