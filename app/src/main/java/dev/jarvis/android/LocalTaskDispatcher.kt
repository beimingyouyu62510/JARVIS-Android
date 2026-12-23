package dev.jarvis.android

/**
 * Converts conservative local plans into validated capability calls.
 * Android APIs and Root execution remain in platform adapters.
 */
sealed class LocalTaskCommand {
    object OpenSettings : LocalTaskCommand()
    data class LaunchInstalledApp(val requestedName: String) : LocalTaskCommand()
    data class RunDiagnostic(val kind: String) : LocalTaskCommand()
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
            is CapabilityValidation.Accepted -> when (validation.definition.route) {
                CapabilityRoute.ANDROID_SETTINGS_INTENT -> LocalTaskCommand.OpenSettings
                CapabilityRoute.INSTALLED_APP_LAUNCHER ->
                    LocalTaskCommand.LaunchInstalledApp(validation.arguments.getValue("label"))
                CapabilityRoute.DEVICE_DIAGNOSTIC -> LocalTaskCommand.RunDiagnostic("report")
                CapabilityRoute.ROOT_READ_ONLY_DIAGNOSTIC -> when (validation.definition.id) {
                    "root.status" -> LocalTaskCommand.RunDiagnostic("root")
                    "kernelsu.modules" -> LocalTaskCommand.RunDiagnostic("module")
                    "system.logcat.capture" -> LocalTaskCommand.RunDiagnostic("logcat")
                    else -> LocalTaskCommand.Unsupported
                }
            }
        }
    }
}
