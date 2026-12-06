package io.github.rhysdawn.nocturne.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.rhysdawn.nocturne.domain.model.Settings
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    initial: Settings,
    onFinish: (examDate: LocalDate, targetSchool: String, threshold: Int) -> Unit,
) {
    var step by remember { mutableIntStateOf(0) }
    var examDate by remember { mutableStateOf(initial.examDate) }
    var targetSchool by remember { mutableStateOf("") }
    var threshold by remember { mutableIntStateOf(80) }
    var showDatePicker by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("欢迎使用夜灯") }) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text("第 ${step + 1} / 3 步", style = MaterialTheme.typography.labelMedium)
            when (step) {
                0 -> {
                    Text("初试是哪天？", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        "首页会显示倒计时。之后可以在设置里改。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(onClick = { showDatePicker = true }) {
                        Text(examDate.format(DateTimeFormatter.ofPattern("yyyy 年 M 月 d 日")))
                    }
                }
                1 -> {
                    Text("目标院校", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        "可以跳过，之后在设置里填。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    androidx.compose.material3.OutlinedTextField(
                        value = targetSchool,
                        onValueChange = { targetSchool = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("目标院校（可跳过）") },
                        singleLine = true,
                    )
                }
                else -> {
                    Text("打卡达标线", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        "完成到这个比例就算打卡成功，默认 80%。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text("$threshold%", style = MaterialTheme.typography.headlineMedium)
                    Slider(
                        value = threshold.toFloat(),
                        onValueChange = { threshold = (it / 10).toInt() * 10 },
                        valueRange = 50f..100f,
                        steps = 4,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (step > 0) {
                    TextButton(onClick = { step-- }) { Text("上一步") }
                }
                Button(
                    onClick = {
                        if (step < 2) step++ else onFinish(examDate, targetSchool.trim(), threshold)
                    },
                ) {
                    Text(if (step < 2) "下一步" else "开始")
                }
            }
        }
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = examDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let {
                            examDate = Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
                        }
                        showDatePicker = false
                    },
                ) { Text("确定") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("取消") } },
        ) {
            DatePicker(state = state)
        }
    }
}
