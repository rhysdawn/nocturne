package io.github.rhysdawn.nocturne

import android.app.Application
import io.github.rhysdawn.nocturne.core.time.DayTicker
import io.github.rhysdawn.nocturne.core.time.LearningDayProvider
import io.github.rhysdawn.nocturne.data.backup.BackupRepository
import io.github.rhysdawn.nocturne.data.db.NocturneDatabase
import io.github.rhysdawn.nocturne.data.prefs.SettingsStore
import io.github.rhysdawn.nocturne.data.repo.CheckInRepository
import io.github.rhysdawn.nocturne.data.repo.SettingsRepository
import io.github.rhysdawn.nocturne.data.repo.TaskRepository
import io.github.rhysdawn.nocturne.data.repo.TemplateRepository
import io.github.rhysdawn.nocturne.notification.ReminderScheduler
import io.github.rhysdawn.nocturne.ui.AppViewModelFactory
import java.time.Clock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val clock: Clock = Clock.systemDefaultZone()
    val learningDay = LearningDayProvider(clock)
    val ticker = DayTicker(learningDay)

    private val database = NocturneDatabase.create(application)
    private val settingsStore = SettingsStore(application)

    val settings = SettingsRepository(settingsStore)
    val checkIns = CheckInRepository(database.checkInDao(), database.taskDao(), settings)
    val tasks = TaskRepository(database.taskDao(), checkIns, settings, clock)
    val templates = TemplateRepository(database.templateDao(), database.taskDao())
    val backup = BackupRepository(
        database = database,
        settings = settings,
        contentResolver = application.contentResolver,
        appVersion = BuildConfig.VERSION_NAME,
    )

    val viewModelFactory = AppViewModelFactory(this)

    init {
        scope.launch {
            settings.settings.collect {
                learningDay.updateBoundaryHour(it.dayBoundaryHour)
                // 边界变化后立即重算学习日，否则要等下一个定时器。
                ticker.refresh()
            }
        }
        // 提醒时间一变就重排闹钟。放在这里而不是设置页，
        // 是因为导入备份也会改设置，那条路径不该漏掉排期。
        scope.launch {
            settings.settings.collect { current ->
                ReminderScheduler.reschedule(application, current, clock)
            }
        }
    }
}
