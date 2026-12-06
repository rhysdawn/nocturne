package io.github.rhysdawn.nocturne.data.backup

import io.github.rhysdawn.nocturne.data.db.CheckInEntity
import io.github.rhysdawn.nocturne.data.db.TaskEntity
import io.github.rhysdawn.nocturne.data.db.TemplateEntity
import io.github.rhysdawn.nocturne.domain.model.RepeatType
import io.github.rhysdawn.nocturne.domain.model.Settings
import io.github.rhysdawn.nocturne.domain.model.TaskStatus
import io.github.rhysdawn.nocturne.domain.model.ThemeMode
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

/** 纯逻辑：备份文件 → 数据库实体。不依赖 Android，可在 JVM 单测里直接验证。 */
object BackupMapper {

    data class Mapped(
        val settings: Settings,
        val tasks: List<TaskEntity>,
        val checkIns: List<CheckInEntity>,
        val templates: List<TemplateEntity>,
    )

    fun map(backup: BackupFile): Result<Mapped> = runCatching {
        require(backup.schemaVersion == BackupFile.CURRENT_SCHEMA) {
            "备份版本 ${backup.schemaVersion} 与当前版本 ${BackupFile.CURRENT_SCHEMA} 不兼容"
        }
        Mapped(
            settings = backup.settings.toModel(),
            tasks = backup.tasks.map { it.toEntity() },
            checkIns = backup.checkIns.map { it.toEntity() },
            templates = backup.templates.map { it.toEntity() },
        )
    }

    private fun BackupSettings.toModel() = Settings(
        examDate = LocalDate.parse(examDate),
        targetSchool = targetSchool,
        thresholdPercent = thresholdPercent.coerceIn(50, 100),
        dayBoundaryHour = dayBoundaryHour.coerceIn(0, 6),
        morningReminder = morningReminder?.let(LocalTime::parse),
        eveningReminder = eveningReminder?.let(LocalTime::parse),
        theme = ThemeMode.valueOf(theme),
        onboarded = onboarded,
    )

    private fun BackupTask.toEntity(): TaskEntity {
        require(title.isNotBlank()) { "任务标题为空" }
        require(sortOrder >= 0) { "排序值非法" }
        return TaskEntity(
            id = id,
            learningDay = LocalDate.ofEpochDay(learningDay),
            title = title,
            subject = subject,
            done = done,
            completedAt = completedAt?.let(Instant::ofEpochMilli),
            originTemplateId = originTemplateId,
            status = TaskStatus.valueOf(status),
            sortOrder = sortOrder,
        )
    }

    private fun BackupCheckIn.toEntity(): CheckInEntity {
        require(thresholdPercent in 50..100) { "达标线超出范围" }
        require(completedCount >= 0 && totalCount >= 0) { "计数为负" }
        require(completedCount <= totalCount) { "完成数超过总数" }
        return CheckInEntity(
            learningDay = LocalDate.ofEpochDay(learningDay),
            completedCount = completedCount,
            totalCount = totalCount,
            thresholdPercent = thresholdPercent,
            achieved = achieved,
            isPerfect = isPerfect,
        )
    }

    private fun BackupTemplate.toEntity(): TemplateEntity {
        require(title.isNotBlank()) { "模板标题为空" }
        return TemplateEntity(
            id = id,
            title = title,
            subject = subject,
            repeatType = RepeatType.valueOf(repeatType),
            weekdays = weekdays,
            estimateMinutes = estimateMinutes,
            archived = archived,
            createdAt = Instant.ofEpochMilli(createdAt),
        )
    }
}
