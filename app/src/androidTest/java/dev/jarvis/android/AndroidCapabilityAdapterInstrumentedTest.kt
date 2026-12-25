package dev.jarvis.android

import android.content.Intent
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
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

                val result = adapter.launchInstalledApp("JARVIS-UNLISTED-APP-9F3C")

                assertTrue(result is AndroidCapabilityResult.AppNotFound)
                assertEquals(0, dispatchCount)
            }
        } finally {
            scenario.close()
        }
    }

    @Test
    fun chatComposerRoutesUnknownAppLaunchLocallyAndReportsExactNotFoundWithoutPrompt() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            scenario.onActivity { activity ->
                // Isolate this assertion from persisted first-use prompt state left by other tests.
                SettingsStore.appForegroundVerificationPromptPending = false
                SettingsStore.appForegroundVerificationLaunchPending = false

                val root = activity.window.decorView
                val input = findViews(root) {
                    it is EditText && it.hint?.toString() ==
                        SettingsStore.text("发送消息或描述任务…", "Message JARVIS or describe a task…")
                }.single() as EditText
                val send = findViews(root) {
                    it is TextView && it.isClickable && (it as TextView).text.toString() == "↑"
                }.single()

                input.setText("打开 JARVIS-UNLISTED-APP-9F3C")
                assertTrue(send.performClick())

                val expectedFeedback = SettingsStore.text(
                    "没有找到名称完全匹配的已安装应用：jarvis-unlisted-app-9f3c。未请求额外权限，也没有执行操作。",
                    "No installed app exactly matched “jarvis-unlisted-app-9f3c”. No additional permission was requested and nothing was launched."
                )
                assertTrue(findViews(activity.window.decorView) {
                    it is TextView && (it as TextView).text.toString().contains(expectedFeedback)
                }.isNotEmpty())
                assertFalse(SettingsStore.appForegroundVerificationPromptPending)
                assertFalse(SettingsStore.appForegroundVerificationLaunchPending)
            }
        } finally {
            scenario.close()
        }
    }

    @Test
    fun chatComposerShowsFirstUsePrivacyPromptForAnExactInstalledAppWithoutAuthorizingOrLaunching() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        var previousSettings: List<Boolean>? = null
        try {
            scenario.onActivity { activity ->
                previousSettings = listOf(
                    SettingsStore.appForegroundVerificationEnabled,
                    SettingsStore.appForegroundVerificationConsentChoiceRecorded,
                    SettingsStore.appForegroundVerificationPromptPending,
                    SettingsStore.appForegroundVerificationLaunchPending
                )
                SettingsStore.appForegroundVerificationEnabled = false
                SettingsStore.appForegroundVerificationConsentChoiceRecorded = false
                SettingsStore.appForegroundVerificationPromptPending = false
                SettingsStore.appForegroundVerificationLaunchPending = false

                val installedAppLabel = activity.applicationInfo
                    .loadLabel(activity.packageManager)
                    .toString()
                val input = findViews(activity.window.decorView) {
                    it is EditText && it.hint?.toString() ==
                        SettingsStore.text("发送消息或描述任务…", "Message JARVIS or describe a task…")
                }.single() as EditText
                val send = findViews(activity.window.decorView) {
                    it is TextView && it.isClickable && (it as TextView).text.toString() == "↑"
                }.single()

                input.setText("打开 $installedAppLabel")
                assertTrue(send.performClick())
            }

            val instrumentation = InstrumentationRegistry.getInstrumentation()
            instrumentation.waitForIdleSync()
            val root = instrumentation.uiAutomation.rootInActiveWindow
            val expectedTitle = SettingsStore.text(
                "开启应用前台验证？",
                "Enable app foreground verification?"
            )
            val expectedPrivacyPhrase = SettingsStore.text("使用情况访问权限", "Usage Access")
            assertTrue(accessibilityTreeContainsText(root, expectedTitle))
            assertTrue(accessibilityTreeContainsText(root, expectedPrivacyPhrase))
            assertTrue(SettingsStore.appForegroundVerificationPromptPending)
            assertFalse(SettingsStore.appForegroundVerificationLaunchPending)
        } finally {
            scenario.close()
            previousSettings?.let { previous ->
                SettingsStore.appForegroundVerificationEnabled = previous[0]
                SettingsStore.appForegroundVerificationConsentChoiceRecorded = previous[1]
                SettingsStore.appForegroundVerificationPromptPending = previous[2]
                SettingsStore.appForegroundVerificationLaunchPending = previous[3]
            }
        }
    }

    @Test
    fun cancellingFirstUseForegroundVerificationDoesNotLaunchOrRecordAConsentChoice() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        var previousSettings: List<Boolean>? = null
        try {
            scenario.onActivity { activity ->
                previousSettings = listOf(
                    SettingsStore.appForegroundVerificationEnabled,
                    SettingsStore.appForegroundVerificationConsentChoiceRecorded,
                    SettingsStore.appForegroundVerificationPromptPending,
                    SettingsStore.appForegroundVerificationLaunchPending
                )
                SettingsStore.appForegroundVerificationEnabled = false
                SettingsStore.appForegroundVerificationConsentChoiceRecorded = false
                SettingsStore.appForegroundVerificationPromptPending = false
                SettingsStore.appForegroundVerificationLaunchPending = false

                val installedAppLabel = activity.applicationInfo
                    .loadLabel(activity.packageManager)
                    .toString()
                val input = findViews(activity.window.decorView) {
                    it is EditText && it.hint?.toString() ==
                        SettingsStore.text("发送消息或描述任务…", "Message JARVIS or describe a task…")
                }.single() as EditText
                val send = findViews(activity.window.decorView) {
                    it is TextView && it.isClickable && (it as TextView).text.toString() == "↑"
                }.single()

                input.setText("打开 $installedAppLabel")
                assertTrue(send.performClick())
            }

            val instrumentation = InstrumentationRegistry.getInstrumentation()
            instrumentation.waitForIdleSync()
            assertTrue(
                "The first-use dialog's cancel action must be discoverable and clickable.",
                clickAccessibilityText(
                    SettingsStore.text("取消本次操作", "Cancel this action")
                )
            )
            instrumentation.waitForIdleSync()

            scenario.onActivity { activity ->
                assertFalse(SettingsStore.appForegroundVerificationEnabled)
                assertFalse(SettingsStore.appForegroundVerificationPromptPending)
                assertFalse(SettingsStore.appForegroundVerificationLaunchPending)
                // Cancellation is not a consent choice; a later launch may explain the option again.
                assertFalse(SettingsStore.appForegroundVerificationConsentChoiceRecorded)

                val expectedFeedback = SettingsStore.text(
                    "本次操作已取消，应用未启动，也没有更改 Usage Access 权限。",
                    "This action was cancelled. The app was not launched, and Usage Access permissions were not changed."
                )
                assertTrue(findViews(activity.window.decorView) {
                    it is TextView && (it as TextView).text.toString().contains(expectedFeedback)
                }.isNotEmpty())
            }
        } finally {
            scenario.close()
            previousSettings?.let { previous ->
                SettingsStore.appForegroundVerificationEnabled = previous[0]
                SettingsStore.appForegroundVerificationConsentChoiceRecorded = previous[1]
                SettingsStore.appForegroundVerificationPromptPending = previous[2]
                SettingsStore.appForegroundVerificationLaunchPending = previous[3]
            }
        }
    }

    private fun clickAccessibilityText(expected: String): Boolean {
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation

        fun clickMatchingNode(node: AccessibilityNodeInfo): Boolean {
            val matchesExpectedText =
                node.text?.toString()?.contains(expected) == true ||
                    node.contentDescription?.toString()?.contains(expected) == true
            if (matchesExpectedText) {
                var candidate: AccessibilityNodeInfo? = node
                while (candidate != null) {
                    if (candidate.isClickable &&
                        candidate.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                    ) return true
                    candidate = candidate.parent
                }
            }
            for (index in 0 until node.childCount) {
                val child = node.getChild(index) ?: continue
                if (clickMatchingNode(child)) return true
            }
            return false
        }

        // AlertDialog may occupy a separate accessibility window; rootInActiveWindow
        // is not guaranteed to refer to that window.
        return automation.windows
            .asSequence()
            .mapNotNull(AccessibilityWindowInfo::getRoot)
            .any(::clickMatchingNode)
    }

    private fun accessibilityTreeContainsText(
        node: AccessibilityNodeInfo?,
        expected: String
    ): Boolean {
        if (node == null) return false
        if (node.text?.toString()?.contains(expected) == true ||
            node.contentDescription?.toString()?.contains(expected) == true
        ) return true
        for (index in 0 until node.childCount) {
            if (accessibilityTreeContainsText(node.getChild(index), expected)) return true
        }
        return false
    }

    private fun findViews(root: View, predicate: (View) -> Boolean): List<View> {
        val matches = mutableListOf<View>()
        fun visit(view: View) {
            if (predicate(view)) matches += view
            if (view is ViewGroup) {
                for (index in 0 until view.childCount) visit(view.getChildAt(index))
            }
        }
        visit(root)
        return matches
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
