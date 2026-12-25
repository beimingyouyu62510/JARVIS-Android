package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SensitiveActionApprovalRegistryTest {
    private var now = 1_000L
    private fun registry(
        session: String = "session-a",
        ticketTtl: Long = 100L,
        proofTtl: Long = 50L,
        maxTickets: Int = 8,
        maxProofs: Int = 8
    ) = SensitiveActionApprovalRegistry(
        processSessionId = session,
        nowMillis = { now },
        ticketTtlMillis = ticketTtl,
        proofTtlMillis = proofTtl,
        maxPendingTickets = maxTickets,
        maxPendingProofs = maxProofs
    )

    private val args = mapOf("target" to "logcat", "limit" to "500")

    private fun bind(
        registry: SensitiveActionApprovalRegistry,
        ticket: SensitiveActionApprovalTicket
    ) = registry.bind(ticket, "challenge-1", "task-1", "step-1", "system.logcat.capture", args)

    @Test fun bindsAndConsumesExactChallengeOnce() {
        val registry = registry()
        val ticket = assertNotNullTicket(registry.issue("system.logcat.capture", args))
        val proof = assertNotNullProof(bind(registry, ticket))
        assertTrue(registry.consume(proof, "challenge-1", "task-1", "step-1", "system.logcat.capture", args))
        assertFalse(registry.consume(proof, "challenge-1", "task-1", "step-1", "system.logcat.capture", args))
    }

    @Test fun rejectsChallengeTaskStepCapabilityAndArgumentMismatch() {
        val mismatches = listOf<(SensitiveActionApprovalRegistry, BrokerChallengeApprovalProof) -> Boolean>(
            { r, p -> r.consume(p, "challenge-other", "task-1", "step-1", "system.logcat.capture", args) },
            { r, p -> r.consume(p, "challenge-1", "task-other", "step-1", "system.logcat.capture", args) },
            { r, p -> r.consume(p, "challenge-1", "task-1", "step-other", "system.logcat.capture", args) },
            { r, p -> r.consume(p, "challenge-1", "task-1", "step-1", "other.capability", args) },
            { r, p -> r.consume(p, "challenge-1", "task-1", "step-1", "system.logcat.capture", args + ("limit" to "100")) }
        )
        mismatches.forEachIndexed { index, attempt ->
            val r = registry()
            val ticket = assertNotNullTicket(r.issue("system.logcat.capture", args))
            val proof = assertNotNullProof(bind(r, ticket))
            assertFalse("mismatch $index must fail", attempt(r, proof))
            assertEquals(0, r.pendingProofCountForTest())
        }
    }

    @Test fun mismatchedTicketBindingConsumesTicketAndFailsClosed() {
        val registry = registry()
        val ticket = assertNotNullTicket(registry.issue("system.logcat.capture", args))
        assertNull(registry.bind(ticket, "challenge-1", "task-1", "step-1", "other.capability", args))
        assertEquals(0, registry.pendingTicketCountForTest())
        assertNull(bind(registry, ticket))
    }

    @Test fun expiredTicketAndProofAreRejectedAtBoundary() {
        val ticketRegistry = registry(ticketTtl = 10L)
        val ticket = assertNotNullTicket(ticketRegistry.issue("system.logcat.capture", args))
        now += 10L
        assertNull(bind(ticketRegistry, ticket))

        val proofRegistry = registry(proofTtl = 10L)
        val freshTicket = assertNotNullTicket(proofRegistry.issue("system.logcat.capture", args))
        val proof = assertNotNullProof(bind(proofRegistry, freshTicket))
        now += 10L
        assertFalse(proofRegistry.consume(proof, "challenge-1", "task-1", "step-1", "system.logcat.capture", args))
    }

    @Test fun processSessionIsolationRejectsTicketAndProof() {
        val first = registry(session = "process-one")
        val ticket = assertNotNullTicket(first.issue("system.logcat.capture", args))
        val proof = assertNotNullProof(bind(first, ticket))
        val second = registry(session = "process-two")
        assertFalse(second.consume(proof, "challenge-1", "task-1", "step-1", "system.logcat.capture", args))
        assertNull(second.bind(ticket, "challenge-1", "task-1", "step-1", "system.logcat.capture", args))
    }

    @Test fun revocationRemovesTicketAndProof() {
        val registry = registry()
        val ticket = assertNotNullTicket(registry.issue("system.logcat.capture", args))
        registry.revoke(ticket)
        assertNull(bind(registry, ticket))

        val nextTicket = assertNotNullTicket(registry.issue("system.logcat.capture", args))
        val proof = assertNotNullProof(bind(registry, nextTicket))
        registry.revoke(proof)
        assertFalse(registry.consume(proof, "challenge-1", "task-1", "step-1", "system.logcat.capture", args))
    }

    @Test fun challengeAndTaskRevocationInvalidateBoundProofs() {
        val byChallenge = registry()
        val ticketA = assertNotNullTicket(byChallenge.issue("system.logcat.capture", args))
        val proofA = assertNotNullProof(bind(byChallenge, ticketA))
        byChallenge.revokeChallenge("challenge-1")
        assertFalse(byChallenge.consume(proofA, "challenge-1", "task-1", "step-1", "system.logcat.capture", args))

        val byTask = registry()
        val ticketB = assertNotNullTicket(byTask.issue("system.logcat.capture", args))
        val proofB = assertNotNullProof(bind(byTask, ticketB))
        byTask.revokeTask("task-1")
        assertFalse(byTask.consume(proofB, "challenge-1", "task-1", "step-1", "system.logcat.capture", args))
    }

    @Test fun boundedCapacityFailsClosedAndExpiredEntriesAreReclaimed() {
        val registry = registry(maxTickets = 1)
        assertNotNullTicket(registry.issue("system.logcat.capture", args))
        assertNull(registry.issue("system.logcat.capture", args))
        now += 100L
        assertNotNullTicket(registry.issue("system.logcat.capture", args))
    }

    @Test fun canonicalArgumentDigestIgnoresMapIterationOrder() {
        val registry = registry()
        val ticket = assertNotNullTicket(registry.issue("system.logcat.capture", linkedMapOf("a" to "1", "b" to "2")))
        val proof = registry.bind(ticket, "challenge-1", "task-1", "step-1", "system.logcat.capture",
            linkedMapOf("b" to "2", "a" to "1"))
        assertNotNullProof(proof)
    }

    private fun assertNotNullTicket(value: SensitiveActionApprovalTicket?): SensitiveActionApprovalTicket {
        assertNotNull(value)
        return value!!
    }

    private fun assertNotNullProof(value: BrokerChallengeApprovalProof?): BrokerChallengeApprovalProof {
        assertNotNull(value)
        return value!!
    }
}
