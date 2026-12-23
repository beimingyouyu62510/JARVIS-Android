package dev.jarvis.android

/**
 * Converts conservative local plans into validated capability calls.
 * Android APIs and Root execution remain in platform adapters.
 */
sealed class LocalTaskCommand {
    data class InvokeCapability(
        val definition: CapabilityDefinition,
        val arguments: Map<String, String>
    ) : LocalTaskCommand()

    object Unsupported : LocalTaskCommand()
}

enum class DispatchApproval {
    EXPLICIT_USER_CONFIRMATION
}

object LocalTaskDispatcher {
    fun dispatch(
        plan: LocalTaskPlan,
        approval: DispatchApproval? = null
    ): LocalTaskCommand {
        val request = when (plan.action) {
            LocalTaskAction.OPEN_SETTINGS ->
                CapabilityRequest("android.settings.open")
            LocalTaskAction.OPEN_APP -> plan.target?.let {
                CapabilityRequest("app.launch", mapOf("label" to it))
            }
            LocalTaskAction.DEVICE_REPORT ->
                CapabilityRequest("device.report")
            LocalTaskAction.ROOT_CHECK ->
                CapabilityRequest("root.status")
            LocalTaskAction.MODULE_CHECK ->
                CapabilityRequest("kernelsu.modules")
            LocalTaskAction.CAPTURE_SYSTEM_LOG ->
                if (approval == DispatchApproval.EXPLICIT_USER_CONFIRMATION) {
                    CapabilityRequest("system.logcat.capture")
                } else null
            LocalTaskAction.UNKNOWN -> null
        } ?: return LocalTaskCommand.Unsupported

        return when (val validation = CapabilityRegistry.validate(request)) {
            is CapabilityValidation.Rejected -> LocalTaskCommand.Unsupported
            is CapabilityValidation.Accepted -> LocalTaskCommand.InvokeCapability(
                definition = validation.definition,
                arguments = validation.arguments
            )
        }
    }
}
