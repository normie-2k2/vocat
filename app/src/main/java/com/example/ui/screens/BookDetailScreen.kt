package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.BookWithStats
import com.example.data.local.ShelfWithBooks
import com.example.data.local.WordEntity
import com.example.data.local.WordFilterMode
import com.example.data.local.WordMastery
import com.example.ui.theme.CatIcons
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.bookAccentColor

// Explicit semantic paw colors preserved even in Monochrome theme
private val PawKnownGreenLight = Color(0xFF16A34A)
private val PawKnownGreenDark = Color(0xFF34D399)
private val PawUnknownRedLight = Color(0xFFDC2626)
private val PawUnknownRedDark = Color(0xFFF87171)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookDetailScreen(
    bookStats: BookWithStats,
    words: List<WordEntity>,
    allShelves: List<ShelfWithBooks>,
    onBack: () -> Unit,
    onAddWordToThisBook: (Long) -> Unit,
    onPracticeThisBook: (Long) -> Unit,
    onSpeak: (String) -> Unit,
    onTranslateExample: (String, (String) -> Unit) -> Unit = { _, cb -> cb("") },
    onCycleMastery: (WordEntity) -> Unit,
    onUpdateWord: (WordEntity) -> Unit,
    onMoveWord: (Long, Long) -> Unit,
    onDeleteWord: (WordEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val isDark = LocalIsDarkTheme.current
    val accent = bookAccentColor(bookStats.book.accentColorKey, isDark)
    val pawGreen = if (isDark) PawKnownGreenDark else PawKnownGreenLight
    val pawRed = if (isDark) PawUnknownRedDark else PawUnknownRedLight

    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf(WordFilterMode.ALL) }
    var editWordTarget by remember { mutableStateOf<WordEntity?>(null) }
    var moveWordTarget by remember { mutableStateOf<WordEntity?>(null) }

    val filteredWords = remember(words, searchQuery, filterMode) {
        words.filter { w ->
            val matchFilter = when (filterMode) {
                WordFilterMode.ALL -> true
                WordFilterMode.KNOWN_ONLY -> w.masteryStatus == WordMastery.KNOWN || w.isKnown
                WordFilterMode.UNKNOWN_ONLY -> w.masteryStatus != WordMastery.KNOWN && !w.isKnown
            }
            val q = searchQuery.trim()
            val matchSearch = q.isEmpty() ||
                w.english.contains(q, ignoreCase = true) ||
                w.vietnamese.contains(q, ignoreCase = true)
            matchFilter && matchSearch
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
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("book_detail_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Quay lại tủ từ vựng"
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        Text(
                            text = bookStats.shelfName,
                            style = MaterialTheme.typography.labelMedium,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = bookStats.book.title,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = accent.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "${bookStats.knownWords}/${bookStats.totalWords}",
                            style = MaterialTheme.typography.labelMedium,
                            color = accent,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Quick Actions: Add word & Practice this book
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = { onAddWordToThisBook(bookStats.book.id) },
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = 48.dp)
                            .testTag("book_detail_add_word")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Thêm từ", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = { onPracticeThisBook(bookStats.book.id) },
                        enabled = words.isNotEmpty(),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = 48.dp)
                            .testTag("book_detail_practice")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ôn sách này", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            // Search + Equal-Width Filter Bar
            if (words.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { Text("Tìm kiếm") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            WordFilterMode.entries.forEachIndexed { idx, mode ->
                                SegmentedButton(
                                    selected = filterMode == mode,
                                    onClick = { filterMode = mode },
                                    icon = {},
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = idx,
                                        count = WordFilterMode.entries.size
                                    ),
                                    modifier = Modifier.testTag("book_filter_${mode.name.lowercase()}")
                                ) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (filteredWords.isEmpty()) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val previewPainter = if (LocalInspectionMode.current) {
                                painterResource(R.drawable.img_empty_bookshelf_1798281102544)
                            } else null
                            AsyncImage(
                                model = R.drawable.img_empty_bookshelf_1798281102544,
                                contentDescription = "Sách chưa có từ vựng",
                                placeholder = previewPainter,
                                error = previewPainter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .widthIn(max = 220.dp)
                                    .aspectRatio(4f / 3f)
                                    .clip(MaterialTheme.shapes.medium)
                            )
                            Text(
                                text = if (words.isEmpty()) {
                                    "Sách này chưa có từ vựng nào"
                                } else {
                                    "Không tìm thấy từ phù hợp bộ lọc"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = if (words.isEmpty()) {
                                    "Bấm \"Thêm từ\" để bắt đầu xây dựng kho từ vựng cho sách này."
                                } else {
                                    "Thử đổi từ khóa tìm kiếm hoặc chọn bộ lọc \"Tất cả từ\"."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(filteredWords, key = { it.id }) { word ->
                    val dismissState = rememberSwipeToDismissBoxState(
                        confirmValueChange = { value ->
                            when (value) {
                                SwipeToDismissBoxValue.EndToStart -> {
                                    onDeleteWord(word)
                                    true
                                }
                                SwipeToDismissBoxValue.StartToEnd -> {
                                    editWordTarget = word
                                    false
                                }
                                SwipeToDismissBoxValue.Settled -> false
                            }
                        }
                    )

                    SwipeToDismissBox(
                        state = dismissState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(),
                        backgroundContent = {
                            val direction = dismissState.dismissDirection
                            val isDeleteSwipe = direction == SwipeToDismissBoxValue.EndToStart
                            val isEditSwipe = direction == SwipeToDismissBoxValue.StartToEnd
                            val bgColor = when {
                                isDeleteSwipe -> PawUnknownRedLight
                                isEditSwipe -> MaterialTheme.colorScheme.primary
                                else -> Color.Transparent
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(MaterialTheme.shapes.medium)
                                    .background(bgColor)
                                    .padding(horizontal = 20.dp),
                                contentAlignment = if (isDeleteSwipe) Alignment.CenterEnd else Alignment.CenterStart
                            ) {
                                if (isEditSwipe) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "Chỉnh sửa",
                                            tint = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Text(
                                            text = "Chỉnh sửa",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                } else if (isDeleteSwipe) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Xóa",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Xóa",
                                            tint = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    ) {
                        WordItemCard(
                            word = word,
                            isDark = isDark,
                            pawGreen = pawGreen,
                            pawRed = pawRed,
                            onSpeak = { onSpeak(word.english) },
                            onCycleMastery = { onCycleMastery(word) }
                        )
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    // Edit Word Dialog (triggered by swiping right)
    editWordTarget?.let { word ->
        var eng by remember(word.id) { mutableStateOf(word.english) }
        var vi by remember(word.id) { mutableStateOf(word.vietnamese) }
        var ipa by remember(word.id) { mutableStateOf(word.ipa) }
        var pos by remember(word.id) { mutableStateOf(word.partOfSpeech) }
        var ex by remember(word.id) { mutableStateOf(word.example) }
        var exVi by remember(word.id) { mutableStateOf(word.exampleTranslation) }
        var isTranslatingEx by remember(word.id) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { editWordTarget = null },
            title = { Text("Chỉnh sửa từ vựng") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = eng,
                        onValueChange = { eng = it },
                        label = { Text("Tiếng Anh") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = vi,
                        onValueChange = { vi = it },
                        label = { Text("Tiếng Việt") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = ipa,
                        onValueChange = { ipa = it },
                        label = { Text("Phiên âm (IPA)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = pos,
                        onValueChange = { pos = it },
                        label = { Text("Từ loại") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = ex,
                        onValueChange = { ex = it },
                        label = { Text("Câu ví dụ") },
                        trailingIcon = {
                            if (isTranslatingEx) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else if (ex.isNotBlank()) {
                                IconButton(
                                    onClick = {
                                        val src = ex.trim()
                                        isTranslatingEx = true
                                        onTranslateExample(src) { translated ->
                                            isTranslatingEx = false
                                            if (translated.isNotBlank()) exVi = translated
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Translate,
                                        contentDescription = "Dịch câu ví dụ",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = exVi,
                        onValueChange = { exVi = it },
                        label = { Text("Nghĩa dịch câu ví dụ") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = {
                            editWordTarget = null
                            moveWordTarget = word
                        },
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.DriveFileMove,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Chuyển sang sách khác")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (eng.isNotBlank() && vi.isNotBlank()) {
                            onUpdateWord(
                                word.copy(
                                    english = eng.trim(),
                                    vietnamese = vi.trim(),
                                    ipa = ipa.trim(),
                                    partOfSpeech = pos.trim(),
                                    example = ex.trim(),
                                    exampleTranslation = exVi.trim()
                                )
                            )
                            editWordTarget = null
                        }
                    },
                    enabled = eng.isNotBlank() && vi.isNotBlank()
                ) { Text("Lưu") }
            },
            dismissButton = {
                TextButton(onClick = { editWordTarget = null }) { Text("Hủy") }
            }
        )
    }

    // Move Word to Another Book Dialog
    moveWordTarget?.let { word ->
        val allBooks = remember(allShelves) { allShelves.flatMap { it.books } }
        AlertDialog(
            onDismissRequest = { moveWordTarget = null },
            title = { Text("Chuyển \"${word.english}\" sang sách") },
            text = {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.height(240.dp)
                ) {
                    items(allBooks, key = { it.book.id }) { targetBook ->
                        val isCurrent = targetBook.book.id == word.bookId
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = if (isCurrent) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .clickable(enabled = !isCurrent) {
                                    onMoveWord(word.id, targetBook.book.id)
                                    moveWordTarget = null
                                }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = targetBook.book.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "${targetBook.shelfName} • ${targetBook.totalWords} từ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { moveWordTarget = null }) { Text("Đóng") }
            }
        )
    }
}

@Composable
private fun WordItemCard(
    word: WordEntity,
    isDark: Boolean,
    pawGreen: Color,
    pawRed: Color,
    onSpeak: () -> Unit,
    onCycleMastery: () -> Unit
) {
    val mastery = word.masteryStatus
    val pawColor by animateColorAsState(
        targetValue = when (mastery) {
            WordMastery.KNOWN -> pawGreen
            WordMastery.UNKNOWN -> pawRed
            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.72f)
        },
        animationSpec = tween(200),
        label = "word_paw_color_${word.id}"
    )
    val pawIcon = if (mastery == WordMastery.NONE) CatIcons.PawOutlined else CatIcons.PawFilled
    val pawLabel = when (mastery) {
        WordMastery.KNOWN -> "Đã thuộc (xanh lục) - chạm để đổi"
        WordMastery.UNKNOWN -> "Chưa thuộc (đỏ) - chạm để đổi"
        else -> "Chưa đánh dấu - chạm để đổi màu"
    }
    val borderColor by animateColorAsState(
        targetValue = when (mastery) {
            WordMastery.KNOWN -> pawGreen.copy(alpha = 0.38f)
            WordMastery.UNKNOWN -> pawRed.copy(alpha = 0.38f)
            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)
        },
        animationSpec = tween(200),
        label = "word_border_color_${word.id}"
    )

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = if (isDark) 0.dp else 1.5.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 112.dp)
            .testTag("word_card_${word.id}")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Header Row: English + POS + Audio | Top-Right Cat Paw
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = word.english,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (word.partOfSpeech.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                ) {
                                    Text(
                                        text = word.partOfSpeech,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        if (word.ipa.isNotBlank()) {
                            Text(
                                text = word.ipa,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Audio button + Top-right 3-state Cat Paw
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onSpeak,
                            modifier = Modifier.testTag("word_speak_${word.id}")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Phát âm ${word.english}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onCycleMastery,
                            modifier = Modifier.testTag("word_paw_${word.id}")
                        ) {
                            Icon(
                                imageVector = pawIcon,
                                contentDescription = pawLabel,
                                tint = pawColor,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                // Visually separated Vietnamese meaning block
                HorizontalDivider(
                    thickness = 0.75.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                )

                Text(
                    text = word.vietnamese,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                )

                // Bilingual example sentence (2 crisp truncated lines: EN + VI)
                if (word.example.isNotBlank() || word.exampleTranslation.isNotBlank()) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (word.example.isNotBlank()) {
                            Text(
                                text = "\"${word.example}\"",
                                style = MaterialTheme.typography.bodySmall,
                                fontStyle = FontStyle.Italic,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (word.exampleTranslation.isNotBlank()) {
                            Text(
                                text = "↳ ${word.exampleTranslation}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}
