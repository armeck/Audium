package com.example.ui.theme

import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.ThemeMode

private val LocalIsDarkTheme = compositionLocalOf { false }

@Immutable
data class FolderColorSwatch(
    val iconTint: Color,
    val containerColor: Color,
    val onContainerColor: Color,
)

private val DarkColorScheme = darkColorScheme(
    primary = TealPrimaryDark,
    onPrimary = TealOnPrimaryDark,
    primaryContainer = TealPrimaryContainerDark,
    onPrimaryContainer = TealOnPrimaryContainerDark,
    secondary = SlateSecondaryDark,
    onSecondary = SlateOnSecondaryDark,
    secondaryContainer = SlateSecondaryContainerDark,
    onSecondaryContainer = SlateOnSecondaryContainerDark,
    tertiary = IndigoTertiaryDark,
    onTertiary = IndigoOnTertiaryDark,
    tertiaryContainer = IndigoTertiaryContainerDark,
    onTertiaryContainer = IndigoOnTertiaryContainerDark,
    background = SurfaceDark,
    onBackground = OnSurfaceDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceContainerLowest = SurfaceDark,
    surfaceContainerLow = SurfaceContainerLowDark,
    surfaceContainer = SurfaceContainerDark,
    surfaceContainerHigh = SurfaceContainerHighDark,
    surfaceContainerHighest = SurfaceContainerHighestDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
)

private val LightColorScheme = lightColorScheme(
    primary = TealPrimaryLight,
    onPrimary = TealOnPrimaryLight,
    primaryContainer = TealPrimaryContainerLight,
    onPrimaryContainer = TealOnPrimaryContainerLight,
    secondary = SlateSecondaryLight,
    onSecondary = SlateOnSecondaryLight,
    secondaryContainer = SlateSecondaryContainerLight,
    onSecondaryContainer = SlateOnSecondaryContainerLight,
    tertiary = IndigoTertiaryLight,
    onTertiary = IndigoOnTertiaryLight,
    tertiaryContainer = IndigoTertiaryContainerLight,
    onTertiaryContainer = IndigoOnTertiaryContainerLight,
    background = SurfaceLight,
    onBackground = OnSurfaceLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceContainerLowest = SurfaceLight,
    surfaceContainerLow = SurfaceContainerLowLight,
    surfaceContainer = SurfaceContainerLight,
    surfaceContainerHigh = SurfaceContainerHighLight,
    surfaceContainerHighest = SurfaceContainerHighestLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
)

val AudiumShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

/**
 * Shared Material 3 Expressive spring physics used across morphing shapes,
 * artwork breathing, layout shifts, and interactive transitions.
 */
object AudiumMotion {
    fun <T> spatialSpring() = spring<T>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )

    fun morphCornerSpring() = spring<Dp>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMedium,
    )

    fun scaleSpring() = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )
}

@Composable
fun isDarkThemeMode(themeMode: ThemeMode): Boolean = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK, ThemeMode.TRUE_BLACK -> true
}

@Composable
fun unreadBadgeColor(): Color =
    if (LocalIsDarkTheme.current) UnreadBadgeRedDark else UnreadBadgeRedLight

@Composable
fun onUnreadBadgeColor(): Color = OnUnreadBadgeRed

@Composable
fun folderColorSwatch(colorKey: String): FolderColorSwatch {
    val isDark = LocalIsDarkTheme.current
    return when (colorKey) {
        "red" -> if (isDark) {
            FolderColorSwatch(FolderRedTintDark, FolderRedContainerDark, FolderRedTintDark)
        } else {
            FolderColorSwatch(FolderRedTintLight, FolderRedContainerLight, FolderRedTintLight)
        }
        "orange" -> if (isDark) {
            FolderColorSwatch(FolderOrangeTintDark, FolderOrangeContainerDark, FolderOrangeTintDark)
        } else {
            FolderColorSwatch(FolderOrangeTintLight, FolderOrangeContainerLight, FolderOrangeTintLight)
        }
        "yellow" -> if (isDark) {
            FolderColorSwatch(FolderYellowTintDark, FolderYellowContainerDark, FolderYellowTintDark)
        } else {
            FolderColorSwatch(FolderYellowTintLight, FolderYellowContainerLight, FolderYellowTintLight)
        }
        "green" -> if (isDark) {
            FolderColorSwatch(FolderGreenTintDark, FolderGreenContainerDark, FolderGreenTintDark)
        } else {
            FolderColorSwatch(FolderGreenTintLight, FolderGreenContainerLight, FolderGreenTintLight)
        }
        "teal" -> if (isDark) {
            FolderColorSwatch(FolderTealTintDark, FolderTealContainerDark, FolderTealTintDark)
        } else {
            FolderColorSwatch(FolderTealTintLight, FolderTealContainerLight, FolderTealTintLight)
        }
        "blue" -> if (isDark) {
            FolderColorSwatch(FolderBlueTintDark, FolderBlueContainerDark, FolderBlueTintDark)
        } else {
            FolderColorSwatch(FolderBlueTintLight, FolderBlueContainerLight, FolderBlueTintLight)
        }
        "indigo" -> if (isDark) {
            FolderColorSwatch(FolderIndigoTintDark, FolderIndigoContainerDark, FolderIndigoTintDark)
        } else {
            FolderColorSwatch(FolderIndigoTintLight, FolderIndigoContainerLight, FolderIndigoTintLight)
        }
        "purple" -> if (isDark) {
            FolderColorSwatch(FolderPurpleTintDark, FolderPurpleContainerDark, FolderPurpleTintDark)
        } else {
            FolderColorSwatch(FolderPurpleTintLight, FolderPurpleContainerLight, FolderPurpleTintLight)
        }
        "pink" -> if (isDark) {
            FolderColorSwatch(FolderPinkTintDark, FolderPinkContainerDark, FolderPinkTintDark)
        } else {
            FolderColorSwatch(FolderPinkTintLight, FolderPinkContainerLight, FolderPinkTintLight)
        }
        else -> FolderColorSwatch(
            iconTint = MaterialTheme.colorScheme.primary,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            onContainerColor = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

@Composable
fun AudiumTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    useTrueBlackInDarkMode: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val darkTheme = isDarkThemeMode(themeMode)
    val baseColorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val applyTrueBlack = themeMode == ThemeMode.TRUE_BLACK || (darkTheme && useTrueBlackInDarkMode)
    val colorScheme = if (applyTrueBlack) {
        baseColorScheme.copy(
            background = TrueBlackSurface,
            surface = TrueBlackSurface,
            surfaceContainerLowest = TrueBlackSurface,
            surfaceContainerLow = TrueBlackSurfaceLow,
            surfaceContainer = TrueBlackSurfaceContainer,
            surfaceContainerHigh = TrueBlackSurfaceHigh,
            surfaceContainerHighest = TrueBlackSurfaceHighest,
        )
    } else {
        baseColorScheme
    }

    CompositionLocalProvider(LocalIsDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AudiumShapes,
            content = content,
        )
    }
}
