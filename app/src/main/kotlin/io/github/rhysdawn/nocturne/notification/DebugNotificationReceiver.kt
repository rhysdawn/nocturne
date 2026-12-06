package io.github.rhysdawn.nocturne.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.rhysdawn.nocturne.NocturneApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 仅供调试：从 adb 手动触发一条提醒，验证通知外观与渠道设置。
 *
 * 正式包不注册这个 receiver，见 AndroidManifest 的 debug 变体。
 */
class DebugNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as NocturneApp
        val container = app.container
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = container.settings.current()
                val today = container.learningDay.today()
                container.templates.generateForDay(today)
                val tasks = container.tasks.snapshot(today)
                when (intent.getStringExtra("kind")) {
                    "evening" -> {
                        val required = (settings.thresholdPercent * tasks.size + 99) / 100
                        val done = tasks.count { it.done }
                        Notifications.showEvening(context, (required - done).coerceAtLeast(0))
                    }
                    else -> Notifications.showMorning(context, settings, tasks.size)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
