package dev.jarvis.android

import java.util.concurrent.atomic.AtomicBoolean

internal enum class AccessibilityDispatchOutcome {
    DISPATCHED,
    NOT_DISPATCHED,
    UNKNOWN
}

/** One claimed UI action receipt; contains no UI text, screenshots or node data. */
internal class AccessibilityActionReceipt internal constructor(
    val identity: TaskExecutionIdentity,
    val workflowId: String,
    val targetPackage: String,
    val appVersionCode: Long,
    val operationId: String,
    val dispatchStartedAtElapsedMillis: Long,
    val outcome: AccessibilityDispatchOutcome
) {
    private val observationRecorded = AtomicBoolean(false)

    internal fun recordPostconditionObservation(
        postconditionId: String,
        observedAtElapsedMillis: Long
    ): AccessibilityPostconditionObservation? {
        if (!observationRecorded.compareAndSet(false, true)) return null
        return AccessibilityPostconditionObservation(this, postconditionId, observedAtElapsedMillis)
    }
}

internal class AccessibilityPostconditionObservation internal constructor(
    internal val receipt: AccessibilityActionReceipt,
    val postconditionId: String,
    val observedAtElapsedMillis: Long
)

internal data class AccessibilityPostconditionSpec(
    val workflowId: String,
    val targetPackage: String,
    val appVersionCode: Long,
    val operationId: String,
    val expectedPostconditionId: String
)

internal interface AccessibilityPostconditionVerifier {
    fun verify(
        spec: AccessibilityPostconditionSpec,
        receipt: AccessibilityActionReceipt,
        observation: AccessibilityPostconditionObservation?
    ): TaskVerificationResult
}

/** Dispatch success alone can never satisfy a registered postcondition. */
internal class StrictAccessibilityPostconditionVerifier : AccessibilityPostconditionVerifier {
    override fun verify(
        spec: AccessibilityPostconditionSpec,
        receipt: AccessibilityActionReceipt,
        observation: AccessibilityPostconditionObservation?
    ): TaskVerificationResult {
        if (spec.workflowId != receipt.workflowId ||
            spec.targetPackage != receipt.targetPackage ||
            spec.appVersionCode != receipt.appVersionCode ||
            spec.operationId != receipt.operationId ||
            spec.expectedPostconditionId.isBlank() ||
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

        return if (observation.postconditionId == spec.expectedPostconditionId) {
            TaskVerificationResult.VERIFIED
        } else {
            TaskVerificationResult.NEEDS_ATTENTION
        }
    }
}
