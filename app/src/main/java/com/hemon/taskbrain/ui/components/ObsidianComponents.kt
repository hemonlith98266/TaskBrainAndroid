package com.hemon.taskbrain.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.hemon.taskbrain.data.local.RecurrenceRule
import com.hemon.taskbrain.data.local.SubStepEntity
import com.hemon.taskbrain.data.local.TaskStatus
import com.hemon.taskbrain.data.local.TaskWithSubSteps
import com.hemon.taskbrain.data.settings.CardQuickAction
import com.hemon.taskbrain.ui.theme.LocalTaskBrainTokens
import com.hemon.taskbrain.ui.theme.TaskBrainTokens
import com.hemon.taskbrain.ui.theme.weightShortLabel
import com.hemon.taskbrain.util.AttachedDocument
import com.hemon.taskbrain.util.TimeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Apple 级跟手按压缩放修饰符（0.968f + graphicsLayer 零重组）
 */
fun Modifier.bounceClick(
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.968f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 520f),
        label = "bounceScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
}

/**
 * 5 层光学菲涅尔液态水晶玻璃表面（L1 悬空影 + L2 高透渐变 + L3 凹面折射体光 + L4 非均匀方向性菲涅尔高光）
 */
fun Modifier.liquidGlassSurface(
    cornerRadius: Dp,
    tokens: TaskBrainTokens,
    elevation: Dp = if (tokens.isDark) 12.dp else 10.dp
): Modifier = this
    .shadow(
        elevation = elevation,
        shape = RoundedCornerShape(cornerRadius),
        ambientColor = tokens.shadowAmbient,
        spotColor = tokens.shadowAmbient
    )
    .clip(RoundedCornerShape(cornerRadius))
    .drawWithCache {
        val r = cornerRadius.toPx()
        val cr = CornerRadius(r, r)
        val bgBrush = Brush.verticalGradient(listOf(tokens.glassBgTop, tokens.glassBgBottom))
        val volumeBrush = Brush.verticalGradient(
            colorStops = arrayOf(
                0.00f to tokens.glassVolumeTop,
                0.30f to Color.Transparent,
                0.78f to Color.Transparent,
                1.00f to tokens.glassVolumeBottom
            )
        )
        val fresnelBrush = Brush.sweepGradient(
            colorStops = arrayOf(
                0.00f to tokens.glassFresnelSide,
                0.16f to tokens.glassFresnelBottom,
                0.26f to tokens.glassFresnelBottom,
                0.38f to tokens.glassFresnelSide,
                0.50f to tokens.glassFresnelSide,
                0.65f to tokens.glassFresnelTop,
                0.75f to tokens.glassFresnelTop,
                0.85f to tokens.glassFresnelTop.copy(alpha = tokens.glassFresnelTop.alpha * 0.7f),
                1.00f to tokens.glassFresnelSide
            ),
            center = Offset(size.width * 0.5f, size.height * 0.5f)
        )
        val strokePx = 1.dp.toPx()
        onDrawBehind {
            drawRoundRect(brush = bgBrush, cornerRadius = cr)
            drawRoundRect(brush = volumeBrush, cornerRadius = cr)
            drawRoundRect(brush = fresnelBrush, cornerRadius = cr, style = Stroke(width = strokePx))
        }
    }

/**
 * 4 层 Z 轴空气舞台背景画布
 */
@Composable
fun TaskBrainCanvas(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val baseBrush = Brush.verticalGradient(listOf(tokens.bgCanvas, tokens.bgCanvasBottom))
                val ambientBrush = Brush.radialGradient(
                    colorStops = if (tokens.isDark) {
                        arrayOf(
                            0.00f to tokens.bgAmbientTop.copy(alpha = 0.78f),
                            0.44f to tokens.bgAmbientMid.copy(alpha = 0.36f),
                            1.00f to Color.Transparent
                        )
                    } else {
                        arrayOf(
                            0.00f to tokens.bgAmbientTop.copy(alpha = 0.80f),
                            0.55f to tokens.bgAmbientMid.copy(alpha = 0.35f),
                            1.00f to Color.Transparent
                        )
                    },
                    center = Offset(size.width * 0.45f, -size.height * 0.04f),
                    radius = size.width * 1.15f
                )
                onDrawBehind {
                    drawRect(brush = baseBrush)
                    drawRect(brush = ambientBrush)
                }
            }
    ) {
        CompositionLocalProvider(LocalContentColor provides tokens.textPrimary) {
            content()
        }
    }
}

/**
 * 去硬框分组卡片（微渐变 + 仅顶边极细受光高光 + 环境柔影）
 */
@Composable
fun ObsidianCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    containerColor: Color? = null,
    borderColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .shadow(
                elevation = if (tokens.isDark) 6.dp else 10.dp,
                shape = shape,
                ambientColor = tokens.shadowAmbient,
                spotColor = tokens.shadowContact
            )
            .clip(shape)
            .drawWithCache {
                val r = cornerRadius.toPx()
                val cr = CornerRadius(r, r)
                val fillBrush = if (containerColor != null) {
                    SolidColor(containerColor)
                } else {
                    Brush.linearGradient(
                        colors = listOf(tokens.surfaceCardStart, tokens.surfaceCardEnd),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height)
                    )
                }
                val topRimBrush = Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0.06f to Color.Transparent,
                        0.32f to (borderColor ?: tokens.topSpecularHighlight),
                        0.68f to (borderColor ?: tokens.topSpecularHighlight),
                        0.94f to Color.Transparent
                    )
                )
                onDrawBehind {
                    drawRoundRect(brush = fillBrush, cornerRadius = cr)
                    drawLine(
                        brush = topRimBrush,
                        start = Offset(r * 0.7f, 0.5.dp.toPx()),
                        end = Offset(size.width - r * 0.7f, 0.5.dp.toPx()),
                        strokeWidth = 0.8.dp.toPx()
                    )
                }
            }
    ) {
        CompositionLocalProvider(LocalContentColor provides tokens.textPrimary) {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content
            )
        }
    }
}

/** 精工微渐变超椭圆图标锚点（对标「存根」03_钱包-流水列表 左侧实色立体图标） */
@Composable
fun ObsidianIconSquircle(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    solidStyle: Boolean = false
) {
    val tokens = LocalTaskBrainTokens.current
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .drawBehind {
                if (solidStyle) {
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(tint.copy(alpha = 0.92f), tint.copy(alpha = 0.72f)),
                            start = Offset(0f, 0f),
                            end = Offset(size.toPx(), size.toPx())
                        )
                    )
                    // 顶部细腻高光釉面
                    drawLine(
                        color = Color.White.copy(alpha = 0.35f),
                        start = Offset(6.dp.toPx(), 0.6.dp.toPx()),
                        end = Offset(size.toPx() - 6.dp.toPx(), 0.6.dp.toPx()),
                        strokeWidth = 0.9.dp.toPx()
                    )
                } else {
                    drawRect(tint.copy(alpha = if (tokens.isDark) 0.16f else 0.11f))
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (solidStyle) Color.White else tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

/** 顶部 5 层菲涅尔液态水晶圆钮 */
@Composable
fun ObsidianGlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null
) {
    val tokens = LocalTaskBrainTokens.current
    Box(
        modifier = modifier
            .size(42.dp)
            .bounceClick(onClick = onClick)
            .liquidGlassSurface(cornerRadius = 21.dp, tokens = tokens, elevation = if (tokens.isDark) 8.dp else 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint ?: tokens.textPrimary,
            modifier = Modifier.size(19.dp)
        )
    }
}

