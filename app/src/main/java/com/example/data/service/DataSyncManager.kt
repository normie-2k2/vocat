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
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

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

    fun parseCsv(
        csvText: String,
        defaultShelf: String = "Google Sheet",
        defaultBook: String = "Từ đã nhập"
    ): List<ImportedWordRow> {
        val cleaned = csvText.removePrefix("\uFEFF")
        val delimiter = detectDelimiter(cleaned)
        val parsedLines = parseDelimitedRecords(cleaned, delimiter)
        return parseTabularRows(parsedLines, defaultShelf = defaultShelf, defaultBook = defaultBook)
    }

    fun parseExcelBytes(bytes: ByteArray, fileName: String = "Excel"): List<ImportedWordRow> {
        if (bytes.isEmpty()) return emptyList()
        val cleanBookName = fileName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .substringBeforeLast('.')
            .trim()
            .ifEmpty { "Từ đã nhập" }

        // Legacy binary BIFF8 .xls (OLE2 Compound Document magic D0 CF 11 E0)
        if (bytes.size >= 4 &&
            bytes[0] == 0xD0.toByte() &&
            bytes[1] == 0xCF.toByte() &&
            bytes[2] == 0x11.toByte() &&
            bytes[3] == 0xE0.toByte()
        ) {
            throw IllegalArgumentException("Tệp .xls đời cũ không hỗ trợ. Hãy lưu lại thành .xlsx hoặc .csv.")
        }

        // Standard OOXML Excel (.xlsx) — ZIP container (PK\x03\x04)
        if (bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()) {
            return parseXlsxZip(bytes, defaultBook = cleanBookName)
        }

        val text = bytes.toString(Charsets.UTF_8).removePrefix("\uFEFF")
        val trimmed = text.trimStart()
        if (trimmed.isEmpty()) return emptyList()

        // JSON fallback
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            return parseJsonBackup(trimmed).rows
        }

        // Excel SpreadsheetML 2003 XML (.xls saved as XML)
        if (trimmed.startsWith("<?xml", ignoreCase = true) || trimmed.contains("<Workbook", ignoreCase = true)) {
            val xmlRows = parseSpreadsheetMlXml(trimmed, defaultBook = cleanBookName)
            if (xmlRows.isNotEmpty()) return xmlRows
        }

        // CSV / TSV / semicolon-separated fallback
        return parseCsv(trimmed, defaultShelf = "Excel", defaultBook = cleanBookName)
    }

    private fun parseXlsxZip(bytes: ByteArray, defaultBook: String): List<ImportedWordRow> {
        var sharedStringsBytes: ByteArray? = null
        var workbookXmlBytes: ByteArray? = null
        val sheetEntries = mutableListOf<Pair<String, ByteArray>>()

        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val lower = entry.name.replace('\\', '/').lowercase()
                    when {
                        lower == "xl/sharedstrings.xml" -> sharedStringsBytes = readZipEntryBytes(zis)
                        lower == "xl/workbook.xml" -> workbookXmlBytes = readZipEntryBytes(zis)
                        lower.startsWith("xl/worksheets/sheet") && lower.endsWith(".xml") -> {
                            sheetEntries.add(lower to readZipEntryBytes(zis))
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        if (sheetEntries.isEmpty()) {
            throw IllegalArgumentException("Không tìm thấy trang tính trong tệp Excel.")
        }

        val sharedStrings = sharedStringsBytes?.let { parseXlsxSharedStrings(it) } ?: emptyList()
        val sheetTitles = workbookXmlBytes?.let { parseWorkbookSheetNames(it) } ?: emptyList()

        val sortedSheets = sheetEntries.sortedBy { (name, _) ->
            Regex("sheet(\\d+)\\.xml$").find(name)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: Int.MAX_VALUE
        }

        val allRows = mutableListOf<ImportedWordRow>()
        sortedSheets.forEachIndexed { idx, (_, sheetBytes) ->
            val rawRows = parseXlsxWorksheet(sheetBytes, sharedStrings)
            if (rawRows.isNotEmpty()) {
                val sheetName = sheetTitles.getOrNull(idx)?.trim().orEmpty()
                val bookLabel = when {
                    sortedSheets.size > 1 && sheetName.isNotEmpty() -> sheetName
                    defaultBook.isNotBlank() -> defaultBook
                    sheetName.isNotEmpty() -> sheetName
                    else -> "Từ đã nhập"
                }
                allRows.addAll(
                    parseTabularRows(rawRows, defaultShelf = "Excel", defaultBook = bookLabel)
                )
            }
        }
        return allRows
    }

    private fun readZipEntryBytes(zis: ZipInputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        while (true) {
            val read = zis.read(buf)
            if (read <= 0) break
            out.write(buf, 0, read)
        }
        return out.toByteArray()
    }

    private fun parseXlsxSharedStrings(xmlBytes: ByteArray): List<String> {
        val list = mutableListOf<String>()
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser()
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")

        var inSi = false
        var inPhonetic = false
        var current = StringBuilder()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val tag = localXmlName(parser.name)
                    when (tag) {
                        "si" -> {
                            inSi = true
                            inPhonetic = false
                            current = StringBuilder()
                        }
                        "rPh" -> if (inSi) inPhonetic = true
                        "t" -> if (inSi && !inPhonetic) {
                            current.append(parser.nextText())
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    val tag = localXmlName(parser.name)
                    when (tag) {
                        "rPh" -> inPhonetic = false
                        "si" -> {
                            if (inSi) list.add(current.toString())
                            inSi = false
                        }
                    }
                }
            }
            event = parser.next()
        }
        return list
    }

    private fun parseWorkbookSheetNames(xmlBytes: ByteArray): List<String> {
        val names = mutableListOf<String>()
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser()
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && localXmlName(parser.name) == "sheet") {
                val sheetName = parser.getAttributeValue(null, "name")?.trim().orEmpty()
                if (sheetName.isNotEmpty()) names.add(sheetName)
            }
            event = parser.next()
        }
        return names
    }

    private fun parseXlsxWorksheet(xmlBytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser()
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")

        var currentRow = mutableMapOf<Int, String>()
        var inRow = false
        var inCell = false
        var cellColIdx = -1
        var lastColIdx = -1
        var cellType = ""
        var cellValue = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val tag = localXmlName(parser.name)
                    when (tag) {
                        "row" -> {
                            inRow = true
                            currentRow = mutableMapOf()
                            lastColIdx = -1
                        }
                        "c" -> if (inRow) {
                            inCell = true
                            val ref = parser.getAttributeValue(null, "r")
                            cellColIdx = parseExcelColumnIndex(ref) ?: (lastColIdx + 1)
                            lastColIdx = cellColIdx
                            cellType = parser.getAttributeValue(null, "t").orEmpty()
                            cellValue = StringBuilder()
                        }
                        "v" -> if (inCell) {
                            cellValue.append(parser.nextText())
                        }
                        "t" -> if (inCell && cellType == "inlineStr") {
                            cellValue.append(parser.nextText())
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    val tag = localXmlName(parser.name)
                    when (tag) {
                        "c" -> if (inCell) {
                            val raw = cellValue.toString()
                            val resolved = when (cellType) {
                                "s" -> raw.trim().toIntOrNull()?.let { sharedStrings.getOrNull(it) }.orEmpty()
                                "b" -> if (raw.trim() == "1") "TRUE" else "FALSE"
                                else -> raw
                            }
                            if (cellColIdx >= 0 && resolved.isNotEmpty()) {
                                currentRow[cellColIdx] = resolved
                            }
                            inCell = false
                        }
                        "row" -> if (inRow) {
                            if (currentRow.isNotEmpty()) {
                                val maxCol = currentRow.keys.maxOrNull() ?: 0
                                val list = (0..maxCol).map { currentRow[it].orEmpty() }
                                if (list.any { it.isNotBlank() }) rows.add(list)
                            }
                            inRow = false
                        }
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun parseSpreadsheetMlXml(xmlText: String, defaultBook: String): List<ImportedWordRow> {
        val result = mutableListOf<ImportedWordRow>()
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser()
        parser.setInput(xmlText.reader())

        var currentSheetName = defaultBook
        var sheetRows = mutableListOf<List<String>>()
        var currentRow = mutableMapOf<Int, String>()
        var inRow = false
        var lastCol = -1
        var currentCol = -1

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (localXmlName(parser.name).lowercase()) {
                        "worksheet" -> {
                            val attrName = (0 until parser.attributeCount)
                                .firstOrNull { localXmlName(parser.getAttributeName(it)).equals("name", ignoreCase = true) }
                                ?.let { parser.getAttributeValue(it)?.trim() }
                                .orEmpty()
                            currentSheetName = attrName.ifEmpty { defaultBook }
                            sheetRows = mutableListOf()
                        }
                        "row" -> {
                            inRow = true
                            currentRow = mutableMapOf()
                            lastCol = -1
                        }
                        "cell" -> if (inRow) {
                            val idxAttr = (0 until parser.attributeCount)
                                .firstOrNull { localXmlName(parser.getAttributeName(it)).equals("index", ignoreCase = true) }
                                ?.let { parser.getAttributeValue(it)?.toIntOrNull() }
                            currentCol = if (idxAttr != null && idxAttr > 0) idxAttr - 1 else lastCol + 1
                            lastCol = currentCol
                        }
                        "data" -> if (inRow && currentCol >= 0) {
                            currentRow[currentCol] = parser.nextText()
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (localXmlName(parser.name).lowercase()) {
                        "row" -> if (inRow) {
                            if (currentRow.isNotEmpty()) {
                                val maxCol = currentRow.keys.maxOrNull() ?: 0
                                val list = (0..maxCol).map { currentRow[it].orEmpty() }
                                if (list.any { it.isNotBlank() }) sheetRows.add(list)
                            }
                            inRow = false
                        }
                        "worksheet" -> {
                            if (sheetRows.isNotEmpty()) {
                                result.addAll(
                                    parseTabularRows(sheetRows, defaultShelf = "Excel", defaultBook = currentSheetName)
                                )
                            }
                        }
                    }
                }
            }
            event = parser.next()
        }
        return result
    }

    private fun localXmlName(name: String?): String =
        name?.substringAfterLast(':').orEmpty()

    private fun parseExcelColumnIndex(cellRef: String?): Int? {
        if (cellRef.isNullOrBlank()) return null
        var col = 0
        var seenLetter = false
        for (ch in cellRef) {
            if (ch in 'A'..'Z') {
                col = col * 26 + (ch - 'A' + 1)
                seenLetter = true
            } else if (ch in 'a'..'z') {
                col = col * 26 + (ch - 'a' + 1)
                seenLetter = true
            } else {
                break
            }
        }
        return if (seenLetter) col - 1 else null
    }

    private fun parseTabularRows(
        parsedLines: List<List<String>>,
        defaultShelf: String,
        defaultBook: String
    ): List<ImportedWordRow> {
        if (parsedLines.isEmpty()) return emptyList()

        val firstRow = parsedLines.first().map { it.trim().lowercase() }
        val engHeaders = setOf("english", "word", "vocabulary", "term", "từ", "từ tiếng anh", "tiếng anh", "từ vựng")
        val viHeaders = setOf("vietnamese", "meaning", "definition", "translation", "nghĩa", "tiếng việt", "nghĩa tiếng việt")
        val hasHeader = firstRow.any { it in engHeaders || it in viHeaders }

        val dataRows = if (hasHeader) parsedLines.drop(1) else parsedLines
        val idxShelf = if (hasHeader) firstRow.indexOfFirst { it in setOf("shelf", "tủ", "tủ sách", "nhóm", "chủ đề", "category") } else -1
        val idxBook = if (hasHeader) firstRow.indexOfFirst { it in setOf("book", "sách", "bộ từ", "bài", "unit", "lesson") } else -1
        val idxEng = if (hasHeader) firstRow.indexOfFirst { it in engHeaders } else -1
        val idxVi = if (hasHeader) firstRow.indexOfFirst { it in viHeaders } else -1
        val idxIpa = if (hasHeader) firstRow.indexOfFirst { it in setOf("ipa", "pronunciation", "phonetic", "phiên âm") } else -1
        val idxPos = if (hasHeader) firstRow.indexOfFirst { it in setOf("partofspeech", "part of speech", "pos", "type", "từ loại", "loại từ") } else -1
        val idxEx = if (hasHeader) firstRow.indexOfFirst { it in setOf("example", "sentence", "ví dụ", "câu ví dụ") } else -1
        val idxExVi = if (hasHeader) firstRow.indexOfFirst { it in setOf("exampletranslation", "example_translation", "example translation", "dịch ví dụ", "nghĩa ví dụ", "nghĩa dịch câu ví dụ") } else -1
        val idxKnown = if (hasHeader) firstRow.indexOfFirst { it in setOf("known", "isknown", "mastered", "đã biết", "đã thuộc") } else -1

        // Heuristic for headerless 4+ column sheets: detect if col 0/1 are Shelf/Book vs English/Vietnamese
        val headerlessHasShelfBook = if (!hasHeader) {
            val nonEmpty = dataRows.filter { it.size >= 4 && it.any { c -> c.isNotBlank() } }
            val hasWideRows = nonEmpty.any { it.size >= 8 }
            val col0Repeats = nonEmpty.size >= 2 &&
                nonEmpty.map { it[0].trim().lowercase() }.distinct().size < nonEmpty.size
            val col2LooksLikeIpa = nonEmpty.firstOrNull()?.getOrNull(2)?.trim()?.let {
                it.startsWith("/") || it.startsWith("[")
            } == true
            !col2LooksLikeIpa && (hasWideRows || col0Repeats)
        } else false

        val result = mutableListOf<ImportedWordRow>()
        for (cols in dataRows) {
            if (cols.all { it.isBlank() }) continue
            val row = if (hasHeader && idxEng >= 0) {
                val eng = cols.getOrNull(idxEng)?.trim().orEmpty()
                if (eng.isEmpty()) continue
                ImportedWordRow(
                    shelfName = cols.getOrNull(idxShelf)?.trim().orEmpty().ifEmpty { defaultShelf },
                    bookTitle = cols.getOrNull(idxBook)?.trim().orEmpty().ifEmpty { defaultBook },
                    english = eng,
                    vietnamese = cols.getOrNull(idxVi)?.trim().orEmpty(),
                    ipa = cols.getOrNull(idxIpa)?.trim().orEmpty(),
                    partOfSpeech = cols.getOrNull(idxPos)?.trim().orEmpty(),
                    example = cols.getOrNull(idxEx)?.trim().orEmpty(),
                    exampleTranslation = cols.getOrNull(idxExVi)?.trim().orEmpty(),
                    isKnown = cols.getOrNull(idxKnown)?.trim()?.lowercase() in setOf("true", "1", "yes", "đã biết", "đã thuộc")
                )
            } else if (headerlessHasShelfBook && cols.size >= 4) {
                val eng = cols[2].trim()
                if (eng.isEmpty()) continue
                val hasExViCol = cols.size >= 9
                ImportedWordRow(
                    shelfName = cols[0].trim().ifEmpty { defaultShelf },
                    bookTitle = cols[1].trim().ifEmpty { defaultBook },
                    english = eng,
                    vietnamese = cols[3].trim(),
                    ipa = cols.getOrNull(4)?.trim().orEmpty(),
                    partOfSpeech = cols.getOrNull(5)?.trim().orEmpty(),
                    example = cols.getOrNull(6)?.trim().orEmpty(),
                    exampleTranslation = if (hasExViCol) cols.getOrNull(7)?.trim().orEmpty() else "",
                    isKnown = cols.getOrNull(if (hasExViCol) 8 else 7)?.trim()?.lowercase() in setOf("true", "1", "yes", "đã biết", "đã thuộc")
                )
            } else if (cols.size >= 2) {
                val eng = cols[0].trim()
                if (eng.isEmpty()) continue
                ImportedWordRow(
                    shelfName = defaultShelf,
                    bookTitle = defaultBook,
                    english = eng,
                    vietnamese = cols[1].trim(),
                    ipa = cols.getOrNull(2)?.trim().orEmpty(),
                    partOfSpeech = cols.getOrNull(3)?.trim().orEmpty(),
                    example = cols.getOrNull(4)?.trim().orEmpty(),
                    exampleTranslation = cols.getOrNull(5)?.trim().orEmpty()
                )
            } else {
                continue
            }
            result.add(row)
        }
        return result
    }

    private fun detectDelimiter(content: String): Char {
        val sample = content.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty()
        val tabs = sample.count { it == '\t' }
        val commas = sample.count { it == ',' }
        val semis = sample.count { it == ';' }
        return when {
            tabs > commas && tabs > semis -> '\t'
            semis > commas && semis > 0 -> ';'
            else -> ','
        }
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

    private fun parseDelimitedRecords(content: String, delimiter: Char = ','): List<List<String>> {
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
                    delimiter -> {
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
