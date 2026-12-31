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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import com.example.ui.MascotCue
import com.example.ui.MascotCueType
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.SuccessGreenDark
import com.example.ui.theme.SuccessGreenLight
import com.example.ui.theme.WarningAmberDark
import com.example.ui.theme.WarningAmberLight
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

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
    val latestOnPet by rememberUpdatedState(onPet)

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
        var activeLedgeId by remember { mutableStateOf<String?>(null) }
        var stateTimer by remember { mutableFloatStateOf(2.4f) }
        var stateDuration by remember { mutableFloatStateOf(2.4f) }
        var animPhase by remember { mutableFloatStateOf(0f) }
        var walkDistAccum by remember { mutableFloatStateOf(0f) }
        var idleVariant by remember { mutableIntStateOf(0) } // 0: front starry, 1: side sit, 2: proud happy, 3: head tilt
        var squashX by remember { mutableFloatStateOf(1f) }
        var squashY by remember { mutableFloatStateOf(1f) }
        var dragTilt by remember { mutableFloatStateOf(0f) }
        var reactionHoldSec by remember { mutableFloatStateOf(0f) }
        var flipSpinDeg by remember { mutableFloatStateOf(0f) }
        var sleepParticleTimer by remember { mutableFloatStateOf(0f) }
        var zoomieParticleTimer by remember { mutableFloatStateOf(0f) }
        var actionParticleTimer by remember { mutableFloatStateOf(0f) }
        var scratchEmitTimer by remember { mutableFloatStateOf(0f) }
        var startZoomiesAfterEat by remember { mutableStateOf(false) }
        var showCareCard by remember { mutableStateOf(false) }

        // Interactive Toy state (Laser Pointer & Bouncing Yarn Ball)
        var toyMode by remember { mutableStateOf(MascotToyMode.NONE) }
        var laserX by remember { mutableFloatStateOf(stageW * 0.45f) }
        var laserY by remember { mutableFloatStateOf(stageH * 0.55f) }
        var lastLaserTouchMs by remember { mutableLongStateOf(0L) }
        var yarnX by remember { mutableFloatStateOf(stageW * 0.35f) }
        var yarnY by remember { mutableFloatStateOf(stageH * 0.40f) }
        var yarnVx by remember { mutableFloatStateOf(180f) }
        var yarnVy by remember { mutableFloatStateOf(-220f) }
        var yarnSpinDeg by remember { mutableFloatStateOf(0f) }
        var yarnBatCooldown by remember { mutableFloatStateOf(0f) }

        // Touch curiosity & reading rest tracking
        var lastReactedTapMs by remember { mutableLongStateOf(0L) }
        var curiousTargetX by remember { mutableFloatStateOf(-1f) }

        // Pending target for authentic crouch-stalk anticipation before leaping
        var stalkTargetX by remember { mutableFloatStateOf(0f) }
        var stalkTargetY by remember { mutableFloatStateOf(0f) }
        var stalkTargetLedgeId by remember { mutableStateOf<String?>(null) }
        var stalkLookUp by remember { mutableStateOf(false) }
        var stalkWithSound by remember { mutableStateOf(false) }

        var speechText by remember { mutableStateOf<String?>(null) }
        var speechExpireMs by remember { mutableLongStateOf(0L) }
        var expressionOverride by remember { mutableStateOf<MascotExpression?>(null) }
        var expressionExpireMs by remember { mutableLongStateOf(0L) }
        var lastIdleTalkMs by remember { mutableLongStateOf(0L) }
        var idleLineIdx by remember { mutableIntStateOf(0) }

        val particles = remember { mutableStateListOf<MascotParticle>() }
        val scratches = remember { mutableStateListOf<WallScratchStreak>() }

        fun setState(next: MascotBehavior, duration: Float) {
            behavior = next
            stateTimer = duration
            stateDuration = duration.coerceAtLeast(0.1f)
        }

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

        fun spawnScratchStreak(wallRight: Boolean) {
            val sx = if (wallRight) stageW - 6f else 6f
            val sy = posY + catSizePx * 0.34f
            scratches.add(
                WallScratchStreak(
                    id = System.nanoTime(),
                    x = sx,
                    y = sy,
                    isRightWall = wallRight,
                    life = 1f
                )
            )
            while (scratches.size > 14) {
                scratches.removeAt(0)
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

        fun launchJumpTo(targetX: Float, targetY: Float, targetLedgeId: String?) {
            val dx = targetX - posX
            val dy = targetY - posY
            val flightTime = (0.44f + (abs(dx) / 860f).coerceAtMost(0.28f))
            val gravity = 1950f
            velX = dx / flightTime
            velY = (dy - 0.5f * gravity * flightTime * flightTime) / flightTime
            facingRight = dx >= 0f
            activeLedgeId = targetLedgeId
            setState(MascotBehavior.JUMPING, 1.2f)
            squashX = 0.84f
            squashY = 1.22f
        }

        fun startStalkAndJumpTo(targetX: Float, targetY: Float, targetLedgeId: String?, withSound: Boolean = false) {
            stalkTargetX = targetX
            stalkTargetY = targetY
            stalkTargetLedgeId = targetLedgeId
            stalkLookUp = targetY < posY - 24f
            stalkWithSound = withSound
            facingRight = targetX >= posX
            velX = 0f
            velY = 0f
            setState(MascotBehavior.STALKING, 0.54f)
            squashX = 1.12f
            squashY = 0.88f
        }

        fun beginWallClawSlide(wallRight: Boolean, announce: Boolean) {
            val marginPx = with(density) { 8.dp.toPx() }
            val maxX = (stageW - catSizePx - marginPx).coerceAtLeast(marginPx)
            climbWallRight = wallRight
            posX = if (wallRight) maxX else marginPx
            activeLedgeId = null
            velX = 0f
            velY = 58f
            facingRight = wallRight
            scratchEmitTimer = 0.08f
            setState(MascotBehavior.WALL_SLIDING, 2.8f)
            squashX = 0.90f
            squashY = 1.14f
            spawnScratchStreak(wallRight)
            if (announce) {
                say("Xoẹt xoẹt~ Bám móng trượt cạnh tường nè! ✦", 2_200L, MascotExpression.HAPPY_SPARKLE)
                if (!latestPracticeActive) audioPlayer.playChirp(0.36f)
            }
        }

        fun triggerGrooming(withSound: Boolean) {
            showCareCard = false
            toyMode = MascotToyMode.NONE
            velX = 0f
            velY = 0f
            setState(MascotBehavior.GROOMING, 3.6f)
            actionParticleTimer = 0.45f
            squashX = 1.05f
            squashY = 0.96f
            say("Liếm chân rửa mặt sạch sẽ học bài nào~ ♥", 2_600L, MascotExpression.PURR_SMILE)
            spawnParticles(listOf("♥", "✦"), 5)
            if (withSound && !latestPracticeActive) audioPlayer.playPurr()
        }

        fun triggerBellyRoll(withSound: Boolean) {
            showCareCard = false
            toyMode = MascotToyMode.NONE
            velX = 0f
            velY = 0f
            setState(MascotBehavior.ROLLING, 2.8f)
            actionParticleTimer = 0.3f
            squashX = 1.12f
            squashY = 0.88f
            say("Gừ gừ~ Lăn ngửa bụng làm nũng nè! ♥", 2_500L, MascotExpression.HAPPY_SPARKLE)
            spawnParticles(listOf("♥", "★", "✦"), 6)
            if (withSound && !latestPracticeActive) audioPlayer.playPurr()
        }

        fun triggerStretchKnead(withSound: Boolean) {
            showCareCard = false
            toyMode = MascotToyMode.NONE
            velX = 0f
            velY = 0f
            setState(MascotBehavior.STRETCHING, 3.2f)
            actionParticleTimer = 0.4f
            squashX = 1.16f
            squashY = 0.88f
            say("Vươn vai cào nhẹ thư giãn cái nào~ ^_^", 2_500L, MascotExpression.PURR_SMILE)
            spawnParticles(listOf("♥", "✦"), 5)
            if (withSound && !latestPracticeActive) audioPlayer.playPurr()
        }

        fun triggerWallSlideShowcase() {
            showCareCard = false
            toyMode = MascotToyMode.NONE
            val marginPx = with(density) { 8.dp.toPx() }
            val maxX = (stageW - catSizePx - marginPx).coerceAtLeast(marginPx)
            val wallRight = posX >= stageW * 0.48f
            climbWallRight = wallRight
            posX = if (wallRight) maxX else marginPx
            posY = (topMinY + with(density) { 64.dp.toPx() }).coerceAtMost((floorY - 120f).coerceAtLeast(topMinY))
            beginWallClawSlide(wallRight = wallRight, announce = true)
        }

        fun startLaserToy() {
            showCareCard = false
            toyMode = MascotToyMode.LASER
            activeLedgeId = null
            laserX = (stageW * 0.35f).coerceIn(48f, (stageW - 48f).coerceAtLeast(48f))
            laserY = (floorY + catSizePx * 0.55f).coerceIn(topMinY + 60f, floorY + catSizePx * 0.7f)
            lastLaserTouchMs = 0L
            setState(MascotBehavior.CHASING_TOY, 12f)
            say("Chấm đỏ kìa! Chạm kéo tia Laser đi nào! ★", 2_600L, MascotExpression.HAPPY_SPARKLE)
            if (!latestPracticeActive) audioPlayer.playChirp()
        }

        fun startYarnBallToy() {
            showCareCard = false
            toyMode = MascotToyMode.YARN_BALL
            activeLedgeId = null
            yarnX = if (posX > stageW * 0.5f) stageW * 0.25f else stageW * 0.75f
            yarnY = (topMinY + 120f).coerceAtMost(floorY)
            yarnVx = if (posX > stageW * 0.5f) 190f else -190f
            yarnVy = -140f
            yarnBatCooldown = 0f
            setState(MascotBehavior.CHASING_TOY, 12f)
            say("Cuộn len lăn rồi! Đuổi bắt vờn bóng thôi! ★", 2_600L, MascotExpression.HAPPY_SPARKLE)
            if (!latestPracticeActive) audioPlayer.playChirp()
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
                    if (!latestPracticeActive) setState(MascotBehavior.CELEBRATING, 1.0f)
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
                    setState(MascotBehavior.CELEBRATING, 1.8f)
                    spawnParticles(listOf("🐟", "★", "♥", "♪"), 9)
                    if (!latestPracticeActive) audioPlayer.playChirp()
                }
                MascotCueType.WORD_ADDED -> {
                    say(cue.message, 2_800L, MascotExpression.HAPPY_SPARKLE)
                    squashX = 0.86f
                    squashY = 1.18f
                    reactionHoldSec = 1.1f
                    if (!latestPracticeActive) setState(MascotBehavior.MEOWING, 1.5f)
                    spawnParticles(listOf("🐟", "♪", "✦"), 5)
                    if (!latestPracticeActive) audioPlayer.playChirp()
                }
                MascotCueType.FED -> {
                    say(cue.message, 2_800L, MascotExpression.PURR_SMILE)
                    squashX = 1.16f
                    squashY = 0.86f
                    reactionHoldSec = 1.2f
                    startZoomiesAfterEat = true
                    if (!latestPracticeActive) setState(MascotBehavior.EATING, 1.3f)
                    spawnParticles(listOf("♥", "🐟", "✦"), 7)
                    if (!latestPracticeActive) audioPlayer.playMeow()
                }
                MascotCueType.LEVEL_UP -> {
                    say(cue.message, 3_800L, MascotExpression.PURR_SMILE)
                    squashX = 0.80f
                    squashY = 1.28f
                    reactionHoldSec = 1.9f
                    startZoomiesAfterEat = true
                    if (!latestPracticeActive) setState(MascotBehavior.CELEBRATING, 2.0f)
                    spawnParticles(listOf("★", "✦", "♥", "🐟"), 10)
                    if (!latestPracticeActive) audioPlayer.playChirp()
                }
                MascotCueType.PETTED -> {
                    say(cue.message, 2_600L, MascotExpression.PURR_SMILE)
                    squashX = 1.14f
                    squashY = 0.88f
                    reactionHoldSec = 1.1f
                    if (!latestPracticeActive && behavior != MascotBehavior.CHIN_RUBBED) {
                        when (Random.nextInt(3)) {
                            0 -> setState(MascotBehavior.ROLLING, 2.6f)
                            1 -> setState(MascotBehavior.GROOMING, 3.3f)
                            else -> setState(MascotBehavior.STRETCHING, 2.8f)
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

        // Dock smoothly at top-right safe rail during active practice sessions
        LaunchedEffect(isPracticeActive, stageW, stageH) {
            if (isPracticeActive) {
                showCareCard = false
                toyMode = MascotToyMode.NONE
                setState(MascotBehavior.PRACTICE_DOCKED, 1f)
                activeLedgeId = null
                velX = 0f
                velY = 0f
                posX = (stageW - catSizePx - with(density) { 10.dp.toPx() }).coerceAtLeast(12f)
                posY = (topSafePaddingPx + with(density) { 4.dp.toPx() }).coerceAtLeast(0f)
                facingRight = false
            } else if (behavior == MascotBehavior.PRACTICE_DOCKED) {
                setState(MascotBehavior.FALLING, 1.2f)
                velX = -65f
                velY = 0f
            }
        }

        // 60fps smooth physics, 8-frame gait, live ledge tracking, wall claw-slide, toys, reading rest & curiosity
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
                    if (behavior != MascotBehavior.DRAGGED && behavior != MascotBehavior.CHIN_RUBBED) {
                        dragTilt += (0f - dragTilt) * (dt * 10f).coerceAtMost(1f)
                    }
                    if (reactionHoldSec > 0f) {
                        reactionHoldSec = (reactionHoldSec - dt).coerceAtLeast(0f)
                    }
                    if (flipSpinDeg > 0f) {
                        flipSpinDeg = (flipSpinDeg - dt * 760f).coerceAtLeast(0f)
                    }
                    if (yarnBatCooldown > 0f) {
                        yarnBatCooldown = (yarnBatCooldown - dt).coerceAtLeast(0f)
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

                    // Fade wall claw-scratch streaks smoothly
                    var sIdx = scratches.lastIndex
                    while (sIdx >= 0) {
                        val s = scratches[sIdx]
                        val nextLife = s.life - dt * 0.72f
                        if (nextLife <= 0f) {
                            scratches.removeAt(sIdx)
                        } else {
                            scratches[sIdx] = s.copy(life = nextLife)
                        }
                        sIdx--
                    }

                    val isPracticing = latestPracticeActive
                    val currentFloorY = (stageH - bottomSafePaddingPx -
                        (if (latestHasBottomNav) with(density) { 80.dp.toPx() } else with(density) { 12.dp.toPx() }) -
                        catSizePx).coerceAtLeast(topMinY)

                    if (isPracticing) {
                        val dockX = (stageW - catSizePx - with(density) { 10.dp.toPx() }).coerceAtLeast(marginPx)
                        posX += (dockX - posX) * (dt * 10f).coerceAtMost(1f)
                        posY += (topMinY - posY) * (dt * 10f).coerceAtMost(1f)
                        behavior = MascotBehavior.PRACTICE_DOCKED
                        return@withFrameNanos
                    }

                    if (behavior == MascotBehavior.DRAGGED || behavior == MascotBehavior.CHIN_RUBBED) {
                        posX = posX.coerceIn(marginPx, maxX)
                        posY = posY.coerceIn(topMinY, currentFloorY)
                        return@withFrameNanos
                    }

                    if (showCareCard) {
                        velX = 0f
                        velY = 0f
                        return@withFrameNanos
                    }

                    val namedLedges = perchRegistry?.snapshotVisibleNamedLedges(
                        stageWidth = stageW,
                        stageHeight = stageH,
                        topSafePx = topMinY + catSizePx * 0.62f,
                        bottomSafePx = currentFloorY + catSizePx * 0.85f
                    ).orEmpty()

                    // Live tracking of currently perched ledge: ride it smoothly as it scrolls, or hop off if offscreen!
                    fun syncActiveLedgeOrFall(): Boolean {
                        val id = activeLedgeId ?: return false
                        val liveRect = perchRegistry?.getLedgeRect(id)
                        val minValidTop = topMinY + catSizePx * 0.45f
                        val maxValidTop = currentFloorY + catSizePx * 0.92f
                        val catCenter = posX + catSizePx * 0.5f
                        if (liveRect == null ||
                            liveRect.top !in minValidTop..maxValidTop ||
                            catCenter !in (liveRect.left - 14f)..(liveRect.right + 14f)
                        ) {
                            activeLedgeId = null
                            setState(MascotBehavior.FALLING, 1.2f)
                            velY = -120f
                            velX = if (facingRight) 65f else -65f
                            return true
                        }
                        val targetY = (liveRect.top - catSizePx + 6f).coerceIn(topMinY, currentFloorY)
                        posY += (targetY - posY) * (dt * 24f).coerceAtMost(1f)
                        return false
                    }

                    // Update active Toy physics (Laser auto-dance & Yarn Ball bouncing!)
                    if (toyMode == MascotToyMode.LASER) {
                        if (nowMs - lastLaserTouchMs > 2_400L) {
                            val t = animPhase * 0.24f
                            val desiredLx = (stageW * 0.5f + sin(t) * (stageW * 0.34f)).coerceIn(32f, (stageW - 32f).coerceAtLeast(32f))
                            val desiredLy = (currentFloorY + catSizePx * 0.55f - abs(sin(t * 1.4f)) * 120f)
                                .coerceIn(topMinY + 60f, currentFloorY + catSizePx * 0.72f)
                            laserX += (desiredLx - laserX) * (dt * 4.5f).coerceAtMost(1f)
                            laserY += (desiredLy - laserY) * (dt * 4.5f).coerceAtMost(1f)
                        }
                        if (behavior != MascotBehavior.CHASING_TOY && behavior != MascotBehavior.JUMPING && behavior != MascotBehavior.FALLING && behavior != MascotBehavior.STALKING) {
                            setState(MascotBehavior.CHASING_TOY, 12f)
                        }
                    } else if (toyMode == MascotToyMode.YARN_BALL) {
                        val yarnFloor = currentFloorY + catSizePx - 22f
                        yarnVy += 1180f * dt
                        yarnX += yarnVx * dt
                        yarnY += yarnVy * dt
                        yarnSpinDeg = (yarnSpinDeg + yarnVx * dt * 1.15f) % 360f
                        if (yarnX < 24f) {
                            yarnX = 24f
                            yarnVx = abs(yarnVx) * 0.86f
                        } else if (yarnX > stageW - 24f) {
                            yarnX = stageW - 24f
                            yarnVx = -abs(yarnVx) * 0.86f
                        }
                        if (yarnY > yarnFloor) {
                            yarnY = yarnFloor
                            yarnVy = -abs(yarnVy) * 0.68f
                            if (abs(yarnVy) < 95f) yarnVy = 0f
                            yarnVx *= (1f - dt * 0.55f).coerceAtLeast(0.5f)
                        } else if (yarnY < topMinY + 24f) {
                            yarnY = topMinY + 24f
                            yarnVy = abs(yarnVy) * 0.6f
                        }
                        if (behavior != MascotBehavior.CHASING_TOY && behavior != MascotBehavior.JUMPING && behavior != MascotBehavior.FALLING) {
                            setState(MascotBehavior.CHASING_TOY, 12f)
                        }
                    }

                    // Calm Reading Mode: when user scrolls content (and no toy is active), quietly tuck cat into bottom corner!
                    val isUserScrolling = toyMode == MascotToyMode.NONE &&
                        perchRegistry != null &&
                        (nowMs - perchRegistry.lastUserScrollMs) in 1L..5_500L

                    if (isUserScrolling &&
                        behavior != MascotBehavior.READING_REST &&
                        behavior != MascotBehavior.JUMPING &&
                        behavior != MascotBehavior.FALLING &&
                        behavior != MascotBehavior.EATING &&
                        behavior != MascotBehavior.CELEBRATING
                    ) {
                        activeLedgeId = null
                        velX = 0f
                        velY = 0f
                        setState(MascotBehavior.READING_REST, 4.5f)
                    }

                    // Passive Touch Curiosity: react gently when user taps elsewhere on screen
                    if (toyMode == MascotToyMode.NONE &&
                        !isUserScrolling &&
                        perchRegistry != null &&
                        perchRegistry.lastUserTapMs > lastReactedTapMs &&
                        (nowMs - perchRegistry.lastUserTapMs) < 900L &&
                        (behavior == MascotBehavior.IDLE || behavior == MascotBehavior.READING_REST)
                    ) {
                        val tapX = perchRegistry.lastUserTapX
                        val tapY = perchRegistry.lastUserTapY
                        val distToCat = hypot(tapX - (posX + catSizePx * 0.5f), tapY - (posY + catSizePx * 0.5f))
                        lastReactedTapMs = perchRegistry.lastUserTapMs
                        if (distToCat > catSizePx * 0.9f) {
                            facingRight = tapX > (posX + catSizePx * 0.5f)
                            curiousTargetX = (tapX - catSizePx * 0.5f).coerceIn(marginPx, maxX)
                            setState(MascotBehavior.CURIOUS_LOOK, 1.35f)
                            squashX = 0.94f
                            squashY = 1.08f
                        }
                    }

                    when (behavior) {
                        MascotBehavior.READING_REST -> {
                            val cornerX = if (posX > stageW * 0.45f) maxX - 6f else marginPx + 6f
                            val dxCorner = cornerX - posX
                            val dyCorner = currentFloorY - posY
                            if (abs(dxCorner) > 10f || abs(dyCorner) > 10f) {
                                facingRight = dxCorner >= 0f
                                posX += dxCorner * (dt * 3.8f).coerceAtMost(1f)
                                posY += dyCorner * (dt * 4.5f).coerceAtMost(1f)
                                walkDistAccum += abs(dxCorner) * dt * 0.12f
                            } else {
                                facingRight = posX < stageW * 0.5f
                            }
                            if (!isUserScrolling) {
                                stateTimer -= dt
                                if (stateTimer <= 0f) {
                                    setState(MascotBehavior.IDLE, 2.2f + Random.nextFloat() * 1.6f)
                                    idleVariant = 0
                                }
                            }
                        }

                        MascotBehavior.CURIOUS_LOOK -> {
                            if (!syncActiveLedgeOrFall()) {
                                stateTimer -= dt
                                if (stateTimer <= 0f) {
                                    val distX = abs(curiousTargetX - posX)
                                    if (curiousTargetX >= 0f && distX in 70f..260f && Random.nextFloat() < 0.42f) {
                                        val dir = if (curiousTargetX > posX) 1f else -1f
                                        facingRight = dir > 0f
                                        velX = dir * 82f
                                        setState(MascotBehavior.WALKING, (distX / 88f).coerceIn(0.8f, 1.9f))
                                    } else {
                                        setState(MascotBehavior.IDLE, 2.0f + Random.nextFloat() * 1.8f)
                                        idleVariant = 3
                                    }
                                    curiousTargetX = -1f
                                }
                            }
                        }

                        MascotBehavior.CHASING_TOY -> {
                            if (toyMode == MascotToyMode.NONE) {
                                setState(MascotBehavior.IDLE, 2.0f)
                            } else {
                                val targetX = if (toyMode == MascotToyMode.LASER) {
                                    (laserX - catSizePx * 0.5f).coerceIn(marginPx, maxX)
                                } else {
                                    (yarnX - catSizePx * 0.5f).coerceIn(marginPx, maxX)
                                }
                                val targetY = if (toyMode == MascotToyMode.LASER) laserY else yarnY
                                val dx = targetX - posX
                                val dist = abs(dx)
                                facingRight = dx >= 0f

                                // Smoothly descend to floor if perched before chasing
                                if (posY < currentFloorY - 8f) {
                                    posY = (posY + 420f * dt).coerceAtMost(currentFloorY)
                                } else {
                                    posY = currentFloorY
                                }

                                if (dist > 22f) {
                                    val desiredSpeed = (if (dist > 110f) 255f else 135f) * (if (dx >= 0f) 1f else -1f)
                                    velX += (desiredSpeed - velX) * (dt * 9f).coerceAtMost(1f)
                                    posX = (posX + velX * dt).coerceIn(marginPx, maxX)
                                    walkDistAccum += abs(velX * dt) * 0.088f
                                } else {
                                    velX *= 0.8f
                                    // Pounce up if Laser is high above the floor!
                                    if (toyMode == MascotToyMode.LASER && targetY < currentFloorY - 40f && Random.nextFloat() < 0.08f) {
                                        launchJumpTo(targetX, (targetY - catSizePx * 0.35f).coerceAtLeast(topMinY + 20f), null)
                                        spawnParticles(listOf("★", "✦"), 3)
                                    }
                                    // Bat the Yarn Ball playfully with paw!
                                    if (toyMode == MascotToyMode.YARN_BALL && yarnBatCooldown <= 0f && abs(yarnY - (posY + catSizePx * 0.65f)) < 70f) {
                                        yarnBatCooldown = 0.55f
                                        val dir = if (posX < stageW * 0.5f) 1f else -1f
                                        yarnVx = dir * (240f + Random.nextFloat() * 190f)
                                        yarnVy = -(360f + Random.nextFloat() * 210f)
                                        squashX = 0.84f
                                        squashY = 1.22f
                                        spawnParticles(listOf("★", "✦", "♪"), 4)
                                        audioPlayer.playChirp(0.32f)
                                    }
                                }
                            }
                        }

                        MascotBehavior.EATING, MascotBehavior.CELEBRATING -> {
                            if (reactionHoldSec <= 0f) {
                                if (startZoomiesAfterEat) {
                                    startZoomiesAfterEat = false
                                    facingRight = Random.nextBoolean()
                                    velX = (if (facingRight) 1f else -1f) * 235f
                                    setState(MascotBehavior.ZOOMIES, 2.0f)
                                    say("No căng bụng rồi, phi nước đại thôi! ★", 2_200L, MascotExpression.HAPPY_SPARKLE)
                                } else {
                                    actionParticleTimer = 0.5f
                                    setState(MascotBehavior.GROOMING, 3.2f)
                                }
                            }
                        }

                        MascotBehavior.STALKING -> {
                            if (!syncActiveLedgeOrFall()) {
                                stateTimer -= dt
                                if (stateTimer <= 0f) {
                                    if (stalkWithSound && !latestPracticeActive) {
                                        audioPlayer.playChirp()
                                    }
                                    spawnParticles(listOf("★", "✦"), 3)
                                    launchJumpTo(stalkTargetX, stalkTargetY, stalkTargetLedgeId)
                                }
                            }
                        }

                        MascotBehavior.ROLLING, MascotBehavior.STRETCHING, MascotBehavior.GROOMING, MascotBehavior.MEOWING -> {
                            if (!syncActiveLedgeOrFall()) {
                                actionParticleTimer -= dt
                                if (actionParticleTimer <= 0f) {
                                    actionParticleTimer = when (behavior) {
                                        MascotBehavior.ROLLING -> 0.52f
                                        MascotBehavior.GROOMING -> 0.82f
                                        MascotBehavior.STRETCHING -> 0.72f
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
                                    idleVariant = Random.nextInt(4)
                                    squashX = 0.94f
                                    squashY = 1.06f
                                    setState(MascotBehavior.IDLE, 2.4f + Random.nextFloat() * 2.2f)
                                }
                            }
                        }

                        MascotBehavior.SLEEPING -> {
                            if (!syncActiveLedgeOrFall()) {
                                sleepParticleTimer -= dt
                                if (sleepParticleTimer <= 0f) {
                                    sleepParticleTimer = 1.45f
                                    spawnParticles(listOf("Z", "z"), 1)
                                }
                                stateTimer -= dt
                                if (stateTimer <= 0f) {
                                    actionParticleTimer = 0.45f
                                    squashX = 1.14f
                                    squashY = 0.88f
                                    setState(MascotBehavior.STRETCHING, 3.0f)
                                }
                            }
                        }

                        MascotBehavior.ZOOMIES -> {
                            val step = abs(velX * dt)
                            walkDistAccum += step * 0.088f
                            posX += velX * dt
                            zoomieParticleTimer -= dt
                            if (zoomieParticleTimer <= 0f) {
                                zoomieParticleTimer = 0.24f
                                spawnParticles(listOf("✦", "★"), 1)
                            }
                            val liveLedge = activeLedgeId?.let { perchRegistry?.getLedgeRect(it) }
                            if (liveLedge != null) {
                                val minLX = (liveLedge.left + 4f).coerceIn(marginPx, maxX)
                                val maxLX = (liveLedge.right - catSizePx - 4f).coerceIn(minLX, maxX)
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
                                posY = (liveLedge.top - catSizePx + 6f).coerceIn(topMinY, currentFloorY)
                            } else {
                                activeLedgeId = null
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
                                actionParticleTimer = 0.35f
                                setState(if (Random.nextBoolean()) MascotBehavior.ROLLING else MascotBehavior.GROOMING, 2.8f)
                            }
                        }

                        MascotBehavior.IDLE -> {
                            if (!syncActiveLedgeOrFall()) {
                                stateTimer -= dt
                                if (speechText == null && nowMs - lastIdleTalkMs > 24_000L && Random.nextFloat() < 0.012f) {
                                    lastIdleTalkMs = nowMs
                                    val hunger = latestPreferences.mascotHunger
                                    if (hunger < 40) {
                                        say("Meo~ Bụng đói quá, làm bài kiếm hạt cá nha!", 3_000L, MascotExpression.PLEADING_EYES)
                                    } else {
                                        val idleLines = listOf(
                                            "Meo~ Hôm nay học thêm vài từ mới cùng mình nhé!",
                                            "Chà nhẹ lên mình để gãi cằm, hoặc bật tia Laser chơi nè! ♥",
                                            "Cố lên bạn ơi, mình luôn cổ vũ bạn đó! ★",
                                            "Kéo thả mình vào cạnh bên để xem trượt móng siêu đỉnh!"
                                        )
                                        say(idleLines[(idleLineIdx++) % idleLines.size], 2_700L, MascotExpression.PURR_SMILE)
                                    }
                                }

                                if (stateTimer <= 0f) {
                                    // Calmer real-cat rhythm (~65% calm rest/groom/stretch/sit, ~35% playful move/perch/slide)
                                    val roll = Random.nextFloat()
                                    val candidateLedges = namedLedges.filter { nl ->
                                        val targetY = (nl.rect.top - catSizePx + 6f).coerceIn(topMinY, currentFloorY)
                                        abs(targetY - posY) > 28f && nl.id != activeLedgeId
                                    }
                                    when {
                                        // 20%: Calmly switch sitting pose / look around / blink
                                        roll < 0.20f -> {
                                            idleVariant = (idleVariant + 1 + Random.nextInt(3)) % 4
                                            setState(MascotBehavior.IDLE, 2.6f + Random.nextFloat() * 2.2f)
                                        }
                                        // 18%: 6-frame paw-licking & face-washing grooming
                                        roll < 0.38f -> {
                                            actionParticleTimer = 0.5f
                                            setState(MascotBehavior.GROOMING, 3.4f + Random.nextFloat() * 1.2f)
                                        }
                                        // 14%: 5-frame deep relaxing cat stretch
                                        roll < 0.52f -> {
                                            actionParticleTimer = 0.5f
                                            setState(MascotBehavior.STRETCHING, 3.0f + Random.nextFloat() * 0.9f)
                                        }
                                        // 11%: Cozy catnap with Zzz (wakes up stretching!)
                                        roll < 0.63f -> {
                                            sleepParticleTimer = 0.5f
                                            setState(MascotBehavior.SLEEPING, 4.2f + Random.nextFloat() * 2.6f)
                                        }
                                        // 13%: Crouch-stalk wiggle -> graceful leap onto a visible card ledge!
                                        roll < 0.76f && candidateLedges.isNotEmpty() -> {
                                            val chosen = candidateLedges[Random.nextInt(candidateLedges.size)]
                                            val minLedgeX = (chosen.rect.left + 8f).coerceIn(marginPx, maxX)
                                            val maxLedgeX = (chosen.rect.right - catSizePx - 8f).coerceIn(minLedgeX, maxX)
                                            val targetX = if (maxLedgeX > minLedgeX) {
                                                minLedgeX + Random.nextFloat() * (maxLedgeX - minLedgeX)
                                            } else minLedgeX
                                            val targetY = (chosen.rect.top - catSizePx + 6f).coerceIn(topMinY, currentFloorY)
                                            startStalkAndJumpTo(targetX, targetY, chosen.id, withSound = false)
                                        }
                                        // 11%: Silky 8-frame quadruped stroll across current ledge or floor
                                        roll < 0.87f -> {
                                            val dir = if (posX < marginPx + 44f) 1f
                                            else if (posX > maxX - 44f) -1f
                                            else if (Random.nextBoolean()) 1f else -1f
                                            facingRight = dir > 0f
                                            velX = dir * (74f + Random.nextFloat() * 34f)
                                            setState(MascotBehavior.WALKING, 1.8f + Random.nextFloat() * 2.0f)
                                        }
                                        // 6%: 4-frame belly-up playful roll
                                        roll < 0.93f -> {
                                            actionParticleTimer = 0.35f
                                            setState(MascotBehavior.ROLLING, 2.6f + Random.nextFloat() * 0.9f)
                                        }
                                        // 5%: Climb side wall -> claws-out Wall Slide!
                                        roll < 0.98f && (posX < marginPx + 76f || posX > maxX - 76f) -> {
                                            climbWallRight = posX > stageW * 0.5f
                                            posX = if (climbWallRight) maxX else marginPx
                                            activeLedgeId = null
                                            velX = 0f
                                            velY = -(105f + Random.nextFloat() * 35f)
                                            setState(MascotBehavior.CLIMBING_WALL, 1.4f + Random.nextFloat() * 1.0f)
                                        }
                                        activeLedgeId != null -> {
                                            activeLedgeId = null
                                            val targetX = (posX + (Random.nextFloat() * 140f - 70f)).coerceIn(marginPx, maxX)
                                            startStalkAndJumpTo(targetX, currentFloorY, null, withSound = false)
                                        }
                                        else -> {
                                            actionParticleTimer = 0.4f
                                            setState(MascotBehavior.MEOWING, 1.6f)
                                        }
                                    }
                                }
                            }
                        }

                        MascotBehavior.WALKING -> {
                            // 8-frame quadruped gait synced tightly to horizontal pixels travelled!
                            walkDistAccum += abs(velX * dt) * 0.088f
                            posX += velX * dt
                            val liveLedge = activeLedgeId?.let { perchRegistry?.getLedgeRect(it) }
                            if (liveLedge != null) {
                                val minLX = (liveLedge.left + 4f).coerceIn(marginPx, maxX)
                                val maxLX = (liveLedge.right - catSizePx - 4f).coerceIn(minLX, maxX)
                                if (posX <= minLX) {
                                    posX = minLX
                                    velX = abs(velX)
                                    facingRight = true
                                } else if (posX >= maxLX) {
                                    posX = maxLX
                                    velX = -abs(velX)
                                    facingRight = false
                                }
                                posY = (liveLedge.top - catSizePx + 6f).coerceIn(topMinY, currentFloorY)
                            } else {
                                activeLedgeId = null
                                if (posX <= marginPx) {
                                    posX = marginPx
                                    if (Random.nextFloat() < 0.40f) {
                                        climbWallRight = false
                                        velX = 0f
                                        velY = -(108f + Random.nextFloat() * 35f)
                                        setState(MascotBehavior.CLIMBING_WALL, 1.5f + Random.nextFloat() * 1.1f)
                                    } else {
                                        velX = abs(velX)
                                        facingRight = true
                                    }
                                } else if (posX >= maxX) {
                                    posX = maxX
                                    if (Random.nextFloat() < 0.40f) {
                                        climbWallRight = true
                                        velX = 0f
                                        velY = -(108f + Random.nextFloat() * 35f)
                                        setState(MascotBehavior.CLIMBING_WALL, 1.5f + Random.nextFloat() * 1.1f)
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
                                val nextPick = Random.nextFloat()
                                when {
                                    nextPick < 0.28f -> {
                                        actionParticleTimer = 0.45f
                                        setState(MascotBehavior.GROOMING, 3.2f)
                                    }
                                    nextPick < 0.50f -> {
                                        actionParticleTimer = 0.4f
                                        setState(MascotBehavior.STRETCHING, 2.8f)
                                    }
                                    nextPick < 0.66f -> {
                                        actionParticleTimer = 0.35f
                                        setState(MascotBehavior.MEOWING, 1.5f)
                                    }
                                    else -> {
                                        idleVariant = Random.nextInt(4)
                                        setState(MascotBehavior.IDLE, 2.4f + Random.nextFloat() * 2.0f)
                                    }
                                }
                            }
                        }

                        MascotBehavior.CLIMBING_WALL -> {
                            walkDistAccum += abs(velY * dt) * 0.055f
                            posX = if (climbWallRight) maxX else marginPx
                            posY += velY * dt
                            stateTimer -= dt
                            val topClimbLimit = topMinY + with(density) { 48.dp.toPx() }
                            if (posY <= topClimbLimit || stateTimer <= 0f) {
                                posY = posY.coerceAtLeast(topClimbLimit)
                                // Authentic real-cat wall claw-slide down the edge after climbing up!
                                if (posY < currentFloorY - 90f && Random.nextFloat() < 0.72f) {
                                    beginWallClawSlide(wallRight = climbWallRight, announce = false)
                                } else {
                                    val nearbyLedge = namedLedges.minByOrNull { abs(it.rect.top - (posY + catSizePx)) }
                                    if (nearbyLedge != null && Random.nextFloat() < 0.68f) {
                                        val minLX = (nearbyLedge.rect.left + 8f).coerceIn(marginPx, maxX)
                                        val maxLX = (nearbyLedge.rect.right - catSizePx - 8f).coerceIn(minLX, maxX)
                                        val targetX = if (climbWallRight) maxLX else minLX
                                        val targetY = (nearbyLedge.rect.top - catSizePx + 6f).coerceIn(topMinY, currentFloorY)
                                        launchJumpTo(targetX, targetY, nearbyLedge.id)
                                    } else {
                                        setState(MascotBehavior.FALLING, 1.2f)
                                        velX = if (climbWallRight) -135f else 135f
                                        velY = -170f
                                        facingRight = !climbWallRight
                                    }
                                }
                            } else if (posY >= currentFloorY) {
                                posY = currentFloorY
                                velY = 0f
                                squashX = 1.18f
                                squashY = 0.84f
                                idleVariant = 1
                                setState(MascotBehavior.IDLE, 2.2f)
                            }
                        }

                        MascotBehavior.WALL_SLIDING -> {
                            // Controlled claw-braking descent down left/right edge with fading scratch streaks!
                            posX = if (climbWallRight) maxX else marginPx
                            velY = (velY + 95f * dt).coerceAtMost(128f)
                            posY += velY * dt
                            stateTimer -= dt
                            scratchEmitTimer -= dt
                            if (scratchEmitTimer <= 0f) {
                                scratchEmitTimer = 0.24f
                                spawnScratchStreak(climbWallRight)
                                if (Random.nextFloat() < 0.45f) {
                                    spawnParticles(listOf("✦"), 1)
                                }
                            }
                            if (posY >= currentFloorY) {
                                posY = currentFloorY
                                velY = 0f
                                squashX = 1.24f
                                squashY = 0.78f
                                facingRight = !climbWallRight
                                actionParticleTimer = 0.4f
                                setState(MascotBehavior.GROOMING, 2.6f)
                            } else if (stateTimer <= 0f) {
                                // Hop gracefully off wall onto nearest ledge or floor
                                val nearbyLedge = namedLedges.firstOrNull { nl ->
                                    nl.rect.top in (posY + 20f)..(posY + catSizePx + 140f)
                                }
                                if (nearbyLedge != null) {
                                    val minLX = (nearbyLedge.rect.left + 8f).coerceIn(marginPx, maxX)
                                    val maxLX = (nearbyLedge.rect.right - catSizePx - 8f).coerceIn(minLX, maxX)
                                    val targetX = if (climbWallRight) maxLX else minLX
                                    val targetY = (nearbyLedge.rect.top - catSizePx + 6f).coerceIn(topMinY, currentFloorY)
                                    launchJumpTo(targetX, targetY, nearbyLedge.id)
                                } else {
                                    setState(MascotBehavior.FALLING, 1.2f)
                                    velX = if (climbWallRight) -125f else 125f
                                    velY = -165f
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

                            // Grab onto left/right wall into claw-slide when tossed swiftly into side edge!
                            val hitLeftWall = nextX <= marginPx && velX < -125f && posY < currentFloorY - 48f
                            val hitRightWall = nextX >= maxX && velX > 125f && posY < currentFloorY - 48f
                            if (hitLeftWall || hitRightWall) {
                                beginWallClawSlide(wallRight = hitRightWall, announce = true)
                            } else {
                                posX = nextX.coerceIn(marginPx, maxX)
                                if (nextX <= marginPx || nextX >= maxX) {
                                    velX = -velX * 0.45f
                                    facingRight = velX >= 0f
                                }

                                if (velY > 0f && toyMode == MascotToyMode.NONE) {
                                    val footCenterX = posX + catSizePx * 0.5f
                                    val landed = namedLedges.firstOrNull { nl ->
                                        footCenterX in (nl.rect.left + 6f)..(nl.rect.right - 6f) &&
                                            prevBottom <= nl.rect.top + 20f &&
                                            newBottom >= nl.rect.top
                                    }
                                    if (landed != null) {
                                        posY = (landed.rect.top - catSizePx + 6f).coerceIn(topMinY, currentFloorY)
                                        velX = 0f
                                        velY = 0f
                                        activeLedgeId = landed.id
                                        squashX = 1.24f
                                        squashY = 0.78f
                                        idleVariant = 2
                                        if (Random.nextFloat() < 0.38f) {
                                            actionParticleTimer = 0.45f
                                            setState(MascotBehavior.GROOMING, 3.0f)
                                        } else {
                                            setState(MascotBehavior.IDLE, 2.4f + Random.nextFloat() * 2.0f)
                                        }
                                        spawnParticles(listOf("✦"), 2)
                                    }
                                }

                                if (posY >= currentFloorY) {
                                    posY = currentFloorY
                                    velX = 0f
                                    velY = 0f
                                    activeLedgeId = null
                                    squashX = 1.24f
                                    squashY = 0.78f
                                    if (toyMode != MascotToyMode.NONE) {
                                        setState(MascotBehavior.CHASING_TOY, 12f)
                                    } else {
                                        val landRoll = Random.nextFloat()
                                        when {
                                            landRoll < 0.22f -> {
                                                actionParticleTimer = 0.35f
                                                setState(MascotBehavior.ROLLING, 2.4f)
                                            }
                                            landRoll < 0.46f -> {
                                                actionParticleTimer = 0.45f
                                                setState(MascotBehavior.GROOMING, 3.0f)
                                            }
                                            else -> {
                                                idleVariant = Random.nextInt(4)
                                                setState(MascotBehavior.IDLE, 2.2f + Random.nextFloat() * 2.0f)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        MascotBehavior.DRAGGED, MascotBehavior.CHIN_RUBBED, MascotBehavior.PRACTICE_DOCKED -> Unit
                    }
                }
            }
        }

        // Canvas for Wall Claw-Scratch Streaks, Glowing Laser Dot & Hand-Drawn Bouncing Yarn Ball
        MascotEffectsCanvas(
            toyMode = toyMode,
            laserX = laserX,
            laserY = laserY,
            yarnX = yarnX,
            yarnY = yarnY,
            yarnSpinDeg = yarnSpinDeg,
            scratches = scratches,
            isDark = isDark,
            onMoveLaser = { lx, ly ->
                laserX = lx.coerceIn(24f, (stageW - 24f).coerceAtLeast(24f))
                laserY = ly.coerceIn(topMinY + 24f, (floorY + catSizePx * 0.78f).coerceAtLeast(topMinY + 24f))
                lastLaserTouchMs = System.currentTimeMillis()
            }
        )

        // Floating >= 48.dp Toy Stop Chip when Laser or Yarn Ball is active
        MascotToyControlChip(
            toyMode = toyMode,
            topPadding = with(density) { (topSafePaddingPx + 8f).toDp() },
            onStopToy = {
                toyMode = MascotToyMode.NONE
                setState(MascotBehavior.IDLE, 2.4f)
                say("Chơi vui quá~ Quay lại học cùng bạn nha! ♥", 2_200L, MascotExpression.PURR_SMILE)
            },
            modifier = Modifier.align(Alignment.TopCenter)
        )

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

        // Resolve natural blinking + 40-frame dense sprite pose
        val naturalBlink = ((animPhase * 0.42f) % 10f) > 9.35f
        val activeExpression = expressionOverride ?: when {
            behavior == MascotBehavior.SLEEPING -> MascotExpression.CHILL_SLEEPY
            preferences.mascotHunger < 40 -> MascotExpression.PLEADING_EYES
            behavior == MascotBehavior.EATING || behavior == MascotBehavior.CELEBRATING || behavior == MascotBehavior.CHIN_RUBBED -> MascotExpression.PURR_SMILE
            else -> MascotExpression.HAPPY_SPARKLE
        }

        val pose = resolveMascotPose(
            behavior = behavior,
            activeExpression = activeExpression,
            naturalBlink = naturalBlink,
            idleVariant = idleVariant,
            walkDistAccum = walkDistAccum,
            animPhase = animPhase,
            stateTimer = stateTimer,
            stateDuration = stateDuration,
            velX = velX,
            velY = velY,
            facingRight = facingRight,
            climbWallRight = climbWallRight,
            stalkLookUp = stalkLookUp,
            dragTilt = dragTilt,
            flipSpinDeg = flipSpinDeg,
            reactionHoldSec = reactionHoldSec
        )

        val flipX = if (pose.isSideView) {
            if (behavior == MascotBehavior.CLIMBING_WALL || behavior == MascotBehavior.WALL_SLIDING) {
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
        if (behavior != MascotBehavior.CLIMBING_WALL && behavior != MascotBehavior.WALL_SLIDING && behavior != MascotBehavior.DRAGGED) {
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

        // Interactive Cat Sprite: Single-tap (Care), Double-tap (Flip), Back-and-forth rub (Chin Scratch!), Pull-away (Drag & Fling!)
        val rubThresholdPx = with(density) { 46.dp.toPx() }
        val liftThresholdPx = with(density) { 36.dp.toPx() }
        Box(
            modifier = Modifier
                .offset { IntOffset(posX.roundToInt(), (posY + pose.bobOffsetY).roundToInt()) }
                .size(catSizeDp)
                .pointerInput(isPracticeActive) {
                    detectTapGestures(
                        onTap = {
                            if (latestPracticeActive) {
                                latestOnPet()
                            } else if (behavior == MascotBehavior.SLEEPING) {
                                squashX = 1.12f
                                squashY = 0.88f
                                actionParticleTimer = 0.35f
                                setState(MascotBehavior.STRETCHING, 2.8f)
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
                                activeLedgeId = null
                                setState(MascotBehavior.JUMPING, 1.2f)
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
                    var dragVelX = 0f
                    var dragVelY = 0f
                    var dispX = 0f
                    var dispY = 0f
                    var rubAccumX = 0f
                    var lastDirX = 0
                    var reversals = 0
                    var isRubbing = false
                    var isDragging = false
                    var rewardedRub = false
                    var rubHeartCounter = 0f

                    detectDragGestures(
                        onDragStart = {
                            showCareCard = false
                            dragVelX = 0f
                            dragVelY = 0f
                            dispX = 0f
                            dispY = 0f
                            rubAccumX = 0f
                            lastDirX = 0
                            reversals = 0
                            isRubbing = false
                            isDragging = false
                            rewardedRub = false
                            rubHeartCounter = 0f
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            dispX += dragAmount.x
                            dispY += dragAmount.y

                            if (!isDragging) {
                                val dx = dragAmount.x
                                if (abs(dx) > 1.2f) {
                                    rubAccumX += abs(dx)
                                    val dir = if (dx > 0f) 1 else -1
                                    if (lastDirX != 0 && dir != lastDirX) {
                                        reversals++
                                    }
                                    lastDirX = dir
                                }

                                // Detect direct back-and-forth chin scratching!
                                if (!isRubbing && reversals >= 1 && rubAccumX > 22f && abs(dispY) < liftThresholdPx) {
                                    isRubbing = true
                                    velX = 0f
                                    velY = 0f
                                    setState(MascotBehavior.CHIN_RUBBED, 2.0f)
                                    audioPlayer.playPurr(0.42f)
                                    say("Gừ gừ~ Gãi cằm đã quá đi mất! ♥", 2_200L, MascotExpression.PURR_SMILE)
                                    spawnParticles(listOf("♥", "✦"), 4)
                                    if (!rewardedRub) {
                                        rewardedRub = true
                                        latestOnPet()
                                    }
                                }

                                if (isRubbing) {
                                    dragTilt = (dragAmount.x * 1.1f).coerceIn(-12f, 12f)
                                    rubHeartCounter += abs(dragAmount.x)
                                    if (rubHeartCounter > 42f) {
                                        rubHeartCounter = 0f
                                        spawnParticles(listOf("♥", "♪"), 1)
                                        audioPlayer.playPurr(0.32f)
                                    }
                                    return@detectDragGestures
                                }

                                // Exceeding pull distance lifts the cat cleanly into DRAGGED mode!
                                if (hypot(dispX, dispY) > rubThresholdPx || dispY < -liftThresholdPx) {
                                    isDragging = true
                                    activeLedgeId = null
                                    setState(MascotBehavior.DRAGGED, 1f)
                                    velX = 0f
                                    velY = 0f
                                    squashX = 0.92f
                                    squashY = 1.10f
                                    posX = (posX + dispX).coerceIn(8f, (stageW - catSizePx - 8f).coerceAtLeast(8f))
                                    posY = (posY + dispY).coerceIn(topMinY, floorY)
                                    audioPlayer.playMeow(0.35f)
                                    say("Meo~ Nhấc mình đi chơi hay thả vào cạnh tường nào?", 1_900L, MascotExpression.PLEADING_EYES)
                                }
                            } else {
                                posX = (posX + dragAmount.x).coerceIn(8f, (stageW - catSizePx - 8f).coerceAtLeast(8f))
                                posY = (posY + dragAmount.y).coerceIn(topMinY, floorY)
                                dragVelX = dragVelX * 0.55f + dragAmount.x * 30f
                                dragVelY = dragVelY * 0.55f + dragAmount.y * 30f
                                dragTilt = (dragAmount.x * 1.4f).coerceIn(-26f, 26f)
                                if (abs(dragAmount.x) > 1.5f) {
                                    facingRight = dragAmount.x > 0f
                                }
                            }
                        },
                        onDragEnd = {
                            if (isRubbing) {
                                actionParticleTimer = 0.35f
                                setState(MascotBehavior.ROLLING, 2.2f)
                            } else if (isDragging) {
                                velX = dragVelX.coerceIn(-720f, 720f)
                                velY = dragVelY.coerceIn(-580f, 380f)
                                setState(MascotBehavior.FALLING, 1.4f)
                            }
                        },
                        onDragCancel = {
                            if (isRubbing) {
                                setState(MascotBehavior.IDLE, 2.0f)
                            } else if (isDragging) {
                                velX = 0f
                                velY = 0f
                                setState(MascotBehavior.FALLING, 1.4f)
                            }
                        }
                    )
                }
                .testTag("mascot_cat_avatar"),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = pose.drawableRes),
                contentDescription = "Linh vật ${preferences.mascotName}",
                colorFilter = if (isDark) DARK_MODE_INVERT_FILTER else null,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = flipX * squashX * pose.extraScaleX
                        scaleY = squashY * pose.breatheScaleY
                        rotationZ = pose.rotationDeg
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

        // Compact Care Popover (Feed / Pet / Interactive Toys / Lifelike Tricks including Wall Claw-Slide!)
        MascotCarePopover(
            visible = showCareCard && !isPracticeActive,
            preferences = preferences,
            isDark = isDark,
            successColor = successColor,
            warningColor = warningColor,
            errorColor = errorColor,
            bottomPadding = with(density) { (bottomSafePaddingPx + bottomNavPx + 14f).toDp() },
            onClose = { showCareCard = false },
            onFeed = {
                onFeed()
                showCareCard = false
            },
            onPet = {
                onPet()
                showCareCard = false
            },
            onStartLaser = { startLaserToy() },
            onStartYarnBall = { startYarnBallToy() },
            onGroom = { triggerGrooming(withSound = true) },
            onRoll = { triggerBellyRoll(withSound = true) },
            onStretch = { triggerStretchKnead(withSound = true) },
            onWallSlide = { triggerWallSlideShowcase() },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}
