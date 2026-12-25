package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertNotEquals
import org.junit.Test

class TaskLifecycleCoordinatorTest {
    @Test
    fun taskIdsRemainUniqueAcrossFreshCoordinatorsAtTheSameTimestamp() {
        val first = TaskLifecycleCoordinator(nowMillis = { 42_000L })
            .createForAuthorization("app.launch")
        val restarted = TaskLifecycleCoordinator(nowMillis = { 42_000L })
            .createForAuthorization("app.launch")

        assertNotEquals(first.taskId, restarted.taskId)
    }

    @Test fun authorizationTasksUseUniqueIdentityAndStartOnlyAfterAuthorization() {
        val coordinator = TaskLifecycleCoordinator(nowMillis = { 100L })
        val firstPending = coordinator.createForAuthorization("android.settings.open")
        val secondPending = coordinator.createForAuthorization("app.launch")
        val first = coordinator.beginAuthorizedExecution(firstPending.taskId)
        val second = coordinator.beginAuthorizedExecution(secondPending.taskId)
        assertEquals(TaskState.RUNNING, first.state)
        assertEquals(TaskState.RUNNING, second.state)
        assertNotEquals(first.taskId, second.taskId)
        assertEquals("android.settings.open", coordinator.get(first.taskId)?.capabilityId)
    }

    @Test fun authorizationTaskRemainsValidatingUntilExplicitlyStarted() {
        val coordinator = TaskLifecycleCoordinator(nowMillis = { 100L })
        val pending = coordinator.createForAuthorization("system.logcat.capture")
        assertEquals(TaskState.VALIDATING, pending.state)
        assertEquals(pending.taskId, coordinator.get(pending.taskId)?.taskId)
        val running = coordinator.beginAuthorizedExecution(pending.taskId)
        assertEquals(TaskState.RUNNING, running.state)
        assertEquals(pending.taskId, running.taskId)
        assertEquals(pending.taskId, running.executionIdentity?.taskId)
        assertEquals("system.logcat.capture", running.executionIdentity?.capabilityId)
    }

    @Test fun cancelledAuthorizationTaskCannotEnterRunning() {
        val coordinator = TaskLifecycleCoordinator(nowMillis = { 100L })
        val pending = coordinator.createForAuthorization("app.launch")
        val cancelled = coordinator.cancel(pending.taskId)

        assertEquals(TaskState.CANCELLED, cancelled.state)
        assertThrows(IllegalArgumentException::class.java) {
            coordinator.beginAuthorizedExecution(pending.taskId)
        }
        assertEquals(TaskState.CANCELLED, coordinator.get(pending.taskId)?.state)
    }

    @Test fun androidDispatchRemainsUnverifiedAndNeedsAttention() {
        val coordinator = TaskLifecycleCoordinator(nowMillis = { 100L })
        val pending = coordinator.createForAuthorization("android.settings.open")
        val task = coordinator.beginAuthorizedExecution(pending.taskId)
        val dispatched = coordinator.recordDispatched(task.taskId)
        assertEquals(TaskState.VERIFYING, dispatched.state)
        assertEquals(TaskExecutionOutcome.DISPATCHED, dispatched.outcome)
        assertThrows(IllegalArgumentException::class.java) {
            coordinator.recordVerification(task.taskId, task.executionIdentity!!.copy(attemptId = "stale"), TaskVerificationResult.VERIFIED)
        }
        val needsAttention = coordinator.recordVerification(task.taskId, task.executionIdentity!!, TaskVerificationResult.NEEDS_ATTENTION)
        assertEquals(TaskState.NEEDS_ATTENTION, needsAttention.state)
        assertEquals(TaskExecutionOutcome.NEEDS_ATTENTION, needsAttention.outcome)
        assertEquals(task.executionIdentity, needsAttention.executionIdentity)
    }

    @Test fun processFailureAfterDispatchClosesVerifyingTaskAsFailed() {
        val coordinator = TaskLifecycleCoordinator(nowMillis = { 100L })
        val pending = coordinator.createForAuthorization("root.status")
        val running = coordinator.beginAuthorizedExecution(pending.taskId)
        val verifying = coordinator.recordDispatched(running.taskId)
        assertEquals(TaskState.VERIFYING, verifying.state)

        val failed = coordinator.recordExecutionFailure(running.taskId)
        assertEquals(TaskState.FAILED, failed.state)
        assertEquals(TaskExecutionOutcome.FAILED, failed.outcome)
    }

    @Test fun dispatchFailureCannotBeReportedAsSuccess() {
        val coordinator = TaskLifecycleCoordinator(nowMillis = { 100L })
        val pending = coordinator.createForAuthorization("app.launch")
        val task = coordinator.beginAuthorizedExecution(pending.taskId)
        val failed = coordinator.recordExecutionFailure(task.taskId)
        assertEquals(TaskState.FAILED, failed.state)
        assertEquals(TaskExecutionOutcome.FAILED, failed.outcome)
        assertThrows(IllegalArgumentException::class.java) {
            coordinator.recordDispatched("unknown")
        }
    }
}
