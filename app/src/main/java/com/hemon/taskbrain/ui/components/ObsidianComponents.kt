package com.hemon.taskbrain.ui.components

import android.graphics.BitmapFactory
import android.graphics.Paint as AndroidPaint
import android.graphics.RuntimeShader
import android.net.Uri
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.onSizeChanged
import com.hemon.taskbrain.data.settings.TagColorConfig
import com.hemon.taskbrain.ui.theme.LocalAuroraAccentColor
import com.hemon.taskbrain.ui.theme.LocalAuroraAccentState
import com.hemon.taskbrain.ui.theme.LocalAuroraBreathState
import com.hemon.taskbrain.ui.theme.LocalAuroraPhaseState
import com.hemon.taskbrain.ui.theme.LocalReduceMotion
import com.hemon.taskbrain.ui.theme.sampleAuroraHuePalette
import com.hemon.taskbrain.ui.theme.sampleAuroraIconGradient
import androidx.compose.ui.graphics.lerp
import kotlinx.coroutines.delay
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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * 点击空白区域自动清除焦点并收起软键盘（不拦截子组件点击与滑动）
 */
@Composable
fun Modifier.clearFocusOnTapOutside(): Modifier {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    return this.pointerInput(focusManager, keyboardController) {
        detectTapGestures(onTap = {
            focusManager.clearFocus()
            keyboardController?.hide()
        })
    }
}

/**
 * Apple 设计工程统一动效令牌（Emil Kowalski 强 ease-out / 抽屉曲线 / 时长档位）
 */
object TaskBrainMotion {
    val EaseOut = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)
    val EaseInOut = CubicBezierEasing(0.77f, 0f, 0.175f, 1f)
    val EaseDrawer = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

    const val PRESS_MS = 120
    const val MICRO_MS = 160
    const val TAB_ENTER_MS = 180
    const val TAB_EXIT_MS = 110
    const val ROUTE_ENTER_MS = 220
    const val ROUTE_EXIT_MS = 150

    /** WWDC Fluid Interfaces 精确指数衰减动量投影：由释放速度预测落点 */
    fun projectMomentum(velocityPxPerSec: Float, decelerationRate: Float = 0.992f): Float =
        (velocityPxPerSec / 1000f) * decelerationRate / (1f - decelerationRate)

    /** WWDC Fluid Interfaces 软边界橡皮筋阻尼：越过阈值后渐进减速，拒绝硬撞墙 */
    fun rubberband(overshoot: Float, dimension: Float, constant: Float = 0.55f): Float {
        if (dimension <= 0f) return 0f
        return (overshoot * dimension * constant) / (dimension + constant * kotlin.math.abs(overshoot))
    }
}

/**
 * 读取全局缓存的系统「减弱动效」状态（仅在主题根部查询一次，零 IPC 开销）
 */
@Composable
fun rememberReduceMotion(): Boolean = LocalReduceMotion.current

/**
 * 全局极光临时活跃态信号槽（供首页卡片拖拽等局部高互动手势零重组触发全局极光呼吸提亮）
 */
val LocalAuroraInteractionBoost = staticCompositionLocalOf<MutableState<Boolean>> {
    mutableStateOf(false)
}

/**
 * Apple 级跟手按压反馈修饰符（零 composed 子组合 + graphicsLayer 推迟读取，按压动画全程零重组）
 */
@Composable
fun Modifier.bounceClick(
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier {
    val reduceMotion = LocalReduceMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed && enabled && !reduceMotion) 0.968f else 1f,
        animationSpec = tween(durationMillis = TaskBrainMotion.PRESS_MS, easing = TaskBrainMotion.EaseOut),
        label = "bounceScale"
    )
    val pressAlphaState = animateFloatAsState(
        targetValue = if (isPressed && enabled && reduceMotion) 0.80f else 1f,
        animationSpec = tween(durationMillis = TaskBrainMotion.PRESS_MS, easing = TaskBrainMotion.EaseOut),
        label = "bounceAlpha"
    )
    return this
        .graphicsLayer {
            val s = scaleState.value
            scaleX = s
            scaleY = s
            alpha = pressAlphaState.value
        }
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
}

/**
 * 5 层光学菲涅尔液态水晶玻璃表面（仅在绘制阶段读取极光态，零重组卡顿）
 */
@Composable
fun Modifier.liquidGlassSurface(
    cornerRadius: Dp,
    tokens: TaskBrainTokens,
    elevation: Dp = if (tokens.isDark) 12.dp else 10.dp
): Modifier {
    val auroraState = LocalAuroraAccentState.current
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val bgBrush = remember(tokens.glassBgTop, tokens.glassBgBottom) {
        Brush.verticalGradient(listOf(tokens.glassBgTop, tokens.glassBgBottom))
    }
    val volumeBrush = remember(tokens.glassVolumeTop, tokens.glassVolumeBottom) {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.00f to tokens.glassVolumeTop,
                0.30f to Color.Transparent,
                0.78f to Color.Transparent,
                1.00f to tokens.glassVolumeBottom
            )
        )
    }
    return this
        .shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = tokens.shadowAmbient,
            spotColor = tokens.shadowContact
        )
        .clip(shape)
        .drawWithCache {
            val r = cornerRadius.toPx()
            val cr = CornerRadius(r, r)
            val stroke = Stroke(width = 1.05.dp.toPx())
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            val isDark = tokens.isDark
            val fresnelTopSoft = tokens.glassFresnelTop.copy(alpha = tokens.glassFresnelTop.alpha * 0.7f)
            onDrawBehind {
                val auroraAccent = auroraState.value
                val fresnelBrush = Brush.sweepGradient(
                    colorStops = arrayOf(
                        0.00f to auroraAccent.copy(alpha = if (isDark) 0.36f else 0.30f),
                        0.16f to tokens.glassFresnelBottom,
                        0.26f to auroraAccent.copy(alpha = if (isDark) 0.28f else 0.22f),
                        0.38f to tokens.glassFresnelSide,
                        0.50f to auroraAccent.copy(alpha = if (isDark) 0.22f else 0.18f),
                        0.65f to tokens.glassFresnelTop,
                        0.75f to auroraAccent.copy(alpha = if (isDark) 0.42f else 0.36f),
                        0.85f to fresnelTopSoft,
                        1.00f to auroraAccent.copy(alpha = if (isDark) 0.36f else 0.30f)
                    ),
                    center = center
                )
                drawRoundRect(brush = bgBrush, cornerRadius = cr)
                drawRoundRect(brush = volumeBrush, cornerRadius = cr)
                drawRoundRect(brush = fresnelBrush, cornerRadius = cr, style = stroke)
            }
        }
}

/**
 * 极光感应立体黑曜玻璃（深色） / 3D 冰瓷白键帽（浅色）圆角方瓷砖表面
 * - 仅在 drawBehind 阶段读取 LocalAuroraPhaseState，零重组同步顶部/底部双极光色相
 * - 深色：深邃黑曜玻璃体 + 极光动态折射内光与棱边；geminiNeonBorder = true 时在裁切前绘制外溢多层霓虹光晕
 * - 浅色：3D 饱满瓷白键帽（纯白内倒角 + 珠光冷白底 + 极光微染柔边）
 */
private val GeminiRingColors = listOf(
    Color(0xFF3186FF), // Google Blue
    Color(0xFFEA4335), // Google Red
    Color(0xFFFBBC05), // Google Yellow
    Color(0xFF34A853)  // Google Green
)

private fun geminiRotatingSweepStops(phase: Float, alpha: Float): Array<Pair<Float, Color>> {
    val n = GeminiRingColors.size
    val p = ((phase % 1f) + 1f) % 1f
    return Array(9) { i ->
        val stop = i / 8f
        val sample = ((stop - p) % 1f + 1f) % 1f
        val scaled = sample * n
        val idx = scaled.toInt().coerceIn(0, n - 1)
        val next = (idx + 1) % n
        val frac = scaled - idx
        val c = lerp(GeminiRingColors[idx], GeminiRingColors[next], frac)
        stop to c.copy(alpha = alpha)
    }
}

@Composable
fun Modifier.auroraSquircleTileSurface(
    cornerRadius: Dp,
    tokens: TaskBrainTokens,
    elevation: Dp = if (tokens.isDark) 8.dp else 10.dp,
    accentGlow: Boolean = false,
    geminiNeonBorder: Boolean = false,
    auroraPhaseOffset: Float = 0f
): Modifier {
    val phaseState = LocalAuroraPhaseState.current
    val reduceMotion = LocalReduceMotion.current
    val geminiRingPhaseState = if (geminiNeonBorder && !reduceMotion) {
        val raw = rememberInfiniteTransition(label = "geminiKeycapRing").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "geminiRingPhase"
        )
        // 量化至 ~24fps（100档/周），视觉丝滑且与全局图标极光节拍统一，大幅压低着色器重建开销
        remember(raw) {
            derivedStateOf {
                ((raw.value * 100f).toInt() % 100) / 100f
            }
        }
    } else null
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    return this
        .shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = if (tokens.isDark) Color(0xCC000000) else Color(0x525270B0),
            spotColor = if (tokens.isDark) Color(0xEE000000) else Color(0x423E5AA0)
        )
        .clip(shape)
        .drawWithCache {
            val r = cornerRadius.toPx()
            val cr = CornerRadius(r, r)
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            val darkBaseBrush = Brush.verticalGradient(
                colors = listOf(Color(0xDC0E1322), Color(0xEC070912))
            )
            val darkGeminiGlow = Brush.radialGradient(
                colorStops = arrayOf(
                    0.00f to Color(0xFF3B6EFF).copy(alpha = 0.44f),
                    0.42f to Color(0xFF1D3E9E).copy(alpha = 0.20f),
                    1.00f to Color.Transparent
                ),
                center = Offset(size.width * 0.16f, size.height * 0.16f),
                radius = size.width * 0.88f
            )
            val lightBaseBrush = Brush.linearGradient(
                colorStops = arrayOf(
                    0.00f to Color(0xFFFFFFFF),
                    0.55f to Color(0xFFF6F9FF),
                    1.00f to Color(0xFFE7EEF9)
                ),
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            )
            val inset = 1.dp.toPx()
            val insetSize = androidx.compose.ui.geometry.Size(size.width - inset * 2f, size.height - inset * 2f)
            val insetCr = CornerRadius((r - inset).coerceAtLeast(0f), (r - inset).coerceAtLeast(0f))
            val lightBevelBrush = Brush.linearGradient(
                colorStops = arrayOf(
                    0.00f to Color.White,
                    0.50f to Color.White.copy(alpha = 0.55f),
                    1.00f to Color.Transparent
                ),
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            )
            val darkGeminiStroke = Stroke(width = 1.65.dp.toPx())
            val darkRimStroke = Stroke(width = 1.1.dp.toPx())
            val lightBevelStroke = Stroke(width = 1.4.dp.toPx())
            val lightGeminiStroke = Stroke(width = 1.6.dp.toPx())
            val lightRimStroke = Stroke(width = 0.95.dp.toPx())
            val topLineY = 0.75.dp.toPx()
            val topLineWidth = 0.95.dp.toPx()
            val glowCenter = Offset(size.width * 0.35f, size.height * 0.14f)
            val darkGlowRadius = size.width * 0.98f
            val lightGlowRadius = size.width * 0.95f
            onDrawBehind {
                if (tokens.isDark) {
                    if (geminiNeonBorder) {
                        val ringPhase = geminiRingPhaseState?.value ?: 0f
                        drawRoundRect(color = Color(0xFF020308), cornerRadius = cr)
                        drawRoundRect(brush = darkGeminiGlow, cornerRadius = cr)
                        val ringBrush = Brush.sweepGradient(
                            colorStops = geminiRotatingSweepStops(ringPhase, alpha = 0.96f),
                            center = center
                        )
                        drawRoundRect(brush = ringBrush, cornerRadius = cr, style = darkGeminiStroke)
                    } else {
                        val grad = sampleAuroraIconGradient(phaseState.value + auroraPhaseOffset, isDark = true)
                        val c0 = grad[0]
                        val c2 = grad[2]
                        drawRoundRect(brush = darkBaseBrush, cornerRadius = cr)
                        drawRoundRect(
                            brush = Brush.radialGradient(
                                colorStops = arrayOf(
                                    0.0f to c0.copy(alpha = if (accentGlow) 0.24f else 0.16f),
                                    0.60f to c2.copy(alpha = 0.06f),
                                    1.0f to Color.Transparent
                                ),
                                center = glowCenter,
                                radius = darkGlowRadius
                            ),
                            cornerRadius = cr
                        )
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colorStops = arrayOf(
                                    0.00f to Color.White.copy(alpha = if (accentGlow) 0.46f else 0.36f),
                                    0.36f to c0.copy(alpha = if (accentGlow) 0.54f else 0.38f),
                                    0.74f to c2.copy(alpha = if (accentGlow) 0.34f else 0.22f),
                                    1.00f to Color.White.copy(alpha = 0.09f)
                                ),
                                start = Offset.Zero,
                                end = Offset(size.width, size.height)
                            ),
                            cornerRadius = cr,
                            style = darkRimStroke
                        )
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colorStops = arrayOf(
                                    0.10f to Color.Transparent,
                                    0.36f to Color.White.copy(alpha = 0.38f),
                                    0.66f to c0.copy(alpha = 0.42f),
                                    0.90f to Color.Transparent
                                )
                            ),
                            start = Offset(r * 0.42f, topLineY),
                            end = Offset(size.width - r * 0.42f, topLineY),
                            strokeWidth = topLineWidth
                        )
                    }
                } else {
                    drawRoundRect(brush = lightBaseBrush, cornerRadius = cr)
                    drawRoundRect(
                        brush = lightBevelBrush,
                        topLeft = Offset(inset, inset),
                        size = insetSize,
                        cornerRadius = insetCr,
                        style = lightBevelStroke
                    )
                    if (geminiNeonBorder) {
                        val ringPhase = geminiRingPhaseState?.value ?: 0f
                        val ringBrush = Brush.sweepGradient(
                            colorStops = geminiRotatingSweepStops(ringPhase, alpha = 0.90f),
                            center = center
                        )
                        drawRoundRect(brush = ringBrush, cornerRadius = cr, style = lightGeminiStroke)
                    } else {
                        val grad = sampleAuroraIconGradient(phaseState.value + auroraPhaseOffset, isDark = false)
                        val c0 = grad[0]
                        val c2 = grad[2]
                        drawRoundRect(
                            brush = Brush.radialGradient(
                                colorStops = arrayOf(
                                    0.0f to c0.copy(alpha = if (accentGlow) 0.14f else 0.08f),
                                    0.72f to Color.Transparent
                                ),
                                center = glowCenter,
                                radius = lightGlowRadius
                            ),
                            cornerRadius = cr
                        )
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colorStops = arrayOf(
                                    0.00f to Color.White,
                                    0.46f to c0.copy(alpha = 0.24f),
                                    1.00f to c2.copy(alpha = 0.34f)
                                ),
                                start = Offset.Zero,
                                end = Offset(size.width, size.height)
                            ),
                            cornerRadius = cr,
                            style = lightRimStroke
                        )
                    }
                }
            }
        }
}

