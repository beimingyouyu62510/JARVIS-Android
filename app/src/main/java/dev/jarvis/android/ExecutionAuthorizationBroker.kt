package dev.jarvis.android

import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.UUID
import android.os.SystemClock

data class AuthorizationRequest(
    val taskId: String,
    val stepId: String,
    val capabilityId: String,
    val arguments: Map<String, String> = emptyMap()
)

class AuthorizationGrant internal constructor(
    val grantId: String,
    val taskId: String,
    val stepId: String,
    val capabilityId: String,
    val argumentsDigest: String,
    val risk: CapabilityRisk,
    val requiresRoot: Boolean,
    val expiresAtMillis: Long
)

sealed class AuthorizationResult {
    data class Granted(val grant: AuthorizationGrant) : AuthorizationResult()
    data class RequiresUserConfirmation(val challengeId: String) : AuthorizationResult()
    object RootPermissionRequired : AuthorizationResult()
    data class Denied(val reason: Reason) : AuthorizationResult()

    enum class Reason {
        INVALID_CONTEXT, UNKNOWN_OR_INVALID_CAPABILITY, USER_DECLINED, APPROVAL_PROOF_INVALID,
        EXPIRED, REPLAYED, CONTEXT_MISMATCH, CAPACITY_REACHED
    }
}

/**
 * App-side, one-shot authorization gate. Only canonical registry metadata is trusted.
 * It does not replace Android permission checks or KernelSU's actual Root enforcement.
 */
