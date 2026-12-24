package dev.jarvis.android

import android.app.Application
import android.content.Context
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Process-owned task runtime. Activity recreation must not destroy task state,
 * authorization coordination, cancellation state or the worker executor.
 */
internal class TaskRuntime(context: Context) {
    val snapshotRepository = TaskSnapshotRepository(
        AtomicFileTaskSnapshotStore(File(context.filesDir, "task-recovery/snapshots.v1"))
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
    val recoveryReviewRepository = RecoveryReviewRepository(
        AtomicFileRecoveryReviewStore(File(context.filesDir, "task-recovery/review.v1"))
    )
    private val reviewInitialization: Result<Unit> = if (!snapshotStorageReady) {
        Result.failure(IllegalStateException("Primary task history is unavailable"))
    } else {
        try {
            recoveryReviewRepository.initialize(
                TaskRecoveryPresentation.reviewableTaskIds(snapshotRepository.all())
            )
            Result.success(Unit)
        } catch (failure: Exception) {
            // Preserve corrupt review bytes and keep primary task history operational.
            Result.failure(failure)
        }
    }
    val recoveryReviewStorageReady: Boolean = reviewInitialization.isSuccess
    val recoveryReviewStorageFailure: String? =
        reviewInitialization.exceptionOrNull()?.javaClass?.simpleName

    val taskCoordinator = TaskLifecycleCoordinator(repository = snapshotRepository)
    val authorizationGate = AuthorizedCapabilityGate()
    val authorizedTaskCoordinator = AuthorizedTaskCoordinator(taskCoordinator, authorizationGate)
    val verificationCoordinator = TaskVerificationCoordinator()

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
}

class JarvisApplication : Application() {
    internal lateinit var taskRuntime: TaskRuntime
        private set

    override fun onCreate() {
        super.onCreate()
        taskRuntime = TaskRuntime(applicationContext)
    }
}
