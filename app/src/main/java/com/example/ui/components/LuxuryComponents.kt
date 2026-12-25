package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.RankTier
import com.example.data.model.ShopItem
import com.example.ui.theme.ArenaIndigo
import com.example.ui.theme.ArenaMidnight
import com.example.ui.theme.ArenaPanelDark
import com.example.ui.theme.ArenaPanelLight
import com.example.ui.theme.ArenaPanelMid
import com.example.ui.theme.ArenaVoid
import com.example.ui.theme.BuyGreenBright
import com.example.ui.theme.BuyGreenDeep
import com.example.ui.theme.CairoFont
import com.example.ui.theme.GemBlue
import com.example.ui.theme.GemCyan
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldRich
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedBlueText
import com.example.ui.theme.RajdhaniFont
import com.example.ui.theme.RubyRed
import java.text.NumberFormat
import java.util.Locale

fun formatNumber(value: Long): String = NumberFormat.getNumberInstance(Locale.US).format(value)

@Composable
fun LuxuryBackground(
    modifier: Modifier = Modifier,
    showArenaImage: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(ArenaIndigo, ArenaMidnight, ArenaVoid)
                )
            )
    ) {
        if (showArenaImage) {
            val preview = if (LocalInspectionMode.current) painterResource(R.drawable.bg_arena_lobby_1798152979542) else null
            AsyncImage(
                model = R.drawable.bg_arena_lobby_1798152979542,
                contentDescription = null,
                placeholder = preview,
                error = preview,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                alpha = 0.88f
            )
            // Soft atmospheric gradient scrim for crisp foreground legibility
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to ArenaVoid.copy(alpha = 0.45f),
                            0.35f to ArenaIndigo.copy(alpha = 0.25f),
                            0.72f to ArenaVoid.copy(alpha = 0.52f),
                            1f to ArenaVoid.copy(alpha = 0.82f)
                        )
                    )
            )
        } else {
            // Subtle luxury spotlight radial shimmer
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFF42288A).copy(alpha = 0.42f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.14f),
                        radius = size.width * 0.85f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(GoldPrimary.copy(alpha = 0.10f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.72f),
                        radius = size.width * 0.65f
                    )
                )
            }
        }
        content()
    }
}

@Composable
fun GoldRibbonHeader(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (onBack != null) {
            Surface(
                onClick = onBack,
                shape = CircleShape,
                color = ArenaPanelDark.copy(alpha = 0.92f),
                border = BorderStroke(1.8.dp, Brush.linearGradient(listOf(GoldBright, GoldDeep))),
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("header_back_button")
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = GoldBright,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        } else {
            Spacer(Modifier.width(48.dp))
        }

        // Ornate center ribbon badge matching reference
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .shadow(8.dp, RoundedCornerShape(14.dp), ambientColor = GoldGlowSafe, spotColor = GoldGlowSafe)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.horizontalGradient(listOf(ArenaVoid, ArenaPanelMid, ArenaVoid)))
                    .border(
                        2.dp,
                        Brush.horizontalGradient(listOf(GoldDeep, GoldBright, GoldPrimary, GoldDeep)),
                        RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = title,
                    color = GoldBright,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }

        if (trailing != null) {
            trailing()
        } else {
            Spacer(Modifier.width(48.dp))
        }
    }
}

private val GoldGlowSafe = Color(0xFFFFC107)

