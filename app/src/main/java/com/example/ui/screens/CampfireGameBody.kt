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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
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
    val tint: Int // 0 = white, 1 = warm gold, 2 = pale blue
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
    val duration: Float = 0.56f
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

// Painterly twilight-lake campfire illustration palette
private val TwilightSkyZenith = Color(0xFF2B2070)
private val TwilightSkyUpper = Color(0xFF6E37C4)
private val TwilightSkyMid = Color(0xFFD656D6)
private val TwilightSkyLower = Color(0xFFF69AE2)
private val TwilightSkyHorizon = Color(0xFFFCE2F8)
private val StormSkyTint = Color(0xFF151034)
private val MountainFarColor = Color(0xFF887AC8)
private val MountainMainTop = Color(0xFF5363B0)
private val MountainMainBot = Color(0xFF7773BE)
private val MountainHighlight = Color(0xFF8E9BE0)
private val MountainShadow = Color(0xFF39458B)
private val ForestMidColor = Color(0xFF475096)
private val ForestDarkColor = Color(0xFF282E69)
private val BushTealLight = Color(0xFF6EA3BD)
private val BushTealDark = Color(0xFF3C5F88)
private val CanopyDark = Color(0xFF171A47)
private val CanopyMid = Color(0xFF242964)
private val CanopyRim = Color(0xFF4B4796)
private val LakeTopColor = Color(0xFF53539D)
private val LakeMidColor = Color(0xFF7B73BF)
private val LakeShoreColor = Color(0xFF9C84CA)
private val ShoreSandLight = Color(0xFF946E8C)
private val ShoreSandMid = Color(0xFF5E436E)
private val ShoreSandDark = Color(0xFF2C2045)
private val GameWoodChar = Color(0xFF3A1A14)
private val GameWoodDark = Color(0xFF5F2B20)
private val GameWoodMid = Color(0xFF8C452C)
private val GameWoodLight = Color(0xFFC86F48)
private val GameWoodCut = Color(0xFFF2BE8C)
private val IronDark = Color(0xFF2D315E)
private val IronHighlight = Color(0xFFA5B4FC)
private val RopeColor = Color(0xFFD9A773)
private val StoneDark = Color(0xFF352F59)
private val StoneMid = Color(0xFF584E82)
private val GameFireDeep = Color(0xFFE84A0C)
private val GameFireMid = Color(0xFFFF8C1A)
private val GameFireGold = Color(0xFFFFE14D)
private val GameFireCore = Color(0xFFFFFCE6)
private val GameBoltCore = Color(0xFFFFFFFF)
private val GameBoltGlow = Color(0xFFC4B5FD)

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
    val splashes = remember(keyNonce) { mutableStateListOf<RainSplash>() }
    var activeLightning by remember(keyNonce) { mutableStateOf<LightningState?>(null) }

    val stars = remember {
        val rng = Random(2026)
        List(54) { i ->
            StarSpec(
                nx = rng.nextFloat().coerceIn(0.02f, 0.98f),
                ny = rng.nextFloat().coerceIn(0.04f, 0.64f),
                radius = if (i % 9 == 0) 1.85f else rng.nextFloat() * 1.05f + 0.45f,
                phase = rng.nextFloat() * 6.28f,
                speed = rng.nextFloat() * 2.1f + 0.9f,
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

    fun spawnBurstSparks(count: Int, isSmoke: Boolean) {
        repeat(count) {
            val angle = Random.nextFloat() * PI.toFloat() - PI.toFloat()
            val speed = if (isSmoke) Random.nextFloat() * 0.065f + 0.045f else Random.nextFloat() * 0.21f + 0.09f
            sparks.add(
                FireSpark(
                    nx = 0.25f + (Random.nextFloat() - 0.5f) * 0.045f,
                    ny = 0.80f + (Random.nextFloat() - 0.5f) * 0.03f,
                    vx = cos(angle) * speed * (if (isSmoke) 0.4f else 0.62f),
                    vy = -kotlin.math.abs(sin(angle) * speed) - (if (isSmoke) 0.08f else 0.15f),
                    life = 0f,
                    maxLife = if (isSmoke) Random.nextFloat() * 0.7f + 0.7f else Random.nextFloat() * 0.5f + 0.45f,
                    radius = if (isSmoke) Random.nextFloat() * 6f + 5f else Random.nextFloat() * 1.9f + 1.0f,
                    isSmoke = isSmoke
                )
            )
        }
    }

    fun triggerLightningStrike() {
        val pts = mutableListOf<Offset>()
        val segments = 9
        val startX = 0.28f + (Random.nextFloat() - 0.5f) * 0.08f
        val endX = 0.25f
        val startY = 0.03f
        val endY = 0.81f
        for (i in 0..segments) {
            val t = i.toFloat() / segments
            val jitter = if (i == 0 || i == segments) 0f else (Random.nextFloat() - 0.5f) * 0.068f
            pts.add(Offset(startX + (endX - startX) * t + jitter, startY + (endY - startY) * t))
        }
        val b1 = pts[3]
        val b2 = pts[5]
        val branch1 = listOf(
            b1,
            Offset(b1.x + 0.042f, b1.y + 0.08f),
            Offset(b1.x + 0.072f, b1.y + 0.16f)
        )
        val branch2 = listOf(
            b2,
            Offset(b2.x - 0.036f, b2.y + 0.07f),
            Offset(b2.x - 0.058f, b2.y + 0.13f)
        )
        activeLightning = LightningState(points = pts, branches = listOf(branch1, branch2), alpha = 1f)
        skyFlash = 0.82f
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
            feedbackText = "Chính xác! Bắn củi tiếp lửa (+22%)"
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
                spawnBurstSparks(count = 12, isSmoke = true)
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

                val targetRain = if (hasStartedRain && phase == CampfirePhase.PLAYING) 1f else 0f
                rainIntensity += (targetRain - rainIntensity) * (dt * 3.5f).coerceAtMost(1f)

                if (rainIntensity > 0.02f) {
                    rainDrops.forEach { d ->
                        d.ny += d.speed * dt
                        d.nx -= d.speed * 0.22f * dt
                        if (d.ny > 0.87f) {
                            if (d.near && splashes.size < 16 && Random.nextFloat() < 0.35f) {
                                splashes.add(RainSplash(nx = d.nx.coerceIn(0.04f, 0.96f), ny = 0.86f + Random.nextFloat() * 0.04f, life = 0f))
                            }
                            d.ny = -0.05f
                            d.nx = Random.nextFloat() * 1.18f
                        }
                        if (d.nx < -0.05f) d.nx += 1.18f
                    }
                    // Subtle steam wisps rising when rain hits the hot fire
                    if (fireLevel > 15f && Random.nextFloat() < dt * 2.2f * rainIntensity) {
                        sparks.add(
                            FireSpark(
                                nx = 0.25f + (Random.nextFloat() - 0.5f) * 0.045f,
                                ny = 0.75f,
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
                    }
                } else if (phase == CampfirePhase.WON) {
                    fireLevel += (100f - fireLevel) * (dt * 2.5f).coerceAtMost(1f)
                }

                if (catapultKick > 0f) catapultKick = (catapultKick - dt * 2.8f).coerceAtLeast(0f)
                if (fireSurge > 0f) fireSurge = (fireSurge - dt * 2.2f).coerceAtLeast(0f)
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
                            spawnBurstSparks(count = 14, isSmoke = false)
                        }
                    }
                }

                if (fireLevel > 10f && Random.nextFloat() < dt * (2.6f + fireLevel * 0.065f)) {
                    sparks.add(
                        FireSpark(
                            nx = 0.25f + (Random.nextFloat() - 0.5f) * 0.04f,
                            ny = 0.79f,
                            vx = (Random.nextFloat() - 0.5f) * 0.036f,
                            vy = -(Random.nextFloat() * 0.13f + 0.09f),
                            life = 0f,
                            maxLife = Random.nextFloat() * 0.65f + 0.55f,
                            radius = Random.nextFloat() * 1.5f + 0.9f,
                            isSmoke = false
                        )
                    )
                } else if (fireLevel <= 20f && Random.nextFloat() < dt * 4.2f) {
                    sparks.add(
                        FireSpark(
                            nx = 0.25f + (Random.nextFloat() - 0.5f) * 0.035f,
                            ny = 0.80f,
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
                        p.nx += p.vx * dt + if (p.isSmoke) sin(timeSec * 2.8f + p.life * 4f) * 0.012f * dt else 0f
                        p.ny += p.vy * dt
                        if (!p.isSmoke) p.vy += 0.045f * dt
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
            .verticalScrollIfNeeded(scrollState),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Slim HUD: Fire level meter + Rain badge + Progress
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
                color = fireBadgeColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, fireBadgeColor.copy(alpha = 0.4f)),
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

            if (hasStartedRain && phase == CampfirePhase.PLAYING) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF38BDF8).copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.42f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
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
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                )
            }
        }

        // Painterly Twilight Lakeside Stage (Hand-painted backdrop + live animated Canvas)
        val stageShakeX = if (screenShake > 0f) sin(timeSec * 68f) * 5.5f * screenShake else 0f
        val stageShakeY = if (screenShake > 0f) cos(timeSec * 60f) * 3.2f * screenShake else 0f
        val previewBackdropPainter = if (LocalInspectionMode.current) {
            painterResource(R.drawable.img_campfire_lake_bg_1798477351270)
        } else {
            null
        }
        Card(
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, Color(0xFF7C52C9)),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(204.dp)
                .testTag("campfire_game_stage")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(TwilightSkyZenith)
            ) {
                AsyncImage(
                    model = R.drawable.img_campfire_lake_bg_1798477351270,
                    contentDescription = "Bối cảnh hồ đêm sao",
                    placeholder = previewBackdropPainter,
                    error = previewBackdropPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = 1.04f
                            scaleY = 1.04f
                            translationX = stageShakeX
                            translationY = stageShakeY
                        }
                )

                Canvas(modifier = Modifier.fillMaxSize()) {
                    translate(left = stageShakeX, top = stageShakeY) {
                        drawTwilightAtmosphereOverlay(
                            timeSec = timeSec,
                            stars = stars,
                            rainIntensity = rainIntensity,
                            skyFlash = skyFlash,
                            fireLevel = fireLevel,
                            fireSurge = fireSurge
                        )

                        // Left: Animated scaling campfire nestled on the open lakeside clearing
                        drawRealisticGameCampfire(
                            centerX = size.width * 0.25f,
                            groundY = size.height * 0.895f,
                            fireLevel = fireLevel,
                            fireSurge = fireSurge,
                            timeSec = timeSec
                        )

                        // Right: Painterly wooden catapult on the right sandy clearing
                        val fireLightOnCatapult = ((fireLevel / 100f) + fireSurge * 0.25f).coerceIn(0f, 1f)
                        drawRealisticWoodCatapult(
                            baseX = size.width * 0.79f,
                            groundY = size.height * 0.905f,
                            kick = catapultKick,
                            hasLoadedLog = phase == CampfirePhase.PLAYING && catapultKick < 0.25f,
                            fireGlow = fireLightOnCatapult
                        )

                        // Parabolic Flying Split-Wood Log from Right Catapult -> Left Campfire
                        flyingLogs.forEach { log ->
                            drawRealisticFlyingLog(
                                progress = log.progress.coerceIn(0f, 1f),
                                start = Offset(size.width * 0.77f, size.height * 0.77f),
                                control = Offset(size.width * 0.51f, size.height * 0.16f),
                                end = Offset(size.width * 0.25f, size.height * 0.83f)
                            )
                        }

                        // Rising glowing embers & soft lavender-tinted smoke plumes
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
                                            Color(0xFFE9D5FF).copy(alpha = alpha * 0.34f),
                                            Color(0xFFA78BFA).copy(alpha = alpha * 0.14f),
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
                                            GameFireGold.copy(alpha = alpha * 0.68f),
                                            Color.Transparent
                                        ),
                                        center = Offset(px, py),
                                        radius = p.radius * 2.2f
                                    ),
                                    radius = p.radius * 2.2f,
                                    center = Offset(px, py)
                                )
                            }
                        }

                        // Multi-depth Diagonal Twilight Rain + Lake & Shore Splashes
                        if (rainIntensity > 0.02f) {
                            rainDrops.forEach { d ->
                                val x1 = size.width * d.nx
                                val y1 = size.height * d.ny
                                val x2 = x1 - d.len * 0.23f
                                val y2 = y1 + d.len
                                drawLine(
                                    color = Color(0xFFE0E7FF).copy(alpha = d.alpha * rainIntensity),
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
                                val al = (1f - f) * 0.50f * rainIntensity
                                drawOval(
                                    color = Color(0xFFF5D0FE).copy(alpha = al),
                                    topLeft = Offset(sx - 2f - f * 5f, sy - 1f - f * 1.4f),
                                    size = Size(4f + f * 10f, 2f + f * 2.8f),
                                    style = Stroke(width = 0.9f)
                                )
                            }
                        }

                        // Multi-branched Forked Lightning
                        activeLightning?.let { bolt ->
                            drawRealisticLightningBolt(bolt)
                        }
                    }
                }

                // Compact Twilight-Glass Word Prompt Banner above Right Wood Catapult
                if (phase == CampfirePhase.PLAYING && currentItem != null) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 10.dp, end = 10.dp)
                            .widthIn(min = 112.dp, max = 180.dp)
                            .testTag("campfire_word_prompt_banner")
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xCC21184C),
                            border = BorderStroke(
                                1.dp,
                                if (feedbackIsError) Color(0xFFC4B5FD) else Color(0x99FDE68A)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0x2EFBBF24)
                                    ) {
                                        Text(
                                            text = if (currentItem.promptIsEnglish) "EN → VI" else "VI → EN",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFFDE68A),
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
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
                                                modifier = Modifier.size(16.dp)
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
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (currentItem.promptIsEnglish && config.showIpa && currentItem.word.ipa.isNotBlank()) {
                                    Text(
                                        text = currentItem.word.ipa,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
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
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = Color(0xFFFCD34D),
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .width(1.5.dp)
                                .height(8.dp)
                                .background(Color(0x77FBBF24))
                        )
                    }
                }

                // Compact Combo Pill Top-Left
                if (streak >= 2 && phase == CampfirePhase.PLAYING) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xCCF97316),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(top = 8.dp, start = 8.dp)
                    ) {
                        Text(
                            text = "x$streak",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        // Playing Input Deck OR Result Card
        if (phase == CampfirePhase.PLAYING && currentItem != null) {
            val statusMsg = feedbackText ?: if (!hasStartedRain) {
                "Gõ ký tự đầu tiên — trời sẽ đổ mưa làm lửa nhỏ dần"
            } else {
                if (currentItem.promptIsEnglish) "Gõ nghĩa tiếng Việt rồi bấm Bắn gỗ"
                else "Gõ từ tiếng Anh rồi bấm Bắn gỗ"
            }

            Surface(
                shape = MaterialTheme.shapes.small,
                color = when {
                    feedbackText != null && feedbackIsError -> Color(0xFF38BDF8).copy(alpha = 0.13f)
                    feedbackText != null -> successColor.copy(alpha = 0.13f)
                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = BorderStroke(
                    1.dp,
                    when {
                        feedbackText != null && feedbackIsError -> Color(0xFF38BDF8).copy(alpha = 0.42f)
                        feedbackText != null -> successColor.copy(alpha = 0.38f)
                        else -> MaterialTheme.colorScheme.outlineVariant
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (feedbackText != null && feedbackIsError) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(16.dp)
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
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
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
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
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
                    Text("Bắn gỗ", fontWeight = FontWeight.Bold)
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

        Spacer(modifier = Modifier.height(10.dp))
    }
}

private fun DrawScope.drawTwilightAtmosphereOverlay(
    timeSec: Float,
    stars: List<StarSpec>,
    rainIntensity: Float,
    skyFlash: Float,
    fireLevel: Float,
    fireSurge: Float
) {
    val w = size.width
    val h = size.height

    // Subtle live twinkling star glints layered gently over the painted sky
    stars.take(28).forEach { star ->
        val twinkle = 0.35f + 0.65f * sin(timeSec * star.speed + star.phase)
        val alpha = (twinkle * 0.72f * (1f - rainIntensity * 0.72f)).coerceIn(0f, 0.85f)
        if (alpha > 0.08f && star.ny < 0.44f && star.nx in 0.20f..0.82f) {
            val pos = Offset(w * star.nx, h * star.ny)
            val starColor = if (star.tint == 1) Color(0xFFFFFBEB) else Color(0xFFFFFFFF)
            if (star.radius > 1.45f) {
                val glintLen = star.radius * 2.8f * twinkle
                drawLine(
                    color = starColor.copy(alpha = alpha * 0.55f),
                    start = Offset(pos.x - glintLen, pos.y),
                    end = Offset(pos.x + glintLen, pos.y),
                    strokeWidth = 0.75f
                )
                drawLine(
                    color = starColor.copy(alpha = alpha * 0.55f),
                    start = Offset(pos.x, pos.y - glintLen),
                    end = Offset(pos.x, pos.y + glintLen),
                    strokeWidth = 0.75f
                )
            }
            drawCircle(color = starColor.copy(alpha = alpha), radius = star.radius * 0.85f, center = pos)
        }
    }

    // Dynamic storm darkening + drifting twilight storm clouds when rain starts
    if (rainIntensity > 0.02f) {
        drawRect(color = StormSkyTint.copy(alpha = 0.44f * rainIntensity))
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
                        Color(0xFF1A1442).copy(alpha = 0.72f * rainIntensity),
                        Color(0xFF2E2268).copy(alpha = 0.42f * rainIntensity),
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
                            Color(0xFFE9D5FF).copy(alpha = 0.42f * skyFlash),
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
        drawRect(color = Color(0xFFF3E8FF).copy(alpha = 0.30f * skyFlash))
    }

    // Dynamic warm firelight halo, shimmering lake reflection & sandy shore pool
    val warmth = ((fireLevel / 100f) + fireSurge * 0.22f).coerceIn(0f, 1.15f)
    if (warmth > 0.03f) {
        val flickerGlow = 0.92f + 0.08f * sin(timeSec * 12.4f)
        val fx = w * 0.25f

        // Shimmering water reflection on the painted lake behind the fire
        listOf(0.805f to 16f, 0.822f to 26f, 0.840f to 34f, 0.856f to 42f).forEach { (ny, rw) ->
            val jitter = sin(timeSec * 5.2f + ny * 40f) * 3f
            drawLine(
                color = GameFireGold.copy(alpha = 0.42f * warmth.coerceAtMost(1f) * flickerGlow),
                start = Offset(fx - rw * 0.5f + jitter, h * ny),
                end = Offset(fx + rw * 0.5f + jitter, h * ny),
                strokeWidth = 1.4f,
                cap = StrokeCap.Round
            )
        }

        // Warm atmospheric glow radiating from the flame
        val glowCenter = Offset(fx, h * 0.82f)
        val glowRadius = h * (0.34f + warmth * 0.44f) * flickerGlow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    GameFireGold.copy(alpha = 0.34f * warmth.coerceAtMost(1f)),
                    GameFireMid.copy(alpha = 0.14f * warmth.coerceAtMost(1f)),
                    Color.Transparent
                ),
                center = glowCenter,
                radius = glowRadius
            ),
            radius = glowRadius,
            center = glowCenter
        )

        // Luminous golden-buttercream firelight pool illuminating the painted sandy shore
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFF4B8).copy(alpha = 0.56f * warmth.coerceAtMost(1f) * flickerGlow),
                    GameFireGold.copy(alpha = 0.28f * warmth.coerceAtMost(1f)),
                    GameFireMid.copy(alpha = 0.10f * warmth.coerceAtMost(1f)),
                    Color.Transparent
                ),
                center = Offset(fx, h * 0.905f),
                radius = w * (0.28f + warmth * 0.16f)
            ),
            topLeft = Offset(0f, h * 0.83f),
            size = Size(w * 0.62f, h * 0.18f)
        )
    }
}

