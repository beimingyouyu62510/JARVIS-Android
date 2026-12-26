package dev.jarvis.android

/**
 * Enforces app-target preflight ordering: resolve and verify identity before asking about
 * optional foreground-observation access or entering the authorization/task-creation path.
 */
internal class AppLaunchPreflightCoordinator(
    private val resolve: (String) -> InstalledAppResolution,
    private val shouldPromptFirstUse: () -> Boolean,
    private val showPrompt: (InstalledAppTarget) -> Unit,
    private val authorizeAndExecute: (InstalledAppTarget) -> Unit,
    private val reject: (AndroidCapabilityResult) -> Unit
) {
    fun run(requestedLabel: String, expectedTarget: InstalledAppTarget? = null) {
        when (val resolution = resolve(requestedLabel)) {
            is InstalledAppResolution.Resolved -> {
                val resolvedTarget = resolution.target
                if (expectedTarget != null && expectedTarget.packageName != resolvedTarget.packageName) {
                    reject(AndroidCapabilityResult.ResolvedTargetChanged)
                } else if (shouldPromptFirstUse()) {
                    showPrompt(resolvedTarget)
                } else {
                    authorizeAndExecute(expectedTarget ?: resolvedTarget)
                }
            }
            InstalledAppResolution.NotFound ->
                reject(AndroidCapabilityResult.AppNotFound(requestedLabel))
            InstalledAppResolution.Ambiguous ->
                reject(AndroidCapabilityResult.AmbiguousAppName)
            InstalledAppResolution.MissingLaunchIntent ->
                reject(AndroidCapabilityResult.MissingLaunchIntent)
            is InstalledAppResolution.Failed ->
                reject(AndroidCapabilityResult.Failed(resolution.message, resolution.exceptionType))
        }
    }
}
