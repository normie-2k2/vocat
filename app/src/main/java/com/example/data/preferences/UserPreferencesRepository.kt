package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.local.ShelfLayoutMode
import com.example.data.local.TtsAccent
import com.example.ui.theme.AppFontOption
import com.example.ui.theme.AppFontScale
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.vocaBookDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "vocabook_preferences"
)

data class UserPreferences(
    val themeMode: AppThemeMode = AppThemeMode.MONO_LIGHT,
    val fontOption: AppFontOption = AppFontOption.BE_VIETNAM,
    val fontScale: AppFontScale = AppFontScale.MEDIUM,
    val uiScale: Float = 1.0f,
    val shelfLayoutMode: ShelfLayoutMode = ShelfLayoutMode.GRID,
    val ttsAccent: TtsAccent = TtsAccent.US,
    val ttsSpeechRate: Float = 1.0f,
    val ttsPitch: Float = 1.0f,
    val ttsAutoPlay: Boolean = true,
    val publicSheetUrl: String = "",
    val appsScriptUrl: String = "",
    val lastSelectedBookId: Long = -1L,
    val starter5000Seeded: Boolean = false,
    val savedPracticeDraftJson: String = ""
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val FONT_OPTION = stringPreferencesKey("font_option")
        val FONT_SCALE = stringPreferencesKey("font_scale")
        val UI_SCALE = floatPreferencesKey("ui_scale")
        val SHELF_LAYOUT = stringPreferencesKey("shelf_layout")
        val TTS_ACCENT = stringPreferencesKey("tts_accent")
        val TTS_SPEECH_RATE = floatPreferencesKey("tts_speech_rate")
        val TTS_PITCH = floatPreferencesKey("tts_pitch")
        val TTS_AUTO_PLAY = booleanPreferencesKey("tts_auto_play")
        val PUBLIC_SHEET_URL = stringPreferencesKey("public_sheet_url")
        val APPS_SCRIPT_URL = stringPreferencesKey("apps_script_url")
        val LAST_SELECTED_BOOK_ID = longPreferencesKey("last_selected_book_id")
        val STARTER_5000_SEEDED = booleanPreferencesKey("starter_5000_seeded")
        val SAVED_PRACTICE_DRAFT = stringPreferencesKey("saved_practice_draft")
    }

    val preferencesFlow: Flow<UserPreferences> = context.vocaBookDataStore.data.map { prefs ->
        val legacyFontScale = AppFontScale.fromKey(prefs[Keys.FONT_SCALE])
        val resolvedUiScale = (prefs[Keys.UI_SCALE] ?: legacyFontScale.multiplier).coerceIn(0.85f, 1.25f)
        UserPreferences(
            themeMode = AppThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            fontOption = AppFontOption.fromKey(prefs[Keys.FONT_OPTION]),
            fontScale = legacyFontScale,
            uiScale = resolvedUiScale,
            shelfLayoutMode = ShelfLayoutMode.fromKey(prefs[Keys.SHELF_LAYOUT]),
            ttsAccent = TtsAccent.fromKey(prefs[Keys.TTS_ACCENT]),
            ttsSpeechRate = prefs[Keys.TTS_SPEECH_RATE] ?: 1.0f,
            ttsPitch = prefs[Keys.TTS_PITCH] ?: 1.0f,
            ttsAutoPlay = prefs[Keys.TTS_AUTO_PLAY] ?: true,
            publicSheetUrl = prefs[Keys.PUBLIC_SHEET_URL] ?: "",
            appsScriptUrl = prefs[Keys.APPS_SCRIPT_URL] ?: "",
            lastSelectedBookId = prefs[Keys.LAST_SELECTED_BOOK_ID] ?: -1L,
            starter5000Seeded = prefs[Keys.STARTER_5000_SEEDED] ?: false,
            savedPracticeDraftJson = prefs[Keys.SAVED_PRACTICE_DRAFT] ?: ""
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.vocaBookDataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun setFontOption(option: AppFontOption) {
        context.vocaBookDataStore.edit { it[Keys.FONT_OPTION] = option.key }
    }

    suspend fun setFontScale(scale: AppFontScale) {
        context.vocaBookDataStore.edit {
            it[Keys.FONT_SCALE] = scale.key
            it[Keys.UI_SCALE] = scale.multiplier
        }
    }

    suspend fun setUiScale(scale: Float) {
        val clamped = scale.coerceIn(0.85f, 1.25f)
        context.vocaBookDataStore.edit { it[Keys.UI_SCALE] = clamped }
    }

    suspend fun setShelfLayoutMode(mode: ShelfLayoutMode) {
        context.vocaBookDataStore.edit { it[Keys.SHELF_LAYOUT] = mode.key }
    }

    suspend fun setTtsAccent(accent: TtsAccent) {
        context.vocaBookDataStore.edit { it[Keys.TTS_ACCENT] = accent.key }
    }

    suspend fun setTtsSpeechRate(rate: Float) {
        context.vocaBookDataStore.edit { it[Keys.TTS_SPEECH_RATE] = rate.coerceIn(0.5f, 1.5f) }
    }

    suspend fun setTtsPitch(pitch: Float) {
        context.vocaBookDataStore.edit { it[Keys.TTS_PITCH] = pitch.coerceIn(0.6f, 1.4f) }
    }

    suspend fun setTtsAutoPlay(enabled: Boolean) {
        context.vocaBookDataStore.edit { it[Keys.TTS_AUTO_PLAY] = enabled }
    }

    suspend fun setPublicSheetUrl(url: String) {
        context.vocaBookDataStore.edit { it[Keys.PUBLIC_SHEET_URL] = url.trim() }
    }

    suspend fun setAppsScriptUrl(url: String) {
        context.vocaBookDataStore.edit { it[Keys.APPS_SCRIPT_URL] = url.trim() }
    }

    suspend fun setLastSelectedBookId(bookId: Long) {
        context.vocaBookDataStore.edit { it[Keys.LAST_SELECTED_BOOK_ID] = bookId }
    }

    suspend fun setStarter5000Seeded(seeded: Boolean) {
        context.vocaBookDataStore.edit { it[Keys.STARTER_5000_SEEDED] = seeded }
    }

    suspend fun setSavedPracticeDraftJson(json: String) {
        context.vocaBookDataStore.edit { it[Keys.SAVED_PRACTICE_DRAFT] = json }
    }

    suspend fun clearSavedPracticeDraft() {
        context.vocaBookDataStore.edit { it.remove(Keys.SAVED_PRACTICE_DRAFT) }
    }
}
