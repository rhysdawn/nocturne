package io.github.rhysdawn.nocturne.feature.today

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.rhysdawn.nocturne.core.ui.EmptyHint
import io.github.rhysdawn.nocturne.domain.model.Task
import io.github.rhysdawn.nocturne.ui.DockHeight
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.launch

private val SUBJECTS = listOf("政治", "英语", "数学", "专业")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TodayScreen(vm: TodayViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    var showOverdueDialog by remember { mutableStateOf(false) }
    var newTitle by rememberSaveable { mutableStateOf("") }
    var newSubject by remember { mutableStateOf<String?>(null) }
    var heroPlaying by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()

    LifecycleResumeEffect(Unit) {
        vm.onResume()
        onPauseOrDispose { }
    }

    // hero moment 每天只播一次，总时长 1200ms。
    LaunchedEffect(Unit) {
        vm.heroMoment.collect {
            heroPlaying = true
            kotlinx.coroutines.delay(1200)
            heroPlaying = false
        }
    }

    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item { Spacer(Modifier.height(8.dp)) }
            item {
                CountdownBlock(
                    daysUntilExam = state.daysUntilExam,
                    targetSchool = state.settings.targetSchool,
                )
            }
            item {
                ProgressBlock(state, heroPlaying = heroPlaying)
            }
            if (state.showLateNightHint) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text(
                            text = "凌晨 ${state.settings.dayBoundaryHour} 点前，仍算作 " +
                                state.day.format(DateTimeFormatter.ofPattern("M 月 d 日")),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
            }
            if (state.overdue.isNotEmpty()) {
                item {
                    OverdueBanner(state.overdue.size) { showOverdueDialog = true }
                }
            }
            if (state.tasks.isEmpty()) {
                item { EmptyHint("今天还没有任务。加一个，或者去「重复」页设置每天要做的事。") }
            } else {
                item {
                    Text(
                        text = "今日任务",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                // 分段列表必须紧贴排列（间隔用 SegmentedGap），
                // 外层 LazyColumn 的 20dp 间距会把一组卡片拆成独立圆角块。
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                        state.tasks.forEachIndexed { index, task ->
                            TaskListItem(
                                task = task,
                                index = index,
                                count = state.tasks.size,
                                onToggle = { vm.toggle(task) },
                                onDelete = { vm.delete(task) },
                            )
                        }
                    }
                }
            }
            item {
                AddTaskBlock(
                    title = newTitle,
                    onTitleChange = { newTitle = it },
                    subject = newSubject,
                    onSubjectChange = { newSubject = it },
                    onAdd = {
                        vm.addTask(newTitle, newSubject)
                        newTitle = ""
                        keyboard?.hide()
                    },
                )
            }
            item { Spacer(Modifier.height(DockHeight)) }
        }
    }

    if (showOverdueDialog) {
        OverdueDialog(
            tasks = state.overdue,
            onDismiss = { showOverdueDialog = false },
            onComplete = { vm.completeInPlace(it) },
            onDefer = { vm.defer(it) },
            onArchive = { vm.archive(it) },
        )
    }
}

