package dev.jarvis.android

import android.content.Intent
import android.os.ParcelFileDescriptor
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppForegroundObserverInstrumentedTest {
    @Test
    fun deniedUsageAccessDoesNotQueryUsageEvents() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            scenario.onActivity { activity ->
                var queryCount = 0
                val observer = AppForegroundObserver(
                    context = activity,
                    nowMillis = { 2_000L },
                    sleep = {},
                    queryEvents = { _, _, _ -> queryCount++; null },
                    accessGranted = { false }
                )
                val result = observer.awaitForeground("com.example.target", 1_000L)
                assertTrue(result is AppForegroundObservation.Unavailable)
                assertEquals(
                    AppForegroundObservation.Reason.ACCESS_NOT_GRANTED,
                    (result as AppForegroundObservation.Unavailable).reason
                )
                assertEquals(0, queryCount)
            }
        } finally {
            scenario.close()
        }
    }

    @Test
    fun revokedInAppConsentStopsFurtherUsageQueries() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            scenario.onActivity { activity ->
                var now = 2_000L
                var accessChecks = 0
                var queryCount = 0
                val observer = AppForegroundObserver(
                    context = activity,
                    nowMillis = { now },
                    sleep = { now += it },
                    queryEvents = { _, _, _ -> queryCount++; null },
                    accessGranted = { ++accessChecks == 1 }
                )
                val result = observer.awaitForeground(
                    expectedPackage = "com.example.target",
                    dispatchStartedAtMillis = 1_000L,
                    timeoutMillis = 600L,
                    pollIntervalMillis = 100L
                )
                assertTrue(result is AppForegroundObservation.Unavailable)
                assertEquals(
                    AppForegroundObservation.Reason.ACCESS_NOT_GRANTED,
                    (result as AppForegroundObservation.Unavailable).reason
                )
                assertEquals(1, queryCount)
                assertEquals(2, accessChecks)
            }
        } finally {
            scenario.close()
        }
    }

    @Test
    fun unavailableEventStreamNeverProducesPositiveObservation() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            scenario.onActivity { activity ->
                var now = 2_000L
                var queries = 0
                val observer = AppForegroundObserver(
                    context = activity,
                    nowMillis = { now },
                    sleep = { now += it },
                    queryEvents = { _, _, _ -> queries++; null },
                    accessGranted = { true }
                )
                val result = observer.awaitForeground(
                    expectedPackage = "com.example.target",
                    dispatchStartedAtMillis = 1_000L,
                    timeoutMillis = 600L,
                    pollIntervalMillis = 100L
                )
                assertTrue(result is AppForegroundObservation.Unavailable)
                assertEquals(
                    AppForegroundObservation.Reason.EVENTS_UNAVAILABLE,
                    (result as AppForegroundObservation.Unavailable).reason
                )
                assertTrue(queries > 0)
                assertFalse(result is AppForegroundObservation.Observed)
            }
        } finally {
            scenario.close()
        }
    }

    @Test
    fun grantedUsageAccessObservesTheRealForegroundHomePackage() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        var previousAppOpMode = "default"
        var appOpChanged = false
        try {
            scenario.onActivity { activity ->
                val packageName = activity.packageName
                val currentMode = executeShellCommand("appops get $packageName GET_USAGE_STATS")
                previousAppOpMode = Regex("GET_USAGE_STATS:\\s*(\\w+)")
                    .find(currentMode)?.groupValues?.get(1) ?: "default"

                executeShellCommand("appops set $packageName GET_USAGE_STATS allow")
                appOpChanged = true
                assertTrue(
                    "Usage Access must be granted to the test app before observing.",
                    AppForegroundObserver.hasUsageAccess(activity)
                )

                val homeIntent = Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_HOME)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                val homePackage = activity.packageManager
                    .resolveActivity(homeIntent, 0)?.activityInfo?.packageName
                assertNotNull("The emulator must provide a HOME activity.", homePackage)
                assertFalse("HOME must be a different package.", packageName == homePackage)

                val dispatchStartedAt = System.currentTimeMillis()
                activity.startActivity(homeIntent)
                val observation = AppForegroundObserver(activity).awaitForeground(
                    expectedPackage = homePackage!!,
                    dispatchStartedAtMillis = dispatchStartedAt,
                    timeoutMillis = 6_000L,
                    pollIntervalMillis = 200L
                )

                assertTrue(
                    "Expected a real ACTIVITY_RESUMED event for $homePackage, got $observation.",
                    observation is AppForegroundObservation.Observed
                )
                assertTrue(
                    "Foreground evidence must not predate the launch attempt.",
                    (observation as AppForegroundObservation.Observed).timestampMillis >= dispatchStartedAt
                )
            }
        } finally {
            if (appOpChanged) {
                val packageName = InstrumentationRegistry.getInstrumentation()
                    .targetContext.packageName
                executeShellCommand("appops set $packageName GET_USAGE_STATS $previousAppOpMode")
            }
            scenario.close()
        }
    }

    private fun executeShellCommand(command: String): String {
        val descriptor = InstrumentationRegistry.getInstrumentation()
            .uiAutomation.executeShellCommand(command)
        return ParcelFileDescriptor.AutoCloseInputStream(descriptor)
            .bufferedReader()
            .use { it.readText() }
    }
}
