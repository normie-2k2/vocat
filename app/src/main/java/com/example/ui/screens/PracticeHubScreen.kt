package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.PracticeConfig
import com.example.data.local.PracticeType
import com.example.data.local.SavedPracticeDraft
import com.example.data.local.ShelfWithBooks
import com.example.data.local.TestTarget
import com.example.data.local.TtsAccent
import com.example.data.local.WordEntity
import com.example.data.local.WordFilterMode
import com.example.data.local.WordSortOrder
import com.example.data.preferences.UserPreferences
import com.example.ui.theme.LocalIsDarkTheme
import kotlin.math.roundToInt

@Composable
fun PracticeHubScreen(
    shelvesWithBooks: List<ShelfWithBooks>,
    allWords: List<WordEntity>,
    preferences: UserPreferences,
    savedDraft: SavedPracticeDraft?,
    preselectedBookId: Long?,
    onClearPreselectedBook: () -> Unit,
    onSpeakSample: (String, TtsAccent, Float, Float) -> Unit,
    onStartPractice: (PracticeConfig, List<WordEntity>) -> Unit,
    onResumeDraft: (SavedPracticeDraft, List<WordEntity>) -> Unit,
    onDiscardDraft: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingPracticeType by remember { mutableStateOf<PracticeType?>(null) }
    var initialBookFilter by remember { mutableStateOf<Set<Long>?>(null) }

    LaunchedEffect(preselectedBookId) {
        if (preselectedBookId != null) {
            initialBookFilter = setOf(preselectedBookId)
            pendingPracticeType = PracticeType.FLASHCARD
            onClearPreselectedBook()
        }
    }

    val resumableWords = remember(savedDraft, allWords) {
        if (savedDraft == null) {
            emptyList()
        } else {
            val byId = allWords.associateBy { it.id }
            savedDraft.wordIds.mapNotNull { byId[it] }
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Resume Incomplete Practice Session Card (persisted across restarts)
            if (savedDraft != null && resumableWords.isNotEmpty()) {
                item(key = "resume_practice_card") {
                    ResumePracticeCard(
                        draft = savedDraft,
                        resolvedWords = resumableWords,
                        onResume = { onResumeDraft(savedDraft, resumableWords) },
                        onDiscard = onDiscardDraft
                    )
                }
            }

            items(PracticeType.entries, key = { it.key }) { type ->
                PracticeModeCard(
                    type = type,
                    icon = practiceIconFor(type),
                    onClick = {
                        initialBookFilter = null
                        pendingPracticeType = type
                    }
                )
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    pendingPracticeType?.let { chosenType ->
        PracticeConfigBottomSheet(
            practiceType = chosenType,
            shelvesWithBooks = shelvesWithBooks,
            allWords = allWords,
            preferences = preferences,
            initialSelectedBookIds = initialBookFilter,
            onDismiss = { pendingPracticeType = null },
            onSpeakSample = onSpeakSample,
            onStart = { config, filteredWords ->
                pendingPracticeType = null
                onStartPractice(config, filteredWords)
            }
        )
    }
}

@Composable
private fun ResumePracticeCard(
    draft: SavedPracticeDraft,
    resolvedWords: List<WordEntity>,
    onResume: () -> Unit,
    onDiscard: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val total = resolvedWords.size.coerceAtLeast(1)
    val isCloze = draft.config.practiceType == PracticeType.READING_CLOZE
    val doneUnits = if (isCloze) {
        draft.clozeAnswers.values.count { it.isNotBlank() }.coerceAtMost(total)
    } else {
        draft.currentIndex.coerceIn(0, total)
    }
    val progressLabel = if (isCloze) {
        "Đã điền $doneUnits / $total chỗ trống"
    } else {
        "Đang ở câu ${(draft.currentIndex + 1).coerceAtMost(total)} / $total • Đúng ${draft.correctCount}"
    }
    val progressFraction = (doneUnits.toFloat() / total).coerceIn(0.05f, 1f)

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.35f else 0.55f)),
        border = BorderStroke(1.25.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("resume_practice_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Restore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Bài kiểm tra đang làm dở",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = draft.config.practiceType.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = progressLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                LinearProgressIndicator(
                    progress = { progressFraction },
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDiscard,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .heightIn(min = 48.dp)
                        .testTag("discard_practice_draft_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Hủy", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = onResume,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .heightIn(min = 48.dp)
                        .testTag("resume_practice_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Làm tiếp", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

private fun practiceIconFor(type: PracticeType): ImageVector = when (type) {
    PracticeType.FLASHCARD -> Icons.Rounded.Style
    PracticeType.MULTIPLE_CHOICE -> Icons.Rounded.Quiz
    PracticeType.DICTATION -> Icons.Rounded.Hearing
    PracticeType.READING_CLOZE -> Icons.AutoMirrored.Rounded.Article
}

@Composable
private fun PracticeModeCard(
    type: PracticeType,
    icon: ImageVector,
    onClick: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 98.dp)
            .testTag("practice_card_${type.key}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = type.title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = type.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = type.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = type.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PracticeConfigBottomSheet(
    practiceType: PracticeType,
    shelvesWithBooks: List<ShelfWithBooks>,
    allWords: List<WordEntity>,
    preferences: UserPreferences,
    initialSelectedBookIds: Set<Long>?,
    onDismiss: () -> Unit,
    onSpeakSample: (String, TtsAccent, Float, Float) -> Unit,
    onStart: (PracticeConfig, List<WordEntity>) -> Unit
) {
    val allBookIds = remember(shelvesWithBooks) {
        shelvesWithBooks.flatMap { it.books }.map { it.book.id }.toSet()
    }

    var activeTab by remember { mutableIntStateOf(0) }
    // Default unchecked unless launched specifically from a book ("Ôn sách này")
    var selectedBookIds by remember {
        mutableStateOf(initialSelectedBookIds ?: emptySet())
    }
    var showScopePickerDialog by remember { mutableStateOf(false) }

    var customWordSelectionEnabled by remember { mutableStateOf(false) }
    var selectedWordIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var testTarget by remember { mutableStateOf(TestTarget.WORD_TO_MEANING) }
    var filterMode by remember { mutableStateOf(WordFilterMode.ALL) }
    var sortOrder by remember { mutableStateOf(WordSortOrder.RANDOM) }
    var autoMarkKnown by remember { mutableStateOf(true) }
    var questionCount by remember { mutableIntStateOf(if (practiceType == PracticeType.READING_CLOZE) 6 else 15) }
    var questionCountText by remember { mutableStateOf(questionCount.toString()) }

    // View tab
    var showEnglish by remember { mutableStateOf(true) }
    var showVietnamese by remember { mutableStateOf(true) }
    var showIpa by remember { mutableStateOf(true) }
    var showExample by remember { mutableStateOf(true) }

    // Voice tab
    var autoPlayVoice by remember { mutableStateOf(preferences.ttsAutoPlay) }
    var ttsAccent by remember { mutableStateOf(preferences.ttsAccent) }
    var speechRate by remember { mutableFloatStateOf(preferences.ttsSpeechRate) }
    var pitch by remember { mutableFloatStateOf(preferences.ttsPitch) }

    val wordsInSelectedBooks = remember(allWords, selectedBookIds, filterMode) {
        allWords.filter { w ->
            w.bookId in selectedBookIds && when (filterMode) {
                WordFilterMode.ALL -> true
                WordFilterMode.UNKNOWN_ONLY -> !w.isKnown
                WordFilterMode.KNOWN_ONLY -> w.isKnown
            }
        }
    }

    val eligibleBaseWords = remember(wordsInSelectedBooks, customWordSelectionEnabled, selectedWordIds) {
        if (customWordSelectionEnabled && selectedWordIds.isNotEmpty()) {
            wordsInSelectedBooks.filter { it.id in selectedWordIds }
        } else {
            wordsInSelectedBooks
        }
    }

    val maxSelectableCount = remember(eligibleBaseWords.size, practiceType) {
        val rawMax = eligibleBaseWords.size.coerceAtLeast(1)
        if (practiceType == PracticeType.READING_CLOZE) rawMax.coerceAtMost(8) else rawMax
    }

    LaunchedEffect(maxSelectableCount, eligibleBaseWords.size) {
        if (eligibleBaseWords.isNotEmpty() && questionCount > maxSelectableCount) {
            questionCount = maxSelectableCount
            questionCountText = maxSelectableCount.toString()
        }
    }

    val effectiveLimit = questionCount.coerceIn(1, maxSelectableCount)

    val finalCandidateWords = remember(
        eligibleBaseWords,
        sortOrder,
        effectiveLimit
    ) {
        val sorted = when (sortOrder) {
            WordSortOrder.RANDOM -> eligibleBaseWords.shuffled()
            WordSortOrder.NEWEST -> eligibleBaseWords.sortedByDescending { it.createdAt }
            WordSortOrder.OLDEST -> eligibleBaseWords.sortedBy { it.createdAt }
            WordSortOrder.ALPHABETICAL -> eligibleBaseWords.sortedBy { it.english.lowercase() }
        }
        sorted.take(effectiveLimit)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
        ) {
            // Sheet Title
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Thiết lập: ${practiceType.title}",
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (selectedBookIds.isEmpty()) {
                        "Chưa chọn sách nào"
                    } else {
                        "${finalCandidateWords.size} từ sẽ ôn (${selectedBookIds.size}/${allBookIds.size} sách)"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 3 Config Tabs: Mục tiêu / Xem / Giọng nói
            PrimaryTabRow(selectedTabIndex = activeTab) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text("Mục tiêu", maxLines = 1) },
                    modifier = Modifier.testTag("config_tab_goal")
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text("Xem", maxLines = 1) },
                    modifier = Modifier.testTag("config_tab_view")
                )
                Tab(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    text = { Text("Giọng nói", maxLines = 1) },
                    modifier = Modifier.testTag("config_tab_voice")
                )
            }

            // Tab Body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(410.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (activeTab) {
                    0 -> {
                        // Single clean Scope Selector Box -> Opens 2-Step Floating Shelf/Book Dialog
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Phạm vi tủ & sách",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Surface(
                                onClick = { showScopePickerDialog = true },
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    width = if (selectedBookIds.isNotEmpty()) 1.5.dp else 1.dp,
                                    color = if (selectedBookIds.isNotEmpty()) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 66.dp)
                                    .testTag("practice_scope_selector_button")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LibraryBooks,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (selectedBookIds.isEmpty()) {
                                                "Chọn tủ và sách ôn tập"
                                            } else {
                                                "Đã chọn ${selectedBookIds.size}/${allBookIds.size} sách"
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (selectedBookIds.isEmpty()) {
                                                "Chạm để mở danh sách tủ sách"
                                            } else {
                                                "${wordsInSelectedBooks.size} từ khả dụng • Chạm để đổi"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (selectedBookIds.isEmpty()) {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = "Mở chọn sách",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Optional Pick Specific Words inside selected books
                        if (wordsInSelectedBooks.isNotEmpty()) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Chọn từ cụ thể trong sách",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium
                                            )
                                            Text(
                                                text = if (customWordSelectionEnabled) {
                                                    "Đang chọn ${selectedWordIds.intersect(wordsInSelectedBooks.map { it.id }.toSet()).size} từ"
                                                } else {
                                                    "Mặc định ôn toàn bộ từ trong sách đã chọn"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Switch(
                                            checked = customWordSelectionEnabled,
                                            onCheckedChange = { enabled ->
                                                customWordSelectionEnabled = enabled
                                                if (enabled && selectedWordIds.isEmpty()) {
                                                    selectedWordIds = wordsInSelectedBooks.map { it.id }.toSet()
                                                }
                                            }
                                        )
                                    }

                                    if (customWordSelectionEnabled) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            wordsInSelectedBooks.take(25).forEach { w ->
                                                val picked = w.id in selectedWordIds
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 44.dp)
                                                        .clip(MaterialTheme.shapes.extraSmall)
                                                        .clickable {
                                                            selectedWordIds = if (picked) {
                                                                selectedWordIds - w.id
                                                            } else {
                                                                selectedWordIds + w.id
                                                            }
                                                        }
                                                        .padding(horizontal = 4.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = if (picked) {
                                                            Icons.Rounded.CheckBox
                                                        } else {
                                                            Icons.Rounded.CheckBoxOutlineBlank
                                                        },
                                                        contentDescription = null,
                                                        tint = if (picked) {
                                                            MaterialTheme.colorScheme.primary
                                                        } else {
                                                            MaterialTheme.colorScheme.outline
                                                        },
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(
                                                        text = w.english,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = "— ${w.vietnamese}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Word count: Slider + Numeric Input Box synced bidirectionally
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Số lượng từ kiểm tra",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (eligibleBaseWords.isEmpty()) {
                                            "Chọn sách để xác định giới hạn tối đa"
                                        } else {
                                            "Tối đa $maxSelectableCount từ khả dụng"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedTextField(
                                    value = questionCountText,
                                    onValueChange = { raw ->
                                        val digits = raw.filter { it.isDigit() }.take(4)
                                        questionCountText = digits
                                        digits.toIntOrNull()?.let { parsed ->
                                            val upper = if (eligibleBaseWords.isEmpty()) 999 else maxSelectableCount
                                            questionCount = parsed.coerceIn(1, upper)
                                        }
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .width(88.dp)
                                        .testTag("practice_word_count_input")
                                )
                            }
                            val sliderUpper = if (eligibleBaseWords.isEmpty()) {
                                if (practiceType == PracticeType.READING_CLOZE) 8f else 30f
                            } else {
                                maxSelectableCount.coerceAtLeast(2).toFloat()
                            }
                            Slider(
                                value = questionCount.toFloat().coerceIn(1f, sliderUpper),
                                onValueChange = { v ->
                                    val rounded = v.roundToInt().coerceIn(1, sliderUpper.roundToInt())
                                    questionCount = rounded
                                    questionCountText = rounded.toString()
                                },
                                enabled = eligibleBaseWords.isEmpty() || maxSelectableCount > 1,
                                valueRange = 1f..sliderUpper,
                                modifier = Modifier.testTag("practice_word_count_slider")
                            )
                        }

                        // Mục tiêu kiểm tra (Uniform 2-column grid)
                        if (practiceType == PracticeType.FLASHCARD || practiceType == PracticeType.MULTIPLE_CHOICE) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Mục tiêu kiểm tra",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                UniformOptionGrid(
                                    items = TestTarget.entries,
                                    columns = 2,
                                    selectedItem = testTarget,
                                    labelOf = { it.label },
                                    onSelect = { testTarget = it }
                                )
                            }
                        }

                        // Lọc trạng thái ghi nhớ (Uniform 3-column grid)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Lọc trạng thái ghi nhớ",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            UniformOptionGrid(
                                items = WordFilterMode.entries,
                                columns = 3,
                                selectedItem = filterMode,
                                labelOf = { it.label },
                                onSelect = { filterMode = it }
                            )
                        }

                        // Kiểu sắp xếp (Uniform 2x2 grid)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Kiểu sắp xếp",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            UniformOptionGrid(
                                items = WordSortOrder.entries,
                                columns = 2,
                                selectedItem = sortOrder,
                                labelOf = { it.label },
                                onSelect = { sortOrder = it }
                            )
                        }

                        // Auto mark known/unknown toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Tự động đổi màu dấu chân mèo",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Thuộc → xanh lục, chưa thuộc → đỏ sau khi làm bài",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = autoMarkKnown,
                                onCheckedChange = { autoMarkKnown = it }
                            )
                        }
                    }

                    1 -> {
                        // Xem tab: Display visibility options
                        Text(
                            text = "Các mục hiển thị trong bài tập",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        ToggleSettingRow(
                            title = "Hiển thị từ vựng (Tiếng Anh)",
                            subtitle = "Hiện từ gốc hoặc gợi ý mặt thẻ tiếng Anh",
                            checked = showEnglish,
                            onCheckedChange = { showEnglish = it }
                        )
                        ToggleSettingRow(
                            title = "Hiển thị nghĩa tiếng Việt",
                            subtitle = "Hiện nghĩa tiếng Việt trên thẻ và gợi ý đọc hiểu",
                            checked = showVietnamese,
                            onCheckedChange = { showVietnamese = it }
                        )
                        ToggleSettingRow(
                            title = "Hiển thị cách phát âm (IPA)",
                            subtitle = "Hiện phiên âm quốc tế bên dưới từ vựng",
                            checked = showIpa,
                            onCheckedChange = { showIpa = it }
                        )
                        ToggleSettingRow(
                            title = "Hiển thị câu ví dụ",
                            subtitle = "Hiện ngữ cảnh sử dụng khi xem đáp án",
                            checked = showExample,
                            onCheckedChange = { showExample = it }
                        )
                    }

                    2 -> {
                        // Giọng nói tab: Voice configuration
                        ToggleSettingRow(
                            title = "Tự động phát âm",
                            subtitle = "Đọc từ tiếng Anh tự động khi chuyển sang câu mới",
                            checked = autoPlayVoice,
                            onCheckedChange = { autoPlayVoice = it }
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Giọng đọc tiếng Anh",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            UniformOptionGrid(
                                items = TtsAccent.entries,
                                columns = 3,
                                selectedItem = ttsAccent,
                                labelOf = { it.displayName },
                                onSelect = { ttsAccent = it }
                            )
                        }

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Tốc độ đọc", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "${"%.2f".format(speechRate)}x",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = speechRate,
                                onValueChange = { speechRate = it },
                                valueRange = 0.5f..1.5f
                            )
                        }

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Cao độ giọng (Pitch)", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "${"%.2f".format(pitch)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = pitch,
                                onValueChange = { pitch = it },
                                valueRange = 0.6f..1.4f
                            )
                        }

                        FilledTonalButton(
                            onClick = {
                                onSpeakSample(
                                    "Consistent daily practice builds fluency.",
                                    ttsAccent,
                                    speechRate,
                                    pitch
                                )
                            },
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Nghe thử giọng đọc")
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            // Start Button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (finalCandidateWords.isEmpty()) {
                    Text(
                        text = if (selectedBookIds.isEmpty()) {
                            "Chạm ô Phạm vi tủ & sách phía trên để chọn ít nhất 1 sách."
                        } else {
                            "Không có từ vựng nào phù hợp. Hãy thêm từ mới hoặc nới lỏng bộ lọc."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Button(
                    onClick = {
                        val config = PracticeConfig(
                            practiceType = practiceType,
                            selectedBookIds = selectedBookIds,
                            selectedWordIds = if (customWordSelectionEnabled) selectedWordIds else emptySet(),
                            testTarget = testTarget,
                            filterMode = filterMode,
                            sortOrder = sortOrder,
                            autoMarkKnown = autoMarkKnown,
                            questionLimit = effectiveLimit,
                            showEnglish = showEnglish,
                            showVietnamese = showVietnamese,
                            showIpa = showIpa,
                            showExample = showExample,
                            autoPlayVoice = autoPlayVoice,
                            ttsAccent = ttsAccent,
                            speechRate = speechRate,
                            pitch = pitch
                        )
                        onStart(config, finalCandidateWords)
                    },
                    enabled = finalCandidateWords.isNotEmpty(),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("start_practice_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Bắt đầu (${finalCandidateWords.size} từ)")
                }
            }
        }
    }

    // Floating 2-Step Drill-Down Dialog: Step 1 = Bookshelves -> Step 2 = Books inside Shelf
    if (showScopePickerDialog) {
        BookScopePickerDialog(
            shelvesWithBooks = shelvesWithBooks,
            selectedBookIds = selectedBookIds,
            onUpdateSelection = { updated ->
                selectedBookIds = updated
                if (updated.isEmpty()) selectedWordIds = emptySet()
            },
            onDismiss = { showScopePickerDialog = false }
        )
    }
}

