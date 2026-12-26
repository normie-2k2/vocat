package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.PracticeConfig
import com.example.data.local.WordEntity
import com.example.ui.VocaBookViewModel
import com.example.ui.screens.AddWordScreen
import com.example.ui.screens.BookDetailScreen
import com.example.ui.screens.PracticeHubScreen
import com.example.ui.screens.PracticeSessionScreen
import com.example.ui.screens.ProgressCalendarScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VocabularyScreen
import com.example.ui.theme.VocaBookTheme

private enum class MainTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    ADD("add", "Thêm vào", Icons.Filled.AddCircle, Icons.Outlined.AddCircleOutline),
    VOCABULARY("vocabulary", "Từ vựng", Icons.Filled.LibraryBooks, Icons.Outlined.LibraryBooks),
    PRACTICE("practice", "Bài tập", Icons.Filled.Quiz, Icons.Outlined.Quiz),
    CALENDAR("calendar", "Lịch", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    SETTINGS("settings", "Cài đặt", Icons.Filled.Settings, Icons.Outlined.Settings)
}

private enum class AppLayer {
    TABS,
    BOOK_DETAIL,
    PRACTICE_SESSION
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VocaBookApp()
        }
    }
}

@Composable
fun VocaBookApp(viewModel: VocaBookViewModel = viewModel()) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val shelvesWithBooks by viewModel.shelvesWithBooks.collectAsStateWithLifecycle()
    val allWords by viewModel.allWords.collectAsStateWithLifecycle()
    val activityLogs by viewModel.activityLogs.collectAsStateWithLifecycle()
    val selectedAddBookId by viewModel.selectedAddBookId.collectAsStateWithLifecycle()
    val suggestionState by viewModel.suggestionState.collectAsStateWithLifecycle()
    val clozeState by viewModel.clozeState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val webServerStatus by viewModel.webServerStatus.collectAsStateWithLifecycle()
    val dictionaryImportProgress by viewModel.dictionaryImportProgress.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    var currentTab by rememberSaveable { mutableStateOf(MainTab.ADD) }
    var openBookId by rememberSaveable { mutableStateOf<Long?>(null) }
    var practicePreselectedBookId by rememberSaveable { mutableStateOf<Long?>(null) }
    var activePracticeSession by remember { mutableStateOf<Pair<PracticeConfig, List<WordEntity>>?>(null) }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    VocaBookTheme(
        themeMode = preferences.themeMode,
        fontOption = preferences.fontOption,
        fontScale = preferences.fontScale
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp
            val activeLayer = when {
                activePracticeSession != null -> AppLayer.PRACTICE_SESSION
                openBookId != null -> AppLayer.BOOK_DETAIL
                else -> AppLayer.TABS
            }
            val inSubScreen = activeLayer != AppLayer.TABS

            val navBarItemColors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val navRailItemColors = NavigationRailItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            shape = MaterialTheme.shapes.small,
                            containerColor = MaterialTheme.colorScheme.onBackground,
                            contentColor = MaterialTheme.colorScheme.background
                        )
                    }
                },
                bottomBar = {
                    if (!useNavigationRail && !inSubScreen) {
                        Column {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 0.dp
                            ) {
                                MainTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        colors = navBarItemColors,
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tab.label,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier.testTag("nav_tab_${tab.route}")
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavigationRail && !inSubScreen) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            MainTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    colors = navRailItemColors,
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag("nav_rail_${tab.route}")
                                )
                            }
                        }
                        VerticalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    }

                    Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                        AnimatedVisibility(
                            visible = dictionaryImportProgress.isImporting,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            val total = dictionaryImportProgress.totalWords.coerceAtLeast(1)
                            val frac = (dictionaryImportProgress.processedWords.toFloat() / total).coerceIn(0f, 1f)
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Đang nạp sẵn 5.000 từ: ${dictionaryImportProgress.currentShelfName}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${dictionaryImportProgress.processedWords}/$total",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { frac },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        AnimatedContent(
                            targetState = activeLayer,
                            transitionSpec = {
                                if (targetState != AppLayer.TABS) {
                                    (slideInHorizontally(
                                        animationSpec = tween(240, easing = FastOutSlowInEasing),
                                        initialOffsetX = { it / 5 }
                                    ) + fadeIn(tween(200))) togetherWith
                                        fadeOut(tween(150))
                                } else {
                                    fadeIn(tween(180)) togetherWith
                                        (slideOutHorizontally(
                                            animationSpec = tween(220, easing = FastOutSlowInEasing),
                                            targetOffsetX = { it / 5 }
                                        ) + fadeOut(tween(160)))
                                }
                            },
                            label = "app_layer_transition"
                        ) { layer ->
                            when (layer) {
                                AppLayer.PRACTICE_SESSION -> {
                                    val activeSession = activePracticeSession
                                    if (activeSession != null) {
                                        PracticeSessionScreen(
                                            config = activeSession.first,
                                            sessionWords = activeSession.second,
                                            allWordsPool = allWords,
                                            clozeState = clozeState,
                                            onGenerateCloze = { viewModel.generateClozePassage(it) },
                                            onSpeak = { text, accent, rate, pitch ->
                                                viewModel.speak(text, accent, rate, pitch)
                                            },
                                            onRecordWordResult = { id, ok, autoMark ->
                                                viewModel.recordPracticeWordResult(id, ok, autoMark)
                                            },
                                            onCompleteSession = { title, correct, total ->
                                                viewModel.logPracticeSession(title, correct, total)
                                            },
                                            onExit = {
                                                viewModel.stopSpeaking()
                                                viewModel.resetClozeState()
                                                activePracticeSession = null
                                            }
                                        )
                                    }
                                }

                                AppLayer.BOOK_DETAIL -> {
                                    val viewingBookStats = remember(openBookId, shelvesWithBooks) {
                                        val id = openBookId ?: return@remember null
                                        shelvesWithBooks.flatMap { it.books }.find { it.book.id == id }
                                    }
                                    if (viewingBookStats != null) {
                                        val bookWords = remember(allWords, viewingBookStats.book.id) {
                                            allWords.filter { it.bookId == viewingBookStats.book.id }
                                        }
                                        BookDetailScreen(
                                            bookStats = viewingBookStats,
                                            words = bookWords,
                                            allShelves = shelvesWithBooks,
                                            onBack = { openBookId = null },
                                            onAddWordToThisBook = { bookId ->
                                                viewModel.selectAddBook(bookId)
                                                openBookId = null
                                                currentTab = MainTab.ADD
                                            },
                                            onPracticeThisBook = { bookId ->
                                                openBookId = null
                                                practicePreselectedBookId = bookId
                                                currentTab = MainTab.PRACTICE
                                            },
                                            onSpeak = { viewModel.speak(it) },
                                            onToggleKnown = { word, known -> viewModel.toggleWordKnown(word, known) },
                                            onUpdateWord = { viewModel.updateWord(it) },
                                            onMoveWord = { wordId, targetBookId ->
                                                viewModel.moveWordToBook(wordId, targetBookId)
                                            },
                                            onDeleteWord = { viewModel.deleteWord(it) }
                                        )
                                    }
                                }

                                AppLayer.TABS -> {
                                    AnimatedContent(
                                        targetState = currentTab,
                                        transitionSpec = {
                                            val forward = targetState.ordinal >= initialState.ordinal
                                            val offset: (Int) -> Int = { if (forward) it / 16 else -it / 16 }
                                            (fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                                                slideInHorizontally(tween(200, easing = FastOutSlowInEasing), offset)) togetherWith
                                                fadeOut(tween(120))
                                        },
                                        label = "main_tab_transition"
                                    ) { tab ->
                                        when (tab) {
                                            MainTab.ADD -> AddWordScreen(
                                                shelvesWithBooks = shelvesWithBooks,
                                                selectedBookId = selectedAddBookId,
                                                recentWords = allWords,
                                                suggestionState = suggestionState,
                                                onSelectBook = { viewModel.selectAddBook(it) },
                                                onRequestSuggestion = { text, debounced ->
                                                    viewModel.requestWordSuggestion(text, debounced)
                                                },
                                                onClearSuggestion = { viewModel.clearSuggestion() },
                                                onSpeak = { viewModel.speak(it) },
                                                onAddWord = { bookId, eng, vi, ipa, pos, ex ->
                                                    viewModel.addWord(bookId, eng, vi, ipa, pos, ex)
                                                },
                                                onDeleteWord = { viewModel.deleteWord(it) }
                                            )

                                            MainTab.VOCABULARY -> VocabularyScreen(
                                                shelvesWithBooks = shelvesWithBooks,
                                                layoutMode = preferences.shelfLayoutMode,
                                                onToggleLayout = { viewModel.setShelfLayoutMode(it) },
                                                onToggleShelfExpanded = { shelfId, expanded ->
                                                    viewModel.toggleShelfExpanded(shelfId, expanded)
                                                },
                                                onOpenBook = { openBookId = it },
                                                onCreateShelf = { viewModel.createShelf(it) },
                                                onRenameShelf = { id, name -> viewModel.renameShelf(id, name) },
                                                onDeleteShelf = { viewModel.deleteShelf(it) },
                                                onCreateBook = { shelfId, title, desc, colorKey ->
                                                    viewModel.createBook(shelfId, title, desc, colorKey)
                                                },
                                                onUpdateBook = { viewModel.updateBook(it) },
                                                onMoveBook = { bookId, targetShelfId ->
                                                    viewModel.moveBookToShelf(bookId, targetShelfId)
                                                },
                                                onDeleteBook = { viewModel.deleteBook(it) }
                                            )

                                            MainTab.PRACTICE -> PracticeHubScreen(
                                                shelvesWithBooks = shelvesWithBooks,
                                                allWords = allWords,
                                                preferences = preferences,
                                                preselectedBookId = practicePreselectedBookId,
                                                onClearPreselectedBook = { practicePreselectedBookId = null },
                                                onSpeakSample = { text, accent, rate, pitch ->
                                                    viewModel.speak(text, accent, rate, pitch)
                                                },
                                                onStartPractice = { config, filteredWords ->
                                                    activePracticeSession = config to filteredWords
                                                }
                                            )

                                            MainTab.CALENDAR -> ProgressCalendarScreen(
                                                allWords = allWords,
                                                activityLogs = activityLogs
                                            )

                                            MainTab.SETTINGS -> SettingsScreen(
                                                preferences = preferences,
                                                isSyncing = isSyncing,
                                                webServerStatus = webServerStatus,
                                                onToggleWebServer = { viewModel.toggleWebServer(it) },
                                                onGenerateStandaloneWebHtml = { viewModel.generateStandaloneWebAppHtml() },
                                                onSetThemeMode = { viewModel.setThemeMode(it) },
                                                onSetFontOption = { viewModel.setFontOption(it) },
                                                onSetFontScale = { viewModel.setFontScale(it) },
                                                onSetTtsAccent = { viewModel.setTtsAccent(it) },
                                                onSetTtsSpeechRate = { viewModel.setTtsSpeechRate(it) },
                                                onSetTtsPitch = { viewModel.setTtsPitch(it) },
                                                onSetTtsAutoPlay = { viewModel.setTtsAutoPlay(it) },
                                                onSpeakSample = { viewModel.speak(it) },
                                                onImportPublicSheet = { viewModel.importFromPublicGoogleSheet(it) },
                                                onPushAppsScript = { viewModel.pushToAppsScript(it) },
                                                onPullAppsScript = { viewModel.pullFromAppsScript(it) },
                                                onGenerateJsonBackup = { viewModel.generateJsonBackup() },
                                                onGenerateCsvBackup = { viewModel.generateCsvBackup() },
                                                onImportBackupContent = { content, isJson ->
                                                    viewModel.importBackupContent(content, isJson)
                                                },
                                                onShowMessage = { viewModel.showMessage(it) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        }
                    }
                }
            }
        }
    }
}