/**
 * 轻量无硬框水滴分段切换器（清单 / 日历）
 */
@Composable
fun TopViewSegmentedSwitcher(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalTaskBrainTokens.current
    val view = LocalView.current

    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(tokens.pillTrack.copy(alpha = if (tokens.isDark) 0.78f else 0.85f))
            .padding(3.dp)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val segmentWidth = maxWidth / labels.size.coerceAtLeast(1)
            val indicatorOffset by animateDpAsState(
                targetValue = segmentWidth * selectedIndex,
                animationSpec = spring(dampingRatio = 0.76f, stiffness = 420f),
                label = "topSegmentSlide"
            )

            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(segmentWidth)
                    .fillMaxHeight()
                    .shadow(
                        elevation = if (tokens.isDark) 4.dp else 5.dp,
                        shape = RoundedCornerShape(999.dp),
                        ambientColor = tokens.shadowAmbient,
                        spotColor = tokens.shadowContact
                    )
                    .clip(RoundedCornerShape(999.dp))
                    .drawBehind {
                        drawRect(
                            Brush.verticalGradient(
                                listOf(tokens.glassActivePillTop, tokens.glassActivePillBottom)
                            )
                        )
                    }
            )

            Row(modifier = Modifier.fillMaxSize()) {
                labels.forEachIndexed { idx, label ->
                    val active = idx == selectedIndex
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (!active) {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onSelect(idx)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) tokens.textPrimary else tokens.textSecondary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

/**
 * 1:1 复刻「存根」10_今天-概览 预算电影票据进度条：
 * - 左右外缘居中各裁 7dp 半圆打孔
 * - 左侧已完成/主焦点区深靛蓝柔和渐变，右侧 45° 细斜纹余量区
 * - 中间交界处利落干净直线切口（彻底告别画蛇添足的大锯齿！）
 */
@Composable
fun ArtisticProgressTicket(
    doneCount: Int,
    todoCount: Int,
    nextReminderTitle: String,
    nextReminderTime: String,
    modifier: Modifier = Modifier
) {
    val tokens = LocalTaskBrainTokens.current
    val total = (doneCount + todoCount).coerceAtLeast(1)
    val rawRatio = doneCount.toFloat() / total.toFloat()
    val visualSplit = (0.64f + rawRatio * 0.14f).coerceIn(0.62f, 0.78f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(66.dp)
            .shadow(
                elevation = if (tokens.isDark) 8.dp else 9.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = tokens.shadowAmbient,
                spotColor = tokens.shadowContact
            )
            .drawWithCache {
                val w = size.width
                val h = size.height
                val r = 16.dp.toPx()
                val notchR = 7.dp.toPx()
                val splitX = w * visualSplit

                val ticketClipPath = Path().apply {
                    moveTo(r, 0f)
                    lineTo(w - r, 0f)
                    arcTo(Rect(w - 2 * r, 0f, w, 2 * r), -90f, 90f, false)
                    lineTo(w, h / 2f - notchR)
                    arcTo(Rect(w - notchR, h / 2f - notchR, w + notchR, h / 2f + notchR), -90f, -180f, false)
                    lineTo(w, h - r)
                    arcTo(Rect(w - 2 * r, h - 2 * r, w, h), 0f, 90f, false)
                    lineTo(r, h)
                    arcTo(Rect(0f, h - 2 * r, 2 * r, h), 90f, 90f, false)
                    lineTo(0f, h / 2f + notchR)
                    arcTo(Rect(-notchR, h / 2f - notchR, notchR, h / 2f + notchR), 90f, -180f, false)
                    lineTo(0f, r)
                    arcTo(Rect(0f, 0f, 2 * r, 2 * r), 180f, 90f, false)
                    close()
                }

                // 复刻 10_今天-概览 深靛蓝柔光渐层（浅色模式下使用优雅靛灰蓝，不发黑突兀）
                val leftBrush = if (tokens.isDark) {
                    Brush.horizontalGradient(listOf(Color(0xFF333968), Color(0xFF424A87)))
                } else {
                    Brush.horizontalGradient(listOf(Color(0xFF3E4B85), Color(0xFF5363A6)))
                }
                val rightBrush = Brush.verticalGradient(
                    listOf(tokens.surfaceCardStart, tokens.surfaceCardEnd)
                )
                val stripeStep = 8.dp.toPx()
                val stripeWidth = 2.dp.toPx()

                onDrawBehind {
                    clipPath(ticketClipPath) {
                        drawRect(brush = rightBrush)
                        var sx = splitX - h
                        while (sx < w + h) {
                            drawLine(
                                color = tokens.hatchLineColor,
                                start = Offset(sx, h),
                                end = Offset(sx + h, 0f),
                                strokeWidth = stripeWidth
                            )
                            sx += stripeStep
                        }
                        // 利落直线分界，还原「存根」电影票预算条的极致干净
                        drawRect(brush = leftBrush, size = size.copy(width = splitX))
                        drawLine(
                            color = Color.White.copy(alpha = if (tokens.isDark) 0.14f else 0.30f),
                            start = Offset(r, 0.5.dp.toPx()),
                            end = Offset(w - r, 0.5.dp.toPx()),
                            strokeWidth = 0.8.dp.toPx()
                        )
                    }
                }
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(visualSplit),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = if (nextReminderTime.isNotBlank()) "下次提醒  $nextReminderTime" else "全部就绪",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1
                )
                Text(
                    text = nextReminderTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f - visualSplit),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = "今日进度",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textMuted,
                    maxLines = 1
                )
                Text(
                    text = "$doneCount/$total",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.Bold
                    ),
                    color = tokens.textPrimary,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * 温润喷砂磨砂钛金属焦点卡（Warm Satin Bead-Blasted Metal）：
 * - 摒弃锐利硬反光斜条，采用哑光柔和渐变 + 宽幅绸缎漫射光晕 + 160 颗极细微喷砂颗粒肌理 + 柔和顶棱
 * - 支持「当前第一要务（临时专心置顶）」专属态：显示实时剩余复催分钟数、一键改时长(5/10/20/30m)与退出专心
 * - 纳入列表级统一互斥聚焦：轻点丝滑展开子步骤/备注与快捷操作带，其余任务柔和退暗。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MetallicSpotlightTaskCard(
    item: TaskWithSubSteps,
    timezone: String,
    isFocused: Boolean,
    isDimmed: Boolean,
    isTempFocusMode: Boolean,
    tempFocusRemainingMinutes: Int,
    slot2Action: CardQuickAction,
    slot3Action: CardQuickAction,
    onToggleFocus: () -> Unit,
    onOpenDetail: () -> Unit,
    onQuickGuide: () -> Unit,
    onDone: () -> Unit,
    onExecuteCustomAction: (CardQuickAction) -> Unit,
    onToggleSubStep: (SubStepEntity) -> Unit,
    onActivateTempFocus: () -> Unit,
    onChangeTempFocusMinutes: (Int) -> Unit,
    onClearTempFocus: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalTaskBrainTokens.current
    val view = LocalView.current
    val task = item.task
    val isUrgent = task.weight >= 90
    val smartLabel = remember(timezone) { TimeUtils.computeSmartSnooze(timezone).first }

    val focusAlpha by animateFloatAsState(
        targetValue = if (isDimmed) 0.58f else 1f,
        animationSpec = tween(durationMillis = 150),
        label = "metalFocusAlpha"
    )

    // 温润喷砂磨砂金属色板（柔和低对比哑光，零塑料锐光）
    val baseGradient = when {
        isTempFocusMode && tokens.isDark -> listOf(Color(0xFF4F485A), Color(0xFF3A3545), Color(0xFF2B2835))
        isTempFocusMode && !tokens.isDark -> listOf(Color(0xFF5C5873), Color(0xFF49465E))
        isUrgent && tokens.isDark -> listOf(Color(0xFF474961), Color(0xFF34374B), Color(0xFF272A39))
        isUrgent && !tokens.isDark -> listOf(Color(0xFF5A6484), Color(0xFF47516E))
        tokens.isDark -> listOf(Color(0xFF424652), Color(0xFF2F333D))
        else -> listOf(Color(0xFF5C6679), Color(0xFF4A5365))
    }

    // 确定性喷砂微颗粒点阵（轻量 48 点，保证展开/收起动画 120Hz 满帧零掉帧）
    val beadGrains = remember {
        val rng = Random(20261223L)
        List(48) {
            floatArrayOf(
                rng.nextFloat(),
                rng.nextFloat(),
                0.55f + rng.nextFloat() * 0.55f,
                if (rng.nextBoolean()) 1f else 0f,
                0.024f + rng.nextFloat() * 0.034f
            )
        }
    }

    val previewSubSteps = remember(item.subSteps) {
        item.subSteps.sortedWith(compareBy<SubStepEntity> { it.isDone }.thenBy { it.sortOrder }).take(2)
    }
    val remainingSubCount = (item.subSteps.size - previewSubSteps.size).coerceAtLeast(0)
    val fallbackSummary = remember(task.dueAtMillis, task.notes, timezone) {
        buildList {
            task.dueAtMillis?.let { add("截止 ${TimeUtils.formatFriendly(it, timezone)}") }
            task.notes.trim().takeIf { it.isNotEmpty() }?.let { add(it.replace("\n", " ")) }
        }.joinToString(" · ")
    }

    val cardInteraction = remember { MutableInteractionSource() }
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val swipeOffsetX = remember(task.id) { Animatable(0f) }
    val swipeThresholdPx = with(density) { 96.dp.toPx() }
    var isSwipingDone by remember(task.id) { mutableStateOf(false) }
    var triggeredThresholdHaptic by remember(task.id) { mutableStateOf(false) }
    val latestIsTempFocus by rememberUpdatedState(isTempFocusMode)
    val latestIsFocused by rememberUpdatedState(isFocused)
    val latestOnDone by rememberUpdatedState(onDone)
    val latestOnActivateTempFocus by rememberUpdatedState(onActivateTempFocus)
    val latestOnClearTempFocus by rememberUpdatedState(onClearTempFocus)
    val latestOnToggleFocus by rememberUpdatedState(onToggleFocus)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .zIndex(if (isFocused) 2f else 0f)
    ) {
        if (swipeOffsetX.value > 12f) {
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        tokens.semanticGreen.copy(
                            alpha = (swipeOffsetX.value / swipeThresholdPx).coerceIn(0.14f, 0.30f)
                        )
                    )
                    .padding(start = 22.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.Check, null, tint = tokens.semanticGreen, modifier = Modifier.size(18.dp))
                Text(
                    text = if (swipeOffsetX.value >= swipeThresholdPx) "松手完成" else "右滑完成",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.semanticGreen
                )
            }
        } else if (swipeOffsetX.value < -12f) {
            val leftProgress = (-swipeOffsetX.value / swipeThresholdPx).coerceIn(0.14f, 0.32f)
            val leftTint = if (isTempFocusMode) tokens.textSecondary else tokens.semanticWarning
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(22.dp))
                    .background(leftTint.copy(alpha = leftProgress))
                    .padding(end = 22.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)
            ) {
                Text(
                    text = when {
                        isTempFocusMode && -swipeOffsetX.value >= swipeThresholdPx -> "松手退出专注"
                        isTempFocusMode -> "左滑退出专注"
                        -swipeOffsetX.value >= swipeThresholdPx -> "松手紧急专注"
                        else -> "左滑紧急专注"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = leftTint
                )
                Icon(
                    imageVector = if (isTempFocusMode) Icons.Default.Close else Icons.Default.Bolt,
                    contentDescription = null,
                    tint = leftTint,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    translationX = swipeOffsetX.value
                    rotationZ = (swipeOffsetX.value / 130f).coerceIn(-2.8f, 3.2f)
                    alpha = focusAlpha
                }
                .pointerInput(task.id, isSwipingDone) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            triggeredThresholdHaptic = false
                        },
                        onDragEnd = {
                            val current = swipeOffsetX.value
                            if (!isSwipingDone && current >= swipeThresholdPx) {
                                isSwipingDone = true
                                val fb = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                    HapticFeedbackConstants.CONFIRM
                                } else {
                                    HapticFeedbackConstants.LONG_PRESS
                                }
                                view.performHapticFeedback(fb)
                                scope.launch {
                                    swipeOffsetX.animateTo(560f, tween(200))
                                    latestOnDone()
                                }
                            } else if (!isSwipingDone && current <= -swipeThresholdPx) {
                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                scope.launch {
                                    swipeOffsetX.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 520f))
                                }
                                if (latestIsTempFocus) {
                                    if (latestIsFocused) latestOnToggleFocus()
                                    latestOnClearTempFocus()
                                } else {
                                    latestOnActivateTempFocus()
                                }
                            } else {
                                scope.launch {
                                    swipeOffsetX.animateTo(0f, spring(dampingRatio = 0.75f, stiffness = 500f))
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                swipeOffsetX.animateTo(0f, spring(dampingRatio = 0.75f, stiffness = 500f))
                            }
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            if (!isSwipingDone) {
                                val next = (swipeOffsetX.value + dragAmount).coerceIn(
                                    -swipeThresholdPx * 1.35f,
                                    swipeThresholdPx * 1.45f
                                )
                                scope.launch { swipeOffsetX.snapTo(next) }
                                if ((next >= swipeThresholdPx || next <= -swipeThresholdPx) && !triggeredThresholdHaptic) {
                                    triggeredThresholdHaptic = true
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                }
                            }
                        }
                    )
                }
                .combinedClickable(
                    interactionSource = cardInteraction,
                    indication = null,
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onToggleFocus()
                    },
                    onDoubleClick = null,
                    onLongClick = onLongClick?.let { cb ->
                        {
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            cb()
                        }
                    }
                )
                .shadow(
                    elevation = if (isFocused || isTempFocusMode) 14.dp else if (tokens.isDark) 10.dp else 11.dp,
                    shape = RoundedCornerShape(22.dp),
                    ambientColor = tokens.shadowAmbient,
                    spotColor = tokens.shadowContact
                )
                .clip(RoundedCornerShape(22.dp))
                .border(
                    width = 0.75.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color(0xFFFDF8F0).copy(alpha = if (isTempFocusMode) 0.28f else 0.20f),
                            Color.White.copy(alpha = 0.05f),
                            Color.Black.copy(alpha = 0.14f)
                        )
                    ),
                    shape = RoundedCornerShape(22.dp)
                )
                .drawWithCache {
                    val bg = Brush.linearGradient(
                        colors = baseGradient,
                        start = Offset(0f, 0f),
                        end = Offset(size.width * 0.85f, size.height)
                    )
                    // 宽幅温润绸缎漫射光晕（模拟喷砂阳极氧化铝/钛金属的丝绒漫反射）
                    val warmDiffuseGlow = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to (if (isTempFocusMode) Color(0xFFFFEFE0) else Color(0xFFF7FAFF)).copy(alpha = 0.14f),
                            0.52f to Color.White.copy(alpha = 0.04f),
                            1.0f to Color.Transparent
                        ),
                        center = Offset(size.width * 0.22f, size.height * 0.14f),
                        radius = size.width * 0.92f
                    )
                    val bottomVignette = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Black.copy(alpha = 0.15f),
                            1.0f to Color.Transparent
                        ),
                        center = Offset(size.width * 0.88f, size.height * 1.05f),
                        radius = size.width * 0.75f
                    )
                    val topArc = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color(0xFFFFF8EE).copy(alpha = if (isFocused || isTempFocusMode) 0.34f else 0.24f),
                            Color.Transparent
                        )
                    )
                    onDrawBehind {
                        drawRect(brush = bg)
                        drawRect(brush = warmDiffuseGlow)
                        drawRect(brush = bottomVignette)
                        // 极细腻喷砂微颗粒肌理
                        beadGrains.forEach { g ->
                            val col = if (g[3] > 0.5f) Color(0xFFFFFBF5).copy(alpha = g[4]) else Color.Black.copy(alpha = g[4] * 0.85f)
                            drawCircle(
                                color = col,
                                radius = g[2].dp.toPx(),
                                center = Offset(g[0] * size.width, g[1] * size.height)
                            )
                        }
                        drawLine(
                            brush = topArc,
                            start = Offset(24.dp.toPx(), 0.75.dp.toPx()),
                            end = Offset(size.width - 24.dp.toPx(), 0.75.dp.toPx()),
                            strokeWidth = 0.85.dp.toPx()
                        )
                    }
                }
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 上半部主信息区独立使用 spacedBy，避免外层 spacedBy 在 AnimatedVisibility 收起尾帧产生 10dp 瞬移卡顿
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
            if (isTempFocusMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFF6C68E))
                        )
                        Text(
                            text = "此刻 · ${tempFocusRemainingMinutes.coerceAtLeast(1)}m · 左滑退出",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = "tnum",
                                letterSpacing = 0.3.sp
                            ),
                            color = Color(0xFFFFE9CF),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .bounceClick(onClick = onClearTempFocus)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "结束专注",
                            tint = Color.White.copy(alpha = 0.78f),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp)
                ) {
                    if (task.isPinned) {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = "置顶",
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // 轻巧磨砂「引导做」胶囊
                Box(
                    modifier = Modifier
                        .bounceClick(onClick = onQuickGuide)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.18f))
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "✦ 拆一步",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }

            if (task.nextAction.isNotBlank()) {
                Text(
                    text = task.nextAction,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.80f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${TimeUtils.formatFriendly(task.remindAtMillis, timezone)} · ${TimeUtils.formatCountdown(task.remindAtMillis)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = Color.White.copy(alpha = 0.72f)
                )
                Text(
                    text = "${task.weight} · ${weightShortLabel(task.weight)}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White
                )
            }
            }

            // 聚焦态卡内无缝延展：干脆 160ms/140ms 曲线，切换卡片零滞后
            AnimatedVisibility(
                visible = isFocused,
                enter = expandVertically(tween(160, easing = FastOutSlowInEasing)) + fadeIn(tween(130)),
                exit = shrinkVertically(tween(140, easing = FastOutSlowInEasing)) + fadeOut(tween(110))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(0.6.dp)
                            .background(Color.White.copy(alpha = 0.16f))
                    )

                    if (isTempFocusMode) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(5, 10, 20, 30).forEach { min ->
                                Box(
                                    modifier = Modifier
                                        .bounceClick {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            onChangeTempFocusMinutes(min)
                                        }
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color.White.copy(alpha = 0.13f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "${min}m",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = Color(0xFFFFE9CF),
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    if (previewSubSteps.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            previewSubSteps.forEachIndexed { idx, step ->
                                InlineSubStepCheckRow(
                                    step = step,
                                    onLightCard = false,
                                    trailingBadge = if (idx == previewSubSteps.lastIndex && remainingSubCount > 0) "+$remainingSubCount" else null,
                                    onToggle = {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        onToggleSubStep(step)
                                    }
                                )
                            }
                        }
                    } else if (fallbackSummary.isNotBlank()) {
                        Text(
                            text = fallbackSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.76f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        SpotlightGlassChip(
                            text = "完成",
                            icon = Icons.Default.Check,
                            emphasized = true,
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onDone()
                            }
                        )
                        SpotlightGlassChip(
                            text = resolveActionDisplayLabel(slot2Action, smartLabel, task.isPinned),
                            emphasized = false,
                            onClick = { onExecuteCustomAction(slot2Action) }
                        )
                        SpotlightGlassChip(
                            text = resolveActionDisplayLabel(slot3Action, smartLabel, task.isPinned),
                            emphasized = false,
                            onClick = { onExecuteCustomAction(slot3Action) }
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Row(
                            modifier = Modifier
                                .bounceClick(onClick = onOpenDetail)
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "详情",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.88f),
                                fontWeight = FontWeight.SemiBold
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "进入详情",
                                tint = Color.White.copy(alpha = 0.75f),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun SpotlightGlassChip(
    text: String,
    emphasized: Boolean,
    onClick: () -> Unit,
    icon: ImageVector? = null
) {
    Row(
        modifier = Modifier
            .bounceClick(onClick = onClick)
            .clip(RoundedCornerShape(999.dp))
            .background(Color.White.copy(alpha = if (emphasized) 0.24f else 0.14f))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            maxLines = 1
        )
    }
}

@Composable
private fun InlineSubStepCheckRow(
    step: SubStepEntity,
    onLightCard: Boolean,
    trailingBadge: String?,
    onToggle: () -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    val checkColor = if (onLightCard) {
        if (step.isDone) tokens.semanticGreen else tokens.textMuted
    } else {
        if (step.isDone) Color(0xFF6EE7B7) else Color.White.copy(alpha = 0.60f)
    }
    val textColor = if (onLightCard) {
        if (step.isDone) tokens.textMuted else tokens.textPrimary.copy(alpha = 0.90f)
    } else {
        if (step.isDone) Color.White.copy(alpha = 0.50f) else Color.White.copy(alpha = 0.92f)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onToggle)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(15.dp)
                .clip(CircleShape)
                .background(if (step.isDone) checkColor.copy(alpha = 0.18f) else Color.Transparent)
                .border(1.2.dp, checkColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (step.isDone) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = checkColor,
                    modifier = Modifier.size(10.dp)
                )
            }
        }
        Text(
            text = step.content,
            style = MaterialTheme.typography.bodySmall.copy(
                textDecoration = if (step.isDone) TextDecoration.LineThrough else TextDecoration.None
            ),
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!trailingBadge.isNullOrBlank()) {
            Text(
                text = trailingBadge,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = if (onLightCard) tokens.textMuted else Color.White.copy(alpha = 0.58f)
            )
        }
    }
}

