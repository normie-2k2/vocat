package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.PracticeConfig
import com.example.data.local.TestTarget
import com.example.data.local.WordEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Normalizer
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private const val WORD_TIME_LIMIT_SEC = 12f
private const val CAMPFIRE_CENTER_NX = 0.50f

private enum class CampfirePhase { PLAYING, WON, LOST }

private data class GamePromptItem(
    val word: WordEntity,
    val promptIsEnglish: Boolean
)

private data class StarSpec(
    val nx: Float,
    val ny: Float,
    val radius: Float,
    val phase: Float,
    val speed: Float,
    val tint: Int
)

private data class RainDrop(
    var nx: Float,
    var ny: Float,
    val len: Float,
    val speed: Float,
    val alpha: Float,
    val near: Boolean
)

private data class RainSplash(
    val nx: Float,
    val ny: Float,
    var life: Float,
    val maxLife: Float = 0.24f
)

private data class FlyingWoodLog(
    var progress: Float,
    val fromLeft: Boolean,
    val duration: Float = 0.72f
)

private data class FireSpark(
    var nx: Float,
    var ny: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    val maxLife: Float,
    val radius: Float,
    val isSmoke: Boolean
)

private data class LightningState(
    val points: List<Offset>,
    val branches: List<List<Offset>>,
    var alpha: Float
)

// Deep dark starry-night & molten campfire palette
private val DarkNightBase = Color(0xFF050814)
private val StormNightOverlay = Color(0xFF030612)
private val GameWoodChar = Color(0xFF3A1A14)
private val GameWoodDark = Color(0xFF5F2B20)
private val GameWoodMid = Color(0xFF8C452C)
private val GameWoodLight = Color(0xFFC86F48)
private val GameWoodCut = Color(0xFFF2BE8C)
private val GameFireCrimson = Color(0xFFDC2626)
private val GameFireDeep = Color(0xFFE84A0C)
private val GameFireMid = Color(0xFFFF8C1A)
private val GameFireGold = Color(0xFFFFE14D)
private val GameFireCore = Color(0xFFFFFCE6)
private val GameBoltCore = Color(0xFFFFFFFF)
private val GameBoltGlow = Color(0xFF93C5FD)

private fun normalizeCampfireText(raw: String): String {
    val cleaned = raw
        .trim()
        .lowercase()
        .replace(Regex("""\([^)]*\)"""), " ")
        .replace(Regex("""[\[\]{}.,!?:"'“”‘’`~]"""), " ")
        .replace(Regex("""\s+"""), " ")
        .trim()
    return Normalizer.normalize(cleaned, Normalizer.Form.NFC)
}

private fun stripDiacriticsForLooseCheck(s: String): String {
    val nfd = Normalizer.normalize(s, Normalizer.Form.NFD)
    return nfd
        .replace(Regex("""\p{InCombiningDiacriticalMarks}+"""), "")
        .replace('đ', 'd')
        .replace('Đ', 'd')
}

private fun isCampfireAnswerCorrect(input: String, item: GamePromptItem): Boolean {
    val typed = normalizeCampfireText(input)
    if (typed.isBlank()) return false

    val targetRaw = if (item.promptIsEnglish) item.word.vietnamese else item.word.english
    val fullNorm = normalizeCampfireText(targetRaw)
    if (typed == fullNorm) return true

    val variants = targetRaw
        .split(',', ';', '/', '|', '•')
        .map { normalizeCampfireText(it) }
        .filter { it.isNotBlank() }

    if (variants.any { it == typed }) return true

    if (item.promptIsEnglish) {
        val typedLoose = stripDiacriticsForLooseCheck(typed)
        if (typedLoose.length >= 2) {
            if (stripDiacriticsForLooseCheck(fullNorm) == typedLoose) return true
            if (variants.any { stripDiacriticsForLooseCheck(it) == typedLoose }) return true
        }
    }
    return false
}

