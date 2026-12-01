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
    primary = DarkFlame,
    onPrimary = OnDarkFlame,
    primaryContainer = DarkFlameContainer,
    onPrimaryContainer = OnDarkFlameContainer,
    secondary = DarkMustard,
    onSecondary = OnDarkMustard,
    secondaryContainer = DarkMustardContainer,
    onSecondaryContainer = OnDarkMustardContainer,
    tertiary = DarkPickle,
    onTertiary = OnDarkPickle,
    tertiaryContainer = DarkPickleContainer,
    onTertiaryContainer = OnDarkPickleContainer,
    background = DarkGrillBg,
    onBackground = DarkCreamText,
    surface = DarkGrillSurface,
    onSurface = DarkCreamText,
    surfaceVariant = DarkGrillCard,
    onSurfaceVariant = DarkMutedText,
    outline = DarkOutline
)

private val LightColorScheme = lightColorScheme(
    primary = FlameRed,
    onPrimary = OnFlameRed,
    primaryContainer = FlameContainer,
    onPrimaryContainer = OnFlameContainer,
    secondary = MustardGold,
    onSecondary = OnMustardGold,
    secondaryContainer = MustardContainer,
    onSecondaryContainer = OnMustardContainer,
    tertiary = PickleGreen,
    onTertiary = OnPickleGreen,
    tertiaryContainer = PickleContainer,
    onTertiaryContainer = OnPickleContainer,
    background = SesameCream,
    onBackground = EspressoInk,
    surface = CrispAlabaster,
    onSurface = EspressoInk,
    surfaceVariant = SoftBrioche,
    onSurfaceVariant = RoastedBrown,
    outline = WarmOutline
)

private val BiteQrShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BiteQrTheme(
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
        typography = BiteQrTypography,
        shapes = BiteQrShapes,
        content = content
    )
}
