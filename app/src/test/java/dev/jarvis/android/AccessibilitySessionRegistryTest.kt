package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccessibilitySessionRegistryTest {
    private var now = 10_000L
    private val identity = TaskExecutionIdentity(
        taskId = "task-1", stepId = "step-1", capabilityId = "app.ui.workflow", attemptId = "attempt-1"
    )
    private val definition = AccessibilityWorkflowRegistry.Definition(
        workflowId = "demo.open_search", targetPackage = "com.example.shop",
        appVersionCode = 42L, allowedOperationIds = setOf("focus_search"),
        postconditionIdsByOperation = mapOf("focus_search" to "search_field_focused")
    )
    private val workflowRegistry = AccessibilityWorkflowRegistry.forTesting(listOf(definition))
    private val registry = AccessibilitySessionRegistry(workflowRegistry) { now }

    private fun open(): AccessibilitySessionHandle =
        (registry.openSession(
            identity, definition.workflowId, definition.targetPackage, definition.appVersionCode
        ) as AccessibilitySessionOpenResult.Opened).session

    private fun ticket(
        handle: AccessibilitySessionHandle, operation: String = "focus_search",
        task: TaskExecutionIdentity = identity, packageName: String = definition.targetPackage,
        version: Long = definition.appVersionCode, workflow: String = definition.workflowId
    ) = registry.issueActionTicket(handle, task, packageName, version, workflow, operation)

    @Test fun onlyOneProcessLocalSessionCanBeActive() {
        open()
        val second = registry.openSession(
            identity.copy(attemptId = "attempt-2"), definition.workflowId,
            definition.targetPackage, definition.appVersionCode
        )
        assertEquals(AccessibilitySessionOpenResult.Reason.ACTIVE_SESSION_EXISTS,
            (second as AccessibilitySessionOpenResult.Rejected).reason)
    }

    @Test fun productionCatalogIsEmptyAndUnknownOrMismatchedDefinitionsFailClosed() {
        val productionSessions = AccessibilitySessionRegistry(AccessibilityWorkflowRegistry.production()) { now }
        assertEquals(AccessibilitySessionOpenResult.Reason.INVALID_BINDING,
            (productionSessions.openSession(
                identity, definition.workflowId, definition.targetPackage, definition.appVersionCode
            ) as AccessibilitySessionOpenResult.Rejected).reason)
        assertEquals(AccessibilitySessionOpenResult.Reason.INVALID_BINDING,
            (registry.openSession(
                identity, definition.workflowId, "com.example.other", definition.appVersionCode
            ) as AccessibilitySessionOpenResult.Rejected).reason)
        assertEquals(AccessibilitySessionOpenResult.Reason.INVALID_BINDING,
            (registry.openSession(
                identity, definition.workflowId, definition.targetPackage, 43L
            ) as AccessibilitySessionOpenResult.Rejected).reason)
    }

    @Test fun workflowCatalogRejectsDuplicateIds() {
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            AccessibilityWorkflowRegistry.forTesting(
                listOf(definition, definition.copy(targetPackage = "com.example.other"))
            )
        }
    }

    @Test fun workflowCatalogRejectsMalformedDefinitionsAtConstruction() {
        val invalidDefinitions = listOf(
            definition.copy(workflowId = "../untrusted"),
            definition.copy(targetPackage = "*"),
            definition.copy(appVersionCode = 0L),
            definition.copy(allowedOperationIds = emptySet()),
            definition.copy(allowedOperationIds = setOf("arbitrary click")),
            definition.copy(sessionTtlMillis = 0L),
            definition.copy(sessionTtlMillis = AccessibilityWorkflowRegistry.MAX_SESSION_TTL_MILLIS + 1L),
            definition.copy(maxActions = 0),
            definition.copy(maxActions = AccessibilityWorkflowRegistry.MAX_ACTIONS + 1)
        )
        invalidDefinitions.forEach { invalid ->
            org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
                AccessibilityWorkflowRegistry.forTesting(listOf(invalid))
            }
        }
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
        val handle = open()
        val issued = ticket(handle) as AccessibilityTicketResult.Issued
        assertTrue(registry.claimActionTicket(issued.ticket) is AccessibilityActionClaim.Authorized)
        assertEquals(AccessibilityActionClaim.Reason.INVALID_OR_REPLAYED_TICKET,
            (registry.claimActionTicket(issued.ticket) as AccessibilityActionClaim.Rejected).reason)
        assertEquals(AccessibilityTicketResult.Reason.ACTION_BUDGET_EXHAUSTED,
            (ticket(handle) as AccessibilityTicketResult.Rejected).reason)
    }

    @Test fun onlyOneOutstandingTicketCanExist() {
        val handle = open()
        assertTrue(ticket(handle) is AccessibilityTicketResult.Issued)
        assertEquals(AccessibilityTicketResult.Reason.TICKET_ALREADY_PENDING,
            (ticket(handle) as AccessibilityTicketResult.Rejected).reason)
    }

    @Test fun sessionBudgetsComeOnlyFromTheRegisteredWorkflow() {
        val twoActionDefinition = definition.copy(
            allowedOperationIds = setOf("focus_search", "submit_search"),
            postconditionIdsByOperation = mapOf(
                "focus_search" to "search_field_focused", "submit_search" to "results_visible"
            ), maxActions = 2
        )
        val twoActionRegistry = AccessibilitySessionRegistry(
            AccessibilityWorkflowRegistry.forTesting(listOf(twoActionDefinition))
        ) { now }
        val handle = (twoActionRegistry.openSession(
            identity, twoActionDefinition.workflowId, twoActionDefinition.targetPackage,
            twoActionDefinition.appVersionCode
        ) as AccessibilitySessionOpenResult.Opened).session
        assertEquals(2, handle.maxActions)
        val first = twoActionRegistry.issueActionTicket(
            handle, identity, twoActionDefinition.targetPackage, twoActionDefinition.appVersionCode,
            twoActionDefinition.workflowId, "focus_search"
        ) as AccessibilityTicketResult.Issued
        assertTrue(twoActionRegistry.claimActionTicket(first.ticket) is AccessibilityActionClaim.Authorized)
        val second = twoActionRegistry.issueActionTicket(
            handle, identity, twoActionDefinition.targetPackage, twoActionDefinition.appVersionCode,
            twoActionDefinition.workflowId, "submit_search"
        ) as AccessibilityTicketResult.Issued
        assertTrue(twoActionRegistry.claimActionTicket(second.ticket) is AccessibilityActionClaim.Authorized)
        assertEquals(AccessibilityTicketResult.Reason.ACTION_BUDGET_EXHAUSTED,
            (twoActionRegistry.issueActionTicket(
                handle, identity, twoActionDefinition.targetPackage, twoActionDefinition.appVersionCode,
                twoActionDefinition.workflowId, "focus_search"
            ) as AccessibilityTicketResult.Rejected).reason)
    }

    @Test fun defaultWorkflowBudgetIsFifteenSecondsAndOneAction() {
        val handle = open()
        assertEquals(AccessibilityWorkflowRegistry.DEFAULT_SESSION_TTL_MILLIS,
            handle.expiresAtElapsedMillis - now)
        assertEquals(AccessibilityWorkflowRegistry.DEFAULT_MAX_ACTIONS, handle.maxActions)
    }

    @Test fun expiryRevokesSessionAndPendingTicket() {
        val shortDefinition = definition.copy(sessionTtlMillis = 100L)
        val shortRegistry = AccessibilitySessionRegistry(
            AccessibilityWorkflowRegistry.forTesting(listOf(shortDefinition))
        ) { now }
        val handle = (shortRegistry.openSession(
            identity, shortDefinition.workflowId, shortDefinition.targetPackage, shortDefinition.appVersionCode
        ) as AccessibilitySessionOpenResult.Opened).session
        val issued = shortRegistry.issueActionTicket(
            handle, identity, shortDefinition.targetPackage, shortDefinition.appVersionCode,
            shortDefinition.workflowId, "focus_search"
        ) as AccessibilityTicketResult.Issued
        now += 100L
        assertEquals(AccessibilityActionClaim.Reason.EXPIRED,
            (shortRegistry.claimActionTicket(issued.ticket) as AccessibilityActionClaim.Rejected).reason)
        assertFalse(shortRegistry.hasActiveSession())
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
        val expandedDefinition = definition.copy(
            allowedOperationIds = setOf("focus_search", "submit_search"),
            postconditionIdsByOperation = mapOf(
                "focus_search" to "search_field_focused",
                "submit_search" to "results_visible"
            ),
            maxActions = 2
        )
        val expandedRegistry = AccessibilitySessionRegistry(
            AccessibilityWorkflowRegistry.forTesting(listOf(expandedDefinition))
        ) { now }
        val handle = (expandedRegistry.openSession(
            identity, expandedDefinition.workflowId, expandedDefinition.targetPackage,
            expandedDefinition.appVersionCode
        ) as AccessibilitySessionOpenResult.Opened).session
        val issued = expandedRegistry.issueActionTicket(
            handle, identity, expandedDefinition.targetPackage, expandedDefinition.appVersionCode,
            expandedDefinition.workflowId, "focus_search"
        ) as AccessibilityTicketResult.Issued
        val original = issued.ticket
        val forged = AccessibilityActionTicket(
            ticketId = original.ticketId, sessionId = original.sessionId, identity = original.identity,
            targetPackage = original.targetPackage, appVersionCode = original.appVersionCode,
            workflowId = original.workflowId, operationId = "submit_search",
            expectedPostconditionId = "search_field_focused", nonce = original.nonce
        )
        assertEquals(AccessibilityActionClaim.Reason.SESSION_MISMATCH,
            (expandedRegistry.claimActionTicket(forged) as AccessibilityActionClaim.Rejected).reason)
        assertTrue(expandedRegistry.claimActionTicket(original) is AccessibilityActionClaim.Authorized)
    }

    @Test fun revokingAllClearsProcessLocalAuthority() {
        open()
        registry.revokeAll()
        assertFalse(registry.hasActiveSession())
    }
}