@Composable
fun CampfireGameBody(
    keyNonce: Int,
    config: PracticeConfig,
    words: List<WordEntity>,
    successColor: Color,
    isRetryRun: Boolean = false,
    onSpeak: (String) -> Unit,
    onGameFinished: (won: Boolean, correct: Int, total: Int, wordResults: Map<Long, Boolean>) -> Unit,
    onRestart: () -> Unit,
    onDone: () -> Unit
) {
    val context = LocalContext.current
    val targetTotal = words.size.coerceAtLeast(1)

    val initialQueue = remember(keyNonce, words, config.testTarget) {
        words.mapIndexed { idx, w ->
            val promptIsEnglish = when (config.testTarget) {
                TestTarget.WORD_TO_MEANING -> true
                TestTarget.MEANING_TO_WORD -> false
                TestTarget.MIXED -> (idx + Random.nextInt(2)) % 2 == 0
            }
            GamePromptItem(word = w, promptIsEnglish = promptIsEnglish)
        }
    }

    val queue = remember(keyNonce) { mutableStateListOf<GamePromptItem>().apply { addAll(initialQueue) } }
    var phase by remember(keyNonce) { mutableStateOf(CampfirePhase.PLAYING) }
    var solvedCount by remember(keyNonce) { mutableIntStateOf(0) }
    var wrongAttempts by remember(keyNonce) { mutableIntStateOf(0) }
    var streak by remember(keyNonce) { mutableIntStateOf(0) }
    var bestStreak by remember(keyNonce) { mutableIntStateOf(0) }
    var throwFromLeft by remember(keyNonce) { mutableStateOf(true) }

    var typedInput by remember(keyNonce) { mutableStateOf("") }
    var wordTimeLeft by remember(keyNonce) { mutableFloatStateOf(WORD_TIME_LIMIT_SEC) }
    var errorFlashSec by remember(keyNonce) { mutableFloatStateOf(0f) }
    var correctFlashSec by remember(keyNonce) { mutableFloatStateOf(0f) }

    // Real-time game physics & visual states
    var fireLevel by remember(keyNonce) { mutableFloatStateOf(52f) }
    var blazingIntensity by remember(keyNonce) { mutableFloatStateOf(0f) }
    var hasStartedRain by remember(keyNonce) { mutableStateOf(false) }
    var rainIntensity by remember(keyNonce) { mutableFloatStateOf(0f) }
    var timeSec by remember(keyNonce) { mutableFloatStateOf(0f) }
    var fireSurge by remember(keyNonce) { mutableFloatStateOf(0f) }
    var screenShake by remember(keyNonce) { mutableFloatStateOf(0f) }
    var skyFlash by remember(keyNonce) { mutableFloatStateOf(0f) }
    var finishNotified by remember(keyNonce) { mutableStateOf(false) }
    val wordResults = remember(keyNonce) { mutableMapOf<Long, Boolean>() }

    val flyingLogs = remember(keyNonce) { mutableStateListOf<FlyingWoodLog>() }
    val sparks = remember(keyNonce) { mutableStateListOf<FireSpark>() }
    val splashes = remember(keyNonce) { mutableStateListOf<RainSplash>() }
    var activeLightning by remember(keyNonce) { mutableStateOf<LightningState?>(null) }

    var logSprite by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(context) {
        logSprite = withContext(Dispatchers.IO) {
            runCatching {
                BitmapFactory.decodeResource(context.resources, R.drawable.img_cannon_log)?.asImageBitmap()
            }.getOrNull()
        }
    }

    val stars = remember {
        val rng = Random(2026)
        List(44) { i ->
            StarSpec(
                nx = rng.nextFloat().coerceIn(0.06f, 0.94f),
                ny = rng.nextFloat().coerceIn(0.04f, 0.54f),
                radius = if (i % 8 == 0) 1.85f else rng.nextFloat() * 1.0f + 0.45f,
                phase = rng.nextFloat() * 6.28f,
                speed = rng.nextFloat() * 2.2f + 0.9f,
                tint = i % 3
            )
        }
    }

    val rainDrops = remember {
        val rng = Random(4242)
        List(64) { i ->
            val near = i % 3 == 0
            RainDrop(
                nx = rng.nextFloat(),
                ny = rng.nextFloat(),
                len = if (near) rng.nextFloat() * 11f + 10f else rng.nextFloat() * 7f + 5f,
                speed = if (near) rng.nextFloat() * 0.65f + 1.35f else rng.nextFloat() * 0.5f + 0.88f,
                alpha = if (near) rng.nextFloat() * 0.30f + 0.36f else rng.nextFloat() * 0.20f + 0.16f,
                near = near
            )
        }
    }

    val currentItem = queue.firstOrNull()

    LaunchedEffect(currentItem?.word?.id, currentItem?.promptIsEnglish, keyNonce) {
        if (phase == CampfirePhase.PLAYING && currentItem != null && config.autoPlayVoice && currentItem.promptIsEnglish) {
            onSpeak(currentItem.word.english)
        }
    }

    fun spawnBurstSparks(count: Int, isSmoke: Boolean, spreadWide: Boolean = false) {
        repeat(count) {
            val angle = Random.nextFloat() * PI.toFloat() - PI.toFloat()
            val speed = if (isSmoke) {
                Random.nextFloat() * 0.065f + 0.045f
            } else if (spreadWide) {
                Random.nextFloat() * 0.32f + 0.14f
            } else {
                Random.nextFloat() * 0.22f + 0.10f
            }
            sparks.add(
                FireSpark(
                    nx = CAMPFIRE_CENTER_NX + (Random.nextFloat() - 0.5f) * (if (spreadWide) 0.12f else 0.05f),
                    ny = 0.81f + (Random.nextFloat() - 0.5f) * 0.04f,
                    vx = cos(angle) * speed * (if (isSmoke) 0.42f else if (spreadWide) 0.85f else 0.64f),
                    vy = -kotlin.math.abs(sin(angle) * speed) - (if (isSmoke) 0.08f else if (spreadWide) 0.24f else 0.16f),
                    life = 0f,
                    maxLife = if (isSmoke) Random.nextFloat() * 0.7f + 0.7f else Random.nextFloat() * 0.65f + 0.50f,
                    radius = if (isSmoke) Random.nextFloat() * 6f + 5f else Random.nextFloat() * 2.1f + 1.0f,
                    isSmoke = isSmoke
                )
            )
        }
    }

    fun triggerLightningStrike() {
        val pts = mutableListOf<Offset>()
        val segments = 9
        val startX = CAMPFIRE_CENTER_NX + (Random.nextFloat() - 0.5f) * 0.14f
        val endX = CAMPFIRE_CENTER_NX
        val startY = 0.02f
        val endY = 0.86f
        for (i in 0..segments) {
            val t = i.toFloat() / segments
            val jitter = if (i == 0 || i == segments) 0f else (Random.nextFloat() - 0.5f) * 0.072f
            pts.add(Offset(startX + (endX - startX) * t + jitter, startY + (endY - startY) * t))
        }
        val b1 = pts[3]
        val b2 = pts[5]
        val branch1 = listOf(
            b1,
            Offset(b1.x + 0.044f, b1.y + 0.08f),
            Offset(b1.x + 0.078f, b1.y + 0.16f)
        )
        val branch2 = listOf(
            b2,
            Offset(b2.x - 0.038f, b2.y + 0.07f),
            Offset(b2.x - 0.064f, b2.y + 0.13f)
        )
        activeLightning = LightningState(points = pts, branches = listOf(branch1, branch2), alpha = 1f)
        skyFlash = 0.85f
        screenShake = 1f
        spawnBurstSparks(count = 11, isSmoke = true)
    }

    fun finalizeGame(won: Boolean, finalSolved: Int = solvedCount) {
        if (!finishNotified) {
            finishNotified = true
            words.forEach { w -> wordResults.putIfAbsent(w.id, false) }
            onGameFinished(won, finalSolved, targetTotal, wordResults.toMap())
        }
    }

    fun handleWordTimeout() {
        if (phase != CampfirePhase.PLAYING) return
        val item = queue.firstOrNull() ?: return
        wordResults.putIfAbsent(item.word.id, false)
        wrongAttempts++
        streak = 0
        typedInput = ""
        hasStartedRain = true
        errorFlashSec = 0.65f
        triggerLightningStrike()
        fireLevel = (fireLevel - 20f).coerceAtLeast(0f)
        if (fireLevel <= 0f) {
            fireLevel = 0f
            phase = CampfirePhase.LOST
            spawnBurstSparks(count = 12, isSmoke = true)
            finalizeGame(won = false)
        } else {
            if (queue.size > 1) {
                val moved = queue.removeAt(0)
                queue.add(moved)
            }
            wordTimeLeft = WORD_TIME_LIMIT_SEC
        }
    }

    fun handleSubmit() {
        if (phase != CampfirePhase.PLAYING) return
        val item = queue.firstOrNull() ?: return
        if (typedInput.isBlank()) return

        if (!hasStartedRain) {
            hasStartedRain = true
        }

        val ok = isCampfireAnswerCorrect(typedInput, item)
        if (ok) {
            wordResults.putIfAbsent(item.word.id, true)
            val nextSolved = solvedCount + 1
            solvedCount = nextSolved
            streak++
            if (streak > bestStreak) bestStreak = streak
            typedInput = ""
            errorFlashSec = 0f
            correctFlashSec = 0.65f
            val sideLeft = throwFromLeft
            throwFromLeft = !throwFromLeft
            flyingLogs.add(FlyingWoodLog(progress = 0f, fromLeft = sideLeft))
            queue.removeAt(0)
            wordTimeLeft = WORD_TIME_LIMIT_SEC

            if (nextSolved >= targetTotal || queue.isEmpty()) {
                fireLevel = (fireLevel + 24f).coerceAtMost(100f)
                fireSurge = 1f
                phase = CampfirePhase.WON
                finalizeGame(won = true, finalSolved = nextSolved)
            }
        } else {
            wordResults.putIfAbsent(item.word.id, false)
            wrongAttempts++
            streak = 0
            typedInput = ""
            correctFlashSec = 0f
            errorFlashSec = 0.65f
            triggerLightningStrike()
            fireLevel = (fireLevel - 20f).coerceAtLeast(0f)
            if (fireLevel <= 0f) {
                fireLevel = 0f
                phase = CampfirePhase.LOST
                spawnBurstSparks(count = 12, isSmoke = true)
                finalizeGame(won = false)
            }
        }
    }

    fun handleSkipWord() {
        if (phase != CampfirePhase.PLAYING || queue.size <= 1) return
        val current = queue.removeAt(0)
        queue.add(current)
        typedInput = ""
        errorFlashSec = 0f
        wordTimeLeft = WORD_TIME_LIMIT_SEC
    }

    // Smooth 60fps simulation loop
    LaunchedEffect(keyNonce) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos == 0L) {
                    lastNanos = frameNanos
                    return@withFrameNanos
                }
                val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = frameNanos
                timeSec += dt

                if (errorFlashSec > 0f) {
                    errorFlashSec = (errorFlashSec - dt).coerceAtLeast(0f)
                }
                if (correctFlashSec > 0f) {
                    correctFlashSec = (correctFlashSec - dt).coerceAtLeast(0f)
                }

                // Per-word typing countdown timer
                if (phase == CampfirePhase.PLAYING && queue.isNotEmpty()) {
                    wordTimeLeft = (wordTimeLeft - dt).coerceAtLeast(0f)
                    if (wordTimeLeft <= 0f) {
                        handleWordTimeout()
                    }
                }

                val targetRain = if (hasStartedRain && phase == CampfirePhase.PLAYING) 1f else 0f
                rainIntensity += (targetRain - rainIntensity) * (dt * 3.5f).coerceAtMost(1f)

                if (rainIntensity > 0.02f) {
                    rainDrops.forEach { d ->
                        d.ny += d.speed * dt
                        d.nx -= d.speed * 0.22f * dt
                        if (d.ny > 0.88f) {
                            if (d.near && splashes.size < 16 && Random.nextFloat() < 0.35f) {
                                splashes.add(
                                    RainSplash(
                                        nx = d.nx.coerceIn(0.04f, 0.96f),
                                        ny = 0.87f + Random.nextFloat() * 0.04f,
                                        life = 0f
                                    )
                                )
                            }
                            d.ny = -0.05f
                            d.nx = Random.nextFloat() * 1.18f
                        }
                        if (d.nx < -0.05f) d.nx += 1.18f
                    }
                    if (fireLevel > 15f && Random.nextFloat() < dt * 2.2f * rainIntensity) {
                        sparks.add(
                            FireSpark(
                                nx = CAMPFIRE_CENTER_NX + (Random.nextFloat() - 0.5f) * 0.05f,
                                ny = 0.77f,
                                vx = (Random.nextFloat() - 0.5f) * 0.025f,
                                vy = -(Random.nextFloat() * 0.07f + 0.06f),
                                life = 0f,
                                maxLife = 0.85f,
                                radius = Random.nextFloat() * 5.5f + 4.5f,
                                isSmoke = true
                            )
                        )
                    }
                }

                val spIter = splashes.listIterator()
                while (spIter.hasNext()) {
                    val s = spIter.next()
                    s.life += dt
                    if (s.life >= s.maxLife) spIter.remove()
                }

                if (phase == CampfirePhase.PLAYING && hasStartedRain) {
                    fireLevel = (fireLevel - 2.65f * dt).coerceAtLeast(0f)
                    if (fireLevel <= 0f) {
                        fireLevel = 0f
                        phase = CampfirePhase.LOST
                        spawnBurstSparks(count = 12, isSmoke = true)
                        finalizeGame(won = false)
                    }
                } else if (phase == CampfirePhase.WON) {
                    fireLevel += (100f - fireLevel) * (dt * 2.5f).coerceAtMost(1f)
                }

                // Blazing Screen-on-Fire Fever Mode: active when combo >= 3 OR fire > 80% (or Won)
                val targetBlaze = when {
                    phase == CampfirePhase.WON -> 0.90f
                    phase == CampfirePhase.PLAYING && (streak >= 3 || fireLevel > 80f) -> {
                        val streakBonus = ((streak - 2).coerceAtLeast(0) * 0.14f).coerceAtMost(0.35f)
                        val fireBonus = ((fireLevel - 80f).coerceAtLeast(0f) / 20f) * 0.25f
                        (0.75f + streakBonus + fireBonus).coerceAtMost(1.15f)
                    }
                    else -> 0f
                }
                val blazeSpeed = if (targetBlaze > blazingIntensity) 3.6f else 2.2f
                blazingIntensity += (targetBlaze - blazingIntensity) * (dt * blazeSpeed).coerceAtMost(1f)

                if (fireSurge > 0f) fireSurge = (fireSurge - dt * 2.1f).coerceAtLeast(0f)
                if (screenShake > 0f) screenShake = (screenShake - dt * 3.6f).coerceAtLeast(0f)
                if (skyFlash > 0f) skyFlash = (skyFlash - dt * 2.9f).coerceAtLeast(0f)

                activeLightning?.let { bolt ->
                    bolt.alpha = (bolt.alpha - dt * 2.3f).coerceAtLeast(0f)
                    if (bolt.alpha <= 0f) activeLightning = null
                }

                val logIter = flyingLogs.listIterator()
                while (logIter.hasNext()) {
                    val log = logIter.next()
                    log.progress += dt / log.duration
                    if (log.progress >= 1f) {
                        logIter.remove()
                        if (phase != CampfirePhase.LOST) {
                            fireLevel = (fireLevel + 22f).coerceAtMost(100f)
                            fireSurge = 1f
                            val isHot = streak >= 3 || fireLevel > 80f
                            if (isHot) {
                                screenShake = screenShake.coerceAtLeast(0.32f)
                            }
                            spawnBurstSparks(
                                count = if (isHot) 24 else 15,
                                isSmoke = false,
                                spreadWide = isHot
                            )
                        }
                    }
                }

                // Ambient embers from center campfire (dramatically denser when blazing)
                val sparkRate = 2.5f + fireLevel * 0.06f + blazingIntensity * 14f
                if (fireLevel > 10f && Random.nextFloat() < dt * sparkRate) {
                    val fromEdge = blazingIntensity > 0.35f && Random.nextFloat() < 0.38f
                    val startNx = if (fromEdge) {
                        if (Random.nextBoolean()) Random.nextFloat() * 0.16f else 1f - Random.nextFloat() * 0.16f
                    } else {
                        CAMPFIRE_CENTER_NX + (Random.nextFloat() - 0.5f) * (0.045f + blazingIntensity * 0.08f)
                    }
                    sparks.add(
                        FireSpark(
                            nx = startNx,
                            ny = if (fromEdge) 0.94f else 0.845f,
                            vx = (Random.nextFloat() - 0.5f) * (0.04f + blazingIntensity * 0.06f),
                            vy = -(Random.nextFloat() * (0.14f + blazingIntensity * 0.16f) + 0.09f),
                            life = 0f,
                            maxLife = Random.nextFloat() * 0.65f + 0.55f,
                            radius = Random.nextFloat() * (1.4f + blazingIntensity * 0.9f) + 0.8f,
                            isSmoke = false
                        )
                    )
                } else if (fireLevel <= 20f && Random.nextFloat() < dt * 4.2f) {
                    sparks.add(
                        FireSpark(
                            nx = CAMPFIRE_CENTER_NX + (Random.nextFloat() - 0.5f) * 0.03f,
                            ny = 0.86f,
                            vx = (Random.nextFloat() - 0.5f) * 0.024f,
                            vy = -(Random.nextFloat() * 0.07f + 0.06f),
                            life = 0f,
                            maxLife = Random.nextFloat() * 0.85f + 0.75f,
                            radius = Random.nextFloat() * 5.5f + 4.5f,
                            isSmoke = true
                        )
                    )
                }

                val pIter = sparks.listIterator()
                while (pIter.hasNext()) {
                    val p = pIter.next()
                    p.life += dt
                    if (p.life >= p.maxLife) {
                        pIter.remove()
                    } else {
                        p.nx += p.vx * dt + if (p.isSmoke) sin(timeSec * 2.8f + p.life * 4f) * 0.012f * dt else sin(timeSec * 5f + p.life * 7f) * 0.01f * dt
                        p.ny += p.vy * dt
                        if (!p.isSmoke) {
                            p.vy += 0.038f * dt
                        }
                    }
                }
            }
        }
    }

    val scrollState = rememberScrollState()
    val blazeNorm = blazingIntensity.coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScrollIfNeeded(scrollState),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Compact HUD: Fire gauge + Per-word countdown timer + Rain badge + Progress
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val firePct = fireLevel.toInt().coerceIn(0, 100)
            val fireBadgeColor = when {
                blazeNorm > 0.35f -> Color(0xFFEF4444)
                firePct >= 55 -> Color(0xFFF97316)
                firePct >= 25 -> Color(0xFFEAB308)
                else -> Color(0xFFEF4444)
            }
            Surface(
                shape = CircleShape,
                color = fireBadgeColor.copy(alpha = 0.14f + blazeNorm * 0.08f),
                border = BorderStroke(1.dp, fireBadgeColor.copy(alpha = 0.4f + blazeNorm * 0.35f)),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = "Độ lớn lửa",
                        tint = fireBadgeColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction = (fireLevel / 100f).coerceIn(0f, 1f))
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFFDC2626), Color(0xFFF97316), Color(0xFFFACC15))
                                    )
                                )
                        )
                    }
                    Text(
                        text = "$firePct%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = fireBadgeColor
                    )
                }
            }

            if (phase == CampfirePhase.PLAYING) {
                val secsDisplay = ceil(wordTimeLeft.toDouble()).toInt().coerceIn(0, WORD_TIME_LIMIT_SEC.toInt())
                val timerColor = when {
                    wordTimeLeft <= 3.5f -> Color(0xFFEF4444)
                    wordTimeLeft <= 6f -> Color(0xFFF59E0B)
                    else -> Color(0xFF10B981)
                }
                Surface(
                    shape = CircleShape,
                    color = timerColor.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, timerColor.copy(alpha = 0.45f)),
                    modifier = Modifier.testTag("campfire_timer_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = "Thời gian còn lại",
                            tint = timerColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${secsDisplay}s",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = timerColor
                        )
                    }
                }
            }

            if (hasStartedRain && phase == CampfirePhase.PLAYING) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF38BDF8).copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.42f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WaterDrop,
                            contentDescription = "Đang mưa",
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Mưa",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF38BDF8)
                        )
                    }
                }
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
            ) {
                Text(
                    text = "$solvedCount/$targetTotal",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                )
            }
        }

        // Deep Dark Starry-Night Lakeside Stage: Centered Stone-Ring Hearth + Dynamic Compact-to-Towering Fire + Two-Sided Logs + Blazing Screen-on-Fire
        val stageShakeX = if (screenShake > 0f) sin(timeSec * 68f) * 5.5f * screenShake else 0f
        val stageShakeY = if (screenShake > 0f) cos(timeSec * 60f) * 3.2f * screenShake else 0f
        val stageBorderColor = lerp(Color(0xFF283B6E), Color(0xFFFB923C), blazeNorm)
        val previewBackdropPainter = if (LocalInspectionMode.current) {
            painterResource(R.drawable.img_campfire_dark_night_bg_1798478268609)
        } else {
            null
        }
        val previewHearthPainter = if (LocalInspectionMode.current) {
            painterResource(R.drawable.img_campfire_hearth)
        } else {
            null
        }

        Card(
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(if (blazeNorm > 0.25f) 2.dp else 1.dp, stageBorderColor),
            elevation = CardDefaults.cardElevation(defaultElevation = if (blazeNorm > 0.25f) 6.dp else 3.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(196.dp)
                .testTag("campfire_game_stage")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(DarkNightBase)
            ) {
                // Layer 1: Deep dark starry night lakeside painting
                AsyncImage(
                    model = R.drawable.img_campfire_dark_night_bg_1798478268609,
                    contentDescription = "Bối cảnh hồ đêm tối đầy sao",
                    placeholder = previewBackdropPainter,
                    error = previewBackdropPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val heatScale = 1.04f + blazeNorm * 0.025f * (0.5f + 0.5f * sin(timeSec * 7f))
                            scaleX = heatScale
                            scaleY = heatScale
                            translationX = stageShakeX
                            translationY = stageShakeY
                        }
                )

                // Layer 2: Stars, storm gloom, centered lake fire reflection, warm shore glow & hearth shadow
                Canvas(modifier = Modifier.fillMaxSize()) {
                    translate(left = stageShakeX, top = stageShakeY) {
                        drawDarkNightAtmosphereOverlay(
                            timeSec = timeSec,
                            stars = stars,
                            rainIntensity = rainIntensity,
                            skyFlash = skyFlash,
                            fireLevel = fireLevel,
                            fireSurge = fireSurge,
                            blazingIntensity = blazingIntensity
                        )

                        // Soft ground shadow directly under the compact centered stone ring
                        val cx = size.width * CAMPFIRE_CENTER_NX
                        drawOval(
                            color = Color(0xCC02040A),
                            topLeft = Offset(cx - 35f, size.height * 0.905f),
                            size = Size(70f, 11f)
                        )
                    }
                }

                // Layer 3: Centered compact stone-ring & crossed-logs campfire hearth from user artwork
                AsyncImage(
                    model = R.drawable.img_campfire_hearth,
                    contentDescription = "Bệ đá và củi lửa trại",
                    placeholder = previewHearthPainter,
                    error = previewHearthPainter,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp)
                        .width(66.dp)
                        .height(23.dp)
                        .graphicsLayer {
                            translationX = stageShakeX
                            translationY = stageShakeY
                        }
                )

                // Layer 4: Live compact-to-towering flames, two-sided flying logs, sparks, rain, lightning & screen-on-fire edges
                Canvas(modifier = Modifier.fillMaxSize()) {
                    translate(left = stageShakeX, top = stageShakeY) {
                        val cx = size.width * CAMPFIRE_CENTER_NX
                        val flameBaseY = size.height * 0.875f

                        // Live dynamic campfire flames rising from the center of the crossed logs
                        drawDynamicCampfireFlames(
                            centerX = cx,
                            baseY = flameBaseY,
                            fireLevel = fireLevel,
                            fireSurge = fireSurge,
                            blazingIntensity = blazingIntensity,
                            timeSec = timeSec
                        )

                        // Two-sided high-arc flying wood logs (alternating left & right edges -> center campfire)
                        flyingLogs.forEach { log ->
                            val start = if (log.fromLeft) {
                                Offset(-size.width * 0.04f, size.height * 0.60f)
                            } else {
                                Offset(size.width * 1.04f, size.height * 0.60f)
                            }
                            val control = if (log.fromLeft) {
                                Offset(size.width * 0.24f, -size.height * 0.30f)
                            } else {
                                Offset(size.width * 0.76f, -size.height * 0.30f)
                            }
                            drawHighArcFlyingLog(
                                progress = log.progress.coerceIn(0f, 1f),
                                start = start,
                                control = control,
                                end = Offset(cx, size.height * 0.85f),
                                fromLeft = log.fromLeft,
                                logSprite = logSprite
                            )
                        }

                        // Rising glowing embers & smoke
                        sparks.forEach { p ->
                            val frac = (p.life / p.maxLife).coerceIn(0f, 1f)
                            val alpha = (1f - frac).coerceIn(0f, 1f)
                            val px = size.width * p.nx
                            val py = size.height * p.ny
                            if (p.isSmoke) {
                                val r = p.radius * (1f + frac * 1.45f)
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            Color(0xFFCBD5E1).copy(alpha = alpha * 0.30f),
                                            Color(0xFF64748B).copy(alpha = alpha * 0.14f),
                                            Color.Transparent
                                        ),
                                        center = Offset(px, py),
                                        radius = r
                                    ),
                                    radius = r,
                                    center = Offset(px, py)
                                )
                            } else {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            GameFireCore.copy(alpha = alpha),
                                            GameFireGold.copy(alpha = alpha * 0.72f),
                                            GameFireMid.copy(alpha = alpha * 0.28f),
                                            Color.Transparent
                                        ),
                                        center = Offset(px, py),
                                        radius = p.radius * 2.3f
                                    ),
                                    radius = p.radius * 2.3f,
                                    center = Offset(px, py)
                                )
                            }
                        }

                        // Multi-depth Diagonal Night Rain + Lake & Shore Splashes
                        if (rainIntensity > 0.02f) {
                            rainDrops.forEach { d ->
                                val x1 = size.width * d.nx
                                val y1 = size.height * d.ny
                                val x2 = x1 - d.len * 0.23f
                                val y2 = y1 + d.len
                                drawLine(
                                    color = Color(0xFFDBEAFE).copy(alpha = d.alpha * rainIntensity),
                                    start = Offset(x1, y1),
                                    end = Offset(x2, y2),
                                    strokeWidth = if (d.near) 1.25f else 0.8f,
                                    cap = StrokeCap.Round
                                )
                            }
                            splashes.forEach { s ->
                                val f = (s.life / s.maxLife).coerceIn(0f, 1f)
                                val sx = size.width * s.nx
                                val sy = size.height * s.ny
                                val al = (1f - f) * 0.48f * rainIntensity
                                drawOval(
                                    color = Color(0xFFBFDBFE).copy(alpha = al),
                                    topLeft = Offset(sx - 2f - f * 5f, sy - 1f - f * 1.4f),
                                    size = Size(4f + f * 10f, 2f + f * 2.8f),
                                    style = Stroke(width = 0.9f)
                                )
                            }
                        }

                        // Blazing "Màn Hình Cháy" Screen-on-Fire edge flames & molten aura
                        if (blazingIntensity > 0.02f) {
                            drawScreenOnFireEffect(
                                intensity = blazingIntensity.coerceIn(0f, 1.15f),
                                timeSec = timeSec
                            )
                        }

                        // Multi-branched Forked Lightning striking center campfire
                        activeLightning?.let { bolt ->
                            drawRealisticLightningBolt(bolt)
                        }
                    }
                }

                // Top-Left Combo Pill (glows fiery when blazing)
                if (streak >= 2 && phase == CampfirePhase.PLAYING) {
                    val isHotCombo = streak >= 3 || blazeNorm > 0.45f
                    Surface(
                        shape = CircleShape,
                        color = if (isHotCombo) Color(0xE6DC2626) else Color(0xCCF97316),
                        border = if (isHotCombo) BorderStroke(1.dp, Color(0xFFFDE047)) else null,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(top = 8.dp, start = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            if (isHotCombo) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = Color(0xFFFEF08A),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = "x$streak",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // External Word Card (OUTSIDE the game stage: directly below stage, above typing input — ONLY the word + timer bar)
        if (phase == CampfirePhase.PLAYING && currentItem != null) {
            val timerFrac = (wordTimeLeft / WORD_TIME_LIMIT_SEC).coerceIn(0f, 1f)
            val barColor = when {
                wordTimeLeft <= 3.5f -> Color(0xFFEF4444)
                wordTimeLeft <= 6f -> Color(0xFFF59E0B)
                blazeNorm > 0.35f -> Color(0xFFF97316)
                else -> Color(0xFF10B981)
            }
            val wordBorderColor = when {
                errorFlashSec > 0f -> Color(0xFFEF4444)
                correctFlashSec > 0f -> successColor
                blazeNorm > 0.35f -> lerp(MaterialTheme.colorScheme.outlineVariant, Color(0xFFF97316), blazeNorm)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
            val wordBorderWidth = when {
                errorFlashSec > 0f || correctFlashSec > 0f -> 2.5.dp
                blazeNorm > 0.35f -> 1.5.dp
                else -> 1.dp
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (blazeNorm > 0.35f) {
                    lerp(MaterialTheme.colorScheme.surface, Color(0xFFFFEDD5), blazeNorm * 0.16f)
                } else {
                    MaterialTheme.colorScheme.surface
                },
                border = BorderStroke(wordBorderWidth, wordBorderColor),
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .then(
                        if (currentItem.promptIsEnglish) {
                            Modifier.clickable { onSpeak(currentItem.word.english) }
                        } else {
                            Modifier
                        }
                    )
                    .testTag("campfire_word_prompt_banner")
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (currentItem.promptIsEnglish) {
                            currentItem.word.english
                        } else {
                            currentItem.word.vietnamese
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 11.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction = timerFrac)
                                .height(3.dp)
                                .background(barColor)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = typedInput,
                onValueChange = { next ->
                    typedInput = next
                    if (!hasStartedRain && next.isNotEmpty()) {
                        hasStartedRain = true
                    }
                },
                label = {
                    Text(
                        if (currentItem.promptIsEnglish) "Nghĩa tiếng Việt" else "Từ tiếng Anh"
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { handleSubmit() }),
                shape = MaterialTheme.shapes.medium,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = when {
                        errorFlashSec > 0f -> Color(0xFFEF4444)
                        correctFlashSec > 0f -> successColor
                        blazeNorm > 0.35f -> Color(0xFFEF4444)
                        else -> Color(0xFFF97316)
                    },
                    unfocusedBorderColor = when {
                        errorFlashSec > 0f -> Color(0xFFEF4444)
                        correctFlashSec > 0f -> successColor
                        else -> MaterialTheme.colorScheme.outline
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("campfire_answer_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (queue.size > 1) {
                    OutlinedButton(
                        onClick = { handleSkipWord() },
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("campfire_skip_button")
                    ) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Đổi từ", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Đổi từ", maxLines = 1)
                    }
                }

                Button(
                    onClick = { handleSubmit() },
                    enabled = typedInput.isNotBlank(),
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (blazeNorm > 0.35f) Color(0xFFDC2626) else Color(0xFFEA580C),
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("campfire_launch_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ném gỗ", fontWeight = FontWeight.Bold)
                }
            }
        } else {
            val isWon = phase == CampfirePhase.WON
            val totalTries = (solvedCount + wrongAttempts).coerceAtLeast(1)
            val accuracy = ((solvedCount * 100f) / totalTries).toInt().coerceIn(0, 100)

            AnimatedVisibility(visible = true, enter = fadeIn(), exit = fadeOut()) {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.25.dp,
                        if (isWon) successColor.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("campfire_result_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isWon) Color(0xFFF97316).copy(alpha = 0.16f)
                                    else Color(0xFF64748B).copy(alpha = 0.16f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isWon) Icons.Rounded.EmojiEvents else Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = if (isWon) Color(0xFFF97316) else Color(0xFF64748B),
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Text(
                            text = if (isWon) "Giữ lửa thành công!" else "Ngọn lửa đã tắt",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isWon) {
                                "Hoàn thành $solvedCount/$targetTotal từ • Chính xác $accuracy% • Combo x$bestStreak"
                            } else {
                                "Vượt qua $solvedCount/$targetTotal từ trước khi mưa dập tắt lửa"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (isRetryRun) {
                                "Chế độ làm lại — không ghi nhận trạng thái thuộc/chưa thuộc."
                            } else {
                                "Đã tự động cập nhật trạng thái thuộc/chưa thuộc cho các từ."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onRestart,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("campfire_restart_button")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Làm lại")
                            }
                            Button(
                                onClick = onDone,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("campfire_done_button")
                            ) {
                                Text("Xong")
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }
}

private fun DrawScope.drawDarkNightAtmosphereOverlay(
    timeSec: Float,
    stars: List<StarSpec>,
    rainIntensity: Float,
    skyFlash: Float,
    fireLevel: Float,
    fireSurge: Float,
    blazingIntensity: Float
) {
    val w = size.width
    val h = size.height
    val fx = w * CAMPFIRE_CENTER_NX

    // Crisp live twinkling star glints over the dark starry night sky
    stars.forEach { star ->
        val twinkle = 0.30f + 0.70f * sin(timeSec * star.speed + star.phase)
        val alpha = (twinkle * 0.85f * (1f - rainIntensity * 0.75f)).coerceIn(0f, 0.92f)
        if (alpha > 0.08f && star.ny < 0.48f) {
            val pos = Offset(w * star.nx, h * star.ny)
            val starColor = when (star.tint) {
                1 -> Color(0xFFFFFBEB)
                2 -> Color(0xFFBAE6FD)
                else -> Color(0xFFFFFFFF)
            }
            if (star.radius > 1.4f) {
                val glintLen = star.radius * 3.0f * twinkle
                drawLine(
                    color = starColor.copy(alpha = alpha * 0.62f),
                    start = Offset(pos.x - glintLen, pos.y),
                    end = Offset(pos.x + glintLen, pos.y),
                    strokeWidth = 0.75f
                )
                drawLine(
                    color = starColor.copy(alpha = alpha * 0.62f),
                    start = Offset(pos.x, pos.y - glintLen),
                    end = Offset(pos.x, pos.y + glintLen),
                    strokeWidth = 0.75f
                )
            }
            drawCircle(color = starColor.copy(alpha = alpha), radius = star.radius * 0.85f, center = pos)
        }
    }

    // Dynamic storm darkening + drifting storm clouds when raining
    if (rainIntensity > 0.02f) {
        drawRect(color = StormNightOverlay.copy(alpha = 0.46f * rainIntensity))
        val drift = sin(timeSec * 0.48f) * 9f
        listOf(
            Triple(0.16f, 0.06f, 44f),
            Triple(0.36f, 0.04f, 52f),
            Triple(0.56f, 0.07f, 48f),
            Triple(0.76f, 0.05f, 50f)
        ).forEach { (nx, ny, r) ->
            val cc = Offset(w * nx + drift, h * ny)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF0A1228).copy(alpha = 0.78f * rainIntensity),
                        Color(0xFF162244).copy(alpha = 0.44f * rainIntensity),
                        Color.Transparent
                    ),
                    center = cc,
                    radius = r * 1.45f
                ),
                radius = r * 1.45f,
                center = cc
            )
            if (skyFlash > 0.04f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFDBEAFE).copy(alpha = 0.42f * skyFlash),
                            Color.Transparent
                        ),
                        center = Offset(cc.x, cc.y + r * 0.35f),
                        radius = r
                    ),
                    radius = r,
                    center = Offset(cc.x, cc.y + r * 0.35f)
                )
            }
        }
    }

    if (skyFlash > 0.01f) {
        drawRect(color = Color(0xFFE0F2FE).copy(alpha = 0.28f * skyFlash))
    }

    // Centered golden-amber firelight halo, lake reflection & illuminated sandy shore
    val warmth = ((fireLevel / 100f) + fireSurge * 0.22f + blazingIntensity * 0.38f).coerceIn(0f, 1.45f)
    if (warmth > 0.03f) {
        val flickerGlow = 0.92f + 0.08f * sin(timeSec * 12.4f)
        val clampedWarmth = warmth.coerceAtMost(1f)

        // Shimmering water reflection on the dark lake behind the centered fire
        listOf(0.785f to 20f, 0.804f to 30f, 0.822f to 40f, 0.840f to 50f).forEach { (ny, rw) ->
            val jitter = sin(timeSec * 5.2f + ny * 40f) * 3f
            val wide = rw * (1f + blazingIntensity * 0.45f)
            drawLine(
                color = GameFireGold.copy(alpha = 0.48f * clampedWarmth * flickerGlow),
                start = Offset(fx - wide * 0.5f + jitter, h * ny),
                end = Offset(fx + wide * 0.5f + jitter, h * ny),
                strokeWidth = 1.45f,
                cap = StrokeCap.Round
            )
        }

        // Warm atmospheric glow radiating from the centered fire (fills sky with fiery orange when blazing)
        val glowCenter = Offset(fx, h * (0.81f - blazingIntensity * 0.12f))
        val glowRadius = h * (0.34f + warmth * 0.52f) * flickerGlow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    GameFireGold.copy(alpha = (0.34f + blazingIntensity * 0.20f) * clampedWarmth),
                    GameFireMid.copy(alpha = (0.16f + blazingIntensity * 0.20f) * clampedWarmth),
                    GameFireCrimson.copy(alpha = 0.14f * blazingIntensity.coerceIn(0f, 1f)),
                    Color.Transparent
                ),
                center = glowCenter,
                radius = glowRadius
            ),
            radius = glowRadius,
            center = glowCenter
        )

        // Centered sandy shore firelight pool
        val poolRadius = w * (0.28f + warmth * 0.18f)
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFF4B8).copy(alpha = 0.58f * clampedWarmth * flickerGlow),
                    GameFireGold.copy(alpha = 0.30f * clampedWarmth),
                    GameFireMid.copy(alpha = 0.14f * clampedWarmth),
                    Color.Transparent
                ),
                center = Offset(fx, h * 0.91f),
                radius = poolRadius
            ),
            topLeft = Offset(fx - poolRadius, h * 0.82f),
            size = Size(poolRadius * 2f, h * 0.19f)
        )
    }
}

