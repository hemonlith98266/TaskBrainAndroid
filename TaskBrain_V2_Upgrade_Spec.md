# TaskBrain V2 体验与动效升级开发规格书（Agent 实施指令）

> **目标读者**：负责修改 `TaskBrainAndroid` 的开发 Agent
> **技术栈约束**：Android 原生 Kotlin + Jetpack Compose + Room + AlarmManager + DataStore，纯本地单机，零后端，兼容多厂商 OpenAI 格式接口（智谱 / 豆包 / DeepSeek）。
> **防臃肿铁律**：TaskBrain 是「带 AI 大脑 + 不完成就死磕提醒」的极速个人备忘录，**严禁**引入统计看板、番茄钟、白噪音、复杂自动化规则或重型项目管理 UI。一切改动必须服务于：**极速记、不漏催、脑子累时无痛推进**。

---

## 0. 视觉与交互红线（全局基准）

- **双主题基调**：
  - **深色（黑曜石液态玻璃）**：`#0A0B0E` 背景 + 顶部深蓝微光晕 + 锯齿着色存根票据卡 + 倾斜催办红章。
  - **浅色（Apple Cupertino 清爽冷白）**：`#FCFDFF` 背景 + 纯白浮雕卡 + 1px 细冷灰描边 + 柔和存根。
- **首页极简骨架不可破坏**：
  - 顶栏仅保留 `清单 / 日历` 2 段切换胶囊 + 右上角 `搜索` / `设置` 两枚圆形玻璃按钮。
  - 底部永远专属于一条常驻液态玻璃「打字 / 语音 / 发图」一体极速输入条。
- **动效手感标杆（参考「存根 cungen」App）**：
  - 统一使用物理阻尼弹簧（`spring(dampingRatio, stiffness)`），拒绝僵硬线性动画。
  - 位移、缩放、旋转、透明度与光晕一律走 `Modifier.graphicsLayer {}` 或 `Modifier.drawBehind {}`，避免触发 Composition/Layout 重组。
  - 触觉反馈（Haptic Feedback）遵循「轻脆、克制、仅在状态落定时触发」。

---

## 1. 模块一：可自定义任务票据卡

### 1.1 开放自定义的 3 个维度（严格克制）
1. **底部快捷操作槽位（V2 必做）**：
   - 每张票据卡底部固定 **3 槽位单行布局**。
   - 槽位 1（最左）永久锁定为 **`完成`**（不可移除，保住核心闭环）。
   - 槽位 2、槽位 3 开放用户自定义。
2. **左右滑动手势（V2 写死默认，V2.1 开放配置）**：
   - 右滑固定「完成 / 撕票」；左滑默认「推到明早 9:30」（V2.1 开放自定义为「AI 拆一步 / 置顶 / 删除」）。
3. **卡片密度与存根显示（V2.1 迭代）**：
   - 密度：`标准票据`（标题 + 子步骤进度条 + `#标签` + 底部操作） vs `极简紧凑`（标题 + 存根 + 底部操作）。
   - 左侧存根：`剩余倒计时`（默认，如 `剩 45m` / `逾期 2h`，对抗时间盲视） vs `精确时刻`（如 `18:30`）。

### 1.2 快捷动作池（Action Pool）
在 `DataStore` 中以枚举列表存储槽位配置，动作池限定如下：

| 类别 | 枚举标识 | 展示文案 | 行为说明 |
| :--- | :--- | :--- | :--- |
| **智能顺延** | `SMART_SNOOZE` | 动态文案 | 上午显示 `下午 14:00`；下午显示 `今晚 20:00`；20:00 后显示 `明早 9:30` |
| **固定短延** | `SNOOZE_15M` / `30M` / `1H` / `2H` | `+15m` / `+30m` / `+1h` / `+2h` | 在当前时间基础上顺延并重设 AlarmManager |
| **固定锚点** | `TONIGHT_20` / `TOMORROW_930` / `WEEKEND` | `今晚 20:00` / `明早 9:30` / `周末` | 锚点顺延并重设 AlarmManager |
| **死磕推进** | `HARD_URGE_10M` | `10m 强催` | 10 分钟后触发高优先级强闹钟 |
| **AI 破冰** | `AI_MICRO_STEP` | `AI 拆一步` | 直接把当前任务送入「手把手引导模式」 |
| **置顶锁定** | `PIN_TODAY` | `置顶` | 吸顶锁定在列表顶部 |
| **备忘流转** | `COPY_CONTENT` | `复制` | 一键复制标题/正文至剪贴板并轻震提示 |
| **快速改时** | `PICK_TIME` | `改时间` | 直接唤起轻量时间选择器 |

