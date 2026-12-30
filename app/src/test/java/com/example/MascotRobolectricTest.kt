package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.computeDecayedMascotHunger
import com.example.data.preferences.mascotTitleForLevel
import com.example.data.preferences.mascotXpToNextLevel
import com.example.ui.components.MascotOverlay
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.VocaBookTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MascotRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `mascot hunger decay and level progression formulas stay bounded and consistent`() {
        val baseTime = 1_700_000_000_000L
        // First time (lastUpdateMs == 0) keeps initial hunger
        assertEquals(82, computeDecayedMascotHunger(82, 0L, baseTime))
        // 3 hours elapsed -> ~12 hunger lost (4/hr)
        val after3h = computeDecayedMascotHunger(82, baseTime, baseTime + 3 * 3_600_000L)
        assertEquals(70, after3h)
        // Very long elapsed never drops below floor (>= 0)
        val afterWeek = computeDecayedMascotHunger(82, baseTime, baseTime + 7 * 24 * 3_600_000L)
        assertTrue(afterWeek in 0..10)

        // XP threshold grows strictly with level
        assertTrue(mascotXpToNextLevel(2) > mascotXpToNextLevel(1))
        assertTrue(mascotXpToNextLevel(5) > mascotXpToNextLevel(2))
        assertTrue(mascotTitleForLevel(1).isNotBlank())
        assertTrue(mascotTitleForLevel(10).isNotBlank())
    }

    @Test
    fun `mascot overlay opens care popover on tap and triggers feed and pet callbacks`() {
        composeTestRule.mainClock.autoAdvance = false
        var feedCount = 0
        var petCount = 0

        composeTestRule.setContent {
            VocaBookTheme(themeMode = AppThemeMode.MONO_LIGHT) {
                MascotOverlay(
                    preferences = UserPreferences(
                        mascotEnabled = true,
                        mascotName = "Mochi",
                        mascotHunger = 60,
                        mascotTreats = 4,
                        mascotLevel = 2,
                        mascotXp = 15
                    ),
                    isPracticeActive = false,
                    hasBottomNav = true,
                    topSafePaddingPx = 24f,
                    bottomSafePaddingPx = 24f,
                    mascotCue = null,
                    onClearCue = {},
                    onFeed = { feedCount++ },
                    onPet = { petCount++ }
                )
            }
        }
        composeTestRule.mainClock.advanceTimeBy(120L)

        composeTestRule.onNodeWithTag("mascot_cat_avatar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mascot_cat_avatar").performClick()
        composeTestRule.mainClock.advanceTimeBy(450L)

        composeTestRule.onNodeWithTag("mascot_care_popover").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mascot_feed_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(100L)
        composeTestRule.onNodeWithTag("mascot_pet_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(100L)

        assertEquals(1, feedCount)
        assertEquals(1, petCount)
    }

    @Test
    fun `mascot overlay hides completely when disabled in preferences`() {
        composeTestRule.setContent {
            VocaBookTheme(themeMode = AppThemeMode.MONO_DARK) {
                MascotOverlay(
                    preferences = UserPreferences(mascotEnabled = false),
                    isPracticeActive = false,
                    hasBottomNav = true,
                    topSafePaddingPx = 0f,
                    bottomSafePaddingPx = 0f,
                    mascotCue = null,
                    onClearCue = {},
                    onFeed = {},
                    onPet = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodesWithTag("mascot_cat_avatar").fetchSemanticsNodes().size)
    }

    @Test
    fun `settings mascot sheet toggles mascot and renames it`() {
        var enabledState = true
        var renamedTo = ""

        composeTestRule.setContent {
            VocaBookTheme(themeMode = AppThemeMode.MONO_LIGHT) {
                SettingsScreen(
                    preferences = UserPreferences(mascotEnabled = true, mascotName = "Mochi", mascotTreats = 3),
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
                    onResetActivityCalendar = {},
                    onSetMascotEnabled = { enabledState = it },
                    onSetMascotName = { renamedTo = it },
                    onFeedMascot = {},
                    onShowMessage = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_row_mascot").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_mascot_toggle").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(false, enabledState)

        composeTestRule.onNodeWithTag("settings_mascot_name_input").performTextClearance()
        composeTestRule.onNodeWithTag("settings_mascot_name_input").performTextInput("Bơ")
        composeTestRule.onNodeWithTag("settings_mascot_name_save").performClick()
        composeTestRule.waitForIdle()
        assertEquals("Bơ", renamedTo)
    }
}
