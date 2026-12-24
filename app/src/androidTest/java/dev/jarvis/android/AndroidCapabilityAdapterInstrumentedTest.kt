package dev.jarvis.android

import android.content.Intent
import android.provider.Settings
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AndroidCapabilityAdapterInstrumentedTest {
    @Test
    fun exactVisibleLauncherNameResolvesAndDispatchesItsExplicitPackage() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            scenario.onActivity { activity ->
                var dispatched: Intent? = null
                val adapter = AndroidCapabilityAdapter(activity) { intent -> dispatched = intent }
                val installedAppLabel = activity.applicationInfo
                    .loadLabel(activity.packageManager)
                    .toString()

                val result = adapter.launchInstalledApp(installedAppLabel)

                assertTrue(result is AndroidCapabilityResult.AppLaunchDispatched)
                result as AndroidCapabilityResult.AppLaunchDispatched
                assertEquals(installedAppLabel, result.label)
                assertEquals(activity.packageName, result.packageName)
                assertEquals(activity.packageName, dispatched?.component?.packageName)
                assertEquals(Intent.ACTION_MAIN, dispatched?.action)
                assertNotNull(dispatched?.categories?.firstOrNull { it == Intent.CATEGORY_LAUNCHER })
            }
        } finally {
            scenario.close()
        }
    }

    @Test
    fun resolvingAnAppIsNonDispatchingAndLaunchRejectsChangedPackageIdentity() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            scenario.onActivity { activity ->
                var dispatchCount = 0
                val adapter = AndroidCapabilityAdapter(activity) { dispatchCount += 1 }
                val installedAppLabel = activity.applicationInfo
                    .loadLabel(activity.packageManager)
                    .toString()

                val resolution = adapter.resolveInstalledApp(installedAppLabel)
                assertTrue(resolution is InstalledAppResolution.Resolved)
                assertEquals(0, dispatchCount)

                val changedTarget = InstalledAppTarget(installedAppLabel, "dev.jarvis.not.the.real.package")
                val launch = adapter.launchResolvedApp(changedTarget)
                assertTrue(launch === AndroidCapabilityResult.ResolvedTargetChanged)
                assertEquals(0, dispatchCount)
            }
        } finally {
            scenario.close()
        }
    }

    @Test
    fun unknownInstalledAppDoesNotDispatchAnyIntent() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            scenario.onActivity { activity ->
                var dispatchCount = 0
                val adapter = AndroidCapabilityAdapter(activity) { dispatchCount += 1 }

                val result = adapter.launchInstalledApp("JARVIS-APP-THAT-DOES-NOT-EXIST-9F3C")

                assertTrue(result is AndroidCapabilityResult.AppNotFound)
                assertEquals(0, dispatchCount)
            }
        } finally {
            scenario.close()
        }
    }

    @Test
    fun settingsActionUsesOnlyTheExpectedSystemSettingsIntent() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            scenario.onActivity { activity ->
                var dispatched: Intent? = null
                val adapter = AndroidCapabilityAdapter(activity) { intent -> dispatched = intent }

                val result = adapter.openSettings()

                assertTrue(result === AndroidCapabilityResult.SettingsDispatched)
                assertEquals(Settings.ACTION_SETTINGS, dispatched?.action)
                assertFalse(dispatched?.component != null)
            }
        } finally {
            scenario.close()
        }
    }

    @Test
    fun rejectedDispatchIsReportedAsFailureForSettingsAndAppLaunch() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            scenario.onActivity { activity ->
                val rejectingAdapter = AndroidCapabilityAdapter(activity) {
                    throw IllegalStateException("dispatch rejected")
                }
                val installedAppLabel = activity.applicationInfo
                    .loadLabel(activity.packageManager)
                    .toString()

                val settings = rejectingAdapter.openSettings()
                assertTrue(settings is AndroidCapabilityResult.Failed)
                settings as AndroidCapabilityResult.Failed
                assertEquals("IllegalStateException", settings.exceptionType)

                val app = rejectingAdapter.launchInstalledApp(installedAppLabel)
                assertTrue(app is AndroidCapabilityResult.Failed)
                app as AndroidCapabilityResult.Failed
                assertEquals("IllegalStateException", app.exceptionType)
            }
        } finally {
            scenario.close()
        }
    }
}
