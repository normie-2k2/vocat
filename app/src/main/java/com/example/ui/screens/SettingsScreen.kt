package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.TableView
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.local.TtsAccent
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.mascotTitleForLevel
import com.example.data.preferences.mascotXpToNextLevel
import com.example.data.service.DataSyncManager
import com.example.ui.components.mascotPerchable
import com.example.ui.theme.AppFontOption
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.CatIcons
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.toFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private enum class SettingsSheetType {
    APPEARANCE,
    MASCOT,
    GOOGLE_SHEET,
    VOICE,
    BACKUP,
    VERSION
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    isSyncing: Boolean,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onSetFontOption: (AppFontOption) -> Unit,
    onSetUiScale: (Float) -> Unit,
    onSetTtsAccent: (TtsAccent) -> Unit,
    onSetTtsSpeechRate: (Float) -> Unit,
    onSetTtsPitch: (Float) -> Unit,
    onSetTtsAutoPlay: (Boolean) -> Unit,
    onSpeakSample: (String) -> Unit,
    onImportPublicSheet: (String) -> Unit,
    onTestAppsScript: (String) -> Unit,
    onPushAppsScript: (String) -> Unit,
    onPullAppsScript: (String) -> Unit,
    onGenerateJsonBackup: suspend () -> String,
    onGenerateCsvBackup: suspend () -> String,
    onImportBackupContent: (String, Boolean) -> Unit,
    onImportExcelBytes: (ByteArray, String) -> Unit,
    onResetActivityCalendar: () -> Unit = {},
    onSetMascotEnabled: (Boolean) -> Unit = {},
    onSetMascotName: (String) -> Unit = {},
    onFeedMascot: () -> Unit = {},
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = LocalIsDarkTheme.current

    var activeSheet by remember { mutableStateOf<SettingsSheetType?>(null) }
    var sheetSyncTab by remember { mutableIntStateOf(0) } // 0 = Apps Script, 1 = Public CSV
    var publicSheetUrlInput by remember { mutableStateOf(preferences.publicSheetUrl) }
    var appsScriptUrlInput by remember { mutableStateOf(preferences.appsScriptUrl) }
    var showAppsScriptCodeDialog by remember { mutableStateOf(false) }
    var showResetCalendarDialog by remember { mutableStateOf(false) }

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
                    onShowMessage("Đã xuất tệp sao lưu JSON")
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
                    onShowMessage("Đã xuất tệp CSV")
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
                    val fileName = withContext(Dispatchers.IO) { queryDisplayName(context, uri) }
                    val rawBytes = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
                    }
                    if (rawBytes.isEmpty()) {
                        onShowMessage("Tệp trống")
                        return@launch
                    }
                    val isZip = rawBytes.size >= 4 && rawBytes[0] == 0x50.toByte() && rawBytes[1] == 0x4B.toByte()
                    val isOle2 = rawBytes.size >= 4 && rawBytes[0] == 0xD0.toByte() && rawBytes[1] == 0xCF.toByte()
                    val lowerName = fileName.lowercase()
                    if (isZip || isOle2 || lowerName.endsWith(".xlsx") || lowerName.endsWith(".xls")) {
                        onImportExcelBytes(rawBytes, fileName)
                        return@launch
                    }
                    val content = rawBytes.toString(Charsets.UTF_8)
                    val trimmed = content.trimStart()
                    if (trimmed.isEmpty()) {
                        onShowMessage("Tệp trống")
                        return@launch
                    }
                    if (trimmed.startsWith("<?xml", ignoreCase = true) || trimmed.contains("<Workbook", ignoreCase = true)) {
                        onImportExcelBytes(rawBytes, fileName)
                    } else {
                        val isJson = trimmed.startsWith("{") || trimmed.startsWith("[")
                        onImportBackupContent(content, isJson)
                    }
                } catch (e: Exception) {
                    onShowMessage("Không thể đọc tệp: ${e.localizedMessage ?: "Lỗi"}")
                }
            }
        }
    }

    val uiPercent = (preferences.uiScale * 100f).roundToInt()

    val (listState, canScroll) = rememberOverflowLazyListState()
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            userScrollEnabled = canScroll,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                CompactSettingsRow(
                    icon = CatIcons.Appearance,
                    title = "Giao diện & Kích thước",
                    summary = "${preferences.themeMode.displayName} • $uiPercent% • ${preferences.fontOption.displayName}",
                    testTag = "settings_row_appearance",
                    isDark = isDark,
                    onClick = { activeSheet = SettingsSheetType.APPEARANCE }
                )
            }

            item {
                val mascotSummary = if (preferences.mascotEnabled) {
                    "${preferences.mascotName} • Lv.${preferences.mascotLevel} • No ${preferences.mascotHunger}% • ${preferences.mascotTreats} hạt cá"
                } else {
                    "Đang tắt — chạm để bật linh vật mèo"
                }
                CompactSettingsRow(
                    icon = CatIcons.PawFilled,
                    title = "Linh vật mèo",
                    summary = mascotSummary,
                    testTag = "settings_row_mascot",
                    isDark = isDark,
                    trailingBadge = if (preferences.mascotEnabled) "Lv.${preferences.mascotLevel}" else "Tắt",
                    onClick = { activeSheet = SettingsSheetType.MASCOT }
                )
            }

            item {
                val sheetSummary = when {
                    preferences.appsScriptUrl.isNotBlank() -> "Apps Script 2 chiều"
                    preferences.publicSheetUrl.isNotBlank() -> "Sheet công khai"
                    else -> "Chưa liên kết"
                }
                CompactSettingsRow(
                    icon = CatIcons.SheetSync,
                    title = "Đồng bộ Google Sheet",
                    summary = sheetSummary,
                    testTag = "settings_row_google_sheet",
                    isDark = isDark,
                    onClick = { activeSheet = SettingsSheetType.GOOGLE_SHEET }
                )
            }

            item {
                CompactSettingsRow(
                    icon = CatIcons.Voice,
                    title = "Giọng đọc phát âm",
                    summary = "${preferences.ttsAccent.displayName} • ${"%.1f".format(preferences.ttsSpeechRate)}x",
                    testTag = "settings_row_voice",
                    isDark = isDark,
                    onClick = { activeSheet = SettingsSheetType.VOICE }
                )
            }

            item {
                CompactSettingsRow(
                    icon = CatIcons.Backup,
                    title = "Sao lưu & Khôi phục",
                    summary = "Excel / JSON / CSV",
                    testTag = "settings_row_backup",
                    isDark = isDark,
                    onClick = { activeSheet = SettingsSheetType.BACKUP }
                )
            }

            item {
                CompactSettingsRow(
                    icon = CatIcons.CalendarOutlined,
                    title = "Đặt lại lịch",
                    summary = "Xóa toàn bộ lịch sử hoạt động trước đó",
                    testTag = "settings_row_reset_calendar",
                    isDark = isDark,
                    onClick = { showResetCalendarDialog = true }
                )
            }

            item {
                CompactSettingsRow(
                    icon = CatIcons.Info,
                    title = "Phiên bản",
                    summary = BuildConfig.VERSION_NAME,
                    testTag = "settings_row_version",
                    isDark = isDark,
                    trailingBadge = BuildConfig.VERSION_NAME,
                    onClick = { activeSheet = SettingsSheetType.VERSION }
                )
            }

        }
    }

    if (showResetCalendarDialog) {
        AlertDialog(
            onDismissRequest = { showResetCalendarDialog = false },
            title = {
                Text(
                    text = "Đặt lại lịch hoạt động?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Thao tác này sẽ xóa toàn bộ lịch sử học tập và hoạt động trước đó trên lịch. Từ vựng và sách của bạn vẫn được giữ nguyên."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetCalendarDialog = false
                        onResetActivityCalendar()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("reset_calendar_confirm_button")
                ) {
                    Text("Xóa hoạt động")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetCalendarDialog = false },
                    modifier = Modifier.testTag("reset_calendar_cancel_button")
                ) {
                    Text("Hủy")
                }
            },
            modifier = Modifier.testTag("reset_calendar_confirm_dialog")
        )
    }

    // Floating ModalBottomSheet for each setting
    val sheet = activeSheet
    if (sheet != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { activeSheet = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScrollIfNeeded()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (sheet) {
                    SettingsSheetType.MASCOT -> {
                        var nameDraft by remember(preferences.mascotName) { mutableStateOf(preferences.mascotName) }
                        val xpNeeded = mascotXpToNextLevel(preferences.mascotLevel)
                        val darkFilter = remember {
                            ColorFilter.colorMatrix(
                                ColorMatrix(
                                    floatArrayOf(
                                        -1f, 0f, 0f, 0f, 250f,
                                        0f, -1f, 0f, 0f, 250f,
                                        0f, 0f, -1f, 0f, 250f,
                                        0f, 0f, 0f, 1f, 0f
                                    )
                                )
                            )
                        }
                        SheetHeader(icon = CatIcons.PawFilled, title = "Linh vật mèo đồng hành")

                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Image(
                                        painter = painterResource(
                                            id = if (preferences.mascotHunger < 40) R.drawable.mascot_cat_chill else R.drawable.mascot_cat_happy
                                        ),
                                        contentDescription = preferences.mascotName,
                                        colorFilter = if (isDark) darkFilter else null,
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "${preferences.mascotName} • Lv.${preferences.mascotLevel}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${mascotTitleForLevel(preferences.mascotLevel)} • ${preferences.mascotTreats} hạt cá",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = preferences.mascotEnabled,
                                    onCheckedChange = { onSetMascotEnabled(it) },
                                    modifier = Modifier.testTag("settings_mascot_toggle")
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Độ no", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                Text("${preferences.mascotHunger}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                            LinearProgressIndicator(
                                progress = { (preferences.mascotHunger / 100f).coerceIn(0f, 1f) },
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Kinh nghiệm (EXP)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${preferences.mascotXp} / $xpNeeded", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                            }
                            LinearProgressIndicator(
                                progress = { (preferences.mascotXp.toFloat() / xpNeeded.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = nameDraft,
                                onValueChange = { nameDraft = it.take(18) },
                                label = { Text("Tên linh vật") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_mascot_name_input")
                            )
                            FilledTonalButton(
                                onClick = { onSetMascotName(nameDraft) },
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                                modifier = Modifier.testTag("settings_mascot_name_save")
                            ) {
                                Text("Lưu", fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Button(
                            onClick = { onFeedMascot() },
                            enabled = preferences.mascotTreats > 0,
                            shape = MaterialTheme.shapes.medium,
                            contentPadding = PaddingValues(vertical = 13.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_mascot_feed_button")
                        ) {
                            Icon(Icons.Rounded.Restaurant, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (preferences.mascotTreats > 0) "Cho ${preferences.mascotName} ăn (-1 hạt cá)" else "Hết hạt cá — làm bài tập để kiếm thêm!",
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    SettingsSheetType.APPEARANCE -> {
                        SheetHeader(icon = CatIcons.Appearance, title = "Giao diện & Kích thước")

                        // Theme Modes including Black & White Monochrome (uniform 2-column grid)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Chế độ màu",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            val themeRows = remember { AppThemeMode.entries.chunked(2) }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                themeRows.forEach { rowModes ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(IntrinsicSize.Max),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        rowModes.forEach { mode ->
                                            val selected = preferences.themeMode == mode
                                            Surface(
                                                onClick = { onSetThemeMode(mode) },
                                                shape = MaterialTheme.shapes.small,
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.primaryContainer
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
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                                    .heightIn(min = 48.dp)
                                                    .testTag("theme_option_${mode.key}")
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                                    horizontalArrangement = Arrangement.Center,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    if (selected) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Check,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                    }
                                                    Text(
                                                        text = mode.displayName,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                        color = if (selected) {
                                                            MaterialTheme.colorScheme.onPrimaryContainer
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurface
                                                        },
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        textAlign = TextAlign.Center
                                                    )
                                                }
                                            }
                                        }
                                        if (rowModes.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Continuous UI + Font Size Slider
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Kích thước chữ & nút",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "$uiPercent%",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (uiPercent != 100) {
                                        IconButton(
                                            onClick = { onSetUiScale(1.0f) },
                                            modifier = Modifier.testTag("reset_ui_scale_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Refresh,
                                                contentDescription = "Đặt lại 100%",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Slider(
                                value = preferences.uiScale,
                                onValueChange = { onSetUiScale(it) },
                                valueRange = 0.85f..1.25f,
                                steps = 7,
                                modifier = Modifier.testTag("ui_scale_slider")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Nhỏ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Chuẩn", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Lớn", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Font Picker
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Phông chữ",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            AppFontOption.entries.forEach { option ->
                                val selected = preferences.fontOption == option
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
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
                                        Text(
                                            text = option.displayName,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = option.toFontFamily()
                                            ),
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Đang dùng",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SettingsSheetType.GOOGLE_SHEET -> {
                        SheetHeader(icon = CatIcons.SheetSync, title = "Đồng bộ Google Sheet")

                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = sheetSyncTab == 0,
                                onClick = { sheetSyncTab = 0 },
                                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                            ) {
                                Text("2 chiều")
                            }
                            SegmentedButton(
                                selected = sheetSyncTab == 1,
                                onClick = { sheetSyncTab = 1 },
                                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                            ) {
                                Text("Link công khai")
                            }
                        }

                        if (sheetSyncTab == 0) {
                            OutlinedTextField(
                                value = appsScriptUrlInput,
                                onValueChange = { appsScriptUrlInput = it },
                                label = { Text("URL Apps Script Web App") },
                                singleLine = true,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("apps_script_url_input")
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { onPushAppsScript(appsScriptUrlInput) },
                                    enabled = !isSyncing,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .heightIn(min = 48.dp)
                                        .testTag("push_apps_script_button")
                                ) {
                                    if (isSyncing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    } else {
                                        Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Đẩy lên", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = { onPullAppsScript(appsScriptUrlInput) },
                                    enabled = !isSyncing,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .heightIn(min = 48.dp)
                                        .testTag("pull_apps_script_button")
                                ) {
                                    Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Kéo về", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = { onTestAppsScript(appsScriptUrlInput) },
                                    enabled = !isSyncing,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .heightIn(min = 48.dp)
                                        .testTag("test_apps_script_button")
                                ) {
                                    Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Kiểm tra", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = { showAppsScriptCodeDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .heightIn(min = 48.dp)
                                        .testTag("view_apps_script_code_button")
                                ) {
                                    Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Mã mẫu", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        } else {
                            OutlinedTextField(
                                value = publicSheetUrlInput,
                                onValueChange = { publicSheetUrlInput = it },
                                label = { Text("Liên kết Google Sheet") },
                                singleLine = true,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("public_sheet_url_input")
                            )
                            Button(
                                onClick = { onImportPublicSheet(publicSheetUrlInput) },
                                enabled = !isSyncing,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("import_public_sheet_button")
                            ) {
                                if (isSyncing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Nhập từ Google Sheet")
                            }
                        }
                    }

                    SettingsSheetType.VOICE -> {
                        SheetHeader(icon = CatIcons.Voice, title = "Giọng đọc phát âm")

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TtsAccent.entries.forEach { accent ->
                                val selected = preferences.ttsAccent == accent
                                Surface(
                                    onClick = { onSetTtsAccent(accent) },
                                    shape = MaterialTheme.shapes.small,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer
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
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .heightIn(min = 48.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 8.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = accent.displayName,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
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
                                Text("Cao độ giọng", style = MaterialTheme.typography.bodyMedium)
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
                            Text(
                                text = "Tự phát âm khi luyện tập",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Switch(
                                checked = preferences.ttsAutoPlay,
                                onCheckedChange = onSetTtsAutoPlay
                            )
                        }

                        FilledTonalButton(
                            onClick = { onSpeakSample("Welcome to VocaBook. Keep learning every day.") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("test_tts_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Nghe thử")
                        }
                    }

                    SettingsSheetType.BACKUP -> {
                        SheetHeader(icon = CatIcons.Backup, title = "Sao lưu & Khôi phục")

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { exportJsonLauncher.launch("vocabook_backup.json") },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .heightIn(min = 48.dp)
                                    .testTag("export_json_button")
                            ) {
                                Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Xuất JSON", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            FilledTonalButton(
                                onClick = { exportCsvLauncher.launch("vocabook_words.csv") },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .heightIn(min = 48.dp)
                                    .testTag("export_csv_button")
                            ) {
                                Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Xuất CSV", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        Button(
                            onClick = {
                                importFileLauncher.launch(
                                    arrayOf(
                                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                        "application/vnd.ms-excel",
                                        "text/csv",
                                        "text/comma-separated-values",
                                        "*/*"
                                    )
                                )
                            },
                            enabled = !isSyncing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("import_excel_button")
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(Icons.Rounded.TableView, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Nhập tài liệu Excel (.xlsx)")
                        }

                        OutlinedButton(
                            onClick = {
                                importFileLauncher.launch(
                                    arrayOf(
                                        "application/json",
                                        "text/csv",
                                        "text/comma-separated-values",
                                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                        "text/plain",
                                        "*/*"
                                    )
                                )
                            },
                            enabled = !isSyncing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("import_file_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Nhập JSON / CSV")
                        }
                    }

                    SettingsSheetType.VERSION -> {
                        SheetHeader(icon = CatIcons.Info, title = "Thông tin ứng dụng")

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "VocaBook",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Phiên bản hiện tại: ${BuildConfig.VERSION_NAME}",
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
            }
        }
    }

    if (showAppsScriptCodeDialog) {
        AlertDialog(
            onDismissRequest = { showAppsScriptCodeDialog = false },
            title = { Text("Mã Google Apps Script") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScrollIfNeeded()
                ) {
                    Text(
                        text = "1. Mở Google Sheet → Tiện ích mở rộng → Apps Script.\n2. Dán mã bên dưới và lưu.\n3. Triển khai → Tệp triển khai mới → Ứng dụng web (Quyền: Bất kỳ ai) rồi dán URL vào ô trên.",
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
                    onShowMessage("Đã sao chép mã Apps Script")
                    showAppsScriptCodeDialog = false
                }) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sao chép")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAppsScriptCodeDialog = false }) { Text("Đóng") }
            }
        )
    }
}

@Composable
private fun CompactSettingsRow(
    icon: ImageVector,
    title: String,
    summary: String,
    testTag: String,
    isDark: Boolean,
    trailingBadge: String? = null,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = if (isDark) 0.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .mascotPerchable("settings_$testTag")
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (trailingBadge != null) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = trailingBadge,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SheetHeader(icon: ImageVector, title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun queryDisplayName(context: Context, uri: Uri): String {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else null
        }
    }.getOrNull()?.takeIf { it.isNotBlank() }
        ?: uri.lastPathSegment?.substringAfterLast('/')
        ?: "Excel"
}
