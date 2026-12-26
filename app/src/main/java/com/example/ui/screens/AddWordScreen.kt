package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.BookWithStats
import com.example.data.local.ShelfWithBooks
import com.example.data.local.WordEntity
import com.example.ui.WordSuggestionUiState
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.bookAccentColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddWordScreen(
    shelvesWithBooks: List<ShelfWithBooks>,
    selectedBookId: Long,
    recentWords: List<WordEntity>,
    suggestionState: WordSuggestionUiState,
    onSelectBook: (Long) -> Unit,
    onRequestSuggestion: (String, Boolean) -> Unit,
    onClearSuggestion: () -> Unit,
    onSpeak: (String) -> Unit,
    onAddWord: (Long, String, String, String, String, String) -> Unit,
    onDeleteWord: (WordEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    var english by rememberSaveable { mutableStateOf("") }
    var vietnamese by rememberSaveable { mutableStateOf("") }
    var ipa by rememberSaveable { mutableStateOf("") }
    var partOfSpeech by rememberSaveable { mutableStateOf("") }
    var example by rememberSaveable { mutableStateOf("") }
    var meaningOptions by remember { mutableStateOf<List<String>>(emptyList()) }
    var editingOptionIndex by remember { mutableStateOf<Int?>(null) }
    var editingOptionDraft by remember { mutableStateOf("") }
    var isAddingCustomOption by remember { mutableStateOf(false) }
    var newCustomOptionDraft by remember { mutableStateOf("") }
    var lastAutoVietnamese by remember { mutableStateOf("") }
    var lastAutoIpa by remember { mutableStateOf("") }
    var lastAutoPos by remember { mutableStateOf("") }
    var lastAutoExample by remember { mutableStateOf("") }
    var showBookPickerSheet by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val allBooks = remember(shelvesWithBooks) { shelvesWithBooks.flatMap { it.books } }
    val selectedBook: BookWithStats? = remember(allBooks, selectedBookId) {
        allBooks.find { it.book.id == selectedBookId } ?: allBooks.firstOrNull()
    }

    fun parseMeanings(raw: String): List<String> =
        raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }

    fun toggleMeaningOption(option: String) {
        val trimmed = option.trim()
        if (trimmed.isEmpty()) return
        val current = parseMeanings(vietnamese).toMutableList()
        val existingIdx = current.indexOfFirst { it.equals(trimmed, ignoreCase = true) }
        if (existingIdx >= 0) {
            current.removeAt(existingIdx)
        } else {
            current.add(trimmed)
        }
        vietnamese = current.joinToString(", ")
        lastAutoVietnamese = ""
        validationError = null
    }

    fun updateMeaningOption(index: Int, updatedText: String) {
        val cleaned = updatedText.trim()
        if (index !in meaningOptions.indices) return
        val oldText = meaningOptions[index]
        if (cleaned.isEmpty()) {
            meaningOptions = meaningOptions.toMutableList().also { it.removeAt(index) }
        } else {
            meaningOptions = meaningOptions.toMutableList().also { it[index] = cleaned }
            val current = parseMeanings(vietnamese).toMutableList()
            val selectedIdx = current.indexOfFirst { it.equals(oldText, ignoreCase = true) }
            if (selectedIdx >= 0) {
                current[selectedIdx] = cleaned
                vietnamese = current.joinToString(", ")
                lastAutoVietnamese = ""
            }
        }
        editingOptionIndex = null
        editingOptionDraft = ""
    }

    fun resetForm() {
        english = ""
        vietnamese = ""
        ipa = ""
        partOfSpeech = ""
        example = ""
        meaningOptions = emptyList()
        editingOptionIndex = null
        editingOptionDraft = ""
        isAddingCustomOption = false
        newCustomOptionDraft = ""
        lastAutoVietnamese = ""
        lastAutoIpa = ""
        lastAutoPos = ""
        lastAutoExample = ""
        validationError = null
        onClearSuggestion()
    }

    // Auto-complete Vietnamese meaning, editable meaning options, IPA, POS, and example silently
    LaunchedEffect(suggestionState) {
        if (suggestionState is WordSuggestionUiState.Ready) {
            val res = suggestionState.result
            if (res.english.equals(english.trim(), ignoreCase = true)) {
                meaningOptions = res.meanings
                editingOptionIndex = null
                editingOptionDraft = ""
                val primaryMeaning = res.meanings.firstOrNull().orEmpty()
                if (primaryMeaning.isNotBlank() &&
                    (vietnamese.isBlank() || vietnamese == lastAutoVietnamese)
                ) {
                    vietnamese = primaryMeaning
                    lastAutoVietnamese = primaryMeaning
                }
                if (res.ipa.isNotBlank() && (ipa.isBlank() || ipa == lastAutoIpa)) {
                    ipa = res.ipa
                    lastAutoIpa = res.ipa
                }
                if (res.partOfSpeech.isNotBlank() &&
                    (partOfSpeech.isBlank() || partOfSpeech == lastAutoPos)
                ) {
                    partOfSpeech = res.partOfSpeech
                    lastAutoPos = res.partOfSpeech
                }
                if (res.example.isNotBlank() && (example.isBlank() || example == lastAutoExample)) {
                    example = res.example
                    lastAutoExample = res.example
                }
            }
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header + Top Book-in-Shelf Selector
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Thêm từ vựng mới",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Surface(
                        onClick = { showBookPickerSheet = true },
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = if (isDark) 0.dp else 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_book_selector")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val accent = bookAccentColor(
                                selectedBook?.book?.accentColorKey ?: "cobalt",
                                isDark
                            )
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                    contentDescription = "Sách đang chọn",
                                    tint = accent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedBook?.shelfName ?: "Chọn tủ sách",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = selectedBook?.book?.title ?: "Chưa có sách",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (selectedBook != null) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = "${selectedBook.totalWords} từ",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Icon(
                                imageVector = Icons.Rounded.ExpandMore,
                                contentDescription = "Đổi sách",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Main Vocabulary Input Card
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // English Word Input + Listen button
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = english,
                                onValueChange = { value ->
                                    english = value
                                    validationError = null
                                    if (value.trim().length >= 2) {
                                        onRequestSuggestion(value, true)
                                    } else {
                                        if (vietnamese == lastAutoVietnamese) vietnamese = ""
                                        if (ipa == lastAutoIpa) ipa = ""
                                        if (partOfSpeech == lastAutoPos) partOfSpeech = ""
                                        if (example == lastAutoExample) example = ""
                                        meaningOptions = emptyList()
                                        editingOptionIndex = null
                                        editingOptionDraft = ""
                                        isAddingCustomOption = false
                                        newCustomOptionDraft = ""
                                        lastAutoVietnamese = ""
                                        lastAutoIpa = ""
                                        lastAutoPos = ""
                                        lastAutoExample = ""
                                        onClearSuggestion()
                                    }
                                },
                                label = { Text("Từ vựng tiếng Anh *") },
                                placeholder = { Text("Nhập từ hoặc cụm từ tiếng Anh...") },
                                singleLine = true,
                                trailingIcon = {
                                    if (english.isNotEmpty()) {
                                        IconButton(onClick = { resetForm() }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Clear,
                                                contentDescription = "Xóa từ tiếng Anh"
                                            )
                                        }
                                    }
                                },
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("english_word_input")
                            )
                            FilledTonalIconButton(
                                onClick = {
                                    if (english.isNotBlank()) onSpeak(english)
                                },
                                enabled = english.isNotBlank(),
                                modifier = Modifier.testTag("preview_pronunciation_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = "Nghe phát âm tiếng Anh"
                                )
                            }
                        }

                        // Vietnamese Meaning Input
                        OutlinedTextField(
                            value = vietnamese,
                            onValueChange = {
                                vietnamese = it
                                lastAutoVietnamese = ""
                                validationError = null
                            },
                            label = { Text("Nghĩa tiếng Việt *") },
                            placeholder = { Text("Nhập nghĩa hoặc chọn các tùy chọn bên dưới") },
                            minLines = 1,
                            maxLines = 3,
                            trailingIcon = {
                                if (vietnamese.isNotEmpty()) {
                                    IconButton(
                                        onClick = {
                                            vietnamese = ""
                                            lastAutoVietnamese = ""
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Clear,
                                            contentDescription = "Xóa nghĩa tiếng Việt"
                                        )
                                    }
                                }
                            },
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("vietnamese_meaning_input")
                        )

                        // Editable Meaning Options directly underneath Vietnamese Meaning Input
                        val showMeaningOptionsSection =
                            suggestionState is WordSuggestionUiState.Loading ||
                                meaningOptions.isNotEmpty() ||
                                isAddingCustomOption ||
                                english.trim().length >= 2

                        AnimatedVisibility(
                            visible = showMeaningOptionsSection,
                            enter = fadeIn(spring(stiffness = Spring.StiffnessMedium)) +
                                expandVertically(
                                    spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                ),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            val activeMeanings = remember(vietnamese) { parseMeanings(vietnamese) }
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Tùy chọn nghĩa",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (suggestionState is WordSuggestionUiState.Loading) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(14.dp),
                                                strokeWidth = 2.dp
                                            )
                                        }
                                    }
                                    TextButton(
                                        onClick = {
                                            isAddingCustomOption = true
                                            editingOptionIndex = null
                                        },
                                        modifier = Modifier.testTag("add_custom_meaning_option_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Thêm tùy chọn")
                                    }
                                }

                                meaningOptions.forEachIndexed { index, option ->
                                    val isSelected = activeMeanings.any {
                                        it.equals(option, ignoreCase = true)
                                    }
                                    val isEditing = editingOptionIndex == index

                                    if (isEditing) {
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                OutlinedTextField(
                                                    value = editingOptionDraft,
                                                    onValueChange = { editingOptionDraft = it },
                                                    singleLine = true,
                                                    placeholder = { Text("Chỉnh sửa nghĩa...") },
                                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                                    keyboardActions = KeyboardActions(
                                                        onDone = { updateMeaningOption(index, editingOptionDraft) }
                                                    ),
                                                    shape = MaterialTheme.shapes.small,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("edit_meaning_option_input_$index")
                                                )
                                                IconButton(
                                                    onClick = { updateMeaningOption(index, editingOptionDraft) },
                                                    modifier = Modifier.testTag("save_meaning_option_button_$index")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = "Lưu tùy chọn nghĩa",
                                                        tint = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        editingOptionIndex = null
                                                        editingOptionDraft = ""
                                                    },
                                                    modifier = Modifier.testTag("cancel_edit_meaning_option_button_$index")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Close,
                                                        contentDescription = "Hủy chỉnh sửa",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainerLow
                                            },
                                            border = BorderStroke(
                                                width = 1.dp,
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                                                } else {
                                                    MaterialTheme.colorScheme.outlineVariant
                                                }
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .clip(MaterialTheme.shapes.small)
                                                .clickable { toggleMeaningOption(option) }
                                                .testTag("meaning_option_item_$index")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 12.dp, end = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = if (isSelected) {
                                                        Icons.Rounded.CheckCircle
                                                    } else {
                                                        Icons.Rounded.RadioButtonUnchecked
                                                    },
                                                    contentDescription = if (isSelected) "Đã chọn" else "Chưa chọn",
                                                    tint = if (isSelected) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Text(
                                                    text = option,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                    color = if (isSelected) {
                                                        MaterialTheme.colorScheme.onPrimaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                )
                                                IconButton(
                                                    onClick = {
                                                        isAddingCustomOption = false
                                                        editingOptionIndex = index
                                                        editingOptionDraft = option
                                                    },
                                                    modifier = Modifier.testTag("edit_meaning_option_button_$index")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Edit,
                                                        contentDescription = "Chỉnh sửa nghĩa $option",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (isAddingCustomOption) {
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            OutlinedTextField(
                                                value = newCustomOptionDraft,
                                                onValueChange = { newCustomOptionDraft = it },
                                                singleLine = true,
                                                placeholder = { Text("Nhập tùy chọn nghĩa mới...") },
                                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                                keyboardActions = KeyboardActions(
                                                    onDone = {
                                                        val added = newCustomOptionDraft.trim()
                                                        if (added.isNotEmpty()) {
                                                            if (meaningOptions.none { it.equals(added, ignoreCase = true) }) {
                                                                meaningOptions = meaningOptions + added
                                                            }
                                                            toggleMeaningOption(added)
                                                        }
                                                        newCustomOptionDraft = ""
                                                        isAddingCustomOption = false
                                                    }
                                                ),
                                                shape = MaterialTheme.shapes.small,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("new_meaning_option_input")
                                            )
                                            IconButton(
                                                onClick = {
                                                    val added = newCustomOptionDraft.trim()
                                                    if (added.isNotEmpty()) {
                                                        if (meaningOptions.none { it.equals(added, ignoreCase = true) }) {
                                                            meaningOptions = meaningOptions + added
                                                        }
                                                        toggleMeaningOption(added)
                                                    }
                                                    newCustomOptionDraft = ""
                                                    isAddingCustomOption = false
                                                },
                                                modifier = Modifier.testTag("confirm_new_meaning_option_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = "Thêm tùy chọn nghĩa",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    newCustomOptionDraft = ""
                                                    isAddingCustomOption = false
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Đóng",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // IPA + Part of Speech Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = ipa,
                                onValueChange = { ipa = it },
                                label = { Text("Phiên âm (IPA)") },
                                placeholder = { Text("/rɪˈzɪl.jənt/") },
                                singleLine = true,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .weight(1.4f)
                                    .testTag("ipa_input")
                            )
                            OutlinedTextField(
                                value = partOfSpeech,
                                onValueChange = { partOfSpeech = it },
                                label = { Text("Từ loại") },
                                placeholder = { Text("n / v / adj") },
                                singleLine = true,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .weight(0.9f)
                                    .testTag("pos_input")
                            )
                        }

                        // Example Sentence
                        OutlinedTextField(
                            value = example,
                            onValueChange = { example = it },
                            label = { Text("Câu ví dụ (tùy chọn)") },
                            placeholder = { Text("Nhập một câu ngữ cảnh để nhớ lâu hơn...") },
                            minLines = 2,
                            maxLines = 3,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = {
                                if (english.isNotBlank() && vietnamese.isNotBlank() && selectedBook != null) {
                                    onAddWord(
                                        selectedBook.book.id,
                                        english,
                                        vietnamese,
                                        ipa,
                                        partOfSpeech,
                                        example
                                    )
                                    resetForm()
                                }
                            }),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("example_input")
                        )

                        if (validationError != null) {
                            Text(
                                text = validationError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        // Action Row: Reset + Save Word
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (english.isNotBlank() || vietnamese.isNotBlank() || ipa.isNotBlank() || example.isNotBlank()) {
                                TextButton(
                                    onClick = { resetForm() },
                                    modifier = Modifier.testTag("clear_word_form_button")
                                ) {
                                    Text("Xóa trắng")
                                }
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            Button(
                                onClick = {
                                    when {
                                        selectedBook == null -> validationError = "Vui lòng chọn sách lưu trữ"
                                        english.isBlank() -> validationError = "Vui lòng nhập từ tiếng Anh"
                                        vietnamese.isBlank() -> validationError = "Vui lòng nhập nghĩa tiếng Việt"
                                        else -> {
                                            onAddWord(
                                                selectedBook.book.id,
                                                english,
                                                vietnamese,
                                                ipa,
                                                partOfSpeech,
                                                example
                                            )
                                            resetForm()
                                        }
                                    }
                                },
                                shape = MaterialTheme.shapes.small,
                                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                                modifier = Modifier.testTag("save_word_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Lưu từ vựng")
                            }
                        }
                    }
                }
            }

            // Recent Words Added Section
            if (recentWords.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Từ vừa thêm gần đây",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${recentWords.size} từ",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                items(recentWords.take(8), key = { it.id }) { word ->
                    val bookTitle = remember(allBooks, word.bookId) {
                        allBooks.find { it.book.id == word.bookId }?.book?.title ?: "Sách"
                    }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = if (isDark) 0.dp else 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { onSpeak(word.english) }
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = "Nghe ${word.english}",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = word.english,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (word.ipa.isNotBlank()) {
                                        Text(
                                            text = word.ipa,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Text(
                                    text = word.vietnamese,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = bookTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                                )
                            }
                            IconButton(
                                onClick = { onDeleteWord(word) }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Xóa ${word.english}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showBookPickerSheet) {
        ModalBottomSheet(
            onDismissRequest = { showBookPickerSheet = false },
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
                    text = "Chọn sách để lưu từ",
                    style = MaterialTheme.typography.titleLarge
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    shelvesWithBooks.forEach { shelfItem ->
                        item(key = "shelf_hdr_${shelfItem.shelf.id}") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FolderOpen,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = shelfItem.shelf.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        if (shelfItem.books.isEmpty()) {
                            item(key = "shelf_empty_${shelfItem.shelf.id}") {
                                Text(
                                    text = "Chưa có sách trong tủ này",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 26.dp, bottom = 4.dp)
                                )
                            }
                        } else {
                            items(shelfItem.books, key = { "pick_book_${it.book.id}" }) { b ->
                                val isSelected = b.book.id == selectedBook?.book?.id
                                val accent = bookAccentColor(b.book.accentColorKey, isDark)
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.small)
                                        .clickable {
                                            onSelectBook(b.book.id)
                                            showBookPickerSheet = false
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(accent)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = b.book.title,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                            )
                                            Text(
                                                text = "${b.totalWords} từ • ${b.knownWords} đã biết",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Đang chọn",
                                                tint = MaterialTheme.colorScheme.primary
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
