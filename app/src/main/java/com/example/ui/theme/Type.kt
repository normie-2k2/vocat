package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

enum class AppFontOption(val key: String, val displayName: String, val subtitle: String) {
    BE_VIETNAM("be_vietnam", "Be Vietnam Pro", "Tối ưu dấu tiếng Việt, hiện đại"),
    PLUS_JAKARTA("plus_jakarta", "Plus Jakarta Sans", "Hình học gọn gàng, tối giản"),
    LORA("lora", "Lora", "Phong cách sách báo trang nhã"),
    JETBRAINS_MONO("jetbrains_mono", "JetBrains Mono", "Đơn cách sắc nét, dễ đọc IPA");

    companion object {
        fun fromKey(key: String?): AppFontOption =
            entries.find { it.key == key } ?: BE_VIETNAM
    }
}

enum class AppFontScale(val key: String, val displayName: String, val multiplier: Float) {
    SMALL("small", "Nhỏ", 0.92f),
    MEDIUM("medium", "Vừa", 1.0f),
    LARGE("large", "Lớn", 1.12f);

    companion object {
        fun fromKey(key: String?): AppFontScale =
            entries.find { it.key == key } ?: MEDIUM
    }
}

val BeVietnamFontFamily = FontFamily(
    Font(R.font.be_vietnam_pro, FontWeight.Normal),
    Font(R.font.be_vietnam_pro, FontWeight.Medium),
    Font(R.font.be_vietnam_pro, FontWeight.SemiBold),
    Font(R.font.be_vietnam_pro, FontWeight.Bold)
)

val PlusJakartaFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val LoraFontFamily = FontFamily(
    Font(R.font.lora, FontWeight.Normal),
    Font(R.font.lora, FontWeight.Medium),
    Font(R.font.lora, FontWeight.SemiBold),
    Font(R.font.lora, FontWeight.Bold)
)

val JetBrainsMonoFontFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.SemiBold),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

fun AppFontOption.toFontFamily(): FontFamily = when (this) {
    AppFontOption.BE_VIETNAM -> BeVietnamFontFamily
    AppFontOption.PLUS_JAKARTA -> PlusJakartaFontFamily
    AppFontOption.LORA -> LoraFontFamily
    AppFontOption.JETBRAINS_MONO -> JetBrainsMonoFontFamily
}

fun buildVocaBookTypography(
    fontOption: AppFontOption = AppFontOption.BE_VIETNAM,
    scaleMultiplier: Float = 1.0f
): Typography {
    val family = fontOption.toFontFamily()
    val m = scaleMultiplier.coerceIn(0.85f, 1.25f)
    return Typography(
        displaySmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = (32f * m).sp,
            lineHeight = (40f * m).sp,
            letterSpacing = (-0.5).sp
        ),
        headlineLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = (28f * m).sp,
            lineHeight = (36f * m).sp,
            letterSpacing = (-0.25).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = (24f * m).sp,
            lineHeight = (32f * m).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = (20f * m).sp,
            lineHeight = (28f * m).sp
        ),
        titleLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = (19f * m).sp,
            lineHeight = (26f * m).sp
        ),
        titleMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = (16f * m).sp,
            lineHeight = (22f * m).sp,
            letterSpacing = 0.1.sp
        ),
        titleSmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Medium,
            fontSize = (14f * m).sp,
            lineHeight = (20f * m).sp,
            letterSpacing = 0.1.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = (16f * m).sp,
            lineHeight = (24f * m).sp
        ),
        bodyMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = (14f * m).sp,
            lineHeight = (20f * m).sp
        ),
        bodySmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = (12f * m).sp,
            lineHeight = (16f * m).sp
        ),
        labelLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = (14f * m).sp,
            lineHeight = (20f * m).sp
        ),
        labelMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Medium,
            fontSize = (12f * m).sp,
            lineHeight = (16f * m).sp
        ),
        labelSmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Medium,
            fontSize = (11f * m).sp,
            lineHeight = (14f * m).sp
        )
    )
}
