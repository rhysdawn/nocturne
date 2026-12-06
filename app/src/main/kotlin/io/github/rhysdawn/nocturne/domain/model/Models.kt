package io.github.rhysdawn.nocturne.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

enum class TaskStatus { TODO, DEFERRED, ARCHIVED }

enum class RepeatType { DAILY, WEEKLY }

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class Task(
    val id: Long,
    val learningDay: LocalDate,
    val title: String,
    val subject: String?,
    val done: Boolean,
    val completedAt: Instant?,
    val originTemplateId: Long?,
    val status: TaskStatus,
    val sortOrder: Int,
)

data class Template(
    val id: Long,
    val title: String,
    val subject: String?,
    val repeatType: RepeatType,
    val weekdays: Set<Int>,
    val estimateMinutes: Int?,
    val archived: Boolean,
)

data class CheckIn(
    val learningDay: LocalDate,
    val completedCount: Int,
    val totalCount: Int,
    val thresholdPercent: Int,
    val achieved: Boolean,
    val isPerfect: Boolean,
)

data class CheckInResult(
    val completedCount: Int,
    val totalCount: Int,
    val thresholdPercent: Int,
    val achieved: Boolean,
    val isPerfect: Boolean,
) {
    val isRestDay: Boolean get() = totalCount == 0
    val requiredCount: Int
        get() = if (totalCount == 0) 0 else (thresholdPercent * totalCount + 99) / 100
}

data class Settings(
    val examDate: LocalDate = LocalDate.of(2026, 12, 19),
    val targetSchool: String = "",
    val thresholdPercent: Int = 80,
    val dayBoundaryHour: Int = 4,
    val morningReminder: LocalTime? = null,
    val eveningReminder: LocalTime? = null,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val onboarded: Boolean = false,
)

data class Review(
    val learningDay: LocalDate,
    val mood: Int?,
    val note: String?,
)
