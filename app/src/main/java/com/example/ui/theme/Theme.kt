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

private val TerraCropDarkColorScheme = darkColorScheme(
    primary = DarkLeafPrimary,
    onPrimary = DarkOnLeafPrimary,
    primaryContainer = DarkCanopyContainer,
    onPrimaryContainer = DarkOnCanopyContainer,
    secondary = DarkOchreSecondary,
    onSecondary = DarkOnOchreSecondary,
    secondaryContainer = DarkTerracottaContainer,
    onSecondaryContainer = DarkOnTerracottaContainer,
    tertiary = DarkRainTeal,
    onTertiary = DarkOnRainTeal,
    tertiaryContainer = DarkSkyMistContainer,
    onTertiaryContainer = DarkOnSkyMistContainer,
    background = DarkLoamBackground,
    onBackground = DarkOnLoam,
    surface = DarkLoamSurface,
    onSurface = DarkOnLoam,
    surfaceVariant = DarkLoamSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = RustErrorContainer,
    onError = OnRustErrorContainer,
)

private val TerraCropLightColorScheme = lightColorScheme(
    primary = ForestPrimary,
    onPrimary = OnForestPrimary,
    primaryContainer = CanopyContainer,
    onPrimaryContainer = OnCanopyContainer,
    secondary = TerracottaSecondary,
    onSecondary = OnTerracottaSecondary,
    secondaryContainer = HarvestOchreContainer,
    onSecondaryContainer = OnHarvestOchreContainer,
    tertiary = RainTealTertiary,
    onTertiary = OnRainTealTertiary,
    tertiaryContainer = SkyMistContainer,
    onTertiaryContainer = OnSkyMistContainer,
    background = ParchmentBackground,
    onBackground = OnParchment,
    surface = WarmLinenSurface,
    onSurface = OnParchment,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = OnWarmSurfaceVariant,
    outline = SoftOutline,
    outlineVariant = SoftOutlineVariant,
    error = RustError,
    onError = OnRustError,
    errorContainer = RustErrorContainer,
    onErrorContainer = OnRustErrorContainer,
)

val TerraCropShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun TerraCropTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> TerraCropDarkColorScheme
        else -> TerraCropLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = TerraCropTypography,
        shapes = TerraCropShapes,
        content = content,
    )
}
