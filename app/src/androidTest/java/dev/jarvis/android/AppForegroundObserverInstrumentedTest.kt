package dev.jarvis.android

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
}
