package com.hemon.taskbrain.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.AutoAwesome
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.geometry.Size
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hemon.taskbrain.data.local.RecurrenceRule
import com.hemon.taskbrain.data.local.TaskStatus
import com.hemon.taskbrain.data.local.TaskWithSubSteps
import com.hemon.taskbrain.data.settings.CardQuickAction
import com.hemon.taskbrain.ui.theme.LocalTaskBrainTokens
import com.hemon.taskbrain.ui.theme.TaskBrainTokens
import com.hemon.taskbrain.ui.theme.weightShortLabel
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
 * 5 层光学菲涅尔液态水晶玻璃表面（L1 悬空影 + L2 高透渐变 + L3 凹面折射体光 + L4 非均匀方向性菲涅尔双弧高光）
 * 使用 drawWithCache 缓存全部 Brush，120fps 零卡顿。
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
        // 非均匀方向性菲涅尔亮边：顶部 10~2 点锐利亮白，左右 3/9 点隐没，底部 4~8 点次反光
        val fresnelBrush = Brush.sweepGradient(
            colorStops = arrayOf(
                0.00f to tokens.glassFresnelSide,
                0.15f to tokens.glassFresnelBottom,
                0.25f to tokens.glassFresnelBottom,
                0.36f to tokens.glassFresnelSide,
                0.50f to tokens.glassFresnelSide,
                0.64f to tokens.glassFresnelTop,
                0.75f to tokens.glassFresnelTop,
                0.86f to tokens.glassFresnelTop.copy(alpha = tokens.glassFresnelTop.alpha * 0.7f),
                1.00f to tokens.glassFresnelSide
            ),
            center = Offset(size.width * 0.5f, size.height * 0.5f)
        )
        val strokePx = 1.1.dp.toPx()
        onDrawBehind {
            drawRoundRect(brush = bgBrush, cornerRadius = cr)
            drawRoundRect(brush = volumeBrush, cornerRadius = cr)
            drawRoundRect(
                brush = fresnelBrush,
                cornerRadius = cr,
                style = Stroke(width = strokePx)
            )
        }
    }

