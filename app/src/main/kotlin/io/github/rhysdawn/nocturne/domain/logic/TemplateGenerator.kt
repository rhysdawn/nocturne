package io.github.rhysdawn.nocturne.domain.logic

import io.github.rhysdawn.nocturne.domain.model.RepeatType
import io.github.rhysdawn.nocturne.domain.model.Task
import io.github.rhysdawn.nocturne.domain.model.TaskStatus
import io.github.rhysdawn.nocturne.domain.model.Template
import java.time.LocalDate

object TemplateGenerator {

    fun appliesOn(template: Template, day: LocalDate): Boolean {
        if (template.archived) return false
        return when (template.repeatType) {
            RepeatType.DAILY -> true
            RepeatType.WEEKLY -> day.dayOfWeek.value in template.weekdays
        }
    }

    /**
     * 生成当天缺少的模板任务。用 learningDay + originTemplateId 去重，保证一天只生成一次。
     */
    fun generate(day: LocalDate, templates: List<Template>, existing: List<Task>): List<Task> {
        val generatedIds = existing.mapNotNull { it.originTemplateId }.toSet()
        var order = existing.maxOfOrNull { it.sortOrder } ?: -1
        return templates
            .filter { appliesOn(it, day) && it.id !in generatedIds }
            .map { template ->
                order++
                Task(
                    id = 0,
                    learningDay = day,
                    title = template.title,
                    subject = template.subject,
                    done = false,
                    completedAt = null,
                    originTemplateId = template.id,
                    status = TaskStatus.TODO,
                    sortOrder = order,
                )
            }
    }
}
