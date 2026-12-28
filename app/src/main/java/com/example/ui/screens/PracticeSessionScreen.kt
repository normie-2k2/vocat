package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SlowMotionVideo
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.data.local.PracticeConfig
import com.example.data.local.PracticeType
import com.example.data.local.TestTarget
import com.example.data.local.TtsAccent
import com.example.data.local.WordEntity
import com.example.ui.ClozeUiState
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.SuccessGreenDark
import com.example.ui.theme.SuccessGreenLight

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
    onRecordWordResult: (Long, Boolean, Boolean) -> Unit,
    onCompleteSession: (String, Int, Int) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val successColor = if (isDark) SuccessGreenDark else SuccessGreenLight

    var isFinished by remember { mutableStateOf(false) }
    var finalCorrect by remember { mutableIntStateOf(0) }
    var finalTotal by remember { mutableIntStateOf(sessionWords.size) }
    var sessionNonce by remember { mutableIntStateOf(0) }

    var trackedIndex by remember { mutableIntStateOf(initialIndex.coerceIn(0, (sessionWords.size - 1).coerceAtLeast(0))) }
    var trackedCorrect by remember { mutableIntStateOf(initialCorrectCount.coerceAtLeast(0)) }
    var trackedClozeAnswers by remember { mutableStateOf(initialClozeAnswers) }

    val supportsDraft = config.practiceType != PracticeType.CAMPFIRE_GAME

    fun persistProgress(index: Int, correct: Int, clozeMap: Map<Int, String> = trackedClozeAnswers) {
        trackedIndex = index
        trackedCorrect = correct
        trackedClozeAnswers = clozeMap
        if (supportsDraft && !isFinished && sessionWords.isNotEmpty()) {
            onSaveProgress(index, correct, clozeMap)
        }
    }

    fun exitWithSave() {
        if (supportsDraft && !isFinished && sessionWords.isNotEmpty()) {
            onSaveProgress(trackedIndex, trackedCorrect, trackedClozeAnswers)
        }
        onExit()
    }

    BackHandler { exitWithSave() }

    // Ensure a resumable draft exists even if the app is closed mid-session
    LaunchedEffect(sessionNonce) {
        if (supportsDraft && !isFinished && sessionWords.isNotEmpty()) {
            onSaveProgress(trackedIndex, trackedCorrect, trackedClozeAnswers)
        }
    }

    fun finish(correct: Int, total: Int) {
        finalCorrect = correct
        finalTotal = total
        isFinished = true
        onCompleteSession(config.practiceType.title, correct, total)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "${sessionWords.size} từ • ${config.ttsAccent.displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (isFinished) {
                PracticeSummaryView(
                    exerciseTitle = config.practiceType.title,
                    correctCount = finalCorrect,
                    totalCount = finalTotal,
                    successColor = successColor,
                    onRestart = {
                        isFinished = false
                        trackedIndex = 0
                        trackedCorrect = 0
                        trackedClozeAnswers = emptyMap()
                        sessionNonce++
                        if (config.practiceType == PracticeType.READING_CLOZE) {
                            onGenerateCloze(sessionWords)
                        }
                    },
                    onDone = onExit
                )
            } else {
                val startIdx = if (sessionNonce == 0) initialIndex.coerceIn(0, (sessionWords.size - 1).coerceAtLeast(0)) else 0
                val startCorrect = if (sessionNonce == 0) initialCorrectCount.coerceAtLeast(0) else 0
                val startCloze = if (sessionNonce == 0) initialClozeAnswers else emptyMap()

                when (config.practiceType) {
                    PracticeType.FLASHCARD -> FlashcardPracticeBody(
                        keyNonce = sessionNonce,
                        initialIndex = startIdx,
                        initialKnownCount = startCorrect,
                        config = config,
                        words = sessionWords,
                        successColor = successColor,
                        onSpeak = { text -> onSpeak(text, config.ttsAccent, config.speechRate, config.pitch) },
                        onMarkWord = { id, known -> onRecordWordResult(id, known, true) },
                        onProgressChange = { idx, known -> persistProgress(idx, known) },
                        onFinished = { correct, total -> finish(correct, total) }
                    )

                    PracticeType.MULTIPLE_CHOICE -> MultipleChoicePracticeBody(
                        keyNonce = sessionNonce,
                        initialIndex = startIdx,
                        initialCorrectCount = startCorrect,
                        config = config,
                        words = sessionWords,
                        pool = allWordsPool,
                        successColor = successColor,
                        onSpeak = { text -> onSpeak(text, config.ttsAccent, config.speechRate, config.pitch) },
                        onRecordResult = { id, ok -> onRecordWordResult(id, ok, config.autoMarkKnown) },
                        onProgressChange = { idx, corr -> persistProgress(idx, corr) },
                        onFinished = { correct, total -> finish(correct, total) }
                    )

                    PracticeType.DICTATION -> DictationPracticeBody(
                        keyNonce = sessionNonce,
                        initialIndex = startIdx,
                        initialCorrectCount = startCorrect,
                        config = config,
                        words = sessionWords,
                        successColor = successColor,
                        onSpeak = { text, rate -> onSpeak(text, config.ttsAccent, rate, config.pitch) },
                        onRecordResult = { id, ok -> onRecordWordResult(id, ok, config.autoMarkKnown) },
                        onProgressChange = { idx, corr -> persistProgress(idx, corr) },
                        onFinished = { correct, total -> finish(correct, total) }
                    )

                    PracticeType.READING_CLOZE -> ReadingClozePracticeBody(
                        keyNonce = sessionNonce,
                        initialClozeAnswers = startCloze,
                        config = config,
                        words = sessionWords,
                        clozeState = clozeState,
                        successColor = successColor,
                        onGenerateCloze = { onGenerateCloze(sessionWords) },
                        onSpeak = { text -> onSpeak(text, config.ttsAccent, config.speechRate, config.pitch) },
                        onRecordResult = { id, ok -> onRecordWordResult(id, ok, config.autoMarkKnown) },
                        onAnswersChange = { map -> persistProgress(0, 0, map) },
                        onFinished = { correct, total -> finish(correct, total) }
                    )

                    PracticeType.CAMPFIRE_GAME -> CampfireGameBody(
                        keyNonce = sessionNonce,
                        config = config,
                        words = sessionWords,
                        successColor = successColor,
                        onSpeak = { text -> onSpeak(text, config.ttsAccent, config.speechRate, config.pitch) },
                        onRecordResult = { id, ok -> onRecordWordResult(id, ok, config.autoMarkKnown) },
                        onWinCompleted = { correct, total ->
                            onCompleteSession(config.practiceType.title, correct, total)
                        },
                        onRestart = { sessionNonce++ },
                        onDone = onExit
                    )
                }
            }
        }
    }
}

