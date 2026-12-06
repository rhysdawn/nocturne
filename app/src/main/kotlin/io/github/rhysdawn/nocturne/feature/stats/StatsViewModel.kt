package io.github.rhysdawn.nocturne.feature.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.rhysdawn.nocturne.AppContainer
import io.github.rhysdawn.nocturne.domain.logic.CheckInCalculator
import io.github.rhysdawn.nocturne.domain.model.CheckIn
import java.time.LocalDate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class StatsUiState(
    val month: LocalDate,
    val checkIns: Map<LocalDate, CheckIn>,
    val streak: Int,
    val totalDays: Int,
)

class StatsViewModel(private val c: AppContainer) : ViewModel() {
    val state: StateFlow<StatsUiState> = c.checkIns.all
        .map { list ->
            val byDay = list.associateBy { it.learningDay }
            StatsUiState(
                month = c.learningDay.today().withDayOfMonth(1),
                checkIns = byDay,
                streak = CheckInCalculator.currentStreak(list),
                totalDays = CheckInCalculator.achievedDays(list),
            )
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            StatsUiState(c.learningDay.today().withDayOfMonth(1), emptyMap(), 0, 0),
        )
}
