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

object WordMastery {
    const val NONE = 0
    const val KNOWN = 1
    const val UNKNOWN = 2

    fun next(current: Int): Int = when (current) {
        NONE -> KNOWN
        KNOWN -> UNKNOWN
        else -> NONE
    }
}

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
    val exampleTranslation: String = "",
    val isKnown: Boolean = false,
    val masteryStatus: Int = WordMastery.NONE,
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
    ),
    CAMPFIRE_GAME(
        key = "campfire_game",
        title = "Giữ lửa đêm sao",
        subtitle = "Gõ đúng bắn củi nuôi lửa dưới cơn mưa đêm sao, tránh sét đánh",
        badge = "Trò chơi"
    );

    companion object {
        fun fromKey(key: String?): PracticeType =
            entries.find { it.key == key } ?: FLASHCARD
    }
}

enum class TestTarget(val label: String) {
    WORD_TO_MEANING("Anh → Việt"),
    MEANING_TO_WORD("Việt → Anh"),
    MIXED("Trộn cả hai");

    companion object {
        fun fromName(name: String?): TestTarget =
            entries.find { it.name == name } ?: WORD_TO_MEANING
    }
}

enum class WordFilterMode(val label: String) {
    ALL("Tất cả từ"),
    UNKNOWN_ONLY("Chỉ từ chưa biết"),
    KNOWN_ONLY("Chỉ từ đã biết");

    companion object {
        fun fromName(name: String?): WordFilterMode =
            entries.find { it.name == name } ?: ALL
    }
}

enum class WordSortOrder(val label: String) {
    RANDOM("Ngẫu nhiên"),
    NEWEST("Mới nhất trước"),
    OLDEST("Cũ nhất trước"),
    ALPHABETICAL("Thứ tự A → Z");

    companion object {
        fun fromName(name: String?): WordSortOrder =
            entries.find { it.name == name } ?: RANDOM
    }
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

data class SavedPracticeDraft(
    val config: PracticeConfig,
    val wordIds: List<Long>,
    val currentIndex: Int = 0,
    val correctCount: Int = 0,
    val clozeAnswers: Map<Int, String> = emptyMap(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val totalCount: Int get() = wordIds.size

    fun toJson(): String {
        val obj = org.json.JSONObject()
        obj.put("practiceType", config.practiceType.key)
        obj.put("selectedBookIds", org.json.JSONArray(config.selectedBookIds.toList()))
        obj.put("selectedWordIds", org.json.JSONArray(config.selectedWordIds.toList()))
        obj.put("testTarget", config.testTarget.name)
        obj.put("filterMode", config.filterMode.name)
        obj.put("sortOrder", config.sortOrder.name)
        obj.put("autoMarkKnown", config.autoMarkKnown)
        obj.put("questionLimit", config.questionLimit)
        obj.put("showEnglish", config.showEnglish)
        obj.put("showVietnamese", config.showVietnamese)
        obj.put("showIpa", config.showIpa)
        obj.put("showExample", config.showExample)
        obj.put("autoPlayVoice", config.autoPlayVoice)
        obj.put("ttsAccent", config.ttsAccent.key)
        obj.put("speechRate", config.speechRate.toDouble())
        obj.put("pitch", config.pitch.toDouble())
        obj.put("wordIds", org.json.JSONArray(wordIds))
        obj.put("currentIndex", currentIndex)
        obj.put("correctCount", correctCount)
        val clozeObj = org.json.JSONObject()
        clozeAnswers.forEach { (k, v) -> clozeObj.put(k.toString(), v) }
        obj.put("clozeAnswers", clozeObj)
        obj.put("updatedAt", updatedAt)
        return obj.toString()
    }

    companion object {
        fun fromJson(raw: String): SavedPracticeDraft? {
            if (raw.isBlank()) return null
            return try {
                val obj = org.json.JSONObject(raw)
                val wordIdsArr = obj.optJSONArray("wordIds") ?: return null
                val wordIds = mutableListOf<Long>()
                for (i in 0 until wordIdsArr.length()) {
                    wordIds.add(wordIdsArr.optLong(i))
                }
                if (wordIds.isEmpty()) return null

                val bookIds = mutableSetOf<Long>()
                obj.optJSONArray("selectedBookIds")?.let { arr ->
                    for (i in 0 until arr.length()) bookIds.add(arr.optLong(i))
                }
                val selWordIds = mutableSetOf<Long>()
                obj.optJSONArray("selectedWordIds")?.let { arr ->
                    for (i in 0 until arr.length()) selWordIds.add(arr.optLong(i))
                }
                val clozeMap = mutableMapOf<Int, String>()
                obj.optJSONObject("clozeAnswers")?.let { cObj ->
                    val keys = cObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        k.toIntOrNull()?.let { idx -> clozeMap[idx] = cObj.optString(k, "") }
                    }
                }
                val cfg = PracticeConfig(
                    practiceType = PracticeType.fromKey(obj.optString("practiceType")),
                    selectedBookIds = bookIds,
                    selectedWordIds = selWordIds,
                    testTarget = TestTarget.fromName(obj.optString("testTarget")),
                    filterMode = WordFilterMode.fromName(obj.optString("filterMode")),
                    sortOrder = WordSortOrder.fromName(obj.optString("sortOrder")),
                    autoMarkKnown = obj.optBoolean("autoMarkKnown", true),
                    questionLimit = obj.optInt("questionLimit", wordIds.size),
                    showEnglish = obj.optBoolean("showEnglish", true),
                    showVietnamese = obj.optBoolean("showVietnamese", true),
                    showIpa = obj.optBoolean("showIpa", true),
                    showExample = obj.optBoolean("showExample", true),
                    autoPlayVoice = obj.optBoolean("autoPlayVoice", true),
                    ttsAccent = TtsAccent.fromKey(obj.optString("ttsAccent")),
                    speechRate = obj.optDouble("speechRate", 1.0).toFloat(),
                    pitch = obj.optDouble("pitch", 1.0).toFloat()
                )
                SavedPracticeDraft(
                    config = cfg,
                    wordIds = wordIds,
                    currentIndex = obj.optInt("currentIndex", 0).coerceIn(0, (wordIds.size - 1).coerceAtLeast(0)),
                    correctCount = obj.optInt("correctCount", 0).coerceAtLeast(0),
                    clozeAnswers = clozeMap,
                    updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                )
            } catch (_: Exception) {
                null
            }
        }
    }
}
