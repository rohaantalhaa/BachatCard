package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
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
    val savingsAccent: Color,
    val savingsContainer: Color,
    val onSavingsContainer: Color,
    val missedDealAccent: Color,
    val missedDealContainer: Color,
    val onMissedDealContainer: Color,
    val cardBorder: Color,
    val inkCapsuleBg: Color,
    val inkCapsuleFg: Color
)

val LocalBachatColors = staticCompositionLocalOf {
    BachatSemanticColors(
        savingsAccent = Emerald500,
        savingsContainer = Emerald100,
        onSavingsContainer = Emerald900,
        missedDealAccent = Amber600,
        missedDealContainer = Amber100,
        onMissedDealContainer = Amber900,
        cardBorder = WalletLightDivider,
        inkCapsuleBg = InkBlack,
        inkCapsuleFg = PureWhite
    )
}

private val LightColorScheme = lightColorScheme(
    primary = InkBlack,
    onPrimary = PureWhite,
    primaryContainer = WalletLightSurfaceAlt,
    onPrimaryContainer = WalletLightInk,
    secondary = Emerald500,
    onSecondary = PureWhite,
    secondaryContainer = Emerald100,
    onSecondaryContainer = Emerald900,
    tertiary = Amber600,
    onTertiary = PureWhite,
    background = WalletLightBg,
    onBackground = WalletLightInk,
    surface = WalletLightSurface,
    onSurface = WalletLightInk,
    surfaceVariant = WalletLightSurfaceAlt,
    onSurfaceVariant = WalletLightMuted,
    outline = WalletLightDivider,
    error = ErrorRedLight
)

private val DarkColorScheme = darkColorScheme(
    primary = WalletDarkInk,
    onPrimary = InkBlack,
    primaryContainer = WalletDarkSurfaceAlt,
    onPrimaryContainer = WalletDarkInk,
    secondary = Emerald300,
    onSecondary = Emerald900,
    secondaryContainer = EmeraldDarkContainer,
    onSecondaryContainer = Emerald100,
    tertiary = Amber400,
    onTertiary = Amber900,
    background = WalletDarkBg,
    onBackground = WalletDarkInk,
    surface = WalletDarkSurface,
    onSurface = WalletDarkInk,
    surfaceVariant = WalletDarkSurfaceAlt,
    onSurfaceVariant = WalletDarkMuted,
    outline = WalletDarkDivider,
    error = ErrorRedDark
)

val BachatShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun BachatCardTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) {
        BachatSemanticColors(
            savingsAccent = Emerald300,
            savingsContainer = EmeraldDarkContainer,
            onSavingsContainer = Emerald100,
            missedDealAccent = Amber400,
            missedDealContainer = AmberDarkContainer,
            onMissedDealContainer = Amber100,
            cardBorder = WalletDarkDivider,
            inkCapsuleBg = WalletDarkInk,
            inkCapsuleFg = InkBlack
        )
    } else {
        BachatSemanticColors(
            savingsAccent = Emerald500,
            savingsContainer = Emerald100,
            onSavingsContainer = Emerald900,
            missedDealAccent = Amber600,
            missedDealContainer = Amber100,
            onMissedDealContainer = Amber900,
            cardBorder = WalletLightDivider,
            inkCapsuleBg = InkBlack,
            inkCapsuleFg = PureWhite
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
