package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.PracticeConfig
import com.example.data.local.TestTarget
import com.example.data.local.WordEntity
import java.text.Normalizer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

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
    val bright: Boolean
)

private data class RainDrop(
    var nx: Float,
    var ny: Float,
    val len: Float,
    val speed: Float,
    val alpha: Float
)

private data class FlyingWoodLog(
    var progress: Float,
    val duration: Float = 0.54f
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
    val branch: List<Offset>,
    var alpha: Float
)

// Semantic night-sky & campfire palette (vivid across Light, Dark, and Monochrome themes)
private val NightSkyTop = Color(0xFF040814)
private val NightSkyMid = Color(0xFF0C1836)
private val NightSkyHorizon = Color(0xFF172B54)
private val StormSkyTint = Color(0xFF081020)
private val HillBackColor = Color(0xFF0A1429)
private val HillFrontColor = Color(0xFF070F1E)
private val GroundColor = Color(0xFF0E1624)
private val GameWoodDark = Color(0xFF472512)
private val GameWoodMid = Color(0xFF703E1F)
private val GameWoodLight = Color(0xFF9C5E35)
private val GameWoodCut = Color(0xFFD5A172)
private val GameFireDeep = Color(0xFFD92D00)
private val GameFireMid = Color(0xFFFF6D14)
private val GameFireGold = Color(0xFFFFBE2E)
private val GameFireCore = Color(0xFFFFF7CC)
private val GameBoltCore = Color(0xFFF0F9FF)
private val GameBoltGlow = Color(0xFF38BDF8)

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

    // For Vietnamese answers, also allow forgiving diacritic-less typing if user types quickly on EN keyboard
    if (item.promptIsEnglish) {
        val typedLoose = stripDiacriticsForLooseCheck(typed)
        if (typedLoose.length >= 2) {
            if (stripDiacriticsForLooseCheck(fullNorm) == typedLoose) return true
            if (variants.any { stripDiacriticsForLooseCheck(it) == typedLoose }) return true
        }
    }
    return false
}

private fun buildHintMask(answer: String): String {
    val firstVariant = answer.split(',', ';', '/').firstOrNull()?.trim().orEmpty().ifBlank { answer.trim() }
    val words = firstVariant.split(Regex("""\s+""")).filter { it.isNotBlank() }
    if (words.isEmpty()) return ""
    return words.joinToString(" ") { part ->
        if (part.length <= 1) part
        else part.first() + "_".repeat((part.length - 1).coerceAtMost(5))
    }
}

