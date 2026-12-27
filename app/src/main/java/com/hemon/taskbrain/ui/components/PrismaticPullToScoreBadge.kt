package com.hemon.taskbrain.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private val SpectrumStops = listOf(
    Color(0xFF5AC8FA) to Color(0xFF4285F4), // 1分：温和冰蓝
    Color(0xFF4285F4) to Color(0xFF7C5CFF), // 2分：Gemini 蓝紫
    Color(0xFF8B5CF6) to Color(0xFFE040FB), // 3分：灵动紫粉
    Color(0xFFF43F5E) to Color(0xFFFF7A3D), // 4分：暖霞橙红
    Color(0xFFFF4D2D) to Color(0xFFFF1F5A)  // 5分：热烈绯红
)

fun samplePrioritySpectrum(progress: Float): Pair<Color, Color> {
    val clamped = progress.coerceIn(0f, 1f)
    val scaled = clamped * SpectrumStops.lastIndex
    val index = scaled.toInt().coerceIn(0, SpectrumStops.lastIndex - 1)
    val fraction = scaled - index
    val (c1a, c1b) = SpectrumStops[index]
    val (c2a, c2b) = SpectrumStops[index + 1]
    return lerp(c1a, c2a, fraction) to lerp(c1b, c2b, fraction)
}

private fun scoreLabel(score: Int): String = when (score.coerceIn(1, 5)) {
    5 -> "死磕"
    4 -> "重点"
    3 -> "常规"
    2 -> "轻缓"
    else -> "随手"
}

/**
 * Gemini 流光磁吸手拉调分胶囊（1–5 离散档）
 * 支持连续光谱插值、声波磁吸刻度柱、方向感知滚轮、越界橡皮筋阻尼、5 分扩散波纹与父级存根色温联动。
 */
