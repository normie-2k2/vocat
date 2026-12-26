package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.local.TtsAccent
import com.example.data.preferences.UserPreferences
import com.example.data.service.DataSyncManager
import com.example.data.service.WebServerStatus
import com.example.ui.theme.AppFontOption
import com.example.ui.theme.AppFontScale
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.SuccessGreenDark
import com.example.ui.theme.SuccessGreenLight
import com.example.ui.theme.toFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    isSyncing: Boolean,
    webServerStatus: WebServerStatus,
    onToggleWebServer: (Boolean) -> Unit,
    onGenerateStandaloneWebHtml: () -> String,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onSetFontOption: (AppFontOption) -> Unit,
    onSetFontScale: (AppFontScale) -> Unit,
    onSetTtsAccent: (TtsAccent) -> Unit,
    onSetTtsSpeechRate: (Float) -> Unit,
    onSetTtsPitch: (Float) -> Unit,
    onSetTtsAutoPlay: (Boolean) -> Unit,
    onSpeakSample: (String) -> Unit,
    onImportPublicSheet: (String) -> Unit,
    onPushAppsScript: (String) -> Unit,
    onPullAppsScript: (String) -> Unit,
    onGenerateJsonBackup: suspend () -> String,
    onGenerateCsvBackup: suspend () -> String,
    onImportBackupContent: (String, Boolean) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var publicSheetUrlInput by remember { mutableStateOf(preferences.publicSheetUrl) }
    var appsScriptUrlInput by remember { mutableStateOf(preferences.appsScriptUrl) }
    var showAppsScriptCodeDialog by remember { mutableStateOf(false) }

    LaunchedEffect(preferences.publicSheetUrl) {
        if (publicSheetUrlInput.isBlank() && preferences.publicSheetUrl.isNotBlank()) {
            publicSheetUrlInput = preferences.publicSheetUrl
        }
    }
    LaunchedEffect(preferences.appsScriptUrl) {
        if (appsScriptUrlInput.isBlank() && preferences.appsScriptUrl.isNotBlank()) {
            appsScriptUrlInput = preferences.appsScriptUrl
        }
    }

    // SAF Zero-Permission Export/Import Launchers
    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val content = onGenerateJsonBackup()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(content.toByteArray(Charsets.UTF_8))
                        }
                    }
                    onShowMessage("Đã xuất tệp sao lưu JSON thành công")
                } catch (e: Exception) {
                    onShowMessage("Lỗi xuất JSON: ${e.localizedMessage ?: "Không thể ghi tệp"}")
                }
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val content = onGenerateCsvBackup()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(content.toByteArray(Charsets.UTF_8))
                        }
                    }
                    onShowMessage("Đã xuất tệp CSV tương thích Google Sheets")
                } catch (e: Exception) {
                    onShowMessage("Lỗi xuất CSV: ${e.localizedMessage ?: "Không thể ghi tệp"}")
                }
            }
        }
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val content = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)
                            ?.use { it.readText() }.orEmpty()
                    }
                    if (content.isBlank()) {
                        onShowMessage("Tệp trống, không có dữ liệu để nhập")
                        return@launch
                    }
                    val trimmed = content.trimStart()
                    val isJson = trimmed.startsWith("{") || trimmed.startsWith("[")
                    onImportBackupContent(content, isJson)
                } catch (e: Exception) {
                    onShowMessage("Không thể đọc tệp: ${e.localizedMessage ?: "Lỗi"}")
                }
            }
        }
    }

    val exportWebHtmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val html = withContext(Dispatchers.IO) { onGenerateStandaloneWebHtml() }
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(html.toByteArray(Charsets.UTF_8))
                        }
                    }
                    onShowMessage("Đã xuất tệp Web App (vocabook-web.html) thành công")
                } catch (e: Exception) {
                    onShowMessage("Lỗi xuất Web App: ${e.localizedMessage ?: "Không thể ghi tệp"}")
                }
            }
        }
    }

    val isDark = LocalIsDarkTheme.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Cài đặt",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // 0. Phiên bản Web App & Đồng bộ Wi-Fi (LAN)
            item {
                SettingsSectionCard(
                    icon = Icons.Rounded.Language,
                    title = "Phiên bản Web & Đồng bộ Wi-Fi",
                    subtitle = "Mở VocaBook trên trình duyệt máy tính/điện thoại khác dùng chung dữ liệu trực tiếp"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (webServerStatus.isRunning) {
                                                if (isDark) SuccessGreenDark else SuccessGreenLight
                                            } else {
                                                MaterialTheme.colorScheme.outline
                                            }
                                        )
                                )
                                Column {
                                    Text(
                                        text = "Máy chủ Web nội bộ (LAN)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (webServerStatus.isRunning) {
                                            "Đang chạy trên cổng ${webServerStatus.port}"
                                        } else {
                                            "Tắt • Bật để học song song trên trình duyệt"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = webServerStatus.isRunning,
                                onCheckedChange = onToggleWebServer,
                                modifier = Modifier.testTag("toggle_web_server_switch")
                            )
                        }

                        if (!webServerStatus.errorMessage.isNullOrBlank()) {
                            Text(
                                text = webServerStatus.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        if (webServerStatus.isRunning) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Mở địa chỉ này trên trình duyệt (cùng mạng Wi-Fi):",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = webServerStatus.lanUrl,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.testTag("web_server_lan_url")
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilledTonalButton(
                                            onClick = {
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                clipboard.setPrimaryClip(
                                                    ClipData.newPlainText("VocaBook Web URL", webServerStatus.lanUrl)
                                                )
                                                onShowMessage("Đã sao chép địa chỉ ${webServerStatus.lanUrl}")
                                            },
                                            modifier = Modifier.testTag("copy_web_url_button")
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Sao chép")
                                        }
                                        Button(
                                            onClick = {
                                                try {
                                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(webServerStatus.localUrl))
                                                    context.startActivity(intent)
                                                } catch (_: Exception) {
                                                    onShowMessage("Không tìm thấy trình duyệt trên thiết bị")
                                                }
                                            },
                                            modifier = Modifier.testTag("open_web_browser_button")
                                        ) {
                                            Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Mở trên trình duyệt")
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Bản Web độc lập (Offline / Host)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Xuất thành 1 tệp HTML chạy ngay trên mọi trình duyệt và đồng bộ qua Google Sheet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = { exportWebHtmlLauncher.launch("vocabook-web.html") },
                                modifier = Modifier.testTag("export_standalone_web_button")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Xuất Web")
                            }
                        }
                    }
                }
            }

            // 1. Chủ đề (Theme)
            item {
                SettingsSectionCard(
                    icon = Icons.Rounded.DarkMode,
                    title = "Chủ đề hiển thị",
                    subtitle = "Chuyển đổi chế độ Sáng, Tối hoặc tự động theo máy"
                ) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        AppThemeMode.entries.forEachIndexed { idx, mode ->
                            SegmentedButton(
                                selected = preferences.themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = idx,
                                    count = AppThemeMode.entries.size
                                ),
                                modifier = Modifier.testTag("theme_option_${mode.key}")
                            ) {
                                Text(mode.displayName)
                            }
                        }
                    }
                }
            }

            // 2. Kết nối Google Sheet (Public CSV Link + Apps Script 2-Way Sync)
            item {
                SettingsSectionCard(
                    icon = Icons.Rounded.TableChart,
                    title = "Kết nối Google Sheet",
                    subtitle = "Nhập từ liên kết bảng tính công khai hoặc đồng bộ 2 chiều qua Apps Script"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Nhập nhanh từ link Google Sheet công khai (CSV)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        OutlinedTextField(
                            value = publicSheetUrlInput,
                            onValueChange = { publicSheetUrlInput = it },
                            label = { Text("Liên kết Google Sheet") },
                            placeholder = { Text("https://docs.google.com/spreadsheets/d/...") },
                            singleLine = true,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("public_sheet_url_input")
                        )
                        FilledTonalButton(
                            onClick = { onImportPublicSheet(publicSheetUrlInput) },
                            enabled = !isSyncing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("import_public_sheet_button")
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            } else {
                                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text("Nhập từ Google Sheet công khai")
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Đồng bộ 2 chiều (Apps Script)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            TextButton(onClick = { showAppsScriptCodeDialog = true }) {
                                Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Lấy mã mẫu")
                            }
                        }

                        OutlinedTextField(
                            value = appsScriptUrlInput,
                            onValueChange = { appsScriptUrlInput = it },
                            label = { Text("URL Apps Script Web App") },
                            placeholder = { Text("https://script.google.com/macros/s/.../exec") },
                            singleLine = true,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("apps_script_url_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onPushAppsScript(appsScriptUrlInput) },
                                enabled = !isSyncing,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("push_apps_script_button")
                            ) {
                                Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Đẩy lên")
                            }
                            OutlinedButton(
                                onClick = { onPullAppsScript(appsScriptUrlInput) },
                                enabled = !isSyncing,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pull_apps_script_button")
                            ) {
                                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Kéo về")
                            }
                        }
                    }
                }
            }

            // 3. Tải / Xuất dữ liệu (JSON & CSV via SAF)
            item {
                SettingsSectionCard(
                    icon = Icons.Rounded.Download,
                    title = "Tải & Xuất dữ liệu",
                    subtitle = "Sao lưu cục bộ hoặc nhập từ tệp JSON / CSV trên thiết bị"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { exportJsonLauncher.launch("vocabook_backup.json") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_json_button")
                            ) {
                                Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Xuất JSON")
                            }
                            FilledTonalButton(
                                onClick = { exportCsvLauncher.launch("vocabook_words.csv") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_csv_button")
                            ) {
                                Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Xuất CSV")
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                importFileLauncher.launch(
                                    arrayOf("application/json", "text/csv", "text/comma-separated-values", "text/plain", "*/*")
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("import_file_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Tải dữ liệu từ tệp JSON / CSV")
                        }
                    }
                }
            }

            // 4. Phông chữ (Typography)
            item {
                SettingsSectionCard(
                    icon = Icons.Rounded.FontDownload,
                    title = "Phông chữ & Cỡ chữ",
                    subtitle = "Áp dụng trực tiếp lên toàn bộ giao diện ứng dụng"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppFontOption.entries.forEach { option ->
                            val selected = preferences.fontOption == option
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { onSetFontOption(option) }
                                    .testTag("font_option_${option.key}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = option.displayName,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = option.toFontFamily()
                                            ),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${option.subtitle} — VocaBook học tiếng Anh",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = option.toFontFamily()
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Đang dùng",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Cỡ chữ",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            AppFontScale.entries.forEachIndexed { idx, scale ->
                                SegmentedButton(
                                    selected = preferences.fontScale == scale,
                                    onClick = { onSetFontScale(scale) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = idx,
                                        count = AppFontScale.entries.size
                                    )
                                ) {
                                    Text(scale.displayName)
                                }
                            }
                        }
                    }
                }
            }

            // 5. Giọng nói (TTS Voice Settings)
            item {
                SettingsSectionCard(
                    icon = Icons.Rounded.RecordVoiceOver,
                    title = "Giọng nói phát âm",
                    subtitle = "Cấu hình giọng đọc mặc định khi xem từ và làm bài tập"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TtsAccent.entries.forEach { accent ->
                                FilterChip(
                                    selected = preferences.ttsAccent == accent,
                                    onClick = { onSetTtsAccent(accent) },
                                    label = { Text(accent.displayName) }
                                )
                            }
                        }

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Tốc độ đọc", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "${"%.2f".format(preferences.ttsSpeechRate)}x",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = preferences.ttsSpeechRate,
                                onValueChange = onSetTtsSpeechRate,
                                valueRange = 0.5f..1.5f
                            )
                        }

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Cao độ giọng (Pitch)", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "${"%.2f".format(preferences.ttsPitch)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = preferences.ttsPitch,
                                onValueChange = onSetTtsPitch,
                                valueRange = 0.6f..1.4f
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Tự động phát âm khi luyện tập",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Tự đọc từ tiếng Anh ở đầu mỗi câu hỏi",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = preferences.ttsAutoPlay,
                                onCheckedChange = onSetTtsAutoPlay
                            )
                        }

                        FilledTonalButton(
                            onClick = { onSpeakSample("Welcome to VocaBook. Keep learning every day.") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("test_tts_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Nghe thử giọng đọc")
                        }
                    }
                }
            }

            // 6. Phiên bản cập nhật (Version p1.0.0)
            item {
                SettingsSectionCard(
                    icon = Icons.Rounded.Info,
                    title = "Phiên bản cập nhật",
                    subtitle = "Thông tin ứng dụng VocaBook"
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "VocaBook — Học từ vựng tiếng Anh",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Phiên bản hiện tại: ${BuildConfig.VERSION_NAME} (mỗi bản cập nhật tăng +1)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = BuildConfig.VERSION_NAME,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                                    .testTag("app_version_badge")
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showAppsScriptCodeDialog) {
        AlertDialog(
            onDismissRequest = { showAppsScriptCodeDialog = false },
            title = { Text("Mã Google Apps Script mẫu") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = "1. Mở Google Sheet → Tiện ích mở rộng → Apps Script.\n2. Dán đoạn mã sau và lưu.\n3. Chọn Triển khai → Tệp triển khai mới → Ứng dụng web (Quyền truy cập: Bất kỳ ai) rồi dán URL vào VocaBook.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = DataSyncManager.APPS_SCRIPT_TEMPLATE,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMonoFontFamily
                            ),
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(
                        ClipData.newPlainText("VocaBook Apps Script", DataSyncManager.APPS_SCRIPT_TEMPLATE)
                    )
                    onShowMessage("Đã sao chép mã Apps Script vào bộ nhớ tạm")
                    showAppsScriptCodeDialog = false
                }) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sao chép mã")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAppsScriptCodeDialog = false }) { Text("Đóng") }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    val isDark = com.example.ui.theme.LocalIsDarkTheme.current
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            content()
        }
    }
}