internal class ExecutionAuthorizationBroker(
    private val nowMillis: () -> Long = SystemClock::elapsedRealtime,
    private val grantTtlMillis: Long = DEFAULT_GRANT_TTL_MILLIS,
    private val challengeTtlMillis: Long = DEFAULT_CHALLENGE_TTL_MILLIS,
    private val validateCapability: (CapabilityRequest) -> CapabilityValidation = CapabilityRegistry::validate,
    private val consumeSensitiveApproval: (BrokerChallengeApprovalProof, String, AuthorizationRequest) -> Boolean = { _, _, _ -> false }
) {
    private data class PendingChallenge(
        val request: AuthorizationRequest,
        val argumentsDigest: String,
        val risk: CapabilityRisk,
        val requiresRoot: Boolean,
        val expiresAtMillis: Long
    )

    private val pending = LinkedHashMap<String, PendingChallenge>()
    private val issued = LinkedHashMap<String, AuthorizationGrant>()
    private val consumed = LinkedHashSet<String>()

    init {
        require(grantTtlMillis > 0L)
        require(challengeTtlMillis > 0L)
    }

    @Synchronized
    fun requestAuthorization(
        request: AuthorizationRequest,
        rootEvidence: RootAccessProbeResult?
    ): AuthorizationResult {
        pruneExpiredEntries()
        if (request.taskId.isBlank() || request.stepId.isBlank()) {
            return AuthorizationResult.Denied(AuthorizationResult.Reason.INVALID_CONTEXT)
        }
        val accepted = validateCapability(
            CapabilityRequest(request.capabilityId, request.arguments)
        ) as? CapabilityValidation.Accepted
            ?: return AuthorizationResult.Denied(
                AuthorizationResult.Reason.UNKNOWN_OR_INVALID_CAPABILITY
            )
        if (accepted.arguments != request.arguments) {
            return AuthorizationResult.Denied(
                AuthorizationResult.Reason.UNKNOWN_OR_INVALID_CAPABILITY
            )
        }

        val definition = accepted.definition
        if (definition.requiresRoot && !hasFreshRootEvidence(rootEvidence)) {
            return AuthorizationResult.RootPermissionRequired
        }
        val digest = digestArguments(accepted.arguments)
        if (definition.risk == CapabilityRisk.READ_ONLY) {
            return issueGrant(request, digest, definition.risk, definition.requiresRoot)
        }

        if (pending.size >= MAX_PENDING_CHALLENGES) {
            return AuthorizationResult.Denied(AuthorizationResult.Reason.CAPACITY_REACHED)
        }
        val challengeId = UUID.randomUUID().toString()
        pending[challengeId] = PendingChallenge(
            request.copy(arguments = accepted.arguments),
            digest,
            definition.risk,
            definition.requiresRoot,
            safeExpiry(nowMillis(), challengeTtlMillis)
        )
        return AuthorizationResult.RequiresUserConfirmation(challengeId)
    }

    /** Removes an abandoned confirmation challenge when its owning task is cancelled. */
    @Synchronized
    fun cancelChallenge(challengeId: String): Boolean =
        pending.remove(challengeId) != null

    @Synchronized
    fun confirm(
        challengeId: String,
        approvalProof: BrokerChallengeApprovalProof,
        rootEvidence: RootAccessProbeResult?
    ): AuthorizationResult {
        val challenge = pending[challengeId]
            ?: return AuthorizationResult.Denied(AuthorizationResult.Reason.CONTEXT_MISMATCH)
        if (nowMillis() >= challenge.expiresAtMillis) {
            pending.remove(challengeId)
            return AuthorizationResult.Denied(AuthorizationResult.Reason.EXPIRED)
        }
        // A failed or stale Root preflight must not silently consume the user's
        // confirmation. Keep the challenge alive so the caller can retry with fresh evidence.
        if (challenge.requiresRoot && !hasFreshRootEvidence(rootEvidence)) {
            return AuthorizationResult.RootPermissionRequired
        }
        if (!consumeSensitiveApproval(approvalProof, challengeId, challenge.request)) {
            pending.remove(challengeId)
            return AuthorizationResult.Denied(AuthorizationResult.Reason.APPROVAL_PROOF_INVALID)
        }
        val accepted = validateCapability(
            CapabilityRequest(challenge.request.capabilityId, challenge.request.arguments)
        ) as? CapabilityValidation.Accepted
            ?: return AuthorizationResult.Denied(
                AuthorizationResult.Reason.UNKNOWN_OR_INVALID_CAPABILITY
            )
        if (accepted.definition.risk != challenge.risk ||
            accepted.definition.requiresRoot != challenge.requiresRoot ||
            digestArguments(accepted.arguments) != challenge.argumentsDigest
        ) {
            pending.remove(challengeId)
            return AuthorizationResult.Denied(AuthorizationResult.Reason.CONTEXT_MISMATCH)
        }
        pending.remove(challengeId)
        return issueGrant(
            challenge.request, challenge.argumentsDigest, challenge.risk, challenge.requiresRoot
        )
    }

    @Synchronized
    fun consume(
        grantId: String,
        request: AuthorizationRequest,
        rootEvidence: RootAccessProbeResult?
    ): AuthorizationResult {
        if (grantId in consumed) {
            return AuthorizationResult.Denied(AuthorizationResult.Reason.REPLAYED)
        }
        val grant = issued[grantId]
            ?: return AuthorizationResult.Denied(AuthorizationResult.Reason.CONTEXT_MISMATCH)
        if (nowMillis() >= grant.expiresAtMillis) {
            issued.remove(grantId)
            return AuthorizationResult.Denied(AuthorizationResult.Reason.EXPIRED)
        }
        if (request.taskId != grant.taskId ||
            request.stepId != grant.stepId ||
            request.capabilityId != grant.capabilityId
        ) {
            return AuthorizationResult.Denied(AuthorizationResult.Reason.CONTEXT_MISMATCH)
        }
        val accepted = validateCapability(
            CapabilityRequest(request.capabilityId, request.arguments)
        ) as? CapabilityValidation.Accepted
            ?: return AuthorizationResult.Denied(
                AuthorizationResult.Reason.CONTEXT_MISMATCH
            )
        if (digestArguments(accepted.arguments) != grant.argumentsDigest ||
            accepted.definition.risk != grant.risk ||
            accepted.definition.requiresRoot != grant.requiresRoot
        ) {
            return AuthorizationResult.Denied(AuthorizationResult.Reason.CONTEXT_MISMATCH)
        }
        if (grant.requiresRoot && !hasFreshRootEvidence(rootEvidence)) {
            return AuthorizationResult.RootPermissionRequired
        }
        issued.remove(grantId)
        consumed.add(grantId)
        while (consumed.size > MAX_REPLAY_MARKERS) {
            consumed.remove(consumed.first())
        }
        return AuthorizationResult.Granted(grant)
    }

    private fun issueGrant(
        request: AuthorizationRequest,
        digest: String,
        risk: CapabilityRisk,
        requiresRoot: Boolean
    ): AuthorizationResult {
        pruneExpiredEntries()
        if (issued.size >= MAX_ISSUED_GRANTS) {
            return AuthorizationResult.Denied(AuthorizationResult.Reason.CAPACITY_REACHED)
        }
        val grant = AuthorizationGrant(
            UUID.randomUUID().toString(), request.taskId, request.stepId,
            request.capabilityId, digest, risk, requiresRoot,
            safeExpiry(nowMillis(), grantTtlMillis)
        )
        issued[grant.grantId] = grant
        return AuthorizationResult.Granted(grant)
    }

    private fun pruneExpiredEntries() {
        val now = nowMillis()
        pending.entries.removeAll { now >= it.value.expiresAtMillis }
        issued.entries.removeAll { now >= it.value.expiresAtMillis }
    }

    private fun hasFreshRootEvidence(evidence: RootAccessProbeResult?): Boolean {
        if (evidence?.status != RootProbeStatus.AVAILABLE) return false
        val now = nowMillis()
        return evidence.checkedAtMillis <= now && now - evidence.checkedAtMillis <= ROOT_EVIDENCE_TTL_MILLIS
    }

    private fun safeExpiry(now: Long, ttl: Long): Long =
        if (now > Long.MAX_VALUE - ttl) Long.MAX_VALUE else now + ttl

    private fun digestArguments(arguments: Map<String, String>): String {
        val canonical = buildString {
            arguments.toSortedMap().forEach { (key, value) ->
                append(key.length).append(':').append(key)
                append(value.length).append(':').append(value)
            }
        }
        return MessageDigest.getInstance("SHA-256")
            .digest(canonical.toByteArray(StandardCharsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    private companion object {
        const val DEFAULT_GRANT_TTL_MILLIS = 15_000L
        const val DEFAULT_CHALLENGE_TTL_MILLIS = 60_000L
        const val MAX_REPLAY_MARKERS = 512
        const val MAX_PENDING_CHALLENGES = 128
        const val MAX_ISSUED_GRANTS = 256
        const val ROOT_EVIDENCE_TTL_MILLIS = 5_000L
    }
}
