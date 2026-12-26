package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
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
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.SuccessGreenDark
import com.example.ui.theme.SuccessGreenLight
import com.example.ui.theme.bookAccentColor

@Composable
fun BookDetailScreen(
    bookStats: BookWithStats,
    words: List<WordEntity>,
    allShelves: List<ShelfWithBooks>,
    onBack: () -> Unit,
    onAddWordToThisBook: (Long) -> Unit,
    onPracticeThisBook: (Long) -> Unit,
    onSpeak: (String) -> Unit,
    onToggleKnown: (WordEntity, Boolean) -> Unit,
    onUpdateWord: (WordEntity) -> Unit,
    onMoveWord: (Long, Long) -> Unit,
    onDeleteWord: (WordEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val isDark = LocalIsDarkTheme.current
    val accent = bookAccentColor(bookStats.book.accentColorKey, isDark)
    val knownGreen = if (isDark) SuccessGreenDark else SuccessGreenLight

    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf(WordFilterMode.ALL) }
    var editWordTarget by remember { mutableStateOf<WordEntity?>(null) }
    var moveWordTarget by remember { mutableStateOf<WordEntity?>(null) }

    val filteredWords = remember(words, searchQuery, filterMode) {
        words.filter { w ->
            val matchFilter = when (filterMode) {
                WordFilterMode.ALL -> true
                WordFilterMode.KNOWN_ONLY -> w.isKnown
                WordFilterMode.UNKNOWN_ONLY -> !w.isKnown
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = bookStats.shelfName,
                            style = MaterialTheme.typography.labelMedium,
                            color = accent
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
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = { onAddWordToThisBook(bookStats.book.id) },
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("book_detail_add_word")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Thêm từ")
                    }
                    Button(
                        onClick = { onPracticeThisBook(bookStats.book.id) },
                        enabled = words.isNotEmpty(),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("book_detail_practice")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ôn sách này")
                    }
                }
            }

            // Search + Filter chips
            if (words.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Tìm từ tiếng Anh hoặc nghĩa tiếng Việt...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WordFilterMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = filterMode == mode,
                                    onClick = { filterMode = mode },
                                    label = { Text(mode.label) }
                                )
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
                    var menuExpanded by remember { mutableStateOf(false) }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = if (isDark) 0.dp else 1.5.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { onToggleKnown(word, !word.isKnown) }) {
                                    Icon(
                                        imageVector = if (word.isKnown) {
                                            Icons.Rounded.CheckCircle
                                        } else {
                                            Icons.Rounded.RadioButtonUnchecked
                                        },
                                        contentDescription = if (word.isKnown) "Đã biết" else "Chưa biết",
                                        tint = if (word.isKnown) knownGreen else MaterialTheme.colorScheme.outline
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = word.english,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        if (word.partOfSpeech.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant
                                            ) {
                                                Text(
                                                    text = word.partOfSpeech,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (word.ipa.isNotBlank()) {
                                        Text(
                                            text = word.ipa,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                IconButton(onClick = { onSpeak(word.english) }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = "Phát âm ${word.english}",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Box {
                                    IconButton(onClick = { menuExpanded = true }) {
                                        Icon(
                                            imageVector = Icons.Rounded.MoreVert,
                                            contentDescription = "Tùy chọn cho ${word.english}"
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = menuExpanded,
                                        onDismissRequest = { menuExpanded = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Chỉnh sửa từ") },
                                            leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                                            onClick = {
                                                menuExpanded = false
                                                editWordTarget = word
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Chuyển sang sách khác") },
                                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.DriveFileMove, null) },
                                            onClick = {
                                                menuExpanded = false
                                                moveWordTarget = word
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Xóa từ") },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Rounded.DeleteOutline,
                                                    null,
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            },
                                            onClick = {
                                                menuExpanded = false
                                                onDeleteWord(word)
                                            }
                                        )
                                    }
                                }
                            }

                            Text(
                                text = word.vietnamese,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(start = 12.dp)
                            )
                            if (word.example.isNotBlank()) {
                                Text(
                                    text = "\"${word.example}\"",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 12.dp)
                                )
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    // Edit Word Dialog
    editWordTarget?.let { word ->
        var eng by remember(word.id) { mutableStateOf(word.english) }
        var vi by remember(word.id) { mutableStateOf(word.vietnamese) }
        var ipa by remember(word.id) { mutableStateOf(word.ipa) }
        var pos by remember(word.id) { mutableStateOf(word.partOfSpeech) }
        var ex by remember(word.id) { mutableStateOf(word.example) }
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
                        modifier = Modifier.fillMaxWidth()
                    )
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
                                    example = ex.trim()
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
