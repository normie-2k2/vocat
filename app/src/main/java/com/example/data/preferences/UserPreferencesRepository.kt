package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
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

fun mascotXpToNextLevel(level: Int): Int = 100 + (level.coerceAtLeast(1) - 1) * 40

fun mascotTitleForLevel(level: Int): String = when {
    level <= 2 -> "Mèo Tập Sự"
    level <= 4 -> "Mèo Chăm Chỉ"
    level <= 7 -> "Mèo Học Bá"
    level <= 11 -> "Thần Đồng Từ Vựng"
    else -> "Huyền Thoại VocaBook"
}

fun computeDecayedMascotHunger(savedHunger: Int, lastUpdateMs: Long, nowMs: Long): Int {
    if (lastUpdateMs <= 0L || nowMs <= lastUpdateMs) return savedHunger.coerceIn(0, 100)
    val elapsedHours = (nowMs - lastUpdateMs).toDouble() / (60.0 * 60.0 * 1000.0)
    val decay = (elapsedHours * 4.0).toInt()
    return (savedHunger - decay).coerceIn(0, 100)
}

data class FeedMascotResult(
    val fed: Boolean,
    val newHunger: Int,
    val remainingTreats: Int,
    val newLevel: Int,
    val newXp: Int,
    val leveledUp: Boolean
)

