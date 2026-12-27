package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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

// Semantic realistic Fire palette (preserved across all themes including Monochrome)
private val FlameCrimson = Color(0xFFB91C1C)
private val FlameDeepOrange = Color(0xFFEA580C)
private val FlameOrange = Color(0xFFF97316)
private val FlameAmber = Color(0xFFFB923C)
private val FlameCoreGold = Color(0xFFFACC15)
private val FlameCoreBright = Color(0xFFFEF08A)
private val FlameIncandescent = Color(0xFFFFFBEB)

private enum class CalendarFilter(val label: String) {
    ALL("Tất cả"),
    VOCABULARY("Từ vựng"),
    EXERCISE("Bài tập")
}

private data class FlameStage(
    val level: Int,
    val title: String,
    val nextMilestone: Int?,
    val prevMilestone: Int,
    val flameScale: Float,
    val glowAlpha: Float,
    val sparkCount: Int
)

private fun flameStageForStreak(streak: Int): FlameStage = when {
    streak <= 0 -> FlameStage(
        level = 0,
        title = "Chưa nhóm lửa",
        nextMilestone = 1,
        prevMilestone = 0,
        flameScale = 0.58f,
        glowAlpha = 0.0f,
        sparkCount = 0
    )
    streak <= 2 -> FlameStage(
        level = 1,
        title = "Cấp 1 • Đốm lửa nhỏ",
        nextMilestone = 3,
        prevMilestone = 0,
        flameScale = 0.72f,
        glowAlpha = 0.22f,
        sparkCount = 2
    )
    streak <= 6 -> FlameStage(
        level = 2,
        title = "Cấp 2 • Lửa đều",
        nextMilestone = 7,
        prevMilestone = 3,
        flameScale = 0.84f,
        glowAlpha = 0.30f,
        sparkCount = 3
    )
    streak <= 13 -> FlameStage(
        level = 3,
        title = "Cấp 3 • Bùng cháy",
        nextMilestone = 14,
        prevMilestone = 7,
        flameScale = 0.94f,
        glowAlpha = 0.38f,
        sparkCount = 4
    )
    streak <= 29 -> FlameStage(
        level = 4,
        title = "Cấp 4 • Rực cháy",
        nextMilestone = 30,
        prevMilestone = 14,
        flameScale = 1.03f,
        glowAlpha = 0.45f,
        sparkCount = 5
    )
    else -> FlameStage(
        level = 5,
        title = "Cấp 5 • Bất diệt",
        nextMilestone = null,
        prevMilestone = 30,
        flameScale = 1.12f,
        glowAlpha = 0.52f,
        sparkCount = 6
    )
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

    var selectedFilter by remember { mutableStateOf(CalendarFilter.ALL) }
    var displayYear by remember { mutableIntStateOf(todayCalendar.get(Calendar.YEAR)) }
    var displayMonth by remember { mutableIntStateOf(todayCalendar.get(Calendar.MONTH)) } // 0-based

    val filteredLogs = remember(activityLogs, selectedFilter) {
        when (selectedFilter) {
            CalendarFilter.ALL -> activityLogs
            CalendarFilter.VOCABULARY -> activityLogs.filter { it.category == ActivityCategory.VOCABULARY }
            CalendarFilter.EXERCISE -> activityLogs.filter { it.category == ActivityCategory.EXERCISE }
        }
    }

    val logsByDay = remember(filteredLogs) {
        filteredLogs.groupBy { it.dateEpochDay }
    }

    // Active days for overall streak (Top Flame Hero)
    val allActiveDays = remember(activityLogs) {
        activityLogs.map { it.dateEpochDay }.toSet()
    }

    val currentStreak = remember(allActiveDays, todayEpoch) {
        var streak = 0
        var checkDay = if (todayEpoch in allActiveDays) todayEpoch else todayEpoch - 1
        while (checkDay in allActiveDays) {
            streak++
            checkDay--
        }
        streak
    }

    val longestStreak = remember(allActiveDays) {
        if (allActiveDays.isEmpty()) 0
        else {
            val sorted = allActiveDays.sorted()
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

    // Consecutive streak run length ending on each active day (for growing daily flames on the calendar grid)
    val streakRunByDay = remember(logsByDay) {
        val activeSet = logsByDay.keys
        val map = HashMap<Long, Int>(activeSet.size)
        for (day in activeSet) {
            var run = 0
            var d = day
            while (d in activeSet) {
                run++
                d--
            }
            map[day] = run
        }
        map
    }

    // Study Statistics
    val totalWords = allWords.size
    val knownWords = remember(allWords) { allWords.count { it.isKnown } }
    val exerciseLogs = remember(activityLogs) {
        activityLogs.filter { it.category == ActivityCategory.EXERCISE }
    }
    val avgAccuracy = remember(exerciseLogs) {
        val valid = exerciseLogs.mapNotNull { it.accuracyPercent }
        if (valid.isEmpty()) 0 else valid.average().toInt()
    }

    // Last 7 days counts for bar chart
    val last7DaysData = remember(logsByDay, todayEpoch) {
        val fmt = SimpleDateFormat("dd/MM", Locale.getDefault())
        (6 downTo 0).map { daysAgo ->
            val epoch = todayEpoch - daysAgo
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
            val count = logsByDay[epoch].orEmpty().sumOf { it.itemCount.coerceAtLeast(1) }
            fmt.format(cal.time) to count
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Growing Flame Hero Card
            item {
                FlameStreakHeroCard(
                    currentStreak = currentStreak,
                    longestStreak = longestStreak,
                    trainedToday = todayEpoch in allActiveDays,
                    isDark = isDark
                )
            }

            // Mode Switcher (Tất cả / Từ vựng / Bài tập)
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    CalendarFilter.entries.forEachIndexed { idx, filter ->
                        SegmentedButton(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            icon = {},
                            shape = SegmentedButtonDefaults.itemShape(
                                index = idx,
                                count = CalendarFilter.entries.size
                            ),
                            modifier = Modifier.testTag("calendar_mode_${filter.name.lowercase()}")
                        ) {
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Monthly Calendar Card with Growing Daily Flames (no daily activity feed card below)
            item {
                MonthlyFlameCalendarCard(
                    year = displayYear,
                    monthZeroBased = displayMonth,
                    todayEpochDay = todayEpoch,
                    streakRunByDay = streakRunByDay,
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
                val barColor = when (selectedFilter) {
                    CalendarFilter.ALL -> FlameOrange
                    CalendarFilter.VOCABULARY -> MaterialTheme.colorScheme.primary
                    CalendarFilter.EXERCISE -> successColor
                }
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

            item { Spacer(modifier = Modifier.height(16.dp)) }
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
    val stage = remember(currentStreak) { flameStageForStreak(currentStreak) }
    val isLit = currentStreak > 0

    val progressToNext = remember(currentStreak, stage) {
        val target = stage.nextMilestone ?: return@remember 1f
        val span = (target - stage.prevMilestone).coerceAtLeast(1)
        ((currentStreak - stage.prevMilestone).toFloat() / span).coerceIn(0f, 1f)
    }
    val animatedProgress by animateFloatAsState(
        targetValue = progressToNext,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
        label = "flame_stage_progress"
    )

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
            .testTag("calendar_flame_hero_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                GrowingStreakFlameCanvas(
                    stage = stage,
                    isLit = isLit,
                    isDark = isDark,
                    modifier = Modifier.size(88.dp)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isLit) {
                            FlameOrange.copy(alpha = if (isDark) 0.22f else 0.14f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    ) {
                        Text(
                            text = stage.title,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isLit) FlameOrange else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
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
                    if (isLit && !trainedToday) {
                        Text(
                            text = "Hôm nay chưa học",
                            style = MaterialTheme.typography.labelSmall,
                            color = FlameDeepOrange
                        )
                    }
                }
            }

            // Progress bar to next flame tier + Record
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (stage.nextMilestone != null) {
                            "Mốc tiếp: ${stage.nextMilestone} ngày"
                        } else {
                            "Cấp tối đa"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Kỷ lục: $longestStreak ngày",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isLit) FlameOrange else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    color = if (isLit) FlameOrange else MaterialTheme.colorScheme.outline,
                    trackColor = FlameOrange.copy(alpha = 0.16f),
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                )
            }
        }
    }
}

@Composable
private fun GrowingStreakFlameCanvas(
    stage: FlameStage,
    isLit: Boolean,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "realistic_flame")
    val flicker by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 920, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flame_flicker"
    )
    val sway by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1480, easing = FastOutSlowInEasing),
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

    val unlitOuter = MaterialTheme.colorScheme.outlineVariant
    val unlitMid = MaterialTheme.colorScheme.surfaceVariant
    val unlitCore = MaterialTheme.colorScheme.surface

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.50f
        val baseY = h * 0.90f

        val activeScale = if (isLit) stage.flameScale * (0.98f + (flicker - 1f) * 0.45f) else stage.flameScale
        val flameH = h * 0.74f * activeScale
        val flameW = w * 0.62f * activeScale
        val tipSway = if (isLit) sway * flameW * 0.10f else 0f
        val midSway = if (isLit) -sway * flameW * 0.06f else 0f

        // 1. Ambient volumetric heat aura + warm ember bed beneath base
        if (isLit && stage.glowAlpha > 0f) {
            val auraR = (w * 0.50f * activeScale).coerceAtMost(w * 0.54f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        FlameCoreGold.copy(alpha = stage.glowAlpha * 0.55f),
                        FlameOrange.copy(alpha = stage.glowAlpha * 0.48f),
                        FlameCrimson.copy(alpha = stage.glowAlpha * 0.20f),
                        Color.Transparent
                    ),
                    center = Offset(cx, baseY - flameH * 0.36f),
                    radius = auraR
                ),
                radius = auraR,
                center = Offset(cx, baseY - flameH * 0.36f)
            )
            // Subtle incandescent base reflection
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        FlameDeepOrange.copy(alpha = stage.glowAlpha * 0.75f),
                        Color.Transparent
                    ),
                    center = Offset(cx, baseY + h * 0.01f),
                    radius = flameW * 0.58f
                ),
                topLeft = Offset(cx - flameW * 0.52f, baseY - h * 0.06f),
                size = Size(flameW * 1.04f, h * 0.14f)
            )
        } else {
            drawCircle(
                color = unlitOuter.copy(alpha = if (isDark) 0.22f else 0.32f),
                radius = w * 0.32f,
                center = Offset(cx, baseY - flameH * 0.40f)
            )
        }

        // 2. Organic asymmetric outer flame with licking side tongues
        val outerPath = Path().apply {
            val topX = cx + tipSway
            val topY = baseY - flameH
            moveTo(topX, topY)
            // Upper-right organic curve with a licking side shoulder
            cubicTo(
                cx + flameW * 0.12f + tipSway * 0.6f, baseY - flameH * 0.76f,
                cx + flameW * 0.44f, baseY - flameH * 0.60f,
                cx + flameW * 0.38f + midSway * 0.4f, baseY - flameH * 0.44f
            )
            // Side right wisp peak
            cubicTo(
                cx + flameW * 0.54f, baseY - flameH * 0.50f,
                cx + flameW * 0.60f, baseY - flameH * 0.28f,
                cx + flameW * 0.46f, baseY - flameH * 0.10f
            )
            // Rounded base of flame
            cubicTo(
                cx + flameW * 0.34f, baseY + flameH * 0.06f,
                cx - flameW * 0.34f, baseY + flameH * 0.06f,
                cx - flameW * 0.46f, baseY - flameH * 0.10f
            )
            // Left organic shoulder wisp
            cubicTo(
                cx - flameW * 0.60f, baseY - flameH * 0.30f,
                cx - flameW * 0.50f, baseY - flameH * 0.54f,
                cx - flameW * 0.34f - midSway * 0.35f, baseY - flameH * 0.44f
            )
            // Sweep back up to flickering tip
            cubicTo(
                cx - flameW * 0.40f, baseY - flameH * 0.66f,
                cx - flameW * 0.10f + tipSway * 0.5f, baseY - flameH * 0.80f,
                topX, topY
            )
            close()
        }

        if (isLit) {
            drawPath(
                path = outerPath,
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to FlameCoreGold,
                        0.28f to FlameOrange,
                        0.72f to FlameDeepOrange,
                        1.00f to FlameCrimson
                    ),
                    startY = baseY - flameH,
                    endY = baseY + flameH * 0.05f
                )
            )
        } else {
            drawPath(path = outerPath, color = unlitOuter.copy(alpha = 0.72f))
        }

        // 3. Mid radiant amber-gold flame layer (slightly offset sway for realism)
        val midH = flameH * 0.72f * (0.97f + (flicker - 1f) * 0.65f)
        val midW = flameW * 0.66f
        val midPath = Path().apply {
            val topX = cx + midSway * 1.15f
            val topY = baseY - midH - flameH * 0.03f
            moveTo(topX, topY)
            cubicTo(
                cx + midW * 0.34f, baseY - midH * 0.66f,
                cx + midW * 0.56f, baseY - midH * 0.32f,
                cx + midW * 0.36f, baseY - flameH * 0.08f
            )
            cubicTo(
                cx + midW * 0.22f, baseY + flameH * 0.03f,
                cx - midW * 0.22f, baseY + flameH * 0.03f,
                cx - midW * 0.36f, baseY - flameH * 0.08f
            )
            cubicTo(
                cx - midW * 0.56f, baseY - midH * 0.32f,
                cx - midW * 0.32f, baseY - midH * 0.66f,
                topX, topY
            )
            close()
        }

        if (isLit) {
            drawPath(
                path = midPath,
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to FlameCoreBright,
                        0.45f to FlameCoreGold,
                        1.00f to FlameOrange
                    ),
                    startY = baseY - midH - flameH * 0.03f,
                    endY = baseY
                )
            )
        } else {
            drawPath(path = midPath, color = unlitMid.copy(alpha = 0.85f))
        }

        // 4. Incandescent white-cream inner heart near base
        val coreH = flameH * 0.42f * flicker
        val coreW = flameW * 0.36f
        val corePath = Path().apply {
            val topX = cx + tipSway * 0.35f
            val topY = baseY - coreH - flameH * 0.05f
            moveTo(topX, topY)
            cubicTo(
                cx + coreW * 0.50f, baseY - coreH * 0.48f,
                cx + coreW * 0.44f, baseY - flameH * 0.08f,
                cx, baseY - flameH * 0.03f
            )
            cubicTo(
                cx - coreW * 0.44f, baseY - flameH * 0.08f,
                cx - coreW * 0.50f, baseY - coreH * 0.48f,
                topX, topY
            )
            close()
        }

        if (isLit) {
            drawPath(
                path = corePath,
                brush = Brush.verticalGradient(
                    colors = listOf(FlameIncandescent, FlameCoreBright, FlameCoreGold.copy(alpha = 0.88f)),
                    startY = baseY - coreH - flameH * 0.05f,
                    endY = baseY
                )
            )
        } else {
            drawPath(path = corePath, color = unlitCore.copy(alpha = 0.72f))
        }

        // 5. Rising glowing embers/sparks (cycle smoothly upward and fade out)
        if (isLit && stage.sparkCount > 0) {
            val sparkSeeds = listOf(
                Triple(-0.34f, 0.00f, 2.3f),
                Triple(0.36f, 0.33f, 2.0f),
                Triple(-0.14f, 0.62f, 1.9f),
                Triple(0.22f, 0.18f, 2.2f),
                Triple(-0.42f, 0.48f, 1.7f),
                Triple(0.06f, 0.78f, 2.4f)
            )
            for (i in 0 until stage.sparkCount.coerceAtMost(sparkSeeds.size)) {
                val (xBias, phaseOffset, baseRadiusDp) = sparkSeeds[i]
                val p = (emberPhase + phaseOffset) % 1f
                val alpha = when {
                    p < 0.18f -> p / 0.18f
                    p > 0.70f -> ((1f - p) / 0.30f).coerceIn(0f, 1f)
                    else -> 1f
                }
                val driftX = kotlin.math.sin((p * 6.283f) + i).toFloat() * flameW * 0.08f
                val sx = cx + xBias * flameW + driftX
                val sy = baseY - flameH * (0.62f + p * 0.52f)
                val r = baseRadiusDp.dp.toPx() * (1f - p * 0.45f)
                val sparkColor = if (i % 2 == 0) FlameCoreBright else FlameAmber
                drawCircle(
                    color = sparkColor.copy(alpha = alpha * 0.90f),
                    radius = r,
                    center = Offset(sx, sy)
                )
            }
        }
    }
}

@Composable
private fun MiniRealisticFlameCanvas(
    runLen: Int,
    modifier: Modifier = Modifier
) {
    val flameDp = when {
        runLen >= 7 -> 22.dp
        runLen >= 4 -> 19.dp
        runLen >= 2 -> 16.dp
        else -> 13.dp
    }
    Canvas(modifier = modifier.size(flameDp)) {
        val w = size.width
        val h = size.height
        val cx = w * 0.50f
        val baseY = h * 0.92f
        val fh = h * 0.82f
        val fw = w * 0.74f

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
    }
}

@Composable
private fun MonthlyFlameCalendarCard(
    year: Int,
    monthZeroBased: Int,
    todayEpochDay: Long,
    streakRunByDay: Map<Long, Int>,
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
        modifier = Modifier.fillMaxWidth()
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
                                            .aspectRatio(0.92f)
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
                                            // Fixed-height realistic flame slot so day cells align cleanly
                                            Box(
                                                modifier = Modifier.height(22.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (hasFlame) {
                                                    MiniRealisticFlameCanvas(runLen = runLen)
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
