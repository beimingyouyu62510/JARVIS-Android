package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test

class AiPlanValidatorTest {
    @Test fun acceptsOnlyRegisteredNonRootReadOnlyAppLaunchProposal() {
        val result = AiPlanValidator.validate(
            AiCapabilityProposal("app.launch", mapOf("label" to "WeChat"))
        )
        assertTrue(result is AiPlanValidationResult.Accepted)
        val plan = (result as AiPlanValidationResult.Accepted).plan
        assertEquals("app.launch", plan.definition.id)
        assertFalse(plan.definition.requiresRoot)
        assertEquals("WeChat", plan.arguments["label"])
        assertEquals("Open app: WeChat", plan.displaySummary())
    }

    @Test fun rejectsUnknownSensitiveAndRootCapabilities() {
        val rejectedIds = listOf(
            "shell.exec",
            "system.logcat.capture",
            "device.report",
            "root.status",
            "kernelsu.modules"
        )
        rejectedIds.forEach { id ->
            assertEquals(
                "Unexpected acceptance for $id",
                AiPlanValidationResult.Reason.CAPABILITY_NOT_ALLOWED,
                (AiPlanValidator.validate(AiCapabilityProposal(id, emptyMap()))
                    as AiPlanValidationResult.Rejected).reason
            )
        }
    }

    @Test fun registryRootRequirementIsIndependentlyEnforced() {
        val original = CapabilityRegistry.find("device.report")
            ?: error("Expected registered Root capability")
        assertTrue(original.requiresRoot)
        assertEquals(
            AiPlanValidationResult.Reason.CAPABILITY_NOT_ALLOWED,
            (AiPlanValidator.validate(AiCapabilityProposal(original.id, emptyMap()))
                as AiPlanValidationResult.Rejected).reason
        )
    }

    @Test fun registryMustAcceptExactArgumentSchema() {
        val missingLabel = AiPlanValidator.validate(
            AiCapabilityProposal("app.launch", emptyMap())
        )
        assertEquals(
            AiPlanValidationResult.Reason.ARGUMENT_SCHEMA_REJECTED,
            (missingLabel as AiPlanValidationResult.Rejected).reason
        )
        val unexpectedArgument = AiPlanValidator.validate(
            AiCapabilityProposal("android.settings.open", mapOf("target" to "anything"))
        )
        assertEquals(
            AiPlanValidationResult.Reason.ARGUMENT_SCHEMA_REJECTED,
            (unexpectedArgument as AiPlanValidationResult.Rejected).reason
        )
    }

    @Test fun rejectsMalformedAndOversizedUntrustedFields() {
        assertEquals(
            AiPlanValidationResult.Reason.INVALID_CAPABILITY_ID,
            (AiPlanValidator.validate(AiCapabilityProposal("app.launch\n", mapOf("label" to "App")))
                as AiPlanValidationResult.Rejected).reason
        )
        assertEquals(
            AiPlanValidationResult.Reason.INVALID_ARGUMENT,
            (AiPlanValidator.validate(AiCapabilityProposal("app.launch", mapOf("label" to "App\n")))
                as AiPlanValidationResult.Rejected).reason
        )
        assertEquals(
            AiPlanValidationResult.Reason.TOO_MANY_ARGUMENTS,
            (AiPlanValidator.validate(AiCapabilityProposal("app.launch", mapOf(
                "label" to "App", "x" to "1", "y" to "2", "z" to "3", "extra" to "4"
            ))) as AiPlanValidationResult.Rejected).reason
        )
    }

    @Test fun proposalCannotBecomeCommandWithoutExplicitReview() {
        val plan = (AiPlanValidator.validate(
            AiCapabilityProposal("android.settings.open", emptyMap())
        ) as AiPlanValidationResult.Accepted).plan
        assertThrows(IllegalArgumentException::class.java) {
            plan.toCommandAfterUserReview(false)
        }
        val command = plan.toCommandAfterUserReview(true)
        assertEquals("android.settings.open", command.definition.id)
        assertEquals(ExecutionPolicy.AUTONOMOUS_CONFIDENCE_THRESHOLD, command.intentConfidence)
    }

    @Test fun noModelSuppliedRiskOrConfidenceCanOverrideCodePolicy() {
        val plan = (AiPlanValidator.validate(
            AiCapabilityProposal("app.launch", mapOf("label" to "Settings"))
        ) as AiPlanValidationResult.Accepted).plan
        val command = plan.toCommandAfterUserReview(true)
        assertFalse(command.definition.risk == CapabilityRisk.DESTRUCTIVE_ACTION)
        assertEquals(CapabilityRisk.READ_ONLY, command.definition.risk)
        assertFalse(command.definition.requiresRoot)
    }
}


class AiProposalApprovalRegistryTest {
    private val plan = (AiPlanValidator.validate(
        AiCapabilityProposal("app.launch", mapOf("label" to "WeChat"))
    ) as AiPlanValidationResult.Accepted).plan

    @Test fun bindsExactProposalToFreshTaskStepAndConsumesProofOnce() {
        var now = 1_000L
        val registry = AiProposalApprovalRegistry("session-a", nowMillis = { now })
        val ticket = registry.issue("request-1", plan)!!
        val proof = registry.bind(
            ticket, "request-1", "task-1", "step-1", "app.launch",
            mapOf("label" to "WeChat")
        )!!
        assertTrue(registry.consume(
            proof, "task-1", "step-1", "app.launch", mapOf("label" to "WeChat")
        ))
        assertFalse(registry.consume(
            proof, "task-1", "step-1", "app.launch", mapOf("label" to "WeChat")
        ))
        assertEquals(0, registry.pendingProofCountForTest())
    }

