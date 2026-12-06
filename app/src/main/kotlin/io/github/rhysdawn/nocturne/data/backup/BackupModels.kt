package io.github.rhysdawn.nocturne.data.backup

import kotlinx.serialization.Serializable

/**
 * 导出文件的根结构。schemaVersion 用于导入前校验；
 * 不兼容的版本必须整体拒绝，不能部分写入。
 */
@Serializable
data class BackupFile(
    val schemaVersion: Int,
    val exportedAt: String,
    val appVersion: String,
    val settings: BackupSettings,
    val tasks: List<BackupTask>,
    val checkIns: List<BackupCheckIn>,
    val templates: List<BackupTemplate>,
) {
    companion object {
        const val CURRENT_SCHEMA = 1
    }
}

@Serializable
data class BackupSettings(
    val examDate: String,
    val targetSchool: String,
    val thresholdPercent: Int,
    val dayBoundaryHour: Int,
    val morningReminder: String? = null,
    val eveningReminder: String? = null,
    val theme: String,
    val onboarded: Boolean,
)

@Serializable
data class BackupTask(
    val id: Long,
    val learningDay: Long,
    val title: String,
    val subject: String? = null,
    val done: Boolean,
    val completedAt: Long? = null,
    val originTemplateId: Long? = null,
    val status: String,
    val sortOrder: Int,
)

@Serializable
data class BackupCheckIn(
    val learningDay: Long,
    val completedCount: Int,
    val totalCount: Int,
    val thresholdPercent: Int,
    val achieved: Boolean,
    val isPerfect: Boolean,
)

@Serializable
data class BackupTemplate(
    val id: Long,
    val title: String,
    val subject: String? = null,
    val repeatType: String,
    val weekdays: String? = null,
    val estimateMinutes: Int? = null,
    val archived: Boolean,
    val createdAt: Long,
)

sealed interface ImportResult {
    data object Success : ImportResult
    data class Failure(val reason: String) : ImportResult
}
