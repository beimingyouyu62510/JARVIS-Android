package dev.jarvis.android

import android.content.Context
import android.content.ContextWrapper
import androidx.test.core.app.ApplicationProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.lifecycle.Lifecycle
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class TaskRuntimeLifecycleInstrumentedTest {
    @Test
    fun processRuntimeSurvivesMainActivityRecreation() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            lateinit var originalRuntime: TaskRuntime
            scenario.onActivity { activity ->
                originalRuntime = (activity.application as JarvisApplication).taskRuntime
            }

            scenario.recreate()

            scenario.onActivity { recreatedActivity ->
                val currentRuntime = (recreatedActivity.application as JarvisApplication).taskRuntime
                assertSame(originalRuntime, currentRuntime)
            }
        } finally {
            scenario.close()
        }
    }

    @Test
    fun completionPublishedWhileActivityStoppedIsDeliveredAfterResume() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            lateinit var runtime: TaskRuntime
            scenario.onActivity { activity ->
                runtime = (activity.application as JarvisApplication).taskRuntime
            }

            // CREATED stops the Activity and unregisters its completion listener.
            scenario.moveToState(Lifecycle.State.CREATED)
            runtime.busy.set(true)
            runtime.publishCompletion(
                DiagnosticCompletion(
                    taskId = "instrumented-background-completion",
                    kind = "root",
                    result = "background-completion-delivered",
                    replyToChat = false
                )
            )

            assertTrue(runtime.busy.get())

            scenario.moveToState(Lifecycle.State.RESUMED)
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()

            assertFalse(runtime.busy.get())
            assertEquals("background-completion-delivered", runtime.latestDiagnostic)
        } finally {
            scenario.close()
        }
    }

    private fun isolatedRuntimeContext(label: String): Pair<File, Context> {
        val base = ApplicationProvider.getApplicationContext<Context>()
        val root = File(base.cacheDir, "jarvis-review-runtime-$label").apply {
            deleteRecursively()
            mkdirs()
        }
        val isolated = object : ContextWrapper(base) {
            override fun getFilesDir(): File = root
        }
        return root to isolated
    }

    private fun attentionSnapshot() = TaskRecoverySnapshot(
        taskId = "recovered-attention-task",
        capabilityId = "device.report",
        state = TaskState.NEEDS_ATTENTION,
        outcome = TaskExecutionOutcome.NEEDS_ATTENTION,
        revision = 2L,
        createdAtMillis = 100L,
        updatedAtMillis = 200L,
        dispatchStartedAtMillis = 150L
    )

    @Test
    fun currentSessionNeedsAttentionTaskCanBeReviewedAndSurvivesRuntimeRestart() {
        val (root, context) = isolatedRuntimeContext("current-session-review")
        val runtime = TaskRuntime(context)
        var reopened: TaskRuntime? = null
        try {
            val created = runtime.taskCoordinator.createForAuthorization("app.launch")
            runtime.taskCoordinator.beginAuthorizedExecution(created.taskId)
            val identity = runtime.taskCoordinator.executionIdentity(created.taskId)!!
            runtime.taskCoordinator.recordDispatched(created.taskId)
            runtime.taskCoordinator.recordVerification(created.taskId, identity, TaskVerificationResult.NEEDS_ATTENTION)

            assertEquals(TaskState.NEEDS_ATTENTION, runtime.snapshotRepository.get(created.taskId)?.state)
            assertEquals(RecoveryReviewState.NOT_REVIEWED, runtime.recoveryReviewState(created.taskId))
            runtime.recordRecoveryReview(created.taskId, RecoveryReviewState.USER_REPORTED_COMPLETED, nowMillis = 300L)
            assertEquals(TaskState.NEEDS_ATTENTION, runtime.snapshotRepository.get(created.taskId)?.state)
            runtime.worker.shutdownNow()

            val reopenedRuntime = TaskRuntime(context)
            reopened = reopenedRuntime
            assertTrue(reopenedRuntime.snapshotStorageReady)
            assertEquals(RecoveryReviewState.USER_REPORTED_COMPLETED, reopenedRuntime.recoveryReviewState(created.taskId))
            assertEquals(TaskState.NEEDS_ATTENTION, reopenedRuntime.snapshotRepository.get(created.taskId)?.state)
        } finally {
            runtime.worker.shutdownNow()
            reopened?.worker?.shutdownNow()
            root.deleteRecursively()
        }
    }


    @Test
    fun recoveredTaskCannotBeReauthorizedAndTakeoverUsesFreshTaskIdentity() {
        val (root, context) = isolatedRuntimeContext("restored-task-no-replay")
        val firstRuntime = TaskRuntime(context)
        var secondRuntime: TaskRuntime? = null
        try {
            val oldTask = firstRuntime.taskCoordinator.createForAuthorization("app.launch")
            firstRuntime.taskCoordinator.beginAuthorizedExecution(oldTask.taskId)
            assertEquals(TaskState.RUNNING, firstRuntime.snapshotRepository.get(oldTask.taskId)?.state)
            firstRuntime.worker.shutdownNow()

            val reopened = TaskRuntime(context)
            secondRuntime = reopened
            assertTrue(reopened.snapshotStorageReady)
            assertEquals(TaskState.NEEDS_ATTENTION, reopened.snapshotRepository.get(oldTask.taskId)?.state)
            assertEquals(null, reopened.taskCoordinator.get(oldTask.taskId))

            val command = (CapabilityRegistry.validate(
                CapabilityRequest("app.launch", mapOf("label" to "Settings"))
            ) as CapabilityValidation.Accepted).let {
                LocalTaskCommand.InvokeCapability(it.definition, it.arguments, intentConfidence = 95)
            }
            val replay = reopened.authorizedTaskCoordinator.authorizeExisting(
                oldTask.taskId, command, null, null, null
            ) as AuthorizedTaskStartResult.Rejected
            assertEquals("UNKNOWN_TASK", replay.reason)

            val takeoverTask = reopened.taskCoordinator.createForAuthorization("app.launch")
            assertNotEquals(oldTask.taskId, takeoverTask.taskId)
            val takeover = reopened.authorizedTaskCoordinator.authorizeExisting(
                takeoverTask.taskId, command, null, null, null
            ) as AuthorizedTaskStartResult.Authorized
            assertEquals(takeoverTask.taskId, takeover.task.taskId)
            assertEquals(TaskState.RUNNING, takeover.task.state)
        } finally {
            firstRuntime.worker.shutdownNow()
            secondRuntime?.worker?.shutdownNow()
            root.deleteRecursively()
        }
    }

    @Test
    fun terminalSnapshotKeepsItsPersistedReviewReferenceAcrossRuntimeRestart() {
        val (root, context) = isolatedRuntimeContext("terminal-review-reference")
        val snapshotFile = File(root, "task-recovery/snapshots.v1")
        val reviewFile = File(root, "task-recovery/review.v1")
        val terminal = TaskRecoverySnapshot(
            taskId = "reviewed-terminal-task",
            capabilityId = "device.report",
            state = TaskState.CANCELLED,
            outcome = TaskExecutionOutcome.CANCELLED,
            revision = 2L,
            createdAtMillis = 100L,
            updatedAtMillis = 200L,
            dispatchStartedAtMillis = null
        )
        AtomicFileTaskSnapshotStore(snapshotFile).save(listOf(terminal))
        AtomicFileRecoveryReviewStore(reviewFile).save(
            listOf(
                RecoveryReviewRecord(
                    taskId = terminal.taskId,
                    state = RecoveryReviewState.USER_REPORTED_NOT_COMPLETED,
                    updatedAtMillis = 250L
                )
            )
        )

        val runtime = TaskRuntime(context)
        try {
            assertTrue(runtime.snapshotStorageReady)
            assertTrue(runtime.recoveryReviewStorageReady)
            assertEquals(terminal, runtime.snapshotRepository.get(terminal.taskId))
            assertEquals(
                RecoveryReviewState.USER_REPORTED_NOT_COMPLETED,
                runtime.recoveryReviewRepository.get(terminal.taskId)
            )
        } finally {
            runtime.worker.shutdownNow()
            root.deleteRecursively()
        }
    }

    @Test
    fun corruptSecondaryReviewStoreDoesNotHideHealthyPrimaryHistory() {
        val (root, context) = isolatedRuntimeContext("corrupt-secondary")
        val snapshotFile = File(root, "task-recovery/snapshots.v1")
        val reviewFile = File(root, "task-recovery/review.v1")
        val snapshot = attentionSnapshot()
        AtomicFileTaskSnapshotStore(snapshotFile).save(listOf(snapshot))
        val corruptReviewBytes = "corrupt-review-metadata".toByteArray()
        reviewFile.writeBytes(corruptReviewBytes)

        val runtime = TaskRuntime(context)
        try {
            assertTrue(runtime.snapshotStorageReady)
            assertFalse(runtime.recoveryReviewStorageReady)
            assertEquals("IllegalArgumentException", runtime.recoveryReviewStorageFailure)
            assertEquals(snapshot, runtime.snapshotRepository.all().single())
            assertArrayEquals(corruptReviewBytes, reviewFile.readBytes())
        } finally {
            runtime.worker.shutdownNow()
            root.deleteRecursively()
        }
    }

    @Test
    fun unavailablePrimaryHistoryDoesNotRewriteSecondaryReviewFile() {
        val (root, context) = isolatedRuntimeContext("corrupt-primary")
        val snapshotFile = File(root, "task-recovery/snapshots.v1")
        val reviewFile = File(root, "task-recovery/review.v1")
        snapshotFile.parentFile?.mkdirs()
        snapshotFile.writeText("corrupt-primary-history")
        val untouchedReviewBytes = "existing-review-bytes".toByteArray()
        reviewFile.writeBytes(untouchedReviewBytes)

        val runtime = TaskRuntime(context)
        try {
            assertFalse(runtime.snapshotStorageReady)
            assertFalse(runtime.recoveryReviewStorageReady)
            assertEquals("PrimaryTaskHistoryUnavailable", runtime.recoveryReviewStorageFailure)
            assertArrayEquals(untouchedReviewBytes, reviewFile.readBytes())
            assertThrows(IllegalStateException::class.java) {
                runtime.snapshotRepository.all()
            }
        } finally {
            runtime.worker.shutdownNow()
            root.deleteRecursively()
        }
    }

    @Test
    fun failedReviewWriteLeavesAuthoritativeRecoverySnapshotUnchanged() {
        val (root, context) = isolatedRuntimeContext("write-failure")
        val snapshotFile = File(root, "task-recovery/snapshots.v1")
        val reviewFile = File(root, "task-recovery/review.v1")
        val snapshot = attentionSnapshot()
        AtomicFileTaskSnapshotStore(snapshotFile).save(listOf(snapshot))

        val backingStore = AtomicFileRecoveryReviewStore(reviewFile)
        val failingStore = object : RecoveryReviewStore {
            override fun load(): List<RecoveryReviewRecord> = backingStore.load()

            override fun save(records: List<RecoveryReviewRecord>) {
                throw IOException("injected review write failure")
            }
        }
        val runtime = TaskRuntime(context, failingStore)
        try {
            assertTrue(runtime.snapshotStorageReady)
            assertTrue(runtime.recoveryReviewStorageReady)

            assertThrows(IOException::class.java) {
                runtime.recordRecoveryReview(
                    snapshot.taskId,
                    RecoveryReviewState.USER_REPORTED_COMPLETED,
                    nowMillis = 300L
                )
            }

            assertEquals(snapshot, runtime.snapshotRepository.get(snapshot.taskId))
            assertEquals(
                RecoveryReviewState.NOT_REVIEWED,
                runtime.recoveryReviewRepository.get(snapshot.taskId)
            )
        } finally {
            runtime.worker.shutdownNow()
            root.deleteRecursively()
        }
    }


    @Test
    fun recreatedActivityReportsPendingLaunchAsInterruptedWithoutReplayingIt() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            scenario.onActivity {
                SettingsStore.appForegroundVerificationSetupPending = false
                SettingsStore.appForegroundVerificationLaunchPending = true
            }

            scenario.recreate()
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()

            scenario.onActivity { activity ->
                assertFalse(SettingsStore.appForegroundVerificationLaunchPending)
                val field = MainActivity::class.java.getDeclaredField("chatMessages")
                field.isAccessible = true
                @Suppress("UNCHECKED_CAST")
                val messages = field.get(activity) as MutableList<Pair<Boolean, String>>
                assertTrue(messages.any { (_, message) ->
                    message.contains("上次") || message.contains("previous app-launch request")
                })
            }
        } finally {
            scenario.onActivity {
                SettingsStore.appForegroundVerificationSetupPending = false
                SettingsStore.appForegroundVerificationLaunchPending = false
            }
            scenario.close()
        }
    }

    @Test
    fun recreatedActivityReportsPendingFirstUsePromptAsInterruptedWithoutReplayingIt() {
        InstrumentationRegistry.getInstrumentation().targetContext
            .getSharedPreferences("jarvis_settings", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("app_foreground_verification_prompt_pending", false)
            .commit()
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            scenario.onActivity {
                SettingsStore.appForegroundVerificationPromptPending = true
            }

            scenario.recreate()
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()

            scenario.onActivity { activity ->
                assertFalse(SettingsStore.appForegroundVerificationPromptPending)
                val field = MainActivity::class.java.getDeclaredField("chatMessages")
                field.isAccessible = true
                @Suppress("UNCHECKED_CAST")
                val messages = field.get(activity) as MutableList<Pair<Boolean, String>>
                assertTrue(messages.any { (_, message) ->
                    message.contains("刚才的打开应用请求因应用界面重建") ||
                        message.contains("previous app-launch request was interrupted")
                })
            }
        } finally {
            scenario.onActivity {
                SettingsStore.appForegroundVerificationPromptPending = false
            }
            scenario.close()
        }
    }

    @Test
    fun settingsOnlyReturnDoesNotReportAnInterruptedAppLaunch() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            scenario.onActivity {
                SettingsStore.appForegroundVerificationLaunchPending = false
                SettingsStore.appForegroundVerificationSetupPending = true
            }

            scenario.recreate()
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()

            scenario.onActivity { activity ->
                assertFalse(SettingsStore.appForegroundVerificationSetupPending)
                assertFalse(SettingsStore.appForegroundVerificationLaunchPending)
                val field = MainActivity::class.java.getDeclaredField("chatMessages")
                field.isAccessible = true
                @Suppress("UNCHECKED_CAST")
                val messages = field.get(activity) as MutableList<Pair<Boolean, String>>
                assertFalse(messages.any { (_, message) ->
                    message.contains("上次") || message.contains("previous app-launch request")
                })
            }
        } finally {
            scenario.onActivity {
                SettingsStore.appForegroundVerificationSetupPending = false
                SettingsStore.appForegroundVerificationLaunchPending = false
            }
            scenario.close()
        }
    }

}
