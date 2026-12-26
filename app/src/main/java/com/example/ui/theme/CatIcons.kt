package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Minimalist single-stroke cat-themed vector icons for navigation tabs and settings rows.
 */
object CatIcons {

    private fun buildCatIcon(
        name: String,
        filled: Boolean = false,
        block: ImageVector.Builder.(Float) -> Unit
    ): ImageVector {
        val strokeW = if (filled) 2.2f else 1.8f
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            block(strokeW)
        }.build()
    }

    private fun PathBuilder.catHeadOutline() {
        // Minimalist pointed cat ears + rounded chin silhouette
        moveTo(4.5f, 10.5f)
        lineTo(5.2f, 4.2f)
        lineTo(9.4f, 7.2f)
        quadTo(12f, 6.6f, 14.6f, 7.2f)
        lineTo(18.8f, 4.2f)
        lineTo(19.5f, 10.5f)
        curveTo(20.6f, 13.0f, 19.6f, 17.6f, 16.5f, 19.3f)
        curveTo(14.0f, 20.6f, 10.0f, 20.6f, 7.5f, 19.3f)
        curveTo(4.4f, 17.6f, 3.4f, 13.0f, 4.5f, 10.5f)
        close()
    }

    // 1. Add Tab: Cat head + plus sign
    val AddOutlined: ImageVector by lazy { makeAdd(filled = false) }
    val AddFilled: ImageVector by lazy { makeAdd(filled = true) }

    private fun makeAdd(filled: Boolean) = buildCatIcon("CatAdd_$filled", filled) { w ->
        path(
            fill = if (filled) SolidColor(Color.Black.copy(alpha = 0.14f)) else null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = w,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            catHeadOutline()
        }
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = w,
            strokeLineCap = StrokeCap.Round
        ) {
            moveTo(12f, 10.6f)
            lineTo(12f, 16.4f)
            moveTo(9.1f, 13.5f)
            lineTo(14.9f, 13.5f)
        }
    }

    // 2. Vocabulary Tab: Cat ears peeking above an open book
    val VocabOutlined: ImageVector by lazy { makeVocab(filled = false) }
    val VocabFilled: ImageVector by lazy { makeVocab(filled = true) }

    private fun makeVocab(filled: Boolean) = buildCatIcon("CatVocab_$filled", filled) { w ->
        // Cat ears peeking on top
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = w,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(6.5f, 9.5f)
            lineTo(7.3f, 4.3f)
            lineTo(10.5f, 7.2f)
            lineTo(13.5f, 7.2f)
            lineTo(16.7f, 4.3f)
            lineTo(17.5f, 9.5f)
        }
        // Open book pages
        path(
            fill = if (filled) SolidColor(Color.Black.copy(alpha = 0.14f)) else null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = w,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(3.5f, 10.2f)
            quadTo(8f, 9.2f, 12f, 11.4f)
            quadTo(16f, 9.2f, 20.5f, 10.2f)
            lineTo(20.5f, 19.2f)
            quadTo(16f, 18.0f, 12f, 20.0f)
            quadTo(8f, 18.0f, 3.5f, 19.2f)
            close()
        }
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = w,
            strokeLineCap = StrokeCap.Round
        ) {
            moveTo(12f, 11.4f)
            lineTo(12f, 19.8f)
        }
    }

    // 3. Practice Tab: Cat head + checkmark
    val PracticeOutlined: ImageVector by lazy { makePractice(filled = false) }
    val PracticeFilled: ImageVector by lazy { makePractice(filled = true) }

    private fun makePractice(filled: Boolean) = buildCatIcon("CatPractice_$filled", filled) { w ->
        path(
            fill = if (filled) SolidColor(Color.Black.copy(alpha = 0.14f)) else null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = w,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            catHeadOutline()
        }
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = w,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(8.8f, 13.7f)
            lineTo(11.0f, 15.9f)
            lineTo(15.4f, 11.3f)
        }
    }

    // 4. Calendar Tab: Cat ears perched on a minimalist calendar card
    val CalendarOutlined: ImageVector by lazy { makeCalendar(filled = false) }
    val CalendarFilled: ImageVector by lazy { makeCalendar(filled = true) }

    private fun makeCalendar(filled: Boolean) = buildCatIcon("CatCalendar_$filled", filled) { w ->
        path(
            fill = if (filled) SolidColor(Color.Black.copy(alpha = 0.14f)) else null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = w,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(5.0f, 8.2f)
            lineTo(6.2f, 4.0f)
            lineTo(9.4f, 7.0f)
            lineTo(14.6f, 7.0f)
            lineTo(17.8f, 4.0f)
            lineTo(19.0f, 8.2f)
            lineTo(19.8f, 18.0f)
            quadTo(19.8f, 20.0f, 17.6f, 20.0f)
            lineTo(6.4f, 20.0f)
            quadTo(4.2f, 20.0f, 4.2f, 18.0f)
            close()
        }
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = w,
            strokeLineCap = StrokeCap.Round
        ) {
            moveTo(4.8f, 11.2f)
            lineTo(19.2f, 11.2f)
            moveTo(8.8f, 14.8f)
            lineTo(9.8f, 14.8f)
            moveTo(14.2f, 14.8f)
            lineTo(15.2f, 14.8f)
            moveTo(11.5f, 17.2f)
            lineTo(12.5f, 17.2f)
        }
    }

    // 5. Settings Tab: Cat face with sleek whiskers & minimalist eyes
    val SettingsOutlined: ImageVector by lazy { makeSettings(filled = false) }
    val SettingsFilled: ImageVector by lazy { makeSettings(filled = true) }

    private fun makeSettings(filled: Boolean) = buildCatIcon("CatSettings_$filled", filled) { w ->
        path(
            fill = if (filled) SolidColor(Color.Black.copy(alpha = 0.14f)) else null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = w,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            catHeadOutline()
        }
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = w,
            strokeLineCap = StrokeCap.Round
        ) {
            // Minimalist cat eyes & nose
            moveTo(9.0f, 12.6f)
            lineTo(9.6f, 12.6f)
            moveTo(14.4f, 12.6f)
            lineTo(15.0f, 12.6f)
            moveTo(11.2f, 15.2f)
            lineTo(12.8f, 15.2f)
            // Subtle whiskers
            moveTo(2.4f, 13.6f)
            lineTo(5.2f, 14.1f)
            moveTo(2.6f, 16.2f)
            lineTo(5.4f, 15.7f)
            moveTo(21.6f, 13.6f)
            lineTo(18.8f, 14.1f)
            moveTo(21.4f, 16.2f)
            lineTo(18.6f, 15.7f)
        }
    }

    // Settings Item Icons (Minimalist Cat Line-Art)

    // Appearance & Size: Cat head with monochrome half-split / contrast crescent
    val Appearance: ImageVector by lazy {
        buildCatIcon("CatAppearance") { w ->
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = w,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                catHeadOutline()
            }
            path(
                fill = SolidColor(Color.Black),
                pathFillType = PathFillType.NonZero
            ) {
                moveTo(12f, 10.2f)
                arcTo(3.4f, 3.4f, 0f, false, true, 12f, 17.0f)
                close()
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.6f
            ) {
                moveTo(12f, 10.2f)
                arcTo(3.4f, 3.4f, 0f, true, false, 12f, 17.0f)
                arcTo(3.4f, 3.4f, 0f, true, false, 12f, 10.2f)
            }
        }
    }

    // Google Sheet Sync: Cat ears + sheet grid cells
    val SheetSync: ImageVector by lazy {
        buildCatIcon("CatSheetSync") { w ->
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = w,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                catHeadOutline()
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(8.5f, 11.4f)
                lineTo(15.5f, 11.4f)
                moveTo(8.5f, 14.8f)
                lineTo(15.5f, 14.8f)
                moveTo(12f, 10.2f)
                lineTo(12f, 17.0f)
            }
        }
    }

    // Voice TTS: Cat head + sound wave lines
    val Voice: ImageVector by lazy {
        buildCatIcon("CatVoice") { w ->
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = w,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                catHeadOutline()
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(9.0f, 13.6f)
                lineTo(9.0f, 13.8f)
                moveTo(11.4f, 11.8f)
                lineTo(11.4f, 15.6f)
                moveTo(13.8f, 10.6f)
                lineTo(13.8f, 16.8f)
                moveTo(16.0f, 12.6f)
                lineTo(16.0f, 14.8f)
            }
        }
    }

    // Backup & Restore: Cat head + up/down transfer arrow
    val Backup: ImageVector by lazy {
        buildCatIcon("CatBackup") { w ->
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = w,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                catHeadOutline()
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 10.4f)
                lineTo(12f, 16.6f)
                moveTo(9.4f, 14.2f)
                lineTo(12f, 16.8f)
                lineTo(14.6f, 14.2f)
            }
        }
    }

    // Version / Info: Cat paw / badge
    val Info: ImageVector by lazy {
        buildCatIcon("CatInfo") { w ->
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = w,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                catHeadOutline()
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 11.0f)
                lineTo(12f, 11.2f)
                moveTo(12f, 13.6f)
                lineTo(12f, 16.8f)
            }
        }
    }

    // Cat Paw (Word Mastery Indicator: Outlined = Uncolored/None, Filled = Known Green / Unknown Red)
    val PawOutlined: ImageVector by lazy { makePaw(filled = false) }
    val PawFilled: ImageVector by lazy { makePaw(filled = true) }

    private fun makePaw(filled: Boolean) = buildCatIcon("CatPaw_$filled", filled) { _ ->
        val fillBrush = if (filled) SolidColor(Color.Black) else null
        val strokeBrush = SolidColor(Color.Black)
        val strokeW = if (filled) 1.0f else 1.75f

        // Main palm pad (soft bean shape)
        path(
            fill = fillBrush,
            stroke = strokeBrush,
            strokeLineWidth = strokeW,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(12f, 11.4f)
            curveTo(9.4f, 11.4f, 7.2f, 13.8f, 6.9f, 16.4f)
            curveTo(6.6f, 18.6f, 8.2f, 20.0f, 10.1f, 19.7f)
            curveTo(11.1f, 19.5f, 11.5f, 19.2f, 12f, 19.2f)
            curveTo(12.5f, 19.2f, 12.9f, 19.5f, 13.9f, 19.7f)
            curveTo(15.8f, 20.0f, 17.4f, 18.6f, 17.1f, 16.4f)
            curveTo(16.8f, 13.8f, 14.6f, 11.4f, 12f, 11.4f)
            close()
        }

        // Outer left toe bean
        path(
            fill = fillBrush,
            stroke = strokeBrush,
            strokeLineWidth = strokeW
        ) {
            moveTo(5.6f, 9.0f)
            curveTo(4.4f, 9.3f, 3.8f, 10.7f, 4.3f, 12.0f)
            curveTo(4.8f, 13.2f, 6.0f, 13.7f, 7.0f, 13.2f)
            curveTo(8.0f, 12.7f, 8.3f, 11.4f, 7.8f, 10.2f)
            curveTo(7.4f, 9.2f, 6.4f, 8.8f, 5.6f, 9.0f)
            close()
        }

        // Inner left toe bean
        path(
            fill = fillBrush,
            stroke = strokeBrush,
            strokeLineWidth = strokeW
        ) {
            moveTo(9.4f, 4.9f)
            curveTo(8.2f, 5.1f, 7.6f, 6.4f, 8.0f, 7.8f)
            curveTo(8.4f, 9.1f, 9.5f, 9.8f, 10.5f, 9.5f)
            curveTo(11.5f, 9.2f, 11.9f, 7.9f, 11.5f, 6.6f)
            curveTo(11.1f, 5.4f, 10.2f, 4.7f, 9.4f, 4.9f)
            close()
        }

        // Inner right toe bean
        path(
            fill = fillBrush,
            stroke = strokeBrush,
            strokeLineWidth = strokeW
        ) {
            moveTo(14.6f, 4.9f)
            curveTo(13.8f, 4.7f, 12.9f, 5.4f, 12.5f, 6.6f)
            curveTo(12.1f, 7.9f, 12.5f, 9.2f, 13.5f, 9.5f)
            curveTo(14.5f, 9.8f, 15.6f, 9.1f, 16.0f, 7.8f)
            curveTo(16.4f, 6.4f, 15.8f, 5.1f, 14.6f, 4.9f)
            close()
        }

        // Outer right toe bean
        path(
            fill = fillBrush,
            stroke = strokeBrush,
            strokeLineWidth = strokeW
        ) {
            moveTo(18.4f, 9.0f)
            curveTo(17.6f, 8.8f, 16.6f, 9.2f, 16.2f, 10.2f)
            curveTo(15.7f, 11.4f, 16.0f, 12.7f, 17.0f, 13.2f)
            curveTo(18.0f, 13.7f, 19.2f, 13.2f, 19.7f, 12.0f)
            curveTo(20.2f, 10.7f, 19.6f, 9.3f, 18.4f, 9.0f)
            close()
        }
    }
}

