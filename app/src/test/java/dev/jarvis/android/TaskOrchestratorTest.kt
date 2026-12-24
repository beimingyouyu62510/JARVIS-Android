package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskOrchestratorTest {
    private fun newRunningTask(orchestrator: TaskOrchestrator, id: String = "task-1"): ManagedTask {
        orchestrator.create(id, "device.report")
        orchestrator.beginValidation(id)
        return orchestrator.applyDecision(id, ExecutionDecision.EXECUTE)
    }

    private fun identity(orchestrator: TaskOrchestrator, id: String) = requireNotNull(orchestrator.get(id)?.executionIdentity)

    @Test fun dispatchIsNotReportedAsTaskSuccess() {
        val orchestrator = TaskOrchestrator()
        newRunningTask(orchestrator)
        val dispatched = orchestrator.recordDispatched("task-1")
        assertEquals(TaskState.VERIFYING, dispatched.state)
        assertEquals(TaskExecutionOutcome.DISPATCHED, dispatched.outcome)
        assertTrue(dispatched.state != TaskState.SUCCEEDED)
    }

    @Test fun onlyVerifiedOutcomeCanSucceed() {
        val orchestrator = TaskOrchestrator()
        newRunningTask(orchestrator)
        orchestrator.recordDispatched("task-1")
        val completed = orchestrator.recordVerification(
            "task-1", identity(orchestrator, "task-1"), TaskVerificationResult.VERIFIED
        )
        assertEquals(TaskState.SUCCEEDED, completed.state)
        assertEquals(TaskExecutionOutcome.VERIFIED, completed.outcome)
    }

    @Test fun failureAndUserHandoffRemainDistinct() {
        val failed = TaskOrchestrator()
        newRunningTask(failed)
        failed.recordDispatched("task-1")
        assertEquals(TaskExecutionOutcome.FAILED,
            failed.recordVerification("task-1", identity(failed, "task-1"), TaskVerificationResult.FAILED).outcome)

        val handoff = TaskOrchestrator()
        newRunningTask(handoff)
        handoff.recordDispatched("task-1")
        val waiting = handoff.recordVerification(
            "task-1", identity(handoff, "task-1"), TaskVerificationResult.USER_ACTION_REQUIRED
        )
        assertEquals(TaskState.AWAITING_USER, waiting.state)
        assertEquals(TaskExecutionOutcome.AWAITING_USER, waiting.outcome)
    }

    @Test fun approvalAndHandoffMustRevalidateBeforeExecution() {
        val orchestrator = TaskOrchestrator()
        orchestrator.create("task-1", "app.launch")
        orchestrator.beginValidation("task-1")
        orchestrator.applyDecision("task-1", ExecutionDecision.REQUEST_CONFIRMATION)
        assertEquals(TaskState.AWAITING_APPROVAL, orchestrator.get("task-1")?.state)
        assertThrows(IllegalArgumentException::class.java) {
            orchestrator.recordDispatched("task-1")
        }
        orchestrator.approveAndRevalidate("task-1")
        orchestrator.applyDecision("task-1", ExecutionDecision.EXECUTE)
        orchestrator.recordDispatched("task-1")
        val previousAttempt = identity(orchestrator, "task-1")
        orchestrator.recordVerification("task-1", previousAttempt, TaskVerificationResult.USER_ACTION_REQUIRED)
        orchestrator.resumeAfterUserHandoff("task-1")
        assertEquals(TaskState.VALIDATING, orchestrator.get("task-1")?.state)
        assertEquals(TaskExecutionOutcome.AWAITING_USER, orchestrator.get("task-1")?.outcome)
        assertThrows(IllegalArgumentException::class.java) {
            orchestrator.recordDispatched("task-1")
        }
        val resumed = orchestrator.applyDecision("task-1", ExecutionDecision.EXECUTE)
        assertEquals(TaskState.RUNNING, resumed.state)
        assertTrue(previousAttempt != resumed.executionIdentity)
        assertEquals(TaskExecutionOutcome.NONE, resumed.outcome)
    }

    @Test fun blockedTaskCannotDispatchAndTaskIdsCannotBeReused() {
        val orchestrator = TaskOrchestrator()
        orchestrator.create("task-1", "system.logcat.capture")
        assertThrows(IllegalArgumentException::class.java) {
            orchestrator.create("task-1", "root.status")
        }
        orchestrator.beginValidation("task-1")
        val blocked = orchestrator.applyDecision("task-1", ExecutionDecision.BLOCK_PERMISSION)
        assertEquals(TaskState.BLOCKED, blocked.state)
        assertThrows(IllegalArgumentException::class.java) {
            orchestrator.recordDispatched("task-1")
        }
    }

    @Test fun processStartFailureIsRecordedAsFailed() {
        val orchestrator = TaskOrchestrator()
        newRunningTask(orchestrator)
        val failed = orchestrator.recordExecutionFailure("task-1")
        assertEquals(TaskState.FAILED, failed.state)
        assertEquals(TaskExecutionOutcome.FAILED, failed.outcome)
    }

    @Test fun terminalHistoryIsBoundedAndEvictsOldestCompletedTask() {
        val orchestrator = TaskOrchestrator(maxRetainedTasks = 2)
        listOf("task-1", "task-2", "task-3").forEach { id ->
            orchestrator.create(id, "device.report")
            orchestrator.beginValidation(id)
            orchestrator.applyDecision(id, ExecutionDecision.BLOCK_PERMISSION)
        }
        assertEquals(null, orchestrator.get("task-1"))
        assertEquals(TaskState.BLOCKED, orchestrator.get("task-2")?.state)
        assertEquals(TaskState.BLOCKED, orchestrator.get("task-3")?.state)
    }

    @Test fun activeTasksAreNeverEvictedAndCapacityRejectsNewWork() {
        val orchestrator = TaskOrchestrator(maxRetainedTasks = 1)
        newRunningTask(orchestrator, "active-1")
        assertThrows(IllegalStateException::class.java) {
            orchestrator.create("active-2", "device.report")
        }
        assertEquals(TaskState.RUNNING, orchestrator.get("active-1")?.state)
        assertEquals(null, orchestrator.get("active-2"))
    }

    @Test fun oldestTerminalTaskIsEvictedOnlyWhenNewCapacityIsNeeded() {
        val orchestrator = TaskOrchestrator(maxRetainedTasks = 2)
        listOf("task-1", "task-2").forEach { id ->
            orchestrator.create(id, "device.report")
            orchestrator.beginValidation(id)
            orchestrator.applyDecision(id, ExecutionDecision.BLOCK_PERMISSION)
        }
        orchestrator.create("task-3", "device.report")
        assertEquals(null, orchestrator.get("task-1"))
        assertEquals(TaskState.BLOCKED, orchestrator.get("task-2")?.state)
        assertEquals(TaskState.PROPOSED, orchestrator.get("task-3")?.state)
    }

    @Test fun taskHistoryLimitMustBePositive() {
        assertThrows(IllegalArgumentException::class.java) {
            TaskOrchestrator(maxRetainedTasks = 0)
        }
    }

    @Test fun cancellationAfterDispatchIsTerminalAndDistinctFromFailure() {
        val orchestrator = TaskOrchestrator()
        newRunningTask(orchestrator)
        orchestrator.recordDispatched("task-1")
        val cancelled = orchestrator.recordVerification("task-1", identity(orchestrator, "task-1"), TaskVerificationResult.CANCELLED
        )
        assertEquals(TaskState.CANCELLED, cancelled.state)
        assertEquals(TaskExecutionOutcome.CANCELLED, cancelled.outcome)
    }

    @Test fun needsAttentionCanOnlyResumeThroughFreshValidation() {
        val orchestrator = TaskOrchestrator()
        newRunningTask(orchestrator)
        orchestrator.recordDispatched("task-1")
        val attention = orchestrator.recordVerification("task-1", identity(orchestrator, "task-1"), TaskVerificationResult.NEEDS_ATTENTION
        )
        assertEquals(TaskExecutionOutcome.NEEDS_ATTENTION, attention.outcome)
        val validating = orchestrator.beginValidation("task-1")
        assertEquals(TaskState.VALIDATING, validating.state)
        assertEquals(TaskExecutionOutcome.NONE, validating.outcome)
    }

    @Test fun cancellationAndUnknownTaskAreHandledSafely() {
        val orchestrator = TaskOrchestrator()
        orchestrator.create("task-1", "root.status")
        assertEquals(TaskState.CANCELLED, orchestrator.cancel("task-1").state)
        assertThrows(IllegalArgumentException::class.java) {
            orchestrator.beginValidation("missing")
        }
    }
}