    @Test fun bindingRejectsWrongRequestCapabilityOrArgumentsAndConsumesTicket() {
        val registry = AiProposalApprovalRegistry("session-a")
        val wrongRequest = registry.issue("request-1", plan)!!
        assertEquals(null, registry.bind(
            wrongRequest, "request-2", "task", "step", "app.launch", mapOf("label" to "WeChat")
        ))
        assertEquals(0, registry.pendingTicketCountForTest())

        val wrongCapability = registry.issue("request-3", plan)!!
        assertEquals(null, registry.bind(
            wrongCapability, "request-3", "task", "step", "android.settings.open",
            mapOf("label" to "WeChat")
        ))
        val changedArguments = registry.issue("request-4", plan)!!
        assertEquals(null, registry.bind(
            changedArguments, "request-4", "task", "step", "app.launch", mapOf("label" to "Other")
        ))
    }

    @Test fun proofCannotBeUsedForAnotherTaskStepCapabilityOrArguments() {
        val registry = AiProposalApprovalRegistry("session-a")
        fun proof() = registry.bind(
            registry.issue("request", plan)!!, "request", "task-a", "step-a",
            "app.launch", mapOf("label" to "WeChat")
        )!!
        assertFalse(registry.consume(proof(), "task-b", "step-a", "app.launch", mapOf("label" to "WeChat")))
        assertFalse(registry.consume(proof(), "task-a", "step-b", "app.launch", mapOf("label" to "WeChat")))
        assertFalse(registry.consume(proof(), "task-a", "step-a", "android.settings.open", mapOf("label" to "WeChat")))
        assertFalse(registry.consume(proof(), "task-a", "step-a", "app.launch", mapOf("label" to "Other")))
    }

    @Test fun expiresTicketsAndProofs() {
        var now = 10L
        val registry = AiProposalApprovalRegistry(
            "session-a", nowMillis = { now }, ticketTtlMillis = 5L, proofTtlMillis = 7L
        )
        val expiredTicket = registry.issue("request", plan)!!
        now = 15L
        assertEquals(null, registry.bind(
            expiredTicket, "request", "task", "step", "app.launch", mapOf("label" to "WeChat")
        ))

        now = 20L
        val proof = registry.bind(
            registry.issue("request", plan)!!, "request", "task", "step",
            "app.launch", mapOf("label" to "WeChat")
        )!!
        now += 7L
        assertFalse(registry.consume(proof, "task", "step", "app.launch", mapOf("label" to "WeChat")))
    }

    @Test fun revokeByRequestAndTaskInvalidatesOutstandingHandles() {
        val registry = AiProposalApprovalRegistry("session-a")
        val ticket = registry.issue("request", plan)!!
        registry.revokeRequest("request")
        assertEquals(null, registry.bind(
            ticket, "request", "task", "step", "app.launch", mapOf("label" to "WeChat")
        ))

        val proof = registry.bind(
            registry.issue("request-2", plan)!!, "request-2", "task-2", "step",
            "app.launch", mapOf("label" to "WeChat")
        )!!
        registry.revokeTask("task-2")
        assertFalse(registry.consume(proof, "task-2", "step", "app.launch", mapOf("label" to "WeChat")))
    }

    @Test fun capacityRejectsNewTicketsWithoutEvictingLiveApprovals() {
        val registry = AiProposalApprovalRegistry("session-a", maxPendingTickets = 1)
        val first = registry.issue("request-1", plan)!!
        assertEquals(null, registry.issue("request-2", plan))
        assertEquals(1, registry.pendingTicketCountForTest())
        assertTrue(registry.bind(
            first, "request-1", "task", "step", "app.launch", mapOf("label" to "WeChat")
        ) != null)
    }

    @Test fun argumentDigestIsIndependentOfMapIterationOrder() {
        val registry = AiProposalApprovalRegistry("session-a")
        val multiArgumentPlan = ValidatedAiPlan(
            plan.definition,
            linkedMapOf("label" to "WeChat", "mode" to "normal")
        )
        val ticket = registry.issue("request", multiArgumentPlan)!!
        assertTrue(registry.bind(
            ticket, "request", "task", "step", "app.launch",
            linkedMapOf("mode" to "normal", "label" to "WeChat")
        ) != null)
    }
}


class AiProposalApprovalProcessSessionTest {
    private val plan = (AiPlanValidator.validate(
        AiCapabilityProposal("app.launch", mapOf("label" to "WeChat"))
    ) as AiPlanValidationResult.Accepted).plan

    @Test fun handlesCannotCrossProcessSessionsEvenWhenTokensCollide() {
        val firstTokens = listOf("deterministic-ticket", "deterministic-proof-ticket", "deterministic-proof")
        var firstTokenIndex = 0
        val firstProcess = AiProposalApprovalRegistry("session-a", tokenFactory = {
            firstTokens[firstTokenIndex++]
        })
        val secondProcess = AiProposalApprovalRegistry("session-b", tokenFactory = {
            "deterministic-ticket"
        })
        val ticket = firstProcess.issue("request", plan)!!
        assertEquals(null, secondProcess.bind(
            ticket, "request", "task", "step", "app.launch", mapOf("label" to "WeChat")
        ))
        val proof = firstProcess.bind(
            firstProcess.issue("request-2", plan)!!, "request-2", "task", "step",
            "app.launch", mapOf("label" to "WeChat")
        )!!
        assertFalse(secondProcess.consume(
            proof, "task", "step", "app.launch", mapOf("label" to "WeChat")
        ))
    }
}
