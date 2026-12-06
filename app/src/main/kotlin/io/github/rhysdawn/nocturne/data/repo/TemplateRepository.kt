package io.github.rhysdawn.nocturne.data.repo

import io.github.rhysdawn.nocturne.data.db.TaskDao
import io.github.rhysdawn.nocturne.data.db.TaskEntity
import io.github.rhysdawn.nocturne.data.db.TemplateDao
import io.github.rhysdawn.nocturne.data.db.TemplateEntity
import io.github.rhysdawn.nocturne.domain.logic.TemplateGenerator
import io.github.rhysdawn.nocturne.domain.model.RepeatType
import io.github.rhysdawn.nocturne.domain.model.Template
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class TemplateRepository(
    private val templateDao: TemplateDao,
    private val taskDao: TaskDao,
) {
    val templates: Flow<List<Template>> =
        templateDao.observeActive().map { list -> list.map { it.toModel() } }

    suspend fun save(template: Template) {
        templateDao.upsert(template.toEntity())
    }

    suspend fun archive(id: Long) = templateDao.archive(id)

    suspend fun delete(id: Long) = templateDao.deleteById(id)

    /** 进入首页或跨日时调用；用 learningDay + originTemplateId 去重。 */
    suspend fun generateForDay(day: LocalDate) {
        val templates = templateDao.active().map { it.toModel() }
        if (templates.isEmpty()) return
        val existing = taskDao.tasksForDay(day).map { it.toModel() }
        val missing = TemplateGenerator.generate(day, templates, existing)
        if (missing.isEmpty()) return
        taskDao.upsertAll(
            missing.map {
                TaskEntity(
                    learningDay = it.learningDay,
                    title = it.title,
                    subject = it.subject,
                    originTemplateId = it.originTemplateId,
                    sortOrder = it.sortOrder,
                )
            },
        )
    }

    private fun TemplateEntity.toModel() = Template(
        id = id,
        title = title,
        subject = subject,
        repeatType = repeatType,
        weekdays = weekdays?.split(',')?.mapNotNull(String::toIntOrNull)?.toSet() ?: emptySet(),
        estimateMinutes = estimateMinutes,
        archived = archived,
    )

    private fun Template.toEntity() = TemplateEntity(
        id = id,
        title = title,
        subject = subject,
        repeatType = repeatType,
        weekdays = if (repeatType == RepeatType.WEEKLY) weekdays.sorted().joinToString(",") else null,
        estimateMinutes = estimateMinutes,
        archived = archived,
        createdAt = Instant.now(),
    )

    private fun TaskEntity.toModel() = io.github.rhysdawn.nocturne.domain.model.Task(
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
