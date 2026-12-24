package dev.jarvis.android

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertSame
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
}
