package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.PracticeConfig
import com.example.data.local.PracticeType
import com.example.data.local.TestTarget
import com.example.data.local.VocaBookDatabase
import com.example.data.local.WordEntity
import com.example.data.preferences.UserPreferences
import com.example.data.repository.VocaBookRepository
import com.example.data.service.ClozeBlank
import com.example.data.service.ClozePassageResult
import com.example.data.service.LocalSampleAiVocabularyRepository
import com.example.ui.ClozeUiState
import com.example.ui.screens.PracticeSessionScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.VocaBookTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PracticeSimulationRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleWords(): List<WordEntity> = listOf(
        WordEntity(
            id = 1L,
            bookId = 1L,
            english = "cat",
            vietnamese = "con mèo",
            ipa = "/kæt/",
            partOfSpeech = "noun",
            example = "The cat sleeps on the sofa.",
            exampleTranslation = "Con mèo ngủ trên ghế sofa."
        ),
        WordEntity(
            id = 2L,
            bookId = 1L,
            english = "book",
            vietnamese = "quyển sách",
            ipa = "/bʊk/",
            partOfSpeech = "noun",
            example = "She reads a good book every night.",
            exampleTranslation = "Cô ấy đọc một quyển sách hay mỗi tối."
        ),
        WordEntity(
            id = 3L,
            bookId = 1L,
            english = "calm",
            vietnamese = "bình tĩnh",
            ipa = "/kɑːm/",
            partOfSpeech = "adj",
            example = "Stay calm during the exam.",
            exampleTranslation = "Hãy giữ bình tĩnh trong kỳ thi."
        )
    )

    @Test
    fun `parseGeminiClozeJson maps reordered slots, removes duplicate markers, and sanitizes Vietnamese translation`() {
        val repo = LocalSampleAiVocabularyRepository()
        val words = sampleWords()

        val json = """
            {
              "title": "A Quiet Afternoon",
              "englishPassage": "She stayed {{3}} while reading a {{2}} beside her sleepy {{1}}. Her {{1}} purred softly {{9}}.",
              "vietnameseTranslation": "Cô ấy giữ bình tĩnh khi đọc một quyển sách bên cạnh chú mèo đang buồn ngủ , {{1}} và chú mèo khẽ kêu gừ gừ .",
              "blankHints": [
                { "slot": 1, "vietnamese": "con mèo" },
                { "slot": 2, "vietnamese": "quyển sách" },
                { "slot": 3, "vietnamese": "bình tĩnh" }
              ]
            }
        """.trimIndent()

        val parsed = repo.parseGeminiClozeJson(json, words)

        assertEquals("A Quiet Afternoon", parsed.title)
        assertEquals(3, parsed.blanks.size)
        // Order of appearance in passage: slot 3 -> calm, slot 2 -> book, slot 1 -> cat
        assertEquals(1, parsed.blanks[0].index)
        assertEquals("calm", parsed.blanks[0].answerEnglish)
        assertEquals("bình tĩnh", parsed.blanks[0].hintVietnamese)
        assertEquals(2, parsed.blanks[1].index)
        assertEquals("book", parsed.blanks[1].answerEnglish)
        assertEquals("quyển sách", parsed.blanks[1].hintVietnamese)
        assertEquals(3, parsed.blanks[2].index)
        assertEquals("cat", parsed.blanks[2].answerEnglish)
        assertEquals("con mèo", parsed.blanks[2].hintVietnamese)

        // Zero raw markers leaked in English segments or Vietnamese translation
        assertTrue(parsed.segments.none { it.contains("{{") || it.contains("}}") })
        assertFalse(parsed.vietnameseTranslation.contains("{{"))
        assertFalse(parsed.vietnameseTranslation.contains(" ,"))
        assertFalse(parsed.vietnameseTranslation.contains(" ."))
        assertTrue(parsed.vietnameseTranslation.contains("Cô ấy giữ bình tĩnh"))
    }

    @Test
    fun `parseGeminiClozeJson rejects English-echo Vietnamese translation and handles single-brace markers`() {
        val repo = LocalSampleAiVocabularyRepository()
        val words = sampleWords().take(2)

        val json = """
            {
              "title": "Reading Time",
              "englishPassage": "The {1} sat near the [2] all evening.",
              "vietnameseTranslation": "The cat sat near the book all evening.",
              "blankHints": [
                { "slot": 1, "vietnamese": "con mèo" },
                { "slot": 2, "vietnamese": "quyển sách" }
              ]
            }
        """.trimIndent()

        val parsed = repo.parseGeminiClozeJson(json, words)
        assertEquals(2, parsed.blanks.size)
        assertEquals("cat", parsed.blanks[0].answerEnglish)
        assertEquals("book", parsed.blanks[1].answerEnglish)
        // English-echo translation must be rejected to empty so Google Translate fallback runs
        assertEquals("", parsed.vietnameseTranslation)
    }

    @Test
    fun `theme modes contain only monochrome light and dark and preserve legacy migration`() {
        assertEquals(listOf(AppThemeMode.MONO_LIGHT, AppThemeMode.MONO_DARK), AppThemeMode.entries)
        assertEquals(AppThemeMode.MONO_LIGHT, AppThemeMode.fromKey("light"))
        assertEquals(AppThemeMode.MONO_DARK, AppThemeMode.fromKey("dark"))
        assertEquals(AppThemeMode.MONO_LIGHT, AppThemeMode.fromKey("mono_light"))
        assertEquals(AppThemeMode.MONO_DARK, AppThemeMode.fromKey("mono_dark"))
    }

    @Test
    fun `dictation auto-evaluates without check button, hides result banner, keeps focus, supports toolbar peek speak and in-place edit`() {
        val words = sampleWords().take(2)
        val spoken = mutableListOf<String>()
        val updatedWords = mutableListOf<WordEntity>()
        var finishedResults: Map<Long, Boolean>? = null

        composeTestRule.setContent {
            VocaBookTheme(themeMode = AppThemeMode.MONO_LIGHT) {
                PracticeSessionScreen(
                    config = PracticeConfig(
                        selectedBookIds = setOf(1L),
                        practiceType = PracticeType.DICTATION,
                        autoPlayVoice = false
                    ),
                    sessionWords = words,
                    allWordsPool = words,
                    clozeState = ClozeUiState.Idle,
                    onSaveProgress = { _, _, _ -> },
                    onGenerateCloze = {},
                    onSpeak = { text, _, _, _ -> spoken.add(text) },
                    onRecordBatchResults = {},
                    onCompleteSession = { _, _, _ -> },
                    onUpdateWord = { updatedWords.add(it) },
                    onExit = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // No Check button exists
        assertEquals(0, composeTestRule.onAllNodesWithTag("dictation_check_button").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithText("Kiểm tra").fetchSemanticsNodes().size)

        // Keyboard toolbar with Eye, Speaker, Edit is visible
        composeTestRule.onNodeWithTag("dictation_keyboard_toolbar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dictation_peek_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dictation_toolbar_speak_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dictation_edit_button").assertIsDisplayed()

        // Speaker button speaks current word
        composeTestRule.onNodeWithTag("dictation_toolbar_speak_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(listOf("cat"), spoken)

        // Eye peek shows answer at top for 2 seconds then auto-hides
        composeTestRule.onNodeWithTag("dictation_peek_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dictation_peek_banner").assertIsDisplayed()
        composeTestRule.mainClock.advanceTimeBy(2_100L)
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodesWithTag("dictation_peek_banner").fetchSemanticsNodes().size)

        // In-place Edit updates Vietnamese meaning immediately
        composeTestRule.onNodeWithTag("dictation_edit_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dictation_edit_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dictation_edit_vietnamese_input").performTextClearance()
        composeTestRule.onNodeWithTag("dictation_edit_vietnamese_input").performTextInput("chú mèo nhỏ")
        composeTestRule.onNodeWithTag("dictation_edit_save_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, updatedWords.size)
        assertEquals("chú mèo nhỏ", updatedWords.first().vietnamese)
        composeTestRule.onNodeWithText("chú mèo nhỏ").assertIsDisplayed()

        // Typing full word auto-evaluates with NO "Chính xác!" / "Đáp án đúng:" box and advances to word 2 keeping input focused
        composeTestRule.onNodeWithTag("dictation_input").performTextInput("cat")
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodesWithText("Chính xác!").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithText("Đáp án đúng: cat").fetchSemanticsNodes().size)
        composeTestRule.onNodeWithText("Đúng: 1").assertIsDisplayed()

        // Auto-advance after 750ms moves to second word ("quyển sách") and keeps input mounted & focused
        composeTestRule.mainClock.advanceTimeBy(850L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("quyển sách").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dictation_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dictation_input").assertIsFocused()

        // Type wrong 4-char word for "book" -> evaluates red without result banner, advances to summary
        composeTestRule.onNodeWithTag("dictation_input").performTextInput("boka")
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodesWithText("Chưa đúng chính tả").fetchSemanticsNodes().size)
        composeTestRule.mainClock.advanceTimeBy(1_050L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("practice_summary_retry_wrong_button").performScrollTo().assertIsDisplayed()
        assertEquals(null, finishedResults) // handled via summary screen
    }

    @Test
    fun `reading cloze flips to clean Vietnamese translation and triggers generateCloze once on retry wrong`() {
        val words = sampleWords().take(2)
        var generateCalls = 0
        val passage = ClozePassageResult(
            title = "Evening Reading",
            segments = listOf("The ", " sleeps beside the ", "."),
            blanks = listOf(
                ClozeBlank(index = 1, answerEnglish = "cat", hintVietnamese = "con mèo", ipa = "/kæt/", wordId = 1L),
                ClozeBlank(index = 2, answerEnglish = "book", hintVietnamese = "quyển sách", ipa = "/bʊk/", wordId = 2L)
            ),
            vietnameseSummary = "Con mèo ngủ bên cạnh quyển sách.",
            vietnameseTranslation = "Con mèo ngủ bên cạnh quyển sách.",
            wordBank = listOf("cat", "book")
        )

        composeTestRule.setContent {
            VocaBookTheme(themeMode = AppThemeMode.MONO_DARK) {
                PracticeSessionScreen(
                    config = PracticeConfig(
                        selectedBookIds = setOf(1L),
                        practiceType = PracticeType.READING_CLOZE,
                        autoPlayVoice = false
                    ),
                    sessionWords = words,
                    allWordsPool = words,
                    clozeState = ClozeUiState.Ready(passage),
                    onSaveProgress = { _, _, _ -> },
                    onGenerateCloze = { generateCalls++ },
                    onSpeak = { _, _, _, _ -> },
                    onRecordBatchResults = {},
                    onCompleteSession = { _, _, _ -> },
                    onExit = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        assertEquals(1, generateCalls)

        // Flip to Vietnamese translation card
        composeTestRule.onNodeWithTag("cloze_flip_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("cloze_vietnamese_translation_text").assertIsDisplayed()
        composeTestRule.onNodeWithText("Con mèo ngủ bên cạnh quyển sách.").assertIsDisplayed()

        // Flip back, intentionally fill wrong answer for blank 1 and right for blank 2, grade, finish, then retry wrong
        composeTestRule.onNodeWithTag("cloze_flip_back_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithText("book").onFirst().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithText("book").onFirst().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("cloze_check_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("cloze_finish_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("practice_summary_retry_wrong_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        // Must fire EXACTLY once more (total 2), never double-invoked (3)!
        assertEquals(2, generateCalls)
    }

    @Test
    fun `flashcard cat paw toggles known and unknown mastery directly`() {
        val words = sampleWords().take(1)

        composeTestRule.setContent {
            VocaBookTheme(themeMode = AppThemeMode.MONO_LIGHT) {
                PracticeSessionScreen(
                    config = PracticeConfig(
                        selectedBookIds = setOf(1L),
                        practiceType = PracticeType.FLASHCARD,
                        autoPlayVoice = false
                    ),
                    sessionWords = words,
                    allWordsPool = words,
                    clozeState = ClozeUiState.Idle,
                    onSaveProgress = { _, _, _ -> },
                    onGenerateCloze = {},
                    onSpeak = { _, _, _, _ -> },
                    onRecordBatchResults = {},
                    onCompleteSession = { _, _, _ -> },
                    onExit = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("flashcard_paw_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("flashcard_paw_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Đã thuộc: 1").assertIsDisplayed()

        composeTestRule.onNodeWithTag("flashcard_paw_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Đã thuộc: 0").assertIsDisplayed()
    }

    @Test
    fun `multiple choice hides per-question feedback box below options`() {
        val words = sampleWords()

        composeTestRule.setContent {
            VocaBookTheme(themeMode = AppThemeMode.MONO_LIGHT) {
                PracticeSessionScreen(
                    config = PracticeConfig(
                        selectedBookIds = setOf(1L),
                        practiceType = PracticeType.MULTIPLE_CHOICE,
                        testTarget = TestTarget.WORD_TO_MEANING,
                        autoPlayVoice = false
                    ),
                    sessionWords = words,
                    allWordsPool = words,
                    clozeState = ClozeUiState.Idle,
                    onSaveProgress = { _, _, _ -> },
                    onGenerateCloze = {},
                    onSpeak = { _, _, _, _ -> },
                    onRecordBatchResults = {},
                    onCompleteSession = { _, _, _ -> },
                    onExit = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("mc_option_0").performClick()
        composeTestRule.waitForIdle()

        assertEquals(0, composeTestRule.onAllNodesWithText("Chính xác!").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithText("Chưa chính xác").fetchSemanticsNodes().size)
        composeTestRule.onNodeWithTag("mc_next_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `settings reset calendar clears all activity logs in Room while preserving books and words`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, VocaBookDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = VocaBookRepository(db.vocaBookDao())
            val bookId = repo.ensureDefaultStructureExists()
            repo.addWord(bookId, "focus", "tập trung", "/ˈfoʊ.kəs/", "noun", "Keep your focus.", "Giữ sự tập trung.", "Default")
            repo.logPracticeSession("Nghe chép chính tả", 4, 5)
            assertTrue(repo.getSnapshotOnce().logs.size >= 2)

            composeTestRule.setContent {
                VocaBookTheme(themeMode = AppThemeMode.MONO_LIGHT) {
                    SettingsScreen(
                        preferences = UserPreferences(),
                        isSyncing = false,
                        onSetThemeMode = {},
                        onSetFontOption = {},
                        onSetUiScale = {},
                        onSetTtsAccent = {},
                        onSetTtsSpeechRate = {},
                        onSetTtsPitch = {},
                        onSetTtsAutoPlay = {},
                        onSpeakSample = {},
                        onImportPublicSheet = {},
                        onTestAppsScript = {},
                        onPushAppsScript = {},
                        onPullAppsScript = {},
                        onGenerateJsonBackup = { "{}" },
                        onGenerateCsvBackup = { "" },
                        onImportBackupContent = { _, _ -> },
                        onImportExcelBytes = { _, _ -> },
                        onResetActivityCalendar = {
                            runBlocking { repo.clearAllActivityLogs() }
                        },
                        onShowMessage = {}
                    )
                }
            }
            composeTestRule.waitForIdle()

            composeTestRule.onNode(hasScrollToNodeAction())
                .performScrollToNode(hasTestTag("settings_row_reset_calendar"))
            composeTestRule.onNodeWithTag("settings_row_reset_calendar").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("reset_calendar_confirm_dialog").assertIsDisplayed()
            composeTestRule.onNodeWithTag("reset_calendar_confirm_button").performClick()
            composeTestRule.waitForIdle()

            val afterReset = repo.getSnapshotOnce()
            assertEquals(0, afterReset.logs.size)
            assertEquals(1, afterReset.words.size)
            assertEquals("focus", afterReset.words.first().english)
        } finally {
            db.close()
        }
    }
}
