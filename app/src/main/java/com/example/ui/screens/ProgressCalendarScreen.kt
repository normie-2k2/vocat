package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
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

// Semantic Flame palette (preserved even in monochrome themes so streaks stay vibrant)
private val FlameDeepOrange = Color(0xFFEA580C)
private val FlameOrange = Color(0xFFF97316)
private val FlameAmber = Color(0xFFFB923C)
private val FlameCoreGold = Color(0xFFFACC15)
private val FlameCoreBright = Color(0xFFFEF08A)

private enum class CalendarFilter(val label: String) {
    ALL("Tất cả"),
    VOCABULARY("Từ vựng"),
    EXERCISE("Bài tập")
}

private data class FlameStage(
    val level: Int,
    val title: String,
    val subtitle: String,
    val nextMilestone: Int?,
    val prevMilestone: Int,
    val flameScale: Float,
    val glowAlpha: Float,
    val showSparks: Boolean
)

private fun flameStageForStreak(streak: Int): FlameStage = when {
    streak <= 0 -> FlameStage(
        level = 0,
        title = "Chưa nhóm lửa",
        subtitle = "Học 1 bài tập hoặc thêm từ hôm nay để thắp lửa!",
        nextMilestone = 1,
        prevMilestone = 0,
        flameScale = 0.56f,
        glowAlpha = 0.0f,
        showSparks = false
    )
    streak <= 2 -> FlameStage(
        level = 1,
        title = "Cấp 1 • Đốm lửa nhỏ",
        subtitle = "Khởi đầu tuyệt vời! Duy trì tiếp để ngọn lửa lớn hơn.",
        nextMilestone = 3,
        prevMilestone = 0,
        flameScale = 0.68f,
        glowAlpha = 0.16f,
        showSparks = false
    )
    streak <= 6 -> FlameStage(
        level = 2,
        title = "Cấp 2 • Ngọn lửa đều",
        subtitle = "Thói quen đang hình thành rõ rệt mỗi ngày!",
        nextMilestone = 7,
        prevMilestone = 3,
        flameScale = 0.80f,
        glowAlpha = 0.24f,
        showSparks = false
    )
    streak <= 13 -> FlameStage(
        level = 3,
        title = "Cấp 3 • Ngọn lửa bùng cháy",
        subtitle = "Chuỗi rèn luyện cực kỳ ấn tượng, tiếp tục giữ nhiệt!",
        nextMilestone = 14,
        prevMilestone = 7,
        flameScale = 0.92f,
        glowAlpha = 0.32f,
        showSparks = true
    )
    streak <= 29 -> FlameStage(
        level = 4,
        title = "Cấp 4 • Rực cháy bền bỉ",
        subtitle = "Kỷ luật đáng nể — ngọn lửa của bạn đang cháy rực!",
        nextMilestone = 30,
        prevMilestone = 14,
        flameScale = 1.02f,
        glowAlpha = 0.40f,
        showSparks = true
    )
    else -> FlameStage(
        level = 5,
        title = "Cấp 5 • Ngọn lửa bất diệt",
        subtitle = "Đỉnh cao bền bỉ! Bạn đã giữ lửa suốt hơn 30 ngày liên tiếp.",
        nextMilestone = null,
        prevMilestone = 30,
        flameScale = 1.12f,
        glowAlpha = 0.48f,
        showSparks = true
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
                    text = "Thống kê học tập",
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
                            label = "Kỷ lục chuỗi lửa",
                            value = "$longestStreak ngày",
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        StatMetricCard(
                            icon = Icons.AutoMirrored.Rounded.MenuBook,
                            tint = MaterialTheme.colorScheme.primary,
                            label = "Tổng từ vựng",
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
                            label = "Phiên bài tập",
                            value = "${exerciseLogs.size} lần",
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        StatMetricCard(
                            icon = Icons.Rounded.TrackChanges,
                            tint = MaterialTheme.colorScheme.secondary,
                            label = "Độ chính xác TB",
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
                                text = "Tỷ lệ ghi nhớ từ vựng",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "$knownWords / $totalWords đã biết (${(masteryFraction * 100).toInt()}%)",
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
                            text = when (selectedFilter) {
                                CalendarFilter.ALL -> "Hoạt động rèn luyện 7 ngày gần nhất"
                                CalendarFilter.VOCABULARY -> "Hoạt động từ vựng 7 ngày gần nhất"
                                CalendarFilter.EXERCISE -> "Số câu luyện tập 7 ngày gần nhất"
                            },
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
                    Text(
                        text = if (isLit && !trainedToday) {
                            "Hôm nay chưa rèn luyện — làm ngay để giữ chuỗi $currentStreak ngày!"
                        } else {
                            stage.subtitle
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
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
                            "Mốc lửa tiếp theo: ${stage.nextMilestone} ngày"
                        } else {
                            "Đã đạt ngọn lửa cấp tối đa!"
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
    val transition = rememberInfiniteTransition(label = "flame_flicker")
    val pulse by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flame_pulse"
    )
    val sparkShift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flame_spark_shift"
    )

    val unlitBase = MaterialTheme.colorScheme.outlineVariant
    val unlitCore = MaterialTheme.colorScheme.surfaceVariant

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val baseY = h * 0.88f

        val activeScale = if (isLit) stage.flameScale * pulse else stage.flameScale
        val flameH = h * 0.72f * activeScale
        val flameW = w * 0.58f * activeScale

        // Outer warm aura glow
        if (isLit && stage.glowAlpha > 0f) {
            val auraRadius = (w * 0.48f * activeScale).coerceAtMost(w * 0.52f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        FlameOrange.copy(alpha = stage.glowAlpha),
                        FlameAmber.copy(alpha = stage.glowAlpha * 0.45f),
                        Color.Transparent
                    ),
                    center = Offset(cx, baseY - flameH * 0.42f),
                    radius = auraRadius
                ),
                radius = auraRadius,
                center = Offset(cx, baseY - flameH * 0.42f)
            )
        } else {
            // Subtle dim ember ring when unlit
            drawCircle(
                color = unlitBase.copy(alpha = if (isDark) 0.25f else 0.35f),
                radius = w * 0.34f,
                center = Offset(cx, baseY - flameH * 0.42f)
            )
        }

        // Outer Flame Silhouette
        val outerPath = Path().apply {
            moveTo(cx, baseY - flameH)
            cubicTo(
                cx + flameW * 0.36f, baseY - flameH * 0.66f,
                cx + flameW * 0.62f, baseY - flameH * 0.36f,
                cx + flameW * 0.44f, baseY - flameH * 0.12f
            )
            cubicTo(
                cx + flameW * 0.32f, baseY + flameH * 0.04f,
                cx - flameW * 0.32f, baseY + flameH * 0.04f,
                cx - flameW * 0.44f, baseY - flameH * 0.12f
            )
            cubicTo(
                cx - flameW * 0.62f, baseY - flameH * 0.36f,
                cx - flameW * 0.36f, baseY - flameH * 0.66f,
                cx, baseY - flameH
            )
            close()
        }

        if (isLit) {
            drawPath(
                path = outerPath,
                brush = Brush.verticalGradient(
                    colors = listOf(FlameCoreGold, FlameOrange, FlameDeepOrange),
                    startY = baseY - flameH,
                    endY = baseY
                )
            )
        } else {
            drawPath(
                path = outerPath,
                color = unlitBase.copy(alpha = 0.72f)
            )
        }

        // Inner bright core flame
        val innerH = flameH * 0.56f
        val innerW = flameW * 0.52f
        val innerPath = Path().apply {
            moveTo(cx, baseY - innerH - flameH * 0.06f)
            cubicTo(
                cx + innerW * 0.45f, baseY - innerH * 0.52f,
                cx + innerW * 0.46f, baseY - innerH * 0.14f,
                cx, baseY - flameH * 0.04f
            )
            cubicTo(
                cx - innerW * 0.46f, baseY - innerH * 0.14f,
                cx - innerW * 0.45f, baseY - innerH * 0.52f,
                cx, baseY - innerH - flameH * 0.06f
            )
            close()
        }

        if (isLit) {
            drawPath(
                path = innerPath,
                brush = Brush.verticalGradient(
                    colors = listOf(FlameCoreBright, FlameCoreGold),
                    startY = baseY - innerH - flameH * 0.06f,
                    endY = baseY
                )
            )
        } else {
            drawPath(path = innerPath, color = unlitCore.copy(alpha = 0.85f))
        }

        // Floating sparks for Level 3+ streaks
        if (isLit && stage.showSparks) {
            val lift = sparkShift * h * 0.09f
            drawCircle(
                color = FlameCoreGold.copy(alpha = 0.85f),
                radius = 2.6.dp.toPx(),
                center = Offset(cx - flameW * 0.42f, baseY - flameH * 0.78f - lift)
            )
            drawCircle(
                color = FlameAmber.copy(alpha = 0.8f),
                radius = 2.1.dp.toPx(),
                center = Offset(cx + flameW * 0.46f, baseY - flameH * 0.68f - lift * 0.7f)
            )
            if (stage.level >= 4) {
                drawCircle(
                    color = FlameCoreBright.copy(alpha = 0.9f),
                    radius = 2.2.dp.toPx(),
                    center = Offset(cx + flameW * 0.16f, baseY - flameH * 0.98f - lift * 0.5f)
                )
            }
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
                                            // Fixed-height flame slot so all day cells align evenly while flame grows
                                            Box(
                                                modifier = Modifier.height(20.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (hasFlame) {
                                                    val flameSize = when {
                                                        runLen >= 7 -> 19.dp
                                                        runLen >= 4 -> 16.dp
                                                        runLen >= 2 -> 13.5.dp
                                                        else -> 11.dp
                                                    }
                                                    val flameTint = when {
                                                        runLen >= 7 -> FlameDeepOrange
                                                        runLen >= 4 -> FlameOrange
                                                        else -> FlameAmber
                                                    }
                                                    if (runLen >= 4) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(flameSize + 3.dp)
                                                                .clip(CircleShape)
                                                                .background(
                                                                    FlameCoreGold.copy(
                                                                        alpha = if (runLen >= 7) 0.30f else 0.18f
                                                                    )
                                                                )
                                                        )
                                                    }
                                                    Icon(
                                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                                        contentDescription = "Chuỗi rèn luyện $runLen ngày",
                                                        tint = flameTint,
                                                        modifier = Modifier.size(flameSize)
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

            // Compact Flame Legend
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Đốm lửa lớn dần theo chuỗi ngày liên tiếp:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = null,
                    tint = FlameAmber,
                    modifier = Modifier.size(11.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = null,
                    tint = FlameOrange,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = null,
                    tint = FlameDeepOrange,
                    modifier = Modifier.size(18.dp)
                )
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
