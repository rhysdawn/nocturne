package io.github.rhysdawn.nocturne.data.repo

import io.github.rhysdawn.nocturne.data.db.TaskDao
import io.github.rhysdawn.nocturne.data.db.TaskEntity
import io.github.rhysdawn.nocturne.domain.logic.OverdueResolver
import io.github.rhysdawn.nocturne.domain.model.Task
import io.github.rhysdawn.nocturne.domain.model.TaskStatus
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class TaskRepository(
    private val taskDao: TaskDao,
    private val checkIns: CheckInRepository,
    private val settings: SettingsRepository,
    private val clock: Clock,
) {
    fun observeDay(day: LocalDate): Flow<List<Task>> =
        taskDao.observeTasksForDay(day).map { list -> list.map { it.toModel() } }

    /** 一次性读取当天任务，供通知等非响应式场景使用。 */
    suspend fun snapshot(day: LocalDate): List<Task> =
        taskDao.tasksForDay(day).map { it.toModel() }

    fun observeBetween(from: LocalDate, to: LocalDate): Flow<List<Task>> =
        taskDao.observeTasksBetween(from, to).map { list -> list.map { it.toModel() } }

    suspend fun add(day: LocalDate, title: String, subject: String?) {
        val order = taskDao.tasksForDay(day).maxOfOrNull { it.sortOrder } ?: -1
        taskDao.upsert(
            TaskEntity(
                learningDay = day,
                title = title.trim(),
                subject = subject,
                sortOrder = order + 1,
            ),
        )
        checkIns.recalc(day)
    }

    suspend fun toggle(task: Task) {
        val nowDone = !task.done
        taskDao.upsert(
            task.copyEntity(
                done = nowDone,
                completedAt = if (nowDone) Instant.now(clock) else null,
            ),
        )
        checkIns.recalc(task.learningDay)
    }

    suspend fun delete(task: Task) {
        taskDao.deleteById(task.id)
        checkIns.recalc(task.learningDay)
    }

    /** 顺延：只改 learningDay，不复制任务；两个学习日都要重算。 */
    suspend fun defer(task: Task, targetDay: LocalDate) {
        taskDao.moveToDay(task.id, targetDay)
        checkIns.recalc(task.learningDay)
        checkIns.recalc(targetDay)
    }

    suspend fun archive(task: Task) {
        taskDao.archive(task.id)
        checkIns.recalc(task.learningDay)
    }

    /** 补做：保留在原学习日，仅标记完成。 */
    suspend fun completeInPlace(task: Task) {
        taskDao.upsert(task.copyEntity(done = true, completedAt = Instant.now(clock)))
        checkIns.recalc(task.learningDay)
    }

    suspend fun overdue(today: LocalDate): List<Task> {
        val earliest = today.minusDays(OverdueResolver.MAX_OVERDUE_DAYS)
        return taskDao.overdueTasks(today, earliest).map { it.toModel() }
    }

    /** 跨日结算：超过 3 天的欠账自动归档，并重算受影响的学习日。 */
    suspend fun settle(today: LocalDate) {
        val stale = taskDao.overdueTasks(today, LocalDate.MIN)
            .filter { OverdueResolver.shouldAutoArchive(it.toModel(), today) }
        if (stale.isEmpty()) return
        stale.forEach { taskDao.archive(it.id) }
        stale.map { it.learningDay }.distinct().forEach { checkIns.recalc(it) }
    }

    private fun TaskEntity.toModel() = Task(
        id = id,
        learningDay = learningDay,
        title = title,
        subject = subject,
        done = done,
        completedAt = completedAt,
        originTemplateId = originTemplateId,
        status = status,
        sortOrder = sortOrder,
    )

    private fun Task.copyEntity(done: Boolean, completedAt: Instant?) = TaskEntity(
        id = id,
        learningDay = learningDay,
        title = title,
        subject = subject,
        done = done,
        completedAt = completedAt,
        originTemplateId = originTemplateId,
        status = status,
        sortOrder = sortOrder,
    )
}
