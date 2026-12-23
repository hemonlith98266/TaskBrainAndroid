package com.hemon.taskbrain.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.hemon.taskbrain.data.settings.ThemeMode

/**
 * 双主题统一视觉令牌：
 * - 深色：深空黑曜石液态玻璃 (obsidian-glass-ui)
 * - 浅色：Apple Cupertino 清爽冷白浮雕磨砂 (my-ui-style)
 */
@Immutable
data class TaskBrainTokens(
    val isDark: Boolean,
    val bgCanvas: Color,
    val bgCanvasBottom: Color,
    val bgAmbientTop: Color,
    val surfaceCard: Color,
    val surfaceCardElevated: Color,
    val surfaceSubtle: Color,
    val pillTrack: Color,
    val glassBg: Color,
    val glassActivePill: Color,
    val glassBorderTop: Color,
    val glassBorderBottom: Color,
    val rimBorder: Color,
    val rimBorderStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accentBlue: Color,
    val onAccent: Color,
    val semanticIndigo: Color,
    val semanticGreen: Color,
    val semanticWarning: Color,
    val semanticUrgent: Color,
    val stampColor: Color,
    val stubUrgentBg: Color,
    val stubUrgentFg: Color,
    val stubImportantBg: Color,
    val stubImportantFg: Color,
    val stubNormalBg: Color,
    val stubNormalFg: Color,
    val stubDoneBg: Color,
    val stubDoneFg: Color,
    val stubArchivedBg: Color,
    val stubArchivedFg: Color,
    val perforationLine: Color
) {
    fun weightAccent(weight: Int): Color = when {
        weight >= 90 -> stubUrgentFg
        weight >= 70 -> stubImportantFg
        else -> stubNormalFg
    }

    fun stubBgForWeight(weight: Int): Color = when {
        weight >= 90 -> stubUrgentBg
        weight >= 70 -> stubImportantBg
        else -> stubNormalBg
    }
}

val DarkTaskBrainTokens = TaskBrainTokens(
    isDark = true,
    bgCanvas = Color(0xFF0A0B0E),
    bgCanvasBottom = Color(0xFF0A0B0E),
    bgAmbientTop = Color(0xFF181E34),
    surfaceCard = Color(0xFF171920),
    surfaceCardElevated = Color(0xFF1E2029),
    surfaceSubtle = Color(0xFF252834),
    pillTrack = Color(0xFF13151C),
    glassBg = Color(0xE01A1D26),
    glassActivePill = Color(0x33FFFFFF),
    glassBorderTop = Color(0x38FFFFFF),
    glassBorderBottom = Color(0x14FFFFFF),
    rimBorder = Color(0x1EFFFFFF),
    rimBorderStrong = Color(0x2EFFFFFF),
    textPrimary = Color(0xFFF5F6F8),
    textSecondary = Color(0xFF9EA2AE),
    textMuted = Color(0xFF6B707E),
    accentBlue = Color(0xFF4DA3FF),
    onAccent = Color(0xFF041426),
    semanticIndigo = Color(0xFF6B7BFF),
    semanticGreen = Color(0xFF34C759),
    semanticWarning = Color(0xFFFF9F43),
    semanticUrgent = Color(0xFFFF453A),
    stampColor = Color(0xFFFF5252),
    stubUrgentBg = Color(0xFF382024),
    stubUrgentFg = Color(0xFFFF5A52),
    stubImportantBg = Color(0xFF36271C),
    stubImportantFg = Color(0xFFFFA94D),
    stubNormalBg = Color(0xFF1F2D42),
    stubNormalFg = Color(0xFF5CAEFF),
    stubDoneBg = Color(0xFF1B3328),
    stubDoneFg = Color(0xFF34C759),
    stubArchivedBg = Color(0xFF252730),
    stubArchivedFg = Color(0xFF8E929B),
    perforationLine = Color(0x26FFFFFF)
)

