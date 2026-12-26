package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import com.example.ui.theme.WarningAmberDark
import com.example.ui.theme.WarningAmberLight
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun ProgressCalendarScreen(
    allWords: List<WordEntity>,
    activityLogs: List<ActivityLogEntity>,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val successColor = if (isDark) SuccessGreenDark else SuccessGreenLight
    val streakColor = if (isDark) WarningAmberDark else WarningAmberLight

    val todayCalendar = remember { Calendar.getInstance() }
    val todayEpoch = remember { VocaBookRepository.todayEpochDay() }

    var selectedCategory by remember { mutableStateOf(ActivityCategory.VOCABULARY) }
    var displayYear by remember { mutableIntStateOf(todayCalendar.get(Calendar.YEAR)) }
    var displayMonth by remember { mutableIntStateOf(todayCalendar.get(Calendar.MONTH)) } // 0-based
    var selectedEpochDay by remember { mutableLongStateOf(todayEpoch) }

    val filteredLogs = remember(activityLogs, selectedCategory) {
        activityLogs.filter { it.category == selectedCategory }
    }

    val logsByDay = remember(filteredLogs) {
        filteredLogs.groupBy { it.dateEpochDay }
    }

    val selectedDayLogs = remember(logsByDay, selectedEpochDay) {
        logsByDay[selectedEpochDay].orEmpty()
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
    val currentStreak = remember(activityLogs, todayEpoch) {
        val activeDays = activityLogs.map { it.dateEpochDay }.toSet()
        var streak = 0
        var checkDay = if (todayEpoch in activeDays) todayEpoch else todayEpoch - 1
        while (checkDay in activeDays) {
            streak++
            checkDay--
        }
        streak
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
            // Mode Switcher (no screen title)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = selectedCategory == ActivityCategory.VOCABULARY,
                            onClick = { selectedCategory = ActivityCategory.VOCABULARY },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            modifier = Modifier.testTag("calendar_mode_vocab")
                        ) {
                            Text("Từ vựng")
                        }
                        SegmentedButton(
                            selected = selectedCategory == ActivityCategory.EXERCISE,
                            onClick = { selectedCategory = ActivityCategory.EXERCISE },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            modifier = Modifier.testTag("calendar_mode_exercise")
                        ) {
                            Text("Bài tập")
                        }
                    }
                }
            }

            // Monthly Calendar Card
            item {
                MonthlyCalendarCard(
                    year = displayYear,
                    monthZeroBased = displayMonth,
                    todayEpochDay = todayEpoch,
                    selectedEpochDay = selectedEpochDay,
                    logsByDay = logsByDay,
                    highlightColor = if (selectedCategory == ActivityCategory.VOCABULARY) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        successColor
                    },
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
                    },
                    onSelectDay = { selectedEpochDay = it }
                )
            }

            // Selected Day Activity Details
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val dayTitle = remember(selectedEpochDay, todayEpoch) {
                            if (selectedEpochDay == todayEpoch) {
                                "Hoạt động hôm nay"
                            } else {
                                val fmt = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                                "Hoạt động ngày ${fmt.format(Date(selectedEpochDay * 86_400_000L))}"
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = dayTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${selectedDayLogs.size} ghi nhận",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (selectedDayLogs.isEmpty()) {
                            Text(
                                text = if (selectedCategory == ActivityCategory.VOCABULARY) {
                                    "Chưa có thay đổi từ vựng nào trong ngày này."
                                } else {
                                    "Chưa hoàn thành bài tập nào trong ngày này."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                selectedDayLogs.take(10).forEach { log ->
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (log.category == ActivityCategory.VOCABULARY) {
                                                            MaterialTheme.colorScheme.primary
                                                        } else {
                                                            successColor
                                                        }
                                                    )
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = log.actionTitle,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium
                                                )
                                                if (log.detailSummary.isNotBlank()) {
                                                    Text(
                                                        text = log.detailSummary,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            Text(
                                                text = timeFmt.format(Date(log.timestamp)),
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
                            tint = streakColor,
                            label = "Chuỗi ngày học",
                            value = "$currentStreak ngày",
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
                val barColor = if (selectedCategory == ActivityCategory.VOCABULARY) {
                    MaterialTheme.colorScheme.primary
                } else {
                    successColor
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
                            text = if (selectedCategory == ActivityCategory.VOCABULARY) {
                                "Hoạt động từ vựng 7 ngày gần nhất"
                            } else {
                                "Số câu luyện tập 7 ngày gần nhất"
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
private fun MonthlyCalendarCard(
    year: Int,
    monthZeroBased: Int,
    todayEpochDay: Long,
    selectedEpochDay: Long,
    logsByDay: Map<Long, List<ActivityLogEntity>>,
    highlightColor: androidx.compose.ui.graphics.Color,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDay: (Long) -> Unit
) {
    val firstDayCal = remember(year, monthZeroBased) {
        Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
    }
    val daysInMonth = firstDayCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    // Monday = 0 ... Sunday = 6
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

            // Weekday Header Row (matching day grid spacing)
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
                                    Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                } else {
                                    val epoch = VocaBookRepository.epochDayFor(year, monthZeroBased, dayNum)
                                    val dayLogs = logsByDay[epoch].orEmpty()
                                    val hasActivity = dayLogs.isNotEmpty()
                                    val isSelected = epoch == selectedEpochDay
                                    val isToday = epoch == todayEpochDay

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                when {
                                                    isSelected -> highlightColor
                                                    hasActivity -> highlightColor.copy(alpha = 0.22f)
                                                    else -> MaterialTheme.colorScheme.surface
                                                }
                                            )
                                            .then(
                                                if (isToday && !isSelected) {
                                                    Modifier.border(
                                                        1.8.dp,
                                                        highlightColor,
                                                        RoundedCornerShape(12.dp)
                                                    )
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .clickable { onSelectDay(epoch) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "$dayNum",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = if (isSelected || isToday || hasActivity) {
                                                    FontWeight.Bold
                                                } else {
                                                    FontWeight.Medium
                                                },
                                                color = when {
                                                    isSelected -> MaterialTheme.colorScheme.onPrimary
                                                    hasActivity -> highlightColor
                                                    else -> MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .padding(top = 2.dp)
                                                    .size(5.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (hasActivity) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(5.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                if (isSelected) MaterialTheme.colorScheme.onPrimary else highlightColor
                                                            )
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
    tint: androidx.compose.ui.graphics.Color,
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