private fun DrawScope.drawDynamicCampfireFlames(
    centerX: Float,
    baseY: Float,
    fireLevel: Float,
    fireSurge: Float,
    blazingIntensity: Float,
    timeSec: Float
) {
    val norm = (fireLevel / 100f).coerceIn(0f, 1f)
    if (norm <= 0.01f) {
        // Dying embers inside dark hearth when extinguished
        drawCircle(color = GameFireDeep.copy(alpha = 0.34f), radius = 2.6f, center = Offset(centerX - 5f, baseY + 2f))
        drawCircle(color = GameFireMid.copy(alpha = 0.22f), radius = 2.0f, center = Offset(centerX + 5f, baseY + 3f))
        return
    }

    val blaze = blazingIntensity.coerceIn(0f, 1.15f)
    // Small, compact campfire at normal levels; surges dramatically tall when blazing!
    val compactScale = 0.30f + norm * 0.54f + fireSurge * 0.14f
    val heightBoost = 1f + blaze * 2.25f + fireSurge * 0.24f
    val widthBoost = 1f + blaze * 0.85f + fireSurge * 0.14f

    val flicker = 0.92f + 0.08f * sin(timeSec * (14.5f + blaze * 6f))
    val sway = sin(timeSec * (7.6f + blaze * 3.2f)) * (1.8f + blaze * 4.2f) + sin(timeSec * 14.3f) * 1.0f

    val flameH = (26f * compactScale * heightBoost * flicker).coerceAtMost(size.height * 0.78f)
    val flameW = 10.5f * compactScale * widthBoost

    // Warm inner ember core nestled in the crossed logs
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                GameFireCore.copy(alpha = (0.72f + blaze * 0.22f).coerceAtMost(0.95f) * norm),
                GameFireGold.copy(alpha = 0.65f * norm),
                GameFireMid.copy(alpha = 0.32f * norm),
                Color.Transparent
            ),
            center = Offset(centerX, baseY + 2f),
            radius = flameW * 1.45f
        ),
        topLeft = Offset(centerX - flameW * 1.45f, baseY - flameW * 0.55f),
        size = Size(flameW * 2.9f, flameW * 1.25f)
    )

    // Extra towering fiery red-orange roaring plumes when blazing high
    if (blaze > 0.12f) {
        val roarAlpha = (blaze * 0.88f).coerceIn(0f, 0.92f)
        val leftRoarX = sin(timeSec * 12.2f + 0.8f) * 5.5f
        val rightRoarX = sin(timeSec * 11.4f + 2.4f) * 5.5f

        val roarLeft = Path().apply {
            moveTo(centerX - flameW * 0.55f, baseY + 2f)
            cubicTo(
                centerX - flameW * 1.65f, baseY - flameH * 0.22f,
                centerX - flameW * 1.25f + leftRoarX, baseY - flameH * 0.68f,
                centerX - flameW * 0.35f + sway * 1.15f, baseY - flameH * 0.94f
            )
            quadraticTo(centerX - flameW * 0.10f, baseY - flameH * 0.42f, centerX, baseY + 2f)
            close()
        }
        drawPath(
            path = roarLeft,
            brush = Brush.verticalGradient(
                colors = listOf(
                    GameFireGold.copy(alpha = roarAlpha * 0.82f),
                    GameFireMid.copy(alpha = roarAlpha),
                    GameFireCrimson.copy(alpha = roarAlpha * 0.95f)
                ),
                startY = baseY - flameH * 0.96f,
                endY = baseY + 2f
            )
        )

        val roarRight = Path().apply {
            moveTo(centerX + flameW * 0.55f, baseY + 2f)
            cubicTo(
                centerX + flameW * 1.65f, baseY - flameH * 0.20f,
                centerX + flameW * 1.25f + rightRoarX, baseY - flameH * 0.64f,
                centerX + flameW * 0.35f + sway * 1.05f, baseY - flameH * 0.90f
            )
            quadraticTo(centerX + flameW * 0.10f, baseY - flameH * 0.40f, centerX, baseY + 2f)
            close()
        }
        drawPath(
            path = roarRight,
            brush = Brush.verticalGradient(
                colors = listOf(
                    GameFireGold.copy(alpha = roarAlpha * 0.82f),
                    GameFireMid.copy(alpha = roarAlpha),
                    GameFireCrimson.copy(alpha = roarAlpha * 0.95f)
                ),
                startY = baseY - flameH * 0.92f,
                endY = baseY + 2f
            )
        )
    }

    // Side dancing wisps
    if (norm >= 0.25f) {
        val sideFactor = ((norm - 0.22f) / 0.78f).coerceIn(0.28f, 1f)
        val leftWisp = sin(timeSec * 10.6f + 1.2f) * (2.2f + blaze * 2.5f)
        val rightWisp = sin(timeSec * 9.8f + 2.7f) * (2.2f + blaze * 2.5f)

        val leftPath = Path().apply {
            moveTo(centerX - flameW * 0.32f, baseY + 1f)
            cubicTo(
                centerX - flameW * 1.32f, baseY - flameH * 0.25f,
                centerX - flameW * 1.05f + leftWisp, baseY - flameH * 0.62f * sideFactor,
                centerX - flameW * 0.44f + sway * 0.7f, baseY - flameH * 0.74f * sideFactor
            )
            quadraticTo(centerX - flameW * 0.14f, baseY - flameH * 0.32f, centerX - flameW * 0.04f, baseY + 1f)
            close()
        }
        drawPath(
            path = leftPath,
            brush = Brush.verticalGradient(
                colors = listOf(GameFireGold.copy(alpha = 0.86f), GameFireMid, GameFireDeep),
                startY = baseY - flameH * 0.76f,
                endY = baseY + 1f
            )
        )

        val rightPath = Path().apply {
            moveTo(centerX + flameW * 0.32f, baseY + 1f)
            cubicTo(
                centerX + flameW * 1.30f, baseY - flameH * 0.24f,
                centerX + flameW * 1.02f + rightWisp, baseY - flameH * 0.58f * sideFactor,
                centerX + flameW * 0.42f + sway * 0.65f, baseY - flameH * 0.70f * sideFactor
            )
            quadraticTo(centerX + flameW * 0.14f, baseY - flameH * 0.30f, centerX + flameW * 0.04f, baseY + 1f)
            close()
        }
        drawPath(
            path = rightPath,
            brush = Brush.verticalGradient(
                colors = listOf(GameFireGold.copy(alpha = 0.86f), GameFireMid, GameFireDeep),
                startY = baseY - flameH * 0.72f,
                endY = baseY + 1f
            )
        )
    }

    // Main outer flame body
    val outer = Path().apply {
        moveTo(centerX, baseY + 3f)
        cubicTo(
            centerX - flameW * 1.15f, baseY - flameH * 0.16f,
            centerX - flameW * 0.78f - sway * 0.25f, baseY - flameH * 0.62f,
            centerX + sway, baseY - flameH
        )
        cubicTo(
            centerX + flameW * 0.80f + sway * 0.2f, baseY - flameH * 0.58f,
            centerX + flameW * 1.12f, baseY - flameH * 0.15f,
            centerX, baseY + 3f
        )
        close()
    }
    drawPath(
        path = outer,
        brush = Brush.verticalGradient(
            colors = listOf(
                GameFireGold.copy(alpha = 0.96f),
                GameFireMid,
                if (blaze > 0.3f) GameFireCrimson else GameFireDeep
            ),
            startY = baseY - flameH,
            endY = baseY + 3f
        )
    )

    // Golden-yellow mid flame
    val mid = Path().apply {
        moveTo(centerX, baseY + 1f)
        cubicTo(
            centerX - flameW * 0.64f, baseY - flameH * 0.12f,
            centerX - flameW * 0.45f, baseY - flameH * 0.46f,
            centerX + sway * 0.58f, baseY - flameH * 0.74f
        )
        cubicTo(
            centerX + flameW * 0.45f, baseY - flameH * 0.46f,
            centerX + flameW * 0.64f, baseY - flameH * 0.12f,
            centerX, baseY + 1f
        )
        close()
    }
    drawPath(
        path = mid,
        brush = Brush.verticalGradient(
            colors = listOf(GameFireCore, GameFireGold, GameFireMid),
            startY = baseY - flameH * 0.74f,
            endY = baseY + 1f
        )
    )

    // White-hot inner core
    val core = Path().apply {
        moveTo(centerX, baseY)
        cubicTo(
            centerX - flameW * 0.30f, baseY - flameH * 0.10f,
            centerX - flameW * 0.19f, baseY - flameH * 0.30f,
            centerX + sway * 0.26f, baseY - flameH * 0.44f
        )
        cubicTo(
            centerX + flameW * 0.19f, baseY - flameH * 0.30f,
            centerX + flameW * 0.30f, baseY - flameH * 0.10f,
            centerX, baseY
        )
        close()
    }
    drawPath(path = core, color = GameFireCore.copy(alpha = 0.96f))

    // Detached rising fire tongues above tip when hot or blazing
    if (norm > 0.45f || blaze > 0.15f) {
        val tipAlpha = (((norm - 0.42f) * 1.8f) + blaze * 0.5f).coerceIn(0f, 0.92f)
        val wispY = baseY - flameH - 4f - sin(timeSec * 13f) * 3f
        drawOval(
            color = GameFireGold.copy(alpha = tipAlpha),
            topLeft = Offset(centerX + sway * 1.15f - 2.6f, wispY),
            size = Size(5.2f + blaze * 2.2f, 7.5f + blaze * 4.5f)
        )
        if (blaze > 0.35f) {
            val wisp2Y = baseY - flameH * 1.08f - 8f - cos(timeSec * 15f) * 4f
            drawOval(
                color = GameFireMid.copy(alpha = tipAlpha * 0.75f),
                topLeft = Offset(centerX - sway * 0.8f - 6f, wisp2Y),
                size = Size(4.2f, 7f)
            )
        }
    }
}

