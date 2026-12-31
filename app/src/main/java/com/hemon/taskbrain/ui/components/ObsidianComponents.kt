package com.hemon.taskbrain.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.graphics.Paint as AndroidPaint
import android.graphics.RuntimeShader
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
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
import com.hemon.taskbrain.data.settings.TagColorConfig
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.ui.input.pointer.PointerEventPass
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
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Weekend
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.zIndex
import com.hemon.taskbrain.data.local.RecurrenceRule
import com.hemon.taskbrain.data.local.SubStepEntity
import com.hemon.taskbrain.data.local.TaskStatus
import com.hemon.taskbrain.data.local.TaskWithSubSteps
import com.hemon.taskbrain.data.settings.CaptureBarTool
import com.hemon.taskbrain.data.settings.CardQuickAction
import com.hemon.taskbrain.data.settings.TagColorSpectrum
import com.hemon.taskbrain.data.settings.TodayLeftSwipeAction
import com.hemon.taskbrain.ui.theme.LocalTaskBrainTokens
import com.hemon.taskbrain.ui.theme.TaskBrainTokens
import com.hemon.taskbrain.util.AttachedDocument
import com.hemon.taskbrain.util.TimeUtils
import com.hemon.taskbrain.util.VoiceRecorder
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
import kotlin.math.exp
import kotlin.math.roundToInt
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
    val EaseDrawer = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

    const val PRESS_MS = 120
    const val MICRO_MS = 160
    const val TAB_ENTER_MS = 180
    const val TAB_EXIT_MS = 110
    const val ROUTE_ENTER_MS = 220
    const val ROUTE_EXIT_MS = 150

    /** 任务卡滑动归位统一弹簧（略带果冻回弹，兼顾手势初速度与利落落位） */
    val SwipeSnapSpring = spring<Float>(dampingRatio = 0.68f, stiffness = 400f)

    /** WWDC Fluid Interfaces 精确指数衰减动量投影：由释放速度预测落点 */
    fun projectMomentum(velocityPxPerSec: Float, decelerationRate: Float = 0.992f): Float =
        (velocityPxPerSec / 1000f) * decelerationRate / (1f - decelerationRate)

    /** WWDC Fluid Interfaces 软边界橡皮筋阻尼：越过阈值后渐进减速，拒绝硬撞墙 */
    fun rubberband(overshoot: Float, dimension: Float, constant: Float = 0.55f): Float {
        if (dimension <= 0f) return 0f
        return (overshoot * dimension * constant) / (dimension + constant * kotlin.math.abs(overshoot))
    }

    /**
     * 连续软阻尼（橡皮筋曲线的「不撞墙」版本）：
     * - entrySlope 为越界起点的切线斜率，取与前面线性段一致的系数（0.90 / 0.92），阈值处速度连续、无折角；
     * - span 为越界后还能再拉出的视觉位移渐近线，越大越跟手；越界越深斜率平滑衰减但永不归零。
     */
    fun softRubberband(overshoot: Float, span: Float, entrySlope: Float): Float {
        if (overshoot <= 0f || span <= 0f) return 0f
        return (overshoot * span * entrySlope) / (span + entrySlope * overshoot)
    }
}

/**
 * 读取全局缓存的系统「减弱动效」状态（仅在主题根部查询一次，零 IPC 开销）
 */
@Composable
fun rememberReduceMotion(): Boolean = LocalReduceMotion.current

/**
 * 全局极光临时活跃态信号槽（供首页卡片拖拽等局部高互动手势零重组触发全局极光平滑加速）
 */
val LocalAuroraInteractionBoost = staticCompositionLocalOf<MutableState<Boolean>> {
    mutableStateOf(false)
}

/**
 * 全局极光卡片聚焦态信号槽（首页点击卡片进入聚焦态时触发极光平滑加速，收起后平滑回归水面慢波）
 */
val LocalAuroraCardFocusBoost = staticCompositionLocalOf<MutableState<Boolean>> {
    mutableStateOf(false)
}

/**
 * Apple iOS 26 级液态果冻按压修饰符（零 composed 子组合 + graphicsLayer 推迟读取，按压与回弹全程零重组）
 * - 按下微压扁（体积守恒：纵向轻压、横向微展），松手欠阻尼果冻回弹
 */
