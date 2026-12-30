package com.example.ui.screens

import com.example.ui.components.mascotPerchable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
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
import com.example.ui.theme.softPressScale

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
    onTranslateExample: (String, (String) -> Unit) -> Unit,
    onAddWord: (Long, String, String, String, String, String, String) -> Unit,
    onReplaceWord: (WordEntity, Long, String, String, String, String, String, String) -> Unit,
    onDeleteWord: (WordEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val focusManager = LocalFocusManager.current
    var english by rememberSaveable { mutableStateOf("") }
    var vietnamese by rememberSaveable { mutableStateOf("") }
    var ipa by rememberSaveable { mutableStateOf("") }
    var partOfSpeech by rememberSaveable { mutableStateOf("") }
    var example by rememberSaveable { mutableStateOf("") }
    var exampleTranslation by rememberSaveable { mutableStateOf("") }
    var meaningOptions by remember { mutableStateOf<List<String>>(emptyList()) }
    var editingOptionIndex by remember { mutableStateOf<Int?>(null) }
    var editingOptionDraft by remember { mutableStateOf("") }
    var isAddingCustomOption by remember { mutableStateOf(false) }
    var newCustomOptionDraft by remember { mutableStateOf("") }
    var englishWasFocused by remember { mutableStateOf(false) }
    var exampleWasFocused by remember { mutableStateOf(false) }
    var isTranslatingExample by remember { mutableStateOf(false) }
    var lastSuggestedEnglish by remember { mutableStateOf("") }
    var lastAutoIpa by remember { mutableStateOf("") }
    var lastAutoPos by remember { mutableStateOf("") }
    var lastAutoExample by remember { mutableStateOf("") }
    var lastAutoExampleTranslation by remember { mutableStateOf("") }
    var showBookPickerSheet by remember { mutableStateOf(false) }
    var duplicateMatch by remember { mutableStateOf<WordEntity?>(null) }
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
            }
        }
        editingOptionIndex = null
        editingOptionDraft = ""
    }

    fun triggerSuggestionOnFinish(force: Boolean = false) {
        val trimmed = english.trim()
        if (trimmed.length >= 2 && (force || !trimmed.equals(lastSuggestedEnglish, ignoreCase = true))) {
            lastSuggestedEnglish = trimmed
            onRequestSuggestion(trimmed, false)
        }
    }

    fun resetForm() {
        english = ""
        vietnamese = ""
        ipa = ""
        partOfSpeech = ""
        example = ""
        exampleTranslation = ""
        meaningOptions = emptyList()
        editingOptionIndex = null
        editingOptionDraft = ""
        isAddingCustomOption = false
        newCustomOptionDraft = ""
        isTranslatingExample = false
        lastSuggestedEnglish = ""
        lastAutoIpa = ""
        lastAutoPos = ""
        lastAutoExample = ""
        lastAutoExampleTranslation = ""
        duplicateMatch = null
        validationError = null
        onClearSuggestion()
    }

    fun requestExampleTranslation(force: Boolean = false) {
        val cleaned = example.trim()
        if (cleaned.isEmpty()) return
        if (!force && exampleTranslation.isNotBlank() && exampleTranslation != lastAutoExampleTranslation) return
        isTranslatingExample = true
        onTranslateExample(cleaned) { translated ->
            isTranslatingExample = false
            if (translated.isNotBlank() && example.trim() == cleaned) {
                exampleTranslation = translated
                lastAutoExampleTranslation = translated
            }
        }
    }

    fun attemptSaveWord() {
        when {
            selectedBook == null -> validationError = "Vui lòng chọn sách lưu trữ"
            english.isBlank() -> validationError = "Vui lòng nhập từ tiếng Anh"
            vietnamese.isBlank() -> validationError = "Vui lòng nhập nghĩa tiếng Việt"
            else -> {
                val trimmedEng = english.trim()
                val existing = recentWords.firstOrNull {
                    it.english.trim().equals(trimmedEng, ignoreCase = true)
                }
                if (existing != null) {
                    duplicateMatch = existing
                } else {
                    onAddWord(
                        selectedBook.book.id,
                        english,
                        vietnamese,
                        ipa,
                        partOfSpeech,
                        example,
                        exampleTranslation
                    )
                    resetForm()
                }
            }
        }
    }

    // Show suggested meaning options list (without pre-filling the Vietnamese input field)
    // and auto-fill IPA, POS, example, and example translation silently once English input finishes
    LaunchedEffect(suggestionState) {
        if (suggestionState is WordSuggestionUiState.Ready) {
            val res = suggestionState.result
            if (res.english.equals(english.trim(), ignoreCase = true)) {
                lastSuggestedEnglish = res.english
                meaningOptions = res.meanings
                editingOptionIndex = null
                editingOptionDraft = ""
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
                if (res.exampleTranslation.isNotBlank() &&
                    (exampleTranslation.isBlank() || exampleTranslation == lastAutoExampleTranslation)
                ) {
                    exampleTranslation = res.exampleTranslation
                    lastAutoExampleTranslation = res.exampleTranslation
                }
            }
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
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Book-in-Shelf Selector (no screen title)
            item {
                val bookSelectorInteraction = remember { MutableInteractionSource() }
                Surface(
                        onClick = { showBookPickerSheet = true },
                        interactionSource = bookSelectorInteraction,
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.78f)),
                        shadowElevation = if (isDark) 0.dp else 1.5.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 66.dp)
                            .mascotPerchable("add_book_selector")
                            .softPressScale(bookSelectorInteraction)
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

            // Main Vocabulary Input Card
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 2.dp),
                    modifier = Modifier.mascotPerchable("add_word_main_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // English Word Input + Lookup + Listen buttons
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = english,
                                onValueChange = { value ->
                                    english = value
                                    validationError = null
                                    val trimmedVal = value.trim()
                                    if (!trimmedVal.equals(lastSuggestedEnglish, ignoreCase = true)) {
                                        lastSuggestedEnglish = ""
                                        if (ipa == lastAutoIpa) ipa = ""
                                        if (partOfSpeech == lastAutoPos) partOfSpeech = ""
                                        if (example == lastAutoExample) example = ""
                                        if (exampleTranslation == lastAutoExampleTranslation) exampleTranslation = ""
                                        meaningOptions = emptyList()
                                        editingOptionIndex = null
                                        editingOptionDraft = ""
                                        isAddingCustomOption = false
                                        newCustomOptionDraft = ""
                                        lastAutoIpa = ""
                                        lastAutoPos = ""
                                        lastAutoExample = ""
                                        lastAutoExampleTranslation = ""
                                        if (trimmedVal.length >= 2) {
                                            onRequestSuggestion(trimmedVal, true)
                                        } else {
                                            onClearSuggestion()
                                        }
                                    }
                                },
                                label = { Text("Tiếng Anh *") },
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
                                keyboardActions = KeyboardActions(
                                    onNext = {
                                        triggerSuggestionOnFinish(force = false)
                                        focusManager.moveFocus(FocusDirection.Down)
                                    },
                                    onDone = {
                                        triggerSuggestionOnFinish(force = false)
                                        focusManager.clearFocus()
                                    }
                                ),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .weight(1f)
                                    .onFocusChanged { focusState ->
                                        if (englishWasFocused && !focusState.isFocused) {
                                            triggerSuggestionOnFinish(force = false)
                                        }
                                        englishWasFocused = focusState.isFocused
                                    }
                                    .testTag("english_word_input")
                            )
                            FilledTonalIconButton(
                                onClick = { triggerSuggestionOnFinish(force = true) },
                                enabled = english.trim().length >= 2,
                                modifier = Modifier.testTag("lookup_meaning_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Tra nghĩa tiếng Việt"
                                )
                            }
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
                                validationError = null
                            },
                            label = { Text("Tiếng Việt *") },
                            minLines = 1,
                            maxLines = 3,
                            trailingIcon = {
                                if (vietnamese.isNotEmpty()) {
                                    IconButton(
                                        onClick = { vietnamese = "" }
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
                        val isLookupEmptyOrError =
                            suggestionState is WordSuggestionUiState.Error ||
                                (suggestionState is WordSuggestionUiState.Ready &&
                                    suggestionState.result.english.equals(english.trim(), ignoreCase = true) &&
                                    meaningOptions.isEmpty())
                        val showMeaningOptionsSection =
                            suggestionState is WordSuggestionUiState.Loading ||
                                meaningOptions.isNotEmpty() ||
                                isAddingCustomOption ||
                                isLookupEmptyOrError

                        AnimatedVisibility(
                            visible = showMeaningOptionsSection,
                            enter = fadeIn(tween(220)) +
                                expandVertically(
                                    spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                ),
                            exit = fadeOut(tween(150)) + shrinkVertically(tween(180))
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
                                            text = "Gợi ý nghĩa",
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
                                        Text("Thêm")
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
                                        val optionInteraction = remember { MutableInteractionSource() }
                                        val optBg by animateColorAsState(
                                            targetValue = if (isSelected) {
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.58f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainerLow
                                            },
                                            animationSpec = tween(180),
                                            label = "opt_bg_$index"
                                        )
                                        val optBorder by animateColorAsState(
                                            targetValue = if (isSelected) {
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.68f)
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)
                                            },
                                            animationSpec = tween(180),
                                            label = "opt_border_$index"
                                        )
                                        Surface(
                                            onClick = { toggleMeaningOption(option) },
                                            interactionSource = optionInteraction,
                                            shape = MaterialTheme.shapes.small,
                                            color = optBg,
                                            border = BorderStroke(width = 1.dp, color = optBorder),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 52.dp)
                                                .softPressScale(optionInteraction, pressedScale = 0.985f)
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

                                if (isLookupEmptyOrError && !isAddingCustomOption) {
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = (suggestionState as? WordSuggestionUiState.Error)?.message
                                                    ?: "Chưa có gợi ý",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.weight(1f)
                                            )
                                            TextButton(
                                                onClick = { triggerSuggestionOnFinish(force = true) },
                                                modifier = Modifier.testTag("retry_lookup_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Refresh,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Tra lại")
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

                        // IPA + Part of Speech Row (equal 50/50 split)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = ipa,
                                onValueChange = { ipa = it },
                                label = { Text("IPA") },
                                singleLine = true,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ipa_input")
                            )
                            OutlinedTextField(
                                value = partOfSpeech,
                                onValueChange = { partOfSpeech = it },
                                label = { Text("Từ loại") },
                                singleLine = true,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pos_input")
                            )
                        }

                        // Example Sentence (EN) + Auto/Manual Translation Trigger
                        OutlinedTextField(
                            value = example,
                            onValueChange = { example = it },
                            label = { Text("Câu ví dụ") },
                            minLines = 2,
                            maxLines = 3,
                            trailingIcon = {
                                if (isTranslatingExample) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else if (example.isNotBlank()) {
                                    IconButton(
                                        onClick = { requestExampleTranslation(force = true) },
                                        modifier = Modifier.testTag("translate_example_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Translate,
                                            contentDescription = "Dịch câu ví dụ sang tiếng Việt",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = {
                                requestExampleTranslation(force = false)
                                focusManager.moveFocus(FocusDirection.Down)
                            }),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { state ->
                                    if (state.isFocused) {
                                        exampleWasFocused = true
                                    } else if (exampleWasFocused) {
                                        exampleWasFocused = false
                                        requestExampleTranslation(force = false)
                                    }
                                }
                                .testTag("example_input")
                        )

                        // Example Sentence Vietnamese Translation
                        OutlinedTextField(
                            value = exampleTranslation,
                            onValueChange = { exampleTranslation = it },
                            label = { Text("Dịch ví dụ") },
                            minLines = 1,
                            maxLines = 3,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { attemptSaveWord() }),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("example_translation_input")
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
                            if (english.isNotBlank() || vietnamese.isNotBlank() || ipa.isNotBlank() || example.isNotBlank() || exampleTranslation.isNotBlank()) {
                                TextButton(
                                    onClick = { resetForm() },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("clear_word_form_button")
                                ) {
                                    Text("Xóa trắng")
                                }
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            Button(
                                onClick = { attemptSaveWord() },
                                shape = MaterialTheme.shapes.small,
                                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("save_word_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Lưu")
                            }
                        }
                    }
                }
            }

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
                val (pickerState, pickerCanScroll) = rememberOverflowLazyListState()
                LazyColumn(
                    state = pickerState,
                    userScrollEnabled = pickerCanScroll,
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

    // Floating Confirmation Dialog when Duplicate Word Exists in Library
    duplicateMatch?.let { existing ->
        val existingBook = remember(allBooks, existing.bookId) {
            allBooks.find { it.book.id == existing.bookId }
        }
        val targetBook = selectedBook
        AlertDialog(
            onDismissRequest = { duplicateMatch = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = "Cảnh báo từ trùng lặp",
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = "Từ \"${existing.english}\" đã có trong kho",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${existingBook?.shelfName ?: "Tủ từ vựng"} • ${existingBook?.book?.title ?: "Sách"}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = existing.vietnamese,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (existing.ipa.isNotBlank() || existing.partOfSpeech.isNotBlank()) {
                                Text(
                                    text = listOf(existing.ipa, existing.partOfSpeech)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (existing.example.isNotBlank()) {
                                Text(
                                    text = "\"${existing.example}\"",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontStyle = FontStyle.Italic,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp)
                    ) {
                        Button(
                            onClick = {
                                if (targetBook != null) {
                                    onReplaceWord(
                                        existing,
                                        targetBook.book.id,
                                        english,
                                        vietnamese,
                                        ipa,
                                        partOfSpeech,
                                        example,
                                        exampleTranslation
                                    )
                                    resetForm()
                                }
                            },
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("duplicate_replace_button")
                        ) {
                            Text("Thay thế từ đã có")
                        }
                        FilledTonalButton(
                            onClick = {
                                if (targetBook != null) {
                                    onAddWord(
                                        targetBook.book.id,
                                        english,
                                        vietnamese,
                                        ipa,
                                        partOfSpeech,
                                        example,
                                        exampleTranslation
                                    )
                                    resetForm()
                                }
                            },
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("duplicate_add_anyway_button")
                        ) {
                            Text("Tiếp tục thêm")
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = { duplicateMatch = null },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("duplicate_cancel_button")
                ) {
                    Text("Hủy")
                }
            }
        )
    }
}