/**
 * 4 层 Z 轴空气舞台背景画布：
 * - 深色：深邃夜空 #06070A + 顶部午夜靛蓝环境氛围光晕 (#18223D -> #0E1324 -> 透明)
 * - 浅色：温润淡亚麻灰 #EEF1F6 + 顶部晨雾天青微光 (#DCE8FA -> 透明)，让珍珠白卡片零边框自然浮出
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
                            0.00f to tokens.bgAmbientTop.copy(alpha = 0.72f),
                            0.42f to tokens.bgAmbientMid.copy(alpha = 0.36f),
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
 * 去 360° 硬灰框的艺术品级分组卡片：
 * 靠斜向表面微渐变 + 顶部受光镜面棱线 + 环境柔影自然浮出，摒弃二维铁皮线框。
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
                // 仅顶边受光棱线（两侧自然衰减消失），彻底摆脱 360° 均匀硬灰框
                val topRimBrush = Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0.05f to Color.Transparent,
                        0.32f to (borderColor ?: tokens.topSpecularHighlight),
                        0.68f to (borderColor ?: tokens.topSpecularHighlight),
                        0.95f to Color.Transparent
                    )
                )
                onDrawBehind {
                    drawRoundRect(brush = fillBrush, cornerRadius = cr)
                    drawLine(
                        brush = topRimBrush,
                        start = Offset(r * 0.7f, 0.5.dp.toPx()),
                        end = Offset(size.width - r * 0.7f, 0.5.dp.toPx()),
                        strokeWidth = 0.85.dp.toPx()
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

/** 低饱和柔和彩色底超椭圆图标 */
@Composable
fun ObsidianIconSquircle(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    iconSize: Dp = 18.dp
) {
    val tokens = LocalTaskBrainTokens.current
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(11.dp))
            .background(tint.copy(alpha = if (tokens.isDark) 0.16f else 0.11f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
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
 * 轻量无硬框液态分段切换器（清单 / 日历）+ 阻尼水滴滑块 + CLOCK_TICK 轻震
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

            // L5 高折射水滴滑块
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
 * 复刻标杆「实体电影票锯齿进度条」：
 * - 左右外缘居中各裁 6.5dp 半圆电影票打孔
 * - 左侧已完成区低饱和靛蓝渐变（展示最近一条待办/完成提示）
 * - 右侧未完成区 45° 细斜纹底纹（展示剩余项）
 * - 中间交界处用 6 齿真实尖角锯齿咬合！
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
    // 视觉分割点限制在 0.48..0.78 之间，保证左右文字区永远舒展可读
    val visualSplit = (0.48f + rawRatio * 0.30f).coerceIn(0.48f, 0.78f)
    val pctText = "${(rawRatio * 100).toInt()}%"

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .shadow(
                elevation = if (tokens.isDark) 8.dp else 10.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = tokens.shadowAmbient,
                spotColor = tokens.shadowContact
            )
            .drawWithCache {
                val w = size.width
                val h = size.height
                val r = 16.dp.toPx()
                val notchR = 6.5.dp.toPx()
                val splitX = w * visualSplit
                val toothDepth = 3.2.dp.toPx()
                val teethCount = 6
                val toothPitch = h / teethCount

                // 整张带左右电影票半圆缺口的外轮廓 Path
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

                // 左侧带锯齿右边界的完成/主焦点区域
                val leftFillPath = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(splitX, 0f)
                    for (i in 0 until teethCount) {
                        val yMid = i * toothPitch + toothPitch * 0.5f
                        val yEnd = (i + 1) * toothPitch
                        lineTo(splitX + toothDepth, yMid)
                        lineTo(splitX, yEnd)
                    }
                    lineTo(0f, h)
                    close()
                }

                val leftBrush = if (tokens.isDark) {
                    Brush.linearGradient(listOf(Color(0xFF333B6B), Color(0xFF21274A)))
                } else {
                    Brush.linearGradient(listOf(Color(0xFF2E3868), Color(0xFF21284D)))
                }
                val rightBrush = Brush.linearGradient(
                    listOf(tokens.surfaceCardStart, tokens.surfaceCardEnd)
                )
                val stripeStep = 9.dp.toPx()
                val stripeWidth = 2.dp.toPx()

                onDrawBehind {
                    clipPath(ticketClipPath) {
                        // 右侧底层 + 45° 斜纹底纹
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
                        // 左侧主区 + 锯齿咬合
                        drawPath(path = leftFillPath, brush = leftBrush)
                        // 顶部受光棱线
                        drawLine(
                            color = Color.White.copy(alpha = if (tokens.isDark) 0.14f else 0.35f),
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
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 左侧（深靛蓝票面，文字纯白清晰）
            Column(
                modifier = Modifier.weight(visualSplit),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = if (nextReminderTime.isNotBlank()) "下次提醒 · $nextReminderTime" else "今日已完成 $pctText",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1
                )
                Text(
                    text = nextReminderTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // 右侧（45°斜纹余量区）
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
 * 博物馆级「真物理锯齿咬合实体票据任务卡」
 * - 左票身 69% + 上下半圆缺口 + 11 齿真实锯齿撕边 + 1.2dp 咬合暗缝 + 3dp 模切落差影 + 右存根 31%
 * - 默认态极致修长清爽（无工业按钮行、无碎灰药丸，纯文字 · 点隔元信息）
 * - 催办红章刻意跨骑在左票身靠近锯齿线处（双环 + 随机颗粒做旧模拟真实印泥）
 * - 右滑 > 84dp 沿锯齿撕票完成；轻点原地弹簧展开你的自定义 3 槽位操作带 + 详情入口！
 */
@Composable
fun CustomizableTaskTicketCard(
    item: TaskWithSubSteps,
    timezone: String,
    slot2Action: CardQuickAction,
    slot3Action: CardQuickAction,
    onClick: () -> Unit,
    onDone: () -> Unit,
    onExecuteCustomAction: (CardQuickAction) -> Unit,
    onReopen: () -> Unit,
    onDelete: () -> Unit,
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
    val stubFg = when (task.status) {
        TaskStatus.DONE -> tokens.stubDoneFg
        TaskStatus.ARCHIVED -> tokens.stubArchivedFg
        else -> tokens.weightAccent(task.weight)
    }

    var isExpanded by remember(task.id) { mutableStateOf(false) }
    var isCompleting by remember(task.id) { mutableStateOf(false) }
    val swipeOffsetX = remember(task.id) { Animatable(0f) }
    val tearAlpha = remember(task.id) { Animatable(1f) }
    val tearThresholdPx = with(density) { 88.dp.toPx() }
    var triggeredThresholdHaptic by remember(task.id) { mutableStateOf(false) }
    var rawDragX by remember(task.id) { mutableFloatStateOf(0f) }

    val smartLabel = remember(timezone) { TimeUtils.computeSmartSnooze(timezone).first }

    // 构建元信息无框点隔字符串
    val metaLine = remember(task.remindAtMillis, task.recurrenceRule, task.tags, item.subSteps, timezone) {
        buildList {
            add(TimeUtils.formatFriendly(task.remindAtMillis, timezone))
            RecurrenceRule.displayLabel(task.recurrenceRule).takeIf { it.isNotEmpty() }?.let { add(it) }
            task.tagList.firstOrNull()?.let { add("#$it") }
            if (item.subSteps.isNotEmpty()) {
                add("${item.subSteps.count { it.isDone }}/${item.subSteps.size}")
            }
        }.joinToString("  ·  ")
    }

    // 固定随机种子生成真实印泥颗粒斑点（不随重组跳动）
    val stampDots = remember(task.id) {
        val rng = Random(task.id * 31L + 7L)
        List(8) {
            Triple(
                (rng.nextFloat() * 2f - 1f) * 0.78f,
                (rng.nextFloat() * 2f - 1f) * 0.78f,
                0.7f + rng.nextFloat() * 0.9f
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

    Column(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = spring(dampingRatio = 0.80f, stiffness = 420f))
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // 右滑底层翡翠绿「松手撕票完成」微提示
            if (isTodo && swipeOffsetX.value > 12f) {
                Row(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(20.dp))
                        .background(tokens.semanticGreen.copy(alpha = (swipeOffsetX.value / tearThresholdPx).coerceIn(0.08f, 0.22f)))
                        .padding(start = 22.dp),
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
            }

            // 实体物理锯齿双片票据主体
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationX = swipeOffsetX.value
                        rotationZ = (swipeOffsetX.value / 110f).coerceIn(0f, 3.8f)
                        alpha = tearAlpha.value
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
                                        rawDragX = (rawDragX + dragAmount).coerceAtLeast(0f)
                                        if (rawDragX > 6f) {
                                            change.consume()
                                            scope.launch { swipeOffsetX.snapTo(rawDragX * 0.85f) }
                                            if (rawDragX * 0.85f >= tearThresholdPx && !triggeredThresholdHaptic) {
                                                triggeredThresholdHaptic = true
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        if (swipeOffsetX.value >= tearThresholdPx) {
                                            triggerTearComplete()
                                        } else {
                                            scope.launch {
                                                swipeOffsetX.animateTo(0f, spring(0.72f, 460f))
                                            }
                                        }
                                    },
                                    onDragCancel = {
                                        scope.launch {
                                            swipeOffsetX.animateTo(0f, spring(0.72f, 460f))
                                        }
                                    }
                                )
                            }
                        } else Modifier
                    )
                    .shadow(
                        elevation = if (tokens.isDark) 7.dp else 10.dp,
                        shape = RoundedCornerShape(20.dp),
                        ambientColor = tokens.shadowAmbient,
                        spotColor = tokens.shadowContact
                    )
                    .drawWithCache {
                        val w = size.width
                        val h = size.height
                        val r = 20.dp.toPx()
                        val splitX = w * 0.695f
                        val notchR = 5.dp.toPx()
                        val toothDepth = 3.4.dp.toPx()
                        val teethCount = 11
                        val usableH = (h - 2f * notchR).coerceAtLeast(10f)
                        val pitch = usableH / teethCount
                        val gap = 1.15.dp.toPx()

                        // 左票身独立闭合 Path（右侧带 11 个真实尖角锯齿 + 上下半圆切口）
                        val leftPath = Path().apply {
                            moveTo(r, 0f)
                            lineTo(splitX - notchR, 0f)
                            arcTo(Rect(splitX - notchR, -notchR, splitX + notchR, notchR), 180f, -90f, false)
                            for (i in 0 until teethCount) {
                                val yMid = notchR + i * pitch + pitch * 0.5f
                                val yEnd = notchR + (i + 1) * pitch
                                lineTo(splitX - toothDepth, yMid)
                                lineTo(splitX, yEnd)
                            }
                            arcTo(Rect(splitX - notchR, h - notchR, splitX + notchR, h + notchR), -90f, -90f, false)
                            lineTo(r, h)
                            arcTo(Rect(0f, h - 2 * r, 2 * r, h), 90f, 90f, false)
                            lineTo(0f, r)
                            arcTo(Rect(0f, 0f, 2 * r, 2 * r), 180f, 90f, false)
                            close()
                        }

                        // 右存根独立闭合 Path（左侧同相位锯齿右移 gap，呈现模切咬合缝）
                        val rightStart = splitX + gap
                        val rightPath = Path().apply {
                            moveTo(rightStart, notchR)
                            arcTo(Rect(rightStart - notchR, -notchR, rightStart + notchR, notchR), 90f, -90f, false)
                            lineTo(w - r, 0f)
                            arcTo(Rect(w - 2 * r, 0f, w, 2 * r), -90f, 90f, false)
                            lineTo(w, h - r)
                            arcTo(Rect(w - 2 * r, h - 2 * r, w, h), 0f, 90f, false)
                            lineTo(rightStart + notchR, h)
                            arcTo(Rect(rightStart - notchR, h - notchR, rightStart + notchR, h + notchR), 0f, -90f, false)
                            for (i in teethCount - 1 downTo 0) {
                                val yMid = notchR + i * pitch + pitch * 0.5f
                                val yStart = notchR + i * pitch
                                lineTo(rightStart - toothDepth, yMid)
                                lineTo(rightStart, yStart)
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
                            start = Offset(rightStart, 0f),
                            end = Offset(w, h)
                        )
                        val dropShadowBrush = Brush.horizontalGradient(
                            colors = listOf(tokens.perforationDropShadow, Color.Transparent),
                            startX = rightStart - toothDepth,
                            endX = rightStart + 5.dp.toPx()
                        )
                        val topRimBrush = Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.04f to Color.Transparent,
                                0.25f to tokens.topSpecularHighlight,
                                0.65f to tokens.topSpecularHighlight,
                                0.96f to Color.Transparent
                            )
                        )

                        onDrawBehind {
                            drawPath(path = leftPath, brush = leftBrush)
                            drawPath(path = rightPath, brush = stubBrush)
                            // 在锯齿右侧叠加 3.5dp 模切落差微暗影，呈现两层纸片微落差触感
                            clipPath(rightPath) {
                                drawRect(
                                    brush = dropShadowBrush,
                                    topLeft = Offset(rightStart - toothDepth, 0f),
                                    size = Size(toothDepth + 5.dp.toPx(), h)
                                )
                            }
                            // 仅顶边极细受光高光（0 侧边/底边硬灰框）
                            drawLine(
                                brush = topRimBrush,
                                start = Offset(r, 0.5.dp.toPx()),
                                end = Offset(w - r, 0.5.dp.toPx()),
                                strokeWidth = 0.8.dp.toPx()
                            )
                        }
                    }
                    .bounceClick(enabled = !isCompleting) {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        isExpanded = !isExpanded
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    // 左票身：杂志级克制 2.5 行排版（高度自然收敛至 ~98dp）
                    Column(
                        modifier = Modifier
                            .weight(0.695f)
                            .padding(start = 18.dp, end = 14.dp, top = 16.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (task.isPinned && isTodo) {
                                Icon(
                                    imageVector = Icons.Default.PushPin,
                                    contentDescription = "置顶",
                                    tint = tokens.accentBlue,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.5.sp),
                                color = tokens.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }

                        if (task.nextAction.isNotBlank()) {
                            Text(
                                text = "↳ ${task.nextAction}",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // 无框纯文字 · 点隔元信息（零碎药丸！）
                        Text(
                            text = if (isOverdue) "已逾期  ·  $metaLine" else metaLine,
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = if (isOverdue) tokens.semanticUrgent else tokens.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // 右存根副券（30.5% 宽）：超大号瑞士平面巨数 + 宽字距等级短标
                    Box(
                        modifier = Modifier
                            .weight(0.305f)
                            .fillMaxHeight()
                            .padding(horizontal = 8.dp, vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "${task.weight}",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-1).sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = stubFg,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = when (task.status) {
                                    TaskStatus.DONE -> "已 完"
                                    TaskStatus.ARCHIVED -> "归 档"
                                    else -> weightShortLabel(task.weight).toCharArray().joinToString(" ")
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    letterSpacing = 1.2.sp
                                ),
                                color = stubFg.copy(alpha = 0.78f),
                                maxLines = 1
                            )
                        }
                    }
                }

                // 真实双环颗粒做旧印泥红章：刻意跨骑压在左票身靠近锯齿线处的文字一角，绝不被裁切！
                if (isTodo && task.nagCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 116.dp, bottom = 10.dp)
                            .size(48.dp)
                            .graphicsLayer { rotationZ = -16f },
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val outerR = size.minDimension / 2f - 1.5.dp.toPx()
                            val innerR = outerR - 5.dp.toPx()
                            val stampCol = tokens.stampColor.copy(alpha = if (tokens.isDark) 0.76f else 0.72f)
                            // 外粗环 + 内细环
                            drawCircle(color = stampCol, radius = outerR, center = center, style = Stroke(width = 1.8.dp.toPx()))
                            drawCircle(color = stampCol.copy(alpha = stampCol.alpha * 0.75f), radius = innerR, center = center, style = Stroke(width = 0.8.dp.toPx()))
                            // 环形四颗微星锚点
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
                            // 模拟橡胶印泥轻微斑驳做旧（用卡片底色微点破除矢量死板感）
                            stampDots.forEach { (dx, dy, radDp) ->
                                drawCircle(
                                    color = tokens.surfaceCard.copy(alpha = 0.36f),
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
                            color = tokens.stampColor.copy(alpha = 0.85f),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // 原地弹簧展开的无框液态快捷动作带（保留你的全部 3 槽位自定义自由度，默认态 0 视觉污染！）
        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically(spring(0.80f, 440f)) + fadeIn(),
            exit = shrinkVertically(spring(0.85f, 480f)) + fadeOut()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, start = 6.dp, end = 6.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                            isExpanded = false
                            onExecuteCustomAction(slot2Action)
                        }
                    )
                    ExpandedGlassActionChip(
                        text = resolveActionDisplayLabel(slot3Action, smartLabel, task.isPinned),
                        tint = if (slot3Action == CardQuickAction.AI_MICRO_STEP) tokens.accentBlue else tokens.textPrimary,
                        emphasized = slot3Action == CardQuickAction.AI_MICRO_STEP,
                        onClick = {
                            isExpanded = false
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
                            isExpanded = false
                            onReopen()
                        }
                    )
                    ExpandedGlassActionChip(
                        text = "删除",
                        icon = Icons.Default.DeleteOutline,
                        tint = tokens.semanticUrgent,
                        emphasized = false,
                        onClick = {
                            isExpanded = false
                            onDelete()
                        }
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                // 轻盈详情入口
                Row(
                    modifier = Modifier
                        .bounceClick {
                            isExpanded = false
                            onClick()
                        }
                        .padding(horizontal = 6.dp, vertical = 6.dp),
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
 * 底部唯一常驻 5 层菲涅尔液态水晶「打字 / 语音 / 发图 / AI 发送」极速输入岛
 * 单处消费 navigationBarsPadding().imePadding()，防双层空白。
 */
@Composable
fun PermanentQuickCaptureBar(
    inputText: String,
    imageUris: List<Uri>,
    isAnalyzing: Boolean,
    placeholder: String,
    onTextChange: (String) -> Unit,
    onRequestVoice: () -> Unit,
    onRequestCamera: () -> Unit,
    onRequestGallery: () -> Unit,
    onRemoveImage: (Uri) -> Unit,
    onSubmit: () -> Unit,
    onCancelAnalyze: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalTaskBrainTokens.current
    val canSend = !isAnalyzing && (inputText.isNotBlank() || imageUris.isNotEmpty())

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .animateContentSize(animationSpec = spring(dampingRatio = 0.84f, stiffness = 440f)),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (imageUris.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(imageUris, key = { it.toString() }) { uri ->
                    CompactImageThumb(uri = uri, enabled = !isAnalyzing, onRemove = { onRemoveImage(uri) })
                }
            }
        }

        // 5 层菲涅尔液态水晶悬浮输入岛
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassSurface(
                    cornerRadius = 28.dp,
                    tokens = tokens,
                    elevation = if (tokens.isDark) 14.dp else 14.dp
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
                    textStyle = TextStyle(
                        color = tokens.textPrimary,
                        fontSize = 14.5.sp,
                        lineHeight = 20.sp
                    ),
                    cursorBrush = SolidColor(tokens.accentBlue),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            IconButton(onClick = onRequestVoice, enabled = !isAnalyzing, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Mic, "语音速记", tint = tokens.textSecondary, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onRequestCamera, enabled = !isAnalyzing, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.CameraAlt, "拍照", tint = tokens.textSecondary, modifier = Modifier.size(19.dp))
            }
            IconButton(onClick = onRequestGallery, enabled = !isAnalyzing, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.PhotoLibrary, "相册", tint = tokens.textSecondary, modifier = Modifier.size(19.dp))
            }

            // 克制高质感 AI 水晶圆球按钮
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .bounceClick(enabled = canSend || isAnalyzing) {
                        if (isAnalyzing) onCancelAnalyze() else onSubmit()
                    }
                    .clip(CircleShape)
                    .drawBehind {
                        if (canSend || isAnalyzing) {
                            drawCircle(
                                brush = Brush.linearGradient(
                                    colors = listOf(tokens.accentBlue, tokens.semanticIndigo)
                                )
                            )
                            // 顶部微小水晶反光高光点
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

/** 统一去重框化双主题圆角输入框 */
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
    OutlinedTextField(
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
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = tokens.accentBlue.copy(alpha = 0.75f),
            unfocusedBorderColor = Color.Transparent,
            focusedContainerColor = tokens.surfaceSubtle.copy(alpha = if (tokens.isDark) 0.72f else 0.90f),
            unfocusedContainerColor = tokens.surfaceSubtle.copy(alpha = if (tokens.isDark) 0.50f else 0.72f),
            focusedLabelColor = tokens.accentBlue,
            unfocusedLabelColor = tokens.textSecondary,
            focusedTextColor = tokens.textPrimary,
            unfocusedTextColor = tokens.textPrimary,
            cursorColor = tokens.accentBlue
        ),
        modifier = modifier
    )
}