/**
 * 极光感应宝石渐变图标叶节点：
 * - 仅在 drawWithContent 阶段读取 LocalAuroraPhaseState，零重组 120Hz 随背景极光流动变色
 * - baseTint == null：实时采样 3 色宝石渐变（顶部/底部错相，同排可叠微错相形成棱镜流光）
 * - baseTint != null：语义图标保留辨识度并融合极光高光折射
 */
@Composable
fun AuroraReactiveIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    baseTint: Color? = null,
    enabled: Boolean = true,
    auroraPhaseOffset: Float = 0f
) {
    val tokens = LocalTaskBrainTokens.current
    val phaseState = LocalAuroraPhaseState.current
    val alphaScale = if (enabled) 1f else 0.38f
    Icon(
        imageVector = imageVector,
        contentDescription = contentDescription,
        tint = Color.White,
        modifier = modifier
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithContent {
                drawContent()
                val liveGrad = sampleAuroraIconGradient(phaseState.value + auroraPhaseOffset, isDark = tokens.isDark)
                val colors = if (baseTint == null) {
                    liveGrad.map { it.copy(alpha = alphaScale) }
                } else {
                    val hi = lerp(baseTint, liveGrad[0], 0.24f)
                    val lo = lerp(baseTint, liveGrad[2], 0.22f)
                    listOf(
                        hi.copy(alpha = alphaScale),
                        baseTint.copy(alpha = alphaScale),
                        lo.copy(alpha = alphaScale)
                    )
                }
                drawRect(
                    brush = Brush.linearGradient(
                        colors = colors,
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height)
                    ),
                    blendMode = BlendMode.SrcAtop
                )
            }
    )
}


/**
 * Android 13+ (API 33+) 单 Pass AGSL 全屏呼吸流体极光着色器（1:1 复刻参考视频 Google Gemini 光瀑）：
 * - 零 Overdraw、零每帧对象分配，单次全屏 drawRect 完成五股斜向有机丝绸极光合成
 * - 纯正宝石单主色光谱（宝蓝→翡翠绿→鎏金琥珀→玫瑰绯紫），邻近副色拉出丝绸立体冷暖层次，绝不互补发灰
 * - 彻底移除中央黑洞：新增两股错相呼吸的中段斜穿丝绸光带，让任务卡片之间与玻璃边缘持续泛起流动呼吸极光
 * - 电影级软压缩色调映射 + 4.4s 深呼吸潮汐波 + 尾端 OLED 零色带微抖动
 */