@Composable
fun CampfireGameBody(
    keyNonce: Int,
    config: PracticeConfig,
    words: List<WordEntity>,
    successColor: Color,
    onSpeak: (String) -> Unit,
    onRecordResult: (Long, Boolean) -> Unit,
    onWinCompleted: (correct: Int, total: Int) -> Unit,
    onRestart: () -> Unit,
    onDone: () -> Unit
) {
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
    var wrongOnCurrent by remember(keyNonce) { mutableIntStateOf(0) }

    var typedInput by remember(keyNonce) { mutableStateOf("") }
    var showHint by remember(keyNonce) { mutableStateOf(false) }
    var feedbackText by remember(keyNonce) { mutableStateOf<String?>(null) }
    var feedbackIsError by remember(keyNonce) { mutableStateOf(false) }

    // Real-time game physics & visual states
    var fireLevel by remember(keyNonce) { mutableFloatStateOf(58f) } // 0..100
    var hasStartedRain by remember(keyNonce) { mutableStateOf(false) }
    var rainIntensity by remember(keyNonce) { mutableFloatStateOf(0f) } // 0..1
    var timeSec by remember(keyNonce) { mutableFloatStateOf(0f) }
    var catapultKick by remember(keyNonce) { mutableFloatStateOf(0f) } // 0..1
    var fireSurge by remember(keyNonce) { mutableFloatStateOf(0f) } // 0..1
    var screenShake by remember(keyNonce) { mutableFloatStateOf(0f) } // 0..1
    var skyFlash by remember(keyNonce) { mutableFloatStateOf(0f) } // 0..1
    var winNotified by remember(keyNonce) { mutableStateOf(false) }

    val flyingLogs = remember(keyNonce) { mutableStateListOf<FlyingWoodLog>() }
    val sparks = remember(keyNonce) { mutableStateListOf<FireSpark>() }
    var activeLightning by remember(keyNonce) { mutableStateOf<LightningState?>(null) }

    val stars = remember {
        val rng = Random(2026)
        List(36) { i ->
            StarSpec(
                nx = rng.nextFloat().coerceIn(0.03f, 0.97f),
                ny = rng.nextFloat().coerceIn(0.05f, 0.62f),
                radius = if (i % 6 == 0) 2.3f else rng.nextFloat() * 1.4f + 0.7f,
                phase = rng.nextFloat() * 6.28f,
                speed = rng.nextFloat() * 2.2f + 1.1f,
                bright = i % 5 == 0
            )
        }
    }

    val rainDrops = remember {
        val rng = Random(4242)
        List(54) {
            RainDrop(
                nx = rng.nextFloat(),
                ny = rng.nextFloat(),
                len = rng.nextFloat() * 14f + 10f,
                speed = rng.nextFloat() * 0.85f + 1.05f,
                alpha = rng.nextFloat() * 0.35f + 0.32f
            )
        }
    }

    val currentItem = queue.firstOrNull()

    LaunchedEffect(currentItem?.word?.id, currentItem?.promptIsEnglish, keyNonce) {
        if (phase == CampfirePhase.PLAYING && currentItem != null && config.autoPlayVoice && currentItem.promptIsEnglish) {
            onSpeak(currentItem.word.english)
        }
    }

    fun spawnBurstSparks(count: Int, isSmoke: Boolean) {
        repeat(count) {
            val angle = Random.nextFloat() * PI.toFloat() - PI.toFloat()
            val speed = if (isSmoke) Random.nextFloat() * 0.08f + 0.05f else Random.nextFloat() * 0.24f + 0.12f
            sparks.add(
                FireSpark(
                    nx = 0.22f + (Random.nextFloat() - 0.5f) * 0.06f,
                    ny = 0.74f + (Random.nextFloat() - 0.5f) * 0.04f,
                    vx = cos(angle) * speed * (if (isSmoke) 0.45f else 0.7f),
                    vy = -kotlin.math.abs(sin(angle) * speed) - (if (isSmoke) 0.09f else 0.16f),
                    life = 0f,
                    maxLife = if (isSmoke) Random.nextFloat() * 0.7f + 0.7f else Random.nextFloat() * 0.55f + 0.45f,
                    radius = if (isSmoke) Random.nextFloat() * 8f + 6f else Random.nextFloat() * 2.8f + 1.5f,
                    isSmoke = isSmoke
                )
            )
        }
    }

    fun triggerLightningStrike() {
        val pts = mutableListOf<Offset>()
        val segments = 7
        val startX = 0.26f + (Random.nextFloat() - 0.5f) * 0.08f
        val endX = 0.22f
        val startY = 0.04f
        val endY = 0.75f
        for (i in 0..segments) {
            val t = i.toFloat() / segments
            val jitter = if (i == 0 || i == segments) 0f else (Random.nextFloat() - 0.5f) * 0.075f
            pts.add(Offset(startX + (endX - startX) * t + jitter, startY + (endY - startY) * t))
        }
        val branchOrigin = pts[3]
        val branch = listOf(
            branchOrigin,
            Offset(branchOrigin.x + 0.045f, branchOrigin.y + 0.09f),
            Offset(branchOrigin.x + 0.075f, branchOrigin.y + 0.17f)
        )
        activeLightning = LightningState(points = pts, branch = branch, alpha = 1f)
        skyFlash = 0.78f
        screenShake = 1f
        spawnBurstSparks(count = 10, isSmoke = true)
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
            onRecordResult(item.word.id, true)
            val nextSolved = solvedCount + 1
            solvedCount = nextSolved
            streak++
            if (streak > bestStreak) bestStreak = streak
            wrongOnCurrent = 0
            showHint = false
            typedInput = ""
            catapultKick = 1f
            flyingLogs.add(FlyingWoodLog(progress = 0f))
            feedbackIsError = false
            feedbackText = "Chính xác! Đang bắn củi tiếp lửa (+22%)"
            queue.removeAt(0)

            if (nextSolved >= targetTotal || queue.isEmpty()) {
                fireLevel = (fireLevel + 24f).coerceAtMost(100f)
                fireSurge = 1f
                phase = CampfirePhase.WON
                if (!winNotified) {
                    winNotified = true
                    onWinCompleted(nextSolved, targetTotal)
                }
            }
        } else {
            onRecordResult(item.word.id, false)
            wrongAttempts++
            wrongOnCurrent++
            streak = 0
            typedInput = ""
            triggerLightningStrike()
            val expected = if (item.promptIsEnglish) item.word.vietnamese else item.word.english
            fireLevel = (fireLevel - 20f).coerceAtLeast(0f)
            feedbackIsError = true
            feedbackText = if (wrongOnCurrent >= 2) {
                "Sét đánh! Đáp án: $expected"
            } else {
                "Sét đánh (-20% lửa)! Gợi ý: ${buildHintMask(expected)}"
            }
            if (fireLevel <= 0f) {
                fireLevel = 0f
                phase = CampfirePhase.LOST
                spawnBurstSparks(count = 14, isSmoke = true)
            }
        }
    }

    fun handleSkipWord() {
        if (phase != CampfirePhase.PLAYING || queue.size <= 1) return
        val current = queue.removeAt(0)
        queue.add(current)
        typedInput = ""
        showHint = false
        wrongOnCurrent = 0
        feedbackIsError = false
        feedbackText = "Đã chuyển từ này xuống cuối hàng"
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

                // Rain fade in/out
                val targetRain = if (hasStartedRain && phase == CampfirePhase.PLAYING) 1f else 0f
                rainIntensity += (targetRain - rainIntensity) * (dt * 3.5f).coerceAtMost(1f)

                if (rainIntensity > 0.02f) {
                    rainDrops.forEach { d ->
                        d.ny += d.speed * dt
                        d.nx -= d.speed * 0.22f * dt
                        if (d.ny > 0.88f) {
                            d.ny = -0.05f
                            d.nx = Random.nextFloat() * 1.15f
                        }
                        if (d.nx < -0.05f) d.nx += 1.15f
                    }
                }

                // Continuous fire drain while raining in active play
                if (phase == CampfirePhase.PLAYING && hasStartedRain) {
                    fireLevel = (fireLevel - 2.65f * dt).coerceAtLeast(0f)
                    if (fireLevel <= 0f) {
                        fireLevel = 0f
                        phase = CampfirePhase.LOST
                        spawnBurstSparks(count = 14, isSmoke = true)
                    }
                } else if (phase == CampfirePhase.WON) {
                    fireLevel += (100f - fireLevel) * (dt * 2.5f).coerceAtMost(1f)
                }

                // Catapult recoil & fire surge decay
                if (catapultKick > 0f) catapultKick = (catapultKick - dt * 2.8f).coerceAtLeast(0f)
                if (fireSurge > 0f) fireSurge = (fireSurge - dt * 2.2f).coerceAtLeast(0f)
                if (screenShake > 0f) screenShake = (screenShake - dt * 3.4f).coerceAtLeast(0f)
                if (skyFlash > 0f) skyFlash = (skyFlash - dt * 2.8f).coerceAtLeast(0f)

                activeLightning?.let { bolt ->
                    bolt.alpha = (bolt.alpha - dt * 2.2f).coerceAtLeast(0f)
                    if (bolt.alpha <= 0f) activeLightning = null
                }

                // Advance flying wood logs along parabola into the fire
                val logIter = flyingLogs.listIterator()
                while (logIter.hasNext()) {
                    val log = logIter.next()
                    log.progress += dt / log.duration
                    if (log.progress >= 1f) {
                        logIter.remove()
                        if (phase != CampfirePhase.LOST) {
                            fireLevel = (fireLevel + 22f).coerceAtMost(100f)
                            fireSurge = 1f
                            spawnBurstSparks(count = 16, isSmoke = false)
                        }
                    }
                }

                // Ambient embers when fire is burning, or rising smoke when low/out
                if (fireLevel > 12f && Random.nextFloat() < dt * (3f + fireLevel * 0.08f)) {
                    sparks.add(
                        FireSpark(
                            nx = 0.22f + (Random.nextFloat() - 0.5f) * 0.06f,
                            ny = 0.72f,
                            vx = (Random.nextFloat() - 0.5f) * 0.045f,
                            vy = -(Random.nextFloat() * 0.14f + 0.10f),
                            life = 0f,
                            maxLife = Random.nextFloat() * 0.7f + 0.55f,
                            radius = Random.nextFloat() * 2.2f + 1.2f,
                            isSmoke = false
                        )
                    )
                } else if (fireLevel <= 22f && Random.nextFloat() < dt * 5f) {
                    sparks.add(
                        FireSpark(
                            nx = 0.22f + (Random.nextFloat() - 0.5f) * 0.04f,
                            ny = 0.74f,
                            vx = (Random.nextFloat() - 0.5f) * 0.03f,
                            vy = -(Random.nextFloat() * 0.08f + 0.07f),
                            life = 0f,
                            maxLife = Random.nextFloat() * 0.9f + 0.8f,
                            radius = Random.nextFloat() * 7f + 6f,
                            isSmoke = true
                        )
                    )
                }

                // Update particles
                val pIter = sparks.listIterator()
                while (pIter.hasNext()) {
                    val p = pIter.next()
                    p.life += dt
                    if (p.life >= p.maxLife) {
                        pIter.remove()
                    } else {
                        p.nx += p.vx * dt
                        p.ny += p.vy * dt
                        if (!p.isSmoke) p.vy += 0.06f * dt
                    }
                }
            }
        }
    }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Compact HUD: Fire level meter + Rain status + Word progress
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val firePct = fireLevel.toInt().coerceIn(0, 100)
            val fireBadgeColor = when {
                firePct >= 55 -> Color(0xFFF97316)
                firePct >= 25 -> Color(0xFFEAB308)
                else -> Color(0xFFEF4444)
            }
            Surface(
                shape = CircleShape,
                color = fireBadgeColor.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, fireBadgeColor.copy(alpha = 0.45f)),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = "Độ lớn lửa",
                        tint = fireBadgeColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(7.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction = (fireLevel / 100f).coerceIn(0f, 1f))
                                .height(7.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFFEF4444), Color(0xFFF97316), Color(0xFFFACC15))
                                    )
                                )
                        )
                    }
                    Text(
                        text = "$firePct%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = fireBadgeColor
                    )
                }
            }

            if (hasStartedRain && phase == CampfirePhase.PLAYING) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF38BDF8).copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WaterDrop,
                            contentDescription = "Đang mưa",
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(15.dp)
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
                    text = "$solvedCount / $targetTotal từ",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        // Starry Night Stage: Campfire (Left) + Wood Catapult & Word Prompt Banner (Right)
        Card(
            shape = MaterialTheme.shapes.extraLarge,
            border = BorderStroke(1.25.dp, Color(0xFF283E6B)),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(258.dp)
                .testTag("campfire_game_stage")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val shakeX = if (screenShake > 0f) sin(timeSec * 65f) * 7f * screenShake else 0f
                    val shakeY = if (screenShake > 0f) cos(timeSec * 58f) * 4f * screenShake else 0f

                    translate(left = shakeX, top = shakeY) {
                        drawStarryNightBackdrop(
                            timeSec = timeSec,
                            stars = stars,
                            rainIntensity = rainIntensity,
                            skyFlash = skyFlash,
                            fireLevel = fireLevel,
                            fireSurge = fireSurge
                        )

                        // Left: Realistic scaling campfire + crossed logs
                        drawGameCampfire(
                            centerX = size.width * 0.22f,
                            groundY = size.height * 0.84f,
                            fireLevel = fireLevel,
                            fireSurge = fireSurge,
                            timeSec = timeSec
                        )

                        // Right: Wood Catapult / Launcher
                        drawWoodCatapult(
                            baseX = size.width * 0.79f,
                            groundY = size.height * 0.85f,
                            kick = catapultKick,
                            hasLoadedLog = phase == CampfirePhase.PLAYING && catapultKick < 0.25f
                        )

                        // Parabolic Flying Logs from Right Catapult -> Left Campfire
                        flyingLogs.forEach { log ->
                            drawFlyingLog(
                                progress = log.progress.coerceIn(0f, 1f),
                                start = Offset(size.width * 0.77f, size.height * 0.70f),
                                control = Offset(size.width * 0.50f, size.height * 0.14f),
                                end = Offset(size.width * 0.22f, size.height * 0.76f)
                            )
                        }

                        // Embers & Steam/Smoke particles
                        sparks.forEach { p ->
                            val frac = (p.life / p.maxLife).coerceIn(0f, 1f)
                            val alpha = (1f - frac).coerceIn(0f, 1f)
                            val px = size.width * p.nx
                            val py = size.height * p.ny
                            if (p.isSmoke) {
                                val r = p.radius * (1f + frac * 1.3f)
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            Color(0xFFCBD5E1).copy(alpha = alpha * 0.42f),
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
                                    color = if (frac < 0.4f) GameFireCore.copy(alpha = alpha)
                                    else GameFireGold.copy(alpha = alpha * 0.9f),
                                    radius = p.radius * (1f - frac * 0.4f),
                                    center = Offset(px, py)
                                )
                            }
                        }

                        // Diagonal Night Rain
                        if (rainIntensity > 0.02f) {
                            rainDrops.forEach { d ->
                                val x1 = size.width * d.nx
                                val y1 = size.height * d.ny
                                val x2 = x1 - d.len * 0.24f
                                val y2 = y1 + d.len
                                drawLine(
                                    color = Color(0xFFBAE6FD).copy(alpha = d.alpha * rainIntensity),
                                    start = Offset(x1, y1),
                                    end = Offset(x2, y2),
                                    strokeWidth = 1.4f,
                                    cap = StrokeCap.Round
                                )
                            }
                        }

                        // Jagged Lightning Strike onto Campfire
                        activeLightning?.let { bolt ->
                            drawLightningBolt(bolt)
                        }
                    }
                }

                // Word Prompt Banner mounted right above the Wood Launcher on the right
                if (phase == CampfirePhase.PLAYING && currentItem != null) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 18.dp, end = 12.dp)
                            .widthIn(min = 136.dp, max = 210.dp)
                            .testTag("campfire_word_prompt_banner")
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xCC0D1B38),
                            border = BorderStroke(
                                1.25.dp,
                                if (feedbackIsError) Color(0xFF38BDF8) else Color(0x99FBBF24)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0x33FBBF24)
                                    ) {
                                        Text(
                                            text = if (currentItem.promptIsEnglish) "EN → VI" else "VI → EN",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFFDE68A),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                    if (currentItem.promptIsEnglish) {
                                        IconButton(
                                            onClick = { onSpeak(currentItem.word.english) },
                                            modifier = Modifier.testTag("campfire_speak_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                                contentDescription = "Nghe phát âm",
                                                tint = Color(0xFFBAE6FD),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = if (currentItem.promptIsEnglish) {
                                        currentItem.word.english
                                    } else {
                                        currentItem.word.vietnamese
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (currentItem.promptIsEnglish && config.showIpa && currentItem.word.ipa.isNotBlank()) {
                                    Text(
                                        text = currentItem.word.ipa,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF93C5FD),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (showHint) {
                                    val expected = if (currentItem.promptIsEnglish) {
                                        currentItem.word.vietnamese
                                    } else {
                                        currentItem.word.english
                                    }
                                    Text(
                                        text = buildHintMask(expected),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFFCD34D),
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        // Pointer notch linking the prompt banner down to the wood launcher
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(10.dp)
                                .background(Color(0x88FBBF24))
                        )
                    }
                }

                // Combo badge top-left when on a streak
                if (streak >= 2 && phase == CampfirePhase.PLAYING) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xCCF97316),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(top = 12.dp, start = 12.dp)
                    ) {
                        Text(
                            text = "Combo x$streak",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Playing Input Deck OR Win/Loss Summary Card
        if (phase == CampfirePhase.PLAYING && currentItem != null) {
            // Subtle feedback / rain warning banner
            val statusMsg = feedbackText ?: if (!hasStartedRain) {
                "Gõ ký tự đầu tiên — trời sẽ đổ mưa và lửa bắt đầu nhỏ dần"
            } else {
                if (currentItem.promptIsEnglish) "Gõ nghĩa tiếng Việt rồi bấm Bắn gỗ"
                else "Gõ từ tiếng Anh rồi bấm Bắn gỗ"
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = when {
                    feedbackText != null && feedbackIsError -> Color(0xFF38BDF8).copy(alpha = 0.14f)
                    feedbackText != null -> successColor.copy(alpha = 0.14f)
                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = BorderStroke(
                    1.dp,
                    when {
                        feedbackText != null && feedbackIsError -> Color(0xFF38BDF8).copy(alpha = 0.45f)
                        feedbackText != null -> successColor.copy(alpha = 0.4f)
                        else -> MaterialTheme.colorScheme.outlineVariant
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (feedbackText != null && feedbackIsError) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = statusMsg,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (feedbackText != null) FontWeight.SemiBold else FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            OutlinedTextField(
                value = typedInput,
                onValueChange = { next ->
                    typedInput = next
                    if (!hasStartedRain && next.isNotEmpty()) {
                        hasStartedRain = true
                    }
                    if (feedbackText != null && next.length == 1) {
                        feedbackText = null
                        feedbackIsError = false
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
                    focusedBorderColor = Color(0xFFF97316)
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
                OutlinedButton(
                    onClick = { showHint = true },
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("campfire_hint_button")
                ) {
                    Icon(Icons.Rounded.Lightbulb, contentDescription = "Gợi ý", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Gợi ý", maxLines = 1)
                }

                if (queue.size > 1) {
                    OutlinedButton(
                        onClick = { handleSkipWord() },
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("campfire_skip_button")
                    ) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Đổi từ", modifier = Modifier.size(18.dp))
                    }
                }

                Button(
                    onClick = { handleSubmit() },
                    enabled = typedInput.isNotBlank(),
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFEA580C),
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("campfire_launch_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Bắn gỗ", fontWeight = FontWeight.Bold)
                }
            }
        } else {
            val isWon = phase == CampfirePhase.WON
            val totalTries = (solvedCount + wrongAttempts).coerceAtLeast(1)
            val accuracy = ((solvedCount * 100f) / totalTries).toInt().coerceIn(0, 100)

            AnimatedVisibility(visible = true, enter = fadeIn(), exit = fadeOut()) {
                Card(
                    shape = MaterialTheme.shapes.extraLarge,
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
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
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
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Text(
                            text = if (isWon) "Giữ lửa thành công!" else "Ngọn lửa đã tắt",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isWon) {
                                "Đã hoàn thành $solvedCount/$targetTotal từ • Chính xác $accuracy% • Combo tối đa x$bestStreak"
                            } else {
                                "Vượt qua $solvedCount/$targetTotal từ trước khi mưa dập tắt lửa"
                            },
                            style = MaterialTheme.typography.bodyMedium,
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
                                Text("Chơi lại")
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

        Spacer(modifier = Modifier.height(12.dp))
    }
}

private fun DrawScope.drawStarryNightBackdrop(
    timeSec: Float,
    stars: List<StarSpec>,
    rainIntensity: Float,
    skyFlash: Float,
    fireLevel: Float,
    fireSurge: Float
) {
    // Deep starry night sky gradient
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(NightSkyTop, NightSkyMid, NightSkyHorizon),
            startY = 0f,
            endY = size.height * 0.85f
        )
    )

    // Subtle darkening overlay when storm clouds gather
    if (rainIntensity > 0.02f) {
        drawRect(color = StormSkyTint.copy(alpha = 0.42f * rainIntensity))
    }

    // Crescent Moon (upper left-center)
    val moonCenter = Offset(size.width * 0.14f, size.height * 0.17f)
    val moonVis = (1f - rainIntensity * 0.55f).coerceIn(0.3f, 1f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x55FEF3C7).copy(alpha = 0.35f * moonVis), Color.Transparent),
            center = moonCenter,
            radius = 36f
        ),
        radius = 36f,
        center = moonCenter
    )
    drawCircle(
        color = Color(0xFFFEF9C3).copy(alpha = 0.92f * moonVis),
        radius = 12f,
        center = moonCenter
    )
    drawCircle(
        color = NightSkyTop,
        radius = 10.5f,
        center = Offset(moonCenter.x + 5.5f, moonCenter.y - 2.5f)
    )

    // Twinkling stars
    stars.forEach { star ->
        val twinkle = 0.45f + 0.55f * sin(timeSec * star.speed + star.phase)
        val alpha = (twinkle * (1f - rainIntensity * 0.55f)).coerceIn(0.12f, 1f)
        val pos = Offset(size.width * star.nx, size.height * star.ny)
        if (star.bright) {
            drawCircle(
                color = Color(0xFFDBEAFE).copy(alpha = alpha * 0.25f),
                radius = star.radius * 2.8f,
                center = pos
            )
        }
        drawCircle(
            color = if (star.bright) Color(0xFFFFFBEB).copy(alpha = alpha) else Color(0xFFCBD5E1).copy(alpha = alpha),
            radius = star.radius,
            center = pos
        )
    }

    // Storm clouds along top when raining
    if (rainIntensity > 0.03f) {
        val cloudAlpha = 0.72f * rainIntensity
        val drift = sin(timeSec * 0.6f) * 8f
        val cloudColor = Color(0xFF1E293B).copy(alpha = cloudAlpha)
        val puffs = listOf(
            Triple(0.14f, 0.07f, 44f),
            Triple(0.28f, 0.05f, 52f),
            Triple(0.45f, 0.08f, 48f),
            Triple(0.65f, 0.06f, 50f),
            Triple(0.84f, 0.08f, 46f)
        )
        puffs.forEach { (nx, ny, r) ->
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(cloudColor, Color.Transparent),
                    center = Offset(size.width * nx + drift, size.height * ny),
                    radius = r * 1.4f
                ),
                radius = r * 1.4f,
                center = Offset(size.width * nx + drift, size.height * ny)
            )
        }
    }

    // Lightning Sky Flash
    if (skyFlash > 0.01f) {
        drawRect(color = Color(0xFFBAE6FD).copy(alpha = 0.28f * skyFlash))
    }

    // Distant dark mountain/hill silhouettes
    val backHill = Path().apply {
        moveTo(0f, size.height * 0.78f)
        quadraticTo(size.width * 0.24f, size.height * 0.60f, size.width * 0.50f, size.height * 0.74f)
        quadraticTo(size.width * 0.76f, size.height * 0.62f, size.width, size.height * 0.76f)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(backHill, color = HillBackColor)

    val frontHill = Path().apply {
        moveTo(0f, size.height * 0.83f)
        quadraticTo(size.width * 0.35f, size.height * 0.75f, size.width * 0.72f, size.height * 0.81f)
        lineTo(size.width, size.height * 0.79f)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(frontHill, color = HillFrontColor)

    // Campfire Night Ground Strip
    drawRect(
        color = GroundColor,
        topLeft = Offset(0f, size.height * 0.83f),
        size = Size(size.width, size.height * 0.17f)
    )

    // Warm orange firelight cast onto ground & sky around left campfire
    val warmth = ((fireLevel / 100f) + fireSurge * 0.25f).coerceIn(0f, 1.15f)
    if (warmth > 0.04f) {
        val glowCenter = Offset(size.width * 0.22f, size.height * 0.76f)
        val glowRadius = size.height * (0.28f + warmth * 0.34f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    GameFireMid.copy(alpha = 0.34f * warmth.coerceAtMost(1f)),
                    GameFireDeep.copy(alpha = 0.12f * warmth.coerceAtMost(1f)),
                    Color.Transparent
                ),
                center = glowCenter,
                radius = glowRadius
            ),
            radius = glowRadius,
            center = glowCenter
        )
    }
}

private fun DrawScope.drawGameCampfire(
    centerX: Float,
    groundY: Float,
    fireLevel: Float,
    fireSurge: Float,
    timeSec: Float
) {
    val norm = (fireLevel / 100f).coerceIn(0f, 1f)
    val scale = if (norm <= 0.01f) 0f else (0.32f + norm * 0.88f + fireSurge * 0.18f)
    val sway = sin(timeSec * 8.5f) * 3.8f
    val flicker = 0.94f + 0.06f * sin(timeSec * 14f)

    // Ash bed shadow
    drawOval(
        color = Color(0xCC060911),
        topLeft = Offset(centerX - 38f, groundY - 5f),
        size = Size(76f, 14f)
    )

    // Glowing coal bed
    if (norm > 0.03f) {
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    GameFireMid.copy(alpha = 0.8f * norm),
                    GameFireDeep.copy(alpha = 0.35f * norm),
                    Color.Transparent
                ),
                center = Offset(centerX, groundY),
                radius = 30f
            ),
            topLeft = Offset(centerX - 30f, groundY - 8f),
            size = Size(60f, 16f)
        )
    }

    // Back wooden log
    drawGameLogPiece(center = Offset(centerX, groundY - 5f), length = 54f, thickness = 11f, angleDeg = 12f, lit = norm)

    // Dynamic multi-layer flame emerging behind front crossed logs
    if (scale > 0.01f) {
        val baseY = groundY - 5f
        val flameH = 82f * scale * flicker
        val flameW = 32f * scale

        // Optional side tongues at higher fire levels
        if (norm >= 0.48f) {
            val sideScale = ((norm - 0.42f) / 0.58f).coerceIn(0.2f, 1f)
            val leftTongue = Path().apply {
                moveTo(centerX - flameW * 0.4f, baseY)
                cubicTo(
                    centerX - flameW * 1.35f, baseY - flameH * 0.3f,
                    centerX - flameW * 1.15f + sway * 0.5f, baseY - flameH * 0.65f * sideScale,
                    centerX - flameW * 0.55f + sway * 0.8f, baseY - flameH * 0.72f * sideScale
                )
                quadraticTo(centerX - flameW * 0.2f, baseY - flameH * 0.32f, centerX - flameW * 0.08f, baseY)
                close()
            }
            drawPath(
                path = leftTongue,
                brush = Brush.verticalGradient(
                    colors = listOf(GameFireGold.copy(alpha = 0.85f), GameFireDeep),
                    startY = baseY - flameH * 0.75f,
                    endY = baseY
                )
            )

            val rightTongue = Path().apply {
                moveTo(centerX + flameW * 0.4f, baseY)
                cubicTo(
                    centerX + flameW * 1.35f, baseY - flameH * 0.28f,
                    centerX + flameW * 1.12f + sway * 0.45f, baseY - flameH * 0.62f * sideScale,
                    centerX + flameW * 0.52f + sway * 0.75f, baseY - flameH * 0.68f * sideScale
                )
                quadraticTo(centerX + flameW * 0.2f, baseY - flameH * 0.3f, centerX + flameW * 0.08f, baseY)
                close()
            }
            drawPath(
                path = rightTongue,
                brush = Brush.verticalGradient(
                    colors = listOf(GameFireGold.copy(alpha = 0.85f), GameFireDeep),
                    startY = baseY - flameH * 0.7f,
                    endY = baseY
                )
            )
        }

        // Main outer flame
        val outer = Path().apply {
            moveTo(centerX, baseY + 2f)
            cubicTo(
                centerX - flameW * 1.15f, baseY - flameH * 0.14f,
                centerX - flameW * 0.88f, baseY - flameH * 0.62f,
                centerX + sway, baseY - flameH
            )
            cubicTo(
                centerX + flameW * 0.88f, baseY - flameH * 0.62f,
                centerX + flameW * 1.15f, baseY - flameH * 0.14f,
                centerX, baseY + 2f
            )
            close()
        }
        drawPath(
            path = outer,
            brush = Brush.verticalGradient(
                colors = listOf(GameFireGold, GameFireMid, GameFireDeep),
                startY = baseY - flameH,
                endY = baseY
            )
        )

        // Bright inner flame
        val inner = Path().apply {
            moveTo(centerX, baseY)
            cubicTo(
                centerX - flameW * 0.65f, baseY - flameH * 0.12f,
                centerX - flameW * 0.48f, baseY - flameH * 0.45f,
                centerX + sway * 0.55f, baseY - flameH * 0.70f
            )
            cubicTo(
                centerX + flameW * 0.48f, baseY - flameH * 0.45f,
                centerX + flameW * 0.65f, baseY - flameH * 0.12f,
                centerX, baseY
            )
            close()
        }
        drawPath(
            path = inner,
            brush = Brush.verticalGradient(
                colors = listOf(GameFireCore, GameFireGold, GameFireMid),
                startY = baseY - flameH * 0.7f,
                endY = baseY
            )
        )

        // White-hot core
        val core = Path().apply {
            moveTo(centerX, baseY - 1f)
            cubicTo(
                centerX - flameW * 0.30f, baseY - flameH * 0.10f,
                centerX - flameW * 0.20f, baseY - flameH * 0.28f,
                centerX + sway * 0.25f, baseY - flameH * 0.40f
            )
            cubicTo(
                centerX + flameW * 0.20f, baseY - flameH * 0.28f,
                centerX + flameW * 0.30f, baseY - flameH * 0.10f,
                centerX, baseY - 1f
            )
            close()
        }
        drawPath(path = core, color = GameFireCore.copy(alpha = 0.92f))
    } else {
        // Extinguished glowing ember specks fading out
        drawCircle(color = GameFireDeep.copy(alpha = 0.35f), radius = 3.5f, center = Offset(centerX - 6f, groundY - 4f))
        drawCircle(color = GameFireMid.copy(alpha = 0.25f), radius = 2.5f, center = Offset(centerX + 5f, groundY - 3f))
    }

    // Two front crossed wooden logs
    drawGameLogPiece(center = Offset(centerX - 4f, groundY + 1f), length = 60f, thickness = 11.5f, angleDeg = 17f, lit = norm)
    drawGameLogPiece(center = Offset(centerX + 4f, groundY + 1f), length = 60f, thickness = 11.5f, angleDeg = -18f, lit = norm)
}

