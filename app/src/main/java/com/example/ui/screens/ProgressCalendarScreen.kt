package com.example.ui.screens

import com.example.ui.components.mascotPerchable
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ActivityCategory
import com.example.data.local.ActivityLogEntity
import com.example.data.local.WordEntity
import com.example.data.repository.VocaBookRepository
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.SuccessGreenDark
import com.example.ui.theme.SuccessGreenLight
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

// Semantic realistic Campfire palette (preserved across all themes including Monochrome)
private val FlameCrimson = Color(0xFFB91C1C)
private val FlameDeepOrange = Color(0xFFEA580C)
private val FlameOrange = Color(0xFFF97316)
private val FlameAmber = Color(0xFFFB923C)
private val FlameCoreGold = Color(0xFFFACC15)
private val FlameCoreBright = Color(0xFFFEF08A)
private val FlameIncandescent = Color(0xFFFFFBEB)
private val WoodDark = Color(0xFF3A2010)
private val WoodMid = Color(0xFF6B3E1F)
private val WoodLight = Color(0xFF8F5A34)
private val WoodCut = Color(0xFFD5A97C)
private val WoodRing = Color(0xFF8C5B32)
private val AshChar = Color(0xFF292421)

private data class FlameIntensity(
    val flameScale: Float,
    val glowAlpha: Float,
    val sparkCount: Int,
    val sideTongues: Boolean,
    val smokeAlpha: Float
)

private fun flameIntensityForStreak(streak: Int): FlameIntensity = when {
    streak <= 0 -> FlameIntensity(flameScale = 0.0f, glowAlpha = 0.0f, sparkCount = 0, sideTongues = false, smokeAlpha = 1.0f)
    streak <= 2 -> FlameIntensity(flameScale = 0.44f, glowAlpha = 0.24f, sparkCount = 2, sideTongues = false, smokeAlpha = 0.32f)
    streak <= 6 -> FlameIntensity(flameScale = 0.66f, glowAlpha = 0.34f, sparkCount = 3, sideTongues = false, smokeAlpha = 0.0f)
    streak <= 13 -> FlameIntensity(flameScale = 0.86f, glowAlpha = 0.44f, sparkCount = 4, sideTongues = true, smokeAlpha = 0.0f)
    streak <= 29 -> FlameIntensity(flameScale = 1.02f, glowAlpha = 0.52f, sparkCount = 5, sideTongues = true, smokeAlpha = 0.0f)
    else -> FlameIntensity(flameScale = 1.14f, glowAlpha = 0.60f, sparkCount = 6, sideTongues = true, smokeAlpha = 0.0f)
}

