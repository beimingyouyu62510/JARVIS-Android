package dev.jarvis.android

/** Evidence can only be trusted when it carries the one-shot token issued by its invocation. */
internal sealed class CapabilityExecutionEvidence(
    val invocation: AuthorizedExecutionHandle,
    internal val completionToken: Any
) {
    val identity: TaskExecutionIdentity get() = invocation.identity

    class RootDiagnostic internal constructor(
        invocation: AuthorizedExecutionHandle,
        val result: RootCommandResult,
        token: Any
    ) : CapabilityExecutionEvidence(invocation, token)

    class AndroidIntent internal constructor(
        invocation: AuthorizedExecutionHandle,
        val result: AndroidCapabilityResult,
        token: Any
    ) : CapabilityExecutionEvidence(invocation, token)
}

/**
 * A verifier may only interpret evidence produced by the adapter for its canonical
 * capability route. It must never infer success from a request being accepted.
 */
internal interface CapabilityVerifier {
    fun supports(definition: CapabilityDefinition, evidence: CapabilityExecutionEvidence): Boolean
    fun verify(evidence: CapabilityExecutionEvidence): TaskVerificationResult
}

internal class RootDiagnosticCapabilityVerifier : CapabilityVerifier {
    override fun supports(
        definition: CapabilityDefinition,
        evidence: CapabilityExecutionEvidence
    ): Boolean = definition.requiresRoot &&
        definition.route in setOf(
            CapabilityRoute.DEVICE_DIAGNOSTIC,
            CapabilityRoute.ROOT_READ_ONLY_DIAGNOSTIC
        ) && evidence is CapabilityExecutionEvidence.RootDiagnostic

    override fun verify(evidence: CapabilityExecutionEvidence): TaskVerificationResult =
        (evidence as? CapabilityExecutionEvidence.RootDiagnostic)
            ?.result
            ?.verificationResult()
            ?: TaskVerificationResult.FAILED
}

internal class AndroidIntentCapabilityVerifier : CapabilityVerifier {
    override fun supports(
        definition: CapabilityDefinition,
        evidence: CapabilityExecutionEvidence
    ): Boolean = definition.route in setOf(
        CapabilityRoute.ANDROID_SETTINGS_INTENT,
        CapabilityRoute.INSTALLED_APP_LAUNCHER
    ) && evidence is CapabilityExecutionEvidence.AndroidIntent

    override fun verify(evidence: CapabilityExecutionEvidence): TaskVerificationResult {
        val result = (evidence as? CapabilityExecutionEvidence.AndroidIntent)?.result
            ?: return TaskVerificationResult.FAILED
        return when (result) {
            AndroidCapabilityResult.SettingsDispatched,
            is AndroidCapabilityResult.AppLaunched -> TaskVerificationResult.NEEDS_ATTENTION
            is AndroidCapabilityResult.AppNotFound,
            AndroidCapabilityResult.AmbiguousAppName,
            AndroidCapabilityResult.MissingLaunchIntent,
            is AndroidCapabilityResult.Failed -> TaskVerificationResult.FAILED
        }
    }
}

/** Single verification entry point; the invocation token is checked before route policy. */
internal class TaskVerificationCoordinator(
    private val verifiers: List<CapabilityVerifier> = listOf(
        RootDiagnosticCapabilityVerifier(),
        AndroidIntentCapabilityVerifier()
    )
) {
    fun verify(evidence: CapabilityExecutionEvidence): TaskVerificationResult {
        if (!evidence.invocation.owns(evidence)) return TaskVerificationResult.FAILED
        val definition = CapabilityRegistry.find(evidence.identity.capabilityId)
            ?: return TaskVerificationResult.FAILED
        val verifier = verifiers.firstOrNull { it.supports(definition, evidence) }
            ?: return TaskVerificationResult.FAILED
        return verifier.verify(evidence)
    }
}
