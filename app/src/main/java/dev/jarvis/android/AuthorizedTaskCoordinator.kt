package dev.jarvis.android

/**
 * Coordinates the app-side authorization boundary for one capability task.
 * Platform side effects remain in the caller and may begin only after Authorized.
 * Root evidence is supplied by the caller so probes stay on a worker thread.
 */
internal sealed class AuthorizedTaskStartResult {
    data class Authorized(
        val task: ManagedTask,
        val target: CapabilityExecutionTarget,
        val invocation: AuthorizedExecutionHandle
    ) : AuthorizedTaskStartResult()

    data class Rejected(
        val taskId: String?,
        val reason: String
    ) : AuthorizedTaskStartResult()
}

internal class AuthorizedTaskCoordinator(
    private val lifecycle: TaskLifecycleCoordinator,
    private val gate: AuthorizedCapabilityGate
) {
    fun createAndAuthorize(
        command: LocalTaskCommand.InvokeCapability,
        capabilityId: String
    ): AuthorizedTaskStartResult {
        val task = try {
            lifecycle.createForAuthorization(capabilityId)
        } catch (e: Exception) {
            return AuthorizedTaskStartResult.Rejected(null, e.javaClass.simpleName)
        }
        return authorizeExisting(task.taskId, command, null, null, null, false)
    }

    fun authorizeExisting(
        taskId: String,
        command: LocalTaskCommand.InvokeCapability,
        requestEvidence: RootAccessProbeResult?,
        confirmationEvidence: RootAccessProbeResult?,
        consumeEvidence: RootAccessProbeResult?,
        approveSensitiveAction: Boolean
    ): AuthorizedTaskStartResult {
        val task = lifecycle.get(taskId)
            ?: return AuthorizedTaskStartResult.Rejected(taskId, "UNKNOWN_TASK")
        if (task.state != TaskState.VALIDATING) {
            return AuthorizedTaskStartResult.Rejected(taskId, "TASK_NOT_VALIDATING")
        }
        if (task.capabilityId != command.definition.id) {
            return reject(taskId, "TASK_CAPABILITY_MISMATCH")
        }
        val context = CapabilityAuthorizationContext(
            taskId = taskId,
            stepId = "step-1",
            capabilityId = command.definition.id,
            arguments = command.arguments
        )
        try {
            val requested = gate.request(command, context, requestEvidence)
            val grant = when (requested) {
                is CapabilityAuthorizationDecision.Ready -> requested.grant
                is CapabilityAuthorizationDecision.RequiresConfirmation -> {
                    if (!approveSensitiveAction) {
                        gate.cancelChallenge(requested.challengeId)
                        return reject(taskId, "EXPLICIT_CONFIRMATION_REQUIRED")
                    }
                    when (val confirmed = gate.confirm(
                        requested.challengeId, true, confirmationEvidence
                    )) {
                        is AuthorizationResult.Granted -> confirmed.grant
                        AuthorizationResult.RootPermissionRequired -> {
                            gate.cancelChallenge(requested.challengeId)
                            return reject(taskId, "ROOT_PERMISSION_REQUIRED")
                        }
                        is AuthorizationResult.Denied -> {
                            gate.cancelChallenge(requested.challengeId)
                            return reject(taskId, confirmed.reason.name)
                        }
                        is AuthorizationResult.RequiresUserConfirmation -> {
                            gate.cancelChallenge(requested.challengeId)
                            return reject(taskId, "UNEXPECTED_CONFIRMATION")
                        }
                    }
                }
                is CapabilityAuthorizationDecision.RootPermissionRequired ->
                    return reject(taskId, "ROOT_PERMISSION_REQUIRED")
                is CapabilityAuthorizationDecision.Rejected ->
                    return reject(taskId, requested.reason)
            }

            val consumed = gate.consume(command, context, grant.grantId, consumeEvidence)
            if (consumed !is CapabilityAuthorizationDecision.Ready) {
                val reason = when (consumed) {
                    is CapabilityAuthorizationDecision.Rejected -> consumed.reason
                    is CapabilityAuthorizationDecision.RootPermissionRequired -> "ROOT_PERMISSION_REQUIRED"
                    else -> "GRANT_CONSUMPTION_FAILED"
                }
                return reject(taskId, reason)
            }
            val canonicalDefinition = CapabilityRegistry.find(command.definition.id)
                ?: return reject(taskId, "UNKNOWN_CAPABILITY")
            val policyDecision = ExecutionPolicy.decide(
                ExecutionContext(
                    risk = canonicalDefinition.risk,
                    confidence = command.intentConfidence,
                    capabilityAvailable = true,
                    permissionGranted = true,
                    userApproved = approveSensitiveAction,
                    destructiveActionsEnabled = false
                )
            )
            if (policyDecision != ExecutionDecision.EXECUTE) {
                lifecycle.applyExecutionDecision(taskId, policyDecision)
                return AuthorizedTaskStartResult.Rejected(
                    taskId,
                    "EXECUTION_POLICY_${policyDecision.name}"
                )
            }
            val running = lifecycle.beginAuthorizedExecution(taskId)
            val identity = running.executionIdentity
                ?: throw IllegalStateException("Authorized task has no execution identity")
            val invocation = AuthorizedExecutionHandle.issue(identity, canonicalDefinition.route)
            return AuthorizedTaskStartResult.Authorized(running, consumed.target, invocation)
        } catch (e: Exception) {
            return reject(taskId, e.javaClass.simpleName)
        }
    }

    private fun reject(taskId: String, reason: String): AuthorizedTaskStartResult.Rejected {
        if (lifecycle.get(taskId)?.state == TaskState.VALIDATING) {
            lifecycle.cancel(taskId)
        }
        return AuthorizedTaskStartResult.Rejected(taskId, reason)
    }
}
