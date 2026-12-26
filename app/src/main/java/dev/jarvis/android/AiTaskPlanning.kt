package dev.jarvis.android

/**
 * Untrusted, provider-neutral proposal returned by a future AI planner.
 *
 * This deliberately contains no confidence, risk, permission, route, shell command,
 * executable code or task identity. Those values remain owned by the application.
 * The first AI slice accepts one capability per proposal; multi-step plans are deferred.
 */
internal data class AiCapabilityProposal(
    val capabilityId: String,
    val arguments: Map<String, String>
)

internal data class ValidatedAiPlan internal constructor(
    val definition: CapabilityDefinition,
    val arguments: Map<String, String>
) {
    /** AI-originated work is never dispatched directly; the UI must pass explicit review. */
    fun toCommandAfterUserReview(userConfirmed: Boolean): LocalTaskCommand.InvokeCapability {
        require(userConfirmed) { "AI proposals require explicit user review before execution" }
        return LocalTaskCommand.InvokeCapability(
            definition = definition,
            arguments = arguments,
            intentConfidence = ExecutionPolicy.AUTONOMOUS_CONFIDENCE_THRESHOLD
        )
    }

    fun displaySummary(): String = when (definition.id) {
        "android.settings.open" -> "Open Android Settings"
        "app.launch" -> "Open app: ${arguments["label"].orEmpty()}"
        else -> "Unsupported action"
    }
}

internal sealed class AiPlanValidationResult {
    data class Accepted(val plan: ValidatedAiPlan) : AiPlanValidationResult()
    data class Rejected(val reason: Reason) : AiPlanValidationResult()

    enum class Reason {
        INVALID_CAPABILITY_ID,
        CAPABILITY_NOT_ALLOWED,
        TOO_MANY_ARGUMENTS,
        INVALID_ARGUMENT,
        ARGUMENT_SCHEMA_REJECTED,
        ROOT_CAPABILITY_NOT_ALLOWED,
        NON_READ_ONLY_CAPABILITY
    }
}

/**
 * Security boundary for model proposals. The allowlist is intentionally limited to
 * non-Root Android intents. Root requirements are checked independently of the
 * allowlist so a future registry/allowlist edit cannot accidentally expose Root.
 */
internal object AiPlanValidator {
    private const val MAX_ARGUMENTS = 4
    private const val MAX_ARGUMENT_LENGTH = 64

    private val allowedCapabilityIds = setOf(
        "android.settings.open",
        "app.launch"
    )

    fun validate(proposal: AiCapabilityProposal): AiPlanValidationResult {
        val capabilityId = proposal.capabilityId
        if (capabilityId.isEmpty() || capabilityId.length > 64 ||
            capabilityId.any { it.isISOControl() }) {
            return AiPlanValidationResult.Rejected(
                AiPlanValidationResult.Reason.INVALID_CAPABILITY_ID
            )
        }
        if (capabilityId !in allowedCapabilityIds) {
            return AiPlanValidationResult.Rejected(
                AiPlanValidationResult.Reason.CAPABILITY_NOT_ALLOWED
            )
        }
        if (proposal.arguments.size > MAX_ARGUMENTS) {
            return AiPlanValidationResult.Rejected(
                AiPlanValidationResult.Reason.TOO_MANY_ARGUMENTS
            )
        }
        if (proposal.arguments.any { (key, value) ->
                key.isBlank() || key.length > 64 || key.any { it.isISOControl() } ||
                    value.length > MAX_ARGUMENT_LENGTH || value.any { it.isISOControl() }
            }) {
            return AiPlanValidationResult.Rejected(
                AiPlanValidationResult.Reason.INVALID_ARGUMENT
            )
        }

        val request = CapabilityRequest(
            capabilityId = capabilityId,
            arguments = proposal.arguments
        )
        val accepted = CapabilityRegistry.validate(request)
        if (accepted !is CapabilityValidation.Accepted) {
            return AiPlanValidationResult.Rejected(
                AiPlanValidationResult.Reason.ARGUMENT_SCHEMA_REJECTED
            )
        }
        if (accepted.definition.requiresRoot) {
            return AiPlanValidationResult.Rejected(
                AiPlanValidationResult.Reason.ROOT_CAPABILITY_NOT_ALLOWED
            )
        }
        if (accepted.definition.risk != CapabilityRisk.READ_ONLY) {
            return AiPlanValidationResult.Rejected(
                AiPlanValidationResult.Reason.NON_READ_ONLY_CAPABILITY
            )
        }
        return AiPlanValidationResult.Accepted(
            ValidatedAiPlan(accepted.definition, accepted.arguments)
        )
    }
}


/** A short-lived context passed only from the explicit proposal review callback. */
internal data class AiProposalApprovalContext(
    val requestId: String,
    val ticket: AiProposalApprovalTicket
)

/**
 * Opaque, process-local approval handle. Its random token is never exposed to the
 * planner, serialized, or written to task snapshots.
 */
internal class AiProposalApprovalTicket private constructor(
    internal val token: String,
    internal val processSessionId: String
) {
    companion object {
        internal fun create(token: String, processSessionId: String) =
            AiProposalApprovalTicket(token, processSessionId)
    }
}

/** Opaque proof bound to one fresh task step; only the issuing registry can validate it. */
internal class TaskBoundApprovalProof private constructor(
    internal val token: String,
    internal val processSessionId: String
) {
    companion object {
        internal fun create(token: String, processSessionId: String) =
            TaskBoundApprovalProof(token, processSessionId)
    }
}