private fun DrawScope.drawGameLogPiece(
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
                colors = listOf(GameWoodLight, GameWoodMid, GameWoodDark),
                startY = top,
                endY = top + thickness
            ),
            topLeft = Offset(left, top),
            size = Size(length, thickness),
            cornerRadius = CornerRadius(thickness * 0.45f, thickness * 0.45f)
        )
        // Firelight rim highlight along top edge
        if (lit > 0.05f) {
            drawLine(
                color = GameFireGold.copy(alpha = 0.5f * lit),
                start = Offset(left + 6f, top + 1.4f),
                end = Offset(left + length - 6f, top + 1.4f),
                strokeWidth = 1.6f,
                cap = StrokeCap.Round
            )
        }
        // Cut wood cross-section end
        drawOval(
            color = GameWoodCut,
            topLeft = Offset(left + length - thickness * 0.72f, top + 1f),
            size = Size(thickness * 0.68f, thickness - 2f)
        )
    }
}

private fun DrawScope.drawWoodCatapult(
    baseX: Float,
    groundY: Float,
    kick: Float,
    hasLoadedLog: Boolean
) {
    // Ground shadow under catapult
    drawOval(
        color = Color(0xBB050811),
        topLeft = Offset(baseX - 44f, groundY - 4f),
        size = Size(88f, 12f)
    )

    // Catapult arm rotating forward when launching wood to the left
    // Rest angle: tilted right (+36 deg from vertical), launch angle: whips left (-46 deg)
    val armAngleDeg = 36f - (82f * sin(kick * PI.toFloat()).coerceIn(0f, 1f))
    val pivot = Offset(baseX - 6f, groundY - 12f)

    rotate(degrees = armAngleDeg, pivot = pivot) {
        // Long timber throwing beam
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(GameWoodDark, GameWoodLight, GameWoodMid),
                startX = pivot.x - 4f,
                endX = pivot.x + 4f
            ),
            topLeft = Offset(pivot.x - 4f, pivot.y - 54f),
            size = Size(8f, 58f),
            cornerRadius = CornerRadius(3f, 3f)
        )
        // Launcher bucket/cradle at top of arm
        drawRoundRect(
            color = GameWoodDark,
            topLeft = Offset(pivot.x - 13f, pivot.y - 60f),
            size = Size(26f, 10f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        // Loaded wood log resting inside the cradle
        if (hasLoadedLog) {
            drawGameLogPiece(
                center = Offset(pivot.x, pivot.y - 62f),
                length = 28f,
                thickness = 8.5f,
                angleDeg = -8f,
                lit = 0.25f
            )
        }
    }

    // Timber A-frame support structure
    val framePath = Path().apply {
        moveTo(baseX - 24f, groundY - 6f)
        lineTo(baseX - 8f, groundY - 34f)
        lineTo(baseX + 18f, groundY - 6f)
    }
    drawPath(
        path = framePath,
        color = GameWoodMid,
        style = Stroke(width = 6.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Horizontal heavy wooden chassis beam
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(GameWoodLight, GameWoodDark),
            startY = groundY - 11f,
            endY = groundY - 1f
        ),
        topLeft = Offset(baseX - 36f, groundY - 11f),
        size = Size(72f, 10f),
        cornerRadius = CornerRadius(4f, 4f)
    )

    // Two wooden wheels with iron hubs
    listOf(baseX - 24f, baseX + 22f).forEach { wx ->
        val wy = groundY - 2f
        drawCircle(color = GameWoodDark, radius = 9.5f, center = Offset(wx, wy))
        drawCircle(color = GameWoodCut, radius = 6.2f, center = Offset(wx, wy), style = Stroke(width = 1.6f))
        drawCircle(color = Color(0xFF94A3B8), radius = 2.6f, center = Offset(wx, wy))
    }

    // Axle bolt on pivot
    drawCircle(color = Color(0xFFCBD5E1), radius = 3.2f, center = pivot)
}