data class PetMascotResult(
    val newLevel: Int,
    val newXp: Int,
    val leveledUp: Boolean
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
    val savedPracticeDraftJson: String = "",
    val mascotEnabled: Boolean = true,
    val mascotName: String = "Mochi",
    val mascotHunger: Int = 82,
    val mascotTreats: Int = 3,
    val mascotXp: Int = 0,
    val mascotLevel: Int = 1,
    val mascotLastHungerUpdateMs: Long = 0L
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
        val MASCOT_ENABLED = booleanPreferencesKey("mascot_enabled")
        val MASCOT_NAME = stringPreferencesKey("mascot_name")
        val MASCOT_HUNGER = intPreferencesKey("mascot_hunger")
        val MASCOT_TREATS = intPreferencesKey("mascot_treats")
        val MASCOT_XP = intPreferencesKey("mascot_xp")
        val MASCOT_LEVEL = intPreferencesKey("mascot_level")
        val MASCOT_LAST_HUNGER_UPDATE_MS = longPreferencesKey("mascot_last_hunger_update_ms")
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
            savedPracticeDraftJson = prefs[Keys.SAVED_PRACTICE_DRAFT] ?: "",
            mascotEnabled = prefs[Keys.MASCOT_ENABLED] ?: true,
            mascotName = prefs[Keys.MASCOT_NAME]?.takeIf { it.isNotBlank() } ?: "Mochi",
            mascotHunger = (prefs[Keys.MASCOT_HUNGER] ?: 82).coerceIn(0, 100),
            mascotTreats = (prefs[Keys.MASCOT_TREATS] ?: 3).coerceAtLeast(0),
            mascotXp = (prefs[Keys.MASCOT_XP] ?: 0).coerceAtLeast(0),
            mascotLevel = (prefs[Keys.MASCOT_LEVEL] ?: 1).coerceAtLeast(1),
            mascotLastHungerUpdateMs = prefs[Keys.MASCOT_LAST_HUNGER_UPDATE_MS] ?: 0L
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

    suspend fun setMascotEnabled(enabled: Boolean) {
        context.vocaBookDataStore.edit { it[Keys.MASCOT_ENABLED] = enabled }
    }

    suspend fun setMascotName(name: String) {
        val cleaned = name.trim().take(18).ifBlank { "Mochi" }
        context.vocaBookDataStore.edit { it[Keys.MASCOT_NAME] = cleaned }
    }

    suspend fun syncMascotHungerDecay(nowMs: Long = System.currentTimeMillis()): Int {
        var resolvedHunger = 82
        context.vocaBookDataStore.edit { prefs ->
            val savedHunger = (prefs[Keys.MASCOT_HUNGER] ?: 82).coerceIn(0, 100)
            val lastMs = prefs[Keys.MASCOT_LAST_HUNGER_UPDATE_MS] ?: 0L
            if (lastMs <= 0L) {
                prefs[Keys.MASCOT_HUNGER] = savedHunger
                prefs[Keys.MASCOT_LAST_HUNGER_UPDATE_MS] = nowMs
                resolvedHunger = savedHunger
            } else {
                val decayed = computeDecayedMascotHunger(savedHunger, lastMs, nowMs)
                resolvedHunger = decayed
                if (decayed != savedHunger) {
                    prefs[Keys.MASCOT_HUNGER] = decayed
                    prefs[Keys.MASCOT_LAST_HUNGER_UPDATE_MS] = nowMs
                }
            }
        }
        return resolvedHunger
    }

    suspend fun rewardMascotTreats(treatsDelta: Int, bonusXp: Int = 0): Pair<Int, Boolean> {
        var newTreats = 0
        var leveledUp = false
        context.vocaBookDataStore.edit { prefs ->
            val curTreats = (prefs[Keys.MASCOT_TREATS] ?: 3).coerceAtLeast(0)
            newTreats = (curTreats + treatsDelta.coerceAtLeast(0)).coerceAtMost(999)
            prefs[Keys.MASCOT_TREATS] = newTreats
            if (bonusXp > 0) {
                var lvl = (prefs[Keys.MASCOT_LEVEL] ?: 1).coerceAtLeast(1)
                var xp = (prefs[Keys.MASCOT_XP] ?: 0).coerceAtLeast(0) + bonusXp
                while (xp >= mascotXpToNextLevel(lvl)) {
                    xp -= mascotXpToNextLevel(lvl)
                    lvl++
                    leveledUp = true
                }
                prefs[Keys.MASCOT_LEVEL] = lvl
                prefs[Keys.MASCOT_XP] = xp
            }
        }
        return newTreats to leveledUp
    }

    suspend fun feedMascot(nowMs: Long = System.currentTimeMillis()): FeedMascotResult {
        var result = FeedMascotResult(false, 82, 0, 1, 0, false)
        context.vocaBookDataStore.edit { prefs ->
            val curTreats = (prefs[Keys.MASCOT_TREATS] ?: 3).coerceAtLeast(0)
            val savedHunger = (prefs[Keys.MASCOT_HUNGER] ?: 82).coerceIn(0, 100)
            val lastMs = prefs[Keys.MASCOT_LAST_HUNGER_UPDATE_MS] ?: 0L
            val curHunger = computeDecayedMascotHunger(savedHunger, lastMs, nowMs)
            var lvl = (prefs[Keys.MASCOT_LEVEL] ?: 1).coerceAtLeast(1)
            var xp = (prefs[Keys.MASCOT_XP] ?: 0).coerceAtLeast(0)
            if (curTreats <= 0) {
                result = FeedMascotResult(false, curHunger, 0, lvl, xp, false)
                return@edit
            }
            val nextTreats = (curTreats - 1).coerceAtLeast(0)
            val nextHunger = (curHunger + 25).coerceAtMost(100)
            xp += 25
            var leveledUp = false
            while (xp >= mascotXpToNextLevel(lvl)) {
                xp -= mascotXpToNextLevel(lvl)
                lvl++
                leveledUp = true
            }
            prefs[Keys.MASCOT_TREATS] = nextTreats
            prefs[Keys.MASCOT_HUNGER] = nextHunger
            prefs[Keys.MASCOT_LAST_HUNGER_UPDATE_MS] = nowMs
            prefs[Keys.MASCOT_LEVEL] = lvl
            prefs[Keys.MASCOT_XP] = xp
            result = FeedMascotResult(true, nextHunger, nextTreats, lvl, xp, leveledUp)
        }
        return result
    }

    suspend fun petMascot(): PetMascotResult {
        var result = PetMascotResult(1, 0, false)
        context.vocaBookDataStore.edit { prefs ->
            var lvl = (prefs[Keys.MASCOT_LEVEL] ?: 1).coerceAtLeast(1)
            var xp = (prefs[Keys.MASCOT_XP] ?: 0).coerceAtLeast(0) + 5
            var leveledUp = false
            while (xp >= mascotXpToNextLevel(lvl)) {
                xp -= mascotXpToNextLevel(lvl)
                lvl++
                leveledUp = true
            }
            prefs[Keys.MASCOT_LEVEL] = lvl
            prefs[Keys.MASCOT_XP] = xp
            result = PetMascotResult(lvl, xp, leveledUp)
        }
        return result
    }
}
