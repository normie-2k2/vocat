package com.example.ui.components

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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private enum class MascotBehavior {
    IDLE,
    SLEEPING,
    WALKING,
    ZOOMIES,
    JUMPING,
    FALLING,
    CLIMBING_WALL,
    DRAGGED,
    EATING,
    CELEBRATING,
    PRACTICE_DOCKED
}

private enum class MascotExpression {
    HAPPY_SPARKLE,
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

    val isDark = LocalIsDarkTheme.current
    val density = LocalDensity.current
    val perchRegistry = LocalMascotPerchRegistry.current
    val successColor = if (isDark) SuccessGreenDark else SuccessGreenLight
    val warningColor = if (isDark) WarningAmberDark else WarningAmberLight
    val errorColor = MaterialTheme.colorScheme.error

    val latestPracticeActive by rememberUpdatedState(isPracticeActive)
    val latestPreferences by rememberUpdatedState(preferences)
    val latestHasBottomNav by rememberUpdatedState(hasBottomNav)

    val catSizeDp = if (isPracticeActive) 54.dp else 68.dp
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
        var squashX by remember { mutableFloatStateOf(1f) }
        var squashY by remember { mutableFloatStateOf(1f) }
        var dragTilt by remember { mutableFloatStateOf(0f) }
        var reactionHoldSec by remember { mutableFloatStateOf(0f) }
        var flipSpinDeg by remember { mutableFloatStateOf(0f) }
        var sleepParticleTimer by remember { mutableFloatStateOf(0f) }
        var zoomieParticleTimer by remember { mutableFloatStateOf(0f) }
        var startZoomiesAfterEat by remember { mutableStateOf(false) }
        var showCareCard by remember { mutableStateOf(false) }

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
                        x = baseX + Random.nextFloat() * 32f - 16f,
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

        fun startJumpTo(targetX: Float, targetY: Float, targetLedge: Rect?) {
            val dx = targetX - posX
            val dy = targetY - posY
            val flightTime = (0.42f + (abs(dx) / 900f).coerceAtMost(0.28f))
            val gravity = 1950f
            velX = dx / flightTime
            velY = (dy - 0.5f * gravity * flightTime * flightTime) / flightTime
            facingRight = dx >= 0f
            activeLedge = targetLedge
            behavior = MascotBehavior.JUMPING
            squashX = 0.86f
            squashY = 1.18f
        }

