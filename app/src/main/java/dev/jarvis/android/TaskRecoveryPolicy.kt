package dev.jarvis.android

/**
 * Minimal, privacy-safe metadata required to classify a task after process death.
 *
 * Deliberately excludes arguments, conversation text, Root output, authorization
 * challenges and grants. A recovered snapshot is history, never an execution ticket.
 */
data class TaskRecoverySnapshot(
    val taskId: String,
    val capabilityId: String,
    val state: TaskState,
    val outcome: TaskExecutionOutcome,
    val revision: Long,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val dispatchStartedAtMillis: Long? = null,
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION
) {
    init {
        require(taskId.isNotBlank()) { "Task ID must not be blank" }
        require(capabilityId.isNotBlank()) { "Capability ID must not be blank" }
        require(revision >= 0L) { "Revision cannot be negative" }
        require(createdAtMillis >= 0L) { "Creation time cannot be negative" }
        require(updatedAtMillis >= createdAtMillis) {
            "Updated time cannot precede creation time"
        }
        require(dispatchStartedAtMillis == null ||
            dispatchStartedAtMillis in createdAtMillis..updatedAtMillis) {
            "Dispatch time must be within the task lifetime"
        }
        require(schemaVersion == CURRENT_SCHEMA_VERSION) {
            "Unsupported task snapshot schema version"
        }
    }

    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

enum class TaskRecoveryDisposition {
    PRESERVED_TERMINAL,
    CANCELLED_BEFORE_DISPATCH,
    REQUIRES_ATTENTION
}

data class TaskRecoveryResult(
    val snapshot: TaskRecoverySnapshot,
    val disposition: TaskRecoveryDisposition
)

/**
 * Conservative process-death policy. It never resumes work or replays a capability.
 *
 * PROPOSED/VALIDATING tasks have not entered RUNNING and are cancelled. Approval,
 * handoff, running and verification states require attention and fresh validation.
 * Terminal history is preserved unchanged.
 */
object TaskRecoveryPolicy {
    private val terminalStates = setOf(
        TaskState.SUCCEEDED,
        TaskState.FAILED,
        TaskState.CANCELLED,
        TaskState.BLOCKED
    )

    fun recover(
        snapshot: TaskRecoverySnapshot,
        recoveredAtMillis: Long
    ): TaskRecoveryResult {
        require(recoveredAtMillis >= snapshot.updatedAtMillis) {
            "Recovery time cannot precede the last task update"
        }

        if (snapshot.state in terminalStates) {
            return TaskRecoveryResult(
                snapshot = snapshot,
                disposition = TaskRecoveryDisposition.PRESERVED_TERMINAL
            )
        }

        if (snapshot.state == TaskState.NEEDS_ATTENTION) {
            return TaskRecoveryResult(
                snapshot = snapshot,
                disposition = TaskRecoveryDisposition.REQUIRES_ATTENTION
            )
        }

        val (nextState, nextOutcome, disposition) = when (snapshot.state) {
            TaskState.PROPOSED -> Triple(
                TaskState.CANCELLED,
                TaskExecutionOutcome.CANCELLED,
                TaskRecoveryDisposition.CANCELLED_BEFORE_DISPATCH
            )
            TaskState.VALIDATING -> if (
                snapshot.outcome == TaskExecutionOutcome.NONE &&
                snapshot.dispatchStartedAtMillis == null
            ) {
                Triple(
                    TaskState.CANCELLED,
                    TaskExecutionOutcome.CANCELLED,
                    TaskRecoveryDisposition.CANCELLED_BEFORE_DISPATCH
                )
            } else {
                Triple(
                    TaskState.NEEDS_ATTENTION,
                    TaskExecutionOutcome.NEEDS_ATTENTION,
                    TaskRecoveryDisposition.REQUIRES_ATTENTION
                )
            }
            TaskState.AWAITING_APPROVAL,
            TaskState.AWAITING_USER,
            TaskState.RUNNING,
            TaskState.VERIFYING -> Triple(
                TaskState.NEEDS_ATTENTION,
                TaskExecutionOutcome.NEEDS_ATTENTION,
                TaskRecoveryDisposition.REQUIRES_ATTENTION
            )
            TaskState.SUCCEEDED,
            TaskState.FAILED,
            TaskState.CANCELLED,
            TaskState.BLOCKED,
            TaskState.NEEDS_ATTENTION -> error("State was handled above")
        }

        check(TaskStateMachine.canTransition(snapshot.state, nextState)) {
            "Recovery policy selected an illegal transition: ${snapshot.state} -> $nextState"
        }

        return TaskRecoveryResult(
            snapshot = snapshot.copy(
                state = nextState,
                outcome = nextOutcome,
                revision = snapshot.revision + 1,
                updatedAtMillis = recoveredAtMillis
            ),
            disposition = disposition
        )
    }

    fun recoverAll(
        snapshots: List<TaskRecoverySnapshot>,
        recoveredAtMillis: Long
    ): List<TaskRecoveryResult> = snapshots.map { recover(it, recoveredAtMillis) }
}
