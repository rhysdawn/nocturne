package io.github.rhysdawn.nocturne.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import io.github.rhysdawn.nocturne.domain.model.RepeatType
import io.github.rhysdawn.nocturne.domain.model.TaskStatus
import java.time.Instant
import java.time.LocalDate

@Entity(tableName = "task_template")
data class TemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subject: String?,
    val repeatType: RepeatType,
    @ColumnInfo(name = "weekdays") val weekdays: String?,
    val estimateMinutes: Int?,
    val archived: Boolean = false,
    val createdAt: Instant,
)

@Entity(
    tableName = "daily_task",
    indices = [Index("learningDay"), Index("originTemplateId")],
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val learningDay: LocalDate,
    val title: String,
    val subject: String?,
    val done: Boolean = false,
    val completedAt: Instant? = null,
    val originTemplateId: Long? = null,
    val status: TaskStatus = TaskStatus.TODO,
    val sortOrder: Int = 0,
)

@Entity(tableName = "daily_check_in")
data class CheckInEntity(
    @PrimaryKey val learningDay: LocalDate,
    val completedCount: Int,
    val totalCount: Int,
    val thresholdPercent: Int,
    val achieved: Boolean,
    val isPerfect: Boolean,
)

@Entity(tableName = "daily_review")
data class ReviewEntity(
    @PrimaryKey val learningDay: LocalDate,
    val mood: Int?,
    val note: String?,
)