@Composable
fun ProgressCalendarScreen(
    allWords: List<WordEntity>,
    activityLogs: List<ActivityLogEntity>,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val successColor = if (isDark) SuccessGreenDark else SuccessGreenLight

    val todayCalendar = remember { Calendar.getInstance() }
    val todayEpoch = remember { VocaBookRepository.todayEpochDay() }

    var displayYear by remember { mutableIntStateOf(todayCalendar.get(Calendar.YEAR)) }
    var displayMonth by remember { mutableIntStateOf(todayCalendar.get(Calendar.MONTH)) } // 0-based

    // Study Statistics & Completed Exercises per day
    val totalWords = allWords.size
    val knownWords = remember(allWords) { allWords.count { it.isKnown } }
    val exerciseLogs = remember(activityLogs) {
        activityLogs.filter { it.category == ActivityCategory.EXERCISE }
    }
    val exerciseCountByDay = remember(exerciseLogs) {
        exerciseLogs.groupingBy { it.dateEpochDay }.eachCount()
    }
    val exerciseDays = remember(exerciseCountByDay) {
        exerciseCountByDay.keys
    }

    val currentStreak = remember(exerciseDays, todayEpoch) {
        var streak = 0
        var checkDay = if (todayEpoch in exerciseDays) todayEpoch else todayEpoch - 1
        while (checkDay in exerciseDays) {
            streak++
            checkDay--
        }
        streak
    }

    val longestStreak = remember(exerciseDays) {
        if (exerciseDays.isEmpty()) 0
        else {
            val sorted = exerciseDays.sorted()
            var best = 1
            var run = 1
            for (i in 1 until sorted.size) {
                if (sorted[i] == sorted[i - 1] + 1L) {
                    run++
                    if (run > best) best = run
                } else {
                    run = 1
                }
            }
            best
        }
    }

    // Consecutive exercise streak run length ending on each exercise day
    val streakRunByDay = remember(exerciseDays) {
        val map = HashMap<Long, Int>(exerciseDays.size)
        for (day in exerciseDays) {
            var run = 0
            var d = day
            while (d in exerciseDays) {
                run++
                d--
            }
            map[day] = run
        }
        map
    }

    val avgAccuracy = remember(exerciseLogs) {
        val valid = exerciseLogs.mapNotNull { it.accuracyPercent }
        if (valid.isEmpty()) 0 else valid.average().toInt()
    }

    // Last 7 days completed exercises for bar chart
    val last7DaysData = remember(exerciseCountByDay, todayEpoch) {
        val fmt = SimpleDateFormat("dd/MM", Locale.getDefault())
        (6 downTo 0).map { daysAgo ->
            val epoch = todayEpoch - daysAgo
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
            val count = exerciseCountByDay[epoch] ?: 0
            fmt.format(cal.time) to count
        }
    }

    val (listState, canScroll) = rememberOverflowLazyListState()
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            userScrollEnabled = canScroll,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Growing Flame Hero Card (no flame levels/tiers)
            item {
                FlameStreakHeroCard(
                    currentStreak = currentStreak,
                    longestStreak = longestStreak,
                    trainedToday = todayEpoch in exerciseDays,
                    isDark = isDark
                )
            }

            // Monthly Calendar Card with Growing Daily Flames & Daily Exercise Counts
            item {
                MonthlyFlameCalendarCard(
                    year = displayYear,
                    monthZeroBased = displayMonth,
                    todayEpochDay = todayEpoch,
                    streakRunByDay = streakRunByDay,
                    exerciseCountByDay = exerciseCountByDay,
                    onPreviousMonth = {
                        if (displayMonth == 0) {
                            displayMonth = 11
                            displayYear--
                        } else {
                            displayMonth--
                        }
                    },
                    onNextMonth = {
                        if (displayMonth == 11) {
                            displayMonth = 0
                            displayYear++
                        } else {
                            displayMonth++
                        }
                    }
                )
            }

            // Study Statistics Header
            item {
                Text(
                    text = "Thống kê",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            // 2x2 Summary Stat Cards
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatMetricCard(
                            icon = Icons.Rounded.LocalFireDepartment,
                            tint = FlameOrange,
                            label = "Kỷ lục",
                            value = "$longestStreak ngày",
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        StatMetricCard(
                            icon = Icons.AutoMirrored.Rounded.MenuBook,
                            tint = MaterialTheme.colorScheme.primary,
                            label = "Tổng từ",
                            value = "$totalWords từ",
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatMetricCard(
                            icon = Icons.Rounded.Quiz,
                            tint = successColor,
                            label = "Bài tập",
                            value = "${exerciseLogs.size} lần",
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        StatMetricCard(
                            icon = Icons.Rounded.TrackChanges,
                            tint = MaterialTheme.colorScheme.secondary,
                            label = "Chính xác",
                            value = "$avgAccuracy%",
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }
            }

            // Vocabulary Mastery Progress Card
            item {
                val masteryFraction = if (totalWords == 0) 0f else knownWords.toFloat() / totalWords
                val animatedMastery by animateFloatAsState(
                    targetValue = masteryFraction,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
                    label = "calendar_mastery"
                )
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Đã thuộc",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "$knownWords/$totalWords (${(masteryFraction * 100).toInt()}%)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = successColor
                            )
                        }
                        LinearProgressIndicator(
                            progress = { animatedMastery },
                            color = successColor,
                            trackColor = successColor.copy(alpha = 0.2f),
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                        )
                    }
                }
            }

            // 7-Day Activity Bar Chart (Native Compose Canvas)
            item {
                val barColor = FlameOrange
                val trackColor = MaterialTheme.colorScheme.surfaceVariant
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "7 ngày gần nhất",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        val maxVal = (last7DaysData.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                        ) {
                            val count = last7DaysData.size
                            val slotWidth = size.width / count
                            val barWidth = (slotWidth * 0.48f).coerceAtMost(36.dp.toPx())
                            last7DaysData.forEachIndexed { idx, (_, value) ->
                                val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                                drawRoundRect(
                                    color = trackColor,
                                    topLeft = Offset(left, 4.dp.toPx()),
                                    size = Size(barWidth, size.height - 8.dp.toPx()),
                                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                                )
                                if (value > 0) {
                                    val frac = value.toFloat() / maxVal
                                    val barHeight = ((size.height - 8.dp.toPx()) * frac).coerceAtLeast(8.dp.toPx())
                                    drawRoundRect(
                                        color = barColor,
                                        topLeft = Offset(left, size.height - 4.dp.toPx() - barHeight),
                                        size = Size(barWidth, barHeight),
                                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                                    )
                                }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth()) {
                            last7DaysData.forEach { (label, value) ->
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = if (value > 0) "$value" else "-",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (value > 0) barColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

        }
    }
}

@Composable
private fun FlameStreakHeroCard(
    currentStreak: Int,
    longestStreak: Int,
    trainedToday: Boolean,
    isDark: Boolean
) {
    val intensity = remember(currentStreak) { flameIntensityForStreak(currentStreak) }
    val isLit = currentStreak > 0

    val borderColor = if (isLit) {
        FlameOrange.copy(alpha = if (isDark) 0.55f else 0.42f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(if (isLit) 1.5.dp else 1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .mascotPerchable("calendar_flame_hero_card")
            .testTag("calendar_flame_hero_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            GrowingStreakFlameCanvas(
                intensity = intensity,
                isLit = isLit,
                isDark = isDark,
                modifier = Modifier.size(96.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "$currentStreak",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isLit) FlameOrange else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "ngày liên tiếp",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                Text(
                    text = "Kỷ lục: $longestStreak ngày",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isLit) FlameOrange else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (isLit && !trainedToday) {
                    Text(
                        text = "Hôm nay chưa học",
                        style = MaterialTheme.typography.labelSmall,
                        color = FlameDeepOrange
                    )
                }
            }
        }
    }
}

@Composable
private fun GrowingStreakFlameCanvas(
    intensity: FlameIntensity,
    isLit: Boolean,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "realistic_campfire")
    val flicker by transition.animateFloat(
        initialValue = 0.93f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 860, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flame_flicker"
    )
    val sway by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1420, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flame_sway"
    )
    val emberPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "flame_embers"
    )
    val smokePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "campfire_smoke"
    )

    val smokeBaseColor = if (isDark) Color(0xFFCBD5E1) else Color(0xFF64748B)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.50f
        val logBaseY = h * 0.85f
        val fireBaseY = h * 0.78f

        val activeScale = if (isLit) intensity.flameScale * (0.97f + (flicker - 1f) * 0.45f) else 0f
        val flameH = h * 0.64f * activeScale
        val flameW = w * 0.56f * activeScale
        val tipSway = if (isLit) sway * flameW * 0.11f else 0f
        val midSway = if (isLit) -sway * flameW * 0.07f else 0f

        // 1. Ambient volumetric heat aura when lit
        if (isLit && intensity.glowAlpha > 0f) {
            val auraR = (w * 0.34f + w * 0.22f * activeScale).coerceAtMost(w * 0.56f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        FlameCoreGold.copy(alpha = intensity.glowAlpha * 0.55f),
                        FlameOrange.copy(alpha = intensity.glowAlpha * 0.46f),
                        FlameCrimson.copy(alpha = intensity.glowAlpha * 0.18f),
                        Color.Transparent
                    ),
                    center = Offset(cx, fireBaseY - flameH * 0.38f),
                    radius = auraR
                ),
                radius = auraR,
                center = Offset(cx, fireBaseY - flameH * 0.38f)
            )
        }

        // 2. Ground ash shadow & glowing ember pit beneath woodpile
        drawOval(
            color = AshChar.copy(alpha = if (isDark) 0.55f else 0.24f),
            topLeft = Offset(cx - w * 0.36f, logBaseY - h * 0.01f),
            size = Size(w * 0.72f, h * 0.12f)
        )
        if (isLit) {
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        FlameCoreGold.copy(alpha = (0.45f + intensity.glowAlpha * 0.45f).coerceAtMost(0.88f)),
                        FlameOrange.copy(alpha = 0.62f),
                        FlameCrimson.copy(alpha = 0.28f),
                        Color.Transparent
                    ),
                    center = Offset(cx, logBaseY - h * 0.02f),
                    radius = w * 0.30f
                ),
                topLeft = Offset(cx - w * 0.30f, logBaseY - h * 0.10f),
                size = Size(w * 0.60f, h * 0.18f)
            )
        }

        // 3. Back wooden log (behind the fire/smoke center)
        drawCampfireLog(
            centerX = cx,
            centerY = logBaseY - h * 0.055f,
            length = w * 0.54f,
            thickness = h * 0.095f,
            angleDeg = -4f,
            cutOnRight = true,
            fireLight = if (isLit) (0.35f + intensity.glowAlpha * 0.6f).coerceAtMost(0.9f) else 0f
        )

        // 4. Rising translucent curling smoke wisps (dominant when 0 days, faint above small fire)
        if (intensity.smokeAlpha > 0f) {
            val smokeBaseY = if (isLit) (fireBaseY - flameH * 0.82f) else (fireBaseY - h * 0.02f)
            val puffSeeds = listOf(
                Triple(-0.04f, 0.00f, 1.00f),
                Triple(0.05f, 0.25f, 0.92f),
                Triple(-0.02f, 0.50f, 1.08f),
                Triple(0.04f, 0.75f, 0.88f)
            )
            // Soft curling ribbon wisps
            for (i in 0 until 2) {
                val p = (smokePhase + i * 0.5f) % 1f
                val wispAlpha = when {
                    p < 0.20f -> (p / 0.20f)
                    else -> ((1f - p) / 0.80f).coerceIn(0f, 1f)
                } * intensity.smokeAlpha * (if (isDark) 0.30f else 0.26f)
                val rise = h * (if (isLit) 0.28f else 0.56f)
                val xShift = kotlin.math.sin((p * 6.283f) + i * 2.1f).toFloat() * w * 0.08f
                val startY = smokeBaseY - rise * p * 0.28f
                val endY = (smokeBaseY - rise * (0.45f + p * 0.55f)).coerceAtLeast(h * 0.04f)
                val midY = (startY + endY) * 0.5f
                val wispPath = Path().apply {
                    moveTo(cx + (if (i == 0) -w * 0.03f else w * 0.03f), startY)
                    cubicTo(
                        cx - w * 0.10f + xShift, midY + (startY - endY) * 0.16f,
                        cx + w * 0.12f - xShift, midY - (startY - endY) * 0.18f,
                        cx + xShift * 1.4f, endY
                    )
                }
                drawPath(
                    path = wispPath,
                    color = smokeBaseColor.copy(alpha = wispAlpha),
                    style = Stroke(width = (3.5f + p * 5.5f).dp.toPx(), cap = StrokeCap.Round)
                )
            }
            // Soft feathered smoke puffs expanding and drifting upward
            for (idx in puffSeeds.indices) {
                val (xBias, phaseOff, scaleMul) = puffSeeds[idx]
                val p = (smokePhase + phaseOff) % 1f
                val alpha = when {
                    p < 0.18f -> p / 0.18f
                    else -> ((1f - p) / 0.82f).coerceIn(0f, 1f)
                } * intensity.smokeAlpha * (if (isDark) 0.34f else 0.28f)
                val riseH = h * (if (isLit) 0.30f else 0.62f)
                val driftX = kotlin.math.sin((p * 5.2f) + idx * 1.7f).toFloat() * w * (0.05f + p * 0.08f)
                val px = cx + xBias * w + driftX
                val py = (smokeBaseY - p * riseH).coerceAtLeast(h * 0.05f)
                val pr = w * (0.07f + p * 0.13f) * scaleMul
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            smokeBaseColor.copy(alpha = alpha),
                            smokeBaseColor.copy(alpha = alpha * 0.45f),
                            Color.Transparent
                        ),
                        center = Offset(px, py),
                        radius = pr
                    ),
                    radius = pr,
                    center = Offset(px, py)
                )
            }
        }

        // 5. Glowing smoldering coals in the crook of the logs
        if (!isLit) {
            val smolderPulse = 0.45f + (flicker - 0.93f) * 3.0f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        FlameDeepOrange.copy(alpha = (0.48f * smolderPulse).coerceIn(0.2f, 0.7f)),
                        FlameCrimson.copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    center = Offset(cx, fireBaseY + h * 0.02f),
                    radius = w * 0.13f
                ),
                radius = w * 0.13f,
                center = Offset(cx, fireBaseY + h * 0.02f)
            )
            // Tiny glowing ember specks in the charred wood center
            drawCircle(FlameOrange.copy(alpha = (0.72f * smolderPulse).coerceIn(0.3f, 0.95f)), 1.9.dp.toPx(), Offset(cx - w * 0.04f, fireBaseY + h * 0.025f))
            drawCircle(FlameDeepOrange.copy(alpha = (0.65f * smolderPulse).coerceIn(0.25f, 0.85f)), 1.5.dp.toPx(), Offset(cx + w * 0.05f, fireBaseY + h * 0.03f))
            drawCircle(FlameCoreGold.copy(alpha = (0.50f * smolderPulse).coerceIn(0.2f, 0.75f)), 1.2.dp.toPx(), Offset(cx + w * 0.005f, fireBaseY + h * 0.01f))
        } else {
            // 6. Real growing multi-layered flames emerging from the woodpile!
            // Optional secondary licking side flames for large/roaring campfires (7+ days)
            if (intensity.sideTongues) {
                val leftH = flameH * 0.56f * (0.96f + (flicker - 1f) * 0.7f)
                val leftW = flameW * 0.36f
                val leftBaseX = cx - flameW * 0.24f
                val leftPath = Path().apply {
                    moveTo(leftBaseX - leftW * 0.35f + midSway * 0.9f, fireBaseY - leftH)
                    cubicTo(
                        leftBaseX + leftW * 0.20f, fireBaseY - leftH * 0.62f,
                        leftBaseX + leftW * 0.42f, fireBaseY - leftH * 0.25f,
                        leftBaseX + leftW * 0.15f, fireBaseY + h * 0.02f
                    )
                    cubicTo(
                        leftBaseX - leftW * 0.28f, fireBaseY + h * 0.02f,
                        leftBaseX - leftW * 0.55f, fireBaseY - leftH * 0.38f,
                        leftBaseX - leftW * 0.35f + midSway * 0.9f, fireBaseY - leftH
                    )
                    close()
                }
                drawPath(
                    path = leftPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(FlameCoreGold, FlameOrange, FlameCrimson),
                        startY = fireBaseY - leftH,
                        endY = fireBaseY + h * 0.02f
                    )
                )

                val rightH = flameH * 0.52f * (1.03f - (flicker - 1f) * 0.6f)
                val rightW = flameW * 0.34f
                val rightBaseX = cx + flameW * 0.25f
                val rightPath = Path().apply {
                    moveTo(rightBaseX + rightW * 0.32f + tipSway * 0.8f, fireBaseY - rightH)
                    cubicTo(
                        rightBaseX + rightW * 0.56f, fireBaseY - rightH * 0.36f,
                        rightBaseX + rightW * 0.30f, fireBaseY + h * 0.02f,
                        rightBaseX - rightW * 0.14f, fireBaseY + h * 0.02f
                    )
                    cubicTo(
                        rightBaseX - rightW * 0.38f, fireBaseY - rightH * 0.28f,
                        rightBaseX - rightW * 0.18f, fireBaseY - rightH * 0.65f,
                        rightBaseX + rightW * 0.32f + tipSway * 0.8f, fireBaseY - rightH
                    )
                    close()
                }
                drawPath(
                    path = rightPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(FlameCoreGold, FlameOrange, FlameCrimson),
                        startY = fireBaseY - rightH,
                        endY = fireBaseY + h * 0.02f
                    )
                )
            }

            // Main organic asymmetric outer flame
            val outerPath = Path().apply {
                val topX = cx + tipSway
                val topY = (fireBaseY - flameH).coerceAtLeast(h * 0.05f)
                moveTo(topX, topY)
                cubicTo(
                    cx + flameW * 0.14f + tipSway * 0.6f, fireBaseY - flameH * 0.74f,
                    cx + flameW * 0.44f, fireBaseY - flameH * 0.58f,
                    cx + flameW * 0.38f + midSway * 0.4f, fireBaseY - flameH * 0.42f
                )
                cubicTo(
                    cx + flameW * 0.54f, fireBaseY - flameH * 0.48f,
                    cx + flameW * 0.58f, fireBaseY - flameH * 0.24f,
                    cx + flameW * 0.44f, fireBaseY - flameH * 0.06f
                )
                cubicTo(
                    cx + flameW * 0.32f, fireBaseY + h * 0.04f,
                    cx - flameW * 0.32f, fireBaseY + h * 0.04f,
                    cx - flameW * 0.44f, fireBaseY - flameH * 0.06f
                )
                cubicTo(
                    cx - flameW * 0.58f, fireBaseY - flameH * 0.26f,
                    cx - flameW * 0.48f, fireBaseY - flameH * 0.52f,
                    cx - flameW * 0.32f - midSway * 0.35f, fireBaseY - flameH * 0.42f
                )
                cubicTo(
                    cx - flameW * 0.38f, fireBaseY - flameH * 0.64f,
                    cx - flameW * 0.10f + tipSway * 0.5f, fireBaseY - flameH * 0.78f,
                    topX, topY
                )
                close()
            }
            drawPath(
                path = outerPath,
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to FlameCoreGold,
                        0.28f to FlameOrange,
                        0.72f to FlameDeepOrange,
                        1.00f to FlameCrimson
                    ),
                    startY = (fireBaseY - flameH).coerceAtLeast(h * 0.05f),
                    endY = fireBaseY + h * 0.04f
                )
            )

            // Mid radiant golden-amber swirling layer
            val midH = flameH * 0.72f * (0.97f + (flicker - 1f) * 0.65f)
            val midW = flameW * 0.65f
            val midPath = Path().apply {
                val topX = cx + midSway * 1.15f
                val topY = fireBaseY - midH - flameH * 0.02f
                moveTo(topX, topY)
                cubicTo(
                    cx + midW * 0.34f, fireBaseY - midH * 0.64f,
                    cx + midW * 0.54f, fireBaseY - midH * 0.30f,
                    cx + midW * 0.34f, fireBaseY - flameH * 0.05f
                )
                cubicTo(
                    cx + midW * 0.20f, fireBaseY + h * 0.03f,
                    cx - midW * 0.20f, fireBaseY + h * 0.03f,
                    cx - midW * 0.34f, fireBaseY - flameH * 0.05f
                )
                cubicTo(
                    cx - midW * 0.54f, fireBaseY - midH * 0.30f,
                    cx - midW * 0.32f, fireBaseY - midH * 0.64f,
                    topX, topY
                )
                close()
            }
            drawPath(
                path = midPath,
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to FlameCoreBright,
                        0.45f to FlameCoreGold,
                        1.00f to FlameOrange
                    ),
                    startY = fireBaseY - midH - flameH * 0.02f,
                    endY = fireBaseY + h * 0.02f
                )
            )

            // Incandescent white-cream inner heart near logs
            val coreH = flameH * 0.42f * flicker
            val coreW = flameW * 0.36f
            val corePath = Path().apply {
                val topX = cx + tipSway * 0.35f
                val topY = fireBaseY - coreH - flameH * 0.03f
                moveTo(topX, topY)
                cubicTo(
                    cx + coreW * 0.50f, fireBaseY - coreH * 0.46f,
                    cx + coreW * 0.42f, fireBaseY - flameH * 0.05f,
                    cx, fireBaseY + h * 0.01f
                )
                cubicTo(
                    cx - coreW * 0.42f, fireBaseY - flameH * 0.05f,
                    cx - coreW * 0.50f, fireBaseY - coreH * 0.46f,
                    topX, topY
                )
                close()
            }
            drawPath(
                path = corePath,
                brush = Brush.verticalGradient(
                    colors = listOf(FlameIncandescent, FlameCoreBright, FlameCoreGold.copy(alpha = 0.88f)),
                    startY = fireBaseY - coreH - flameH * 0.03f,
                    endY = fireBaseY + h * 0.01f
                )
            )

            // Rising glowing embers/sparks
            if (intensity.sparkCount > 0) {
                val sparkSeeds = listOf(
                    Triple(-0.32f, 0.00f, 2.0f),
                    Triple(0.34f, 0.33f, 1.8f),
                    Triple(-0.14f, 0.62f, 1.7f),
                    Triple(0.22f, 0.18f, 2.0f),
                    Triple(-0.40f, 0.48f, 1.6f),
                    Triple(0.06f, 0.78f, 2.1f)
                )
                for (i in 0 until intensity.sparkCount.coerceAtMost(sparkSeeds.size)) {
                    val (xBias, phaseOffset, baseRadiusDp) = sparkSeeds[i]
                    val p = (emberPhase + phaseOffset) % 1f
                    val alpha = when {
                        p < 0.18f -> p / 0.18f
                        p > 0.70f -> ((1f - p) / 0.30f).coerceIn(0f, 1f)
                        else -> 1f
                    }
                    val driftX = kotlin.math.sin((p * 6.283f) + i).toFloat() * (flameW * 0.12f + w * 0.03f)
                    val sx = cx + xBias * (flameW.coerceAtLeast(w * 0.24f)) + driftX
                    val sy = (fireBaseY - flameH * (0.58f + p * 0.56f) - h * 0.06f * p).coerceAtLeast(h * 0.04f)
                    val r = baseRadiusDp.dp.toPx() * (1f - p * 0.45f)
                    val sparkColor = if (i % 2 == 0) FlameCoreBright else FlameAmber
                    drawCircle(
                        color = sparkColor.copy(alpha = alpha * 0.92f),
                        radius = r,
                        center = Offset(sx, sy)
                    )
                }
            }
        }

        // 7. Front two crossed wooden logs overlapping the flame/coal base for 3D realism
        val frontFireLight = if (isLit) (0.45f + intensity.glowAlpha * 0.55f).coerceAtMost(0.95f) else 0f
        drawCampfireLog(
            centerX = cx - w * 0.02f,
            centerY = logBaseY - h * 0.015f,
            length = w * 0.64f,
            thickness = h * 0.105f,
            angleDeg = 17f,
            cutOnRight = true,
            fireLight = frontFireLight
        )
        drawCampfireLog(
            centerX = cx + w * 0.02f,
            centerY = logBaseY - h * 0.01f,
            length = w * 0.64f,
            thickness = h * 0.105f,
            angleDeg = -17f,
            cutOnRight = false,
            fireLight = frontFireLight
        )

        // Glowing hot coal specks peeking between front crossed logs when lit
        if (isLit) {
            drawCircle(FlameCoreBright.copy(alpha = 0.85f), 1.8.dp.toPx(), Offset(cx, logBaseY - h * 0.03f))
            drawCircle(FlameOrange.copy(alpha = 0.85f), 2.1.dp.toPx(), Offset(cx - w * 0.08f, logBaseY + h * 0.015f))
            drawCircle(FlameDeepOrange.copy(alpha = 0.80f), 1.8.dp.toPx(), Offset(cx + w * 0.09f, logBaseY + h * 0.01f))
        }
    }
}

