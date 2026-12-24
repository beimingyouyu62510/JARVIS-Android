package dev.jarvis.android

/**
 * Closes the lifecycle of an Android Intent dispatch without allowing a failed durable
 * transition to crash the UI thread or masquerade as a completed task.
 */
internal data class AndroidCapabilityTaskCompletion(
    val task: ManagedTask?,
    val runtimeFault: TaskRuntimeFault?,
    val failureType: String?
)

internal class AndroidCapabilityTaskCompletionHandler(
    private val lifecycle: TaskLifecycleCoordinator,
    private val verification: TaskVerificationCoordinator
) {
    fun complete(
        taskId: String,
        invocation: AuthorizedExecutionHandle,
        result: AndroidCapabilityResult,
        dispatchAlreadyRecorded: Boolean = false
    ): AndroidCapabilityTaskCompletion = try {
        val task = when (result) {
            AndroidCapabilityResult.SettingsDispatched,
            is AndroidCapabilityResult.AppLaunchDispatched -> {
                if (!dispatchAlreadyRecorded) lifecycle.recordDispatched(taskId)
                // Android accepted the Intent, but destination state is not observable yet.
                val evidence = invocation.completeAndroidIntent(result)
                if (evidence == null) {
                    lifecycle.recordExecutionFailure(taskId)
                } else {
                    lifecycle.recordVerification(
                        taskId,
                        invocation.identity,
                        verification.verify(evidence)
                    )
                }
            }
            else -> lifecycle.recordExecutionFailure(taskId)
        }
        AndroidCapabilityTaskCompletion(task, null, null)
    } catch (failure: Exception) {
        AndroidCapabilityTaskCompletion(
            task = null,
            runtimeFault = lifecycle.recordRuntimeClosureFailure(taskId, failure),
            failureType = failure.javaClass.simpleName
        )
    }
}
