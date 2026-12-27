package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class AppThemeMode(val key: String, val displayName: String) {
    SYSTEM("system", "Theo máy"),
    LIGHT("light", "Sáng"),
    DARK("dark", "Tối"),
    MONO_LIGHT("mono_light", "Trắng Đen"),
    MONO_DARK("mono_dark", "Đen Trắng");

    val isMonochrome: Boolean
        get() = this == MONO_LIGHT || this == MONO_DARK

    companion object {
        fun fromKey(key: String?): AppThemeMode =
            entries.find { it.key == key } ?: SYSTEM
    }
}

private val LightColorScheme = lightColorScheme(
    primary = BluePrimaryLight,
    onPrimary = OnBluePrimaryLight,
    primaryContainer = BluePrimaryContainerLight,
    onPrimaryContainer = OnBluePrimaryContainerLight,
    secondary = BlueSecondaryLight,
    onSecondary = OnBlueSecondaryLight,
    secondaryContainer = BlueSecondaryContainerLight,
    onSecondaryContainer = OnBlueSecondaryContainerLight,
    tertiary = BlueTertiaryLight,
    onTertiary = OnBlueTertiaryLight,
    tertiaryContainer = BlueTertiaryContainerLight,
    onTertiaryContainer = OnBlueTertiaryContainerLight,
    background = BackgroundLight,
    onBackground = OnBackgroundLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    surfaceContainerLowest = SurfaceContainerLowestLight,
    surfaceContainerLow = SurfaceContainerLowLight,
    surfaceContainer = SurfaceContainerLight,
    surfaceContainerHigh = SurfaceContainerHighLight,
    surfaceContainerHighest = SurfaceContainerHighestLight,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = BluePrimaryDark,
    onPrimary = OnBluePrimaryDark,
    primaryContainer = BluePrimaryContainerDark,
    onPrimaryContainer = OnBluePrimaryContainerDark,
    secondary = BlueSecondaryDark,
    onSecondary = OnBlueSecondaryDark,
    secondaryContainer = BlueSecondaryContainerDark,
    onSecondaryContainer = OnBlueSecondaryContainerDark,
    tertiary = BlueTertiaryDark,
    onTertiary = OnBlueTertiaryDark,
    tertiaryContainer = BlueTertiaryContainerDark,
    onTertiaryContainer = OnBlueTertiaryContainerDark,
    background = BackgroundDark,
    onBackground = OnBackgroundDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    surfaceContainerLowest = SurfaceContainerLowestDark,
    surfaceContainerLow = SurfaceContainerLowDark,
    surfaceContainer = SurfaceContainerDark,
    surfaceContainerHigh = SurfaceContainerHighDark,
    surfaceContainerHighest = SurfaceContainerHighestDark,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark
)

private val MonochromeLightColorScheme = lightColorScheme(
    primary = MonoPrimaryLight,
    onPrimary = OnMonoPrimaryLight,
    primaryContainer = MonoPrimaryContainerLight,
    onPrimaryContainer = OnMonoPrimaryContainerLight,
    secondary = MonoPrimaryLight,
    onSecondary = OnMonoPrimaryLight,
    secondaryContainer = MonoSurfaceVariantLight,
    onSecondaryContainer = MonoPrimaryLight,
    tertiary = MonoOnSurfaceVariantLight,
    onTertiary = OnMonoPrimaryLight,
    tertiaryContainer = MonoSurfaceVariantLight,
    onTertiaryContainer = MonoPrimaryLight,
    background = MonoBackgroundLight,
    onBackground = MonoPrimaryLight,
    surface = MonoSurfaceLight,
    onSurface = MonoPrimaryLight,
    surfaceVariant = MonoSurfaceVariantLight,
    onSurfaceVariant = MonoOnSurfaceVariantLight,
    outline = MonoOutlineLight,
    outlineVariant = MonoOutlineVariantLight,
    surfaceContainerLowest = MonoSurfaceLight,
    surfaceContainerLow = MonoSurfaceContainerLowLight,
    surfaceContainer = MonoSurfaceContainerLight,
    surfaceContainerHigh = MonoSurfaceContainerHighLight,
    surfaceContainerHighest = MonoSurfaceContainerHighestLight,
    error = MonoPrimaryLight,
    onError = OnMonoPrimaryLight,
    errorContainer = MonoPrimaryContainerLight,
    onErrorContainer = MonoPrimaryLight
)