val LightTaskBrainTokens = TaskBrainTokens(
    isDark = false,
    bgCanvas = Color(0xFFFCFDFF),
    bgCanvasBottom = Color(0xFFF4F7FC),
    bgAmbientTop = Color(0xFFE8F1FF),
    surfaceCard = Color(0xFFFFFFFF),
    surfaceCardElevated = Color(0xFFFFFFFF),
    surfaceSubtle = Color(0xFFF1F4F9),
    pillTrack = Color(0xFFEAEFF7),
    glassBg = Color(0xEBFFFFFF),
    glassActivePill = Color(0xFFFFFFFF),
    glassBorderTop = Color(0xFFFFFFFF),
    glassBorderBottom = Color(0xFFD9E2EF),
    rimBorder = Color(0xFFE2E7F0),
    rimBorderStrong = Color(0xFFD0D9E8),
    textPrimary = Color(0xFF12161F),
    textSecondary = Color(0xFF5A6374),
    textMuted = Color(0xFF8B95A7),
    accentBlue = Color(0xFF007AFF),
    onAccent = Color.White,
    semanticIndigo = Color(0xFF5856D6),
    semanticGreen = Color(0xFF1E9E46),
    semanticWarning = Color(0xFFD97706),
    semanticUrgent = Color(0xFFD93025),
    stampColor = Color(0xFFC62828),
    stubUrgentBg = Color(0xFFFDECEC),
    stubUrgentFg = Color(0xFFC62828),
    stubImportantBg = Color(0xFFFEF4E6),
    stubImportantFg = Color(0xFFB45309),
    stubNormalBg = Color(0xFFEBF4FF),
    stubNormalFg = Color(0xFF0063D1),
    stubDoneBg = Color(0xFFE8F7EE),
    stubDoneFg = Color(0xFF15803D),
    stubArchivedBg = Color(0xFFF1F3F7),
    stubArchivedFg = Color(0xFF64748B),
    perforationLine = Color(0xFFD5DCE8)
)

val LocalTaskBrainTokens = staticCompositionLocalOf { DarkTaskBrainTokens }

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

private val FullDarkColorScheme = darkColorScheme(
    primary = DarkTaskBrainTokens.accentBlue,
    onPrimary = DarkTaskBrainTokens.onAccent,
    primaryContainer = Color(0xFF183152),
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
    surfaceContainerLowest = Color(0xFF0A0B0E),
    surfaceContainerLow = Color(0xFF14161D),
    surfaceContainer = Color(0xFF171920),
    surfaceContainerHigh = Color(0xFF1E2029),
    surfaceContainerHighest = Color(0xFF252834),
    outline = DarkTaskBrainTokens.rimBorderStrong,
    outlineVariant = DarkTaskBrainTokens.rimBorder,
    inverseSurface = Color(0xFFF5F6F8),
    inverseOnSurface = Color(0xFF12161F),
    scrim = Color(0xA6000000),
    error = DarkTaskBrainTokens.semanticUrgent,
    errorContainer = Color(0xFF3E191C),
    onErrorContainer = Color(0xFFFFB4AB)
)

private val FullLightColorScheme = lightColorScheme(
    primary = LightTaskBrainTokens.accentBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE1EFFF),
    onPrimaryContainer = Color(0xFF00326E),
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
    surfaceContainerLow = Color(0xFFF8FAFE),
    surfaceContainer = Color(0xFFF3F6FB),
    surfaceContainerHigh = Color(0xFFEDF1F8),
    surfaceContainerHighest = Color(0xFFE5ECF6),
    outline = LightTaskBrainTokens.rimBorderStrong,
    outlineVariant = LightTaskBrainTokens.rimBorder,
    inverseSurface = Color(0xFF171920),
    inverseOnSurface = Color(0xFFF5F6F8),
    scrim = Color(0x520B1324),
    error = LightTaskBrainTokens.semanticUrgent,
    errorContainer = Color(0xFFFDECEC),
    onErrorContainer = Color(0xFF8C1D18)
)

private val TaskBrainTypography = Typography(
    headlineMedium = TextStyle(
        fontSize = 26.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        lineHeight = 21.sp,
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

    CompositionLocalProvider(LocalTaskBrainTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TaskBrainTypography,
            content = content
        )
    }
}