private fun DrawScope.drawRealisticGameCampfire(
    centerX: Float,
    groundY: Float,
    fireLevel: Float,
    fireSurge: Float,
    timeSec: Float
) {
    val norm = (fireLevel / 100f).coerceIn(0f, 1f)
    // Compact, painterly campfire proportions matching the lakeside illustration
    val scale = if (norm <= 0.01f) 0f else (0.28f + norm * 0.70f + fireSurge * 0.14f)
    val sway = sin(timeSec * 7.8f) * 2.6f + sin(timeSec * 13.7f) * 1.1f
    val flicker = 0.93f + 0.07f * sin(timeSec * 15.2f)

    // Ash pit dark shadow
    drawOval(
        color = Color(0xCC03050A),
        topLeft = Offset(centerX - 30f, groundY - 4f),
        size = Size(60f, 11f)
    )

    // Back hearth stones
    listOf(-22f to -3f, -10f to -5f, 10f to -5f, 22f to -3f).forEach { (dx, dy) ->
        drawCampfireStone(Offset(centerX + dx, groundY + dy), 7.5f, 4.5f, norm)
    }

    // Glowing red-orange charcoal ember bed with pulsing nuggets
    if (norm > 0.02f) {
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    GameFireGold.copy(alpha = 0.75f * norm),
                    GameFireMid.copy(alpha = 0.65f * norm),
                    GameFireDeep.copy(alpha = 0.30f * norm),
                    Color.Transparent
                ),
                center = Offset(centerX, groundY - 1f),
                radius = 22f
            ),
            topLeft = Offset(centerX - 22f, groundY - 6f),
            size = Size(44f, 11f)
        )
        val coalPulse = 0.7f + 0.3f * sin(timeSec * 6.2f)
        listOf(-8f to -1f, -2f to 1f, 5f to -1f, 10f to 1f).forEach { (dx, dy) ->
            drawCircle(
                color = GameFireGold.copy(alpha = 0.85f * norm * coalPulse),
                radius = 2.0f,
                center = Offset(centerX + dx, groundY + dy)
            )
        }
    }

    // Back charred wooden log
    drawRealisticLog(center = Offset(centerX, groundY - 4f), length = 36f, thickness = 7.2f, angleDeg = 10f, lit = norm)

    // Organic multi-layered volumetric campfire flame
    if (scale > 0.01f) {
        val baseY = groundY - 4f
        val flameH = 56f * scale * flicker
        val flameW = 21f * scale

        // Left & right dancing side tongues
        if (norm >= 0.32f) {
            val sideFactor = ((norm - 0.28f) / 0.72f).coerceIn(0.25f, 1f)
            val leftWisp = sin(timeSec * 10.2f + 1.2f) * 2.2f
            val rightWisp = sin(timeSec * 9.6f + 2.7f) * 2.2f

            val leftPath = Path().apply {
                moveTo(centerX - flameW * 0.35f, baseY)
                cubicTo(
                    centerX - flameW * 1.30f, baseY - flameH * 0.25f,
                    centerX - flameW * 1.05f + leftWisp, baseY - flameH * 0.62f * sideFactor,
                    centerX - flameW * 0.45f + sway * 0.7f, baseY - flameH * 0.72f * sideFactor
                )
                quadraticTo(centerX - flameW * 0.14f, baseY - flameH * 0.32f, centerX - flameW * 0.05f, baseY)
                close()
            }
            drawPath(
                path = leftPath,
                brush = Brush.verticalGradient(
                    colors = listOf(GameFireGold.copy(alpha = 0.78f), GameFireMid, GameFireDeep),
                    startY = baseY - flameH * 0.75f,
                    endY = baseY
                )
            )

            val rightPath = Path().apply {
                moveTo(centerX + flameW * 0.35f, baseY)
                cubicTo(
                    centerX + flameW * 1.28f, baseY - flameH * 0.24f,
                    centerX + flameW * 1.02f + rightWisp, baseY - flameH * 0.58f * sideFactor,
                    centerX + flameW * 0.42f + sway * 0.65f, baseY - flameH * 0.68f * sideFactor
                )
                quadraticTo(centerX + flameW * 0.14f, baseY - flameH * 0.30f, centerX + flameW * 0.05f, baseY)
                close()
            }
            drawPath(
                path = rightPath,
                brush = Brush.verticalGradient(
                    colors = listOf(GameFireGold.copy(alpha = 0.78f), GameFireMid, GameFireDeep),
                    startY = baseY - flameH * 0.70f,
                    endY = baseY
                )
            )
        }

        // Main outer crimson-orange flame body (asymmetric organic curl)
        val outer = Path().apply {
            moveTo(centerX, baseY + 1.5f)
            cubicTo(
                centerX - flameW * 1.15f, baseY - flameH * 0.15f,
                centerX - flameW * 0.80f - sway * 0.25f, baseY - flameH * 0.62f,
                centerX + sway, baseY - flameH
            )
            cubicTo(
                centerX + flameW * 0.82f + sway * 0.2f, baseY - flameH * 0.58f,
                centerX + flameW * 1.12f, baseY - flameH * 0.14f,
                centerX, baseY + 1.5f
            )
            close()
        }
        drawPath(
            path = outer,
            brush = Brush.verticalGradient(
                colors = listOf(GameFireGold.copy(alpha = 0.92f), GameFireMid, GameFireDeep),
                startY = baseY - flameH,
                endY = baseY
            )
        )

        // Molten gold middle layer
        val mid = Path().apply {
            moveTo(centerX, baseY)
            cubicTo(
                centerX - flameW * 0.64f, baseY - flameH * 0.12f,
                centerX - flameW * 0.45f, baseY - flameH * 0.46f,
                centerX + sway * 0.58f, baseY - flameH * 0.72f
            )
            cubicTo(
                centerX + flameW * 0.45f, baseY - flameH * 0.46f,
                centerX + flameW * 0.64f, baseY - flameH * 0.12f,
                centerX, baseY
            )
            close()
        }
        drawPath(
            path = mid,
            brush = Brush.verticalGradient(
                colors = listOf(GameFireCore, GameFireGold, GameFireMid),
                startY = baseY - flameH * 0.72f,
                endY = baseY
            )
        )

        // White-hot incandescent heart core
        val core = Path().apply {
            moveTo(centerX, baseY - 1f)
            cubicTo(
                centerX - flameW * 0.30f, baseY - flameH * 0.10f,
                centerX - flameW * 0.19f, baseY - flameH * 0.28f,
                centerX + sway * 0.26f, baseY - flameH * 0.40f
            )
            cubicTo(
                centerX + flameW * 0.19f, baseY - flameH * 0.28f,
                centerX + flameW * 0.30f, baseY - flameH * 0.10f,
                centerX, baseY - 1f
            )
            close()
        }
        drawPath(path = core, color = GameFireCore.copy(alpha = 0.94f))

        // Detached flickering tip wisp when roaring
        if (norm > 0.55f) {
            val wispY = baseY - flameH - 4f - (sin(timeSec * 12f) * 2.5f)
            drawOval(
                color = GameFireGold.copy(alpha = 0.65f * ((norm - 0.5f) * 2f).coerceAtMost(1f)),
                topLeft = Offset(centerX + sway * 1.15f - 2.2f, wispY),
                size = Size(4.4f, 6.5f)
            )
        }
    } else {
        // Smoldering residual embers when extinguished
        drawCircle(color = GameFireDeep.copy(alpha = 0.35f), radius = 2.4f, center = Offset(centerX - 4f, groundY - 2f))
        drawCircle(color = GameFireMid.copy(alpha = 0.22f), radius = 1.8f, center = Offset(centerX + 4f, groundY - 2f))
    }

    // Two front crossed split-firewood logs
    drawRealisticLog(center = Offset(centerX - 3f, groundY), length = 42f, thickness = 7.8f, angleDeg = 16f, lit = norm)
    drawRealisticLog(center = Offset(centerX + 3f, groundY), length = 42f, thickness = 7.8f, angleDeg = -17f, lit = norm)

    // Front hearth ring stones grounding the campfire naturally
    listOf(-19f to 4f, -7f to 5.5f, 7f to 5.5f, 19f to 4f).forEach { (dx, dy) ->
        drawCampfireStone(Offset(centerX + dx, groundY + dy), 8.2f, 4.6f, norm)
    }
}