### 1.3 设置页极简配置交互（Apple 原生风格）
- **禁止**堆砌复选框列表。
- **顶部所见即所得预览卡**：在「设置 → 票据卡片外观」顶部渲染一张真实票据卡，槽位 2 和槽位 3 带柔和虚线边框。用户点击预览卡上的任意槽位，底部弹出 `ModalBottomSheet` 动作菜单，点选后预览卡弹簧动画实时替换。
- **底部 3 套懒人一键预设（Presets）**：
  1. **死磕防漏流（默认）**：`[完成] [+30m] [智能顺延]`｜左滑 `明早 9:30`｜存根 `倒计时`
  2. **ADHD 减负流**：`[完成] [AI 拆一步] [今晚 20:00]`｜左滑 `明早 9:30`｜存根 `倒计时`
  3. **极速备忘流**：`[完成] [智能顺延] [复制]`｜左滑 `删除`｜紧凑密度｜存根 `精确时刻`

---

## 2. 模块二：「傻瓜救场 + 手把手引导模式」完整心流

### 2.1 触发入口（不破坏首页纯净度）
- **V2 主入口（条件浮现玻璃胶囊）**：当未完成任务数 **≥ 5 条** 或 **存在 ≥ 2 条逾期** 时，在清单 `LazyColumn` 第 0 项上方自动插入一条极薄液态玻璃胶囊：`✦ 脑子累了？点我接管，先干 1 件 →`。任务少时不渲染，零视觉负担。
- **V2.1 隐式手势入口**：清单顶部越界下拉（`NestedScrollConnection` 拦截），过阈值轻震直接吸进救场模式。

### 2.2 阶段一：0ms 本地秒开 + AI 流式梳理态
绝不让疲惫用户干等 5–10 秒 Loading，采用 **Local-First 0ms 抢跑 + AI 异步覆盖** 机制：

1. **0ms 本地确定性打分出牌**：进入瞬间背景压暗微模糊，本地从 Room 立即筛选出 **极简二选一** 票据卡：
   - **卡 A · 救火项（Firefight）**：优先选 `已逾期时长最长 / 距离截止最近 / priorityScore 最高` 的 1 条。
   - **卡 B · 热身项（Warmup）**：优先选 `子步骤少或无子步骤 / 文本短 / 预计 ≤ 5 分钟可完成` 的 1 条（帮助快速建立掌控感）。
2. **1–2 秒流式注入 AI 温情引导语**：卡片 0ms 渲染完成后，顶部 2 行文字区域流式刷出 AI 生成的一句话建议（不超过 35 字）。若 AI 选出的 ID 与本地不一致，不强制跳变卡片，仅在下方给一个柔和按钮 `换 AI 推荐的另一条`。
3. **一键「视觉清场」按钮**：二选一卡片下方放置次级玻璃按钮：`把其余 N 项先推到明早 9:30，今晚眼不见心不烦`。点击后仅批量将非紧急/低优项提醒顺延至次日 9:30，并弹 5 秒 `撤销` Snackbar。

### 2.3 阶段二：「教小孩式」全屏单步引导态
用户选中某张卡后，提供两个动作：`带我一步步做`（主按钮） vs `我自己来`（返回普通清单并高亮）。

进入全屏单步引导态后：
- **绝对视觉隔离**：隐藏顶栏、红章、逾期计数和底部输入条，画布中央只悬浮 **1 张放大版实体存根卡**，大字（22sp–24sp）只显示眼下 **1 个最小动作**，底部仅留步骤进度点（`● ○ ○ ○`）。
- **核心动作**：
  - **主按钮**：`做完了，下一步` → 触发单步翻卡动效 + `CONFIRM` 震动，并实时把该子步骤勾选写入 Room。
  - **破冰按钮（主按钮下方）**：`还是不想动，再拆小点` → 把当前步骤发给 AI，拆成 2–3 个 **30 秒内零思考成本的物理微动作**，自动插入原任务 `subtasks` 列表中当前步骤之前，立即切出新的第一步。
  - **安全挂起按钮（右上角）**：`今天先到这` → 零内疚退出，弹出温情确认（`已推进 X/Y 步，进度已存好。剩下的明早 9:30 接上？`），一键确认即顺延 AlarmManager 并退回首页。