        // React to external cues (cheering right/wrong answers, word added, fed, level up, petted)
        LaunchedEffect(mascotCue?.id) {
            val cue = mascotCue ?: return@LaunchedEffect
            when (cue.type) {
                MascotCueType.CHEER_CORRECT -> {
                    say(cue.message, 2_200L, MascotExpression.HAPPY_SPARKLE)
                    squashX = 0.84f
                    squashY = 1.22f
                    reactionHoldSec = 0.85f
                    if (!latestPracticeActive) behavior = MascotBehavior.CELEBRATING
                    spawnParticles(listOf("★", "✦", "♥"), 5)
                }
                MascotCueType.ENCOURAGE_WRONG -> {
                    say(cue.message, 2_400L, MascotExpression.CHILL_SLEEPY)
                    squashX = 1.10f
                    squashY = 0.90f
                    reactionHoldSec = 0.7f
                }
                MascotCueType.SESSION_COMPLETE -> {
                    say(cue.message, 3_600L, MascotExpression.HAPPY_SPARKLE)
                    squashX = 0.82f
                    squashY = 1.25f
                    reactionHoldSec = 1.6f
                    behavior = MascotBehavior.CELEBRATING
                    spawnParticles(listOf("🐟", "★", "♥", "✦"), 8)
                }
                MascotCueType.WORD_ADDED -> {
                    say(cue.message, 2_800L, MascotExpression.HAPPY_SPARKLE)
                    squashX = 0.86f
                    squashY = 1.18f
                    reactionHoldSec = 1.1f
                    spawnParticles(listOf("🐟", "✦"), 4)
                }
                MascotCueType.FED -> {
                    say(cue.message, 2_800L, MascotExpression.HAPPY_SPARKLE)
                    squashX = 1.16f
                    squashY = 0.86f
                    reactionHoldSec = 1.15f
                    startZoomiesAfterEat = true
                    if (!latestPracticeActive) behavior = MascotBehavior.EATING
                    spawnParticles(listOf("♥", "🐟", "✦"), 7)
                }
                MascotCueType.LEVEL_UP -> {
                    say(cue.message, 3_800L, MascotExpression.HAPPY_SPARKLE)
                    squashX = 0.80f
                    squashY = 1.28f
                    reactionHoldSec = 1.8f
                    startZoomiesAfterEat = true
                    if (!latestPracticeActive) behavior = MascotBehavior.CELEBRATING
                    spawnParticles(listOf("★", "✦", "♥", "🐟"), 10)
                }
                MascotCueType.PETTED -> {
                    say(cue.message, 2_500L, MascotExpression.HAPPY_SPARKLE)
                    squashX = 1.14f
                    squashY = 0.88f
                    reactionHoldSec = 0.9f
                    spawnParticles(listOf("♥", "✦"), 5)
                }
                MascotCueType.HUNGRY_REMINDER -> {
                    say(cue.message, 3_400L, MascotExpression.CHILL_SLEEPY)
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
                velX = -60f
                velY = 0f
                stateTimer = 1.2f
            }
        }

        // 60fps autonomous physics, climbing, card-perching, and particle loop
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
                        // Gently pause roaming while user is interacting with the Care Popover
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

                    when (behavior) {
                        MascotBehavior.EATING, MascotBehavior.CELEBRATING -> {
                            if (reactionHoldSec <= 0f) {
                                if (startZoomiesAfterEat) {
                                    startZoomiesAfterEat = false
                                    behavior = MascotBehavior.ZOOMIES
                                    facingRight = Random.nextBoolean()
                                    velX = (if (facingRight) 1f else -1f) * 235f
                                    stateTimer = 2.2f
                                    say("No căng bụng rồi, chạy tung tăng thôi! ★", 2_200L, MascotExpression.HAPPY_SPARKLE)
                                } else {
                                    behavior = MascotBehavior.IDLE
                                    stateTimer = 1.4f
                                }
                            }
                        }

                        MascotBehavior.SLEEPING -> {
                            val curLedge = activeLedge
                            if (curLedge != null && ledges.none { abs(it.top - curLedge.top) < 28f && posX + catSizePx * 0.5f in (it.left - 16f)..(it.right + 16f) }) {
                                activeLedge = null
                                behavior = MascotBehavior.FALLING
                                velY = 0f
                            } else {
                                sleepParticleTimer -= dt
                                if (sleepParticleTimer <= 0f) {
                                    sleepParticleTimer = 1.35f
                                    spawnParticles(listOf("Z", "z"), 1)
                                }
                                stateTimer -= dt
                                if (stateTimer <= 0f) {
                                    behavior = MascotBehavior.IDLE
                                    squashX = 0.90f
                                    squashY = 1.12f
                                    stateTimer = 1.2f
                                }
                            }
                        }

                        MascotBehavior.ZOOMIES -> {
                            posX += velX * dt
                            zoomieParticleTimer -= dt
                            if (zoomieParticleTimer <= 0f) {
                                zoomieParticleTimer = 0.24f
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
                                behavior = MascotBehavior.IDLE
                                stateTimer = 1.4f
                            }
                        }

                        MascotBehavior.IDLE -> {
                            // Verify active ledge still exists roughly at our feet
                            val curLedge = activeLedge
                            if (curLedge != null && ledges.none { abs(it.top - curLedge.top) < 28f && posX + catSizePx * 0.5f in (it.left - 16f)..(it.right + 16f) }) {
                                activeLedge = null
                                behavior = MascotBehavior.FALLING
                                velY = 0f
                            } else {
                                stateTimer -= dt
                                // Occasional friendly encouragement or hunger reminder
                                if (speechText == null && nowMs - lastIdleTalkMs > 18_000L && Random.nextFloat() < 0.015f) {
                                    lastIdleTalkMs = nowMs
                                    val hunger = latestPreferences.mascotHunger
                                    if (hunger < 40) {
                                        say("Meo~ Bụng đói quá, làm bài kiếm hạt cá nha!", 3_000L, MascotExpression.CHILL_SLEEPY)
                                    } else {
                                        val idleLines = listOf(
                                            "Hôm nay học thêm vài từ mới cùng mình nhé!",
                                            "Meo~ Chạm đúp để mình nhảy nhào lộn xem nè!",
                                            "Cố lên bạn ơi, mình luôn cổ vũ bạn đó!",
                                            "Kéo quăng mình lên cạnh màn hình để mình leo trèo đi!"
                                        )
                                        say(idleLines[(idleLineIdx++) % idleLines.size], 2_700L, MascotExpression.HAPPY_SPARKLE)
                                    }
                                }

                                if (stateTimer <= 0f) {
                                    val roll = Random.nextFloat()
                                    val candidateLedges = ledges.filter { rect ->
                                        val targetY = (rect.top - catSizePx + 6f).coerceIn(topMinY, currentFloorY)
                                        abs(targetY - posY) > 26f
                                    }
                                    when {
                                        // 36% chance: jump playfully onto a visible card/cell ledge!
                                        roll < 0.36f && candidateLedges.isNotEmpty() -> {
                                            val chosen = candidateLedges[Random.nextInt(candidateLedges.size)]
                                            val minLedgeX = (chosen.left + 8f).coerceIn(marginPx, maxX)
                                            val maxLedgeX = (chosen.right - catSizePx - 8f).coerceIn(minLedgeX, maxX)
                                            val targetX = if (maxLedgeX > minLedgeX) {
                                                minLedgeX + Random.nextFloat() * (maxLedgeX - minLedgeX)
                                            } else {
                                                minLedgeX
                                            }
                                            val targetY = (chosen.top - catSizePx + 6f).coerceIn(topMinY, currentFloorY)
                                            startJumpTo(targetX, targetY, chosen)
                                        }
                                        // 18% chance: climb the left or right screen wall!
                                        roll < 0.54f && (posX < marginPx + 52f || posX > maxX - 52f) -> {
                                            climbWallRight = posX > stageW * 0.5f
                                            posX = if (climbWallRight) maxX else marginPx
                                            activeLedge = null
                                            velX = 0f
                                            velY = if (posY > stageH * 0.42f) -(95f + Random.nextFloat() * 45f) else (85f + Random.nextFloat() * 40f)
                                            behavior = MascotBehavior.CLIMBING_WALL
                                            stateTimer = 1.6f + Random.nextFloat() * 1.4f
                                        }
                                        // 32% chance: walk smoothly across the current card ledge or floor
                                        roll < 0.86f -> {
                                            val dir = if (posX < marginPx + 40f) 1f
                                            else if (posX > maxX - 40f) -1f
                                            else if (Random.nextBoolean()) 1f else -1f
                                            facingRight = dir > 0f
                                            velX = dir * (78f + Random.nextFloat() * 42f)
                                            behavior = MascotBehavior.WALKING
                                            stateTimer = 1.5f + Random.nextFloat() * 2.2f
                                        }
                                        // 8% chance: take a short cozy catnap with Zzz!
                                        roll < 0.94f -> {
                                            behavior = MascotBehavior.SLEEPING
                                            sleepParticleTimer = 0.4f
                                            stateTimer = 3.8f + Random.nextFloat() * 2.6f
                                        }
                                        // 6% chance: hop down to the floor if perched high
                                        activeLedge != null -> {
                                            activeLedge = null
                                            val targetX = (posX + (Random.nextFloat() * 140f - 70f)).coerceIn(marginPx, maxX)
                                            startJumpTo(targetX, currentFloorY, null)
                                        }
                                        else -> {
                                            stateTimer = 1.4f + Random.nextFloat() * 1.5f
                                        }
                                    }
                                }
                            }
                        }

                        MascotBehavior.WALKING -> {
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
                                behavior = MascotBehavior.IDLE
                                stateTimer = 1.3f + Random.nextFloat() * 2.0f
                            }
                        }

                        MascotBehavior.CLIMBING_WALL -> {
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
                                squashX = 1.16f
                                squashY = 0.85f
                                behavior = MascotBehavior.IDLE
                                stateTimer = 1.4f
                            } else if (stateTimer <= 0f) {
                                // Leap off the wall onto a nearby card ledge or floor!
                                val nearbyLedge = ledges.minByOrNull { abs(it.top - (posY + catSizePx)) }
                                if (nearbyLedge != null && Random.nextFloat() < 0.72f) {
                                    val minLX = (nearbyLedge.left + 8f).coerceIn(marginPx, maxX)
                                    val maxLX = (nearbyLedge.right - catSizePx - 8f).coerceIn(minLX, maxX)
                                    val targetX = if (climbWallRight) maxLX else minLX
                                    val targetY = (nearbyLedge.top - catSizePx + 6f).coerceIn(topMinY, currentFloorY)
                                    startJumpTo(targetX, targetY, nearbyLedge)
                                } else {
                                    behavior = MascotBehavior.FALLING
                                    velX = if (climbWallRight) -130f else 130f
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
                                }

                                // Land on any visible card ledge crossed while descending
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
                                        squashX = 1.22f
                                        squashY = 0.80f
                                        behavior = MascotBehavior.IDLE
                                        stateTimer = 1.4f + Random.nextFloat() * 1.8f
                                        spawnParticles(listOf("✦"), 2)
                                    }
                                }