private fun DrawScope.drawCampfireLog(
    centerX: Float,
    centerY: Float,
    length: Float,
    thickness: Float,
    angleDeg: Float,
    cutOnRight: Boolean,
    fireLight: Float
) {
    val halfL = length * 0.5f
    val halfT = thickness * 0.5f
    rotate(degrees = angleDeg, pivot = Offset(centerX, centerY)) {
        // Main log bark cylinder
        drawRoundRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.00f to if (fireLight > 0f) Color(0xFF9C5E31) else WoodLight,
                    0.42f to WoodMid,
                    1.00f to WoodDark
                ),
                startY = centerY - halfT,
                endY = centerY + halfT
            ),
            topLeft = Offset(centerX - halfL, centerY - halfT),
            size = Size(length, thickness),
            cornerRadius = CornerRadius(halfT, halfT)
        )
        // Warm orange firelight rim on the top surface of the log when fire is lit
        if (fireLight > 0f) {
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        FlameOrange.copy(alpha = fireLight * 0.52f),
                        FlameCoreGold.copy(alpha = fireLight * 0.42f),
                        Color.Transparent
                    ),
                    startX = centerX - halfL * 0.7f,
                    endX = centerX + halfL * 0.7f
                ),
                topLeft = Offset(centerX - halfL * 0.7f, centerY - halfT),
                size = Size(length * 0.7f, thickness * 0.34f),
                cornerRadius = CornerRadius(halfT * 0.5f, halfT * 0.5f)
            )
        }
        // Subtle dark bark grain striations
        drawLine(
            color = WoodDark.copy(alpha = 0.55f),
            start = Offset(centerX - halfL * 0.58f, centerY - halfT * 0.15f),
            end = Offset(centerX + halfL * 0.42f, centerY - halfT * 0.15f),
            strokeWidth = 1.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = WoodDark.copy(alpha = 0.45f),
            start = Offset(centerX - halfL * 0.35f, centerY + halfT * 0.30f),
            end = Offset(centerX + halfL * 0.55f, centerY + halfT * 0.30f),
            strokeWidth = 0.9.dp.toPx(),
            cap = StrokeCap.Round
        )
        // Cut wood cross-section end with inner grain ring
        val endX = if (cutOnRight) centerX + halfL - halfT * 0.85f else centerX - halfL + halfT * 0.85f
        drawOval(
            color = WoodCut,
            topLeft = Offset(endX - halfT * 0.65f, centerY - halfT * 0.85f),
            size = Size(halfT * 1.30f, thickness * 0.85f)
        )
        drawOval(
            color = WoodRing.copy(alpha = 0.65f),
            topLeft = Offset(endX - halfT * 0.34f, centerY - halfT * 0.45f),
            size = Size(halfT * 0.68f, thickness * 0.45f),
            style = Stroke(width = 0.8.dp.toPx())
        )
    }
}