- **Room 单源数据闭环**：引导模式**不建额外草稿表**，直接读写原任务的 `subtasks` 列表，退出或杀进程后进度完全保留。

### 2.4 AI Prompt 核心指令模板

**Prompt A：救场梳理（强制精简 JSON，确保 1–2s 内返回）**
```text
你是用户的个人减负助手。用户此刻精疲力尽，面对过多待办产生了大脑宕机。
根据当前时间和待办列表，严格输出 JSON（禁止任何额外解释）：
{
  "empathy_line": "不超过35字的温和人话，告诉用户先别管其他事，给出A或B的极简建议",
  "firefight_id": "最紧急/逾期且必须处理的1条任务ID",
  "warmup_id": "预计5分钟内能搞定、最容易建立掌控感的1条任务ID",
  "deferrable_ids": ["其余今晚可安全推到明早9:30的低优任务ID列表"]
}
要求：语气像冷静贴心的朋友，绝不说教，绝不给超过2个主选项。
```

**Prompt B：30 秒极限微拆解**
```text
用户正处于执行阻力极高的状态，看到「{current_step}」仍不想动。
请把它拆解成 2-3 个「像教小孩一样」的极小物理动作，第一步必须在 30 秒内零思考完成（例如打开某个文件/新建一条草稿/坐到桌前）。
严格输出 JSON 数组，每条不超过 18 字，只写动作本身：
["第一步动作", "第二步动作", "第三步动作"]
```

---

## 3. 模块三：AI 拆解卡片「Gemini 流光磁吸手拉调分」

### 3.1 交互与视觉规格
- **场景**：用户输入一段话/语音/图片后，AI 批量拆解出多条待确认任务卡；每张预览卡右侧带一枚分值胶囊，支持用户横向手拉微调优先级分数。
- **离散 5 档（防内耗）**：严格限定 `1–5 分`（`1 随手`、`2 轻缓`、`3 常规`、`4 重点`、`5 死磕`）。
- **Gemini 棱镜连续光谱（温和蓝 → 热烈红）**：
  - `1 分`：`#5AC8FA → #4285F4`（静谧冰蓝）
  - `2 分`：`#4285F4 → #7C5CFF`（Gemini 蓝紫）
  - `3 分`：`#8B5CF6 → #E040FB`（灵动紫粉）
  - `4 分`：`#F43F5E → #FF7A3D`（暖霞橙红）
  - `5 分`：`#FF4D2D → #FF1F5A`（热烈死磕绯红）
- **4 层联动动效**：
  1. **连续插值 + 极光流光描边**：拖拽时根据连续浮点进度 `lerp()` 平滑变色，边框叠加流动渐变；静息态自动收光保持干净（仅 5 分保留极缓呼吸感）。
  2. **声波式磁吸刻度柱**：拖拽展开 5 根竖条，离当前浮点分值越近柱子越高，形成跟手波峰。
  3. **方向感知数字滚轮**：加分上滚、减分下滚。
  4. **越界橡皮筋阻尼 + 5 分脉冲波纹**：超界乘 `0.22f` 位移衰减松手弹簧回弹；抵达 `5 分` 触发向外扩散柔光波纹 + `CONFIRM` 沉实震动。
- **父级联动**：通过 `onSpectrumColorsChanged` 回调将实时渐变色传给当前拆解票据卡的**左侧锯齿存根**，拉动分值时整张卡存根同步从温和蓝燃成热烈红。
- **数据闭环**：最终分值写入 Room 任务的 `priorityScore` 字段，同步影响：① `5 分` 自动默认开启强催提醒，`1–2 分` 静默入清单；② 作为「救场模式」0ms 本地打分的核心权重。

### 3.2 Jetpack Compose 参考实现（`PrismaticPullToScoreBadge.kt`）

