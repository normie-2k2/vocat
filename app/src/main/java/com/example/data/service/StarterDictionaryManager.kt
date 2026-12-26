package com.example.data.service

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.zip.GZIPInputStream

data class StarterWordEntry(
    val shelfIndex: Int,
    val shelfName: String,
    val bookTitle: String,
    val accentColorKey: String,
    val english: String,
    val vietnamese: String,
    val ipa: String,
    val partOfSpeech: String,
    val example: String
)

data class DictionaryImportProgress(
    val isImporting: Boolean = false,
    val processedWords: Int = 0,
    val totalWords: Int = 5000,
    val currentShelfName: String = ""
)

/**
 * Loads the bundled 5,000 common English-Vietnamese words dataset
 * (10 themed shelves, 63 books of 50-100 words each) and provides fast offline lookup.
 */
class StarterDictionaryManager(private val context: Context) {

    @Volatile
    private var cachedIndex: Map<String, StarterWordEntry>? = null

    suspend fun loadAllEntries(): List<StarterWordEntry> = withContext(Dispatchers.IO) {
        val entries = ArrayList<StarterWordEntry>(5050)
        context.assets.open(ASSET_PATH).use { raw ->
            val buffered = BufferedInputStream(raw, 32 * 1024)
            buffered.mark(2)
            val b0 = buffered.read()
            val b1 = buffered.read()
            buffered.reset()
            val isGzip = (b0 == 0x1f && b1 == 0x8b)
            val decodedStream = if (isGzip) GZIPInputStream(buffered) else buffered
            BufferedReader(InputStreamReader(decodedStream, Charsets.UTF_8), 32 * 1024).use { reader ->
                var line = reader.readLine()
                while (line != null) {
                    val parts = line.split('\t')
                    if (parts.size >= 9) {
                        entries.add(
                            StarterWordEntry(
                                shelfIndex = parts[0].toIntOrNull() ?: 0,
                                shelfName = parts[1].trim(),
                                bookTitle = parts[2].trim(),
                                accentColorKey = parts[3].trim().ifEmpty { "cobalt" },
                                english = parts[4].trim(),
                                vietnamese = parts[5].trim(),
                                ipa = parts[6].trim(),
                                partOfSpeech = parts[7].trim(),
                                example = parts[8].trim()
                            )
                        )
                    }
                    line = reader.readLine()
                }
            }
        }
        if (cachedIndex == null && entries.isNotEmpty()) {
            val map = HashMap<String, StarterWordEntry>(entries.size * 2)
            for (e in entries) {
                map.putIfAbsent(e.english.lowercase(), e)
            }
            cachedIndex = map
        }
        entries
    }

    suspend fun lookupOffline(english: String): StarterWordEntry? {
        val key = english.trim().lowercase()
        if (key.isEmpty()) return null
        val index = cachedIndex ?: run {
            loadAllEntries()
            cachedIndex ?: emptyMap()
        }
        return index[key]
    }

    companion object {
        const val ASSET_PATH = "dictionary/vocab_5000.tsv"
        const val BUNDLE_WORD_COUNT = 5000
        const val BUNDLE_SHELF_COUNT = 10
        const val BUNDLE_BOOK_COUNT = 63
    }
}
