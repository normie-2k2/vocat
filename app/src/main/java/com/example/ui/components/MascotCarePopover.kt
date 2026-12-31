package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flare
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SportsBaseball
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.mascotTitleForLevel
import com.example.data.preferences.mascotXpToNextLevel

@Composable
internal fun MascotEffectsCanvas(
    toyMode: MascotToyMode,
    laserX: Float,
    laserY: Float,
    yarnX: Float,
    yarnY: Float,
    yarnSpinDeg: Float,
    scratches: List<WallScratchStreak>,
    isDark: Boolean,
    onMoveLaser: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val lineColor = if (isDark) Color(0xFFEAEAEA) else Color(0xFF1F2328)
    val yarnFill = if (isDark) Color(0xFFFFB59E) else Color(0xFFFF7A59)
    val laserCore = Color(0xFFFF2D55)
    val laserGlow = Color(0x66FF2D55)

    // When Laser toy is active, allow user to drag/tap anywhere to guide the red dot smoothly!
    val pointerMod = if (toyMode == MascotToyMode.LASER) {
        Modifier
            .pointerInput(Unit) {
                detectTapGestures { offset -> onMoveLaser(offset.x, offset.y) }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset -> onMoveLaser(offset.x, offset.y) },
                    onDrag = { change, _ ->
                        change.consume()
                        onMoveLaser(change.position.x, change.position.y)
                    }
                )
            }
    } else {
        Modifier
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .then(pointerMod)
    ) {
        // 1. Subtle comic wall claw-scratch streaks along left/right screen edge
        scratches.forEach { s ->
            val alpha = (s.life * 0.65f).coerceIn(0f, 0.7f)
            val dx = if (s.isRightWall) -10f else 10f
            for (k in -1..1) {
                val offsetY = k * 7.5f
                drawLine(
                    color = lineColor.copy(alpha = alpha),
                    start = Offset(s.x, s.y + offsetY),
                    end = Offset(s.x + dx * (1f - 0.15f * k), s.y + offsetY + 18f),
                    strokeWidth = 2.6f,
                    cap = StrokeCap.Round
                )
            }
        }

        // 2. Interactive Glowing Laser Pointer Dot
        if (toyMode == MascotToyMode.LASER) {
            drawCircle(
                color = laserGlow,
                radius = 24f,
                center = Offset(laserX, laserY)
            )
            drawCircle(
                color = laserCore.copy(alpha = 0.75f),
                radius = 12f,
                center = Offset(laserX, laserY)
            )
            drawCircle(
                color = Color.White,
                radius = 5f,
                center = Offset(laserX, laserY)
            )
        }

        // 3. Hand-drawn Bouncing Yarn Ball with trailing thread & spinning yarn lines
        if (toyMode == MascotToyMode.YARN_BALL) {
            val r = 20f
            val center = Offset(yarnX, yarnY)
            // Trailing loose yarn tail
            val tailPath = Path().apply {
                moveTo(yarnX - r * 0.6f, yarnY + r * 0.7f)
                quadraticTo(
                    yarnX - r * 1.4f, yarnY + r * 1.25f,
                    yarnX - r * 1.9f, yarnY + r * 0.55f
                )
            }
            drawPath(
                path = tailPath,
                color = yarnFill,
                style = Stroke(width = 3.5f, cap = StrokeCap.Round)
            )
            // Main yarn ball body
            drawCircle(color = yarnFill, radius = r, center = center)
            drawCircle(
                color = lineColor,
                radius = r,
                center = center,
                style = Stroke(width = 3.2f)
            )
            // Rotating crisp comic yarn strands inside ball
            rotate(degrees = yarnSpinDeg, pivot = center) {
                drawLine(
                    color = lineColor.copy(alpha = 0.85f),
                    start = Offset(yarnX - r * 0.72f, yarnY - r * 0.25f),
                    end = Offset(yarnX + r * 0.72f, yarnY + r * 0.25f),
                    strokeWidth = 2.4f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = lineColor.copy(alpha = 0.85f),
                    start = Offset(yarnX - r * 0.35f, yarnY - r * 0.72f),
                    end = Offset(yarnX + r * 0.45f, yarnY + r * 0.68f),
                    strokeWidth = 2.4f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = lineColor.copy(alpha = 0.85f),
                    start = Offset(yarnX - r * 0.65f, yarnY + r * 0.45f),
                    end = Offset(yarnX + r * 0.60f, yarnY - r * 0.52f),
                    strokeWidth = 2.4f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
internal fun MascotToyControlChip(
    toyMode: MascotToyMode,
    topPadding: Dp,
    onStopToy: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = toyMode != MascotToyMode.NONE,
        enter = fadeIn() + scaleIn(initialScale = 0.9f),
        exit = fadeOut() + scaleOut(targetScale = 0.9f),
        modifier = modifier.padding(top = topPadding)
    ) {
        val label = if (toyMode == MascotToyMode.LASER) {
            "Chạm kéo tia Laser • Dừng chơi"
        } else {
            "Đang vờn cuộn len • Dừng chơi"
        }
        Surface(
            onClick = onStopToy,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.onBackground,
            contentColor = MaterialTheme.colorScheme.background,
            shadowElevation = 6.dp,
            modifier = Modifier
                .height(48.dp)
                .testTag("mascot_toy_stop_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Icon(
                    imageVector = if (toyMode == MascotToyMode.LASER) Icons.Rounded.Flare else Icons.Rounded.SportsBaseball,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dừng chơi đồ chơi",
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
internal fun MascotCarePopover(
    visible: Boolean,
    preferences: UserPreferences,
    isDark: Boolean,
    successColor: Color,
    warningColor: Color,
    errorColor: Color,
    bottomPadding: Dp,
    onClose: () -> Unit,
    onFeed: () -> Unit,
    onPet: () -> Unit,
    onStartLaser: () -> Unit,
    onStartYarnBall: () -> Unit,
    onGroom: () -> Unit,
    onRoll: () -> Unit,
    onStretch: () -> Unit,
    onWallSlide: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.92f),
        exit = fadeOut() + scaleOut(targetScale = 0.92f),
        modifier = modifier.padding(start = 16.dp, end = 16.dp, bottom = bottomPadding)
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
                        onClick = onClose,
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

                // Row 1: Feed & Pet (>= 48.dp touch target)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onFeed,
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
                        onClick = onPet,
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

                // Row 2: Interactive Toys (Laser Pointer & Bouncing Yarn Ball)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onStartLaser,
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mascot_toy_laser_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Flare,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Tia Laser",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FilledTonalButton(
                        onClick = onStartYarnBall,
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mascot_toy_yarn_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SportsBaseball,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Cuộn len",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Row 3: 4 Lifelike Cat Tricks (Grooming, Belly Roll, Stretch, Wall Claw-Slide!)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilledTonalButton(
                        onClick = onGroom,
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
                        onClick = onRoll,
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
                        onClick = onStretch,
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
                        onClick = onWallSlide,
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mascot_trick_slide_button")
                    ) {
                        Text(
                            text = "Trượt tường",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Helpful micro-tip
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
                        text = if (preferences.mascotTreats == 0) {
                            "Làm bài tập hoặc thêm từ mới để nhận hạt cá nha!"
                        } else {
                            "Mẹo: Chà qua lại lên mèo để gãi cằm, hoặc kéo thả lên cạnh bên!"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
