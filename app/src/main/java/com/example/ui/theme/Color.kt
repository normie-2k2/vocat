package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// High-Contrast Modern Minimalist Blue Palette — Light Mode
val BluePrimaryLight = Color(0xFF1D4ED8)
val OnBluePrimaryLight = Color(0xFFFFFFFF)
val BluePrimaryContainerLight = Color(0xFFDBEAFE)
val OnBluePrimaryContainerLight = Color(0xFF172554)

val BlueSecondaryLight = Color(0xFF0369A1)
val OnBlueSecondaryLight = Color(0xFFFFFFFF)
val BlueSecondaryContainerLight = Color(0xFFE0F2FE)
val OnBlueSecondaryContainerLight = Color(0xFF082F49)

val BlueTertiaryLight = Color(0xFF0F766E)
val OnBlueTertiaryLight = Color(0xFFFFFFFF)
val BlueTertiaryContainerLight = Color(0xFFCCFBF1)
val OnBlueTertiaryContainerLight = Color(0xFF134E4A)

// Distinct cool canvas so crisp white cards pop clearly
val BackgroundLight = Color(0xFFF0F4FA)
val OnBackgroundLight = Color(0xFF090F1D)
val SurfaceLight = Color(0xFFFFFFFF)
val OnSurfaceLight = Color(0xFF090F1D)
val SurfaceVariantLight = Color(0xFFE5ECF6)
val OnSurfaceVariantLight = Color(0xFF334155)
val OutlineLight = Color(0xFF94A3B8)
val OutlineVariantLight = Color(0xFFCBD5E1)

val SurfaceContainerLowestLight = Color(0xFFFFFFFF)
val SurfaceContainerLowLight = Color(0xFFF6F9FE)
val SurfaceContainerLight = Color(0xFFEDF2FA)
val SurfaceContainerHighLight = Color(0xFFE2EAF6)
val SurfaceContainerHighestLight = Color(0xFFD6E2F2)

val ErrorLight = Color(0xFFDC2626)
val OnErrorLight = Color(0xFFFFFFFF)
val ErrorContainerLight = Color(0xFFFEE2E2)
val OnErrorContainerLight = Color(0xFF7F1D1D)

// High-Contrast Modern Minimalist Blue Palette — Dark Mode
val BluePrimaryDark = Color(0xFF60A5FA)
val OnBluePrimaryDark = Color(0xFF061A3D)
val BluePrimaryContainerDark = Color(0xFF1A3A70)
val OnBluePrimaryContainerDark = Color(0xFFEFF6FF)

val BlueSecondaryDark = Color(0xFF38BDF8)
val OnBlueSecondaryDark = Color(0xFF06253B)
val BlueSecondaryContainerDark = Color(0xFF0D3B5E)
val OnBlueSecondaryContainerDark = Color(0xFFE0F2FE)

val BlueTertiaryDark = Color(0xFF2DD4BF)
val OnBlueTertiaryDark = Color(0xFF042F2E)
val BlueTertiaryContainerDark = Color(0xFF115E59)
val OnBlueTertiaryContainerDark = Color(0xFFCCFBF1)

// Deep midnight canvas with clearly elevated card surfaces & high-contrast ink
val BackgroundDark = Color(0xFF060B16)
val OnBackgroundDark = Color(0xFFF8FAFC)
val SurfaceDark = Color(0xFF10192D)
val OnSurfaceDark = Color(0xFFF8FAFC)
val SurfaceVariantDark = Color(0xFF1C2A46)
val OnSurfaceVariantDark = Color(0xFFCBD5E1)
val OutlineDark = Color(0xFF475C82)
val OutlineVariantDark = Color(0xFF263859)

val SurfaceContainerLowestDark = Color(0xFF050912)
val SurfaceContainerLowDark = Color(0xFF15213A)
val SurfaceContainerDark = Color(0xFF1A2845)
val SurfaceContainerHighDark = Color(0xFF213254)
val SurfaceContainerHighestDark = Color(0xFF293E66)

val ErrorDark = Color(0xFFF87171)
val OnErrorDark = Color(0xFF450A0A)
val ErrorContainerDark = Color(0xFF7F1D1D)
val OnErrorContainerDark = Color(0xFFFEE2E2)