                                if (posY >= currentFloorY) {
                                    posY = currentFloorY
                                    velX = 0f
                                    velY = 0f
                                    activeLedge = null
                                    squashX = 1.22f
                                    squashY = 0.80f
                                    behavior = MascotBehavior.IDLE
                                    stateTimer = 1.2f + Random.nextFloat() * 1.8f
                                }
                            }
                        }

                        MascotBehavior.DRAGGED, MascotBehavior.PRACTICE_DOCKED -> Unit
                    }
                }
            }
        }

        // Render floating hearts / sparkles / fish particles
        particles.forEach { p ->
            Text(
                text = p.symbol,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = p.life.coerceIn(0f, 1f)),
                modifier = Modifier
                    .offset { IntOffset(p.x.roundToInt(), p.y.roundToInt()) }
            )
        }

        // Determine active expression
        val activeExpression = expressionOverride ?: when {
            behavior == MascotBehavior.DRAGGED || behavior == MascotBehavior.SLEEPING -> MascotExpression.CHILL_SLEEPY
            preferences.mascotHunger < 40 -> MascotExpression.CHILL_SLEEPY
            behavior == MascotBehavior.EATING || behavior == MascotBehavior.CELEBRATING || behavior == MascotBehavior.ZOOMIES -> MascotExpression.HAPPY_SPARKLE
            behavior == MascotBehavior.IDLE && sin(animPhase * 0.25f) > 0.78f -> MascotExpression.CHILL_SLEEPY
            else -> MascotExpression.HAPPY_SPARKLE
        }

        // Dynamic body bounce & tilt
        val waddleRotation = when (behavior) {
            MascotBehavior.WALKING -> sin(animPhase * 2.1f) * 6.5f
            MascotBehavior.ZOOMIES -> sin(animPhase * 4.0f) * 11f
            MascotBehavior.CLIMBING_WALL -> (if (climbWallRight) -24f else 24f) + sin(animPhase * 2.6f) * 5f
            MascotBehavior.DRAGGED -> dragTilt
            MascotBehavior.CELEBRATING -> sin(animPhase * 3.0f) * 9f
            MascotBehavior.EATING -> sin(animPhase * 3.4f) * 5f
            MascotBehavior.SLEEPING -> sin(animPhase * 0.45f) * 1.5f
            MascotBehavior.IDLE, MascotBehavior.PRACTICE_DOCKED -> sin(animPhase * 0.75f) * 2.2f
            MascotBehavior.JUMPING, MascotBehavior.FALLING -> (velX * 0.025f).coerceIn(-14f, 14f)
        } + flipSpinDeg
        val bobOffsetY = when (behavior) {
            MascotBehavior.WALKING -> -abs(sin(animPhase * 2.1f)) * 5.5f
            MascotBehavior.ZOOMIES -> -abs(sin(animPhase * 4.0f)) * 10f
            MascotBehavior.CELEBRATING -> -abs(sin(animPhase * 2.8f)) * 12f
            MascotBehavior.EATING -> -abs(sin(animPhase * 3.2f)) * 4.5f
            MascotBehavior.SLEEPING -> 3.5f
            MascotBehavior.PRACTICE_DOCKED -> if (reactionHoldSec > 0f) -abs(sin(animPhase * 3.0f)) * 9f else -sin(animPhase * 0.7f) * 1.8f
            else -> 0f
        }
        val breatheScaleY = when (behavior) {
            MascotBehavior.IDLE -> 1f + sin(animPhase * 0.8f) * 0.028f
            MascotBehavior.SLEEPING -> 0.88f + sin(animPhase * 0.55f) * 0.04f
            else -> 1f
        }
        val sleepScaleX = if (behavior == MascotBehavior.SLEEPING) 1.12f else 1f
        val flipX = if (facingRight) -1f else 1f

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
            val shadowScale = if (behavior == MascotBehavior.JUMPING || behavior == MascotBehavior.FALLING) 0.55f else 1f
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (posX + catSizePx * 0.18f).roundToInt(),
                            (posY + catSizePx - with(density) { 8.dp.toPx() }).roundToInt()
                        )
                    }
                    .size(width = catSizeDp * 0.64f, height = 7.dp)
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
                                behavior = MascotBehavior.IDLE
                                squashX = 0.84f
                                squashY = 1.20f
                                stateTimer = 1.6f
                                say("Ơ! Gọi mình dậy học bài à? ★", 2_200L, MascotExpression.HAPPY_SPARKLE)
                                spawnParticles(listOf("!", "★"), 3)
                            } else {
                                showCareCard = !showCareCard
                                if (showCareCard) {
                                    squashX = 1.12f
                                    squashY = 0.90f
                                }
                            }
                        },
                        onDoubleTap = {
                            if (!latestPracticeActive) {
                                showCareCard = false
                                activeLedge = null
                                behavior = MascotBehavior.JUMPING
                                velX = (if (facingRight) 1f else -1f) * 145f
                                velY = -620f
                                flipSpinDeg = 360f
                                squashX = 0.82f
                                squashY = 1.24f
                                say("Meo~! Nhảy cao nhào lộn luôn nè! ★", 2_200L, MascotExpression.HAPPY_SPARKLE)
                                spawnParticles(listOf("★", "✦", "♥"), 6)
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
                            say("Ối! Nhấc mình lên chơi hay thả lên ô nào?", 1_900L, MascotExpression.CHILL_SLEEPY)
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
                painter = painterResource(
                    id = if (activeExpression == MascotExpression.HAPPY_SPARKLE) {
                        R.drawable.mascot_cat_happy
                    } else {
                        R.drawable.mascot_cat_chill
                    }
                ),
                contentDescription = "Linh vật ${preferences.mascotName}",
                colorFilter = if (isDark) DARK_MODE_INVERT_FILTER else null,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = flipX * squashX * sleepScaleX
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

        // Compact Care Popover (Feed / Pet / Fullness / XP & Level)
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
                    .widthIn(max = 360.dp)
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
                                    id = if (preferences.mascotHunger < 40) R.drawable.mascot_cat_chill else R.drawable.mascot_cat_happy
                                ),
                                contentDescription = null,
                                colorFilter = if (isDark) DARK_MODE_INVERT_FILTER else null,
                                modifier = Modifier.size(40.dp)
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

                    // Feed & Pet action buttons (>= 48.dp height)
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