private fun DrawScope.drawScreenOnFireEffect(
    intensity: Float,
    timeSec: Float
) {
    val w = size.width
    val h = size.height
    val pulse = 0.86f + 0.14f * sin(timeSec * 10.5f)
    val k = intensity.coerceIn(0f, 1.15f) * pulse

    // 1. Molten glowing left edge vignette
    val sideW = w * (0.14f + k * 0.08f)
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                GameFireCrimson.copy(alpha = (0.58f * k).coerceAtMost(0.68f)),
                GameFireMid.copy(alpha = (0.28f * k).coerceAtMost(0.36f)),
                Color.Transparent
            ),
            startX = 0f,
            endX = sideW
        ),
        topLeft = Offset.Zero,
        size = Size(sideW, h)
    )

    // 2. Molten glowing right edge vignette
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                GameFireMid.copy(alpha = (0.28f * k).coerceAtMost(0.36f)),
                GameFireCrimson.copy(alpha = (0.58f * k).coerceAtMost(0.68f))
            ),
            startX = w - sideW,
            endX = w
        ),
        topLeft = Offset(w - sideW, 0f),
        size = Size(sideW, h)
    )

    // 3. Fiery bottom edge inferno glow
    val botH = h * (0.26f + k * 0.14f)
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                GameFireMid.copy(alpha = (0.24f * k).coerceAtMost(0.32f)),
                GameFireCrimson.copy(alpha = (0.52f * k).coerceAtMost(0.62f))
            ),
            startY = h - botH,
            endY = h
        ),
        topLeft = Offset(0f, h - botH),
        size = Size(w, botH)
    )

    // 4. Subtle upper heat haze rim
    val topH = h * 0.14f
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                GameFireCrimson.copy(alpha = (0.30f * k).coerceAtMost(0.38f)),
                Color.Transparent
            ),
            startY = 0f,
            endY = topH
        ),
        topLeft = Offset.Zero,
        size = Size(w, topH)
    )

    // 5. Animated licking flame tongues rising along bottom-left & bottom-right edges ("màn hình cháy")
    val edgeTongues = listOf(
        Triple(0.03f, 0.85f, 0.0f),
        Triple(0.10f, 0.62f, 1.3f),
        Triple(0.18f, 0.42f, 2.5f),
        Triple(0.82f, 0.42f, 3.1f),
        Triple(0.90f, 0.62f, 4.2f),
        Triple(0.97f, 0.85f, 5.4f)
    )
    edgeTongues.forEach { (nx, hFactor, phase) ->
        val tx = w * nx
        val wave = sin(timeSec * 12.5f + phase) * 5f
        val flick = 0.82f + 0.18f * sin(timeSec * 16.5f + phase * 1.7f)
        val th = h * (0.28f + 0.34f * k) * hFactor * flick
        val tw = (13f + 10f * k) * (0.75f + 0.25f * hFactor)

        val outerTongue = Path().apply {
            moveTo(tx - tw, h + 2f)
            cubicTo(
                tx - tw * 0.9f, h - th * 0.35f,
                tx - tw * 0.4f + wave * 0.5f, h - th * 0.72f,
                tx + wave, h - th
            )
            cubicTo(
                tx + tw * 0.45f + wave * 0.4f, h - th * 0.68f,
                tx + tw * 0.95f, h - th * 0.32f,
                tx + tw, h + 2f
            )
            close()
        }
        drawPath(
            path = outerTongue,
            brush = Brush.verticalGradient(
                colors = listOf(
                    GameFireGold.copy(alpha = (0.76f * k).coerceAtMost(0.84f)),
                    GameFireMid.copy(alpha = (0.72f * k).coerceAtMost(0.80f)),
                    GameFireCrimson.copy(alpha = (0.68f * k).coerceAtMost(0.76f))
                ),
                startY = h - th,
                endY = h + 2f
            )
        )

        val innerTongue = Path().apply {
            moveTo(tx - tw * 0.45f, h + 2f)
            quadraticTo(tx + wave * 0.5f, h - th * 0.58f, tx + tw * 0.45f, h + 2f)
            close()
        }
        drawPath(
            path = innerTongue,
            color = GameFireCore.copy(alpha = (0.65f * k).coerceAtMost(0.75f))
        )
    }
}

