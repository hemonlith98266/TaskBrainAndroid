package com.hemon.taskbrain.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.hemon.taskbrain.R
import com.hemon.taskbrain.data.settings.ThemeMode

/**
 * 双主题艺术品级光影与材质令牌：
 * - 深色：暗夜黑曜石氛围舞台 (#06070A + #18223D 光晕) + 去硬框实体纸票 + 5层菲涅尔液态玻璃
 * - 浅色：温润白瓷与羊皮棉纸 (#EEF1F6 亚麻灰底 + #FFFFFF->#FAFBFD 珍珠白纸票 + 冷蓝双层环境柔影 + 通透冷水晶)
 */
@Immutable
data class TaskBrainTokens(
    val isDark: Boolean,
    // L0 氛围画布舞台
    val bgCanvas: Color,
    val bgCanvasBottom: Color,
    val bgAmbientTop: Color,
    val bgAmbientMid: Color,
    // L1/L2 实体表面微渐变（绝不使用死板单色块）
    val surfaceCard: Color,
    val surfaceCardStart: Color,
    val surfaceCardEnd: Color,
    val surfaceCardElevated: Color,
    val surfaceSubtle: Color,
    val pillTrack: Color,
    // 顶部微光受光棱线 & 阴影色
    val topSpecularHighlight: Color,
    val rimBorder: Color,
    val rimBorderStrong: Color,
    val shadowAmbient: Color,
    val shadowContact: Color,
    // L3 5层菲涅尔液态水晶玻璃
    val glassBgTop: Color,
    val glassBgBottom: Color,
    val glassBg: Color,
    val glassVolumeTop: Color,
    val glassVolumeBottom: Color,
    val glassFresnelTop: Color,
    val glassFresnelSide: Color,
    val glassFresnelBottom: Color,
    val glassActivePillTop: Color,
    val glassActivePillBottom: Color,
    val glassBorderTop: Color,
    val glassBorderBottom: Color,
    // 文字层级
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    // 雅致克制语义色（低饱和高级感，拒绝廉价荧光原色）
    val accentBlue: Color,
    val onAccent: Color,
    val semanticIndigo: Color,
    val semanticGreen: Color,
    val semanticWarning: Color,
    val semanticUrgent: Color,
    val stampColor: Color,
    // 实体票据右侧存根斜向渐变色板
    val stubUrgentStart: Color,
    val stubUrgentEnd: Color,
    val stubUrgentFg: Color,
    val stubImportantStart: Color,
    val stubImportantEnd: Color,
    val stubImportantFg: Color,
    val stubNormalStart: Color,
    val stubNormalEnd: Color,
    val stubNormalFg: Color,
    val stubDoneStart: Color,
    val stubDoneEnd: Color,
    val stubDoneFg: Color,
    val stubArchivedStart: Color,
    val stubArchivedEnd: Color,
    val stubArchivedFg: Color,
    // 兼容访问
    val stubUrgentBg: Color,
    val stubImportantBg: Color,
    val stubNormalBg: Color,
    val stubDoneBg: Color,
    val stubArchivedBg: Color,
    // 实体锯齿缝与模切落差影
    val perforationGapColor: Color,
    val perforationDropShadow: Color,
    val hatchLineColor: Color
) {
    fun weightAccent(weight: Int): Color = when {
        weight >= 90 -> stubUrgentFg
        weight >= 70 -> stubImportantFg
        else -> stubNormalFg
    }

    fun stubGradientForWeight(weight: Int): Pair<Color, Color> = when {
        weight >= 90 -> stubUrgentStart to stubUrgentEnd
        weight >= 70 -> stubImportantStart to stubImportantEnd
        else -> stubNormalStart to stubNormalEnd
    }

    fun stubBgForWeight(weight: Int): Color = when {
        weight >= 90 -> stubUrgentBg
        weight >= 70 -> stubImportantBg
        else -> stubNormalBg
    }
}