@Composable
private fun CountdownBlock(daysUntilExam: Long, targetSchool: String) {
    Column {
        Text(
            text = if (daysUntilExam >= 0) "距初试还有" else "初试已过",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = kotlin.math.abs(daysUntilExam).toString(),
                style = MaterialTheme.typography.displayLargeEmphasized,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "天",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(bottom = 10.dp),
            )
        }
        if (targetSchool.isNotBlank()) {
            Text(
                text = targetSchool,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ProgressBlock(state: TodayUiState, heroPlaying: Boolean) {
    val result = state.result
    Row(verticalAlignment = Alignment.CenterVertically) {
        ProgressRing(
            progress = state.progress,
            threshold = state.thresholdFraction,
            achieved = result.achieved,
            heroPlaying = heroPlaying,
            modifier = Modifier.size(96.dp),
        )
        Spacer(Modifier.width(20.dp))
        Column {
            // 完成率用强调字阶，显示 4/5。
            Text(
                text = if (result.isRestDay) "—" else "${result.completedCount}/${result.totalCount}",
                style = MaterialTheme.typography.displaySmallEmphasized,
            )
            Text(
                text = when {
                    result.isRestDay -> "今天没有任务，安心休息。"
                    result.achieved -> "已达标"
                    else -> "还差 ${(result.requiredCount - result.completedCount).coerceAtLeast(0)} 项达标"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ProgressRing(
    progress: Float,
    threshold: Float,
    achieved: Boolean,
    heroPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "progress",
    )
    // hero：一道额外的弧从起点扫过再收束到当前进度。
    val wave = remember { Animatable(0f) }
    val waveSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    LaunchedEffect(heroPlaying) {
        if (heroPlaying) {
            wave.snapTo(0f)
            wave.animateTo(1f, animationSpec = waveSpec)
        } else {
            wave.snapTo(0f)
        }
    }

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val progressColor = MaterialTheme.colorScheme.primary
    val tickColor = MaterialTheme.colorScheme.outline
    val waveColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)

    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.09f
        val inset = stroke / 2
        val arcSize = Size(size.width - stroke, size.height - stroke)
        drawArc(
            color = trackColor,
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        drawArc(
            color = progressColor,
            startAngle = -90f,
            sweepAngle = 360f * animatedProgress,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        // 波浪收束：从 0 扫到当前进度后消失。
        if (wave.value > 0f) {
            drawArc(
                color = waveColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress * wave.value,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke * 1.6f, cap = StrokeCap.Round),
            )
        }
        // 达标线刻度
        val angle = Math.toRadians((-90f + 360f * threshold).toDouble())
        val center = Offset(size.width / 2, size.height / 2)
        val radius = size.minDimension / 2 - stroke / 2
        val start = Offset(
            (center.x + (radius - stroke) * cos(angle)).toFloat(),
            (center.y + (radius - stroke) * sin(angle)).toFloat(),
        )
        val end = Offset(
            (center.x + (radius + stroke * 0.2f) * cos(angle)).toFloat(),
            (center.y + (radius + stroke * 0.2f) * sin(angle)).toFloat(),
        )
        drawLine(tickColor, start, end, strokeWidth = stroke * 0.35f, cap = StrokeCap.Round)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TaskListItem(
    task: Task,
    index: Int,
    count: Int,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
) {
    // 方形 → 圆形：勾选后形状变成圆形，按压时略微压扁。
    val toggleShapes = ToggleButtonShapes(
        shape = RoundedCornerShape(8.dp),
        pressedShape = RoundedCornerShape(10.dp),
        checkedShape = CircleShape,
    )
    // 默认未选中容器是 surfaceContainer，和卡片同色会整个隐形。
    // 未选中用描边，选中用主色填充，两种状态都看得见。
    val toggleColors = ToggleButtonDefaults.colors(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )
    val toggleBorder = BorderStroke(
        width = 1.5.dp,
        color = if (task.done) Color.Transparent else MaterialTheme.colorScheme.outline,
    )
    val supporting: (@Composable () -> Unit)? = task.subject?.let { subject ->
        { Text(subject, style = MaterialTheme.typography.labelSmall) }
    }
    // 打卡是最高频的交互，给一次确认型触感——比动画更直接地告诉手指「成功了」。
    val haptic = LocalHapticFeedback.current
    SegmentedListItem(
        shapes = ListItemDefaults.segmentedShapes(index, count),
        leadingContent = {
            ToggleButton(
                checked = task.done,
                onCheckedChange = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    onToggle()
                },
                shapes = toggleShapes,
                colors = toggleColors,
                border = toggleBorder,
                modifier = Modifier.size(44.dp),
            ) {
                if (task.done) {
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = "取消完成",
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        },
        supportingContent = supporting,
        trailingContent = {
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onDelete()
                },
            ) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = "删除",
                    tint = MaterialTheme.colorScheme.outline,
                )
            }
        },
        // 比页面底色略亮，分段圆角才能看出分组；不用 Lowest（降饱和后近纯黑）。
        colors = ListItemDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Text(
            text = task.title,
            style = MaterialTheme.typography.bodyLarge,
            textDecoration = if (task.done) TextDecoration.LineThrough else null,
            color = if (task.done) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        )
    }
}

@Composable
private fun OverdueBanner(count: Int, onClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.small,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("有待处置的任务", style = MaterialTheme.typography.titleSmall)
                Text(
                    "$count 项未完成，点击处理",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text("处理", color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun AddTaskBlock(
    title: String,
    onTitleChange: (String) -> Unit,
    subject: String?,
    onSubjectChange: (String?) -> Unit,
    onAdd: () -> Unit,
) {
    Column {
        OutlinedTextField(
            value = title,
            onValueChange = onTitleChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("添加一个任务…") },
            singleLine = true,
            keyboardActions = KeyboardActions(onDone = { onAdd() }),
            trailingIcon = {
                FilledIconButton(onClick = onAdd) {
                    Icon(Icons.Filled.Add, contentDescription = "添加")
                }
            },
        )
        FlowRow(
            modifier = Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SUBJECTS.forEach { s ->
                FilterChip(
                    selected = subject == s,
                    onClick = { onSubjectChange(if (subject == s) null else s) },
                    label = { Text(s, maxLines = 1, softWrap = false) },
                )
            }
        }
    }
}

@Composable
private fun OverdueDialog(
    tasks: List<Task>,
    onDismiss: () -> Unit,
    onComplete: (Task) -> Unit,
    onDefer: (Task) -> Unit,
    onArchive: (Task) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("完成") } },
        title = { Text("待处置") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "只展示最近 3 天的欠账，更早的会自动归档。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                tasks.forEach { task ->
                    Column {
                        HorizontalDivider()
                        Text(task.title, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            dayLabel(task.learningDay),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { onComplete(task) }) { Text("补做") }
                            TextButton(onClick = { onDefer(task) }) { Text("顺延") }
                            TextButton(onClick = { onArchive(task) }) { Text("放弃") }
                        }
                    }
                }
            }
        },
    )
}

private fun dayLabel(day: LocalDate): String =
    day.format(DateTimeFormatter.ofPattern("M 月 d 日 EEEE", Locale.SIMPLIFIED_CHINESE))