@Composable
fun GoldenActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    isGreen: Boolean = false,
    enabled: Boolean = true,
    testTag: String = "golden_action_button"
) {
    val bgBrush = when {
        !enabled -> Brush.verticalGradient(listOf(Color(0xFF3E445A), Color(0xFF232736)))
        isGreen -> Brush.verticalGradient(listOf(BuyGreenBright, Color(0xFF28B930), BuyGreenDeep))
        else -> Brush.verticalGradient(listOf(GoldBright, GoldPrimary, GoldRich))
    }
    val borderColor = if (!enabled) Color(0xFF5D6580) else if (isGreen) Color(0xFFB9FFC0) else GoldBright
    val textColor = if (!enabled) Color(0xFF9EA6C0) else if (isGreen) Color.White else ArenaVoid

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 50.dp)
            .shadow(if (enabled) 10.dp else 0.dp, RoundedCornerShape(16.dp), spotColor = if (isGreen) BuyGreenBright else GoldPrimary)
            .clip(RoundedCornerShape(16.dp))
            .background(bgBrush)
            .border(2.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                color = textColor,
                fontFamily = CairoFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun GlossyMenuTile(
    icon: ImageVector,
    labelAr: String,
    labelEn: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color = GoldBright,
    showBadge: Boolean = false,
    testTag: String = "menu_tile"
) {
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 76.dp)
            .shadow(6.dp, RoundedCornerShape(16.dp), spotColor = GoldPrimary.copy(alpha = 0.4f))
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    listOf(ArenaPanelLight, ArenaPanelMid, ArenaPanelDark)
                )
            )
            .border(
                2.dp,
                Brush.verticalGradient(listOf(GoldBright, GoldPrimary, GoldDeep)),
                RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box {
                Icon(
                    imageVector = icon,
                    contentDescription = labelEn,
                    tint = iconTint,
                    modifier = Modifier.size(26.dp)
                )
                if (showBadge) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .align(Alignment.TopEnd)
                            .clip(CircleShape)
                            .background(RubyRed)
                            .border(1.dp, IvoryText, CircleShape)
                    )
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = labelAr,
                color = IvoryText,
                fontFamily = CairoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = labelEn,
                color = GoldBright.copy(alpha = 0.85f),
                fontFamily = RajdhaniFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.sp,
                lineHeight = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun TopHudBar(
    username: String,
    level: Int,
    xp: Int,
    coins: Long,
    gems: Long,
    hasDailyBadge: Boolean,
    onProfileClick: () -> Unit,
    onCoinsClick: () -> Unit,
    onGemsClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Player Avatar + Level + XP bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(ArenaVoid.copy(alpha = 0.72f))
                .border(1.5.dp, GoldPrimary.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
                .clickable(onClick = onProfileClick)
                .padding(end = 8.dp, start = 2.dp, top = 2.dp, bottom = 2.dp)
                .testTag("hud_profile_button")
        ) {
            val preview = if (LocalInspectionMode.current) painterResource(R.drawable.avatar_champion_default_1798152981225) else null
            AsyncImage(
                model = R.drawable.avatar_champion_default_1798152981225,
                contentDescription = username,
                placeholder = preview,
                error = preview,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.8.dp, GoldBright, RoundedCornerShape(12.dp))
            )
            Spacer(Modifier.width(6.dp))
            Column {
                Text(
                    text = "Lv. $level",
                    color = GoldBright,
                    fontFamily = RajdhaniFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    lineHeight = 14.sp
                )
                Spacer(Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .width(62.dp)
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF1F2445))
                ) {
                    val progress = (xp / 5000f).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Brush.horizontalGradient(listOf(GoldRich, GoldBright)))
                    )
                }
                Text(
                    text = "$xp / 5000",
                    color = IvoryText.copy(alpha = 0.82f),
                    fontFamily = RajdhaniFont,
                    fontSize = 9.sp,
                    lineHeight = 10.sp
                )
            }
        }

        Spacer(Modifier.weight(1f))

        // Gold Coins Pill
        CurrencyPill(
            value = formatNumber(coins),
            icon = Icons.Default.MonetizationOn,
            iconColor = GoldPrimary,
            borderColor = GoldPrimary,
            onClick = onCoinsClick,
            testTag = "hud_coins_pill"
        )

        // Gems Pill
        CurrencyPill(
            value = formatNumber(gems),
            icon = Icons.Default.Diamond,
            iconColor = GemCyan,
            borderColor = GemBlue,
            onClick = onGemsClick,
            testTag = "hud_gems_pill"
        )

        // Settings gear
        Box(modifier = Modifier.testTag("hud_settings_button")) {
            IconButton(
                onClick = onSettingsClick,
                modifier = Modifier
                    .background(ArenaPanelDark.copy(alpha = 0.9f), CircleShape)
                    .border(1.5.dp, GoldPrimary.copy(alpha = 0.8f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Settings",
                    tint = IvoryText,
                    modifier = Modifier.size(22.dp)
                )
            }
            if (hasDailyBadge) {
                Box(
                    modifier = Modifier
                        .size(11.dp)
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(RubyRed)
                        .border(1.dp, IvoryText, CircleShape)
                )
            }
        }
    }
}

