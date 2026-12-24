package dev.jarvis.android

/** Concrete, typed destinations understood by the platform execution layer. */
internal sealed class CapabilityExecutionTarget {
    object OpenSystemSettings : CapabilityExecutionTarget()
    data class LaunchInstalledApp(val label: String) : CapabilityExecutionTarget()
    data class RunRootDiagnostic(
        val capabilityId: String,
        val timeoutMillis: Long
    ) : CapabilityExecutionTarget()
}

internal sealed class CapabilityRoutingResult {
    data class Ready(val target: CapabilityExecutionTarget) : CapabilityRoutingResult()
    data class Rejected(val reason: Reason) : CapabilityRoutingResult()

    enum class Reason {
        UNKNOWN_OR_INVALID_CAPABILITY,
        INVOCATION_NOT_CANONICAL,
        UNSUPPORTED_ROUTE,
        ROOT_REQUIREMENT_MISSING
    }
}

/**
 * Revalidates the invocation immediately before side effects. A caller cannot forge
 * a route, risk level, timeout, or argument schema by constructing InvokeCapability.
 */
internal object CapabilityExecutionRouter {
    fun resolve(command: LocalTaskCommand.InvokeCapability): CapabilityRoutingResult {
        val validation = CapabilityRegistry.validate(
            CapabilityRequest(command.definition.id, command.arguments)
        )
        if (validation !is CapabilityValidation.Accepted) {
            return CapabilityRoutingResult.Rejected(
                CapabilityRoutingResult.Reason.UNKNOWN_OR_INVALID_CAPABILITY
            )
        }
        if (validation.definition != command.definition ||
            validation.arguments != command.arguments
        ) {
            return CapabilityRoutingResult.Rejected(
                CapabilityRoutingResult.Reason.INVOCATION_NOT_CANONICAL
            )
        }

        val definition = validation.definition
        val target = when (definition.route) {
            CapabilityRoute.ANDROID_SETTINGS_INTENT ->
                CapabilityExecutionTarget.OpenSystemSettings
            CapabilityRoute.INSTALLED_APP_LAUNCHER ->
                CapabilityExecutionTarget.LaunchInstalledApp(
                    validation.arguments.getValue("label")
                )
            CapabilityRoute.DEVICE_DIAGNOSTIC,
            CapabilityRoute.ROOT_READ_ONLY_DIAGNOSTIC -> {
                if (!definition.requiresRoot) {
                    return CapabilityRoutingResult.Rejected(
                        CapabilityRoutingResult.Reason.ROOT_REQUIREMENT_MISSING
                    )
                }
                CapabilityExecutionTarget.RunRootDiagnostic(
                    capabilityId = definition.id,
                    timeoutMillis = definition.timeoutMillis
                )
            }
        }
        return CapabilityRoutingResult.Ready(target)
    }
}
