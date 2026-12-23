package dev.jarvis.android

import java.util.concurrent.atomic.AtomicLong

/**
 * Activity-facing task lifecycle facade. It owns task identity and state transitions,
 * keeping the UI layer independent from the lifecycle state machine implementation.
 *
 * Current start() is a local preflight for already-registered capabilities, not the
 * final permission/risk broker. A full ExecutionPolicy integration remains future work.
 */
internal class TaskLifecycleCoordinator(
    private val orchestrator: TaskOrchestrator = TaskOrchestrator(),
    private val nowMillis: () -> Long = System::currentTimeMillis
) {
    private val sequence = AtomicLong(0L)

    fun start(capabilityId: String): ManagedTask {
        require(capabilityId.isNotBlank()) { "Capability ID must not be blank" }
        require(CapabilityRegistry.find(capabilityId) != null) { "Unknown capability ID" }
        val taskId = "task-${nowMillis()}-${sequence.incrementAndGet()}"
        orchestrator.create(taskId, capabilityId)
        orchestrator.beginValidation(taskId)
        return orchestrator.applyDecision(taskId, ExecutionDecision.EXECUTE)
    }

    fun recordDispatched(taskId: String): ManagedTask = orchestrator.recordDispatched(taskId)

    fun recordVerification(taskId: String, result: TaskVerificationResult): ManagedTask =
        orchestrator.recordVerification(taskId, result)

    fun recordExecutionFailure(taskId: String): ManagedTask =
        orchestrator.recordExecutionFailure(taskId)

    fun get(taskId: String): ManagedTask? = orchestrator.get(taskId)
}
