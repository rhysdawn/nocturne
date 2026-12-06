package io.github.rhysdawn.nocturne.feature.miuix

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.rhysdawn.nocturne.domain.model.Task
import io.github.rhysdawn.nocturne.feature.today.TodayUiState
import io.github.rhysdawn.nocturne.feature.today.TodayViewModel
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

/**
 * Miuix 组件库验证页：用同一份 TodayViewModel 数据渲染小米风格界面。
 * 目的只是验证 miuix-ui 能否与现有 Compose/Room/ViewModel 栈共存。
 */
@Composable
fun MiuixTodayScreen(vm: TodayViewModel, dark: Boolean = true) {
    val state by vm.state.collectAsStateWithLifecycle()
    val colors = if (dark) darkColorScheme() else lightColorScheme()

    MiuixTheme(colors = colors) {
        Column(Modifier.fillMaxSize()) {
            TopAppBar(title = "夜灯 · Miuix")
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { CountdownCard(state) }
                item { ProgressCard(state) }
                item { SmallTitle("今日任务") }
                items(state.tasks, key = { it.id }) { task ->
                    TaskCard(task, onToggle = { vm.toggle(task) }, onDelete = { vm.delete(task) })
                }
                item { AddTaskCard(onAdd = { title -> vm.addTask(title, null) }) }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun CountdownCard(state: TodayUiState) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Text("距初试还有", fontSize = 14.sp)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    kotlin.math.abs(state.daysUntilExam).toString(),
                    fontSize = 56.sp,
                    fontWeight = FontWeight.Light,
                )
                Spacer(Modifier.width(6.dp))
                Text("天", fontSize = 18.sp, modifier = Modifier.padding(bottom = 10.dp))
            }
        }
    }
}

@Composable
private fun ProgressCard(state: TodayUiState) {
    val result = state.result
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            // 尺寸由组件自身的 size 参数控制，外部不要用 width 修饰符压缩。
            CircularProgressIndicator(progress = state.progress)
            Spacer(Modifier.width(20.dp))
            Column {
                Text(
                    text = when {
                        result.isRestDay -> "休息日"
                        result.achieved -> "今日达标"
                        else -> "还差一点"
                    },
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (result.isRestDay) {
                        "今天没有任务，安心休息。"
                    } else {
                        "完成 ${result.completedCount}/${result.totalCount} 项即达标（需 ${result.requiredCount} 项）"
                    },
                    fontSize = 13.sp,
                )
                if (result.isPerfect) {
                    Spacer(Modifier.height(4.dp))
                    Text("完美一天 ✦", fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun TaskCard(task: Task, onToggle: () -> Unit, onDelete: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                state = if (task.done) ToggleableState.On else ToggleableState.Off,
                onClick = { onToggle() },
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(task.title, fontSize = 16.sp)
                task.subject?.let { Text(it, fontSize = 12.sp) }
            }
            Text("删除", fontSize = 13.sp)
        }
    }
}

@Composable
private fun AddTaskCard(onAdd: (String) -> Unit) {
    var title by remember { mutableStateOf("") }
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier.weight(1f),
                label = "添加一个任务…",
            )
            Spacer(Modifier.width(8.dp))
            Button(onClick = {
                if (title.isNotBlank()) {
                    onAdd(title)
                    title = ""
                }
            }) { Text("添加") }
        }
    }
}
