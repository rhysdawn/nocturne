package io.github.rhysdawn.nocturne.feature.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.rhysdawn.nocturne.AppContainer
import io.github.rhysdawn.nocturne.domain.logic.CheckInCalculator
import io.github.rhysdawn.nocturne.domain.model.CheckInResult
import io.github.rhysdawn.nocturne.domain.model.Settings
import io.github.rhysdawn.nocturne.domain.model.Task
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TodayUiState(
    val day: LocalDate,
    val settings: Settings,
    val tasks: List<Task> = emptyList(),
    val overdue: List<Task> = emptyList(),
    val result: CheckInResult = CheckInCalculator.evaluate(0, 0, 80),
    val daysUntilExam: Long = 0,
    val showLateNightHint: Boolean = false,
) {
    val progress: Float
        get() = if (result.totalCount == 0) 0f else result.completedCount.toFloat() / result.totalCount
    val thresholdFraction: Float get() = settings.thresholdPercent / 100f
}

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModel(private val c: AppContainer) : ViewModel() {

    private val dayFlow = c.ticker.currentDay

    private val currentDay: StateFlow<LocalDate> = dayFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, c.learningDay.today())

    val state: StateFlow<TodayUiState> = combine(
        dayFlow,
        c.settings.settings,
    ) { day, settings -> day to settings }
        .flatMapLatest { (day, settings) ->
            c.templates.generateForDay(day)
            c.tasks.settle(day)
            combine(
                c.tasks.observeDay(day),
                c.settings.settings,
            ) { tasks, _ ->
                val overdue = c.tasks.overdue(day)
                TodayUiState(
                    day = day,
                    settings = settings,
                    tasks = tasks,
                    overdue = overdue,
                    result = CheckInCalculator.evaluate(
                        completedCount = tasks.count { it.done },
                        totalCount = tasks.size,
                        thresholdPercent = settings.thresholdPercent,
                    ),
                    daysUntilExam = settings.examDate.toEpochDay() - day.toEpochDay(),
                    showLateNightHint = c.learningDay.isBeforeBoundary(),
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial(currentDay.value))

    /** hero moment：某学习日首次达成 100% 时触发一次，重进页面不重播。 */
    private val heroShownDays = mutableSetOf<LocalDate>()
    private val _heroMoment = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val heroMoment: SharedFlow<Unit> = _heroMoment

    init {
        viewModelScope.launch {
            var previous: TodayUiState? = null
            state.collect { current ->
                val wasPerfect = previous?.result?.isPerfect == true
                if (current.result.isPerfect && !wasPerfect && heroShownDays.add(current.day)) {
                    _heroMoment.tryEmit(Unit)
                }
                previous = current
            }
        }
    }

    private fun initial(day: LocalDate) = TodayUiState(
        day = day,
        settings = Settings(),
        showLateNightHint = c.learningDay.isBeforeBoundary(),
    )

    fun addTask(title: String, subject: String?) {
        if (title.isBlank()) return
        viewModelScope.launch { c.tasks.add(state.value.day, title, subject) }
    }

    fun toggle(task: Task) = viewModelScope.launch { c.tasks.toggle(task) }

    fun delete(task: Task) = viewModelScope.launch { c.tasks.delete(task) }

    fun defer(task: Task) = viewModelScope.launch { c.tasks.defer(task, state.value.day) }

    fun completeInPlace(task: Task) = viewModelScope.launch { c.tasks.completeInPlace(task) }

    fun archive(task: Task) = viewModelScope.launch { c.tasks.archive(task) }

    fun onResume() {
        c.ticker.refresh()
        viewModelScope.launch { c.tasks.settle(c.learningDay.today()) }
    }
}
