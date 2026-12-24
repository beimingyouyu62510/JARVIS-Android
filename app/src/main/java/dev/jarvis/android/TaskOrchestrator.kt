package dev.jarvis.android

/** Platform-independent lifecycle coordinator; it never executes platform actions. */
enum class TaskExecutionOutcome { NONE, DISPATCHED, VERIFIED, FAILED, CANCELLED, NEEDS_ATTENTION, AWAITING_USER }
enum class TaskVerificationResult { VERIFIED, FAILED, CANCELLED, NEEDS_ATTENTION, USER_ACTION_REQUIRED }

data class ManagedTask(
    val taskId: String,
    val capabilityId: String,
    val state: TaskState = TaskState.PROPOSED,
    val outcome: TaskExecutionOutcome = TaskExecutionOutcome.NONE,
    val revision: Long = 0L,
    val executionIdentity: TaskExecutionIdentity? = null
)

/**
 * In-memory coordinator for a serialized task stream. Persist snapshots separately
 * if process-death recovery is required.
 */
class TaskOrchestrator(private val maxRetainedTasks: Int = 100) {
    init {
        require(maxRetainedTasks > 0) { "Task history limit must be positive" }
    }

    private val tasks = LinkedHashMap<String, ManagedTask>()
    private val terminalStates = setOf(
        TaskState.SUCCEEDED, TaskState.FAILED, TaskState.CANCELLED, TaskState.BLOCKED
    )

    @Synchronized
    fun create(taskId: String, capabilityId: String): ManagedTask {
        require(taskId.isNotBlank()) { "Task ID must not be blank" }
        require(capabilityId.isNotBlank()) { "Capability ID must not be blank" }
        require(taskId !in tasks) { "Task ID already exists" }
        makeRoomForTask()
        return ManagedTask(taskId, capabilityId).also { tasks[taskId] = it }
    }

    @Synchronized fun get(taskId: String): ManagedTask? = tasks[taskId]

    /**
     * Removes only a task that never left PROPOSED. This is used when the next
     * durable creation transition fails; no platform side effect can have started.
     */
    @Synchronized
    fun removeUnstarted(taskId: String): Boolean {
        val current = tasks[taskId] ?: return false
        if (current.state != TaskState.PROPOSED || current.executionIdentity != null) return false
        tasks.remove(taskId)
        return true
    }

    @Synchronized
    fun beginValidation(taskId: String): ManagedTask {
        val current = requireTask(taskId)
        val updated = updateState(taskId, TaskState.VALIDATING)
        return if (current.state == TaskState.NEEDS_ATTENTION) {
            updated.copy(outcome = TaskExecutionOutcome.NONE, executionIdentity = null).also { tasks[taskId] = it }
        } else {
            updated
        }
    }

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
        val updated = updateState(taskId, next, decision)
        val outcome = if (next == TaskState.AWAITING_USER) {
            TaskExecutionOutcome.AWAITING_USER
        } else {
            TaskExecutionOutcome.NONE
        }
        val identity = if (decision == ExecutionDecision.EXECUTE) TaskExecutionIdentity(taskId, "step-1", requireTask(taskId).capabilityId, "attempt-${updated.revision}") else null
        return updated.copy(outcome = outcome, executionIdentity = identity).also { tasks[taskId] = it }
    }

    /** Approval is not an execution ticket; it only triggers fresh validation. */
    @Synchronized
    fun approveAndRevalidate(taskId: String): ManagedTask =
        updateState(taskId, TaskState.VALIDATING).copy(executionIdentity = null).also { tasks[taskId] = it }

    /** User takeover must also return through fresh validation. */
    @Synchronized
    fun resumeAfterUserHandoff(taskId: String): ManagedTask =
        updateState(taskId, TaskState.VALIDATING).copy(executionIdentity = null).also { tasks[taskId] = it }

    /** Platform acceptance is dispatch evidence, not proof of task completion. */
    @Synchronized
    fun recordDispatched(taskId: String): ManagedTask {
        require(requireTask(taskId).executionIdentity != null) { "Dispatch requires an execution identity" }
        val updated = updateState(taskId, TaskState.VERIFYING)
        return updated.copy(outcome = TaskExecutionOutcome.DISPATCHED).also {
            tasks[taskId] = it
        }
    }

    @Synchronized
    fun recordVerification(taskId: String, identity: TaskExecutionIdentity, result: TaskVerificationResult): ManagedTask {
        val current = requireTask(taskId)
        require(current.state == TaskState.VERIFYING) { "Verification can only be recorded while VERIFYING" }
        require(current.executionIdentity == identity && identity.taskId == taskId && identity.capabilityId == current.capabilityId) { "Verification identity does not match the active task attempt" }
        val (nextState, outcome) = when (result) {
            TaskVerificationResult.VERIFIED ->
                TaskState.SUCCEEDED to TaskExecutionOutcome.VERIFIED
            TaskVerificationResult.FAILED ->
                TaskState.FAILED to TaskExecutionOutcome.FAILED
            TaskVerificationResult.CANCELLED ->
                TaskState.CANCELLED to TaskExecutionOutcome.CANCELLED
            TaskVerificationResult.NEEDS_ATTENTION ->
                TaskState.NEEDS_ATTENTION to TaskExecutionOutcome.NEEDS_ATTENTION
            TaskVerificationResult.USER_ACTION_REQUIRED ->
                TaskState.AWAITING_USER to TaskExecutionOutcome.AWAITING_USER
        }
        val updated = updateState(taskId, nextState)
        val completed = updated.copy(outcome = outcome)
        tasks[taskId] = completed
        return completed
    }

    /** A dispatched process failed before producing a result that can be verified. */
    @Synchronized
    fun recordExecutionFailure(taskId: String): ManagedTask {
        require(requireTask(taskId).state in setOf(TaskState.RUNNING, TaskState.VERIFYING)) {
            "Execution failure can only be recorded while RUNNING or VERIFYING"
        }
        val updated = updateState(taskId, TaskState.FAILED)
        val failed = updated.copy(outcome = TaskExecutionOutcome.FAILED)
        tasks[taskId] = failed
        return failed
    }

    @Synchronized
    fun cancel(taskId: String): ManagedTask {
        val updated = updateState(taskId, TaskState.CANCELLED)
        return updated.copy(outcome = TaskExecutionOutcome.CANCELLED).also {
            tasks[taskId] = it
        }
    }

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

    /**
     * Retains a bounded history of terminal tasks while never evicting work that
     * may still need verification, user input, recovery, or cancellation.
     */
    private fun makeRoomForTask() {
        while (tasks.size >= maxRetainedTasks) {
            val oldestTerminalId = tasks.entries
                .firstOrNull { it.value.state in terminalStates }
                ?.key ?: throw IllegalStateException(
                    "Task capacity reached; active tasks cannot be evicted"
                )
            tasks.remove(oldestTerminalId)
        }
    }

    private fun requireTask(taskId: String): ManagedTask =
        tasks[taskId] ?: throw IllegalArgumentException("Unknown task ID")
}
