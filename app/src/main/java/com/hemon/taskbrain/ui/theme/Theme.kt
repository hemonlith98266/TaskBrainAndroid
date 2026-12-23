package com.hemon.taskbrain.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val WeightUrgentColor = Color(0xFFD93025)
val WeightImportantColor = Color(0xFFE37400)
val WeightNormalColor = Color(0xFF1A73E8)
val StatusGreenColor = Color(0xFF188038)

/** 根据任务权重返回对应色标 */
fun weightBadgeColor(weight: Int): Color = when {
    weight >= 90 -> WeightUrgentColor
    weight >= 70 -> WeightImportantColor
    else -> WeightNormalColor
}

/** 根据任务权重返回分级标签 */
fun weightLevelLabel(weight: Int): String = when {
    weight >= 90 -> "紧急死磕"
    weight >= 70 -> "重点推进"
    else -> "常规待办"
}

private val LightColors = lightColorScheme(
    primary = Color(0xFF0F3460),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8E6FF),
    onPrimaryContainer = Color(0xFF001B3E),
    secondary = Color(0xFFE94560),
    onSecondary = Color.White,
    background = Color(0xFFF6F7FB),
    surface = Color.White,
    surfaceVariant = Color(0xFFEDF0F7)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9ECAFF),
    onPrimary = Color(0xFF003258),
    primaryContainer = Color(0xFF00497D),
    onPrimaryContainer = Color(0xFFD1E4FF),
    secondary = Color(0xFFFFB2BC),
    onSecondary = Color(0xFF67001B),
    background = Color(0xFF10131A),
    surface = Color(0xFF181C26),
    surfaceVariant = Color(0xFF232938)
)

@Composable
fun TaskBrainTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