```kotlin
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private val SpectrumStops = listOf(
    Color(0xFF5AC8FA) to Color(0xFF4285F4), // 1分：温和冰蓝
    Color(0xFF4285F4) to Color(0xFF7C5CFF), // 2分：Gemini 蓝紫
    Color(0xFF8B5CF6) to Color(0xFFE040FB), // 3分：灵动紫粉
    Color(0xFFF43F5E) to Color(0xFFFF7A3D), // 4分：暖霞橙红
    Color(0xFFFF4D2D) to Color(0xFFFF1F5A)  // 5分：热烈绯红
)

private fun sampleSpectrum(progress: Float): Pair<Color, Color> {
    val clamped = progress.coerceIn(0f, 1f)
    val scaled = clamped * SpectrumStops.lastIndex
    val index = scaled.toInt().coerceIn(0, SpectrumStops.lastIndex - 1)
    val fraction = scaled - index
    val (c1a, c1b) = SpectrumStops[index]
    val (c2a, c2b) = SpectrumStops[index + 1]
    return lerp(c1a, c2a, fraction) to lerp(c1b, c2b, fraction)
}

@Composable
fun PrismaticPullToScoreBadge(
    score: Int,
    onScoreChange: (Int) -> Unit,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier,
    minScore: Int = 1,
    maxScore: Int = 5,
    onSpectrumColorsChanged: ((Pair<Color, Color>) -> Unit)? = null
) {
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val density = LocalDensity.current

    val stepPx = with(density) { 28.dp.toPx() }
    var isDragging by remember { mutableStateOf(false) }
    var dragStartScore by remember { mutableIntStateOf(score) }
    var lastScore by remember { mutableIntStateOf(score) }
    var rawDragDeltaPx by remember { mutableFloatStateOf(0f) }

    val continuousScore = remember { Animatable(score.toFloat()) }
    val rubberOffsetX = remember { Animatable(0f) }
    val maxPulseProgress = remember { Animatable(0f) }
    val shimmerPhase = remember { Animatable(0f) }

    LaunchedEffect(score) {
        if (!isDragging) {
            continuousScore.animateTo(
                targetValue = score.toFloat(),
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f)
            )
        }
    }

    LaunchedEffect(isDragging, score) {
        if (isDragging || score == maxScore) {
            shimmerPhase.animateTo(
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = if (score == maxScore) 1200 else 1900,
                        easing = LinearEasing
                    ),
                    repeatMode = RepeatMode.Restart
                )
            )
        } else {
            shimmerPhase.snapTo(0f)
        }
    }

    val normalizedProgress = ((continuousScore.value - minScore) / (maxScore - minScore))
        .coerceIn(0f, 1f)
    val (colorStart, colorEnd) = sampleSpectrum(normalizedProgress)

    LaunchedEffect(colorStart, colorEnd) {
        onSpectrumColorsChanged?.invoke(colorStart to colorEnd)
    }

    val badgeScale by animateFloatAsState(
        targetValue = if (isDragging) 1.14f + normalizedProgress * 0.06f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 460f),
        label = "badgeScale"
    )

    val cornerRadiusDp = 11.dp

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = badgeScale
                scaleY = badgeScale
                translationX = rubberOffsetX.value
            }
            .drawBehind {
                val radiusPx = cornerRadiusDp.toPx()
                val cr = CornerRadius(radiusPx, radiusPx)
                val shift = size.width * (shimmerPhase.value * 2f - 0.5f)

                val prismaticBrush = Brush.linearGradient(
                    colors = listOf(colorStart, colorEnd, colorStart),
                    start = Offset(shift - size.width, 0f),
                    end = Offset(shift + size.width, size.height)
                )

                val glowAlpha = when {
                    isDragging -> 0.16f + normalizedProgress * 0.24f
                    score == maxScore -> 0.18f
                    else -> 0f
                }
                if (glowAlpha > 0f) {
                    drawRoundRect(
                        brush = Brush.radialGradient(
                            colors = listOf(colorEnd.copy(alpha = glowAlpha), Color.Transparent),
                            center = center,
                            radius = size.maxDimension * (0.95f + normalizedProgress * 0.35f)
                        ),
                        cornerRadius = cr
                    )
                }

                val p = maxPulseProgress.value
                if (p in 0.01f..0.99f) {
                    val expand = 10.dp.toPx() * p
                    drawRoundRect(
                        color = colorEnd.copy(alpha = (1f - p) * 0.55f),
                        topLeft = Offset(-expand, -expand),
                        size = size.copy(
                            width = size.width + expand * 2,
                            height = size.height + expand * 2
                        ),
                        cornerRadius = CornerRadius(radiusPx + expand * 0.6f),
                        style = Stroke(width = (2.dp.toPx() * (1f - p)).coerceAtLeast(0.5f))
                    )
                }

                drawRoundRect(
                    brush = prismaticBrush,
                    alpha = if (isDarkTheme) {
                        if (isDragging) 0.28f else 0.16f
                    } else {
                        if (isDragging) 0.18f else 0.10f
                    },
                    cornerRadius = cr
                )

                drawRoundRect(
                    brush = prismaticBrush,
                    alpha = if (isDragging) 0.88f else 0.36f,
                    cornerRadius = cr,
                    style = Stroke(width = if (isDragging) 1.3.dp.toPx() else 0.85.dp.toPx())
                )
            }
            .clip(RoundedCornerShape(cornerRadiusDp))
            .pointerInput(minScore, maxScore) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        isDragging = true
                        dragStartScore = score
                        lastScore = score
                        rawDragDeltaPx = 0f
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        rawDragDeltaPx += dragAmount
                        val unclamped = dragStartScore + rawDragDeltaPx / stepPx
                        val clampedFloat = unclamped.coerceIn(minScore.toFloat(), maxScore.toFloat())
                        val snapped = clampedFloat.roundToInt()

                        val overflowPx = when {
                            unclamped < minScore -> (unclamped - minScore) * stepPx
                            unclamped > maxScore -> (unclamped - maxScore) * stepPx
                            else -> 0f
                        }

                        scope.launch {
                            continuousScore.snapTo(clampedFloat)
                            rubberOffsetX.snapTo(overflowPx * 0.22f)
                        }

                        if (snapped != lastScore) {
                            lastScore = snapped
                            onScoreChange(snapped)

                            if (snapped == maxScore) {
                                scope.launch {
                                    maxPulseProgress.snapTo(0f)
                                    maxPulseProgress.animateTo(
                                        targetValue = 1f,
                                        animationSpec = tween(420, easing = FastOutSlowInEasing)
                                    )
                                }
                                val fb = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                    HapticFeedbackConstants.CONFIRM
                                } else {
                                    HapticFeedbackConstants.LONG_PRESS
                                }
                                view.performHapticFeedback(fb)
                            } else {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                        }
                    },
                    onDragEnd = {
                        isDragging = false
                        scope.launch {
                            launch {
                                continuousScore.animateTo(
                                    targetValue = lastScore.toFloat(),
                                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f)
                                )
                            }
                            launch {
                                rubberOffsetX.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(dampingRatio = 0.62f, stiffness = 480f)
                                )
                            }
                        }
                    },
                    onDragCancel = {
                        isDragging = false
                        scope.launch {
                            continuousScore.animateTo(lastScore.toFloat())
                            rubberOffsetX.animateTo(0f)
                        }
                    }
                )
            }
            .padding(horizontal = 11.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AnimatedVisibility(
                visible = isDragging,
                enter = expandHorizontally(spring(0.78f, 440f)) + fadeIn(),
                exit = shrinkHorizontally(spring(0.85f, 480f)) + fadeOut()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    for (tick in minScore..maxScore) {
                        val distance = abs(continuousScore.value - tick)
                        val barHeight by animateDpAsState(
                            targetValue = (13f - (distance * 4.5f).coerceAtMost(8.5f)).dp,
                            animationSpec = spring(dampingRatio = 0.75f, stiffness = 520f),
                            label = "barH_$tick"
                        )
                        val tickColor = sampleSpectrum(
                            (tick - minScore).toFloat() / (maxScore - minScore)
                        ).second

                        Box(
                            modifier = Modifier
                                .size(width = 3.dp, height = barHeight)
                                .clip(RoundedCornerShape(1.5.dp))
                                .drawBehind {
                                    drawRect(
                                        color = if (tick <= continuousScore.value + 0.35f) {
                                            tickColor
                                        } else {
                                            tickColor.copy(alpha = 0.22f)
                                        }
                                    )
                                }
                        )
                    }
                }
            }

            val textColor = if (isDarkTheme) {
                lerp(colorEnd, Color.White, 0.28f)
            } else {
                lerp(colorEnd, Color.Black, 0.12f)
            }

            AnimatedContent(
                targetState = score,
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (slideInVertically(spring(0.75f, 500f)) { it * dir / 2 } + fadeIn()) togetherWith
                        (slideOutVertically(spring(0.8f, 500f)) { -it * dir / 2 } + fadeOut())
                },
                label = "scoreDigit"
            ) { displayScore ->
                Text(
                    text = "${displayScore}分",
                    color = textColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.2).sp
                )
            }
        }
    }
}
```

