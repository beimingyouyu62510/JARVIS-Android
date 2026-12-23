package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExecutionAuthorizationBrokerTest {
    private var now = 1_000L
    private fun broker(
        ttl: Long = 100L,
        validator: (CapabilityRequest) -> CapabilityValidation = CapabilityRegistry::validate
    ) = ExecutionAuthorizationBroker({ now }, ttl, 200L, validator)

    private fun request(
        task: String = "task-1",
        step: String = "step-1",
        capability: String = "android.settings.open",
        args: Map<String, String> = emptyMap()
    ) = AuthorizationRequest(task, step, capability, args)

    @Test fun readOnlyCapabilityGetsShortLivedOneShotGrant() {
        val broker = broker()
        val grant = (broker.requestAuthorization(request(), RootAccessState.UNKNOWN)
            as AuthorizationResult.Granted).grant
        assertTrue(grant.expiresAtMillis > now)
        assertTrue(broker.consume(grant.grantId, request(), RootAccessState.UNKNOWN)
            is AuthorizationResult.Granted)
        assertEquals(
            AuthorizationResult.Reason.REPLAYED,
            (broker.consume(grant.grantId, request(), RootAccessState.UNKNOWN)
                as AuthorizationResult.Denied).reason
        )
    }

    @Test fun rootCapabilityRequiresRootPreflightAndRechecksAtConsumption() {
        val broker = broker()
        val rootRequest = request(capability = "root.status")
        assertTrue(broker.requestAuthorization(rootRequest, RootAccessState.UNKNOWN)
            is AuthorizationResult.RootPermissionRequired)
        assertTrue(broker.requestAuthorization(rootRequest, RootAccessState.DENIED)
            is AuthorizationResult.RootPermissionRequired)
        val grant = (broker.requestAuthorization(rootRequest, RootAccessState.GRANTED)
            as AuthorizationResult.Granted).grant
        assertTrue(broker.consume(grant.grantId, rootRequest, RootAccessState.DENIED)
            is AuthorizationResult.RootPermissionRequired)
        assertTrue(broker.consume(grant.grantId, rootRequest, RootAccessState.GRANTED)
            is AuthorizationResult.Granted)
    }

    @Test fun rejectsUnknownCapabilityAndInvalidContext() {
        val broker = broker()
        assertEquals(
            AuthorizationResult.Reason.UNKNOWN_OR_INVALID_CAPABILITY,
            (broker.requestAuthorization(request(capability = "shell.execute"), RootAccessState.GRANTED)
                as AuthorizationResult.Denied).reason
        )
        assertEquals(
            AuthorizationResult.Reason.INVALID_CONTEXT,
            (broker.requestAuthorization(request(task = " "), RootAccessState.GRANTED)
                as AuthorizationResult.Denied).reason
        )
    }

    @Test fun bindsGrantToTaskStepCapabilityAndArguments() {
        val broker = broker()
        val original = request(capability = "app.launch", args = mapOf("label" to "微信"))
        val grant = (broker.requestAuthorization(original, RootAccessState.UNKNOWN)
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
                (broker.consume(grant.grantId, it, RootAccessState.UNKNOWN)
                    as AuthorizationResult.Denied).reason
            )
        }
        assertTrue(broker.consume(grant.grantId, original, RootAccessState.UNKNOWN)
            is AuthorizationResult.Granted)
    }

    @Test fun expiresGrantAtExactBoundary() {
        val broker = broker(ttl = 10L)
        val grant = (broker.requestAuthorization(request(), RootAccessState.UNKNOWN)
            as AuthorizationResult.Granted).grant
        now = grant.expiresAtMillis
        assertEquals(
            AuthorizationResult.Reason.EXPIRED,
            (broker.consume(grant.grantId, request(), RootAccessState.UNKNOWN)
                as AuthorizationResult.Denied).reason
        )
    }

    @Test fun doesNotConsumeGrantWhenContextOrRootPreflightFails() {
        val broker = broker()
        val rootRequest = request(capability = "root.status")
        val grant = (broker.requestAuthorization(rootRequest, RootAccessState.GRANTED)
            as AuthorizationResult.Granted).grant
        assertTrue(broker.consume(grant.grantId, rootRequest.copy(stepId = "wrong"),
            RootAccessState.GRANTED) is AuthorizationResult.Denied)
        assertTrue(broker.consume(grant.grantId, rootRequest, RootAccessState.DENIED)
            is AuthorizationResult.RootPermissionRequired)
        assertTrue(broker.consume(grant.grantId, rootRequest, RootAccessState.GRANTED)
            is AuthorizationResult.Granted)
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
        val challenge = (broker.requestAuthorization(req, RootAccessState.UNKNOWN)
            as AuthorizationResult.RequiresUserConfirmation).challengeId
        assertEquals(AuthorizationResult.Reason.USER_DECLINED,
            (broker.confirm(challenge, false, RootAccessState.UNKNOWN)
                as AuthorizationResult.Denied).reason)
        assertTrue(broker.confirm(challenge, true, RootAccessState.UNKNOWN) is AuthorizationResult.Denied)

        val next = (broker.requestAuthorization(req, RootAccessState.UNKNOWN)
            as AuthorizationResult.RequiresUserConfirmation).challengeId
        assertTrue(broker.confirm(next, true, RootAccessState.UNKNOWN) is AuthorizationResult.Granted)
        assertTrue(broker.confirm(next, true, RootAccessState.UNKNOWN) is AuthorizationResult.Denied)
    }

    @Test fun expiredChallengesAreRejectedAtExactBoundary() {
        val broker = ExecutionAuthorizationBroker({ now }, 100L, 10L, ::sensitiveValidator)
        val req = request(capability = "test.sensitive")
        val id = (broker.requestAuthorization(req, RootAccessState.UNKNOWN)
            as AuthorizationResult.RequiresUserConfirmation).challengeId
        now += 10L
        assertEquals(AuthorizationResult.Reason.EXPIRED,
            (broker.confirm(id, true, RootAccessState.UNKNOWN) as AuthorizationResult.Denied).reason)
    }

    @Test fun pendingChallengeCapacityRejectsWithoutEvictingLiveChallenges() {
        val broker = broker(validator = ::sensitiveValidator)
        repeat(128) { index ->
            assertTrue(broker.requestAuthorization(
                request(task = "task-$index", capability = "test.sensitive"),
                RootAccessState.UNKNOWN
            ) is AuthorizationResult.RequiresUserConfirmation)
        }
        assertEquals(AuthorizationResult.Reason.CAPACITY_REACHED,
            (broker.requestAuthorization(request(task = "overflow", capability = "test.sensitive"),
                RootAccessState.UNKNOWN) as AuthorizationResult.Denied).reason)
        now += 200L
        assertTrue(broker.requestAuthorization(request(task = "fresh", capability = "test.sensitive"),
            RootAccessState.UNKNOWN) is AuthorizationResult.RequiresUserConfirmation)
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
            assertTrue(broker.requestAuthorization(request(task = "task-$index"), RootAccessState.UNKNOWN)
                is AuthorizationResult.Granted)
        }
        assertEquals(AuthorizationResult.Reason.CAPACITY_REACHED,
            (broker.requestAuthorization(request(task = "overflow"), RootAccessState.UNKNOWN)
                as AuthorizationResult.Denied).reason)
        now += 100L
        assertTrue(broker.requestAuthorization(request(task = "fresh"), RootAccessState.UNKNOWN)
            is AuthorizationResult.Granted)
    }

}
