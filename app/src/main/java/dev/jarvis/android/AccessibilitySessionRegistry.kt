package dev.jarvis.android

import java.util.UUID

/**
 * Code-owned workflow binding. It contains no model-authored selectors or arbitrary UI paths.
 * The package and installed version are resolved by trusted app-side code before a session opens.
 */
internal data class AccessibilityWorkflowBinding(
    val workflowId: String,
    val targetPackage: String,
    val appVersionCode: Long,
    val allowedOperationIds: Set<String>,
    val postconditionIdsByOperation: Map<String, String>,
    val sessionTtlMillis: Long,
    val maxActions: Int
)

/** Opaque, process-local authority for one bounded UI workflow session. */
internal class AccessibilitySessionHandle internal constructor(
    val sessionId: String,
    val identity: TaskExecutionIdentity,
    val workflowId: String,
    val targetPackage: String,
    val appVersionCode: Long,
    val expiresAtElapsedMillis: Long,
    val maxActions: Int,
    internal val nonce: String
)

/** A one-shot ticket for a single operation declared by the registered workflow. */
internal class AccessibilityActionTicket internal constructor(
    val ticketId: String,
    val sessionId: String,
    val identity: TaskExecutionIdentity,
    val targetPackage: String,
    val appVersionCode: Long,
    val workflowId: String,
    val operationId: String,
    val expectedPostconditionId: String,
    internal val nonce: String
)

internal sealed class AccessibilitySessionOpenResult {
    data class Opened(val session: AccessibilitySessionHandle) : AccessibilitySessionOpenResult()
    data class Rejected(val reason: Reason) : AccessibilitySessionOpenResult()
    enum class Reason { INVALID_BINDING, ACTIVE_SESSION_EXISTS }
}

internal sealed class AccessibilityTicketResult {
    data class Issued(val ticket: AccessibilityActionTicket) : AccessibilityTicketResult()
    data class Rejected(val reason: Reason) : AccessibilityTicketResult()
    enum class Reason {
        NO_ACTIVE_SESSION, SESSION_MISMATCH, EXPIRED, TASK_MISMATCH,
        PACKAGE_MISMATCH, APP_VERSION_MISMATCH, WORKFLOW_MISMATCH,
        OPERATION_NOT_ALLOWED, ACTION_BUDGET_EXHAUSTED, TICKET_ALREADY_PENDING
    }
}

internal sealed class AccessibilityActionClaim {
    class Authorized internal constructor(
        val ticket: AccessibilityActionTicket,
        private val claimedAtElapsedMillis: Long
    ) : AccessibilityActionClaim() {
        private val receiptCreated = java.util.concurrent.atomic.AtomicBoolean(false)

        /** A claim can produce exactly one receipt; its expected state is ticket-bound. */
        fun createReceipt(
            dispatchStartedAtElapsedMillis: Long,
            outcome: AccessibilityDispatchOutcome
        ): AccessibilityActionReceipt? {
            if (dispatchStartedAtElapsedMillis < claimedAtElapsedMillis ||
                dispatchStartedAtElapsedMillis < 0L
            ) return null
            if (!receiptCreated.compareAndSet(false, true)) return null
            return AccessibilityActionReceipt(
                identity = ticket.identity,
                workflowId = ticket.workflowId,
                targetPackage = ticket.targetPackage,
                appVersionCode = ticket.appVersionCode,
                operationId = ticket.operationId,
                expectedPostconditionId = ticket.expectedPostconditionId,
                dispatchStartedAtElapsedMillis = dispatchStartedAtElapsedMillis,
                outcome = outcome
            )
        }
    }
    data class Rejected(val reason: Reason) : AccessibilityActionClaim()
    enum class Reason {
        NO_ACTIVE_SESSION, SESSION_MISMATCH, EXPIRED, TASK_MISMATCH,
        PACKAGE_MISMATCH, APP_VERSION_MISMATCH, WORKFLOW_MISMATCH,
        INVALID_OR_REPLAYED_TICKET
    }
}

/**
 * Process-owned, ephemeral authorization gate for a future Accessibility adapter.
 * No session or ticket is persisted; process death therefore revokes all UI authority.
 * One session and one outstanding ticket at a time prevent concurrent UI actions.
 */
