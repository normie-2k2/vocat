package com.example.ui.components

import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.mascotTitleForLevel
import com.example.data.preferences.mascotXpToNextLevel
import com.example.ui.MascotCue
import com.example.ui.MascotCueType
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.SuccessGreenDark
import com.example.ui.theme.SuccessGreenLight
import com.example.ui.theme.WarningAmberDark
import com.example.ui.theme.WarningAmberLight
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private enum class MascotBehavior {
    IDLE,
    SLEEPING,
    WALKING,
    ZOOMIES,
    STALKING,
    JUMPING,
    FALLING,
    CLIMBING_WALL,
    ROLLING,
    STRETCHING,
    GROOMING,
    MEOWING,
    DRAGGED,
    EATING,
    CELEBRATING,
    PRACTICE_DOCKED
}

private enum class MascotExpression {
    HAPPY_SPARKLE,
    PURR_SMILE,
    PLEADING_EYES,
    CHILL_SLEEPY
}

private data class MascotParticle(
    val id: Long,
    val symbol: String,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float = 1f
)

private val DARK_MODE_INVERT_FILTER = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            -1f, 0f, 0f, 0f, 250f,
            0f, -1f, 0f, 0f, 250f,
            0f, 0f, -1f, 0f, 250f,
            0f, 0f, 0f, 1f, 0f
        )
    )
)

private class MascotAudioPlayer(
    private val soundPool: SoundPool?,
    private val meowSoundId: Int,
    private val purrSoundId: Int,
    private val chirpSoundId: Int
) {
    private var lastPlayedMs = 0L

    fun playMeow(volume: Float = 0.42f) {
        val now = System.currentTimeMillis()
        if (now - lastPlayedMs < 420L) return
        lastPlayedMs = now
        runCatching {
            val id = if (chirpSoundId != 0 && Random.nextBoolean()) chirpSoundId else meowSoundId
            if (id != 0) {
                val rate = 0.96f + Random.nextFloat() * 0.08f
                soundPool?.play(id, volume, volume, 1, 0, rate)
            }
        }
    }

    fun playChirp(volume: Float = 0.42f) {
        val now = System.currentTimeMillis()
        if (now - lastPlayedMs < 420L) return
        lastPlayedMs = now
        runCatching {
            val id = if (chirpSoundId != 0) chirpSoundId else meowSoundId
            if (id != 0) {
                soundPool?.play(id, volume, volume, 1, 0, 1.0f)
            }
        }
    }

    fun playPurr(volume: Float = 0.38f) {
        val now = System.currentTimeMillis()
        if (now - lastPlayedMs < 550L) return
        lastPlayedMs = now
        runCatching {
            if (purrSoundId != 0) {
                soundPool?.play(purrSoundId, volume, volume, 1, 0, 1.0f)
            }
        }
    }

    fun release() {
        runCatching { soundPool?.release() }
    }
}

