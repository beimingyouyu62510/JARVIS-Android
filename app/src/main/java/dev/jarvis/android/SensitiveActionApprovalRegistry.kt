package dev.jarvis.android

import android.os.SystemClock
import java.security.MessageDigest
import java.util.UUID

/** Opaque approval issued only by the explicit sensitive-action confirmation UI callback. */
internal class SensitiveActionApprovalTicket private constructor(
    internal val token: String,
    internal val processSessionId: String
) {
    companion object {
        internal fun create(token: String, processSessionId: String) =
            SensitiveActionApprovalTicket(token, processSessionId)
    }
}

/** Opaque, one-shot proof scoped to one exact Broker challenge and task step. */
internal class BrokerChallengeApprovalProof private constructor(
    internal val token: String,
    internal val processSessionId: String
) {
    companion object {
        internal fun create(token: String, processSessionId: String) =
            BrokerChallengeApprovalProof(token, processSessionId)
    }
}

/**
 * Process-local approval registry for Broker challenges.
 *
 * This registry is deliberately separate from AI proposal approval and Usage Access consent.
 * Issue a ticket only from the positive confirmation callback; bind it only after the
 * coordinator has created the exact task and Broker challenge.
 */
internal class SensitiveActionApprovalRegistry(
    private val processSessionId: String,
    private val nowMillis: () -> Long = SystemClock::elapsedRealtime,
    private val tokenFactory: () -> String = { UUID.randomUUID().toString() },
    private val ticketTtlMillis: Long = 60_000L,
    private val proofTtlMillis: Long = 30_000L,
    private val maxPendingTickets: Int = 128,
    private val maxPendingProofs: Int = 128
) {
    private data class TicketRecord(
        val capabilityId: String,
        val argumentsDigest: String,
        val expiresAtMillis: Long
    )
    private data class ProofRecord(
        val challengeId: String,
        val taskId: String,
        val stepId: String,
        val capabilityId: String,
        val argumentsDigest: String,
        val expiresAtMillis: Long
    )

    private val tickets = linkedMapOf<String, TicketRecord>()
    private val proofs = linkedMapOf<String, ProofRecord>()

    init {
        require(processSessionId.isNotBlank())
        require(ticketTtlMillis > 0L && proofTtlMillis > 0L)
        require(maxPendingTickets > 0 && maxPendingProofs > 0)
    }

    @Synchronized
    fun issue(capabilityId: String, arguments: Map<String, String>): SensitiveActionApprovalTicket? {
        cleanupExpired()
        if (capabilityId.isBlank() || tickets.size >= maxPendingTickets) return null
        val token = uniqueToken() ?: return null
        tickets[token] = TicketRecord(
            capabilityId, digestArguments(arguments), safeExpiry(nowMillis(), ticketTtlMillis)
        )
        return SensitiveActionApprovalTicket.create(token, processSessionId)
    }

    /** Consumes the UI ticket even when any binding field mismatches. */
    @Synchronized
    fun bind(
        ticket: SensitiveActionApprovalTicket,
        challengeId: String,
        taskId: String,
        stepId: String,
        capabilityId: String,
        arguments: Map<String, String>
    ): BrokerChallengeApprovalProof? {
        cleanupExpired()
        if (ticket.processSessionId != processSessionId) return null
        val record = tickets.remove(ticket.token) ?: return null
        if (challengeId.isBlank() || taskId.isBlank() || stepId.isBlank() ||
            capabilityId.isBlank() || record.capabilityId != capabilityId ||
            record.argumentsDigest != digestArguments(arguments)
        ) return null
        if (proofs.size >= maxPendingProofs) return null
        val token = uniqueToken() ?: return null
        proofs[token] = ProofRecord(
            challengeId, taskId, stepId, capabilityId, record.argumentsDigest,
            safeExpiry(nowMillis(), proofTtlMillis)
        )
        return BrokerChallengeApprovalProof.create(token, processSessionId)
    }

    /** Validates and consumes the exact challenge proof once. */
    @Synchronized
    fun consume(
        proof: BrokerChallengeApprovalProof,
        challengeId: String,
        taskId: String,
        stepId: String,
        capabilityId: String,
        arguments: Map<String, String>
    ): Boolean {
        cleanupExpired()
        if (proof.processSessionId != processSessionId) return false
        val record = proofs.remove(proof.token) ?: return false
        return record.challengeId == challengeId &&
            record.taskId == taskId &&
            record.stepId == stepId &&
            record.capabilityId == capabilityId &&
            record.argumentsDigest == digestArguments(arguments)
    }

    @Synchronized
    fun revoke(ticket: SensitiveActionApprovalTicket) {
        if (ticket.processSessionId == processSessionId) tickets.remove(ticket.token)
    }

    @Synchronized
    fun revoke(proof: BrokerChallengeApprovalProof) {
        if (proof.processSessionId == processSessionId) proofs.remove(proof.token)
    }

    @Synchronized
    fun revokeChallenge(challengeId: String) {
        proofs.entries.removeAll { it.value.challengeId == challengeId }
    }

    @Synchronized
    fun revokeTask(taskId: String) {
        proofs.entries.removeAll { it.value.taskId == taskId }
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
        tickets.entries.removeAll { now >= it.value.expiresAtMillis }
        proofs.entries.removeAll { now >= it.value.expiresAtMillis }
    }

    private fun uniqueToken(): String? {
        repeat(8) {
            val candidate = tokenFactory()
            if (candidate.isNotBlank() && candidate !in tickets && candidate !in proofs) return candidate
        }
        return null
    }

    private fun safeExpiry(now: Long, ttl: Long): Long =
        if (now > Long.MAX_VALUE - ttl) Long.MAX_VALUE else now + ttl

    private fun digestArguments(arguments: Map<String, String>): String {
        val digest = MessageDigest.getInstance("SHA-256")
        fun update(value: String) {
            val bytes = value.toByteArray(Charsets.UTF_8)
            val length = bytes.size
            digest.update(byteArrayOf(
                (length ushr 24).toByte(), (length ushr 16).toByte(),
                (length ushr 8).toByte(), length.toByte()
            ))
            digest.update(bytes)
        }
        arguments.toSortedMap().forEach { (key, value) -> update(key); update(value) }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
