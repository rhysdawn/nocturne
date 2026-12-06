package io.github.rhysdawn.nocturne.data.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM daily_task WHERE learningDay = :day ORDER BY sortOrder, id")
    fun observeTasksForDay(day: LocalDate): Flow<List<TaskEntity>>

    @Query("SELECT * FROM daily_task WHERE learningDay = :day ORDER BY sortOrder, id")
    suspend fun tasksForDay(day: LocalDate): List<TaskEntity>

    @Query(
        "SELECT * FROM daily_task WHERE learningDay < :today AND learningDay >= :earliest " +
            "AND done = 0 AND status = 'TODO' ORDER BY learningDay DESC, sortOrder",
    )
    suspend fun overdueTasks(today: LocalDate, earliest: LocalDate): List<TaskEntity>

    @Query("SELECT * FROM daily_task WHERE learningDay >= :from AND learningDay <= :to")
    fun observeTasksBetween(from: LocalDate, to: LocalDate): Flow<List<TaskEntity>>

    @Upsert
    suspend fun upsert(task: TaskEntity): Long

    @Upsert
    suspend fun upsertAll(tasks: List<TaskEntity>)

    @Query("DELETE FROM daily_task WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE daily_task SET learningDay = :day WHERE id = :id")
    suspend fun moveToDay(id: Long, day: LocalDate)

    @Query("UPDATE daily_task SET status = 'ARCHIVED' WHERE id = :id")
    suspend fun archive(id: Long)

    @Query("SELECT * FROM daily_task ORDER BY learningDay, sortOrder, id")
    suspend fun all(): List<TaskEntity>

    @Query("DELETE FROM daily_task")
    suspend fun clear()
}

@Dao
interface CheckInDao {
    @Query("SELECT * FROM daily_check_in WHERE learningDay = :day")
    suspend fun checkInForDay(day: LocalDate): CheckInEntity?

    @Query("SELECT * FROM daily_check_in ORDER BY learningDay")
    fun observeAll(): Flow<List<CheckInEntity>>

    @Query("SELECT * FROM daily_check_in ORDER BY learningDay")
    suspend fun all(): List<CheckInEntity>

    @Upsert
    suspend fun upsert(checkIn: CheckInEntity)

    @Upsert
    suspend fun upsertAll(checkIns: List<CheckInEntity>)

    @Query("DELETE FROM daily_check_in")
    suspend fun clear()
}

@Dao
interface TemplateDao {
    @Query("SELECT * FROM task_template WHERE archived = 0 ORDER BY id")
    fun observeActive(): Flow<List<TemplateEntity>>

    @Query("SELECT * FROM task_template WHERE archived = 0 ORDER BY id")
    suspend fun active(): List<TemplateEntity>

    @Upsert
    suspend fun upsert(template: TemplateEntity): Long

    @Query("UPDATE task_template SET archived = 1 WHERE id = :id")
    suspend fun archive(id: Long)

    @Query("DELETE FROM task_template WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM task_template ORDER BY id")
    suspend fun all(): List<TemplateEntity>

    @Upsert
    suspend fun upsertAll(templates: List<TemplateEntity>)

    @Query("DELETE FROM task_template")
    suspend fun clear()
}