private const val GEMINI_AURORA_AGSL = """
uniform float2 iResolution;
uniform float iDrift;
uniform float iBreathAngle;
uniform float iEnergy;
uniform float iIsDark;
uniform float3 iColMain;
uniform float3 iColNear;
uniform float3 iColGlow;
uniform float3 iBaseTop;
uniform float3 iBaseBottom;

float2 rot2d(float2 p, float a) {
    float c = cos(a);
    float s = sin(a);
    return float2(p.x * c - p.y * s, p.x * s + p.y * c);
}

float softBlob(float2 uv, float2 center, float2 radii, float angle) {
    float2 d = rot2d(uv - center, angle) / radii;
    return exp(-dot(d, d));
}

half4 main(float2 fragCoord) {
    float2 res = max(iResolution, float2(1.0, 1.0));
    float2 uv = fragCoord / res;

    // 双频有机丝绸云雾域扭曲（还原视频中自然飘荡的极光绸缎褶皱）
    float2 warp = float2(
        sin(uv.y * 3.1 + iDrift * 0.90) * 0.085 + cos(uv.x * 2.4 - iDrift * 0.70) * 0.055,
        cos(uv.x * 2.7 + iDrift * 0.80) * 0.068 + sin(uv.y * 2.9 + iDrift * 0.62) * 0.048
    );
    float2 wuv = uv + warp;

    // 自上而下波前传递的三段错相深呼吸潮汐波（极强生命呼吸感）
    float topBreath = mix(0.84, 1.18, 0.5 + 0.5 * sin(iBreathAngle));
    float midUpperBreath = mix(0.62, 1.32, 0.5 + 0.5 * sin(iBreathAngle - 1.15));
    float midLowerBreath = mix(0.60, 1.30, 0.5 + 0.5 * sin(iBreathAngle - 2.40));
    float botBreath = mix(0.76, 1.20, 0.5 + 0.5 * sin(iBreathAngle - 3.30));

    // 低频有机云纹明暗雕琢（避免平板铺色，随时保留深邃 OLED 负空间层次）
    float silkMask = 0.76 + 0.24 * sin(wuv.x * 3.6 - wuv.y * 2.8 + iDrift * 0.72);
    float spread = mix(1.0, 1.16, iEnergy);

    // 1. 顶部倾泻主光瀑（对齐参考视频顶部大片通透光幕）
    float2 c1 = float2(0.28 + 0.28 * sin(iDrift), 0.07 + 0.05 * cos(iDrift * 1.4));
    float bTopMain = softBlob(wuv, c1, float2(0.82, 0.30) * spread, -0.24 + 0.14 * sin(iDrift));

    // 2. 右上→右中大片斜泻极光瀑（对齐视频 00:02-00:06 右侧垂落至中段的光瀑）
    float2 c2 = float2(0.88 + 0.14 * cos(iDrift + 0.70), 0.28 + 0.12 * sin(iDrift * 0.90 - 0.40));
    float bRightCascade = softBlob(wuv, c2, float2(0.64, 0.42) * spread, 0.36 - 0.12 * cos(iDrift));

    // 3. 中上斜穿任务卡间隙呼吸光带（贯穿第 1~3 张任务卡缝隙左右起伏）
    float2 c3 = float2(0.32 + 0.38 * cos(iDrift * 0.78 + 0.35), 0.46 + 0.09 * sin(iDrift * 0.85 + 0.60));
    float bMidUpper = softBlob(wuv, c3, float2(0.76, 0.19) * spread, -0.28 + 0.10 * sin(iDrift * 0.7));

    // 4. 中下斜穿任务卡间隙呼吸光带（贯穿第 3~5 张任务卡缝隙错相呼吸）
    float2 c4 = float2(0.68 - 0.38 * sin(iDrift * 0.72 + 0.40), 0.69 + 0.09 * cos(iDrift * 0.82 - 0.50));
    float bMidLower = softBlob(wuv, c4, float2(0.78, 0.20) * spread, 0.24 - 0.10 * cos(iDrift * 0.7));

    // 5. 底部托起云雾（呼应参考视频底栏背后升腾的柔光）
    float2 c5 = float2(0.52 + 0.32 * sin(iDrift + 1.55), 0.95 + 0.03 * cos(iDrift * 1.6));
    float bBottom = softBlob(wuv, c5, float2(0.86, 0.24) * spread, -0.14);

    float3 baseCol = mix(iBaseTop, iBaseBottom, uv.y);
    float3 col;

    if (iIsDark > 0.5) {
        float topGain = mix(0.92, 1.32, iEnergy) * topBreath;
        float midUpperGain = mix(0.62, 0.96, iEnergy) * midUpperBreath;
        float midLowerGain = mix(0.58, 0.92, iEnergy) * midLowerBreath;
        float botGain = mix(0.66, 1.02, iEnergy) * botBreath;

        float3 auroraRaw =
            iColMain * (bTopMain * 0.88 * topGain + bMidUpper * 0.76 * midUpperGain + bBottom * 0.54 * botGain) +
            iColNear * (bRightCascade * 0.86 * topGain + bMidLower * 0.74 * midLowerGain + bBottom * 0.46 * botGain);

        // 顶部与中段光芯微晶亮气（复刻参考视频高光处清透的宝石光泽）
        float glowPeak = clamp(bTopMain * 0.55 + bRightCascade * 0.45 + (bMidUpper + bMidLower) * 0.28, 0.0, 1.0);
        auroraRaw += iColGlow * (glowPeak * glowPeak * 0.34 * topBreath);
        auroraRaw *= silkMask;

        // 电影级软压缩：暗部细腻、卡片缝隙通透、高光浓醇发光绝不死白过曝
        float3 mapped = (float3(1.0) - exp(-auroraRaw * 0.88)) * mix(0.78, 0.90, iEnergy);
        col = baseCol + mapped;
    } else {
        // 浅色模式温润通透彩雾：卡片缝隙同样呈现清爽极光呼吸，绝不发灰脏底
        float topW = clamp((bTopMain * 0.68 + bRightCascade * 0.60) * mix(0.26, 0.42, iEnergy) * topBreath, 0.0, 0.44);
        float midW = clamp((bMidUpper * midUpperBreath + bMidLower * midLowerBreath) * mix(0.16, 0.28, iEnergy) * silkMask, 0.0, 0.30);
        float botW = clamp(bBottom * mix(0.20, 0.32, iEnergy) * botBreath, 0.0, 0.30);
        float3 topTint = mix(iColMain, iColNear, clamp(bRightCascade / (bTopMain + bRightCascade + 0.001), 0.0, 1.0));
        float3 midTint = mix(iColGlow, iColNear, 0.45);
        col = mix(baseCol, topTint, topW);
        col = mix(col, midTint, midW);
        col = mix(col, iColMain, botW);
    }

    // OLED 零色带三角微抖动（彻底消除 8-bit 暗部阶梯条纹）
    float dither = fract(sin(dot(fragCoord, float2(12.9898, 78.233))) * 43758.5453) - 0.5;
    col = clamp(col + dither * (1.35 / 255.0), 0.0, 1.0);
    return half4(half3(col), 1.0);
}
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class AgslAuroraRenderer {
    val shader: RuntimeShader = RuntimeShader(GEMINI_AURORA_AGSL)
    val paint: AndroidPaint = AndroidPaint().apply {
        isAntiAlias = false
        shader = this@AgslAuroraRenderer.shader
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun tryCreateAgslAuroraRenderer(): AgslAuroraRenderer? = runCatching {
    AgslAuroraRenderer()
}.getOrNull()

/**
 * 全局唯一单实例背景极光舞台（建议仅挂载于 MainActivity 最外层，切页永不跳色、零双倍过绘）
 * - Android 13+ (MagicOS 主力机)：AGSL RuntimeShader 单 Pass 全屏渲染，60fps 零过绘零 OLED 色带
 * - Android 8–12：同色系 30fps 低开销回退渲染（同步含中段穿透任务卡缝隙光带）
 * - 帧时钟连续积分：待机（10.5s/周 对齐参考视频节奏 + 4.4s 深呼吸）↔ 活跃（6.2s/周 提亮呼吸）切换丝滑无跳相
 * - 按钮图标与任务卡微光边框通过 LocalAuroraPhaseState / LocalAuroraBreathState 以 24fps 同步呼吸
 */
@Composable
fun TaskBrainCanvas(
    modifier: Modifier = Modifier,
    auroraHighEnergy: Boolean = false,
    content: @Composable () -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    val reduceMotion = rememberReduceMotion()
    val dragBoostState = remember { mutableStateOf(false) }
    val effectiveHighEnergy = auroraHighEnergy || dragBoostState.value

    // 呼吸能量平滑过渡（不以 by 读取，推迟到时钟协程与绘制层，实现 0 重组）
    val energyState = animateFloatAsState(
        targetValue = if (effectiveHighEnergy && !reduceMotion) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (effectiveHighEnergy) 560 else 880,
            easing = TaskBrainMotion.EaseOut
        ),
        label = "auroraEnergyBreath"
    )

    val bgHueState = remember { mutableFloatStateOf(0f) }
    val bgDriftState = remember { mutableFloatStateOf(0f) }
    val bgBreathAngleState = remember { mutableFloatStateOf(0f) }
    val iconPhaseState = remember { mutableFloatStateOf(0f) }
    val cardBreathState = remember { mutableFloatStateOf(0.5f) }
    val auroraAccentState = remember(tokens.isDark) {
        derivedStateOf {
            sampleAuroraHuePalette(iconPhaseState.floatValue, isDark = tokens.isDark).third
        }
    }

    val agslRenderer = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            tryCreateAgslAuroraRenderer()
        } else null
    }

    // 单一帧时钟连续积分：统一推进背景（60fps AGSL / 30fps 回退）与图标/卡片呼吸（24fps 丝滑同步）
    LaunchedEffect(reduceMotion, agslRenderer != null) {
        if (reduceMotion) {
            bgHueState.floatValue = 0f
            bgDriftState.floatValue = 0f
            bgBreathAngleState.floatValue = 0f
            iconPhaseState.floatValue = 0f
            cardBreathState.floatValue = 0.5f
            return@LaunchedEffect
        }
        val bgIntervalNanos = if (agslRenderer != null) 16_000_000L else 33_000_000L
        val iconIntervalNanos = 41_000_000L // ~24fps，丝滑变色与卡片边框呼吸无跳格感
        var lastFrameNanos = 0L
        var lastBgEmitNanos = 0L
        var lastIconEmitNanos = 0L
        var hueAcc = bgHueState.floatValue
        var driftAcc = bgDriftState.floatValue
        var breathAcc = bgBreathAngleState.floatValue
        val twoPi = (2.0 * Math.PI).toFloat()

        while (true) {
            withFrameNanos { frameNanos ->
                if (lastFrameNanos == 0L) {
                    lastFrameNanos = frameNanos
                    lastBgEmitNanos = frameNanos
                    lastIconEmitNanos = frameNanos
                } else {
                    val dtSec = ((frameNanos - lastFrameNanos).coerceIn(0L, 64_000_000L)) / 1_000_000_000f
                    lastFrameNanos = frameNanos
                    val energy = energyState.value
                    // 对齐参考视频节奏：待机 10.5s/周优雅流转 + 4.4s 呼吸起伏；活跃态平滑提速至 6.2s/周 + 2.5s 深呼吸
                    val hueSpeed = (1f / 10.5f) + energy * (1f / 6.2f - 1f / 10.5f)
                    val driftSpeed = (twoPi / 11.5f) + energy * (twoPi / 6.5f - twoPi / 11.5f)
                    val breathSpeed = (twoPi / 4.4f) + energy * (twoPi / 2.5f - twoPi / 4.4f)
                    hueAcc = (hueAcc + dtSec * hueSpeed) % 1f
                    driftAcc = (driftAcc + dtSec * driftSpeed) % twoPi
                    breathAcc = (breathAcc + dtSec * breathSpeed) % twoPi

                    if (frameNanos - lastBgEmitNanos >= bgIntervalNanos) {
                        lastBgEmitNanos = frameNanos
                        bgHueState.floatValue = hueAcc
                        bgDriftState.floatValue = driftAcc
                        bgBreathAngleState.floatValue = breathAcc
                    }
                    if (frameNanos - lastIconEmitNanos >= iconIntervalNanos) {
                        lastIconEmitNanos = frameNanos
                        iconPhaseState.floatValue = hueAcc
                        cardBreathState.floatValue = 0.5f + 0.5f * sin(breathAcc)
                    }
                }
            }
        }
    }

    val baseTopColor = if (tokens.isDark) Color(0xFF000000) else tokens.bgCanvas
    val baseBottomColor = if (tokens.isDark) Color(0xFF020306) else tokens.bgCanvasBottom

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseTopColor)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val huePhase = bgHueState.floatValue
            val driftPhase = bgDriftState.floatValue
            val breathAngle = bgBreathAngleState.floatValue
            val energy = energyState.value

            // 同帧采用纯正单宝石主色 + 极近邻冷暖副色（+0.075 相移），绝不拿互补色中和发灰
            val (cPrimary, cSub, cGlow) = sampleAuroraHuePalette(huePhase, isDark = tokens.isDark)
            val (cNearPrimary, cNearSub, _) = sampleAuroraHuePalette((huePhase + 0.075f) % 1f, isDark = tokens.isDark)
            val colMain = cPrimary
            val colNear = lerp(cSub, cNearPrimary, 0.52f)
            val colGlow = lerp(cGlow, cNearSub, 0.18f)

            if (agslRenderer != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val shader = agslRenderer.shader
                shader.setFloatUniform("iResolution", size.width, size.height)
                shader.setFloatUniform("iDrift", driftPhase)
                shader.setFloatUniform("iBreathAngle", breathAngle)
                shader.setFloatUniform("iEnergy", energy)
                shader.setFloatUniform("iIsDark", if (tokens.isDark) 1f else 0f)
                shader.setFloatUniform("iColMain", colMain.red, colMain.green, colMain.blue)
                shader.setFloatUniform("iColNear", colNear.red, colNear.green, colNear.blue)
                shader.setFloatUniform("iColGlow", colGlow.red, colGlow.green, colGlow.blue)
                shader.setFloatUniform("iBaseTop", baseTopColor.red, baseTopColor.green, baseTopColor.blue)
                shader.setFloatUniform("iBaseBottom", baseBottomColor.red, baseBottomColor.green, baseBottomColor.blue)
                drawContext.canvas.nativeCanvas.drawRect(0f, 0f, size.width, size.height, agslRenderer.paint)
            } else {
                // Android 8–12 低开销回退路径（含顶部倾泻 + 中段卡片间隙呼吸带 + 底部柔光）
                val w = size.width
                val h = size.height
                val topBreath = 0.85f + 0.30f * (0.5f + 0.5f * sin(breathAngle))
                val midBreath = 0.72f + 0.44f * (0.5f + 0.5f * sin(breathAngle - 1.3f))
                val topAlpha = (if (tokens.isDark) (0.52f + energy * 0.22f) else (0.24f + energy * 0.14f)) * topBreath
                val midAlpha = (if (tokens.isDark) (0.36f + energy * 0.18f) else (0.16f + energy * 0.10f)) * midBreath
                val botAlpha = (if (tokens.isDark) (0.40f + energy * 0.18f) else (0.18f + energy * 0.10f))
                val d1x = sin(driftPhase) * w * 0.24f
                val d1y = cos(driftPhase * 1.4f) * h * 0.05f
                val d2x = cos(driftPhase * 0.8f + 0.5f) * w * 0.30f
                val d2y = sin(driftPhase * 0.85f) * h * 0.08f

                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.00f to colMain.copy(alpha = topAlpha.coerceIn(0f, 0.85f)),
                            0.48f to colMain.copy(alpha = (topAlpha * 0.38f).coerceIn(0f, 0.5f)),
                            1.00f to Color.Transparent
                        ),
                        center = Offset(w * 0.30f + d1x, h * 0.09f + d1y),
                        radius = w * 0.98f
                    ),
                    radius = w * 0.98f,
                    center = Offset(w * 0.30f + d1x, h * 0.09f + d1y)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.00f to colNear.copy(alpha = (topAlpha * 0.92f).coerceIn(0f, 0.80f)),
                            0.50f to colNear.copy(alpha = (topAlpha * 0.34f).coerceIn(0f, 0.45f)),
                            1.00f to Color.Transparent
                        ),
                        center = Offset(w * 0.86f - d1x * 0.5f, h * 0.30f + d2y),
                        radius = w * 0.90f
                    ),
                    radius = w * 0.90f,
                    center = Offset(w * 0.86f - d1x * 0.5f, h * 0.30f + d2y)
                )
                // 中段任务卡间隙穿插光团
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.00f to colMain.copy(alpha = midAlpha.coerceIn(0f, 0.65f)),
                            0.52f to colNear.copy(alpha = (midAlpha * 0.35f).coerceIn(0f, 0.35f)),
                            1.00f to Color.Transparent
                        ),
                        center = Offset(w * 0.44f + d2x, h * 0.56f - d2y * 0.6f),
                        radius = w * 0.88f
                    ),
                    radius = w * 0.88f,
                    center = Offset(w * 0.44f + d2x, h * 0.56f - d2y * 0.6f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.00f to colNear.copy(alpha = botAlpha.coerceIn(0f, 0.68f)),
                            0.52f to colMain.copy(alpha = (botAlpha * 0.30f).coerceIn(0f, 0.35f)),
                            1.00f to Color.Transparent
                        ),
                        center = Offset(w * 0.56f - d1x * 0.8f, h * 0.94f - d1y * 0.5f),
                        radius = w * 0.92f
                    ),
                    radius = w * 0.92f,
                    center = Offset(w * 0.56f - d1x * 0.8f, h * 0.94f - d1y * 0.5f)
                )
            }
        }

        CompositionLocalProvider(
            LocalContentColor provides tokens.textPrimary,
            LocalAuroraAccentColor provides tokens.accentBlue,
            LocalAuroraAccentState provides auroraAccentState,
            LocalAuroraPhaseState provides iconPhaseState,
            LocalAuroraBreathState provides cardBreathState,
            LocalAuroraInteractionBoost provides dragBoostState
        ) {
            content()
        }
    }
}

/**
 * 严格还原官方 Google Gemini 2025/2026 圆润四角星标：
 * - 四端柔和圆角尖端，非尖锐针刺
 * - 右半与中心主铺 Google Blue (#3186FF)，上尖红 (#EA4335)、左尖金黄 (#FBBC05)、下尖翠绿 (#34A853) 径向自然融合
 */
@Composable
fun GeminiFourPointStarIcon(
    modifier: Modifier = Modifier,
    size: Dp = 20.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = minOf(w, h) * 0.48f
        val tip = r * 0.085f
        val ctrl = r * 0.36f

        // 官方圆润尖端四角星路径
        val starPath = Path().apply {
            moveTo(cx - tip, cy - r + tip * 1.15f)
            quadraticTo(cx, cy - r - tip * 0.25f, cx + tip, cy - r + tip * 1.15f)
            cubicTo(cx + ctrl * 0.55f, cy - ctrl, cx + ctrl, cy - ctrl * 0.55f, cx + r - tip * 1.15f, cy - tip)
            quadraticTo(cx + r + tip * 0.25f, cy, cx + r - tip * 1.15f, cy + tip)
            cubicTo(cx + ctrl, cy + ctrl * 0.55f, cx + ctrl * 0.55f, cy + ctrl, cx + tip, cy + r - tip * 1.15f)
            quadraticTo(cx, cy + r + tip * 0.25f, cx - tip, cy + r - tip * 1.15f)
            cubicTo(cx - ctrl * 0.55f, cy + ctrl, cx - ctrl, cy + ctrl * 0.55f, cx - r + tip * 1.15f, cy + tip)
            quadraticTo(cx - r - tip * 0.25f, cy, cx - r + tip * 1.15f, cy - tip)
            cubicTo(cx - ctrl, cy - ctrl * 0.55f, cx - ctrl * 0.55f, cy - ctrl, cx - tip, cy - r + tip * 1.15f)
            close()
        }

        // 1. Google Blue 主基底（覆盖中心与右侧 ~45%）
        drawPath(path = starPath, color = Color(0xFF3186FF))
        // 2. 下尖 Google Green 径向柔融
        drawPath(
            path = starPath,
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.00f to Color(0xFF1EA362),
                    0.48f to Color(0xFF34A853).copy(alpha = 0.90f),
                    0.82f to Color.Transparent
                ),
                center = Offset(cx - r * 0.14f, cy + r * 0.90f),
                radius = r * 1.12f
            )
        )
        // 3. 上尖 Google Red 径向柔融
        drawPath(
            path = starPath,
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.00f to Color(0xFFEA4335),
                    0.46f to Color(0xFFEA4335).copy(alpha = 0.88f),
                    0.80f to Color.Transparent
                ),
                center = Offset(cx - r * 0.12f, cy - r * 0.92f),
                radius = r * 1.08f
            )
        )
        // 4. 左尖 Google Yellow 径向柔融（自然衔接上红与下绿）
        drawPath(
            path = starPath,
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.00f to Color(0xFFFBBC05),
                    0.45f to Color(0xFFFABB05).copy(alpha = 0.94f),
                    0.80f to Color.Transparent
                ),
                center = Offset(cx - r * 0.95f, cy),
                radius = r * 1.05f
            )
        )
    }
}

/**
 * 低矮透光薄膜键盘式键帽（Apple Magic Keyboard / 剪刀脚风格）+ 右下方 3D 透视
 * - 右缘与底缘绘制 ~2.5dp 纤薄斜切透光玻璃厚度，左缘与上缘 1px 细镜面高光
 * - 亮度收敛：常态烟熏透光边沿 ~18-22% alpha；专注态柔光 ~28-35% alpha
 * - 强制等宽数字（tnum），严禁任何说明书式文字标签
 * - 三态物理反馈：
 *   1) 常态：抬起 + ○ ○ + 暗微闪电
 *   2) 单击蓄力（1.4s 自动复位）：向右下轻压 dx=+1.5dp, dy=+1.5dp + 轻震 + ● ○
 *   3) 双击命中紧急专注：锁定压入 + 强震 + ● ● + 青翠透光微晕 + 微闪电点亮
 * - 独立消费点击事件：单击绝不触发卡片展开/收起
 */
@Composable
fun TranslucentKeycapScore(
    weight: Int,
    status: String = TaskStatus.TODO,
    isTempFocus: Boolean,
    onDoubleTap: (() -> Unit)?,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val tokens = LocalTaskBrainTokens.current
    val auroraAccent = LocalAuroraAccentColor.current
    val view = LocalView.current

    var isArmed by remember { mutableStateOf(false) }
    LaunchedEffect(isArmed) {
        if (isArmed) {
            delay(1_400L)
            isArmed = false
        }
    }

    val targetOffsetDp = when {
        isTempFocus -> 2.1.dp
        isArmed -> 1.5.dp
        else -> 0.dp
    }
    val pressOffset by animateDpAsState(
        targetValue = targetOffsetDp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 620f),
        label = "keycapPress"
    )

    val focusTint = Color(0xFF2DD4BF) // 青翠透光微晕
    val activeEdgeTint = when {
        status == TaskStatus.DONE -> tokens.semanticGreen
        isTempFocus -> focusTint
        else -> auroraAccent
    }
    val edgeAlpha = when {
        isTempFocus -> 0.34f
        isArmed -> 0.28f
        else -> 0.20f
    }

    val keyW = if (compact) 56.dp else 64.dp
    val keyH = if (compact) 38.dp else 54.dp
    val depthDp = if (compact) 2.2.dp else 2.6.dp
    val cornerDp = if (compact) 10.dp else 13.dp

    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .size(width = keyW + depthDp, height = keyH + depthDp)
            .clickable(
                enabled = onDoubleTap != null && status == TaskStatus.TODO,
                interactionSource = interaction,
                indication = null
            ) {
                if (isArmed) {
                    isArmed = false
                    val fb = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        HapticFeedbackConstants.CONFIRM
                    } else {
                        HapticFeedbackConstants.LONG_PRESS
                    }
                    view.performHapticFeedback(fb)
                    onDoubleTap?.invoke()
                } else {
                    isArmed = true
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val d = depthDp.toPx()
            val p = pressOffset.toPx().coerceAtMost(d * 0.92f)
            val r = cornerDp.toPx()
            val faceW = size.width - d
            val faceH = size.height - d

            // 1. 右下方 3D 透视玻璃侧壁厚度（纤薄斜切）
            val baseOffset = Offset(d, d)
            drawRoundRect(
                color = activeEdgeTint.copy(alpha = if (tokens.isDark) edgeAlpha * 0.85f else edgeAlpha * 0.65f),
                topLeft = baseOffset,
                size = androidx.compose.ui.geometry.Size(faceW, faceH),
                cornerRadius = CornerRadius(r, r)
            )
            // 侧壁底影微收敛
            drawRoundRect(
                color = Color.Black.copy(alpha = if (tokens.isDark) 0.42f else 0.14f),
                topLeft = baseOffset,
                size = androidx.compose.ui.geometry.Size(faceW, faceH),
                cornerRadius = CornerRadius(r, r)
            )

            // 2. 键帽顶面（随下压行程朝右下方位移）
            val faceTopLeft = Offset(p, p)
            val faceBg = if (tokens.isDark) {
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF1D212B).copy(alpha = if (isTempFocus) 0.92f else 0.82f),
                        Color(0xFF10131A).copy(alpha = 0.92f)
                    ),
                    start = faceTopLeft,
                    end = Offset(faceTopLeft.x + faceW, faceTopLeft.y + faceH)
                )
            } else {
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.96f),
                        Color(0xFFEEF2F8).copy(alpha = 0.92f)
                    ),
                    start = faceTopLeft,
                    end = Offset(faceTopLeft.x + faceW, faceTopLeft.y + faceH)
                )
            }
            drawRoundRect(
                brush = faceBg,
                topLeft = faceTopLeft,
                size = androidx.compose.ui.geometry.Size(faceW, faceH),
                cornerRadius = CornerRadius(r, r)
            )

            // 3. 内壁极淡 tint 映照当前极光 / 专注青翠微晕
            drawRoundRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        activeEdgeTint.copy(alpha = if (isTempFocus) 0.22f else 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(faceTopLeft.x + faceW * 0.78f, faceTopLeft.y + faceH * 0.82f),
                    radius = faceW * 0.9f
                ),
                topLeft = faceTopLeft,
                size = androidx.compose.ui.geometry.Size(faceW, faceH),
                cornerRadius = CornerRadius(r, r)
            )

            // 4. 左缘与上缘干脆 1px 细镜面高光，右缘与底缘柔和透光边框
            val borderBrush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (tokens.isDark) 0.30f else 0.90f),
                    activeEdgeTint.copy(alpha = edgeAlpha)
                ),
                start = faceTopLeft,
                end = Offset(faceTopLeft.x + faceW, faceTopLeft.y + faceH)
            )
            drawRoundRect(
                brush = borderBrush,
                topLeft = faceTopLeft,
                size = androidx.compose.ui.geometry.Size(faceW, faceH),
                cornerRadius = CornerRadius(r, r),
                style = Stroke(width = 0.9.dp.toPx())
            )
        }

        // 键帽面内容：右上角微闪电 + 居中强制等宽数字 + 底部极简两颗微点
        Box(
            modifier = Modifier
                .size(width = keyW, height = keyH)
                .offset(x = pressOffset, y = pressOffset)
                .padding(horizontal = 6.dp, vertical = if (compact) 4.dp else 6.dp)
        ) {
            if (status == TaskStatus.TODO) {
                Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = null,
                    tint = if (isTempFocus) focusTint else tokens.textMuted.copy(alpha = 0.38f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(if (compact) 10.dp else 11.dp)
                )
            }

            Text(
                text = "$weight",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = if (compact) 15.sp else 20.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    fontFeatureSettings = "tnum"
                ),
                color = when {
                    status == TaskStatus.DONE -> tokens.semanticGreen
                    isTempFocus -> focusTint
                    else -> tokens.textPrimary
                },
                maxLines = 1,
                modifier = Modifier.align(Alignment.Center)
            )

            if (status == TaskStatus.TODO) {
                Row(
                    modifier = Modifier.align(Alignment.BottomCenter),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val dot1Filled = isArmed || isTempFocus
                    val dot2Filled = isTempFocus
                    val dotColor = if (isTempFocus) focusTint else auroraAccent.copy(alpha = 0.85f)
                    val emptyColor = tokens.textMuted.copy(alpha = 0.36f)
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(if (dot1Filled) dotColor else Color.Transparent)
                            .border(0.8.dp, if (dot1Filled) dotColor else emptyColor, CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(if (dot2Filled) dotColor else Color.Transparent)
                            .border(0.8.dp, if (dot2Filled) dotColor else emptyColor, CircleShape)
                    )
                }
            }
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
    val auroraState = LocalAuroraAccentState.current
    val shape = RoundedCornerShape(cornerRadius)
    val topRimBrush = remember(borderColor, tokens.topSpecularHighlight) {
        Brush.horizontalGradient(
            colorStops = arrayOf(
                0.06f to Color.Transparent,
                0.32f to (borderColor ?: tokens.topSpecularHighlight),
                0.68f to (borderColor ?: tokens.topSpecularHighlight),
                0.94f to Color.Transparent
            )
        )
    }
    Box(
        modifier = modifier
            .shadow(
                elevation = if (tokens.isDark) 8.dp else 11.dp,
                shape = shape,
                ambientColor = tokens.shadowAmbient,
                spotColor = tokens.shadowContact
            )
            .clip(shape)
            .drawWithCache {
                val r = cornerRadius.toPx()
                val cr = CornerRadius(r, r)
                val strokeWidth = 0.85.dp.toPx()
                val stroke = Stroke(width = strokeWidth)
                val fillBrush = if (containerColor != null) {
                    SolidColor(containerColor)
                } else {
                    Brush.linearGradient(
                        colors = listOf(tokens.surfaceCardStart, tokens.surfaceCardEnd),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height)
                    )
                }
                val topLineStart = Offset(r * 0.7f, 0.5.dp.toPx())
                val topLineEnd = Offset(size.width - r * 0.7f, 0.5.dp.toPx())
                onDrawBehind {
                    val auroraAccent = auroraState.value
                    val outerRimBrush = Brush.linearGradient(
                        colors = listOf(
                            (borderColor ?: auroraAccent).copy(alpha = if (tokens.isDark) 0.34f else 0.26f),
                            tokens.rimBorder
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height)
                    )
                    drawRoundRect(brush = fillBrush, cornerRadius = cr)
                    drawRoundRect(brush = outerRimBrush, cornerRadius = cr, style = stroke)
                    drawLine(
                        brush = topRimBrush,
                        start = topLineStart,
                        end = topLineEnd,
                        strokeWidth = strokeWidth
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

/** 顶部 3D 冰瓷白 / 深海玻璃圆角方瓷砖按钮（饱满蓝紫渐变图标） */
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
            .auroraSquircleTileSurface(cornerRadius = 11.dp, tokens = tokens, elevation = if (tokens.isDark) 8.dp else 10.dp),
        contentAlignment = Alignment.Center
    ) {
        AuroraReactiveIcon(
            imageVector = icon,
            contentDescription = contentDescription,
            baseTint = tint,
            modifier = Modifier.size(24.dp)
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
                    .graphicsLayer { translationX = indicatorOffset.toPx() }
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
    enableRightSwipe: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    tagColorConfigs: Map<String, TagColorConfig> = emptyMap(),
    modifier: Modifier = Modifier
) {
    val tokens = LocalTaskBrainTokens.current
    val auroraState = LocalAuroraAccentState.current
    val breathState = LocalAuroraBreathState.current
    val reduceMotion = rememberReduceMotion()
    val view = LocalView.current
    val task = item.task
    val smartLabel = remember(timezone) { TimeUtils.computeSmartSnooze(timezone).first }

    // 根治 120Hz 全卡重组：仅在此刻专注态启用，并推迟到 drawBehind 阶段读取量化状态，常态 0 开销
    val focusPulseState: State<Float>? = if (isTempFocusMode && !reduceMotion) {
        val rawPulse = rememberInfiniteTransition(label = "spotlightFocusPulse").animateFloat(
            initialValue = 0.22f,
            targetValue = 0.42f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "spotlightEdgeBreath"
        )
        remember(rawPulse) {
            derivedStateOf {
                val stepped = ((rawPulse.value - 0.22f) / 0.20f * 24f).toInt().coerceIn(0, 24)
                0.22f + (stepped / 24f) * 0.20f
            }
        }
    } else null

    val focusAlpha by animateFloatAsState(
        targetValue = if (isDimmed) 0.58f else 1f,
        animationSpec = tween(durationMillis = 150),
        label = "metalFocusAlpha"
    )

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
    var rawDragX by remember(task.id) { mutableFloatStateOf(0f) }
    val latestOnDone by rememberUpdatedState(onDone)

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
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    translationX = swipeOffsetX.value
                    rotationZ = (swipeOffsetX.value / 130f).coerceIn(0f, 3.2f)
                    alpha = focusAlpha
                }
                .then(
                    if (enableRightSwipe) {
                        Modifier.pointerInput(task.id, isSwipingDone) {
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    rawDragX = 0f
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
                                    } else {
                                        scope.launch {
                                            swipeOffsetX.animateTo(0f, spring(dampingRatio = 0.75f, stiffness = 500f))
                                        }
                                    }
                                    rawDragX = 0f
                                },
                                onDragCancel = {
                                    rawDragX = 0f
                                    scope.launch {
                                        swipeOffsetX.animateTo(0f, spring(dampingRatio = 0.75f, stiffness = 500f))
                                    }
                                },
                                onHorizontalDrag = { _, dragAmount ->
                                    if (!isSwipingDone) {
                                        rawDragX = (rawDragX + dragAmount).coerceAtLeast(0f)
                                        if (rawDragX > 20f) {
                                            val next = ((rawDragX - 20f) * 0.9f).coerceIn(0f, swipeThresholdPx * 1.45f)
                                            scope.launch { swipeOffsetX.snapTo(next) }
                                            if (next >= swipeThresholdPx && !triggeredThresholdHaptic) {
                                                triggeredThresholdHaptic = true
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            }
                                        } else if (swipeOffsetX.value != 0f) {
                                            scope.launch { swipeOffsetX.snapTo(0f) }
                                        }
                                    }
                                }
                            )
                        }
                    } else Modifier
                )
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
                    elevation = if (isFocused || isTempFocusMode) 14.dp else 9.dp,
                    shape = RoundedCornerShape(20.dp),
                    ambientColor = (if (isTempFocusMode) Color(0xFF2DD4BF) else tokens.accentBlue).copy(alpha = if (tokens.isDark) 0.36f else 0.26f),
                    spotColor = tokens.shadowContact
                )
                .clip(RoundedCornerShape(20.dp))
                .drawWithCache {
                    val r = 20.dp.toPx()
                    val cr = CornerRadius(r, r)
                    val bg = if (tokens.isDark) {
                        Brush.linearGradient(
                            colors = listOf(Color(0x8C151924), Color(0xA80B0E16)),
                            start = Offset(0f, 0f),
                            end = Offset(size.width * 0.85f, size.height)
                        )
                    } else {
                        Brush.linearGradient(
                            colors = listOf(Color(0xE82D3548), Color(0xEE232A3A)),
                            start = Offset(0f, 0f),
                            end = Offset(size.width * 0.85f, size.height)
                        )
                    }
                    val topArc = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = if (isFocused || isTempFocusMode) 0.32f else 0.20f),
                            Color.Transparent
                        )
                    )
                    val borderStroke = Stroke(width = (if (isTempFocusMode || isFocused) 1.15.dp else 0.95.dp).toPx())
                    val topLineStart = Offset(20.dp.toPx(), 0.75.dp.toPx())
                    val topLineEnd = Offset(size.width - 20.dp.toPx(), 0.75.dp.toPx())
                    val topLineWidth = 0.9.dp.toPx()
                    val tintCenter = Offset(size.width * 0.18f, 0f)
                    val tintRadius = size.width * 0.85f
                    onDrawBehind {
                        val auroraAccent = auroraState.value
                        val breath = breathState.value
                        val pulse = focusPulseState?.value ?: (0.24f + breath * 0.18f)
                        val auroraTint = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to (if (isTempFocusMode) Color(0xFF2DD4BF) else auroraAccent).copy(
                                    alpha = if (isTempFocusMode) pulse * 0.38f else (0.10f + breath * 0.12f)
                                ),
                                0.65f to Color.Transparent
                            ),
                            center = tintCenter,
                            radius = tintRadius
                        )
                        val borderBrush = Brush.linearGradient(
                            listOf(
                                if (isTempFocusMode) Color(0xFF2DD4BF).copy(alpha = (pulse + 0.28f).coerceAtMost(0.85f))
                                else auroraAccent.copy(alpha = if (tokens.isDark) (0.36f + breath * 0.28f) else (0.44f + breath * 0.20f)),
                                if (isTempFocusMode) auroraAccent.copy(alpha = (pulse + 0.16f).coerceAtMost(0.75f))
                                else if (tokens.isDark) Color.White.copy(alpha = 0.16f + breath * 0.10f)
                                else Color.White.copy(alpha = 0.85f),
                                auroraAccent.copy(alpha = if (tokens.isDark) (0.18f + breath * 0.20f) else 0.30f)
                            )
                        )
                        drawRoundRect(brush = bg, cornerRadius = cr)
                        drawRoundRect(brush = auroraTint, cornerRadius = cr)
                        drawRoundRect(
                            brush = borderBrush,
                            cornerRadius = cr,
                            style = borderStroke
                        )
                        drawLine(
                            brush = topArc,
                            start = topLineStart,
                            end = topLineEnd,
                            strokeWidth = topLineWidth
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
                TranslucentKeycapScore(
                    weight = task.weight,
                    status = task.status,
                    isTempFocus = isTempFocusMode,
                    compact = true,
                    onDoubleTap = {
                        if (isTempFocusMode) onClearTempFocus() else onActivateTempFocus()
                    }
                )
            }
            }

            // 聚焦态卡内无缝延展：丝滑弹簧物理曲线（消除僵硬卡顿）
            AnimatedVisibility(
                visible = isFocused,
                enter = expandVertically(spring(dampingRatio = 0.86f, stiffness = 460f)) + fadeIn(tween(150)),
                exit = shrinkVertically(spring(dampingRatio = 0.90f, stiffness = 520f)) + fadeOut(tween(110))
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
    val rowInteraction = remember { MutableInteractionSource() }
    val rowPressed by rowInteraction.collectIsPressedAsState()
    val rowAlpha by animateFloatAsState(
        targetValue = if (rowPressed) 0.72f else 1f,
        animationSpec = tween(durationMillis = TaskBrainMotion.PRESS_MS, easing = TaskBrainMotion.EaseOut),
        label = "subStepPressAlpha"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = rowAlpha }
            .clip(RoundedCornerShape(8.dp))
            .clickable(
                interactionSource = rowInteraction,
                indication = null,
                onClick = onToggle
            )
            .padding(vertical = 5.dp),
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
    isTempFocus: Boolean = false,
    onKeycapDoubleTap: (() -> Unit)? = null,
    enableRightSwipe: Boolean = true,
    tagColorConfigs: Map<String, TagColorConfig> = emptyMap(),
    modifier: Modifier = Modifier
) {
    val tokens = LocalTaskBrainTokens.current
    val auroraState = LocalAuroraAccentState.current
    val breathState = LocalAuroraBreathState.current
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val task = item.task
    val isTodo = task.status == TaskStatus.TODO
    val isDone = task.status == TaskStatus.DONE
    val isOverdue = isTodo && task.remindAtMillis < System.currentTimeMillis()

    val focusAlpha by animateFloatAsState(
        targetValue = if (isDimmed) 0.58f else 1f,
        animationSpec = tween(durationMillis = 150),
        label = "ticketFocusAlpha"
    )

    val cardInteraction = remember { MutableInteractionSource() }
    var isCompleting by remember(task.id, task.status) { mutableStateOf(false) }
    val swipeOffsetX = remember(task.id, task.status) { Animatable(0f) }
    val tearAlpha = remember(task.id, task.status) { Animatable(1f) }
    val tearThresholdPx = with(density) { 88.dp.toPx() }
    var triggeredThresholdHaptic by remember(task.id, task.status) { mutableStateOf(false) }
    var rawDragX by remember(task.id, task.status) { mutableFloatStateOf(0f) }
    val latestOnReopen by rememberUpdatedState(onReopen)
    val latestOnDelete by rememberUpdatedState(onDelete)

    val smartLabel = remember(timezone) { TimeUtils.computeSmartSnooze(timezone).first }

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

    fun triggerConfirmHaptic() {
        val fb = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
        view.performHapticFeedback(fb)
    }

    fun triggerTearComplete() {
        if (isCompleting) return
        isCompleting = true
        triggerConfirmHaptic()
        scope.launch {
            launch { swipeOffsetX.animateTo(560f, tween(220)) }
            tearAlpha.animateTo(0f, tween(200))
            onDone()
        }
    }

    fun triggerSwipeReopen() {
        if (isCompleting) return
        isCompleting = true
        triggerConfirmHaptic()
        scope.launch {
            launch { swipeOffsetX.animateTo(560f, tween(220)) }
            tearAlpha.animateTo(0f, tween(200))
            latestOnReopen()
        }
    }

    fun triggerSwipeDelete() {
        if (isCompleting) return
        isCompleting = true
        triggerConfirmHaptic()
        scope.launch {
            launch { swipeOffsetX.animateTo(-560f, tween(220)) }
            tearAlpha.animateTo(0f, tween(200))
            latestOnDelete()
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
        } else if (isDone && swipeOffsetX.value > 12f) {
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(18.dp))
                    .background(tokens.accentBlue.copy(alpha = (swipeOffsetX.value / tearThresholdPx).coerceIn(0.08f, 0.24f)))
                    .padding(start = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.Restore, null, tint = tokens.accentBlue, modifier = Modifier.size(18.dp))
                Text(
                    text = if (swipeOffsetX.value >= tearThresholdPx) "松手恢复到今日" else "右滑恢复待办",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.accentBlue
                )
            }
        } else if (isDone && swipeOffsetX.value < -12f) {
            val leftRatio = (-swipeOffsetX.value / tearThresholdPx).coerceIn(0.10f, 0.26f)
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(18.dp))
                    .background(tokens.semanticUrgent.copy(alpha = leftRatio))
                    .padding(end = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)
            ) {
                Text(
                    text = if (-swipeOffsetX.value >= tearThresholdPx) "松手删除" else "左滑删除",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.semanticUrgent
                )
                Icon(Icons.Default.DeleteOutline, null, tint = tokens.semanticUrgent, modifier = Modifier.size(18.dp))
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
                    if ((isTodo && enableRightSwipe) || isDone) {
                        Modifier.pointerInput(task.id, task.status, enableRightSwipe) {
                            val velocityTracker = VelocityTracker()
                            val deadZonePx = with(density) { 10.dp.toPx() }
                            val rubberDim = tearThresholdPx * 1.4f
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    velocityTracker.resetTracking()
                                    // 可中断：从当前在屏位置续接，不跳变
                                    rawDragX = swipeOffsetX.value
                                    scope.launch { swipeOffsetX.stop() }
                                    triggeredThresholdHaptic = kotlin.math.abs(rawDragX) >= tearThresholdPx
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    rawDragX = if (isTodo) {
                                        (rawDragX + dragAmount).coerceAtLeast(0f)
                                    } else {
                                        rawDragX + dragAmount
                                    }
                                    if (kotlin.math.abs(rawDragX) > deadZonePx) {
                                        change.consume()
                                        val absRaw = kotlin.math.abs(rawDragX)
                                        val sign = if (rawDragX >= 0f) 1f else -1f
                                        // 阈值内 1:1 跟手，越界后渐进橡皮筋阻尼（无硬撞墙感）
                                        val visualX = if (absRaw <= tearThresholdPx) {
                                            rawDragX * 0.92f
                                        } else {
                                            sign * (tearThresholdPx * 0.92f + TaskBrainMotion.rubberband(absRaw - tearThresholdPx, rubberDim))
                                        }
                                        scope.launch { swipeOffsetX.snapTo(visualX) }
                                        if (kotlin.math.abs(visualX) >= tearThresholdPx && !triggeredThresholdHaptic) {
                                            triggeredThresholdHaptic = true
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        } else if (kotlin.math.abs(visualX) < tearThresholdPx * 0.85f && triggeredThresholdHaptic) {
                                            triggeredThresholdHaptic = false
                                        }
                                    } else if (swipeOffsetX.value != 0f) {
                                        scope.launch { swipeOffsetX.snapTo(0f) }
                                    }
                                },
                                onDragEnd = {
                                    val vx = velocityTracker.calculateVelocity().x
                                    val currentX = swipeOffsetX.value
                                    // Apple WWDC 动量投影：轻快一甩即可按轨迹自然提交
                                    val projectedX = currentX + TaskBrainMotion.projectMomentum(vx, decelerationRate = 0.990f)
                                    when {
                                        isTodo && enableRightSwipe && (currentX >= tearThresholdPx || (currentX > deadZonePx && projectedX >= tearThresholdPx * 1.15f)) ->
                                            triggerTearComplete()
                                        isDone && (currentX >= tearThresholdPx || (currentX > deadZonePx && projectedX >= tearThresholdPx * 1.15f)) ->
                                            triggerSwipeReopen()
                                        isDone && (currentX <= -tearThresholdPx || (currentX < -deadZonePx && projectedX <= -tearThresholdPx * 1.15f)) ->
                                            triggerSwipeDelete()
                                        else -> scope.launch {
                                            // 速度无缝交接给回弹弹簧
                                            swipeOffsetX.animateTo(
                                                targetValue = 0f,
                                                animationSpec = spring(dampingRatio = 0.84f, stiffness = 460f),
                                                initialVelocity = vx
                                            )
                                        }
                                    }
                                    rawDragX = 0f
                                },
                                onDragCancel = {
                                    rawDragX = 0f
                                    scope.launch {
                                        swipeOffsetX.animateTo(0f, spring(dampingRatio = 0.86f, stiffness = 480f))
                                    }
                                }
                            )
                        }
                    } else Modifier
                )
                .shadow(
                    elevation = if (tokens.isDark) 4.dp else 9.dp,
                    shape = RoundedCornerShape(19.dp),
                    ambientColor = tokens.shadowAmbient,
                    spotColor = tokens.shadowContact
                )
                .clip(RoundedCornerShape(19.dp))
                .drawWithCache {
                    val r = 19.dp.toPx()
                    val cr = CornerRadius(r, r)
                    // 通透黑曜烟熏玻璃：保证纯白标题锐利，同时允许背后与缝隙中的极光柔柔渗出呼吸
                    val bgBrush = if (tokens.isDark) {
                        Brush.verticalGradient(listOf(Color(0xB00F121B), Color(0xC6080A10)))
                    } else {
                        Brush.verticalGradient(listOf(tokens.surfaceCardStart, tokens.surfaceCardEnd))
                    }
                    val stroke = Stroke(width = (if (isFocused) 1.05.dp else 0.9.dp).toPx())
                    onDrawBehind {
                        val auroraAccent = auroraState.value
                        val breath = breathState.value
                        val dynamicRimAlpha = if (isFocused) {
                            0.50f + breath * 0.16f
                        } else if (tokens.isDark) {
                            0.24f + breath * 0.24f
                        } else {
                            0.24f + breath * 0.16f
                        }
                        val rimBrush = Brush.linearGradient(
                            listOf(
                                if (isTempFocus) Color(0xFF2DD4BF).copy(alpha = 0.50f + breath * 0.22f)
                                else auroraAccent.copy(alpha = dynamicRimAlpha),
                                if (isFocused) Color.White.copy(alpha = if (tokens.isDark) 0.22f else 0.72f)
                                else auroraAccent.copy(alpha = if (tokens.isDark) (0.08f + breath * 0.10f) else 0.08f),
                                if (tokens.isDark) tokens.rimBorder else tokens.rimBorder
                            )
                        )
                        drawRoundRect(brush = bgBrush, cornerRadius = cr)
                        drawRoundRect(
                            brush = rimBrush,
                            cornerRadius = cr,
                            style = stroke
                        )
                    }
                }
        ) {
            // 上半部：去锯齿大圆角半透烟熏玻璃主卡（左侧单击 0ms 展开，右侧键帽独立双击专注）
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawWithCache {
                        val w = size.width
                        val topRimBrush = Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.04f to Color.Transparent,
                                0.28f to tokens.topSpecularHighlight,
                                0.72f to tokens.topSpecularHighlight,
                                0.96f to Color.Transparent
                            )
                        )
                        onDrawBehind {
                            drawLine(
                                brush = topRimBrush,
                                start = Offset(18.dp.toPx(), 0.5.dp.toPx()),
                                end = Offset(w - 18.dp.toPx(), 0.5.dp.toPx()),
                                strokeWidth = if (isFocused) 1.dp.toPx() else 0.75.dp.toPx()
                            )
                        }
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 12.dp, top = 13.dp, bottom = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 左侧主体区：纯粹单击 0ms 展开/切换（严禁整卡双击）
                    Column(
                        modifier = Modifier
                            .weight(1f)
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
                            ),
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
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = tokens.textPrimary,
                                maxLines = if (isFocused) 2 else 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val compactMeta = remember(task.remindAtMillis, task.recurrenceRule, item.subSteps, timezone) {
                                buildList {
                                    add(TimeUtils.formatFriendly(task.remindAtMillis, timezone))
                                    RecurrenceRule.displayLabel(task.recurrenceRule).takeIf { it.isNotEmpty() }?.let { add(it) }
                                    if (item.subSteps.isNotEmpty()) {
                                        add("${item.subSteps.count { it.isDone }}/${item.subSteps.size}")
                                    }
                                }.joinToString(" · ")
                            }
                            Text(
                                text = if (isOverdue) "逾期 ${compactMeta.removePrefix("今天 ")}" else compactMeta,
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = if (isOverdue) tokens.semanticUrgent else tokens.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            val primaryTag = task.tagList.firstOrNull()
                            if (primaryTag != null) {
                                val cfg = tagColorConfigs[primaryTag]
                                val autoColored = cfg?.autoColor ?: true
                                val tagColor = if (autoColored && cfg != null) {
                                    Color(if (tokens.isDark) cfg.palette.darkColorHex else cfg.palette.lightColorHex)
                                } else {
                                    tokens.textSecondary
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            if (autoColored) tagColor.copy(alpha = if (tokens.isDark) 0.16f else 0.12f)
                                            else tokens.surfaceSubtle.copy(alpha = 0.72f)
                                        )
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = primaryTag,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        fontWeight = if (primaryTag == "发邮件") FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (autoColored) tagColor else tokens.textSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // 右侧低矮透光薄膜键盘式键帽（独立消费点击，双击进入/退出紧急专注）
                    TranslucentKeycapScore(
                        weight = task.weight,
                        status = task.status,
                        isTempFocus = isTempFocus,
                        onDoubleTap = onKeycapDoubleTap ?: { onLeftSwipeTempFocus() }
                    )
                }
            }

            // 下半部：强 ease-out 克制展开/收起（减弱动效时仅纯淡入淡出）
            val reduceMotion = rememberReduceMotion()
            AnimatedVisibility(
                visible = isFocused,
                enter = if (reduceMotion) fadeIn(tween(TaskBrainMotion.MICRO_MS)) else expandVertically(tween(200, easing = TaskBrainMotion.EaseOut)) + fadeIn(tween(140, easing = TaskBrainMotion.EaseOut)),
                exit = if (reduceMotion) fadeOut(tween(110)) else shrinkVertically(tween(160, easing = TaskBrainMotion.EaseOut)) + fadeOut(tween(100, easing = TaskBrainMotion.EaseOut))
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
            .auroraSquircleTileSurface(
                cornerRadius = 11.dp,
                tokens = tokens,
                elevation = if (tokens.isDark) 4.dp else 5.dp,
                accentGlow = emphasized
            )
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (icon != null) {
            AuroraReactiveIcon(
                imageVector = icon,
                contentDescription = null,
                baseTint = tint,
                modifier = Modifier.size(14.dp)
            )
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
@OptIn(ExperimentalLayoutApi::class)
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
            .padding(horizontal = 14.dp, vertical = 8.dp),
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

        // 单行分离式液态玻璃底栏：左侧输入胶囊 + 明确留白 + 4 枚独立圆形玻璃钮 + 最右独立 Gemini 四色四角星发送钮
        val focusManager = LocalFocusManager.current
        val keyboardController = LocalSoftwareKeyboardController.current
        var isInputFocused by remember { mutableStateOf(false) }
        val isImeVisible = WindowInsets.isImeVisible
        var wasImeVisible by remember { mutableStateOf(false) }

        // 系统返回键或键盘自带收起键关闭软键盘时，自动失焦并恢复 4 枚多媒体输入按钮
        LaunchedEffect(isImeVisible) {
            if (wasImeVisible && !isImeVisible && isInputFocused) {
                focusManager.clearFocus()
            }
            wasImeVisible = isImeVisible
        }

        val expandedInput = isInputFocused

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // 1. 左侧烟熏液态玻璃输入胶囊（与右侧 40dp 瓷砖底栏严格等高对齐）
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp)
                    .liquidGlassSurface(
                        cornerRadius = 20.dp,
                        tokens = tokens,
                        elevation = if (tokens.isDark) 8.dp else 10.dp
                    )
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (inputText.isEmpty()) {
                        Text(
                            text = if (placeholder.contains("日")) placeholder else "记备忘…",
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
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                if (canSend) onSubmit()
                            }
                        ),
                        cursorBrush = SolidColor(if (setAsTopPriority) tokens.semanticWarning else tokens.accentBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { isInputFocused = it.isFocused }
                    )
                }

                if (canSend) {
                    Row(
                        modifier = Modifier
                            .bounceClick(onClick = onToggleTopPriority)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (setAsTopPriority) tokens.semanticWarning.copy(alpha = if (tokens.isDark) 0.22f else 0.14f)
                                else tokens.surfaceSubtle.copy(alpha = 0.72f)
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (setAsTopPriority) {
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(tokens.semanticWarning)
                            )
                        }
                        Text(
                            text = if (setAsTopPriority) "${defaultTempFocusMinutes}m" else "此刻",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum", fontSize = 10.5.sp),
                            fontWeight = if (setAsTopPriority) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (setAsTopPriority) tokens.semanticWarning else tokens.textSecondary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // 2. 单槽位 AnimatedContent 平滑切换「收起键盘(+)」与「4枚多媒体按钮」，强 ease-out 零尾帧顿挫
            val reduceMotionBar = rememberReduceMotion()
            AnimatedContent(
                targetState = expandedInput,
                transitionSpec = {
                    if (reduceMotionBar) {
                        fadeIn(tween(120)) togetherWith fadeOut(tween(90))
                    } else {
                        (fadeIn(tween(TaskBrainMotion.MICRO_MS, easing = TaskBrainMotion.EaseOut)) +
                            scaleIn(initialScale = 0.94f, animationSpec = tween(TaskBrainMotion.MICRO_MS, easing = TaskBrainMotion.EaseOut))) togetherWith
                            (fadeOut(tween(95, easing = TaskBrainMotion.EaseOut)) +
                                scaleOut(targetScale = 0.94f, animationSpec = tween(95, easing = TaskBrainMotion.EaseOut))) using
                            SizeTransform(clip = false) { _, _ -> tween(180, easing = TaskBrainMotion.EaseOut) }
                    }
                },
                label = "captureBarToolsSwitch"
            ) { isExpanded ->
                if (isExpanded) {
                    DetachedGlassIconCircle(
                        icon = Icons.Rounded.Add,
                        contentDescription = "收起键盘并切换拍照/相册/附件",
                        enabled = !isAnalyzing,
                        iconSize = 24.dp,
                        onClick = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                        }
                    )
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DetachedGlassIconCircle(
                            icon = Icons.Rounded.PhotoCamera,
                            contentDescription = "拍照",
                            enabled = !isAnalyzing && !isParsingDocs,
                            auroraPhaseOffset = 0.42f,
                            onClick = {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                onRequestCamera()
                            }
                        )
                        DetachedGlassIconCircle(
                            icon = Icons.Rounded.Image,
                            contentDescription = "相册",
                            enabled = !isAnalyzing && !isParsingDocs,
                            auroraPhaseOffset = 0.47f,
                            onClick = {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                onRequestGallery()
                            }
                        )
                        DetachedGlassIconCircle(
                            icon = Icons.Rounded.AttachFile,
                            contentDescription = "附件",
                            enabled = !isAnalyzing && !isParsingDocs,
                            iconRotation = 45f,
                            auroraPhaseOffset = 0.52f,
                            onClick = {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                onRequestDocument()
                            }
                        )
                    }
                }
            }

            // 3. 最右侧官方 Google Gemini 四色星芒按钮（同步底部极光 + 深色黑曜玻璃外溢霓虹光晕）
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .bounceClick(enabled = canSend || isAnalyzing) {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        if (isAnalyzing) onCancelAnalyze() else onSubmit()
                    }
                    .auroraSquircleTileSurface(
                        cornerRadius = 10.5.dp,
                        tokens = tokens,
                        elevation = 9.dp,
                        geminiNeonBorder = true,
                        auroraPhaseOffset = 0.58f
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isAnalyzing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = tokens.accentBlue
                    )
                } else {
                    GeminiFourPointStarIcon(
                        size = 26.dp,
                        modifier = Modifier.graphicsLayer {
                            alpha = if (canSend) 1f else 0.96f
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun DetachedGlassIconCircle(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    iconSize: Dp = 22.dp,
    iconRotation: Float = 0f,
    auroraPhaseOffset: Float = 0.42f,
    onClick: () -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    Box(
        modifier = Modifier
            .size(40.dp)
            .bounceClick(enabled = enabled, onClick = onClick)
            .auroraSquircleTileSurface(
                cornerRadius = 10.5.dp,
                tokens = tokens,
                elevation = if (tokens.isDark) 7.dp else 9.dp,
                auroraPhaseOffset = auroraPhaseOffset
            ),
        contentAlignment = Alignment.Center
    ) {
        AuroraReactiveIcon(
            imageVector = icon,
            contentDescription = contentDescription,
            enabled = enabled,
            auroraPhaseOffset = auroraPhaseOffset,
            modifier = Modifier
                .size(iconSize)
                .then(if (iconRotation != 0f) Modifier.rotate(iconRotation) else Modifier)
        )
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
                    .size(32.dp)
                    .bounceClick(onClick = onRemove),
                contentAlignment = Alignment.TopEnd
            ) {
                Box(
                    modifier = Modifier
                        .padding(3.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.72f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Close, "移除", tint = Color.White, modifier = Modifier.size(10.dp))
                }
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
                    .size(34.dp)
                    .bounceClick(onClick = onRemove),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(tokens.surfaceSubtle),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Close, "移除文档", tint = tokens.textSecondary, modifier = Modifier.size(12.dp))
                }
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
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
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
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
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

/**
 * 全局统一的内联下拉日期时间选择器（备忘详情 / 微调备忘细节 / 手动新增共用）：
 * - 收起态：与 ObsidianTextField 视觉完全一致的圆角玻璃框 + 旋转箭头（选填项支持一键清空）
 * - 展开态：卡片/弹窗内平滑下拉迷你月历 + 快捷时刻 + 小时/分钟胶囊条，无系统原生弹窗割裂感
 */
/**
 * 荣耀/iOS 闹钟同款单列无限循环竖向磁吸滚轮（支持 00–23 时 / 00–59 精确每分钟）：
 * - rememberSnapFlingBehavior 惯性居中磁吸 + 逐格轻震动 + 纵深缩放透明渐变
 * - 点击上下邻格直接平滑滚动到位；外部改值沿最短圆弧路径自动同步，永不与显示值错位
 * - nestedScroll 拦截残留垂直偏移，在抽屉/详情页中拨动滚轮时外层页面纹丝不动
 */
@Composable
private fun ObsidianWheelPickerColumn(
    count: Int,
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    unitSuffix: String = ""
) {
    val tokens = LocalTaskBrainTokens.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val safeValue = ((value % count) + count) % count
    val virtualCount = count * 200
    val baseCycleOffset = count * 100
    val itemHeight = 44.dp

    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = baseCycleOffset + safeValue
    )
    val snapBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val latestExternalValue by rememberUpdatedState(safeValue)
    var isProgrammaticScroll by remember { mutableStateOf(false) }

    // 基于视口与项中心点的零误差定位，与 DPI / contentPadding 完全解耦
    val centeredIndexState = remember(listState) {
        derivedStateOf {
            val info = listState.layoutInfo
            val visible = info.visibleItemsInfo
            if (visible.isEmpty()) {
                listState.firstVisibleItemIndex
            } else {
                val viewportCenter = (info.viewportStartOffset + info.viewportEndOffset) / 2
                visible.minByOrNull { item ->
                    abs((item.offset + item.size / 2) - viewportCenter)
                }?.index ?: listState.firstVisibleItemIndex
            }
        }
    }

    // 用户手拨/惯性滑过每一格时实时轻震动并回调（代码同步滚动路过中间格不反向污染外部值）
    LaunchedEffect(listState, count) {
        var lastReported = latestExternalValue
        snapshotFlow { centeredIndexState.value }
            .distinctUntilChanged()
            .drop(1)
            .collect { idx ->
                val v = ((idx % count) + count) % count
                if (!isProgrammaticScroll && v != lastReported) {
                    lastReported = v
                    if (listState.isScrollInProgress) {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    }
                    if (v != latestExternalValue) {
                        latestOnValueChange(v)
                    }
                } else {
                    lastReported = v
                }
            }
    }

    // 外部点击快捷整点 / 刻钟 / +30m 改值时，按最短圆弧路径平滑同步滚轮到最新值
    LaunchedEffect(safeValue, count) {
        val currentIdx = centeredIndexState.value
        val currentMod = ((currentIdx % count) + count) % count
        if (currentMod != safeValue && !listState.isScrollInProgress) {
            var delta = safeValue - currentMod
            if (delta > count / 2) delta -= count
            if (delta < -count / 2) delta += count
            val targetIdx = (currentIdx + delta).coerceIn(0, virtualCount - 1)
            isProgrammaticScroll = true
            try {
                listState.animateScrollToItem(targetIdx)
            } finally {
                isProgrammaticScroll = false
            }
        }
    }

    // 消费所有剩余垂直滚动与惯性，彻底隔离外层抽屉/页面的 verticalScroll
    val blockParentVerticalScroll = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset = Offset(0f, available.y)

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
                Velocity(0f, available.y)
        }
    }

    LazyColumn(
        state = listState,
        flingBehavior = snapBehavior,
        contentPadding = PaddingValues(vertical = itemHeight),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .height(itemHeight * 3)
            .nestedScroll(blockParentVerticalScroll)
    ) {
        items(count = virtualCount, key = { it }) { index ->
            val displayVal = index % count
            val centered = centeredIndexState.value
            val isCentered = index == centered
            val dist = abs(index - centered).coerceAtMost(2)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(itemHeight)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        if (index != centered) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            latestOnValueChange(displayVal)
                            scope.launch {
                                isProgrammaticScroll = true
                                try {
                                    listState.animateScrollToItem(index)
                                } finally {
                                    isProgrammaticScroll = false
                                }
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.graphicsLayer {
                        val scale = when (dist) {
                            0 -> 1f
                            1 -> 0.84f
                            else -> 0.72f
                        }
                        scaleX = scale
                        scaleY = scale
                        alpha = when (dist) {
                            0 -> 1f
                            1 -> 0.46f
                            else -> 0.20f
                        }
                    }
                ) {
                    Text(
                        text = "%02d".format(displayVal),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = if (isCentered) 23.sp else 19.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = if (isCentered) FontWeight.Bold else FontWeight.Medium,
                        color = if (isCentered) tokens.textPrimary else tokens.textSecondary
                    )
                    if (unitSuffix.isNotEmpty() && isCentered) {
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = unitSuffix,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = tokens.textMuted,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ObsidianDateTimeDropdownField(
    label: String,
    value: String,
    placeholder: String,
    timezone: String,
    expanded: Boolean,
    allowClear: Boolean,
    onToggleExpand: () -> Unit,
    onSelectDateTime: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalTaskBrainTokens.current
    val view = LocalView.current
    val zone = remember(timezone) { TimeUtils.safeZoneId(timezone) }
    val today = remember(zone) { LocalDate.now(zone) }
    val parsedDateTime = remember(value, timezone) {
        val millis = TimeUtils.parseDateTimeMillis(value, timezone)
        if (millis != null) {
            Instant.ofEpochMilli(millis).atZone(zone).toLocalDateTime()
        } else {
            LocalDateTime.now(zone).withSecond(0).withNano(0)
        }
    }
    var visibleMonth by remember(parsedDateTime.year, parsedDateTime.monthValue) {
        mutableStateOf(YearMonth.of(parsedDateTime.year, parsedDateTime.monthValue))
    }
    // 0 = 选日期页，1 = 选时间页（超紧凑双页切换，彻底告别月历与滑条堆叠撑屏）
    var activeTab by remember { mutableIntStateOf(0) }
    val monthFormatter = remember { DateTimeFormatter.ofPattern("yyyy年M月", Locale.CHINA) }
    val shortDateFormatter = remember { DateTimeFormatter.ofPattern("M月d日", Locale.CHINA) }
    val headerDateFormatter = remember { DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.CHINA) }
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 160),
        label = "dateDropdownArrow"
    )

    fun emitDateTime(date: LocalDate, hour: Int, minute: Int) {
        val zdt = LocalDateTime.of(date.year, date.monthValue, date.dayOfMonth, hour, minute).atZone(zone)
        onSelectDateTime(TimeUtils.formatDateTime(zdt.toInstant().toEpochMilli(), timezone))
    }

    val selectedDate = parsedDateTime.toLocalDate()
    val formattedTime = remember(parsedDateTime.hour, parsedDateTime.minute) {
        "%02d:%02d".format(parsedDateTime.hour, parsedDateTime.minute)
    }

    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(tokens.surfaceSubtle.copy(alpha = if (tokens.isDark) 0.54f else 0.72f))
            .border(
                width = if (expanded) 1.dp else 0.75.dp,
                color = if (expanded) tokens.accentBlue.copy(alpha = 0.65f) else tokens.rimBorder.copy(alpha = 0.80f),
                shape = shape
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand)
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                    color = if (expanded) tokens.accentBlue else tokens.textSecondary
                )
                if (value.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = selectedDate.format(headerDateFormatter),
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 15.5.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.Medium,
                            color = tokens.textPrimary,
                            maxLines = 1
                        )
                        // 独立时刻直达胶囊：轻点直接展开并秒切「选时间」滚轮页
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    tokens.accentBlue.copy(
                                        alpha = if (expanded && activeTab == 1) {
                                            if (tokens.isDark) 0.28f else 0.18f
                                        } else {
                                            if (tokens.isDark) 0.16f else 0.11f
                                        }
                                    )
                                )
                                .border(
                                    width = 0.6.dp,
                                    color = tokens.accentBlue.copy(alpha = if (expanded && activeTab == 1) 0.7f else 0.35f),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    activeTab = 1
                                    if (!expanded) onToggleExpand()
                                }
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = formattedTime,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 13.5.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.Bold,
                                color = tokens.accentBlue
                            )
                        }
                    }
                } else {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                        color = tokens.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (allowClear && value.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable { onSelectDateTime("") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "清空时间",
                        tint = tokens.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
            }
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = if (expanded) "收起日期选择" else "展开日期选择",
                tint = if (expanded) tokens.accentBlue else tokens.textSecondary,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(arrowRotation)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(180)) + fadeIn(tween(140)),
            exit = shrinkVertically(tween(140)) + fadeOut(tween(100))
        ) {
            val monthGrid = remember(visibleMonth) {
                val firstOfMonth = visibleMonth.atDay(1)
                val leadingBlanks = (firstOfMonth.dayOfWeek.value - 1).coerceIn(0, 6)
                val daysInMonth = visibleMonth.lengthOfMonth()
                val rows = (leadingBlanks + daysInMonth + 6) / 7
                Triple(leadingBlanks, daysInMonth, rows)
            }
            val (leadingBlanks, daysInMonth, rows) = monthGrid

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HorizontalDivider(color = tokens.rimBorder.copy(alpha = 0.55f), thickness = 0.6.dp)

                // 顶部双段式页面切换：选日期 ｜ 选时间
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.pillTrack.copy(alpha = if (tokens.isDark) 0.72f else 0.86f))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    val dateTabText = if (value.isNotBlank()) "日期 · ${selectedDate.format(shortDateFormatter)}" else "选日期"
                    val timeTabText = "时间 · $formattedTime"
                    listOf(0 to dateTabText, 1 to timeTabText).forEach { (tabIdx, tabTitle) ->
                        val isActive = activeTab == tabIdx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .then(
                                    if (isActive) {
                                        Modifier
                                            .background(tokens.surfaceCardElevated)
                                            .border(0.6.dp, tokens.accentBlue.copy(alpha = 0.45f), RoundedCornerShape(9.dp))
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable {
                                    if (activeTab != tabIdx) {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        activeTab = tabIdx
                                    }
                                }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tabTitle,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 12.5.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                color = if (isActive) tokens.accentBlue else tokens.textSecondary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                if (activeTab == 0) {
                    // 第 1 页：紧凑月历
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { visibleMonth = visibleMonth.minusMonths(1) },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Rounded.ChevronLeft, "上月", tint = tokens.textSecondary, modifier = Modifier.size(18.dp))
                            }
                            Text(
                                text = visibleMonth.format(monthFormatter),
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.textPrimary
                            )
                            IconButton(
                                onClick = { visibleMonth = visibleMonth.plusMonths(1) },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Rounded.ChevronRight, "下月", tint = tokens.textSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.18f else 0.12f))
                                    .clickable {
                                        visibleMonth = YearMonth.from(today)
                                        emitDateTime(today, parsedDateTime.hour, parsedDateTime.minute)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "今天",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.accentBlue
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(tokens.pillTrack.copy(alpha = if (tokens.isDark) 0.70f else 0.85f))
                                    .clickable {
                                        val tomorrow = today.plusDays(1)
                                        visibleMonth = YearMonth.from(tomorrow)
                                        emitDateTime(tomorrow, parsedDateTime.hour, parsedDateTime.minute)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "明天",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = tokens.textSecondary
                                )
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("一", "二", "三", "四", "五", "六", "日").forEach { w ->
                            Text(
                                text = w,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = tokens.textMuted,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        for (row in 0 until rows) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                for (col in 0 until 7) {
                                    val dayNum = row * 7 + col - leadingBlanks + 1
                                    if (dayNum in 1..daysInMonth) {
                                        val cellDate = visibleMonth.atDay(dayNum)
                                        val isSelected = value.isNotBlank() && cellDate == selectedDate
                                        val isToday = cellDate == today
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(32.dp)
                                                .padding(horizontal = 2.dp)
                                                .clip(RoundedCornerShape(9.dp))
                                                .then(
                                                    when {
                                                        isSelected -> Modifier.background(tokens.accentBlue)
                                                        isToday -> Modifier
                                                            .background(tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.16f else 0.10f))
                                                            .border(0.8.dp, tokens.accentBlue.copy(alpha = 0.55f), RoundedCornerShape(9.dp))
                                                        else -> Modifier
                                                    }
                                                )
                                                .clickable {
                                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                    emitDateTime(cellDate, parsedDateTime.hour, parsedDateTime.minute)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = dayNum.toString(),
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontSize = 13.sp,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                                color = when {
                                                    isSelected -> tokens.onAccent
                                                    isToday -> tokens.accentBlue
                                                    else -> tokens.textPrimary
                                                }
                                            )
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f).height(32.dp))
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.18f else 0.12f))
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    activeTab = 1
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "调时刻 $formattedTime →",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.accentBlue
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(tokens.accentBlue)
                                .bounceClick(onClick = onToggleExpand)
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "完成",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.onAccent
                            )
                        }
                    }
                } else {
                    // 第 2 页：常用整点快选 + 竖向双列无限循环磁吸滚轮（精确到每 1 分钟）
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(9 to 0, 9 to 30, 14 to 0, 18 to 0, 20 to 0).forEach { (h, m) ->
                            val active = value.isNotBlank() && parsedDateTime.hour == h && parsedDateTime.minute == m
                            val labelText = "%02d:%02d".format(h, m)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(
                                        if (active) tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.24f else 0.15f)
                                        else tokens.pillTrack.copy(alpha = if (tokens.isDark) 0.65f else 0.78f)
                                    )
                                    .border(
                                        width = if (active) 0.9.dp else 0.5.dp,
                                        color = if (active) tokens.accentBlue.copy(alpha = 0.6f) else tokens.rimBorder.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(9.dp)
                                    )
                                    .clickable {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        emitDateTime(selectedDate, h, m)
                                    }
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = labelText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp, fontFeatureSettings = "tnum"),
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) tokens.accentBlue else tokens.textSecondary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    // 竖向双列磁吸滚轮舞台（中央胶囊高亮槽）
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(tokens.pillTrack.copy(alpha = if (tokens.isDark) 0.50f else 0.62f))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        // 中央选中高亮槽背景条
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.16f else 0.11f)
                                )
                                .border(
                                    width = 0.8.dp,
                                    color = tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.42f else 0.34f),
                                    shape = RoundedCornerShape(11.dp)
                                )
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            ObsidianWheelPickerColumn(
                                count = 24,
                                value = parsedDateTime.hour,
                                unitSuffix = "时",
                                onValueChange = { newHour ->
                                    emitDateTime(selectedDate, newHour, parsedDateTime.minute)
                                },
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = ":",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontSize = 22.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.Bold,
                                color = tokens.accentBlue,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                            ObsidianWheelPickerColumn(
                                count = 60,
                                value = parsedDateTime.minute,
                                unitSuffix = "分",
                                onValueChange = { newMinute ->
                                    emitDateTime(selectedDate, parsedDateTime.hour, newMinute)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // 底部一刻钟快跳（:00 / :15 / :30 / :45）+ 完成
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0, 15, 30, 45).forEach { m ->
                                val active = value.isNotBlank() && parsedDateTime.minute == m
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (active) tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.24f else 0.15f)
                                            else tokens.pillTrack.copy(alpha = if (tokens.isDark) 0.62f else 0.78f)
                                        )
                                        .border(
                                            width = if (active) 0.8.dp else 0.5.dp,
                                            color = if (active) tokens.accentBlue.copy(alpha = 0.55f) else tokens.rimBorder.copy(alpha = 0.5f),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            emitDateTime(selectedDate, parsedDateTime.hour, m)
                                        }
                                        .padding(horizontal = 9.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = ":%02d".format(m),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp, fontFeatureSettings = "tnum"),
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) tokens.accentBlue else tokens.textSecondary
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(tokens.accentBlue)
                                .bounceClick(onClick = onToggleExpand)
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "完成",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.onAccent
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 全端统一高性能同窗口底部抽屉（替代冷开新 Dialog Window 的 ModalBottomSheet 与窄 AlertDialog）：
 * - 零新 Window 创建开销，单 Animatable 在绘制/图层阶段驱动遮罩与位移（动画帧零重组）
 * - 支持顶部拖拽条跟手下拉关闭、遮罩点击关闭与 BackHandler 返回拦截
 * - 退场动画完成后才卸载内容，进出场全程 120Hz 丝滑不闪断
 */
@Composable
fun ObsidianInWindowBottomSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    maxHeightFraction: Float = 0.90f,
    fillMaxHeight: Boolean = false,
    showDragHandle: Boolean = true,
    enableDragToDismiss: Boolean = true,
    content: @Composable ColumnScope.(requestClose: () -> Unit) -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    val reduceMotion = rememberReduceMotion()
    val scrimColor = MaterialTheme.colorScheme.scrim
    val latestOnDismiss by rememberUpdatedState(onDismiss)

    var isRendered by remember { mutableStateOf(visible) }
    val progress = remember { Animatable(if (visible) 1f else 0f) }
    val dragExtraOffsetPx = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(visible) {
        if (visible) {
            isRendered = true
            dragExtraOffsetPx.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = if (reduceMotion) 100 else 210,
                    easing = TaskBrainMotion.EaseDrawer
                )
            )
        } else if (isRendered) {
            progress.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = if (reduceMotion) 80 else 155,
                    easing = FastOutLinearInEasing
                )
            )
            dragExtraOffsetPx.snapTo(0f)
            isRendered = false
        }
    }

    BackHandler(enabled = visible) {
        latestOnDismiss()
    }

    if (!isRendered) return

    val sheetShape = remember { RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp) }
    val scrimInteraction = remember { MutableInteractionSource() }
    val panelInteraction = remember { MutableInteractionSource() }
    val dismissThresholdPx = with(LocalDensity.current) { 56.dp.toPx() }
    var panelHeightPx by remember { mutableIntStateOf(1400) }
    val requestClose: () -> Unit = remember { { latestOnDismiss() } }

    Box(
        modifier = modifier
            .fillMaxSize()
            .zIndex(50f),
        contentAlignment = Alignment.BottomCenter
    ) {
        // 遮罩：drawBehind 直接读取动画进度，不分配额外全屏离屏缓冲
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val alpha = progress.value.coerceIn(0f, 1f)
                    if (alpha > 0.001f) {
                        drawRect(color = scrimColor, alpha = alpha)
                    }
                }
                .clickable(
                    interactionSource = scrimInteraction,
                    indication = null
                ) {
                    if (visible) latestOnDismiss()
                }
        )

    val screenMaxHeight = (LocalConfiguration.current.screenHeightDp * maxHeightFraction).dp

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .then(
                    if (fillMaxHeight) Modifier.fillMaxHeight(maxHeightFraction)
                    else Modifier.heightIn(max = screenMaxHeight)
                )
                .onSizeChanged { panelHeightPx = it.height.coerceAtLeast(1) }
                .graphicsLayer {
                    val p = progress.value
                    translationY = ((1f - p) * panelHeightPx) + dragExtraOffsetPx.value
                    alpha = (p * 1.6f).coerceIn(0f, 1f)
                }
                .clickable(
                    interactionSource = panelInteraction,
                    indication = null
                ) {},
            color = containerColor ?: tokens.bgCanvas,
            shape = sheetShape,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (fillMaxHeight) Modifier.fillMaxHeight() else Modifier)
                    .clearFocusOnTapOutside()
                    .imePadding()
            ) {
                if (showDragHandle) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                            .then(
                                if (enableDragToDismiss) {
                                    Modifier.pointerInput(dismissThresholdPx) {
                                        var dragY = 0f
                                        detectVerticalDragGestures(
                                            onDragStart = { dragY = 0f },
                                            onVerticalDrag = { change, dragAmount ->
                                                change.consume()
                                                dragY = (dragY + dragAmount).coerceAtLeast(0f)
                                                scope.launch { dragExtraOffsetPx.snapTo(dragY * 0.72f) }
                                            },
                                            onDragEnd = {
                                                if (dragY >= dismissThresholdPx) {
                                                    dragY = 0f
                                                    latestOnDismiss()
                                                } else {
                                                    dragY = 0f
                                                    scope.launch {
                                                        dragExtraOffsetPx.animateTo(
                                                            0f,
                                                            spring(dampingRatio = 0.82f, stiffness = 520f)
                                                        )
                                                    }
                                                }
                                            },
                                            onDragCancel = {
                                                dragY = 0f
                                                scope.launch {
                                                    dragExtraOffsetPx.animateTo(
                                                        0f,
                                                        spring(dampingRatio = 0.82f, stiffness = 520f)
                                                    )
                                                }
                                            }
                                        )
                                    }
                                } else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(38.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(tokens.textMuted.copy(alpha = 0.34f))
                        )
                    }
                }
                content(requestClose)
            }
        }
    }
}
