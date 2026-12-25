package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ChampionsColorScheme = darkColorScheme(
    primary = GoldPrimary,
    onPrimary = ArenaVoid,
    primaryContainer = GoldDeep,
    onPrimaryContainer = GoldBright,
    secondary = GemCyan,
    onSecondary = ArenaVoid,
    secondaryContainer = ArenaPanelLight,
    onSecondaryContainer = IvoryText,
    tertiary = EmeraldBright,
    onTertiary = ArenaVoid,
    background = ArenaMidnight,
    onBackground = IvoryText,
    surface = ArenaPanelDark,
    onSurface = IvoryText,
    surfaceVariant = ArenaPanelMid,
    onSurfaceVariant = MutedBlueText,
    outline = GoldRich,
    outlineVariant = ArenaPanelLight,
    error = RubyRed,
    onError = IvoryText
)

val ChampionsShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CarromBilliardsTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ChampionsColorScheme,
        typography = AppTypography,
        shapes = ChampionsShapes,
        content = content
    )
}
