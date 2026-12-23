package com.hemon.taskbrain.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * 深空黑曜石 · 液态玻璃金融美学色彩令牌 (obsidian-glass-ui)
 */
object ObsidianColors {
    // 表面与基底
    val BgCanvas = Color(0xFF0A0B0E)
    val BgAmbientTop = Color(0xFF181E34)
    val SurfaceCard = Color(0xFF16171C)
    val SurfaceCardElevated = Color(0xFF1C1D23)
    val SurfaceSubtle = Color(0xFF23252C)
    val SurfacePillTrack = Color(0xFF13151B)

    // 液态玻璃与微光描边
    val GlassBg = Color(0xD61A1C24)
    val GlassActivePill = Color(0x30FFFFFF)
    val GlassBorder = Color(0x2EFFFFFF)
    val RimBorder = Color(0x14FFFFFF)
    val RimBorderStrong = Color(0x24FFFFFF)

    // 文字阶梯
    val TextPrimary = Color(0xFFF5F6F8)
    val TextSecondary = Color(0xFF969AA4)
    val TextMuted = Color(0xFF636874)

    // 4 语义色彩纪律
    val AccentBlue = Color(0xFF4DA3FF)
    val SemanticIndigo = Color(0xFF6B7BFF)
    val SemanticGreen = Color(0xFF34C759)
    val SemanticWarning = Color(0xFFFF9F43)
    val SemanticUrgent = Color(0xFFFF453A)
    val SemanticStamp = Color(0xFFE54D4D)

    // 票据右侧存根低明度着色盘
    val StubUrgentBg = Color(0xFF342124)
    val StubImportantBg = Color(0xFF33251E)
    val StubNormalBg = Color(0xFF202C3D)
    val StubDoneBg = Color(0xFF1B3027)
    val StubArchivedBg = Color(0xFF262830)
}

// 兼容旧引用别名
val WeightUrgentColor = ObsidianColors.SemanticUrgent
val WeightImportantColor = ObsidianColors.SemanticWarning
val WeightNormalColor = ObsidianColors.AccentBlue
val StatusGreenColor = ObsidianColors.SemanticGreen

/** 根据任务权重返回对应语义主色 */
fun weightBadgeColor(weight: Int): Color = when {
    weight >= 90 -> ObsidianColors.SemanticUrgent
    weight >= 70 -> ObsidianColors.SemanticWarning
    else -> ObsidianColors.AccentBlue
}

/** 根据任务权重返回票据存根低明度底色 */
fun weightStubBackground(weight: Int): Color = when {
    weight >= 90 -> ObsidianColors.StubUrgentBg
    weight >= 70 -> ObsidianColors.StubImportantBg
    else -> ObsidianColors.StubNormalBg
}

/** 根据任务权重返回极简等级短标 */
fun weightShortLabel(weight: Int): String = when {
    weight >= 90 -> "死磕"
    weight >= 70 -> "重点"
    else -> "常规"
}

/** 根据任务权重返回分级标签 */
fun weightLevelLabel(weight: Int): String = when {
    weight >= 90 -> "紧急死磕"
    weight >= 70 -> "重点推进"
    else -> "常规待办"
}

private val ObsidianColorScheme = darkColorScheme(
    primary = ObsidianColors.AccentBlue,
    onPrimary = Color(0xFF041426),
    primaryContainer = Color(0xFF1A2D4A),
    onPrimaryContainer = Color(0xFFD6E9FF),
    secondary = ObsidianColors.SemanticIndigo,
    onSecondary = Color.White,
    tertiary = ObsidianColors.SemanticWarning,
    background = ObsidianColors.BgCanvas,
    onBackground = ObsidianColors.TextPrimary,
    surface = ObsidianColors.SurfaceCard,
    onSurface = ObsidianColors.TextPrimary,
    surfaceVariant = ObsidianColors.SurfaceSubtle,
    onSurfaceVariant = ObsidianColors.TextSecondary,
    outline = ObsidianColors.RimBorderStrong,
    error = ObsidianColors.SemanticUrgent,
    errorContainer = Color(0xFF3A1A1D),
    onErrorContainer = Color(0xFFFFB4AB)
)

private val ObsidianTypography = Typography(
    headlineMedium = TextStyle(
        fontSize = 28.sp,
        lineHeight = 34.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 17.sp,
        fontWeight = FontWeight.Normal
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium
    )
)

@Composable
fun TaskBrainTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ObsidianColorScheme,
        typography = ObsidianTypography,
        content = content
    )
}
