package io.github.rhysdawn.nocturne.domain.logic

import io.github.rhysdawn.nocturne.domain.model.Task
import io.github.rhysdawn.nocturne.domain.model.TaskStatus
import java.time.LocalDate

object OverdueResolver {

    const val MAX_OVERDUE_DAYS = 3L

    /** 早于当前学习日 [maxDays] 天仍未完成的任务，应自动归档。 */
    fun shouldAutoArchive(task: Task, today: LocalDate, maxDays: Long = MAX_OVERDUE_DAYS): Boolean =
        task.status == TaskStatus.TODO &&
            !task.done &&
            task.learningDay.isBefore(today.minusDays(maxDays))

    /** 首页「待处置」条只展示最近 [maxDays] 天的欠账。 */
    fun overdueWithin(tasks: List<Task>, today: LocalDate, maxDays: Long = MAX_OVERDUE_DAYS): List<Task> =
        tasks.filter {
            it.status == TaskStatus.TODO &&
                !it.done &&
                it.learningDay.isBefore(today) &&
                !it.learningDay.isBefore(today.minusDays(maxDays))
        }
}
