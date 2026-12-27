package com.example.data.service

import com.example.data.local.ActivityLogEntity
import com.example.data.local.BookEntity
import com.example.data.local.BookshelfEntity
import com.example.data.local.WordEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class ImportedWordRow(
    val shelfName: String,
    val bookTitle: String,
    val english: String,
    val vietnamese: String,
    val ipa: String = "",
    val partOfSpeech: String = "",
    val example: String = "",
    val exampleTranslation: String = "",
    val isKnown: Boolean = false,
    val masteryStatus: Int? = null
)

data class FullBackupPayload(
    val rows: List<ImportedWordRow>,
    val logs: List<ActivityLogEntity>
)

class DataSyncManager {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun exportToJson(
        shelves: List<BookshelfEntity>,
        books: List<BookEntity>,
        words: List<WordEntity>,
        logs: List<ActivityLogEntity>
    ): String {
        val shelfById = shelves.associateBy { it.id }
        val bookById = books.associateBy { it.id }

        val root = JSONObject()
        root.put("app", "VocaBook")
        root.put("version", com.example.BuildConfig.VERSION_NAME)
        root.put("exportedAt", System.currentTimeMillis())

        val wordsArray = JSONArray()
        words.forEach { w ->
            val book = bookById[w.bookId]
            val shelf = book?.let { shelfById[it.shelfId] }
            wordsArray.put(
                JSONObject().apply {
                    put("shelf", shelf?.name ?: "Tủ mặc định")
                    put("book", book?.title ?: "Từ vựng chung")
                    put("english", w.english)
                    put("vietnamese", w.vietnamese)
                    put("ipa", w.ipa)
                    put("partOfSpeech", w.partOfSpeech)
                    put("example", w.example)
                    put("exampleTranslation", w.exampleTranslation)
                    put("isKnown", w.isKnown)
                    put("masteryStatus", w.masteryStatus)
                }
            )
        }
        root.put("words", wordsArray)

        val logsArray = JSONArray()
        logs.forEach { log ->
            logsArray.put(
                JSONObject().apply {
                    put("dateEpochDay", log.dateEpochDay)
                    put("category", log.category)
                    put("actionTitle", log.actionTitle)
                    put("detailSummary", log.detailSummary)
                    put("itemCount", log.itemCount)
                    if (log.accuracyPercent != null) {
                        put("accuracyPercent", log.accuracyPercent)
                    }
                    put("timestamp", log.timestamp)
                }
            )
        }
        root.put("activityLogs", logsArray)
        return root.toString(2)
    }

    fun parseJsonBackup(jsonText: String): FullBackupPayload {
        val trimmed = jsonText.trim()
        val rows = mutableListOf<ImportedWordRow>()
        val logs = mutableListOf<ActivityLogEntity>()

        if (trimmed.startsWith("[")) {
            val arr = JSONArray(trimmed)
            parseWordsJsonArray(arr, rows)
            return FullBackupPayload(rows, logs)
        }

        val root = JSONObject(trimmed)
        val wordsArr = root.optJSONArray("words") ?: root.optJSONArray("data") ?: JSONArray()
        parseWordsJsonArray(wordsArr, rows)

        val logsArr = root.optJSONArray("activityLogs")
        if (logsArr != null) {
            for (i in 0 until logsArr.length()) {
                val obj = logsArr.optJSONObject(i) ?: continue
                logs.add(
                    ActivityLogEntity(
                        dateEpochDay = obj.optLong("dateEpochDay", System.currentTimeMillis() / 86_400_000L),
                        category = obj.optString("category", "VOCABULARY"),
                        actionTitle = obj.optString("actionTitle", "Hoạt động học tập"),
                        detailSummary = obj.optString("detailSummary", ""),
                        itemCount = obj.optInt("itemCount", 1),
                        accuracyPercent = if (obj.has("accuracyPercent") && !obj.isNull("accuracyPercent")) {
                            obj.optInt("accuracyPercent")
                        } else {
                            null
                        },
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                    )
                )
            }
        }
        return FullBackupPayload(rows, logs)
    }

