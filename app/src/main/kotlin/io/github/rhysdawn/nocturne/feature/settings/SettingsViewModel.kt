package io.github.rhysdawn.nocturne.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.rhysdawn.nocturne.AppContainer
import android.net.Uri
import io.github.rhysdawn.nocturne.data.backup.ImportResult
import io.github.rhysdawn.nocturne.domain.model.Settings
import io.github.rhysdawn.nocturne.domain.model.ThemeMode
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val c: AppContainer) : ViewModel() {
    val settings: StateFlow<Settings> = c.settings.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Settings())

    fun setExamDate(date: LocalDate) = update { it.copy(examDate = date) }

    fun setTargetSchool(value: String) = update { it.copy(targetSchool = value) }

    fun setThreshold(percent: Int) = update { it.copy(thresholdPercent = percent.coerceIn(50, 100)) }

    fun setBoundaryHour(hour: Int) = update { it.copy(dayBoundaryHour = hour.coerceIn(0, 6)) }

    fun setTheme(theme: ThemeMode) = update { it.copy(theme = theme) }

    fun setMorning(time: LocalTime?) = update { it.copy(morningReminder = time) }

    fun setEvening(time: LocalTime?) = update { it.copy(eveningReminder = time) }

    /** 导出/导入的结果通过一次性事件回传给界面。 */
    private val _message = kotlinx.coroutines.flow.MutableSharedFlow<String>(extraBufferCapacity = 1)
    val message: kotlinx.coroutines.flow.SharedFlow<String> = _message

    fun export(uri: Uri) = viewModelScope.launch {
        c.backup.export(uri)
            .onSuccess { _message.tryEmit("已导出到所选文件") }
            .onFailure { _message.tryEmit("导出失败：${it.message}") }
    }

    fun import(uri: Uri) = viewModelScope.launch {
        when (val result = c.backup.import(uri)) {
            is ImportResult.Success -> _message.tryEmit("导入完成")
            is ImportResult.Failure -> _message.tryEmit(result.reason)
        }
    }

    private fun update(transform: (Settings) -> Settings) = viewModelScope.launch {
        c.settings.update(transform)
    }
}
