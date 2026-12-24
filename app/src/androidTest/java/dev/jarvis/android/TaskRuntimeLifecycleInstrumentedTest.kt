package dev.jarvis.android

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.lifecycle.Lifecycle
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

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
}
