package io.github.rhysdawn.nocturne.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.rhysdawn.nocturne.NocturneApp
import io.github.rhysdawn.nocturne.domain.model.Settings
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 提醒闹钟的唯一排期入口。
 *
 * 每次设置变化、跨学习日、开机、时区/时间变更都要调用 [reschedule]，
 * 因为 AlarmManager 的闹钟会在重启后丢失，且「今天几点」依赖当前时区。
 *
 * 用 `setAndAllowWhileIdle` 而不是精确闹钟：提醒差几分钟无所谓，
 * 但精确闹钟要 `SCHEDULE_EXACT_ALARM` 权限，用户不授权就完全失效。
 */
object ReminderScheduler {

    const val ACTION_MORNING = "io.github.rhysdawn.nocturne.action.MORNING_REMINDER"
    const val ACTION_EVENING = "io.github.rhysdawn.nocturne.action.EVENING_REMINDER"

    private const val REQ_MORNING = 2001
    private const val REQ_EVENING = 2002

    fun reschedule(context: Context, settings: Settings, clock: Clock) {
        cancel(context)
        val today = LocalDate.now(clock)
        settings.morningReminder?.let { time ->
            schedule(context, ACTION_MORNING, REQ_MORNING, today, time, clock)
        }
        settings.eveningReminder?.let { time ->
            schedule(context, ACTION_EVENING, REQ_EVENING, today, time, clock)
        }
    }

    fun cancel(context: Context) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        manager.cancel(pendingIntent(context, ACTION_MORNING, REQ_MORNING))
        manager.cancel(pendingIntent(context, ACTION_EVENING, REQ_EVENING))
    }

    private fun schedule(
        context: Context,
        action: String,
        requestCode: Int,
        today: LocalDate,
        time: LocalTime,
        clock: Clock,
    ) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        // 今天的时间点已过就排到明天，避免设置完立刻弹一次。
        val now = ZonedDateTime.now(clock)
        var target = ZonedDateTime.of(today, time, now.zone)
        if (!target.isAfter(now)) target = target.plusDays(1)

        val intent = pendingIntent(context, action, requestCode)
        val triggerAt = target.toInstant().toEpochMilli()
        // setAndAllowWhileIdle 在 Doze 下也能唤醒，且不需要精确闹钟权限。
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, intent)
    }

    private fun pendingIntent(context: Context, action: String, requestCode: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            requestCode,
            Intent(context, ReminderReceiver::class.java).apply { this.action = action },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
}

/**
 * 闹钟到点：发通知，然后把自己排到明天。
 *
 * 自己重排而不是依赖别的事件，是因为用户可能好几天不开 App，
 * 只在启动时排期会导致提醒第二天就断掉。
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as NocturneApp
        val container = app.container
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = container.settings.current()
                val today = container.learningDay.today()
                // 通知里的数字必须和首页一致，所以先跑一遍模板生成与结算。
                container.templates.generateForDay(today)
                container.tasks.settle(today)
                val tasks = container.tasks.snapshot(today)
                when (intent.action) {
                    ReminderScheduler.ACTION_MORNING -> {
                        Notifications.showMorning(context, settings, tasks.size)
                    }
                    ReminderScheduler.ACTION_EVENING -> {
                        val required = (settings.thresholdPercent * tasks.size + 99) / 100
                        val done = tasks.count { it.done }
                        Notifications.showEvening(context, (required - done).coerceAtLeast(0))
                    }
                }
                // 发完立刻排下一次，保证用户长期不开 App 也能每天收到。
                ReminderScheduler.reschedule(context, settings, container.clock)
            } finally {
                pending.finish()
            }
        }
    }
}

/** 开机、改时间、改时区后重新排期——系统会清掉所有闹钟。 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as NocturneApp
        val container = app.container
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = container.settings.current()
                ReminderScheduler.reschedule(context, settings, container.clock)
                Notifications.ensureChannel(context)
            } finally {
                pending.finish()
            }
        }
    }
}
