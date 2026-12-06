package io.github.rhysdawn.nocturne.domain.logic

import io.github.rhysdawn.nocturne.domain.model.CheckIn
import io.github.rhysdawn.nocturne.domain.model.CheckInResult

object CheckInCalculator {

    /** 0 个任务不评比：不算打卡，也不算断签。 */
    fun evaluate(completedCount: Int, totalCount: Int, thresholdPercent: Int): CheckInResult {
        if (totalCount <= 0) {
            return CheckInResult(0, 0, thresholdPercent, achieved = false, isPerfect = false)
        }
        val completed = completedCount.coerceIn(0, totalCount)
        val achieved = completed * 100 >= thresholdPercent * totalCount
        return CheckInResult(
            completedCount = completed,
            totalCount = totalCount,
            thresholdPercent = thresholdPercent,
            achieved = achieved,
            isPerfect = completed == totalCount,
        )
    }

    /**
     * 连续达标天数：遇到任务数 > 0 且未达标的日子中断；休息日不中断也不增加。
     * [checkIns] 需按学习日升序排列。
     */
    fun currentStreak(checkIns: List<CheckIn>): Int {
        var streak = 0
        for (checkIn in checkIns.asReversed()) {
            when {
                checkIn.totalCount == 0 -> continue
                checkIn.achieved -> streak++
                else -> return streak
            }
        }
        return streak
    }

    fun achievedDays(checkIns: List<CheckIn>): Int = checkIns.count { it.achieved }
}