private fun DrawScope.drawFlyingLog(
    progress: Float,
    start: Offset,
    control: Offset,
    end: Offset
) {
    val inv = 1f - progress
    val x = inv * inv * start.x + 2f * inv * progress * control.x + progress * progress * end.x
    val y = inv * inv * start.y + 2f * inv * progress * control.y + progress * progress * end.y

    // Subtle warm motion trail behind flying log
    val prevP = (progress - 0.08f).coerceAtLeast(0f)
    val prevInv = 1f - prevP
    val px = prevInv * prevInv * start.x + 2f * prevInv * prevP * control.x + prevP * prevP * end.x
    val py = prevInv * prevInv * start.y + 2f * prevInv * prevP * control.y + prevP * prevP * end.y
    drawLine(
        color = GameFireGold.copy(alpha = 0.45f * (1f - progress * 0.3f)),
        start = Offset(px, py),
        end = Offset(x, y),
        strokeWidth = 4f,
        cap = StrokeCap.Round
    )

    drawGameLogPiece(
        center = Offset(x, y),
        length = 32f,
        thickness = 9.5f,
        angleDeg = -progress * 420f,
        lit = 0.65f
    )
}

private fun DrawScope.drawLightningBolt(bolt: LightningState) {
    if (bolt.points.size < 2 || bolt.alpha <= 0.01f) return
    val mainPath = Path().apply {
        val first = bolt.points.first()
        moveTo(size.width * first.x, size.height * first.y)
        bolt.points.drop(1).forEach { pt ->
            lineTo(size.width * pt.x, size.height * pt.y)
        }
    }
    // Outer electric blue glow
    drawPath(
        path = mainPath,
        color = GameBoltGlow.copy(alpha = bolt.alpha * 0.55f),
        style = Stroke(width = 11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Crisp incandescent white core
    drawPath(
        path = mainPath,
        color = GameBoltCore.copy(alpha = bolt.alpha),
        style = Stroke(width = 3.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    if (bolt.branch.size >= 2) {
        val bPath = Path().apply {
            val first = bolt.branch.first()
            moveTo(size.width * first.x, size.height * first.y)
            bolt.branch.drop(1).forEach { pt ->
                lineTo(size.width * pt.x, size.height * pt.y)
            }
        }
        drawPath(
            path = bPath,
            color = GameBoltGlow.copy(alpha = bolt.alpha * 0.45f),
            style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = bPath,
            color = GameBoltCore.copy(alpha = bolt.alpha * 0.85f),
            style = Stroke(width = 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }

    // Impact flash circle at campfire
    val impact = bolt.points.last()
    val impactPos = Offset(size.width * impact.x, size.height * impact.y)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                GameBoltCore.copy(alpha = bolt.alpha * 0.85f),
                GameBoltGlow.copy(alpha = bolt.alpha * 0.35f),
                Color.Transparent
            ),
            center = impactPos,
            radius = 36f
        ),
        radius = 36f,
        center = impactPos
    )
}
