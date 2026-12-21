package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class BachatSemanticColors(
    val canvasTop: Color,
    val canvasMid: Color,
    val canvasBottom: Color,
    val cardElevated: Color,
    val cardBorder: Color,
    val savingsAccent: Color,
    val savingsContainer: Color,
    val onSavingsContainer: Color,
    val missedDealAccent: Color,
    val missedDealContainer: Color,
    val onMissedDealContainer: Color,
    val pastelTileBg: Color,
    val pastelTileBorder: Color,
    val inkCapsuleBg: Color,
    val inkCapsuleFg: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val subtleSurface: Color,
    val navIndicatorBg: Color,
    val navIndicatorFg: Color,
    val wavePrimary: Color,
    val waveSecondary: Color,
    val peakDot: Color
)

val LocalBachatColors = staticCompositionLocalOf {
    BachatSemanticColors(
        canvasTop = EditorialCanvasTop,
        canvasMid = EditorialCanvasMid,
        canvasBottom = EditorialCanvasBottom,
        cardElevated = EditorialPureWhite,
        cardBorder = EditorialWarmHairline,
        savingsAccent = ForestEmerald,
        savingsContainer = ForestEmeraldWash,
        onSavingsContainer = ForestEmeraldDeep,
        missedDealAccent = EditorialAmber,
        missedDealContainer = EditorialAmberWash,
        onMissedDealContainer = EditorialAmberInk,
        pastelTileBg = EditorialPillSurface,
        pastelTileBorder = EditorialHairline,
        inkCapsuleBg = EditorialCharcoal,
        inkCapsuleFg = EditorialPureWhite,
        heroStart = ForestEmerald,
        heroEnd = ForestEmeraldDeep,
        subtleSurface = EditorialPillSurface,
        navIndicatorBg = Color(0xFFE3EFE9),
        navIndicatorFg = ForestEmerald,
        wavePrimary = ForestEmerald,
        waveSecondary = EditorialAmber,
        peakDot = ForestEmerald
    )
}

private val LightEditorialColorScheme = lightColorScheme(
    primary = ForestEmerald,
    onPrimary = Color.White,
    primaryContainer = ForestEmeraldWash,
    onPrimaryContainer = ForestEmeraldDeep,
    secondary = EditorialSlateMuted,
    onSecondary = Color.White,
    secondaryContainer = EditorialPillSurface,
    onSecondaryContainer = EditorialCharcoal,
    tertiary = ForestEmeraldDeep,
    onTertiary = Color.White,
    tertiaryContainer = ForestEmeraldWash,
    onTertiaryContainer = ForestEmeraldDeep,
    background = EditorialPaperBg,
    onBackground = EditorialCharcoal,
    surface = EditorialPureWhite,
    onSurface = EditorialCharcoal,
    surfaceVariant = EditorialPillSurface,
    onSurfaceVariant = EditorialSlateMuted,
    outline = EditorialHairline,
    error = ErrorRedLight
)

private val DarkEditorialColorScheme = darkColorScheme(
    primary = DarkEmerald,
    onPrimary = ObsidianBg,
    primaryContainer = DarkEmeraldWash,
    onPrimaryContainer = ObsidianInk,
    secondary = ObsidianMuted,
    onSecondary = ObsidianBg,
    secondaryContainer = ObsidianElevated,
    onSecondaryContainer = ObsidianInk,
    tertiary = DarkEmerald,
    onTertiary = ObsidianBg,
    tertiaryContainer = DarkEmeraldWash,
    onTertiaryContainer = DarkEmeraldInk,
    background = ObsidianBg,
    onBackground = ObsidianInk,
    surface = ObsidianSurface,
    onSurface = ObsidianInk,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = ObsidianMuted,
    outline = ObsidianHairline,
    error = ErrorRedDark
)

val BachatShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun BachatCardTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkEditorialColorScheme else LightEditorialColorScheme
    val semanticColors = if (darkTheme) {
        BachatSemanticColors(
            canvasTop = ObsidianBg,
            canvasMid = ObsidianBg,
            canvasBottom = ObsidianBg,
            cardElevated = ObsidianElevated,
            cardBorder = ObsidianHairline,
            savingsAccent = DarkEmerald,
            savingsContainer = DarkEmeraldWash,
            onSavingsContainer = DarkEmeraldInk,
            missedDealAccent = Color(0xFFFBBF24),
            missedDealContainer = Color(0xFF382A0F),
            onMissedDealContainer = Color(0xFFFDE68A),
            pastelTileBg = ObsidianElevated,
            pastelTileBorder = ObsidianHairline,
            inkCapsuleBg = ObsidianInk,
            inkCapsuleFg = ObsidianBg,
            heroStart = DarkEmerald,
            heroEnd = ForestEmerald,
            subtleSurface = ObsidianElevated,
            navIndicatorBg = Color.Transparent,
            navIndicatorFg = DarkEmerald,
            wavePrimary = DarkEmerald,
            waveSecondary = Color(0xFFFBBF24),
            peakDot = DarkEmerald
        )
    } else {
        BachatSemanticColors(
            canvasTop = EditorialCanvasTop,
            canvasMid = EditorialCanvasMid,
            canvasBottom = EditorialCanvasBottom,
            cardElevated = EditorialPureWhite,
            cardBorder = EditorialWarmHairline,
            savingsAccent = ForestEmerald,
            savingsContainer = ForestEmeraldWash,
            onSavingsContainer = ForestEmeraldDeep,
            missedDealAccent = EditorialAmber,
            missedDealContainer = EditorialAmberWash,
            onMissedDealContainer = EditorialAmberInk,
            pastelTileBg = EditorialPillSurface,
            pastelTileBorder = EditorialWarmHairline,
            inkCapsuleBg = EditorialCharcoal,
            inkCapsuleFg = EditorialPureWhite,
            heroStart = ForestEmerald,
            heroEnd = ForestEmeraldDeep,
            subtleSurface = EditorialPillSurface,
            navIndicatorBg = Color(0xFFE3EFE9),
            navIndicatorFg = ForestEmerald,
            wavePrimary = ForestEmerald,
            waveSecondary = EditorialAmber,
            peakDot = ForestEmerald
        )
    }

    CompositionLocalProvider(LocalBachatColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = BachatShapes,
            content = content
        )
    }
}
