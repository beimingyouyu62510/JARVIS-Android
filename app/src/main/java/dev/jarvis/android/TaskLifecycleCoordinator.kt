package dev.jarvis.android

import java.util.UUID
import java.util.concurrent.atomic.AtomicLong

/**
 * Process-local warning that execution has stopped but its terminal lifecycle transition
 * could not be durably committed. The durable snapshot remains authoritative for recovery.
 */
internal data class TaskRuntimeFault(
    val taskId: String,
    val lastDurableState: TaskState,
    val failureType: String,
    val occurredAtMillis: Long
)

/**
 * Task lifecycle facade. When a snapshot repository is supplied, every transition is
 * durably committed before it is published to the in-memory orchestrator.
 */
internal class TaskLifecycleCoordinator(
    private val orchestrator: TaskOrchestrator = TaskOrchestrator(),
    private val nowMillis: () -> Long = System::currentTimeMillis,
    private val repository: TaskSnapshotRepository? = null
) {
    private val sequence = AtomicLong(0L)
    private val runtimeFaults = LinkedHashMap<String, TaskRuntimeFault>()

    /** Creates the exact task identity that an authorization request must bind to. */
    @Synchronized
    fun createForAuthorization(capabilityId: String): ManagedTask {
        require(capabilityId.isNotBlank()) { "Capability ID must not be blank" }
        require(CapabilityRegistry.find(capabilityId) != null) { "Unknown capability ID" }
        val taskId = "task-${nowMillis()}-${sequence.incrementAndGet()}-${UUID.randomUUID()}"
        persistInitial(taskId, capabilityId)
        orchestrator.create(taskId, capabilityId)
        try {
            persistTransition(taskId, TaskState.VALIDATING, TaskExecutionOutcome.NONE)
        } catch (failure: Exception) {
            // The durable PROPOSED record is safe to recover/evict, but this failed
            // creation must not occupy an in-memory active-task slot indefinitely.
            orchestrator.removeUnstarted(taskId)
            throw failure
        }
        return orchestrator.beginValidation(taskId)
    }

    /** Enters RUNNING only after authorization and a durable write-ahead boundary. */
    @Synchronized
    fun beginAuthorizedExecution(taskId: String): ManagedTask =
        applyExecutionDecision(taskId, ExecutionDecision.EXECUTE)

    @Synchronized
    fun applyExecutionDecision(taskId: String, decision: ExecutionDecision): ManagedTask {
        require(orchestrator.get(taskId)?.state == TaskState.VALIDATING) {
            "Execution decision requires a task in VALIDATING"
        }
        val next = when (decision) {
            ExecutionDecision.EXECUTE -> TaskState.RUNNING
            ExecutionDecision.REQUEST_CONFIRMATION -> TaskState.AWAITING_APPROVAL
            ExecutionDecision.HANDOFF_TO_USER -> TaskState.AWAITING_USER
            ExecutionDecision.BLOCK_UNAVAILABLE,
            ExecutionDecision.BLOCK_PERMISSION,
            ExecutionDecision.BLOCK_DESTRUCTIVE -> TaskState.BLOCKED
        }
        val outcome = if (next == TaskState.AWAITING_USER) {
            TaskExecutionOutcome.AWAITING_USER
        } else {
            TaskExecutionOutcome.NONE
        }
        persistTransition(taskId, next, outcome, decision)
        return orchestrator.applyDecision(taskId, decision)
    }

    @Synchronized
    fun cancel(taskId: String): ManagedTask {
        persistTransition(taskId, TaskState.CANCELLED, TaskExecutionOutcome.CANCELLED)
        return orchestrator.cancel(taskId)
    }

    /** Platform acceptance is recorded only after the RUNNING write-ahead record exists. */
    @Synchronized
    fun recordDispatched(taskId: String): ManagedTask {
        val current = orchestrator.get(taskId)
            ?: throw IllegalArgumentException("Unknown task ID")
        require(current.state == TaskState.RUNNING && current.executionIdentity != null) {
            "Dispatch requires an authorized RUNNING task"
        }
        persistTransition(taskId, TaskState.VERIFYING, TaskExecutionOutcome.DISPATCHED)
        return orchestrator.recordDispatched(taskId)
    }

    @Synchronized
    fun executionIdentity(taskId: String): TaskExecutionIdentity? =
        orchestrator.get(taskId)?.executionIdentity

    @Synchronized
    fun recordVerification(
        taskId: String,
        identity: TaskExecutionIdentity,
        result: TaskVerificationResult
    ): ManagedTask {
        val current = orchestrator.get(taskId)
            ?: throw IllegalArgumentException("Unknown task ID")
        require(current.state == TaskState.VERIFYING &&
            current.executionIdentity == identity &&
            identity.taskId == taskId &&
            identity.capabilityId == current.capabilityId) {
            "Verification identity does not match the active task attempt"
        }
        val (state, outcome) = when (result) {
            TaskVerificationResult.VERIFIED -> TaskState.SUCCEEDED to TaskExecutionOutcome.VERIFIED
            TaskVerificationResult.FAILED -> TaskState.FAILED to TaskExecutionOutcome.FAILED
            TaskVerificationResult.CANCELLED -> TaskState.CANCELLED to TaskExecutionOutcome.CANCELLED
            TaskVerificationResult.NEEDS_ATTENTION -> TaskState.NEEDS_ATTENTION to TaskExecutionOutcome.NEEDS_ATTENTION
            TaskVerificationResult.USER_ACTION_REQUIRED -> TaskState.AWAITING_USER to TaskExecutionOutcome.AWAITING_USER
        }
        persistTransition(taskId, state, outcome)
        return orchestrator.recordVerification(taskId, identity, result)
    }

    @Synchronized
    fun recordExecutionFailure(taskId: String): ManagedTask {
        val currentState = orchestrator.get(taskId)?.state
        require(currentState == TaskState.RUNNING || currentState == TaskState.VERIFYING) {
            "Execution failure can only be recorded while RUNNING or VERIFYING"
        }
        persistTransition(taskId, TaskState.FAILED, TaskExecutionOutcome.FAILED)
        return orchestrator.recordExecutionFailure(taskId)
    }

    /**
     * Records an in-process execution/closure mismatch without pretending a failed
     * durable write succeeded. The last committed snapshot is deliberately untouched.
     */
    @Synchronized
    fun recordRuntimeClosureFailure(taskId: String, failure: Throwable): TaskRuntimeFault? {
        val current = orchestrator.get(taskId) ?: return null
        if (current.state != TaskState.RUNNING && current.state != TaskState.VERIFYING) return null
        return TaskRuntimeFault(
            taskId = taskId,
            lastDurableState = current.state,
            failureType = failure.javaClass.simpleName,
            occurredAtMillis = maxOf(0L, nowMillis())
        ).also {
            runtimeFaults[taskId] = it
            while (runtimeFaults.size > 100) {
                runtimeFaults.remove(runtimeFaults.keys.first())
            }
        }
    }

    @Synchronized
    fun runtimeFault(taskId: String): TaskRuntimeFault? = runtimeFaults[taskId]

    @Synchronized
    fun get(taskId: String): ManagedTask? = orchestrator.get(taskId)

    private fun persistInitial(taskId: String, capabilityId: String) {
        val store = repository ?: return
        val createdAt = maxOf(0L, nowMillis())
        store.put(
            TaskRecoverySnapshot(
                taskId = taskId,
                capabilityId = capabilityId,
                state = TaskState.PROPOSED,
                outcome = TaskExecutionOutcome.NONE,
                revision = 0L,
                createdAtMillis = createdAt,
                updatedAtMillis = createdAt
            )
        )
    }

    private fun persistTransition(
        taskId: String,
        nextState: TaskState,
        nextOutcome: TaskExecutionOutcome,
        decision: ExecutionDecision? = null
    ) {
        val store = repository ?: return
        val current = store.get(taskId)
            ?: throw IllegalStateException("Durable task snapshot is missing")
        TaskStateMachine.transition(current.state, nextState, decision)
        val updatedAt = maxOf(nowMillis(), current.updatedAtMillis)
        val dispatchAt = if (nextState == TaskState.RUNNING &&
            current.dispatchStartedAtMillis == null) updatedAt else current.dispatchStartedAtMillis
        store.put(
            current.copy(
                state = nextState,
                outcome = nextOutcome,
                revision = current.revision + 1L,
                updatedAtMillis = updatedAt,
                dispatchStartedAtMillis = dispatchAt
            )
        )
    }
}