@Composable
private fun MiniRealisticFlameCanvas(
    runLen: Int,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val flameDp = if (compact) {
        when {
            runLen >= 7 -> 18.dp
            runLen >= 4 -> 16.dp
            runLen >= 2 -> 14.dp
            else -> 12.dp
        }
    } else {
        when {
            runLen >= 7 -> 21.dp
            runLen >= 4 -> 18.dp
            runLen >= 2 -> 15.dp
            else -> 13.dp
        }
    }
    Canvas(modifier = modifier.size(flameDp)) {
        val w = size.width
        val h = size.height
        val cx = w * 0.50f
        val baseY = h * 0.84f
        val fh = h * 0.74f
        val fw = w * 0.72f

        // Warm glow halo for streaks >= 3
        if (runLen >= 3) {
            val haloAlpha = if (runLen >= 7) 0.36f else 0.22f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(FlameCoreGold.copy(alpha = haloAlpha), Color.Transparent),
                    center = Offset(cx, baseY - fh * 0.38f),
                    radius = w * 0.52f
                ),
                radius = w * 0.52f,
                center = Offset(cx, baseY - fh * 0.38f)
            )
        }

        // Organic outer crimson-orange flame silhouette
        val outer = Path().apply {
            moveTo(cx + fw * 0.04f, baseY - fh)
            cubicTo(
                cx + fw * 0.22f, baseY - fh * 0.68f,
                cx + fw * 0.56f, baseY - fh * 0.44f,
                cx + fw * 0.44f, baseY - fh * 0.14f
            )
            cubicTo(
                cx + fw * 0.32f, baseY + fh * 0.04f,
                cx - fw * 0.32f, baseY + fh * 0.04f,
                cx - fw * 0.44f, baseY - fh * 0.14f
            )
            cubicTo(
                cx - fw * 0.58f, baseY - fh * 0.40f,
                cx - fw * 0.34f, baseY - fh * 0.64f,
                cx - fw * 0.22f, baseY - fh * 0.50f
            )
            cubicTo(
                cx - fw * 0.28f, baseY - fh * 0.72f,
                cx - fw * 0.06f, baseY - fh * 0.86f,
                cx + fw * 0.04f, baseY - fh
            )
            close()
        }
        val outerStops = if (runLen >= 7) {
            arrayOf(0.0f to FlameCoreGold, 0.35f to FlameOrange, 0.78f to FlameDeepOrange, 1.0f to FlameCrimson)
        } else if (runLen >= 4) {
            arrayOf(0.0f to FlameCoreGold, 0.45f to FlameOrange, 1.0f to FlameDeepOrange)
        } else {
            arrayOf(0.0f to FlameCoreBright, 0.45f to FlameAmber, 1.0f to FlameOrange)
        }
        drawPath(
            path = outer,
            brush = Brush.verticalGradient(
                colorStops = outerStops,
                startY = baseY - fh,
                endY = baseY
            )
        )

        // Bright amber-cream inner flame core
        val ch = fh * 0.54f
        val cw = fw * 0.48f
        val core = Path().apply {
            moveTo(cx, baseY - ch - fh * 0.04f)
            cubicTo(
                cx + cw * 0.52f, baseY - ch * 0.48f,
                cx + cw * 0.44f, baseY - fh * 0.08f,
                cx, baseY - fh * 0.03f
            )
            cubicTo(
                cx - cw * 0.44f, baseY - fh * 0.08f,
                cx - cw * 0.52f, baseY - ch * 0.48f,
                cx, baseY - ch - fh * 0.04f
            )
            close()
        }
        drawPath(
            path = core,
            brush = Brush.verticalGradient(
                colors = listOf(FlameIncandescent, FlameCoreBright, FlameCoreGold),
                startY = baseY - ch - fh * 0.04f,
                endY = baseY
            )
        )

        // Tiny glowing spark above large flames (7+ days)
        if (runLen >= 7) {
            drawCircle(
                color = FlameCoreBright.copy(alpha = 0.92f),
                radius = 1.25.dp.toPx(),
                center = Offset(cx + fw * 0.28f, baseY - fh * 0.96f)
            )
        }

        // Subtle miniature crossed wood logs beneath the daily flame
        drawLine(
            color = WoodMid,
            start = Offset(cx - fw * 0.42f, h * 0.84f),
            end = Offset(cx + fw * 0.42f, h * 0.96f),
            strokeWidth = (h * 0.11f).coerceAtLeast(1.4.dp.toPx()),
            cap = StrokeCap.Round
        )
        drawLine(
            color = WoodDark,
            start = Offset(cx + fw * 0.42f, h * 0.84f),
            end = Offset(cx - fw * 0.42f, h * 0.96f),
            strokeWidth = (h * 0.11f).coerceAtLeast(1.4.dp.toPx()),
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun MonthlyFlameCalendarCard(
    year: Int,
    monthZeroBased: Int,
    todayEpochDay: Long,
    streakRunByDay: Map<Long, Int>,
    exerciseCountByDay: Map<Long, Int>,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    val firstDayCal = remember(year, monthZeroBased) {
        Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
    }
    val daysInMonth = firstDayCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val startOffset = when (firstDayCal.get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> 0
        Calendar.TUESDAY -> 1
        Calendar.WEDNESDAY -> 2
        Calendar.THURSDAY -> 3
        Calendar.FRIDAY -> 4
        Calendar.SATURDAY -> 5
        Calendar.SUNDAY -> 6
        else -> 0
    }
    val cells = remember(year, monthZeroBased, daysInMonth, startOffset) {
        val list = MutableList<Int?>(startOffset) { null }
        for (d in 1..daysInMonth) list.add(d)
        while (list.size % 7 != 0) list.add(null)
        list.chunked(7)
    }

    val monthKey = year * 12 + monthZeroBased
    val isDark = LocalIsDarkTheme.current

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .mascotPerchable("calendar_monthly_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onPreviousMonth) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Tháng trước")
                }
                Text(
                    text = "Tháng ${monthZeroBased + 1} / $year",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onNextMonth) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Tháng sau")
                }
            }

            // Weekday Header Row
            val weekdays = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                weekdays.forEach { wd ->
                    Text(
                        text = wd,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Smooth Directional Month Grid Transition
            AnimatedContent(
                targetState = monthKey,
                transitionSpec = {
                    val forward = targetState >= initialState
                    (slideInHorizontally(tween(220)) { if (forward) it / 4 else -it / 4 } + fadeIn(tween(180))) togetherWith
                        (slideOutHorizontally(tween(180)) { if (forward) -it / 4 else it / 4 } + fadeOut(tween(130)))
                },
                label = "calendar_month_slide"
            ) { _ ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    cells.forEach { week ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            week.forEach { dayNum ->
                                if (dayNum == null) {
                                    Spacer(modifier = Modifier.weight(1f).aspectRatio(0.92f))
                                } else {
                                    val epoch = VocaBookRepository.epochDayFor(year, monthZeroBased, dayNum)
                                    val runLen = streakRunByDay[epoch] ?: 0
                                    val exCount = exerciseCountByDay[epoch] ?: 0
                                    val hasFlame = runLen > 0
                                    val isToday = epoch == todayEpochDay

                                    val cellBg = when {
                                        runLen >= 7 -> FlameOrange.copy(alpha = if (isDark) 0.24f else 0.16f)
                                        runLen >= 3 -> FlameOrange.copy(alpha = if (isDark) 0.16f else 0.11f)
                                        hasFlame -> FlameOrange.copy(alpha = if (isDark) 0.11f else 0.07f)
                                        else -> MaterialTheme.colorScheme.surface
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(0.90f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(cellBg)
                                            .then(
                                                if (isToday) {
                                                    Modifier.border(
                                                        1.8.dp,
                                                        if (hasFlame) FlameOrange else MaterialTheme.colorScheme.primary,
                                                        RoundedCornerShape(12.dp)
                                                    )
                                                } else {
                                                    Modifier
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = "$dayNum",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (isToday || hasFlame) FontWeight.Bold else FontWeight.Medium,
                                                color = when {
                                                    hasFlame -> if (isDark) FlameAmber else FlameDeepOrange
                                                    isToday -> MaterialTheme.colorScheme.primary
                                                    else -> MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                            // Below day number: realistic flame + daily exercise count
                                            Row(
                                                modifier = Modifier.height(22.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                if (hasFlame) {
                                                    MiniRealisticFlameCanvas(
                                                        runLen = runLen,
                                                        compact = exCount > 0
                                                    )
                                                }
                                                if (exCount > 0) {
                                                    Text(
                                                        text = "$exCount",
                                                        fontSize = 11.sp,
                                                        lineHeight = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isDark) FlameAmber else FlameDeepOrange,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMetricCard(
    icon: ImageVector,
    tint: Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.heightIn(min = 82.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