private fun DrawScope.drawCampfireStone(center: Offset, w: Float, h: Float, fireLit: Float) {
    drawOval(
        brush = Brush.verticalGradient(
            colors = listOf(StoneMid, StoneDark),
            startY = center.y - h / 2f,
            endY = center.y + h / 2f
        ),
        topLeft = Offset(center.x - w / 2f, center.y - h / 2f),
        size = Size(w, h)
    )
    if (fireLit > 0.05f) {
        drawArc(
            color = GameFireMid.copy(alpha = 0.38f * fireLit),
            startAngle = 200f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(center.x - w / 2f + 0.8f, center.y - h / 2f + 0.5f),
            size = Size(w - 1.6f, h - 1f),
            style = Stroke(width = 1.1f, cap = StrokeCap.Round)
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
        // Bark striation lines
        drawLine(
            color = GameWoodChar.copy(alpha = 0.55f),
            start = Offset(left + 4f, top + thickness * 0.42f),
            end = Offset(left + length * 0.65f, top + thickness * 0.46f),
            strokeWidth = 0.9f
        )
        drawLine(
            color = GameWoodChar.copy(alpha = 0.45f),
            start = Offset(left + length * 0.25f, top + thickness * 0.72f),
            end = Offset(left + length - 6f, top + thickness * 0.68f),
            strokeWidth = 0.8f
        )
        // Warm firelight top highlight
        if (lit > 0.05f) {
            drawLine(
                color = GameFireGold.copy(alpha = 0.52f * lit),
                start = Offset(left + 4f, top + 1.0f),
                end = Offset(left + length - 5f, top + 1.0f),
                strokeWidth = 1.2f,
                cap = StrokeCap.Round
            )
        }
        // Cut wood cross-section with growth ring
        val endLeft = left + length - thickness * 0.68f
        drawOval(
            color = GameWoodCut,
            topLeft = Offset(endLeft, top + 0.7f),
            size = Size(thickness * 0.64f, thickness - 1.4f)
        )
        drawOval(
            color = GameWoodMid.copy(alpha = 0.55f),
            topLeft = Offset(endLeft + thickness * 0.16f, top + thickness * 0.24f),
            size = Size(thickness * 0.32f, thickness * 0.52f),
            style = Stroke(width = 0.7f)
        )
    }
}

private fun DrawScope.drawRealisticWoodCatapult(
    baseX: Float,
    groundY: Float,
    kick: Float,
    hasLoadedLog: Boolean,
    fireGlow: Float
) {
    // Compact realistic proportions (~0.70x)
    drawOval(
        color = Color(0xBB03050A),
        topLeft = Offset(baseX - 30f, groundY - 3f),
        size = Size(60f, 8.5f)
    )

    val armAngleDeg = 35f - (84f * sin(kick * PI.toFloat()).coerceIn(0f, 1f))
    val pivot = Offset(baseX - 4f, groundY - 9f)

    // Throwing arm + rope lashings + spoon cup + loaded split log
    rotate(degrees = armAngleDeg, pivot = pivot) {
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(GameWoodDark, GameWoodLight, GameWoodMid),
                startX = pivot.x - 3f,
                endX = pivot.x + 3f
            ),
            topLeft = Offset(pivot.x - 2.6f, pivot.y - 38f),
            size = Size(5.2f, 41f),
            cornerRadius = CornerRadius(2f, 2f)
        )
        // Firelight rim on left edge of arm
        if (fireGlow > 0.05f) {
            drawLine(
                color = GameFireGold.copy(alpha = 0.32f * fireGlow),
                start = Offset(pivot.x - 2.4f, pivot.y - 36f),
                end = Offset(pivot.x - 2.4f, pivot.y - 6f),
                strokeWidth = 1.0f
            )
        }
        // Rope lashing wraps near spoon
        drawLine(color = RopeColor, start = Offset(pivot.x - 3.2f, pivot.y - 34f), end = Offset(pivot.x + 3.2f, pivot.y - 34f), strokeWidth = 1.5f)
        drawLine(color = RopeColor, start = Offset(pivot.x - 3.2f, pivot.y - 31.5f), end = Offset(pivot.x + 3.2f, pivot.y - 31.5f), strokeWidth = 1.5f)

        // Curved wooden throwing cradle
        val cup = Path().apply {
            moveTo(pivot.x - 9.5f, pivot.y - 42f)
            quadraticTo(pivot.x, pivot.y - 36f, pivot.x + 9.5f, pivot.y - 42f)
            lineTo(pivot.x + 7.5f, pivot.y - 37.5f)
            quadraticTo(pivot.x, pivot.y - 33f, pivot.x - 7.5f, pivot.y - 37.5f)
            close()
        }
        drawPath(cup, color = GameWoodDark)

        if (hasLoadedLog) {
            drawRealisticLog(
                center = Offset(pivot.x, pivot.y - 43.5f),
                length = 19f,
                thickness = 5.6f,
                angleDeg = -8f,
                lit = 0.25f + fireGlow * 0.2f
            )
        }
    }

    // Timber A-frame + diagonal reinforcement brace
    val framePath = Path().apply {
        moveTo(baseX - 17f, groundY - 4f)
        lineTo(baseX - 6f, groundY - 24f)
        lineTo(baseX + 12f, groundY - 4f)
    }
    drawPath(
        path = framePath,
        color = GameWoodMid,
        style = Stroke(width = 4.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Left-edge firelight glint on frame
    if (fireGlow > 0.05f) {
        drawLine(
            color = GameFireGold.copy(alpha = 0.35f * fireGlow),
            start = Offset(baseX - 17.5f, groundY - 5f),
            end = Offset(baseX - 6.5f, groundY - 24f),
            strokeWidth = 1.1f
        )
    }
    // Crossbar stopper pad
    drawLine(
        color = RopeColor,
        start = Offset(baseX - 10f, groundY - 22f),
        end = Offset(baseX - 2f, groundY - 22f),
        strokeWidth = 3.2f,
        cap = StrokeCap.Round
    )

    // Heavy timber chassis beam with iron end-brackets
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(GameWoodLight, GameWoodDark),
            startY = groundY - 8f,
            endY = groundY - 1f
        ),
        topLeft = Offset(baseX - 25f, groundY - 8f),
        size = Size(50f, 6.8f),
        cornerRadius = CornerRadius(2.5f, 2.5f)
    )
    drawRect(color = IronDark, topLeft = Offset(baseX - 25f, groundY - 8f), size = Size(4f, 6.8f))
    drawRect(color = IronDark, topLeft = Offset(baseX + 21f, groundY - 8f), size = Size(4f, 6.8f))

    // Twisted torsion rope coil at axle
    drawCircle(color = RopeColor, radius = 4.2f, center = pivot)
    drawCircle(color = IronDark, radius = 2.1f, center = pivot)
    drawCircle(color = IronHighlight, radius = 0.9f, center = Offset(pivot.x - 0.5f, pivot.y - 0.5f))

    // Two detailed spoked wooden wheels with iron rims
    listOf(baseX - 16.5f, baseX + 15.5f).forEach { wx ->
        val wy = groundY - 1.5f
        val r = 6.6f
        drawCircle(color = IronDark, radius = r, center = Offset(wx, wy))
        drawCircle(color = GameWoodMid, radius = r - 1.1f, center = Offset(wx, wy))
        drawCircle(color = ShoreSandDark, radius = r - 2.6f, center = Offset(wx, wy))
        for (a in 0 until 6) {
            val rad = (a * 60.0) * PI / 180.0
            drawLine(
                color = GameWoodCut,
                start = Offset(wx, wy),
                end = Offset(wx + cos(rad).toFloat() * (r - 2.2f), wy + sin(rad).toFloat() * (r - 2.2f)),
                strokeWidth = 1.0f
            )
        }
        drawCircle(color = IronHighlight, radius = 1.8f, center = Offset(wx, wy))
    }
}

