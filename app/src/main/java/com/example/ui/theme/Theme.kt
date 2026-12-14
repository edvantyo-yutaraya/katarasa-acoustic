package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = AmberGoldDark,
    onPrimary = OnAmberGoldDark,
    primaryContainer = AmberContainerDark,
    onPrimaryContainer = OnAmberContainerDark,
    secondary = TerracottaDark,
    onSecondary = OnTerracottaDark,
    secondaryContainer = TerracottaContainerDark,
    onSecondaryContainer = OnTerracottaContainerDark,
    tertiary = SageLiveDark,
    onTertiary = OnSageLiveDark,
    tertiaryContainer = SageContainerDark,
    onTertiaryContainer = OnSageContainerDark,
    background = EspressoBgDark,
    onBackground = OatCreamDark,
    surface = WalnutSurfaceDark,
    onSurface = OatCreamDark,
    surfaceVariant = MahoganyContainerDark,
    onSurfaceVariant = ToastedAlmondDark,
    surfaceContainerLowest = EspressoBgDark,
    surfaceContainerLow = WalnutSurfaceDark,
    surfaceContainer = MahoganyContainerDark,
    surfaceContainerHigh = StageElevatedDark,
    surfaceContainerHighest = ColorTokenHighestDark,
    outline = EspressoOutlineDark,
    outlineVariant = EspressoOutlineVariantDark,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark
)

private val ColorTokenHighestDark
    get() = androidx.compose.ui.graphics.Color(0xFF403127)

private val LightColorScheme = lightColorScheme(
    primary = CaramelAmberLight,
    onPrimary = OnCaramelLight,
    primaryContainer = CaramelContainerLight,
    onPrimaryContainer = OnCaramelContainerLight,
    secondary = TerracottaLight,
    onSecondary = OnTerracottaLight,
    secondaryContainer = TerracottaContainerLight,
    onSecondaryContainer = OnTerracottaContainerLight,
    tertiary = SageLiveLight,
    onTertiary = OnSageLiveLight,
    tertiaryContainer = SageContainerLight,
    onTertiaryContainer = OnSageContainerLight,
    background = OatCreamLight,
    onBackground = EspressoInkLight,
    surface = LatteSurfaceLight,
    onSurface = EspressoInkLight,
    surfaceVariant = LatteContainerLight,
    onSurfaceVariant = RoastMutedLight,
    outline = LatteOutlineLight,
    outlineVariant = LatteOutlineVariantLight,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight
)

val NadaKafeShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NadaKafeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = NadaKafeTypography,
        shapes = NadaKafeShapes,
        content = content
    )
}
