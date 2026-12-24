package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AccessibilityPostconditionVerifierTest {
    private val verifier = StrictAccessibilityPostconditionVerifier()
    private val identity = TaskExecutionIdentity("task-1", "step-1", "app.ui.workflow", "attempt-1")
    private val definition = AccessibilityWorkflowRegistry.Definition(
        workflowId = "demo.open_search",
        targetPackage = "com.example.shop",
        appVersionCode = 42L,
        allowedOperationIds = setOf("focus_search", "submit_search"),
        postconditionIdsByOperation = mapOf(
            "focus_search" to "search_field_focused",
            "submit_search" to "results_visible"
        ),
        maxActions = 2
    )

    private fun claim(operationId: String = "focus_search"): AccessibilityActionClaim.Authorized {
        val registry = AccessibilitySessionRegistry(
            AccessibilityWorkflowRegistry.forTesting(listOf(definition))
        ) { 10_000L }
        val handle = (registry.openSession(
            identity, definition.workflowId, definition.targetPackage, definition.appVersionCode
        ) as AccessibilitySessionOpenResult.Opened).session
        val issued = registry.issueActionTicket(
            handle, identity, definition.targetPackage, definition.appVersionCode,
            definition.workflowId, operationId
        ) as AccessibilityTicketResult.Issued
        return registry.claimActionTicket(issued.ticket) as AccessibilityActionClaim.Authorized
    }

    private fun receipt(
        operationId: String = "focus_search",
        outcome: AccessibilityDispatchOutcome = AccessibilityDispatchOutcome.DISPATCHED,
        at: Long = 10_000L
    ): AccessibilityActionReceipt = claim(operationId).createReceipt(at, outcome)!!

    @Test fun dispatchWithoutIndependentObservationNeedsAttention() {
        assertEquals(TaskVerificationResult.NEEDS_ATTENTION, verifier.verify(receipt(), null))
    }

    @Test fun exactRegistryBoundPostconditionObservedAfterDispatchVerifies() {
        val receipt = receipt()
        assertEquals("search_field_focused", receipt.expectedPostconditionId)
        val observation = receipt.recordPostconditionObservation("search_field_focused", 10_050L)
        assertNotNull(observation)
        assertEquals(TaskVerificationResult.VERIFIED, verifier.verify(receipt, observation))
    }

    @Test fun expectedPostconditionComesFromTheClaimedOperation() {
        val focus = receipt("focus_search")
        val submit = receipt("submit_search")
        assertEquals("search_field_focused", focus.expectedPostconditionId)
        assertEquals("results_visible", submit.expectedPostconditionId)
        val substituted = focus.recordPostconditionObservation("results_visible", 10_050L)!!
        assertEquals(TaskVerificationResult.NEEDS_ATTENTION, verifier.verify(focus, substituted))
    }

    @Test fun dispatchFailureIsFailureAndUnknownDispatchNeedsAttention() {
        assertEquals(TaskVerificationResult.FAILED,
            verifier.verify(receipt(outcome = AccessibilityDispatchOutcome.NOT_DISPATCHED), null))
        assertEquals(TaskVerificationResult.NEEDS_ATTENTION,
            verifier.verify(receipt(outcome = AccessibilityDispatchOutcome.UNKNOWN), null))
    }

    @Test fun wrongObservedStateDoesNotBecomeSuccess() {
        val receipt = receipt()
        val observation = receipt.recordPostconditionObservation("search_results_open", 10_050L)!!
        assertEquals(TaskVerificationResult.NEEDS_ATTENTION, verifier.verify(receipt, observation))
    }

    @Test fun staleObservationCannotVerify() {
        val receipt = receipt(at = 10_000L)
        val observation = receipt.recordPostconditionObservation("search_field_focused", 9_999L)!!
        assertEquals(TaskVerificationResult.FAILED, verifier.verify(receipt, observation))
    }

    @Test fun observationFromAnotherAttemptCannotBeReused() {
        val first = receipt()
        val second = claim().createReceipt(10_000L, AccessibilityDispatchOutcome.DISPATCHED)!!
        val observation = first.recordPostconditionObservation("search_field_focused", 10_050L)!!
        assertEquals(TaskVerificationResult.FAILED, verifier.verify(second, observation))
    }

    @Test fun claimCanCreateOnlyOneReceipt() {
        val authorized = claim()
        assertNotNull(authorized.createReceipt(10_000L, AccessibilityDispatchOutcome.DISPATCHED))
        assertNull(authorized.createReceipt(10_001L, AccessibilityDispatchOutcome.DISPATCHED))
    }

    @Test fun dispatchTimestampBeforeTicketClaimCannotCreateReceipt() {
        val authorized = claim()
        assertNull(authorized.createReceipt(9_999L, AccessibilityDispatchOutcome.DISPATCHED))
        assertNotNull(authorized.createReceipt(10_000L, AccessibilityDispatchOutcome.DISPATCHED))
    }

    @Test fun negativeDispatchTimestampCannotCreateReceipt() {
        val authorized = claim()
        assertNull(authorized.createReceipt(-1L, AccessibilityDispatchOutcome.DISPATCHED))
    }

    @Test fun observationCanBeRecordedOnlyOnce() {
        val receipt = receipt()
        assertNotNull(receipt.recordPostconditionObservation("search_field_focused", 10_050L))
        assertNull(receipt.recordPostconditionObservation("search_field_focused", 10_060L))
    }

    @Test fun observationFromAnEarlierDispatchCannotVerify() {
        val receipt = receipt(at = 10_000L)
        val observation = receipt.recordPostconditionObservation("search_field_focused", 9_999L)!!
        assertTrue(verifier.verify(receipt, observation) == TaskVerificationResult.FAILED)
    }
}