val DarkTaskBrainTokens = TaskBrainTokens(
    isDark = true,
    // 纯黑 OLED 舞台，顶部由 TaskBrainCanvas 绘制常驻 Gemini 动态极光
    bgCanvas = Color(0xFF000000),
    bgCanvasBottom = Color(0xFF050608),
    bgAmbientTop = Color(0xFF1E3A8A),
    bgAmbientMid = Color(0xFF0E1324),
    surfaceCard = Color(0xCC111319),
    surfaceCardStart = Color(0xCC161922),
    surfaceCardEnd = Color(0xE00B0D12),
    surfaceCardElevated = Color(0xE6181B24),
    surfaceSubtle = Color(0x99202430),
    pillTrack = Color(0x9912141B),
    topSpecularHighlight = Color(0x22FFFFFF),
    rimBorder = Color(0x16FFFFFF),
    rimBorderStrong = Color(0x28FFFFFF),
    shadowAmbient = Color(0x44000000),
    shadowContact = Color(0x28000000),
    glassBgTop = Color(0x881A1E28),
    glassBgBottom = Color(0xA6101218),
    glassBg = Color(0x99141720),
    glassVolumeTop = Color(0x1CFFFFFF),
    glassVolumeBottom = Color(0x26000000),
    glassFresnelTop = Color(0x56FFFFFF),
    glassFresnelSide = Color(0x14FFFFFF),
    glassFresnelBottom = Color(0x2CFFFFFF),
    glassActivePillTop = Color(0x32FFFFFF),
    glassActivePillBottom = Color(0x16FFFFFF),
    glassBorderTop = Color(0x42FFFFFF),
    glassBorderBottom = Color(0x18FFFFFF),
    textPrimary = Color(0xFFF6F7FA),
    textSecondary = Color(0xFF949CAE),
    textMuted = Color(0xFF636B7C),
    accentBlue = Color(0xFF62A0FF),
    onAccent = Color(0xFF041426),
    semanticIndigo = Color(0xFF6E7BF2),
    semanticGreen = Color(0xFF34D399),
    semanticWarning = Color(0xFFF29D4B),
    semanticUrgent = Color(0xFFF2635A),
    stampColor = Color(0xFFE04A42),
    stubUrgentStart = Color(0xFF3A2023),
    stubUrgentEnd = Color(0xFF271518),
    stubUrgentFg = Color(0xFFF2635A),
    stubImportantStart = Color(0xFF38291A),
    stubImportantEnd = Color(0xFF261C12),
    stubImportantFg = Color(0xFFF29D4B),
    stubNormalStart = Color(0xFF212B40),
    stubNormalEnd = Color(0xFF161E2E),
    stubNormalFg = Color(0xFF68A4FF),
    stubDoneStart = Color(0xFF1E3328),
    stubDoneEnd = Color(0xFF14241C),
    stubDoneFg = Color(0xFF34D399),
    stubArchivedStart = Color(0xFF252832),
    stubArchivedEnd = Color(0xFF1C1E26),
    stubArchivedFg = Color(0xFF8E95A5),
    stubUrgentBg = Color(0xFF341D20),
    stubImportantBg = Color(0xFF332518),
    stubNormalBg = Color(0xFF1E283C),
    stubDoneBg = Color(0xFF1A2E23),
    stubArchivedBg = Color(0xFF232630),
    perforationGapColor = Color(0xFF000000),
    perforationDropShadow = Color(0x36000000),
    hatchLineColor = Color(0x16FFFFFF)
)