private val MonochromeDarkColorScheme = darkColorScheme(
    primary = MonoPrimaryDark,
    onPrimary = OnMonoPrimaryDark,
    primaryContainer = MonoPrimaryContainerDark,
    onPrimaryContainer = OnMonoPrimaryContainerDark,
    secondary = MonoPrimaryDark,
    onSecondary = OnMonoPrimaryDark,
    secondaryContainer = MonoSurfaceVariantDark,
    onSecondaryContainer = MonoPrimaryDark,
    tertiary = MonoOnSurfaceVariantDark,
    onTertiary = OnMonoPrimaryDark,
    tertiaryContainer = MonoSurfaceVariantDark,
    onTertiaryContainer = MonoPrimaryDark,
    background = MonoBackgroundDark,
    onBackground = MonoPrimaryDark,
    surface = MonoSurfaceDark,
    onSurface = MonoPrimaryDark,
    surfaceVariant = MonoSurfaceVariantDark,
    onSurfaceVariant = MonoOnSurfaceVariantDark,
    outline = MonoOutlineDark,
    outlineVariant = MonoOutlineVariantDark,
    surfaceContainerLowest = MonoBackgroundDark,
    surfaceContainerLow = MonoSurfaceContainerLowDark,
    surfaceContainer = MonoSurfaceContainerDark,
    surfaceContainerHigh = MonoSurfaceContainerHighDark,
    surfaceContainerHighest = MonoSurfaceContainerHighestDark,
    error = MonoPrimaryDark,
    onError = OnMonoPrimaryDark,
    errorContainer = MonoPrimaryContainerDark,
    onErrorContainer = MonoPrimaryDark
)

val VocaBookShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

val LocalIsDarkTheme = staticCompositionLocalOf { false }
val LocalIsMonochromeTheme = staticCompositionLocalOf { false }
val LocalUiScale = staticCompositionLocalOf { 1.0f }

@Composable
fun VocaBookTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    fontOption: AppFontOption = AppFontOption.BE_VIETNAM,
    uiScale: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val clampedScale = uiScale.coerceIn(0.85f, 1.25f)
    val darkTheme = when (themeMode) {
        AppThemeMode.LIGHT, AppThemeMode.MONO_LIGHT -> false
        AppThemeMode.DARK, AppThemeMode.MONO_DARK -> true
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val isMono = themeMode.isMonochrome
    val colorScheme = when {
        isMono && darkTheme -> MonochromeDarkColorScheme
        isMono && !darkTheme -> MonochromeLightColorScheme
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }
    val typography = buildVocaBookTypography(fontOption = fontOption, scaleMultiplier = clampedScale)
    val baseDensity = androidx.compose.ui.platform.LocalDensity.current
    val scaledDensity = androidx.compose.runtime.remember(baseDensity, clampedScale) {
        // Gently scale dp (buttons/icons/spacing) while keeping text scaled via typography
        val dpFactor = 1f + (clampedScale - 1f) * 0.55f
        androidx.compose.ui.unit.Density(
            density = baseDensity.density * dpFactor,
            fontScale = baseDensity.fontScale
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(
        LocalIsDarkTheme provides darkTheme,
        LocalIsMonochromeTheme provides isMono,
        LocalUiScale provides clampedScale,
        androidx.compose.ui.platform.LocalDensity provides scaledDensity
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = VocaBookShapes,
            content = content
        )
    }
}