// Monochrome Editorial Black & White Palette — Light
val MonoPrimaryLight = Color(0xFF09090B)
val OnMonoPrimaryLight = Color(0xFFFFFFFF)
val MonoPrimaryContainerLight = Color(0xFFE4E4E7)
val OnMonoPrimaryContainerLight = Color(0xFF09090B)
val MonoBackgroundLight = Color(0xFFF4F4F5)
val MonoSurfaceLight = Color(0xFFFFFFFF)
val MonoSurfaceVariantLight = Color(0xFFE4E4E7)
val MonoOnSurfaceVariantLight = Color(0xFF3F3F46)
val MonoOutlineLight = Color(0xFF71717A)
val MonoOutlineVariantLight = Color(0xFFD4D4D8)
val MonoSurfaceContainerLowLight = Color(0xFFFAFAFA)
val MonoSurfaceContainerLight = Color(0xFFF4F4F5)
val MonoSurfaceContainerHighLight = Color(0xFFE4E4E7)
val MonoSurfaceContainerHighestLight = Color(0xFFD4D4D8)

// Monochrome Editorial Black & White Palette — Dark
val MonoPrimaryDark = Color(0xFFFAFAFA)
val OnMonoPrimaryDark = Color(0xFF09090B)
val MonoPrimaryContainerDark = Color(0xFF27272A)
val OnMonoPrimaryContainerDark = Color(0xFFFAFAFA)
val MonoBackgroundDark = Color(0xFF050505)
val MonoSurfaceDark = Color(0xFF121214)
val MonoSurfaceVariantDark = Color(0xFF27272A)
val MonoOnSurfaceVariantDark = Color(0xFFD4D4D8)
val MonoOutlineDark = Color(0xFF71717A)
val MonoOutlineVariantDark = Color(0xFF27272A)
val MonoSurfaceContainerLowDark = Color(0xFF18181B)
val MonoSurfaceContainerDark = Color(0xFF1F1F23)
val MonoSurfaceContainerHighDark = Color(0xFF27272A)
val MonoSurfaceContainerHighestDark = Color(0xFF323238)

// Hero Gradient Stops
val HeroBlueStartLight = Color(0xFF1D4ED8)
val HeroBlueEndLight = Color(0xFF0284C7)
val HeroBlueStartDark = Color(0xFF1E3A8A)
val HeroBlueEndDark = Color(0xFF0C4A6E)
val HeroMonoStartLight = Color(0xFF18181B)
val HeroMonoEndLight = Color(0xFF3F3F46)
val HeroMonoStartDark = Color(0xFF18181B)
val HeroMonoEndDark = Color(0xFF27272A)

// Semantic Status & Book Accent Tokens
val SuccessGreenLight = Color(0xFF059669)
val SuccessGreenDark = Color(0xFF34D399)
val WarningAmberLight = Color(0xFFD97706)
val WarningAmberDark = Color(0xFFFBBF24)

data class BookAccent(
    val key: String,
    val label: String,
    val colorLight: Color,
    val colorDark: Color
)

val BookAccentPalette = listOf(
    BookAccent("cobalt", "Xanh Cobalt", Color(0xFF1D4ED8), Color(0xFF60A5FA)),
    BookAccent("sky", "Xanh Trời", Color(0xFF0369A1), Color(0xFF38BDF8)),
    BookAccent("teal", "Xanh Ngọc", Color(0xFF0F766E), Color(0xFF2DD4BF)),
    BookAccent("indigo", "Tím Chàm", Color(0xFF4338CA), Color(0xFF818CF8)),
    BookAccent("emerald", "Xanh Lá", Color(0xFF047857), Color(0xFF34D399)),
    BookAccent("amber", "Hổ Phách", Color(0xFFB45309), Color(0xFFFBBF24)),
    BookAccent("rose", "Hồng San Hô", Color(0xFFBE123C), Color(0xFFFB7185)),
    BookAccent("slate", "Xám Đá", Color(0xFF334155), Color(0xFFCBD5E1))
)

fun bookAccentColor(key: String, isDark: Boolean, isMonochrome: Boolean = false): Color {
    if (isMonochrome) {
        return if (isDark) Color(0xFFE4E4E7) else Color(0xFF18181B)
    }
    val accent = BookAccentPalette.find { it.key == key } ?: BookAccentPalette.first()
    return if (isDark) accent.colorDark else accent.colorLight
}
