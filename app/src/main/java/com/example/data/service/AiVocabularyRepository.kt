package com.example.data.service

import android.util.Log
import com.example.data.local.WordEntity
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class WordSuggestionResult(
    val english: String,
    val ipa: String,
    val partOfSpeech: String,
    val meanings: List<String>,
    val example: String,
    val exampleTranslation: String = "",
    val isFromGoogleTranslate: Boolean = false,
    val isFromOfflineDictionary: Boolean = false,
    val notice: String? = null
)

data class ClozeBlank(
    val index: Int, // 1-based
    val wordId: Long,
    val answerEnglish: String,
    val hintVietnamese: String,
    val ipa: String
)

data class ClozePassageResult(
    val title: String,
    val segments: List<String>, // segments.size == blanks.size + 1
    val blanks: List<ClozeBlank>,
    val vietnameseSummary: String,
    val vietnameseSegments: List<String> = emptyList(), // mirrors segments for full passage translation
    val vietnameseTranslation: String = "", // full natural Vietnamese translation (supports {{n}} inline markers)
    val wordBank: List<String>,
    val isAiGenerated: Boolean = false,
    val notice: String? = null
)

interface AiVocabularyRepository {
    suspend fun suggestWordDetails(english: String): WordSuggestionResult
    suspend fun translateExampleSentence(sentence: String): String
    suspend fun generateClozePassage(words: List<WordEntity>): ClozePassageResult
}

/**
 * Vocabulary suggestion & cloze repository backed by live Google Translate (EN -> VI)
 * + Free Dictionary IPA lookup, with instant offline dictionary fallback when offline.
 */
