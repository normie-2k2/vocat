package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VocaBookDao {
    // Bookshelves
    @Query("SELECT * FROM bookshelves ORDER BY sortOrder ASC, createdAt ASC")
    fun observeShelves(): Flow<List<BookshelfEntity>>

    @Query("SELECT * FROM bookshelves ORDER BY sortOrder ASC, createdAt ASC")
    suspend fun getShelvesOnce(): List<BookshelfEntity>

    @Query("SELECT * FROM bookshelves WHERE LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun findShelfByName(name: String): BookshelfEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShelf(shelf: BookshelfEntity): Long

    @Update
    suspend fun updateShelf(shelf: BookshelfEntity)

    @Query("UPDATE bookshelves SET isExpanded = :expanded WHERE id = :shelfId")
    suspend fun setShelfExpanded(shelfId: Long, expanded: Boolean)

    @Query("UPDATE bookshelves SET name = :name WHERE id = :shelfId")
    suspend fun renameShelf(shelfId: Long, name: String)

    @Query("DELETE FROM bookshelves WHERE id = :shelfId")
    suspend fun deleteShelf(shelfId: Long)

    // Books
    @Query("SELECT * FROM books ORDER BY sortOrder ASC, createdAt ASC")
    fun observeBooks(): Flow<List<BookEntity>>

    @Query("SELECT * FROM books ORDER BY sortOrder ASC, createdAt ASC")
    suspend fun getBooksOnce(): List<BookEntity>

    @Query("SELECT * FROM books WHERE shelfId = :shelfId AND LOWER(title) = LOWER(:title) LIMIT 1")
    suspend fun findBookInShelf(shelfId: Long, title: String): BookEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBook(book: BookEntity): Long

    @Update
    suspend fun updateBook(book: BookEntity)

    @Query("UPDATE books SET shelfId = :targetShelfId WHERE id = :bookId")
    suspend fun moveBookToShelf(bookId: Long, targetShelfId: Long)

    @Query("DELETE FROM books WHERE id = :bookId")
    suspend fun deleteBook(bookId: Long)

    // Words
    @Query("SELECT * FROM words ORDER BY createdAt DESC")
    fun observeAllWords(): Flow<List<WordEntity>>

    @Query("SELECT * FROM words ORDER BY createdAt DESC")
    suspend fun getAllWordsOnce(): List<WordEntity>

    @Query("SELECT * FROM words WHERE bookId = :bookId ORDER BY createdAt DESC")
    fun observeWordsByBook(bookId: Long): Flow<List<WordEntity>>

    @Query("SELECT * FROM words WHERE bookId = :bookId AND LOWER(english) = LOWER(:english) LIMIT 1")
    suspend fun findWordInBook(bookId: Long, english: String): WordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWord(word: WordEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertWordsBatch(words: List<WordEntity>)

    @Query("SELECT LOWER(english) FROM words WHERE bookId = :bookId")
    suspend fun getLowercaseEnglishInBook(bookId: Long): List<String>

    @Transaction
    suspend fun insertBooksAndWordsForShelf(
        shelfName: String,
        shelfExpanded: Boolean,
        shelfSortOrder: Int,
        shelfCreatedAt: Long,
        bookGroups: List<Pair<BookEntity, List<WordEntity>>>
    ): Pair<Int, Int> {
        val existingShelf = findShelfByName(shelfName)
        val shelfId = existingShelf?.id ?: insertShelf(
            BookshelfEntity(
                name = shelfName,
                isExpanded = shelfExpanded,
                sortOrder = shelfSortOrder,
                createdAt = shelfCreatedAt
            )
        )
        var addedBooks = 0
        var addedWords = 0
        var bookSortBase = getBooksOnce().count { it.shelfId == shelfId }
        for ((bookTemplate, wordTemplates) in bookGroups) {
            val existingBook = findBookInShelf(shelfId, bookTemplate.title)
            val bookId = existingBook?.id ?: run {
                addedBooks++
                insertBook(
                    bookTemplate.copy(
                        shelfId = shelfId,
                        sortOrder = bookSortBase++
                    )
                )
            }
            val existingLower = getLowercaseEnglishInBook(bookId).toHashSet()
            val toInsert = ArrayList<WordEntity>(wordTemplates.size)
            for (w in wordTemplates) {
                if (existingLower.add(w.english.lowercase())) {
                    toInsert.add(w.copy(bookId = bookId))
                }
            }
            if (toInsert.isNotEmpty()) {
                insertWordsBatch(toInsert)
                addedWords += toInsert.size
            }
        }
        return addedWords to addedBooks
    }

    @Update
    suspend fun updateWord(word: WordEntity)

    @Query("UPDATE words SET isKnown = :isKnown, masteryStatus = :masteryStatus, updatedAt = :updatedAt WHERE id = :wordId")
    suspend fun setWordMastery(
        wordId: Long,
        isKnown: Boolean,
        masteryStatus: Int,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("UPDATE words SET bookId = :targetBookId, updatedAt = :updatedAt WHERE id = :wordId")
    suspend fun moveWordToBook(wordId: Long, targetBookId: Long, updatedAt: Long = System.currentTimeMillis())

    @Query(
        "UPDATE words SET reviewCount = reviewCount + 1, " +
            "correctCount = correctCount + :correctDelta, " +
            "isKnown = :isKnown, masteryStatus = :masteryStatus, updatedAt = :updatedAt WHERE id = :wordId"
    )
    suspend fun recordWordReview(
        wordId: Long,
        correctDelta: Int,
        isKnown: Boolean,
        masteryStatus: Int,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Delete
    suspend fun deleteWord(word: WordEntity)

    @Query("DELETE FROM words WHERE id = :wordId")
    suspend fun deleteWordById(wordId: Long)

    // Activity Logs
    @Query("SELECT * FROM activity_logs ORDER BY timestamp DESC")
    fun observeActivityLogs(): Flow<List<ActivityLogEntity>>

    @Query("SELECT * FROM activity_logs ORDER BY timestamp DESC")
    suspend fun getActivityLogsOnce(): List<ActivityLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivityLog(log: ActivityLogEntity): Long

    // Clear all (for full restore if needed)
    @Query("DELETE FROM words")
    suspend fun clearWords()

    @Query("DELETE FROM books")
    suspend fun clearBooks()

    @Query("DELETE FROM bookshelves")
    suspend fun clearShelves()

    @Query("DELETE FROM activity_logs")
    suspend fun clearActivityLogs()
}
