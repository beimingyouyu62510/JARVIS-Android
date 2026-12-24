package dev.jarvis.android

import java.util.concurrent.atomic.AtomicBoolean

/**
 * One-shot capability invocation ticket issued only after grant consumption and the
 * durable RUNNING transition. Adapters complete this ticket to produce bound evidence.
 */
internal class AuthorizedExecutionHandle private constructor(
    val identity: TaskExecutionIdentity,
    val route: CapabilityRoute
) {
    private val completed = AtomicBoolean(false)
    private val verified = AtomicBoolean(false)
    @Volatile private var completionToken: Any? = null

    internal fun completeRootDiagnostic(result: RootCommandResult): CapabilityExecutionEvidence? {
        if (route !in setOf(CapabilityRoute.DEVICE_DIAGNOSTIC, CapabilityRoute.ROOT_READ_ONLY_DIAGNOSTIC)) return null
        if (!completed.compareAndSet(false, true)) return null
        val token = Any()
        completionToken = token
        return CapabilityExecutionEvidence.RootDiagnostic(this, result, token)
    }

    internal fun completeAndroidIntent(result: AndroidCapabilityResult): CapabilityExecutionEvidence? {
        if (route !in setOf(CapabilityRoute.ANDROID_SETTINGS_INTENT, CapabilityRoute.INSTALLED_APP_LAUNCHER)) return null
        if (!completed.compareAndSet(false, true)) return null
        val token = Any()
        completionToken = token
        return CapabilityExecutionEvidence.AndroidIntent(this, result, token)
    }

    internal fun owns(evidence: CapabilityExecutionEvidence): Boolean {
        if (evidence.invocation !== this || !completed.get()) return false
        val issuedToken = completionToken ?: return false
        if (evidence.completionToken !== issuedToken) return false
        return verified.compareAndSet(false, true)
    }

    companion object {
        internal fun issue(identity: TaskExecutionIdentity, route: CapabilityRoute) =
            AuthorizedExecutionHandle(identity, route)
    }
}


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
    ): Boolean {
        val androidEvidence = evidence as? CapabilityExecutionEvidence.AndroidIntent ?: return false
        if (androidEvidence.invocation.route != definition.route) return false
        return when (definition.id) {
            "android.settings.open" ->
                androidEvidence.result is AndroidCapabilityResult.SettingsDispatched ||
                    androidEvidence.result is AndroidCapabilityResult.Failed
            "app.launch" ->
                androidEvidence.result is AndroidCapabilityResult.AppLaunchDispatched ||
                    androidEvidence.result is AndroidCapabilityResult.AppNotFound ||
                    androidEvidence.result is AndroidCapabilityResult.AmbiguousAppName ||
                    androidEvidence.result is AndroidCapabilityResult.MissingLaunchIntent ||
                    androidEvidence.result is AndroidCapabilityResult.ResolvedTargetChanged ||
                    androidEvidence.result is AndroidCapabilityResult.Failed
            else -> false
        }
    }

    override fun verify(evidence: CapabilityExecutionEvidence): TaskVerificationResult {
        val result = (evidence as? CapabilityExecutionEvidence.AndroidIntent)?.result
            ?: return TaskVerificationResult.FAILED
        return when (result) {
            AndroidCapabilityResult.SettingsDispatched -> TaskVerificationResult.NEEDS_ATTENTION
            is AndroidCapabilityResult.AppLaunchDispatched -> {
                if (result.label.isBlank() || result.packageName.isBlank() ||
                    result.dispatchStartedAtMillis < 0L
                ) return TaskVerificationResult.FAILED
                val observedAt = result.foregroundObservedAtMillis
                if (observedAt != null && observedAt >= result.dispatchStartedAtMillis) {
                    TaskVerificationResult.VERIFIED
                } else {
                    TaskVerificationResult.NEEDS_ATTENTION
                }
            }
            is AndroidCapabilityResult.AppNotFound,
            AndroidCapabilityResult.AmbiguousAppName,
            AndroidCapabilityResult.MissingLaunchIntent,
            AndroidCapabilityResult.ResolvedTargetChanged,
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
        if (evidence.invocation.route != definition.route) return TaskVerificationResult.FAILED
        val verifier = verifiers.firstOrNull { it.supports(definition, evidence) }
            ?: return TaskVerificationResult.FAILED
        return verifier.verify(evidence)
    }
}
