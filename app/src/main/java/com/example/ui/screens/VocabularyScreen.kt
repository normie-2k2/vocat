package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.BookEntity
import com.example.data.local.BookWithStats
import com.example.data.local.BookshelfEntity
import com.example.data.local.ShelfLayoutMode
import com.example.data.local.ShelfWithBooks
import com.example.ui.theme.BookAccentPalette
import com.example.ui.theme.HeroBlueEndDark
import com.example.ui.theme.HeroBlueEndLight
import com.example.ui.theme.HeroBlueStartDark
import com.example.ui.theme.HeroBlueStartLight
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.bookAccentColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VocabularyScreen(
    shelvesWithBooks: List<ShelfWithBooks>,
    layoutMode: ShelfLayoutMode,
    onToggleLayout: (ShelfLayoutMode) -> Unit,
    onToggleShelfExpanded: (Long, Boolean) -> Unit,
    onOpenBook: (Long) -> Unit,
    onCreateShelf: (String) -> Unit,
    onRenameShelf: (Long, String) -> Unit,
    onDeleteShelf: (Long) -> Unit,
    onCreateBook: (Long, String, String, String) -> Unit,
    onUpdateBook: (BookEntity) -> Unit,
    onMoveBook: (Long, Long) -> Unit,
    onDeleteBook: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    var showManageSheet by remember { mutableStateOf(false) }
    var showCreateShelfDialog by remember { mutableStateOf(false) }
    var showCreateBookDialog by remember { mutableStateOf(false) }
    var createBookDefaultShelfId by remember { mutableStateOf<Long?>(null) }
    var renameShelfTarget by remember { mutableStateOf<BookshelfEntity?>(null) }
    var editBookTarget by remember { mutableStateOf<BookEntity?>(null) }
    var moveBookTarget by remember { mutableStateOf<BookWithStats?>(null) }
    var deleteShelfTarget by remember { mutableStateOf<BookshelfEntity?>(null) }
    var deleteBookTarget by remember { mutableStateOf<BookWithStats?>(null) }

    val totalWords = remember(shelvesWithBooks) { shelvesWithBooks.sumOf { it.totalWords } }
    val knownWords = remember(shelvesWithBooks) { shelvesWithBooks.sumOf { it.knownWords } }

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
            // Top Header with Layout Switcher & Top-Right Setup Icon
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tủ từ vựng",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${shelvesWithBooks.size} tủ • $totalWords từ ($knownWords đã biết)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                val next = if (layoutMode == ShelfLayoutMode.GRID) {
                                    ShelfLayoutMode.LIST
                                } else {
                                    ShelfLayoutMode.GRID
                                }
                                onToggleLayout(next)
                            },
                            modifier = Modifier.testTag("toggle_shelf_layout_button")
                        ) {
                            Icon(
                                imageVector = if (layoutMode == ShelfLayoutMode.GRID) {
                                    Icons.AutoMirrored.Rounded.ViewList
                                } else {
                                    Icons.Rounded.GridView
                                },
                                contentDescription = "Đổi bố cục xem tủ sách",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { showManageSheet = true },
                            modifier = Modifier.testTag("manage_shelves_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Thiết lập thêm, tạo, di chuyển tủ và sách",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // High-Contrast Cobalt Library Summary Banner
            item(key = "vocab_hero_banner") {
                val masteryTarget = if (totalWords == 0) 0f else knownWords.toFloat() / totalWords
                val animatedMastery by animateFloatAsState(
                    targetValue = masteryTarget,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
                    label = "library_mastery"
                )
                val heroGradient = Brush.linearGradient(
                    colors = if (isDark) {
                        listOf(HeroBlueStartDark, HeroBlueEndDark)
                    } else {
                        listOf(HeroBlueStartLight, HeroBlueEndLight)
                    }
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .background(heroGradient)
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Tổng quan thư viện",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                                Text(
                                    text = "$totalWords từ vựng • ${shelvesWithBooks.size} tủ sách",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = "${(masteryTarget * 100).toInt()}% thuộc",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }
                        LinearProgressIndicator(
                            progress = { animatedMastery },
                            color = Color.White,
                            trackColor = Color.White.copy(alpha = 0.24f),
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                        )
                    }
                }
            }

            // Collapsible Bookshelves
            items(shelvesWithBooks, key = { it.shelf.id }) { shelfItem ->
                val chevronRotation by animateFloatAsState(
                    targetValue = if (shelfItem.shelf.isExpanded) 180f else 0f,
                    animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
                    label = "shelf_chevron_${shelfItem.shelf.id}"
                )
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Collapsible Shelf Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onToggleShelfExpanded(shelfItem.shelf.id, !shelfItem.shelf.isExpanded)
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("shelf_header_${shelfItem.shelf.id}"),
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
                                    text = shelfItem.shelf.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${shelfItem.books.size} sách • ${shelfItem.totalWords} từ",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    createBookDefaultShelfId = shelfItem.shelf.id
                                    showCreateBookDialog = true
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Thêm sách vào ${shelfItem.shelf.name}",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ExpandMore,
                                contentDescription = if (shelfItem.shelf.isExpanded) "Thu gọn tủ" else "Mở rộng tủ",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.rotate(chevronRotation)
                            )
                        }

                        // Collapsible Books Area
                        AnimatedVisibility(
                            visible = shelfItem.shelf.isExpanded,
                            enter = expandVertically(
                                spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            ) + fadeIn(tween(180)),
                            exit = shrinkVertically(
                                spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            ) + fadeOut(tween(130))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
                            ) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                    modifier = Modifier.padding(bottom = 12.dp)
                                )
                                if (shelfItem.books.isEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(MaterialTheme.shapes.small)
                                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Tủ chưa có sách nào",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        TextButton(
                                            onClick = {
                                                createBookDefaultShelfId = shelfItem.shelf.id
                                                showCreateBookDialog = true
                                            }
                                        ) {
                                            Text("Tạo sách")
                                        }
                                    }
                                } else {
                                    AnimatedContent(
                                        targetState = layoutMode,
                                        transitionSpec = {
                                            fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                                        },
                                        label = "shelf_layout_${shelfItem.shelf.id}"
                                    ) { currentLayout ->
                                        if (currentLayout == ShelfLayoutMode.GRID) {
                                            val chunked = shelfItem.books.chunked(2)
                                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                chunked.forEach { pair ->
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                    ) {
                                                        pair.forEach { bookStats ->
                                                            BookGridCard(
                                                                bookStats = bookStats,
                                                                isDark = isDark,
                                                                onClick = { onOpenBook(bookStats.book.id) },
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                        }
                                                        if (pair.size == 1) {
                                                            Spacer(modifier = Modifier.weight(1f))
                                                        }
                                                    }
                                                }
                                            }
                                        } else {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                shelfItem.books.forEach { bookStats ->
                                                    BookListRow(
                                                        bookStats = bookStats,
                                                        isDark = isDark,
                                                        onClick = { onOpenBook(bookStats.book.id) }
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

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    // Top-Right Management Bottom Sheet: Add, Create, Rename, Move, Delete Shelves & Books
    if (showManageSheet) {
        ModalBottomSheet(
            onDismissRequest = { showManageSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Thiết lập tủ & sách",
                    style = MaterialTheme.typography.titleLarge
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            showManageSheet = false
                            showCreateShelfDialog = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("create_shelf_action")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CreateNewFolder,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tạo tủ mới")
                    }
                    Button(
                        onClick = {
                            showManageSheet = false
                            createBookDefaultShelfId = shelvesWithBooks.firstOrNull()?.shelf?.id
                            showCreateBookDialog = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("create_book_action")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tạo sách mới")
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                ) {
                    shelvesWithBooks.forEach { shelfItem ->
                        item(key = "mgr_shelf_${shelfItem.shelf.id}") {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = shelfItem.shelf.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = {
                                        showManageSheet = false
                                        renameShelfTarget = shelfItem.shelf
                                    }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "Đổi tên tủ ${shelfItem.shelf.name}",
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    if (shelvesWithBooks.size > 1) {
                                        IconButton(onClick = {
                                            showManageSheet = false
                                            deleteShelfTarget = shelfItem.shelf
                                        }) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Xóa tủ ${shelfItem.shelf.name}",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        items(shelfItem.books, key = { "mgr_book_${it.book.id}" }) { bookStats ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val accent = bookAccentColor(bookStats.book.accentColorKey, isDark)
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(accent)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = bookStats.book.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${bookStats.totalWords} từ",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (shelvesWithBooks.size > 1) {
                                        IconButton(onClick = {
                                            showManageSheet = false
                                            moveBookTarget = bookStats
                                        }) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.DriveFileMove,
                                                contentDescription = "Di chuyển sách ${bookStats.book.title}",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    IconButton(onClick = {
                                        showManageSheet = false
                                        editBookTarget = bookStats.book
                                    }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "Sửa sách ${bookStats.book.title}",
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    IconButton(onClick = {
                                        showManageSheet = false
                                        deleteBookTarget = bookStats
                                    }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Xóa sách ${bookStats.book.title}",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(19.dp)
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

    // Create Shelf Dialog
    if (showCreateShelfDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateShelfDialog = false },
            title = { Text("Tạo tủ sách mới") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Tên tủ sách") },
                    placeholder = { Text("Ví dụ: IELTS, Giao tiếp, Công việc...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onCreateShelf(name)
                            showCreateShelfDialog = false
                        }
                    },
                    enabled = name.isNotBlank()
                ) { Text("Tạo") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateShelfDialog = false }) { Text("Hủy") }
            }
        )
    }

    // Rename Shelf Dialog
    renameShelfTarget?.let { shelf ->
        var name by remember(shelf.id) { mutableStateOf(shelf.name) }
        AlertDialog(
            onDismissRequest = { renameShelfTarget = null },
            title = { Text("Đổi tên tủ sách") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Tên mới") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onRenameShelf(shelf.id, name)
                            renameShelfTarget = null
                        }
                    },
                    enabled = name.isNotBlank()
                ) { Text("Lưu") }
            },
            dismissButton = {
                TextButton(onClick = { renameShelfTarget = null }) { Text("Hủy") }
            }
        )
    }

    // Create Book Dialog
    if (showCreateBookDialog) {
        val shelves = shelvesWithBooks.map { it.shelf }
        BookEditorDialog(
            dialogTitle = "Tạo sách mới",
            initialTitle = "",
            initialDescription = "",
            initialAccentKey = "cobalt",
            shelves = shelves,
            initialShelfId = createBookDefaultShelfId ?: shelves.firstOrNull()?.id ?: -1L,
            onDismiss = { showCreateBookDialog = false },
            onConfirm = { shelfId, title, desc, colorKey ->
                onCreateBook(shelfId, title, desc, colorKey)
                showCreateBookDialog = false
            }
        )
    }

    // Edit Book Dialog
    editBookTarget?.let { book ->
        val shelves = shelvesWithBooks.map { it.shelf }
        BookEditorDialog(
            dialogTitle = "Chỉnh sửa sách",
            initialTitle = book.title,
            initialDescription = book.description,
            initialAccentKey = book.accentColorKey,
            shelves = shelves,
            initialShelfId = book.shelfId,
            onDismiss = { editBookTarget = null },
            onConfirm = { shelfId, title, desc, colorKey ->
                onUpdateBook(
                    book.copy(
                        shelfId = shelfId,
                        title = title,
                        description = desc,
                        accentColorKey = colorKey
                    )
                )
                editBookTarget = null
            }
        )
    }

    // Move Book Dialog
    moveBookTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { moveBookTarget = null },
            title = { Text("Di chuyển \"${target.book.title}\"") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Chọn tủ sách đích:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    shelvesWithBooks.forEach { shelfItem ->
                        val isCurrent = shelfItem.shelf.id == target.book.shelfId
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
                                    onMoveBook(target.book.id, shelfItem.shelf.id)
                                    moveBookTarget = null
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(shelfItem.shelf.name, style = MaterialTheme.typography.bodyLarge)
                                if (isCurrent) {
                                    Text(
                                        text = "Hiện tại",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { moveBookTarget = null }) { Text("Đóng") }
            }
        )
    }

    // Delete Confirmations
    deleteShelfTarget?.let { shelf ->
        AlertDialog(
            onDismissRequest = { deleteShelfTarget = null },
            title = { Text("Xóa tủ \"${shelf.name}\"?") },
            text = { Text("Tất cả sách và từ vựng bên trong tủ này sẽ bị xóa vĩnh viễn.") },
            confirmButton = {
                Button(onClick = {
                    onDeleteShelf(shelf.id)
                    deleteShelfTarget = null
                }) { Text("Xóa") }
            },
            dismissButton = {
                TextButton(onClick = { deleteShelfTarget = null }) { Text("Hủy") }
            }
        )
    }

    deleteBookTarget?.let { bookStats ->
        AlertDialog(
            onDismissRequest = { deleteBookTarget = null },
            title = { Text("Xóa sách \"${bookStats.book.title}\"?") },
            text = { Text("Sách hiện có ${bookStats.totalWords} từ vựng. Hành động này không thể hoàn tác.") },
            confirmButton = {
                Button(onClick = {
                    onDeleteBook(bookStats.book.id)
                    deleteBookTarget = null
                }) { Text("Xóa") }
            },
            dismissButton = {
                TextButton(onClick = { deleteBookTarget = null }) { Text("Hủy") }
            }
        )
    }
}

@Composable
private fun BookGridCard(
    bookStats: BookWithStats,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = bookAccentColor(bookStats.book.accentColorKey, isDark)
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.testTag("book_card_${bookStats.book.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = "${bookStats.totalWords} từ",
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = bookStats.book.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LinearProgressIndicator(
                    progress = { bookStats.masteryFraction },
                    color = accent,
                    trackColor = accent.copy(alpha = 0.16f),
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                )
                Text(
                    text = "${bookStats.knownWords}/${bookStats.totalWords} đã thuộc",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun BookListRow(
    bookStats: BookWithStats,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val accent = bookAccentColor(bookStats.book.accentColorKey, isDark)
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("book_row_${bookStats.book.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(36.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = bookStats.book.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (bookStats.book.description.isNotBlank()) {
                    Text(
                        text = bookStats.book.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${bookStats.totalWords} từ",
                    style = MaterialTheme.typography.labelLarge,
                    color = accent
                )
                Text(
                    text = "${bookStats.knownWords} đã biết",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BookEditorDialog(
    dialogTitle: String,
    initialTitle: String,
    initialDescription: String,
    initialAccentKey: String,
    shelves: List<BookshelfEntity>,
    initialShelfId: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long, String, String, String) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    var title by remember { mutableStateOf(initialTitle) }
    var description by remember { mutableStateOf(initialDescription) }
    var accentKey by remember { mutableStateOf(initialAccentKey) }
    var selectedShelfId by remember { mutableStateOf(initialShelfId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(dialogTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Tên sách *") },
                    placeholder = { Text("Ví dụ: 500 từ IELTS Writing") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Mô tả ngắn") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (shelves.isNotEmpty()) {
                    Text(
                        text = "Thuộc tủ sách",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        shelves.forEach { shelf ->
                            val selected = shelf.id == selectedShelfId
                            Surface(
                                shape = CircleShape,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable { selectedShelfId = shelf.id }
                            ) {
                                Text(
                                    text = shelf.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "Màu bìa sách",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BookAccentPalette.forEach { option ->
                        val color = if (isDark) option.colorDark else option.colorLight
                        val isSelected = accentKey == option.key
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (isSelected) 2.5.dp else 0.dp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    shape = CircleShape
                                )
                                .clickable { accentKey = option.key },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = option.label,
                                    tint = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank() && selectedShelfId > 0) {
                        onConfirm(selectedShelfId, title, description, accentKey)
                    }
                },
                enabled = title.isNotBlank()
            ) { Text("Lưu") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Hủy") }
        }
    )
}