val LightTaskBrainTokens = TaskBrainTokens(
    isDark = false,
    // 画布永远比珍珠白卡片暗半阶，零边框自然浮雕！
    bgCanvas = Color(0xFFEEF1F6),
    bgCanvasBottom = Color(0xFFE7ECF3),
    bgAmbientTop = Color(0xFFDCE8FA),
    bgAmbientMid = Color(0xFFE8EFF9),
    surfaceCard = Color(0xFFFFFFFF),
    surfaceCardStart = Color(0xFFFFFFFF),
    surfaceCardEnd = Color(0xFFFAFBFD),
    surfaceCardElevated = Color(0xFFFFFFFF),
    surfaceSubtle = Color(0xFFEAEFF7),
    pillTrack = Color(0xFFE4E9F2),
    topSpecularHighlight = Color(0xF5FFFFFF),
    rimBorder = Color(0x0E0F1E38),
    rimBorderStrong = Color(0x1C0F1E38),
    shadowAmbient = Color(0x161B2E4B),
    shadowContact = Color(0x0D0F172A),
    glassBgTop = Color(0xE8FFFFFF),
    glassBgBottom = Color(0xD8F2F6FC),
    glassBg = Color(0xE0FFFFFF),
    glassVolumeTop = Color(0xA6FFFFFF),
    glassVolumeBottom = Color(0x0C1B2E4B),
    glassFresnelTop = Color(0xFAFFFFFF),
    glassFresnelSide = Color(0x10142646),
    glassFresnelBottom = Color(0x24142646),
    glassActivePillTop = Color(0xFFFFFFFF),
    glassActivePillBottom = Color(0xFFF3F6FB),
    glassBorderTop = Color(0xFFFFFFFF),
    glassBorderBottom = Color(0x20142646),
    textPrimary = Color(0xFF141821),
    textSecondary = Color(0xFF5D6678),
    textMuted = Color(0xFF8F99AC),
    // 雅致群青陶瓷蓝，告别刺眼荧光蓝
    accentBlue = Color(0xFF2868C7),
    onAccent = Color.White,
    semanticIndigo = Color(0xFF5558C9),
    semanticGreen = Color(0xFF1E824C),
    semanticWarning = Color(0xFFC46A14),
    semanticUrgent = Color(0xFFC93A32),
    stampColor = Color(0xFFC9382E),
    // 温润羊皮棉纸副券色板
    stubUrgentStart = Color(0xFFFDF0EC),
    stubUrgentEnd = Color(0xFFF6DFD8),
    stubUrgentFg = Color(0xFFC93A32),
    stubImportantStart = Color(0xFFFEF6E8),
    stubImportantEnd = Color(0xFFF6E6CB),
    stubImportantFg = Color(0xFFC46A14),
    stubNormalStart = Color(0xFFEEF4FC),
    stubNormalEnd = Color(0xFFDFEAF7),
    stubNormalFg = Color(0xFF2563BE),
    stubDoneStart = Color(0xFFECF7F0),
    stubDoneEnd = Color(0xFFDCEEE3),
    stubDoneFg = Color(0xFF1E824C),
    stubArchivedStart = Color(0xFFF0F2F7),
    stubArchivedEnd = Color(0xFFE5E9F0),
    stubArchivedFg = Color(0xFF64748B),
    stubUrgentBg = Color(0xFFFAE8E3),
    stubImportantBg = Color(0xFFFAEFDB),
    stubNormalBg = Color(0xFFE7F0FA),
    stubDoneBg = Color(0xFFE4F3EA),
    stubArchivedBg = Color(0xFFECEFF4),
    perforationGapColor = Color(0xFFEEF1F6),
    perforationDropShadow = Color(0x140F172A),
    hatchLineColor = Color(0x141B2E4B)
)

val LocalTaskBrainTokens = staticCompositionLocalOf { DarkTaskBrainTokens }

/**
 * 静态兜底极光色相（兼容旧读取方，避免周期性刷新触发卡片全量重组）。
 */
val LocalAuroraAccentColor = compositionLocalOf { Color(0xFF4F7CFF) }

/**
 * 实时动态极光主色相状态容器：仅供绘制阶段（drawBehind）或轻量子图标读取，
 * 彻底避免设置页与全部页在极光流动时触发卡片重组和阴影重建卡顿。
 */
val LocalAuroraAccentState = staticCompositionLocalOf<State<Color>> { mutableStateOf(Color(0xFF4F7CFF)) }

/**
 * 实时动态极光连续相位（0f..1f）：供绘制阶段按顶部/底部错相读取，零重组同步双极光色相。
 */
val LocalAuroraPhaseState = staticCompositionLocalOf<State<Float>> { mutableStateOf(0f) }

/**
 * 实时动态极光呼吸波（0f..1f）：供卡片微光边框与玻璃高光在绘制阶段同步呼吸，零重组。
 */
val LocalAuroraBreathState = staticCompositionLocalOf<State<Float>> { mutableStateOf(0.5f) }

/**
 * 全局系统「减弱动效」开关（主题根部仅查询一次 ContentResolver，避免每枚按钮重复 IPC 查询）
 */
val LocalReduceMotion = staticCompositionLocalOf { false }

/**
 * 1:1 对齐参考视频 Google Gemini 暗夜四色极光宝石光谱：
 * 璀璨电光宝蓝 → 翡翠极光祖母绿 → 鎏金暖琥珀 → 玫瑰洋红绯紫（纯净单色系主副层次，零混色发灰）
 */
private val AuroraHueStops = listOf(
    Triple(Color(0xFF145CF5), Color(0xFF3E4CFF), Color(0xFF2FA8FF)), // 0.00 深海宝蓝 / 靛蓝 / 冰天蓝芯
    Triple(Color(0xFF0DCC6B), Color(0xFF0A9E7E), Color(0xFF2CE68E)), // 0.25 温润北极光翡翠绿 / 青碧 / 翠亮芯
    Triple(Color(0xFFDB911C), Color(0xFFA85414), Color(0xFFF6B747)), // 0.50 温润暖鎏金 / 暖铜 / 晨金亮芯
    Triple(Color(0xFFC2296B), Color(0xFF6B2DD6), Color(0xFFEC5DA8))  // 0.75 暗珊瑚绯红 / 紫罗兰 / 绯粉亮芯
)

