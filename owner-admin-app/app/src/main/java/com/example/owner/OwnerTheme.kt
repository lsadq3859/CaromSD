package com.example.owner

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val ArenaVoid = Color(0xFF0A1120)
val PanelNavy = Color(0xFF131D33)
val PanelElevated = Color(0xFF1B2846)
val PanelStroke = Color(0xFF2B3D63)
val GoldBright = Color(0xFFF6D365)
val GoldPrimary = Color(0xFFD9A93B)
val GoldDeep = Color(0xFF6B4E12)
val EmeraldBright = Color(0xFF34D399)
val EmeraldContainer = Color(0xFF0E3A2F)
val RubyRed = Color(0xFFF87171)
val RubyContainer = Color(0xFF3D171C)
val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFFB4C0D8)

private val OwnerColorScheme = darkColorScheme(
    primary = GoldPrimary,
    onPrimary = Color(0xFF1B1202),
    primaryContainer = GoldDeep,
    onPrimaryContainer = GoldBright,
    secondary = EmeraldBright,
    onSecondary = Color(0xFF042219),
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = EmeraldBright,
    error = RubyRed,
    onError = Color(0xFF2A0509),
    errorContainer = RubyContainer,
    onErrorContainer = RubyRed,
    background = ArenaVoid,
    onBackground = TextPrimary,
    surface = PanelNavy,
    onSurface = TextPrimary,
    surfaceVariant = PanelElevated,
    onSurfaceVariant = TextSecondary,
    outline = PanelStroke
)

private val OwnerTypography = Typography(
    headlineSmall = TextStyle(
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Bold,
        color = TextPrimary
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Bold,
        color = TextPrimary
    ),
    titleSmall = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
        color = TextPrimary
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = TextPrimary
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = TextSecondary
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Bold
    )
)

@Composable
fun OwnerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = OwnerColorScheme,
        typography = OwnerTypography,
        content = content
    )
}
