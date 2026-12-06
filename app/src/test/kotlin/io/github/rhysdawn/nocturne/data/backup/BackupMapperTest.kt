package io.github.rhysdawn.nocturne.data.backup

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BackupMapperTest {

    private fun validBackup(
        schemaVersion: Int = BackupFile.CURRENT_SCHEMA,
        tasks: List<BackupTask> = listOf(task()),
        checkIns: List<BackupCheckIn> = listOf(checkIn()),
        templates: List<BackupTemplate> = emptyList(),
    ) = BackupFile(
        schemaVersion = schemaVersion,
        exportedAt = "2026-12-06T12:00:00Z",
        appVersion = "0.1.0",
        settings = settings(),
        tasks = tasks,
        checkIns = checkIns,
        templates = templates,
    )

    @Test
    fun `合法备份可以完整映射`() {
        val result = BackupMapper.map(validBackup())
        assertTrue(result.isSuccess)
        val mapped = result.getOrThrow()
        assertEquals(1, mapped.tasks.size)
        assertEquals(1, mapped.checkIns.size)
        assertEquals("背单词", mapped.tasks.single().title)
        assertEquals(80, mapped.settings.thresholdPercent)
    }

    @Test
    fun `不兼容的 schema 版本必须整体拒绝`() {
        val result = BackupMapper.map(validBackup(schemaVersion = 99))
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message.orEmpty().contains("不兼容"))
    }

    @Test
    fun `空标题的任务会被拒绝`() {
        val result = BackupMapper.map(validBackup(tasks = listOf(task(title = "  "))))
        assertTrue(result.isFailure)
    }

    @Test
    fun `完成数超过总数会被拒绝`() {
        val result = BackupMapper.map(validBackup(checkIns = listOf(checkIn(completed = 5, total = 3))))
        assertTrue(result.isFailure)
    }

    @Test
    fun `达标线超出范围会被拒绝`() {
        val result = BackupMapper.map(validBackup(checkIns = listOf(checkIn(threshold = 120))))
        assertTrue(result.isFailure)
    }

    @Test
    fun `非法枚举值会被拒绝`() {
        val result = BackupMapper.map(validBackup(tasks = listOf(task(status = "UNKNOWN"))))
        assertTrue(result.isFailure)
    }

    private fun settings() = BackupSettings(
        examDate = "2026-12-19",
        targetSchool = "某大学",
        thresholdPercent = 80,
        dayBoundaryHour = 4,
        morningReminder = null,
        eveningReminder = null,
        theme = "SYSTEM",
        onboarded = true,
    )

    private fun task(
        title: String = "背单词",
        status: String = "TODO",
    ) = BackupTask(
        id = 1,
        learningDay = 20793,
        title = title,
        subject = "英语",
        done = true,
        completedAt = 1_796_559_115_126,
        originTemplateId = null,
        status = status,
        sortOrder = 0,
    )

    private fun checkIn(
        completed: Int = 1,
        total: Int = 1,
        threshold: Int = 80,
    ) = BackupCheckIn(
        learningDay = 20793,
        completedCount = completed,
        totalCount = total,
        thresholdPercent = threshold,
        achieved = true,
        isPerfect = true,
    )
}
