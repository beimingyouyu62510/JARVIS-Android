package dev.jarvis.android

/** Platform-independent lifecycle coordinator; it never executes platform actions. */
enum class TaskExecutionOutcome { NONE, DISPATCHED, VERIFIED, FAILED, NEEDS_ATTENTION, AWAITING_USER }
enum class TaskVerificationResult { VERIFIED, FAILED, NEEDS_ATTENTION, USER_ACTION_REQUIRED }

data class ManagedTask(
    val taskId: String,
    val capabilityId: String,
    val state: TaskState = TaskState.PROPOSED,
    val outcome: TaskExecutionOutcome = TaskExecutionOutcome.NONE,
    val revision: Long = 0L
)

/**
 * In-memory coordinator for a serialized task stream. Persist snapshots separately
 * if process-death recovery is required.
 */
class TaskOrchestrator {
    private val tasks = LinkedHashMap<String, ManagedTask>()

    @Synchronized
    fun create(taskId: String, capabilityId: String): ManagedTask {
        require(taskId.isNotBlank()) { "Task ID must not be blank" }
        require(capabilityId.isNotBlank()) { "Capability ID must not be blank" }
        require(taskId !in tasks) { "Task ID already exists" }
        return ManagedTask(taskId, capabilityId).also { tasks[taskId] = it }
    }

    @Synchronized fun get(taskId: String): ManagedTask? = tasks[taskId]

    @Synchronized
    fun beginValidation(taskId: String): ManagedTask =
        updateState(taskId, TaskState.VALIDATING)

    /** Applies a fresh policy decision; only EXECUTE can enter RUNNING. */
    @Synchronized
    fun applyDecision(taskId: String, decision: ExecutionDecision): ManagedTask {
        require(requireTask(taskId).state == TaskState.VALIDATING) {
            "A policy decision can only be applied while VALIDATING"
        }
        val next = when (decision) {
            ExecutionDecision.EXECUTE -> TaskState.RUNNING
            ExecutionDecision.REQUEST_CONFIRMATION -> TaskState.AWAITING_APPROVAL
            ExecutionDecision.HANDOFF_TO_USER -> TaskState.AWAITING_USER
            ExecutionDecision.BLOCK_UNAVAILABLE,
            ExecutionDecision.BLOCK_PERMISSION,
            ExecutionDecision.BLOCK_DESTRUCTIVE -> TaskState.BLOCKED
        }
        return updateState(taskId, next, decision)
    }

    /** Approval is not an execution ticket; it only triggers fresh validation. */
    @Synchronized
    fun approveAndRevalidate(taskId: String): ManagedTask =
        updateState(taskId, TaskState.VALIDATING)

    /** User takeover must also return through fresh validation. */
    @Synchronized
    fun resumeAfterUserHandoff(taskId: String): ManagedTask =
        updateState(taskId, TaskState.VALIDATING)

    /** Platform acceptance is dispatch evidence, not proof of task completion. */
    @Synchronized
    fun recordDispatched(taskId: String): ManagedTask {
        val updated = updateState(taskId, TaskState.VERIFYING)
        return updated.copy(outcome = TaskExecutionOutcome.DISPATCHED).also {
            tasks[taskId] = it
        }
    }

    @Synchronized
    fun recordVerification(taskId: String, result: TaskVerificationResult): ManagedTask {
        require(requireTask(taskId).state == TaskState.VERIFYING) {
            "Verification can only be recorded while VERIFYING"
        }
        val (nextState, outcome) = when (result) {
            TaskVerificationResult.VERIFIED ->
                TaskState.SUCCEEDED to TaskExecutionOutcome.VERIFIED
            TaskVerificationResult.FAILED ->
                TaskState.FAILED to TaskExecutionOutcome.FAILED
            TaskVerificationResult.NEEDS_ATTENTION ->
                TaskState.NEEDS_ATTENTION to TaskExecutionOutcome.NEEDS_ATTENTION
            TaskVerificationResult.USER_ACTION_REQUIRED ->
                TaskState.AWAITING_USER to TaskExecutionOutcome.AWAITING_USER
        }
        val updated = updateState(taskId, nextState)
        return updated.copy(outcome = outcome).also { tasks[taskId] = it }
    }

    /** A process could not be started after the task entered RUNNING. */
    @Synchronized
    fun recordExecutionFailure(taskId: String): ManagedTask {
        require(requireTask(taskId).state == TaskState.RUNNING) {
            "Execution failure can only be recorded while RUNNING"
        }
        val updated = updateState(taskId, TaskState.FAILED)
        return updated.copy(outcome = TaskExecutionOutcome.FAILED).also {
            tasks[taskId] = it
        }
    }

    @Synchronized fun cancel(taskId: String): ManagedTask =
        updateState(taskId, TaskState.CANCELLED)

    private fun updateState(
        taskId: String,
        next: TaskState,
        decision: ExecutionDecision? = null
    ): ManagedTask {
        val current = requireTask(taskId)
        val state = TaskStateMachine.transition(current.state, next, decision)
        return current.copy(state = state, revision = current.revision + 1)
            .also { tasks[taskId] = it }
    }

    private fun requireTask(taskId: String): ManagedTask =
        tasks[taskId] ?: throw IllegalArgumentException("Unknown task ID")
}
