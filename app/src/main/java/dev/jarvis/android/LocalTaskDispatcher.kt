package dev.jarvis.android

/**
 * Converts deterministic local plans into platform-neutral commands.
 * Android UI and platform APIs consume these commands; routing policy stays unit-testable.
 */
sealed class LocalTaskCommand {
    object OpenSettings : LocalTaskCommand()
    object OpenBatterySettings : LocalTaskCommand()
    data class LaunchInstalledApp(val requestedName: String) : LocalTaskCommand()
    data class RunDiagnostic(val kind: String) : LocalTaskCommand()
    object Unsupported : LocalTaskCommand()
}

object LocalTaskDispatcher {
    fun dispatch(plan: LocalTaskPlan): LocalTaskCommand = when (plan.action) {
        LocalTaskAction.OPEN_SETTINGS -> LocalTaskCommand.OpenSettings
        LocalTaskAction.OPEN_BATTERY_SETTINGS -> LocalTaskCommand.OpenBatterySettings
        LocalTaskAction.OPEN_APP -> plan.target
            ?.takeIf { it.isNotBlank() }
            ?.let(LocalTaskCommand::LaunchInstalledApp)
            ?: LocalTaskCommand.Unsupported
        LocalTaskAction.DEVICE_REPORT -> LocalTaskCommand.RunDiagnostic("report")
        LocalTaskAction.ROOT_CHECK -> LocalTaskCommand.RunDiagnostic("root")
        LocalTaskAction.MODULE_CHECK -> LocalTaskCommand.RunDiagnostic("module")
        LocalTaskAction.UNKNOWN -> LocalTaskCommand.Unsupported
    }
}
