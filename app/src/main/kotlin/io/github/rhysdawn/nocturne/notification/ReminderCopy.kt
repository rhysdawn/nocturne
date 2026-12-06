package io.github.rhysdawn.nocturne.notification

import java.time.LocalDate

/**
 * 通知文案的纯逻辑，与 Android 解耦，便于单测。
 *
 * 语气要求：不催促、不指责。晚间的提醒尤其要允许「今天没做完」，
 * 否则这个 App 就变成制造焦虑的工具了。
 */
object ReminderCopy {

    fun countdown(examDate: LocalDate, today: LocalDate): String {
        val days = examDate.toEpochDay() - today.toEpochDay()
        return when {
            days > 0 -> "距初试还有 $days 天"
            days == 0L -> "今天初试"
            else -> "初试已过 ${-days} 天"
        }
    }

    fun morning(examDate: LocalDate, today: LocalDate, taskCount: Int): Pair<String, String> {
        val countdown = countdown(examDate, today)
        val body = if (taskCount == 0) {
            "$countdown。今天还没有安排任务。"
        } else {
            "$countdown。今天有 $taskCount 项任务。"
        }
        return "早上好" to body
    }

    fun evening(remaining: Int): Pair<String, String> {
        val body = if (remaining <= 0) {
            "今天已经达标，早点休息。"
        } else {
            "还差 $remaining 项达标。不用勉强，明天继续也可以。"
        }
        return "今天过得怎么样" to body
    }

    /** 晚间提醒是否需要「顺延」按钮：已经达标就没必要给。 */
    fun needsDeferAction(remaining: Int): Boolean = remaining > 0
}
