package io.github.rhysdawn.nocturne.feature.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.rhysdawn.nocturne.core.ui.SectionCard
import io.github.rhysdawn.nocturne.domain.model.CheckIn
import io.github.rhysdawn.nocturne.ui.dockClearance
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(vm: StatsViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("统计") },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .dockClearance()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SectionCard {
                Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                    StatBlock("累计打卡", "${state.totalDays} 天")
                    StatBlock("连续打卡", "${state.streak} 天")
                }
            }
            MonthGrid(state.month, state.checkIns)
            Text(
                "颜色越深表示当天完成率越高；空白格表示休息日。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StatBlock(label: String, value: String) {
    Column {
        Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MonthGrid(month: LocalDate, checkIns: Map<LocalDate, CheckIn>) {
    val days = month.lengthOfMonth()
    val firstDayOffset = month.dayOfWeek.value - 1
    val cells = List(firstDayOffset) { null } + (1..days).map { month.withDayOfMonth(it) }
    SectionCard {
        Text(
            month.format(DateTimeFormatter.ofPattern("yyyy 年 M 月")),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            listOf("一", "二", "三", "四", "五", "六", "日").forEach {
                Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            cells.chunked(7).forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    week.forEach { day ->
                        Box(Modifier.weight(1f)) { DayCell(day, day?.let { checkIns[it] }) }
                    }
                    repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun DayCell(day: LocalDate?, checkIn: CheckIn?) {
    val empty = MaterialTheme.colorScheme.surfaceContainerHigh
    val achieved = MaterialTheme.colorScheme.primary
    val partial = MaterialTheme.colorScheme.secondary
    // 用实色插值而不是 alpha：半透明色叠在页面底色上，
    // 深色模式下深浅差会被背景吃掉，热力图就看不出来了。
    val fill = when {
        day == null -> Color.Transparent
        checkIn == null -> empty
        checkIn.totalCount == 0 -> lerp(empty, MaterialTheme.colorScheme.surface, 0.5f)
        else -> {
            val ratio = checkIn.completedCount.toFloat() / checkIn.totalCount
            if (checkIn.achieved) {
                lerp(MaterialTheme.colorScheme.primaryContainer, achieved, ratio)
            } else {
                lerp(empty, partial, 0.25f + 0.5f * ratio)
            }
        }
    }
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .background(fill, RoundedCornerShape(6.dp)),
        contentAlignment = Alignment.Center,
    ) {
        if (day != null) {
            Text(
                day.dayOfMonth.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = if (checkIn?.achieved == true) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}