private fun DrawScope.drawRealisticFlyingLog(
    progress: Float,
    start: Offset,
    control: Offset,
    end: Offset
) {
    val inv = 1f - progress
    val x = inv * inv * start.x + 2f * inv * progress * control.x + progress * progress * end.x
    val y = inv * inv * start.y + 2f * inv * progress * control.y + progress * progress * end.y

    val prevP = (progress - 0.07f).coerceAtLeast(0f)
    val prevInv = 1f - prevP
    val px = prevInv * prevInv * start.x + 2f * prevInv * prevP * control.x + prevP * prevP * end.x
    val py = prevInv * prevInv * start.y + 2f * prevInv * prevP * control.y + prevP * prevP * end.y
    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(Color.Transparent, GameFireGold.copy(alpha = 0.42f)),
            start = Offset(px, py),
            end = Offset(x, y)
        ),
        start = Offset(px, py),
        end = Offset(x, y),
        strokeWidth = 2.6f,
        cap = StrokeCap.Round
    )

    drawRealisticLog(
        center = Offset(x, y),
        length = 20f,
        thickness = 6.0f,
        angleDeg = -progress * 440f,
        lit = 0.70f
    )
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
    // Atmospheric blue-cyan halo + electric glow + sharp white plasma core
    drawPath(
        path = mainPath,
        color = GameBoltGlow.copy(alpha = bolt.alpha * 0.25f),
        style = Stroke(width = 16f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = mainPath,
        color = GameBoltGlow.copy(alpha = bolt.alpha * 0.62f),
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
                color = GameBoltGlow.copy(alpha = bolt.alpha * 0.40f),
                style = Stroke(width = 4.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = bPath,
                color = GameBoltCore.copy(alpha = bolt.alpha * 0.85f),
                style = Stroke(width = 1.3f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }

    // Impact plasma flash at the campfire
    val impact = bolt.points.last()
    val impactPos = Offset(size.width * impact.x, size.height * impact.y)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                GameBoltCore.copy(alpha = bolt.alpha * 0.90f),
                GameBoltGlow.copy(alpha = bolt.alpha * 0.35f),
                Color.Transparent
            ),
            center = impactPos,
            radius = 28f
        ),
        radius = 28f,
        center = impactPos
    )
}
