package io.github.rhysdawn.nocturne.core.time

import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/**
 * 学习日变化信号。到边界自动切换；App 回到前台时调用 [refresh] 重新求值。
 */
class DayTicker(private val provider: LearningDayProvider) {

    private val refreshSignal = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    val currentDay: Flow<LocalDate> = flow {
        while (true) {
            emit(provider.today())
            withTimeoutOrNull(provider.millisUntilNextBoundary()) { refreshSignal.first() }
        }
    }.distinctUntilChanged()

    fun refresh() {
        refreshSignal.tryEmit(Unit)
    }
}
