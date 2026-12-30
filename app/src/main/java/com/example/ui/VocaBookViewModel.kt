package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ActivityLogEntity
import com.example.data.local.BookEntity
import com.example.data.local.SavedPracticeDraft
import com.example.data.local.ShelfLayoutMode
import com.example.data.local.ShelfWithBooks
import com.example.data.local.TtsAccent
import com.example.data.local.VocaBookDatabase
import com.example.data.local.WordEntity
import com.example.data.local.WordMastery
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.VocaBookRepository
import com.example.data.service.AiVocabularyRepository
import com.example.data.service.ClozePassageResult
import com.example.data.service.DictionaryImportProgress
import com.example.data.service.LocalSampleAiVocabularyRepository
import com.example.data.service.StarterDictionaryManager
import com.example.data.service.TtsManager
import com.example.data.service.WordSuggestionResult
import com.example.ui.theme.AppFontOption
import com.example.ui.theme.AppFontScale
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface WordSuggestionUiState {
    data object Idle : WordSuggestionUiState
    data object Loading : WordSuggestionUiState
    data class Ready(val result: WordSuggestionResult) : WordSuggestionUiState
    data class Error(val message: String) : WordSuggestionUiState
}

sealed interface ClozeUiState {
    data object Idle : ClozeUiState
    data object Loading : ClozeUiState
    data class Ready(val passage: ClozePassageResult) : ClozeUiState
    data class Error(val message: String) : ClozeUiState
}

data class SnackbarEvent(
    val id: Long = System.nanoTime(),
    val message: String,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null
)

enum class MascotCueType {
    CHEER_CORRECT,
    ENCOURAGE_WRONG,
    SESSION_COMPLETE,
    WORD_ADDED,
    FED,
    LEVEL_UP,
    PETTED,
    HUNGRY_REMINDER
}

data class MascotCue(
    val id: Long = System.nanoTime(),
    val type: MascotCueType,
    val message: String,
    val treatsEarned: Int = 0,
    val newLevel: Int? = null
)

class VocaBookViewModel(application: Application) : AndroidViewModel(application) {
    private val database = VocaBookDatabase.getInstance(application)
    val repository = VocaBookRepository(database.vocaBookDao())
    val preferencesRepository = UserPreferencesRepository(application)
    private val starterDictionaryManager = StarterDictionaryManager(application)
    val aiRepository: AiVocabularyRepository = LocalSampleAiVocabularyRepository(
        starterDictionaryManager = starterDictionaryManager
    )
    private val ttsManager = TtsManager(application)

    private val _dictionaryImportProgress = MutableStateFlow(DictionaryImportProgress())
    val dictionaryImportProgress: StateFlow<DictionaryImportProgress> = _dictionaryImportProgress.asStateFlow()