private fun DrawScope.drawRealisticLog(
    center: Offset,
    length: Float,
    thickness: Float,
    angleDeg: Float,
    lit: Float
) {
    rotate(degrees = angleDeg, pivot = center) {
        val left = center.x - length / 2f
        val top = center.y - thickness / 2f
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(GameWoodLight, GameWoodMid, GameWoodDark, GameWoodChar),
                startY = top,
                endY = top + thickness
            ),
            topLeft = Offset(left, top),
            size = Size(length, thickness),
            cornerRadius = CornerRadius(thickness * 0.45f, thickness * 0.45f)
        )
        if (lit > 0.05f) {
            drawLine(
                color = GameFireGold.copy(alpha = 0.52f * lit),
                start = Offset(left + 4f, top + 1.0f),
                end = Offset(left + length - 5f, top + 1.0f),
                strokeWidth = 1.2f,
                cap = StrokeCap.Round
            )
        }
        val endLeft = left + length - thickness * 0.68f
        drawOval(
            color = GameWoodCut,
            topLeft = Offset(endLeft, top + 0.7f),
            size = Size(thickness * 0.64f, thickness - 1.4f)
        )
    }
}

private fun DrawScope.drawHighArcFlyingLog(
    progress: Float,
    start: Offset,
    control: Offset,
    end: Offset,
    fromLeft: Boolean,
    logSprite: ImageBitmap?
) {
    val inv = 1f - progress
    val x = inv * inv * start.x + 2f * inv * progress * control.x + progress * progress * end.x
    val y = inv * inv * start.y + 2f * inv * progress * control.y + progress * progress * end.y

    val prevP = (progress - 0.08f).coerceAtLeast(0f)
    val prevInv = 1f - prevP
    val px = prevInv * prevInv * start.x + 2f * prevInv * prevP * control.x + prevP * prevP * end.x
    val py = prevInv * prevInv * start.y + 2f * prevInv * prevP * control.y + prevP * prevP * end.y

    // Luminous ember streak trailing the thrown wood log
    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(Color.Transparent, GameFireGold.copy(alpha = 0.58f)),
            start = Offset(px, py),
            end = Offset(x, y)
        ),
        start = Offset(px, py),
        end = Offset(x, y),
        strokeWidth = 3.0f,
        cap = StrokeCap.Round
    )

    val arcScale = 1f + 0.18f * sin(progress * PI.toFloat())
    val spinDeg = if (fromLeft) (-18f + progress * 460f) else (18f - progress * 460f)

    if (logSprite != null) {
        val drawW = (24f * density * arcScale * 0.42f).coerceIn(22f, 32f)
        val drawH = drawW * (logSprite.height.toFloat() / logSprite.width.coerceAtLeast(1).toFloat())
        rotate(degrees = spinDeg, pivot = Offset(x, y)) {
            drawImage(
                image = logSprite,
                dstOffset = IntOffset((x - drawW / 2f).roundToInt(), (y - drawH / 2f).roundToInt()),
                dstSize = IntSize(drawW.roundToInt(), drawH.roundToInt())
            )
        }
    } else {
        drawRealisticLog(
            center = Offset(x, y),
            length = 24f * arcScale,
            thickness = 8f * arcScale,
            angleDeg = spinDeg,
            lit = 0.72f
        )
    }
}

