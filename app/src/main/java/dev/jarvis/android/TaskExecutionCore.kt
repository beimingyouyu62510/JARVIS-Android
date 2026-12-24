package dev.jarvis.android

import java.util.concurrent.atomic.AtomicBoolean

data class TaskExecutionIdentity(val taskId: String, val stepId: String, val capabilityId: String, val attemptId: String) {
 init { require(taskId.isNotBlank()); require(stepId.isNotBlank()); require(capabilityId.isNotBlank()); require(attemptId.isNotBlank()) }
}

/**
 * Platform-independent task execution contracts.
 *
 * This module deliberately contains no Android, Root, Accessibility or AI calls.
 * It is the policy boundary between an untrusted plan and future platform adapters.
 */
 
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

    internal fun owns(evidence: CapabilityExecutionEvidence): Boolean =
        evidence.invocation === this &&
            completed.get() &&
            completionToken != null &&
            evidence.completionToken === completionToken &&
            verified.compareAndSet(false, true)

    companion object {
        internal fun issue(identity: TaskExecutionIdentity, route: CapabilityRoute) =
            AuthorizedExecutionHandle(identity, route)
    }
}

enum class TaskState {
    PROPOSED,
    VALIDATING,
    AWAITING_APPROVAL,
    RUNNING,
    AWAITING_USER,
    VERIFYING,
    SUCCEEDED,
    FAILED,
    CANCELLED,
    NEEDS_ATTENTION,
    BLOCKED
}

object TaskStateMachine {
    private val transitions = mapOf(
        TaskState.PROPOSED to setOf(TaskState.VALIDATING, TaskState.CANCELLED),
        TaskState.VALIDATING to setOf(
            TaskState.AWAITING_APPROVAL, TaskState.RUNNING, TaskState.AWAITING_USER,
            TaskState.FAILED, TaskState.BLOCKED, TaskState.CANCELLED, TaskState.NEEDS_ATTENTION
        ),
        TaskState.AWAITING_APPROVAL to setOf(
            TaskState.VALIDATING, TaskState.CANCELLED, TaskState.NEEDS_ATTENTION
        ),
        TaskState.RUNNING to setOf(
            TaskState.VERIFYING, TaskState.AWAITING_USER, TaskState.FAILED,
            TaskState.CANCELLED, TaskState.NEEDS_ATTENTION
        ),
        TaskState.AWAITING_USER to setOf(
            TaskState.VALIDATING, TaskState.CANCELLED, TaskState.NEEDS_ATTENTION
        ),
        TaskState.VERIFYING to setOf(
            TaskState.SUCCEEDED, TaskState.FAILED, TaskState.CANCELLED,
            TaskState.AWAITING_USER, TaskState.NEEDS_ATTENTION
        ),
        TaskState.NEEDS_ATTENTION to setOf(
            TaskState.VALIDATING, TaskState.CANCELLED, TaskState.FAILED
        )
    )

    fun canTransition(from: TaskState, to: TaskState): Boolean =
        transitions[from]?.contains(to) == true

    fun transition(
        from: TaskState,
        to: TaskState,
        decision: ExecutionDecision? = null
    ): TaskState {
        require(canTransition(from, to)) { "Invalid task transition: $from -> $to" }
        if (to == TaskState.RUNNING) {
            require(decision == ExecutionDecision.EXECUTE) {
                "A task can enter RUNNING only after an EXECUTE policy decision"
            }
        }
        return to
    }
}

enum class CapabilityRisk {
    READ_ONLY,
    REVERSIBLE_CHANGE,
    SENSITIVE_ACTION,
    DESTRUCTIVE_ACTION
}

enum class ExecutionDecision {
    EXECUTE,
    REQUEST_CONFIRMATION,
    HANDOFF_TO_USER,
    BLOCK_UNAVAILABLE,
    BLOCK_PERMISSION,
    BLOCK_DESTRUCTIVE
}

/**
 * Inputs are facts supplied by trusted app-side code, never directly by an AI response.
 * Confidence is 0..100 and describes confidence in the next concrete operation,
 * not confidence that the overall user request was understood.
 */
data class ExecutionContext(
    val risk: CapabilityRisk,
    val confidence: Int,
    val capabilityAvailable: Boolean,
    val permissionGranted: Boolean,
    val userApproved: Boolean = false,
    val destructiveActionsEnabled: Boolean = false
) {
    init {
        require(confidence in 0..100) { "Confidence must be between 0 and 100" }
    }
}

object ExecutionPolicy {
    const val AUTONOMOUS_CONFIDENCE_THRESHOLD = 85

    fun decide(context: ExecutionContext): ExecutionDecision {
        if (!context.capabilityAvailable) return ExecutionDecision.BLOCK_UNAVAILABLE
        if (!context.permissionGranted) return ExecutionDecision.BLOCK_PERMISSION
        if (context.risk == CapabilityRisk.DESTRUCTIVE_ACTION &&
            !context.destructiveActionsEnabled
        ) return ExecutionDecision.BLOCK_DESTRUCTIVE

        if (context.confidence < AUTONOMOUS_CONFIDENCE_THRESHOLD) {
            return ExecutionDecision.HANDOFF_TO_USER
        }

        return when (context.risk) {
            CapabilityRisk.READ_ONLY -> ExecutionDecision.EXECUTE
            CapabilityRisk.REVERSIBLE_CHANGE,
            CapabilityRisk.SENSITIVE_ACTION -> if (context.userApproved) {
                ExecutionDecision.EXECUTE
            } else {
                ExecutionDecision.REQUEST_CONFIRMATION
            }
            CapabilityRisk.DESTRUCTIVE_ACTION -> if (context.userApproved) {
                ExecutionDecision.EXECUTE
            } else {
                ExecutionDecision.REQUEST_CONFIRMATION
            }
        }
    }
}

/**
 * Compact reusable experience metadata. Raw screen recordings, credentials and
 * unrestricted interaction traces do not belong in this record.
 */
data class SkillExperience(
    val skillId: String,
    val appPackage: String,
    val appVersion: Long,
    val confidence: Int = 50,
    val successCount: Int = 0,
    val failureCount: Int = 0,
    val lastValidatedAtMillis: Long = 0L
) {
    init {
        require(skillId.isNotBlank())
        require(appPackage.isNotBlank())
        require(confidence in 0..100)
        require(successCount >= 0 && failureCount >= 0)
    }

    fun isUsableFor(packageName: String, version: Long): Boolean =
        appPackage == packageName &&
            appVersion == version &&
            confidence >= MIN_REUSE_CONFIDENCE &&
            successCount > failureCount

    fun recordVerifiedSuccess(nowMillis: Long): SkillExperience = copy(
        confidence = (confidence + SUCCESS_CONFIDENCE_STEP).coerceAtMost(100),
        successCount = successCount + 1,
        lastValidatedAtMillis = nowMillis
    )

    fun recordFailure(nowMillis: Long): SkillExperience = copy(
        confidence = (confidence - FAILURE_CONFIDENCE_STEP).coerceAtLeast(0),
        failureCount = failureCount + 1,
        lastValidatedAtMillis = nowMillis
    )

    companion object {
        const val MIN_REUSE_CONFIDENCE = 70
        private const val SUCCESS_CONFIDENCE_STEP = 10
        private const val FAILURE_CONFIDENCE_STEP = 20
    }
}
