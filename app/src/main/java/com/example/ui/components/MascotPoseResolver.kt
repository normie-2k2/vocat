package com.example.ui.components

import android.media.SoundPool
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import com.example.R
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

internal enum class MascotBehavior {
    IDLE,
    SLEEPING,
    READING_REST,
    CURIOUS_LOOK,
    CHIN_RUBBED,
    WALKING,
    ZOOMIES,
    CHASING_TOY,
    STALKING,
    JUMPING,
    FALLING,
    CLIMBING_WALL,
    WALL_SLIDING,
    ROLLING,
    STRETCHING,
    GROOMING,
    MEOWING,
    DRAGGED,
    EATING,
    CELEBRATING,
    PRACTICE_DOCKED
}

internal enum class MascotExpression {
    HAPPY_SPARKLE,
    PURR_SMILE,
    PLEADING_EYES,
    CHILL_SLEEPY
}

internal enum class MascotToyMode {
    NONE,
    LASER,
    YARN_BALL
}

internal data class MascotParticle(
    val id: Long,
    val symbol: String,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float = 1f
)

internal data class WallScratchStreak(
    val id: Long,
    val x: Float,
    val y: Float,
    val isRightWall: Boolean,
    var life: Float = 1f
)

internal val DARK_MODE_INVERT_FILTER = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            -1f, 0f, 0f, 0f, 250f,
            0f, -1f, 0f, 0f, 250f,
            0f, 0f, -1f, 0f, 250f,
            0f, 0f, 0f, 1f, 0f
        )
    )
)

