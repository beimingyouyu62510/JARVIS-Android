package dev.jarvis.android

import java.util.concurrent.atomic.AtomicLong

/**
 * Activity-facing task lifecycle facade. It owns task identity and state transitions,
 * keeping the UI layer independent from the lifecycle state machine implementation.
 */
internal class TaskLifecycleCoordinator(
    private val orchestrator: TaskOrchestrator = TaskOrchestrator(),
    private val nowMillis: () -> Long = System::currentTimeMillis
) {
    private val sequence = AtomicLong(0L)

    /** Creates the exact task identity that an authorization request must bind to. */
    fun createForAuthorization(capabilityId: String): ManagedTask {
        require(capabilityId.isNotBlank()) { "Capability ID must not be blank" }
        require(CapabilityRegistry.find(capabilityId) != null) { "Unknown capability ID" }
        val taskId = "task-${nowMillis()}-${sequence.incrementAndGet()}"
        orchestrator.create(taskId, capabilityId)
        return orchestrator.beginValidation(taskId)
    }

    /** Enters RUNNING only after the caller has completed its authorization gate. */
    fun beginAuthorizedExecution(taskId: String): ManagedTask =
        orchestrator.applyDecision(taskId, ExecutionDecision.EXECUTE)


    fun applyExecutionDecision(taskId: String, decision: ExecutionDecision): ManagedTask =
        orchestrator.applyDecision(taskId, decision)

    fun cancel(taskId: String): ManagedTask = orchestrator.cancel(taskId)

    fun recordDispatched(taskId: String): ManagedTask = orchestrator.recordDispatched(taskId)

    fun executionIdentity(taskId: String): TaskExecutionIdentity? = orchestrator.get(taskId)?.executionIdentity

    fun recordVerification(taskId: String, identity: TaskExecutionIdentity, result: TaskVerificationResult): ManagedTask =
        orchestrator.recordVerification(taskId, identity, result)

    fun recordExecutionFailure(taskId: String): ManagedTask =
        orchestrator.recordExecutionFailure(taskId)

    fun get(taskId: String): ManagedTask? = orchestrator.get(taskId)
}