/**
 * 1:1 复刻「存根」03_钱包-流水列表 精工细齿无缝纸票任务卡：
 * - 纯粹 2 行无冗余图标排版（左侧 18dp 留白与焦点卡/顶部电影票严格垂直对齐）
 * - 69.5% 处用 18 齿极细无缝微齿（齿深仅 2.2dp，无傻大缺口、无黑粗缝！）自然咬合
 * - 右侧 30.5% 低饱和深沉着色副券 + **纯粹高对比质感白大数字（浅色黑曜墨色）** + 微小语义色点
 * - 列表级互斥景深聚焦：轻点纸票内部丝滑延展紧凑细节（完整标题、下一步、可勾选子步骤/备注、3槽位与详情），不割裂外挂、不大幅挤占其他任务！
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CustomizableTaskTicketCard(
    item: TaskWithSubSteps,
    timezone: String,
    isFocused: Boolean,
    isDimmed: Boolean,
    slot2Action: CardQuickAction,
    slot3Action: CardQuickAction,
    onToggleFocus: () -> Unit,
    onLeftSwipeTempFocus: () -> Unit,
    onClick: () -> Unit,
    onDone: () -> Unit,
    onExecuteCustomAction: (CardQuickAction) -> Unit,
    onToggleSubStep: (SubStepEntity) -> Unit,
    onReopen: () -> Unit,
    onDelete: () -> Unit,
    onLongPress: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalTaskBrainTokens.current
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val task = item.task
    val isTodo = task.status == TaskStatus.TODO
    val isOverdue = isTodo && task.remindAtMillis < System.currentTimeMillis()

    val (stubStart, stubEnd) = when (task.status) {
        TaskStatus.DONE -> tokens.stubDoneStart to tokens.stubDoneEnd
        TaskStatus.ARCHIVED -> tokens.stubArchivedStart to tokens.stubArchivedEnd
        else -> tokens.stubGradientForWeight(task.weight)
    }

    val focusAlpha by animateFloatAsState(
        targetValue = if (isDimmed) 0.58f else 1f,
        animationSpec = tween(durationMillis = 150),
        label = "ticketFocusAlpha"
    )

    val cardInteraction = remember { MutableInteractionSource() }
    var isCompleting by remember(task.id) { mutableStateOf(false) }
    val swipeOffsetX = remember(task.id) { Animatable(0f) }
    val tearAlpha = remember(task.id) { Animatable(1f) }
    val tearThresholdPx = with(density) { 88.dp.toPx() }
    var triggeredThresholdHaptic by remember(task.id) { mutableStateOf(false) }
    var rawDragX by remember(task.id) { mutableFloatStateOf(0f) }
    val latestOnLeftSwipeTempFocus by rememberUpdatedState(onLeftSwipeTempFocus)

    val smartLabel = remember(timezone) { TimeUtils.computeSmartSnooze(timezone).first }

    val metaLine = remember(task.remindAtMillis, task.recurrenceRule, task.tags, item.subSteps, timezone) {
        buildList {
            add(TimeUtils.formatFriendly(task.remindAtMillis, timezone))
            RecurrenceRule.displayLabel(task.recurrenceRule).takeIf { it.isNotEmpty() }?.let { add(it) }
            task.tagList.firstOrNull()?.let { add("#$it") }
            if (item.subSteps.isNotEmpty()) {
                add("${item.subSteps.count { it.isDone }}/${item.subSteps.size}")
            }
        }.joinToString(" · ")
    }

    val previewSubSteps = remember(item.subSteps) {
        item.subSteps.sortedWith(compareBy<SubStepEntity> { it.isDone }.thenBy { it.sortOrder }).take(2)
    }
    val remainingSubCount = (item.subSteps.size - previewSubSteps.size).coerceAtLeast(0)
    val fallbackSummary = remember(task.dueAtMillis, task.notes, timezone) {
        buildList {
            task.dueAtMillis?.let { add("截止 ${TimeUtils.formatFriendly(it, timezone)}") }
            task.notes.trim().takeIf { it.isNotEmpty() }?.let { add(it.replace("\n", " ")) }
        }.joinToString(" · ")
    }

    val stampDots = remember(task.id) {
        val rng = Random(task.id * 31L + 7L)
        List(7) {
            Triple(
                (rng.nextFloat() * 2f - 1f) * 0.78f,
                (rng.nextFloat() * 2f - 1f) * 0.78f,
                0.7f + rng.nextFloat() * 0.8f
            )
        }
    }

    fun triggerTearComplete() {
        if (isCompleting) return
        isCompleting = true
        val fb = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
        view.performHapticFeedback(fb)
        scope.launch {
            launch { swipeOffsetX.animateTo(560f, tween(220)) }
            tearAlpha.animateTo(0f, tween(200))
            onDone()
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .zIndex(if (isFocused) 2f else 0f)
    ) {
        if (isTodo && swipeOffsetX.value > 12f) {
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(18.dp))
                    .background(tokens.semanticGreen.copy(alpha = (swipeOffsetX.value / tearThresholdPx).coerceIn(0.08f, 0.22f)))
                    .padding(start = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.Check, null, tint = tokens.semanticGreen, modifier = Modifier.size(18.dp))
                Text(
                    text = if (swipeOffsetX.value >= tearThresholdPx) "松手撕票完成" else "右滑撕票完成",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.semanticGreen
                )
            }
        } else if (isTodo && swipeOffsetX.value < -12f) {
            val leftRatio = (-swipeOffsetX.value / tearThresholdPx).coerceIn(0.10f, 0.26f)
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(18.dp))
                    .background(tokens.semanticWarning.copy(alpha = leftRatio))
                    .padding(end = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)
            ) {
                Text(
                    text = if (-swipeOffsetX.value >= tearThresholdPx) "松手紧急专注" else "左滑紧急专注",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.semanticWarning
                )
                Icon(Icons.Default.Bolt, null, tint = tokens.semanticWarning, modifier = Modifier.size(18.dp))
            }
        }

        // 统一实体纸票外壳：上半部 18 齿微齿双色主票 + 聚焦时内部无缝延展的紧凑细节折页
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    translationX = swipeOffsetX.value
                    rotationZ = (swipeOffsetX.value / 110f).coerceIn(-3.0f, 3.6f)
                    alpha = tearAlpha.value * focusAlpha
                }
                .then(
                    if (isTodo) {
                        Modifier.pointerInput(task.id) {
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    rawDragX = 0f
                                    triggeredThresholdHaptic = false
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    rawDragX = (rawDragX + dragAmount).coerceIn(
                                        -tearThresholdPx * 1.5f,
                                        tearThresholdPx * 1.6f
                                    )
                                    if (kotlin.math.abs(rawDragX) > 8f) {
                                        change.consume()
                                        val visualX = rawDragX * 0.85f
                                        scope.launch { swipeOffsetX.snapTo(visualX) }
                                        if (kotlin.math.abs(visualX) >= tearThresholdPx && !triggeredThresholdHaptic) {
                                            triggeredThresholdHaptic = true
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        }
                                    }
                                },
                                onDragEnd = {
                                    when {
                                        swipeOffsetX.value >= tearThresholdPx -> triggerTearComplete()
                                        swipeOffsetX.value <= -tearThresholdPx -> {
                                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                            scope.launch { swipeOffsetX.animateTo(0f, spring(0.76f, 520f)) }
                                            latestOnLeftSwipeTempFocus()
                                        }
                                        else -> scope.launch { swipeOffsetX.animateTo(0f, spring(0.75f, 500f)) }
                                    }
                                },
                                onDragCancel = {
                                    scope.launch { swipeOffsetX.animateTo(0f, spring(0.75f, 500f)) }
                                }
                            )
                        }
                    } else Modifier
                )
                .shadow(
                    elevation = when {
                        isFocused && tokens.isDark -> 13.dp
                        isFocused && !tokens.isDark -> 15.dp
                        tokens.isDark -> 6.dp
                        else -> 9.dp
                    },
                    shape = RoundedCornerShape(18.dp),
                    ambientColor = tokens.shadowAmbient,
                    spotColor = tokens.shadowContact
                )
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.verticalGradient(listOf(tokens.surfaceCardStart, tokens.surfaceCardEnd)))
        ) {
            // 上半部：1:1 复刻「存根」极细无缝微齿双色主票（轻点切换互斥聚焦）
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawWithCache {
                        val w = size.width
                        val h = size.height
                        val splitX = w * 0.695f
                        val teethCount = 18
                        val toothDepth = 2.2.dp.toPx()
                        val pitch = h / teethCount

                        val rightStubPath = Path().apply {
                            moveTo(splitX, 0f)
                            lineTo(w, 0f)
                            lineTo(w, h)
                            lineTo(splitX, h)
                            for (i in teethCount - 1 downTo 0) {
                                val yMid = i * pitch + pitch * 0.5f
                                val yTop = i * pitch
                                lineTo(splitX - toothDepth, yMid)
                                lineTo(splitX, yTop)
                            }
                            close()
                        }

                        val leftBrush = Brush.linearGradient(
                            colors = listOf(tokens.surfaceCardStart, tokens.surfaceCardEnd),
                            start = Offset(0f, 0f),
                            end = Offset(splitX, h)
                        )
                        val stubBrush = Brush.linearGradient(
                            colors = listOf(stubStart, stubEnd),
                            start = Offset(splitX, 0f),
                            end = Offset(w, h)
                        )
                        val topRimBrush = Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.04f to Color.Transparent,
                                0.28f to tokens.topSpecularHighlight,
                                0.72f to tokens.topSpecularHighlight,
                                0.96f to Color.Transparent
                            )
                        )

                        onDrawBehind {
                            drawRect(brush = leftBrush)
                            drawPath(path = rightStubPath, brush = stubBrush)
                            drawLine(
                                brush = topRimBrush,
                                start = Offset(16.dp.toPx(), 0.5.dp.toPx()),
                                end = Offset(w - 16.dp.toPx(), 0.5.dp.toPx()),
                                strokeWidth = if (isFocused) 1.dp.toPx() else 0.75.dp.toPx()
                            )
                        }
                    }
                    .combinedClickable(
                        interactionSource = cardInteraction,
                        indication = null,
                        onClick = {
                            if (!isCompleting) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onToggleFocus()
                            }
                        },
                        onDoubleClick = null,
                        onLongClick = onLongPress?.let { cb ->
                            {
                                if (!isCompleting) {
                                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                    cb()
                                }
                            }
                        }
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 左侧主体区（69.5%）：纯粹 2 行杂志级排版，聚焦时放开至 2 行看全标题
                    Column(
                        modifier = Modifier
                            .weight(0.695f)
                            .padding(start = 18.dp, end = 12.dp, top = 15.dp, bottom = 15.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (task.isPinned && isTodo) {
                                Icon(
                                    imageVector = Icons.Default.PushPin,
                                    contentDescription = "置顶",
                                    tint = tokens.accentBlue,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                                color = tokens.textPrimary,
                                maxLines = if (isFocused) 2 else 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Text(
                            text = if (isOverdue) "已逾期 · $metaLine" else metaLine,
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = if (isOverdue) tokens.semanticUrgent else tokens.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // 右侧副券（30.5%）：深沉低饱和底色 + 纯粹质感白大数字（浅色黑曜墨色）
                    Box(
                        modifier = Modifier
                            .weight(0.305f)
                            .fillMaxHeight()
                            .padding(horizontal = 8.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            val numberColor = when (task.status) {
                                TaskStatus.DONE -> tokens.semanticGreen
                                else -> tokens.textPrimary
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (isTodo && task.weight >= 90) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(tokens.semanticUrgent)
                                    )
                                }
                                Text(
                                    text = "${task.weight}",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.6).sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = numberColor,
                                    maxLines = 1
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = when (task.status) {
                                    TaskStatus.DONE -> "已完成"
                                    TaskStatus.ARCHIVED -> "已归档"
                                    else -> weightShortLabel(task.weight)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary.copy(alpha = 0.85f),
                                maxLines = 1
                            )
                        }
                    }
                }

                // 跨骑在左票身尾部的双环做旧红章
                if (isTodo && task.nagCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 104.dp)
                            .size(46.dp)
                            .graphicsLayer { rotationZ = -15f },
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val outerR = size.minDimension / 2f - 1.4.dp.toPx()
                            val innerR = outerR - 4.8.dp.toPx()
                            val stampCol = tokens.stampColor.copy(alpha = if (tokens.isDark) 0.78f else 0.72f)
                            drawCircle(color = stampCol, radius = outerR, center = center, style = Stroke(width = 1.7.dp.toPx()))
                            drawCircle(color = stampCol.copy(alpha = stampCol.alpha * 0.75f), radius = innerR, center = center, style = Stroke(width = 0.8.dp.toPx()))
                            for (deg in listOf(0.0, 90.0, 180.0, 270.0)) {
                                val rad = Math.toRadians(deg)
                                val dotR = (outerR + innerR) / 2f
                                drawCircle(
                                    color = stampCol,
                                    radius = 0.9.dp.toPx(),
                                    center = Offset(
                                        center.x + (dotR * cos(rad)).toFloat(),
                                        center.y + (dotR * sin(rad)).toFloat()
                                    )
                                )
                            }
                            stampDots.forEach { (dx, dy, radDp) ->
                                drawCircle(
                                    color = tokens.surfaceCard.copy(alpha = 0.34f),
                                    radius = radDp.dp.toPx(),
                                    center = Offset(center.x + dx * outerR, center.y + dy * outerR)
                                )
                            }
                        }
                        Text(
                            text = "催×${task.nagCount}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = tokens.stampColor.copy(alpha = 0.86f),
                            maxLines = 1
                        )
                    }
                }
            }

            // 下半部：纸票内部无缝延展的紧凑细节折页（干脆 160ms/140ms 曲线，切换卡片零滞后）
            AnimatedVisibility(
                visible = isFocused,
                enter = expandVertically(tween(160, easing = FastOutSlowInEasing)) + fadeIn(tween(130)),
                exit = shrinkVertically(tween(140, easing = FastOutSlowInEasing)) + fadeOut(tween(110))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 14.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(0.6.dp)
                            .background(tokens.rimBorderStrong)
                    )

                    if (task.nextAction.isNotBlank()) {
                        Text(
                            text = "↳ ${task.nextAction}",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (previewSubSteps.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            previewSubSteps.forEachIndexed { idx, step ->
                                InlineSubStepCheckRow(
                                    step = step,
                                    onLightCard = true,
                                    trailingBadge = if (idx == previewSubSteps.lastIndex && remainingSubCount > 0) "+$remainingSubCount" else null,
                                    onToggle = {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        onToggleSubStep(step)
                                    }
                                )
                            }
                        }
                    } else if (fallbackSummary.isNotBlank()) {
                        Text(
                            text = fallbackSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 1.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        if (isTodo) {
                            ExpandedGlassActionChip(
                                text = "完成",
                                icon = Icons.Default.Check,
                                tint = tokens.semanticGreen,
                                emphasized = true,
                                onClick = { triggerTearComplete() }
                            )
                            ExpandedGlassActionChip(
                                text = resolveActionDisplayLabel(slot2Action, smartLabel, task.isPinned),
                                tint = if (slot2Action == CardQuickAction.AI_MICRO_STEP) tokens.accentBlue else tokens.textPrimary,
                                emphasized = slot2Action == CardQuickAction.AI_MICRO_STEP,
                                onClick = {
                                    onToggleFocus()
                                    onExecuteCustomAction(slot2Action)
                                }
                            )
                            ExpandedGlassActionChip(
                                text = resolveActionDisplayLabel(slot3Action, smartLabel, task.isPinned),
                                tint = if (slot3Action == CardQuickAction.AI_MICRO_STEP) tokens.accentBlue else tokens.textPrimary,
                                emphasized = slot3Action == CardQuickAction.AI_MICRO_STEP,
                                onClick = {
                                    onToggleFocus()
                                    onExecuteCustomAction(slot3Action)
                                }
                            )
                        } else {
                            ExpandedGlassActionChip(
                                text = "恢复待办",
                                icon = Icons.Default.Restore,
                                tint = tokens.accentBlue,
                                emphasized = true,
                                onClick = {
                                    onToggleFocus()
                                    onReopen()
                                }
                            )
                            ExpandedGlassActionChip(
                                text = "删除",
                                icon = Icons.Default.DeleteOutline,
                                tint = tokens.semanticUrgent,
                                emphasized = false,
                                onClick = {
                                    onToggleFocus()
                                    onDelete()
                                }
                            )
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        Row(
                            modifier = Modifier
                                .bounceClick {
                                    onToggleFocus()
                                    onClick()
                                }
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "详情",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "进入详情",
                                tint = tokens.textMuted,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

fun resolveActionDisplayLabel(action: CardQuickAction, smartSnoozeLabel: String, isPinned: Boolean): String =
    when (action) {
        CardQuickAction.SMART_SNOOZE -> smartSnoozeLabel
        CardQuickAction.PIN_TODAY -> if (isPinned) "取消置顶" else "置顶"
        else -> action.label
    }

@Composable
private fun ExpandedGlassActionChip(
    text: String,
    tint: Color,
    emphasized: Boolean,
    onClick: () -> Unit,
    icon: ImageVector? = null
) {
    val tokens = LocalTaskBrainTokens.current
    Row(
        modifier = Modifier
            .bounceClick(onClick = onClick)
            .clip(RoundedCornerShape(999.dp))
            .background(
                if (emphasized) tint.copy(alpha = if (tokens.isDark) 0.18f else 0.12f)
                else tokens.surfaceCard.copy(alpha = if (tokens.isDark) 0.90f else 0.95f)
            )
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (emphasized) tint else tokens.textPrimary,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * 底部唯一常驻 5 层菲涅尔液态水晶「打字 / 语音 / 发图 / 文档 / AI 发送」极速输入岛
 */