    val shelvesWithBooks: StateFlow<List<ShelfWithBooks>> = repository.shelvesWithBooksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allWords: StateFlow<List<WordEntity>> = repository.allWordsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val activityLogs: StateFlow<List<ActivityLogEntity>> = repository.activityLogsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPreferences())

    private val _selectedAddBookId = MutableStateFlow(-1L)
    val selectedAddBookId: StateFlow<Long> = _selectedAddBookId.asStateFlow()

    private val _suggestionState = MutableStateFlow<WordSuggestionUiState>(WordSuggestionUiState.Idle)
    val suggestionState: StateFlow<WordSuggestionUiState> = _suggestionState.asStateFlow()

    private val _clozeState = MutableStateFlow<ClozeUiState>(ClozeUiState.Idle)
    val clozeState: StateFlow<ClozeUiState> = _clozeState.asStateFlow()

    private val _snackbarEvent = MutableStateFlow<SnackbarEvent?>(null)
    val snackbarEvent: StateFlow<SnackbarEvent?> = _snackbarEvent.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _mascotCue = MutableStateFlow<MascotCue?>(null)
    val mascotCue: StateFlow<MascotCue?> = _mascotCue.asStateFlow()

    private var lastPetRewardMs = 0L
    private var cheerCounter = 0

    private var suggestionJob: Job? = null
    private var exampleTranslationJob: Job? = null

    init {
        viewModelScope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()
            if (!prefs.starter5000Seeded) {
                runStarter5000Import(autoSeed = true)
            }
            val currentHunger = preferencesRepository.syncMascotHungerDecay()
            if (prefs.mascotEnabled && currentHunger < 40) {
                emitMascotCue(
                    MascotCueType.HUNGRY_REMINDER,
                    "Meo~ Bụng réo rồi, làm 1 bài kiếm hạt cá cho mình nha!"
                )
            }
            val defaultBookId = repository.ensureDefaultStructureExists()
            val savedId = prefs.lastSelectedBookId
            val allBooks = repository.allBooksFlow.first()
            val resolvedId = if (allBooks.any { it.id == savedId }) savedId else defaultBookId
            _selectedAddBookId.value = resolvedId
        }
    }

    fun clearSnackbar() {
        _snackbarEvent.value = null
    }

    fun showMessage(msg: String) {
        _snackbarEvent.value = SnackbarEvent(message = msg)
    }

    fun showUndoSnackbar(msg: String, actionLabel: String, onAction: () -> Unit) {
        _snackbarEvent.value = SnackbarEvent(
            message = msg,
            actionLabel = actionLabel,
            onAction = onAction
        )
    }

    fun selectAddBook(bookId: Long) {
        _selectedAddBookId.value = bookId
        viewModelScope.launch {
            preferencesRepository.setLastSelectedBookId(bookId)
        }
    }

    fun speak(
        text: String,
        accent: TtsAccent = preferences.value.ttsAccent,
        speechRate: Float = preferences.value.ttsSpeechRate,
        pitch: Float = preferences.value.ttsPitch
    ) {
        ttsManager.speak(text = text, accent = accent, speechRate = speechRate, pitch = pitch)
    }

    fun stopSpeaking() {
        ttsManager.stop()
    }

    fun requestWordSuggestion(english: String, debounced: Boolean = false) {
        suggestionJob?.cancel()
        val trimmed = english.trim()
        if (trimmed.length < 2) {
            _suggestionState.value = WordSuggestionUiState.Idle
            return
        }
        suggestionJob = viewModelScope.launch {
            if (debounced) delay(550)
            _suggestionState.value = WordSuggestionUiState.Loading
            try {
                val res = aiRepository.suggestWordDetails(trimmed)
                _suggestionState.value = WordSuggestionUiState.Ready(res)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _suggestionState.value = WordSuggestionUiState.Error(
                    e.localizedMessage ?: "Không thể gợi ý nghĩa lúc này."
                )
            }
        }
    }

    fun clearSuggestion() {
        suggestionJob?.cancel()
        exampleTranslationJob?.cancel()
        _suggestionState.value = WordSuggestionUiState.Idle
    }

    fun translateExampleSentence(sentence: String, onResult: (String) -> Unit) {
        exampleTranslationJob?.cancel()
        val cleaned = sentence.trim()
        if (cleaned.isEmpty()) {
            onResult("")
            return
        }
        exampleTranslationJob = viewModelScope.launch {
            val translated = runCatching { aiRepository.translateExampleSentence(cleaned) }.getOrDefault("")
            onResult(translated)
        }
    }

    private var clozeJob: Job? = null

    fun generateClozePassage(words: List<WordEntity>) {
        clozeJob?.cancel()
        clozeJob = viewModelScope.launch {
            _clozeState.value = ClozeUiState.Loading
            try {
                val result = aiRepository.generateClozePassage(words)
                _clozeState.value = ClozeUiState.Ready(result)
            } catch (e: TimeoutCancellationException) {
                Log.e("VocaBookViewModel", "Gemini cloze generation timed out", e)
                _clozeState.value = ClozeUiState.Error(
                    "Gemini phản hồi quá lâu. Vui lòng bấm Thử lại."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("VocaBookViewModel", "Gemini cloze generation failed", e)
                _clozeState.value = ClozeUiState.Error(
                    e.localizedMessage ?: "Không thể tạo đoạn văn bằng Gemini lúc này. Vui lòng thử lại."
                )
            }
        }
    }

    fun resetClozeState() {
        _clozeState.value = ClozeUiState.Idle
    }

    // Shelf & Book CRUD
    fun createShelf(name: String) {
        viewModelScope.launch {
            try {
                repository.createShelf(name)
                showMessage("Đã tạo tủ sách \"$name\"")
            } catch (e: Exception) {
                showMessage(e.localizedMessage ?: "Không thể tạo tủ sách")
            }
        }
    }

    fun renameShelf(shelfId: Long, newName: String) {
        viewModelScope.launch {
            repository.renameShelf(shelfId, newName)
            showMessage("Đã đổi tên tủ sách")
        }
    }

    fun toggleShelfExpanded(shelfId: Long, expanded: Boolean) {
        viewModelScope.launch {
            repository.toggleShelfExpanded(shelfId, expanded)
        }
    }

    fun deleteShelf(shelfId: Long) {
        viewModelScope.launch {
            repository.deleteShelf(shelfId)
            ensureValidSelectedBook()
            showMessage("Đã xóa tủ sách")
        }
    }

    fun createBook(shelfId: Long, title: String, description: String, accentColorKey: String) {
        viewModelScope.launch {
            try {
                val id = repository.createBook(shelfId, title, description, accentColorKey)
                selectAddBook(id)
                showMessage("Đã thêm sách \"$title\"")
            } catch (e: Exception) {
                showMessage(e.localizedMessage ?: "Không thể tạo sách")
            }
        }
    }

    fun updateBook(book: BookEntity) {
        viewModelScope.launch {
            repository.updateBook(book)
            showMessage("Đã cập nhật sách \"${book.title}\"")
        }
    }

    fun moveBookToShelf(bookId: Long, targetShelfId: Long) {
        viewModelScope.launch {
            repository.moveBookToShelf(bookId, targetShelfId)
            showMessage("Đã di chuyển sách sang tủ mới")
        }
    }

    fun deleteBook(bookId: Long) {
        viewModelScope.launch {
            repository.deleteBook(bookId)
            ensureValidSelectedBook()
            showMessage("Đã xóa sách")
        }
    }

    private suspend fun ensureValidSelectedBook() {
        val books = repository.allBooksFlow.first()
        if (books.none { it.id == _selectedAddBookId.value } && books.isNotEmpty()) {
            selectAddBook(books.first().id)
        }
    }

    // Word CRUD
    fun addWord(
        bookId: Long,
        english: String,
        vietnamese: String,
        ipa: String,
        partOfSpeech: String,
        example: String,
        exampleTranslation: String = ""
    ) {
        viewModelScope.launch {
            val targetBook = shelvesWithBooks.value
                .flatMap { it.books }
                .find { it.book.id == bookId }
            val resolvedBookId = targetBook?.book?.id ?: repository.ensureDefaultStructureExists()
            val bookTitle = targetBook?.book?.title ?: "Từ vựng chung"
            repository.addWord(
                bookId = resolvedBookId,
                english = english,
                vietnamese = vietnamese,
                ipa = ipa,
                partOfSpeech = partOfSpeech,
                example = example,
                exampleTranslation = exampleTranslation,
                bookTitle = bookTitle
            )
            preferencesRepository.rewardMascotTreats(treatsDelta = 1, bonusXp = 5)
            emitMascotCue(
                MascotCueType.WORD_ADDED,
                "Thêm từ mới giỏi quá! +1 hạt cá nè!",
                treatsEarned = 1
            )
            showMessage("Đã thêm \"${english.trim()}\" vào $bookTitle")
        }
    }

    fun replaceWord(
        existing: WordEntity,
        targetBookId: Long,
        english: String,
        vietnamese: String,
        ipa: String,
        partOfSpeech: String,
        example: String,
        exampleTranslation: String = ""
    ) {
        viewModelScope.launch {
            val targetBook = shelvesWithBooks.value
                .flatMap { it.books }
                .find { it.book.id == targetBookId }
            val resolvedBookId = targetBook?.book?.id ?: existing.bookId
            val bookTitle = targetBook?.book?.title ?: "Từ vựng chung"
            repository.replaceWord(
                existing = existing,
                targetBookId = resolvedBookId,
                english = english,
                vietnamese = vietnamese,
                ipa = ipa,
                partOfSpeech = partOfSpeech,
                example = example,
                exampleTranslation = exampleTranslation,
                bookTitle = bookTitle
            )
            showMessage("Đã thay thế \"${english.trim()}\" trong $bookTitle")
        }
    }

    fun updateWord(word: WordEntity) {
        viewModelScope.launch {
            repository.updateWord(word)
            showMessage("Đã lưu chỉnh sửa \"${word.english}\"")
        }
    }

    fun toggleWordKnown(word: WordEntity, isKnown: Boolean) {
        viewModelScope.launch {
            repository.toggleWordKnown(word, isKnown)
        }
    }

    fun cycleWordMastery(word: WordEntity) {
        viewModelScope.launch {
            val nextStatus = WordMastery.next(word.masteryStatus)
            repository.setWordMastery(word, nextStatus)
        }
    }

    fun moveWordToBook(wordId: Long, targetBookId: Long) {
        viewModelScope.launch {
            repository.moveWordToBook(wordId, targetBookId)
            showMessage("Đã chuyển từ sang sách mới")
        }
    }

    fun deleteWord(word: WordEntity) {
        viewModelScope.launch {
            repository.deleteWord(word)
            showUndoSnackbar(
                msg = "Đã xóa \"${word.english}\"",
                actionLabel = "Hoàn tác",
                onAction = {
                    viewModelScope.launch {
                        repository.restoreWord(word)
                    }
                }
            )
        }
    }

    fun recordPracticeWordResult(wordId: Long, isCorrect: Boolean, autoMarkKnown: Boolean) {
        viewModelScope.launch {
            repository.recordWordPracticeResult(wordId, isCorrect, autoMarkKnown)
        }
    }

    fun recordPracticeBatchResults(results: Map<Long, Boolean>) {
        if (results.isEmpty()) return
        viewModelScope.launch {
            repository.recordPracticeBatchResults(results)
        }
    }

    fun resetActivityCalendar() {
        viewModelScope.launch {
            repository.clearAllActivityLogs()
            showMessage("Đã đặt lại lịch và xóa toàn bộ hoạt động trước đó")
        }
    }

    fun savePracticeDraft(draft: SavedPracticeDraft) {
        viewModelScope.launch {
            preferencesRepository.setSavedPracticeDraftJson(draft.toJson())
        }
    }

    fun clearPracticeDraft() {
        viewModelScope.launch {
            preferencesRepository.clearSavedPracticeDraft()
        }
    }

    fun logPracticeSession(exerciseTitle: String, correctCount: Int, totalCount: Int) {
        viewModelScope.launch {
            repository.logPracticeSession(exerciseTitle, correctCount, totalCount)
            preferencesRepository.clearSavedPracticeDraft()
            val earnedTreats = (2 + (correctCount + 1) / 2).coerceIn(2, 12)
            val bonusXp = (10 + correctCount * 2).coerceAtMost(40)
            val (_, leveledUp) = preferencesRepository.rewardMascotTreats(
                treatsDelta = earnedTreats,
                bonusXp = bonusXp
            )
            val msg = if (leveledUp) {
                "Tuyệt đỉnh! +$earnedTreats hạt cá và mình vừa lên cấp rồi!"
            } else {
                "Xong bài rồi! Kiếm được +$earnedTreats hạt cá, chạm mình cho ăn nha!"
            }
            emitMascotCue(
                type = if (leveledUp) MascotCueType.LEVEL_UP else MascotCueType.SESSION_COMPLETE,
                message = msg,
                treatsEarned = earnedTreats
            )
        }
    }

    // Mascot interactions & cheering
    fun emitMascotCue(
        type: MascotCueType,
        message: String,
        treatsEarned: Int = 0,
        newLevel: Int? = null
    ) {
        if (!preferences.value.mascotEnabled) return
        _mascotCue.value = MascotCue(
            type = type,
            message = message,
            treatsEarned = treatsEarned,
            newLevel = newLevel
        )
    }

    fun clearMascotCue() {
        _mascotCue.value = null
    }

    fun notifyPracticeAnswer(isCorrect: Boolean) {
        if (!preferences.value.mascotEnabled) return
        val correctLines = listOf(
            "Đỉnh quá đi!",
            "Chuẩn không cần chỉnh!",
            "Xuất sắc luôn nè!",
            "Giỏi quá, sắp có cá ăn rồi!",
            "Tuyệt vời, tiếp tục phát huy!"
        )
        val wrongLines = listOf(
            "Không sao, thử lại chút xíu nha!",
            "Gần đúng rồi, cố lên nào!",
            "Sai một lần là nhớ mãi luôn!",
            "Mình cổ vũ bạn nè, tiếp tục nhé!"
        )
        val idx = cheerCounter++
        if (isCorrect) {
            emitMascotCue(MascotCueType.CHEER_CORRECT, correctLines[idx % correctLines.size])
        } else {
            emitMascotCue(MascotCueType.ENCOURAGE_WRONG, wrongLines[idx % wrongLines.size])
        }
    }

    fun feedMascot() {
        viewModelScope.launch {
            val res = preferencesRepository.feedMascot()
            if (!res.fed) {
                emitMascotCue(
                    MascotCueType.HUNGRY_REMINDER,
                    "Hết hạt cá mất rồi! Làm 1 bài tập để kiếm thêm nha!"
                )
                return@launch
            }
            if (res.leveledUp) {
                emitMascotCue(
                    type = MascotCueType.LEVEL_UP,
                    message = "Ngon quá! Lên cấp Lv.${res.newLevel} rồi nè!",
                    newLevel = res.newLevel
                )
            } else {
                val eatLines = listOf(
                    "Ngon tuyệt cú mèo! No ${res.newHunger}% rồi!",
                    "Măm măm~ Cảm ơn bạn nhiều nha!",
                    "Nạp đầy năng lượng học tiếp thôi nào!"
                )
                emitMascotCue(
                    type = MascotCueType.FED,
                    message = eatLines[(cheerCounter++) % eatLines.size]
                )
            }
        }
    }

    fun petMascot() {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val canGainXp = now - lastPetRewardMs >= 12_000L
            if (canGainXp) {
                lastPetRewardMs = now
                val res = preferencesRepository.petMascot()
                if (res.leveledUp) {
                    emitMascotCue(
                        type = MascotCueType.LEVEL_UP,
                        message = "Được vuốt ve thích quá! Lên Lv.${res.newLevel} luôn!",
                        newLevel = res.newLevel
                    )
                    return@launch
                }
            }
            val petLines = listOf(
                "Grừ grừ~ Thích quá đi mất!",
                "Hihi, cù lét đó nha!",
                "Bạn học chăm quá, mình thương bạn nhất!",
                "Chạm nữa đi, mình đang cổ vũ bạn nè!"
            )
            emitMascotCue(MascotCueType.PETTED, petLines[(cheerCounter++) % petLines.size])
        }
    }

    fun setMascotEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setMascotEnabled(enabled) }
    }

    fun setMascotName(name: String) {
        viewModelScope.launch {
            preferencesRepository.setMascotName(name)
            showMessage("Đã đổi tên linh vật thành \"${name.trim().ifBlank { "Mochi" }}\"")
        }
    }

    // Preferences
    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setFontOption(option: AppFontOption) {
        viewModelScope.launch { preferencesRepository.setFontOption(option) }
    }

    fun setFontScale(scale: AppFontScale) {
        viewModelScope.launch { preferencesRepository.setFontScale(scale) }
    }

    fun setUiScale(scale: Float) {
        viewModelScope.launch { preferencesRepository.setUiScale(scale) }
    }

    fun setShelfLayoutMode(mode: ShelfLayoutMode) {
        viewModelScope.launch { preferencesRepository.setShelfLayoutMode(mode) }
    }

    fun setTtsAccent(accent: TtsAccent) {
        viewModelScope.launch { preferencesRepository.setTtsAccent(accent) }
    }

    fun setTtsSpeechRate(rate: Float) {
        viewModelScope.launch { preferencesRepository.setTtsSpeechRate(rate) }
    }

    fun setTtsPitch(pitch: Float) {
        viewModelScope.launch { preferencesRepository.setTtsPitch(pitch) }
    }

    fun setTtsAutoPlay(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setTtsAutoPlay(enabled) }
    }

    fun savePublicSheetUrl(url: String) {
        viewModelScope.launch { preferencesRepository.setPublicSheetUrl(url) }
    }

    fun saveAppsScriptUrl(url: String) {
        viewModelScope.launch { preferencesRepository.setAppsScriptUrl(url) }
    }

    // Google Sheets & Local Backup Sync
    fun importFromPublicGoogleSheet(url: String) {
        if (url.isBlank()) {
            showMessage("Vui lòng dán liên kết Google Sheet công khai")
            return
        }
        viewModelScope.launch {
            _isSyncing.value = true
            try {
                preferencesRepository.setPublicSheetUrl(url)
                val count = repository.importFromPublicGoogleSheet(url)
                showMessage(
                    if (count > 0) "Đã nhập $count từ từ Google Sheet"
                    else "Không tìm thấy dòng từ vựng hợp lệ trong Sheet"
                )
            } catch (e: Exception) {
                showMessage(e.localizedMessage ?: "Lỗi khi tải Google Sheet")
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun testAppsScriptConnection(url: String) {
        if (url.isBlank()) {
            showMessage("Vui lòng dán đường dẫn Apps Script Web App")
            return
        }
        viewModelScope.launch {
            _isSyncing.value = true
            try {
                preferencesRepository.setAppsScriptUrl(url)
                val reply = repository.testAppsScriptConnection(url)
                showMessage(reply.take(140))
            } catch (e: Exception) {
                showMessage(e.localizedMessage ?: "Không thể kết nối Apps Script")
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun pushToAppsScript(url: String) {
        if (url.isBlank()) {
            showMessage("Vui lòng nhập đường dẫn Apps Script Web App")
            return
        }
        viewModelScope.launch {
            _isSyncing.value = true
            try {
                preferencesRepository.setAppsScriptUrl(url)
                val reply = repository.pushToAppsScript(url)
                showMessage(reply.take(140))
            } catch (e: Exception) {
                showMessage(e.localizedMessage ?: "Lỗi đẩy dữ liệu lên Apps Script")
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun pullFromAppsScript(url: String) {
        if (url.isBlank()) {
            showMessage("Vui lòng nhập đường dẫn Apps Script Web App")
            return
        }
        viewModelScope.launch {
            _isSyncing.value = true
            try {
                preferencesRepository.setAppsScriptUrl(url)
                val count = repository.pullFromAppsScript(url)
                showMessage("Đã đồng bộ về $count từ từ Google Sheet")
            } catch (e: Exception) {
                showMessage(e.localizedMessage ?: "Lỗi kéo dữ liệu từ Apps Script")
            } finally {
                _isSyncing.value = false
            }
        }
    }

    suspend fun generateJsonBackup(): String = repository.exportJson()

    suspend fun generateCsvBackup(): String = repository.exportCsv()

    fun importBackupContent(content: String, isJson: Boolean) {
        viewModelScope.launch {
            _isSyncing.value = true
            try {
                val count = if (isJson) {
                    repository.importJsonBackup(content)
                } else {
                    repository.importCsvText(content)
                }
                showMessage("Đã nhập thành công $count từ vựng")
            } catch (e: Exception) {
                showMessage("Tệp nhập không hợp lệ: ${e.localizedMessage ?: "Lỗi định dạng"}")
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun importExcelFile(bytes: ByteArray, fileName: String) {
        viewModelScope.launch {
            _isSyncing.value = true
            try {
                val count = withContext(Dispatchers.IO) {
                    repository.importExcelBytes(bytes, fileName)
                }
                showMessage(
                    if (count > 0) "Đã nhập $count từ từ Excel"
                    else "Không tìm thấy từ vựng hợp lệ trong tệp Excel"
                )
            } catch (e: Exception) {
                showMessage(e.localizedMessage ?: "Lỗi đọc tệp Excel")
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun importStarter5000Words(autoSeed: Boolean = false) {
        viewModelScope.launch {
            runStarter5000Import(autoSeed = autoSeed)
        }
    }

    private suspend fun runStarter5000Import(autoSeed: Boolean) {
        if (_dictionaryImportProgress.value.isImporting) return
        withContext(Dispatchers.IO) {
            _dictionaryImportProgress.value = DictionaryImportProgress(
                isImporting = true,
                processedWords = 0,
                totalWords = StarterDictionaryManager.BUNDLE_WORD_COUNT,
                currentShelfName = "Đang chuẩn bị 5.000 từ thông dụng..."
            )
            try {
                val entries = starterDictionaryManager.loadAllEntries()
                if (entries.isEmpty()) {
                    throw IllegalStateException("Không tìm thấy dữ liệu từ điển trong ứng dụng")
                }
                val (addedWords, addedBooks) = repository.importStarterDictionaryBundle(entries) { processed, total, shelf ->
                    _dictionaryImportProgress.value = DictionaryImportProgress(
                        isImporting = true,
                        processedWords = processed,
                        totalWords = total,
                        currentShelfName = shelf
                    )
                }
                preferencesRepository.setStarter5000Seeded(true)
                val allBooks = repository.allBooksFlow.first()
                if (allBooks.isNotEmpty() && (_selectedAddBookId.value <= 0L || allBooks.none { it.id == _selectedAddBookId.value })) {
                    selectAddBook(allBooks.first().id)
                }
                if (addedWords > 0) {
                    showMessage("Đã nạp sẵn $addedWords từ thông dụng ($addedBooks sách, 10 tủ chủ đề)")
                } else if (!autoSeed) {
                    showMessage("Bộ 5.000 từ thông dụng đã có sẵn trong tủ sách của bạn")
                }
            } catch (e: Exception) {
                showMessage("Lỗi nạp bộ 5.000 từ: ${e.localizedMessage ?: "Không thể đọc dữ liệu"}")
            } finally {
                _dictionaryImportProgress.value = DictionaryImportProgress(isImporting = false)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        ttsManager.shutdown()
    }
}
