package dev.jarvis.android

/** Evidence returned by a capability adapter after it has attempted dispatch. */
internal sealed class CapabilityExecutionEvidence {
    abstract val identity: TaskExecutionIdentity
    data class RootDiagnostic(override val identity: TaskExecutionIdentity, val result: RootCommandResult) : CapabilityExecutionEvidence()
    data class AndroidIntent(override val identity: TaskExecutionIdentity, val result: AndroidCapabilityResult) : CapabilityExecutionEvidence()
}

/**
 * A verifier may only interpret evidence produced by the adapter for its canonical
 * capability route. It must never infer success from a request being accepted.
 */
internal interface CapabilityVerifier {
    fun supports(
        definition: CapabilityDefinition,
        evidence: CapabilityExecutionEvidence
    ): Boolean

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
            is AndroidCapabilityResult.AppLaunched ->
                // Android accepted the launch request; destination state is not observable.
                TaskVerificationResult.NEEDS_ATTENTION
            is AndroidCapabilityResult.AppNotFound,
            AndroidCapabilityResult.AmbiguousAppName,
            AndroidCapabilityResult.MissingLaunchIntent,
            is AndroidCapabilityResult.Failed -> TaskVerificationResult.FAILED
        }
    }
}

/** Single verification entry point shared by all capability adapters. */
internal class TaskVerificationCoordinator(
    private val verifiers: List<CapabilityVerifier> = listOf(
        RootDiagnosticCapabilityVerifier(),
        AndroidIntentCapabilityVerifier()
    )
) {
    fun verify(
        identity: TaskExecutionIdentity,
        evidence: CapabilityExecutionEvidence
    ): TaskVerificationResult {
        if (evidence.identity != identity) return TaskVerificationResult.FAILED
        val definition = CapabilityRegistry.find(identity.capabilityId)
            ?: return TaskVerificationResult.FAILED
        val verifier = verifiers.firstOrNull { it.supports(definition, evidence) }
            ?: return TaskVerificationResult.FAILED
        return verifier.verify(evidence)
    }
}