@Composable
fun PermanentQuickCaptureBar(
    inputText: String,
    imageUris: List<Uri>,
    attachedDocs: List<AttachedDocument>,
    isParsingDocs: Boolean,
    isAnalyzing: Boolean,
    setAsTopPriority: Boolean,
    defaultTempFocusMinutes: Int,
    placeholder: String,
    onTextChange: (String) -> Unit,
    onToggleTopPriority: () -> Unit,
    onRequestVoice: () -> Unit,
    onRequestCamera: () -> Unit,
    onRequestGallery: () -> Unit,
    onRequestDocument: () -> Unit,
    onRemoveImage: (Uri) -> Unit,
    onRemoveDocument: (String) -> Unit,
    onSubmit: () -> Unit,
    onCancelAnalyze: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalTaskBrainTokens.current
    val canSend = !isAnalyzing && !isParsingDocs &&
        (inputText.isNotBlank() || imageUris.isNotEmpty() || attachedDocs.isNotEmpty())

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .animateContentSize(animationSpec = spring(dampingRatio = 0.84f, stiffness = 440f)),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (imageUris.isNotEmpty() || attachedDocs.isNotEmpty() || isParsingDocs) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                items(imageUris, key = { "img_${it}" }) { uri ->
                    CompactImageThumb(uri = uri, enabled = !isAnalyzing, onRemove = { onRemoveImage(uri) })
                }
                items(attachedDocs, key = { "doc_${it.id}" }) { doc ->
                    CompactDocumentChip(doc = doc, enabled = !isAnalyzing, onRemove = { onRemoveDocument(doc.id) })
                }
                if (isParsingDocs) {
                    item(key = "doc_parsing") {
                        Row(
                            modifier = Modifier
                                .height(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(tokens.surfaceCardElevated)
                                .border(0.75.dp, tokens.rimBorder, RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 1.8.dp,
                                color = tokens.accentBlue
                            )
                            Text(
                                text = "正在读取文档...",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassSurface(
                    cornerRadius = 28.dp,
                    tokens = tokens,
                    elevation = 14.dp
                )
                .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (inputText.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = inputText,
                    onValueChange = onTextChange,
                    enabled = !isAnalyzing,
                    minLines = 1,
                    maxLines = 4,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = tokens.textPrimary,
                        fontSize = 14.5.sp,
                        lineHeight = 20.sp
                    ),
                    cursorBrush = SolidColor(if (setAsTopPriority) tokens.semanticWarning else tokens.accentBlue),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (canSend) {
                // 输入态内嵌极简「此刻」轻胶囊（零外挂长条，点亮化为温润暖金）
                Row(
                    modifier = Modifier
                        .bounceClick(onClick = onToggleTopPriority)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (setAsTopPriority) tokens.semanticWarning.copy(alpha = if (tokens.isDark) 0.22f else 0.14f)
                            else tokens.surfaceSubtle.copy(alpha = 0.72f)
                        )
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (setAsTopPriority) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(tokens.semanticWarning)
                        )
                    }
                    Text(
                        text = if (setAsTopPriority) "此刻 · ${defaultTempFocusMinutes}m" else "此刻",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = if (setAsTopPriority) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (setAsTopPriority) tokens.semanticWarning else tokens.textSecondary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
            } else {
                IconButton(onClick = onRequestVoice, enabled = !isAnalyzing && !isParsingDocs, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.Mic, "语音速记", tint = tokens.textSecondary, modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = onRequestCamera, enabled = !isAnalyzing && !isParsingDocs, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.CameraAlt, "拍照", tint = tokens.textSecondary, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onRequestGallery, enabled = !isAnalyzing && !isParsingDocs, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.PhotoLibrary, "相册", tint = tokens.textSecondary, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onRequestDocument, enabled = !isAnalyzing && !isParsingDocs, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.AttachFile, "导入文档", tint = tokens.textSecondary, modifier = Modifier.size(19.dp))
                }
            }

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .bounceClick(enabled = canSend || isAnalyzing) {
                        if (isAnalyzing) onCancelAnalyze() else onSubmit()
                    }
                    .clip(CircleShape)
                    .drawBehind {
                        if (canSend || isAnalyzing) {
                            val sendColors = if (setAsTopPriority) {
                                listOf(Color(0xFFD8883C), Color(0xFFB86724))
                            } else {
                                listOf(tokens.accentBlue, tokens.semanticIndigo)
                            }
                            drawCircle(brush = Brush.linearGradient(sendColors))
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color.White.copy(alpha = 0.35f), Color.Transparent),
                                    center = Offset(size.width * 0.35f, size.height * 0.25f),
                                    radius = size.width * 0.5f
                                )
                            )
                        } else {
                            drawCircle(color = tokens.surfaceSubtle)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (isAnalyzing) {
                    CircularProgressIndicator(modifier = Modifier.size(17.dp), strokeWidth = 2.dp, color = Color.White)
                } else {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "AI 解析",
                        tint = if (canSend) Color.White else tokens.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactImageThumb(
    uri: Uri,
    enabled: Boolean,
    onRemove: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalTaskBrainTokens.current
    val bitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(initialValue = null, key1 = uri) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val opts = BitmapFactory.Options().apply { inSampleSize = 6 }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, opts)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }

    Box(
        modifier = Modifier
            .size(52.dp)
            .shadow(4.dp, RoundedCornerShape(12.dp), ambientColor = tokens.shadowAmbient)
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.surfaceSubtle)
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!,
                contentDescription = "已选图片",
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }
        if (enabled) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(3.dp)
                    .size(17.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.72f))
                    .clickable(onClick = onRemove),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Close, "移除", tint = Color.White, modifier = Modifier.size(10.dp))
            }
        }
    }
}