@Composable
fun MascotOverlay(
    preferences: UserPreferences,
    isPracticeActive: Boolean,
    hasBottomNav: Boolean,
    topSafePaddingPx: Float,
    bottomSafePaddingPx: Float,
    mascotCue: MascotCue?,
    onClearCue: () -> Unit,
    onFeed: () -> Unit,
    onPet: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!preferences.mascotEnabled) return

    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val density = LocalDensity.current
    val perchRegistry = LocalMascotPerchRegistry.current
    val successColor = if (isDark) SuccessGreenDark else SuccessGreenLight
    val warningColor = if (isDark) WarningAmberDark else WarningAmberLight
    val errorColor = MaterialTheme.colorScheme.error

    val latestPracticeActive by rememberUpdatedState(isPracticeActive)
    val latestPreferences by rememberUpdatedState(preferences)
    val latestHasBottomNav by rememberUpdatedState(hasBottomNav)

    // Authentic cat meow, playful chirp & warm purr sounds from the reference video
    val audioPlayer = remember(context) {
        runCatching {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val pool = SoundPool.Builder()
                .setMaxStreams(2)
                .setAudioAttributes(attrs)
                .build()
            val meowId = pool.load(context, R.raw.mascot_meow, 1)
            val purrId = pool.load(context, R.raw.mascot_purr, 1)
            val chirpId = pool.load(context, R.raw.mascot_chirp, 1)
            MascotAudioPlayer(pool, meowId, purrId, chirpId)
        }.getOrElse {
            MascotAudioPlayer(null, 0, 0, 0)
        }
    }
    DisposableEffect(audioPlayer) {
        onDispose { audioPlayer.release() }
    }

    val catSizeDp = if (isPracticeActive) 56.dp else 78.dp
    val catSizePx = with(density) { catSizeDp.toPx() }
    val bottomNavPx = with(density) { if (hasBottomNav) 80.dp.toPx() else 12.dp.toPx() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .zIndex(50f)
    ) {
        val stageW = with(density) { maxWidth.toPx() }
        val stageH = with(density) { maxHeight.toPx() }
        val floorY = (stageH - bottomSafePaddingPx - bottomNavPx - catSizePx).coerceAtLeast(topSafePaddingPx)
        val topMinY = (topSafePaddingPx + with(density) { 6.dp.toPx() }).coerceAtLeast(0f)

        var posX by remember { mutableFloatStateOf((stageW * 0.72f).coerceIn(12f, (stageW - catSizePx - 12f).coerceAtLeast(12f))) }
        var posY by remember { mutableFloatStateOf(floorY) }
        var velX by remember { mutableFloatStateOf(0f) }
        var velY by remember { mutableFloatStateOf(0f) }
        var facingRight by remember { mutableStateOf(false) }
        var behavior by remember { mutableStateOf(MascotBehavior.IDLE) }
        var climbWallRight by remember { mutableStateOf(true) }
        var activeLedge by remember { mutableStateOf<Rect?>(null) }
        var stateTimer by remember { mutableFloatStateOf(1.6f) }
        var animPhase by remember { mutableFloatStateOf(0f) }
        var walkDistAccum by remember { mutableFloatStateOf(0f) }
        var idleVariant by remember { mutableIntStateOf(0) } // 0: front starry+blink, 1: side curious sit, 2: proud happy sit
        var squashX by remember { mutableFloatStateOf(1f) }
        var squashY by remember { mutableFloatStateOf(1f) }
        var dragTilt by remember { mutableFloatStateOf(0f) }
        var reactionHoldSec by remember { mutableFloatStateOf(0f) }
        var flipSpinDeg by remember { mutableFloatStateOf(0f) }
        var sleepParticleTimer by remember { mutableFloatStateOf(0f) }
        var zoomieParticleTimer by remember { mutableFloatStateOf(0f) }
        var actionParticleTimer by remember { mutableFloatStateOf(0f) }
        var startZoomiesAfterEat by remember { mutableStateOf(false) }
        var showCareCard by remember { mutableStateOf(false) }

        // Pending target for authentic cat crouch-stalk anticipation before pouncing!
        var stalkTargetX by remember { mutableFloatStateOf(0f) }
        var stalkTargetY by remember { mutableFloatStateOf(0f) }
        var stalkTargetLedge by remember { mutableStateOf<Rect?>(null) }
        var stalkLookUp by remember { mutableStateOf(false) }
        var stalkWithSound by remember { mutableStateOf(false) }

        var speechText by remember { mutableStateOf<String?>(null) }
        var speechExpireMs by remember { mutableLongStateOf(0L) }
        var expressionOverride by remember { mutableStateOf<MascotExpression?>(null) }
        var expressionExpireMs by remember { mutableLongStateOf(0L) }
        var lastIdleTalkMs by remember { mutableLongStateOf(0L) }
        var idleLineIdx by remember { mutableIntStateOf(0) }

        val particles = remember { mutableStateListOf<MascotParticle>() }

        fun spawnParticles(symbols: List<String>, count: Int = 5) {
            val baseX = posX + catSizePx * 0.5f
            val baseY = posY + catSizePx * 0.25f
            repeat(count) { i ->
                particles.add(
                    MascotParticle(
                        id = System.nanoTime() + i,
                        symbol = symbols[i % symbols.size],
                        x = baseX + Random.nextFloat() * 36f - 18f,
                        y = baseY + Random.nextFloat() * 14f - 7f,
                        vx = Random.nextFloat() * 90f - 45f,
                        vy = -(95f + Random.nextFloat() * 85f),
                        life = 1f
                    )
                )
            }
            while (particles.size > 24) {
                particles.removeAt(0)
            }
        }

        fun say(text: String, durationMs: Long = 2_700L, expr: MascotExpression? = null) {
            val now = System.currentTimeMillis()
            speechText = text
            speechExpireMs = now + durationMs
            if (expr != null) {
                expressionOverride = expr
                expressionExpireMs = now + durationMs
            }
        }

        fun launchJumpTo(targetX: Float, targetY: Float, targetLedge: Rect?) {
            val dx = targetX - posX
            val dy = targetY - posY
            val flightTime = (0.44f + (abs(dx) / 860f).coerceAtMost(0.28f))
            val gravity = 1950f
            velX = dx / flightTime
            velY = (dy - 0.5f * gravity * flightTime * flightTime) / flightTime
            facingRight = dx >= 0f
            activeLedge = targetLedge
            behavior = MascotBehavior.JUMPING
            squashX = 0.84f
            squashY = 1.22f
        }

        // Authentic real-cat anticipation: crouch + butt-wiggle before leaping!
        fun startStalkAndJumpTo(targetX: Float, targetY: Float, targetLedge: Rect?, withSound: Boolean = false) {
            stalkTargetX = targetX
            stalkTargetY = targetY
            stalkTargetLedge = targetLedge
            stalkLookUp = targetY < posY - 24f
            stalkWithSound = withSound
            facingRight = targetX >= posX
            velX = 0f
            velY = 0f
            behavior = MascotBehavior.STALKING
            stateTimer = 0.58f
            squashX = 1.12f
            squashY = 0.88f
        }

        fun triggerGrooming(withSound: Boolean) {
            showCareCard = false
            behavior = MascotBehavior.GROOMING
            velX = 0f
            velY = 0f
            stateTimer = 3.4f
            actionParticleTimer = 0.45f
            squashX = 1.05f
            squashY = 0.96f
            say("Liếm chân rửa mặt sạch sẽ học bài nào~ ♥", 2_600L, MascotExpression.PURR_SMILE)
            spawnParticles(listOf("♥", "✦"), 5)
            if (withSound && !latestPracticeActive) audioPlayer.playPurr()
        }

        fun triggerBellyRoll(withSound: Boolean) {
            showCareCard = false
            behavior = MascotBehavior.ROLLING
            velX = 0f
            velY = 0f
            stateTimer = 2.7f
            actionParticleTimer = 0.3f
            squashX = 1.12f
            squashY = 0.88f
            say("Gừ gừ~ Lăn ngửa bụng làm nũng nè! ♥", 2_500L, MascotExpression.HAPPY_SPARKLE)
            spawnParticles(listOf("♥", "★", "✦"), 6)
            if (withSound && !latestPracticeActive) audioPlayer.playPurr()
        }

        fun triggerStretchKnead(withSound: Boolean) {
            showCareCard = false
            behavior = MascotBehavior.STRETCHING
            velX = 0f
            velY = 0f
            stateTimer = 3.0f
            actionParticleTimer = 0.4f
            squashX = 1.16f
            squashY = 0.88f
            say("Vươn vai cào nhẹ thư giãn cái nào~ ^_^", 2_500L, MascotExpression.PURR_SMILE)
            spawnParticles(listOf("♥", "✦"), 5)
            if (withSound && !latestPracticeActive) audioPlayer.playPurr()
        }

        fun triggerPlayfulLeap(withSound: Boolean) {
            showCareCard = false
            val marginPx = with(density) { 10.dp.toPx() }
            val maxX = (stageW - catSizePx - marginPx).coerceAtLeast(marginPx)
            val ledges = perchRegistry?.snapshotVisibleLedges(
                stageWidth = stageW,
                stageHeight = stageH,
                topSafePx = topMinY + catSizePx * 0.65f,
                bottomSafePx = floorY + catSizePx * 0.85f
            ).orEmpty()
            val candidate = ledges.firstOrNull { abs((it.top - catSizePx + 6f) - posY) > 36f }
            if (candidate != null) {
                val tx = ((candidate.left + candidate.right) * 0.5f - catSizePx * 0.5f).coerceIn(marginPx, maxX)
                val ty = (candidate.top - catSizePx + 6f).coerceIn(topMinY, floorY)
                say("Lấy đà nhảy vồ lên ô luôn nè! ★", 2_200L, MascotExpression.HAPPY_SPARKLE)
                startStalkAndJumpTo(tx, ty, candidate, withSound = withSound)
            } else {
                val targetX = if (posX > stageW * 0.5f) (posX - 150f).coerceAtLeast(marginPx) else (posX + 150f).coerceAtMost(maxX)
                say("Lấy đà... Nhảy vồ tới đây nè! ★", 2_200L, MascotExpression.HAPPY_SPARKLE)
                startStalkAndJumpTo(targetX, (posY - 120f).coerceAtLeast(topMinY + 30f), null, withSound = withSound)
            }
        }

        // React to external cues (cheering right/wrong answers, word added, fed, level up, petted)
        LaunchedEffect(mascotCue?.id) {
            val cue = mascotCue ?: return@LaunchedEffect
            when (cue.type) {
                MascotCueType.CHEER_CORRECT -> {
                    say(cue.message, 2_200L, MascotExpression.PURR_SMILE)
                    squashX = 0.84f
                    squashY = 1.22f
                    reactionHoldSec = 0.9f
                    if (!latestPracticeActive) behavior = MascotBehavior.CELEBRATING
                    spawnParticles(listOf("★", "✦", "♥"), 5)
                }
                MascotCueType.ENCOURAGE_WRONG -> {
                    say(cue.message, 2_500L, MascotExpression.PLEADING_EYES)
                    squashX = 1.08f
                    squashY = 0.92f
                    reactionHoldSec = 0.8f
                }
                MascotCueType.SESSION_COMPLETE -> {
                    say(cue.message, 3_600L, MascotExpression.PURR_SMILE)
                    squashX = 0.82f
                    squashY = 1.25f
                    reactionHoldSec = 1.7f
                    behavior = MascotBehavior.CELEBRATING
                    spawnParticles(listOf("🐟", "★", "♥", "♪"), 9)
                    if (!latestPracticeActive) audioPlayer.playChirp()
                }
                MascotCueType.WORD_ADDED -> {
                    say(cue.message, 2_800L, MascotExpression.HAPPY_SPARKLE)
                    squashX = 0.86f
                    squashY = 1.18f
                    reactionHoldSec = 1.1f
                    if (!latestPracticeActive) behavior = MascotBehavior.MEOWING
                    stateTimer = 1.5f
                    spawnParticles(listOf("🐟", "♪", "✦"), 5)
                    if (!latestPracticeActive) audioPlayer.playChirp()
                }
                MascotCueType.FED -> {
                    say(cue.message, 2_800L, MascotExpression.PURR_SMILE)
                    squashX = 1.16f
                    squashY = 0.86f
                    reactionHoldSec = 1.2f
                    startZoomiesAfterEat = true
                    if (!latestPracticeActive) behavior = MascotBehavior.EATING
                    spawnParticles(listOf("♥", "🐟", "✦"), 7)
                    if (!latestPracticeActive) audioPlayer.playMeow()
                }
                MascotCueType.LEVEL_UP -> {
                    say(cue.message, 3_800L, MascotExpression.PURR_SMILE)
                    squashX = 0.80f
                    squashY = 1.28f
                    reactionHoldSec = 1.9f
                    startZoomiesAfterEat = true
                    if (!latestPracticeActive) behavior = MascotBehavior.CELEBRATING
                    spawnParticles(listOf("★", "✦", "♥", "🐟"), 10)
                    if (!latestPracticeActive) audioPlayer.playChirp()
                }
                MascotCueType.PETTED -> {
                    say(cue.message, 2_600L, MascotExpression.PURR_SMILE)
                    squashX = 1.14f
                    squashY = 0.88f
                    reactionHoldSec = 1.2f
                    if (!latestPracticeActive) {
                        when (Random.nextInt(3)) {
                            0 -> {
                                behavior = MascotBehavior.ROLLING
                                stateTimer = 2.6f
                            }
                            1 -> {
                                behavior = MascotBehavior.GROOMING
                                stateTimer = 3.2f
                            }
                            else -> {
                                behavior = MascotBehavior.STRETCHING
                                stateTimer = 2.7f
                            }
                        }
                        actionParticleTimer = 0.35f
                        audioPlayer.playPurr()
                    }
                    spawnParticles(listOf("♥", "✦", "♪"), 6)
                }
                MascotCueType.HUNGRY_REMINDER -> {
                    say(cue.message, 3_400L, MascotExpression.PLEADING_EYES)
                    squashX = 1.06f
                    squashY = 0.94f
                }
            }
            onClearCue()
        }

        // Keep mascot smoothly docked at top-right safe rail during active practice sessions
        LaunchedEffect(isPracticeActive, stageW, stageH) {
            if (isPracticeActive) {
                showCareCard = false
                behavior = MascotBehavior.PRACTICE_DOCKED
                activeLedge = null
                velX = 0f
                velY = 0f
                posX = (stageW - catSizePx - with(density) { 10.dp.toPx() }).coerceAtLeast(12f)
                posY = (topSafePaddingPx + with(density) { 4.dp.toPx() }).coerceAtLeast(0f)
                facingRight = false
            } else if (behavior == MascotBehavior.PRACTICE_DOCKED) {
                behavior = MascotBehavior.FALLING
                velX = -65f
                velY = 0f
                stateTimer = 1.2f
            }
        }

        // 60fps lifelike cat physics, 4-frame walk, crouch-stalk anticipation, grooming, climbing & particles
        LaunchedEffect(stageW, stageH, catSizePx, floorY) {
            var lastFrameNs = 0L
            val gravity = 1950f
            val marginPx = with(density) { 8.dp.toPx() }
            val maxX = (stageW - catSizePx - marginPx).coerceAtLeast(marginPx)

            while (true) {
                withFrameNanos { frameNs ->
                    if (lastFrameNs == 0L) {
                        lastFrameNs = frameNs
                        return@withFrameNanos
                    }
                    val dt = ((frameNs - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                    lastFrameNs = frameNs
                    animPhase += dt * 7.2f

                    // Recover squash & stretch smoothly
                    squashX += (1f - squashX) * (dt * 11f).coerceAtMost(1f)
                    squashY += (1f - squashY) * (dt * 11f).coerceAtMost(1f)
                    if (behavior != MascotBehavior.DRAGGED) {
                        dragTilt += (0f - dragTilt) * (dt * 10f).coerceAtMost(1f)
                    }
                    if (reactionHoldSec > 0f) {
                        reactionHoldSec = (reactionHoldSec - dt).coerceAtLeast(0f)
                    }
                    if (flipSpinDeg > 0f) {
                        flipSpinDeg = (flipSpinDeg - dt * 760f).coerceAtLeast(0f)
                    }

                    // Expire speech & expression overrides
                    val nowMs = System.currentTimeMillis()
                    if (speechText != null && nowMs >= speechExpireMs) {
                        speechText = null
                    }
                    if (expressionOverride != null && nowMs >= expressionExpireMs) {
                        expressionOverride = null
                    }

                    // Update floating FX particles
                    var pIdx = particles.lastIndex
                    while (pIdx >= 0) {
                        val p = particles[pIdx]
                        val nextLife = p.life - dt * 1.15f
                        if (nextLife <= 0f) {
                            particles.removeAt(pIdx)
                        } else {
                            particles[pIdx] = p.copy(
                                x = p.x + p.vx * dt,
                                y = p.y + p.vy * dt,
                                vy = p.vy + 140f * dt,
                                life = nextLife
                            )
                        }
                        pIdx--
                    }

                    val isPracticing = latestPracticeActive
                    val currentFloorY = (stageH - bottomSafePaddingPx -
                        (if (latestHasBottomNav) with(density) { 80.dp.toPx() } else with(density) { 12.dp.toPx() }) -
                        catSizePx).coerceAtLeast(topMinY)

                    if (isPracticing) {
                        val dockX = (stageW - catSizePx - with(density) { 10.dp.toPx() }).coerceAtLeast(marginPx)
                        val dockY = topMinY
                        posX += (dockX - posX) * (dt * 10f).coerceAtMost(1f)
                        posY += (dockY - posY) * (dt * 10f).coerceAtMost(1f)
                        behavior = MascotBehavior.PRACTICE_DOCKED
                        return@withFrameNanos
                    }

                    if (behavior == MascotBehavior.DRAGGED) {
                        posX = posX.coerceIn(marginPx, maxX)
                        posY = posY.coerceIn(topMinY, currentFloorY)
                        return@withFrameNanos
                    }

                    if (showCareCard) {
                        velX = 0f
                        velY = 0f
                        return@withFrameNanos
                    }

                    val ledges = perchRegistry?.snapshotVisibleLedges(
                        stageWidth = stageW,
                        stageHeight = stageH,
                        topSafePx = topMinY + catSizePx * 0.65f,
                        bottomSafePx = currentFloorY + catSizePx * 0.85f
                    ).orEmpty()

                    fun checkActiveLedgeOrFall(): Boolean {
                        val curLedge = activeLedge ?: return false
                        val stillValid = ledges.any {
                            abs(it.top - curLedge.top) < 28f &&
                                posX + catSizePx * 0.5f in (it.left - 16f)..(it.right + 16f)
                        }
                        if (!stillValid) {
                            activeLedge = null
                            behavior = MascotBehavior.FALLING
                            velY = 0f
                            return true
                        }
                        return false
                    }

                    when (behavior) {
                        MascotBehavior.EATING, MascotBehavior.CELEBRATING -> {
                            if (reactionHoldSec <= 0f) {
                                if (startZoomiesAfterEat) {
                                    startZoomiesAfterEat = false
                                    behavior = MascotBehavior.ZOOMIES
                                    facingRight = Random.nextBoolean()
                                    velX = (if (facingRight) 1f else -1f) * 245f
                                    stateTimer = 2.2f
                                    say("No căng bụng rồi, phi nước đại thôi! ★", 2_200L, MascotExpression.HAPPY_SPARKLE)
                                } else {
                                    // Real cats often groom their paws after eating or playing!
                                    behavior = MascotBehavior.GROOMING
                                    actionParticleTimer = 0.5f
                                    stateTimer = 3.0f
                                }
                            }
                        }

                        MascotBehavior.STALKING -> {
                            if (!checkActiveLedgeOrFall()) {
                                stateTimer -= dt
                                if (stateTimer <= 0f) {
                                    if (stalkWithSound && !latestPracticeActive) {
                                        audioPlayer.playChirp()
                                    }
                                    spawnParticles(listOf("★", "✦"), 3)
                                    launchJumpTo(stalkTargetX, stalkTargetY, stalkTargetLedge)
                                }
                            }
                        }

                        MascotBehavior.ROLLING, MascotBehavior.STRETCHING, MascotBehavior.GROOMING, MascotBehavior.MEOWING -> {
                            if (!checkActiveLedgeOrFall()) {
                                actionParticleTimer -= dt
                                if (actionParticleTimer <= 0f) {
                                    actionParticleTimer = when (behavior) {
                                        MascotBehavior.ROLLING -> 0.52f
                                        MascotBehavior.GROOMING -> 0.78f
                                        MascotBehavior.STRETCHING -> 0.70f
                                        else -> 0.65f
                                    }
                                    val syms = when (behavior) {
                                        MascotBehavior.ROLLING -> listOf("♥", "★")
                                        MascotBehavior.GROOMING -> listOf("♥", "✦")
                                        MascotBehavior.STRETCHING -> listOf("♥", "✦")
                                        else -> listOf("♪", "♥")
                                    }
                                    spawnParticles(syms, 1)
                                }
                                stateTimer -= dt
                                if (stateTimer <= 0f) {
                                    behavior = MascotBehavior.IDLE
                                    idleVariant = Random.nextInt(3)
                                    squashX = 0.94f
                                    squashY = 1.06f
                                    stateTimer = 1.2f + Random.nextFloat() * 1.4f
                                }
                            }
                        }

                        MascotBehavior.SLEEPING -> {
                            if (!checkActiveLedgeOrFall()) {
                                sleepParticleTimer -= dt
                                if (sleepParticleTimer <= 0f) {
                                    sleepParticleTimer = 1.35f
                                    spawnParticles(listOf("Z", "z"), 1)
                                }
                                stateTimer -= dt
                                if (stateTimer <= 0f) {
                                    // Real cats wake up with a big satisfying stretch!
                                    behavior = MascotBehavior.STRETCHING
                                    actionParticleTimer = 0.45f
                                    squashX = 1.14f
                                    squashY = 0.88f
                                    stateTimer = 2.6f
                                }
                            }
                        }

                        MascotBehavior.ZOOMIES -> {
                            val step = abs(velX * dt)
                            walkDistAccum += step * 0.055f
                            posX += velX * dt
                            zoomieParticleTimer -= dt
                            if (zoomieParticleTimer <= 0f) {
                                zoomieParticleTimer = 0.22f
                                spawnParticles(listOf("✦", "★"), 1)
                            }
                            val ledge = activeLedge
                            if (ledge != null) {
                                val minLX = (ledge.left + 4f).coerceIn(marginPx, maxX)
                                val maxLX = (ledge.right - catSizePx - 4f).coerceIn(minLX, maxX)
                                if (posX <= minLX) {
                                    posX = minLX
                                    velX = abs(velX)
                                    facingRight = true
                                    squashX = 0.84f
                                    squashY = 1.16f
                                } else if (posX >= maxLX) {
                                    posX = maxLX
                                    velX = -abs(velX)
                                    facingRight = false
                                    squashX = 0.84f
                                    squashY = 1.16f
                                }
                                posY = (ledge.top - catSizePx + 6f).coerceIn(topMinY, currentFloorY)
                            } else {
                                if (posX <= marginPx) {
                                    posX = marginPx
                                    velX = abs(velX)
                                    facingRight = true
                                    squashX = 0.84f
                                    squashY = 1.16f
                                } else if (posX >= maxX) {
                                    posX = maxX
                                    velX = -abs(velX)
                                    facingRight = false
                                    squashX = 0.84f
                                    squashY = 1.16f
                                }
                                posY = currentFloorY
                            }
                            stateTimer -= dt
                            if (stateTimer <= 0f) {
                                velX = 0f
                                // Catch breath with a playful belly-up roll or paw grooming!
                                behavior = if (Random.nextBoolean()) MascotBehavior.ROLLING else MascotBehavior.GROOMING
                                actionParticleTimer = 0.35f
                                stateTimer = 2.4f
                            }
                        }

                        MascotBehavior.IDLE -> {
                            if (!checkActiveLedgeOrFall()) {
                                stateTimer -= dt
                                if (speechText == null && nowMs - lastIdleTalkMs > 18_000L && Random.nextFloat() < 0.015f) {
                                    lastIdleTalkMs = nowMs
                                    val hunger = latestPreferences.mascotHunger
                                    if (hunger < 40) {
                                        say("Meo~ Bụng đói quá, làm bài kiếm hạt cá nha!", 3_000L, MascotExpression.PLEADING_EYES)
                                    } else {
                                        val idleLines = listOf(
                                            "Meo~ Hôm nay học thêm vài từ mới cùng mình nhé!",
                                            "Chạm mình để xem rửa mặt, lăn bụng & nhảy vồ nè! ♥",
                                            "Cố lên bạn ơi, mình luôn cổ vũ bạn đó! ★",
                                            "Chạm đúp để mình nhảy vồ nhào lộn xem nha!"
                                        )
                                        say(idleLines[(idleLineIdx++) % idleLines.size], 2_700L, MascotExpression.PURR_SMILE)
                                    }
                                }

                                if (stateTimer <= 0f) {
                                    val roll = Random.nextFloat()
                                    val candidateLedges = ledges.filter { rect ->
                                        val targetY = (rect.top - catSizePx + 6f).coerceIn(topMinY, currentFloorY)
                                        abs(targetY - posY) > 26f
                                    }
                                    when {
                                        // 24%: Crouch-stalk wiggle -> 3-phase leap onto a visible card ledge!
                                        roll < 0.24f && candidateLedges.isNotEmpty() -> {
                                            val chosen = candidateLedges[Random.nextInt(candidateLedges.size)]
                                            val minLedgeX = (chosen.left + 8f).coerceIn(marginPx, maxX)
                                            val maxLedgeX = (chosen.right - catSizePx - 8f).coerceIn(minLedgeX, maxX)
                                            val targetX = if (maxLedgeX > minLedgeX) {
                                                minLedgeX + Random.nextFloat() * (maxLedgeX - minLedgeX)
                                            } else {
                                                minLedgeX
                                            }
                                            val targetY = (chosen.top - catSizePx + 6f).coerceIn(topMinY, currentFloorY)
                                            startStalkAndJumpTo(targetX, targetY, chosen, withSound = false)
                                        }
                                        // 22%: Silky 4-frame quadruped stroll across current ledge or floor!
                                        roll < 0.46f -> {
                                            val dir = if (posX < marginPx + 44f) 1f
                                            else if (posX > maxX - 44f) -1f
                                            else if (Random.nextBoolean()) 1f else -1f
                                            facingRight = dir > 0f
                                            velX = dir * (78f + Random.nextFloat() * 44f)
                                            behavior = MascotBehavior.WALKING
                                            stateTimer = 1.8f + Random.nextFloat() * 2.2f
                                        }
                                        // 14%: Authentic paw-licking & face-washing grooming!
                                        roll < 0.60f -> {
                                            behavior = MascotBehavior.GROOMING
                                            actionParticleTimer = 0.45f
                                            stateTimer = 3.0f + Random.nextFloat() * 1.0f
                                        }
                                        // 11%: Belly-up playful roll kicking paws!
                                        roll < 0.71f -> {
                                            behavior = MascotBehavior.ROLLING
                                            actionParticleTimer = 0.35f
                                            stateTimer = 2.4f + Random.nextFloat() * 1.0f
                                        }
                                        // 11%: Paw-scratching & happy ^_^ deep cat stretch!
                                        roll < 0.82f -> {
                                            behavior = MascotBehavior.STRETCHING
                                            actionParticleTimer = 0.45f
                                            stateTimer = 2.7f + Random.nextFloat() * 0.9f
                                        }
                                        // 6%: Proud happy meow turning head to user!
                                        roll < 0.88f -> {
                                            behavior = MascotBehavior.MEOWING
                                            actionParticleTimer = 0.4f
                                            stateTimer = 1.6f + Random.nextFloat() * 0.7f
                                        }
                                        // 6%: Upright wall climb along screen edge!
                                        roll < 0.94f && (posX < marginPx + 62f || posX > maxX - 62f) -> {
                                            climbWallRight = posX > stageW * 0.5f
                                            posX = if (climbWallRight) maxX else marginPx
                                            activeLedge = null
                                            velX = 0f
                                            velY = if (posY > stageH * 0.42f) -(95f + Random.nextFloat() * 45f) else (85f + Random.nextFloat() * 40f)
                                            behavior = MascotBehavior.CLIMBING_WALL
                                            stateTimer = 1.6f + Random.nextFloat() * 1.4f
                                        }
                                        // 4%: Cozy catnap with Zzz (wakes up stretching!)
                                        roll < 0.98f -> {
                                            behavior = MascotBehavior.SLEEPING
                                            sleepParticleTimer = 0.4f
                                            stateTimer = 3.5f + Random.nextFloat() * 2.4f
                                        }
                                        activeLedge != null -> {
                                            activeLedge = null
                                            val targetX = (posX + (Random.nextFloat() * 140f - 70f)).coerceIn(marginPx, maxX)
                                            startStalkAndJumpTo(targetX, currentFloorY, null, withSound = false)
                                        }
                                        else -> {
                                            idleVariant = (idleVariant + 1) % 3
                                            stateTimer = 1.4f + Random.nextFloat() * 1.2f
                                        }
                                    }
                                }
                            }
                        }

                        MascotBehavior.WALKING -> {
                            // Sync 4-frame quadruped gait cadence directly to actual distance travelled!
                            walkDistAccum += abs(velX * dt) * 0.048f
                            posX += velX * dt
                            val ledge = activeLedge
                            if (ledge != null) {
                                val minLX = (ledge.left + 4f).coerceIn(marginPx, maxX)
                                val maxLX = (ledge.right - catSizePx - 4f).coerceIn(minLX, maxX)
                                if (posX <= minLX) {
                                    posX = minLX
                                    velX = abs(velX)
                                    facingRight = true
                                } else if (posX >= maxLX) {
                                    posX = maxLX
                                    velX = -abs(velX)
                                    facingRight = false
                                }
                                posY = (ledge.top - catSizePx + 6f).coerceIn(topMinY, currentFloorY)
                            } else {
                                if (posX <= marginPx) {
                                    posX = marginPx
                                    if (Random.nextFloat() < 0.42f) {
                                        climbWallRight = false
                                        velX = 0f
                                        velY = -(105f + Random.nextFloat() * 35f)
                                        behavior = MascotBehavior.CLIMBING_WALL
                                        stateTimer = 1.7f + Random.nextFloat() * 1.2f
                                    } else {
                                        velX = abs(velX)
                                        facingRight = true
                                    }
                                } else if (posX >= maxX) {
                                    posX = maxX
                                    if (Random.nextFloat() < 0.42f) {
                                        climbWallRight = true
                                        velX = 0f
                                        velY = -(105f + Random.nextFloat() * 35f)
                                        behavior = MascotBehavior.CLIMBING_WALL
                                        stateTimer = 1.7f + Random.nextFloat() * 1.2f
                                    } else {
                                        velX = -abs(velX)
                                        facingRight = false
                                    }
                                }
                                posY = currentFloorY
                            }
                            stateTimer -= dt
                            if (stateTimer <= 0f) {
                                velX = 0f
                                // Natural post-walk pause: meow smiling, groom paw, stretch, or sit curiously!
                                val nextPick = Random.nextFloat()
                                when {
                                    nextPick < 0.28f -> {
                                        behavior = MascotBehavior.MEOWING
                                        actionParticleTimer = 0.35f
                                        stateTimer = 1.45f
                                    }
                                    nextPick < 0.54f -> {
                                        behavior = MascotBehavior.GROOMING
                                        actionParticleTimer = 0.45f
                                        stateTimer = 3.0f
                                    }
                                    nextPick < 0.74f -> {
                                        behavior = MascotBehavior.STRETCHING
                                        actionParticleTimer = 0.4f
                                        stateTimer = 2.6f
                                    }
                                    else -> {
                                        behavior = MascotBehavior.IDLE
                                        idleVariant = Random.nextInt(3)
                                        stateTimer = 1.4f + Random.nextFloat() * 1.6f
                                    }
                                }
                            }
                        }

                        MascotBehavior.CLIMBING_WALL -> {
                            walkDistAccum += abs(velY * dt) * 0.045f
                            posX = if (climbWallRight) maxX else marginPx
                            posY += velY * dt
                            stateTimer -= dt
                            val topClimbLimit = topMinY + with(density) { 44.dp.toPx() }
                            if (posY <= topClimbLimit) {
                                posY = topClimbLimit
                                velY = abs(velY)
                            } else if (posY >= currentFloorY) {
                                posY = currentFloorY
                                velY = 0f
                                squashX = 1.18f
                                squashY = 0.84f
                                behavior = MascotBehavior.IDLE
                                idleVariant = 1
                                stateTimer = 1.4f
                            } else if (stateTimer <= 0f) {
                                val nearbyLedge = ledges.minByOrNull { abs(it.top - (posY + catSizePx)) }
                                if (nearbyLedge != null && Random.nextFloat() < 0.72f) {
                                    val minLX = (nearbyLedge.left + 8f).coerceIn(marginPx, maxX)
                                    val maxLX = (nearbyLedge.right - catSizePx - 8f).coerceIn(minLX, maxX)
                                    val targetX = if (climbWallRight) maxLX else minLX
                                    val targetY = (nearbyLedge.top - catSizePx + 6f).coerceIn(topMinY, currentFloorY)
                                    launchJumpTo(targetX, targetY, nearbyLedge)
                                } else {
                                    behavior = MascotBehavior.FALLING
                                    velX = if (climbWallRight) -135f else 135f
                                    velY = -180f
                                    facingRight = !climbWallRight
                                }
                            }
                        }

                        MascotBehavior.JUMPING, MascotBehavior.FALLING -> {
                            val prevBottom = posY + catSizePx - 6f
                            val nextX = posX + velX * dt
                            velY += gravity * dt
                            posY = (posY + velY * dt).coerceAtLeast(topMinY)
                            val newBottom = posY + catSizePx - 6f

                            // Grab onto left/right wall automatically when tossed swiftly into the side edge!
                            val hitLeftWall = nextX <= marginPx && velX < -130f && posY < currentFloorY - 44f
                            val hitRightWall = nextX >= maxX && velX > 130f && posY < currentFloorY - 44f
                            if (hitLeftWall || hitRightWall) {
                                climbWallRight = hitRightWall
                                posX = if (hitRightWall) maxX else marginPx
                                velX = 0f
                                velY = -(92f + Random.nextFloat() * 38f)
                                activeLedge = null
                                squashX = 0.82f
                                squashY = 1.18f
                                behavior = MascotBehavior.CLIMBING_WALL
                                stateTimer = 2.0f + Random.nextFloat() * 1.4f
                                spawnParticles(listOf("✦"), 3)
                                say("Bám tường siêu dính nè! ✦", 1_800L, MascotExpression.HAPPY_SPARKLE)
                            } else {
                                posX = nextX.coerceIn(marginPx, maxX)
                                if (nextX <= marginPx || nextX >= maxX) {
                                    velX = -velX * 0.45f
                                    facingRight = velX >= 0f
                                }

                                if (velY > 0f) {
                                    val footCenterX = posX + catSizePx * 0.5f
                                    val landedLedge = ledges.firstOrNull { rect ->
                                        footCenterX in (rect.left + 6f)..(rect.right - 6f) &&
                                            prevBottom <= rect.top + 18f &&
                                            newBottom >= rect.top
                                    }
                                    if (landedLedge != null) {
                                        posY = (landedLedge.top - catSizePx + 6f).coerceIn(topMinY, currentFloorY)
                                        velX = 0f
                                        velY = 0f
                                        activeLedge = landedLedge
                                        squashX = 1.24f
                                        squashY = 0.78f
                                        // Perched proudly on the card ledge!
                                        behavior = if (Random.nextFloat() < 0.35f) MascotBehavior.GROOMING else MascotBehavior.IDLE
                                        idleVariant = 2 // proud happy sit!
                                        stateTimer = if (behavior == MascotBehavior.GROOMING) 2.8f else (1.4f + Random.nextFloat() * 1.6f)
                                        spawnParticles(listOf("✦"), 2)
                                    }
                                }

                                if (posY >= currentFloorY) {
                                    posY = currentFloorY
                                    velX = 0f
                                    velY = 0f
                                    activeLedge = null
                                    squashX = 1.24f
                                    squashY = 0.78f
                                    val landRoll = Random.nextFloat()
                                    when {
                                        landRoll < 0.24f -> {
                                            behavior = MascotBehavior.ROLLING
                                            actionParticleTimer = 0.35f
                                            stateTimer = 2.2f
                                        }
                                        landRoll < 0.44f -> {
                                            behavior = MascotBehavior.GROOMING
                                            actionParticleTimer = 0.45f
                                            stateTimer = 2.9f
                                        }
                                        else -> {
                                            behavior = MascotBehavior.IDLE
                                            idleVariant = Random.nextInt(3)
                                            stateTimer = 1.3f + Random.nextFloat() * 1.6f
                                        }
                                    }
                                }
                            }
                        }

                        MascotBehavior.DRAGGED, MascotBehavior.PRACTICE_DOCKED -> Unit
                    }
                }
            }
        }

        // Render floating hearts / sparkles / music notes / fish particles
        particles.forEach { p ->
            Text(
                text = p.symbol,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = p.life.coerceIn(0f, 1f)),
                modifier = Modifier
                    .offset { IntOffset(p.x.roundToInt(), p.y.roundToInt()) }
            )
        }

        // Determine active expression for sitting / docked states (includes natural brief blinks every ~3.5s!)
        val naturalBlink = ((animPhase * 0.42f) % 10f) > 9.35f
        val activeExpression = expressionOverride ?: when {
            behavior == MascotBehavior.SLEEPING -> MascotExpression.CHILL_SLEEPY
            preferences.mascotHunger < 40 -> MascotExpression.PLEADING_EYES
            behavior == MascotBehavior.EATING || behavior == MascotBehavior.CELEBRATING -> MascotExpression.PURR_SMILE
            behavior == MascotBehavior.IDLE && naturalBlink -> MascotExpression.PURR_SMILE
            else -> MascotExpression.HAPPY_SPARKLE
        }

        // Multi-frame lifelike sprite selection (all 4-legged side-view poses naturally face RIGHT!)
        val walkFrame = ((walkDistAccum.toInt() % 4) + 4) % 4
        val gallopFrame = ((animPhase * 1.65f).toInt() % 3)
        val rollFrame = ((animPhase * 0.85f).toInt() % 2)
        val climbFrame = ((walkDistAccum.toInt() % 2) + 2) % 2

        val (poseDrawableRes, isSideViewPose) = when (behavior) {
            MascotBehavior.WALKING -> when (walkFrame) {
                0 -> R.drawable.mascot_pose_walk1
                1 -> R.drawable.mascot_pose_walk2
                2 -> R.drawable.mascot_pose_walk3
                else -> R.drawable.mascot_pose_walk4
            } to true

            MascotBehavior.ZOOMIES -> when (gallopFrame) {
                0 -> R.drawable.mascot_pose_gallop
                1 -> R.drawable.mascot_pose_leap
                else -> R.drawable.mascot_pose_run
            } to true

            MascotBehavior.STALKING ->
                (if (stalkLookUp) R.drawable.mascot_pose_stalk2 else R.drawable.mascot_pose_stalk1) to true

            MascotBehavior.JUMPING, MascotBehavior.FALLING -> when {
                velY < -140f -> R.drawable.mascot_pose_leap_up
                velY > 150f -> R.drawable.mascot_pose_leap_down
                else -> R.drawable.mascot_pose_leap
            } to true

            MascotBehavior.ROLLING ->
                (if (rollFrame == 0) R.drawable.mascot_pose_roll else R.drawable.mascot_pose_roll2) to true

            MascotBehavior.STRETCHING -> when {
                stateTimer > 2.0f -> R.drawable.mascot_pose_stretch0
                stateTimer > 1.05f -> R.drawable.mascot_pose_stretch1
                else -> R.drawable.mascot_pose_stretch2
            } to true

            MascotBehavior.GROOMING -> when {
                stateTimer < 0.9f -> R.drawable.mascot_pose_groom3
                ((animPhase * 0.75f).toInt() % 2 == 0) -> R.drawable.mascot_pose_groom1
                else -> R.drawable.mascot_pose_groom2
            } to true

            MascotBehavior.MEOWING ->
                (if (((animPhase * 0.7f).toInt() % 2) == 0) R.drawable.mascot_pose_meow else R.drawable.mascot_pose_sit_happy) to true

            MascotBehavior.CLIMBING_WALL ->
                (if (climbFrame == 0) R.drawable.mascot_pose_leap_up else R.drawable.mascot_pose_stretch0) to true

            MascotBehavior.DRAGGED ->
                R.drawable.mascot_pose_plead to false

            MascotBehavior.EATING ->
                (if (rollFrame == 0) R.drawable.mascot_pose_smile else R.drawable.mascot_pose_sit_happy) to (rollFrame != 0)

            MascotBehavior.CELEBRATING ->
                (if (gallopFrame == 0) R.drawable.mascot_pose_leap else if (gallopFrame == 1) R.drawable.mascot_pose_sit_happy else R.drawable.mascot_pose_meow) to true

            MascotBehavior.SLEEPING ->
                R.drawable.mascot_cat_chill to false

            MascotBehavior.PRACTICE_DOCKED -> when (activeExpression) {
                MascotExpression.PURR_SMILE -> R.drawable.mascot_pose_smile to false
                MascotExpression.PLEADING_EYES -> R.drawable.mascot_pose_plead to false
                MascotExpression.CHILL_SLEEPY -> R.drawable.mascot_cat_chill to false
                MascotExpression.HAPPY_SPARKLE -> R.drawable.mascot_cat_happy to false
            }

            MascotBehavior.IDLE -> when {
                activeExpression == MascotExpression.PLEADING_EYES -> R.drawable.mascot_pose_plead to false
                activeExpression == MascotExpression.PURR_SMILE && idleVariant == 0 -> R.drawable.mascot_pose_smile to false
                idleVariant == 1 -> R.drawable.mascot_pose_sit_side to true
                idleVariant == 2 -> R.drawable.mascot_pose_sit_happy to true
                else -> R.drawable.mascot_cat_happy to false
            }
        }

        // Organic secondary motion tailored to each real-cat animation
        val waddleRotation = when (behavior) {
            MascotBehavior.WALKING -> sin(walkDistAccum * 1.6f) * 3.2f
            MascotBehavior.ZOOMIES -> sin(animPhase * 4.0f) * 7.5f
            MascotBehavior.STALKING -> sin(animPhase * 5.2f) * 4.2f // real-cat butt wiggle anticipation!
            MascotBehavior.CLIMBING_WALL -> (if (climbWallRight) -28f else 28f) + sin(animPhase * 2.8f) * 5f
            MascotBehavior.ROLLING -> sin(animPhase * 2.8f) * 14f
            MascotBehavior.STRETCHING -> sin(animPhase * 1.4f) * 3.0f
            MascotBehavior.GROOMING -> sin(animPhase * 1.8f) * 3.2f
            MascotBehavior.MEOWING -> sin(animPhase * 2.0f) * 4.0f
            MascotBehavior.DRAGGED -> dragTilt
            MascotBehavior.CELEBRATING -> sin(animPhase * 3.0f) * 7f
            MascotBehavior.EATING -> sin(animPhase * 3.2f) * 4.5f
            MascotBehavior.SLEEPING -> sin(animPhase * 0.45f) * 1.5f
            MascotBehavior.IDLE, MascotBehavior.PRACTICE_DOCKED -> sin(animPhase * 0.72f) * 2.8f
            MascotBehavior.JUMPING, MascotBehavior.FALLING -> (velY * 0.015f * if (facingRight) 1f else -1f).coerceIn(-12f, 12f)
        } + flipSpinDeg

        val bobOffsetY = when (behavior) {
            MascotBehavior.WALKING -> -abs(sin(walkDistAccum * 1.6f)) * 3.8f
            MascotBehavior.ZOOMIES -> -abs(sin(animPhase * 4.0f)) * 8.5f
            MascotBehavior.STALKING -> 4.5f
            MascotBehavior.CELEBRATING -> -abs(sin(animPhase * 2.8f)) * 12f
            MascotBehavior.EATING -> -abs(sin(animPhase * 3.2f)) * 4f
            MascotBehavior.ROLLING -> 3f - abs(sin(animPhase * 2.8f)) * 2.5f
            MascotBehavior.STRETCHING -> 3f
            MascotBehavior.GROOMING -> 2f - abs(sin(animPhase * 1.8f)) * 1.5f
            MascotBehavior.SLEEPING -> 4f
            MascotBehavior.PRACTICE_DOCKED -> if (reactionHoldSec > 0f) -abs(sin(animPhase * 3.0f)) * 9f else -sin(animPhase * 0.7f) * 1.8f
            else -> 0f
        }
        val extraScaleX = when (behavior) {
            MascotBehavior.SLEEPING -> 1.12f
            MascotBehavior.STALKING -> 1.08f + sin(animPhase * 5.2f) * 0.05f
            MascotBehavior.STRETCHING -> 1.06f + abs(sin(animPhase * 1.2f)) * 0.08f
            else -> 1f
        }
        val breatheScaleY = when (behavior) {
            MascotBehavior.IDLE, MascotBehavior.GROOMING -> 1f + sin(animPhase * 0.85f) * 0.026f
            MascotBehavior.STALKING -> 0.88f
            MascotBehavior.SLEEPING -> 0.88f + sin(animPhase * 0.55f) * 0.04f
            MascotBehavior.STRETCHING -> 0.94f - abs(sin(animPhase * 1.2f)) * 0.04f
            else -> 1f
        }
        val flipX = if (isSideViewPose) {
            if (behavior == MascotBehavior.CLIMBING_WALL) {
                if (climbWallRight) 1f else -1f
            } else {
                if (facingRight) 1f else -1f
            }
        } else {
            if (facingRight) -1f else 1f
        }

        // Speech Bubble positioned smartly above or below the cat so it never clips screen edges
        val activeSpeech = speechText
        AnimatedVisibility(
            visible = activeSpeech != null && !showCareCard,
            enter = fadeIn() + scaleIn(initialScale = 0.88f),
            exit = fadeOut() + scaleOut(targetScale = 0.9f),
            modifier = Modifier
                .offset {
                    val bubbleEstW = with(density) { 210.dp.toPx() }
                    val pad = with(density) { 10.dp.toPx() }
                    val bx = (posX + catSizePx * 0.5f - bubbleEstW * 0.5f)
                        .coerceIn(pad, (stageW - bubbleEstW - pad).coerceAtLeast(pad))
                    val showBelow = posY < topMinY + with(density) { 58.dp.toPx() }
                    val by = if (showBelow) {
                        posY + catSizePx + with(density) { 4.dp.toPx() }
                    } else {
                        (posY - with(density) { 46.dp.toPx() }).coerceAtLeast(topMinY)
                    }
                    IntOffset(bx.roundToInt(), by.roundToInt())
                }
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .widthIn(max = 216.dp)
                    .testTag("mascot_speech_bubble")
            ) {
                Text(
                    text = activeSpeech.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }

        // Soft grounded contact shadow when perched on floor or card ledges
        if (behavior != MascotBehavior.CLIMBING_WALL && behavior != MascotBehavior.DRAGGED) {
            val shadowScale = if (behavior == MascotBehavior.JUMPING || behavior == MascotBehavior.FALLING) 0.52f else 1f
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (posX + catSizePx * 0.16f).roundToInt(),
                            (posY + catSizePx - with(density) { 8.dp.toPx() }).roundToInt()
                        )
                    }
                    .size(width = catSizeDp * 0.68f, height = 7.dp)
                    .graphicsLayer {
                        scaleX = shadowScale
                        alpha = if (isDark) 0.24f * shadowScale else 0.15f * shadowScale
                    }
                    .background(MaterialTheme.colorScheme.onBackground, CircleShape)
            )
        }

        // Interactive Cat Sprite (ONLY this box consumes touch — rest of screen is 100% pass-through!)
        Box(
            modifier = Modifier
                .offset { IntOffset(posX.roundToInt(), (posY + bobOffsetY).roundToInt()) }
                .size(catSizeDp)
                .pointerInput(isPracticeActive) {
                    detectTapGestures(
                        onTap = {
                            if (latestPracticeActive) {
                                onPet()
                            } else if (behavior == MascotBehavior.SLEEPING) {
                                behavior = MascotBehavior.STRETCHING
                                squashX = 1.12f
                                squashY = 0.88f
                                stateTimer = 2.4f
                                actionParticleTimer = 0.35f
                                audioPlayer.playPurr()
                                say("Ơ! Vươn vai dậy học bài cùng bạn nè~ ^_^", 2_300L, MascotExpression.PURR_SMILE)
                                spawnParticles(listOf("♥", "★"), 4)
                            } else {
                                showCareCard = !showCareCard
                                if (showCareCard) {
                                    squashX = 1.12f
                                    squashY = 0.90f
                                    audioPlayer.playMeow(0.32f)
                                }
                            }
                        },
                        onDoubleTap = {
                            if (!latestPracticeActive) {
                                showCareCard = false
                                activeLedge = null
                                behavior = MascotBehavior.JUMPING
                                velX = (if (facingRight) 1f else -1f) * 165f
                                velY = -620f
                                flipSpinDeg = 360f
                                squashX = 0.82f
                                squashY = 1.24f
                                audioPlayer.playChirp()
                                say("Meo~! Nhảy vồ nhào lộn siêu đỉnh nè! ★", 2_200L, MascotExpression.HAPPY_SPARKLE)
                                spawnParticles(listOf("★", "✦", "♥", "♪"), 6)
                            }
                        }
                    )
                }
                .pointerInput(isPracticeActive, stageW, stageH) {
                    if (isPracticeActive) return@pointerInput
                    var dragStartVelX = 0f
                    var dragStartVelY = 0f
                    detectDragGestures(
                        onDragStart = {
                            showCareCard = false
                            activeLedge = null
                            behavior = MascotBehavior.DRAGGED
                            velX = 0f
                            velY = 0f
                            dragStartVelX = 0f
                            dragStartVelY = 0f
                            squashX = 0.92f
                            squashY = 1.10f
                            audioPlayer.playMeow(0.35f)
                            say("Meo~ Nhấc mình đi chơi hay thả lên ô nào?", 1_900L, MascotExpression.PLEADING_EYES)
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            posX = (posX + dragAmount.x).coerceIn(8f, (stageW - catSizePx - 8f).coerceAtLeast(8f))
                            posY = (posY + dragAmount.y).coerceIn(topMinY, floorY)
                            dragStartVelX = dragStartVelX * 0.55f + dragAmount.x * 28f
                            dragStartVelY = dragStartVelY * 0.55f + dragAmount.y * 28f
                            dragTilt = (dragAmount.x * 1.4f).coerceIn(-26f, 26f)
                            if (abs(dragAmount.x) > 1.5f) {
                                facingRight = dragAmount.x > 0f
                            }
                        },
                        onDragEnd = {
                            velX = dragStartVelX.coerceIn(-680f, 680f)
                            velY = dragStartVelY.coerceIn(-560f, 380f)
                            behavior = MascotBehavior.FALLING
                        },
                        onDragCancel = {
                            velX = 0f
                            velY = 0f
                            behavior = MascotBehavior.FALLING
                        }
                    )
                }
                .testTag("mascot_cat_avatar"),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = poseDrawableRes),
                contentDescription = "Linh vật ${preferences.mascotName}",
                colorFilter = if (isDark) DARK_MODE_INVERT_FILTER else null,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = flipX * squashX * extraScaleX
                        scaleY = squashY * breatheScaleY
                        rotationZ = waddleRotation
                    }
            )

            // Tiny hungry indicator dot when hunger < 40%
            if (preferences.mascotHunger < 40) {
                Surface(
                    shape = CircleShape,
                    color = errorColor,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp)
                        .size(12.dp)
                ) {}
            }
        }

        // Compact Care Popover (Feed / Pet / Lifelike Cat Activities / Fullness / XP & Level)
        AnimatedVisibility(
            visible = showCareCard && !isPracticeActive,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut() + scaleOut(targetScale = 0.92f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    bottom = with(density) { (bottomSafePaddingPx + bottomNavPx + 14f).toDp() }
                )
        ) {
            val xpNeeded = mascotXpToNextLevel(preferences.mascotLevel)
            val xpProgress = (preferences.mascotXp.toFloat() / xpNeeded.coerceAtLeast(1)).coerceIn(0f, 1f)
            val hungerProgress = (preferences.mascotHunger / 100f).coerceIn(0f, 1f)
            val hungerColor = when {
                preferences.mascotHunger >= 65 -> successColor
                preferences.mascotHunger >= 35 -> warningColor
                else -> errorColor
            }

            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 368.dp)
                    .testTag("mascot_care_popover")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Image(
                                painter = painterResource(
                                    id = if (preferences.mascotHunger < 40) R.drawable.mascot_pose_plead else R.drawable.mascot_pose_groom3
                                ),
                                contentDescription = null,
                                colorFilter = if (isDark) DARK_MODE_INVERT_FILTER else null,
                                modifier = Modifier.size(42.dp)
                            )
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = preferences.mascotName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = "Lv.${preferences.mascotLevel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${mascotTitleForLevel(preferences.mascotLevel)} • ${preferences.mascotTreats} hạt cá",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(
                            onClick = { showCareCard = false },
                            modifier = Modifier.testTag("mascot_care_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Đóng bảng chăm sóc",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Fullness bar
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (preferences.mascotHunger < 40) "Độ no (Đang đói bụng!)" else "Độ no",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = hungerColor
                            )
                            Text(
                                text = "${preferences.mascotHunger}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = hungerColor
                            )
                        }
                        LinearProgressIndicator(
                            progress = { hungerProgress },
                            color = hungerColor,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                        )
                    }

                    // XP bar
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Kinh nghiệm (EXP)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${preferences.mascotXp} / $xpNeeded",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { xpProgress },
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                        )
                    }

                    // Feed & Pet action buttons (>= 48.dp touch target)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                onFeed()
                                showCareCard = false
                            },
                            enabled = preferences.mascotTreats > 0,
                            shape = MaterialTheme.shapes.medium,
                            contentPadding = PaddingValues(vertical = 12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mascot_feed_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Restaurant,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (preferences.mascotTreats > 0) "Cho ăn (${preferences.mascotTreats})" else "Hết cá",
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                onPet()
                                showCareCard = false
                            },
                            shape = MaterialTheme.shapes.medium,
                            contentPadding = PaddingValues(vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mascot_pet_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Vuốt ve", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    // 4 Interactive lifelike cat activities (Grooming, Belly Roll, Cat Stretch, Crouch-Pounce Leap)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { triggerGrooming(withSound = true) },
                            shape = MaterialTheme.shapes.small,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mascot_trick_groom_button")
                        ) {
                            Text(
                                text = "Rửa mặt",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FilledTonalButton(
                            onClick = { triggerBellyRoll(withSound = true) },
                            shape = MaterialTheme.shapes.small,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mascot_trick_roll_button")
                        ) {
                            Text(
                                text = "Lăn bụng",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FilledTonalButton(
                            onClick = { triggerStretchKnead(withSound = true) },
                            shape = MaterialTheme.shapes.small,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mascot_trick_stretch_button")
                        ) {
                            Text(
                                text = "Vươn vai",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FilledTonalButton(
                            onClick = { triggerPlayfulLeap(withSound = true) },
                            shape = MaterialTheme.shapes.small,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mascot_trick_leap_button")
                        ) {
                            Text(
                                text = "Nhảy vồ",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (preferences.mascotTreats == 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Làm bài tập hoặc thêm từ mới để nhận thêm hạt cá nhé!",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
