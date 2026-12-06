package io.github.rhysdawn.nocturne.notification

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import io.github.rhysdawn.nocturne.MainActivity
import io.github.rhysdawn.nocturne.NocturneApp
import io.github.rhysdawn.nocturne.R
import io.github.rhysdawn.nocturne.domain.model.Settings
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 通知的唯一出口：建渠道、发提醒、处理「顺延」动作。
 *
 * 两个提醒共用一个渠道（低打扰、无声），因为它们是同一件事的两个时点。
 * 权限被拒时 [canPost] 返回 false，调用方必须给出应用内提示——
 * 静默失败是不允许的。
 */
object Notifications {

    // 渠道重要性创建后不可由代码修改。早期版本用过 "reminder"（LOW），
    // 换 id 以便已安装的测试包也能拿到正确的重要性，旧渠道在 ensureChannel 里删除。
    const val CHANNEL_REMINDER = "reminder_v2"
    private const val LEGACY_CHANNEL_REMINDER = "reminder"

    /** 早间提醒：今天要做什么。 */
    const val ID_MORNING = 1001

    /** 晚间提醒：今天还差多少。 */
    const val ID_EVENING = 1002

    const val ACTION_DEFER = "io.github.rhysdawn.nocturne.action.DEFER"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_REMINDER,
            "每日提醒",
            // DEFAULT 而不是 LOW：LOW 会被系统折叠进「静音」分组，
            // 提醒就完全看不见了。但也不给声音和震动——
            // 温和的意思是「出现时不打扰」，不是「出现了等于没出现」。
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "早上提醒今天要做什么，晚上提醒还差多少。"
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
        }
        manager.createNotificationChannel(channel)
        // 渠道重要性创建后不能由代码改，所以早期用过的 "reminder" 直接删掉。
        // 删除后系统会一并清掉该渠道下残留的通知。
        manager.deleteNotificationChannel(LEGACY_CHANNEL_REMINDER)
    }

    /** Android 13+ 需要运行时权限；更低版本还要看用户是否在系统里关了通知。 */
    fun canPost(context: Context): Boolean {
        val enabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (!enabled) return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun showMorning(context: Context, settings: Settings, taskCount: Int) {
        val (title, body) = ReminderCopy.morning(
            examDate = settings.examDate,
            today = LocalDate.now(),
            taskCount = taskCount,
        )
        post(context, ID_MORNING, title, body, withDeferAction = false)
    }

    fun showEvening(context: Context, remaining: Int) {
        val (title, body) = ReminderCopy.evening(remaining)
        post(context, ID_EVENING, title, body, withDeferAction = ReminderCopy.needsDeferAction(remaining))
    }

    private fun post(
        context: Context,
        id: Int,
        title: String,
        body: String,
        withDeferAction: Boolean,
    ) {
        if (!canPost(context)) return
        ensureChannel(context)

        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_REMINDER)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openApp)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setOnlyAlertOnce(true)

        if (withDeferAction) {
            val defer = PendingIntent.getBroadcast(
                context,
                1,
                Intent(context, NotificationActionReceiver::class.java).apply {
                    action = ACTION_DEFER
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(0, "顺延到今天", defer)
        }

        // canPost 已经检查过权限；这里再兜一层 SecurityException，
        // 因为权限可能在检查与 notify 之间被撤销。
        @SuppressLint("MissingPermission")
        runCatching {
            NotificationManagerCompat.from(context).notify(id, builder.build())
        }
    }

    fun cancelAll(context: Context) {
        NotificationManagerCompat.from(context).apply {
            cancel(ID_MORNING)
            cancel(ID_EVENING)
        }
    }
}

/**
 * 通知按钮的落地：不打开 App 也能改数据。
 *
 * 顺延的目标永远是「现在这个学习日」，而不是任务原本的日子——
 * 用户点按钮时想的是「今天再给我一次机会」。
 */
class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Notifications.ACTION_DEFER) return
        val app = context.applicationContext as NocturneApp
        val container = app.container
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val today = container.learningDay.today()
                container.tasks.overdue(today).forEach { task ->
                    container.tasks.defer(task, today)
                }
                Notifications.cancelAll(context)
            } finally {
                pending.finish()
            }
        }
    }
}
