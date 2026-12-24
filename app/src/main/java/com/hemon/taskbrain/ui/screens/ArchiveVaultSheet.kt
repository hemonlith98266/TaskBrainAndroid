package com.hemon.taskbrain.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hemon.taskbrain.data.local.TaskEntity
import com.hemon.taskbrain.data.local.TaskWithSubSteps
import com.hemon.taskbrain.ui.components.bounceClick
import com.hemon.taskbrain.ui.theme.LocalAuroraAccentColor
import com.hemon.taskbrain.ui.theme.LocalTaskBrainTokens
import com.hemon.taskbrain.util.TimeUtils
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * 精简档案库弹窗：
 * - 展示精简归档的战绩可视化（近 28 天极光热力图、标签分布光谱条、星级攻坚分布柱）
 * - 下方列出极简归档时间轴（仅标题、标签、星级、完成日期），支持按标签筛选、恢复到今日、删除（可撤销）或清空档案库
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArchiveVaultSheet(
    archivedTasks: List<TaskWithSubSteps>,
    timezone: String,
    onDismiss: () -> Unit,
    onReopenTask: (Long) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onClearArchived: () -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    val auroraAccent = LocalAuroraAccentColor.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedTagFilter by remember { mutableStateOf<String?>(null) }
    var chartMode by remember { mutableStateOf(0) } // 0 = 标签光谱, 1 = 星级战绩
    var showClearConfirm by remember { mutableStateOf(false) }

    val zone = remember(timezone) { TimeUtils.safeZoneId(timezone) }
    val today = remember(zone) { LocalDate.now(zone) }
    val dateFmt = remember { DateTimeFormatter.ofPattern("MM-dd", Locale.US) }

    val tasks = remember(archivedTasks) { archivedTasks.map { it.task } }

    // 统计数据
    val totalCount = tasks.size
    val hardTaskCount = remember(tasks) { tasks.count { it.priorityScore >= 4 } }
    val dateCountMap = remember(tasks, zone) {
        tasks.groupingBy { task ->
            val ts = task.completedAtMillis ?: task.updatedAtMillis
            Instant.ofEpochMilli(ts).atZone(zone).toLocalDate()
        }.eachCount()
    }
    val activeDaysCount = dateCountMap.size

    // 近 28 天热力图（4 周 × 7 天）
    val last28Days = remember(today) {
        (27 downTo 0).map { offset -> today.minusDays(offset.toLong()) }
    }
    val last28Total = remember(last28Days, dateCountMap) {
        last28Days.sumOf { dateCountMap[it] ?: 0 }
    }
    val maxDayCount = remember(last28Days, dateCountMap) {
        (last28Days.maxOfOrNull { dateCountMap[it] ?: 0 } ?: 1).coerceAtLeast(1)
    }

    // 标签分布（Top 5）
    val tagDistribution = remember(tasks) {
        val counts = LinkedHashMap<String, Int>()
        tasks.forEach { task ->
            val list = task.tagList
            if (list.isEmpty()) {
                counts["未分类"] = (counts["未分类"] ?: 0) + 1
            } else {
                list.forEach { tag ->
                    counts[tag] = (counts[tag] ?: 0) + 1
                }
            }
        }
        counts.entries.sortedByDescending { it.value }.take(5).map { it.key to it.value }
    }

    // 星级分布（5 -> 1）
    val scoreDistribution = remember(tasks) {
        (5 downTo 1).map { score ->
            score to tasks.count { it.priorityScore == score }
        }
    }

    val filteredTasks = remember(tasks, selectedTagFilter) {
        val tag = selectedTagFilter ?: return@remember tasks
        if (tag == "未分类") tasks.filter { it.tagList.isEmpty() }
        else tasks.filter { it.tagList.any { t -> t.equals(tag, ignoreCase = true) } }
    }

    val tagPalette = remember(tokens.isDark) {
        listOf(
            Color(0xFF38BDF8),
            Color(0xFFA78BFA),
            Color(0xFF34D399),
            Color(0xFFFB923C),
            Color(0xFFF472B6)
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = tokens.surfaceCardElevated,
            shape = RoundedCornerShape(24.dp),
            title = { Text("清空精简档案库？", color = tokens.textPrimary, fontWeight = FontWeight.Bold) },
            text = { Text("将永久删除档案库中的全部 $totalCount 条历史记录，且无法恢复。", color = tokens.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showClearConfirm = false
                    onClearArchived()
                    onDismiss()
                }) { Text("确认清空", color = tokens.semanticUrgent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("取消", color = tokens.textSecondary) }
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.surfaceCardElevated,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(top = 14.dp)
        ) {
            // 顶部拖动手柄
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(tokens.textTertiary.copy(alpha = 0.35f))
            )

            Spacer(Modifier.height(12.dp))

            // 标题栏
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = auroraAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "精简档案库",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary
                        )
                    }
                    Text(
                        text = "仅保留标题、标签、星级与完成日，随时回看战绩",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textTertiary
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (totalCount > 0) {
                        TextButton(onClick = { showClearConfirm = true }) {
                            Text(
                                text = "清空",
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.semanticUrgent,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "关闭",
                            tint = tokens.textSecondary
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. 三枚 KPI 玻璃卡片
                item(key = "archive_kpi") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ArchiveKpiTile(
                            label = "累计归档",
                            value = "$totalCount",
                            accent = auroraAccent,
                            modifier = Modifier.weight(1f)
                        )
                        ArchiveKpiTile(
                            label = "高能攻坚",
                            value = "$hardTaskCount",
                            accent = Color(0xFFFB923C),
                            modifier = Modifier.weight(1f)
                        )
                        ArchiveKpiTile(
                            label = "活跃天数",
                            value = "$activeDaysCount",
                            accent = tokens.semanticGreen,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // 2. 近 28 天极光热力图
                item(key = "archive_heatmap") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(tokens.surfaceCard.copy(alpha = if (tokens.isDark) 0.85f else 0.96f))
                            .border(0.75.dp, tokens.rimBorder, RoundedCornerShape(20.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "近 28 天推进热力图",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.textPrimary
                            )
                            Text(
                                text = "完成 $last28Total 项",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = auroraAccent,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            last28Days.chunked(7).forEach { week ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    week.forEach { day ->
                                        val c = dateCountMap[day] ?: 0
                                        val isToday = day == today
                                        val intensity = if (c == 0) 0f else (0.28f + 0.72f * (c.toFloat() / maxDayCount)).coerceIn(0.28f, 1f)
                                        val cellColor = if (c == 0) {
                                            tokens.surfaceSubtle.copy(alpha = if (tokens.isDark) 0.65f else 0.9f)
                                        } else {
                                            auroraAccent.copy(alpha = intensity)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1.45f)
                                                .clip(RoundedCornerShape(7.dp))
                                                .background(cellColor)
                                                .then(
                                                    if (isToday) Modifier.border(
                                                        1.2.dp,
                                                        tokens.textPrimary.copy(alpha = 0.75f),
                                                        RoundedCornerShape(7.dp)
                                                    ) else Modifier
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (c > 0) {
                                                Text(
                                                    text = "$c",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (intensity > 0.55f) Color.White else tokens.textPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. 标签光谱 / 星级战绩 切换卡
                if (totalCount > 0) {
                    item(key = "archive_insights") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(tokens.surfaceCard.copy(alpha = if (tokens.isDark) 0.85f else 0.96f))
                                .border(0.75.dp, tokens.rimBorder, RoundedCornerShape(20.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (chartMode == 0) "领域标签光谱" else "星级攻坚分布",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.textPrimary
                                )
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(tokens.surfaceSubtle)
                                        .padding(2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    listOf("标签", "星级").forEachIndexed { idx, label ->
                                        val active = chartMode == idx
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(if (active) auroraAccent.copy(alpha = 0.22f) else Color.Transparent)
                                                .clickable { chartMode = idx }
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                color = if (active) auroraAccent else tokens.textSecondary
                                            )
                                        }
                                    }
                                }
                            }

                            if (chartMode == 0) {
                                // 分段彩色光谱条
                                val tagSum = tagDistribution.sumOf { it.second }.coerceAtLeast(1)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(12.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(tokens.surfaceSubtle),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    tagDistribution.forEachIndexed { idx, (_, count) ->
                                        val w = (count.toFloat() / tagSum).coerceAtLeast(0.04f)
                                        Box(
                                            modifier = Modifier
                                                .weight(w)
                                                .fillMaxHeight()
                                                .background(tagPalette[idx % tagPalette.size])
                                        )
                                    }
                                }

                                // 可点击的标签图例（点选可筛选下方精简列表）
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    tagDistribution.forEachIndexed { idx, (tag, count) ->
                                        val color = tagPalette[idx % tagPalette.size]
                                        val pct = (count * 100f / tagSum).toInt()
                                        val isSelected = selectedTagFilter == tag
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    if (isSelected) color.copy(alpha = 0.16f)
                                                    else Color.Transparent
                                                )
                                                .clickable {
                                                    selectedTagFilter = if (isSelected) null else tag
                                                }
                                                .padding(horizontal = 6.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(color)
                                                )
                                                Text(
                                                    text = if (tag == "未分类") "未分类" else "#$tag",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    color = tokens.textPrimary
                                                )
                                            }
                                            Text(
                                                text = "$count 项 · $pct%",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                color = if (isSelected) color else tokens.textSecondary
                                            )
                                        }
                                    }
                                }
                            } else {
                                // 5 档星级攻坚分布条
                                val maxScoreCount = (scoreDistribution.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
                                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    scoreDistribution.forEach { (score, count) ->
                                        val barColor = scoreAccentColor(score)
                                        val fraction = (count.toFloat() / maxScoreCount).coerceIn(0f, 1f)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "S$score",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                fontWeight = FontWeight.Bold,
                                                color = barColor,
                                                modifier = Modifier.width(24.dp)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(10.dp)
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(tokens.surfaceSubtle)
                                            ) {
                                                if (count > 0) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth(fraction.coerceAtLeast(0.06f))
                                                            .fillMaxHeight()
                                                            .clip(RoundedCornerShape(999.dp))
                                                            .background(
                                                                Brush.horizontalGradient(
                                                                    listOf(barColor.copy(alpha = 0.65f), barColor)
                                                                )
                                                            )
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "$count",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                color = tokens.textSecondary,
                                                modifier = Modifier.width(26.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. 精简归档清单标题
                item(key = "archive_list_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, start = 2.dp, end = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (selectedTagFilter != null) "已筛选：#$selectedTagFilter (${filteredTasks.size})"
                            else "精简记录 (${filteredTasks.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.textSecondary
                        )
                        if (selectedTagFilter != null) {
                            Text(
                                text = "显示全部",
                                style = MaterialTheme.typography.labelSmall,
                                color = auroraAccent,
                                modifier = Modifier.clickable { selectedTagFilter = null }
                            )
                        }
                    }
                }

                if (filteredTasks.isEmpty()) {
                    item(key = "archive_empty") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(tokens.surfaceCard.copy(alpha = 0.65f))
                                .padding(vertical = 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "暂无归档记录，在「已完」页点「归档已完」即可收入这里",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textTertiary
                            )
                        }
                    }
                } else {
                    items(filteredTasks, key = { it.id }) { task ->
                        CompactArchiveRow(
                            task = task,
                            dateLabel = Instant.ofEpochMilli(task.completedAtMillis ?: task.updatedAtMillis)
                                .atZone(zone)
                                .format(dateFmt),
                            onReopen = { onReopenTask(task.id) },
                            onDelete = { onDeleteTask(task.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArchiveKpiTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalTaskBrainTokens.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(tokens.surfaceCard.copy(alpha = if (tokens.isDark) 0.85f else 0.96f))
            .border(0.75.dp, tokens.rimBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold,
            color = accent
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textSecondary
        )
    }
}

@Composable
private fun CompactArchiveRow(
    task: TaskEntity,
    dateLabel: String,
    onReopen: () -> Unit,
    onDelete: () -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    val scoreColor = scoreAccentColor(task.priorityScore)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.surfaceCard.copy(alpha = if (tokens.isDark) 0.72f else 0.94f))
            .border(0.6.dp, tokens.rimBorder.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(scoreColor)
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = tokens.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = tokens.textTertiary
                )
                Text(
                    text = "S${task.priorityScore}",
                    style = MaterialTheme.typography.labelSmall,
                    color = scoreColor,
                    fontWeight = FontWeight.SemiBold
                )
                task.tagList.firstOrNull()?.let { tag ->
                    Text(
                        text = "#$tag",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .size(30.dp)
                .bounceClick(onClick = onReopen)
                .clip(CircleShape)
                .background(tokens.accentBlue.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Restore,
                contentDescription = "恢复到今日",
                tint = tokens.accentBlue,
                modifier = Modifier.size(16.dp)
            )
        }

        Box(
            modifier = Modifier
                .size(30.dp)
                .bounceClick(onClick = onDelete)
                .clip(CircleShape)
                .background(tokens.semanticUrgent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.DeleteOutline,
                contentDescription = "删除归档",
                tint = tokens.semanticUrgent,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

private fun scoreAccentColor(score: Int): Color = when (score.coerceIn(1, 5)) {
    5 -> Color(0xFFEF4444)
    4 -> Color(0xFFFB923C)
    3 -> Color(0xFFA78BFA)
    2 -> Color(0xFF38BDF8)
    else -> Color(0xFF94A3B8)
}