    private fun parseWordsJsonArray(arr: JSONArray, out: MutableList<ImportedWordRow>) {
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val english = obj.optString("english", obj.optString("word", "")).trim()
            val vietnamese = obj.optString("vietnamese", obj.optString("meaning", "")).trim()
            if (english.isEmpty()) continue
            out.add(
                ImportedWordRow(
                    shelfName = obj.optString("shelf", "Tủ mặc định").trim().ifEmpty { "Tủ mặc định" },
                    bookTitle = obj.optString("book", "Từ vựng chung").trim().ifEmpty { "Từ vựng chung" },
                    english = english,
                    vietnamese = vietnamese,
                    ipa = obj.optString("ipa", "").trim(),
                    partOfSpeech = obj.optString("partOfSpeech", obj.optString("pos", "")).trim(),
                    example = obj.optString("example", "").trim(),
                    exampleTranslation = obj.optString("exampleTranslation", "").trim(),
                    isKnown = obj.optBoolean("isKnown", false),
                    masteryStatus = if (obj.has("masteryStatus") && !obj.isNull("masteryStatus")) {
                        obj.optInt("masteryStatus")
                    } else null
                )
            )
        }
    }

    fun exportToCsv(
        shelves: List<BookshelfEntity>,
        books: List<BookEntity>,
        words: List<WordEntity>
    ): String {
        val shelfById = shelves.associateBy { it.id }
        val bookById = books.associateBy { it.id }
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.appendLine("Shelf,Book,English,Vietnamese,IPA,PartOfSpeech,Example,ExampleTranslation,Known")
        words.forEach { w ->
            val book = bookById[w.bookId]
            val shelf = book?.let { shelfById[it.shelfId] }
            val cols = listOf(
                shelf?.name ?: "Tủ mặc định",
                book?.title ?: "Từ vựng chung",
                w.english,
                w.vietnamese,
                w.ipa,
                w.partOfSpeech,
                w.example,
                w.exampleTranslation,
                if (w.isKnown) "TRUE" else "FALSE"
            )
            sb.appendLine(cols.joinToString(",") { escapeCsv(it) })
        }
        return sb.toString()
    }

    fun parseCsv(csvText: String): List<ImportedWordRow> {
        val cleaned = csvText.removePrefix("\uFEFF")
        val parsedLines = parseCsvRecords(cleaned)
        if (parsedLines.isEmpty()) return emptyList()

        val firstRow = parsedLines.first().map { it.trim().lowercase() }
        val hasHeader = firstRow.any {
            it in setOf("english", "word", "từ tiếng anh", "từ vựng", "vietnamese", "meaning", "nghĩa")
        }

        val dataRows = if (hasHeader) parsedLines.drop(1) else parsedLines
        val idxShelf = if (hasHeader) firstRow.indexOfFirst { it in setOf("shelf", "tủ", "tủ sách") } else -1
        val idxBook = if (hasHeader) firstRow.indexOfFirst { it in setOf("book", "sách") } else -1
        val idxEng = if (hasHeader) firstRow.indexOfFirst { it in setOf("english", "word", "từ", "từ tiếng anh", "từ vựng") } else -1
        val idxVi = if (hasHeader) firstRow.indexOfFirst { it in setOf("vietnamese", "meaning", "nghĩa", "tiếng việt") } else -1
        val idxIpa = if (hasHeader) firstRow.indexOfFirst { it in setOf("ipa", "pronunciation", "phiên âm") } else -1
        val idxPos = if (hasHeader) firstRow.indexOfFirst { it in setOf("partofspeech", "pos", "từ loại") } else -1
        val idxEx = if (hasHeader) firstRow.indexOfFirst { it in setOf("example", "ví dụ") } else -1
        val idxExVi = if (hasHeader) firstRow.indexOfFirst { it in setOf("exampletranslation", "example_translation", "dịch ví dụ", "nghĩa ví dụ") } else -1
        val idxKnown = if (hasHeader) firstRow.indexOfFirst { it in setOf("known", "isknown", "đã biết") } else -1

        val result = mutableListOf<ImportedWordRow>()
        for (cols in dataRows) {
            if (cols.all { it.isBlank() }) continue
            val row = if (hasHeader && idxEng >= 0) {
                val eng = cols.getOrNull(idxEng)?.trim().orEmpty()
                if (eng.isEmpty()) continue
                ImportedWordRow(
                    shelfName = cols.getOrNull(idxShelf)?.trim().orEmpty().ifEmpty { "Google Sheet" },
                    bookTitle = cols.getOrNull(idxBook)?.trim().orEmpty().ifEmpty { "Từ đã nhập" },
                    english = eng,
                    vietnamese = cols.getOrNull(idxVi)?.trim().orEmpty(),
                    ipa = cols.getOrNull(idxIpa)?.trim().orEmpty(),
                    partOfSpeech = cols.getOrNull(idxPos)?.trim().orEmpty(),
                    example = cols.getOrNull(idxEx)?.trim().orEmpty(),
                    exampleTranslation = cols.getOrNull(idxExVi)?.trim().orEmpty(),
                    isKnown = cols.getOrNull(idxKnown)?.trim()?.lowercase() in setOf("true", "1", "yes", "đã biết")
                )
            } else if (cols.size >= 4) {
                val eng = cols[2].trim()
                if (eng.isEmpty()) continue
                ImportedWordRow(
                    shelfName = cols[0].trim().ifEmpty { "Google Sheet" },
                    bookTitle = cols[1].trim().ifEmpty { "Từ đã nhập" },
                    english = eng,
                    vietnamese = cols[3].trim(),
                    ipa = cols.getOrNull(4)?.trim().orEmpty(),
                    partOfSpeech = cols.getOrNull(5)?.trim().orEmpty(),
                    example = cols.getOrNull(6)?.trim().orEmpty(),
                    isKnown = cols.getOrNull(7)?.trim()?.lowercase() in setOf("true", "1", "yes")
                )
            } else if (cols.size >= 2) {
                val eng = cols[0].trim()
                if (eng.isEmpty()) continue
                ImportedWordRow(
                    shelfName = "Google Sheet",
                    bookTitle = "Từ đã nhập",
                    english = eng,
                    vietnamese = cols[1].trim(),
                    ipa = cols.getOrNull(2)?.trim().orEmpty()
                )
            } else {
                continue
            }
            result.add(row)
        }
        return result
    }

    fun convertGoogleSheetUrlToCsvCandidates(rawUrl: String): List<String> {
        val url = rawUrl.trim()
        require(url.startsWith("http://") || url.startsWith("https://")) {
            "Liên kết Google Sheet phải bắt đầu bằng https://"
        }
        if (url.contains("output=csv") || url.contains("format=csv") || url.contains("tqx=out:csv")) {
            return listOf(url)
        }
        // Published web link: /spreadsheets/d/e/2PACX-.../pubhtml
        val pubRegex = Regex("/spreadsheets/d/e/([a-zA-Z0-9-_]+)")
        val pubMatch = pubRegex.find(url)
        if (pubMatch != null) {
            val pubId = pubMatch.groupValues[1]
            val gid = Regex("[#&?]gid=(\\d+)").find(url)?.groupValues?.getOrNull(1)
            val base = "https://docs.google.com/spreadsheets/d/e/$pubId/pub?output=csv"
            return listOf(if (gid != null) "$base&single=true&gid=$gid" else base)
        }
        val idRegex = Regex("/spreadsheets/d/([a-zA-Z0-9-_]+)")
        val sheetId = idRegex.find(url)?.groupValues?.getOrNull(1)
            ?: throw IllegalArgumentException("Liên kết Google Sheet không hợp lệ.")
        val gid = Regex("[#&?]gid=(\\d+)").find(url)?.groupValues?.getOrNull(1) ?: "0"
        return listOf(
            "https://docs.google.com/spreadsheets/d/$sheetId/export?format=csv&gid=$gid",
            "https://docs.google.com/spreadsheets/d/$sheetId/gviz/tq?tqx=out:csv&gid=$gid"
        )
    }

    suspend fun fetchPublicGoogleSheet(rawUrl: String): List<ImportedWordRow> = withContext(Dispatchers.IO) {
        val candidates = convertGoogleSheetUrlToCsvCandidates(rawUrl)
        var lastError: Exception? = null
        for (csvUrl in candidates) {
            try {
                val request = Request.Builder()
                    .url(csvUrl)
                    .header("User-Agent", "VocaBook/1.0")
                    .get()
                    .build()
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("Không thể tải Google Sheet (HTTP ${response.code}).")
                    }
                    val body = response.body?.string().orEmpty()
                    val head = body.trimStart()
                    if (head.startsWith("<!DOCTYPE html", ignoreCase = true) ||
                        head.startsWith("<html", ignoreCase = true)
                    ) {
                        throw IllegalStateException("Google Sheet chưa bật chia sẻ công khai (Bất kỳ ai có liên kết đều xem được).")
                    }
                    return@withContext parseCsv(body)
                }
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw lastError ?: IllegalStateException("Không thể tải dữ liệu từ Google Sheet.")
    }

    private fun validateAppsScriptUrl(scriptUrl: String): String {
        val trimmed = scriptUrl.trim()
        require(trimmed.startsWith("https://")) {
            "Đường dẫn Apps Script phải bắt đầu bằng https://"
        }
        return trimmed
    }

    suspend fun testAppsScriptConnection(scriptUrl: String): String = withContext(Dispatchers.IO) {
        val base = validateAppsScriptUrl(scriptUrl)
        val pingUrl = if (base.contains("?")) "$base&action=ping" else "$base?action=ping"
        val request = Request.Builder().url(pingUrl).get().build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Kết nối thất bại (HTTP ${response.code}).")
            }
            val body = response.body?.string().orEmpty().trim()
            if (body.startsWith("<")) {
                throw IllegalStateException("Apps Script cần triển khai Web App với quyền 'Bất kỳ ai' (Anyone).")
            }
            try {
                val obj = JSONObject(body)
                val count = if (obj.has("count")) obj.optInt("count", 0)
                else obj.optJSONArray("words")?.length() ?: 0
                "Kết nối thành công! Đang có $count từ trên Google Sheet."
            } catch (_: Exception) {
                "Kết nối Apps Script thành công!"
            }
        }
    }

    suspend fun pushToAppsScript(
        scriptUrl: String,
        shelves: List<BookshelfEntity>,
        books: List<BookEntity>,
        words: List<WordEntity>,
        logs: List<ActivityLogEntity>
    ): String = withContext(Dispatchers.IO) {
        val trimmedUrl = validateAppsScriptUrl(scriptUrl)
        val payload = exportToJson(shelves, books, words, logs)
        val body = payload.toRequestBody("text/plain; charset=utf-8".toMediaType())
        val request = Request.Builder().url(trimmedUrl).post(body).build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Đẩy dữ liệu thất bại (HTTP ${response.code}).")
            }
            val raw = response.body?.string().orEmpty().trim()
            if (raw.startsWith("<")) {
                throw IllegalStateException("Apps Script cần cấp quyền 'Bất kỳ ai' (Anyone) khi triển khai Web App.")
            }
            try {
                val obj = JSONObject(raw)
                if (obj.has("error") && obj.optString("error").isNotBlank()) {
                    throw IllegalStateException(obj.optString("error"))
                }
                obj.optString("message").ifBlank {
                    "Đã đẩy ${words.size} từ lên Google Sheet."
                }
            } catch (e: IllegalStateException) {
                throw e
            } catch (_: Exception) {
                raw.ifBlank { "Đã đẩy ${words.size} từ lên Google Sheet." }
            }
        }
    }

    suspend fun pullFromAppsScript(scriptUrl: String): FullBackupPayload = withContext(Dispatchers.IO) {
        val trimmedUrl = validateAppsScriptUrl(scriptUrl)
        val request = Request.Builder().url(trimmedUrl).get().build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Kéo dữ liệu thất bại (HTTP ${response.code}).")
            }
            val body = response.body?.string().orEmpty().trim()
            if (body.startsWith("<")) {
                throw IllegalStateException("Apps Script cần triển khai dưới dạng Web App với quyền truy cập 'Bất kỳ ai'.")
            }
            parseJsonBackup(body)
        }
    }

    private fun escapeCsv(value: String): String {
        val needsQuote = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuote) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    private fun parseCsvRecords(content: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val currentField = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < content.length) {
            val ch = content[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < content.length && content[i + 1] == '"') {
                        currentField.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    currentField.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> inQuotes = true
                    ',' -> {
                        currentRow.add(currentField.toString())
                        currentField.clear()
                    }
                    '\n' -> {
                        currentRow.add(currentField.toString())
                        currentField.clear()
                        rows.add(currentRow.toList())
                        currentRow.clear()
                    }
                    '\r' -> {}
                    else -> currentField.append(ch)
                }
            }
            i++
        }
        if (currentField.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(currentField.toString())
            rows.add(currentRow.toList())
        }
        return rows
    }

    companion object {
        val APPS_SCRIPT_TEMPLATE = """
function doGet(e) {
  var sheet = SpreadsheetApp.getActiveSpreadsheet().getActiveSheet();
  var lastRow = sheet.getLastRow();
  if (e && e.parameter && e.parameter.action === 'ping') {
    var count = lastRow > 1 ? lastRow - 1 : 0;
    return ContentService.createTextOutput(JSON.stringify({ ok: true, count: count }))
      .setMimeType(ContentService.MimeType.JSON);
  }
  var values = lastRow > 0 ? sheet.getRange(1, 1, lastRow, Math.max(8, sheet.getLastColumn())).getValues() : [];
  var words = [];
  for (var i = 1; i < values.length; i++) {
    if (!values[i][2]) continue;
    words.push({
      shelf: String(values[i][0] || 'Google Sheet'),
      book: String(values[i][1] || 'Từ vựng chung'),
      english: String(values[i][2] || ''),
      vietnamese: String(values[i][3] || ''),
      ipa: String(values[i][4] || ''),
      partOfSpeech: String(values[i][5] || ''),
      example: String(values[i][6] || ''),
      isKnown: String(values[i][7]).toUpperCase() === 'TRUE'
    });
  }
  return ContentService.createTextOutput(JSON.stringify({ ok: true, count: words.length, words: words }))
    .setMimeType(ContentService.MimeType.JSON);
}

function doPost(e) {
  try {
    var raw = e && e.postData && e.postData.contents ? e.postData.contents : '{}';
    var data = JSON.parse(raw);
    var words = data.words || [];
    var sheet = SpreadsheetApp.getActiveSpreadsheet().getActiveSheet();
    var rows = [['Shelf','Book','English','Vietnamese','IPA','PartOfSpeech','Example','Known']];
    for (var i = 0; i < words.length; i++) {
      var w = words[i];
      rows.push([
        String(w.shelf || 'Tủ mặc định'),
        String(w.book || 'Từ vựng chung'),
        String(w.english || ''),
        String(w.vietnamese || ''),
        String(w.ipa || ''),
        String(w.partOfSpeech || ''),
        String(w.example || ''),
        w.isKnown ? 'TRUE' : 'FALSE'
      ]);
    }
    sheet.clearContents();
    if (rows.length > 0) {
      sheet.getRange(1, 1, rows.length, 8).setValues(rows);
    }
    return ContentService.createTextOutput(JSON.stringify({
      ok: true,
      count: words.length,
      message: 'Đã đồng bộ ' + words.length + ' từ lên Google Sheet!'
    })).setMimeType(ContentService.MimeType.JSON);
  } catch (err) {
    return ContentService.createTextOutput(JSON.stringify({
      ok: false,
      error: 'Lỗi Apps Script: ' + err.message
    })).setMimeType(ContentService.MimeType.JSON);
  }
}
        """.trimIndent()
    }
}