internal class MascotAudioPlayer(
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

    fun playPurr(volume: Float = 0.36f) {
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

internal data class MascotPoseRenderInfo(
    val drawableRes: Int,
    val isSideView: Boolean,
    val rotationDeg: Float,
    val bobOffsetY: Float,
    val extraScaleX: Float,
    val breatheScaleY: Float
)

private val WALK_CYCLE_8 = intArrayOf(
    R.drawable.mascot_pose_walk1,
    R.drawable.mascot_pose_walk1b,
    R.drawable.mascot_pose_walk2,
    R.drawable.mascot_pose_walk2b,
    R.drawable.mascot_pose_walk3,
    R.drawable.mascot_pose_walk3b,
    R.drawable.mascot_pose_walk4,
    R.drawable.mascot_pose_walk4b
)

private val GALLOP_CYCLE_4 = intArrayOf(
    R.drawable.mascot_pose_gallop,
    R.drawable.mascot_pose_gallop2,
    R.drawable.mascot_pose_leap,
    R.drawable.mascot_pose_run
)

private val ROLL_CYCLE_4 = intArrayOf(
    R.drawable.mascot_pose_roll0,
    R.drawable.mascot_pose_roll,
    R.drawable.mascot_pose_roll2,
    R.drawable.mascot_pose_roll3
)

private val STRETCH_CYCLE_5 = intArrayOf(
    R.drawable.mascot_pose_stretch0,
    R.drawable.mascot_pose_stretch0b,
    R.drawable.mascot_pose_stretch1,
    R.drawable.mascot_pose_stretch1b,
    R.drawable.mascot_pose_stretch2
)

private val GROOM_CYCLE_6 = intArrayOf(
    R.drawable.mascot_pose_groom0,
    R.drawable.mascot_pose_groom1,
    R.drawable.mascot_pose_groom2,
    R.drawable.mascot_pose_groom2b,
    R.drawable.mascot_pose_groom3b,
    R.drawable.mascot_pose_groom3
)

internal fun resolveMascotPose(
    behavior: MascotBehavior,
    activeExpression: MascotExpression,
    naturalBlink: Boolean,
    idleVariant: Int,
    walkDistAccum: Float,
    animPhase: Float,
    stateTimer: Float,
    stateDuration: Float,
    velX: Float,
    velY: Float,
    facingRight: Boolean,
    climbWallRight: Boolean,
    stalkLookUp: Boolean,
    dragTilt: Float,
    flipSpinDeg: Float,
    reactionHoldSec: Float
): MascotPoseRenderInfo {
    val walkIdx = ((walkDistAccum.toInt() % WALK_CYCLE_8.size) + WALK_CYCLE_8.size) % WALK_CYCLE_8.size
    val gallopIdx = (((animPhase * 2.1f).toInt() % GALLOP_CYCLE_4.size) + GALLOP_CYCLE_4.size) % GALLOP_CYCLE_4.size
    val rollIdx = (((animPhase * 1.15f).toInt() % ROLL_CYCLE_4.size) + ROLL_CYCLE_4.size) % ROLL_CYCLE_4.size
    val slideIdx = (((animPhase * 1.9f).toInt() % 2) + 2) % 2
    val climbIdx = ((walkDistAccum.toInt() % 2) + 2) % 2

    val progress = if (stateDuration > 0.05f) {
        (1f - (stateTimer / stateDuration)).coerceIn(0f, 0.999f)
    } else 0f

    val (drawableRes, isSideView) = when (behavior) {
        MascotBehavior.WALKING -> WALK_CYCLE_8[walkIdx] to true

        MascotBehavior.ZOOMIES, MascotBehavior.CHASING_TOY -> {
            if (abs(velX) < 135f) {
                WALK_CYCLE_8[walkIdx] to true
            } else {
                GALLOP_CYCLE_4[gallopIdx] to true
            }
        }

        MascotBehavior.STALKING ->
            (if (stalkLookUp) R.drawable.mascot_pose_stalk2 else R.drawable.mascot_pose_stalk1) to true

        MascotBehavior.JUMPING, MascotBehavior.FALLING -> when {
            velY < -140f -> R.drawable.mascot_pose_leap_up
            velY > 150f -> R.drawable.mascot_pose_leap_down
            else -> R.drawable.mascot_pose_leap
        } to true

        MascotBehavior.ROLLING -> ROLL_CYCLE_4[rollIdx] to true

        MascotBehavior.STRETCHING -> {
            val sIdx = (progress * STRETCH_CYCLE_5.size).toInt().coerceIn(0, STRETCH_CYCLE_5.lastIndex)
            STRETCH_CYCLE_5[sIdx] to true
        }

        MascotBehavior.GROOMING -> {
            val gIdx = when {
                progress < 0.14f -> 0
                progress > 0.80f -> 5
                else -> 1 + (((animPhase * 0.95f).toInt() % 4) + 4) % 4
            }
            GROOM_CYCLE_6[gIdx.coerceIn(0, GROOM_CYCLE_6.lastIndex)] to true
        }

        MascotBehavior.MEOWING ->
            (if (((animPhase * 0.7f).toInt() % 2) == 0) R.drawable.mascot_pose_meow else R.drawable.mascot_pose_sit_happy) to true

        MascotBehavior.CLIMBING_WALL ->
            (if (climbIdx == 0) R.drawable.mascot_pose_leap_up else R.drawable.mascot_pose_stretch0) to true

        MascotBehavior.WALL_SLIDING ->
            (if (slideIdx == 0) R.drawable.mascot_pose_slide1 else R.drawable.mascot_pose_slide2) to true

        MascotBehavior.CHIN_RUBBED ->
            (if (((animPhase * 1.2f).toInt() % 2) == 0) R.drawable.mascot_pose_groom3 else R.drawable.mascot_pose_smile) to (((animPhase * 1.2f).toInt() % 2) == 0)

        MascotBehavior.CURIOUS_LOOK ->
            (if (naturalBlink) R.drawable.mascot_pose_sit_blink else R.drawable.mascot_pose_sit_tilt) to false

        MascotBehavior.READING_REST -> when {
            naturalBlink -> R.drawable.mascot_pose_sit_blink to false
            ((animPhase * 0.16f).toInt() % 3) == 1 -> R.drawable.mascot_pose_groom3b to true
            else -> R.drawable.mascot_pose_sit_side to true
        }

        MascotBehavior.DRAGGED -> R.drawable.mascot_pose_plead to false

        MascotBehavior.EATING ->
            (if ((rollIdx % 2) == 0) R.drawable.mascot_pose_smile else R.drawable.mascot_pose_sit_happy) to ((rollIdx % 2) != 0)

        MascotBehavior.CELEBRATING -> when (gallopIdx) {
            0 -> R.drawable.mascot_pose_leap
            1 -> R.drawable.mascot_pose_sit_happy
            2 -> R.drawable.mascot_pose_meow
            else -> R.drawable.mascot_pose_gallop2
        } to true

        MascotBehavior.SLEEPING -> R.drawable.mascot_cat_chill to false

        MascotBehavior.PRACTICE_DOCKED -> when {
            activeExpression == MascotExpression.PURR_SMILE -> R.drawable.mascot_pose_smile to false
            activeExpression == MascotExpression.PLEADING_EYES -> R.drawable.mascot_pose_plead to false
            activeExpression == MascotExpression.CHILL_SLEEPY -> R.drawable.mascot_cat_chill to false
            naturalBlink -> R.drawable.mascot_pose_sit_blink to false
            else -> R.drawable.mascot_cat_happy to false
        }

        MascotBehavior.IDLE -> when {
            activeExpression == MascotExpression.PLEADING_EYES -> R.drawable.mascot_pose_plead to false
            activeExpression == MascotExpression.PURR_SMILE && idleVariant == 0 -> R.drawable.mascot_pose_smile to false
            naturalBlink && (idleVariant == 0 || idleVariant == 3) -> R.drawable.mascot_pose_sit_blink to false
            idleVariant == 1 -> R.drawable.mascot_pose_sit_side to true
            idleVariant == 2 -> R.drawable.mascot_pose_sit_happy to true
            idleVariant == 3 -> R.drawable.mascot_pose_sit_tilt to false
            else -> R.drawable.mascot_cat_happy to false
        }
    }

    val rotationDeg = when (behavior) {
        MascotBehavior.WALKING -> sin(walkDistAccum * 0.9f) * 2.4f
        MascotBehavior.ZOOMIES, MascotBehavior.CHASING_TOY -> sin(animPhase * 4.0f) * 6.5f
        MascotBehavior.STALKING -> sin(animPhase * 5.2f) * 4.2f
        MascotBehavior.CLIMBING_WALL -> (if (climbWallRight) -28f else 28f) + sin(animPhase * 2.8f) * 4.5f
        MascotBehavior.WALL_SLIDING -> (if (climbWallRight) -36f else 36f) + sin(animPhase * 6.8f) * 2.6f
        MascotBehavior.ROLLING -> sin(animPhase * 2.8f) * 13f
        MascotBehavior.STRETCHING -> sin(animPhase * 1.4f) * 2.8f
        MascotBehavior.GROOMING -> sin(animPhase * 1.8f) * 3.0f
        MascotBehavior.CHIN_RUBBED -> dragTilt.coerceIn(-12f, 12f) + sin(animPhase * 4.2f) * 3.5f
        MascotBehavior.CURIOUS_LOOK -> sin(animPhase * 1.1f) * 4.5f
        MascotBehavior.READING_REST -> sin(animPhase * 0.5f) * 1.8f
        MascotBehavior.MEOWING -> sin(animPhase * 2.0f) * 3.8f
        MascotBehavior.DRAGGED -> dragTilt
        MascotBehavior.CELEBRATING -> sin(animPhase * 3.0f) * 6.5f
        MascotBehavior.EATING -> sin(animPhase * 3.2f) * 4.2f
        MascotBehavior.SLEEPING -> sin(animPhase * 0.45f) * 1.4f
        MascotBehavior.IDLE, MascotBehavior.PRACTICE_DOCKED -> sin(animPhase * 0.72f) * 2.4f
        MascotBehavior.JUMPING, MascotBehavior.FALLING -> (velY * 0.014f * if (facingRight) 1f else -1f).coerceIn(-12f, 12f)
    } + flipSpinDeg

    val bobOffsetY = when (behavior) {
        MascotBehavior.WALKING -> -abs(sin(walkDistAccum * 0.9f)) * 2.8f
        MascotBehavior.ZOOMIES, MascotBehavior.CHASING_TOY -> -abs(sin(animPhase * 4.0f)) * 7.5f
        MascotBehavior.STALKING -> 4.5f
        MascotBehavior.WALL_SLIDING -> sin(animPhase * 7.0f) * 1.6f
        MascotBehavior.CHIN_RUBBED -> 2f - abs(sin(animPhase * 3.6f)) * 2.2f
        MascotBehavior.CELEBRATING -> -abs(sin(animPhase * 2.8f)) * 11f
        MascotBehavior.EATING -> -abs(sin(animPhase * 3.2f)) * 4f
        MascotBehavior.ROLLING -> 3f - abs(sin(animPhase * 2.8f)) * 2.5f
        MascotBehavior.STRETCHING -> 3f
        MascotBehavior.GROOMING -> 2f - abs(sin(animPhase * 1.8f)) * 1.4f
        MascotBehavior.SLEEPING -> 4f
        MascotBehavior.READING_REST -> 1.5f
        MascotBehavior.PRACTICE_DOCKED -> if (reactionHoldSec > 0f) -abs(sin(animPhase * 3.0f)) * 9f else -sin(animPhase * 0.7f) * 1.6f
        else -> 0f
    }

    val extraScaleX = when (behavior) {
        MascotBehavior.SLEEPING -> 1.12f
        MascotBehavior.STALKING -> 1.08f + sin(animPhase * 5.2f) * 0.05f
        MascotBehavior.STRETCHING -> 1.06f + abs(sin(animPhase * 1.2f)) * 0.08f
        MascotBehavior.WALL_SLIDING -> 0.94f
        MascotBehavior.CHIN_RUBBED -> 1.06f
        else -> 1f
    }

    val breatheScaleY = when (behavior) {
        MascotBehavior.IDLE, MascotBehavior.GROOMING, MascotBehavior.READING_REST -> 1f + sin(animPhase * 0.85f) * 0.025f
        MascotBehavior.STALKING -> 0.88f
        MascotBehavior.WALL_SLIDING -> 1.10f + abs(sin(animPhase * 5.0f)) * 0.04f
        MascotBehavior.CHIN_RUBBED -> 0.95f + sin(animPhase * 3.8f) * 0.03f
        MascotBehavior.SLEEPING -> 0.88f + sin(animPhase * 0.55f) * 0.04f
        MascotBehavior.STRETCHING -> 0.94f - abs(sin(animPhase * 1.2f)) * 0.04f
        else -> 1f
    }

    return MascotPoseRenderInfo(
        drawableRes = drawableRes,
        isSideView = isSideView,
        rotationDeg = rotationDeg,
        bobOffsetY = bobOffsetY,
        extraScaleX = extraScaleX,
        breatheScaleY = breatheScaleY
    )
}
