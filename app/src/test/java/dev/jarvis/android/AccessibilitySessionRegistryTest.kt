package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccessibilitySessionRegistryTest {
    private var now = 10_000L
    private val registry = AccessibilitySessionRegistry { now }
    private val identity = TaskExecutionIdentity(
        taskId = "task-1", stepId = "step-1", capabilityId = "app.ui.workflow", attemptId = "attempt-1"
    )
    private val binding = AccessibilityWorkflowBinding(
        workflowId = "demo.open_search", targetPackage = "com.example.shop",
        appVersionCode = 42L, allowedOperationIds = setOf("focus_search")
    )

    private fun open(maxActions: Int = 1, ttl: Long = 5_000L): AccessibilitySessionHandle =
        (registry.openSession(identity, binding, ttl, maxActions) as AccessibilitySessionOpenResult.Opened).session

    private fun ticket(
        handle: AccessibilitySessionHandle, operation: String = "focus_search",
        task: TaskExecutionIdentity = identity, packageName: String = "com.example.shop",
        version: Long = 42L, workflow: String = "demo.open_search"
    ) = registry.issueActionTicket(handle, task, packageName, version, workflow, operation)

    @Test fun onlyOneProcessLocalSessionCanBeActive() {
        open()
        val second = registry.openSession(identity.copy(attemptId = "attempt-2"), binding)
        assertEquals(AccessibilitySessionOpenResult.Reason.ACTIVE_SESSION_EXISTS,
            (second as AccessibilitySessionOpenResult.Rejected).reason)
    }

    @Test fun invalidBindingIsRejected() {
        val invalid = binding.copy(targetPackage = "*", allowedOperationIds = emptySet())
        assertEquals(AccessibilitySessionOpenResult.Reason.INVALID_BINDING,
            (registry.openSession(identity, invalid) as AccessibilitySessionOpenResult.Rejected).reason)
    }

    @Test fun actionTicketRequiresExactTaskPackageVersionAndWorkflow() {
        val handle = open()
        assertEquals(AccessibilityTicketResult.Reason.TASK_MISMATCH,
            (ticket(handle, task = identity.copy(attemptId = "attempt-other")) as AccessibilityTicketResult.Rejected).reason)
        assertEquals(AccessibilityTicketResult.Reason.PACKAGE_MISMATCH,
            (ticket(handle, packageName = "com.example.other") as AccessibilityTicketResult.Rejected).reason)
        assertEquals(AccessibilityTicketResult.Reason.APP_VERSION_MISMATCH,
            (ticket(handle, version = 43L) as AccessibilityTicketResult.Rejected).reason)
        assertEquals(AccessibilityTicketResult.Reason.WORKFLOW_MISMATCH,
            (ticket(handle, workflow = "demo.other") as AccessibilityTicketResult.Rejected).reason)
    }

    @Test fun onlyCodeOwnedOperationIdsCanReceiveTickets() {
        val handle = open()
        assertEquals(AccessibilityTicketResult.Reason.OPERATION_NOT_ALLOWED,
            (ticket(handle, operation = "arbitrary_click") as AccessibilityTicketResult.Rejected).reason)
    }

    @Test fun ticketIsSingleUseAndActionBudgetIsEnforced() {
        val handle = open(maxActions = 1)
        val issued = ticket(handle) as AccessibilityTicketResult.Issued
        assertEquals(AccessibilityActionClaim.Authorized, registry.claimActionTicket(issued.ticket))
        assertEquals(AccessibilityActionClaim.Reason.INVALID_OR_REPLAYED_TICKET,
            (registry.claimActionTicket(issued.ticket) as AccessibilityActionClaim.Rejected).reason)
        assertEquals(AccessibilityTicketResult.Reason.ACTION_BUDGET_EXHAUSTED,
            (ticket(handle) as AccessibilityTicketResult.Rejected).reason)
    }

    @Test fun onlyOneOutstandingTicketCanExist() {
        val handle = open(maxActions = 2)
        assertTrue(ticket(handle) is AccessibilityTicketResult.Issued)
        assertEquals(AccessibilityTicketResult.Reason.TICKET_ALREADY_PENDING,
            (ticket(handle) as AccessibilityTicketResult.Rejected).reason)
    }

    @Test fun expiryRevokesSessionAndPendingTicket() {
        val handle = open(ttl = 100L)
        val issued = ticket(handle) as AccessibilityTicketResult.Issued
        now += 100L
        assertEquals(AccessibilityActionClaim.Reason.EXPIRED,
            (registry.claimActionTicket(issued.ticket) as AccessibilityActionClaim.Rejected).reason)
        assertFalse(registry.hasActiveSession())
    }

    @Test fun explicitRevocationInvalidatesOutstandingTicket() {
        val handle = open()
        val issued = ticket(handle) as AccessibilityTicketResult.Issued
        assertTrue(registry.revoke(handle))
        assertEquals(AccessibilityActionClaim.Reason.NO_ACTIVE_SESSION,
            (registry.claimActionTicket(issued.ticket) as AccessibilityActionClaim.Rejected).reason)
    }

    @Test fun staleHandleCannotRevokeAnotherSession() {
        val handle = open()
        val forged = AccessibilitySessionHandle(
            sessionId = handle.sessionId, identity = handle.identity, workflowId = handle.workflowId,
            targetPackage = handle.targetPackage, appVersionCode = handle.appVersionCode,
            expiresAtElapsedMillis = handle.expiresAtElapsedMillis, maxActions = handle.maxActions, nonce = handle.nonce
        )
        assertFalse(registry.revoke(forged))
        assertTrue(registry.hasActiveSession())
    }

    @Test fun forgedTicketCannotSubstituteAnotherAllowedOperation() {
        val expandedBinding = binding.copy(allowedOperationIds = setOf("focus_search", "submit_search"))
        val handle = (registry.openSession(identity, expandedBinding, 5_000L, 2)
            as AccessibilitySessionOpenResult.Opened).session
        val issued = ticket(handle) as AccessibilityTicketResult.Issued
        val original = issued.ticket
        val forged = AccessibilityActionTicket(
            ticketId = original.ticketId, sessionId = original.sessionId, identity = original.identity,
            targetPackage = original.targetPackage, appVersionCode = original.appVersionCode,
            workflowId = original.workflowId, operationId = "submit_search", nonce = original.nonce
        )
        assertEquals(AccessibilityActionClaim.Reason.SESSION_MISMATCH,
            (registry.claimActionTicket(forged) as AccessibilityActionClaim.Rejected).reason)
        assertEquals(AccessibilityActionClaim.Authorized, registry.claimActionTicket(original))
    }

    @Test fun revokingAllClearsProcessLocalAuthority() {
        open()
        registry.revokeAll()
        assertFalse(registry.hasActiveSession())
    }
}
