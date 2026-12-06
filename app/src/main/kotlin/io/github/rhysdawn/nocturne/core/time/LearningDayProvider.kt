package io.github.rhysdawn.nocturne.core.time

import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * 学习日唯一入口。业务日期一律经此计算，禁止直接 LocalDate.now()。
 * 一个学习日从当天 [boundaryHour] 点开始，到次日同一时刻结束。
 */
class LearningDayProvider(private val clock: Clock) {

    @Volatile
    var boundaryHour: Int = 4
        private set

    fun updateBoundaryHour(hour: Int) {
        boundaryHour = hour.coerceIn(0, 6)
    }

    fun now(): LocalDateTime = LocalDateTime.now(clock)

    fun today(now: LocalDateTime = this.now()): LocalDate =
        now.minusHours(boundaryHour.toLong()).toLocalDate()

    /** 距离下一个学习日边界的毫秒数，至少 1 秒。 */
    fun millisUntilNextBoundary(): Long {
        val now = now()
        val boundary = LocalTime.of(boundaryHour, 0)
        val target = if (now.toLocalTime().isBefore(boundary)) {
            now.toLocalDate().atTime(boundary)
        } else {
            now.toLocalDate().plusDays(1).atTime(boundary)
        }
        return Duration.between(now, target).toMillis().coerceAtLeast(1_000)
    }

    /** 0 点到边界点之间打开 App 时，界面提示当前仍属于前一天。 */
    fun isBeforeBoundary(): Boolean = now().toLocalTime().isBefore(LocalTime.of(boundaryHour, 0))
}