@Composable
fun PrismaticPullToScoreBadge(
    score: Int,
    onScoreChange: (Int) -> Unit,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier,
    minScore: Int = 1,
    maxScore: Int = 5,
    exactWeight: Int? = null,
    onSpectrumColorsChanged: ((Pair<Color, Color>) -> Unit)? = null
) {
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val density = LocalDensity.current
    val reduceMotion = rememberReduceMotion()
    val latestReduceMotion by rememberUpdatedState(reduceMotion)

    val stepPx = with(density) { 28.dp.toPx() }
    val latestScore by rememberUpdatedState(score)
    val latestOnScoreChange by rememberUpdatedState(onScoreChange)
    var isDragging by remember { mutableStateOf(false) }
    var dragStartScore by remember { mutableIntStateOf(score) }
    var lastScore by remember { mutableIntStateOf(score) }
    var rawDragDeltaPx by remember { mutableFloatStateOf(0f) }

    val continuousScore = remember { Animatable(score.toFloat()) }
    val rubberOffsetX = remember { Animatable(0f) }
    val maxPulseProgress = remember { Animatable(0f) }
    val shimmerPhase = remember { Animatable(0f) }

    LaunchedEffect(score, reduceMotion) {
        if (!isDragging) {
            continuousScore.animateTo(
                targetValue = score.toFloat(),
                animationSpec = if (reduceMotion) {
                    tween(durationMillis = TaskBrainMotion.PRESS_MS, easing = TaskBrainMotion.EaseOut)
                } else {
                    spring(dampingRatio = 0.78f, stiffness = 420f)
                }
            )
        }
    }

    LaunchedEffect(isDragging, reduceMotion) {
        if (isDragging && !reduceMotion) {
            shimmerPhase.animateTo(
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = 1600,
                        easing = LinearEasing
                    ),
                    repeatMode = RepeatMode.Restart
                )
            )
        } else {
            shimmerPhase.snapTo(0f)
        }
    }

    val normalizedProgress = ((continuousScore.value - minScore) / (maxScore - minScore))
        .coerceIn(0f, 1f)
    val (colorStart, colorEnd) = samplePrioritySpectrum(normalizedProgress)

    LaunchedEffect(colorStart, colorEnd) {
        onSpectrumColorsChanged?.invoke(colorStart to colorEnd)
    }

    val badgeScale by animateFloatAsState(
        targetValue = if (isDragging && !reduceMotion) 1.14f + normalizedProgress * 0.06f else 1f,
        animationSpec = if (reduceMotion) {
            tween(durationMillis = TaskBrainMotion.PRESS_MS, easing = TaskBrainMotion.EaseOut)
        } else {
            spring(dampingRatio = 0.68f, stiffness = 460f)
        },
        label = "badgeScale"
    )

    val cornerRadiusDp = 11.dp

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = if (reduceMotion) 1f else badgeScale
                scaleY = if (reduceMotion) 1f else badgeScale
                translationX = if (reduceMotion) 0f else rubberOffsetX.value
            }
            .drawBehind {
                val radiusPx = cornerRadiusDp.toPx()
                val cr = CornerRadius(radiusPx, radiusPx)
                val shift = size.width * (shimmerPhase.value * 2f - 0.5f)

                val prismaticBrush = Brush.linearGradient(
                    colors = listOf(colorStart, colorEnd, colorStart),
                    start = Offset(shift - size.width, 0f),
                    end = Offset(shift + size.width, size.height)
                )

                val glowAlpha = when {
                    isDragging -> 0.16f + normalizedProgress * 0.24f
                    score == maxScore -> 0.18f
                    else -> 0f
                }
                if (glowAlpha > 0f && size.maxDimension > 0f) {
                    drawRoundRect(
                        brush = Brush.radialGradient(
                            colors = listOf(colorEnd.copy(alpha = glowAlpha), Color.Transparent),
                            center = center,
                            radius = (size.maxDimension * (0.95f + normalizedProgress * 0.35f)).coerceAtLeast(1f)
                        ),
                        cornerRadius = cr
                    )
                }

                val p = maxPulseProgress.value
                if (p in 0.01f..0.99f) {
                    val expand = 10.dp.toPx() * p
                    drawRoundRect(
                        color = colorEnd.copy(alpha = (1f - p) * 0.55f),
                        topLeft = Offset(-expand, -expand),
                        size = size.copy(
                            width = size.width + expand * 2,
                            height = size.height + expand * 2
                        ),
                        cornerRadius = CornerRadius(radiusPx + expand * 0.6f),
                        style = Stroke(width = (2.dp.toPx() * (1f - p)).coerceAtLeast(0.5f))
                    )
                }

                drawRoundRect(
                    brush = prismaticBrush,
                    alpha = if (isDarkTheme) {
                        if (isDragging) 0.28f else 0.16f
                    } else {
                        if (isDragging) 0.18f else 0.10f
                    },
                    cornerRadius = cr
                )

                drawRoundRect(
                    brush = prismaticBrush,
                    alpha = if (isDragging) 0.88f else 0.36f,
                    cornerRadius = cr,
                    style = Stroke(width = if (isDragging) 1.3.dp.toPx() else 0.85.dp.toPx())
                )
            }
            .clip(RoundedCornerShape(cornerRadiusDp))
            .pointerInput(minScore, maxScore) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        isDragging = true
                        dragStartScore = latestScore
                        lastScore = latestScore
                        rawDragDeltaPx = 0f
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        rawDragDeltaPx += dragAmount
                        val unclamped = dragStartScore + rawDragDeltaPx / stepPx
                        val clampedFloat = unclamped.coerceIn(minScore.toFloat(), maxScore.toFloat())
                        val snapped = clampedFloat.roundToInt()

                        val overflowPx = when {
                            unclamped < minScore -> (unclamped - minScore) * stepPx
                            unclamped > maxScore -> (unclamped - maxScore) * stepPx
                            else -> 0f
                        }

                        scope.launch {
                            continuousScore.snapTo(clampedFloat)
                            if (!latestReduceMotion) {
                                rubberOffsetX.snapTo(overflowPx * 0.22f)
                            }
                        }

                        if (snapped != lastScore) {
                            lastScore = snapped
                            latestOnScoreChange(snapped)

                            if (snapped == maxScore) {
                                if (!latestReduceMotion) {
                                    scope.launch {
                                        maxPulseProgress.snapTo(0f)
                                        maxPulseProgress.animateTo(
                                            targetValue = 1f,
                                            animationSpec = tween(240, easing = TaskBrainMotion.EaseOut)
                                        )
                                    }
                                }
                                val fb = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                    HapticFeedbackConstants.CONFIRM
                                } else {
                                    HapticFeedbackConstants.LONG_PRESS
                                }
                                view.performHapticFeedback(fb)
                            } else {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                        }
                    },
                    onDragEnd = {
                        isDragging = false
                        val reduced = latestReduceMotion
                        scope.launch {
                            launch {
                                continuousScore.animateTo(
                                    targetValue = lastScore.toFloat(),
                                    animationSpec = if (reduced) {
                                        tween(TaskBrainMotion.PRESS_MS, easing = TaskBrainMotion.EaseOut)
                                    } else {
                                        spring(dampingRatio = 0.72f, stiffness = 460f)
                                    }
                                )
                            }
                            launch {
                                if (reduced) {
                                    rubberOffsetX.snapTo(0f)
                                } else {
                                    rubberOffsetX.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(dampingRatio = 0.62f, stiffness = 480f)
                                    )
                                }
                            }
                        }
                    },
                    onDragCancel = {
                        isDragging = false
                        val reduced = latestReduceMotion
                        scope.launch {
                            launch {
                                continuousScore.animateTo(
                                    targetValue = lastScore.toFloat(),
                                    animationSpec = if (reduced) {
                                        tween(TaskBrainMotion.PRESS_MS, easing = TaskBrainMotion.EaseOut)
                                    } else {
                                        spring(dampingRatio = 0.72f, stiffness = 460f)
                                    }
                                )
                            }
                            launch {
                                if (reduced) {
                                    rubberOffsetX.snapTo(0f)
                                } else {
                                    rubberOffsetX.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(dampingRatio = 0.62f, stiffness = 480f)
                                    )
                                }
                            }
                        }
                    }
                )
            }
            .padding(horizontal = 11.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AnimatedVisibility(
                visible = isDragging,
                enter = if (reduceMotion) {
                    fadeIn(tween(TaskBrainMotion.PRESS_MS, easing = TaskBrainMotion.EaseOut))
                } else {
                    expandHorizontally(spring(0.78f, 440f)) +
                        fadeIn(tween(TaskBrainMotion.MICRO_MS, easing = TaskBrainMotion.EaseOut))
                },
                exit = if (reduceMotion) {
                    fadeOut(tween(TaskBrainMotion.TAB_EXIT_MS, easing = TaskBrainMotion.EaseOut))
                } else {
                    shrinkHorizontally(spring(0.85f, 480f)) +
                        fadeOut(tween(TaskBrainMotion.TAB_EXIT_MS, easing = TaskBrainMotion.EaseOut))
                }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    for (tick in minScore..maxScore) {
                        val distance = abs(continuousScore.value - tick)
                        val barHeight by animateDpAsState(
                            targetValue = if (reduceMotion) {
                                9.dp
                            } else {
                                (13f - (distance * 4.5f).coerceAtMost(8.5f)).dp
                            },
                            animationSpec = if (reduceMotion) {
                                tween(TaskBrainMotion.PRESS_MS, easing = TaskBrainMotion.EaseOut)
                            } else {
                                spring(dampingRatio = 0.75f, stiffness = 520f)
                            },
                            label = "barH_$tick"
                        )
                        val tickColor = samplePrioritySpectrum(
                            (tick - minScore).toFloat() / (maxScore - minScore)
                        ).second

                        Box(
                            modifier = Modifier
                                .size(width = 3.dp, height = barHeight)
                                .clip(RoundedCornerShape(1.5.dp))
                                .drawBehind {
                                    drawRect(
                                        color = if (tick <= continuousScore.value + 0.35f) {
                                            tickColor
                                        } else {
                                            tickColor.copy(alpha = 0.22f)
                                        }
                                    )
                                }
                        )
                    }
                }
            }

            val textColor = if (isDarkTheme) {
                lerp(colorEnd, Color.White, 0.28f)
            } else {
                lerp(colorEnd, Color.Black, 0.14f)
            }

            AnimatedContent(
                targetState = score to (if (isDragging) null else exactWeight),
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(tween(TaskBrainMotion.PRESS_MS, easing = TaskBrainMotion.EaseOut)) togetherWith
                            fadeOut(tween(TaskBrainMotion.TAB_EXIT_MS, easing = TaskBrainMotion.EaseOut))
                    } else {
                        val dir = when {
                            targetState.first != initialState.first -> if (targetState.first > initialState.first) 1 else -1
                            (targetState.second ?: 0) >= (initialState.second ?: 0) -> 1
                            else -> -1
                        }
                        (slideInVertically(spring(0.75f, 500f)) { it * dir / 2 } +
                            fadeIn(tween(TaskBrainMotion.PRESS_MS, easing = TaskBrainMotion.EaseOut))) togetherWith
                            (slideOutVertically(spring(0.8f, 500f)) { -it * dir / 2 } +
                                fadeOut(tween(TaskBrainMotion.TAB_EXIT_MS, easing = TaskBrainMotion.EaseOut)))
                    }
                },
                label = "scoreDigit"
            ) { (displayScore, displayWeight) ->
                Text(
                    text = if (displayWeight != null) {
                        "$displayWeight · ${scoreLabel(displayScore)}"
                    } else {
                        "${displayScore}分 · ${scoreLabel(displayScore)}"
                    },
                    color = textColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.2).sp
                )
            }
        }
    }
}
