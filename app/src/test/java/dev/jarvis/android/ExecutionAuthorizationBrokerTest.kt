package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class ExecutionAuthorizationBrokerTest {
    private var now = 1_000L
    private lateinit var approvalRegistry: SensitiveActionApprovalRegistry
    private fun root(status: RootProbeStatus = RootProbeStatus.AVAILABLE, at: Long = now) =
        RootAccessProbeResult(status, at, if (status == RootProbeStatus.AVAILABLE) "uid=0" else "unavailable")
    private fun broker(
        ttl: Long = 100L,
        validator: (CapabilityRequest) -> CapabilityValidation = CapabilityRegistry::validate
    ): ExecutionAuthorizationBroker {
        approvalRegistry = SensitiveActionApprovalRegistry("broker-test", nowMillis = { now })
        return ExecutionAuthorizationBroker(
            { now }, ttl, 200L, validator,
            consumeSensitiveApproval = { proof, challengeId, req ->
                approvalRegistry.consume(
                    proof, challengeId, req.taskId, req.stepId, req.capabilityId, req.arguments
                )
            }
        )
    }

    private fun confirmWithApproval(
        broker: ExecutionAuthorizationBroker,
        challengeId: String,
        req: AuthorizationRequest,
        evidence: RootAccessProbeResult?
    ): AuthorizationResult {
        val ticket = approvalRegistry.issue(req.capabilityId, req.arguments)!!
        val proof = approvalRegistry.bind(
            ticket, challengeId, req.taskId, req.stepId, req.capabilityId, req.arguments
        )!!
        return broker.confirm(challengeId, proof, evidence)
    }

    private fun invalidProof() = BrokerChallengeApprovalProof.create("not-issued", "broker-test")

    private fun request(
        task: String = "task-1",
        step: String = "step-1",
        capability: String = "android.settings.open",
        args: Map<String, String> = emptyMap()
    ) = AuthorizationRequest(task, step, capability, args)

    @Test fun readOnlyCapabilityGetsShortLivedOneShotGrant() {
        val broker = broker()
        val grant = (broker.requestAuthorization(request(), null)
            as AuthorizationResult.Granted).grant
        assertTrue(grant.expiresAtMillis > now)
        assertTrue(broker.consume(grant.grantId, request(), null)
            is AuthorizationResult.Granted)
        assertEquals(
            AuthorizationResult.Reason.REPLAYED,
            (broker.consume(grant.grantId, request(), null)
                as AuthorizationResult.Denied).reason
        )
    }

    @Test fun rootCapabilityRequiresRootPreflightAndRechecksAtConsumption() {
        val broker = broker()
        val rootRequest = request(capability = "root.status")
        assertTrue(broker.requestAuthorization(rootRequest, null)
            is AuthorizationResult.RootPermissionRequired)
        assertTrue(broker.requestAuthorization(rootRequest, root(RootProbeStatus.NOT_ROOT))
            is AuthorizationResult.RootPermissionRequired)
        val grant = (broker.requestAuthorization(rootRequest, root())
            as AuthorizationResult.Granted).grant
        assertTrue(broker.consume(grant.grantId, rootRequest, root(RootProbeStatus.NOT_ROOT))
            is AuthorizationResult.RootPermissionRequired)
        assertTrue(broker.consume(grant.grantId, rootRequest, root())
            is AuthorizationResult.Granted)
    }


    @Test fun concurrentConsumersCannotBothConsumeTheSameGrant() {
        val broker = broker()
        val req = request()
        val grant = (broker.requestAuthorization(req, null)
            as AuthorizationResult.Granted).grant
        val ready = CountDownLatch(2)
        val start = CountDownLatch(1)
        val pool = Executors.newFixedThreadPool(2)
        try {
            val attempts = (1..2).map {
                pool.submit<AuthorizationResult> {
                    ready.countDown()
                    check(start.await(2, TimeUnit.SECONDS))
                    broker.consume(grant.grantId, req, null)
                }
            }
            assertTrue(ready.await(2, TimeUnit.SECONDS))
            start.countDown()
            val results = attempts.map { it.get(2, TimeUnit.SECONDS) }
            assertEquals(1, results.count { it is AuthorizationResult.Granted })
            assertEquals(1, results.count {
                it is AuthorizationResult.Denied &&
                    it.reason == AuthorizationResult.Reason.REPLAYED
            })
        } finally {
            pool.shutdownNow()
        }
    }

    @Test fun rejectsUnknownCapabilityAndInvalidContext() {
        val broker = broker()
        assertEquals(
            AuthorizationResult.Reason.UNKNOWN_OR_INVALID_CAPABILITY,
            (broker.requestAuthorization(request(capability = "shell.execute"), root())
                as AuthorizationResult.Denied).reason
        )
        assertEquals(
            AuthorizationResult.Reason.INVALID_CONTEXT,
            (broker.requestAuthorization(request(task = " "), root())
                as AuthorizationResult.Denied).reason
        )
    }

    @Test fun bindsGrantToTaskStepCapabilityAndArguments() {
        val broker = broker()
        val original = request(capability = "app.launch", args = mapOf("label" to "微信"))
        val grant = (broker.requestAuthorization(original, null)
            as AuthorizationResult.Granted).grant
        val altered = listOf(
            original.copy(taskId = "task-2"),
            original.copy(stepId = "step-2"),
            original.copy(arguments = mapOf("label" to "支付宝")),
            original.copy(capabilityId = "android.settings.open")
        )
        altered.forEach {
            assertEquals(
                AuthorizationResult.Reason.CONTEXT_MISMATCH,
                (broker.consume(grant.grantId, it, null)
                    as AuthorizationResult.Denied).reason
            )
        }
        assertTrue(broker.consume(grant.grantId, original, null)
            is AuthorizationResult.Granted)
    }

    @Test fun expiresGrantAtExactBoundary() {
        val broker = broker(ttl = 10L)
        val grant = (broker.requestAuthorization(request(), null)
            as AuthorizationResult.Granted).grant
        now = grant.expiresAtMillis
        assertEquals(
            AuthorizationResult.Reason.EXPIRED,
            (broker.consume(grant.grantId, request(), null)
                as AuthorizationResult.Denied).reason
        )
    }

    @Test fun doesNotConsumeGrantWhenContextOrRootPreflightFails() {
        val broker = broker()
        val rootRequest = request(capability = "root.status")
        val grant = (broker.requestAuthorization(rootRequest, root())
            as AuthorizationResult.Granted).grant
        assertTrue(broker.consume(grant.grantId, rootRequest.copy(stepId = "wrong"),
            root()) is AuthorizationResult.Denied)
        assertTrue(broker.consume(grant.grantId, rootRequest, root(RootProbeStatus.NOT_ROOT))
            is AuthorizationResult.RootPermissionRequired)
        assertTrue(broker.consume(grant.grantId, rootRequest, root())
            is AuthorizationResult.Granted)
    }
    @Test fun rejectsStaleOrFutureRootEvidence() {
        val broker = broker()
        val req = request(capability = "root.status")
        assertTrue(broker.requestAuthorization(req, root(at = now - 5_001L)) is AuthorizationResult.RootPermissionRequired)
        assertTrue(broker.requestAuthorization(req, root(at = now + 1L)) is AuthorizationResult.RootPermissionRequired)
        assertTrue(broker.requestAuthorization(req, root()) is AuthorizationResult.Granted)
    }

    private fun sensitiveValidator(request: CapabilityRequest): CapabilityValidation {
        val definition = CapabilityDefinition(
            id = "test.sensitive",
            route = CapabilityRoute.DEVICE_DIAGNOSTIC,
            risk = CapabilityRisk.SENSITIVE_ACTION
        )
        return if (request.capabilityId == definition.id && request.arguments.isEmpty()) {
            CapabilityValidation.Accepted(definition, emptyMap())
        } else CapabilityValidation.Rejected(CapabilityValidation.Reason.UNKNOWN_CAPABILITY)
    }

    @Test fun confirmationIsExplicitAndChallengeIsOneShot() {
        val broker = broker(validator = ::sensitiveValidator)
        val req = request(capability = "test.sensitive")
        val challenge = (broker.requestAuthorization(req, null)
            as AuthorizationResult.RequiresUserConfirmation).challengeId
        assertEquals(AuthorizationResult.Reason.APPROVAL_PROOF_INVALID,
            (broker.confirm(challenge, invalidProof(), null)
                as AuthorizationResult.Denied).reason)
        assertTrue(broker.confirm(challenge, invalidProof(), null) is AuthorizationResult.Denied)

        val next = (broker.requestAuthorization(req, null)
            as AuthorizationResult.RequiresUserConfirmation).challengeId
        assertTrue(confirmWithApproval(broker, next, req, null) is AuthorizationResult.Granted)
        assertTrue(broker.confirm(next, invalidProof(), null) is AuthorizationResult.Denied)
    }

    @Test fun cancelledChallengeCannotBeConfirmedAndReleasesCapacity() {
        val broker = broker(validator = ::sensitiveValidator)
        val first = request(capability = "test.sensitive")
        val challengeId = (broker.requestAuthorization(first, null)
            as AuthorizationResult.RequiresUserConfirmation).challengeId

        assertTrue(broker.cancelChallenge(challengeId))
        assertTrue(!broker.cancelChallenge(challengeId))
        assertTrue(broker.confirm(challengeId, invalidProof(), null) is AuthorizationResult.Denied)

        repeat(128) { index ->
            assertTrue(broker.requestAuthorization(
                request(task = "after-cancel-$index", capability = "test.sensitive"),
                null
            ) is AuthorizationResult.RequiresUserConfirmation)
        }
    }

    @Test fun expiredChallengesAreRejectedAtExactBoundary() {
        val broker = ExecutionAuthorizationBroker({ now }, 100L, 10L, ::sensitiveValidator)
        val req = request(capability = "test.sensitive")
        val id = (broker.requestAuthorization(req, null)
            as AuthorizationResult.RequiresUserConfirmation).challengeId
        now += 10L
        assertEquals(AuthorizationResult.Reason.EXPIRED,
            (broker.confirm(id, invalidProof(), null) as AuthorizationResult.Denied).reason)
    }

    @Test fun pendingChallengeCapacityRejectsWithoutEvictingLiveChallenges() {
        val broker = broker(validator = ::sensitiveValidator)
        repeat(128) { index ->
            assertTrue(broker.requestAuthorization(
                request(task = "task-$index", capability = "test.sensitive"),
                null
            ) is AuthorizationResult.RequiresUserConfirmation)
        }
        assertEquals(AuthorizationResult.Reason.CAPACITY_REACHED,
            (broker.requestAuthorization(request(task = "overflow", capability = "test.sensitive"),
                null) as AuthorizationResult.Denied).reason)
        now += 200L
        assertTrue(broker.requestAuthorization(request(task = "fresh", capability = "test.sensitive"),
            null) is AuthorizationResult.RequiresUserConfirmation)
    }

    @Test fun issuedGrantCapacityRejectsAndReclaimsExpiredGrants() {
        val validator: (CapabilityRequest) -> CapabilityValidation = { req ->
            val definition = CapabilityDefinition(
                req.capabilityId, CapabilityRoute.DEVICE_DIAGNOSTIC, CapabilityRisk.READ_ONLY
            )
            CapabilityValidation.Accepted(definition, req.arguments)
        }
        val broker = broker(validator = validator)
        repeat(256) { index ->
            assertTrue(broker.requestAuthorization(request(task = "task-$index"), null)
                is AuthorizationResult.Granted)
        }
        assertEquals(AuthorizationResult.Reason.CAPACITY_REACHED,
            (broker.requestAuthorization(request(task = "overflow"), null)
                as AuthorizationResult.Denied).reason)
        now += 100L
        assertTrue(broker.requestAuthorization(request(task = "fresh"), null)
            is AuthorizationResult.Granted)
    }

    @Test fun productionLogCaptureRequiresExplicitSensitiveActionConfirmation() {
        val broker = broker()
        val req = request(capability = "system.logcat.capture")
        val result = broker.requestAuthorization(req, root())
        assertTrue(result is AuthorizationResult.RequiresUserConfirmation)
        val challengeId = (result as AuthorizationResult.RequiresUserConfirmation).challengeId
        assertTrue(confirmWithApproval(broker, challengeId, req, root()) is AuthorizationResult.Granted)
    }

    private fun rootSensitiveValidator(request: CapabilityRequest): CapabilityValidation {
        val definition = CapabilityDefinition(
            id = "test.root.sensitive",
            route = CapabilityRoute.ROOT_READ_ONLY_DIAGNOSTIC,
            risk = CapabilityRisk.SENSITIVE_ACTION,
            requiresRoot = true
        )
        return if (request.capabilityId == definition.id && request.arguments.isEmpty()) {
            CapabilityValidation.Accepted(definition, emptyMap())
        } else CapabilityValidation.Rejected(CapabilityValidation.Reason.UNKNOWN_CAPABILITY)
    }

    @Test fun failedRootPreflightDoesNotConsumeSensitiveChallenge() {
        val broker = broker(validator = ::rootSensitiveValidator)
        val req = request(capability = "test.root.sensitive")
        val challenge = (broker.requestAuthorization(req, root())
            as AuthorizationResult.RequiresUserConfirmation).challengeId

        val ticket = approvalRegistry.issue(req.capabilityId, req.arguments)!!
        val proof = approvalRegistry.bind(ticket, challenge, req.taskId, req.stepId, req.capabilityId, req.arguments)!!
        assertTrue(broker.confirm(challenge, proof, root(RootProbeStatus.NOT_ROOT))
            is AuthorizationResult.RootPermissionRequired)
        assertTrue(broker.confirm(challenge, proof, root())
            is AuthorizationResult.Granted)
    }

}
