package com.example.data.repository

import com.example.data.local.ActivityCategory
import com.example.data.local.ActivityLogEntity
import com.example.data.local.BookEntity
import com.example.data.local.BookWithStats
import com.example.data.local.BookshelfEntity
import com.example.data.local.ShelfWithBooks
import com.example.data.local.VocaBookDao
import com.example.data.local.WordEntity
import com.example.data.local.WordMastery
import com.example.data.service.DataSyncManager
import com.example.data.service.ImportedWordRow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.util.Calendar
import java.util.TimeZone

data class VocaBookSnapshot(
    val shelves: List<BookshelfEntity>,
    val books: List<BookEntity>,
    val words: List<WordEntity>,
    val logs: List<ActivityLogEntity>
)

class VocaBookRepository(
    private val dao: VocaBookDao,
    val syncManager: DataSyncManager = DataSyncManager()
) {
    val shelvesWithBooksFlow: Flow<List<ShelfWithBooks>> = combine(
        dao.observeShelves(),
        dao.observeBooks(),
        dao.observeAllWords()
    ) { shelves, books, words ->
        val wordsByBook = words.groupBy { it.bookId }
        val booksByShelf = books.groupBy { it.shelfId }
        shelves.map { shelf ->
            val shelfBooks = booksByShelf[shelf.id].orEmpty().map { book ->
                val bookWords = wordsByBook[book.id].orEmpty()
                BookWithStats(
                    book = book,
                    shelfName = shelf.name,
                    totalWords = bookWords.size,
                    knownWords = bookWords.count { it.isKnown }
                )
            }
            ShelfWithBooks(shelf = shelf, books = shelfBooks)
        }
    }

    val allWordsFlow: Flow<List<WordEntity>> = dao.observeAllWords()
    val allBooksFlow: Flow<List<BookEntity>> = dao.observeBooks()
    val allShelvesFlow: Flow<List<BookshelfEntity>> = dao.observeShelves()
    val activityLogsFlow: Flow<List<ActivityLogEntity>> = dao.observeActivityLogs()

    fun observeWordsByBook(bookId: Long): Flow<List<WordEntity>> = dao.observeWordsByBook(bookId)

    suspend fun ensureDefaultStructureExists(): Long {
        val shelves = dao.getShelvesOnce()
        val shelfId = if (shelves.isEmpty()) {
            dao.insertShelf(BookshelfEntity(name = "Tủ từ vựng của tôi", isExpanded = true, sortOrder = 0))
        } else {
            shelves.first().id
        }
        val books = dao.getBooksOnce()
        return if (books.isEmpty()) {
            dao.insertBook(
                BookEntity(
                    shelfId = shelfId,
                    title = "Từ vựng cơ bản",
                    description = "Sổ từ vựng mặc định của bạn",
                    accentColorKey = "cobalt",
                    sortOrder = 0
                )
            )
        } else {
            books.first().id
        }
    }

    suspend fun createShelf(name: String): Long {
        val cleaned = name.trim()
        require(cleaned.isNotEmpty()) { "Tên tủ sách không được để trống" }
        val count = dao.getShelvesOnce().size
        return dao.insertShelf(BookshelfEntity(name = cleaned, isExpanded = true, sortOrder = count))
    }

    suspend fun renameShelf(shelfId: Long, newName: String) {
        val cleaned = newName.trim()
        if (cleaned.isNotEmpty()) {
            dao.renameShelf(shelfId, cleaned)
        }
    }

    suspend fun toggleShelfExpanded(shelfId: Long, expanded: Boolean) {
        dao.setShelfExpanded(shelfId, expanded)
    }

    suspend fun deleteShelf(shelfId: Long) {
        dao.deleteShelf(shelfId)
        ensureDefaultStructureExists()
    }

    suspend fun createBook(
        shelfId: Long,
        title: String,
        description: String = "",
        accentColorKey: String = "cobalt"
    ): Long {
        val cleaned = title.trim()
        require(cleaned.isNotEmpty()) { "Tên sách không được để trống" }
        val count = dao.getBooksOnce().count { it.shelfId == shelfId }
        return dao.insertBook(
            BookEntity(
                shelfId = shelfId,
                title = cleaned,
                description = description.trim(),
                accentColorKey = accentColorKey,
                sortOrder = count
            )
        )
    }

    suspend fun updateBook(book: BookEntity) {
        dao.updateBook(book)
    }

    suspend fun moveBookToShelf(bookId: Long, targetShelfId: Long) {
        dao.moveBookToShelf(bookId, targetShelfId)
    }

    suspend fun deleteBook(bookId: Long) {
        dao.deleteBook(bookId)
        ensureDefaultStructureExists()
    }

    suspend fun addWord(
        bookId: Long,
        english: String,
        vietnamese: String,
        ipa: String,
        partOfSpeech: String,
        example: String,
        exampleTranslation: String = "",
        bookTitle: String
    ): Long {
        val now = System.currentTimeMillis()
        val id = dao.insertWord(
            WordEntity(
                bookId = bookId,
                english = english.trim(),
                vietnamese = vietnamese.trim(),
                ipa = ipa.trim(),
                partOfSpeech = partOfSpeech.trim(),
                example = example.trim(),
                exampleTranslation = exampleTranslation.trim(),
                isKnown = false,
                createdAt = now,
                updatedAt = now
            )
        )
        dao.insertActivityLog(
            ActivityLogEntity(
                dateEpochDay = todayEpochDay(),
                category = ActivityCategory.VOCABULARY,
                actionTitle = "Thêm từ \"${english.trim()}\"",
                detailSummary = "${vietnamese.trim()} • $bookTitle",
                itemCount = 1,
                timestamp = now
            )
        )
        return id
    }

    suspend fun replaceWord(
        existing: WordEntity,
        targetBookId: Long,
        english: String,
        vietnamese: String,
        ipa: String,
        partOfSpeech: String,
        example: String,
        exampleTranslation: String = "",
        bookTitle: String
    ) {
        val now = System.currentTimeMillis()
        dao.updateWord(
            existing.copy(
                bookId = targetBookId,
                english = english.trim(),
                vietnamese = vietnamese.trim(),
                ipa = ipa.trim(),
                partOfSpeech = partOfSpeech.trim(),
                example = example.trim(),
                exampleTranslation = exampleTranslation.trim(),
                updatedAt = now
            )
        )
        dao.insertActivityLog(
            ActivityLogEntity(
                dateEpochDay = todayEpochDay(),
                category = ActivityCategory.VOCABULARY,
                actionTitle = "Thay thế \"${english.trim()}\"",
                detailSummary = "${vietnamese.trim()} • $bookTitle",
                itemCount = 1,
                timestamp = now
            )
        )
    }

    suspend fun updateWord(word: WordEntity) {
        val now = System.currentTimeMillis()
        dao.updateWord(word.copy(updatedAt = now))
        dao.insertActivityLog(
            ActivityLogEntity(
                dateEpochDay = todayEpochDay(),
                category = ActivityCategory.VOCABULARY,
                actionTitle = "Cập nhật \"${word.english}\"",
                detailSummary = word.vietnamese,
                itemCount = 1,
                timestamp = now
            )
        )
    }

    suspend fun toggleWordKnown(word: WordEntity, isKnown: Boolean) {
        setWordMastery(word, if (isKnown) WordMastery.KNOWN else WordMastery.NONE)
    }

    suspend fun setWordMastery(word: WordEntity, masteryStatus: Int) {
        val now = System.currentTimeMillis()
        val isKnown = masteryStatus == WordMastery.KNOWN
        dao.setWordMastery(word.id, isKnown, masteryStatus, now)
        val title = when (masteryStatus) {
            WordMastery.KNOWN -> "Đã thuộc \"${word.english}\""
            WordMastery.UNKNOWN -> "Chưa thuộc \"${word.english}\""
            else -> "Bỏ đánh dấu \"${word.english}\""
        }
        dao.insertActivityLog(
            ActivityLogEntity(
                dateEpochDay = todayEpochDay(),
                category = ActivityCategory.VOCABULARY,
                actionTitle = title,
                detailSummary = word.vietnamese,
                itemCount = 1,
                timestamp = now
            )
        )
    }

    suspend fun moveWordToBook(wordId: Long, targetBookId: Long) {
        dao.moveWordToBook(wordId, targetBookId)
    }

    suspend fun deleteWord(word: WordEntity) {
        dao.deleteWord(word)
    }

    suspend fun restoreWord(word: WordEntity) {
        dao.insertWord(word)
    }

    suspend fun deleteWordById(wordId: Long) {
        dao.deleteWordById(wordId)
    }

    suspend fun getSnapshotOnce(): VocaBookSnapshot {
        return VocaBookSnapshot(
            shelves = dao.getShelvesOnce(),
            books = dao.getBooksOnce(),
            words = dao.getAllWordsOnce(),
            logs = dao.getActivityLogsOnce()
        )
    }

    suspend fun findWordById(wordId: Long): WordEntity? =
        dao.getAllWordsOnce().find { it.id == wordId }

    suspend fun findBookById(bookId: Long): BookEntity? =
        dao.getBooksOnce().find { it.id == bookId }

    suspend fun recordWordPracticeResult(wordId: Long, isCorrect: Boolean, autoMarkKnown: Boolean) {
        val all = dao.getAllWordsOnce()
        val existing = all.find { it.id == wordId } ?: return
        val newMastery = if (autoMarkKnown) {
            if (isCorrect) WordMastery.KNOWN else WordMastery.UNKNOWN
        } else {
            existing.masteryStatus
        }
        val newKnown = newMastery == WordMastery.KNOWN
        dao.recordWordReview(
            wordId = wordId,
            correctDelta = if (isCorrect) 1 else 0,
            isKnown = newKnown,
            masteryStatus = newMastery
        )
    }

    suspend fun recordPracticeBatchResults(results: Map<Long, Boolean>) {
        if (results.isEmpty()) return
        val existingIds = dao.getAllWordsOnce().map { it.id }.toHashSet()
        results.forEach { (wordId, isCorrect) ->
            if (wordId in existingIds) {
                val newMastery = if (isCorrect) WordMastery.KNOWN else WordMastery.UNKNOWN
                dao.recordWordReview(
                    wordId = wordId,
                    correctDelta = if (isCorrect) 1 else 0,
                    isKnown = isCorrect,
                    masteryStatus = newMastery
                )
            }
        }
    }

    suspend fun logPracticeSession(
        exerciseTitle: String,
        correctCount: Int,
        totalCount: Int
    ) {
        val accuracy = if (totalCount > 0) ((correctCount * 100f) / totalCount).toInt() else 0
        dao.insertActivityLog(
            ActivityLogEntity(
                dateEpochDay = todayEpochDay(),
                category = ActivityCategory.EXERCISE,
                actionTitle = exerciseTitle,
                detailSummary = "Đúng $correctCount/$totalCount câu ($accuracy%)",
                itemCount = totalCount,
                accuracyPercent = accuracy,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    suspend fun clearAllActivityLogs() {
        dao.clearActivityLogs()
    }

    suspend fun exportJson(): String {
        return syncManager.exportToJson(
            shelves = dao.getShelvesOnce(),
            books = dao.getBooksOnce(),
            words = dao.getAllWordsOnce(),
            logs = dao.getActivityLogsOnce()
        )
    }

    suspend fun exportCsv(): String {
        return syncManager.exportToCsv(
            shelves = dao.getShelvesOnce(),
            books = dao.getBooksOnce(),
            words = dao.getAllWordsOnce()
        )
    }

    suspend fun importRows(rows: List<ImportedWordRow>, sourceLabel: String): Int {
        var importedCount = 0
        val shelfCache = mutableMapOf<String, Long>()
        val bookCache = mutableMapOf<Pair<Long, String>, Long>()

        for (row in rows) {
            if (row.english.isBlank()) continue
            val shelfKey = row.shelfName.trim().ifEmpty { "Tủ mặc định" }
            val shelfId = shelfCache[shelfKey.lowercase()] ?: run {
                val existing = dao.findShelfByName(shelfKey)
                val id = existing?.id ?: dao.insertShelf(
                    BookshelfEntity(
                        name = shelfKey,
                        isExpanded = true,
                        sortOrder = dao.getShelvesOnce().size
                    )
                )
                shelfCache[shelfKey.lowercase()] = id
                id
            }

            val bookKeyTitle = row.bookTitle.trim().ifEmpty { "Từ vựng chung" }
            val bookId = bookCache[shelfId to bookKeyTitle.lowercase()] ?: run {
                val existing = dao.findBookInShelf(shelfId, bookKeyTitle)
                val id = existing?.id ?: dao.insertBook(
                    BookEntity(
                        shelfId = shelfId,
                        title = bookKeyTitle,
                        accentColorKey = "cobalt",
                        sortOrder = dao.getBooksOnce().size
                    )
                )
                bookCache[shelfId to bookKeyTitle.lowercase()] = id
                id
            }

            val resolvedMastery = row.masteryStatus ?: if (row.isKnown) WordMastery.KNOWN else WordMastery.NONE
            val resolvedKnown = resolvedMastery == WordMastery.KNOWN
            val existingWord = dao.findWordInBook(bookId, row.english)
            if (existingWord != null) {
                dao.updateWord(
                    existingWord.copy(
                        vietnamese = row.vietnamese.ifBlank { existingWord.vietnamese },
                        ipa = row.ipa.ifBlank { existingWord.ipa },
                        partOfSpeech = row.partOfSpeech.ifBlank { existingWord.partOfSpeech },
                        example = row.example.ifBlank { existingWord.example },
                        exampleTranslation = row.exampleTranslation.ifBlank { existingWord.exampleTranslation },
                        isKnown = resolvedKnown,
                        masteryStatus = resolvedMastery,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            } else {
                dao.insertWord(
                    WordEntity(
                        bookId = bookId,
                        english = row.english,
                        vietnamese = row.vietnamese.ifBlank { "(Chưa có nghĩa)" },
                        ipa = row.ipa,
                        partOfSpeech = row.partOfSpeech,
                        example = row.example,
                        exampleTranslation = row.exampleTranslation,
                        isKnown = resolvedKnown,
                        masteryStatus = resolvedMastery
                    )
                )
            }
            importedCount++
        }

        if (importedCount > 0) {
            dao.insertActivityLog(
                ActivityLogEntity(
                    dateEpochDay = todayEpochDay(),
                    category = ActivityCategory.VOCABULARY,
                    actionTitle = "Nhập $importedCount từ ($sourceLabel)",
                    detailSummary = "Đã đồng bộ vào tủ từ vựng cục bộ",
                    itemCount = importedCount,
                    timestamp = System.currentTimeMillis()
                )
            )
        }
        return importedCount
    }

    suspend fun importJsonBackup(jsonText: String): Int {
        val payload = syncManager.parseJsonBackup(jsonText)
        val count = importRows(payload.rows, "JSON")
        payload.logs.forEach { dao.insertActivityLog(it) }
        return count
    }

    suspend fun importCsvText(csvText: String): Int {
        val rows = syncManager.parseCsv(csvText)
        return importRows(rows, "CSV")
    }

    suspend fun importExcelBytes(bytes: ByteArray, fileName: String): Int {
        val rows = syncManager.parseExcelBytes(bytes, fileName)
        return importRows(rows, "Excel")
    }

    suspend fun importFromPublicGoogleSheet(url: String): Int {
        val rows = syncManager.fetchPublicGoogleSheet(url)
        return importRows(rows, "Google Sheet")
    }

    suspend fun testAppsScriptConnection(url: String): String {
        return syncManager.testAppsScriptConnection(url)
    }

    suspend fun pushToAppsScript(url: String): String {
        return syncManager.pushToAppsScript(
            scriptUrl = url,
            shelves = dao.getShelvesOnce(),
            books = dao.getBooksOnce(),
            words = dao.getAllWordsOnce(),
            logs = dao.getActivityLogsOnce()
        )
    }

    suspend fun pullFromAppsScript(url: String): Int {
        val payload = syncManager.pullFromAppsScript(url)
        return importRows(payload.rows, "Apps Script")
    }

    /**
     * Imports the bundled 5,000 common English words grouped by themed shelves and books
     * (50-100 words per book), skipping duplicates and preserving all existing user words.
     */
    suspend fun importStarterDictionaryBundle(
        entries: List<com.example.data.service.StarterWordEntry>,
        onProgress: (processed: Int, total: Int, currentShelf: String) -> Unit
    ): Pair<Int, Int> {
        if (entries.isEmpty()) return 0 to 0
        val total = entries.size
        var processed = 0
        var addedWords = 0
        var addedBooks = 0
        val now = System.currentTimeMillis()
        var shelfSortBase = dao.getShelvesOnce().size

        val byShelf = entries.groupBy { it.shelfName }
        var shelfIdx = 0
        var bookSeq = 0
        for ((shelfName, shelfEntries) in byShelf) {
            onProgress(processed, total, shelfName)
            val byBook = shelfEntries.groupBy { it.bookTitle }
            val bookGroups = ArrayList<Pair<BookEntity, List<WordEntity>>>(byBook.size)
            var shelfProcessedOffset = processed
            for ((bookTitle, bookEntries) in byBook) {
                bookSeq++
                val bookTemplate = BookEntity(
                    shelfId = 0L,
                    title = bookTitle,
                    description = "${bookEntries.size} từ thông dụng • $shelfName",
                    accentColorKey = bookEntries.firstOrNull()?.accentColorKey ?: "cobalt",
                    sortOrder = 0,
                    createdAt = now + bookSeq
                )
                val wordTemplates = bookEntries.mapIndexed { idx, item ->
                    WordEntity(
                        bookId = 0L,
                        english = item.english,
                        vietnamese = item.vietnamese,
                        ipa = item.ipa,
                        partOfSpeech = item.partOfSpeech,
                        example = item.example,
                        isKnown = false,
                        createdAt = now - (total - shelfProcessedOffset - idx),
                        updatedAt = now
                    )
                }
                bookGroups.add(bookTemplate to wordTemplates)
                shelfProcessedOffset += bookEntries.size
            }
            val (shelfAddedWords, shelfAddedBooks) = dao.insertBooksAndWordsForShelf(
                shelfName = shelfName,
                shelfExpanded = (shelfIdx == 0),
                shelfSortOrder = shelfSortBase++,
                shelfCreatedAt = now + shelfIdx,
                bookGroups = bookGroups
            )
            addedWords += shelfAddedWords
            addedBooks += shelfAddedBooks
            shelfIdx++
            processed += shelfEntries.size
            onProgress(processed, total, shelfName)
        }

        if (addedWords > 0) {
            dao.insertActivityLog(
                ActivityLogEntity(
                    dateEpochDay = todayEpochDay(),
                    category = ActivityCategory.VOCABULARY,
                    actionTitle = "Nạp bộ 5.000 từ thông dụng",
                    detailSummary = "Thêm mới $addedWords từ • ${byShelf.size} tủ chủ đề",
                    itemCount = addedWords,
                    timestamp = System.currentTimeMillis()
                )
            )
        }
        return addedWords to addedBooks
    }

    companion object {
        fun todayEpochDay(): Long {
            val cal = Calendar.getInstance()
            val offsetMs = TimeZone.getDefault().getOffset(cal.timeInMillis)
            return (cal.timeInMillis + offsetMs) / 86_400_000L
        }

        fun epochDayFor(year: Int, monthZeroBased: Int, dayOfMonth: Int): Long {
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, monthZeroBased)
                set(Calendar.DAY_OF_MONTH, dayOfMonth)
                set(Calendar.HOUR_OF_DAY, 12)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val offsetMs = TimeZone.getDefault().getOffset(cal.timeInMillis)
            return (cal.timeInMillis + offsetMs) / 86_400_000L
        }
    }
}
