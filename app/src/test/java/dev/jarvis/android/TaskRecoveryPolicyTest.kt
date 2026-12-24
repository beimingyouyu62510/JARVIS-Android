package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskRecoveryPolicyTest {
    private fun snapshot(
        state: TaskState,
        outcome: TaskExecutionOutcome = when (state) {
            TaskState.AWAITING_USER -> TaskExecutionOutcome.AWAITING_USER
            TaskState.VERIFYING -> TaskExecutionOutcome.DISPATCHED
            TaskState.SUCCEEDED -> TaskExecutionOutcome.VERIFIED
            TaskState.FAILED -> TaskExecutionOutcome.FAILED
            TaskState.CANCELLED -> TaskExecutionOutcome.CANCELLED
            TaskState.NEEDS_ATTENTION -> TaskExecutionOutcome.NEEDS_ATTENTION
            else -> TaskExecutionOutcome.NONE
        },
        dispatchAt: Long? = if (state in setOf(TaskState.RUNNING, TaskState.VERIFYING, TaskState.SUCCEEDED)) 150L else null
    ) = TaskRecoverySnapshot(
        taskId = "task-${state.name.lowercase()}",
        capabilityId = "device.report",
        state = state,
        outcome = outcome,
        revision = 4L,
        createdAtMillis = 100L,
        updatedAtMillis = 200L,
        dispatchStartedAtMillis = dispatchAt
    )

    @Test fun proposedAndValidatingTasksAreCancelledWithoutExecution() {
        listOf(TaskState.PROPOSED, TaskState.VALIDATING).forEach { state ->
            val result = TaskRecoveryPolicy.recover(snapshot(state), 300L)
            assertEquals(TaskState.CANCELLED, result.snapshot.state)
            assertEquals(TaskExecutionOutcome.CANCELLED, result.snapshot.outcome)
            assertEquals(TaskRecoveryDisposition.CANCELLED_BEFORE_DISPATCH, result.disposition)
            assertEquals(5L, result.snapshot.revision)
        }
    }

    @Test fun validatingTaskResumedAfterHandoffRequiresAttention() {
        val result = TaskRecoveryPolicy.recover(
            snapshot(TaskState.VALIDATING, TaskExecutionOutcome.AWAITING_USER, 150L),
            300L
        )
        assertEquals(TaskState.NEEDS_ATTENTION, result.snapshot.state)
        assertEquals(TaskRecoveryDisposition.REQUIRES_ATTENTION, result.disposition)
        assertTrue(TaskStateMachine.canTransition(TaskState.VALIDATING, TaskState.NEEDS_ATTENTION))
    }

    @Test fun approvalAndUserHandoffRequireAttentionAndFreshValidation() {
        listOf(TaskState.AWAITING_APPROVAL, TaskState.AWAITING_USER).forEach { state ->
            val result = TaskRecoveryPolicy.recover(snapshot(state), 300L)
            assertEquals(TaskState.NEEDS_ATTENTION, result.snapshot.state)
            assertEquals(TaskExecutionOutcome.NEEDS_ATTENTION, result.snapshot.outcome)
            assertEquals(TaskRecoveryDisposition.REQUIRES_ATTENTION, result.disposition)
            assertEquals(false, TaskStateMachine.canTransition(result.snapshot.state, TaskState.VALIDATING))
        }
    }

    @Test fun runningAndVerifyingAreNeverReplayedAfterProcessDeath() {
        listOf(TaskState.RUNNING, TaskState.VERIFYING).forEach { state ->
            val result = TaskRecoveryPolicy.recover(
                snapshot(
                    state,
                    if (state == TaskState.RUNNING) TaskExecutionOutcome.NONE else TaskExecutionOutcome.DISPATCHED,
                    150L
                ),
                300L
            )
            assertEquals(TaskState.NEEDS_ATTENTION, result.snapshot.state)
            assertEquals(TaskExecutionOutcome.NEEDS_ATTENTION, result.snapshot.outcome)
            assertEquals(150L, result.snapshot.dispatchStartedAtMillis)
            assertNotEquals(TaskState.RUNNING, result.snapshot.state)
        }
    }

    @Test fun terminalTasksArePreservedWithoutRevisionChanges() {
        listOf(
            TaskState.SUCCEEDED, TaskState.FAILED, TaskState.CANCELLED, TaskState.BLOCKED
        ).forEach { state ->
            val original = snapshot(state)
            val result = TaskRecoveryPolicy.recover(original, 300L)
            assertEquals(original, result.snapshot)
            assertEquals(TaskRecoveryDisposition.PRESERVED_TERMINAL, result.disposition)
        }
    }

    @Test fun alreadyNeedsAttentionRemainsUnchanged() {
        val original = snapshot(
            TaskState.NEEDS_ATTENTION,
            TaskExecutionOutcome.NEEDS_ATTENTION
        )
        val result = TaskRecoveryPolicy.recover(original, 300L)
        assertEquals(original, result.snapshot)
        assertEquals(TaskRecoveryDisposition.REQUIRES_ATTENTION, result.disposition)
    }

    @Test fun recoveryRejectsTimeMovingBackwards() {
        assertThrows(IllegalArgumentException::class.java) {
            TaskRecoveryPolicy.recover(snapshot(TaskState.RUNNING), 199L)
        }
    }

    @Test fun snapshotRejectsInvalidRevisionAndDispatchTimestamp() {
        assertThrows(IllegalArgumentException::class.java) {
            TaskRecoverySnapshot(
                "task", "device.report", TaskState.RUNNING,
                TaskExecutionOutcome.NONE, -1L, 100L, 200L
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            TaskRecoverySnapshot(
                "task", "device.report", TaskState.RUNNING,
                TaskExecutionOutcome.NONE, 0L, 100L, 200L, 250L
            )
        }
    }

    @Test fun bulkRecoveryKeepsInputOrderAndNeverPromotesWorkToRunning() {
        val results = TaskRecoveryPolicy.recoverAll(
            listOf(snapshot(TaskState.RUNNING), snapshot(TaskState.SUCCEEDED)),
            300L
        )
        assertEquals(2, results.size)
        assertEquals(TaskState.NEEDS_ATTENTION, results[0].snapshot.state)
        assertEquals(TaskState.SUCCEEDED, results[1].snapshot.state)
        assertTrue(results.none { it.snapshot.state == TaskState.RUNNING })
    }
}
