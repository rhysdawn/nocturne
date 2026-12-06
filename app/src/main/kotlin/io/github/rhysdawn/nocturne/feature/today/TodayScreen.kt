package io.github.rhysdawn.nocturne.feature.today

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.rhysdawn.nocturne.core.ui.EmptyHint
import io.github.rhysdawn.nocturne.core.ui.SectionCard
import io.github.rhysdawn.nocturne.core.ui.SectionTitle
import io.github.rhysdawn.nocturne.domain.model.Task
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

private val SUBJECTS = listOf("政治", "英语", "数学", "专业")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    vm: TodayViewModel,
    onOpenStats: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val state by vm.state.collectAsStateWithLifecycle()
    var showOverdueDialog by remember { mutableStateOf(false) }
    var newTitle by rememberSaveable { mutableStateOf("") }
    var newSubject by remember { mutableStateOf<String?>(null) }
    val keyboard = LocalSoftwareKeyboardController.current

    LifecycleResumeEffect(Unit) {
        vm.onResume()
        onPauseOrDispose { }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("夜灯") },
                actions = {
                    TextButton(onClick = onOpenTemplates) { Text("模板") }
                    TextButton(onClick = onOpenStats) { Text("统计") }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = "设置")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                CountdownCard(daysUntilExam = state.daysUntilExam)
            }
            item {
                ProgressCard(state)
            }
            if (state.showLateNightHint) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Text(
                            text = "凌晨 ${state.settings.dayBoundaryHour} 点前，仍算作 " +
                                state.day.format(DateTimeFormatter.ofPattern("M 月 d 日")),
                            style = MaterialTheme.typography.bodySmall,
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
            item {
                SectionTitle("今日任务")
            }
            if (state.tasks.isEmpty()) {
                item { EmptyHint("今天还没有任务。加一个，或者去模板页设置每日固定任务。") }
            }
            items(state.tasks, key = { it.id }) { task ->
                TaskRow(
                    task = task,
                    onToggle = { vm.toggle(task) },
                    onDelete = { vm.delete(task) },
                )
            }
            item {
                AddTaskRow(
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
            item { Spacer(Modifier.height(24.dp)) }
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
private fun CountdownCard(daysUntilExam: Long) {
    SectionCard {
        Text(
            text = if (daysUntilExam >= 0) "距初试还有" else "初试已过",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = kotlin.math.abs(daysUntilExam).toString(),
                fontSize = 64.sp,
                fontWeight = FontWeight.Light,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "天",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 12.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ProgressCard(state: TodayUiState) {
    val result = state.result
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(
                progress = state.progress,
                threshold = state.thresholdFraction,
                achieved = result.achieved,
                modifier = Modifier.size(88.dp),
            )
            Spacer(Modifier.width(20.dp))
            Column {
                Text(
                    text = when {
                        result.isRestDay -> "休息日"
                        result.achieved -> "今日达标"
                        else -> "还差一点"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (result.isRestDay) {
                        "今天没有任务，安心休息。"
                    } else {
                        "完成 ${result.completedCount}/${result.totalCount} 项即达标" +
                            "（需 ${result.requiredCount} 项）"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (result.isPerfect) {
                    Spacer(Modifier.height(8.dp))
                    val badgeShape = MaterialShapes.Sunny.toShape()
                    Surface(
                        shape = badgeShape,
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                    ) {
                        Text(
                            text = "完美一天 ✦",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgressRing(
    progress: Float,
    threshold: Float,
    achieved: Boolean,
    modifier: Modifier = Modifier,
) {
    // MD3E：用 expressive 的 spatial spec 让进度变化带一点回弹。
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "progress",
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val progressColor = if (achieved) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
    val tickColor = MaterialTheme.colorScheme.outline
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.1f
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

@Composable
private fun OverdueBanner(count: Int, onClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = MaterialTheme.shapes.medium,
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
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
            Text("处理", color = MaterialTheme.colorScheme.onErrorContainer)
        }
    }
}

@Composable
private fun TaskRow(task: Task, onToggle: () -> Unit, onDelete: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onToggle) {
            Icon(
                imageVector = if (task.done) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = if (task.done) "取消完成" else "标记完成",
                tint = if (task.done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyLarge,
                textDecoration = if (task.done) TextDecoration.LineThrough else null,
                color = if (task.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )
            task.subject?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
        IconButton(onClick = onDelete) {
            Icon(
                Icons.Filled.Delete,
                contentDescription = "删除",
                tint = MaterialTheme.colorScheme.outline,
            )
        }
    }
}

@Composable
private fun AddTaskRow(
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
                FilledTonalIconButton(onClick = onAdd) {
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
                AssistChip(
                    onClick = { onSubjectChange(if (subject == s) null else s) },
                    label = { Text(s, maxLines = 1, softWrap = false) },
                    colors = if (subject == s) {
                        AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        )
                    } else {
                        AssistChipDefaults.assistChipColors()
                    },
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
