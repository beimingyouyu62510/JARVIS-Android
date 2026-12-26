package dev.jarvis.android

data class DiagnosticCompletion(val taskId: String, val kind: String, val result: String, val replyToChat: Boolean)
interface DiagnosticCompletionListener { fun onDiagnosticCompletion(event: DiagnosticCompletion) }

/** Runs Root diagnostics without retaining an Activity; completion is delivered via TaskRuntime. */
internal class DiagnosticTaskRunner(private val runtime: TaskRuntime) {
    fun run(taskId: String, kind: String, capability: CapabilityDefinition,
        command: LocalTaskCommand.InvokeCapability, sensitiveActionTicket: SensitiveActionApprovalTicket?, replyToChat: Boolean) {
        val started = System.currentTimeMillis()
        val probe = SuRootAccessProbe()
        var processStarted = false
        var invocation: AuthorizedExecutionHandle? = null
        var rawResult: RootCommandResult? = null
        var failureMessage: String? = null
        var closureFailureNotice: String? = null
        try {
            val requestEvidence = probe.probe(timeoutMillis = 30_000L, isCancellationRequested = { runtime.diagnosticCancellationRequested.get() })
            check(!runtime.diagnosticCancellationRequested.get()) { "Task cancelled during Root authorization preflight" }
            val confirmationEvidence = if (sensitiveActionTicket != null) probe.probe(isCancellationRequested = { runtime.diagnosticCancellationRequested.get() }) else null
            check(!runtime.diagnosticCancellationRequested.get()) { "Task cancelled during Root confirmation preflight" }
            val consumeEvidence = probe.probe(isCancellationRequested = { runtime.diagnosticCancellationRequested.get() })
            check(!runtime.diagnosticCancellationRequested.get()) { "Task cancelled before authorization consumption" }
            when (val authorization = runtime.authorizedTaskCoordinator.authorizeExisting(
                taskId, command, requestEvidence, confirmationEvidence, consumeEvidence,
                sensitiveActionTicket = sensitiveActionTicket
            )) {
                is AuthorizedTaskStartResult.Authorized -> {
                    invocation = authorization.invocation
                }
                is AuthorizedTaskStartResult.Rejected -> throw SecurityException("Authorization rejected: ${authorization.reason}")
            }
            check(!runtime.diagnosticCancellationRequested.get()) { "Task cancelled before Root dispatch" }
            rawResult = RootCommandExecutor.executeDiagnostic(
                capability.id, capability.timeoutMillis, capability.maxOutputChars,
                onStarted = {
                    processStarted = true
                    val dispatched = runtime.taskCoordinator.recordDispatched(taskId)
                    AppLogger.info("task_dispatched", "Authorized Root process started; verification pending", mapOf("task_id" to taskId, "task_state" to dispatched.state.name))
                },
                isCancellationRequested = { runtime.diagnosticCancellationRequested.get() }
            )
        } catch (e: Exception) {
            sensitiveActionTicket?.let { runtime.sensitiveActionApprovalRegistry.revoke(it) }
            failureMessage = e.message ?: e.javaClass.simpleName
            AppLogger.error("diagnostic_authorization_or_execution_failed", "Root diagnostic did not complete", mapOf("type" to kind, "exception" to e.javaClass.simpleName))
        }
        try {
            if (rawResult == null) {
                val current = runtime.taskCoordinator.get(taskId)
                if (current?.state == TaskState.VALIDATING) runtime.taskCoordinator.cancel(taskId)
                else if (current?.state == TaskState.RUNNING || current?.state == TaskState.VERIFYING) {
                    if (runtime.diagnosticCancellationRequested.get()) runtime.taskCoordinator.cancel(taskId)
                    else runtime.taskCoordinator.recordExecutionFailure(taskId)
                }
            } else if (processStarted) {
                val authorizedInvocation = invocation
                val evidence = authorizedInvocation?.completeRootDiagnostic(rawResult!!)
                if (authorizedInvocation == null || evidence == null) {
                    runtime.taskCoordinator.recordExecutionFailure(taskId)
                    AppLogger.error("diagnostic_evidence_rejected", "Root result did not match its authorized invocation", mapOf("task_id" to taskId))
                } else {
                    val verification = runtime.verificationCoordinator.verify(evidence)
                    val completed = runtime.taskCoordinator.recordVerification(taskId, authorizedInvocation.identity, verification)
                    AppLogger.info("task_verification_recorded", "Diagnostic execution result classified", mapOf("task_id" to taskId, "task_state" to completed.state.name, "outcome" to completed.outcome.name))
                }
            } else if (runtime.diagnosticCancellationRequested.get()) runtime.taskCoordinator.cancel(taskId)
            else runtime.taskCoordinator.recordExecutionFailure(taskId)
        } catch (e: Exception) {
            failureMessage = "Lifecycle persistence/closure failed: ${e.javaClass.simpleName}"
            val runtimeFault = runtime.taskCoordinator.recordRuntimeClosureFailure(taskId, e)
            closureFailureNotice = if (runtimeFault != null) {
                "WARNING: The Root operation has stopped, but its final task state could not be saved. " +
                    "The last durable state is ${runtimeFault.lastDurableState}. Review this result; it is not a confirmed task-history completion."
            } else {
                "WARNING: Task lifecycle closure could not be saved. Review task history before relying on this result."
            }
            AppLogger.error("diagnostic_lifecycle_closure_failed", "Diagnostic result could not be committed to task history", mapOf("task_id" to taskId, "exception" to e.javaClass.simpleName))
        }
        val baseResult = rawResult?.let {
            val display = RootCommandResultFormatter.format(it)
            if (kind == "report") DiagnosticOutputFormatter.formatDeviceReport(display) else display
        } ?: SettingsStore.text("授权或执行失败：${failureMessage ?: "未知错误"}", "Authorization or execution failed: ${failureMessage ?: "unknown error"}")
        val result = closureFailureNotice?.let { "$baseResult\n\n$it" } ?: baseResult
        if (kind == "logcat" && rawResult is RootCommandResult.Completed && rawResult!!.exitCode == 0 && !rawResult!!.outputTruncated) {
            runCatching { AppLogger.saveSystemSnapshot(rawResult!!.output) }
                .onFailure { AppLogger.warn("system_snapshot_save_failed", "System log snapshot could not be saved") }
        }
        if (runtime.diagnosticCancellationRequested.get()) AppLogger.info("diagnostic_cancelled", "Diagnostic cancellation completed", mapOf("task_id" to taskId, "process_started" to processStarted.toString()))
        AppLogger.info("diagnostic_finished", "Diagnostic finished", mapOf(
            "type" to kind, "elapsed_ms" to (System.currentTimeMillis() - started).toString(),
            "result_chars" to result.length.toString(), "task_id" to taskId,
            "task_state" to (runtime.taskCoordinator.get(taskId)?.state?.name ?: "unknown")
        ))
        runtime.latestDiagnostic = result
        runtime.publishCompletion(DiagnosticCompletion(taskId, kind, result, replyToChat))
    }
}
