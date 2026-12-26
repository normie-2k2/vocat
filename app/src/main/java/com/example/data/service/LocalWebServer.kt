package com.example.data.service

import android.content.Context
import com.example.BuildConfig
import com.example.data.local.BookEntity
import com.example.data.local.TtsAccent
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.VocaBookRepository
import com.example.ui.theme.AppFontOption
import com.example.ui.theme.AppFontScale
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException
import java.net.URLDecoder

data class WebServerStatus(
    val isRunning: Boolean = false,
    val port: Int = 8088,
    val lanUrl: String = "",
    val localUrl: String = "",
    val errorMessage: String? = null
)

/**
 * Lightweight, zero-dependency embedded HTTP server powered by ServerSocket + Kotlin Coroutines.
 * Serves the full VocaBook Web App and exposes a live REST API directly over Room Database
 * for instant Wi-Fi LAN sync between Mobile and Desktop/Web browsers.
 */
class LocalWebServer(
    private val context: Context,
    private val repository: VocaBookRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val aiRepository: AiVocabularyRepository,
    private val starterDictionaryManager: StarterDictionaryManager
) {
    private val serverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null

    private val _status = MutableStateFlow(WebServerStatus())
    val status: StateFlow<WebServerStatus> = _status.asStateFlow()

    fun start(preferredPort: Int = 8088) {
        if (_status.value.isRunning) return

        acceptJob = serverScope.launch {
            var boundSocket: ServerSocket? = null
            var chosenPort = preferredPort
            for (port in preferredPort..(preferredPort + 10)) {
                try {
                    val ss = ServerSocket(port)
                    ss.reuseAddress = true
                    boundSocket = ss
                    chosenPort = port
                    break
                } catch (_: Exception) {
                    // Try next port
                }
            }

            if (boundSocket == null) {
                _status.value = WebServerStatus(
                    isRunning = false,
                    errorMessage = "Không thể mở cổng mạng nội bộ (8088–8098)."
                )
                return@launch
            }

            serverSocket = boundSocket
            val lanIp = resolveLocalIpv4Address()
            val localUrl = "http://127.0.0.1:$chosenPort"
            val lanUrl = if (lanIp != null) "http://$lanIp:$chosenPort" else localUrl
            _status.value = WebServerStatus(
                isRunning = true,
                port = chosenPort,
                lanUrl = lanUrl,
                localUrl = localUrl,
                errorMessage = null
            )

            try {
                while (isActive && !boundSocket.isClosed) {
                    val client = boundSocket.accept()
                    launch { handleClient(client) }
                }
            } catch (_: SocketException) {
                // Expected when stop() closes the ServerSocket
            } catch (e: Exception) {
                if (_status.value.isRunning) {
                    _status.value = _status.value.copy(
                        isRunning = false,
                        errorMessage = e.localizedMessage ?: "Máy chủ Web đã dừng bất ngờ"
                    )
                }
            }
        }
    }

    fun stop() {
        try {
            serverSocket?.close()
        } catch (_: Exception) {
        }
        serverSocket = null
        acceptJob?.cancel()
        acceptJob = null
        _status.value = WebServerStatus(isRunning = false)
    }

    fun loadStandaloneWebHtml(): String {
        return context.assets.open(WEB_ASSET_PATH).bufferedReader(Charsets.UTF_8).use { it.readText() }
    }

    private suspend fun handleClient(socket: Socket) {
        socket.use { client ->
            client.soTimeout = 15_000
            val input = BufferedInputStream(client.getInputStream())
            val output = client.getOutputStream()

            val request = readHttpRequest(input) ?: return
            if (request.method == "OPTIONS") {
                writeResponse(output, 204, "No Content", "text/plain; charset=utf-8", ByteArray(0))
                return
            }

            try {
                routeRequest(request, output)
            } catch (e: Exception) {
                val err = JSONObject().put("error", e.localizedMessage ?: "Lỗi xử lý máy chủ").toString()
                writeJson(output, 500, "Internal Server Error", err)
            }
        }
    }

    private suspend fun routeRequest(req: HttpRequest, output: OutputStream) {
        val path = req.path
        val method = req.method

        when {
            // Static Web App entry
            method == "GET" && (path == "/" || path == "/index.html") -> {
                val html = loadStandaloneWebHtml()
                writeResponse(
                    output = output,
                    statusCode = 200,
                    statusText = "OK",
                    contentType = "text/html; charset=utf-8",
                    body = html.toByteArray(Charsets.UTF_8)
                )
            }

            method == "GET" && path == "/api/health" -> {
                val json = JSONObject()
                    .put("ok", true)
                    .put("app", "VocaBook")
                    .put("version", BuildConfig.VERSION_NAME)
                    .toString()
                writeJson(output, 200, "OK", json)
            }

            method == "GET" && path == "/api/state" -> {
                val json = buildFullStateJson()
                writeJson(output, 200, "OK", json)
            }

            method == "GET" && path == "/api/suggest" -> {
                val word = req.queryParams["word"].orEmpty().trim()
                val res = aiRepository.suggestWordDetails(word)
                val obj = JSONObject().apply {
                    put("english", res.english)
                    put("ipa", res.ipa)
                    put("partOfSpeech", res.partOfSpeech)
                    put("meanings", JSONArray(res.meanings))
                    put("example", res.example)
                }
                writeJson(output, 200, "OK", obj.toString())
            }

            // Shelves CRUD
            method == "POST" && path == "/api/shelves" -> {
                val body = JSONObject(req.body.ifBlank { "{}" })
                val name = body.optString("name", "").trim()
                val id = repository.createShelf(name)
                writeJson(output, 200, "OK", JSONObject().put("id", id).toString())
            }

            method == "PUT" && path.startsWith("/api/shelves/") -> {
                val id = path.removePrefix("/api/shelves/").toLongOrNull()
                    ?: return writeJson(output, 400, "Bad Request", """{"error":"Invalid shelf ID"}""")
                val body = JSONObject(req.body.ifBlank { "{}" })
                if (body.has("name")) {
                    repository.renameShelf(id, body.optString("name", ""))
                }
                if (body.has("isExpanded")) {
                    repository.toggleShelfExpanded(id, body.optBoolean("isExpanded", true))
                }
                writeJson(output, 200, "OK", """{"ok":true}""")
            }

            method == "DELETE" && path.startsWith("/api/shelves/") -> {
                val id = path.removePrefix("/api/shelves/").toLongOrNull()
                    ?: return writeJson(output, 400, "Bad Request", """{"error":"Invalid shelf ID"}""")
                repository.deleteShelf(id)
                writeJson(output, 200, "OK", """{"ok":true}""")
            }

            // Books CRUD
            method == "POST" && path == "/api/books" -> {
                val body = JSONObject(req.body.ifBlank { "{}" })
                val shelfId = body.optLong("shelfId", -1L)
                val title = body.optString("title", "").trim()
                val desc = body.optString("description", "").trim()
                val accent = body.optString("accentColorKey", "cobalt").ifBlank { "cobalt" }
                val id = repository.createBook(shelfId, title, desc, accent)
                writeJson(output, 200, "OK", JSONObject().put("id", id).toString())
            }

            method == "PUT" && path.startsWith("/api/books/") -> {
                val id = path.removePrefix("/api/books/").toLongOrNull()
                    ?: return writeJson(output, 400, "Bad Request", """{"error":"Invalid book ID"}""")
                val existing = repository.findBookById(id)
                    ?: return writeJson(output, 404, "Not Found", """{"error":"Book not found"}""")
                val body = JSONObject(req.body.ifBlank { "{}" })
                val updated = BookEntity(
                    id = existing.id,
                    shelfId = body.optLong("shelfId", existing.shelfId),
                    title = body.optString("title", existing.title).trim().ifEmpty { existing.title },
                    description = if (body.has("description")) body.optString("description", "").trim() else existing.description,
                    accentColorKey = body.optString("accentColorKey", existing.accentColorKey).ifBlank { existing.accentColorKey },
                    sortOrder = existing.sortOrder,
                    createdAt = existing.createdAt
                )
                repository.updateBook(updated)
                writeJson(output, 200, "OK", """{"ok":true}""")
            }

            method == "DELETE" && path.startsWith("/api/books/") -> {
                val id = path.removePrefix("/api/books/").toLongOrNull()
                    ?: return writeJson(output, 400, "Bad Request", """{"error":"Invalid book ID"}""")
                repository.deleteBook(id)
                writeJson(output, 200, "OK", """{"ok":true}""")
            }

            // Words CRUD
            method == "POST" && path == "/api/words" -> {
                val body = JSONObject(req.body.ifBlank { "{}" })
                val requestedBookId = body.optLong("bookId", -1L)
                val targetBook = repository.findBookById(requestedBookId)
                val resolvedBookId = targetBook?.id ?: repository.ensureDefaultStructureExists()
                val resolvedTitle = targetBook?.title ?: "Từ vựng chung"
                val id = repository.addWord(
                    bookId = resolvedBookId,
                    english = body.optString("english", ""),
                    vietnamese = body.optString("vietnamese", ""),
                    ipa = body.optString("ipa", ""),
                    partOfSpeech = body.optString("partOfSpeech", ""),
                    example = body.optString("example", ""),
                    bookTitle = resolvedTitle
                )
                writeJson(output, 200, "OK", JSONObject().put("id", id).toString())
            }

            method == "PUT" && path.startsWith("/api/words/") -> {
                val id = path.removePrefix("/api/words/").toLongOrNull()
                    ?: return writeJson(output, 400, "Bad Request", """{"error":"Invalid word ID"}""")
                val existing = repository.findWordById(id)
                    ?: return writeJson(output, 404, "Not Found", """{"error":"Word not found"}""")
                val body = JSONObject(req.body.ifBlank { "{}" })

                val onlyKnownToggle = body.length() == 1 && body.has("isKnown")
                val onlyMoveBook = body.length() == 1 && body.has("bookId")

                when {
                    onlyKnownToggle -> {
                        repository.toggleWordKnown(existing, body.optBoolean("isKnown", existing.isKnown))
                    }
                    onlyMoveBook -> {
                        repository.moveWordToBook(id, body.optLong("bookId", existing.bookId))
                    }
                    else -> {
                        repository.updateWord(
                            existing.copy(
                                bookId = body.optLong("bookId", existing.bookId),
                                english = body.optString("english", existing.english).trim().ifEmpty { existing.english },
                                vietnamese = body.optString("vietnamese", existing.vietnamese).trim().ifEmpty { existing.vietnamese },
                                ipa = if (body.has("ipa")) body.optString("ipa", "").trim() else existing.ipa,
                                partOfSpeech = if (body.has("partOfSpeech")) body.optString("partOfSpeech", "").trim() else existing.partOfSpeech,
                                example = if (body.has("example")) body.optString("example", "").trim() else existing.example,
                                isKnown = if (body.has("isKnown")) body.optBoolean("isKnown", existing.isKnown) else existing.isKnown
                            )
                        )
                    }
                }
                writeJson(output, 200, "OK", """{"ok":true}""")
            }

            method == "DELETE" && path.startsWith("/api/words/") -> {
                val id = path.removePrefix("/api/words/").toLongOrNull()
                    ?: return writeJson(output, 400, "Bad Request", """{"error":"Invalid word ID"}""")
                repository.deleteWordById(id)
                writeJson(output, 200, "OK", """{"ok":true}""")
            }

            // Practice tracking & Cloze
            method == "POST" && path == "/api/practice/result" -> {
                val body = JSONObject(req.body.ifBlank { "{}" })
                repository.recordWordPracticeResult(
                    wordId = body.optLong("wordId", -1L),
                    isCorrect = body.optBoolean("isCorrect", false),
                    autoMarkKnown = body.optBoolean("autoMarkKnown", false)
                )
                writeJson(output, 200, "OK", """{"ok":true}""")
            }

            method == "POST" && path == "/api/practice/complete" -> {
                val body = JSONObject(req.body.ifBlank { "{}" })
                repository.logPracticeSession(
                    exerciseTitle = body.optString("exerciseTitle", "Bài luyện tập"),
                    correctCount = body.optInt("correctCount", 0),
                    totalCount = body.optInt("totalCount", 0)
                )
                writeJson(output, 200, "OK", """{"ok":true}""")
            }

            method == "POST" && path == "/api/practice/cloze" -> {
                val body = JSONObject(req.body.ifBlank { "{}" })
                val idArr = body.optJSONArray("wordIds") ?: JSONArray()
                val idSet = mutableSetOf<Long>()
                for (i in 0 until idArr.length()) idSet.add(idArr.optLong(i))
                val snap = repository.getSnapshotOnce()
                val words = snap.words.filter { it.id in idSet }
                val passage = aiRepository.generateClozePassage(words)
                val resObj = JSONObject().apply {
                    put("title", passage.title)
                    put("segments", JSONArray(passage.segments))
                    put("vietnameseSummary", passage.vietnameseSummary)
                    put("wordBank", JSONArray(passage.wordBank))
                    val blanksArr = JSONArray()
                    passage.blanks.forEach { b ->
                        blanksArr.put(
                            JSONObject().apply {
                                put("index", b.index)
                                put("wordId", b.wordId)
                                put("answerEnglish", b.answerEnglish)
                                put("hintVietnamese", b.hintVietnamese)
                                put("ipa", b.ipa)
                            }
                        )
                    }
                    put("blanks", blanksArr)
                }
                writeJson(output, 200, "OK", resObj.toString())
            }

            // Google Sheet & Backup Sync
            method == "POST" && path == "/api/sync/sheet-import" -> {
                val body = JSONObject(req.body.ifBlank { "{}" })
                val url = body.optString("url", "").trim()
                preferencesRepository.setPublicSheetUrl(url)
                val count = repository.importFromPublicGoogleSheet(url)
                writeJson(output, 200, "OK", JSONObject().put("imported", count).toString())
            }

            method == "POST" && path == "/api/sync/apps-script-push" -> {
                val body = JSONObject(req.body.ifBlank { "{}" })
                val url = body.optString("url", "").trim()
                preferencesRepository.setAppsScriptUrl(url)
                val message = repository.pushToAppsScript(url)
                writeJson(output, 200, "OK", JSONObject().put("message", message).toString())
            }

            method == "POST" && path == "/api/sync/apps-script-pull" -> {
                val body = JSONObject(req.body.ifBlank { "{}" })
                val url = body.optString("url", "").trim()
                preferencesRepository.setAppsScriptUrl(url)
                val count = repository.pullFromAppsScript(url)
                writeJson(output, 200, "OK", JSONObject().put("imported", count).toString())
            }

            method == "GET" && path == "/api/export/json" -> {
                val content = repository.exportJson()
                writeResponse(
                    output = output,
                    statusCode = 200,
                    statusText = "OK",
                    contentType = "application/json; charset=utf-8",
                    body = content.toByteArray(Charsets.UTF_8),
                    extraHeaders = mapOf("Content-Disposition" to "attachment; filename=\"vocabook-backup.json\"")
                )
            }

            method == "GET" && path == "/api/export/csv" -> {
                val content = repository.exportCsv()
                writeResponse(
                    output = output,
                    statusCode = 200,
                    statusText = "OK",
                    contentType = "text/csv; charset=utf-8",
                    body = content.toByteArray(Charsets.UTF_8),
                    extraHeaders = mapOf("Content-Disposition" to "attachment; filename=\"vocabook-words.csv\"")
                )
            }

            method == "POST" && path == "/api/import" -> {
                val body = JSONObject(req.body.ifBlank { "{}" })
                val content = body.optString("content", "")
                val isJson = body.optBoolean("isJson", content.trimStart().startsWith("{") || content.trimStart().startsWith("["))
                val count = if (isJson) repository.importJsonBackup(content) else repository.importCsvText(content)
                writeJson(output, 200, "OK", JSONObject().put("imported", count).toString())
            }

            method == "POST" && path == "/api/dictionary/import-5000" -> {
                val entries = starterDictionaryManager.loadAllEntries()
                val (addedWords, addedBooks) = repository.importStarterDictionaryBundle(entries) { _, _, _ -> }
                val res = JSONObject()
                    .put("addedWords", addedWords)
                    .put("addedBooks", addedBooks)
                    .toString()
                writeJson(output, 200, "OK", res)
            }

            method == "PUT" && path == "/api/preferences" -> {
                val body = JSONObject(req.body.ifBlank { "{}" })
                if (body.has("themeMode")) {
                    preferencesRepository.setThemeMode(AppThemeMode.fromKey(body.optString("themeMode")))
                }
                if (body.has("fontOption")) {
                    preferencesRepository.setFontOption(AppFontOption.fromKey(body.optString("fontOption")))
                }
                if (body.has("fontScale")) {
                    preferencesRepository.setFontScale(AppFontScale.fromKey(body.optString("fontScale")))
                }
                if (body.has("ttsAccent")) {
                    preferencesRepository.setTtsAccent(TtsAccent.fromKey(body.optString("ttsAccent")))
                }
                if (body.has("ttsSpeechRate")) {
                    preferencesRepository.setTtsSpeechRate(body.optDouble("ttsSpeechRate", 0.95).toFloat())
                }
                if (body.has("ttsPitch")) {
                    preferencesRepository.setTtsPitch(body.optDouble("ttsPitch", 1.0).toFloat())
                }
                if (body.has("ttsAutoPlay")) {
                    preferencesRepository.setTtsAutoPlay(body.optBoolean("ttsAutoPlay", false))
                }
                if (body.has("publicSheetUrl")) {
                    preferencesRepository.setPublicSheetUrl(body.optString("publicSheetUrl", ""))
                }
                if (body.has("appsScriptUrl")) {
                    preferencesRepository.setAppsScriptUrl(body.optString("appsScriptUrl", ""))
                }
                writeJson(output, 200, "OK", """{"ok":true}""")
            }

            else -> {
                writeJson(output, 404, "Not Found", """{"error":"Not Found"}""")
            }
        }
    }

    private suspend fun buildFullStateJson(): String {
        val snap = repository.getSnapshotOnce()
        val prefs = preferencesRepository.preferencesFlow.first()

        val root = JSONObject()
        root.put("version", BuildConfig.VERSION_NAME)
        root.put("todayEpochDay", VocaBookRepository.todayEpochDay())

        val shelvesArr = JSONArray()
        snap.shelves.forEach { s ->
            shelvesArr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("name", s.name)
                    put("isExpanded", s.isExpanded)
                    put("sortOrder", s.sortOrder)
                    put("createdAt", s.createdAt)
                }
            )
        }
        root.put("shelves", shelvesArr)

        val booksArr = JSONArray()
        snap.books.forEach { b ->
            booksArr.put(
                JSONObject().apply {
                    put("id", b.id)
                    put("shelfId", b.shelfId)
                    put("title", b.title)
                    put("description", b.description)
                    put("accentColorKey", b.accentColorKey)
                    put("sortOrder", b.sortOrder)
                    put("createdAt", b.createdAt)
                }
            )
        }
        root.put("books", booksArr)

        val wordsArr = JSONArray()
        snap.words.forEach { w ->
            wordsArr.put(
                JSONObject().apply {
                    put("id", w.id)
                    put("bookId", w.bookId)
                    put("english", w.english)
                    put("vietnamese", w.vietnamese)
                    put("ipa", w.ipa)
                    put("partOfSpeech", w.partOfSpeech)
                    put("example", w.example)
                    put("isKnown", w.isKnown)
                    put("reviewCount", w.reviewCount)
                    put("correctCount", w.correctCount)
                    put("createdAt", w.createdAt)
                    put("updatedAt", w.updatedAt)
                }
            )
        }
        root.put("words", wordsArr)

        val logsArr = JSONArray()
        snap.logs.forEach { l ->
            logsArr.put(
                JSONObject().apply {
                    put("id", l.id)
                    put("dateEpochDay", l.dateEpochDay)
                    put("category", l.category)
                    put("actionTitle", l.actionTitle)
                    put("detailSummary", l.detailSummary)
                    put("itemCount", l.itemCount)
                    if (l.accuracyPercent != null) put("accuracyPercent", l.accuracyPercent)
                    put("timestamp", l.timestamp)
                }
            )
        }
        root.put("activityLogs", logsArr)

        root.put(
            "preferences",
            JSONObject().apply {
                put("themeMode", prefs.themeMode.key)
                put("fontOption", prefs.fontOption.key)
                put("fontScale", prefs.fontScale.key)
                put("ttsAccent", prefs.ttsAccent.key)
                put("ttsSpeechRate", prefs.ttsSpeechRate.toDouble())
                put("ttsPitch", prefs.ttsPitch.toDouble())
                put("ttsAutoPlay", prefs.ttsAutoPlay)
                put("publicSheetUrl", prefs.publicSheetUrl)
                put("appsScriptUrl", prefs.appsScriptUrl)
                put("appsScriptTemplate", DataSyncManager.APPS_SCRIPT_TEMPLATE)
            }
        )

        return root.toString()
    }

    private data class HttpRequest(
        val method: String,
        val path: String,
        val queryParams: Map<String, String>,
        val body: String
    )

    private fun readHttpRequest(input: BufferedInputStream): HttpRequest? {
        val headerBytes = ByteArrayOutputStream()
        var prev1 = 0
        var prev2 = 0
        var prev3 = 0
        while (true) {
            val b = input.read()
            if (b == -1) return null
            headerBytes.write(b)
            if (prev3 == '\r'.code && prev2 == '\n'.code && prev1 == '\r'.code && b == '\n'.code) {
                break
            }
            prev3 = prev2
            prev2 = prev1
            prev1 = b
            if (headerBytes.size() > 65_536) return null
        }

        val headerText = headerBytes.toString("UTF-8")
        val lines = headerText.split("\r\n")
        val requestLine = lines.firstOrNull()?.trim().orEmpty()
        val parts = requestLine.split(" ")
        if (parts.size < 2) return null

        val method = parts[0].uppercase()
        val rawTarget = parts[1]
        val qIdx = rawTarget.indexOf('?')
        val path = if (qIdx >= 0) rawTarget.substring(0, qIdx) else rawTarget
        val queryMap = mutableMapOf<String, String>()
        if (qIdx >= 0 && qIdx + 1 < rawTarget.length) {
            rawTarget.substring(qIdx + 1).split("&").forEach { pair ->
                val eq = pair.indexOf('=')
                if (eq > 0) {
                    val k = URLDecoder.decode(pair.substring(0, eq), "UTF-8")
                    val v = URLDecoder.decode(pair.substring(eq + 1), "UTF-8")
                    queryMap[k] = v
                }
            }
        }

        var contentLength = 0
        for (i in 1 until lines.size) {
            val line = lines[i]
            val colon = line.indexOf(':')
            if (colon > 0) {
                val key = line.substring(0, colon).trim().lowercase()
                if (key == "content-length") {
                    contentLength = line.substring(colon + 1).trim().toIntOrNull() ?: 0
                }
            }
        }

        val bodyString = if (contentLength > 0 && contentLength <= 10 * 1024 * 1024) {
            val buf = ByteArray(contentLength)
            var totalRead = 0
            while (totalRead < contentLength) {
                val read = input.read(buf, totalRead, contentLength - totalRead)
                if (read == -1) break
                totalRead += read
            }
            String(buf, 0, totalRead, Charsets.UTF_8)
        } else {
            ""
        }

        return HttpRequest(method, path, queryMap, bodyString)
    }

    private fun writeJson(output: OutputStream, statusCode: Int, statusText: String, json: String) {
        writeResponse(
            output = output,
            statusCode = statusCode,
            statusText = statusText,
            contentType = "application/json; charset=utf-8",
            body = json.toByteArray(Charsets.UTF_8)
        )
    }

    private fun writeResponse(
        output: OutputStream,
        statusCode: Int,
        statusText: String,
        contentType: String,
        body: ByteArray,
        extraHeaders: Map<String, String> = emptyMap()
    ) {
        val sb = StringBuilder()
        sb.append("HTTP/1.1 ").append(statusCode).append(' ').append(statusText).append("\r\n")
        sb.append("Content-Type: ").append(contentType).append("\r\n")
        sb.append("Content-Length: ").append(body.size).append("\r\n")
        sb.append("Cache-Control: no-cache, no-store, must-revalidate\r\n")
        sb.append("Access-Control-Allow-Origin: *\r\n")
        sb.append("Access-Control-Allow-Methods: GET, POST, PUT, DELETE, OPTIONS\r\n")
        sb.append("Access-Control-Allow-Headers: Content-Type\r\n")
        sb.append("Connection: close\r\n")
        extraHeaders.forEach { (k, v) ->
            sb.append(k).append(": ").append(v).append("\r\n")
        }
        sb.append("\r\n")
        output.write(sb.toString().toByteArray(Charsets.UTF_8))
        if (body.isNotEmpty()) {
            output.write(body)
        }
        output.flush()
    }

    private fun resolveLocalIpv4Address(): String? {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
            var fallback: String? = null
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback || iface.isVirtual) continue
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress ?: continue
                        if (ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172.")) {
                            return ip
                        }
                        if (fallback == null) fallback = ip
                    }
                }
            }
            fallback
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        const val WEB_ASSET_PATH = "web/vocabook-web.html"
    }
}
