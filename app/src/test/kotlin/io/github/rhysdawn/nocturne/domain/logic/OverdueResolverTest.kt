package io.github.rhysdawn.nocturne.domain.logic

import io.github.rhysdawn.nocturne.domain.model.Task
import io.github.rhysdawn.nocturne.domain.model.TaskStatus
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OverdueResolverTest {

    private val today = LocalDate.of(2026, 12, 10)

    @Test
    fun `三天内的欠账展示`() {
        val tasks = listOf(
            task(day = today.minusDays(1)),
            task(day = today.minusDays(3)),
            task(day = today.minusDays(4)),
        )
        val overdue = OverdueResolver.overdueWithin(tasks, today)
        assertEquals(2, overdue.size)
    }

    @Test
    fun `超过三天自动归档`() {
        assertTrue(OverdueResolver.shouldAutoArchive(task(today.minusDays(4)), today))
        assertFalse(OverdueResolver.shouldAutoArchive(task(today.minusDays(3)), today))
    }

    @Test
    fun `已完成任务不归档`() {
        val done = task(today.minusDays(10)).copy(done = true)
        assertFalse(OverdueResolver.shouldAutoArchive(done, today))
    }

    private fun task(day: LocalDate) = Task(
        id = 1,
        learningDay = day,
        title = "任务",
        subject = null,
        done = false,
        completedAt = null,
        originTemplateId = null,
        status = TaskStatus.TODO,
        sortOrder = 0,
    )
}
