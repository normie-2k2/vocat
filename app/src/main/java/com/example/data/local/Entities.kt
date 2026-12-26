package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "bookshelves")
data class BookshelfEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val isExpanded: Boolean = true,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "books",
    foreignKeys = [
        ForeignKey(
            entity = BookshelfEntity::class,
            parentColumns = ["id"],
            childColumns = ["shelfId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["shelfId"])]
)
data class BookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val shelfId: Long,
    val title: String,
    val description: String = "",
    val accentColorKey: String = "cobalt",
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "words",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["bookId"])]
)
data class WordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val english: String,
    val vietnamese: String,
    val ipa: String = "",
    val partOfSpeech: String = "",
    val example: String = "",
    val isKnown: Boolean = false,
    val reviewCount: Int = 0,
    val correctCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "activity_logs",
    indices = [Index(value = ["dateEpochDay"]), Index(value = ["category"])]
)
data class ActivityLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val category: String, // "VOCABULARY" or "EXERCISE"
    val actionTitle: String,
    val detailSummary: String,
    val itemCount: Int = 1,
    val accuracyPercent: Int? = null,
    val timestamp: Long = System.currentTimeMillis()
)

object ActivityCategory {
    const val VOCABULARY = "VOCABULARY"
    const val EXERCISE = "EXERCISE"
}

data class BookWithStats(
    val book: BookEntity,
    val shelfName: String,
    val totalWords: Int,
    val knownWords: Int
) {
    val unknownWords: Int get() = (totalWords - knownWords).coerceAtLeast(0)
    val masteryFraction: Float get() = if (totalWords == 0) 0f else knownWords.toFloat() / totalWords
}

data class ShelfWithBooks(
    val shelf: BookshelfEntity,
    val books: List<BookWithStats>
) {
    val totalWords: Int get() = books.sumOf { it.totalWords }
    val knownWords: Int get() = books.sumOf { it.knownWords }
}

enum class ShelfLayoutMode(val key: String, val displayName: String) {
    GRID("grid", "Dạng lưới"),
    LIST("list", "Dạng danh sách");

    companion object {
        fun fromKey(key: String?): ShelfLayoutMode =
            entries.find { it.key == key } ?: GRID
    }
}

enum class TtsAccent(val key: String, val displayName: String, val languageTag: String) {
    US("us", "Anh - Mỹ (US)", "en-US"),
    UK("uk", "Anh - Anh (UK)", "en-GB"),
    AU("au", "Anh - Úc (AU)", "en-AU");

    companion object {
        fun fromKey(key: String?): TtsAccent =
            entries.find { it.key == key } ?: US
    }
}

enum class PracticeType(
    val key: String,
    val title: String,
    val subtitle: String,
    val badge: String
) {
    FLASHCARD(
        key = "flashcard",
        title = "Thẻ ghi nhớ",
        subtitle = "Lật thẻ ghi nhớ nhanh, đánh dấu từ đã biết hoặc cần ôn lại",
        badge = "Lật thẻ"
    ),
    MULTIPLE_CHOICE(
        key = "multiple_choice",
        title = "Trắc nghiệm",
        subtitle = "Chọn đáp án đúng trong 4 phương án kiểm tra phản xạ từ vựng",
        badge = "4 đáp án"
    ),
    DICTATION(
        key = "dictation",
        title = "Nghe chép chính tả",
        subtitle = "Nghe phát âm chuẩn và gõ chính xác từng chữ cái tiếng Anh",
        badge = "Luyện nghe"
    ),
    READING_CLOZE(
        key = "reading_cloze",
        title = "Đọc & hoàn thành đoạn văn",
        subtitle = "Đọc đoạn văn ngữ cảnh và điền đúng từ vựng vào chỗ trống",
        badge = "Đọc hiểu"
    )
}

enum class TestTarget(val label: String) {
    WORD_TO_MEANING("Kiểm tra nghĩa (EN → VI)"),
    MEANING_TO_WORD("Kiểm tra từ vựng (VI → EN)")
}

enum class WordFilterMode(val label: String) {
    ALL("Tất cả từ"),
    UNKNOWN_ONLY("Chỉ từ chưa biết"),
    KNOWN_ONLY("Chỉ từ đã biết")
}

enum class WordSortOrder(val label: String) {
    RANDOM("Ngẫu nhiên"),
    NEWEST("Mới nhất trước"),
    OLDEST("Cũ nhất trước"),
    ALPHABETICAL("Thứ tự A → Z")
}

data class PracticeConfig(
    val practiceType: PracticeType,
    val selectedBookIds: Set<Long>,
    val selectedWordIds: Set<Long> = emptySet(), // empty = all words matching filter in selected books
    val testTarget: TestTarget = TestTarget.WORD_TO_MEANING,
    val filterMode: WordFilterMode = WordFilterMode.ALL,
    val sortOrder: WordSortOrder = WordSortOrder.RANDOM,
    val autoMarkKnown: Boolean = true,
    val questionLimit: Int = 15,
    // View options
    val showEnglish: Boolean = true,
    val showVietnamese: Boolean = true,
    val showIpa: Boolean = true,
    val showExample: Boolean = true,
    // Voice options
    val autoPlayVoice: Boolean = true,
    val ttsAccent: TtsAccent = TtsAccent.US,
    val speechRate: Float = 1.0f,
    val pitch: Float = 1.0f
)