@Composable
fun Modifier.bounceClick(
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier {
    val reduceMotion = LocalReduceMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scaleXState = animateFloatAsState(
        targetValue = if (isPressed && enabled && !reduceMotion) 0.986f else 1f,
        animationSpec = if (isPressed) {
            tween(durationMillis = TaskBrainMotion.PRESS_MS, easing = TaskBrainMotion.EaseOut)
        } else {
            spring(dampingRatio = 0.52f, stiffness = 560f)
        },
        label = "bounceScaleX"
    )
    val scaleYState = animateFloatAsState(
        targetValue = if (isPressed && enabled && !reduceMotion) 0.938f else 1f,
        animationSpec = if (isPressed) {
            tween(durationMillis = TaskBrainMotion.PRESS_MS, easing = TaskBrainMotion.EaseOut)
        } else {
            spring(dampingRatio = 0.50f, stiffness = 540f)
        },
        label = "bounceScaleY"
    )
    val pressAlphaState = animateFloatAsState(
        targetValue = if (isPressed && enabled && reduceMotion) 0.80f else 1f,
        animationSpec = tween(durationMillis = TaskBrainMotion.PRESS_MS, easing = TaskBrainMotion.EaseOut),
        label = "bounceAlpha"
    )
    return this
        .graphicsLayer {
            scaleX = scaleXState.value
            scaleY = scaleYState.value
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
 * - 深色：深邃黑曜玻璃体 + 极光动态折射内光与棱边
 * - 浅色：3D 饱满瓷白键帽（纯白内倒角 + 珠光冷白底 + 极光微染柔边）
 */
@Composable
fun Modifier.auroraSquircleTileSurface(
    cornerRadius: Dp,
    tokens: TaskBrainTokens,
    elevation: Dp = if (tokens.isDark) 8.dp else 10.dp,
    accentGlow: Boolean = false,
    transparentGlass: Boolean = false,
    auroraPhaseOffset: Float = 0f
): Modifier {
    val phaseState = LocalAuroraPhaseState.current
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val effectiveElevation = if (transparentGlass) {
        if (tokens.isDark) 0.dp else 3.dp
    } else {
        elevation
    }
    return this
        .then(
            if (effectiveElevation > 0.dp) {
                Modifier.shadow(
                    elevation = effectiveElevation,
                    shape = shape,
                    ambientColor = if (tokens.isDark) Color(0xCC000000) else Color(0x525270B0),
                    spotColor = if (tokens.isDark) Color(0xEE000000) else Color(0x423E5AA0)
                )
            } else {
                Modifier
            }
        )
        .clip(shape)
        .drawWithCache {
            val r = cornerRadius.toPx()
            val cr = CornerRadius(r, r)
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            val darkBaseBrush = Brush.verticalGradient(
                colors = listOf(Color(0xDC0E1322), Color(0xEC070912))
            )
            val darkTransparentGlassBrush = Brush.verticalGradient(
                colors = listOf(Color(0x1CFFFFFF), Color(0x05FFFFFF), Color(0x0E000000))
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
            val lightTransparentGlassBrush = Brush.linearGradient(
                colorStops = arrayOf(
                    0.00f to Color(0x78FFFFFF),
                    0.55f to Color(0x46F6F9FF),
                    1.00f to Color(0x2AE7EEF9)
                ),
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            )
            val inset = 1.dp.toPx()
            val insetSize = androidx.compose.ui.geometry.Size(
                (size.width - inset * 2f).coerceAtLeast(0f),
                (size.height - inset * 2f).coerceAtLeast(0f)
            )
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
            val darkRimStroke = Stroke(width = 1.1.dp.toPx())
            val lightBevelStroke = Stroke(width = 1.4.dp.toPx())
            val lightRimStroke = Stroke(width = 0.95.dp.toPx())
            val topLineY = 0.75.dp.toPx()
            val topLineWidth = 0.95.dp.toPx()
            val glowCenter = Offset(size.width * 0.35f, size.height * 0.14f)
            val transparentGlowRadius = (size.width * 0.85f).coerceAtLeast(1f)
            val darkGlowRadius = (size.width * 0.98f).coerceAtLeast(1f)
            val lightGlowRadius = (size.width * 0.95f).coerceAtLeast(1f)
            onDrawBehind {
                if (tokens.isDark) {
                    val grad = sampleAuroraIconGradient(phaseState.value + auroraPhaseOffset, isDark = true)
                    val c0 = grad[0]
                    val c2 = grad[2]
                    if (transparentGlass) {
                        // CONCEPT D 透明液态玻璃：零实黑底、直接透出实时极光背景，仅留通透折光与纤细极光边缘
                        drawRoundRect(brush = darkTransparentGlassBrush, cornerRadius = cr)
                        drawRoundRect(
                            brush = Brush.radialGradient(
                                colorStops = arrayOf(
                                    0.00f to c0.copy(alpha = 0.18f),
                                    0.58f to c2.copy(alpha = 0.06f),
                                    1.00f to Color.Transparent
                                ),
                                center = center,
                                radius = transparentGlowRadius
                            ),
                            cornerRadius = cr
                        )
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colorStops = arrayOf(
                                    0.00f to Color.White.copy(alpha = 0.44f),
                                    0.38f to c0.copy(alpha = 0.46f),
                                    0.76f to c2.copy(alpha = 0.28f),
                                    1.00f to Color.White.copy(alpha = 0.12f)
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
                                    0.12f to Color.Transparent,
                                    0.40f to Color.White.copy(alpha = 0.44f),
                                    0.68f to c0.copy(alpha = 0.46f),
                                    0.88f to Color.Transparent
                                )
                            ),
                            start = Offset(r * 0.42f, topLineY),
                            end = Offset(size.width - r * 0.42f, topLineY),
                            strokeWidth = topLineWidth
                        )
                    } else {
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
                    drawRoundRect(
                        brush = if (transparentGlass) lightTransparentGlassBrush else lightBaseBrush,
                        cornerRadius = cr
                    )
                    drawRoundRect(
                        brush = lightBevelBrush,
                        topLeft = Offset(inset, inset),
                        size = insetSize,
                        cornerRadius = insetCr,
                        style = lightBevelStroke
                    )
                    val grad = sampleAuroraIconGradient(phaseState.value + auroraPhaseOffset, isDark = false)
                    val c0 = grad[0]
                    val c2 = grad[2]
                    drawRoundRect(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to c0.copy(alpha = if (transparentGlass) 0.16f else if (accentGlow) 0.14f else 0.08f),
                                0.72f to Color.Transparent
                            ),
                            center = if (transparentGlass) center else glowCenter,
                            radius = lightGlowRadius
                        ),
                        cornerRadius = cr
                    )
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colorStops = arrayOf(
                                0.00f to Color.White,
                                0.46f to c0.copy(alpha = if (transparentGlass) 0.34f else 0.24f),
                                1.00f to c2.copy(alpha = if (transparentGlass) 0.42f else 0.34f)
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
 * Android 13+ (API 33+) 单 Pass AGSL「V3-A B方案 · 丝绒水波极光」着色器（蓝绿冰青过渡桥精修版）：
 * - V3-A 丝绒体积星云 + 斜向纯黑峡谷 + 宽幅水面微澜波光融合，零竖条纹、零回绕跳闪
 * - C∞ 无穷阶光滑周期相位扭曲（蓝 35% / 翡翠绿 33% / 暖金 15% / 绯紫 17%）
 * - 蓝→绿象限专属冰青过渡桥（宝蓝 → 冰青碧 → 翡翠绿），消除线性混色亮度凹陷
 */
private const val GEMINI_AURORA_AGSL = """
uniform float2 iResolution;
uniform float iFlow;
uniform float iHue;
uniform float iEnergy;
uniform float iIsDark;
uniform float3 iBaseTop;
uniform float3 iBaseBottom;

float warpAuroraHueB(float p) {
    float tau = p * 6.2831853;
    return p - 0.070 * sin(tau) + 0.066 * cos(tau);
}

float3 blend4Bridge(float3 c0, float3 c1, float3 c2, float3 c3, float3 cBgBridge, float rawP) {
    float p = warpAuroraHueB(rawP);
    float a = p * 6.2831853;
    float ca = cos(a);
    float sa = sin(a);
    float u0 = 0.5 + 0.5 * ca;
    float u1 = 0.5 + 0.5 * sa;
    float u2 = 0.5 - 0.5 * ca;
    float u3 = 0.5 - 0.5 * sa;
    float w0 = u0 * u0 * u0;
    float w1 = u1 * u1 * u1;
    float w2 = u2 * u2 * u2;
    float w3 = u3 * u3 * u3;
    float bgMid = max(0.0, ca) * max(0.0, sa);
    float wBg = bgMid * bgMid * 2.2;
    float invSum = 1.0 / max(w0 + w1 + w2 + w3 + wBg, 0.0001);
    return (c0 * w0 + c1 * w1 + c2 * w2 + c3 * w3 + cBgBridge * wBg) * invSum;
}

float3 sampleDarkMain(float p) {
    return blend4Bridge(
        float3(0.08, 0.36, 0.96),
        float3(0.05, 0.80, 0.42),
        float3(0.86, 0.57, 0.11),
        float3(0.76, 0.16, 0.42),
        float3(0.04, 0.68, 0.86),
        p
    );
}

float3 sampleLightMain(float p) {
    return blend4Bridge(
        float3(0.23, 0.51, 0.96),
        float3(0.06, 0.73, 0.51),
        float3(0.96, 0.62, 0.04),
        float3(0.66, 0.33, 0.97),
        float3(0.06, 0.65, 0.91),
        p
    );
}

float velvetCloud(float2 uv, float2 center, float2 radii, float angle) {
    float2 p = uv - center;
    float c = cos(angle);
    float s = sin(angle);
    float2 rp = float2(p.x * c - p.y * s, p.x * s + p.y * c) / radii;
    return exp(-dot(rp, rp));
}

half4 main(float2 fragCoord) {
    float2 res = max(iResolution, float2(1.0, 1.0));
    float2 uv = fragCoord / res;
    float t = iFlow;

    // 双阶液态星云 + 水面波纹域扭曲
    float2 q = float2(
        sin(uv.y * 2.6 - t * 0.62) * 0.075 + cos(uv.x * 2.2 - t * 0.46) * 0.048,
        cos(uv.x * 2.5 - t * 0.54) * 0.068 + sin(uv.y * 2.2 + t * 0.42) * 0.040
    );
    float2 wuv = uv + q;
    float2 r = float2(
        sin(wuv.y * 3.8 - t * 0.88 + q.x * 1.8) * 0.032,
        cos(wuv.x * 3.4 - t * 0.80 + q.y * 1.8) * 0.028
    );
    float2 fuv = wuv + r;

    // 色彩空间分布：从左上柔和斜向右下弥漫流淌
    float huePos = iHue - (fuv.x * 0.14 + fuv.y * 0.06);

    float brTop = mix(0.86, 1.16, 0.5 + 0.5 * sin(t * 0.92));
    float brSide = mix(0.82, 1.20, 0.5 + 0.5 * sin(t * 0.80 - 1.4));
    float brBot = mix(0.84, 1.15, 0.5 + 0.5 * sin(t * 0.74 - 2.6));
    float energyMul = mix(1.0, 1.35, iEnergy);
    float spread = mix(1.0, 1.12, iEnergy);

    // V3-A 立体丝绒星云构图（顶弧 + 右侧倾泻光瀑 + 左上呼应云 + 底部拱形柔托 + 克制中段）
    float2 cTop = float2(0.42 + 0.24 * sin(t * 0.52), 0.06 + 0.04 * cos(t * 0.68));
    float bTop = velvetCloud(fuv, cTop, float2(0.76, 0.25) * spread, -0.14 + 0.10 * sin(t * 0.4));

    float2 cRight = float2(0.92 + 0.10 * cos(t * 0.48), 0.31 + 0.11 * sin(t * 0.56 - 0.6));
    float bRight = velvetCloud(fuv, cRight, float2(0.54, 0.36) * spread, 0.28 - 0.08 * sin(t * 0.45));

    float2 cLeft = float2(0.06 + 0.14 * sin(t * 0.44 + 1.2), 0.24 + 0.08 * cos(t * 0.52));
    float bLeft = velvetCloud(fuv, cLeft, float2(0.44, 0.22) * spread, -0.26);

    float2 cBot = float2(0.50 + 0.22 * cos(t * 0.46 + 0.8), 0.98 + 0.03 * sin(t * 0.62));
    float bBot = velvetCloud(fuv, cBot, float2(0.68, 0.20) * spread, 0.06);

    float2 cMid = float2(0.56 + 0.32 * sin(t * 0.58 - 0.9), 0.57 + 0.08 * cos(t * 0.48));
    float bMid = velvetCloud(fuv, cMid, float2(0.62, 0.18) * spread, -0.22) * 0.22;

    // B方案水面微澜 × 柔和丝绸极光融合场（宽幅液态水光起伏，零竖条纹）
    float waterA = 0.5 + 0.5 * sin(fuv.x * 5.2 - t * 1.45 + sin(fuv.y * 3.8 - t * 0.78) * 1.05);
    float waterB = 0.5 + 0.5 * sin(fuv.x * 7.6 - fuv.y * 3.4 - t * 1.12 + cos(fuv.y * 3.0 + t * 0.55) * 0.85);
    waterB = waterB * waterB;
    float wave = (waterA - 0.5) * 0.30 + (waterB - 0.38) * 0.22;
    float waterShimmer = clamp(1.0 + wave, 0.72, 1.32);
    float cloudEnvelope = clamp(bTop * 0.80 + bRight * 0.78 + bLeft * 0.50 + bBot * 0.45, 0.0, 1.0);

    float3 baseCol = mix(iBaseTop, iBaseBottom, uv.y);
    float3 col;

    if (iIsDark > 0.5) {
        float3 colMain = sampleDarkMain(huePos);
        float3 colLead = sampleDarkMain(huePos + 0.08);

        // 斜向深黑夜空峡谷（保持 OLED 深邃黑底对比）
        float2 canyonD = (uv - float2(0.36, 0.60)) / float2(0.55, 0.26);
        float darkCanyon = 1.0 - 0.58 * exp(-dot(canyonD, canyonD));

        float3 raw =
            colMain * (bTop * 0.90 * brTop + bLeft * 0.54 * brSide + bMid * brSide + bBot * 0.60 * brBot) * waterShimmer +
            colLead * (bRight * 0.88 * brSide + bTop * 0.22 + bBot * 0.20) * (1.0 + wave * 0.75);

        float crest = max(wave, 0.0);
        raw += mix(colMain, float3(0.76, 0.98, 0.90), 0.20) * (crest * cloudEnvelope * 0.32);

        float core = clamp(bTop * 0.54 + bRight * 0.46 + bBot * 0.28, 0.0001, 1.0);
        raw += mix(colMain, float3(0.86, 0.98, 0.94), 0.18) * (pow(core, 2.4) * 0.22);

        raw *= darkCanyon * energyMul;
        float3 mapped = (float3(1.0) - exp(-raw * 0.95)) * mix(0.84, 0.94, iEnergy);
        col = baseCol + mapped;
    } else {
        float3 colMain = sampleLightMain(huePos);
        float3 colLead = sampleLightMain(huePos + 0.08);

        float topW = clamp((bTop * 0.46 + bRight * 0.42 + bLeft * 0.24) * mix(0.24, 0.38, iEnergy) * brTop * waterShimmer, 0.0, 0.42);
        float midW = clamp(bMid * mix(0.24, 0.38, iEnergy) * brSide, 0.0, 0.16);
        float botW = clamp(bBot * mix(0.18, 0.30, iEnergy) * brBot, 0.0, 0.28);
        float3 tint = mix(colMain, colLead, clamp(bRight / (bTop + bRight + bLeft + 0.001), 0.0, 1.0));
        col = mix(baseCol, tint, topW);
        col = mix(col, colLead, midW);
        col = mix(col, colMain, botW);
    }

    float dither = fract(sin(dot(fragCoord, float2(12.9898, 78.233))) * 43758.5453) - 0.5;
    col = clamp(col + dither * (1.3 / 255.0), 0.0, 1.0);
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
 * 独立背景极光叶节点：把 120Hz 原生帧时钟状态读取 100% 隔离在 Canvas 绘制回调内，
 * 前景页面树零重组、零无效重绘；彻底移除 16ms 人为截断，杜绝 120Hz 屏 2帧/3帧 跳帧抖动。
 */
@Composable
private fun AuroraShaderBackdrop(
    isDark: Boolean,
    baseTopColor: Color,
    baseBottomColor: Color,
    agslRenderer: AgslAuroraRenderer?,
    bgFlowState: State<Float>,
    bgHueState: State<Float>,
    bgBreathState: State<Float>,
    bgEnergyState: State<Float>
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val flow = bgFlowState.value
        val hue = bgHueState.value
        val breath = bgBreathState.value
        val energy = bgEnergyState.value

        if (agslRenderer != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val shader = agslRenderer.shader
            shader.setFloatUniform("iResolution", size.width, size.height)
            shader.setFloatUniform("iFlow", flow)
            shader.setFloatUniform("iHue", hue)
            shader.setFloatUniform("iEnergy", energy)
            shader.setFloatUniform("iIsDark", if (isDark) 1f else 0f)
            shader.setFloatUniform("iBaseTop", baseTopColor.red, baseTopColor.green, baseTopColor.blue)
            shader.setFloatUniform("iBaseBottom", baseBottomColor.red, baseBottomColor.green, baseBottomColor.blue)
            agslRenderer.paint.shader = shader
            drawContext.canvas.nativeCanvas.drawRect(0f, 0f, size.width, size.height, agslRenderer.paint)
        } else {
            // Android 8–12 同方向从左向右无跳变回退路径（sin² 边缘归零包络）
            val w = size.width
            val h = size.height
            val (cLeft, _, _) = sampleAuroraHuePalette(hue, isDark = isDark)
            val (cRight, _, _) = sampleAuroraHuePalette(hue - 0.18f, isDark = isDark)
            val breathMul = 0.88f + 0.24f * (0.5f + 0.5f * sin(breath))
            val topPhase = (0.10f + flow * 0.135f) % 1f
            val botPhase = (0.25f + flow * 0.125f) % 1f
            val topFade = sin(topPhase * Math.PI.toFloat()).let { it * it }
            val botFade = sin(botPhase * Math.PI.toFloat()).let { it * it }
            val topAlpha = (if (isDark) (0.54f + energy * 0.22f) else (0.24f + energy * 0.14f)) * breathMul * topFade
            val botAlpha = (if (isDark) (0.40f + energy * 0.16f) else (0.18f + energy * 0.10f)) * botFade
            val topX = (topPhase * 2.50f - 0.75f) * w
            val botX = (botPhase * 2.50f - 0.75f) * w
            val rTop = (w * 0.92f).coerceAtLeast(1f)
            val rRight = (w * 0.78f).coerceAtLeast(1f)
            val rBot = (w * 0.88f).coerceAtLeast(1f)

            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.00f to cLeft.copy(alpha = topAlpha.coerceIn(0f, 0.80f)),
                        0.50f to cLeft.copy(alpha = (topAlpha * 0.32f).coerceIn(0f, 0.45f)),
                        1.00f to Color.Transparent
                    ),
                    center = Offset(topX, h * 0.12f),
                    radius = rTop
                ),
                radius = rTop,
                center = Offset(topX, h * 0.12f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.00f to cRight.copy(alpha = (topAlpha * 0.78f).coerceIn(0f, 0.70f)),
                        0.52f to cRight.copy(alpha = (topAlpha * 0.26f).coerceIn(0f, 0.36f)),
                        1.00f to Color.Transparent
                    ),
                    center = Offset(w * 0.85f, h * 0.32f),
                    radius = rRight
                ),
                radius = rRight,
                center = Offset(w * 0.85f, h * 0.32f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.00f to cRight.copy(alpha = botAlpha.coerceIn(0f, 0.62f)),
                        0.54f to cLeft.copy(alpha = (botAlpha * 0.28f).coerceIn(0f, 0.32f)),
                        1.00f to Color.Transparent
                    ),
                    center = Offset(botX, h * 0.93f),
                    radius = rBot
                ),
                radius = rBot,
                center = Offset(botX, h * 0.93f)
            )
        }
    }
}

/**
 * 全局唯一单实例背景极光舞台（仅挂载于 MainActivity 最外层，切页不断层、零双倍过绘）
 * - Android 13+ (MagicOS 主力机)：AGSL 单 Pass 原生 VSync 零节流丝滑渲染，彻底消灭 120Hz 跳帧卡顿
 * - 正常待机如水面缓慢波动，AI 识别开始或聚焦状态时平滑提速至 2.65x，结束后 1.25s 温柔回归水面慢波
 * - 前景按钮图标按真实坐标严格同色，待机水面慢波态限频至 ~15fps（单步色相变化 <0.5%），活跃加速态 1:1 原生满刷，释放主线程与离屏 FBO 开销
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
    val cardFocusBoostState = remember { mutableStateOf(false) }
    val effectiveHighEnergy = auroraHighEnergy || dragBoostState.value || cardFocusBoostState.value
    val latestHighEnergy by rememberUpdatedState(effectiveHighEnergy && !reduceMotion)

    val bgFlowState = remember { mutableFloatStateOf(0.35f) }
    val bgHueState = remember { mutableFloatStateOf(0.04f) }
    val bgBreathState = remember { mutableFloatStateOf(0f) }
    val bgEnergyState = remember { mutableFloatStateOf(0f) }
    val iconPhaseState = remember { mutableFloatStateOf(0.04f) }
    val cardBreathState = remember { mutableFloatStateOf(0.5f) }
    val auroraAccentState = remember(tokens.isDark) {
        derivedStateOf {
            // 中央区域 (x=0.50, y=0.50) 对应色相：hue - 0.12 + 0.025 = hue - 0.095
            sampleAuroraHuePalette(iconPhaseState.floatValue - 0.095f, isDark = tokens.isDark).third
        }
    }

    val agslRenderer = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            tryCreateAgslAuroraRenderer()
        } else null
    }

    // 单一原生 VSync 帧时钟连续积分：彻底无毫秒截断（120Hz/144Hz/240Hz 满血零 Judder 抖动）
    LaunchedEffect(reduceMotion, agslRenderer != null) {
        if (reduceMotion) {
            bgFlowState.floatValue = 0.35f
            bgHueState.floatValue = 0.04f
            bgBreathState.floatValue = 0f
            bgEnergyState.floatValue = 0f
            iconPhaseState.floatValue = 0.04f
            cardBreathState.floatValue = 0.5f
            return@LaunchedEffect
        }
        val useAgsl = agslRenderer != null
        var lastFrameNanos = 0L
        var frameIndex = 0L
        var fgSyncAcc = 0f
        var flowAcc = bgFlowState.floatValue
        var hueAcc = bgHueState.floatValue
        var breathAcc = bgBreathState.floatValue
        var energyAcc = bgEnergyState.floatValue
        val twoPi = (2.0 * Math.PI).toFloat()

        while (true) {
            withFrameNanos { frameNanos ->
                if (lastFrameNanos == 0L) {
                    lastFrameNanos = frameNanos
                } else {
                    val dtSec = ((frameNanos - lastFrameNanos).coerceIn(0L, 50_000_000L)) / 1_000_000_000f
                    lastFrameNanos = frameNanos
                    frameIndex++

                    // 加速快响应 (~0.5s)，结束平滑温柔回归水面慢波 (~1.25s)
                    val targetE = if (latestHighEnergy) 1f else 0f
                    val rate = if (targetE > energyAcc) 4.2f else 1.75f
                    energyAcc += (targetE - energyAcc) * (dtSec * rate).coerceAtMost(1f)

                    // B方案丝绒水波待机节奏（11.5s/周）<-> AI 识别/聚焦 2.40x 平滑提速
                    val speedMul = 1f + energyAcc * 1.40f
                    flowAcc += dtSec * 1.15f * speedMul
                    hueAcc = (hueAcc + dtSec * (1f / 11.5f) * speedMul) % 1f
                    breathAcc = (breathAcc + dtSec * (twoPi / 2.3f) * (1f + energyAcc * 0.65f)) % twoPi

                    // AGSL 每帧严格锁定系统原生最高 VSync（120Hz->120fps / 144Hz->144fps 无上限零抖动）
                    if (useAgsl || (frameIndex and 1L) == 0L) {
                        bgFlowState.floatValue = flowAcc
                        bgHueState.floatValue = hueAcc
                        bgBreathState.floatValue = breathAcc
                        bgEnergyState.floatValue = energyAcc
                    }
                    // 前景图标与卡片同步：活跃加速态 1:1 原生满刷，待机水面慢波态限频至 ~15fps（单步色相变化 <0.5%，降 75% 待机前景 FBO 重绘）
                    fgSyncAcc += dtSec
                    if (energyAcc > 0.08f || fgSyncAcc >= 0.066f) {
                        fgSyncAcc = 0f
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
        AuroraShaderBackdrop(
            isDark = tokens.isDark,
            baseTopColor = baseTopColor,
            baseBottomColor = baseBottomColor,
            agslRenderer = agslRenderer,
            bgFlowState = bgFlowState,
            bgHueState = bgHueState,
            bgBreathState = bgBreathState,
            bgEnergyState = bgEnergyState
        )

        CompositionLocalProvider(
            LocalContentColor provides tokens.textPrimary,
            LocalAuroraAccentState provides auroraAccentState,
            LocalAuroraPhaseState provides iconPhaseState,
            LocalAuroraBreathState provides cardBreathState,
            LocalAuroraInteractionBoost provides dragBoostState,
            LocalAuroraCardFocusBoost provides cardFocusBoostState
        ) {
            content()
        }
    }
}

/**
 * CONCEPT D 极简液态星芒图标（透明极光直填版）：
 * - 修长利落、星腰柔凹的 4 角星芒剪影，复刻 D 方案的高级珠宝比例与外溢柔辉
 * - 仅在 Canvas 绘制阶段读取 LocalAuroraPhaseState，零重组实时填充当前位置的极光背景光谱渐变
 */
@Composable
fun GeminiFourPointStarIcon(
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    auroraPhaseOffset: Float = -0.17f
) {
    val tokens = LocalTaskBrainTokens.current
    val phaseState = LocalAuroraPhaseState.current
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = minOf(w, h) * 0.49f
        // CONCEPT D 精致修长星芒比例（利落微圆尖端 + 柔顺收腰弧度）
        val tip = r * 0.042f
        val ctrl = r * 0.245f

        val starPath = Path().apply {
            moveTo(cx - tip, cy - r + tip * 1.4f)
            quadraticTo(cx, cy - r - tip * 0.2f, cx + tip, cy - r + tip * 1.4f)
            cubicTo(cx + ctrl * 0.52f, cy - ctrl, cx + ctrl, cy - ctrl * 0.52f, cx + r - tip * 1.4f, cy - tip)
            quadraticTo(cx + r + tip * 0.2f, cy, cx + r - tip * 1.4f, cy + tip)
            cubicTo(cx + ctrl, cy + ctrl * 0.52f, cx + ctrl * 0.52f, cy + ctrl, cx + tip, cy + r - tip * 1.4f)
            quadraticTo(cx, cy + r + tip * 0.2f, cx - tip, cy + r - tip * 1.4f)
            cubicTo(cx - ctrl * 0.52f, cy + ctrl, cx - ctrl, cy + ctrl * 0.52f, cx - r + tip * 1.4f, cy + tip)
            quadraticTo(cx - r - tip * 0.2f, cy, cx - r + tip * 1.4f, cy - tip)
            cubicTo(cx - ctrl, cy - ctrl * 0.52f, cx - ctrl * 0.52f, cy - ctrl, cx - tip, cy - r + tip * 1.4f)
            close()
        }

        val livePhase = phaseState.value + auroraPhaseOffset
        val grad = sampleAuroraIconGradient(livePhase, isDark = tokens.isDark)
        val (bgPrimary, _, bgCore) = sampleAuroraHuePalette(livePhase, isDark = tokens.isDark)
        val cTopLeft = if (tokens.isDark) lerp(grad[0], Color.White, 0.22f) else grad[0]
        val cMid = if (tokens.isDark) lerp(grad[1], bgCore, 0.35f) else grad[1]
        val cBottomRight = if (tokens.isDark) lerp(grad[2], bgPrimary, 0.28f) else grad[2]

        // 1. CONCEPT D 同色极光柔光外晕（星芒背后淡淡发光）
        val haloRadius = (r * 1.28f).coerceAtLeast(1f)
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.00f to grad[0].copy(alpha = if (tokens.isDark) 0.30f else 0.16f),
                    0.55f to grad[1].copy(alpha = if (tokens.isDark) 0.10f else 0.05f),
                    1.00f to Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = haloRadius
            ),
            radius = haloRadius,
            center = Offset(cx, cy)
        )

        // 2. 星芒本体：直接填充与当前位置同源的实时极光渐变色
        drawPath(
            path = starPath,
            brush = Brush.linearGradient(
                colors = listOf(cTopLeft, cMid, cBottomRight),
                start = Offset(cx - r * 0.85f, cy - r * 0.85f),
                end = Offset(cx + r * 0.85f, cy + r * 0.85f)
            )
        )

        // 3. 星心微珠光立体高光（复刻 D 方案通透宝石中心质感，无死白）
        drawPath(
            path = starPath,
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.00f to Color.White.copy(alpha = if (tokens.isDark) 0.34f else 0.24f),
                    0.52f to grad[0].copy(alpha = 0.08f),
                    1.00f to Color.Transparent
                ),
                center = Offset(cx - r * 0.08f, cy - r * 0.08f),
                radius = (r * 0.72f).coerceAtLeast(1f)
            )
        )
    }
}

/**
 * 权重键「待确认」极光流光带：径向光场拟合环层
 * - OutsetsDp：相对键帽顶面边缘的外扩偏移（负值 = 面内缩进）
 * - Weights：该环描边（宽 1.3dp）在加色叠加时的强度；对「热芯 σ0.8dp + 外晕 σ2.9dp（内侧 σ1.05dp）」高斯光场做非负最小二乘拟合得到
 * 16 环同心描边叠加即可逼近连续高斯径向衰减，无需高斯模糊 / RenderNode 阴影
 */
private val KeycapAuroraRingOutsetsDp = floatArrayOf(
    -1.2f, -0.8f, -0.4f, 0f, 0.4f, 0.8f, 1.2f, 1.6f,
    2.0f, 2.4f, 2.8f, 3.2f, 3.6f, 4.0f, 4.4f, 5.4f
)
private val KeycapAuroraRingWeights = floatArrayOf(
    0.056f, 0.226f, 0.509f, 0.655f, 0.507f, 0.271f, 0.197f, 0.194f,
    0.149f, 0.110f, 0.096f, 0.071f, 0.045f, 0.034f, 0.024f, 0.040f
)

/**
 * 低矮透光薄膜键盘式键帽（Apple Magic Keyboard / 剪刀脚风格）+ 右下方 3D 透视
 * - 右缘与底缘绘制 ~2.5dp 纤薄斜切透光玻璃厚度，左缘与上缘 1px 细镜面高光
 * - 亮度收敛：常态烟熏透光边沿 ~18-22% alpha；专注态柔光 ~28-35% alpha
 * - 强制等宽数字（tnum），严禁任何说明书式文字标签（也不弹文字气泡：状态只靠设计语言表达）
 * - 三态物理反馈：
 *   1) 常态：瓷白 PBT 键帽抬起
 *   2) 单击待确认（1.8s 窗口，自动复位）：转奶黄瓷 + 下压 1.1dp + 轻震
 *      + 一条极光流光带绕键帽顶面边缘顺时针整整一圈（位置 = 已过时间，绕完即窗口关闭复位）
 *   3) 双击命中紧急专注：薄荷青瓷釉 + 锁定压入 + 强震
 * - 独立消费点击事件：单击绝不触发卡片展开/收起
 */
@Composable
private fun TranslucentKeycapScore(
    weight: Int,
    status: String = TaskStatus.TODO,
    isTempFocus: Boolean,
    onDoubleTap: (() -> Unit)?,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    // 焦点聚光卡恒为深色玻璃底，即便在浅色主题下键帽也应沿用深色卡配色（避免在白键帽底下垫浅色晕）
    onDarkCard: Boolean = false
) {
    val tokens = LocalTaskBrainTokens.current
    val view = LocalView.current
    val isDark = tokens.isDark
    // 实时背景极光相位：待确认光弧直接取同源流光色（只在 Canvas 绘制相位读取，零重组）
    val auroraPhaseState = LocalAuroraPhaseState.current
    // 键帽底色按「所在卡面」取色：列表行跟随主题（浅色卡用冰瓷白浅色版），深色卡 / 焦点聚光卡用原稿配色
    val lightKeycap = !isDark && !onDarkCard

    var isArmed by remember { mutableStateOf(false) }
    // 蓄力待确认窗口（1.8s）剩余进度 1→0：驱动键帽自身的「待确认」光弧，
    // 纯设计语言表达「再点一下」，不再弹出任何文字气泡（不受字号缩放 / 宽度约束影响）
    val armRemain = remember { Animatable(0f) }
    LaunchedEffect(isArmed) {
        if (isArmed) {
            armRemain.snapTo(1f)
            armRemain.animateTo(0f, animationSpec = tween(durationMillis = 1_800, easing = LinearEasing))
            isArmed = false
        } else {
            armRemain.snapTo(0f)
        }
    }

    // 瓷白 PBT 键帽（柔化版）：14dp 大圆角、无闭合硬描边、上左渐隐柔光倒角、瓷白/青瓷釉配色、21sp 加粗刻字
    val targetPressDp = when {
        isTempFocus -> 2.0.dp
        isArmed -> 1.1.dp
        else -> 0.dp
    }
    val pressOffset by animateDpAsState(
        targetValue = targetPressDp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 520f),
        label = "keycapPress"
    )
    val keyW = 54.dp
    val keyH = 38.dp
    val skirtRestDp = 3.dp
    val topMarginDp = 2.dp
    val boxW = 58.dp
    val boxH = 54.dp
    val cornerDp = 14.dp

    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .zIndex(if (isArmed) 3f else 0f)
            .size(width = boxW, height = boxH)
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
            val faceW = keyW.toPx()
            val faceH = keyH.toPx()
            val faceLeft = (size.width - faceW) / 2f
            val faceTopY = topMarginDp.toPx() + pressOffset.toPx()
            val visSkirtPx = (skirtRestDp.toPx() - pressOffset.toPx()).coerceAtLeast(1f)
            val r = cornerDp.toPx()

            // 1. 柔和椭圆落影（径向渐变圆横向拉伸，零硬边零模糊伪影）
            //    - 深色卡：46dp 宽落影（与预览稿一致），暗底上几乎不可见、只作接地
            //    - 浅色卡：加大并压低不透明度，成为贴地柔影，白卡上不再出现一坨深色污点
            val shadowCenter = Offset(size.width / 2f, topMarginDp.toPx() + skirtRestDp.toPx() + faceH + 0.75.dp.toPx())
            val shadowRy = (if (lightKeycap) 3.6.dp else 3.dp).toPx()
            val shadowRx = (if (lightKeycap) 23.5.dp else 23.dp).toPx()
            val shadowPeak = if (lightKeycap) 0.16f else 0.30f
            scale(scaleX = shadowRx / shadowRy, scaleY = 1f, pivot = shadowCenter) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.00f to Color.Black.copy(alpha = shadowPeak),
                            0.55f to Color.Black.copy(alpha = shadowPeak * 0.45f),
                            1.00f to Color.Transparent
                        ),
                        center = shadowCenter,
                        radius = shadowRy
                    ),
                    radius = shadowRy,
                    center = shadowCenter
                )
            }

            // 1b. 浅色白卡上的冷调环境微晕：用径向渐变“柔光垫”把冰瓷白键帽从白卡上托出来，
            //     补足白底上缺失的轮廓与接地感（深色卡 / 焦点深色聚光卡不需要）
            if (lightKeycap) {
                val haloCenter = Offset(size.width / 2f, topMarginDp.toPx() + faceH / 2f + 1.2.dp.toPx())
                val haloRy = 29.dp.toPx()
                val haloRx = 33.dp.toPx()
                val haloColor = Color(0xFF1E3A5F)
                scale(scaleX = haloRx / haloRy, scaleY = 1f, pivot = haloCenter) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.00f to haloColor.copy(alpha = 0.11f),
                                0.55f to haloColor.copy(alpha = 0.086f),
                                0.85f to haloColor.copy(alpha = 0.028f),
                                1.00f to Color.Transparent
                            ),
                            center = haloCenter,
                            radius = haloRy
                        ),
                        radius = haloRy,
                        center = haloCenter
                    )
                }
            }

            // 配色（常态瓷白 PBT / 单击预备温润奶黄瓷 / 双击锁定薄荷青瓷釉）
            val f0: Color
            val f1: Color
            val f2: Color
            val sk0: Color
            val sk1: Color
            val sk2: Color
            val bevAlpha: Float
            if (isTempFocus) {
                f0 = Color(0xFFA7F3EA); f1 = Color(0xFF7CEBDB); f2 = Color(0xFF5EE0CC)
                sk0 = Color(0xFF35A897); sk1 = Color(0xFF58CDB8); sk2 = Color(0xFF8FEEDA)
                bevAlpha = 0.72f
            } else if (isArmed) {
                f0 = Color(0xFFFFFAEB); f1 = Color(0xFFFDEBB6); f2 = Color(0xFFF9DA8C)
                sk0 = Color(0xFFD4B871); sk1 = Color(0xFFEBD08C); sk2 = Color(0xFFF9E7B0)
                bevAlpha = 0.88f
            } else if (lightKeycap) {
                // 浅色白卡上的冰瓷白：顶面更冷更亮，侧壁改浅雾蓝灰，避免深灰金属托在白卡上显脏
                f0 = Color(0xFFFFFFFF); f1 = Color(0xFFEEF4FB); f2 = Color(0xFFD3E1F2)
                sk0 = Color(0xFFA9BDD6); sk1 = Color(0xFFC3D3E6); sk2 = Color(0xFFE2EBF5)
                bevAlpha = 0.95f
            } else {
                // 深色卡 / 焦点深色聚光卡上的瓷白 PBT（原稿配色）
                f0 = Color(0xFFFCFDFE); f1 = Color(0xFFF2F5FA); f2 = Color(0xFFE3E9F2)
                sk0 = Color(0xFF9BA8BC); sk1 = Color(0xFFB6C2D3); sk2 = Color(0xFFD4DCE8)
                bevAlpha = 0.90f
            }

            // 2. 一体拉伸金属侧壁（与顶面同宽同圆角，底缘固定不动，按压时侧壁被压薄；三段软渐变模拟圆边受光，无硬线）
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(0.00f to sk0, 0.48f to sk1, 1.00f to sk2),
                    startY = faceTopY,
                    endY = faceTopY + faceH + visSkirtPx
                ),
                topLeft = Offset(faceLeft, faceTopY),
                size = androidx.compose.ui.geometry.Size(faceW, faceH + visSkirtPx),
                cornerRadius = CornerRadius(r, r)
            )

            // 3. 金属顶面 + 内凹柔光
            drawRoundRect(
                brush = Brush.linearGradient(
                    colorStops = arrayOf(0.00f to f0, 0.42f to f1, 1.00f to f2),
                    start = Offset(faceLeft + faceW * 0.2f, faceTopY),
                    end = Offset(faceLeft + faceW * 0.75f, faceTopY + faceH)
                ),
                topLeft = Offset(faceLeft, faceTopY),
                size = androidx.compose.ui.geometry.Size(faceW, faceH),
                cornerRadius = CornerRadius(r, r)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to Color.White.copy(alpha = 0.42f),
                        0.35f to Color.Transparent,
                        0.80f to Color.Transparent,
                        1.00f to if (lightKeycap) Color(0xFF64748B).copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.035f)
                    ),
                    startY = faceTopY,
                    endY = faceTopY + faceH
                ),
                topLeft = Offset(faceLeft, faceTopY),
                size = androidx.compose.ui.geometry.Size(faceW, faceH),
                cornerRadius = CornerRadius(r, r)
            )

            // 4. 柔光渐隐倒角（仅上左受光，向右下自然渐隐至全透明，无闭合生硬白框）
            val bevInset = 0.45.dp.toPx()
            drawRoundRect(
                brush = Brush.linearGradient(
                    colorStops = arrayOf(
                        0.00f to Color.White.copy(alpha = bevAlpha),
                        0.32f to Color.White.copy(alpha = bevAlpha * 0.42f),
                        0.65f to Color.White.copy(alpha = 0.05f),
                        1.00f to Color.Transparent
                    ),
                    start = Offset(faceLeft, faceTopY),
                    end = Offset(faceLeft + faceW * 0.85f, faceTopY + faceH)
                ),
                topLeft = Offset(faceLeft + bevInset, faceTopY + bevInset),
                size = androidx.compose.ui.geometry.Size(faceW - bevInset * 2f, faceH - bevInset * 2f),
                cornerRadius = CornerRadius(r - bevInset, r - bevInset),
                style = Stroke(width = 0.9.dp.toPx())
            )

            // 5. 蓄力「待确认」极光流光带（纯设计语言，取代文字气泡，不受字号 / 宽度约束影响）
            //    - 质感直接对齐背景极光：同一时刻只用单一主色相（主色/亮芯 5:5）+ 沿弧缓慢色相漂移、
            //      高斯软包络拖尾、加色合成后高光自然烧白（与 AGSL 极光同款 1-exp(-raw) 色调映射），
            //      不再有高饱和彩虹硬切段、硬边外圈
            //    - 单击后 1.8s 窗口内，一条极光光带绕键帽顶面边缘顺时针整整一圈（位置 = 已过时间，绕完即关闭复位）：
            //      · 角度包络：前缘陡（σ=0.030 圈）、拖尾长（σ=0.17 圈），像极光丝绒拖尾
            //      · 径向光场：16 环同心圆角矩形描边叠出高斯径向衰减（热芯 0.8dp + 外晕 2.9dp），
            //        全部共用同一个 sweep 渐变刷，零高斯模糊、零 RenderNode 阴影
            //      · 颜色：sampleAuroraHuePalette(keyPhase + Δ×0.26)，按键在背景相位上再叠 1.1 圈/秒推进
            //    - 深色卡 / 深色聚光卡用 BlendMode.Plus 加色（亮部自然烧白）；浅色卡改用 SrcOver 淡彩
            //    - 光带相位、包络、颜色全部在绘制相位求值，零重组
            val armedRemain = armRemain.value
            if (armedRemain > 0.002f) {
                val elapsedSec = (1f - armedRemain) * 1.8f
                // 窗口首尾各留极短淡入 / 淡出，避免切换瞬间硬跳
                val bandFade = minOf(1f, elapsedSec / 0.05f, armedRemain / 0.10f).coerceIn(0f, 1f)
                if (bandFade > 0.01f) {
                    // 背景极光待机 1/11.5 圈/秒；按键流光在此基础上再叠 1.1 圈/秒的推进，明显更快
                    val keyPhase = auroraPhaseState.value + elapsedSec * 1.1f
                    // 光带中心沿顶面边缘顺时针扫行：从 12 点方向起步，1.8s 恰好绕满一圈
                    val bandPhi = (0.75f + (1f - armedRemain)) % 1f
                    val arcCenter = Offset(faceLeft + faceW / 2f, faceTopY + faceH / 2f)
                    val stops = 40
                    val glowColors = List(stops + 1) { i ->
                        val phi = i / stops.toFloat()
                        var dPhi = phi - bandPhi
                        dPhi -= dPhi.roundToInt()
                        val sigma = if (dPhi > 0f) 0.030f else 0.17f
                        val q = dPhi / sigma
                        val envelope = exp(-(q * q)).toFloat() * bandFade
                        val palette = sampleAuroraHuePalette(keyPhase + dPhi * 0.26f, isDark = isDark)
                        Color(
                            red = (palette.first.red + palette.third.red) * 0.5f,
                            green = (palette.first.green + palette.third.green) * 0.5f,
                            blue = (palette.first.blue + palette.third.blue) * 0.5f,
                            alpha = envelope.coerceIn(0f, 1f)
                        )
                    }
                    val sweep = Brush.sweepGradient(glowColors, arcCenter)
                    val additive = !lightKeycap
                    val gain = if (additive) 1.30f else 0.34f
                    val blend = if (additive) BlendMode.Plus else BlendMode.SrcOver
                    for (i in KeycapAuroraRingOutsetsDp.indices) {
                        val c = KeycapAuroraRingOutsetsDp[i].dp.toPx()
                        drawRoundRect(
                            brush = sweep,
                            topLeft = Offset(faceLeft - c, faceTopY - c),
                            size = androidx.compose.ui.geometry.Size(faceW + c * 2f, faceH + c * 2f),
                            cornerRadius = CornerRadius(r + c, r + c),
                            style = Stroke(width = 1.3.dp.toPx()),
                            alpha = (KeycapAuroraRingWeights[i] * gain).coerceIn(0f, 1f),
                            blendMode = blend
                        )
                    }
                }
            }
        }

        // 键帽顶面放大刻字（21sp Bold，与 Canvas 顶面共用完全相同的 topMargin + pressOffset 位移）
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = topMarginDp + pressOffset)
                .size(width = keyW, height = keyH),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$weight",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 21.sp,
                    lineHeight = 21.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                    fontFeatureSettings = "tnum"
                ),
                color = when {
                    status == TaskStatus.DONE -> tokens.semanticGreen
                    isTempFocus -> Color(0xFF0F766E)
                    isArmed -> Color(0xFF92400E)
                    else -> Color(0xFF1E293B)
                },
                maxLines = 1,
                softWrap = false
            )
        }

        // 锁定态常驻微注（固定槽位零跳动）
        if (isTempFocus) {
            Text(
                text = "专注中",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.5.sp,
                    lineHeight = 10.sp,
                    letterSpacing = 0.5.sp
                ),
                fontWeight = FontWeight.Medium,
                color = if (isDark) Color(0xFF5EEAD4).copy(alpha = 0.92f) else Color(0xFF0D9488),
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = 44.2.dp)
            )
        }

        // 单击第一下的提示不再用文字气泡（字号缩放 / 键帽槽宽度都会影响排版），
        // 改由键帽自身的「待确认」光弧 + 奶黄瓷变色 + 下压 + 触感这套设计语言承担（见上方 5）。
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

/** 精工微渐变超椭圆图标锚点 */
@Composable
fun ObsidianIconSquircle(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp
) {
    val tokens = LocalTaskBrainTokens.current
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .drawBehind {
                drawRect(tint.copy(alpha = if (tokens.isDark) 0.16f else 0.11f))
            },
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

/** 顶部 3D 冰瓷白 / 深海玻璃圆角方瓷砖按钮（按所在画面坐标同步极光色相） */
@Composable
fun ObsidianGlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    enabled: Boolean = true,
    auroraPhaseOffset: Float = -0.18f
) {
    val tokens = LocalTaskBrainTokens.current
    Box(
        modifier = modifier
            .size(42.dp)
            .bounceClick(enabled = enabled, onClick = onClick)
            .auroraSquircleTileSurface(
                cornerRadius = 11.dp,
                tokens = tokens,
                elevation = if (tokens.isDark) 8.dp else 10.dp,
                auroraPhaseOffset = auroraPhaseOffset
            ),
        contentAlignment = Alignment.Center
    ) {
        AuroraReactiveIcon(
            imageVector = icon,
            contentDescription = contentDescription,
            baseTint = tint,
            enabled = enabled,
            auroraPhaseOffset = auroraPhaseOffset,
            modifier = Modifier.size(24.dp)
        )
    }
}

/**
 * 轻量无硬框液态水滴分段切换器（清单 / 日历）
 * - 切换滑行中按速度液滴拉丝，触壁时自动触发体积守恒液态挤压回弹，杜绝越界硬裁切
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
    val reduceMotion = LocalReduceMotion.current
    val count = labels.size.coerceAtLeast(1)
    val maxIdx = (count - 1).toFloat()
    val slidePos = remember { Animatable(selectedIndex.toFloat().coerceIn(0f, maxIdx)) }

    LaunchedEffect(selectedIndex) {
        val target = selectedIndex.toFloat().coerceIn(0f, maxIdx)
        if (reduceMotion) {
            slidePos.snapTo(target)
        } else {
            slidePos.animateTo(
                targetValue = target,
                animationSpec = spring(dampingRatio = 0.56f, stiffness = 430f)
            )
        }
    }

    Box(
        modifier = modifier
            .height(38.dp)
            .graphicsLayer {
                if (!reduceMotion) {
                    val p = slidePos.value
                    val leftOver = (-p).coerceIn(0f, 0.35f)
                    val rightOver = (p - maxIdx).coerceIn(0f, 0.35f)
                    val edgeHit = maxOf(leftOver, rightOver)
                    translationX = (rightOver - leftOver) * 6.dp.toPx()
                    scaleX = 1f - edgeHit * 0.04f
                    scaleY = 1f + edgeHit * 0.05f
                }
            }
            .clip(RoundedCornerShape(999.dp))
            .background(tokens.pillTrack.copy(alpha = if (tokens.isDark) 0.78f else 0.85f))
            .padding(3.dp)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val segmentWidth = maxWidth / count.toFloat()
            val segmentWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f) / count.toFloat()

            Box(
                modifier = Modifier
                    .graphicsLayer {
                        val p = slidePos.value
                        val clamped = p.coerceIn(0f, maxIdx)
                        val leftOver = (-p).coerceIn(0f, 0.40f)
                        val rightOver = (p - maxIdx).coerceIn(0f, 0.40f)
                        translationX = clamped * segmentWidthPx
                        if (!reduceMotion) {
                            when {
                                leftOver > 0.001f -> {
                                    transformOrigin = TransformOrigin(0f, 0.5f)
                                    scaleX = (1f - leftOver * 0.38f).coerceAtLeast(0.80f)
                                    scaleY = (1f + leftOver * 0.22f).coerceAtMost(1.12f)
                                }
                                rightOver > 0.001f -> {
                                    transformOrigin = TransformOrigin(1f, 0.5f)
                                    scaleX = (1f - rightOver * 0.38f).coerceAtLeast(0.80f)
                                    scaleY = (1f + rightOver * 0.22f).coerceAtMost(1.12f)
                                }
                                else -> {
                                    val velStretch = (kotlin.math.abs(slidePos.velocity) * 0.015f).coerceIn(0f, 0.14f)
                                    transformOrigin = TransformOrigin.Center
                                    scaleX = 1f + velStretch
                                    scaleY = 1f - velStretch * 0.52f
                                }
                            }
                        }
                    }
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
                    val labelColor by animateColorAsState(
                        targetValue = if (active) tokens.textPrimary else tokens.textSecondary,
                        animationSpec = tween(durationMillis = TaskBrainMotion.PRESS_MS, easing = TaskBrainMotion.EaseOut),
                        label = "segLabelColor_$idx"
                    )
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
                            color = labelColor,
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
    enableLeftSwipe: Boolean = enableRightSwipe,
    flyOutOnDefer: Boolean = enableRightSwipe,
    todayLeftSwipeAction: TodayLeftSwipeAction = TodayLeftSwipeAction.DISABLED,
    leftSwipeWheelEnabled: Boolean = true,
    leftSwipeWheelSlots: List<TodayLeftSwipeAction> = TodayLeftSwipeAction.DEFAULT_WHEEL_SLOTS,
    onTodayLeftSwipeAction: ((TodayLeftSwipeAction) -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalTaskBrainTokens.current
    val auroraState = LocalAuroraAccentState.current
    val breathState = LocalAuroraBreathState.current
    val reduceMotion = rememberReduceMotion()
    val view = LocalView.current
    val task = item.task
    val smartLabel = remember(timezone) { TimeUtils.computeSmartSnooze(timezone).first }

    // 仅在此刻专注态启用原生满刷呼吸相位，并推迟到 drawBehind 阶段读取，常态 0 开销、高刷零阶梯
    val focusPulseState: State<Float>? = if (isTempFocusMode && !reduceMotion) {
        rememberInfiniteTransition(label = "spotlightFocusPulse").animateFloat(
            initialValue = 0.22f,
            targetValue = 0.42f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "spotlightEdgeBreath"
        )
    } else null

    val focusAlphaState = animateFloatAsState(
        targetValue = if (isDimmed) 0.58f else 1f,
        animationSpec = tween(durationMillis = TaskBrainMotion.MICRO_MS, easing = TaskBrainMotion.EaseOut),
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
    var lastSpotlightTapMillis by remember(task.id) { mutableLongStateOf(0L) }
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val swipeOffsetX = remember(task.id) { Animatable(0f) }
    val tearAlpha = remember(task.id) { Animatable(1f) }
    val cardWidthPx = remember(task.id) { mutableFloatStateOf(0f) }
    val isDraggingSwipe = remember(task.id) { mutableStateOf(false) }
    val dragVisualX = remember(task.id) { mutableFloatStateOf(0f) }
    val swipeThresholdPx = with(density) { 96.dp.toPx() }
    // 右滑完成判定线：卡片视觉位移需达 140dp（手指约半屏行程，须穿过橡皮筋段才够得到），防止轻扫误触完成
    val swipeCommitPx = with(density) { 140.dp.toPx() }
    val wheelEngagePx = with(density) { 42.dp.toPx() }
    val wheelMaxPullPx = with(density) { 112.dp.toPx() }
    val wheelVerticalStepPx = with(density) { 22.dp.toPx() }
    var isSwipingDone by remember(task.id) { mutableStateOf(false) }
    var triggeredThresholdHaptic by remember(task.id) { mutableStateOf(false) }
    var activeWheelSlot by remember(task.id) { mutableIntStateOf(-1) }
    // 左滑到底的取消态：拉过 linear 段末端进入橡皮筋区即取消，松手不执行任何动作
    var wheelCancelArmed by remember(task.id) { mutableStateOf(false) }
    val wheelCancelHysteresisPx = with(density) { 10.dp.toPx() }
    val wheelSlots = remember(leftSwipeWheelSlots) {
        if (leftSwipeWheelSlots.size == 3) leftSwipeWheelSlots else TodayLeftSwipeAction.DEFAULT_WHEEL_SLOTS
    }
    val latestOnDone by rememberUpdatedState(onDone)
    val latestFlyOutOnDefer by rememberUpdatedState(flyOutOnDefer)
    val latestOnTodayLeftSwipeAction by rememberUpdatedState(onTodayLeftSwipeAction)
    val latestWheelSlots by rememberUpdatedState(wheelSlots)
    val useWheel = leftSwipeWheelEnabled && onTodayLeftSwipeAction != null
    val canLeftSwipe = enableLeftSwipe && (useWheel || (todayLeftSwipeAction != TodayLeftSwipeAction.DISABLED && onTodayLeftSwipeAction != null))
    val leftSwipeAccent = leftSwipeActionAccent(todayLeftSwipeAction, tokens)
    val leftSwipeIcon = leftSwipeActionIcon(todayLeftSwipeAction)

    fun currentSwipeX(): Float = if (isDraggingSwipe.value) dragVisualX.floatValue else swipeOffsetX.value

    val wheelTiltDegState = animateFloatAsState(
        targetValue = if (reduceMotion) 0f else when (activeWheelSlot) {
            0 -> -2.4f
            2 -> 2.4f
            else -> 0f
        },
        animationSpec = spring(dampingRatio = 0.56f, stiffness = 460f),
        label = "spotWheelTilt"
    )
    val wheelShiftYState = animateFloatAsState(
        targetValue = if (reduceMotion) 0f else when (activeWheelSlot) {
            0 -> with(density) { -6.dp.toPx() }
            2 -> with(density) { 6.dp.toPx() }
            else -> 0f
        },
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 460f),
        label = "spotWheelShiftY"
    )

    val swipeBackdropMode by remember(task.id) {
        derivedStateOf {
            val sx = currentSwipeX()
            when {
                sx > 16f -> 1
                sx < -16f -> -1
                else -> 0
            }
        }
    }
    val pastRightThreshold by remember(task.id, swipeCommitPx) {
        derivedStateOf { currentSwipeX() >= swipeCommitPx }
    }
    val pastLeftThreshold by remember(task.id, swipeThresholdPx) {
        derivedStateOf { -currentSwipeX() >= swipeThresholdPx }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .zIndex(if (activeWheelSlot >= 0 || swipeBackdropMode == -1) 14f else if (isFocused) 2f else 0f)
    ) {
        if (swipeBackdropMode == 1) {
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(22.dp))
                    .drawBehind {
                        val ratio = (currentSwipeX() / swipeThresholdPx).coerceIn(0.14f, 0.30f)
                        drawRect(color = tokens.semanticGreen, alpha = ratio)
                    }
                    .padding(start = 22.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.Check, null, tint = tokens.semanticGreen, modifier = Modifier.size(18.dp))
                Text(
                    text = if (pastRightThreshold) "松手完成" else "右滑完成",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.semanticGreen
                )
            }
        } else if (canLeftSwipe && swipeBackdropMode == -1) {
            if (useWheel) {
                LeftSwipeThumbWheelOverlay(
                    slots = wheelSlots,
                    activeSlotIndex = activeWheelSlot,
                    cancelArmed = wheelCancelArmed,
                    progressProvider = { ((-currentSwipeX() - 16f) / (wheelMaxPullPx * 0.72f)).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 4.dp)
                )
            } else {
                Row(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(22.dp))
                        .drawBehind {
                            val ratio = (-currentSwipeX() / swipeThresholdPx).coerceIn(0.14f, 0.30f)
                            drawRect(color = leftSwipeAccent, alpha = ratio)
                        }
                        .padding(end = 22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)
                ) {
                    Text(
                        text = if (pastLeftThreshold) todayLeftSwipeAction.releaseHint else todayLeftSwipeAction.swipeHint,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = leftSwipeAccent
                    )
                    Icon(leftSwipeIcon, null, tint = leftSwipeAccent, modifier = Modifier.size(18.dp))
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    cardWidthPx.floatValue = size.width
                    val sx = currentSwipeX()
                    translationX = sx
                    translationY = if (reduceMotion) 0f else wheelShiftYState.value
                    rotationZ = if (reduceMotion) 0f else if (useWheel && sx < 0f) {
                        wheelTiltDegState.value + (sx / 190f).coerceIn(-1.2f, 0f)
                    } else {
                        (sx / 130f).coerceIn(-3.2f, 3.2f)
                    }
                    alpha = tearAlpha.value * focusAlphaState.value
                }
                .then(
                    if (enableRightSwipe || canLeftSwipe) {
                        Modifier.pointerInput(task.id, isSwipingDone, enableRightSwipe, canLeftSwipe, useWheel, todayLeftSwipeAction) {
                            val velocityTracker = VelocityTracker()
                            val deadZonePx = with(density) { 10.dp.toPx() }
                            // 越界橡皮筋的余量：阈值 2.4 倍，拉过后仍能顺滑跟手滑出一大段再渐近减速
                            val rubberDim = swipeThresholdPx * 2.4f
                            // 甩动完成的出手速度下限（按 dp 折算，保证不同密度设备手感一致）
                            val flickMinVx = with(density) { 320.dp.toPx() }
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                if (isSwipingDone) return@awaitEachGesture
                                velocityTracker.resetTracking()
                                var dragX = swipeOffsetX.value
                                var dragY = 0f
                                var allowGesture = false
                                val slop = awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
                                    val canDir = (over > 0f && enableRightSwipe) || (over < 0f && canLeftSwipe)
                                    if (canDir) {
                                        change.consume()
                                        dragX += over
                                        allowGesture = true
                                    }
                                }
                                if (slop == null || !allowGesture) return@awaitEachGesture

                                triggeredThresholdHaptic = abs(dragX) >= swipeThresholdPx
                                activeWheelSlot = -1
                                wheelCancelArmed = false
                                dragVisualX.floatValue = swipeOffsetX.value
                                isDraggingSwipe.value = true
                                scope.launch { swipeOffsetX.stop() }

                                var cancelled = false
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val ch = event.changes.firstOrNull { it.id == down.id }
                                    if (ch == null) {
                                        cancelled = true
                                        break
                                    }
                                    if (!ch.pressed) break
                                    val delta = ch.positionChange()
                                    ch.consume()
                                    velocityTracker.addPosition(ch.uptimeMillis, ch.position)
                                    dragX = when {
                                        !enableRightSwipe -> (dragX + delta.x).coerceAtMost(0f)
                                        !canLeftSwipe -> (dragX + delta.x).coerceAtLeast(0f)
                                        else -> dragX + delta.x
                                    }
                                    dragY += delta.y

                                    val absRaw = abs(dragX)
                                    if (absRaw > deadZonePx) {
                                        if (dragX < 0f && useWheel) {
                                            val pull = absRaw - deadZonePx
                                            val visualLeft = if (pull <= wheelMaxPullPx) {
                                                pull * 0.90f
                                            } else {
                                                // 越界段以同一斜率 0.90 接入软阻尼：进取消态后继续滑出一段再渐近减速，不「撞墙」
                                                wheelMaxPullPx * 0.90f + TaskBrainMotion.softRubberband(pull - wheelMaxPullPx, wheelMaxPullPx * 1.45f, 0.90f)
                                            }
                                            dragVisualX.floatValue = -visualLeft
                                            // 左滑到底（越过 linear 段末端进入橡皮筋）即进入取消态：清空槽位选中，松手不做任何操作
                                            if (!wheelCancelArmed && pull >= wheelMaxPullPx) {
                                                wheelCancelArmed = true
                                                activeWheelSlot = -1
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            } else if (wheelCancelArmed && pull < wheelMaxPullPx - wheelCancelHysteresisPx) {
                                                wheelCancelArmed = false
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            }
                                            if (wheelCancelArmed) {
                                                if (activeWheelSlot != -1) activeWheelSlot = -1
                                            } else if (visualLeft >= wheelEngagePx) {
                                                val targetSlot = when {
                                                    dragY < -wheelVerticalStepPx -> 0
                                                    dragY > wheelVerticalStepPx -> 2
                                                    else -> 1
                                                }
                                                if (targetSlot != activeWheelSlot) {
                                                    activeWheelSlot = targetSlot
                                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                }
                                            } else if (visualLeft < wheelEngagePx * 0.72f && activeWheelSlot != -1) {
                                                activeWheelSlot = -1
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            }
                                        } else {
                                            if (activeWheelSlot != -1) activeWheelSlot = -1
                                            if (wheelCancelArmed) wheelCancelArmed = false
                                            val sign = if (dragX >= 0f) 1f else -1f
                                            val pull = absRaw - deadZonePx
                                            val visualX = if (pull <= swipeThresholdPx) {
                                                sign * pull * 0.92f
                                            } else {
                                                // 阈值处速度连续（0.92 切入），越界后渐进加重阻尼但不「撞墙」僵死
                                                sign * (swipeThresholdPx * 0.92f + TaskBrainMotion.softRubberband(pull - swipeThresholdPx, rubberDim, 0.92f))
                                            }
                                            dragVisualX.floatValue = visualX
                                            // 右侧（完成）需拉到完成判定线才给「已到位」触感，左侧单槽位动作维持原阈值
                                            val armThresholdPx = if (dragX >= 0f) swipeCommitPx else swipeThresholdPx
                                            if (abs(visualX) >= armThresholdPx && !triggeredThresholdHaptic) {
                                                triggeredThresholdHaptic = true
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            } else if (abs(visualX) < armThresholdPx * 0.85f && triggeredThresholdHaptic) {
                                                triggeredThresholdHaptic = false
                                            }
                                        }
                                    } else {
                                        if (activeWheelSlot != -1) activeWheelSlot = -1
                                        if (wheelCancelArmed) wheelCancelArmed = false
                                        if (dragVisualX.floatValue != 0f) dragVisualX.floatValue = 0f
                                    }
                                }

                                val chosenSlot = activeWheelSlot
                                activeWheelSlot = -1
                                val wasCancelArmed = wheelCancelArmed
                                wheelCancelArmed = false
                                val vx = if (cancelled) 0f else velocityTracker.calculateVelocity().x
                                val current = dragVisualX.floatValue
                                val projectedX = current + TaskBrainMotion.projectMomentum(vx, decelerationRate = 0.990f)
                                val flyTargetPx = (cardWidthPx.floatValue.takeIf { it > 1f } ?: 1080f) * 1.15f
                                val flyDur = if (reduceMotion) 120 else 200
                                val fadeDur = if (reduceMotion) 110 else 180
                                // 右滑完成判定（防误触）：
                                // 1) 卡片位移直接拉过完成线 140dp；
                                // 2) 或已拉过完成线的 68%（≥95dp）且继续猛甩（≥320dp/s）且动量投影落点 ≥154dp，
                                //    不再允许「只拉出十几 dp 的快速轻扫」靠投影外推直接判完成。
                                val rightCommit = enableRightSwipe && vx >= -220f &&
                                    (current >= swipeCommitPx ||
                                        (current >= swipeCommitPx * 0.68f && vx > flickMinVx && projectedX >= swipeCommitPx * 1.10f))
                                val leftSingleCommit = canLeftSwipe && !useWheel && vx <= 220f &&
                                    (current <= -swipeThresholdPx || (current < -deadZonePx && vx < -110f && projectedX <= -swipeThresholdPx * 1.15f))

                                if (!cancelled && !isSwipingDone) {
                                    if (rightCommit) {
                                        isSwipingDone = true
                                        val fb = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                            HapticFeedbackConstants.CONFIRM
                                        } else {
                                            HapticFeedbackConstants.LONG_PRESS
                                        }
                                        view.performHapticFeedback(fb)
                                        scope.launch {
                                            swipeOffsetX.snapTo(current)
                                            isDraggingSwipe.value = false
                                            launch { swipeOffsetX.animateTo(flyTargetPx, tween(flyDur, easing = TaskBrainMotion.EaseOut)) }
                                            tearAlpha.animateTo(0f, tween(fadeDur, easing = TaskBrainMotion.EaseOut))
                                            latestOnDone()
                                            // 安全复位兜底：若卡片未立即移出组合（如周期任务或撤销），防止永久停留在屏外
                                            delay(450L)
                                            swipeOffsetX.snapTo(0f)
                                            tearAlpha.snapTo(1f)
                                            isSwipingDone = false
                                        }
                                    } else if (canLeftSwipe && useWheel && !wasCancelArmed && chosenSlot in 0..2) {
                                        val chosenAction = latestWheelSlots[chosenSlot]
                                        val fb = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                            HapticFeedbackConstants.CONFIRM
                                        } else {
                                            HapticFeedbackConstants.LONG_PRESS
                                        }
                                        view.performHapticFeedback(fb)
                                        val shouldFlyOut = chosenAction == TodayLeftSwipeAction.DELETE ||
                                            chosenAction == TodayLeftSwipeAction.ARCHIVE ||
                                            (latestFlyOutOnDefer && chosenAction.removesFromToday)
                                        if (shouldFlyOut) {
                                            isSwipingDone = true
                                            scope.launch {
                                                swipeOffsetX.snapTo(current)
                                                isDraggingSwipe.value = false
                                                launch { swipeOffsetX.animateTo(-flyTargetPx, tween(flyDur, easing = TaskBrainMotion.EaseOut)) }
                                                tearAlpha.animateTo(0f, tween(fadeDur, easing = TaskBrainMotion.EaseOut))
                                                latestOnTodayLeftSwipeAction?.invoke(chosenAction)
                                                // 若动作未使卡片移出当前列表（如撤销删除/周六延周末等），自动复位防止永久隐身
                                                delay(450L)
                                                swipeOffsetX.snapTo(0f)
                                                tearAlpha.snapTo(1f)
                                                isSwipingDone = false
                                            }
                                        } else {
                                            latestOnTodayLeftSwipeAction?.invoke(chosenAction)
                                            scope.launch {
                                                swipeOffsetX.snapTo(current)
                                                isDraggingSwipe.value = false
                                                swipeOffsetX.animateTo(0f, TaskBrainMotion.SwipeSnapSpring, initialVelocity = vx)
                                            }
                                        }
                                    } else if (leftSingleCommit) {
                                        val fb = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                            HapticFeedbackConstants.CONFIRM
                                        } else {
                                            HapticFeedbackConstants.LONG_PRESS
                                        }
                                        view.performHapticFeedback(fb)
                                        val shouldFlyOut = todayLeftSwipeAction == TodayLeftSwipeAction.DELETE ||
                                            todayLeftSwipeAction == TodayLeftSwipeAction.ARCHIVE ||
                                            (latestFlyOutOnDefer && todayLeftSwipeAction.removesFromToday)
                                        if (shouldFlyOut) {
                                            isSwipingDone = true
                                            scope.launch {
                                                swipeOffsetX.snapTo(current)
                                                isDraggingSwipe.value = false
                                                launch { swipeOffsetX.animateTo(-flyTargetPx, tween(flyDur, easing = TaskBrainMotion.EaseOut)) }
                                                tearAlpha.animateTo(0f, tween(fadeDur, easing = TaskBrainMotion.EaseOut))
                                                latestOnTodayLeftSwipeAction?.invoke(todayLeftSwipeAction)
                                                delay(450L)
                                                swipeOffsetX.snapTo(0f)
                                                tearAlpha.snapTo(1f)
                                                isSwipingDone = false
                                            }
                                        } else {
                                            latestOnTodayLeftSwipeAction?.invoke(todayLeftSwipeAction)
                                            scope.launch {
                                                swipeOffsetX.snapTo(current)
                                                isDraggingSwipe.value = false
                                                swipeOffsetX.animateTo(0f, TaskBrainMotion.SwipeSnapSpring, initialVelocity = vx)
                                            }
                                        }
                                    } else {
                                        scope.launch {
                                            swipeOffsetX.snapTo(current)
                                            isDraggingSwipe.value = false
                                            swipeOffsetX.animateTo(0f, TaskBrainMotion.SwipeSnapSpring, initialVelocity = vx)
                                        }
                                    }
                                } else {
                                    scope.launch {
                                        swipeOffsetX.snapTo(current)
                                        isDraggingSwipe.value = false
                                        swipeOffsetX.animateTo(0f, TaskBrainMotion.SwipeSnapSpring)
                                    }
                                }
                            }
                        }
                    } else Modifier
                )
                .combinedClickable(
                    interactionSource = cardInteraction,
                    indication = null,
                    onClick = {
                        val now = SystemClock.uptimeMillis()
                        if (now - lastSpotlightTapMillis <= 280L) {
                            lastSpotlightTapMillis = 0L
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onOpenDetail()
                        } else {
                            lastSpotlightTapMillis = now
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onToggleFocus()
                        }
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
                    val tintRadius = (size.width * 0.85f).coerceAtLeast(1f)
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
                            text = "此刻 · ${tempFocusRemainingMinutes.coerceAtLeast(1)}m · 点×退出",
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
                    onDarkCard = true,
                    onDoubleTap = {
                        if (isTempFocusMode) onClearTempFocus() else onActivateTempFocus()
                    }
                )
            }
            }

            // 聚焦态卡内无缝延展：与常规票据卡统一强 ease-out 节奏（减弱动效仅纯淡入淡出）
            AnimatedVisibility(
                visible = isFocused,
                enter = if (reduceMotion) {
                    fadeIn(tween(TaskBrainMotion.MICRO_MS, easing = TaskBrainMotion.EaseOut))
                } else {
                    expandVertically(tween(200, easing = TaskBrainMotion.EaseOut)) +
                        fadeIn(tween(140, easing = TaskBrainMotion.EaseOut))
                },
                exit = if (reduceMotion) {
                    fadeOut(tween(TaskBrainMotion.TAB_EXIT_MS, easing = TaskBrainMotion.EaseOut))
                } else {
                    shrinkVertically(tween(TaskBrainMotion.MICRO_MS, easing = TaskBrainMotion.EaseOut)) +
                        fadeOut(tween(100, easing = TaskBrainMotion.EaseOut))
                }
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
private fun leftSwipeActionAccent(action: TodayLeftSwipeAction, tokens: TaskBrainTokens): Color = when (action) {
    TodayLeftSwipeAction.DELETE -> tokens.semanticUrgent
    TodayLeftSwipeAction.TODAY_NOW -> tokens.semanticGreen
    TodayLeftSwipeAction.TONIGHT_20 -> tokens.semanticIndigo
    TodayLeftSwipeAction.TOMORROW_930 -> tokens.accentBlue
    TodayLeftSwipeAction.SNOOZE_1H, TodayLeftSwipeAction.SNOOZE_2H, TodayLeftSwipeAction.SMART_SNOOZE -> tokens.semanticGreen
    TodayLeftSwipeAction.WEEKEND, TodayLeftSwipeAction.TEMP_FOCUS, TodayLeftSwipeAction.PIN_TODAY, TodayLeftSwipeAction.ARCHIVE -> tokens.semanticWarning
    TodayLeftSwipeAction.DISABLED -> tokens.textMuted
}

private fun leftSwipeActionIcon(action: TodayLeftSwipeAction): ImageVector = when (action) {
    TodayLeftSwipeAction.TODAY_NOW -> Icons.Default.WbSunny
    TodayLeftSwipeAction.TOMORROW_930 -> Icons.Default.WbSunny
    TodayLeftSwipeAction.TONIGHT_20 -> Icons.Default.NightsStay
    TodayLeftSwipeAction.SNOOZE_1H, TodayLeftSwipeAction.SNOOZE_2H, TodayLeftSwipeAction.SMART_SNOOZE -> Icons.Default.Schedule
    TodayLeftSwipeAction.WEEKEND -> Icons.Default.Weekend
    TodayLeftSwipeAction.TEMP_FOCUS -> Icons.Default.Bolt
    TodayLeftSwipeAction.PIN_TODAY -> Icons.Default.PushPin
    TodayLeftSwipeAction.ARCHIVE -> Icons.Default.Archive
    TodayLeftSwipeAction.DELETE -> Icons.Default.DeleteOutline
    TodayLeftSwipeAction.DISABLED -> Icons.Rounded.ChevronRight
}

/**
 * 右手大拇指友好型 Q 弹扇形投递轮盘（左滑卡片后在右侧弧形绽放 3 枚磁吸槽位）：
 * - 上弧 / 正左 / 下弧呈自然大拇指扫掠弧线 `(` 排布，总扫动行程仅需左拉 ~45dp + 上下 ±22dp
 * - 选中槽位 Q 弹放大并带微弱磁吸拉近，配合卡片微倾角模拟「把签投进对应槽位」的手感
 * - 继续左拉到底进入取消态：候选槽淡出右让，浮现「松手取消」胶囊，松手不执行任何动作，避免误触
 * - 质感全部做在圆角轮廓内（底色竖向渐变 + 顶部提亮/底部内暗化叠层），不画越界外扩阴影：
 *   槽位挂在 graphicsLayer 上，图层边界等于胶囊外接矩形，任何外扩到矩形外的柔影都会被边界裁掉，
 *   只在「圆角外、矩形内」的角落残留出一块直角的暗色方块，看起来就像胶囊多长了一个角
 */
@Composable
private fun LeftSwipeThumbWheelOverlay(
    slots: List<TodayLeftSwipeAction>,
    activeSlotIndex: Int,
    cancelArmed: Boolean,
    progressProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    val tokens = LocalTaskBrainTokens.current
    val density = LocalDensity.current
    val reduceMotion = rememberReduceMotion()
    val pillShape = remember { RoundedCornerShape(999.dp) }
    val slideStartPx = remember(density) { with(density) { 18.dp.toPx() } }
    val cancelProgressState = animateFloatAsState(
        targetValue = if (cancelArmed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.66f, stiffness = 520f),
        label = "wheelCancelProgress"
    )

    Box(modifier = modifier, contentAlignment = Alignment.CenterEnd) {
        Column(
            modifier = Modifier.graphicsLayer {
                // 进入取消态时：候选槽整体右移退让并淡出，把视觉焦点让给「松手取消」胶囊
                val cp = if (reduceMotion) 0f else cancelProgressState.value
                alpha = 1f - cp * 0.78f
                translationX = cp * 14.dp.toPx()
            },
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.End
        ) {
            slots.take(3).forEachIndexed { idx, action ->
                val selected = activeSlotIndex == idx
                val accent = leftSwipeActionAccent(action, tokens)
                val icon = leftSwipeActionIcon(action)

                // 中槽先绽放、上下两槽微滞后交错弹入（仅在 graphicsLayer 读取 progressProvider，拖动手势全程零重组）
                val staggerOffset = if (idx == 1) 0f else 0.14f

                val slotScaleState = animateFloatAsState(
                    targetValue = if (reduceMotion) 1f else when {
                        selected -> 1.13f
                        activeSlotIndex >= 0 -> 0.88f
                        else -> 0.94f
                    },
                    animationSpec = spring(dampingRatio = 0.52f, stiffness = 500f),
                    label = "wheelSlotScale_$idx"
                )
                // 右手大拇指自然弧线 `(`：上下两槽微左偏形成包覆弧度，选中时再微向左磁吸靠近卡片
                val baseArcOffsetPx = remember(density, idx) { with(density) { (if (idx == 1) 0.dp else (-7).dp).toPx() } }
                val activePullPx = remember(density) { with(density) { (-5).dp.toPx() } }
                val slotShiftXPxState = animateFloatAsState(
                    targetValue = if (reduceMotion) 0f else baseArcOffsetPx + (if (selected) activePullPx else 0f),
                    animationSpec = spring(dampingRatio = 0.56f, stiffness = 480f),
                    label = "wheelSlotShiftX_$idx"
                )

                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            val clampedProgress = progressProvider().coerceIn(0f, 1f)
                            val slotReveal = ((clampedProgress - staggerOffset) / (1f - staggerOffset)).coerceIn(0f, 1f)
                            alpha = (slotReveal * if (selected) 1f else if (activeSlotIndex >= 0) 0.72f else 0.88f).coerceIn(0f, 1f)
                            if (reduceMotion) {
                                scaleX = 1f
                                scaleY = 1f
                                translationX = 0f
                            } else {
                                val pop = (0.55f + 0.45f * slotReveal) * slotScaleState.value
                                val revealSqueeze = kotlin.math.sin(slotReveal * kotlin.math.PI).toFloat()
                                transformOrigin = TransformOrigin(1f, 0.5f)
                                scaleX = (pop * (1f + revealSqueeze * 0.08f)).coerceIn(0.45f, 1.24f)
                                scaleY = (pop * (1f - revealSqueeze * 0.06f) * if (selected) 0.96f else 1f).coerceIn(0.45f, 1.18f)
                                translationX = slotShiftXPxState.value + (1f - slotReveal) * slideStartPx
                            }
                        }
                        .clip(pillShape)
                        .background(
                            if (selected) {
                                if (tokens.isDark) {
                                    Brush.verticalGradient(listOf(Color(0xF21A2438), Color(0xEB111827)))
                                } else {
                                    Brush.verticalGradient(listOf(tokens.surfaceCardElevated, tokens.surfaceCard))
                                }
                            } else {
                                if (tokens.isDark) {
                                    Brush.verticalGradient(listOf(Color(0xD20F1522), Color(0xCC0A0F18)))
                                } else {
                                    Brush.verticalGradient(
                                        listOf(tokens.surfaceCard.copy(alpha = 0.95f), tokens.surfaceCard.copy(alpha = 0.90f))
                                    )
                                }
                            }
                        )
                        .border(
                            BorderStroke(
                                width = if (selected) 1.3.dp else 0.75.dp,
                                color = if (selected) accent else accent.copy(alpha = if (tokens.isDark) 0.36f else 0.30f)
                            ),
                            pillShape
                        )
                ) {
                    // 内质感叠层：顶部柔和提亮 + 底部内暗化，全部落在圆角轮廓内，不会越界被图层边界裁出直角暗块
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.White.copy(alpha = if (selected) 0.11f else 0.055f),
                                    0.42f to Color.Transparent,
                                    1f to Color.Black.copy(alpha = if (tokens.isDark) 0.18f else 0.06f)
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .background(
                                if (selected) accent.copy(alpha = if (tokens.isDark) 0.28f else 0.16f)
                                else accent.copy(alpha = if (tokens.isDark) 0.08f else 0.05f)
                            )
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = action.label,
                            tint = if (selected) accent else accent.copy(alpha = 0.84f),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = action.shortWheelLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (selected) {
                                if (tokens.isDark) Color.White else accent
                            } else tokens.textPrimary.copy(alpha = 0.86f),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // 取消态提示胶囊：左滑到底后浮现，松手即取消本次左滑，不执行任何动作
        Box(
            modifier = Modifier
                .graphicsLayer {
                    val cp = cancelProgressState.value
                    alpha = cp
                    val s = if (reduceMotion) 1f else 0.82f + 0.18f * cp
                    scaleX = s
                    scaleY = s
                    translationX = (1f - cp) * 10.dp.toPx()
                }
                .clip(pillShape)
                .background(
                    if (tokens.isDark) Brush.verticalGradient(listOf(Color(0xF21F2B40), Color(0xEB141D2C)))
                    else Brush.verticalGradient(listOf(tokens.surfaceCardElevated, tokens.surfaceCard))
                )
                .border(
                    BorderStroke(
                        width = 1.3.dp,
                        color = if (tokens.isDark) Color.White.copy(alpha = 0.36f) else tokens.rimBorderStrong
                    ),
                    pillShape
                )
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.White.copy(alpha = if (tokens.isDark) 0.13f else 0.0f),
                            0.42f to Color.Transparent,
                            1f to Color.Black.copy(alpha = if (tokens.isDark) 0.20f else 0.06f)
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .background(if (tokens.isDark) Color.White.copy(alpha = 0.06f) else tokens.surfaceSubtle.copy(alpha = 0.55f))
                    .padding(horizontal = 11.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "松手取消",
                    tint = if (tokens.isDark) Color.White.copy(alpha = 0.88f) else tokens.textPrimary,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "松手取消",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = if (tokens.isDark) Color.White else tokens.textPrimary,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/**
 * 方案 B：可自定义双槽位实体票据卡（锯齿邮票/登机牌风格）
 * - 默认单行极简，点击聚焦展开执行动作；双击直达详情
 * - 右滑撕票完成；左滑支持 Q 弹右手大拇指 3 槽扇形投递轮盘或单一快捷动作，继续左滑到底松手即取消本次左滑（避免误触）
 * - 支持按权重渐进内收的倒金字塔排版（展开聚焦时 Q 弹回弹至 100% 满宽）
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
    enableLeftSwipe: Boolean = enableRightSwipe,
    suppressHorizontalSwipe: Boolean = false,
    flyOutOnDefer: Boolean = enableRightSwipe,
    todayLeftSwipeAction: TodayLeftSwipeAction = TodayLeftSwipeAction.DISABLED,
    leftSwipeWheelEnabled: Boolean = true,
    leftSwipeWheelSlots: List<TodayLeftSwipeAction> = TodayLeftSwipeAction.DEFAULT_WHEEL_SLOTS,
    onTodayLeftSwipeAction: ((TodayLeftSwipeAction) -> Unit)? = null,
    weightPyramidEnabled: Boolean = false,
    tagColorConfigs: Map<String, TagColorConfig> = emptyMap(),
    nagIntervalMinutes: Int = 30,
    quietHoursConfig: com.hemon.taskbrain.util.QuietHoursConfig = com.hemon.taskbrain.util.QuietHoursConfig(),
    onSplitIntoTasks: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalTaskBrainTokens.current
    val auroraState = LocalAuroraAccentState.current
    val breathState = LocalAuroraBreathState.current
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val task = item.task
    val reduceMotion = rememberReduceMotion()
    val isTodo = task.status == TaskStatus.TODO
    val isDone = task.status == TaskStatus.DONE
    val isOverdue = isTodo && task.remindAtMillis < System.currentTimeMillis()

    // 倒金字塔权重排版：水平内收改为纯 GPU graphicsLayer.scaleX 驱动（零 LazyColumn 布局重排），垂直内距静态分档
    val pyramidWeightFactor = ((task.weight.coerceIn(45, 90) - 45f) / 45f)
    val applyPyramid = weightPyramidEnabled && isTodo && !isFocused && !isTempFocus
    val pyramidScaleXState = animateFloatAsState(
        targetValue = if (applyPyramid && !reduceMotion) (0.972f + pyramidWeightFactor * 0.028f) else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 480f),
        label = "pyramidScaleX"
    )
    val cardVerticalPad = if (applyPyramid) (10.5f + pyramidWeightFactor * 2.5f).dp else 13.dp
    val pyramidTitleSp = if (applyPyramid) (14.5f + pyramidWeightFactor * 1.5f).sp else 16.sp
    val pyramidCompactKeycap = applyPyramid && task.weight < 75
    val pyramidAlphaTarget = if (applyPyramid) (0.88f + pyramidWeightFactor * 0.12f) else 1f

    val focusAlphaState = animateFloatAsState(
        targetValue = if (isDimmed) 0.58f else pyramidAlphaTarget,
        animationSpec = tween(durationMillis = TaskBrainMotion.MICRO_MS, easing = TaskBrainMotion.EaseOut),
        label = "ticketFocusAlpha"
    )

    val cardInteraction = remember { MutableInteractionSource() }
    var isCompleting by remember(task.id, task.status) { mutableStateOf(false) }
    val swipeOffsetX = remember(task.id, task.status) { Animatable(0f) }
    val tearAlpha = remember(task.id, task.status) { Animatable(1f) }
    val cardWidthPx = remember(task.id, task.status) { mutableFloatStateOf(0f) }
    val isDraggingSwipe = remember(task.id, task.status) { mutableStateOf(false) }
    val dragVisualX = remember(task.id, task.status) { mutableFloatStateOf(0f) }
    val tearThresholdPx = with(density) { 88.dp.toPx() }
    // 右滑撕票完成/恢复判定线：与聚光卡统一为 140dp 视觉位移（手指约半屏行程），防止轻扫误触
    val tearCommitPx = with(density) { 140.dp.toPx() }
    val wheelEngagePx = with(density) { 42.dp.toPx() }
    val wheelMaxPullPx = with(density) { 112.dp.toPx() }
    val wheelVerticalStepPx = with(density) { 22.dp.toPx() }
    var triggeredThresholdHaptic by remember(task.id, task.status) { mutableStateOf(false) }
    var activeWheelSlot by remember(task.id, task.status) { mutableIntStateOf(-1) }
    // 左滑到底的取消态：拉过 linear 段末端进入橡皮筋区即取消，松手不执行任何动作
    var wheelCancelArmed by remember(task.id, task.status) { mutableStateOf(false) }
    val wheelCancelHysteresisPx = with(density) { 10.dp.toPx() }
    val wheelSlots = remember(leftSwipeWheelSlots) {
        if (leftSwipeWheelSlots.size == 3) leftSwipeWheelSlots else TodayLeftSwipeAction.DEFAULT_WHEEL_SLOTS
    }
    val latestOnDone by rememberUpdatedState(onDone)
    val latestOnReopen by rememberUpdatedState(onReopen)
    val latestOnDelete by rememberUpdatedState(onDelete)
    val latestFlyOutOnDefer by rememberUpdatedState(flyOutOnDefer)
    val latestOnTodayLeftSwipeAction by rememberUpdatedState(onTodayLeftSwipeAction)
    val latestWheelSlots by rememberUpdatedState(wheelSlots)
    val latestSuppressHorizontalSwipe by rememberUpdatedState(suppressHorizontalSwipe)
    val useWheel = leftSwipeWheelEnabled && onTodayLeftSwipeAction != null
    val canTodoLeftSwipe = isTodo && enableLeftSwipe && (useWheel || (todayLeftSwipeAction != TodayLeftSwipeAction.DISABLED && onTodayLeftSwipeAction != null))
    val todoLeftAccent = leftSwipeActionAccent(todayLeftSwipeAction, tokens)
    val todoLeftIcon = leftSwipeActionIcon(todayLeftSwipeAction)

    fun currentSwipeX(): Float = if (isDraggingSwipe.value) dragVisualX.floatValue else swipeOffsetX.value

    val wheelTiltDegState = animateFloatAsState(
        targetValue = if (reduceMotion) 0f else when (activeWheelSlot) {
            0 -> -2.6f
            2 -> 2.6f
            else -> 0f
        },
        animationSpec = spring(dampingRatio = 0.56f, stiffness = 460f),
        label = "ticketWheelTilt"
    )
    val wheelShiftYState = animateFloatAsState(
        targetValue = if (reduceMotion) 0f else when (activeWheelSlot) {
            0 -> with(density) { -6.dp.toPx() }
            2 -> with(density) { 6.dp.toPx() }
            else -> 0f
        },
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 460f),
        label = "ticketWheelShiftY"
    )

    val swipeBackdropMode by remember(task.id, task.status) {
        derivedStateOf {
            val sx = currentSwipeX()
            when {
                sx > 16f -> 1
                sx < -16f -> -1
                else -> 0
            }
        }
    }
    val pastRightThreshold by remember(task.id, task.status, tearCommitPx) {
        derivedStateOf { currentSwipeX() >= tearCommitPx }
    }
    val pastLeftThreshold by remember(task.id, task.status, tearThresholdPx) {
        derivedStateOf { -currentSwipeX() >= tearThresholdPx }
    }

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

    fun resolveFlyOutPx(): Float = (cardWidthPx.floatValue.takeIf { it > 1f } ?: 1080f) * 1.15f

    fun triggerTearComplete(startX: Float = 0f) {
        if (isCompleting) return
        isCompleting = true
        triggerConfirmHaptic()
        val targetX = resolveFlyOutPx()
        val flyDur = if (reduceMotion) 120 else 200
        val fadeDur = if (reduceMotion) 110 else 180
        scope.launch {
            swipeOffsetX.snapTo(startX)
            isDraggingSwipe.value = false
            launch { swipeOffsetX.animateTo(targetX, tween(flyDur, easing = TaskBrainMotion.EaseOut)) }
            tearAlpha.animateTo(0f, tween(fadeDur, easing = TaskBrainMotion.EaseOut))
            latestOnDone()
            delay(450L)
            swipeOffsetX.snapTo(0f)
            tearAlpha.snapTo(1f)
            isCompleting = false
        }
    }

    fun triggerSwipeReopen(startX: Float = 0f) {
        if (isCompleting) return
        isCompleting = true
        triggerConfirmHaptic()
        val targetX = resolveFlyOutPx()
        val flyDur = if (reduceMotion) 120 else 200
        val fadeDur = if (reduceMotion) 110 else 180
        scope.launch {
            swipeOffsetX.snapTo(startX)
            isDraggingSwipe.value = false
            launch { swipeOffsetX.animateTo(targetX, tween(flyDur, easing = TaskBrainMotion.EaseOut)) }
            tearAlpha.animateTo(0f, tween(fadeDur, easing = TaskBrainMotion.EaseOut))
            latestOnReopen()
            delay(450L)
            swipeOffsetX.snapTo(0f)
            tearAlpha.snapTo(1f)
            isCompleting = false
        }
    }

    fun triggerSwipeDelete(startX: Float = 0f) {
        if (isCompleting) return
        isCompleting = true
        triggerConfirmHaptic()
        val targetX = -resolveFlyOutPx()
        val flyDur = if (reduceMotion) 120 else 200
        val fadeDur = if (reduceMotion) 110 else 180
        scope.launch {
            swipeOffsetX.snapTo(startX)
            isDraggingSwipe.value = false
            launch { swipeOffsetX.animateTo(targetX, tween(flyDur, easing = TaskBrainMotion.EaseOut)) }
            tearAlpha.animateTo(0f, tween(fadeDur, easing = TaskBrainMotion.EaseOut))
            latestOnDelete()
            delay(450L)
            swipeOffsetX.snapTo(0f)
            tearAlpha.snapTo(1f)
            isCompleting = false
        }
    }

    fun triggerTodoLeftSwipe(chosenAction: TodayLeftSwipeAction, startX: Float, releaseVx: Float) {
        if (isCompleting || !canTodoLeftSwipe || chosenAction == TodayLeftSwipeAction.DISABLED) return
        triggerConfirmHaptic()
        val shouldFlyOut = chosenAction == TodayLeftSwipeAction.DELETE ||
            chosenAction == TodayLeftSwipeAction.ARCHIVE ||
            (latestFlyOutOnDefer && chosenAction.removesFromToday)
        if (shouldFlyOut) {
            isCompleting = true
            val targetX = -resolveFlyOutPx()
            val flyDur = if (reduceMotion) 120 else 200
            val fadeDur = if (reduceMotion) 110 else 180
            scope.launch {
                swipeOffsetX.snapTo(startX)
                isDraggingSwipe.value = false
                launch { swipeOffsetX.animateTo(targetX, tween(flyDur, easing = TaskBrainMotion.EaseOut)) }
                tearAlpha.animateTo(0f, tween(fadeDur, easing = TaskBrainMotion.EaseOut))
                latestOnTodayLeftSwipeAction?.invoke(chosenAction)
                // 安全复位兜底：若该项未移出列表（如撤销删除或周六顺延仍在今日），避免永久卡死在屏外
                delay(450L)
                swipeOffsetX.snapTo(0f)
                tearAlpha.snapTo(1f)
                isCompleting = false
            }
        } else {
            latestOnTodayLeftSwipeAction?.invoke(chosenAction)
            scope.launch {
                swipeOffsetX.snapTo(startX)
                isDraggingSwipe.value = false
                swipeOffsetX.animateTo(0f, TaskBrainMotion.SwipeSnapSpring, initialVelocity = releaseVx)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .zIndex(if (activeWheelSlot >= 0 || swipeBackdropMode == -1) 14f else if (isFocused) 2f else 0f)
    ) {
        if (isTodo && enableRightSwipe && swipeBackdropMode == 1) {
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(18.dp))
                    .drawBehind {
                        val ratio = (currentSwipeX() / tearThresholdPx).coerceIn(0.08f, 0.22f)
                        drawRect(color = tokens.semanticGreen, alpha = ratio)
                    }
                    .padding(start = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.Check, null, tint = tokens.semanticGreen, modifier = Modifier.size(18.dp))
                Text(
                    text = if (pastRightThreshold) "松手撕票完成" else "右滑撕票完成",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.semanticGreen
                )
            }
        } else if (canTodoLeftSwipe && swipeBackdropMode == -1) {
            if (useWheel) {
                LeftSwipeThumbWheelOverlay(
                    slots = wheelSlots,
                    activeSlotIndex = activeWheelSlot,
                    cancelArmed = wheelCancelArmed,
                    progressProvider = { ((-currentSwipeX() - 16f) / (wheelMaxPullPx * 0.72f)).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 4.dp)
                )
            } else {
                Row(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(18.dp))
                        .drawBehind {
                            val ratio = (-currentSwipeX() / tearThresholdPx).coerceIn(0.10f, 0.26f)
                            drawRect(color = todoLeftAccent, alpha = ratio)
                        }
                        .padding(end = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)
                ) {
                    Text(
                        text = if (pastLeftThreshold) todayLeftSwipeAction.releaseHint else todayLeftSwipeAction.swipeHint,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = todoLeftAccent
                    )
                    Icon(todoLeftIcon, null, tint = todoLeftAccent, modifier = Modifier.size(18.dp))
                }
            }
        } else if (isDone && swipeBackdropMode == 1) {
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(18.dp))
                    .drawBehind {
                        val ratio = (currentSwipeX() / tearThresholdPx).coerceIn(0.08f, 0.24f)
                        drawRect(color = tokens.accentBlue, alpha = ratio)
                    }
                    .padding(start = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.Restore, null, tint = tokens.accentBlue, modifier = Modifier.size(18.dp))
                Text(
                    text = if (pastRightThreshold) "松手恢复到今日" else "右滑恢复待办",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.accentBlue
                )
            }
        } else if (isDone && swipeBackdropMode == -1) {
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(18.dp))
                    .drawBehind {
                        val ratio = (-currentSwipeX() / tearThresholdPx).coerceIn(0.10f, 0.26f)
                        drawRect(color = tokens.semanticUrgent, alpha = ratio)
                    }
                    .padding(end = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)
            ) {
                Text(
                    text = if (pastLeftThreshold) "松手删除" else "左滑删除",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.semanticUrgent
                )
                Icon(Icons.Default.DeleteOutline, null, tint = tokens.semanticUrgent, modifier = Modifier.size(18.dp))
            }
        }

        // 统一实体纸票外壳：上半部大圆角半透玻璃主票 + 聚焦时内部无缝延展的紧凑细节折页
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    cardWidthPx.floatValue = size.width
                    val sx = currentSwipeX()
                    transformOrigin = TransformOrigin.Center
                    scaleX = pyramidScaleXState.value
                    translationX = sx
                    translationY = if (reduceMotion) 0f else wheelShiftYState.value
                    rotationZ = if (reduceMotion) 0f else if (useWheel && sx < 0f) {
                        wheelTiltDegState.value + (sx / 190f).coerceIn(-1.2f, 0f)
                    } else {
                        (sx / 110f).coerceIn(-3.0f, 3.6f)
                    }
                    alpha = tearAlpha.value * focusAlphaState.value
                }
                .then(
                    if ((isTodo && (enableRightSwipe || canTodoLeftSwipe)) || isDone) {
                        Modifier.pointerInput(task.id, task.status, enableRightSwipe, canTodoLeftSwipe, useWheel, todayLeftSwipeAction) {
                            val velocityTracker = VelocityTracker()
                            val deadZonePx = with(density) { 10.dp.toPx() }
                            // 越界橡皮筋的余量：阈值 2.4 倍，拉过后仍能顺滑跟手滑出一大段再渐近减速
                            val rubberDim = tearThresholdPx * 2.4f
                            // 甩动完成的出手速度下限（按 dp 折算，保证不同密度设备手感一致）
                            val flickMinVx = with(density) { 320.dp.toPx() }
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                if (isCompleting || latestSuppressHorizontalSwipe) return@awaitEachGesture
                                velocityTracker.resetTracking()
                                var rawDragX = swipeOffsetX.value
                                var rawDragY = 0f
                                var allowGesture = false
                                val slop = awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
                                    if (latestSuppressHorizontalSwipe) return@awaitHorizontalTouchSlopOrCancellation
                                    val canDir = when {
                                        isDone -> true
                                        over > 0f -> isTodo && enableRightSwipe
                                        over < 0f -> canTodoLeftSwipe
                                        else -> false
                                    }
                                    if (canDir) {
                                        change.consume()
                                        rawDragX += over
                                        allowGesture = true
                                    }
                                }
                                if (slop == null || !allowGesture || latestSuppressHorizontalSwipe) return@awaitEachGesture

                                dragVisualX.floatValue = swipeOffsetX.value
                                isDraggingSwipe.value = true
                                scope.launch { swipeOffsetX.stop() }
                                triggeredThresholdHaptic = abs(rawDragX) >= tearThresholdPx
                                activeWheelSlot = -1
                                wheelCancelArmed = false

                                var cancelled = false
                                while (true) {
                                    if (latestSuppressHorizontalSwipe) {
                                        cancelled = true
                                        break
                                    }
                                    val event = awaitPointerEvent()
                                    val ch = event.changes.firstOrNull { it.id == down.id }
                                    if (ch == null) {
                                        cancelled = true
                                        break
                                    }
                                    if (!ch.pressed) break
                                    val delta = ch.positionChange()
                                    ch.consume()
                                    velocityTracker.addPosition(ch.uptimeMillis, ch.position)

                                    val nextRawX = when {
                                        isDone -> rawDragX + delta.x
                                        isTodo && !canTodoLeftSwipe -> (rawDragX + delta.x).coerceAtLeast(0f)
                                        isTodo && !enableRightSwipe -> (rawDragX + delta.x).coerceAtMost(0f)
                                        else -> rawDragX + delta.x
                                    }
                                    rawDragX = nextRawX
                                    rawDragY += delta.y

                                    val absRaw = abs(rawDragX)
                                    if (absRaw > deadZonePx) {
                                        if (canTodoLeftSwipe && useWheel && rawDragX < 0f) {
                                            val pull = absRaw - deadZonePx
                                            val visualLeft = if (pull <= wheelMaxPullPx) {
                                                pull * 0.90f
                                            } else {
                                                // 越界段以同一斜率 0.90 接入软阻尼：进取消态后继续滑出一段再渐近减速，不「撞墙」
                                                wheelMaxPullPx * 0.90f + TaskBrainMotion.softRubberband(pull - wheelMaxPullPx, wheelMaxPullPx * 1.45f, 0.90f)
                                            }
                                            dragVisualX.floatValue = -visualLeft
                                            // 左滑到底（越过 linear 段末端进入橡皮筋）即进入取消态：清空槽位选中，松手不做任何操作
                                            if (!wheelCancelArmed && pull >= wheelMaxPullPx) {
                                                wheelCancelArmed = true
                                                activeWheelSlot = -1
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            } else if (wheelCancelArmed && pull < wheelMaxPullPx - wheelCancelHysteresisPx) {
                                                wheelCancelArmed = false
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            }
                                            if (wheelCancelArmed) {
                                                if (activeWheelSlot != -1) activeWheelSlot = -1
                                            } else if (visualLeft >= wheelEngagePx) {
                                                val targetSlot = when {
                                                    rawDragY < -wheelVerticalStepPx -> 0
                                                    rawDragY > wheelVerticalStepPx -> 2
                                                    else -> 1
                                                }
                                                if (targetSlot != activeWheelSlot) {
                                                    activeWheelSlot = targetSlot
                                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                }
                                            } else if (visualLeft < wheelEngagePx * 0.72f && activeWheelSlot != -1) {
                                                activeWheelSlot = -1
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            }
                                        } else {
                                            if (activeWheelSlot != -1) activeWheelSlot = -1
                                            if (wheelCancelArmed) wheelCancelArmed = false
                                            val sign = if (rawDragX >= 0f) 1f else -1f
                                            val visualX = if (absRaw <= tearThresholdPx) {
                                                rawDragX * 0.92f
                                            } else {
                                                // 阈值处速度连续（0.92 切入），越界后渐进加重阻尼但不「撞墙」僵死
                                                sign * (tearThresholdPx * 0.92f + TaskBrainMotion.softRubberband(absRaw - tearThresholdPx, rubberDim, 0.92f))
                                            }
                                            dragVisualX.floatValue = visualX
                                            // 右侧（撕票完成/恢复）需拉到完成判定线才给「已到位」触感，左侧动作维持原阈值
                                            val armThresholdPx = if (rawDragX >= 0f) tearCommitPx else tearThresholdPx
                                            if (abs(visualX) >= armThresholdPx && !triggeredThresholdHaptic) {
                                                triggeredThresholdHaptic = true
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            } else if (abs(visualX) < armThresholdPx * 0.85f && triggeredThresholdHaptic) {
                                                triggeredThresholdHaptic = false
                                            }
                                        }
                                    } else {
                                        if (activeWheelSlot != -1) activeWheelSlot = -1
                                        if (wheelCancelArmed) wheelCancelArmed = false
                                        if (dragVisualX.floatValue != 0f) dragVisualX.floatValue = 0f
                                    }
                                }

                                val chosenSlot = activeWheelSlot
                                activeWheelSlot = -1
                                val wasCancelArmed = wheelCancelArmed
                                wheelCancelArmed = false
                                val vx = if (cancelled) 0f else velocityTracker.calculateVelocity().x
                                val currentX = dragVisualX.floatValue
                                val projectedX = currentX + TaskBrainMotion.projectMomentum(vx, decelerationRate = 0.990f)
                                // 右滑完成判定（防误触）：过完成线 140dp，或已拉过 68% 后再猛甩且投影落点 ≥154dp
                                val rightTriggered = vx >= -220f &&
                                    (currentX >= tearCommitPx ||
                                        (currentX >= tearCommitPx * 0.68f && vx > flickMinVx && projectedX >= tearCommitPx * 1.10f))
                                val leftTriggered = vx <= 220f &&
                                    (currentX <= -tearThresholdPx || (currentX < -deadZonePx && vx < -110f && projectedX <= -tearThresholdPx * 1.15f))

                                if (!cancelled) {
                                    when {
                                        isTodo && enableRightSwipe && rightTriggered ->
                                            triggerTearComplete(currentX)
                                        canTodoLeftSwipe && useWheel && !wasCancelArmed && chosenSlot in 0..2 ->
                                            triggerTodoLeftSwipe(latestWheelSlots[chosenSlot], currentX, vx)
                                        canTodoLeftSwipe && !useWheel && leftTriggered ->
                                            triggerTodoLeftSwipe(todayLeftSwipeAction, currentX, vx)
                                        isDone && rightTriggered ->
                                            triggerSwipeReopen(currentX)
                                        isDone && leftTriggered ->
                                            triggerSwipeDelete(currentX)
                                        else -> scope.launch {
                                            swipeOffsetX.snapTo(currentX)
                                            isDraggingSwipe.value = false
                                            swipeOffsetX.animateTo(
                                                targetValue = 0f,
                                                animationSpec = TaskBrainMotion.SwipeSnapSpring,
                                                initialVelocity = vx
                                            )
                                        }
                                    }
                                } else {
                                    scope.launch {
                                        swipeOffsetX.snapTo(currentX)
                                        isDraggingSwipe.value = false
                                        swipeOffsetX.animateTo(0f, TaskBrainMotion.SwipeSnapSpring)
                                    }
                                }
                            }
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
                        Brush.verticalGradient(listOf(Color(0xA81A2233), Color(0xB8101622)))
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
                                tokens.rimBorder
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
                        .padding(
                            start = 16.dp,
                            end = 12.dp,
                            top = cardVerticalPad,
                            bottom = cardVerticalPad
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 左侧主体区：单击 0ms 即时展开/收起；280ms 内双击直达任务详情（保持 onDoubleClick=null 避免单击延迟）
                    var lastCardTapMillis by remember { mutableLongStateOf(0L) }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .combinedClickable(
                                interactionSource = cardInteraction,
                                indication = null,
                                onClick = {
                                    if (!isCompleting) {
                                        val now = SystemClock.uptimeMillis()
                                        if (now - lastCardTapMillis <= 280L) {
                                            lastCardTapMillis = 0L
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            if (isFocused) onToggleFocus()
                                            onClick()
                                        } else {
                                            lastCardTapMillis = now
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            onToggleFocus()
                                        }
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
                                    fontSize = pyramidTitleSp,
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
                            val nextNagLabel = remember(isOverdue, task.updatedAtMillis, task.nagCount, nagIntervalMinutes, quietHoursConfig, timezone) {
                                if (!isOverdue) null
                                else {
                                    val now = System.currentTimeMillis()
                                    val baseMillis = if (task.nagCount > 0 && task.updatedAtMillis > 0L) task.updatedAtMillis else now
                                    val candidate = TimeUtils.computeNextNagTime(baseMillis, nagIntervalMinutes, quietHoursConfig, timezone)
                                    val effectiveNext = if (candidate > now) candidate else TimeUtils.computeNextNagTime(now, nagIntervalMinutes, quietHoursConfig, timezone)
                                    "下次 ${TimeUtils.formatFriendly(effectiveNext, timezone, now).removePrefix("今天 ")}"
                                }
                            }
                            val compactMeta = remember(task.remindAtMillis, task.recurrenceRule, item.subSteps, timezone, isOverdue, nextNagLabel) {
                                buildList {
                                    val timeStr = TimeUtils.formatFriendly(task.remindAtMillis, timezone)
                                    add(if (isOverdue) "逾期 ${timeStr.removePrefix("今天 ")}" else timeStr)
                                    if (nextNagLabel != null) add(nextNagLabel)
                                    RecurrenceRule.displayLabel(task.recurrenceRule).takeIf { it.isNotEmpty() }?.let { add(it) }
                                    if (item.subSteps.isNotEmpty()) {
                                        add("${item.subSteps.count { it.isDone }}/${item.subSteps.size}")
                                    }
                                }.joinToString(" · ")
                            }
                            Text(
                                text = compactMeta,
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
                                val tagColor = if (autoColored) {
                                    Color(cfg?.resolveColorHex(tokens.isDark) ?: TagColorSpectrum.fallbackColorHex(primaryTag, tokens.isDark))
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
                                        fontWeight = FontWeight.Medium,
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
                        onDoubleTap = onKeycapDoubleTap,
                        compact = pyramidCompactKeycap
                    )
                }
            }

            // 下半部：强 ease-out 克制展开/收起（减弱动效时仅纯淡入淡出）
            AnimatedVisibility(
                visible = isFocused,
                enter = if (reduceMotion) fadeIn(tween(TaskBrainMotion.MICRO_MS, easing = TaskBrainMotion.EaseOut)) else expandVertically(tween(200, easing = TaskBrainMotion.EaseOut)) + fadeIn(tween(140, easing = TaskBrainMotion.EaseOut)),
                exit = if (reduceMotion) fadeOut(tween(TaskBrainMotion.TAB_EXIT_MS, easing = TaskBrainMotion.EaseOut)) else shrinkVertically(tween(TaskBrainMotion.MICRO_MS, easing = TaskBrainMotion.EaseOut)) + fadeOut(tween(100, easing = TaskBrainMotion.EaseOut))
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
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            if (isTodo) {
                                ExpandedGlassActionChip(
                                    text = "完成",
                                    icon = Icons.Default.Check,
                                    tint = tokens.semanticGreen,
                                    emphasized = true,
                                    onClick = { triggerTearComplete(0f) }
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
                                if (isOverdue && slot2Action != CardQuickAction.TOMORROW_930 && slot3Action != CardQuickAction.TOMORROW_930) {
                                    ExpandedGlassActionChip(
                                        text = "明早9:30",
                                        tint = tokens.accentBlue,
                                        emphasized = false,
                                        onClick = {
                                            onToggleFocus()
                                            onExecuteCustomAction(CardQuickAction.TOMORROW_930)
                                        }
                                    )
                                }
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
                            onSplitIntoTasks?.let { splitCallback ->
                                ExpandedGlassActionChip(
                                    text = "拆为卡片",
                                    icon = Icons.Default.CallSplit,
                                    tint = tokens.accentBlue,
                                    emphasized = false,
                                    onClick = { splitCallback() }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .bounceClick {
                                    onToggleFocus()
                                    onClick()
                                }
                                .padding(start = 4.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "详情",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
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
    isTranscribingVoice: Boolean = false,
    setAsTopPriority: Boolean,
    defaultTempFocusMinutes: Int,
    pinnedTools: List<CaptureBarTool> = CaptureBarTool.DEFAULT_PINNED,
    onOpenToolCustomize: () -> Unit = {},
    onTextChange: (String) -> Unit,
    onToggleTopPriority: () -> Unit,
    onVoiceAudioRecorded: (java.io.File) -> Unit = {},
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

        // 单行分离式液态玻璃底栏：左侧输入胶囊（单击打字 / 按住说话调 API 转文字）+ 右侧功能方砖 + 最右透明极光 AI 键
        val focusManager = LocalFocusManager.current
        val keyboardController = LocalSoftwareKeyboardController.current
        val context = LocalContext.current
        val barView = LocalView.current
        val barDensity = LocalDensity.current
        val barScope = rememberCoroutineScope()
        val voiceRecorder = remember(context) { VoiceRecorder(context.applicationContext) }
        var isInputFocused by remember { mutableStateOf(false) }
        var isRecordingVoice by remember { mutableStateOf(false) }
        var isTapRecording by remember { mutableStateOf(false) }
        var isCancelVoiceZone by remember { mutableStateOf(false) }
        var recordingElapsedSec by remember { mutableIntStateOf(0) }
        var pendingTapRecordAfterPermission by remember { mutableStateOf(false) }
        var autoStartVoiceNonce by remember { mutableIntStateOf(0) }
        var voiceAmplitude by remember { mutableFloatStateOf(0f) }
        val latestOnVoiceAudioRecorded by rememberUpdatedState(onVoiceAudioRecorded)
        val latestIsInputFocused by rememberUpdatedState(isInputFocused)
        val latestCanRecord by rememberUpdatedState(!isAnalyzing && !isTranscribingVoice && !isRecordingVoice)
        val cancelSlidePx = remember(barDensity) { with(barDensity) { 52.dp.toPx() } }
        val moveSlopPx = remember(barDensity) { with(barDensity) { 18.dp.toPx() } }

        val micPermissionLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { granted ->
            val autoStart = pendingTapRecordAfterPermission
            pendingTapRecordAfterPermission = false
            if (granted) {
                if (autoStart) {
                    autoStartVoiceNonce++
                } else {
                    Toast.makeText(context, "麦克风已授权，点麦克风或按住输入框即可说话", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(context, "需要麦克风权限才能语音输入", Toast.LENGTH_SHORT).show()
            }
        }

        fun finishTapVoiceRecording(cancel: Boolean) {
            if (!isRecordingVoice) return
            isRecordingVoice = false
            isTapRecording = false
            isCancelVoiceZone = false
            voiceAmplitude = 0f
            if (cancel) {
                voiceRecorder.cancel()
            } else {
                barScope.launch {
                    val wav = voiceRecorder.stopAndBuildWav()
                    if (wav != null) {
                        barView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        latestOnVoiceAudioRecorded(wav)
                    } else {
                        Toast.makeText(context, "说话时间太短，已取消", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        fun startTapVoiceRecording() {
            if (!latestCanRecord) return
            val hasMicPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasMicPerm) {
                pendingTapRecordAfterPermission = true
                barView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                return
            }
            focusManager.clearFocus()
            keyboardController?.hide()
            val started = voiceRecorder.start { amp -> voiceAmplitude = amp }
            if (!started) {
                Toast.makeText(context, "麦克风启动失败，请检查录音权限", Toast.LENGTH_SHORT).show()
                return
            }
            isTapRecording = true
            isRecordingVoice = true
            isCancelVoiceZone = false
            voiceAmplitude = 0.15f
            barView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }

        LaunchedEffect(autoStartVoiceNonce) {
            if (autoStartVoiceNonce > 0) {
                startTapVoiceRecording()
            }
        }

        LaunchedEffect(isRecordingVoice, isTapRecording) {
            if (!isRecordingVoice) {
                recordingElapsedSec = 0
                return@LaunchedEffect
            }
            recordingElapsedSec = 0
            while (recordingElapsedSec < 60) {
                delay(1_000L)
                recordingElapsedSec++
            }
            // 满 60 秒自动结束并送去语音转文字（点按免提模式）
            if (isTapRecording && isRecordingVoice) {
                finishTapVoiceRecording(cancel = false)
            }
        }

        DisposableEffect(voiceRecorder) {
            onDispose { voiceRecorder.cancel() }
        }

        val isImeVisible = WindowInsets.isImeVisible
        var wasImeVisible by remember { mutableStateOf(false) }

        // 系统返回键或键盘自带收起键关闭软键盘时，自动失焦并恢复 4 枚多媒体输入按钮
        LaunchedEffect(isImeVisible) {
            if (wasImeVisible && !isImeVisible && isInputFocused) {
                focusManager.clearFocus()
            }
            wasImeVisible = isImeVisible
        }

        val expandedInput = isInputFocused && !isRecordingVoice
        val reduceMotionBar = rememberReduceMotion()
        val externalTools = remember(pinnedTools) { pinnedTools.distinct().take(3) }
        val foldedTools = remember(externalTools) { CaptureBarTool.entries.filterNot { it in externalTools } }
        // 防冗余：当外显刚好为默认 3 项（拍照/相册/附件）且仅「语音」未外显时，输入框内已常驻麦克风，自动隐藏多余的「+」键
        val onlyVoiceUnpinned = externalTools.size == 3 && foldedTools.size == 1 && foldedTools[0] == CaptureBarTool.VOICE
        val showPlusWhenUnfocused = foldedTools.isNotEmpty() && !onlyVoiceUnpinned
        val hasExternalTiles = externalTools.isNotEmpty()

        var isToolTrayOpen by remember { mutableStateOf(false) }
        var lastTrayDismissAtMs by remember { mutableLongStateOf(0L) }
        val popoverTools = remember(expandedInput, foldedTools) {
            if (expandedInput) CaptureBarTool.entries else foldedTools
        }

        // 录音 / 解析 / 列表为空时自动关闭浮层，不挡操作
        LaunchedEffect(isRecordingVoice, isAnalyzing, isParsingDocs, isTranscribingVoice, popoverTools) {
            if (isRecordingVoice || isAnalyzing || isParsingDocs || isTranscribingVoice || popoverTools.isEmpty()) {
                isToolTrayOpen = false
            }
        }
        BackHandler(enabled = isToolTrayOpen) {
            isToolTrayOpen = false
        }

        // 遵循 choreograph + emil-design-eng：整体入场 180ms / 退场 130ms（强 EaseOut），可随时打断反转，零逐项 stagger
        val trayProgress by animateFloatAsState(
            targetValue = if (isToolTrayOpen) 1f else 0f,
            animationSpec = tween(
                durationMillis = if (reduceMotionBar) 110 else if (isToolTrayOpen) 180 else 130,
                easing = TaskBrainMotion.EaseOut
            ),
            label = "captureToolTrayProgress"
        )

        fun toggleToolTray() {
            if (isToolTrayOpen) {
                isToolTrayOpen = false
            } else if (SystemClock.elapsedRealtime() - lastTrayDismissAtMs > 260L) {
                barView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                isToolTrayOpen = true
            }
        }

        fun triggerCaptureTool(tool: CaptureBarTool) {
            isToolTrayOpen = false
            when (tool) {
                CaptureBarTool.VOICE -> startTapVoiceRecording()
                CaptureBarTool.CAMERA -> {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    onRequestCamera()
                }
                CaptureBarTool.GALLERY -> {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    onRequestGallery()
                }
                CaptureBarTool.DOCUMENT -> {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    onRequestDocument()
                }
            }
        }

        val aboveBarPositionProvider = remember(barDensity) {
            object : PopupPositionProvider {
                override fun calculatePosition(
                    anchorBounds: IntRect,
                    windowSize: IntSize,
                    layoutDirection: LayoutDirection,
                    popupContentSize: IntSize
                ): IntOffset {
                    val gapPx = with(barDensity) { 10.dp.roundToPx() }
                    val marginPx = with(barDensity) { 14.dp.roundToPx() }
                    val maxX = (windowSize.width - popupContentSize.width - marginPx).coerceAtLeast(marginPx)
                    val x = (anchorBounds.right - popupContentSize.width).coerceIn(marginPx, maxX)
                    val y = (anchorBounds.top - popupContentSize.height - gapPx).coerceAtLeast(marginPx)
                    return IntOffset(x, y)
                }
            }
        }

        val toolsExpandProgress by animateFloatAsState(
            targetValue = if (!hasExternalTiles || expandedInput) 0f else 1f,
            animationSpec = if (reduceMotionBar) {
                tween(110)
            } else {
                spring(dampingRatio = 0.60f, stiffness = 340f)
            },
            label = "captureToolsQSpring"
        )
        val recordSquashScaleY by animateFloatAsState(
            targetValue = when {
                reduceMotionBar -> 1f
                isCancelVoiceZone -> 0.93f
                isRecordingVoice -> 1.06f
                else -> 1f
            },
            animationSpec = spring(dampingRatio = 0.50f, stiffness = 460f),
            label = "recordSquashY"
        )
        val recordSquashScaleX by animateFloatAsState(
            targetValue = when {
                reduceMotionBar -> 1f
                isCancelVoiceZone -> 0.97f
                isRecordingVoice -> 0.985f
                else -> 1f
            },
            animationSpec = spring(dampingRatio = 0.50f, stiffness = 460f),
            label = "recordSquashX"
        )
        val sendWakePulse = remember { Animatable(1f) }
        var prevCanSend by remember { mutableStateOf(canSend) }
        LaunchedEffect(canSend) {
            if (canSend && !prevCanSend && !reduceMotionBar) {
                sendWakePulse.snapTo(0.86f)
                sendWakePulse.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.44f, stiffness = 480f)
                )
            }
            prevCanSend = canSend
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // 1. 左侧烟熏液态玻璃输入胶囊（单击打字；未聚焦时按住 240ms 自动录音；挤压右侧工具或按住录音均有体积守恒液态形变）
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp)
                    .graphicsLayer {
                        if (!reduceMotionBar) {
                            val midPulse = kotlin.math.sin(toolsExpandProgress.coerceIn(0f, 1f) * kotlin.math.PI).toFloat()
                            transformOrigin = TransformOrigin(1f, 0.5f)
                            scaleX = recordSquashScaleX * (1f + midPulse * 0.015f)
                            scaleY = recordSquashScaleY * (1f - midPulse * 0.03f)
                        }
                    }
                    .liquidGlassSurface(
                        cornerRadius = 20.dp,
                        tokens = tokens,
                        elevation = if (tokens.isDark) 8.dp else 10.dp
                    )
                    .then(
                        if (isRecordingVoice) {
                            Modifier.border(
                                width = 1.dp,
                                color = (if (isCancelVoiceZone) tokens.semanticUrgent else tokens.accentBlue).copy(alpha = 0.72f),
                                shape = RoundedCornerShape(20.dp)
                            )
                        } else Modifier
                    )
                    .pointerInput(cancelSlidePx, moveSlopPx) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            if (latestIsInputFocused || !latestCanRecord) return@awaitEachGesture

                            // 240ms 内抬起、指针消失或明显滑动视为普通单击/滚动，放行给 BasicTextField 弹出键盘
                            var releasedOrMoved = false
                            this.withTimeoutOrNull(240L) {
                                while (true) {
                                    val ev = awaitPointerEvent(PointerEventPass.Initial)
                                    val ch = ev.changes.firstOrNull { it.id == down.id }
                                    if (ch == null || !ch.pressed) {
                                        releasedOrMoved = true
                                        break
                                    }
                                    val dist = (ch.position - down.position).getDistance()
                                    if (dist > moveSlopPx) {
                                        releasedOrMoved = true
                                        break
                                    }
                                }
                            }
                            if (releasedOrMoved) return@awaitEachGesture

                            // 达到 240ms 长按阈值：校验麦克风权限并开始按住录音
                            val hasMicPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (!hasMicPerm) {
                                barView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                return@awaitEachGesture
                            }

                            focusManager.clearFocus()
                            keyboardController?.hide()
                            val started = voiceRecorder.start { amp -> voiceAmplitude = amp }
                            if (!started) {
                                Toast.makeText(context, "麦克风启动失败，请检查录音权限", Toast.LENGTH_SHORT).show()
                                return@awaitEachGesture
                            }
                            // 防止启动麦克风期间手指已松开导致录音卡死在录制态
                            if (currentEvent.changes.none { it.id == down.id && it.pressed }) {
                                voiceRecorder.cancel()
                                return@awaitEachGesture
                            }

                            isRecordingVoice = true
                            isCancelVoiceZone = false
                            voiceAmplitude = 0.15f
                            barView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)

                            try {
                                while (true) {
                                    val ev = awaitPointerEvent(PointerEventPass.Initial)
                                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                    ch.consume()
                                    val dragUp = down.position.y - ch.position.y
                                    val nowCancel = dragUp > cancelSlidePx
                                    if (nowCancel != isCancelVoiceZone) {
                                        isCancelVoiceZone = nowCancel
                                        barView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    }
                                    if (!ch.pressed) break
                                }
                            } finally {
                                val cancelled = isCancelVoiceZone
                                isRecordingVoice = false
                                isCancelVoiceZone = false
                                voiceAmplitude = 0f
                                if (cancelled) {
                                    voiceRecorder.cancel()
                                } else {
                                    // 在 IO 协程异步停录写 WAV，杜绝阻塞 UI 主线程
                                    barScope.launch {
                                        val wav = voiceRecorder.stopAndBuildWav()
                                        if (wav != null) {
                                            barView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            latestOnVoiceAudioRecorded(wav)
                                        } else {
                                            Toast.makeText(context, "说话时间太短，已取消", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            }
                        }
                    }
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isRecordingVoice) {
                    val recTint = if (isCancelVoiceZone) tokens.semanticUrgent else tokens.accentBlue
                    val timerText = remember(recordingElapsedSec) {
                        val m = recordingElapsedSec / 60
                        val s = recordingElapsedSec % 60
                        "$m:${s.toString().padStart(2, '0')}"
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.5.dp)
                        ) {
                            val weights = listOf(0.55f, 0.85f, 1.0f, 0.78f, 0.50f)
                            weights.forEach { w ->
                                val barH = (5f + (voiceAmplitude.coerceIn(0.08f, 1f) * 13f * w)).dp
                                Box(
                                    modifier = Modifier
                                        .width(2.5.dp)
                                        .height(barH)
                                        .clip(CircleShape)
                                        .background(recTint)
                                )
                            }
                        }
                        Text(
                            text = timerText,
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                            color = recTint,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = when {
                                isTapRecording -> "正在录音..."
                                isCancelVoiceZone -> "松手取消"
                                else -> "松手转文字 · 上滑取消"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = recTint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (isTapRecording) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(tokens.surfaceSubtle)
                                    .bounceClick { finishTapVoiceRecording(cancel = true) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "取消录音",
                                    tint = tokens.textSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(tokens.accentBlue)
                                    .bounceClick { finishTapVoiceRecording(cancel = false) }
                                    .padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "完成录音并转文字",
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "完成",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                } else if (isTranscribingVoice) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 1.8.dp,
                            color = tokens.accentBlue
                        )
                        Text(
                            text = "语音转文字中...",
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.textSecondary,
                            maxLines = 1
                        )
                    }
                } else {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (inputText.isEmpty() && !isInputFocused) {
                        val breathState = LocalAuroraBreathState.current
                        val accentState = LocalAuroraAccentState.current
                        val reduceMotion = LocalReduceMotion.current
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(16.dp)
                                .drawBehind {
                                    val breathAlpha = if (reduceMotion) 0.78f else (0.18f + 0.74f * breathState.value)
                                    val baseCol = if (tokens.isDark) Color(0xFFF4F8FF) else tokens.accentBlue
                                    val glowCol = if (tokens.isDark) accentState.value else tokens.accentBlue
                                    val cr = CornerRadius(size.width * 0.5f, size.width * 0.5f)
                                    drawRoundRect(
                                        color = glowCol.copy(alpha = breathAlpha * 0.35f),
                                        topLeft = Offset(-1.5.dp.toPx(), -1.dp.toPx()),
                                        size = androidx.compose.ui.geometry.Size(size.width + 3.dp.toPx(), size.height + 2.dp.toPx()),
                                        cornerRadius = CornerRadius(size.width, size.width)
                                    )
                                    drawRoundRect(
                                        color = baseCol.copy(alpha = breathAlpha),
                                        cornerRadius = cr
                                    )
                                }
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

                if (!isAnalyzing && !isTranscribingVoice && !isRecordingVoice) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .bounceClick { startTapVoiceRecording() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "点击语音输入（或长按输入框说话）",
                            tint = tokens.textMuted.copy(alpha = 0.82f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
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
            }

            // 2. 自定义外显方砖 +「+」收纳折叠键 + 键盘液态挤压融合 + 锚定式悬浮气泡条
            val iconGlidePx = remember(barDensity) { with(barDensity) { 18.dp.toPx() } }
            val traySlidePx = remember(barDensity) { with(barDensity) { 8.dp.toPx() } }

            Box(contentAlignment = Alignment.CenterEnd) {
                if ((isToolTrayOpen || trayProgress > 0.01f) && popoverTools.isNotEmpty()) {
                    Popup(
                        popupPositionProvider = aboveBarPositionProvider,
                        onDismissRequest = {
                            isToolTrayOpen = false
                            lastTrayDismissAtMs = SystemClock.elapsedRealtime()
                        },
                        properties = PopupProperties(
                            focusable = false,
                            dismissOnBackPress = true,
                            dismissOnClickOutside = true
                        )
                    ) {
                        // 单层整体液态玻璃气泡条：从「+」锚点 scale(0.92→1) + alpha(0→1) + Y(+8dp→0)，无暗色遮罩，零子项 stagger
                        Row(
                            modifier = Modifier
                                .graphicsLayer {
                                    val p = trayProgress.coerceIn(0f, 1f)
                                    alpha = p
                                    if (reduceMotionBar) {
                                        scaleX = 1f
                                        scaleY = 1f
                                        translationY = 0f
                                    } else {
                                        transformOrigin = TransformOrigin(0.86f, 1f)
                                        val s = 0.92f + 0.08f * p
                                        scaleX = s
                                        scaleY = s
                                        translationY = (1f - p) * traySlidePx
                                    }
                                }
                                .liquidGlassSurface(
                                    cornerRadius = 18.dp,
                                    tokens = tokens,
                                    elevation = if (tokens.isDark) 12.dp else 14.dp
                                )
                                .padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            popoverTools.forEach { tool ->
                                CaptureBarTrayItem(
                                    tool = tool,
                                    enabled = isToolTrayOpen && !isAnalyzing && !isParsingDocs && !isTranscribingVoice,
                                    onClick = { triggerCaptureTool(tool) }
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 2.dp)
                                    .width(0.75.dp)
                                    .height(26.dp)
                                    .background(tokens.rimBorder.copy(alpha = 0.65f))
                            )
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .bounceClick {
                                        isToolTrayOpen = false
                                        onOpenToolCustomize()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = "自定义底部按键",
                                    tint = tokens.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "自定义",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    fontWeight = FontWeight.Medium,
                                    color = tokens.textMuted,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                if (!hasExternalTiles) {
                    // 纯极简全收纳模式：仅保留 1 枚「+」键，键盘弹起时原地零位移、点击即弹出全部 4 项工具
                    DetachedGlassIconCircle(
                        icon = Icons.Rounded.Add,
                        contentDescription = if (isToolTrayOpen) "收起工具条" else "展开语音/拍照/相册/附件（长按自定义）",
                        enabled = !isAnalyzing && !isParsingDocs,
                        iconSize = 24.dp,
                        iconRotation = if (reduceMotionBar) (if (isToolTrayOpen) 45f else 0f) else trayProgress * 45f,
                        onClick = { toggleToolTray() },
                        onLongClick = {
                            isToolTrayOpen = false
                            barView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            onOpenToolCustomize()
                        }
                    )
                } else {
                    Layout(
                        content = {
                            // Child 0: 展开键盘时收敛成的唯一「+」键（点击原地弹出全 4 项气泡条，长按直达自定义）
                            Box(
                                modifier = Modifier.graphicsLayer {
                                    val plusVis = (1f - toolsExpandProgress * 1.95f).coerceIn(0f, 1f)
                                    alpha = plusVis
                                    if (reduceMotionBar) {
                                        scaleX = 1f
                                        scaleY = 1f
                                        rotationZ = 0f
                                    } else {
                                        val mergeBulge = kotlin.math.sin(plusVis * kotlin.math.PI).toFloat()
                                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                                        scaleX = (0.58f + 0.42f * plusVis - mergeBulge * 0.10f).coerceIn(0.45f, 1.15f)
                                        scaleY = (0.72f + 0.28f * plusVis + mergeBulge * 0.14f).coerceIn(0.55f, 1.18f)
                                        rotationZ = (1f - plusVis) * 45f
                                    }
                                }
                            ) {
                                DetachedGlassIconCircle(
                                    icon = Icons.Rounded.Add,
                                    contentDescription = if (isToolTrayOpen) "收起工具条" else "展开采集工具（长按自定义）",
                                    enabled = !isAnalyzing && toolsExpandProgress < 0.5f,
                                    iconSize = 24.dp,
                                    iconRotation = if (reduceMotionBar) (if (isToolTrayOpen) 45f else 0f) else trayProgress * 45f,
                                    onClick = { toggleToolTray() },
                                    onLongClick = {
                                        isToolTrayOpen = false
                                        barView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                        onOpenToolCustomize()
                                    }
                                )
                            }

                            // Child 1: 用户自定义外显方砖（按设定顺序）+ 按需尾随「+」收纳键
                            val totalUnfocusedTiles = externalTools.size + if (showPlusWhenUnfocused) 1 else 0
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(if (totalUnfocusedTiles >= 4) 5.dp else 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val toolsClickable = !isAnalyzing && !isParsingDocs && toolsExpandProgress > 0.5f
                                externalTools.forEachIndexed { idx, tool ->
                                    val fromRight = (totalUnfocusedTiles - 1 - idx).coerceAtLeast(0)
                                    val delayFrac = (fromRight * 0.05f).coerceAtMost(0.15f)
                                    val glideMult = (0.6f + fromRight * 0.35f).coerceAtMost(1.55f)
                                    val phaseOffset = -0.10f - idx * 0.025f
                                    Box(
                                        modifier = Modifier.graphicsLayer {
                                            val denom = (1f - delayFrac).coerceAtLeast(0.7f)
                                            val p = ((toolsExpandProgress - delayFrac) / denom).coerceIn(0f, 1.14f)
                                            val clamped = p.coerceIn(0f, 1f)
                                            alpha = clamped
                                            if (reduceMotionBar) {
                                                scaleX = 1f
                                                scaleY = 1f
                                                translationX = 0f
                                            } else {
                                                val bulge = kotlin.math.sin((1f - clamped) * kotlin.math.PI).toFloat()
                                                transformOrigin = TransformOrigin(1f, 0.5f)
                                                scaleX = (0.38f + 0.62f * p).coerceIn(0.32f, 1.10f)
                                                scaleY = (0.76f + 0.24f * clamped + bulge * 0.15f - (p - clamped) * 0.32f).coerceIn(0.68f, 1.18f)
                                                translationX = (1f - p.coerceIn(0f, 1.06f)) * iconGlidePx * glideMult
                                            }
                                        }
                                    ) {
                                        DetachedGlassIconCircle(
                                            icon = captureToolIcon(tool),
                                            contentDescription = tool.label,
                                            enabled = toolsClickable && (tool != CaptureBarTool.VOICE || !isTranscribingVoice),
                                            iconRotation = captureToolIconRotation(tool),
                                            auroraPhaseOffset = phaseOffset,
                                            onClick = { triggerCaptureTool(tool) }
                                        )
                                    }
                                }
                                if (showPlusWhenUnfocused) {
                                    Box(
                                        modifier = Modifier.graphicsLayer {
                                            val p = (toolsExpandProgress * 1.08f).coerceIn(0f, 1.14f)
                                            val clamped = p.coerceIn(0f, 1f)
                                            alpha = clamped
                                            if (reduceMotionBar) {
                                                scaleX = 1f
                                                scaleY = 1f
                                                translationX = 0f
                                            } else {
                                                val bulge = kotlin.math.sin((1f - clamped) * kotlin.math.PI).toFloat()
                                                transformOrigin = TransformOrigin(1f, 0.5f)
                                                scaleX = (0.46f + 0.54f * p).coerceIn(0.42f, 1.10f)
                                                scaleY = (0.80f + 0.20f * clamped + bulge * 0.12f - (p - clamped) * 0.28f).coerceIn(0.72f, 1.14f)
                                                translationX = (1f - p.coerceIn(0f, 1.06f)) * iconGlidePx * 0.55f
                                            }
                                        }
                                    ) {
                                        DetachedGlassIconCircle(
                                            icon = Icons.Rounded.Add,
                                            contentDescription = if (isToolTrayOpen) "收起更多工具" else "展开更多工具（长按自定义）",
                                            enabled = toolsClickable,
                                            iconSize = 24.dp,
                                            iconRotation = if (reduceMotionBar) (if (isToolTrayOpen) 45f else 0f) else trayProgress * 45f,
                                            auroraPhaseOffset = -0.15f,
                                            onClick = { toggleToolTray() },
                                            onLongClick = {
                                                isToolTrayOpen = false
                                                barView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                                onOpenToolCustomize()
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    ) { measurables, constraints ->
                        val loose = constraints.copy(minWidth = 0, maxWidth = androidx.compose.ui.unit.Constraints.Infinity)
                        val plusPlaceable = measurables[0].measure(loose)
                        val rowPlaceable = measurables[1].measure(loose)
                        val collapsedW = plusPlaceable.width
                        val expandedW = rowPlaceable.width.coerceAtLeast(collapsedW)
                        val maxAllowedW = if (constraints.hasBoundedWidth) constraints.maxWidth.coerceAtLeast(collapsedW) else Int.MAX_VALUE
                        val rawWidth = collapsedW + (expandedW - collapsedW) * toolsExpandProgress
                        val maxAnimW = (expandedW * 1.06f).roundToInt().coerceAtMost(maxAllowedW)
                        val width = rawWidth.roundToInt().coerceIn(collapsedW.coerceAtMost(maxAnimW), maxAnimW).coerceAtLeast(0)
                        val height = maxOf(plusPlaceable.height, rowPlaceable.height)
                        layout(width, height) {
                            if (toolsExpandProgress < 0.65f) {
                                plusPlaceable.placeRelative(
                                    x = width - plusPlaceable.width,
                                    y = (height - plusPlaceable.height) / 2
                                )
                            }
                            if (toolsExpandProgress > 0.02f) {
                                rowPlaceable.placeRelative(
                                    x = width - rowPlaceable.width,
                                    y = (height - rowPlaceable.height) / 2
                                )
                            }
                        }
                    }
                }
            }

            // 3. 最右侧 CONCEPT D 透明液态玻璃极光星芒发送钮（就绪瞬间触发体积守恒液态果冻脉冲）
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .graphicsLayer {
                        val pulse = sendWakePulse.value
                        scaleX = 2f - pulse
                        scaleY = pulse
                    }
                    .bounceClick(enabled = canSend || isAnalyzing) {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        if (isAnalyzing) onCancelAnalyze() else onSubmit()
                    }
                    .auroraSquircleTileSurface(
                        cornerRadius = 10.5.dp,
                        tokens = tokens,
                        elevation = 0.dp,
                        transparentGlass = true,
                        auroraPhaseOffset = -0.17f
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
                        size = 25.dp,
                        auroraPhaseOffset = -0.17f,
                        modifier = Modifier.graphicsLayer {
                            alpha = if (canSend) 1f else 0.94f
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DetachedGlassIconCircle(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    iconSize: Dp = 22.dp,
    iconRotation: Float = 0f,
    auroraPhaseOffset: Float = -0.15f,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val tokens = LocalTaskBrainTokens.current
    val interactionModifier = if (onLongClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        val reduceMotion = rememberReduceMotion()
        val scale by animateFloatAsState(
            targetValue = if (isPressed && enabled) 0.94f else 1f,
            animationSpec = if (reduceMotion) tween(0) else tween(TaskBrainMotion.PRESS_MS, easing = TaskBrainMotion.EaseOut),
            label = "glassTileLongPressScale"
        )
        Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
                onLongClick = onLongClick
            )
    } else {
        Modifier.bounceClick(enabled = enabled, onClick = onClick)
    }

    Box(
        modifier = Modifier
            .size(40.dp)
            .then(interactionModifier)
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

private fun captureToolIcon(tool: CaptureBarTool): ImageVector = when (tool) {
    CaptureBarTool.VOICE -> Icons.Rounded.Mic
    CaptureBarTool.CAMERA -> Icons.Rounded.PhotoCamera
    CaptureBarTool.GALLERY -> Icons.Rounded.Image
    CaptureBarTool.DOCUMENT -> Icons.Rounded.AttachFile
}

private fun captureToolIconRotation(tool: CaptureBarTool): Float =
    if (tool == CaptureBarTool.DOCUMENT) 45f else 0f

@Composable
private fun CaptureBarTrayItem(
    tool: CaptureBarTool,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .bounceClick(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        val iconRot = captureToolIconRotation(tool)
        Icon(
            imageVector = captureToolIcon(tool),
            contentDescription = tool.label,
            tint = if (enabled) tokens.textPrimary else tokens.textMuted,
            modifier = Modifier
                .size(20.dp)
                .then(if (iconRot != 0f) Modifier.rotate(iconRot) else Modifier)
        )
        Text(
            text = tool.label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) tokens.textPrimary else tokens.textMuted,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * 底部输入栏多功能按键自定义面板（设置页折叠卡与首页长按「+」直达抽屉共享同一套实现）
 * - 顶部迷你实时预览条 + 一键切换「极简全收纳 (+) / 默认 3 项」
 * - 勾选外显 0..3 项，未勾选自动归入「+」悬浮气泡条，并支持左右调整外显顺序
 */
@Composable
fun CaptureBarCustomizeContent(
    pinnedTools: List<CaptureBarTool>,
    onUpdatePinnedTools: (List<CaptureBarTool>) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalTaskBrainTokens.current
    val context = LocalContext.current
    val cleanPinned = remember(pinnedTools) { pinnedTools.distinct().take(3) }
    val foldedTools = remember(cleanPinned) { CaptureBarTool.entries.filterNot { it in cleanPinned } }
    val onlyVoiceUnpinned = cleanPinned.size == 3 && foldedTools.size == 1 && foldedTools[0] == CaptureBarTool.VOICE
    val showPlusInPreview = foldedTools.isNotEmpty() && !onlyVoiceUnpinned
    val isAllFolded = cleanPinned.isEmpty()
    val isDefaultPreset = cleanPinned == CaptureBarTool.DEFAULT_PINNED

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. 所见即所得迷你底栏预览
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(15.dp),
            color = tokens.surfaceSubtle.copy(alpha = if (tokens.isDark) 0.65f else 0.90f),
            border = BorderStroke(0.75.dp, tokens.rimBorderStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "实时底栏预览",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.textSecondary
                    )
                    Text(
                        text = when {
                            isAllFolded -> "极简全收纳 · 点 + 弹出全部"
                            showPlusInPreview -> "外显 ${cleanPinned.size} 项 + 「+」收纳 ${foldedTools.size} 项"
                            else -> "外显 3 项（输入框含麦克风）"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.accentBlue
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // 模拟左侧输入胶囊（含内嵌麦克风）
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp),
                        shape = RoundedCornerShape(17.dp),
                        color = tokens.surfaceCard,
                        border = BorderStroke(0.75.dp, tokens.rimBorder),
                        tonalElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "输入或长按说话…",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = null,
                                tint = tokens.textMuted,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    cleanPinned.forEach { tool ->
                        Surface(
                            modifier = Modifier.size(34.dp),
                            shape = RoundedCornerShape(9.5.dp),
                            color = tokens.surfaceCard,
                            border = BorderStroke(0.75.dp, tokens.accentBlue.copy(alpha = 0.45f)),
                            tonalElevation = 0.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                val iconRot = captureToolIconRotation(tool)
                                Icon(
                                    imageVector = captureToolIcon(tool),
                                    contentDescription = tool.label,
                                    tint = tokens.textPrimary,
                                    modifier = Modifier
                                        .size(17.dp)
                                        .then(if (iconRot != 0f) Modifier.rotate(iconRot) else Modifier)
                                )
                            }
                        }
                    }
                    if (showPlusInPreview) {
                        Surface(
                            modifier = Modifier.size(34.dp),
                            shape = RoundedCornerShape(9.5.dp),
                            color = tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.20f else 0.12f),
                            border = BorderStroke(0.8.dp, tokens.accentBlue.copy(alpha = 0.6f)),
                            tonalElevation = 0.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "收纳键",
                                    tint = tokens.accentBlue,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                    Surface(
                        modifier = Modifier.size(34.dp),
                        shape = RoundedCornerShape(9.5.dp),
                        color = tokens.surfaceCard,
                        border = BorderStroke(0.75.dp, tokens.rimBorder),
                        tonalElevation = 0.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            GeminiFourPointStarIcon(size = 18.dp, auroraPhaseOffset = -0.17f)
                        }
                    }
                }
            }
        }

        // 2. 一键模式快切：极简全收纳 vs 默认 3 项
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .bounceClick { onUpdatePinnedTools(emptyList()) },
                shape = RoundedCornerShape(12.dp),
                color = if (isAllFolded) {
                    tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.20f else 0.12f)
                } else tokens.surfaceSubtle,
                border = BorderStroke(
                    if (isAllFolded) 0.9.dp else 0.65.dp,
                    if (isAllFolded) tokens.accentBlue else tokens.rimBorder
                ),
                tonalElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "全部收纳进「+」",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isAllFolded) FontWeight.Bold else FontWeight.Medium,
                        color = if (isAllFolded) tokens.accentBlue else tokens.textPrimary
                    )
                }
            }
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .bounceClick { onUpdatePinnedTools(CaptureBarTool.DEFAULT_PINNED) },
                shape = RoundedCornerShape(12.dp),
                color = if (isDefaultPreset) {
                    tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.20f else 0.12f)
                } else tokens.surfaceSubtle,
                border = BorderStroke(
                    if (isDefaultPreset) 0.9.dp else 0.65.dp,
                    if (isDefaultPreset) tokens.accentBlue else tokens.rimBorder
                ),
                tonalElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "默认 3 项外显",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isDefaultPreset) FontWeight.Bold else FontWeight.Medium,
                        color = if (isDefaultPreset) tokens.accentBlue else tokens.textPrimary
                    )
                }
            }
        }

        // 3. 逐项勾选外显（上限 3 项）与外显顺序调整
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            val orderedRows = remember(cleanPinned) {
                cleanPinned + CaptureBarTool.entries.filterNot { it in cleanPinned }
            }
            orderedRows.forEach { tool ->
                val pinnedIdx = cleanPinned.indexOf(tool)
                val isPinned = pinnedIdx >= 0
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .bounceClick {
                            if (isPinned) {
                                onUpdatePinnedTools(cleanPinned.filterNot { it == tool })
                            } else if (cleanPinned.size >= 3) {
                                Toast.makeText(context, "最多同时外显 3 枚按键，请先取消 1 项", Toast.LENGTH_SHORT).show()
                            } else {
                                onUpdatePinnedTools(cleanPinned + tool)
                            }
                        },
                    shape = RoundedCornerShape(13.dp),
                    color = if (isPinned) {
                        tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.13f else 0.08f)
                    } else tokens.surfaceSubtle.copy(alpha = 0.72f),
                    border = BorderStroke(
                        if (isPinned) 0.85.dp else 0.65.dp,
                        if (isPinned) tokens.accentBlue.copy(alpha = 0.55f) else tokens.rimBorder
                    ),
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(
                                    if (isPinned) tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.22f else 0.14f)
                                    else tokens.surfaceCard
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            val iconRot = captureToolIconRotation(tool)
                            Icon(
                                imageVector = captureToolIcon(tool),
                                contentDescription = null,
                                tint = if (isPinned) tokens.accentBlue else tokens.textSecondary,
                                modifier = Modifier
                                    .size(17.dp)
                                    .then(if (iconRot != 0f) Modifier.rotate(iconRot) else Modifier)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = tool.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.textPrimary
                                )
                                Text(
                                    text = if (isPinned) "外显 #${pinnedIdx + 1}" else "收纳于「+」",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    fontWeight = FontWeight.Medium,
                                    color = if (isPinned) tokens.accentBlue else tokens.textMuted
                                )
                            }
                            Text(
                                text = tool.description,
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isPinned && cleanPinned.size > 1) {
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(tokens.surfaceCard.copy(alpha = if (pinnedIdx > 0) 1f else 0.4f))
                                        .bounceClick(enabled = pinnedIdx > 0) {
                                            val next = cleanPinned.toMutableList()
                                            val item = next.removeAt(pinnedIdx)
                                            next.add(pinnedIdx - 1, item)
                                            onUpdatePinnedTools(next)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronLeft,
                                        contentDescription = "左移一位",
                                        tint = if (pinnedIdx > 0) tokens.textPrimary else tokens.textMuted.copy(alpha = 0.4f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(tokens.surfaceCard.copy(alpha = if (pinnedIdx < cleanPinned.lastIndex) 1f else 0.4f))
                                        .bounceClick(enabled = pinnedIdx < cleanPinned.lastIndex) {
                                            val next = cleanPinned.toMutableList()
                                            val item = next.removeAt(pinnedIdx)
                                            next.add(pinnedIdx + 1, item)
                                            onUpdatePinnedTools(next)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = "右移一位",
                                        tint = if (pinnedIdx < cleanPinned.lastIndex) tokens.textPrimary else tokens.textMuted.copy(alpha = 0.4f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(if (isPinned) tokens.accentBlue else Color.Transparent)
                                .border(
                                    width = if (isPinned) 0.dp else 1.2.dp,
                                    color = if (isPinned) Color.Transparent else tokens.rimBorderStrong,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isPinned) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "已外显",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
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
    var programmaticScrollDepth by remember { mutableIntStateOf(0) }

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
                if (programmaticScrollDepth == 0 && v != lastReported) {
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
        if (currentMod != safeValue && !listState.isScrollInProgress && programmaticScrollDepth == 0) {
            var delta = safeValue - currentMod
            if (delta > count / 2) delta -= count
            if (delta < -count / 2) delta += count
            val targetIdx = (currentIdx + delta).coerceIn(0, virtualCount - 1)
            programmaticScrollDepth++
            try {
                listState.animateScrollToItem(targetIdx)
            } finally {
                programmaticScrollDepth = (programmaticScrollDepth - 1).coerceAtLeast(0)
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
                                programmaticScrollDepth++
                                try {
                                    listState.animateScrollToItem(index)
                                } finally {
                                    programmaticScrollDepth = (programmaticScrollDepth - 1).coerceAtLeast(0)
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
                    // 第 1 页：紧凑月历（支持点击“YYYY年M月”原地切换 4×3 月份/年份快选）
                    var showMonthPicker by remember { mutableStateOf(false) }
                    var pickerYear by remember(visibleMonth) { mutableIntStateOf(visibleMonth.year) }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        if (showMonthPicker) pickerYear -= 1 else visibleMonth = visibleMonth.minusMonths(1)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.ChevronLeft,
                                    contentDescription = if (showMonthPicker) "上一年" else "上月",
                                    tint = tokens.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (showMonthPicker) tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.18f else 0.12f)
                                        else Color.Transparent
                                    )
                                    .clickable {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        if (!showMonthPicker) pickerYear = visibleMonth.year
                                        showMonthPicker = !showMonthPicker
                                    }
                                    .padding(horizontal = 4.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = if (showMonthPicker) "${pickerYear}年" else visibleMonth.format(monthFormatter),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = 14.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (showMonthPicker) tokens.accentBlue else tokens.textPrimary,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = if (showMonthPicker) "返回日历" else "快速选择年月",
                                    tint = if (showMonthPicker) tokens.accentBlue else tokens.textSecondary,
                                    modifier = Modifier
                                        .size(15.dp)
                                        .rotate(if (showMonthPicker) 180f else 0f)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        if (showMonthPicker) pickerYear += 1 else visibleMonth = visibleMonth.plusMonths(1)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.ChevronRight,
                                    contentDescription = if (showMonthPicker) "下一年" else "下月",
                                    tint = tokens.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (showMonthPicker) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.18f else 0.12f))
                                    .clickable {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        pickerYear = today.year
                                    }
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "今年",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.accentBlue,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        } else {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.18f else 0.12f))
                                        .clickable {
                                            visibleMonth = YearMonth.from(today)
                                            emitDateTime(today, parsedDateTime.hour, parsedDateTime.minute)
                                        }
                                        .padding(horizontal = 9.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "今天",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.accentBlue,
                                        maxLines = 1,
                                        softWrap = false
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
                                        .padding(horizontal = 9.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "明天",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = tokens.textSecondary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    if (showMonthPicker) {
                        val todayYm = remember(today) { YearMonth.from(today) }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (rowIdx in 0 until 3) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    for (colIdx in 0 until 4) {
                                        val monthNum = rowIdx * 4 + colIdx + 1
                                        val candidateYm = YearMonth.of(pickerYear, monthNum)
                                        val isCurrentVisible = candidateYm == visibleMonth
                                        val isThisMonth = candidateYm == todayYm
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(40.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .then(
                                                    when {
                                                        isCurrentVisible -> Modifier.background(tokens.accentBlue)
                                                        isThisMonth -> Modifier
                                                            .background(tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.16f else 0.10f))
                                                            .border(0.8.dp, tokens.accentBlue.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                                        else -> Modifier.background(
                                                            tokens.pillTrack.copy(alpha = if (tokens.isDark) 0.45f else 0.65f)
                                                        )
                                                    }
                                                )
                                                .clickable {
                                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                    visibleMonth = candidateYm
                                                    showMonthPicker = false
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${monthNum}月",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontSize = 13.sp,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                fontWeight = if (isCurrentVisible || isThisMonth) FontWeight.Bold else FontWeight.Medium,
                                                color = when {
                                                    isCurrentVisible -> tokens.onAccent
                                                    isThisMonth -> tokens.accentBlue
                                                    else -> tokens.textPrimary
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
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
    onDismissFinished: (() -> Unit)? = null,
    content: @Composable ColumnScope.(requestClose: () -> Unit) -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    val reduceMotion = rememberReduceMotion()
    val scrimColor = MaterialTheme.colorScheme.scrim
    val latestOnDismiss by rememberUpdatedState(onDismiss)
    val latestOnDismissFinished by rememberUpdatedState(onDismissFinished)

    var isRendered by remember { mutableStateOf(visible) }
    val progress = remember { Animatable(if (visible) 1f else 0f) }
    val dragExtraOffsetPx = remember { Animatable(0f) }
    val isDraggingHandle = remember { mutableStateOf(false) }
    val dragVisualOffsetY = remember { mutableFloatStateOf(0f) }
    val measuredHeightPx = remember { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()

    fun currentDragExtraY(): Float = if (isDraggingHandle.value) dragVisualOffsetY.floatValue else dragExtraOffsetPx.value

    LaunchedEffect(visible) {
        if (visible) {
            isRendered = true
            isDraggingHandle.value = false
            dragVisualOffsetY.floatValue = 0f
            dragExtraOffsetPx.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = if (reduceMotion) TaskBrainMotion.PRESS_MS else 240,
                    easing = if (reduceMotion) TaskBrainMotion.EaseOut else TaskBrainMotion.EaseDrawer
                )
            )
        } else if (isRendered) {
            progress.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = if (reduceMotion) 90 else TaskBrainMotion.TAB_ENTER_MS,
                    easing = TaskBrainMotion.EaseOut
                )
            )
            isDraggingHandle.value = false
            dragVisualOffsetY.floatValue = 0f
            dragExtraOffsetPx.snapTo(0f)
            isRendered = false
            latestOnDismissFinished?.invoke()
        }
    }

    BackHandler(enabled = visible) {
        latestOnDismiss()
    }

    if (!isRendered) return

    val sheetShape = remember { RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp) }
    val scrimInteraction = remember { MutableInteractionSource() }
    val panelInteraction = remember { MutableInteractionSource() }
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 72.dp.toPx() }
    val fastDismissMinDragPx = with(density) { 12.dp.toPx() }
    val rubberUpDimPx = with(density) { 48.dp.toPx() }
    val requestClose: () -> Unit = remember { { latestOnDismiss() } }

    Box(
        modifier = modifier
            .fillMaxSize()
            .zIndex(50f),
        contentAlignment = Alignment.BottomCenter
    ) {
        // 遮罩：drawBehind 直接读取动画进度与下拉拖拽联动，零离屏缓冲分配
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val dragFrac = if (!reduceMotion && measuredHeightPx.floatValue > 1f) {
                        (currentDragExtraY() / measuredHeightPx.floatValue).coerceIn(0f, 1f)
                    } else 0f
                    val alpha = (progress.value * (1f - dragFrac)).coerceIn(0f, 1f)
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
                .graphicsLayer {
                    val p = progress.value
                    measuredHeightPx.floatValue = size.height
                    if (reduceMotion) {
                        translationY = 0f
                        alpha = p.coerceIn(0f, 1f)
                    } else {
                        val dragExtra = currentDragExtraY()
                        // 退出时随 p 连续衔接当前下拉位置滑出底边，零跳变
                        translationY = ((1f - p) * size.height) + dragExtra * p
                        alpha = (p * 1.6f).coerceIn(0f, 1f)
                    }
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
                                    Modifier.pointerInput(dismissThresholdPx, rubberUpDimPx) {
                                        val velocityTracker = VelocityTracker()
                                        var rawDragY = 0f
                                        detectVerticalDragGestures(
                                            onDragStart = {
                                                velocityTracker.resetTracking()
                                                val liveY = dragExtraOffsetPx.value
                                                rawDragY = liveY
                                                dragVisualOffsetY.floatValue = liveY
                                                isDraggingHandle.value = true
                                                scope.launch { dragExtraOffsetPx.stop() }
                                            },
                                            onVerticalDrag = { change, dragAmount ->
                                                change.consume()
                                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                                rawDragY += dragAmount
                                                dragVisualOffsetY.floatValue = if (rawDragY >= 0f) {
                                                    rawDragY
                                                } else {
                                                    -TaskBrainMotion.rubberband(-rawDragY, rubberUpDimPx, constant = 0.55f)
                                                }
                                            },
                                            onDragEnd = {
                                                val vy = velocityTracker.calculateVelocity().y
                                                val releaseY = dragVisualOffsetY.floatValue
                                                val flickedBackUp = vy < -220f
                                                val fastDownFlick = (vy >= 110f && rawDragY > fastDismissMinDragPx) || vy >= 500f
                                                val shouldDismiss = !flickedBackUp && (rawDragY >= dismissThresholdPx || fastDownFlick)
                                                rawDragY = 0f
                                                if (shouldDismiss) {
                                                    scope.launch {
                                                        dragExtraOffsetPx.snapTo(releaseY.coerceAtLeast(0f))
                                                        isDraggingHandle.value = false
                                                    }
                                                    latestOnDismiss()
                                                } else {
                                                    scope.launch {
                                                        dragExtraOffsetPx.snapTo(releaseY)
                                                        isDraggingHandle.value = false
                                                        dragExtraOffsetPx.animateTo(
                                                            targetValue = 0f,
                                                            animationSpec = spring(dampingRatio = 0.84f, stiffness = 520f),
                                                            initialVelocity = vy
                                                        )
                                                    }
                                                }
                                            },
                                            onDragCancel = {
                                                val releaseY = dragVisualOffsetY.floatValue
                                                rawDragY = 0f
                                                scope.launch {
                                                    dragExtraOffsetPx.snapTo(releaseY)
                                                    isDraggingHandle.value = false
                                                    dragExtraOffsetPx.animateTo(
                                                        targetValue = 0f,
                                                        animationSpec = spring(dampingRatio = 0.84f, stiffness = 520f)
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
