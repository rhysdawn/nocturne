package io.github.rhysdawn.nocturne.feature.settings

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.rhysdawn.nocturne.core.ui.SettingsCard
import io.github.rhysdawn.nocturne.core.ui.SettingsGroup
import io.github.rhysdawn.nocturne.core.ui.SettingsNote
import io.github.rhysdawn.nocturne.core.ui.SettingsSection
import io.github.rhysdawn.nocturne.core.ui.SettingsSwitchRow
import io.github.rhysdawn.nocturne.domain.model.Settings
import io.github.rhysdawn.nocturne.domain.model.ThemeMode
import io.github.rhysdawn.nocturne.notification.Notifications
import io.github.rhysdawn.nocturne.ui.dockClearance
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: SettingsViewModel) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    var showDatePicker by remember { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<Uri?>(null) }
    var showSchoolDialog by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var editingMorning by remember { mutableStateOf(false) }
    var editingEvening by remember { mutableStateOf(false) }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        vm.message.collect { text ->
            busy = false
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

    // Android 13+ 需要运行时权限；请求结果无论成败都提示一次，
    // 避免用户以为开关生效了其实没生效。
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        Toast.makeText(
            context,
            if (granted) "通知已开启" else "未获得通知权限，提醒不会送达",
            Toast.LENGTH_SHORT,
        ).show()
    }

    fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !Notifications.canPost(context)) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("设置") }) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .dockClearance()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            SettingsSection("考试") {
                SettingsGroup(title = null) {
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
            }

            SettingsSection("提醒") {
                SettingsGroup(title = "每天") {
                    SettingsSwitchRow(
                        title = "早间提醒",
                        subtitle = settings.morningReminder?.format(shortTime) ?: "关闭",
                        checked = settings.morningReminder != null,
                        onChange = { on ->
                            if (on) {
                                editingMorning = true
                                requestNotificationPermission()
                            } else {
                                vm.setMorning(null)
                            }
                        },
                    )
                    SettingsSwitchRow(
                        title = "晚间提醒",
                        subtitle = settings.eveningReminder?.format(shortTime) ?: "关闭",
                        checked = settings.eveningReminder != null,
                        onChange = { on ->
                            if (on) {
                                editingEvening = true
                                requestNotificationPermission()
                            } else {
                                vm.setEvening(null)
                            }
                        },
                    )
                }
                // 只有用户真的开了提醒、而系统又不允许发通知时才提示。
                // 否则一进设置页就看到警告，属于制造焦虑。
                if (
                    (settings.morningReminder != null || settings.eveningReminder != null) &&
                    !Notifications.canPost(context)
                ) {
                    SettingsGroup(title = null) {
                        SettingsNote("系统里通知是关闭的，提醒不会送达。点这里去系统设置打开。")
                        Button(
                            onClick = {
                                val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS)
                                        .putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName)
                                } else {
                                    Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS)
                                        .setData(Uri.fromParts("package", context.packageName, null))
                                }
                                context.startActivity(intent)
                            },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        ) { Text("打开系统通知设置") }
                    }
                }
            }

            SettingsSection("打卡") {
                SettingsGroup(title = null) {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text(
                            "达标线 ${settings.thresholdPercent}%",
                            style = MaterialTheme.typography.bodyLarge,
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
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text(
                            "学习日从凌晨 ${settings.dayBoundaryHour} 点开始。",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Slider(
                            value = settings.dayBoundaryHour.toFloat(),
                            onValueChange = { vm.setBoundaryHour(it.toInt()) },
                            valueRange = 0f..6f,
                            steps = 5,
                        )
                    }
                }
            }

            SettingsSection("外观") {
                SettingsGroup(title = "主题") {
                    ThemeMode.entries.forEach { mode ->
                        ChoiceRow(
                            label = when (mode) {
                                ThemeMode.SYSTEM -> "跟随系统"
                                ThemeMode.LIGHT -> "浅色"
                                ThemeMode.DARK -> "深色"
                            },
                            selected = settings.theme == mode,
                            onSelect = { vm.setTheme(mode) },
                        )
                    }
                }
            }

            SettingsSection("数据") {
                SettingsGroup(title = null) {
                    SettingsNote("导出为 JSON 备份；导入会覆盖当前全部数据，导入前请先导出。")
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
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
            }

            SettingsSection("关于") {
                SettingsGroup(title = null) {
                    SettingsNote("夜灯 Nocturne 0.1.0\n数据只存在本机，不联网。")
                }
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

    if (editingMorning) {
        TimePickerDialog(
            title = "早间提醒时间",
            initial = settings.morningReminder ?: LocalTime.of(7, 30),
            onDismiss = { editingMorning = false },
            onConfirm = {
                vm.setMorning(it)
                editingMorning = false
            },
        )
    }

    if (editingEvening) {
        TimePickerDialog(
            title = "晚间提醒时间",
            initial = settings.eveningReminder ?: LocalTime.of(21, 30),
            onDismiss = { editingEvening = false },
            onConfirm = {
                vm.setEvening(it)
                editingEvening = false
            },
        )
    }

    // 纯文字提示：按设计原则不使用常驻动画组件。
    if (busy) {
        AlertDialog(
            onDismissRequest = { },
            confirmButton = { },
            title = { Text("正在处理") },
            text = { Text("请稍候，正在读写备份文件。") },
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

private val shortTime = DateTimeFormatter.ofPattern("HH:mm")

/** 整行可点的单选行，右侧当前值。 */
@Composable
private fun SettingRow(label: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .selectable(selected = false, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun ChoiceRow(label: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerDialog(
    title: String,
    initial: LocalTime,
    onDismiss: () -> Unit,
    onConfirm: (LocalTime) -> Unit,
) {
    val state = rememberTimePickerState(
        initialHour = initial.hour,
        initialMinute = initial.minute,
        is24Hour = true,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { TimePicker(state = state) },
        confirmButton = {
            TextButton(onClick = { onConfirm(LocalTime.of(state.hour, state.minute)) }) {
                Text("确定")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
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
