package io.github.rhysdawn.nocturne.feature.templates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.rhysdawn.nocturne.core.ui.EmptyHint
import io.github.rhysdawn.nocturne.domain.model.RepeatType
import io.github.rhysdawn.nocturne.domain.model.Template

private val SUBJECTS = listOf("政治", "英语", "数学", "专业")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplatesScreen(vm: TemplatesViewModel, onBack: () -> Unit) {
    val templates by vm.templates.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<Template?>(null) }
    var creating by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("任务模板") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { creating = true }) {
                Icon(Icons.Filled.Add, contentDescription = "新增模板")
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Text(
                    "模板每天自动生成到当天任务，只生成一次。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
            if (templates.isEmpty()) {
                item { EmptyHint("还没有模板。点右下角加一个每日或每周固定任务。") }
            }
            items(templates, key = { it.id }) { template ->
                TemplateRow(
                    template = template,
                    onClick = { editing = template },
                    onDelete = { vm.delete(template.id) },
                )
            }
        }
    }

    if (creating || editing != null) {
        TemplateEditorDialog(
            template = editing,
            onDismiss = {
                creating = false
                editing = null
            },
            onSave = { title, subject, repeatType, weekdays ->
                vm.save(
                    id = editing?.id ?: 0,
                    title = title,
                    subject = subject,
                    repeatType = repeatType,
                    weekdays = weekdays,
                    estimateMinutes = editing?.estimateMinutes,
                )
                creating = false
                editing = null
            },
        )
    }
}

@Composable
private fun TemplateRow(template: Template, onClick: () -> Unit, onDelete: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(template.title, style = MaterialTheme.typography.bodyLarge)
            Text(
                repeatLabel(template),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Filled.Delete, contentDescription = "删除", tint = MaterialTheme.colorScheme.outline)
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
}

private fun repeatLabel(template: Template): String = when (template.repeatType) {
    RepeatType.DAILY -> "每天"
    RepeatType.WEEKLY -> "每周 " + template.weekdays.sorted().joinToString("、") { weekdayName(it) }
}

private fun weekdayName(value: Int): String = listOf("一", "二", "三", "四", "五", "六", "日")
    .getOrElse(value - 1) { "?" }

@Composable
private fun TemplateEditorDialog(
    template: Template?,
    onDismiss: () -> Unit,
    onSave: (String, String?, RepeatType, Set<Int>) -> Unit,
) {
    var title by rememberSaveable { mutableStateOf(template?.title ?: "") }
    var subject by rememberSaveable { mutableStateOf(template?.subject) }
    // RepeatType 与 Set<Int> 没有默认 Saver，用 rememberSaveable 会静默丢失状态。
    var repeatType by remember { mutableStateOf(template?.repeatType ?: RepeatType.DAILY) }
    var weekdays by remember { mutableStateOf(template?.weekdays ?: emptySet<Int>()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(onClick = { onSave(title, subject, repeatType, weekdays) }) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
        title = { Text(if (template == null) "新增模板" else "编辑模板") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("任务标题") },
                    singleLine = true,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    SUBJECTS.forEach { s ->
                        AssistChip(
                            onClick = { subject = if (subject == s) null else s },
                            label = { Text(s, maxLines = 1, softWrap = false) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(
                        onClick = { repeatType = RepeatType.DAILY },
                        label = { Text("每天") },
                    )
                    AssistChip(
                        onClick = { repeatType = RepeatType.WEEKLY },
                        label = { Text("每周") },
                    )
                }
                if (repeatType == RepeatType.WEEKLY) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        (1..7).forEach { d ->
                            AssistChip(
                                onClick = {
                                    weekdays = if (d in weekdays) weekdays - d else weekdays + d
                                },
                                label = { Text(weekdayName(d)) },
                            )
                        }
                    }
                }
            }
        },
    )
}
