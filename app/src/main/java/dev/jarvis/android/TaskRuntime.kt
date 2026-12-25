package dev.jarvis.android

import android.app.Application
import android.content.Context
import java.io.File
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Process-owned task runtime. Activity recreation must not destroy task state,
 * authorization coordination, cancellation state or the worker executor.
 */
internal class TaskRuntime(
    context: Context,
    reviewStore: RecoveryReviewStore = AtomicFileRecoveryReviewStore(
        File(context.filesDir, "task-recovery/review.v1")
    )
) {
    // Initialize the secondary review repository first so snapshot retention can protect
    // every task ID that has durable user-review metadata.
    val recoveryReviewRepository = RecoveryReviewRepository(reviewStore)
    val snapshotRepository = TaskSnapshotRepository(
        store = AtomicFileTaskSnapshotStore(File(context.filesDir, "task-recovery/snapshots.v1")),
        protectedSnapshotTaskIds = { recoveryReviewRepository.retainedTaskIdsOrNull() }
    )
    private val initialization: Result<List<TaskRecoveryResult>> = try {
        Result.success(snapshotRepository.initialize())
    } catch (failure: Exception) {
        // Do not swallow VM-fatal Errors; ordinary storage/format failures degrade safely.
        Result.failure(failure)
    }
    val recoveryResults: List<TaskRecoveryResult> = initialization.getOrDefault(emptyList())
    val snapshotStorageReady: Boolean = initialization.isSuccess
    val snapshotStorageFailure: String? = initialization.exceptionOrNull()?.javaClass?.simpleName

    // Review metadata is deliberately isolated from the authoritative execution history.
    // A review-store failure must never disable task execution or hide recovered snapshots.
    private val reviewInitialization = initializeRecoveryReviewSafely(
        repository = recoveryReviewRepository,
        knownTaskIds = if (snapshotStorageReady) {
            snapshotRepository.all().mapTo(linkedSetOf()) { it.taskId }
        } else {
            emptySet()
        },
        primarySnapshotStorageReady = snapshotStorageReady
    )
    val recoveryReviewStorageReady: Boolean = reviewInitialization.ready
    val recoveryReviewStorageFailure: String? = reviewInitialization.failureType

    // Process-scoped only: approval tickets/proofs never survive process death.
    val aiProposalApprovalRegistry = AiProposalApprovalRegistry(
        (context.applicationContext as? JarvisApplication)?.processSessionId ?: UUID.randomUUID().toString()
    )

    val sensitiveActionApprovalRegistry = SensitiveActionApprovalRegistry(
        (context.applicationContext as? JarvisApplication)?.processSessionId ?: UUID.randomUUID().toString()
    )

    val aiCredentialStore = AiCredentialStore(context.applicationContext)
    val aiPlanningCoordinator = AiPlanningCoordinator(planner = { userText ->
        OpenAiCompatibleTaskPlanner(aiCredentialStore).plan(userText)
    })

    fun addAiPlanningListener(listener: AiPlanningCompletionListener) = aiPlanningCoordinator.addListener(listener)
    fun removeAiPlanningListener(listener: AiPlanningCompletionListener) = aiPlanningCoordinator.removeListener(listener)
    fun dispatchPendingAiPlanning() = aiPlanningCoordinator.dispatchPending()

    val taskCoordinator = TaskLifecycleCoordinator(repository = snapshotRepository)
    val authorizationGate = AuthorizedCapabilityGate(
        ExecutionAuthorizationBroker(
            consumeSensitiveApproval = { proof, challengeId, request ->
                sensitiveActionApprovalRegistry.consume(
                    proof = proof,
                    challengeId = challengeId,
                    taskId = request.taskId,
                    stepId = request.stepId,
                    capabilityId = request.capabilityId,
                    arguments = request.arguments
                )
            }
        )
    )
    val authorizedTaskCoordinator = AuthorizedTaskCoordinator(
        taskCoordinator, authorizationGate, aiProposalApprovalRegistry, sensitiveActionApprovalRegistry
    )
    val verificationCoordinator = TaskVerificationCoordinator()
    // Ephemeral Accessibility authorization; deliberately never persisted or restored.
    val accessibilitySessions = AccessibilitySessionRegistry()

    val worker = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "jarvis-task-worker").apply { isDaemon = false }
    }
    val busy = AtomicBoolean(false)
    val diagnosticCancellationRequested = AtomicBoolean(false)

    @Volatile
    var latestDiagnostic: String = "No diagnostic has been run yet."

    private val completionMailbox = DiagnosticCompletionMailbox()
    fun addCompletionListener(listener: DiagnosticCompletionListener) = completionMailbox.addListener(listener)
    fun removeCompletionListener(listener: DiagnosticCompletionListener) = completionMailbox.removeListener(listener)
    fun dispatchPendingCompletions() = completionMailbox.dispatchPending()
    fun acknowledgeCompletion(taskId: String) = completionMailbox.acknowledge(taskId)
    fun publishCompletion(event: DiagnosticCompletion) = completionMailbox.publish(event)

    private val androidCapabilityCompletionMailbox = AndroidCapabilityCompletionMailbox()
    fun addAndroidCapabilityCompletionListener(listener: AndroidCapabilityCompletionListener) =
        androidCapabilityCompletionMailbox.addListener(listener)
    fun removeAndroidCapabilityCompletionListener(listener: AndroidCapabilityCompletionListener) =
        androidCapabilityCompletionMailbox.removeListener(listener)
    fun dispatchPendingAndroidCapabilityCompletions() = androidCapabilityCompletionMailbox.dispatchPending()
    fun acknowledgeAndroidCapabilityCompletion(taskId: String) =
        androidCapabilityCompletionMailbox.acknowledge(taskId)
    fun pendingAndroidCapabilityCompletion(taskId: String): AndroidCapabilityCompletion? =
        androidCapabilityCompletionMailbox.get(taskId)
    fun publishAndroidCapabilityCompletion(event: AndroidCapabilityCompletion) =
        androidCapabilityCompletionMailbox.publish(event)

    /** Register and read review metadata only for a persisted unresolved task. */
    fun recoveryReviewState(taskId: String): RecoveryReviewState? {
        if (!recoveryReviewStorageReady) return null
        val snapshot = snapshotRepository.get(taskId) ?: return null
        if (snapshot.state != TaskState.NEEDS_ATTENTION) return null
        recoveryReviewRepository.registerKnownTask(taskId)
        return recoveryReviewRepository.get(taskId)
    }

    fun recordRecoveryReview(taskId: String, state: RecoveryReviewState, nowMillis: Long = System.currentTimeMillis()) {
        check(recoveryReviewStorageReady) { "Recovery review storage is unavailable" }
        check(snapshotRepository.get(taskId)?.state == TaskState.NEEDS_ATTENTION) {
            "Only a retained NEEDS_ATTENTION task can be reviewed"
        }
        recoveryReviewRepository.registerKnownTask(taskId)
        val previousTimestamp = recoveryReviewRepository.all()
            .firstOrNull { it.taskId == taskId }
            ?.updatedAtMillis ?: 0L
        recoveryReviewRepository.put(taskId, state, maxOf(nowMillis, previousTimestamp))
    }
}

class JarvisApplication : Application() {
    /** Unique to this Android process; intentionally not persisted across process death. */
    internal val processSessionId: String = UUID.randomUUID().toString()

    internal lateinit var taskRuntime: TaskRuntime
        private set

    override fun onCreate() {
        super.onCreate()
        taskRuntime = TaskRuntime(applicationContext)
    }
}
