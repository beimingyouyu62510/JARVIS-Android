package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthorizedTaskCoordinatorTest {
    private var now = 10_000L

    private fun root(at: Long = now, status: RootProbeStatus = RootProbeStatus.AVAILABLE) =
        RootAccessProbeResult(status, at, "test")

    private fun setup(): Triple<TaskLifecycleCoordinator, AuthorizedTaskCoordinator, SensitiveActionApprovalRegistry> {
        val lifecycle = TaskLifecycleCoordinator(nowMillis = { now })
        val registry = SensitiveActionApprovalRegistry("coordinator-test", nowMillis = { now })
        val broker = ExecutionAuthorizationBroker(
            nowMillis = { now },
            consumeSensitiveApproval = { proof, challengeId, request ->
                registry.consume(proof, challengeId, request.taskId, request.stepId, request.capabilityId, request.arguments)
            }
        )
        val gate = AuthorizedCapabilityGate(broker)
        return Triple(lifecycle, AuthorizedTaskCoordinator(lifecycle, gate, null, registry), registry)
    }

    private fun command(id: String, args: Map<String, String> = emptyMap()): LocalTaskCommand.InvokeCapability {
        val accepted = CapabilityRegistry.validate(CapabilityRequest(id, args))
            as CapabilityValidation.Accepted
        return LocalTaskCommand.InvokeCapability(accepted.definition, accepted.arguments, intentConfidence = 95)
    }

    @Test fun androidIntentTaskEntersRunningOnlyAfterGrantConsumption() {
        val (_, coordinator, _) = setup()
        val result = coordinator.createAndAuthorize(
            command("android.settings.open"), "android.settings.open"
        ) as AuthorizedTaskStartResult.Authorized

        assertEquals(TaskState.RUNNING, result.task.state)
        assertEquals("task-", result.task.taskId.substring(0, 5))
        assertEquals(result.task.executionIdentity, result.invocation.identity)
        assertEquals(result.task.capabilityId, result.invocation.identity.capabilityId)
    }

    @Test fun taskCapabilityMismatchIsRejectedAndCancelled() {
        val (lifecycle, coordinator, registry) = setup()
        val pending = lifecycle.createForAuthorization("app.launch")
        val result = coordinator.authorizeExisting(
            pending.taskId,
            command("android.settings.open"),
            requestEvidence = null,
            confirmationEvidence = null,
            consumeEvidence = null,
        ) as AuthorizedTaskStartResult.Rejected

        assertEquals("TASK_CAPABILITY_MISMATCH", result.reason)
        assertEquals(TaskState.CANCELLED, lifecycle.get(pending.taskId)?.state)
    }

    @Test fun nonValidatingTaskCannotBeAuthorizedAgain() {
        val (lifecycle, coordinator, registry) = setup()
        val pending = lifecycle.createForAuthorization("android.settings.open")
        lifecycle.cancel(pending.taskId)

        val result = coordinator.authorizeExisting(
            pending.taskId,
            command("android.settings.open"),
            requestEvidence = null,
            confirmationEvidence = null,
            consumeEvidence = null,
        ) as AuthorizedTaskStartResult.Rejected

        assertEquals("TASK_NOT_VALIDATING", result.reason)
        assertEquals(TaskState.CANCELLED, lifecycle.get(pending.taskId)?.state)
    }

    @Test fun rootPreflightFailureCancelsTaskBeforeDispatch() {
        val (lifecycle, coordinator, _) = setup()
        val pending = lifecycle.createForAuthorization("root.status")
        val result = coordinator.authorizeExisting(
            pending.taskId,
            command("root.status"),
            requestEvidence = root(status = RootProbeStatus.NOT_ROOT),
            confirmationEvidence = null,
            consumeEvidence = null,
        ) as AuthorizedTaskStartResult.Rejected

        assertEquals(TaskState.CANCELLED, lifecycle.get(pending.taskId)?.state)
        assertEquals("ROOT_PERMISSION_REQUIRED", result.reason)
    }

    @Test fun sensitiveActionRequiresExplicitApprovalAndFreshRootEvidence() {
        val (lifecycle, coordinator) = setup()
        val pending = lifecycle.createForAuthorization("system.logcat.capture")
        val cmd = command("system.logcat.capture")
        val result = coordinator.authorizeExisting(
            pending.taskId, cmd, root(), root(), root()
        ) as AuthorizedTaskStartResult.Rejected
        assertEquals("EXPLICIT_CONFIRMATION_REQUIRED", result.reason)
        assertEquals(TaskState.CANCELLED, lifecycle.get(pending.taskId)?.state)
    }

    @Test fun staleRootEvidenceAtConsumptionCancelsWithoutStartingTask() {
        val (lifecycle, coordinator) = setup()
        val pending = lifecycle.createForAuthorization("root.status")
        val result = coordinator.authorizeExisting(
            pending.taskId,
            command("root.status"),
            requestEvidence = root(),
            confirmationEvidence = null,
            consumeEvidence = root(at = now - 5_001L)
        ) as AuthorizedTaskStartResult.Rejected

        assertEquals("ROOT_PERMISSION_REQUIRED", result.reason)
        assertEquals(TaskState.CANCELLED, lifecycle.get(pending.taskId)?.state)
    }

    @Test fun rejectedSensitiveActionsDoNotLeakPendingChallenges() {
        val lifecycle = TaskLifecycleCoordinator(nowMillis = { now })
        val broker = ExecutionAuthorizationBroker(nowMillis = { now })
        val coordinator = AuthorizedTaskCoordinator(lifecycle, AuthorizedCapabilityGate(broker))

        repeat(130) {
            val pending = lifecycle.createForAuthorization("system.logcat.capture")
            val result = coordinator.authorizeExisting(
                pending.taskId,
                command("system.logcat.capture"),
                requestEvidence = root(),
                confirmationEvidence = null,
                consumeEvidence = null,
            ) as AuthorizedTaskStartResult.Rejected

            assertEquals("EXPLICIT_CONFIRMATION_REQUIRED", result.reason)
            assertEquals(TaskState.CANCELLED, lifecycle.get(pending.taskId)?.state)
        }
    }

    @Test fun failedRootConfirmationCancelsItsPendingChallenge() {
        val lifecycle = TaskLifecycleCoordinator(nowMillis = { now })
        val registry = SensitiveActionApprovalRegistry("coordinator-root-test", nowMillis = { now })
        val broker = ExecutionAuthorizationBroker(
            nowMillis = { now },
            consumeSensitiveApproval = { proof, challengeId, request ->
                registry.consume(proof, challengeId, request.taskId, request.stepId, request.capabilityId, request.arguments)
            }
        )
        val coordinator = AuthorizedTaskCoordinator(lifecycle, AuthorizedCapabilityGate(broker), null, registry)
        val pending = lifecycle.createForAuthorization("system.logcat.capture")
        val cmd = command("system.logcat.capture")

        val result = coordinator.authorizeExisting(
            pending.taskId,
            cmd,
            requestEvidence = root(),
            confirmationEvidence = root(status = RootProbeStatus.NOT_ROOT),
            consumeEvidence = null,
            sensitiveActionTicket = registry.issue(cmd.definition.id, cmd.arguments)!!
        ) as AuthorizedTaskStartResult.Rejected

        assertEquals("ROOT_PERMISSION_REQUIRED", result.reason)
        assertEquals(TaskState.CANCELLED, lifecycle.get(pending.taskId)?.state)

        repeat(128) {
            val extraTask = lifecycle.createForAuthorization("system.logcat.capture")
            val denied = coordinator.authorizeExisting(
                extraTask.taskId,
                command("system.logcat.capture"),
                requestEvidence = root(),
                confirmationEvidence = null,
                consumeEvidence = null,
            ) as AuthorizedTaskStartResult.Rejected
            assertEquals("EXPLICIT_CONFIRMATION_REQUIRED", denied.reason)
        }
        val finalTask = lifecycle.createForAuthorization("system.logcat.capture")
        val finalResult = coordinator.authorizeExisting(
            finalTask.taskId,
            cmd,
            requestEvidence = root(),
            confirmationEvidence = root(),
            consumeEvidence = root(),
            sensitiveActionTicket = registry.issue(cmd.definition.id, cmd.arguments)!!
        )
        assertTrue(finalResult is AuthorizedTaskStartResult.Authorized)
    }

    @Test fun sensitiveActionWithExplicitApprovalConsumesGrantBeforeRunning() {
        val (lifecycle, coordinator, registry) = setup()
        val pending = lifecycle.createForAuthorization("system.logcat.capture")
        val cmd = command("system.logcat.capture")
        val result = coordinator.authorizeExisting(
            pending.taskId,
            cmd,
            requestEvidence = root(),
            confirmationEvidence = root(),
            consumeEvidence = root(),
            sensitiveActionTicket = registry.issue(cmd.definition.id, cmd.arguments)!!
        ) as AuthorizedTaskStartResult.Authorized

        assertEquals(TaskState.RUNNING, result.task.state)
    }
    @Test fun sensitiveApprovalTicketCannotAuthorizeASecondTask() {
        val (lifecycle, coordinator, registry) = setup()
        val cmd = command("system.logcat.capture")
        val ticket = registry.issue(cmd.definition.id, cmd.arguments)!!

        val firstTask = lifecycle.createForAuthorization(cmd.definition.id)
        val first = coordinator.authorizeExisting(
            firstTask.taskId, cmd, root(), root(), root(),
            sensitiveActionTicket = ticket
        )
        assertTrue(first is AuthorizedTaskStartResult.Authorized)

        val secondTask = lifecycle.createForAuthorization(cmd.definition.id)
        val replay = coordinator.authorizeExisting(
            secondTask.taskId, cmd, root(), root(), root(),
            sensitiveActionTicket = ticket
        ) as AuthorizedTaskStartResult.Rejected
        assertEquals("SENSITIVE_ACTION_APPROVAL_INVALID", replay.reason)
        assertEquals(TaskState.CANCELLED, lifecycle.get(secondTask.taskId)?.state)
    }

    @Test fun lowTrustedIntentConfidenceHandsOffWithoutEnteringRunning() {
        val (lifecycle, coordinator) = setup()
        val pending = lifecycle.createForAuthorization("android.settings.open")
        val lowConfidence = command("android.settings.open").copy(intentConfidence = 40)

        val result = coordinator.authorizeExisting(
            pending.taskId, lowConfidence, null, null, null
        ) as AuthorizedTaskStartResult.Rejected

        assertEquals("EXECUTION_POLICY_HANDOFF_TO_USER", result.reason)
        assertEquals(TaskState.AWAITING_USER, lifecycle.get(pending.taskId)?.state)
        assertEquals(null, lifecycle.get(pending.taskId)?.executionIdentity)
    }

    @Test fun lowConfidenceHandoffIsDurableAndHasNoExecutionIdentity() {
        var saved = emptyList<TaskRecoverySnapshot>()
        val store = object : TaskSnapshotStore {
            override fun load() = saved
            override fun save(snapshots: List<TaskRecoverySnapshot>) { saved = snapshots.toList() }
        }
        val repository = TaskSnapshotRepository(store, nowMillis = { now })
        repository.initialize()
        val lifecycle = TaskLifecycleCoordinator(nowMillis = { now }, repository = repository)
        val gate = AuthorizedCapabilityGate(ExecutionAuthorizationBroker(nowMillis = { now }))
        val coordinator = AuthorizedTaskCoordinator(lifecycle, gate)
        val pending = lifecycle.createForAuthorization("app.launch")

        val result = coordinator.authorizeExisting(
            pending.taskId, command("app.launch", mapOf("label" to "Settings")).copy(intentConfidence = 20),
            null, null, null
        ) as AuthorizedTaskStartResult.Rejected

        assertEquals("EXECUTION_POLICY_HANDOFF_TO_USER", result.reason)
        assertEquals(TaskState.AWAITING_USER, repository.get(pending.taskId)?.state)
        assertEquals(TaskExecutionOutcome.AWAITING_USER, repository.get(pending.taskId)?.outcome)
        assertEquals(null, lifecycle.get(pending.taskId)?.executionIdentity)
    }


    @Test fun aiProposalApprovalIsBoundToFreshTaskAndConsumedBeforeAuthorization() {
        val lifecycle = TaskLifecycleCoordinator(nowMillis = { now })
        val registry = AiProposalApprovalRegistry("test-session", nowMillis = { now })
        val gate = AuthorizedCapabilityGate(ExecutionAuthorizationBroker(nowMillis = { now }))
        val coordinator = AuthorizedTaskCoordinator(lifecycle, gate, registry)
        val cmd = command("app.launch", mapOf("label" to "WeChat"))
        val plan = (AiPlanValidator.validate(
            AiCapabilityProposal("app.launch", mapOf("label" to "WeChat"))
        ) as AiPlanValidationResult.Accepted).plan
        val ticket = registry.issue("proposal-7", plan)!!
        val result = coordinator.createAndAuthorize(
            cmd, "app.launch", AiProposalApprovalContext("proposal-7", ticket)
        ) as AuthorizedTaskStartResult.Authorized

        assertEquals(TaskState.RUNNING, result.task.state)
        assertEquals(0, registry.pendingTicketCountForTest())
        assertEquals(0, registry.pendingProofCountForTest())
        assertEquals(result.task.taskId, result.invocation.identity.taskId)
    }

    @Test fun aiProposalApprovalWithMismatchedRequestIsRejectedAndTaskCancelled() {
        val lifecycle = TaskLifecycleCoordinator(nowMillis = { now })
        val registry = AiProposalApprovalRegistry("test-session", nowMillis = { now })
        val coordinator = AuthorizedTaskCoordinator(
            lifecycle,
            AuthorizedCapabilityGate(ExecutionAuthorizationBroker(nowMillis = { now })),
            registry
        )
        val cmd = command("app.launch", mapOf("label" to "WeChat"))
        val plan = (AiPlanValidator.validate(
            AiCapabilityProposal("app.launch", mapOf("label" to "WeChat"))
        ) as AiPlanValidationResult.Accepted).plan
        val ticket = registry.issue("proposal-expected", plan)!!
        val result = coordinator.createAndAuthorize(
            cmd, "app.launch", AiProposalApprovalContext("proposal-tampered", ticket)
        ) as AuthorizedTaskStartResult.Rejected

        assertEquals("AI_APPROVAL_INVALID", result.reason)
        assertEquals(TaskState.CANCELLED, lifecycle.get(result.taskId!!)?.state)
        assertEquals(0, registry.pendingTicketCountForTest())
        assertEquals(0, registry.pendingProofCountForTest())
    }

    @Test fun replayedAiProposalTicketCannotAuthorizeASecondTask() {
        val lifecycle = TaskLifecycleCoordinator(nowMillis = { now })
        val registry = AiProposalApprovalRegistry("test-session", nowMillis = { now })
        val coordinator = AuthorizedTaskCoordinator(
            lifecycle,
            AuthorizedCapabilityGate(ExecutionAuthorizationBroker(nowMillis = { now })),
            registry
        )
        val cmd = command("app.launch", mapOf("label" to "WeChat"))
        val plan = (AiPlanValidator.validate(
            AiCapabilityProposal("app.launch", mapOf("label" to "WeChat"))
        ) as AiPlanValidationResult.Accepted).plan
        val ticket = registry.issue("proposal-once", plan)!!
        val approval = AiProposalApprovalContext("proposal-once", ticket)

        assertTrue(coordinator.createAndAuthorize(cmd, "app.launch", approval) is AuthorizedTaskStartResult.Authorized)
        val replay = coordinator.createAndAuthorize(cmd, "app.launch", approval) as AuthorizedTaskStartResult.Rejected
        assertEquals("AI_APPROVAL_INVALID", replay.reason)
        assertEquals(TaskState.CANCELLED, lifecycle.get(replay.taskId!!)?.state)
    }

}
