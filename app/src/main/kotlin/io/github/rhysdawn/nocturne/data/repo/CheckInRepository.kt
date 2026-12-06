package io.github.rhysdawn.nocturne.data.repo

import io.github.rhysdawn.nocturne.data.db.CheckInDao
import io.github.rhysdawn.nocturne.data.db.CheckInEntity
import io.github.rhysdawn.nocturne.data.db.TaskDao
import io.github.rhysdawn.nocturne.domain.logic.CheckInCalculator
import io.github.rhysdawn.nocturne.domain.model.CheckIn
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CheckInRepository(
    private val checkInDao: CheckInDao,
    private val taskDao: TaskDao,
    private val settings: SettingsRepository,
) {
    val all: Flow<List<CheckIn>> = checkInDao.observeAll().map { list -> list.map { it.toModel() } }

    suspend fun allOnce(): List<CheckIn> = checkInDao.all().map { it.toModel() }

    /**
     * 按当前任务集合重算某天的打卡记录。
     * 达标线取历史固化值；若当天还没有记录，则使用当前设置。
     */
    suspend fun recalc(day: LocalDate, thresholdOverride: Int? = null) {
        val tasks = taskDao.tasksForDay(day).filter { it.status.name != "ARCHIVED" }
        val completed = tasks.count { it.done }
        val threshold = thresholdOverride
            ?: checkInDao.checkInForDay(day)?.thresholdPercent
            ?: settings.current().thresholdPercent
        val result = CheckInCalculator.evaluate(completed, tasks.size, threshold)
        checkInDao.upsert(
            CheckInEntity(
                learningDay = day,
                completedCount = result.completedCount,
                totalCount = result.totalCount,
                thresholdPercent = result.thresholdPercent,
                achieved = result.achieved,
                isPerfect = result.isPerfect,
            ),
        )
    }

    private fun CheckInEntity.toModel() = CheckIn(
        learningDay = learningDay,
        completedCount = completedCount,
        totalCount = totalCount,
        thresholdPercent = thresholdPercent,
        achieved = achieved,
        isPerfect = isPerfect,
    )
}