@Composable
private fun CurrencyPill(
    value: String,
    icon: ImageVector,
    iconColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(20.dp))
            .background(ArenaVoid.copy(alpha = 0.85f))
            .border(1.5.dp, borderColor.copy(alpha = 0.85f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(3.dp))
        Text(
            text = value,
            color = IvoryText,
            fontFamily = RajdhaniFont,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            maxLines = 1
        )
        Spacer(Modifier.width(3.dp))
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(CircleShape)
                .background(GoldPrimary.copy(alpha = 0.25f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Add, contentDescription = null, tint = GoldBright, modifier = Modifier.size(12.dp))
        }
    }
}

@Composable
fun LuxuryCard(
    modifier: Modifier = Modifier,
    borderColors: List<Color> = listOf(GoldBright, GoldPrimary, GoldDeep),
    backgroundColors: List<Color> = listOf(ArenaPanelMid, ArenaPanelDark),
    cornerRadius: Dp = 18.dp,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .shadow(6.dp, RoundedCornerShape(cornerRadius), spotColor = Color.Black.copy(alpha = 0.6f))
            .clip(RoundedCornerShape(cornerRadius))
            .background(Brush.verticalGradient(backgroundColors))
            .border(1.8.dp, Brush.verticalGradient(borderColors), RoundedCornerShape(cornerRadius))
    ) {
        content()
    }
}

@Composable
fun PowerGaugeBar(
    power: Float, // 0..1
    modifier: Modifier = Modifier
) {
    val animPower by animateFloatAsState(power.coerceIn(0f, 1f), label = "power_gauge")
    Box(
        modifier = modifier
            .width(24.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(ArenaVoid.copy(alpha = 0.85f))
            .border(2.dp, GoldPrimary, RoundedCornerShape(12.dp))
            .padding(3.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val h = size.height * animPower
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFFE53935), Color(0xFFFFB300), Color(0xFF43A047))
                ),
                topLeft = Offset(0f, size.height - h),
                size = Size(size.width, h),
                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
            )
            // Tick marks
            for (i in 1..4) {
                val y = size.height * (i / 5f)
                drawLine(Color.Black.copy(alpha = 0.35f), Offset(0f, y), Offset(size.width, y), 1.5.dp.toPx())
            }
        }
    }
}

@Composable
fun RankCrestBadge(
    tier: RankTier,
    size: Dp = 52.dp,
    showLabel: Boolean = true,
    isActive: Boolean = true
) {
    val color = Color(tier.colorHex)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            color.copy(alpha = if (isActive) 0.48f else 0.16f),
                            ArenaVoid.copy(alpha = 0.9f)
                        )
                    )
                )
                .border(2.dp, if (isActive) color else color.copy(alpha = 0.35f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.EmojiEvents,
                contentDescription = tier.labelEn,
                tint = if (isActive) color else color.copy(alpha = 0.4f),
                modifier = Modifier.size(size * 0.56f)
            )
        }
        if (showLabel) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = tier.labelEn,
                color = if (isActive) IvoryText else MutedBlueText.copy(alpha = 0.5f),
                fontFamily = RajdhaniFont,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
fun StatBarRow(
    label: String,
    value: Int,
    bonus: Int = 0,
    color: Color = GoldPrimary
) {
    val total = (value + bonus).coerceIn(0, 100)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = IvoryText,
            fontFamily = CairoFont,
            fontSize = 12.sp,
            modifier = Modifier.width(74.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(ArenaVoid.copy(alpha = 0.8f))
                .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(5.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(total / 100f)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.7f), color)))
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = if (bonus > 0) "$value+$bonus" else "$value",
            color = GoldBright,
            fontFamily = RajdhaniFont,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            modifier = Modifier.width(42.dp),
            textAlign = TextAlign.End
        )
    }
}