/**
 * Ephemeral approval registry. Call issue() only from the explicit proposal-approval
 * UI callback. Binding consumes the proposal ticket and creates a one-shot proof for
 * the exact task step. Neither handle is durable or transferable to another process.
 */
internal class AiProposalApprovalRegistry(
    private val processSessionId: String,
    private val nowMillis: () -> Long = System::currentTimeMillis,
    private val tokenFactory: () -> String = { java.util.UUID.randomUUID().toString() },
    private val ticketTtlMillis: Long = 60_000L,
    private val proofTtlMillis: Long = 30_000L,
    private val maxPendingTickets: Int = 128
) {
    private data class TicketRecord(
        val requestId: String,
        val capabilityId: String,
        val argumentDigest: String,
        val expiresAtMillis: Long
    )

    private data class ProofRecord(
        val taskId: String,
        val stepId: String,
        val capabilityId: String,
        val argumentDigest: String,
        val expiresAtMillis: Long
    )

    private val tickets = linkedMapOf<String, TicketRecord>()
    private val proofs = linkedMapOf<String, ProofRecord>()

    init {
        require(processSessionId.isNotBlank())
        require(ticketTtlMillis > 0 && proofTtlMillis > 0 && maxPendingTickets > 0)
    }

    @Synchronized
    fun issue(requestId: String, plan: ValidatedAiPlan): AiProposalApprovalTicket? {
        cleanupExpired()
        if (requestId.isBlank() || tickets.size >= maxPendingTickets) return null
        val token = uniqueToken(tickets.keys + proofs.keys) ?: return null
        tickets[token] = TicketRecord(
            requestId = requestId,
            capabilityId = plan.definition.id,
            argumentDigest = digestArguments(plan.arguments),
            expiresAtMillis = nowMillis() + ticketTtlMillis
        )
        return AiProposalApprovalTicket.create(token, processSessionId)
    }

    /** Consumes the proposal ticket even if a binding field mismatches. */
    @Synchronized
    fun bind(
        ticket: AiProposalApprovalTicket,
        requestId: String,
        taskId: String,
        stepId: String,
        capabilityId: String,
        arguments: Map<String, String>
    ): TaskBoundApprovalProof? {
        cleanupExpired()
        if (ticket.processSessionId != processSessionId) return null
        val record = tickets.remove(ticket.token) ?: return null
        if (requestId.isBlank() || taskId.isBlank() || stepId.isBlank() ||
            record.requestId != requestId ||
            record.capabilityId != capabilityId ||
            record.argumentDigest != digestArguments(arguments)
        ) return null

        val token = uniqueToken(tickets.keys + proofs.keys) ?: return null
        proofs[token] = ProofRecord(
            taskId = taskId,
            stepId = stepId,
            capabilityId = capabilityId,
            argumentDigest = record.argumentDigest,
            expiresAtMillis = nowMillis() + proofTtlMillis
        )
        return TaskBoundApprovalProof.create(token, processSessionId)
    }

    /** Validates and consumes a proof exactly once at the authorization boundary. */
    @Synchronized
    fun consume(
        proof: TaskBoundApprovalProof,
        taskId: String,
        stepId: String,
        capabilityId: String,
        arguments: Map<String, String>
    ): Boolean {
        cleanupExpired()
        if (proof.processSessionId != processSessionId) return false
        val record = proofs.remove(proof.token) ?: return false
        return record.taskId == taskId &&
            record.stepId == stepId &&
            record.capabilityId == capabilityId &&
            record.argumentDigest == digestArguments(arguments)
    }

    @Synchronized
    fun revoke(ticket: AiProposalApprovalTicket) {
        tickets.remove(ticket.token)
    }

    @Synchronized
    fun revokeRequest(requestId: String) {
        val matching = tickets.filterValues { it.requestId == requestId }.keys.toList()
        matching.forEach(tickets::remove)
    }

    @Synchronized
    fun revoke(proof: TaskBoundApprovalProof) {
        proofs.remove(proof.token)
    }

    @Synchronized
    fun revokeTask(taskId: String) {
        val matching = proofs.filterValues { it.taskId == taskId }.keys.toList()
        matching.forEach(proofs::remove)
    }

    @Synchronized
    internal fun pendingTicketCountForTest(): Int {
        cleanupExpired()
        return tickets.size
    }

    @Synchronized
    internal fun pendingProofCountForTest(): Int {
        cleanupExpired()
        return proofs.size
    }

    private fun cleanupExpired() {
        val now = nowMillis()
        tickets.entries.removeAll { it.value.expiresAtMillis <= now }
        proofs.entries.removeAll { it.value.expiresAtMillis <= now }
    }

    private fun uniqueToken(existing: Set<String>): String? {
        repeat(8) {
            val candidate = tokenFactory()
            if (candidate.isNotBlank() && candidate !in existing) return candidate
        }
        return null
    }

    private fun digestArguments(arguments: Map<String, String>): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        fun updateLengthPrefixed(value: String) {
            val bytes = value.toByteArray(Charsets.UTF_8)
            val length = bytes.size
            digest.update(byteArrayOf(
                (length ushr 24).toByte(), (length ushr 16).toByte(),
                (length ushr 8).toByte(), length.toByte()
            ))
            digest.update(bytes)
        }
        arguments.toSortedMap().forEach { (key, value) ->
            updateLengthPrefixed(key)
            updateLengthPrefixed(value)
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
