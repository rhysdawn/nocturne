package io.github.rhysdawn.nocturne.data.backup

import android.content.ContentResolver
import android.net.Uri
import androidx.room.withTransaction
import io.github.rhysdawn.nocturne.data.db.CheckInEntity
import io.github.rhysdawn.nocturne.data.db.NocturneDatabase
import io.github.rhysdawn.nocturne.data.db.TaskEntity
import io.github.rhysdawn.nocturne.data.db.TemplateEntity
import io.github.rhysdawn.nocturne.data.repo.SettingsRepository
import io.github.rhysdawn.nocturne.domain.model.Settings
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class BackupRepository(
    private val database: NocturneDatabase,
    private val settings: SettingsRepository,
    private val contentResolver: ContentResolver,
    private val appVersion: String,
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = false
        encodeDefaults = true
    }

    suspend fun export(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val current = settings.current()
            val backup = BackupFile(
                schemaVersion = BackupFile.CURRENT_SCHEMA,
                exportedAt = Instant.now().toString(),
                appVersion = appVersion,
                settings = current.toBackup(),
                tasks = database.taskDao().all().map { it.toBackup() },
                checkIns = database.checkInDao().all().map { it.toBackup() },
                templates = database.templateDao().all().map { it.toBackup() },
            )
            val text = json.encodeToString(BackupFile.serializer(), backup)
            contentResolver.openOutputStream(uri)?.use { out ->
                out.write(text.toByteArray(Charsets.UTF_8))
            } ?: error("无法写入所选文件")
        }
    }

    /**
     * 全量覆盖导入。先完整解析并校验，全部合法后才动数据库；
     * 清空与写入放在同一个事务里，任何一步失败都会回滚。
     */
    suspend fun import(uri: Uri): ImportResult = withContext(Dispatchers.IO) {
        val parsed = runCatching {
            val text = contentResolver.openInputStream(uri)?.use {
                it.readBytes().toString(Charsets.UTF_8)
            } ?: return@runCatching null
            json.decodeFromString(BackupFile.serializer(), text)
        }.getOrNull() ?: return@withContext ImportResult.Failure("文件无法解析，可能不是有效的备份")

        val mapped = BackupMapper.map(parsed).getOrElse {
            return@withContext ImportResult.Failure(it.message ?: "备份内容格式不正确")
        }

        val writeResult = runCatching {
            database.withTransaction {
                database.taskDao().clear()
                database.checkInDao().clear()
                database.templateDao().clear()
                database.taskDao().upsertAll(mapped.tasks)
                database.checkInDao().upsertAll(mapped.checkIns)
                database.templateDao().upsertAll(mapped.templates)
            }
        }
        if (writeResult.isFailure) {
            return@withContext ImportResult.Failure(
                "写入失败，已回滚：${writeResult.exceptionOrNull()?.message}",
            )
        }

        settings.update { mapped.settings }
        ImportResult.Success
    }

    private fun Settings.toBackup() = BackupSettings(
        examDate = examDate.toString(),
        targetSchool = targetSchool,
        thresholdPercent = thresholdPercent,
        dayBoundaryHour = dayBoundaryHour,
        morningReminder = morningReminder?.toString(),
        eveningReminder = eveningReminder?.toString(),
        theme = theme.name,
        onboarded = onboarded,
    )

    private fun TaskEntity.toBackup() = BackupTask(
        id = id,
        learningDay = learningDay.toEpochDay(),
        title = title,
        subject = subject,
        done = done,
        completedAt = completedAt?.toEpochMilli(),
        originTemplateId = originTemplateId,
        status = status.name,
        sortOrder = sortOrder,
    )

    private fun CheckInEntity.toBackup() = BackupCheckIn(
        learningDay = learningDay.toEpochDay(),
        completedCount = completedCount,
        totalCount = totalCount,
        thresholdPercent = thresholdPercent,
        achieved = achieved,
        isPerfect = isPerfect,
    )

    private fun TemplateEntity.toBackup() = BackupTemplate(
        id = id,
        title = title,
        subject = subject,
        repeatType = repeatType.name,
        weekdays = weekdays,
        estimateMinutes = estimateMinutes,
        archived = archived,
        createdAt = createdAt.toEpochMilli(),
    )
}