/**
 * 浅色模式专享云雾极光色带（晴空蓝 → 翡翠薄荷 → 柔杏暖金 → 淡丁香紫），保证冰白底通透不发灰
 */
private val AuroraLightCanvasStops = listOf(
    Triple(Color(0xFF3B82F6), Color(0xFF6366F1), Color(0xFF38BDF8)), // 晴空蓝 / 靛蓝
    Triple(Color(0xFF10B981), Color(0xFF14B8A6), Color(0xFF34D399)), // 翡翠薄荷 / 碧青
    Triple(Color(0xFFF59E0B), Color(0xFFFB923C), Color(0xFFFBBF24)), // 柔杏暖金 / 晨光琥珀
    Triple(Color(0xFF8B5CF6), Color(0xFFEC4899), Color(0xFFA78BFA))  // 淡紫罗兰 / 樱绯红
)

/**
 * 专供图标与玻璃棱光的高饱和宝石渐变色盘（与 V3-A B方案水面极光严格同相位，蓝→冰青→翡翠丝滑衔接）
 */
private val AuroraIconDarkStops = listOf(
    Triple(Color(0xFF5CA8FF), Color(0xFF38BDF8), Color(0xFF818CF8)), // 深海钴蓝 → 晴空 → 靛紫
    Triple(Color(0xFF33E68F), Color(0xFF2DD4BF), Color(0xFF38BDF8)), // 翡翠绿 → 冰青碧 → 冰蓝
    Triple(Color(0xFFFAD04B), Color(0xFFFB923C), Color(0xFFF59E0B)), // 鎏金 → 琥珀橙 → 暖金
    Triple(Color(0xFFF56B94), Color(0xFFA855F7), Color(0xFF60A5FA))  // 珊瑚绯红 → 紫罗兰 → 钴蓝
)

private val AuroraIconLightStops = listOf(
    Triple(Color(0xFF0284C7), Color(0xFF2563EB), Color(0xFF6366F1)), // 晴空蓝 → 皇家蓝 → 靛蓝
    Triple(Color(0xFF059669), Color(0xFF0D9488), Color(0xFF0284C7)), // 祖母绿 → 孔雀青 → 湖蓝
    Triple(Color(0xFFD97706), Color(0xFFEA580C), Color(0xFFE11D48)), // 鎏金 → 焦糖橙 → 绯红
    Triple(Color(0xFF7C3AED), Color(0xFFDB2777), Color(0xFF2563EB))  // 紫罗兰 → 玫红 → 宝石蓝
)

private fun warpAuroraHueB(rawPhase: Float): Float {
    val tau = rawPhase * 6.283185307179586
    // B方案 C∞ 无穷阶光滑周期相位扭曲：蓝 35% / 翡翠绿 33% / 黄 15% / 绯紫 17%
    return (rawPhase - 0.070 * kotlin.math.sin(tau) + 0.066 * kotlin.math.cos(tau)).toFloat()
}

private fun blendFourCyclicColors(
    c0: Color,
    c1: Color,
    c2: Color,
    c3: Color,
    phase: Float,
    bgBridge: Color
): Color {
    // 与 AGSL 1:1 同源：三次余弦软瓣 + 蓝→绿象限冰青过渡桥（两端值与导数皆归零，零亮度凹陷）
    val p = warpAuroraHueB(phase)
    val a = (p * 6.283185307179586).toDouble()
    val ca = kotlin.math.cos(a).toFloat()
    val sa = kotlin.math.sin(a).toFloat()
    val u0 = 0.5f + 0.5f * ca
    val u1 = 0.5f + 0.5f * sa
    val u2 = 0.5f - 0.5f * ca
    val u3 = 0.5f - 0.5f * sa
    val w0 = u0 * u0 * u0
    val w1 = u1 * u1 * u1
    val w2 = u2 * u2 * u2
    val w3 = u3 * u3 * u3
    val bgMid = ca.coerceAtLeast(0f) * sa.coerceAtLeast(0f)
    val wBg = bgMid * bgMid * 2.2f
    val invSum = 1f / (w0 + w1 + w2 + w3 + wBg).coerceAtLeast(0.0001f)
    return Color(
        red = ((c0.red * w0 + c1.red * w1 + c2.red * w2 + c3.red * w3 + bgBridge.red * wBg) * invSum).coerceIn(0f, 1f),
        green = ((c0.green * w0 + c1.green * w1 + c2.green * w2 + c3.green * w3 + bgBridge.green * wBg) * invSum).coerceIn(0f, 1f),
        blue = ((c0.blue * w0 + c1.blue * w1 + c2.blue * w2 + c3.blue * w3 + bgBridge.blue * wBg) * invSum).coerceIn(0f, 1f),
        alpha = 1f
    )
}