internal class AccessibilitySessionRegistry(
    private val workflowRegistry: AccessibilityWorkflowRegistry = AccessibilityWorkflowRegistry.production(),
    private val nowElapsedMillis: () -> Long = { System.nanoTime() / 1_000_000L }
) {
    private data class ActiveSession(
        val handle: AccessibilitySessionHandle,
        val allowedOperationIds: Set<String>,
        val postconditionIdsByOperation: Map<String, String>,
        var actionsClaimed: Int = 0,
        var pendingTicket: AccessibilityActionTicket? = null
    )

    private var active: ActiveSession? = null

    @Synchronized
    fun openSession(
        identity: TaskExecutionIdentity,
        workflowId: String,
        targetPackage: String,
        appVersionCode: Long,
    ): AccessibilitySessionOpenResult {
        expireIfNeeded()
        val binding = workflowRegistry.resolve(workflowId, targetPackage, appVersionCode)
            ?: return AccessibilitySessionOpenResult.Rejected(
                AccessibilitySessionOpenResult.Reason.INVALID_BINDING
            )
        if (active != null) {
            return AccessibilitySessionOpenResult.Rejected(
                AccessibilitySessionOpenResult.Reason.ACTIVE_SESSION_EXISTS
            )
        }
        if (identity.taskId.isBlank() || identity.stepId.isBlank() ||
            identity.attemptId.isBlank() || identity.capabilityId.isBlank() ||
            !isIdentifier(binding.workflowId) || !isPackageName(binding.targetPackage) ||
            binding.appVersionCode <= 0L || binding.allowedOperationIds.isEmpty() ||
            binding.allowedOperationIds.any { !isIdentifier(it) } ||
            binding.sessionTtlMillis !in 1L..MAX_TTL_MILLIS ||
            binding.maxActions !in 1..MAX_ACTIONS
        ) {
            return AccessibilitySessionOpenResult.Rejected(
                AccessibilitySessionOpenResult.Reason.INVALID_BINDING
            )
        }
        val now = nowElapsedMillis()
        val expiry = if (now > Long.MAX_VALUE - binding.sessionTtlMillis) Long.MAX_VALUE else now + binding.sessionTtlMillis
        val handle = AccessibilitySessionHandle(
            sessionId = UUID.randomUUID().toString(),
            identity = identity,
            workflowId = binding.workflowId,
            targetPackage = binding.targetPackage,
            appVersionCode = binding.appVersionCode,
            expiresAtElapsedMillis = expiry,
            maxActions = binding.maxActions,
            nonce = UUID.randomUUID().toString()
        )
        active = ActiveSession(handle, binding.allowedOperationIds.toSet(), binding.postconditionIdsByOperation.toMap())
        return AccessibilitySessionOpenResult.Opened(handle)
    }

    @Synchronized
    fun issueActionTicket(
        handle: AccessibilitySessionHandle,
        identity: TaskExecutionIdentity,
        targetPackage: String,
        appVersionCode: Long,
        workflowId: String,
        operationId: String
    ): AccessibilityTicketResult {
        val session = active ?: return rejectedTicket(AccessibilityTicketResult.Reason.NO_ACTIVE_SESSION)
        val invalid = validateContext(session, handle, identity, targetPackage, appVersionCode, workflowId)
        if (invalid != null) return rejectedTicket(invalid)
        if (!isIdentifier(operationId) || operationId !in session.allowedOperationIds) {
            return rejectedTicket(AccessibilityTicketResult.Reason.OPERATION_NOT_ALLOWED)
        }
        if (session.pendingTicket != null) {
            return rejectedTicket(AccessibilityTicketResult.Reason.TICKET_ALREADY_PENDING)
        }
        if (session.actionsClaimed >= handle.maxActions) {
            return rejectedTicket(AccessibilityTicketResult.Reason.ACTION_BUDGET_EXHAUSTED)
        }
        val ticket = AccessibilityActionTicket(
            ticketId = UUID.randomUUID().toString(),
            sessionId = handle.sessionId,
            identity = identity,
            targetPackage = targetPackage,
            appVersionCode = appVersionCode,
            workflowId = workflowId,
            operationId = operationId,
            expectedPostconditionId = session.postconditionIdsByOperation[operationId]
                ?: return rejectedTicket(AccessibilityTicketResult.Reason.OPERATION_NOT_ALLOWED),
            nonce = handle.nonce
        )
        session.pendingTicket = ticket
        return AccessibilityTicketResult.Issued(ticket)
    }

    /** Claim immediately before the platform action; a ticket can be claimed only once. */
    @Synchronized
    fun claimActionTicket(ticket: AccessibilityActionTicket): AccessibilityActionClaim {
        val session = active ?: return rejectedClaim(AccessibilityActionClaim.Reason.NO_ACTIVE_SESSION)
        val claimedAt = nowElapsedMillis()
        if (claimedAt >= session.handle.expiresAtElapsedMillis) {
            active = null
            return rejectedClaim(AccessibilityActionClaim.Reason.EXPIRED)
        }
        val pending = session.pendingTicket
            ?: return rejectedClaim(AccessibilityActionClaim.Reason.INVALID_OR_REPLAYED_TICKET)
        if (ticket !== pending || ticket.ticketId != pending.ticketId ||
            ticket.sessionId != session.handle.sessionId || ticket.nonce != session.handle.nonce) {
            return rejectedClaim(AccessibilityActionClaim.Reason.SESSION_MISMATCH)
        }
        if (ticket.identity != session.handle.identity) {
            return rejectedClaim(AccessibilityActionClaim.Reason.TASK_MISMATCH)
        }
        if (ticket.targetPackage != session.handle.targetPackage) {
            return rejectedClaim(AccessibilityActionClaim.Reason.PACKAGE_MISMATCH)
        }
        if (ticket.appVersionCode != session.handle.appVersionCode) {
            return rejectedClaim(AccessibilityActionClaim.Reason.APP_VERSION_MISMATCH)
        }
        if (ticket.workflowId != session.handle.workflowId ||
            ticket.operationId !in session.allowedOperationIds) {
            return rejectedClaim(AccessibilityActionClaim.Reason.WORKFLOW_MISMATCH)
        }
        session.pendingTicket = null
        session.actionsClaimed += 1
        return AccessibilityActionClaim.Authorized(ticket, claimedAt)
    }

    @Synchronized
    fun revoke(handle: AccessibilitySessionHandle): Boolean {
        val session = active ?: return false
        if (handle !== session.handle) {
            return false
        }
        active = null
        return true
    }

    @Synchronized
    fun revokeAll() { active = null }

    @Synchronized
    fun hasActiveSession(): Boolean {
        expireIfNeeded()
        return active != null
    }

    private fun validateContext(
        session: ActiveSession,
        handle: AccessibilitySessionHandle,
        identity: TaskExecutionIdentity,
        targetPackage: String,
        appVersionCode: Long,
        workflowId: String
    ): AccessibilityTicketResult.Reason? {
        if (nowElapsedMillis() >= session.handle.expiresAtElapsedMillis) {
            active = null
            return AccessibilityTicketResult.Reason.EXPIRED
        }
        if (handle !== session.handle) {
            return AccessibilityTicketResult.Reason.SESSION_MISMATCH
        }
        if (identity != session.handle.identity) return AccessibilityTicketResult.Reason.TASK_MISMATCH
        if (targetPackage != session.handle.targetPackage) return AccessibilityTicketResult.Reason.PACKAGE_MISMATCH
        if (appVersionCode != session.handle.appVersionCode) return AccessibilityTicketResult.Reason.APP_VERSION_MISMATCH
        if (workflowId != session.handle.workflowId) return AccessibilityTicketResult.Reason.WORKFLOW_MISMATCH
        return null
    }

    private fun expireIfNeeded() {
        val session = active ?: return
        if (nowElapsedMillis() >= session.handle.expiresAtElapsedMillis) active = null
    }

    private fun rejectedTicket(reason: AccessibilityTicketResult.Reason) =
        AccessibilityTicketResult.Rejected(reason)

    private fun rejectedClaim(reason: AccessibilityActionClaim.Reason) =
        AccessibilityActionClaim.Rejected(reason)

    private fun isIdentifier(value: String): Boolean =
        value.length in 1..64 && value.first().isLetter() &&
            value.all { it.isLetterOrDigit() || it == '.' || it == '_' || it == '-' }

    private fun isPackageName(value: String): Boolean =
        value.length in 3..255 && value.split('.').size >= 2 &&
            value.split('.').all { part -> part.isNotEmpty() && part.first().isLetter() &&
                part.all { it.isLetterOrDigit() || it == '_' } }

    companion object {
        const val MAX_TTL_MILLIS = AccessibilityWorkflowRegistry.MAX_SESSION_TTL_MILLIS
        const val MAX_ACTIONS = AccessibilityWorkflowRegistry.MAX_ACTIONS
    }
}