---

## 4. 模块四：全应用 Apple 级微动效与 Haptic 清单

| 交互点 | 动效与触觉表现 | Compose 实现要点 | 性能红线 |
| :--- | :--- | :--- | :--- |
| **1. 票据撕下 / 完成归档** | 微缩蓄力 → 带倾角向右滑出淡出 → 下方列表弹簧补位 + `CONFIRM` 震动 | `Animatable` 驱动 `graphicsLayer { translationX; rotationZ; alpha }`；`LazyColumn` 项挂 `Modifier.animateItem(placementSpec = spring(0.82f, 380f))` | `items(key = { it.id })` 必须绑定稳定主键 |
| **2. 玻璃卡片与按钮跟手按压** | 按下缩放到 `0.965f`，抬手弹簧回弹 | 封装 `Modifier.bounceClick()`：`collectIsPressedAsState()` + `animateFloatAsState(..., spring(DampingRatioNoBouncy, 500f))` 写入 `graphicsLayer` | 走 `graphicsLayer` lambda，严禁外层 `Modifier.scale()` 引发重组 |
| **3. 顶栏 `清单 / 日历` 胶囊滑块** | 玻璃高光滑块阻尼滑动 + 内容区微位移交叉淡入 + `CLOCK_TICK` | `animateDpAsState(spring(0.78f, 420f))` + `AnimatedContent(fadeIn + slideInHorizontally { it / 12 })` | 水平位移不超过宽度的 `1/12` |
| **4. 底部极速输入条获焦展开** | 紧贴软键盘上沿托举，流畅展开语音/多图区 | `enableEdgeToEdge()` + `Modifier.imePadding()` + `animateContentSize(spring(0.85f, 450f))` | 玻璃底板渐变预先缓存，IME 帧内禁止重算模糊 |
| **5. 引导模式「单步翻卡」** | 当前卡微旋上滑出场，下一张从下方 `0.92f -> 1f` 弹簧浮起 | `AnimatedContent(currentStepIndex)` 组合 `slideOutVertically + scaleOut` 与 `scaleIn + fadeIn` | 切换期间按钮防抖 250ms |
| **6. 催办红章「盖章落印」** *(V2.1)* | `1.55f` 砸落到 `1.0f` 微回弹 + `VibrationEffect.createOneShot(16, 170)` | `LaunchedEffect(isOverdue)` 驱动 `Animatable`（`spring(0.62f, 620f)`） | 内存记录已播放 ID 集合，防上下滑动反复重播 |
| **7. 越界下拉唤起救场** *(V2.1)* | 越界拉伸呼吸光球 + 过阈值咔哒震动 + 静态模糊背景 | `NestedScrollConnection` 拦截越界偏移；进态瞬间冻结模糊 | 严禁滚动帧内对大背景跑实时 `RenderEffect` 模糊 |
| **8. AI 拆解卡「错峰入场」** *(V2.1)* | 多条拆解卡间隔 `45ms` 瀑布上浮 | `delay(minOf(index, 5) * 45L)` 驱动 `translationY(24dp -> 0)` + `alpha` | 超过 6 条封顶延迟 |

