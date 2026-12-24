package dev.jarvis.android

import java.util.concurrent.atomic.AtomicBoolean

internal enum class AccessibilityDispatchOutcome {
    DISPATCHED,
    NOT_DISPATCHED,
    UNKNOWN
}

/**
 * Receipt created only by a successful one-shot claim. Its expected postcondition comes
 * from the immutable workflow definition copied into the claimed ticket.
 */
internal class AccessibilityActionReceipt internal constructor(
    val identity: TaskExecutionIdentity,
    val workflowId: String,
    val targetPackage: String,
    val appVersionCode: Long,
    val operationId: String,
    val expectedPostconditionId: String,
    val dispatchStartedAtElapsedMillis: Long,
    val outcome: AccessibilityDispatchOutcome
) {
    private val observationRecorded = AtomicBoolean(false)

    internal fun recordPostconditionObservation(
        postconditionId: String,
        observedAtElapsedMillis: Long
    ): AccessibilityPostconditionObservation? {
        if (postconditionId.isBlank() || observedAtElapsedMillis < 0L) return null
        if (!observationRecorded.compareAndSet(false, true)) return null
        return AccessibilityPostconditionObservation(this, postconditionId, observedAtElapsedMillis)
    }
}

internal class AccessibilityPostconditionObservation internal constructor(
    internal val receipt: AccessibilityActionReceipt,
    val postconditionId: String,
    val observedAtElapsedMillis: Long
)

internal interface AccessibilityPostconditionVerifier {
    fun verify(
        receipt: AccessibilityActionReceipt,
        observation: AccessibilityPostconditionObservation?
    ): TaskVerificationResult
}

/** Dispatch success alone can never satisfy a registered postcondition. */
internal class StrictAccessibilityPostconditionVerifier : AccessibilityPostconditionVerifier {
    override fun verify(
        receipt: AccessibilityActionReceipt,
        observation: AccessibilityPostconditionObservation?
    ): TaskVerificationResult {
        if (receipt.identity.taskId.isBlank() || receipt.identity.stepId.isBlank() ||
            receipt.identity.attemptId.isBlank() || receipt.identity.capabilityId.isBlank() ||
            receipt.workflowId.isBlank() || receipt.targetPackage.isBlank() ||
            receipt.appVersionCode <= 0L || receipt.operationId.isBlank() ||
            receipt.expectedPostconditionId.isBlank() ||
            receipt.dispatchStartedAtElapsedMillis < 0L
        ) return TaskVerificationResult.FAILED

        when (receipt.outcome) {
            AccessibilityDispatchOutcome.NOT_DISPATCHED -> return TaskVerificationResult.FAILED
            AccessibilityDispatchOutcome.UNKNOWN -> return TaskVerificationResult.NEEDS_ATTENTION
            AccessibilityDispatchOutcome.DISPATCHED -> Unit
        }

        observation ?: return TaskVerificationResult.NEEDS_ATTENTION
        if (observation.receipt !== receipt ||
            observation.observedAtElapsedMillis < receipt.dispatchStartedAtElapsedMillis
        ) return TaskVerificationResult.FAILED

        return if (observation.postconditionId == receipt.expectedPostconditionId) {
            TaskVerificationResult.VERIFIED
        } else {
            TaskVerificationResult.NEEDS_ATTENTION
        }
    }
}
