package com.hemon.taskbrain.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.hemon.taskbrain.TaskBrainApp
import com.hemon.taskbrain.ai.ApiPingResult
import com.hemon.taskbrain.data.settings.AiProviderPreset
import com.hemon.taskbrain.data.settings.SettingsState
import com.hemon.taskbrain.ui.theme.StatusGreenColor
import com.hemon.taskbrain.ui.theme.WeightUrgentColor

/**
 * 界面 4：设置、API 预设连通测试、安卓保活体检与本地数据备份页
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: SettingsState,
    isTestingApi: Boolean,
    apiPingResult: ApiPingResult?,
    onBack: () -> Unit,
    onSelectPreset: (AiProviderPreset) -> Unit,
    onSaveApiConfig: (String, String, String) -> Unit,
    onTestApiConnection: (String, String, String) -> Unit,
    onSetDisableThinking: (Boolean) -> Unit,
    onSetAutoSaveAfterAi: (Boolean) -> Unit,
    onUpdateTimezone: (String) -> Unit,
    onUpdateNagInterval: (Int) -> Unit,
    onSetQuietHoursForNag: (Boolean) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val app = context.applicationContext as TaskBrainApp

    var baseUrl by remember(settings.providerId, settings.baseUrl) { mutableStateOf(settings.baseUrl) }
    var model by remember(settings.providerId, settings.model) { mutableStateOf(settings.model) }
    var apiKey by remember(settings.apiKey) { mutableStateOf(settings.apiKey) }
    var showApiKey by remember { mutableStateOf(false) }
    var timezoneInput by remember(settings.timezone) { mutableStateOf(settings.timezone) }

    // 每次从系统设置页切回时刷新保活体检灯状态
    var refreshTick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshTick += 1
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var hasNotifPerm by remember { mutableStateOf(false) }
    var hasExactAlarmPerm by remember { mutableStateOf(false) }
    var isIgnoringBattery by remember { mutableStateOf(false) }

    LaunchedEffect(refreshTick) {
        hasNotifPerm = app.notificationHelper.hasNotificationPermission()
        hasExactAlarmPerm = app.reminderScheduler.canScheduleExactAlarms()
        isIgnoringBattery = checkBatteryOptimizationIgnored(context)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("设置与保活体检") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ==================== 区块 1：AI 大脑与多厂商预设 ====================
            SectionTitle("AI 大脑与多厂商一键预设")

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AiProviderPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = settings.providerId == preset.id,
                        onClick = { onSelectPreset(preset) },
                        label = { Text(preset.displayName) }
                    )
                }
            }

            Text(
                text = settings.providerPreset.modelHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = baseUrl,
                onValueChange = { baseUrl = it },
                label = { Text("Base URL") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = model,
                onValueChange = { model = it },
                label = { Text("模型名称 / 推理接入点 ID") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it },
                label = { Text("API Key（仅保存在手机本地）") },
                singleLine = true,
                visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showApiKey = !showApiKey }) {
                        Icon(
                            imageVector = if (showApiKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = "显示/隐藏 Key"
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = { onSaveApiConfig(baseUrl, model, apiKey) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("保存配置")
                }
                Button(
                    onClick = { onTestApiConnection(baseUrl, model, apiKey) },
                    enabled = !isTestingApi,
                    modifier = Modifier.weight(1f)
                ) {
                    if (isTestingApi) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(Icons.Default.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isTestingApi) "测试中..." else "一键测试连通性")
                }
            }

            apiPingResult?.let { res ->
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (res.success) {
                            StatusGreenColor.copy(alpha = 0.12f)
                        } else {
                            WeightUrgentColor.copy(alpha = 0.12f)
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = res.message,
                        color = if (res.success) StatusGreenColor else WeightUrgentColor,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            SettingSwitchRow(
                title = "关闭思考模式（提速省费）",
                subtitle = "请求附带 thinking: disabled；不识别该字段的接口自动降级重试",
                checked = settings.disableThinking,
                onCheckedChange = onSetDisableThinking
            )

            SettingSwitchRow(
                title = "AI 解析后直接自动入库",
                subtitle = "关闭后将先展示预览卡片，微调后再入库",
                checked = settings.autoSaveAfterAi,
                onCheckedChange = onSetAutoSaveAfterAi
            )

            HorizontalDivider()

            // ==================== 区块 2：死磕提醒与时区配置 ====================
            SectionTitle("死磕提醒与时区配置")

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = timezoneInput,
                    onValueChange = { timezoneInput = it },
                    label = { Text("默认时区（IANA）") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(onClick = { onUpdateTimezone(timezoneInput) }) {
                    Text("应用")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Europe/Belgrade", "Asia/Shanghai", "Europe/Berlin").forEach { tz ->
                    AssistChip(
                        onClick = {
                            timezoneInput = tz
                            onUpdateTimezone(tz)
                        },
                        label = { Text(tz) }
                    )
                }
            }

            Text(
                text = "未完成任务死磕复催间隔",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 30, 60).forEach { minutes ->
                    FilterChip(
                        selected = settings.nagIntervalMinutes == minutes,
                        onClick = { onUpdateNagInterval(minutes) },
                        label = { Text("每 $minutes 分钟") }
                    )
                }
            }

            SettingSwitchRow(
                title = "仅自动复催启用夜间静默",
                subtitle = "自动复催若落在 23:30–08:30 自动挂起至 09:00；用户显式设定的晚间首次提醒不受限",
                checked = settings.quietHoursForNag,
                onCheckedChange = onSetQuietHoursForNag
            )

            HorizontalDivider()

            // ==================== 区块 3：安卓保活体检面板 ====================
            SectionTitle("安卓防杀后台保活体检")

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HealthCheckRow(
                        title = "通知权限（Android 13+）",
                        subtitle = "确保锁屏横幅与 3 个快捷按钮正常弹出",
                        passed = hasNotifPerm,
                        onAction = { openNotificationSettings(context) }
                    )
                    HorizontalDivider(thickness = 0.5.dp)
                    HealthCheckRow(
                        title = "精准闹钟权限（Android 12+）",
                        subtitle = "确保到点毫秒级唤醒与 30 分钟死磕复催",
                        passed = hasExactAlarmPerm,
                        onAction = { openExactAlarmSettings(context) }
                    )
                    HorizontalDivider(thickness = 0.5.dp)
                    HealthCheckRow(
                        title = "忽略电池优化白名单",
                        subtitle = "防止息屏或国产 ROM 杀后台导致漏提醒",
                        passed = isIgnoringBattery,
                        onAction = { openBatteryOptimizationSettings(context) }
                    )
                }
            }

            HorizontalDivider()

            // ==================== 区块 4：本地 SAF JSON 数据备份 ====================
            SectionTitle("纯本地数据备份与恢复")

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onExportBackup,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("导出 JSON 备份")
                }
                OutlinedButton(
                    onClick = onImportBackup,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("从 JSON 恢复")
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
    )
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun HealthCheckRow(
    title: String,
    subtitle: String,
    passed: Boolean,
    onAction: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(if (passed) StatusGreenColor else WeightUrgentColor)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        TextButton(onClick = onAction) {
            Text(if (passed) "已开启" else "去开启")
        }
    }
}

private fun checkBatteryOptimizationIgnored(context: Context): Boolean {
    val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    return pm.isIgnoringBatteryOptimizations(context.packageName)
}

private fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

private fun openExactAlarmSettings(context: Context) {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    runCatching { context.startActivity(intent) }
}

private fun openBatteryOptimizationSettings(context: Context) {
    val directIntent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
        data = Uri.parse("package:${context.packageName}")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
        context.startActivity(directIntent)
    }.onFailure {
        val fallback = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(fallback) }
    }
}