@Composable
private fun FlashcardPracticeBody(
    keyNonce: Int,
    initialIndex: Int,
    initialKnownCount: Int,
    config: PracticeConfig,
    words: List<WordEntity>,
    successColor: androidx.compose.ui.graphics.Color,
    onSpeak: (String) -> Unit,
    onMarkWord: (Long, Boolean) -> Unit,
    onProgressChange: (Int, Int) -> Unit,
    onFinished: (Int, Int) -> Unit
) {
    var currentIndex by remember(keyNonce) { mutableIntStateOf(initialIndex) }
    var isFlipped by remember(keyNonce) { mutableStateOf(false) }
    var knownCount by remember(keyNonce) { mutableIntStateOf(initialKnownCount) }

    val currentWord = words.getOrNull(currentIndex) ?: return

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

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Progress Bar
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Thẻ ${currentIndex + 1} / ${words.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Đã biết: $knownCount",
                    style = MaterialTheme.typography.labelMedium,
                    color = successColor
                )
            }
            LinearProgressIndicator(
                progress = { animatedProgress },
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
            )
        }

        // Flippable Flashcard with smooth spring physics & subtle depth
        AnimatedContent(
            targetState = currentIndex,
            transitionSpec = {
                (slideInHorizontally(tween(220)) { it / 4 } + fadeIn(tween(180))) togetherWith
                    (slideOutHorizontally(tween(180)) { -it / 4 } + fadeOut(tween(130)))
            },
            label = "flashcard_slide",
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) { _ ->
            Card(
                onClick = { isFlipped = !isFlipped },
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        rotationY = rotation
                        cameraDistance = 16f * density
                    }
                    .testTag("flashcard_surface")
            ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                val showFront = rotation <= 90f
                val frontIsEnglish = config.testTarget == TestTarget.WORD_TO_MEANING
                val displayEnglishSide = if (showFront) frontIsEnglish else !frontIsEnglish

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { rotationY = if (showFront) 0f else 180f },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    ) {
                        Text(
                            text = if (showFront) "Mặt trước • Chạm để lật" else "Đáp án",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (displayEnglishSide) {
                        if (config.showEnglish || !showFront) {
                            Text(
                                text = currentWord.english,
                                style = MaterialTheme.typography.displaySmall,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (config.showIpa && currentWord.ipa.isNotBlank()) {
                            Text(
                                text = currentWord.ipa,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (currentWord.partOfSpeech.isNotBlank()) {
                            Text(
                                text = "(${currentWord.partOfSpeech})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalIconButton(onClick = { onSpeak(currentWord.english) }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Nghe phát âm"
                            )
                        }
                    } else {
                        if (config.showVietnamese || !showFront) {
                            Text(
                                text = currentWord.vietnamese,
                                style = MaterialTheme.typography.headlineMedium,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (!showFront && config.showEnglish) {
                            Text(
                                text = currentWord.english,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (config.showIpa && currentWord.ipa.isNotBlank() && !showFront) {
                            Text(
                                text = currentWord.ipa,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (!showFront && config.showExample && currentWord.example.isNotBlank()) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "\"${currentWord.example}\"",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                if (currentWord.exampleTranslation.isNotBlank()) {
                                    Text(
                                        text = "↳ ${currentWord.exampleTranslation}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Flip,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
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
                onClick = {
                    onMarkWord(currentWord.id, false)
                    if (currentIndex + 1 < words.size) {
                        val nextIdx = currentIndex + 1
                        currentIndex = nextIdx
                        onProgressChange(nextIdx, knownCount)
                    } else {
                        onFinished(knownCount, words.size)
                    }
                },
                shape = MaterialTheme.shapes.medium,
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("flashcard_unknown_button")
            ) {
                Icon(Icons.Rounded.Close, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Chưa biết", color = MaterialTheme.colorScheme.error)
            }
            Button(
                onClick = {
                    val nextKnown = knownCount + 1
                    knownCount = nextKnown
                    onMarkWord(currentWord.id, true)
                    if (currentIndex + 1 < words.size) {
                        val nextIdx = currentIndex + 1
                        currentIndex = nextIdx
                        onProgressChange(nextIdx, nextKnown)
                    } else {
                        onFinished(nextKnown, words.size)
                    }
                },
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(containerColor = successColor),
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("flashcard_known_button")
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Đã biết")
            }
        }
    }
}

@Composable
private fun MultipleChoicePracticeBody(
    keyNonce: Int,
    initialIndex: Int,
    initialCorrectCount: Int,
    config: PracticeConfig,
    words: List<WordEntity>,
    pool: List<WordEntity>,
    successColor: androidx.compose.ui.graphics.Color,
    onSpeak: (String) -> Unit,
    onRecordResult: (Long, Boolean) -> Unit,
    onProgressChange: (Int, Int) -> Unit,
    onFinished: (Int, Int) -> Unit
) {
    var currentIndex by remember(keyNonce) { mutableIntStateOf(initialIndex) }
    var correctCount by remember(keyNonce) { mutableIntStateOf(initialCorrectCount) }
    var selectedOption by remember(keyNonce, currentIndex) { mutableStateOf<String?>(null) }

    val currentWord = words.getOrNull(currentIndex) ?: return
    val askMeaning = config.testTarget == TestTarget.WORD_TO_MEANING
    val correctAnswer = if (askMeaning) currentWord.vietnamese else currentWord.english

    val options = remember(currentWord.id, keyNonce, askMeaning) {
        val distractors = pool
            .filter { it.id != currentWord.id }
            .map { if (askMeaning) it.vietnamese else it.english }
            .distinct()
            .filter { !it.equals(correctAnswer, ignoreCase = true) }
            .shuffled()
            .take(3)
            .toMutableList()
        val fallbackPool = if (askMeaning) {
            listOf("sự kiên nhẫn", "hành trình", "ngữ cảnh", "khả năng")
        } else {
            listOf("horizon", "resilient", "clarity", "journey")
        }
        for (fb in fallbackPool) {
            if (distractors.size >= 3) break
            if (!fb.equals(correctAnswer, ignoreCase = true) && fb !in distractors) {
                distractors.add(fb)
            }
        }
        (distractors + correctAnswer).shuffled()
    }

    LaunchedEffect(currentIndex, keyNonce) {
        if (config.autoPlayVoice && askMeaning) {
            onSpeak(currentWord.english)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Câu ${currentIndex + 1} / ${words.size}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Đúng: $correctCount",
                style = MaterialTheme.typography.labelMedium,
                color = successColor
            )
        }
        LinearProgressIndicator(
            progress = { (currentIndex + 1).toFloat() / words.size.coerceAtLeast(1) },
            strokeCap = StrokeCap.Round,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
        )

        // Prompt Card
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (askMeaning) "Chọn nghĩa tiếng Việt đúng" else "Chọn từ tiếng Anh đúng",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (askMeaning) currentWord.english else currentWord.vietnamese,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                if (askMeaning && config.showIpa && currentWord.ipa.isNotBlank()) {
                    Text(
                        text = currentWord.ipa,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (askMeaning || selectedOption != null) {
                    FilledTonalIconButton(onClick = { onSpeak(currentWord.english) }) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Nghe từ")
                    }
                }
            }
        }

        // 4 Options
        options.forEachIndexed { idx, opt ->
            val answered = selectedOption != null
            val isCorrectOpt = opt == correctAnswer
            val isChosen = opt == selectedOption
            val borderColor = when {
                !answered -> MaterialTheme.colorScheme.outlineVariant
                isCorrectOpt -> successColor
                isChosen -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            }
            val bgColor = when {
                !answered -> MaterialTheme.colorScheme.surface
                isCorrectOpt -> successColor.copy(alpha = 0.14f)
                isChosen -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
                else -> MaterialTheme.colorScheme.surface
            }

            Surface(
                onClick = {
                    if (!answered) {
                        selectedOption = opt
                        val ok = opt == correctAnswer
                        if (ok) correctCount++
                        onRecordResult(currentWord.id, ok)
                        if (config.autoPlayVoice && !askMeaning) {
                            onSpeak(currentWord.english)
                        }
                    }
                },
                shape = MaterialTheme.shapes.medium,
                color = bgColor,
                border = BorderStroke(if (answered && (isCorrectOpt || isChosen)) 2.dp else 1.dp, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mc_option_$idx")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${'A' + idx}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = opt,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f)
                    )
                    if (answered && isCorrectOpt) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Đúng", tint = successColor)
                    } else if (answered && isChosen) {
                        Icon(Icons.Rounded.Close, contentDescription = "Sai", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        if (selectedOption != null) {
            if (config.showExample && currentWord.example.isNotBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "Ví dụ: \"${currentWord.example}\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (currentWord.exampleTranslation.isNotBlank()) {
                            Text(
                                text = "↳ ${currentWord.exampleTranslation}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
            Button(
                onClick = {
                    if (currentIndex + 1 < words.size) {
                        val nextIdx = currentIndex + 1
                        currentIndex = nextIdx
                        onProgressChange(nextIdx, correctCount)
                    } else {
                        onFinished(correctCount, words.size)
                    }
                },
                shape = MaterialTheme.shapes.small,
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mc_next_button")
            ) {
                Text(if (currentIndex + 1 < words.size) "Câu tiếp theo" else "Xem kết quả")
                Spacer(modifier = Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun DictationPracticeBody(
    keyNonce: Int,
    initialIndex: Int,
    initialCorrectCount: Int,
    config: PracticeConfig,
    words: List<WordEntity>,
    successColor: androidx.compose.ui.graphics.Color,
    onSpeak: (String, Float) -> Unit,
    onRecordResult: (Long, Boolean) -> Unit,
    onProgressChange: (Int, Int) -> Unit,
    onFinished: (Int, Int) -> Unit
) {
    var currentIndex by remember(keyNonce) { mutableIntStateOf(initialIndex) }
    var correctCount by remember(keyNonce) { mutableIntStateOf(initialCorrectCount) }
    var typedInput by remember(keyNonce, currentIndex) { mutableStateOf("") }
    var checked by remember(keyNonce, currentIndex) { mutableStateOf(false) }
    var isAnswerCorrect by remember(keyNonce, currentIndex) { mutableStateOf(false) }
    var showHint by remember(keyNonce, currentIndex) { mutableStateOf(false) }

    val currentWord = words.getOrNull(currentIndex) ?: return

    LaunchedEffect(currentIndex, keyNonce) {
        if (config.autoPlayVoice) {
            onSpeak(currentWord.english, config.speechRate)
        }
    }

    fun submitCheck() {
        if (checked || typedInput.isBlank()) return
        val ok = typedInput.trim().equals(currentWord.english.trim(), ignoreCase = true)
        isAnswerCorrect = ok
        checked = true
        if (ok) correctCount++
        onRecordResult(currentWord.id, ok)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Từ ${currentIndex + 1} / ${words.size}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Chính xác: $correctCount",
                style = MaterialTheme.typography.labelMedium,
                color = successColor
            )
        }
        LinearProgressIndicator(
            progress = { (currentIndex + 1).toFloat() / words.size.coerceAtLeast(1) },
            strokeCap = StrokeCap.Round,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
        )

        // Audio Prompt Card
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Nghe phát âm và chép lại từ tiếng Anh",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { onSpeak(currentWord.english, config.speechRate) },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                        modifier = Modifier.testTag("dictation_play_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Nghe phát âm")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Nghe từ")
                    }
                    FilledTonalButton(
                        onClick = { onSpeak(currentWord.english, (config.speechRate * 0.65f).coerceAtLeast(0.45f)) },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Icon(Icons.Rounded.SlowMotionVideo, contentDescription = "Nghe chậm")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Chậm")
                    }
                }

                if (config.showVietnamese) {
                    Text(
                        text = "Nghĩa: ${currentWord.vietnamese}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                }
                if (config.showIpa && currentWord.ipa.isNotBlank()) {
                    Text(
                        text = currentWord.ipa,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (showHint && !checked) {
                    val masked = currentWord.english.trim().mapIndexed { i, c ->
                        if (i == 0 || c == ' ') c else '_'
                    }.joinToString(" ")
                    Text(
                        text = "Gợi ý: $masked (${currentWord.english.trim().length} ký tự)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        OutlinedTextField(
            value = typedInput,
            onValueChange = { if (!checked) typedInput = it },
            label = { Text("Gõ từ bạn nghe được") },
            singleLine = true,
            enabled = !checked,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submitCheck() }),
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dictation_input")
        )

        if (!checked) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { showHint = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Gợi ý chữ")
                }
                Button(
                    onClick = { submitCheck() },
                    enabled = typedInput.isNotBlank(),
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("dictation_check_button")
                ) {
                    Text("Kiểm tra")
                }
            }
        } else {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = if (isAnswerCorrect) {
                    successColor.copy(alpha = 0.14f)
                } else {
                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (isAnswerCorrect) "Chính xác!" else "Chưa đúng chính tả",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isAnswerCorrect) successColor else MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = "Đáp án đúng: ${currentWord.english} (${currentWord.vietnamese})",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (config.showExample && currentWord.example.isNotBlank()) {
                        Text(
                            text = "\"${currentWord.example}\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (currentWord.exampleTranslation.isNotBlank()) {
                            Text(
                                text = "↳ ${currentWord.exampleTranslation}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
            Button(
                onClick = {
                    if (currentIndex + 1 < words.size) {
                        val nextIdx = currentIndex + 1
                        currentIndex = nextIdx
                        onProgressChange(nextIdx, correctCount)
                    } else {
                        onFinished(correctCount, words.size)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (currentIndex + 1 < words.size) "Từ tiếp theo" else "Hoàn thành")
                Spacer(modifier = Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReadingClozePracticeBody(
    keyNonce: Int,
    initialClozeAnswers: Map<Int, String>,
    config: PracticeConfig,
    words: List<WordEntity>,
    clozeState: ClozeUiState,
    successColor: androidx.compose.ui.graphics.Color,
    onGenerateCloze: () -> Unit,
    onSpeak: (String) -> Unit,
    onRecordResult: (Long, Boolean) -> Unit,
    onAnswersChange: (Map<Int, String>) -> Unit,
    onFinished: (Int, Int) -> Unit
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
                        text = "Đang tạo đoạn văn điền từ...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
            val answers = remember(passage, keyNonce) {
                mutableStateMapOf<Int, String>().apply {
                    putAll(initialClozeAnswers)
                }
            }
            var activeBlankIndex by remember(passage, keyNonce) { mutableIntStateOf(1) }
            var checked by remember(passage, keyNonce) { mutableStateOf(false) }

            val primaryColor = MaterialTheme.colorScheme.primary
            val errorColor = MaterialTheme.colorScheme.error

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Notice banner about local sample mode (Firebase disabled)
                if (!passage.notice.isNullOrBlank()) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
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

                // Passage Card with highlighted numbered blanks
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = passage.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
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
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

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

                        if (config.showVietnamese && passage.vietnameseSummary.isNotBlank()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text(
                                text = passage.vietnameseSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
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

                // Numbered Blank Inputs
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    passage.blanks.forEach { blank ->
                        val currentAns = answers[blank.index].orEmpty()
                        val isRight = currentAns.trim().equals(blank.answerEnglish, ignoreCase = true)
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = if (!checked && activeBlankIndex == blank.index) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                1.dp,
                                when {
                                    checked && isRight -> successColor
                                    checked -> errorColor
                                    activeBlankIndex == blank.index -> primaryColor
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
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
                                    enabled = !checked,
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
                            passage.blanks.forEach { blank ->
                                val ok = answers[blank.index].orEmpty().trim()
                                    .equals(blank.answerEnglish, ignoreCase = true)
                                onRecordResult(blank.wordId, ok)
                            }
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
                    val correctTotal = passage.blanks.count { blank ->
                        answers[blank.index].orEmpty().trim().equals(blank.answerEnglish, ignoreCase = true)
                    }
                    Button(
                        onClick = { onFinished(correctTotal, passage.blanks.size) },
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Lưu kết quả ($correctTotal/${passage.blanks.size})")
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun PracticeSummaryView(
    exerciseTitle: String,
    correctCount: Int,
    totalCount: Int,
    successColor: androidx.compose.ui.graphics.Color,
    onRestart: () -> Unit,
    onDone: () -> Unit
) {
    val accuracy = if (totalCount > 0) ((correctCount * 100f) / totalCount).toInt() else 0
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(successColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = successColor,
                        modifier = Modifier.size(38.dp)
                    )
                }
                Text(
                    text = "Hoàn thành bài tập!",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = exerciseTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                ) {
                    Text(
                        text = "$correctCount / $totalCount câu đúng ($accuracy%)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                    )
                }
                Text(
                    text = "Kết quả đã được ghi nhận vào lịch tiến độ hôm nay.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onRestart,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Làm lại")
                    }
                    Button(
                        onClick = onDone,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Xong")
                    }
                }
            }
        }
    }
}
