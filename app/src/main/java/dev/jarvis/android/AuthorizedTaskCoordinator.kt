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
    private val gate: AuthorizedCapabilityGate,
    private val approvalRegistry: AiProposalApprovalRegistry? = null,
    private val sensitiveApprovalRegistry: SensitiveActionApprovalRegistry? = null
) {
    fun createAndAuthorize(
        command: LocalTaskCommand.InvokeCapability,
        capabilityId: String,
        aiProposalApproval: AiProposalApprovalContext? = null
    ): AuthorizedTaskStartResult {
        val task = try {
            lifecycle.createForAuthorization(capabilityId)
        } catch (e: Exception) {
            aiProposalApproval?.let { approvalRegistry?.revoke(it.ticket) }
            return AuthorizedTaskStartResult.Rejected(null, e.javaClass.simpleName)
        }
        val proof = if (aiProposalApproval == null) {
            null
        } else {
            val registry = approvalRegistry
            if (registry == null) {
                lifecycle.cancel(task.taskId)
                return AuthorizedTaskStartResult.Rejected(task.taskId, "AI_APPROVAL_REGISTRY_UNAVAILABLE")
            }
            registry.bind(
                ticket = aiProposalApproval.ticket,
                requestId = aiProposalApproval.requestId,
                taskId = task.taskId,
                stepId = "step-1",
                capabilityId = command.definition.id,
                arguments = command.arguments
            ) ?: run {
                lifecycle.cancel(task.taskId)
                return AuthorizedTaskStartResult.Rejected(task.taskId, "AI_APPROVAL_INVALID")
            }
        }
        return authorizeExisting(
            task.taskId, command, null, null, null, approvalProof = proof
        )
    }

    fun authorizeExisting(
        taskId: String,
        command: LocalTaskCommand.InvokeCapability,
        requestEvidence: RootAccessProbeResult?,
        confirmationEvidence: RootAccessProbeResult?,
        consumeEvidence: RootAccessProbeResult?,
        approvalProof: TaskBoundApprovalProof? = null,
        sensitiveActionTicket: SensitiveActionApprovalTicket? = null
    ): AuthorizedTaskStartResult {
        val proposalApproved = if (approvalProof == null) {
            false
        } else {
            approvalRegistry?.consume(
                approvalProof,
                taskId = taskId,
                stepId = "step-1",
                capabilityId = command.definition.id,
                arguments = command.arguments
            ) == true
        }
        if (approvalProof != null && !proposalApproved) {
            sensitiveActionTicket?.let { sensitiveApprovalRegistry?.revoke(it) }
            return reject(taskId, "AI_APPROVAL_INVALID")
        }
        val task = lifecycle.get(taskId)
            ?: run {
                sensitiveActionTicket?.let { sensitiveApprovalRegistry?.revoke(it) }
                return AuthorizedTaskStartResult.Rejected(taskId, "UNKNOWN_TASK")
            }
        if (task.state != TaskState.VALIDATING) {
            sensitiveActionTicket?.let { sensitiveApprovalRegistry?.revoke(it) }
            return AuthorizedTaskStartResult.Rejected(taskId, "TASK_NOT_VALIDATING")
        }
        if (task.capabilityId != command.definition.id) {
            sensitiveActionTicket?.let { sensitiveApprovalRegistry?.revoke(it) }
            return reject(taskId, "TASK_CAPABILITY_MISMATCH")
        }
        val context = CapabilityAuthorizationContext(
            taskId = taskId,
            stepId = "step-1",
            capabilityId = command.definition.id,
            arguments = command.arguments
        )
        var sensitiveActionApproved = false
        var activeChallengeId: String? = null
        try {
            val requested = gate.request(command, context, requestEvidence)
            val grant = when (requested) {
                is CapabilityAuthorizationDecision.Ready -> requested.grant
                is CapabilityAuthorizationDecision.RequiresConfirmation -> {
                    activeChallengeId = requested.challengeId
                    val registry = sensitiveApprovalRegistry
                    val ticket = sensitiveActionTicket
                    if (registry == null || ticket == null) {
                        ticket?.let { registry?.revoke(it) }
                        gate.cancelChallenge(requested.challengeId)
                        return reject(taskId, "EXPLICIT_CONFIRMATION_REQUIRED")
                    }
                    val proof = registry.bind(
                        ticket = ticket,
                        challengeId = requested.challengeId,
                        taskId = taskId,
                        stepId = context.stepId,
                        capabilityId = context.capabilityId,
                        arguments = context.arguments
                    )
                    if (proof == null) {
                        gate.cancelChallenge(requested.challengeId)
                        registry.revokeChallenge(requested.challengeId)
                        return reject(taskId, "SENSITIVE_ACTION_APPROVAL_INVALID")
                    }
                    when (val confirmed = gate.confirm(
                        requested.challengeId, proof, confirmationEvidence
                    )) {
                        is AuthorizationResult.Granted -> {
                            sensitiveActionApproved = true
                            activeChallengeId = null
                            confirmed.grant
                        }
                        AuthorizationResult.RootPermissionRequired -> {
                            gate.cancelChallenge(requested.challengeId)
                            activeChallengeId = null
                            registry.revokeChallenge(requested.challengeId)
                            return reject(taskId, "ROOT_PERMISSION_REQUIRED")
                        }
                        is AuthorizationResult.Denied -> {
                            gate.cancelChallenge(requested.challengeId)
                            activeChallengeId = null
                            registry.revokeChallenge(requested.challengeId)
                            return reject(taskId, confirmed.reason.name)
                        }
                        is AuthorizationResult.RequiresUserConfirmation -> {
                            gate.cancelChallenge(requested.challengeId)
                            activeChallengeId = null
                            registry.revokeChallenge(requested.challengeId)
                            return reject(taskId, "UNEXPECTED_CONFIRMATION")
                        }
                    }
                }
                is CapabilityAuthorizationDecision.RootPermissionRequired -> {
                    sensitiveActionTicket?.let { sensitiveApprovalRegistry?.revoke(it) }
                    return reject(taskId, "ROOT_PERMISSION_REQUIRED")
                }
                is CapabilityAuthorizationDecision.Rejected -> {
                    sensitiveActionTicket?.let { sensitiveApprovalRegistry?.revoke(it) }
                    return reject(taskId, requested.reason)
                }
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
                    userApproved = proposalApproved || sensitiveActionApproved,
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
            activeChallengeId?.let { challengeId ->
                gate.cancelChallenge(challengeId)
                sensitiveApprovalRegistry?.revokeChallenge(challengeId)
            }
            sensitiveActionTicket?.let { sensitiveApprovalRegistry?.revoke(it) }
            return reject(taskId, e.javaClass.simpleName)
        }
    }

    private fun reject(taskId: String, reason: String): AuthorizedTaskStartResult.Rejected {
        sensitiveApprovalRegistry?.revokeTask(taskId)
        if (lifecycle.get(taskId)?.state == TaskState.VALIDATING) {
            lifecycle.cancel(taskId)
        }
        return AuthorizedTaskStartResult.Rejected(taskId, reason)
    }
}