---

## 5. 实施优先级与防臃肿边界（严格按此排期）

### V2 必做（本次优先落地）
1. 票据卡底部 2 个自定义动作槽位 + `DataStore` 配置 + 顶部实时预览卡点选交互 + 3 套懒人预设（含「智能顺延」「一键复制」）。
2. 「傻瓜救场」条件浮现胶囊 + 0ms 本地筛选（救火/热身二选一）+ AI 流式引导语 + 一键推迟其余低优项（带 5 秒撤销）。
3. 「手把手引导模式」全屏单步隔离态 + `还是不想动，再拆小点`（30 秒微步骤）+ `今天先到这` 安全挂起 + Room `subtasks` 单源实时同步。
4. AI 拆解预览卡集成 `PrismaticPullToScoreBadge`（Gemini 温和蓝→热烈红连续光谱 + 声波刻度 + 5 分脉冲 + 父级存根色温联动 + 写入 `priorityScore`）。
5. 5 个核心微动效落地：跟手按压、票据撕下补位、分段胶囊滑动、输入条跟键盘展开、引导模式翻卡。

### V2.1 迭代（V2 稳定后再做）
- 左滑手势自定义、卡片紧凑/标准密度切换、存根倒计时/时刻切换。
- 越界下拉唤起救场模式、催办红章首次盖章落印、AI 拆解错峰瀑布入场。

### 坚决不做（红线禁区）
- 按标签/分类配置不同按钮组合。
- 开放卡片自定义字号、任意颜色或超过 3 个底部按钮。
- 引导模式内塞入番茄钟、白噪音、专注时长统计或自由多轮聊天框。
- 复杂条件自动化规则引擎。
