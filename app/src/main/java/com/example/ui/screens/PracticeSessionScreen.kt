package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.data.local.PracticeConfig
import com.example.data.local.PracticeType
import com.example.data.local.TestTarget
import com.example.data.local.TtsAccent
import com.example.data.local.WordEntity
import com.example.data.local.WordMastery
import com.example.ui.ClozeUiState
import com.example.ui.theme.CatIcons
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.SuccessGreenDark
import com.example.ui.theme.SuccessGreenLight
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class PracticeRunMode {
    INITIAL,
    RETRY_WRONG,
    RETRY_ALL
}

@Composable
private fun rememberPassiveTapBlocker(): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    return Modifier.clickable(
        interactionSource = interactionSource,
        indication = null,
        onClick = {}
    )
}

@Composable
fun PracticeSessionScreen(
    config: PracticeConfig,
    sessionWords: List<WordEntity>,
    allWordsPool: List<WordEntity>,
    clozeState: ClozeUiState,
    initialIndex: Int = 0,
    initialCorrectCount: Int = 0,
    initialClozeAnswers: Map<Int, String> = emptyMap(),
    onSaveProgress: (currentIndex: Int, correctCount: Int, clozeAnswers: Map<Int, String>) -> Unit,
    onGenerateCloze: (List<WordEntity>) -> Unit,
    onSpeak: (String, TtsAccent, Float, Float) -> Unit,
    onRecordBatchResults: (Map<Long, Boolean>) -> Unit,
    onCompleteSession: (String, Int, Int) -> Unit,
    onExit: () -> Unit,
    onUpdateWord: (WordEntity) -> Unit = {},
    onAnswerFeedback: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val successColor = if (isDark) SuccessGreenDark else SuccessGreenLight

    var isFinished by remember { mutableStateOf(false) }
    var finalCorrect by remember { mutableIntStateOf(0) }
    var finalTotal by remember { mutableIntStateOf(sessionWords.size) }
    var sessionNonce by remember { mutableIntStateOf(0) }
    var runMode by remember { mutableStateOf(PracticeRunMode.INITIAL) }
    var lastRunMode by remember { mutableStateOf(PracticeRunMode.INITIAL) }
    var sessionWordsState by remember { mutableStateOf(sessionWords) }
    var activeWords by remember { mutableStateOf(sessionWords) }
    var lastWrongWords by remember { mutableStateOf<List<WordEntity>>(emptyList()) }
    var lastRecoveredCount by remember { mutableIntStateOf(0) }

    fun handleInPlaceWordUpdate(updated: WordEntity) {
        sessionWordsState = sessionWordsState.map { if (it.id == updated.id) updated else it }
        activeWords = activeWords.map { if (it.id == updated.id) updated else it }
        lastWrongWords = lastWrongWords.map { if (it.id == updated.id) updated else it }
        onUpdateWord(updated)
    }

    var trackedIndex by remember { mutableIntStateOf(initialIndex.coerceIn(0, (sessionWords.size - 1).coerceAtLeast(0))) }
    var trackedCorrect by remember { mutableIntStateOf(initialCorrectCount.coerceAtLeast(0)) }
    var trackedClozeAnswers by remember { mutableStateOf(initialClozeAnswers) }

    val supportsDraft = config.practiceType != PracticeType.CAMPFIRE_GAME

    fun persistProgress(index: Int, correct: Int, clozeMap: Map<Int, String> = trackedClozeAnswers) {
        trackedIndex = index
        trackedCorrect = correct
        trackedClozeAnswers = clozeMap
        if (supportsDraft && !isFinished && runMode == PracticeRunMode.INITIAL && activeWords.isNotEmpty()) {
            onSaveProgress(index, correct, clozeMap)
        }
    }

    fun exitWithSave() {
        if (supportsDraft && !isFinished && runMode == PracticeRunMode.INITIAL && activeWords.isNotEmpty()) {
            onSaveProgress(trackedIndex, trackedCorrect, trackedClozeAnswers)
        }
        onExit()
    }

    BackHandler { exitWithSave() }

    LaunchedEffect(sessionNonce) {
        if (supportsDraft && !isFinished && runMode == PracticeRunMode.INITIAL && activeWords.isNotEmpty()) {
            onSaveProgress(trackedIndex, trackedCorrect, trackedClozeAnswers)
        }
    }

    fun finish(correct: Int, total: Int, wordResults: Map<Long, Boolean>) {
        finalCorrect = correct
        finalTotal = total
        lastRunMode = runMode
        val wrongIds = wordResults.filterValues { !it }.keys
        lastWrongWords = activeWords.filter { it.id in wrongIds }
        isFinished = true
        when (runMode) {
            PracticeRunMode.INITIAL -> {
                lastRecoveredCount = 0
                onRecordBatchResults(wordResults)
                onCompleteSession(config.practiceType.title, correct, total)
            }
            PracticeRunMode.RETRY_WRONG -> {
                val recovered = wordResults.filterValues { it }
                lastRecoveredCount = recovered.size
                if (recovered.isNotEmpty()) {
                    onRecordBatchResults(recovered)
                }
            }
            PracticeRunMode.RETRY_ALL -> {
                lastRecoveredCount = 0
            }
        }
    }

    val isDictationMode = config.practiceType == PracticeType.DICTATION
    val isDictationFullBleed = isDictationMode && !isFinished

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (isDictationMode) Modifier.statusBarsPadding() else Modifier)
                .then(if (isDictationFullBleed) Modifier else Modifier.widthIn(max = 720.dp))
                .padding(top = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Crisp Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { exitWithSave() },
                    modifier = Modifier.testTag("practice_exit_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Thoát bài tập"
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = config.practiceType.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${activeWords.size} từ • ${config.ttsAccent.displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (runMode != PracticeRunMode.INITIAL && !isFinished) {
                    val isWrongRetry = runMode == PracticeRunMode.RETRY_WRONG
                    Surface(
                        shape = CircleShape,
                        color = if (isWrongRetry) {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                        border = BorderStroke(
                            1.2.dp,
                            if (isWrongRetry) MaterialTheme.colorScheme.error.copy(alpha = 0.65f)
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                        )
                    ) {
                        Text(
                            text = if (isWrongRetry) "Ôn ${activeWords.size} câu sai" else "Làm lại • Không lưu",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isWrongRetry) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            AnimatedContent(
                targetState = isFinished,
                transitionSpec = {
                    (fadeIn(tween(260)) + scaleIn(initialScale = 0.96f, animationSpec = spring(dampingRatio = 0.85f, stiffness = 360f))) togetherWith
                        (fadeOut(tween(180)) + scaleOut(targetScale = 0.97f, animationSpec = tween(180)))
                },
                label = "practice_stage_transition",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { finishedState ->
                if (finishedState) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (isDictationMode) Modifier.navigationBarsPadding() else Modifier)
                            .padding(horizontal = 16.dp)
                    ) {
                        PracticeSummaryView(
                            exerciseTitle = config.practiceType.title,
                            correctCount = finalCorrect,
                            totalCount = finalTotal,
                            wrongCount = lastWrongWords.size,
                            recoveredCount = lastRecoveredCount,
                            lastRunMode = lastRunMode,
                            successColor = successColor,
                            onRetryWrong = {
                                if (lastWrongWords.isNotEmpty()) {
                                    activeWords = lastWrongWords
                                    runMode = PracticeRunMode.RETRY_WRONG
                                    isFinished = false
                                    trackedIndex = 0
                                    trackedCorrect = 0
                                    trackedClozeAnswers = emptyMap()
                                    sessionNonce++
                                }
                            },
                            onRestartAll = {
                                activeWords = sessionWordsState
                                runMode = PracticeRunMode.RETRY_ALL
                                isFinished = false
                                trackedIndex = 0
                                trackedCorrect = 0
                                trackedClozeAnswers = emptyMap()
                                sessionNonce++
                            },
                            onDone = onExit
                        )
                    }
                } else {
                    val startIdx = if (sessionNonce == 0) initialIndex.coerceIn(0, (activeWords.size - 1).coerceAtLeast(0)) else 0
                    val startCloze = if (sessionNonce == 0) initialClozeAnswers else emptyMap()

                    when (config.practiceType) {
                        PracticeType.FLASHCARD -> FlashcardPracticeBody(
                            keyNonce = sessionNonce,
                            initialIndex = startIdx,
                            config = config,
                            words = activeWords,
                            successColor = successColor,
                            onSpeak = { text -> onSpeak(text, config.ttsAccent, config.speechRate, config.pitch) },
                            onProgressChange = { idx, known -> persistProgress(idx, known) },
                            onAnswerFeedback = onAnswerFeedback,
                            onFinished = { correct, total, results -> finish(correct, total, results) }
                        )

                        PracticeType.MULTIPLE_CHOICE -> MultipleChoicePracticeBody(
                            keyNonce = sessionNonce,
                            initialIndex = startIdx,
                            config = config,
                            words = activeWords,
                            pool = allWordsPool,
                            successColor = successColor,
                            onSpeak = { text -> onSpeak(text, config.ttsAccent, config.speechRate, config.pitch) },
                            onProgressChange = { idx, corr -> persistProgress(idx, corr) },
                            onAnswerFeedback = onAnswerFeedback,
                            onFinished = { correct, total, results -> finish(correct, total, results) }
                        )

                        PracticeType.DICTATION -> DictationPracticeBody(
                            keyNonce = sessionNonce,
                            initialIndex = startIdx,
                            config = config,
                            words = activeWords,
                            successColor = successColor,
                            onSpeak = { text, rate -> onSpeak(text, config.ttsAccent, rate, config.pitch) },
                            onUpdateWord = { updated -> handleInPlaceWordUpdate(updated) },
                            onProgressChange = { idx, corr -> persistProgress(idx, corr) },
                            onAnswerFeedback = onAnswerFeedback,
                            onFinished = { correct, total, results -> finish(correct, total, results) }
                        )

                        PracticeType.READING_CLOZE -> Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp)
                        ) {
                            ReadingClozePracticeBody(
                                keyNonce = sessionNonce,
                                initialClozeAnswers = startCloze,
                                config = config,
                                clozeState = clozeState,
                                successColor = successColor,
                                onGenerateCloze = { onGenerateCloze(activeWords) },
                                onSpeak = { text -> onSpeak(text, config.ttsAccent, config.speechRate, config.pitch) },
                                onAnswersChange = { map -> persistProgress(0, 0, map) },
                                onAnswerFeedback = onAnswerFeedback,
                                onFinished = { correct, total, results -> finish(correct, total, results) }
                            )
                        }

                        PracticeType.CAMPFIRE_GAME -> Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp)
                        ) {
                            CampfireGameBody(
                                keyNonce = sessionNonce,
                                config = config,
                                words = activeWords,
                                successColor = successColor,
                                isRetryRun = runMode == PracticeRunMode.RETRY_ALL,
                                onSpeak = { text -> onSpeak(text, config.ttsAccent, config.speechRate, config.pitch) },
                                onGameFinished = { _, correct, total, results ->
                                    if (runMode == PracticeRunMode.INITIAL) {
                                        onRecordBatchResults(results)
                                        onCompleteSession(config.practiceType.title, correct, total)
                                    }
                                },
                                onRestart = {
                                    activeWords = sessionWords
                                    runMode = PracticeRunMode.RETRY_ALL
                                    sessionNonce++
                                },
                                onDone = onExit
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlashcardPracticeBody(
    keyNonce: Int,
    initialIndex: Int,
    config: PracticeConfig,
    words: List<WordEntity>,
    successColor: Color,
    onSpeak: (String) -> Unit,
    onProgressChange: (Int, Int) -> Unit,
    onAnswerFeedback: (Boolean) -> Unit = {},
    onFinished: (Int, Int, Map<Long, Boolean>) -> Unit
) {
    var currentIndex by remember(keyNonce) { mutableIntStateOf(initialIndex) }
    var isFlipped by remember(keyNonce) { mutableStateOf(false) }
    val marksByIndex = remember(keyNonce) { mutableStateMapOf<Int, Boolean>() }
    val coroutineScope = rememberCoroutineScope()
    var pendingAdvanceJob by remember(keyNonce) { mutableStateOf<Job?>(null) }

    val currentWord = words.getOrNull(currentIndex) ?: return

    fun effectiveMarkFor(idx: Int): Boolean? {
        val w = words.getOrNull(idx) ?: return null
        return marksByIndex[idx] ?: when {
            w.masteryStatus == WordMastery.KNOWN || w.isKnown -> true
            w.masteryStatus == WordMastery.UNKNOWN -> false
            else -> null
        }
    }

    val effectiveMark = effectiveMarkFor(currentIndex)
    val knownCount = words.indices.count { effectiveMarkFor(it) == true }

    fun completeAll() {
        pendingAdvanceJob?.cancel()
        val wordResults = words.mapIndexed { idx, w ->
            val mark = marksByIndex[idx] ?: (w.masteryStatus == WordMastery.KNOWN || w.isKnown)
            w.id to mark
        }.toMap()
        val totalKnown = wordResults.values.count { it }
        onFinished(totalKnown, words.size, wordResults)
    }

    fun goPrev() {
        pendingAdvanceJob?.cancel()
        if (currentIndex > 0) {
            val prev = currentIndex - 1
            currentIndex = prev
            onProgressChange(prev, knownCount)
        }
    }

    fun goNext() {
        pendingAdvanceJob?.cancel()
        if (currentIndex + 1 < words.size) {
            val next = currentIndex + 1
            currentIndex = next
            onProgressChange(next, knownCount)
        } else if (marksByIndex.containsKey(currentIndex) || effectiveMark != null) {
            completeAll()
        }
    }

    fun togglePawMark(idx: Int) {
        pendingAdvanceJob?.cancel()
        val current = effectiveMarkFor(idx)
        val nextMark = current != true
        marksByIndex[idx] = nextMark
        val updatedKnown = words.indices.count { effectiveMarkFor(it) == true }
        onProgressChange(idx, updatedKnown)
    }

    fun markAndAdvance(known: Boolean) {
        val fromIdx = currentIndex
        marksByIndex[fromIdx] = known
        onAnswerFeedback(known)
        val updatedKnown = words.indices.count { effectiveMarkFor(it) == true }
        pendingAdvanceJob?.cancel()
        pendingAdvanceJob = coroutineScope.launch {
            delay(260L)
            if (currentIndex == fromIdx) {
                if (fromIdx + 1 < words.size) {
                    val nextIdx = fromIdx + 1
                    currentIndex = nextIdx
                    onProgressChange(nextIdx, updatedKnown)
                } else {
                    completeAll()
                }
            }
        }
    }

    LaunchedEffect(currentIndex, keyNonce) {
        isFlipped = false
        if (config.autoPlayVoice) {
            onSpeak(currentWord.english)
        }
    }

    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 320f),
        label = "flashcard_flip"
    )
    val animatedProgress by animateFloatAsState(
        targetValue = (currentIndex + 1).toFloat() / words.size.coerceAtLeast(1),
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "flashcard_progress"
    )

    val latestGoPrev by rememberUpdatedState(::goPrev)
    val latestGoNext by rememberUpdatedState(::goNext)
    val errorColor = MaterialTheme.colorScheme.error

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(keyNonce, words.size) {
                detectTapGestures { offset ->
                    if (offset.x < size.width / 2f) {
                        latestGoPrev()
                    } else {
                        latestGoNext()
                    }
                }
            }
            .padding(horizontal = 16.dp)
            .testTag("flashcard_empty_tap_stage")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Crisp Progress Bar
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Thẻ ${currentIndex + 1} / ${words.size}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Đã thuộc: $knownCount",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = successColor
                    )
                }
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    strokeCap = StrokeCap.Round,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                )
            }

            // Flippable Flashcard centered with empty space around it for tap navigation
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = currentIndex,
                    transitionSpec = {
                        val forward = targetState >= initialState
                        val enterOffset: (Int) -> Int = { if (forward) it / 3 else -it / 3 }
                        val exitOffset: (Int) -> Int = { if (forward) -it / 3 else it / 3 }
                        (slideInHorizontally(spring(dampingRatio = 0.86f, stiffness = 420f), enterOffset) +
                            fadeIn(tween(200)) +
                            scaleIn(initialScale = 0.96f, animationSpec = tween(220))) togetherWith
                            (slideOutHorizontally(tween(180), exitOffset) +
                                fadeOut(tween(140)) +
                                scaleOut(targetScale = 0.96f, animationSpec = tween(160)))
                    },
                    label = "flashcard_slide",
                    modifier = Modifier.fillMaxWidth()
                ) { targetIdx ->
                    val cardWord = words.getOrNull(targetIdx) ?: currentWord
                    val cardMark = effectiveMarkFor(targetIdx)
                    val targetBorderColor = when (cardMark) {
                        true -> successColor
                        false -> errorColor
                        null -> MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                    }
                    val animatedBorderColor by animateColorAsState(
                        targetValue = targetBorderColor,
                        animationSpec = tween(220),
                        label = "flashcard_border_color"
                    )
                    val cardContainerColor by animateColorAsState(
                        targetValue = when (cardMark) {
                            true -> successColor.copy(alpha = 0.045f)
                            false -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.18f)
                            null -> MaterialTheme.colorScheme.surface
                        },
                        animationSpec = tween(220),
                        label = "flashcard_container_tint"
                    )
                    val pawColor by animateColorAsState(
                        targetValue = when (cardMark) {
                            true -> successColor
                            false -> errorColor
                            null -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = tween(200),
                        label = "flashcard_paw_color"
                    )
                    val pawBgColor = when (cardMark) {
                        true -> successColor.copy(alpha = 0.14f)
                        false -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
                        null -> MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                    val showFront = rotation <= 90f
                    val frontIsEnglish = config.testTarget == TestTarget.WORD_TO_MEANING
                    val displayEnglishSide = if (showFront) frontIsEnglish else !frontIsEnglish

                    Card(
                        onClick = { isFlipped = !isFlipped },
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(2.5.dp, animatedBorderColor),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 296.dp, max = 396.dp)
                            .graphicsLayer {
                                rotationY = rotation
                                cameraDistance = 18f * density
                            }
                            .testTag("flashcard_surface")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 296.dp, max = 396.dp)
                                .background(cardContainerColor)
                                .graphicsLayer { rotationY = if (showFront) 0f else 180f }
                                .padding(horizontal = 20.dp, vertical = 18.dp)
                        ) {
                            // Top row: Status pill + Interactive Cat Paw toggle button on EVERY card
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.TopCenter),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = when (cardMark) {
                                        true -> successColor.copy(alpha = 0.15f)
                                        false -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
                                        null -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        when (cardMark) {
                                            true -> successColor.copy(alpha = 0.55f)
                                            false -> errorColor.copy(alpha = 0.55f)
                                            null -> MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                                        }
                                    )
                                ) {
                                    Text(
                                        text = when {
                                            cardMark == true -> "Đã thuộc"
                                            cardMark == false -> "Chưa thuộc"
                                            showFront -> "Mặt trước"
                                            else -> "Đáp án"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = when (cardMark) {
                                            true -> successColor
                                            false -> errorColor
                                            null -> MaterialTheme.colorScheme.primary
                                        },
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { togglePawMark(targetIdx) },
                                    modifier = Modifier.testTag("flashcard_paw_toggle")
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = pawBgColor,
                                        border = BorderStroke(1.5.dp, pawColor.copy(alpha = if (cardMark != null) 0.85f else 0.4f)),
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (cardMark == null) CatIcons.PawOutlined else CatIcons.PawFilled,
                                                contentDescription = when (cardMark) {
                                                    true -> "Đã thuộc — chạm để chuyển sang chưa thuộc"
                                                    false -> "Chưa thuộc — chạm để chuyển sang đã thuộc"
                                                    null -> "Chạm dấu chân mèo để đánh dấu đã thuộc"
                                                },
                                                tint = pawColor,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Centered Card Content
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.Center)
                                    .padding(top = 36.dp, bottom = 26.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (displayEnglishSide) {
                                    if (config.showEnglish || !showFront) {
                                        Text(
                                            text = cardWord.english,
                                            style = MaterialTheme.typography.displaySmall,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    if (config.showIpa && cardWord.ipa.isNotBlank()) {
                                        Text(
                                            text = cardWord.ipa,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (cardWord.partOfSpeech.isNotBlank()) {
                                        Text(
                                            text = "(${cardWord.partOfSpeech})",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    FilledTonalIconButton(onClick = { onSpeak(cardWord.english) }) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                            contentDescription = "Nghe phát âm"
                                        )
                                    }
                                } else {
                                    if (config.showVietnamese || !showFront) {
                                        Text(
                                            text = cardWord.vietnamese,
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    if (!showFront && config.showEnglish) {
                                        Text(
                                            text = cardWord.english,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (config.showIpa && cardWord.ipa.isNotBlank() && !showFront) {
                                        Text(
                                            text = cardWord.ipa,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                if (!showFront && config.showExample && cardWord.example.isNotBlank()) {
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "\"${cardWord.example}\"",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center
                                            )
                                            if (cardWord.exampleTranslation.isNotBlank()) {
                                                Text(
                                                    text = "↳ ${cardWord.exampleTranslation}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Subtle bottom flip cue
                            Row(
                                modifier = Modifier.align(Alignment.BottomCenter),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Flip,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Chạm vào thẻ để lật",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Know / Don't Know Buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { markAndAdvance(false) },
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(
                        if (effectiveMark == false) 2.5.dp else 1.5.dp,
                        errorColor
                    ),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("flashcard_unknown_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = errorColor)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Chưa thuộc", fontWeight = FontWeight.SemiBold, color = errorColor)
                }
                val isDark = LocalIsDarkTheme.current
                Button(
                    onClick = { markAndAdvance(true) },
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = successColor,
                        contentColor = if (isDark) Color(0xFF042F2E) else Color.White
                    ),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("flashcard_known_button")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Đã thuộc", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun MultipleChoicePracticeBody(
    keyNonce: Int,
    initialIndex: Int,
    config: PracticeConfig,
    words: List<WordEntity>,
    pool: List<WordEntity>,
    successColor: Color,
    onSpeak: (String) -> Unit,
    onProgressChange: (Int, Int) -> Unit,
    onAnswerFeedback: (Boolean) -> Unit = {},
    onFinished: (Int, Int, Map<Long, Boolean>) -> Unit
) {
    var currentIndex by remember(keyNonce) { mutableIntStateOf(initialIndex) }
    val selectedByIndex = remember(keyNonce) { mutableStateMapOf<Int, String>() }
    val askMeaning = config.testTarget == TestTarget.WORD_TO_MEANING

    // Pre-generate stable options per question index so going back preserves the exact choices
    val optionsByIndex = remember(keyNonce, words, askMeaning) {
        val fallbackPool = if (askMeaning) {
            listOf("sự kiên nhẫn", "hành trình", "ngữ cảnh", "khả năng")
        } else {
            listOf("horizon", "resilient", "clarity", "journey")
        }
        words.mapIndexed { idx, w ->
            val correctAns = if (askMeaning) w.vietnamese else w.english
            val distractors = pool
                .filter { it.id != w.id }
                .map { if (askMeaning) it.vietnamese else it.english }
                .distinct()
                .filter { !it.equals(correctAns, ignoreCase = true) }
                .shuffled()
                .take(3)
                .toMutableList()
            for (fb in fallbackPool) {
                if (distractors.size >= 3) break
                if (!fb.equals(correctAns, ignoreCase = true) && fb !in distractors) {
                    distractors.add(fb)
                }
            }
            idx to (distractors + correctAns).shuffled()
        }.toMap()
    }

    val currentWord = words.getOrNull(currentIndex) ?: return
    val correctAnswer = if (askMeaning) currentWord.vietnamese else currentWord.english
    val options = optionsByIndex[currentIndex].orEmpty()
    val selectedOption = selectedByIndex[currentIndex]
    val answered = selectedOption != null
    val isCurrentCorrect = selectedOption == correctAnswer

    val correctCount = selectedByIndex.entries.count { (idx, chosen) ->
        val w = words.getOrNull(idx) ?: return@count false
        val expected = if (askMeaning) w.vietnamese else w.english
        chosen == expected
    }

    fun completeAll() {
        val wordResults = words.mapIndexed { idx, w ->
            val expected = if (askMeaning) w.vietnamese else w.english
            w.id to (selectedByIndex[idx] == expected)
        }.toMap()
        val totalCorrect = wordResults.values.count { it }
        onFinished(totalCorrect, words.size, wordResults)
    }

    fun goPrev() {
        if (currentIndex > 0) {
            val prev = currentIndex - 1
            currentIndex = prev
            onProgressChange(prev, correctCount)
        }
    }

    fun goNext() {
        if (currentIndex + 1 < words.size) {
            val next = currentIndex + 1
            currentIndex = next
            onProgressChange(next, correctCount)
        } else if (selectedByIndex.containsKey(currentIndex)) {
            completeAll()
        }
    }

    LaunchedEffect(currentIndex, keyNonce) {
        if (config.autoPlayVoice && askMeaning) {
            onSpeak(currentWord.english)
        }
    }

    val animatedProgress by animateFloatAsState(
        targetValue = (currentIndex + 1).toFloat() / words.size.coerceAtLeast(1),
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "mc_progress"
    )
    val passiveTapBlocker = rememberPassiveTapBlocker()
    val errorColor = MaterialTheme.colorScheme.error

    val latestGoPrev by rememberUpdatedState(::goPrev)
    val latestGoNext by rememberUpdatedState(::goNext)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(keyNonce, words.size) {
                detectTapGestures { offset ->
                    if (offset.x < size.width / 2f) {
                        latestGoPrev()
                    } else {
                        latestGoNext()
                    }
                }
            }
            .padding(horizontal = 16.dp)
            .testTag("mc_empty_tap_stage")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScrollIfNeeded(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Câu ${currentIndex + 1} / ${words.size}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Đúng: $correctCount",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = successColor
                )
            }
            LinearProgressIndicator(
                progress = { animatedProgress },
                strokeCap = StrokeCap.Round,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
            )

            AnimatedContent(
                targetState = currentIndex,
                transitionSpec = {
                    val forward = targetState >= initialState
                    val enterOffset: (Int) -> Int = { if (forward) it / 4 else -it / 4 }
                    val exitOffset: (Int) -> Int = { if (forward) -it / 4 else it / 4 }
                    (slideInHorizontally(spring(dampingRatio = 0.88f, stiffness = 420f), enterOffset) + fadeIn(tween(200))) togetherWith
                        (slideOutHorizontally(tween(160), exitOffset) + fadeOut(tween(130)))
                },
                label = "mc_question_slide",
                modifier = Modifier.fillMaxWidth()
            ) { targetIdx ->
                val qWord = words.getOrNull(targetIdx) ?: currentWord
                val qCorrect = if (askMeaning) qWord.vietnamese else qWord.english
                val qOptions = optionsByIndex[targetIdx].orEmpty()
                val qSelected = selectedByIndex[targetIdx]
                val qAnswered = qSelected != null
                val qIsCorrect = qSelected == qCorrect
                val promptBorderColor by animateColorAsState(
                    targetValue = when {
                        !qAnswered -> MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                        qIsCorrect -> successColor
                        else -> errorColor
                    },
                    animationSpec = tween(200),
                    label = "mc_prompt_border"
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Clean Prompt Card (no "Chọn nghĩa tiếng Việt đúng" filler line)
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(2.dp, promptBorderColor),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(passiveTapBlocker)
                            .testTag("mc_prompt_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (askMeaning) qWord.english else qWord.vietnamese,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (askMeaning && config.showIpa && qWord.ipa.isNotBlank()) {
                                Text(
                                    text = qWord.ipa,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (askMeaning || qAnswered) {
                                FilledTonalIconButton(onClick = { onSpeak(qWord.english) }) {
                                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Nghe từ")
                                }
                            }
                        }
                    }

                    // 4 Options — fixed 2dp border & no dynamic icons so box size never shifts
                    qOptions.forEachIndexed { idx, opt ->
                        val isCorrectOpt = opt == qCorrect
                        val isChosen = opt == qSelected
                        val borderColor by animateColorAsState(
                            targetValue = when {
                                !qAnswered -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                isCorrectOpt -> successColor
                                isChosen -> errorColor
                                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            },
                            animationSpec = tween(180),
                            label = "mc_opt_border_$idx"
                        )
                        val bgColor by animateColorAsState(
                            targetValue = when {
                                !qAnswered -> MaterialTheme.colorScheme.surface
                                isCorrectOpt -> successColor.copy(alpha = 0.14f)
                                isChosen -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.62f)
                                else -> MaterialTheme.colorScheme.surface
                            },
                            animationSpec = tween(180),
                            label = "mc_opt_bg_$idx"
                        )
                        val badgeBgColor = when {
                            qAnswered && isCorrectOpt -> successColor
                            qAnswered && isChosen -> errorColor
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        val isDark = LocalIsDarkTheme.current
                        val badgeTextColor = when {
                            qAnswered && (isCorrectOpt || isChosen) -> if (isDark) Color(0xFF09090B) else Color.White
                            else -> MaterialTheme.colorScheme.primary
                        }
                        val optionTextColor = when {
                            qAnswered && isCorrectOpt -> successColor
                            qAnswered && isChosen -> errorColor
                            else -> MaterialTheme.colorScheme.onSurface
                        }

                        Surface(
                            onClick = {
                                if (!qAnswered) {
                                    selectedByIndex[targetIdx] = opt
                                    onAnswerFeedback(opt == qCorrect)
                                    if (config.autoPlayVoice && !askMeaning) {
                                        onSpeak(qWord.english)
                                    }
                                }
                            },
                            shape = MaterialTheme.shapes.medium,
                            color = bgColor,
                            border = BorderStroke(2.dp, borderColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 58.dp)
                                .testTag("mc_option_$idx")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = badgeBgColor,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${'A' + idx}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = badgeTextColor
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = opt,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = optionTextColor,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    if (qAnswered) {
                        if (config.showExample && qWord.example.isNotBlank()) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(passiveTapBlocker)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "Ví dụ: \"${qWord.example}\"",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (qWord.exampleTranslation.isNotBlank()) {
                                        Text(
                                            text = "↳ ${qWord.exampleTranslation}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                        Button(
                            onClick = {
                                if (targetIdx + 1 < words.size) {
                                    goNext()
                                } else {
                                    completeAll()
                                }
                            },
                            shape = MaterialTheme.shapes.medium,
                            contentPadding = PaddingValues(vertical = 14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("mc_next_button")
                        ) {
                            Text(
                                if (targetIdx + 1 < words.size) "Câu tiếp theo" else "Xem kết quả",
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

private fun normalizeDictationText(raw: String): String =
    raw.trim().replace(Regex("\\s+"), " ")

@Composable
private fun DictationPracticeBody(
    keyNonce: Int,
    initialIndex: Int,
    config: PracticeConfig,
    words: List<WordEntity>,
    successColor: Color,
    onSpeak: (String, Float) -> Unit,
    onUpdateWord: (WordEntity) -> Unit,
    onProgressChange: (Int, Int) -> Unit,
    onAnswerFeedback: (Boolean) -> Unit = {},
    onFinished: (Int, Int, Map<Long, Boolean>) -> Unit
) {
    var currentIndex by remember(keyNonce) { mutableIntStateOf(initialIndex) }
    val inputsByIndex = remember(keyNonce) { mutableStateMapOf<Int, String>() }
    val checkedByIndex = remember(keyNonce) { mutableStateMapOf<Int, Boolean>() }
    val coroutineScope = rememberCoroutineScope()
    var peekVisible by remember(keyNonce) { mutableStateOf(false) }
    var peekJob by remember(keyNonce) { mutableStateOf<Job?>(null) }
    var autoAdvanceJob by remember(keyNonce) { mutableStateOf<Job?>(null) }
    var editingWord by remember(keyNonce) { mutableStateOf<WordEntity?>(null) }

    val focusRequester = remember(keyNonce) { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val currentWord = words.getOrNull(currentIndex) ?: return
    val typedInput = inputsByIndex[currentIndex].orEmpty()
    val checkedResult = checkedByIndex[currentIndex]
    val checked = checkedResult != null
    val isAnswerCorrect = checkedResult == true
    val correctCount = checkedByIndex.values.count { it }
    val expectedNormalized = remember(currentWord.english) { normalizeDictationText(currentWord.english) }

    fun hidePeek() {
        peekJob?.cancel()
        peekJob = null
        peekVisible = false
    }

    fun cancelAutoAdvance() {
        autoAdvanceJob?.cancel()
        autoAdvanceJob = null
    }

    fun keepKeyboardPinned() {
        if (editingWord != null) return
        runCatching { focusRequester.requestFocus() }
        keyboardController?.show()
    }

    fun triggerPeek() {
        peekJob?.cancel()
        peekVisible = true
        peekJob = coroutineScope.launch {
            delay(2_000L)
            peekVisible = false
            peekJob = null
        }
        keepKeyboardPinned()
    }

    fun completeAll() {
        hidePeek()
        cancelAutoAdvance()
        val wordResults = words.mapIndexed { idx, w ->
            w.id to (checkedByIndex[idx] == true)
        }.toMap()
        val totalCorrect = wordResults.values.count { it }
        onFinished(totalCorrect, words.size, wordResults)
    }

    fun goPrev() {
        if (currentIndex > 0) {
            cancelAutoAdvance()
            hidePeek()
            val prev = currentIndex - 1
            currentIndex = prev
            onProgressChange(prev, correctCount)
            keepKeyboardPinned()
        }
    }

    fun goNext() {
        cancelAutoAdvance()
        if (currentIndex + 1 < words.size) {
            hidePeek()
            val next = currentIndex + 1
            currentIndex = next
            onProgressChange(next, correctCount)
            keepKeyboardPinned()
        } else if (checkedByIndex.containsKey(currentIndex)) {
            completeAll()
        }
    }

    fun evaluateAnswer(rawInput: String) {
        if (checkedByIndex.containsKey(currentIndex)) return
        val typed = normalizeDictationText(rawInput)
        if (typed.isEmpty()) return
        val ok = typed.equals(expectedNormalized, ignoreCase = true)
        val evaluatedIndex = currentIndex
        checkedByIndex[evaluatedIndex] = ok
        onAnswerFeedback(ok)
        val newCorrectCount = checkedByIndex.values.count { it }
        onProgressChange(evaluatedIndex, newCorrectCount)
        cancelAutoAdvance()
        autoAdvanceJob = coroutineScope.launch {
            delay(if (ok) 750L else 950L)
            autoAdvanceJob = null
            if (currentIndex == evaluatedIndex && editingWord == null) {
                if (evaluatedIndex + 1 < words.size) {
                    hidePeek()
                    val next = evaluatedIndex + 1
                    currentIndex = next
                    onProgressChange(next, checkedByIndex.values.count { it })
                    keepKeyboardPinned()
                } else {
                    completeAll()
                }
            }
        }
    }

    fun handleImeNextOrDone() {
        if (!checked) {
            if (typedInput.isNotBlank()) {
                evaluateAnswer(typedInput)
            }
            keepKeyboardPinned()
        } else {
            goNext()
        }
    }

    LaunchedEffect(keyNonce, currentIndex, editingWord == null) {
        if (editingWord == null) {
            runCatching { focusRequester.requestFocus() }
            keyboardController?.show()
        }
    }

    LaunchedEffect(currentIndex, keyNonce) {
        hidePeek()
        if (config.autoPlayVoice) {
            onSpeak(currentWord.english, config.speechRate)
        }
    }

    val errorColor = MaterialTheme.colorScheme.error
    val animatedProgress by animateFloatAsState(
        targetValue = (currentIndex + 1).toFloat() / words.size.coerceAtLeast(1),
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "dictation_progress"
    )
    val passiveTapBlocker = rememberPassiveTapBlocker()

    val latestGoPrev by rememberUpdatedState(::goPrev)
    val latestGoNext by rememberUpdatedState(::goNext)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(keyNonce, words.size) {
                detectTapGestures { offset ->
                    if (offset.x < size.width / 2f) {
                        latestGoPrev()
                    } else {
                        latestGoNext()
                    }
                }
            }
            .testTag("dictation_empty_tap_stage")
    ) {
        // Fixed, stationary upper dictation area: fixed card height + zero layout shift between words or when keyboard opens
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .padding(horizontal = 16.dp)
                .padding(bottom = 56.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Từ ${currentIndex + 1} / ${words.size}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Đúng: $correctCount",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = successColor
                )
            }
            LinearProgressIndicator(
                progress = { animatedProgress },
                strokeCap = StrokeCap.Round,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
            )

            val dBorderColor by animateColorAsState(
                targetValue = when {
                    !checked -> MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                    isAnswerCorrect -> successColor
                    else -> errorColor
                },
                animationSpec = tween(160),
                label = "dictation_border"
            )
            val dTintColor by animateColorAsState(
                targetValue = when {
                    !checked -> MaterialTheme.colorScheme.surface
                    isAnswerCorrect -> successColor.copy(alpha = 0.12f)
                    else -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.36f)
                },
                animationSpec = tween(160),
                label = "dictation_tint"
            )

            // Completely stationary fixed-height card with constant border width & fixed inner slots so nothing shifts between words
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(2.dp, dBorderColor),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp)
                    .then(passiveTapBlocker)
                    .testTag("dictation_prompt_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(dTintColor)
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = currentWord.vietnamese.ifBlank { currentWord.english },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            color = when {
                                !checked -> MaterialTheme.colorScheme.onSurface
                                isAnswerCorrect -> successColor
                                else -> errorColor
                            },
                            textAlign = TextAlign.Center
                        )
                    }
                    if (config.showIpa) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(22.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = currentWord.ipa,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            val inputFeedbackColor by animateColorAsState(
                targetValue = when {
                    !checked -> MaterialTheme.colorScheme.outline
                    isAnswerCorrect -> successColor
                    else -> errorColor
                },
                animationSpec = tween(160),
                label = "dictation_input_border"
            )
            val typedLen = normalizeDictationText(typedInput).length
            val expectedLen = expectedNormalized.length

            // Single persistent OutlinedTextField at fixed coordinates so the soft keyboard never collapses or jumps
            OutlinedTextField(
                value = typedInput,
                onValueChange = { newValue ->
                    if (checked) return@OutlinedTextField
                    inputsByIndex[currentIndex] = newValue
                    val normalized = normalizeDictationText(newValue)
                    if (expectedLen > 0 && normalized.length >= expectedLen) {
                        evaluateAnswer(newValue)
                    }
                },
                label = { Text("Gõ từ tiếng Anh tương ứng") },
                singleLine = true,
                isError = checked && !isAnswerCorrect,
                trailingIcon = {
                    if (expectedLen > 0) {
                        Text(
                            text = "$typedLen/$expectedLen",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = when {
                                !checked -> MaterialTheme.colorScheme.onSurfaceVariant
                                isAnswerCorrect -> successColor
                                else -> errorColor
                            },
                            modifier = Modifier.padding(end = 12.dp)
                        )
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = if (checked) inputFeedbackColor else MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = inputFeedbackColor,
                    errorBorderColor = errorColor,
                    focusedLabelColor = if (checked) inputFeedbackColor else MaterialTheme.colorScheme.primary,
                    unfocusedLabelColor = if (checked) inputFeedbackColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    focusedTextColor = when {
                        checked && isAnswerCorrect -> successColor
                        checked && !isAnswerCorrect -> errorColor
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    unfocusedTextColor = when {
                        checked && isAnswerCorrect -> successColor
                        checked && !isAnswerCorrect -> errorColor
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                ),
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Next,
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false
                ),
                keyboardActions = KeyboardActions(
                    onNext = { handleImeNextOrDone() },
                    onDone = { handleImeNextOrDone() }
                ),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .testTag("dictation_input")
            )
        }

        // Top 2-second answer peek overlay (does not shift question layout or keyboard)
        AnimatedVisibility(
            visible = peekVisible,
            enter = fadeIn(tween(150)) + slideInVertically(tween(180)) { -it / 2 },
            exit = fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 4.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.onSurface,
                contentColor = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .then(passiveTapBlocker)
                    .testTag("dictation_peek_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Visibility,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = currentWord.english,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Edge-to-edge Keyboard-Unified Accessory Bar: Surface itself extends continuously behind IME/navBar so a gap is impossible
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .then(passiveTapBlocker)
                .testTag("dictation_keyboard_toolbar")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
            ) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(
                                if (peekVisible) MaterialTheme.colorScheme.primaryContainer
                                else Color.Transparent
                            )
                            .clickable(onClick = { triggerPeek() })
                            .testTag("dictation_peek_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Visibility,
                            contentDescription = "Xem nhanh đáp án trong 2 giây",
                            tint = if (peekVisible) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    VerticalDivider(
                        modifier = Modifier.height(22.dp),
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(onClick = {
                                onSpeak(currentWord.english, config.speechRate)
                                keepKeyboardPinned()
                            })
                            .testTag("dictation_toolbar_speak_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Nghe phát âm từ",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    VerticalDivider(
                        modifier = Modifier.height(22.dp),
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(onClick = {
                                cancelAutoAdvance()
                                hidePeek()
                                focusManager.clearFocus(force = true)
                                editingWord = currentWord
                            })
                            .testTag("dictation_edit_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Chỉnh sửa từ ngay tại chỗ",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }
    }

    editingWord?.let { target ->
        var eng by remember(target.id) { mutableStateOf(target.english) }
        var vi by remember(target.id) { mutableStateOf(target.vietnamese) }
        var ipa by remember(target.id) { mutableStateOf(target.ipa) }
        var pos by remember(target.id) { mutableStateOf(target.partOfSpeech) }
        var ex by remember(target.id) { mutableStateOf(target.example) }
        var exVi by remember(target.id) { mutableStateOf(target.exampleTranslation) }

        AlertDialog(
            onDismissRequest = { editingWord = null },
            title = { Text("Chỉnh sửa từ vựng", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = eng,
                        onValueChange = { eng = it },
                        label = { Text("Tiếng Anh") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dictation_edit_english_input")
                    )
                    OutlinedTextField(
                        value = vi,
                        onValueChange = { vi = it },
                        label = { Text("Nghĩa tiếng Việt") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dictation_edit_vietnamese_input")
                    )
                    OutlinedTextField(
                        value = ipa,
                        onValueChange = { ipa = it },
                        label = { Text("IPA") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = pos,
                        onValueChange = { pos = it },
                        label = { Text("Từ loại") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = ex,
                        onValueChange = { ex = it },
                        label = { Text("Câu ví dụ") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = exVi,
                        onValueChange = { exVi = it },
                        label = { Text("Dịch ví dụ") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmedEng = eng.trim()
                        val trimmedVi = vi.trim()
                        if (trimmedEng.isNotBlank() && trimmedVi.isNotBlank()) {
                            val updated = target.copy(
                                english = trimmedEng,
                                vietnamese = trimmedVi,
                                ipa = ipa.trim(),
                                partOfSpeech = pos.trim(),
                                example = ex.trim(),
                                exampleTranslation = exVi.trim()
                            )
                            onUpdateWord(updated)
                            if (!trimmedEng.equals(target.english.trim(), ignoreCase = true)) {
                                checkedByIndex.remove(currentIndex)
                                inputsByIndex[currentIndex] = ""
                            }
                            editingWord = null
                        }
                    },
                    enabled = eng.isNotBlank() && vi.isNotBlank(),
                    modifier = Modifier.testTag("dictation_edit_save_button")
                ) {
                    Text("Lưu")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { editingWord = null },
                    modifier = Modifier.testTag("dictation_edit_cancel_button")
                ) {
                    Text("Hủy")
                }
            },
            modifier = Modifier.testTag("dictation_edit_dialog")
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReadingClozePracticeBody(
    keyNonce: Int,
    initialClozeAnswers: Map<Int, String>,
    config: PracticeConfig,
    clozeState: ClozeUiState,
    successColor: Color,
    onGenerateCloze: () -> Unit,
    onSpeak: (String) -> Unit,
    onAnswersChange: (Map<Int, String>) -> Unit,
    onAnswerFeedback: (Boolean) -> Unit = {},
    onFinished: (Int, Int, Map<Long, Boolean>) -> Unit
) {
    LaunchedEffect(keyNonce) {
        onGenerateCloze()
    }

    when (clozeState) {
        is ClozeUiState.Idle, is ClozeUiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator()
                    Text(
                        text = "Gemini đang viết đoạn văn đúng ngữ pháp...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        is ClozeUiState.Error -> {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = clozeState.message,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Button(onClick = onGenerateCloze) {
                        Text("Thử lại")
                    }
                }
            }
        }

        is ClozeUiState.Ready -> {
            val passage = clozeState.passage
            var hasAppliedInitialDraft by remember(keyNonce) { mutableStateOf(false) }
            val answers = remember(passage, keyNonce) {
                mutableStateMapOf<Int, String>().apply {
                    if (!hasAppliedInitialDraft && initialClozeAnswers.isNotEmpty()) {
                        putAll(initialClozeAnswers)
                        hasAppliedInitialDraft = true
                    }
                }
            }
            var activeBlankIndex by remember(passage, keyNonce) {
                mutableIntStateOf(passage.blanks.firstOrNull()?.index ?: 1)
            }
            var checked by remember(passage, keyNonce) { mutableStateOf(false) }
            var isPassageFlipped by remember(passage, keyNonce) { mutableStateOf(false) }

            val passageRotation by animateFloatAsState(
                targetValue = if (isPassageFlipped) 180f else 0f,
                animationSpec = spring(dampingRatio = 0.80f, stiffness = 310f),
                label = "cloze_passage_flip"
            )
            val showPassageFront = passageRotation <= 90f

            val primaryColor = MaterialTheme.colorScheme.primary
            val errorColor = MaterialTheme.colorScheme.error
            val correctTotal = passage.blanks.count { blank ->
                answers[blank.index].orEmpty().trim().equals(blank.answerEnglish, ignoreCase = true)
            }
            val allRight = checked && passage.blanks.isNotEmpty() && correctTotal == passage.blanks.size
            val passageBorderColor by animateColorAsState(
                targetValue = when {
                    !checked && isPassageFlipped -> primaryColor.copy(alpha = 0.72f)
                    !checked -> MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                    allRight -> successColor
                    else -> errorColor
                },
                animationSpec = tween(200),
                label = "cloze_passage_border"
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScrollIfNeeded(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (!passage.notice.isNullOrBlank()) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = passage.notice,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                // 3D Flippable Passage Card (Front: English Cloze, Back: Full Vietnamese Translation)
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = if (showPassageFront) {
                            MaterialTheme.colorScheme.surface
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        }
                    ),
                    border = BorderStroke(if (checked || !showPassageFront) 2.dp else 1.5.dp, passageBorderColor),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            rotationY = passageRotation
                            cameraDistance = 18f * density
                        }
                        .testTag("cloze_passage_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { rotationY = if (showPassageFront) 0f else 180f }
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (showPassageFront) passage.title else "Bản dịch đoạn văn",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (showPassageFront) MaterialTheme.colorScheme.onSurface else primaryColor
                                )
                                if (passage.isAiGenerated && showPassageFront) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "Tạo bởi Gemini AI",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (showPassageFront) {
                                    IconButton(
                                        onClick = {
                                            hasAppliedInitialDraft = true
                                            onAnswersChange(emptyMap())
                                            onGenerateCloze()
                                        },
                                        modifier = Modifier.testTag("cloze_regenerate_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = "Tạo đoạn văn mới bằng Gemini",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val spokenText = buildString {
                                                passage.segments.forEachIndexed { idx, seg ->
                                                    append(seg)
                                                    passage.blanks.getOrNull(idx)?.let { b ->
                                                        append(if (checked) b.answerEnglish else " blank ")
                                                    }
                                                }
                                            }
                                            onSpeak(spokenText)
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                            contentDescription = "Nghe đoạn văn",
                                            tint = primaryColor
                                        )
                                    }
                                }
                                FilledTonalButton(
                                    onClick = { isPassageFlipped = !isPassageFlipped },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag(if (showPassageFront) "cloze_flip_button" else "cloze_flip_back_button")
                                ) {
                                    Icon(
                                        imageVector = if (showPassageFront) Icons.Rounded.Translate else Icons.Rounded.Flip,
                                        contentDescription = if (showPassageFront) "Lật xem dịch nghĩa đoạn văn" else "Lật lại đoạn văn tiếng Anh",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (showPassageFront) "Lật dịch nghĩa" else "Đoạn gốc",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        if (showPassageFront) {
                            val annotated = buildAnnotatedString {
                                passage.segments.forEachIndexed { idx, seg ->
                                    append(seg)
                                    val blank = passage.blanks.getOrNull(idx)
                                    if (blank != null) {
                                        val userVal = answers[blank.index].orEmpty()
                                        val displayToken = if (userVal.isNotBlank()) {
                                            " (${blank.index}) $userVal "
                                        } else {
                                            " (${blank.index}) ______ "
                                        }
                                        val spanColor = when {
                                            !checked && activeBlankIndex == blank.index -> primaryColor
                                            !checked -> primaryColor.copy(alpha = 0.85f)
                                            userVal.trim().equals(blank.answerEnglish, ignoreCase = true) -> successColor
                                            else -> errorColor
                                        }
                                        withStyle(
                                            SpanStyle(
                                                color = spanColor,
                                                fontWeight = FontWeight.Bold
                                            )
                                        ) {
                                            append(displayToken)
                                        }
                                    }
                                }
                            }
                            Text(
                                text = annotated,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        } else {
                            // Full, natural Vietnamese translation of the entire passage
                            if (passage.vietnameseTranslation.isNotBlank()) {
                                Text(
                                    text = passage.vietnameseTranslation,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.testTag("cloze_vietnamese_translation_text")
                                )
                            } else if (passage.vietnameseSegments.size == passage.blanks.size + 1) {
                                val vnAnnotated = buildAnnotatedString {
                                    passage.vietnameseSegments.forEachIndexed { idx, seg ->
                                        append(seg)
                                        val blank = passage.blanks.getOrNull(idx)
                                        if (blank != null) {
                                            val userVal = answers[blank.index].orEmpty()
                                            val isRight = userVal.trim().equals(blank.answerEnglish, ignoreCase = true)
                                            val tokenColor = when {
                                                !checked -> primaryColor
                                                isRight -> successColor
                                                else -> errorColor
                                            }
                                            withStyle(
                                                SpanStyle(
                                                    color = tokenColor,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            ) {
                                                append(" ${blank.hintVietnamese} ")
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = vnAnnotated,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.testTag("cloze_vietnamese_translation_text")
                                )
                            } else if (passage.vietnameseSummary.isNotBlank()) {
                                Text(
                                    text = passage.vietnameseSummary,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.testTag("cloze_vietnamese_translation_text")
                                )
                            }

                            if (passage.blanks.isNotEmpty()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Nghĩa các chỗ trống:",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    passage.blanks.forEach { blank ->
                                        val userVal = answers[blank.index].orEmpty()
                                        val isRight = userVal.trim().equals(blank.answerEnglish, ignoreCase = true)
                                        val badgeColor = when {
                                            !checked -> primaryColor
                                            isRight -> successColor
                                            else -> errorColor
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "(${blank.index})",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = badgeColor
                                            )
                                            Text(
                                                text = if (checked) {
                                                    "${blank.hintVietnamese} — ${blank.answerEnglish}"
                                                } else {
                                                    blank.hintVietnamese
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (checked) badgeColor else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Word Bank Chips for Quick Tap Fill
                if (!checked && passage.wordBank.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Kho từ gợi ý (chạm để điền vào ô số $activeBlankIndex):",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            passage.wordBank.forEach { bankWord ->
                                val alreadyUsed = answers.values.any { it.equals(bankWord, ignoreCase = true) }
                                FilterChip(
                                    selected = alreadyUsed,
                                    onClick = {
                                        answers[activeBlankIndex] = bankWord
                                        onAnswersChange(answers.toMap())
                                        val nextEmpty = passage.blanks.firstOrNull {
                                            answers[it.index].isNullOrBlank()
                                        }
                                        if (nextEmpty != null) {
                                            activeBlankIndex = nextEmpty.index
                                        }
                                    },
                                    label = { Text(bankWord) }
                                )
                            }
                        }
                    }
                }

                // Numbered Blank Inputs with crisp 2dp green/red borders
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    passage.blanks.forEach { blank ->
                        val currentAns = answers[blank.index].orEmpty()
                        val isRight = currentAns.trim().equals(blank.answerEnglish, ignoreCase = true)
                        val blankBorderColor = when {
                            checked && isRight -> successColor
                            checked -> errorColor
                            activeBlankIndex == blank.index -> primaryColor
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = when {
                                checked && isRight -> successColor.copy(alpha = 0.08f)
                                checked -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.28f)
                                activeBlankIndex == blank.index -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                                else -> MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(if (checked) 2.dp else 1.dp, blankBorderColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { if (!checked) activeBlankIndex = blank.index }
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedTextField(
                                    value = currentAns,
                                    onValueChange = {
                                        if (!checked) {
                                            activeBlankIndex = blank.index
                                            answers[blank.index] = it
                                            onAnswersChange(answers.toMap())
                                        }
                                    },
                                    label = {
                                        Text(
                                            if (config.showVietnamese) {
                                                "Chỗ trống (${blank.index}) • ${blank.hintVietnamese}"
                                            } else {
                                                "Chỗ trống (${blank.index})"
                                            }
                                        )
                                    },
                                    singleLine = true,
                                    readOnly = checked,
                                    isError = checked && !isRight,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = if (checked) blankBorderColor else primaryColor,
                                        unfocusedBorderColor = if (checked) blankBorderColor else MaterialTheme.colorScheme.outline,
                                        errorBorderColor = errorColor
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (checked) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = if (isRight) {
                                                "Đúng: ${blank.answerEnglish} ${if (config.showIpa) blank.ipa else ""}"
                                            } else {
                                                "Đáp án đúng: ${blank.answerEnglish} ${if (config.showIpa) blank.ipa else ""}"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isRight) successColor else errorColor
                                        )
                                        IconButton(onClick = { onSpeak(blank.answerEnglish) }) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                                contentDescription = "Nghe ${blank.answerEnglish}",
                                                tint = primaryColor
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (!checked) {
                    Button(
                        onClick = {
                            checked = true
                            onAnswerFeedback(correctTotal * 2 >= passage.blanks.size.coerceAtLeast(1))
                        },
                        enabled = passage.blanks.isNotEmpty(),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cloze_check_button")
                    ) {
                        Text("Kiểm tra đáp án")
                    }
                } else {
                    Button(
                        onClick = {
                            val wordResults = passage.blanks.associate { blank ->
                                val ok = answers[blank.index].orEmpty().trim()
                                    .equals(blank.answerEnglish, ignoreCase = true)
                                blank.wordId to ok
                            }
                            onFinished(correctTotal, passage.blanks.size, wordResults)
                        },
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cloze_finish_button")
                    ) {
                        Text("Hoàn thành ($correctTotal/${passage.blanks.size})")
                    }
                }
                // Extra bottom scroll space so lower blanks remain reachable without shifting the layout on keyboard open
                Spacer(modifier = Modifier.height(240.dp))
            }
        }
    }
}

@Composable
private fun PracticeSummaryView(
    exerciseTitle: String,
    correctCount: Int,
    totalCount: Int,
    wrongCount: Int,
    recoveredCount: Int,
    lastRunMode: PracticeRunMode,
    successColor: Color,
    onRetryWrong: () -> Unit,
    onRestartAll: () -> Unit,
    onDone: () -> Unit
) {
    val accuracy = if (totalCount > 0) ((correctCount * 100f) / totalCount).toInt() else 0
    val errorColor = MaterialTheme.colorScheme.error
    val summaryBorderColor = when {
        wrongCount == 0 -> successColor.copy(alpha = 0.8f)
        accuracy >= 60 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
        else -> errorColor.copy(alpha = 0.65f)
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(2.dp, summaryBorderColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(
                            if (wrongCount == 0) successColor.copy(alpha = 0.16f)
                            else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = if (wrongCount == 0) successColor else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (wrongCount == 0) "Xuất sắc!" else "Hoàn thành bài tập!",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = exerciseTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Crisp Green/Red breakdown pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = successColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.5.dp, successColor.copy(alpha = 0.6f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "$correctCount",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = successColor
                            )
                            Text(
                                text = "Câu đúng",
                                style = MaterialTheme.typography.labelSmall,
                                color = successColor
                            )
                        }
                    }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (wrongCount > 0) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                        else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.5.dp,
                            if (wrongCount > 0) errorColor.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "$wrongCount",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (wrongCount > 0) errorColor else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Câu sai",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (wrongCount > 0) errorColor else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "$accuracy%",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Chính xác",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Text(
                    text = when (lastRunMode) {
                        PracticeRunMode.INITIAL ->
                            "Đã tự động cập nhật $correctCount từ thuộc và $wrongCount từ chưa thuộc."
                        PracticeRunMode.RETRY_WRONG ->
                            if (recoveredCount > 0) {
                                "Đã cập nhật thêm $recoveredCount từ sang trạng thái Đã thuộc."
                            } else {
                                "Chưa có từ mới nào chuyển sang Đã thuộc trong lượt ôn này."
                            }
                        PracticeRunMode.RETRY_ALL ->
                            "Chế độ làm lại toàn bộ — không ghi đè trạng thái thuộc/chưa thuộc."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (wrongCount > 0) {
                        Button(
                            onClick = onRetryWrong,
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = errorColor,
                                contentColor = MaterialTheme.colorScheme.onError
                            ),
                            contentPadding = PaddingValues(vertical = 14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("practice_summary_retry_wrong_button")
                        ) {
                            Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Làm lại $wrongCount câu sai",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRestartAll,
                            shape = MaterialTheme.shapes.medium,
                            contentPadding = PaddingValues(vertical = 13.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("practice_summary_retry_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Làm lại tất cả")
                        }
                        Button(
                            onClick = onDone,
                            shape = MaterialTheme.shapes.medium,
                            contentPadding = PaddingValues(vertical = 13.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("practice_summary_done_button")
                        ) {
                            Text("Hoàn tất", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}
