package io.github.rhysdawn.nocturne.domain.logic

import io.github.rhysdawn.nocturne.domain.model.RepeatType
import io.github.rhysdawn.nocturne.domain.model.Task
import io.github.rhysdawn.nocturne.domain.model.TaskStatus
import io.github.rhysdawn.nocturne.domain.model.Template
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TemplateGeneratorTest {

    private val day = LocalDate.of(2026, 12, 7) // 周一

    @Test
    fun `每日模板每天都适用`() {
        val template = template(id = 1, repeat = RepeatType.DAILY)
        assertTrue(TemplateGenerator.appliesOn(template, day))
    }

    @Test
    fun `每周模板只在指定星期生效`() {
        val monday = template(id = 1, repeat = RepeatType.WEEKLY, weekdays = setOf(1))
        val tuesday = template(id = 2, repeat = RepeatType.WEEKLY, weekdays = setOf(2))
        assertTrue(TemplateGenerator.appliesOn(monday, day))
        assertFalse(TemplateGenerator.appliesOn(tuesday, day))
    }

    @Test
    fun `归档模板不再生成`() {
        val template = template(id = 1, repeat = RepeatType.DAILY).copy(archived = true)
        assertFalse(TemplateGenerator.appliesOn(template, day))
    }

    @Test
    fun `同一天同一模板只生成一次`() {
        val templates = listOf(template(id = 1, repeat = RepeatType.DAILY))
        val existing = listOf(task(originTemplateId = 1))
        val generated = TemplateGenerator.generate(day, templates, existing)
        assertTrue(generated.isEmpty())
    }

    @Test
    fun `新模板按已有排序继续追加`() {
        val templates = listOf(template(id = 2, repeat = RepeatType.DAILY))
        val existing = listOf(task(originTemplateId = 1, sortOrder = 4))
        val generated = TemplateGenerator.generate(day, templates, existing)
        assertEquals(1, generated.size)
        assertEquals(5, generated.single().sortOrder)
    }

    private fun template(
        id: Long,
        repeat: RepeatType,
        weekdays: Set<Int> = emptySet(),
        archived: Boolean = false,
    ) = Template(
        id = id,
        title = "背单词",
        subject = "英语",
        repeatType = repeat,
        weekdays = weekdays,
        estimateMinutes = null,
        archived = archived,
    )

    private fun task(originTemplateId: Long, sortOrder: Int = 0) = Task(
        id = 10,
        learningDay = day,
        title = "背单词",
        subject = "英语",
        done = false,
        completedAt = null,
        originTemplateId = originTemplateId,
        status = TaskStatus.TODO,
        sortOrder = sortOrder,
    )
}
