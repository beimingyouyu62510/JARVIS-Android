package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertNotEquals
import org.junit.Test

class TaskLifecycleCoordinatorTest {
    @Test fun startCreatesRunningTaskWithUniqueIdentity() {
        val coordinator = TaskLifecycleCoordinator(nowMillis = { 100L })
        val first = coordinator.start("android.settings.open")
        val second = coordinator.start("app.launch")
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
    }

    @Test fun androidDispatchRemainsUnverifiedAndNeedsAttention() {
        val coordinator = TaskLifecycleCoordinator(nowMillis = { 100L })
        val task = coordinator.start("android.settings.open")
        val dispatched = coordinator.recordDispatched(task.taskId)
        assertEquals(TaskState.VERIFYING, dispatched.state)
        assertEquals(TaskExecutionOutcome.DISPATCHED, dispatched.outcome)
        val pending = coordinator.recordVerification(task.taskId, TaskVerificationResult.NEEDS_ATTENTION)
        assertEquals(TaskState.NEEDS_ATTENTION, pending.state)
        assertEquals(TaskExecutionOutcome.NEEDS_ATTENTION, pending.outcome)
    }

    @Test fun dispatchFailureCannotBeReportedAsSuccess() {
        val coordinator = TaskLifecycleCoordinator(nowMillis = { 100L })
        val task = coordinator.start("app.launch")
        val failed = coordinator.recordExecutionFailure(task.taskId)
        assertEquals(TaskState.FAILED, failed.state)
        assertEquals(TaskExecutionOutcome.FAILED, failed.outcome)
        assertThrows(IllegalArgumentException::class.java) {
            coordinator.recordDispatched("unknown")
        }
    }
}
