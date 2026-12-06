package io.github.rhysdawn.nocturne.feature.settings

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.rhysdawn.nocturne.core.ui.SectionCard
import io.github.rhysdawn.nocturne.core.ui.SectionTitle
import io.github.rhysdawn.nocturne.domain.model.Settings
import io.github.rhysdawn.nocturne.domain.model.ThemeMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(vm: SettingsViewModel) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    var showDatePicker by remember { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<Uri?>(null) }
    var showSchoolDialog by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        vm.message.collect { text ->
            busy = false
            message = text
            Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        uri?.let {
            busy = true
            vm.export(it)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let { pendingImport = it } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("设置") },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SectionCard {
                SectionTitle("考试")
                SettingRow(
                    label = "初试日期",
                    value = settings.examDate.format(DateTimeFormatter.ofPattern("yyyy 年 M 月 d 日")),
                    onClick = { showDatePicker = true },
                )
                SettingRow(
                    label = "目标院校",
                    value = settings.targetSchool.ifBlank { "未设置" },
                    onClick = { showSchoolDialog = true },
                )
            }

            SectionCard {
                SectionTitle("打卡")
                Text(
                    "达标线 ${settings.thresholdPercent}%",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Slider(
                    value = settings.thresholdPercent.toFloat(),
                    onValueChange = { vm.setThreshold((it / 10).toInt() * 10) },
                    valueRange = 50f..100f,
                    steps = 4,
                )
                Text(
                    "修改只影响之后的日子，历史记录不会变。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SectionCard {
                SectionTitle("学习日")
                Text(
                    "学习日从凌晨 ${settings.dayBoundaryHour} 点开始。",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Slider(
                    value = settings.dayBoundaryHour.toFloat(),
                    onValueChange = { vm.setBoundaryHour(it.toInt()) },
                    valueRange = 0f..6f,
                    steps = 5,
                )
            }

            SectionCard {
                SectionTitle("主题")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        TextButton(onClick = { vm.setTheme(mode) }) {
                            Text(
                                text = when (mode) {
                                    ThemeMode.SYSTEM -> "跟随系统"
                                    ThemeMode.LIGHT -> "浅色"
                                    ThemeMode.DARK -> "深色"
                                },
                                color = if (settings.theme == mode) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                }
            }

            SectionCard {
                SectionTitle("数据")
                Text(
                    "导出为 JSON 备份；导入会覆盖当前全部数据，导入前请先导出。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Button(onClick = { exportLauncher.launch("nocturne-backup.json") }) {
                        Text("导出")
                    }
                    OutlinedButton(onClick = {
                        importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    }) {
                        Text("导入")
                    }
                }
            }

            SectionCard {
                SectionTitle("关于")
                Text("夜灯 Nocturne 0.1.0", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "数据只存在本机，不联网。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (showSchoolDialog) {
        var input by remember { mutableStateOf(settings.targetSchool) }
        AlertDialog(
            onDismissRequest = { showSchoolDialog = false },
            title = { Text("目标院校") },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    singleLine = true,
                    label = { Text("院校名称") },
                    placeholder = { Text("留空表示不设置") },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.setTargetSchool(input.trim())
                    showSchoolDialog = false
                }) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { showSchoolDialog = false }) { Text("取消") }
            },
        )
    }

    if (busy) {
        AlertDialog(
            onDismissRequest = { },
            confirmButton = { },
            title = { Text("正在处理") },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    LoadingIndicator()
                }
            },
        )
    }

    pendingImport?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text("导入将覆盖全部数据") },
            text = { Text("当前的任务、打卡记录、重复任务和设置都会被备份文件替换，且无法撤销。") },
            confirmButton = {
                TextButton(onClick = {
                    busy = true
                    vm.import(uri)
                    pendingImport = null
                }) { Text("确认导入") }
            },
            dismissButton = {
                TextButton(onClick = { pendingImport = null }) { Text("取消") }
            },
        )
    }

    if (showDatePicker) {
        ExamDatePicker(
            initial = settings.examDate,
            onDismiss = { showDatePicker = false },
            onConfirm = {
                vm.setExamDate(it)
                showDatePicker = false
            },
        )
    }
}

@Composable
private fun SettingRow(label: String, value: String, onClick: (() -> Unit)? = null) {
    if (onClick != null) {
        Surface(onClick = onClick, color = MaterialTheme.colorScheme.surfaceContainer) {
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
    } else {
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExamDatePicker(initial: LocalDate, onDismiss: () -> Unit, onConfirm: (LocalDate) -> Unit) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = state.selectedDateMillis
                    if (millis != null) {
                        onConfirm(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate())
                    } else {
                        onDismiss()
                    }
                },
            ) { Text("确定") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    ) {
        DatePicker(state = state)
    }
}
