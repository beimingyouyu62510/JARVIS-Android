package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthorizedCapabilityGateTest {
    private var now = 10_000L
    private fun root(status: RootProbeStatus = RootProbeStatus.AVAILABLE) =
        RootAccessProbeResult(status, now, "test")
    private fun gate() = AuthorizedCapabilityGate(
        ExecutionAuthorizationBroker(nowMillis = { now })
    )

    private fun command(id: String = "app.launch", args: Map<String, String> = mapOf("label" to "微信")): LocalTaskCommand.InvokeCapability {
        val accepted = CapabilityRegistry.validate(CapabilityRequest(id, args)) as CapabilityValidation.Accepted
        return LocalTaskCommand.InvokeCapability(accepted.definition, accepted.arguments)
    }

    private fun context(id: String = "app.launch", args: Map<String, String> = mapOf("label" to "微信")) =
        CapabilityAuthorizationContext("task-1", "step-1", id, args)

    @Test fun readOnlyInvocationMustConsumeMatchingGrantBeforeDispatch() {
        val gate = gate()
        val command = command()
        val context = context()
        val requested = gate.request(command, context, null) as CapabilityAuthorizationDecision.Ready
        assertTrue(gate.consume(command, context, requested.grant.grantId, null)
            is CapabilityAuthorizationDecision.Ready)
        val replay = gate.consume(command, context, requested.grant.grantId, null)
            as CapabilityAuthorizationDecision.Rejected
        assertEquals("REPLAYED", replay.reason)
    }

    @Test fun mismatchedContextCannotObtainOrConsumeGrant() {
        val gate = gate()
        val command = command()
        val mismatched = context().copy(taskId = "task-other")
        val requested = gate.request(command, mismatched, null) as CapabilityAuthorizationDecision.Ready
        assertEquals("CONTEXT_MISMATCH",
            (gate.consume(command, context(), requested.grant.grantId, null)
                as CapabilityAuthorizationDecision.Rejected).reason)
        assertTrue(gate.consume(command, mismatched, requested.grant.grantId, null)
            is CapabilityAuthorizationDecision.Ready)
        assertEquals("REPLAYED",
            (gate.consume(command, context(), requested.grant.grantId, null)
                as CapabilityAuthorizationDecision.Rejected).reason)
    }

    @Test fun rootCapabilityRequiresFreshEvidenceAtRequestAndConsumption() {
        val gate = gate()
        val rootCommand = command("root.status", emptyMap())
        val rootContext = context("root.status", emptyMap())
        assertTrue(gate.request(rootCommand, rootContext, null)
            is CapabilityAuthorizationDecision.RootPermissionRequired)
        val requested = gate.request(rootCommand, rootContext, root()) as CapabilityAuthorizationDecision.Ready
        assertTrue(gate.consume(rootCommand, rootContext, requested.grant.grantId,
            root(RootProbeStatus.NOT_ROOT)) is CapabilityAuthorizationDecision.RootPermissionRequired)
        assertTrue(gate.consume(rootCommand, rootContext, requested.grant.grantId, root())
            is CapabilityAuthorizationDecision.Ready)
    }

    @Test fun sensitiveLogCaptureRequiresOperationBoundApprovalProof() {
        val registry = SensitiveActionApprovalRegistry("gate-test", nowMillis = { now })
        val broker = ExecutionAuthorizationBroker(
            nowMillis = { now },
            consumeSensitiveApproval = { proof, challengeId, request ->
                registry.consume(proof, challengeId, request.taskId, request.stepId, request.capabilityId, request.arguments)
            }
        )
        val gate = AuthorizedCapabilityGate(broker)
        val logCommand = command("system.logcat.capture", emptyMap())
        val logContext = context("system.logcat.capture", emptyMap())
        val pending = gate.request(logCommand, logContext, root())
            as CapabilityAuthorizationDecision.RequiresConfirmation
        val ticket = registry.issue(logCommand.definition.id, logCommand.arguments)!!
        val proof = registry.bind(ticket, pending.challengeId, logContext.taskId, logContext.stepId,
            logContext.capabilityId, logContext.arguments)!!
        assertTrue(gate.confirm(pending.challengeId, proof, root()) is AuthorizationResult.Granted)
    }
}