/**
 * 完整极光色相无穷阶光滑循环（B方案：深海宝蓝 → 冰青碧 → 翡翠绿 → 鎏金琥珀 → 珊瑚绯紫）
 */
fun sampleAuroraHuePalette(phase: Float, isDark: Boolean = true): Triple<Color, Color, Color> {
    val stops = if (isDark) AuroraHueStops else AuroraLightCanvasStops
    val bridge0 = if (isDark) Color(0xFF0AADDB) else Color(0xFF0EA5E9)
    val bridge1 = if (isDark) Color(0xFF0D94B8) else Color(0xFF06B6D4)
    val bridge2 = if (isDark) Color(0xFF28D8E6) else Color(0xFF22D3EE)
    return Triple(
        blendFourCyclicColors(stops[0].first, stops[1].first, stops[2].first, stops[3].first, phase, bridge0),
        blendFourCyclicColors(stops[0].second, stops[1].second, stops[2].second, stops[3].second, phase, bridge1),
        blendFourCyclicColors(stops[0].third, stops[1].third, stops[2].third, stops[3].third, phase, bridge2)
    )
}

/**
 * 采样与当前极光相位同步的 3 色宝石渐变（仅在绘制阶段调用，零重组，与 AGSL B方案 1:1 同源）
 */
fun sampleAuroraIconGradient(phase: Float, isDark: Boolean): List<Color> {
    val stops = if (isDark) AuroraIconDarkStops else AuroraIconLightStops
    val bridge0 = if (isDark) Color(0xFF22D3EE) else Color(0xFF0284C7)
    val bridge1 = if (isDark) Color(0xFF2DD4BF) else Color(0xFF0891B2)
    val bridge2 = if (isDark) Color(0xFF38BDF8) else Color(0xFF0EA5E9)
    return listOf(
        blendFourCyclicColors(stops[0].first, stops[1].first, stops[2].first, stops[3].first, phase, bridge0),
        blendFourCyclicColors(stops[0].second, stops[1].second, stops[2].second, stops[3].second, phase, bridge1),
        blendFourCyclicColors(stops[0].third, stops[1].third, stops[2].third, stops[3].third, phase, bridge2)
    )
}

fun weightShortLabel(weight: Int): String = when {
    weight >= 90 -> "死磕"
    weight >= 70 -> "重点"
    else -> "常规"
}

fun weightLevelLabel(weight: Int): String = when {
    weight >= 90 -> "紧急死磕"
    weight >= 70 -> "重点推进"
    else -> "常规待办"
}

private val FullDarkColorScheme = darkColorScheme(
    primary = DarkTaskBrainTokens.accentBlue,
    onPrimary = DarkTaskBrainTokens.onAccent,
    primaryContainer = Color(0xFF182C4C),
    onPrimaryContainer = Color(0xFFD6E9FF),
    secondary = DarkTaskBrainTokens.semanticIndigo,
    onSecondary = Color.White,
    tertiary = DarkTaskBrainTokens.semanticWarning,
    background = DarkTaskBrainTokens.bgCanvas,
    onBackground = DarkTaskBrainTokens.textPrimary,
    surface = DarkTaskBrainTokens.surfaceCard,
    onSurface = DarkTaskBrainTokens.textPrimary,
    surfaceVariant = DarkTaskBrainTokens.surfaceSubtle,
    onSurfaceVariant = DarkTaskBrainTokens.textSecondary,
    surfaceContainerLowest = Color(0xFF06070A),
    surfaceContainerLow = Color(0xFF13151C),
    surfaceContainer = Color(0xFF191B22),
    surfaceContainerHigh = Color(0xFF20232C),
    surfaceContainerHighest = Color(0xFF282C38),
    outline = DarkTaskBrainTokens.rimBorderStrong,
    outlineVariant = DarkTaskBrainTokens.rimBorder,
    inverseSurface = Color(0xFFF4F6FA),
    inverseOnSurface = Color(0xFF141821),
    scrim = Color(0xAD000000),
    error = DarkTaskBrainTokens.semanticUrgent,
    errorContainer = Color(0xFF3E191C),
    onErrorContainer = Color(0xFFFFB4AB)
)

