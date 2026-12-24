package dev.jarvis.android

/**
 * Untrusted, provider-neutral proposal returned by a future AI planner.
 *
 * This deliberately contains no confidence, risk, permission, route, shell command,
 * executable code or task identity. Those values remain owned by the application.
 * The first AI slice accepts one capability per proposal; multi-step plans are deferred.
 */
internal data class AiCapabilityProposal(
    val capabilityId: String,
    val arguments: Map<String, String>
)

internal data class ValidatedAiPlan internal constructor(
    val definition: CapabilityDefinition,
    val arguments: Map<String, String>
) {
    /** AI-originated work is never dispatched directly; the UI must pass explicit review. */
    fun toCommandAfterUserReview(userConfirmed: Boolean): LocalTaskCommand.InvokeCapability {
        require(userConfirmed) { "AI proposals require explicit user review before execution" }
        return LocalTaskCommand.InvokeCapability(
            definition = definition,
            arguments = arguments,
            intentConfidence = ExecutionPolicy.AUTONOMOUS_CONFIDENCE_THRESHOLD
        )
    }

    fun displaySummary(): String = when (definition.id) {
        "android.settings.open" -> "Open Android Settings"
        "app.launch" -> "Open app: ${arguments["label"].orEmpty()}"
        "device.report" -> "Read device report"
        "root.status" -> "Check Root status"
        "kernelsu.modules" -> "List KernelSU modules"
        else -> "Unsupported action"
    }
}

internal sealed class AiPlanValidationResult {
    data class Accepted(val plan: ValidatedAiPlan) : AiPlanValidationResult()
    data class Rejected(val reason: Reason) : AiPlanValidationResult()

    enum class Reason {
        INVALID_CAPABILITY_ID,
        CAPABILITY_NOT_ALLOWED,
        TOO_MANY_ARGUMENTS,
        INVALID_ARGUMENT,
        ARGUMENT_SCHEMA_REJECTED,
        NON_READ_ONLY_CAPABILITY
    }
}

/**
 * Security boundary for model proposals. The allowlist is intentionally narrower than
 * CapabilityRegistry: sensitive log capture and future state-changing operations cannot
 * be selected by an AI response. Every accepted argument is revalidated by the registry.
 */
internal object AiPlanValidator {
    private const val MAX_ARGUMENTS = 4
    private const val MAX_ARGUMENT_LENGTH = 64

    private val allowedCapabilityIds = setOf(
        "android.settings.open",
        "app.launch",
        "device.report",
        "root.status",
        "kernelsu.modules"
    )

    fun validate(proposal: AiCapabilityProposal): AiPlanValidationResult {
        val capabilityId = proposal.capabilityId.trim()
        if (capabilityId.isEmpty() || capabilityId.length > 64 ||
            capabilityId.any { it.isISOControl() }) {
            return AiPlanValidationResult.Rejected(
                AiPlanValidationResult.Reason.INVALID_CAPABILITY_ID
            )
        }
        if (capabilityId !in allowedCapabilityIds) {
            return AiPlanValidationResult.Rejected(
                AiPlanValidationResult.Reason.CAPABILITY_NOT_ALLOWED
            )
        }
        if (proposal.arguments.size > MAX_ARGUMENTS) {
            return AiPlanValidationResult.Rejected(
                AiPlanValidationResult.Reason.TOO_MANY_ARGUMENTS
            )
        }
        if (proposal.arguments.any { (key, value) ->
                key.isBlank() || key.length > 64 || key.any { it.isISOControl() } ||
                    value.length > MAX_ARGUMENT_LENGTH || value.any { it.isISOControl() }
            }) {
            return AiPlanValidationResult.Rejected(
                AiPlanValidationResult.Reason.INVALID_ARGUMENT
            )
        }

        val request = CapabilityRequest(
            capabilityId = capabilityId,
            arguments = proposal.arguments
        )
        val accepted = CapabilityRegistry.validate(request)
        if (accepted !is CapabilityValidation.Accepted) {
            return AiPlanValidationResult.Rejected(
                AiPlanValidationResult.Reason.ARGUMENT_SCHEMA_REJECTED
            )
        }
        if (accepted.definition.risk != CapabilityRisk.READ_ONLY) {
            return AiPlanValidationResult.Rejected(
                AiPlanValidationResult.Reason.NON_READ_ONLY_CAPABILITY
            )
        }
        return AiPlanValidationResult.Accepted(
            ValidatedAiPlan(accepted.definition, accepted.arguments)
        )
    }
}
