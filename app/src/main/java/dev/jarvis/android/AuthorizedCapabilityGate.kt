package dev.jarvis.android

/** Stable identity shared by task lifecycle and one-shot capability authorization. */
internal data class CapabilityAuthorizationContext(
    val taskId: String,
    val stepId: String,
    val capabilityId: String,
    val arguments: Map<String, String>
) {
    fun request() = AuthorizationRequest(taskId, stepId, capabilityId, arguments)
}

internal sealed class CapabilityAuthorizationDecision {
    data class Ready(val grant: AuthorizationGrant, val target: CapabilityExecutionTarget) :
        CapabilityAuthorizationDecision()
    data class RequiresConfirmation(val challengeId: String, val target: CapabilityExecutionTarget) :
        CapabilityAuthorizationDecision()
    data class RootPermissionRequired(val target: CapabilityExecutionTarget) :
        CapabilityAuthorizationDecision()
    data class Rejected(val reason: String) : CapabilityAuthorizationDecision()
}

/**
 * Composes canonical routing with the one-shot authorization broker.
 *
 * A Ready result from request() is not permission to execute. The caller must invoke
 * consume() with the same task/step/capability/arguments immediately before dispatch.
 */
internal class AuthorizedCapabilityGate(
    private val broker: ExecutionAuthorizationBroker = ExecutionAuthorizationBroker()
) {
    fun request(
        command: LocalTaskCommand.InvokeCapability,
        context: CapabilityAuthorizationContext,
        rootEvidence: RootAccessProbeResult?
    ): CapabilityAuthorizationDecision {
        if (context.capabilityId != command.definition.id ||
            context.arguments != command.arguments
        ) {
            return CapabilityAuthorizationDecision.Rejected("INVOCATION_CONTEXT_MISMATCH")
        }
        val target = when (val route = CapabilityExecutionRouter.resolve(command)) {
            is CapabilityRoutingResult.Ready -> route.target
            is CapabilityRoutingResult.Rejected ->
                return CapabilityAuthorizationDecision.Rejected(route.reason.name)
        }
        return when (val result = broker.requestAuthorization(context.request(), rootEvidence)) {
            is AuthorizationResult.Granted ->
                CapabilityAuthorizationDecision.Ready(result.grant, target)
            is AuthorizationResult.RequiresUserConfirmation ->
                CapabilityAuthorizationDecision.RequiresConfirmation(result.challengeId, target)
            AuthorizationResult.RootPermissionRequired ->
                CapabilityAuthorizationDecision.RootPermissionRequired(target)
            is AuthorizationResult.Denied ->
                CapabilityAuthorizationDecision.Rejected(result.reason.name)
        }
    }

    fun confirm(
        challengeId: String,
        approvalProof: BrokerChallengeApprovalProof,
        rootEvidence: RootAccessProbeResult?
    ): AuthorizationResult = broker.confirm(challengeId, approvalProof, rootEvidence)

    /** Revokes a challenge when the owning coordinator abandons its task. */
    fun cancelChallenge(challengeId: String): Boolean =
        broker.cancelChallenge(challengeId)

    /** Consumes a matching grant exactly once and returns the already-canonical target. */
    fun consume(
        command: LocalTaskCommand.InvokeCapability,
        context: CapabilityAuthorizationContext,
        grantId: String,
        rootEvidence: RootAccessProbeResult?
    ): CapabilityAuthorizationDecision {
        if (context.capabilityId != command.definition.id ||
            context.arguments != command.arguments
        ) {
            return CapabilityAuthorizationDecision.Rejected("INVOCATION_CONTEXT_MISMATCH")
        }
        val target = when (val route = CapabilityExecutionRouter.resolve(command)) {
            is CapabilityRoutingResult.Ready -> route.target
            is CapabilityRoutingResult.Rejected ->
                return CapabilityAuthorizationDecision.Rejected(route.reason.name)
        }
        return when (val result = broker.consume(grantId, context.request(), rootEvidence)) {
            is AuthorizationResult.Granted -> CapabilityAuthorizationDecision.Ready(result.grant, target)
            AuthorizationResult.RootPermissionRequired ->
                CapabilityAuthorizationDecision.RootPermissionRequired(target)
            is AuthorizationResult.RequiresUserConfirmation ->
                CapabilityAuthorizationDecision.Rejected("UNEXPECTED_CONFIRMATION")
            is AuthorizationResult.Denied ->
                CapabilityAuthorizationDecision.Rejected(result.reason.name)
        }
    }
}