private val FullLightColorScheme = lightColorScheme(
    primary = LightTaskBrainTokens.accentBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDFECFF),
    onPrimaryContainer = Color(0xFF0A2E66),
    secondary = LightTaskBrainTokens.semanticIndigo,
    onSecondary = Color.White,
    tertiary = LightTaskBrainTokens.semanticWarning,
    background = LightTaskBrainTokens.bgCanvas,
    onBackground = LightTaskBrainTokens.textPrimary,
    surface = LightTaskBrainTokens.surfaceCard,
    onSurface = LightTaskBrainTokens.textPrimary,
    surfaceVariant = LightTaskBrainTokens.surfaceSubtle,
    onSurfaceVariant = LightTaskBrainTokens.textSecondary,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF6F8FC),
    surfaceContainer = Color(0xFFEEF1F6),
    surfaceContainerHigh = Color(0xFFE6EBF3),
    surfaceContainerHighest = Color(0xFFDEE5F0),
    outline = LightTaskBrainTokens.rimBorderStrong,
    outlineVariant = LightTaskBrainTokens.rimBorder,
    inverseSurface = Color(0xFF181C24),
    inverseOnSurface = Color(0xFFF4F6FA),
    scrim = Color(0x4D0F1B33),
    error = LightTaskBrainTokens.semanticUrgent,
    errorContainer = Color(0xFFFCEAE6),
    onErrorContainer = Color(0xFF8C1D18)
)

/**
 * 华为官方免费商用鸿蒙黑体（HarmonyOS Sans SC）
 * 覆盖常规/中等/粗体三档字重，Compose 自动按字重就近匹配 SemiBold / ExtraBold / Black
 */
val HarmonyOsSansFontFamily = FontFamily(
    Font(R.font.harmonyos_sans_sc_regular, FontWeight.Normal),
    Font(R.font.harmonyos_sans_sc_medium, FontWeight.Medium),
    Font(R.font.harmonyos_sans_sc_bold, FontWeight.Bold)
)

private val BaseTypography = Typography()

private val TaskBrainTypography = Typography(
    displayLarge = BaseTypography.displayLarge.copy(fontFamily = HarmonyOsSansFontFamily),
    displayMedium = BaseTypography.displayMedium.copy(fontFamily = HarmonyOsSansFontFamily),
    displaySmall = BaseTypography.displaySmall.copy(fontFamily = HarmonyOsSansFontFamily),
    headlineLarge = TextStyle(
        fontFamily = HarmonyOsSansFontFamily,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = HarmonyOsSansFontFamily,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp
    ),
    headlineSmall = BaseTypography.headlineSmall.copy(fontFamily = HarmonyOsSansFontFamily),
    titleLarge = TextStyle(
        fontFamily = HarmonyOsSansFontFamily,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = HarmonyOsSansFontFamily,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = (-0.1).sp
    ),
    titleSmall = BaseTypography.titleSmall.copy(fontFamily = HarmonyOsSansFontFamily),
    bodyLarge = BaseTypography.bodyLarge.copy(fontFamily = HarmonyOsSansFontFamily),
    bodyMedium = TextStyle(
        fontFamily = HarmonyOsSansFontFamily,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    bodySmall = TextStyle(
        fontFamily = HarmonyOsSansFontFamily,
        fontSize = 12.5.sp,
        lineHeight = 17.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = BaseTypography.labelLarge.copy(fontFamily = HarmonyOsSansFontFamily),
    labelMedium = TextStyle(
        fontFamily = HarmonyOsSansFontFamily,
        fontSize = 12.5.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium
    ),
    labelSmall = TextStyle(
        fontFamily = HarmonyOsSansFontFamily,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium
    )
)

@Composable
fun TaskBrainTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val tokens = if (useDark) DarkTaskBrainTokens else LightTaskBrainTokens
    val colorScheme = if (useDark) FullDarkColorScheme else FullLightColorScheme
    val context = androidx.compose.ui.platform.LocalContext.current
    val reduceMotion = androidx.compose.runtime.remember(context) {
        runCatching {
            android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }

    CompositionLocalProvider(
        LocalTaskBrainTokens provides tokens,
        LocalReduceMotion provides reduceMotion
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TaskBrainTypography,
            content = content
        )
    }
}
