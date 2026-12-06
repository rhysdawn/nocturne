package io.github.rhysdawn.nocturne.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.rhysdawn.nocturne.AppContainer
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

    private fun update(transform: (Settings) -> Settings) = viewModelScope.launch {
        c.settings.update(transform)
    }
}