@Composable
fun ShopItemArtwork(
    item: ShopItem,
    modifier: Modifier = Modifier,
    verticalCue: Boolean = true
) {
    val primary = Color(item.primaryColorHex)
    val secondary = Color(item.secondaryColorHex)
    val accent = Color(item.accentColorHex)

    Canvas(modifier = modifier) {
        when (item.subType) {
            "CUE" -> {
                if (verticalCue) {
                    val cx = size.width / 2f
                    val top = size.height * 0.08f
                    val bottom = size.height * 0.92f
                    val path = Path().apply {
                        moveTo(cx - size.width * 0.035f, top)
                        lineTo(cx + size.width * 0.035f, top)
                        lineTo(cx + size.width * 0.095f, bottom)
                        lineTo(cx - size.width * 0.095f, bottom)
                        close()
                    }
                    drawPath(path, Brush.verticalGradient(listOf(accent, primary, secondary)))
                    drawLine(accent, Offset(cx, top), Offset(cx, top + 8f), strokeWidth = size.width * 0.06f, cap = StrokeCap.Round)
                    // Metallic inlay rings
                    listOf(0.45f, 0.62f, 0.78f).forEach { frac ->
                        val y = top + (bottom - top) * frac
                        val halfW = size.width * (0.04f + frac * 0.055f)
                        drawLine(accent, Offset(cx - halfW, y), Offset(cx + halfW, y), strokeWidth = 3.dp.toPx())
                    }
                } else {
                    // Angled dramatic hero cue preview
                    val p1 = Offset(size.width * 0.08f, size.height * 0.85f)
                    val p2 = Offset(size.width * 0.92f, size.height * 0.15f)
                    drawLine(secondary.copy(alpha = 0.6f), p1 + Offset(0f, 8f), p2 + Offset(0f, 8f), 14.dp.toPx(), StrokeCap.Round)
                    drawLine(Brush.linearGradient(listOf(secondary, primary, accent), p1, p2), p1, p2, 12.dp.toPx(), StrokeCap.Round)
                    drawLine(accent, p1, Offset(p1.x + (p2.x - p1.x) * 0.18f, p1.y + (p2.y - p1.y) * 0.18f), 14.dp.toPx(), StrokeCap.Round)
                    drawCircle(Color(0xFF42A5F5), 6.dp.toPx(), p2)
                }
            }
            "STRIKER" -> {
                val c = Offset(size.width / 2f, size.height / 2f)
                val r = minOf(size.width, size.height) * 0.36f
                drawCircle(Color.Black.copy(alpha = 0.45f), r * 1.04f, c + Offset(0f, 5f))
                drawCircle(Brush.radialGradient(listOf(primary, secondary), c - Offset(r * 0.3f, r * 0.3f), r * 1.2f), r, c)
                drawCircle(accent, r * 0.88f, c, style = Stroke(width = r * 0.10f))
                // Star emblem inside striker
                val starR = r * 0.45f
                for (i in 0 until 8) {
                    val ang = (i * Math.PI / 4.0).toFloat()
                    drawLine(
                        accent,
                        c,
                        Offset(c.x + kotlin.math.cos(ang) * starR, c.y + kotlin.math.sin(ang) * starR),
                        strokeWidth = 2.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                drawCircle(accent, r * 0.16f, c)
                drawCircle(Color.White.copy(alpha = 0.45f), r * 0.25f, c - Offset(r * 0.3f, r * 0.3f))
            }
            "TABLE" -> {
                val pad = size.minDimension * 0.12f
                val tw = size.width - pad * 2
                val th = size.height - pad * 2
                drawRoundRect(accent, Offset(pad, pad), Size(tw, th), CornerRadius(14.dp.toPx(), 14.dp.toPx()))
                drawRoundRect(
                    Brush.radialGradient(listOf(primary.copy(alpha = 1f), primary.copy(alpha = 0.65f)), center, tw * 0.7f),
                    Offset(pad + 10.dp.toPx(), pad + 10.dp.toPx()),
                    Size(tw - 20.dp.toPx(), th - 20.dp.toPx()),
                    CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
                drawRoundRect(
                    secondary,
                    Offset(pad, pad),
                    Size(tw, th),
                    CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                    style = Stroke(width = 3.dp.toPx())
                )
            }
            else -> {
                val c = Offset(size.width / 2f, size.height / 2f)
                val r = minOf(size.width, size.height) * 0.34f
                drawCircle(
                    Brush.radialGradient(listOf(accent, primary, secondary), c - Offset(r * 0.25f, r * 0.25f), r * 1.25f),
                    r,
                    c
                )
                drawCircle(Color.White.copy(alpha = 0.5f), r * 0.24f, c - Offset(r * 0.28f, r * 0.28f))
            }
        }
    }
}

@Composable
fun StarsRow(stars: Int, maxStars: Int = 3, starSize: Dp = 14.dp) {
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        for (i in 1..maxStars) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                tint = if (i <= stars) GoldBright else Color(0xFF3E4466),
                modifier = Modifier.size(starSize)
            )
        }
    }
}
