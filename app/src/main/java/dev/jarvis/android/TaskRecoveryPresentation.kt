package dev.jarvis.android

/**
 * Safe, read-only projection of recovered task metadata for the Home screen.
 * It intentionally has no arguments, execution identity, grant or output fields.
 */
data class RecoveredTaskSummary(
    val taskId: String,
    val capabilityLabelZh: String,
    val capabilityLabelEn: String,
    val updatedAtMillis: Long
)

data class RecentTerminalTaskSummary(
    val taskId: String,
    val capabilityLabelZh: String,
    val capabilityLabelEn: String,
    val state: TaskState,
    val updatedAtMillis: Long
)

object TaskRecoveryPresentation {
    /**
     * Read-only history projection. It deliberately does not imply that an outcome
     * is undelivered; without a durable acknowledgement, retained history may appear
     * again on a later app start.
     */
    fun recentTerminalSnapshots(
        snapshots: List<TaskRecoverySnapshot>,
        limit: Int = 3
    ): List<RecentTerminalTaskSummary> {
        require(limit > 0) { "History limit must be positive" }
        val terminalStates = setOf(
            TaskState.SUCCEEDED, TaskState.FAILED, TaskState.CANCELLED, TaskState.BLOCKED
        )
        return snapshots.asSequence()
            .filter { it.state in terminalStates }
            .sortedByDescending { it.updatedAtMillis }
            .take(limit)
            .map { snapshot ->
                val labels = capabilityLabels(snapshot.capabilityId)
                RecentTerminalTaskSummary(
                    taskId = snapshot.taskId,
                    capabilityLabelZh = labels.first,
                    capabilityLabelEn = labels.second,
                    state = snapshot.state,
                    updatedAtMillis = snapshot.updatedAtMillis
                )
            }
            .toList()
    }
    fun pendingAttention(results: List<TaskRecoveryResult>): List<RecoveredTaskSummary> =
        results.asSequence()
            .filter {
                it.disposition == TaskRecoveryDisposition.REQUIRES_ATTENTION &&
                    it.snapshot.state == TaskState.NEEDS_ATTENTION
            }
            .map { result ->
                val snapshot = result.snapshot
                val labels = capabilityLabels(snapshot.capabilityId)
                RecoveredTaskSummary(
                    taskId = snapshot.taskId,
                    capabilityLabelZh = labels.first,
                    capabilityLabelEn = labels.second,
                    updatedAtMillis = snapshot.updatedAtMillis
                )
            }
            .toList()

    /** Projects retained unresolved snapshots, including tasks created in this process. */
    fun pendingAttentionSnapshots(snapshots: List<TaskRecoverySnapshot>): List<RecoveredTaskSummary> =
        snapshots.asSequence()
            .filter { it.state == TaskState.NEEDS_ATTENTION }
            .map { snapshot ->
                val labels = capabilityLabels(snapshot.capabilityId)
                RecoveredTaskSummary(snapshot.taskId, labels.first, labels.second, snapshot.updatedAtMillis)
            }
            .toList()

    /**
     * Review metadata is scoped to the complete retained NEEDS_ATTENTION history,
     * not the Home screen's intentionally truncated three-item projection.
     */
    internal fun reviewableTaskIds(snapshots: List<TaskRecoverySnapshot>): Set<String> =
        snapshots.asSequence()
            .filter { it.state == TaskState.NEEDS_ATTENTION }
            .map { it.taskId }
            .toSet()

    private fun capabilityLabels(capabilityId: String): Pair<String, String> =
        when (capabilityId) {
            "android.settings.open" -> "打开系统设置" to "Open Android Settings"
            "app.launch" -> "打开应用" to "Launch app"
            "device.report" -> "设备信息检查" to "Device report"
            "root.status" -> "Root 状态检查" to "Root status check"
            "kernelsu.modules" -> "KernelSU 模块检查" to "KernelSU module check"
            "system.logcat.capture" -> "系统日志采集" to "System log capture"
            else -> "未知或已移除的能力" to "Unknown or removed capability"
        }
}
