package io.github.rhysdawn.nocturne.notification

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReminderCopyTest {

    private val today = LocalDate.of(2026, 12, 7)
    private val exam = LocalDate.of(2026, 12, 19)

    @Test
    fun `倒计时按天差计算`() {
        assertEquals("距初试还有 12 天", ReminderCopy.countdown(exam, today))
    }

    @Test
    fun `考试当天说今天初试`() {
        assertEquals("今天初试", ReminderCopy.countdown(today, today))
    }

    @Test
    fun `考完之后说已过多少天`() {
        assertEquals("初试已过 3 天", ReminderCopy.countdown(today, today.plusDays(3)))
    }

    @Test
    fun `没有任务时早间提醒不说数字`() {
        val (title, body) = ReminderCopy.morning(exam, today, taskCount = 0)
        assertEquals("早上好", title)
        assertTrue(body.contains("还没有安排任务"))
    }

    @Test
    fun `有任务时早间提醒带上数量`() {
        val (_, body) = ReminderCopy.morning(exam, today, taskCount = 5)
        assertTrue(body.contains("今天有 5 项任务"))
        assertTrue(body.contains("距初试还有 12 天"))
    }

    @Test
    fun `已达标时晚间提醒不再要求顺延`() {
        val (_, body) = ReminderCopy.evening(remaining = 0)
        assertTrue(body.contains("早点休息"))
        assertFalse(ReminderCopy.needsDeferAction(0))
    }

    @Test
    fun `未达标时晚间提醒允许明天继续`() {
        val (_, body) = ReminderCopy.evening(remaining = 2)
        assertTrue(body.contains("还差 2 项"))
        assertTrue(body.contains("明天继续也可以"))
        assertTrue(ReminderCopy.needsDeferAction(2))
    }
}