private fun DrawScope.drawRealisticLightningBolt(bolt: LightningState) {
    if (bolt.points.size < 2 || bolt.alpha <= 0.01f) return
    val mainPath = Path().apply {
        val first = bolt.points.first()
        moveTo(size.width * first.x, size.height * first.y)
        bolt.points.drop(1).forEach { pt ->
            lineTo(size.width * pt.x, size.height * pt.y)
        }
    }
    drawPath(
        path = mainPath,
        color = GameBoltGlow.copy(alpha = bolt.alpha * 0.28f),
        style = Stroke(width = 16f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = mainPath,
        color = GameBoltGlow.copy(alpha = bolt.alpha * 0.66f),
        style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = mainPath,
        color = GameBoltCore.copy(alpha = bolt.alpha),
        style = Stroke(width = 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    bolt.branches.forEach { br ->
        if (br.size >= 2) {
            val bPath = Path().apply {
                moveTo(size.width * br.first().x, size.height * br.first().y)
                br.drop(1).forEach { pt -> lineTo(size.width * pt.x, size.height * pt.y) }
            }
            drawPath(
                path = bPath,
                color = GameBoltGlow.copy(alpha = bolt.alpha * 0.42f),
                style = Stroke(width = 4.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = bPath,
                color = GameBoltCore.copy(alpha = bolt.alpha * 0.88f),
                style = Stroke(width = 1.3f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }

    val impact = bolt.points.last()
    val impactPos = Offset(size.width * impact.x, size.height * impact.y)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                GameBoltCore.copy(alpha = bolt.alpha * 0.92f),
                GameBoltGlow.copy(alpha = bolt.alpha * 0.40f),
                Color.Transparent
            ),
            center = impactPos,
            radius = 28f
        ),
        radius = 28f,
        center = impactPos
    )
}
