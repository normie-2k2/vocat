package com.example.data.service

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class GoogleTranslateLookup(
    val primaryMeaning: String,
    val allMeanings: List<String>,
    val ipa: String,
    val partOfSpeech: String,
    val example: String,
    val exampleTranslation: String = ""
)

class GoogleTranslateService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(9, TimeUnit.SECONDS)
        .callTimeout(11, TimeUnit.SECONDS)
        .build()

    suspend fun translateSentenceToVietnamese(sentence: String): String = withContext(Dispatchers.IO) {
        val cleaned = sentence.trim()
        if (cleaned.isEmpty()) return@withContext ""
        val googleResult = runCatching { fetchGoogleTranslate(cleaned).primaryMeaning.trim() }
            .getOrDefault("")
        if (isValidVietnameseTranslation(googleResult, cleaned, maxLength = 2400)) {
            return@withContext googleResult
        }
        val fallback = runCatching { fetchMyMemoryTranslate(cleaned) }.getOrDefault("")
        if (isValidVietnameseTranslation(fallback, cleaned, maxLength = 2400)) fallback else ""
    }

    suspend fun lookupEnglishToVietnamese(rawWord: String): GoogleTranslateLookup = withContext(Dispatchers.IO) {
        val query = rawWord.trim()
        require(query.isNotEmpty()) { "Từ vựng trống" }

        coroutineScope {
            val translateDeferred = async { runCatching { fetchGoogleTranslate(query) }.getOrNull() }
            val dictDeferred = async { runCatching { fetchDictionaryMeta(query) }.getOrNull() }

            val translated = translateDeferred.await()
            val dictMeta = dictDeferred.await()

            val combinedMeanings = linkedSetOf<String>()
            val seenLower = hashSetOf<String>()
            fun addCleanMeanings(raw: String) {
                raw.split(',', ';', '/')
                    .map { it.trim() }
                    .forEach { piece ->
                        if (isValidVietnameseTranslation(piece, query)) {
                            val key = piece.lowercase()
                            if (seenLower.add(key)) {
                                combinedMeanings.add(piece)
                            }
                        }
                    }
            }

            if (translated != null) {
                addCleanMeanings(translated.primaryMeaning)
                translated.altMeanings.forEach { addCleanMeanings(it) }
            }

            // Automatic fallback to MyMemory if Google Translate failed, timed out, or echoed English
            if (combinedMeanings.isEmpty()) {
                val fallbackMeanings = runCatching { fetchMyMemoryMeanings(query) }.getOrDefault(emptyList())
                fallbackMeanings.forEach { addCleanMeanings(it) }
            }

            val example = dictMeta?.example.orEmpty()
            val exampleTranslation = if (example.isNotBlank()) {
                translateSentenceToVietnamese(example)
            } else {
                ""
            }

            val resolvedPos = dictMeta?.partOfSpeech?.ifBlank { translated?.partOfSpeech.orEmpty() }
                ?: translated?.partOfSpeech.orEmpty()

            GoogleTranslateLookup(
                primaryMeaning = combinedMeanings.firstOrNull().orEmpty(),
                allMeanings = combinedMeanings.take(8).toList(),
                ipa = dictMeta?.ipa.orEmpty(),
                partOfSpeech = resolvedPos,
                example = example,
                exampleTranslation = exampleTranslation
            )
        }
    }

    private fun isValidVietnameseTranslation(
        candidate: String,
        sourceEnglish: String,
        maxLength: Int = 160
    ): Boolean {
        val c = candidate.trim()
        if (c.isEmpty() || c.length > maxLength) return false
        if (c.equals(sourceEnglish.trim(), ignoreCase = true)) return false
        val lower = c.lowercase()
        if (lower.contains("mymemory warning") || lower.contains("query length limit")) return false
        if (lower.startsWith("<html") || lower.startsWith("<!doctype")) return false
        return true
    }

    private data class TranslateResponse(
        val primaryMeaning: String,
        val altMeanings: List<String>,
        val partOfSpeech: String
    )

    private fun fetchGoogleTranslate(query: String): TranslateResponse {
        val url = "https://translate.googleapis.com/translate_a/single".toHttpUrl()
            .newBuilder()
            .addQueryParameter("client", "gtx")
            .addQueryParameter("sl", "en")
            .addQueryParameter("tl", "vi")
            .addQueryParameter("dt", "t")
            .addQueryParameter("dt", "bd")
            .addQueryParameter("q", query)
            .build()

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Google Dịch phản hồi lỗi (HTTP ${response.code})")
            }
            val body = response.body?.string().orEmpty()
            val root = JSONArray(body)

            // Primary translation: root[0][i][0]
            val primaryBuilder = StringBuilder()
            val sentences = root.optJSONArray(0)
            if (sentences != null) {
                for (i in 0 until sentences.length()) {
                    val seg = sentences.optJSONArray(i) ?: continue
                    val part = seg.optString(0, "")
                    if (part.isNotBlank()) {
                        primaryBuilder.append(part)
                    }
                }
            }
            val primary = primaryBuilder.toString().trim()

            // Alternative dictionary meanings: root[1] = [[pos, [m1, m2, ...], ...], ...]
            val altMeanings = mutableListOf<String>()
            var firstPos = ""
            val dictBlock = root.optJSONArray(1)
            if (dictBlock != null) {
                for (i in 0 until dictBlock.length()) {
                    val group = dictBlock.optJSONArray(i) ?: continue
                    val pos = group.optString(0, "").trim()
                    if (firstPos.isBlank() && pos.isNotBlank()) {
                        firstPos = normalizePos(pos)
                    }
                    val terms = group.optJSONArray(1) ?: continue
                    for (j in 0 until minOf(terms.length(), 4)) {
                        val term = terms.optString(j, "").trim()
                        if (term.isNotBlank() && !term.equals(primary, ignoreCase = true)) {
                            altMeanings.add(term)
                        }
                    }
                }
            }

            return TranslateResponse(
                primaryMeaning = primary,
                altMeanings = altMeanings.distinct(),
                partOfSpeech = firstPos
            )
        }
    }

    private fun fetchMyMemoryTranslate(query: String): String {
        val url = "https://api.mymemory.translated.net/get".toHttpUrl()
            .newBuilder()
            .addQueryParameter("q", query)
            .addQueryParameter("langpair", "en|vi")
            .build()
        val request = Request.Builder().url(url).get().build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return ""
            val json = JSONObject(response.body?.string().orEmpty())
            return json.optJSONObject("responseData")?.optString("translatedText", "")?.trim().orEmpty()
        }
    }

    private fun fetchMyMemoryMeanings(query: String): List<String> {
        val url = "https://api.mymemory.translated.net/get".toHttpUrl()
            .newBuilder()
            .addQueryParameter("q", query)
            .addQueryParameter("langpair", "en|vi")
            .build()
        val request = Request.Builder().url(url).get().build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return emptyList()
            val json = JSONObject(response.body?.string().orEmpty())
            val results = mutableListOf<String>()
            val primary = json.optJSONObject("responseData")?.optString("translatedText", "")?.trim().orEmpty()
            if (primary.isNotBlank()) results.add(primary)
            val matches = json.optJSONArray("matches")
            if (matches != null) {
                for (i in 0 until minOf(matches.length(), 5)) {
                    val m = matches.optJSONObject(i) ?: continue
                    val quality = m.optDouble("match", 0.0)
                    val text = m.optString("translation", "").trim()
                    if (quality >= 0.7 && text.isNotBlank()) {
                        results.add(text)
                    }
                }
            }
            return results
        }
    }

    private data class DictionaryMeta(
        val ipa: String,
        val partOfSpeech: String,
        val example: String
    )

    private fun fetchDictionaryMeta(query: String): DictionaryMeta? {
        // Free Dictionary API works best on single English words
        if (query.contains(' ')) return null
        val url = "https://api.dictionaryapi.dev/api/v2/entries/en".toHttpUrl()
            .newBuilder()
            .addPathSegment(query.lowercase())
            .build()
        val request = Request.Builder().url(url).get().build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val body = response.body?.string().orEmpty()
            val entries = JSONArray(body)
            val first = entries.optJSONObject(0) ?: return null

            var ipa = first.optString("phonetic", "").trim()
            if (ipa.isBlank()) {
                val phonetics = first.optJSONArray("phonetics")
                if (phonetics != null) {
                    for (i in 0 until phonetics.length()) {
                        val p = phonetics.optJSONObject(i)?.optString("text", "")?.trim().orEmpty()
                        if (p.isNotBlank()) {
                            ipa = p
                            break
                        }
                    }
                }
            }

            var pos = ""
            var example = ""
            val meanings = first.optJSONArray("meanings")
            if (meanings != null) {
                for (i in 0 until meanings.length()) {
                    val m = meanings.optJSONObject(i) ?: continue
                    if (pos.isBlank()) {
                        pos = normalizePos(m.optString("partOfSpeech", ""))
                    }
                    val defs = m.optJSONArray("definitions") ?: continue
                    for (j in 0 until defs.length()) {
                        val ex = defs.optJSONObject(j)?.optString("example", "")?.trim().orEmpty()
                        if (ex.isNotBlank()) {
                            example = ex
                            break
                        }
                    }
                    if (example.isNotBlank()) break
                }
            }

            return DictionaryMeta(ipa = ipa, partOfSpeech = pos, example = example)
        }
    }

    private fun normalizePos(raw: String): String = when (raw.trim().lowercase()) {
        "noun" -> "n"
        "verb" -> "v"
        "adjective" -> "adj"
        "adverb" -> "adv"
        "preposition" -> "prep"
        "conjunction" -> "conj"
        "pronoun" -> "pron"
        "interjection" -> "interj"
        else -> raw.trim()
    }
}
