package io.github.rhysdawn.nocturne.domain.logic

import io.github.rhysdawn.nocturne.domain.model.CheckIn
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CheckInCalculatorTest {

    @Test
    fun `0 个任务是休息日`() {
        val result = CheckInCalculator.evaluate(0, 0, 80)
        assertTrue(result.isRestDay)
        assertFalse(result.achieved)
        assertFalse(result.isPerfect)
    }

    @Test
    fun `80 百分比达标线向下取整到所需任务数`() {
        assertEquals(4, CheckInCalculator.evaluate(0, 5, 80).requiredCount)
        assertEquals(1, CheckInCalculator.evaluate(0, 1, 80).requiredCount)
        assertEquals(3, CheckInCalculator.evaluate(0, 3, 80).requiredCount)
    }

    @Test
    fun `达标判定按完成数乘 100 与阈值乘总数比较`() {
        assertTrue(CheckInCalculator.evaluate(4, 5, 80).achieved)
        assertFalse(CheckInCalculator.evaluate(3, 5, 80).achieved)
        assertTrue(CheckInCalculator.evaluate(3, 3, 100).achieved)
    }

    @Test
    fun `全部完成是完美一天`() {
        val result = CheckInCalculator.evaluate(5, 5, 80)
        assertTrue(result.isPerfect)
        assertTrue(result.achieved)
    }

    @Test
    fun `连续天数遇到未达标中断`() {
        val days = listOf(
            checkIn(1, 3, 3, true),
            checkIn(2, 1, 3, false),
            checkIn(3, 3, 3, true),
            checkIn(4, 3, 3, true),
        )
        assertEquals(2, CheckInCalculator.currentStreak(days))
    }

    @Test
    fun `休息日不中断连续天数`() {
        val days = listOf(
            checkIn(1, 3, 3, true),
            checkIn(2, 0, 0, false),
            checkIn(3, 3, 3, true),
        )
        assertEquals(2, CheckInCalculator.currentStreak(days))
    }

    private fun checkIn(day: Long, completed: Int, total: Int, achieved: Boolean) = CheckIn(
        learningDay = LocalDate.ofEpochDay(day),
        completedCount = completed,
        totalCount = total,
        thresholdPercent = 80,
        achieved = achieved,
        isPerfect = total > 0 && completed == total,
    )
}