/** 已附加文档胶囊卡（Word 蓝 / Excel 绿 / PPT 橙 / PDF 红 / 文本灰 + 文件名与字数/页数） */
@Composable
private fun CompactDocumentChip(
    doc: AttachedDocument,
    enabled: Boolean,
    onRemove: () -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    val (badgeLabel, badgeColor) = when (doc.extension.lowercase()) {
        "docx", "doc" -> "W" to tokens.accentBlue
        "xlsx", "xls", "csv" -> "X" to tokens.semanticGreen
        "pptx", "ppt" -> "P" to tokens.semanticWarning
        "pdf" -> "PDF" to tokens.semanticUrgent
        else -> "TXT" to tokens.semanticIndigo
    }

    Row(
        modifier = Modifier
            .height(52.dp)
            .shadow(4.dp, RoundedCornerShape(14.dp), ambientColor = tokens.shadowAmbient)
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.surfaceCardElevated)
            .border(0.75.dp, badgeColor.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .padding(start = 8.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(badgeColor.copy(alpha = if (tokens.isDark) 0.24f else 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = badgeLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = badgeColor,
                fontSize = if (badgeLabel.length > 1) 9.5.sp else 12.sp
            )
        }

        Column(
            modifier = Modifier.width(126.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = doc.displayName,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = doc.summaryBadge,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = tokens.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (enabled) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(tokens.surfaceSubtle)
                    .clickable(onClick = onRemove),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Close, "移除文档", tint = tokens.textSecondary, modifier = Modifier.size(12.dp))
            }
        }
    }
}

/** 统一无切口双主题圆角填充输入框 */
@Composable
fun ObsidianTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 5,
    enabled: Boolean = true,
    trailingIcon: @Composable (() -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    val tokens = LocalTaskBrainTokens.current
    TextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        enabled = enabled,
        trailingIcon = trailingIcon,
        visualTransformation = visualTransformation,
        shape = RoundedCornerShape(16.dp),
        colors = TextFieldDefaults.colors(
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            focusedContainerColor = tokens.surfaceSubtle.copy(alpha = if (tokens.isDark) 0.78f else 0.92f),
            unfocusedContainerColor = tokens.surfaceSubtle.copy(alpha = if (tokens.isDark) 0.54f else 0.76f),
            disabledContainerColor = tokens.surfaceSubtle.copy(alpha = 0.35f),
            focusedLabelColor = tokens.accentBlue,
            unfocusedLabelColor = tokens.textSecondary,
            focusedTextColor = tokens.textPrimary,
            unfocusedTextColor = tokens.textPrimary,
            cursorColor = tokens.accentBlue
        ),
        modifier = modifier.border(
            width = 0.75.dp,
            color = tokens.rimBorder,
            shape = RoundedCornerShape(16.dp)
        )
    )
}
