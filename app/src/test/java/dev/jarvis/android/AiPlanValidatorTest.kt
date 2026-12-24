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
