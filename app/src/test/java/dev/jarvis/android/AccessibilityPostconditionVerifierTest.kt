package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AccessibilityPostconditionVerifierTest {
    private val verifier = StrictAccessibilityPostconditionVerifier()
    private val identity = TaskExecutionIdentity("task-1", "step-1", "app.ui.workflow", "attempt-1")
    private val spec = AccessibilityPostconditionSpec(
        workflowId = "demo.open_search",
        targetPackage = "com.example.shop",
        appVersionCode = 42L,
        operationId = "focus_search",
        expectedPostconditionId = "search_field_focused"
    )

    private fun receipt(
        outcome: AccessibilityDispatchOutcome = AccessibilityDispatchOutcome.DISPATCHED,
        at: Long = 1_000L
    ) = AccessibilityActionReceipt(
        identity, spec.workflowId, spec.targetPackage, spec.appVersionCode,
        spec.operationId, at, outcome
    )

    @Test fun dispatchWithoutIndependentObservationNeedsAttention() {
        assertEquals(TaskVerificationResult.NEEDS_ATTENTION, verifier.verify(spec, receipt(), null))
    }

    @Test fun exactPostconditionObservedAfterDispatchVerifies() {
        val receipt = receipt()
        val observation = receipt.recordPostconditionObservation("search_field_focused", 1_050L)!!
        assertEquals(TaskVerificationResult.VERIFIED, verifier.verify(spec, receipt, observation))
    }

    @Test fun dispatchFailureIsFailureAndUnknownDispatchNeedsAttention() {
        assertEquals(TaskVerificationResult.FAILED,
            verifier.verify(spec, receipt(AccessibilityDispatchOutcome.NOT_DISPATCHED), null))
        assertEquals(TaskVerificationResult.NEEDS_ATTENTION,
            verifier.verify(spec, receipt(AccessibilityDispatchOutcome.UNKNOWN), null))
    }

    @Test fun wrongObservedStateDoesNotBecomeSuccess() {
        val receipt = receipt()
        val observation = receipt.recordPostconditionObservation("search_results_open", 1_050L)!!
        assertEquals(TaskVerificationResult.NEEDS_ATTENTION, verifier.verify(spec, receipt, observation))
    }

    @Test fun staleObservationCannotVerify() {
        val receipt = receipt(at = 1_000L)
        val observation = receipt.recordPostconditionObservation("search_field_focused", 999L)!!
        assertEquals(TaskVerificationResult.FAILED, verifier.verify(spec, receipt, observation))
    }

    @Test fun observationFromAnotherAttemptCannotBeReused() {
        val first = receipt()
        val second = AccessibilityActionReceipt(
            identity.copy(attemptId = "attempt-2"), spec.workflowId, spec.targetPackage,
            spec.appVersionCode, spec.operationId, 1_000L, AccessibilityDispatchOutcome.DISPATCHED
        )
        val observation = first.recordPostconditionObservation("search_field_focused", 1_050L)!!
        assertEquals(TaskVerificationResult.FAILED, verifier.verify(spec, second, observation))
    }

    @Test fun mismatchedWorkflowPackageVersionOrOperationFailsClosed() {
        val receipt = receipt()
        val observation = receipt.recordPostconditionObservation("search_field_focused", 1_050L)!!
        assertEquals(TaskVerificationResult.FAILED,
            verifier.verify(spec.copy(targetPackage = "com.other.app"), receipt, observation))
        assertEquals(TaskVerificationResult.FAILED,
            verifier.verify(spec.copy(appVersionCode = 43L), receipt, observation))
        assertEquals(TaskVerificationResult.FAILED,
            verifier.verify(spec.copy(operationId = "submit_search"), receipt, observation))
    }

    @Test fun observationCanBeRecordedOnlyOnce() {
        val receipt = receipt()
        assertEquals(null, receipt.recordPostconditionObservation("search_field_focused", 1_050L)
            ?.let { receipt.recordPostconditionObservation("search_field_focused", 1_060L) })
    }
}