class LocalSampleAiVocabularyRepository(
    private val googleTranslateService: GoogleTranslateService = GoogleTranslateService(),
    private val starterDictionaryManager: StarterDictionaryManager? = null
) : AiVocabularyRepository {

    private fun safeMorphologicalCandidates(word: String): List<String> {
        val candidates = linkedSetOf(word)
        if (word.contains(' ') || word.length < 4) return candidates.toList()
        if (word.endsWith("ies") && word.length > 4) candidates.add(word.dropLast(3) + "y")
        if (word.endsWith("es") && word.length > 4) candidates.add(word.dropLast(2))
        if (word.endsWith("s") && !word.endsWith("ss") && word.length > 3) candidates.add(word.dropLast(1))
        if (word.endsWith("ied") && word.length > 4) candidates.add(word.dropLast(3) + "y")
        if (word.endsWith("ed") && word.length > 4) {
            candidates.add(word.dropLast(2))
            candidates.add(word.dropLast(1))
        }
        if (word.endsWith("ing") && word.length > 5) {
            val base = word.dropLast(3)
            candidates.add(base)
            candidates.add(base + "e")
            if (base.length >= 3 && base.last() == base[base.length - 2]) {
                candidates.add(base.dropLast(1))
            }
        }
        if (word.endsWith("er") && word.length > 4) {
            candidates.add(word.dropLast(2))
            candidates.add(word.dropLast(1))
        }
        if (word.endsWith("est") && word.length > 5) {
            candidates.add(word.dropLast(3))
            candidates.add(word.dropLast(2))
        }
        return candidates.toList()
    }

    private suspend fun lookupOfflineEntry(normalized: String): DictEntry? {
        for (candidate in safeMorphologicalCandidates(normalized)) {
            OFFLINE_DICTIONARY[candidate]?.let { return it }
            val bundleMatch = runCatching { starterDictionaryManager?.lookupOffline(candidate) }.getOrNull()
            if (bundleMatch != null) {
                return DictEntry(
                    ipa = bundleMatch.ipa,
                    pos = bundleMatch.partOfSpeech,
                    meanings = bundleMatch.vietnamese
                        .split(',', ';')
                        .map { m -> m.trim() }
                        .filter { m -> m.isNotEmpty() },
                    example = bundleMatch.example
                )
            }
        }
        return null
    }

    override suspend fun suggestWordDetails(english: String): WordSuggestionResult {
        val trimmed = english.trim()
        val normalized = trimmed.lowercase()
        if (normalized.isEmpty()) {
            return WordSuggestionResult(
                english = "",
                ipa = "",
                partOfSpeech = "",
                meanings = emptyList(),
                example = "",
                isFromOfflineDictionary = false
            )
        }

        val offlineMatch = lookupOfflineEntry(normalized)

        // Try live translation (Google Translate + MyMemory fallback) + Dictionary IPA
        val liveLookup = runCatching {
            googleTranslateService.lookupEnglishToVietnamese(trimmed)
        }.getOrNull()

        val mergedMeanings = mutableListOf<String>()
        val seenLower = hashSetOf<String>()
        fun addMeaning(raw: String) {
            raw.split(',', ';')
                .map { it.trim() }
                .forEach { piece ->
                    if (piece.isNotEmpty() && !piece.equals(trimmed, ignoreCase = true)) {
                        if (seenLower.add(piece.lowercase())) {
                            mergedMeanings.add(piece)
                        }
                    }
                }
        }

        liveLookup?.allMeanings?.forEach { addMeaning(it) }
        offlineMatch?.meanings?.forEach { addMeaning(it) }

        if (mergedMeanings.isNotEmpty()) {
            val resolvedExample = liveLookup?.example?.ifBlank { offlineMatch?.example.orEmpty() }
                ?: offlineMatch?.example.orEmpty()
            val resolvedExampleVi = when {
                !liveLookup?.exampleTranslation.isNullOrBlank() -> liveLookup!!.exampleTranslation
                resolvedExample.isNotBlank() -> googleTranslateService.translateSentenceToVietnamese(resolvedExample)
                else -> ""
            }

            return WordSuggestionResult(
                english = trimmed,
                ipa = liveLookup?.ipa?.ifBlank { offlineMatch?.ipa.orEmpty() }
                    ?.ifBlank { buildApproximateIpa(normalized) }
                    ?: (offlineMatch?.ipa ?: buildApproximateIpa(normalized)),
                partOfSpeech = liveLookup?.partOfSpeech?.ifBlank { offlineMatch?.pos.orEmpty() }
                    ?.ifBlank { guessPartOfSpeech(normalized) }
                    ?: (offlineMatch?.pos ?: guessPartOfSpeech(normalized)),
                meanings = mergedMeanings.take(8),
                example = resolvedExample,
                exampleTranslation = resolvedExampleVi,
                isFromGoogleTranslate = liveLookup != null && liveLookup.allMeanings.isNotEmpty(),
                isFromOfflineDictionary = offlineMatch != null
            )
        }

        return WordSuggestionResult(
            english = trimmed,
            ipa = liveLookup?.ipa?.ifBlank { buildApproximateIpa(normalized) } ?: buildApproximateIpa(normalized),
            partOfSpeech = liveLookup?.partOfSpeech?.ifBlank { guessPartOfSpeech(normalized) } ?: guessPartOfSpeech(normalized),
            meanings = emptyList(),
            example = liveLookup?.example.orEmpty(),
            exampleTranslation = liveLookup?.exampleTranslation.orEmpty(),
            isFromGoogleTranslate = false,
            isFromOfflineDictionary = false,
            notice = "Chưa tìm thấy nghĩa gợi ý cho \"$trimmed\"."
        )
    }

    override suspend fun translateExampleSentence(sentence: String): String {
        return googleTranslateService.translateSentenceToVietnamese(sentence)
    }

    private val clozePassageSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(
                description = "A concise, natural English title for the short passage."
            ),
            "englishPassage" to Schema.string(
                description = "A meaningful, cohesive, grammatically accurate English paragraph containing every target vocabulary word in its exact given form, where each target word is replaced by its numbered placeholder {{1}}, {{2}}, ... {{N}}."
            ),
            "vietnameseTranslation" to Schema.string(
                description = "A complete, fluent, natural, accurate Vietnamese translation of the ENTIRE completed English paragraph (with every target word translated naturally into Vietnamese in context; DO NOT include {{1}} placeholders, brackets, or untranslated English target words)."
            ),
            "blankHints" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "slot" to Schema.integer(description = "The 1-based placeholder number from the input vocabulary list (e.g. 1, 2, 3)."),
                        "vietnamese" to Schema.string(description = "Short, accurate contextual Vietnamese meaning of this target word in the passage.")
                    )
                ),
                description = "Contextual Vietnamese meaning for each numbered vocabulary slot."
            )
        ),
        optionalProperties = listOf("blankHints")
    )

    private val clozeSystemInstruction = content {
        text(
            """
            You are an expert English-Vietnamese language teacher creating fill-in-the-blank (cloze) reading passages for Vietnamese learners.
            Follow these rules strictly:
            1. Write ONE cohesive, meaningful, natural, and strictly grammatically correct English paragraph (3 to 6 sentences) about a realistic everyday topic or short story.
            2. Every target word MUST fit naturally and grammatically in its EXACT given form and spelling (do NOT require conjugation, pluralization, or changing spelling; design each sentence so the exact given form is 100% grammatically right).
            3. In englishPassage, replace each target word with its exact numbered placeholder {{1}}, {{2}}, ..., {{N}} matching its number in the input list. Use each placeholder exactly once. Never leave the raw English target word next to its placeholder.
            4. In vietnameseTranslation, write a COMPLETE, smooth, natural, faithful Vietnamese translation of the ENTIRE completed English paragraph (after mentally filling in all target words). NEVER put {{1}}, {{2}}, brackets, blank lines, or raw English target words inside vietnameseTranslation. Every sentence in englishPassage MUST be accurately translated in vietnameseTranslation.
            5. In blankHints, provide the short contextual Vietnamese meaning for each numbered slot {"slot": k, "vietnamese": "..."}.
            """.trimIndent()
        )
    }

    private fun clozeGenerationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = clozePassageSchema
        maxOutputTokens = 4096
        temperature = 0.7f
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryClozeModel: GenerativeModel by lazy {
        // gemini-4-hydrogen requires ThinkingLevel.LOW or higher (MINIMAL throws HTTP 400).
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = clozeGenerationConfig(ThinkingLevel.LOW),
            systemInstruction = clozeSystemInstruction
        )
    }

    private val fallbackClozeModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = clozeGenerationConfig(ThinkingLevel.MINIMAL),
            systemInstruction = clozeSystemInstruction
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runClozeWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryClozeModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_TAG, "Primary Gemini model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(AI_TAG, "Primary Gemini model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackClozeModel) }
    }

    override suspend fun generateClozePassage(words: List<WordEntity>): ClozePassageResult {
        val selected = words.take(8)
        if (selected.isEmpty()) {
            return ClozePassageResult(
                title = "Đoạn văn luyện tập",
                segments = listOf("Hãy thêm ít nhất một từ vựng vào sách để bắt đầu bài đọc điền từ."),
                blanks = emptyList(),
                vietnameseSummary = "",
                wordBank = emptyList()
            )
        }

        val wordListPrompt = selected.mapIndexed { idx, w ->
            val posPart = w.partOfSpeech.trim().takeIf { it.isNotEmpty() }?.let { " ($it)" }.orEmpty()
            val vnPart = w.vietnamese.trim().takeIf { it.isNotEmpty() }?.let { " — nghĩa tiếng Việt: $it" }.orEmpty()
            "{{${idx + 1}}}: \"${w.english.trim()}\"$posPart$vnPart"
        }.joinToString("\n")

        val prompt = """
            Create a natural, meaningful, grammatically correct English cloze passage using ALL ${selected.size} vocabulary items below.
            Each numbered placeholder MUST replace the EXACT English word given (same spelling, tense, and number — craft the sentence grammar to fit the exact word form naturally):

            $wordListPrompt

            Requirements:
            - Cohesive story or real-world paragraph with natural flow (3 to 6 sentences).
            - Use every placeholder {{1}} through {{${selected.size}}} exactly once in englishPassage.
            - In vietnameseTranslation, provide a COMPLETE, natural, fluent Vietnamese translation of the ENTIRE completed English passage (no {{1}} placeholders, no raw English words left untranslated).
            - In blankHints, list {"slot": number, "vietnamese": "contextual meaning"} for each slot 1..${selected.size}.
            - Return valid JSON matching the schema.
        """.trimIndent()

        val jsonString = runClozeWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        val parsed = parseGeminiClozeJson(jsonString, selected)
        if (parsed.vietnameseTranslation.isNotBlank()) {
            return parsed
        }

        // Fallback if model unexpectedly returned empty vietnameseTranslation: translate the full completed English passage
        val fullEnglish = buildString {
            parsed.segments.forEachIndexed { idx, seg ->
                append(seg)
                parsed.blanks.getOrNull(idx)?.let { append(it.answerEnglish) }
            }
        }.trim()
        val translatedFallback = runCatching {
            googleTranslateService.translateSentenceToVietnamese(fullEnglish)
        }.getOrDefault("")
        return parsed.copy(vietnameseTranslation = translatedFallback)
    }

    internal fun parseGeminiClozeJson(
        jsonString: String,
        selected: List<WordEntity>
    ): ClozePassageResult {
        if (jsonString.isBlank()) {
            throw IllegalStateException("Gemini trả về nội dung trống. Vui lòng thử lại.")
        }

        val json = JSONObject(jsonString)
        val title = json.optString("title").trim().ifBlank {
            "Reading Cloze (${selected.size} từ cần điền)"
        }
        val englishPassage = json.optString("englishPassage").trim()
        val vietnameseRaw = json.optString("vietnameseTranslation").trim()
            .ifBlank { json.optString("vietnamesePassage").trim() }

        val aiHintsByOriginalIdx = mutableMapOf<Int, String>()
        val hintsArray = json.optJSONArray("blankHints") ?: json.optJSONArray("blankVietnameseHints")
        if (hintsArray != null) {
            for (i in 0 until hintsArray.length()) {
                val obj = hintsArray.optJSONObject(i)
                if (obj != null) {
                    val slot = obj.optInt("slot", -1)
                    val vn = obj.optString("vietnamese").trim()
                        .ifBlank { obj.optString("meaning").trim() }
                    if (slot in 1..selected.size && vn.isNotEmpty()) {
                        aiHintsByOriginalIdx[slot] = vn
                    }
                } else {
                    val plain = hintsArray.optString(i).trim()
                    if (plain.isNotEmpty()) {
                        aiHintsByOriginalIdx[i + 1] = plain
                    }
                }
            }
        }

        if (englishPassage.isBlank()) {
            throw IllegalStateException("Gemini chưa tạo được đoạn văn tiếng Anh. Vui lòng thử lại.")
        }

        val markerRegex = Regex("\\{\\{\\s*(\\d+)\\s*\\}\\}|\\{\\s*(\\d+)\\s*\\}|\\[\\s*(\\d+)\\s*\\]")
        val matches = markerRegex.findAll(englishPassage).toList()

        val segments = mutableListOf<String>()
        val blanks = mutableListOf<ClozeBlank>()
        val originalToBlank = mutableMapOf<Int, ClozeBlank>()
        val usedWordIds = hashSetOf<Long>()
        val currentSegment = StringBuilder()
        var cursor = 0

        for (match in matches) {
            val origNum = (1..3).firstNotNullOfOrNull { g ->
                match.groupValues.getOrNull(g)?.takeIf { it.isNotEmpty() }?.toIntOrNull()
            }
            val word = origNum?.let { selected.getOrNull(it - 1) }

            currentSegment.append(englishPassage.substring(cursor, match.range.first))
            cursor = match.range.last + 1

            if (origNum != null && word != null && usedWordIds.add(word.id)) {
                segments.add(currentSegment.toString())
                currentSegment.clear()
                val newIdx = blanks.size + 1
                val resolvedHint = aiHintsByOriginalIdx[origNum]?.ifBlank { null }
                    ?: word.vietnamese.trim().ifBlank { word.english.trim() }
                val blank = ClozeBlank(
                    index = newIdx,
                    wordId = word.id,
                    answerEnglish = word.english.trim(),
                    hintVietnamese = resolvedHint,
                    ipa = word.ipa.trim()
                )
                blanks.add(blank)
                originalToBlank[origNum] = blank
            } else if (word != null) {
                // Duplicate marker: inline the plain word so raw {{k}} never leaks into UI
                currentSegment.append(word.english.trim())
            }
        }
        currentSegment.append(englishPassage.substring(cursor))
        segments.add(currentSegment.toString())

        if (blanks.isEmpty()) {
            throw IllegalStateException("Đoạn văn từ Gemini chưa chứa chỗ trống hợp lệ. Vui lòng thử lại.")
        }

        // Sanitize Vietnamese translation: replace any accidental {{k}}/{k}/[k] markers cleanly and fix punctuation spacing
        val cleanedVietnamese = if (vietnameseRaw.isNotBlank()) {
            val replaced = markerRegex.replace(vietnameseRaw) { m ->
                val origNum = (1..3).firstNotNullOfOrNull { g ->
                    m.groupValues.getOrNull(g)?.takeIf { it.isNotEmpty() }?.toIntOrNull()
                }
                val hint = origNum?.let { originalToBlank[it]?.hintVietnamese }
                    ?: origNum?.let { selected.getOrNull(it - 1)?.vietnamese?.trim() }
                hint.orEmpty()
            }
            replaced
                .replace(Regex("\\s{2,}"), " ")
                .replace(Regex("\\s+([,.;:!?])"), "$1")
                .trim()
        } else {
            ""
        }

        val fullEnglishCheck = buildString {
            segments.forEachIndexed { idx, seg ->
                append(seg)
                blanks.getOrNull(idx)?.let { append(it.answerEnglish) }
            }
        }.trim()
        val finalVietnamese = if (cleanedVietnamese.equals(fullEnglishCheck, ignoreCase = true)) {
            ""
        } else {
            cleanedVietnamese
        }

        val vnHints = blanks.map { "(${it.index}) ${it.hintVietnamese}" }

        return ClozePassageResult(
            title = title,
            segments = segments,
            blanks = blanks,
            vietnameseSummary = "Nghĩa các chỗ trống: ${vnHints.joinToString(" · ")}",
            vietnameseSegments = emptyList(),
            vietnameseTranslation = finalVietnamese,
            wordBank = blanks.map { it.answerEnglish }.shuffled(),
            isAiGenerated = true,
            notice = null
        )
    }

    private fun guessPartOfSpeech(word: String): String = when {
        word.endsWith("tion") || word.endsWith("ment") || word.endsWith("ness") || word.endsWith("ity") -> "n"
        word.endsWith("ly") -> "adv"
        word.endsWith("ful") || word.endsWith("less") || word.endsWith("ous") || word.endsWith("ive") || word.endsWith("able") -> "adj"
        word.endsWith("ize") || word.endsWith("ise") || word.endsWith("ate") -> "v"
        else -> "n / v"
    }

    private fun buildApproximateIpa(word: String): String {
        val clean = word.replace(Regex("[^a-z\\s-]"), "").trim()
        if (clean.isEmpty()) return ""
        return "/$clean/"
    }

    private data class DictEntry(
        val ipa: String,
        val pos: String,
        val meanings: List<String>,
        val example: String
    )

    companion object {
        private const val AI_TAG = "GeminiClozeRepo"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded"
        )

        private val OFFLINE_DICTIONARY: Map<String, DictEntry> = mapOf(
            "achieve" to DictEntry("/əˈtʃiːv/", "v", listOf("đạt được", "giành được", "hoàn thành"), "She worked hard to achieve her goals."),
            "ability" to DictEntry("/əˈbɪl.ə.ti/", "n", listOf("khả năng", "năng lực", "tài năng"), "He has the ability to explain complex ideas clearly."),
            "abundant" to DictEntry("/əˈbʌn.dənt/", "adj", listOf("dồi dào", "phong phú", "nhiều"), "The region has abundant natural resources."),
            "academic" to DictEntry("/ˌæk.əˈdem.ɪk/", "adj", listOf("học thuật", "thuộc nhà trường"), "Her academic performance improved this semester."),
            "accept" to DictEntry("/əkˈsept/", "v", listOf("chấp nhận", "đồng ý"), "Please accept my sincere apologies."),
            "access" to DictEntry("/ˈæk.ses/", "n / v", listOf("truy cập", "tiếp cận", "lối vào"), "Students have free access to the digital library."),
            "accurate" to DictEntry("/ˈæk.jə.rət/", "adj", listOf("chính xác", "đúng đắn"), "Make sure your measurements are accurate."),
            "adapt" to DictEntry("/əˈdæpt/", "v", listOf("thích nghi", "điều chỉnh"), "It takes time to adapt to a new environment."),
            "advantage" to DictEntry("/ədˈvæn.tɪdʒ/", "n", listOf("lợi thế", "ưu điểm"), "Speaking two languages is a big advantage."),
            "adventure" to DictEntry("/ədˈven.tʃər/", "n", listOf("cuộc phiêu lưu", "sự mạo hiểm"), "Their road trip was an unforgettable adventure."),
            "advice" to DictEntry("/ədˈvaɪs/", "n", listOf("lời khuyên", "sự chỉ bảo"), "Thank you for your helpful advice."),
            "affect" to DictEntry("/əˈfekt/", "v", listOf("ảnh hưởng", "tác động"), "Lack of sleep can affect your concentration."),
            "afford" to DictEntry("/əˈfɔːrd/", "v", listOf("đủ khả năng chi trả", "có đủ điều kiện"), "We can finally afford a vacation this year."),
            "ambition" to DictEntry("/æmˈbɪʃ.ən/", "n", listOf("tham vọng", "hoài bão"), "His ambition is to build his own tech startup."),
            "analyze" to DictEntry("/ˈæn.əl.aɪz/", "v", listOf("phân tích", "xem xét kỹ"), "Let's analyze the survey results together."),
            "ancient" to DictEntry("/ˈeɪn.ʃənt/", "adj", listOf("cổ đại", "lâu đời"), "We visited an ancient temple in Hue."),
            "annual" to DictEntry("/ˈæn.ju.əl/", "adj", listOf("hàng năm", "thường niên"), "The company holds an annual conference in October."),
            "anxious" to DictEntry("/ˈæŋk.ʃəs/", "adj", listOf("lo lắng", "bồn chồn"), "She felt anxious before the job interview."),
            "apple" to DictEntry("/ˈæp.əl/", "n", listOf("quả táo"), "An apple a day keeps the doctor away."),
            "appreciate" to DictEntry("/əˈpriː.ʃi.eɪt/", "v", listOf("trân trọng", "cảm kích", "đánh giá cao"), "I really appreciate your help today."),
            "approach" to DictEntry("/əˈproʊtʃ/", "n / v", listOf("tiếp cận", "phương pháp", "đến gần"), "We need a fresh approach to this problem."),
            "appropriate" to DictEntry("/əˈproʊ.pri.ət/", "adj", listOf("phù hợp", "thích đáng"), "Wear appropriate clothes for the formal meeting."),
            "architecture" to DictEntry("/ˈɑːr.kə.tek.tʃər/", "n", listOf("kiến trúc", "công trình kiến trúc"), "I love the modern architecture of this museum."),
            "arrange" to DictEntry("/əˈreɪndʒ/", "v", listOf("sắp xếp", "thu xếp", "bố trí"), "Can we arrange a meeting for Friday morning?"),
            "artificial" to DictEntry("/ˌɑːr.təˈfɪʃ.əl/", "adj", listOf("nhân tạo", "giả tạo"), "Artificial intelligence is transforming education."),
            "atmosphere" to DictEntry("/ˈæt.mə.sfɪr/", "n", listOf("bầu không khí", "khí quyển"), "The cafe has a calm and cozy atmosphere."),
            "attention" to DictEntry("/əˈten.ʃən/", "n", listOf("sự chú ý", "sự quan tâm"), "Pay close attention to the pronunciation."),
            "attitude" to DictEntry("/ˈæt.ə.tuːd/", "n", listOf("thái độ", "quan điểm"), "A positive attitude makes learning much easier."),
            "audience" to DictEntry("/ˈɑː.di.əns/", "n", listOf("khán giả", "thính giả"), "The speaker engaged the audience with humor."),
            "available" to DictEntry("/əˈveɪ.lə.bəl/", "adj", listOf("có sẵn", "rảnh rỗi"), "Is this book available at the store?"),
            "average" to DictEntry("/ˈæv.ər.ɪdʒ/", "adj / n", listOf("trung bình", "mức trung bình"), "On average, she learns ten new words a day."),
            "balance" to DictEntry("/ˈbæl.əns/", "n / v", listOf("sự cân bằng", "giữ thăng bằng"), "It is important to maintain work-life balance."),
            "beautiful" to DictEntry("/ˈbjuː.tə.fəl/", "adj", listOf("xinh đẹp", "tuyệt đẹp"), "What a beautiful sunrise over the sea!"),
            "benefit" to DictEntry("/ˈben.ə.fɪt/", "n / v", listOf("lợi ích", "hưởng lợi"), "Regular reading brings many mental benefits."),
            "book" to DictEntry("/bʊk/", "n / v", listOf("quyển sách", "đặt trước"), "This vocabulary book is neatly organized."),
            "brilliant" to DictEntry("/ˈbrɪl.jənt/", "adj", listOf("xuất sắc", "rực rỡ", "thông minh"), "That was a brilliant solution to the puzzle."),
            "budget" to DictEntry("/ˈbʌdʒ.ɪt/", "n", listOf("ngân sách", "ngân quỹ"), "We planned our monthly budget carefully."),
            "calendar" to DictEntry("/ˈkæl.ən.dər/", "n", listOf("lịch", "lịch trình"), "Mark the exam date on your calendar."),
            "calm" to DictEntry("/kɑːm/", "adj / v", listOf("bình tĩnh", "êm đềm", "làm dịu"), "Take a deep breath and stay calm."),
            "capable" to DictEntry("/ˈkeɪ.pə.bəl/", "adj", listOf("có năng lực", "có khả năng"), "You are capable of achieving great things."),
            "career" to DictEntry("/kəˈrɪr/", "n", listOf("sự nghiệp", "nghề nghiệp"), "She built a successful career in design."),
            "celebrate" to DictEntry("/ˈsel.ə.breɪt/", "v", listOf("ăn mừng", "kỷ niệm"), "Let's celebrate completing the course!"),
            "challenge" to DictEntry("/ˈtʃæl.ɪndʒ/", "n / v", listOf("thử thách", "thách thức"), "Learning a new language is a rewarding challenge."),
            "character" to DictEntry("/ˈker.ək.tər/", "n", listOf("nhân vật", "tính cách", "ký tự"), "The main character in the novel is very brave."),
            "clarity" to DictEntry("/ˈkler.ə.ti/", "n", listOf("sự rõ ràng", "sự minh bạch"), "Good notes bring clarity to your study sessions."),
            "collaborate" to DictEntry("/kəˈlæb.ə.reɪt/", "v", listOf("hợp tác", "cộng tác"), "Engineers and designers collaborate closely."),
            "comfortable" to DictEntry("/ˈkʌm.fər.tə.bəl/", "adj", listOf("thoải mái", "dễ chịu"), "I feel comfortable speaking English now."),
            "commit" to DictEntry("/kəˈmɪt/", "v", listOf("cam kết", "dành trọn tâm huyết"), "Commit to studying fifteen minutes every day."),
            "communicate" to DictEntry("/kəˈmjuː.nə.keɪt/", "v", listOf("giao tiếp", "truyền đạt"), "Clear vocabulary helps you communicate naturally."),
            "community" to DictEntry("/kəˈmjuː.nə.ti/", "n", listOf("cộng đồng", "tập thể"), "She joined an online English learning community."),
            "compare" to DictEntry("/kəmˈper/", "v", listOf("so sánh", "đối chiếu"), "Compare the two sentences to see the nuance."),
            "complex" to DictEntry("/kəmˈpleks/", "adj", listOf("phức tạp", "rắc rối"), "Break complex topics into small steps."),
            "concentrate" to DictEntry("/ˈkɑːn.sən.treɪt/", "v", listOf("tập trung", "chú tâm"), "Quiet music helps me concentrate better."),
            "concept" to DictEntry("/ˈkɑːn.sept/", "n", listOf("khái niệm", "ý tưởng"), "The teacher explained the grammar concept simply."),
            "confident" to DictEntry("/ˈkɑːn.fə.dənt/", "adj", listOf("tự tin", "chắc chắn"), "Practice makes you feel confident when speaking."),
            "connect" to DictEntry("/kəˈnekt/", "v", listOf("kết nối", "liên kết"), "Connect new words with images or stories."),
            "consistent" to DictEntry("/kənˈsɪs.tənt/", "adj", listOf("kiên định", "nhất quán", "đều đặn"), "Consistent daily effort beats cramming."),
            "context" to DictEntry("/ˈkɑːn.tekst/", "n", listOf("ngữ cảnh", "bối cảnh"), "Always learn new vocabulary in context."),
            "contribute" to DictEntry("/kənˈtrɪb.juːt/", "v", listOf("đóng góp", "góp phần"), "Everyone can contribute ideas to the project."),
            "convenient" to DictEntry("/kənˈviːn.jənt/", "adj", listOf("tiện lợi", "thuận tiện"), "Studying on a phone is very convenient."),
            "courage" to DictEntry("/ˈkɜːr.ɪdʒ/", "n", listOf("lòng can đảm", "sự dũng cảm"), "It takes courage to speak in front of a crowd."),
            "creative" to DictEntry("/kriˈeɪ.tɪv/", "adj", listOf("sáng tạo"), "Think of a creative way to remember the word."),
            "culture" to DictEntry("/ˈkʌl.tʃər/", "n", listOf("văn hóa"), "Language is a window into another culture."),
            "curious" to DictEntry("/ˈkjʊr.i.əs/", "adj", listOf("tò mò", "ham học hỏi"), "Stay curious and ask lots of questions."),
            "decision" to DictEntry("/dɪˈsɪʒ.ən/", "n", listOf("quyết định", "sự lựa chọn"), "Studying abroad was a life-changing decision."),
            "dedicate" to DictEntry("/ˈded.ə.keɪt/", "v", listOf("cống hiến", "dành riêng"), "Dedicate twenty minutes each morning to reading."),
            "define" to DictEntry("/dɪˈfaɪn/", "v", listOf("định nghĩa", "xác định rõ"), "Can you define this term in simple English?"),
            "deliver" to DictEntry("/dɪˈlɪv.ər/", "v", listOf("giao hàng", "trình bày", "truyền tải"), "She delivered an inspiring presentation."),
            "depend" to DictEntry("/dɪˈpend/", "v", listOf("phụ thuộc", "tin cậy vào"), "Progress depends on how often you review."),
            "describe" to DictEntry("/dɪˈskraɪb/", "v", listOf("miêu tả", "mô tả"), "Describe your favorite place in three sentences."),
            "design" to DictEntry("/dɪˈzaɪn/", "n / v", listOf("thiết kế", "bản thiết kế"), "Minimalist design keeps the interface clean."),
            "determine" to DictEntry("/dɪˈtɜːr.mɪn/", "v", listOf("xác định", "quyết tâm"), "Your habits determine your long-term results."),
            "develop" to DictEntry("/dɪˈvel.əp/", "v", listOf("phát triển", "xây dựng"), "Read daily to develop your vocabulary."),
            "dictionary" to DictEntry("/ˈdɪk.ʃən.er.i/", "n", listOf("từ điển"), "Check the pronunciation in a reliable dictionary."),
            "different" to DictEntry("/ˈdɪf.ər.ənt/", "adj", listOf("khác biệt", "khác nhau"), "Try different exercise modes to stay engaged."),
            "diligent" to DictEntry("/ˈdɪl.ə.dʒənt/", "adj", listOf("chăm chỉ", "siêng năng"), "Diligent learners see steady improvement."),
            "discover" to DictEntry("/dɪˈskʌv.ər/", "v", listOf("khám phá", "phát hiện"), "I love to discover expressive idioms."),
            "discuss" to DictEntry("/dɪˈskʌs/", "v", listOf("thảo luận", "bàn bạc"), "Let's discuss the main theme of the book."),
            "diverse" to DictEntry("/daɪˈvɜːrs/", "adj", listOf("đa dạng", "phong phú"), "Reading diverse genres expands your mind."),
            "economy" to DictEntry("/ɪˈkɑː.nə.mi/", "n", listOf("nền kinh tế", "sự tiết kiệm"), "The local economy is growing rapidly."),
            "education" to DictEntry("/ˌedʒ.əˈkeɪ.ʃən/", "n", listOf("giáo dục", "sự học vấn"), "Education opens doors to new opportunities."),
            "effective" to DictEntry("/ɪˈfek.tɪv/", "adj", listOf("hiệu quả", "có tác dụng"), "Spaced repetition is an effective study method."),
            "efficient" to DictEntry("/ɪˈfɪʃ.ənt/", "adj", listOf("năng suất", "hiệu suất cao"), "Organizing words by topic is very efficient."),
            "effort" to DictEntry("/ˈef.ərt/", "n", listOf("nỗ lực", "cố gắng"), "Every small effort adds up over time."),
            "encourage" to DictEntry("/ɪnˈkɜːr.ɪdʒ/", "v", listOf("khuyến khích", "động viên"), "Friends encourage each other to keep studying."),
            "energy" to DictEntry("/ˈen.ər.dʒi/", "n", listOf("năng lượng", "sức lực"), "A good night's sleep restores your energy."),
            "enhance" to DictEntry("/ɪnˈhæns/", "v", listOf("nâng cao", "tăng cường"), "Listening to podcasts will enhance your accent."),
            "environment" to DictEntry("/ɪnˈvaɪ.rən.mənt/", "n", listOf("môi trường", "hoàn cảnh"), "Create a distraction-free study environment."),
            "essential" to DictEntry("/ɪˈsen.ʃəl/", "adj", listOf("thiết yếu", "quan trọng hàng đầu"), "Vocabulary is essential for fluent reading."),
            "evaluate" to DictEntry("/ɪˈvæl.ju.eɪt/", "v", listOf("đánh giá", "ước lượng"), "Quizzes help you evaluate what you remember."),
            "evidence" to DictEntry("/ˈev.ə.dəns/", "n", listOf("bằng chứng", "chứng cứ"), "There is strong evidence supporting active recall."),
            "example" to DictEntry("/ɪɡˈzæm.pəl/", "n", listOf("ví dụ", "tấm gương"), "Write one example sentence for each word."),
            "excellent" to DictEntry("/ˈek.səl.ənt/", "adj", listOf("xuất sắc", "tuyệt vời"), "You did an excellent job on the dictation test!"),
            "experience" to DictEntry("/ɪkˈspɪr.i.əns/", "n / v", listOf("kinh nghiệm", "trải nghiệm"), "Travel gives you unforgettable life experience."),
            "explain" to DictEntry("/ɪkˈspleɪn/", "v", listOf("giải thích", "diễn giải"), "Could you explain that phrase again?"),
            "explore" to DictEntry("/ɪkˈsplɔːr/", "v", listOf("khám phá", "tìm hiểu"), "Explore new topics through English books."),
            "express" to DictEntry("/ɪkˈspres/", "v", listOf("bày tỏ", "diễn đạt"), "She can express her thoughts with clarity."),
            "familiar" to DictEntry("/fəˈmɪl.jər/", "adj", listOf("quen thuộc", "thân quen"), "This melody sounds very familiar."),
            "flexible" to DictEntry("/ˈflek.sə.bəl/", "adj", listOf("linh hoạt", "dẻo dai"), "Keep a flexible schedule that fits your life."),
            "fluent" to DictEntry("/ˈfluː.ənt/", "adj", listOf("trôi chảy", "lưu loát"), "He became fluent in English within two years."),
            "focus" to DictEntry("/ˈfoʊ.kəs/", "n / v", listOf("tập trung", "trọng tâm"), "Focus on one bookshelf at a time."),
            "freedom" to DictEntry("/ˈfriː.dəm/", "n", listOf("sự tự do"), "Books give your imagination complete freedom."),
            "future" to DictEntry("/ˈfjuː.tʃər/", "n", listOf("tương lai"), "Invest in skills that shape your future."),
            "generous" to DictEntry("/ˈdʒen.ər.əs/", "adj", listOf("hào phóng", "rộng lượng"), "She is always generous with her time."),
            "genuine" to DictEntry("/ˈdʒen.ju.ɪn/", "adj", listOf("chân thành", "thật", "chính hãng"), "He showed genuine interest in the conversation."),
            "global" to DictEntry("/ˈɡloʊ.bəl/", "adj", listOf("toàn cầu", "toàn thế giới"), "English is a bridge for global communication."),
            "grateful" to DictEntry("/ˈɡreɪt.fəl/", "adj", listOf("biết ơn", "cảm kích"), "I am grateful for supportive mentors."),
            "growth" to DictEntry("/ɡroʊθ/", "n", listOf("sự phát triển", "sự tăng trưởng"), "Track your vocabulary growth every month."),
            "habit" to DictEntry("/ˈhæb.ɪt/", "n", listOf("thói quen"), "Turn daily review into a natural habit."),
            "harmony" to DictEntry("/ˈhɑːr.mə.ni/", "n", listOf("sự hài hòa", "hòa hợp"), "Colors and typography work in harmony."),
            "healthy" to DictEntry("/ˈhel.θi/", "adj", listOf("khỏe mạnh", "lành mạnh"), "A healthy routine improves memory."),
            "hesitate" to DictEntry("/ˈhez.ə.teɪt/", "v", listOf("do dự", "ngần ngại"), "Don't hesitate to practice speaking aloud."),
            "honest" to DictEntry("/ˈɑː.nɪst/", "adj", listOf("trung thực", "thật thà"), "Be honest about which words you still forget."),
            "horizon" to DictEntry("/həˈraɪ.zən/", "n", listOf("chân trời", "tầm nhìn"), "Reading broadens your intellectual horizon."),
            "imagine" to DictEntry("/ɪˈmædʒ.ɪn/", "v", listOf("tưởng tượng", "hình dung"), "Imagine using this word in a real dialogue."),
            "impact" to DictEntry("/ˈɪm.pækt/", "n / v", listOf("tác động", "ảnh hưởng mạnh"), "Small daily habits have a huge impact."),
            "improve" to DictEntry("/ɪmˈpruːv/", "v", listOf("cải thiện", "tiến bộ"), "Dictation exercises quickly improve spelling."),
            "independent" to DictEntry("/ˌɪn.dɪˈpen.dənt/", "adj", listOf("độc lập", "tự chủ"), "Become an independent lifelong learner."),
            "influence" to DictEntry("/ˈɪn.flu.əns/", "n / v", listOf("ảnh hưởng", "tác động đến"), "Great teachers influence students for life."),
            "innovation" to DictEntry("/ˌɪn.əˈveɪ.ʃən/", "n", listOf("sự đổi mới", "sáng kiến"), "Curiosity drives technological innovation."),
            "inspire" to DictEntry("/ɪnˈspaɪr/", "v", listOf("truyền cảm hứng", "khơi nguồn"), "Her dedication continues to inspire the team."),
            "insight" to DictEntry("/ˈɪn.saɪt/", "n", listOf("sự thấu hiểu", "cái nhìn sâu sắc"), "The book offered deep insight into history."),
            "journey" to DictEntry("/ˈdʒɜːr.ni/", "n", listOf("hành trình", "chuyến đi"), "Enjoy every step of your learning journey."),
            "knowledge" to DictEntry("/ˈnɑː.lɪdʒ/", "n", listOf("kiến thức", "tri thức"), "Sharing knowledge reinforces your memory."),
            "language" to DictEntry("/ˈlæŋ.ɡwɪdʒ/", "n", listOf("ngôn ngữ"), "Language connects people across borders."),
            "library" to DictEntry("/ˈlaɪ.brer.i/", "n", listOf("thư viện"), "Build your personal vocabulary library here."),
            "listen" to DictEntry("/ˈlɪs.ən/", "v", listOf("lắng nghe", "nghe"), "Listen carefully before typing the word."),
            "meaning" to DictEntry("/ˈmiː.nɪŋ/", "n", listOf("ý nghĩa", "nghĩa của từ"), "Understand the meaning before memorizing."),
            "memory" to DictEntry("/ˈmem.ər.i/", "n", listOf("trí nhớ", "kỷ niệm"), "Flashcards strengthen long-term memory."),
            "method" to DictEntry("/ˈmeθ.əd/", "n", listOf("phương pháp", "cách thức"), "Choose the practice method you enjoy most."),
            "mindful" to DictEntry("/ˈmaɪnd.fəl/", "adj", listOf("chú tâm", "tỉnh thức"), "Stay mindful during each study session."),
            "minimalist" to DictEntry("/ˈmɪn.ə.məl.ɪst/", "adj", listOf("tối giản"), "A minimalist workspace reduces distractions."),
            "motivate" to DictEntry("/ˈmoʊ.tə.veɪt/", "v", listOf("tạo động lực", "thúc đẩy"), "Seeing your streak will motivate you daily."),
            "nature" to DictEntry("/ˈneɪ.tʃər/", "n", listOf("thiên nhiên", "bản chất"), "Walking in nature refreshes the mind."),
            "necessary" to DictEntry("/ˈnes.ə.ser.i/", "adj", listOf("cần thiết", "thiết yếu"), "Reviewing mistakes is necessary for mastery."),
            "notebook" to DictEntry("/ˈnoʊt.bʊk/", "n", listOf("sổ tay", "quyển vở"), "VocaBook replaces a messy paper notebook."),
            "observe" to DictEntry("/əbˈzɜːrv/", "v", listOf("quan sát", "theo dõi"), "Observe how native speakers stress syllables."),
            "opportunity" to DictEntry("/ˌɑː.pərˈtuː.nə.ti/", "n", listOf("cơ hội", "thời cơ"), "Every conversation is an opportunity to learn."),
            "organize" to DictEntry("/ˈɔːr.ɡən.aɪz/", "v", listOf("sắp xếp", "tổ chức"), "Organize your vocabulary into themed shelves."),
            "patience" to DictEntry("/ˈpeɪ.ʃəns/", "n", listOf("sự kiên nhẫn", "lòng kiên trì"), "Fluency grows with patience and practice."),
            "perspective" to DictEntry("/pərˈspek.tɪv/", "n", listOf("góc nhìn", "quan điểm"), "Reading widens your perspective on life."),
            "persistent" to DictEntry("/pərˈsɪs.tənt/", "adj", listOf("kiên trì", "bền bỉ"), "Be persistent even when words seem tricky."),
            "practice" to DictEntry("/ˈpræk.tɪs/", "n / v", listOf("luyện tập", "thực hành"), "Daily practice turns knowledge into skill."),
            "precise" to DictEntry("/prɪˈsaɪs/", "adj", listOf("chính xác", "tỉ mỉ"), "Choose precise words when writing essays."),
            "prepare" to DictEntry("/prɪˈper/", "v", listOf("chuẩn bị", "sẵn sàng"), "Prepare a word list before your exam."),
            "priority" to DictEntry("/praɪˈɔːr.ə.ti/", "n", listOf("sự ưu tiên", "ưu tiên hàng đầu"), "Make sleep and focus your top priority."),
            "progress" to DictEntry("/ˈprɑː.ɡres/", "n / v", listOf("tiến bộ", "tiến triển"), "Celebrate your steady progress on the calendar."),
            "pronounce" to DictEntry("/prəˈnaʊns/", "v", listOf("phát âm"), "Tap the speaker icon to hear how to pronounce it."),
            "purpose" to DictEntry("/ˈpɜːr.pəs/", "n", listOf("mục đích", "ý định"), "Learning with a clear purpose keeps you focused."),
            "quality" to DictEntry("/ˈkwɑː.lə.ti/", "n", listOf("chất lượng", "phẩm chất"), "Focus on quality review rather than rushing."),
            "reflect" to DictEntry("/rɪˈflekt/", "v", listOf("suy ngẫm", "phản chiếu"), "Reflect on the new words you learned today."),
            "reliable" to DictEntry("/rɪˈlaɪ.ə.bəl/", "adj", listOf("đáng tin cậy", "chắc chắn"), "Keep a reliable backup of your study data."),
            "remember" to DictEntry("/rɪˈmem.bər/", "v", listOf("ghi nhớ", "nhớ lại"), "Testing yourself helps you remember faster."),
            "resilient" to DictEntry("/rɪˈzɪl.jənt/", "adj", listOf("kiên cường", "bền bỉ"), "Resilient learners bounce back from mistakes."),
            "schedule" to DictEntry("/ˈskedʒ.uːl/", "n / v", listOf("lịch trình", "lên kế hoạch"), "Keep a realistic study schedule."),
            "serene" to DictEntry("/səˈriːn/", "adj", listOf("thanh bình", "yên tĩnh"), "The morning air felt crisp and serene."),
            "significant" to DictEntry("/sɪɡˈnɪf.ə.kənt/", "adj", listOf("đáng kể", "quan trọng"), "She made significant gains in listening."),
            "simple" to DictEntry("/ˈsɪm.pəl/", "adj", listOf("đơn giản", "giản dị"), "Simple tools are the ones you use every day."),
            "strategy" to DictEntry("/ˈstræt.ə.dʒi/", "n", listOf("chiến lược", "kế sách"), "Mix flashcards and dictation for a strong strategy."),
            "structure" to DictEntry("/ˈstrʌk.tʃər/", "n / v", listOf("cấu trúc", "xây dựng bố cục"), "Good structure makes study notes effortless to scan."),
            "success" to DictEntry("/səkˈses/", "n", listOf("sự thành công"), "Consistency is the quiet engine of success."),
            "sustain" to DictEntry("/səˈsteɪn/", "v", listOf("duy trì", "nuôi dưỡng"), "Set small goals you can sustain all year."),
            "technology" to DictEntry("/tekˈnɑː.lə.dʒi/", "n", listOf("công nghệ"), "Modern technology makes self-study seamless."),
            "thoughtful" to DictEntry("/ˈθɑːt.fəl/", "adj", listOf("chu đáo", "sâu sắc"), "Thank you for such a thoughtful note."),
            "translate" to DictEntry("/trænzˈleɪt/", "v", listOf("dịch thuật", "chuyển ngữ"), "Try to understand without translating word by word."),
            "understand" to DictEntry("/ˌʌn.dərˈstænd/", "v", listOf("hiểu", "thấu hiểu"), "Context helps you understand subtle meanings."),
            "unique" to DictEntry("/juːˈniːk/", "adj", listOf("độc đáo", "duy nhất"), "Every learner has a unique study rhythm."),
            "valuable" to DictEntry("/ˈvæl.ju.ə.bəl/", "adj", listOf("quý giá", "có giá trị"), "Time is your most valuable resource."),
            "vocabulary" to DictEntry("/voʊˈkæb.jə.ler.i/", "n", listOf("từ vựng", "vốn từ"), "A rich vocabulary brings stories to life."),
            "wisdom" to DictEntry("/ˈwɪz.dəm/", "n", listOf("sự khôn ngoan", "trí tuệ"), "Wisdom grows from curiosity and experience.")
        )
    }
}
