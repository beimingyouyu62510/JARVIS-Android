package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskRecoveryPresentationTest {
    private fun result(
        id: String,
        capabilityId: String,
        state: TaskState,
        disposition: TaskRecoveryDisposition
    ) = TaskRecoveryResult(
        snapshot = TaskRecoverySnapshot(
            taskId = id,
            capabilityId = capabilityId,
            state = state,
            outcome = when (state) {
                TaskState.NEEDS_ATTENTION -> TaskExecutionOutcome.NEEDS_ATTENTION
                TaskState.SUCCEEDED -> TaskExecutionOutcome.VERIFIED
                TaskState.FAILED -> TaskExecutionOutcome.FAILED
                TaskState.CANCELLED -> TaskExecutionOutcome.CANCELLED
                else -> TaskExecutionOutcome.NONE
            },
            revision = 2L,
            createdAtMillis = 100L,
            updatedAtMillis = 250L,
            dispatchStartedAtMillis = if (state in setOf(TaskState.NEEDS_ATTENTION, TaskState.SUCCEEDED, TaskState.FAILED)) 150L else null
        ),
        disposition = disposition
    )

    @Test
    fun onlyUnresolvedAttentionItemsArePresented() {
        val summaries = TaskRecoveryPresentation.pendingAttention(
            listOf(
                result("attention", "device.report", TaskState.NEEDS_ATTENTION,
                    TaskRecoveryDisposition.REQUIRES_ATTENTION),
                result("cancelled", "device.report", TaskState.CANCELLED,
                    TaskRecoveryDisposition.CANCELLED_BEFORE_DISPATCH),
                result("terminal", "device.report", TaskState.CANCELLED,
                    TaskRecoveryDisposition.PRESERVED_TERMINAL)
            )
        )

        assertEquals(1, summaries.size)
        assertEquals("attention", summaries.single().taskId)
        assertEquals("设备信息检查", summaries.single().capabilityLabelZh)
        assertEquals("Device report", summaries.single().capabilityLabelEn)
        assertEquals(250L, summaries.single().updatedAtMillis)
    }

    @Test
    fun unknownCapabilityRemainsVisibleAsGenericHistoricalItem() {
        val summary = TaskRecoveryPresentation.pendingAttention(
            listOf(result("old-task", "removed.capability", TaskState.NEEDS_ATTENTION,
                TaskRecoveryDisposition.REQUIRES_ATTENTION))
        ).single()

        assertEquals("未知或已移除的能力", summary.capabilityLabelZh)
        assertEquals("Unknown or removed capability", summary.capabilityLabelEn)
    }

    @Test
    fun presentationContainsOnlySafeMetadataAndNeverPromotesDispatchToSuccess() {
        val summary = TaskRecoveryPresentation.pendingAttention(
            listOf(result("task", "system.logcat.capture", TaskState.NEEDS_ATTENTION,
                TaskRecoveryDisposition.REQUIRES_ATTENTION))
        ).single()

        assertEquals("task", summary.taskId)
        assertTrue(summary.capabilityLabelZh.contains("日志"))
        assertEquals(250L, summary.updatedAtMillis)
    }

    @Test
    fun emptyRecoveryAndNoAttentionProduceNoHomeItems() {
        assertTrue(TaskRecoveryPresentation.pendingAttention(emptyList()).isEmpty())
        assertTrue(TaskRecoveryPresentation.pendingAttention(
            listOf(result("cancelled", "device.report", TaskState.CANCELLED,
                TaskRecoveryDisposition.CANCELLED_BEFORE_DISPATCH))
        ).isEmpty())
    }

    @Test
    fun currentSessionAttentionSnapshotsAreImmediatelyPresented() {
        val snapshots = listOf(
            result("current-app-launch", "app.launch", TaskState.NEEDS_ATTENTION,
                TaskRecoveryDisposition.REQUIRES_ATTENTION).snapshot,
            result("completed", "device.report", TaskState.CANCELLED,
                TaskRecoveryDisposition.PRESERVED_TERMINAL).snapshot
        )
        val summaries = TaskRecoveryPresentation.pendingAttentionSnapshots(snapshots)
        assertEquals(listOf("current-app-launch"), summaries.map { it.taskId })
        assertEquals("Launch app", summaries.single().capabilityLabelEn)
    }

    @Test
    fun recentTerminalHistoryShowsOnlyTrueTerminalStatesNewestFirstAndIsBounded() {
        val snapshots = listOf(
            result("attention", "app.launch", TaskState.NEEDS_ATTENTION,
                TaskRecoveryDisposition.REQUIRES_ATTENTION).snapshot.copy(updatedAtMillis = 500L),
            result("old-success", "device.report", TaskState.SUCCEEDED,
                TaskRecoveryDisposition.PRESERVED_TERMINAL).snapshot.copy(updatedAtMillis = 100L),
            result("new-failure", "app.launch", TaskState.FAILED,
                TaskRecoveryDisposition.PRESERVED_TERMINAL).snapshot.copy(updatedAtMillis = 400L),
            result("blocked", "root.status", TaskState.BLOCKED,
                TaskRecoveryDisposition.PRESERVED_TERMINAL).snapshot.copy(updatedAtMillis = 300L),
            result("cancelled", "device.report", TaskState.CANCELLED,
                TaskRecoveryDisposition.PRESERVED_TERMINAL).snapshot.copy(updatedAtMillis = 200L)
        )

        val summaries = TaskRecoveryPresentation.recentTerminalSnapshots(snapshots, limit = 3)

        assertEquals(listOf("new-failure", "blocked", "cancelled"), summaries.map { it.taskId })
        assertEquals(listOf(TaskState.FAILED, TaskState.BLOCKED, TaskState.CANCELLED),
            summaries.map { it.state })
        assertEquals(listOf(400L, 300L, 200L), summaries.map { it.updatedAtMillis })
        assertEquals("Launch app", summaries.first().capabilityLabelEn)
    }

    @Test
    fun recentTerminalHistoryDoesNotCallUnresolvedTasksCompleted() {
        val summaries = TaskRecoveryPresentation.recentTerminalSnapshots(
            listOf(
                result("unresolved", "app.launch", TaskState.NEEDS_ATTENTION,
                    TaskRecoveryDisposition.REQUIRES_ATTENTION).snapshot,
                result("verified", "device.report", TaskState.SUCCEEDED,
                    TaskRecoveryDisposition.PRESERVED_TERMINAL).snapshot
            )
        )

        assertEquals(listOf("verified"), summaries.map { it.taskId })
        assertEquals(TaskState.SUCCEEDED, summaries.single().state)
    }

    @Test
    fun reviewableIdsUseCompleteRetainedHistoryAndExcludeTerminalItems() {
        val snapshots = listOf(
            result("attention-one", "device.report", TaskState.NEEDS_ATTENTION,
                TaskRecoveryDisposition.REQUIRES_ATTENTION).snapshot,
            result("attention-two", "app.launch", TaskState.NEEDS_ATTENTION,
                TaskRecoveryDisposition.REQUIRES_ATTENTION).snapshot,
            result("terminal", "device.report", TaskState.CANCELLED,
                TaskRecoveryDisposition.PRESERVED_TERMINAL).snapshot
        )

        assertEquals(setOf("attention-one", "attention-two"),
            TaskRecoveryPresentation.reviewableTaskIds(snapshots))
    }
}