@Composable
private fun BookScopePickerDialog(
    shelvesWithBooks: List<ShelfWithBooks>,
    selectedBookIds: Set<Long>,
    onUpdateSelection: (Set<Long>) -> Unit,
    onDismiss: () -> Unit
) {
    val allBookIds = remember(shelvesWithBooks) {
        shelvesWithBooks.flatMap { it.books }.map { it.book.id }.toSet()
    }
    var activeShelfId by remember { mutableStateOf<Long?>(null) }
    val activeShelf = remember(shelvesWithBooks, activeShelfId) {
        shelvesWithBooks.find { it.shelf.id == activeShelfId }
    }

    Dialog(
        onDismissRequest = {
            if (activeShelfId != null) {
                activeShelfId = null
            } else {
                onDismiss()
            }
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 520.dp)
                .testTag("practice_scope_picker_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header changes cleanly between Step 1 (Shelves) and Step 2 (Books in Shelf)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (activeShelf != null) {
                        IconButton(
                            onClick = { activeShelfId = null },
                            modifier = Modifier.testTag("scope_dialog_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Quay lại danh sách tủ"
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeShelf?.shelf?.name ?: "Chọn phạm vi tủ & sách",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (activeShelf != null) {
                                val shelfBookIds = activeShelf.books.map { it.book.id }.toSet()
                                val sel = shelfBookIds.count { it in selectedBookIds }
                                "Đã chọn $sel / ${activeShelf.books.size} sách trong tủ này"
                            } else {
                                "Đã chọn ${selectedBookIds.size} / ${allBookIds.size} sách"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("scope_dialog_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Đóng"
                        )
                    }
                }

                AnimatedContent(
                    targetState = activeShelf,
                    transitionSpec = {
                        if (targetState != null) {
                            (slideInHorizontally(tween(200)) { it / 3 } + fadeIn(tween(180))) togetherWith
                                (slideOutHorizontally(tween(180)) { -it / 4 } + fadeOut(tween(150)))
                        } else {
                            (slideInHorizontally(tween(200)) { -it / 3 } + fadeIn(tween(180))) togetherWith
                                (slideOutHorizontally(tween(180)) { it / 4 } + fadeOut(tween(150)))
                        }
                    },
                    label = "scope_picker_step"
                ) { shelf ->
                    if (shelf == null) {
                        // STEP 1: Bookshelves List + Global Select All / Clear Selected
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = { onUpdateSelection(allBookIds) },
                                    enabled = selectedBookIds.size < allBookIds.size,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .heightIn(min = 48.dp)
                                        .testTag("practice_select_all_books")
                                ) {
                                    Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Chọn hết", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = { onUpdateSelection(emptySet()) },
                                    enabled = selectedBookIds.isNotEmpty(),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .heightIn(min = 48.dp)
                                        .testTag("practice_clear_selected_books")
                                ) {
                                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Xóa đã chọn", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 180.dp, max = 360.dp)
                            ) {
                                items(
                                    shelvesWithBooks.filter { it.books.isNotEmpty() },
                                    key = { it.shelf.id }
                                ) { shelfItem ->
                                    val shelfBookIds = shelfItem.books.map { it.book.id }.toSet()
                                    val selectedInShelf = shelfBookIds.count { it in selectedBookIds }
                                    Surface(
                                        onClick = { activeShelfId = shelfItem.shelf.id },
                                        shape = MaterialTheme.shapes.medium,
                                        color = if (selectedInShelf > 0) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerLow
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (selectedInShelf > 0) {
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            }
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 64.dp)
                                            .testTag("practice_shelf_row_${shelfItem.shelf.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.LibraryBooks,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = shelfItem.shelf.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${shelfItem.books.size} sách • ${shelfItem.totalWords} từ",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Surface(
                                                shape = CircleShape,
                                                color = if (selectedInShelf > 0) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceVariant
                                                }
                                            ) {
                                                Text(
                                                    text = "$selectedInShelf/${shelfItem.books.size}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (selectedInShelf > 0) {
                                                        MaterialTheme.colorScheme.onPrimary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Icon(
                                                imageVector = Icons.Rounded.ChevronRight,
                                                contentDescription = "Mở tủ sách",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // STEP 2: Books inside selected Shelf + Toggle Entire Shelf + Back
                        val shelfBookIds = shelf.books.map { it.book.id }.toSet()
                        val selectedInShelf = shelfBookIds.count { it in selectedBookIds }
                        val allInShelf = selectedInShelf == shelfBookIds.size && shelfBookIds.isNotEmpty()

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilledTonalButton(
                                onClick = {
                                    val next = if (allInShelf) {
                                        selectedBookIds - shelfBookIds
                                    } else {
                                        selectedBookIds + shelfBookIds
                                    }
                                    onUpdateSelection(next)
                                },
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("practice_toggle_entire_shelf")
                            ) {
                                Icon(
                                    imageVector = if (allInShelf) Icons.Rounded.DeleteSweep else Icons.Rounded.DoneAll,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (allInShelf) "Bỏ chọn cả tủ này" else "Chọn cả tủ này (${shelf.books.size} sách)",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 180.dp, max = 360.dp)
                            ) {
                                items(shelf.books, key = { it.book.id }) { bookStats ->
                                    val checked = bookStats.book.id in selectedBookIds
                                    Surface(
                                        onClick = {
                                            val next = if (checked) {
                                                selectedBookIds - bookStats.book.id
                                            } else {
                                                selectedBookIds + bookStats.book.id
                                            }
                                            onUpdateSelection(next)
                                        },
                                        shape = MaterialTheme.shapes.small,
                                        color = if (checked) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerLow
                                        },
                                        border = BorderStroke(
                                            width = if (checked) 1.5.dp else 1.dp,
                                            color = if (checked) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            }
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 56.dp)
                                            .testTag("practice_book_option_${bookStats.book.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = if (checked) {
                                                    Icons.Rounded.CheckBox
                                                } else {
                                                    Icons.Rounded.CheckBoxOutlineBlank
                                                },
                                                contentDescription = if (checked) "Đã chọn" else "Chưa chọn",
                                                tint = if (checked) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.outline
                                                },
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Text(
                                                text = bookStats.book.title,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.surfaceVariant
                                            ) {
                                                Text(
                                                    text = "${bookStats.totalWords} từ",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Uniform Bottom Action Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (activeShelf != null) {
                        OutlinedButton(
                            onClick = { activeShelfId = null },
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Quay lại", maxLines = 1)
                        }
                    }
                    Button(
                        onClick = onDismiss,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = 48.dp)
                            .testTag("scope_dialog_done_button")
                    ) {
                        Text("Xong (${selectedBookIds.size} sách)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun <T> UniformOptionGrid(
    items: List<T>,
    columns: Int,
    selectedItem: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit
) {
    val rows = remember(items, columns) { items.chunked(columns) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { item ->
                    val selected = item == selectedItem
                    Surface(
                        onClick = { onSelect(item) },
                        shape = MaterialTheme.shapes.small,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = 48.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = labelOf(item),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                repeat(columns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
