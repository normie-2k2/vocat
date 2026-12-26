package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                        .size(40.dp)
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
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = draft.config.practiceType.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = progressLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDiscard,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .weight(0.85f)
                        .testTag("discard_practice_draft_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Hủy")
                }
                Button(
                    onClick = onResume,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .weight(1.35f)
                        .testTag("resume_practice_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Làm tiếp")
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
            .testTag("practice_card_${type.key}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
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
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = type.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = type.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    // Shelf-first picker: show bookshelves first, expand only when tapped
    var expandedShelfIds by remember {
        mutableStateOf(
            if (initialSelectedBookIds.isNullOrEmpty()) {
                emptySet()
            } else {
                shelvesWithBooks
                    .filter { shelf -> shelf.books.any { it.book.id in initialSelectedBookIds } }
                    .map { it.shelf.id }
                    .toSet()
            }
        )
    }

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
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = if (selectedBookIds.isEmpty()) {
                        "Chưa chọn sách nào"
                    } else {
                        "${finalCandidateWords.size} từ được chọn (${selectedBookIds.size} sách)"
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
                    text = { Text("Mục tiêu") },
                    modifier = Modifier.testTag("config_tab_goal")
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text("Xem") },
                    modifier = Modifier.testTag("config_tab_view")
                )
                Tab(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    text = { Text("Giọng nói") },
                    modifier = Modifier.testTag("config_tab_voice")
                )
            }

            // Tab Body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(400.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (activeTab) {
                    0 -> {
                        // Shelf-First Scope Picker Header + Select All / Clear Selected
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Phạm vi sách",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(
                                    onClick = {
                                        selectedBookIds = allBookIds
                                    },
                                    enabled = selectedBookIds.size < allBookIds.size,
                                    modifier = Modifier.testTag("practice_select_all_books")
                                ) {
                                    Text("Chọn hết")
                                }
                                TextButton(
                                    onClick = {
                                        selectedBookIds = emptySet()
                                        selectedWordIds = emptySet()
                                    },
                                    enabled = selectedBookIds.isNotEmpty(),
                                    modifier = Modifier.testTag("practice_clear_selected_books")
                                ) {
                                    Text("Xóa đã chọn")
                                }
                            }
                        }

                        // Bookshelves First — Tap a shelf to reveal its books
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            shelvesWithBooks.forEach { shelfItem ->
                                if (shelfItem.books.isNotEmpty()) {
                                    val isExpanded = shelfItem.shelf.id in expandedShelfIds
                                    val shelfBookIds = shelfItem.books.map { it.book.id }.toSet()
                                    val selectedInShelf = shelfBookIds.count { it in selectedBookIds }
                                    val chevronRot by animateFloatAsState(
                                        targetValue = if (isExpanded) 180f else 0f,
                                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                                        label = "practice_shelf_chevron_${shelfItem.shelf.id}"
                                    )

                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selectedInShelf > 0) {
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            }
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        expandedShelfIds = if (isExpanded) {
                                                            expandedShelfIds - shelfItem.shelf.id
                                                        } else {
                                                            expandedShelfIds + shelfItem.shelf.id
                                                        }
                                                    }
                                                    .padding(horizontal = 12.dp, vertical = 12.dp)
                                                    .testTag("practice_shelf_row_${shelfItem.shelf.id}"),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.LibraryBooks,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = shelfItem.shelf.name,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = if (selectedInShelf > 0) {
                                                            "Đã chọn $selectedInShelf/${shelfItem.books.size} sách"
                                                        } else {
                                                            "${shelfItem.books.size} sách • ${shelfItem.totalWords} từ"
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (selectedInShelf > 0) {
                                                            MaterialTheme.colorScheme.primary
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        }
                                                    )
                                                }
                                                Icon(
                                                    imageVector = Icons.Rounded.ExpandMore,
                                                    contentDescription = if (isExpanded) "Thu gọn tủ" else "Mở tủ sách",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.rotate(chevronRot)
                                                )
                                            }

                                            AnimatedVisibility(
                                                visible = isExpanded,
                                                enter = expandVertically() + fadeIn(),
                                                exit = shrinkVertically() + fadeOut()
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.End
                                                    ) {
                                                        val allInShelf = selectedInShelf == shelfBookIds.size
                                                        TextButton(
                                                            onClick = {
                                                                selectedBookIds = if (allInShelf) {
                                                                    selectedBookIds - shelfBookIds
                                                                } else {
                                                                    selectedBookIds + shelfBookIds
                                                                }
                                                            }
                                                        ) {
                                                            Text(if (allInShelf) "Bỏ chọn tủ này" else "Chọn cả tủ này")
                                                        }
                                                    }
                                                    FlowRow(
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        shelfItem.books.forEach { b ->
                                                            val checked = b.book.id in selectedBookIds
                                                            FilterChip(
                                                                selected = checked,
                                                                onClick = {
                                                                    selectedBookIds = if (checked) {
                                                                        selectedBookIds - b.book.id
                                                                    } else {
                                                                        selectedBookIds + b.book.id
                                                                    }
                                                                },
                                                                label = { Text("${b.book.title} (${b.totalWords})") }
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

                        // Optional Pick Specific Words inside selected books
                        if (wordsInSelectedBooks.isNotEmpty()) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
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
                                                    "Mặc định kiểm tra toàn bộ từ trong sách đã chọn"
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
                                                        .clip(MaterialTheme.shapes.extraSmall)
                                                        .clickable {
                                                            selectedWordIds = if (picked) {
                                                                selectedWordIds - w.id
                                                            } else {
                                                                selectedWordIds + w.id
                                                            }
                                                        }
                                                        .padding(vertical = 4.dp),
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

                        // Mục tiêu kiểm tra (EN -> VI or VI -> EN)
                        if (practiceType == PracticeType.FLASHCARD || practiceType == PracticeType.MULTIPLE_CHOICE) {
                            Text(
                                text = "Mục tiêu kiểm tra",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                TestTarget.entries.forEach { target ->
                                    FilterChip(
                                        selected = testTarget == target,
                                        onClick = { testTarget = target },
                                        label = { Text(target.label) }
                                    )
                                }
                            }
                        }

                        // Lọc từ đã biết / chưa biết
                        Text(
                            text = "Lọc trạng thái ghi nhớ",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            WordFilterMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = filterMode == mode,
                                    onClick = { filterMode = mode },
                                    label = { Text(mode.label) }
                                )
                            }
                        }

                        // Kiểu sắp xếp
                        Text(
                            text = "Kiểu sắp xếp",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            WordSortOrder.entries.forEach { order ->
                                FilterChip(
                                    selected = sortOrder == order,
                                    onClick = { sortOrder = order },
                                    label = { Text(order.label) }
                                )
                            }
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
                        Text(
                            text = "Giọng đọc tiếng Anh",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TtsAccent.entries.forEach { accent ->
                                FilterChip(
                                    selected = ttsAccent == accent,
                                    onClick = { ttsAccent = accent },
                                    label = { Text(accent.displayName) }
                                )
                            }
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
                            modifier = Modifier.fillMaxWidth()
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
                            "Hãy mở tủ sách phía trên và chọn ít nhất 1 sách để bắt đầu."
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
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("start_practice_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Bắt đầu (${finalCandidateWords.size} từ)")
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
