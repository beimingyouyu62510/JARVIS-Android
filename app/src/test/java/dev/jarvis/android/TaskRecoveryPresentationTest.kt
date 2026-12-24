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
            outcome = if (state == TaskState.NEEDS_ATTENTION) {
                TaskExecutionOutcome.NEEDS_ATTENTION
            } else {
                TaskExecutionOutcome.CANCELLED
            },
            revision = 2L,
            createdAtMillis = 100L,
            updatedAtMillis = 250L,
            dispatchStartedAtMillis = if (state == TaskState.NEEDS_ATTENTION) 150L else null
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
