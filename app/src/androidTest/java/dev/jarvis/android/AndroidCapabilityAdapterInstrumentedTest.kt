package dev.jarvis.android

import android.app.AlertDialog
import android.content.Intent
import android.os.SystemClock
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import android.view.accessibility.AccessibilityNodeInfo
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
        var firstUseDialog: AlertDialog? = null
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
            val expectedTitle = SettingsStore.text(
                "开启应用前台验证？",
                "Enable app foreground verification?"
            )
            val expectedPrivacyPhrase = SettingsStore.text("使用情况访问权限", "Usage Access")
            scenario.onActivity { activity ->
                val dialog = activity.firstUseForegroundVerificationDialog
                assertNotNull("The first-use privacy dialog must be retained while visible.", dialog)
                assertTrue("The first-use privacy dialog must be showing.", dialog!!.isShowing)
                firstUseDialog = dialog
                val message = dialog.findViewById<android.widget.TextView>(android.R.id.message)
                assertTrue(findViews(dialog.window!!.decorView) {
                    it is TextView && it.text.toString() == expectedTitle
                }.isNotEmpty())
                assertTrue(message?.text?.contains(expectedPrivacyPhrase) == true)
            }
            assertTrue(SettingsStore.appForegroundVerificationPromptPending)
            assertFalse(SettingsStore.appForegroundVerificationLaunchPending)
        } finally {
            scenario.close()
            firstUseDialog?.let { dialog ->
                assertFalse("The first-use privacy dialog must be dismissed with its Activity.", dialog.isShowing)
            }
            previousSettings?.let { previous ->
                SettingsStore.appForegroundVerificationEnabled = previous[0]
                SettingsStore.appForegroundVerificationConsentChoiceRecorded = previous[1]
                SettingsStore.appForegroundVerificationPromptPending = previous[2]
                SettingsStore.appForegroundVerificationLaunchPending = previous[3]
            }
        }
    }

    // Keep this as a real-button interaction: it must exercise the production dialog listener.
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
            scenario.onActivity { activity ->
                val dialog = activity.firstUseForegroundVerificationDialog
                assertNotNull("The first-use privacy dialog must be retained while visible.", dialog)
                val cancelButton = dialog!!.getButton(AlertDialog.BUTTON_NEUTRAL)
                assertNotNull("The first-use dialog must expose its neutral cancel button.", cancelButton)
                assertTrue("The real dialog cancel button must accept a click.", cancelButton.performClick())
            }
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

    @Test
    fun continuingFirstUsePromptWithoutVerificationDispatchesOnceAndReportsUnverifiedLaunch() {
        var previous: List<Boolean>? = null
        var dispatchCount = 0
        var dispatchedPackage: String? = null
        var expectedPackage: String? = null
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            scenario.onActivity { activity ->
                previous = previousForegroundSettings()
                assertFalse(
                    "The API 35 emulator test must not begin with Usage Access granted.",
                    AppForegroundObserver.hasUsageAccess(activity)
                )
                expectedPackage = activity.packageName
                activity.appLaunchDispatchOverride = { intent ->
                    dispatchCount += 1
                    dispatchedPackage = intent.component?.packageName
                }
                SettingsStore.appForegroundVerificationEnabled = false
                SettingsStore.appForegroundVerificationConsentChoiceRecorded = false
                SettingsStore.appForegroundVerificationPromptPending = false
                SettingsStore.appForegroundVerificationSetupPending = false
                SettingsStore.appForegroundVerificationLaunchPending = false

                val label = activity.applicationInfo.loadLabel(activity.packageManager).toString()
                val input = findViews(activity.window.decorView) {
                    it is EditText && it.hint?.toString() ==
                        SettingsStore.text("发送消息或描述任务…", "Message JARVIS or describe a task…")
                }.single() as EditText
                val send = findViews(activity.window.decorView) {
                    it is TextView && it.isClickable && it.text.toString() == "↑"
                }.single()

                input.setText("打开 $label")
                assertTrue(send.performClick())
            }

            val instrumentation = InstrumentationRegistry.getInstrumentation()
            instrumentation.waitForIdleSync()
            scenario.onActivity { activity ->
                val dialog = activity.firstUseForegroundVerificationDialog
                assertNotNull("The first-use privacy prompt must appear before launch.", dialog)
                assertTrue(dialog!!.isShowing)
                assertEquals("No launch is allowed before the user chooses to continue.", 0, dispatchCount)
                val continueWithoutVerification = dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
                assertNotNull(continueWithoutVerification)
                assertTrue(continueWithoutVerification.performClick())
            }

            instrumentation.waitForIdleSync()
            assertEquals("The explicit Continue choice must dispatch exactly once.", 1, dispatchCount)
            assertEquals(
                "The dispatch must preserve the exact resolved package.",
                expectedPackage,
                dispatchedPackage
            )
            assertFalse(SettingsStore.appForegroundVerificationEnabled)
            assertTrue(SettingsStore.appForegroundVerificationConsentChoiceRecorded)
            assertFalse(SettingsStore.appForegroundVerificationPromptPending)
            assertFalse(SettingsStore.appForegroundVerificationLaunchPending)

            val expectedFeedback = SettingsStore.text(
                "尚未独立确认应用是否进入前台。",
                "the app's foreground entry has not been independently confirmed."
            )
            var feedbackVisible = false
            val deadline = SystemClock.uptimeMillis() + 5_000L
            while (!feedbackVisible && SystemClock.uptimeMillis() < deadline) {
                instrumentation.waitForIdleSync()
                scenario.onActivity { activity ->
                    feedbackVisible = findViews(activity.window.decorView) {
                        it is TextView && it.text.toString().contains(expectedFeedback)
                    }.isNotEmpty()
                }
                if (!feedbackVisible) SystemClock.sleep(50L)
            }
            assertTrue(
                "The user must be told that launch was requested but foreground entry was not verified.",
                feedbackVisible
            )
        } finally {
            scenario.close()
            previous?.let(::restoreForegroundSettings)
        }
    }

    private fun seedPendingSettingsReturn(activity: MainActivity): String {
        assertFalse("The API 35 emulator test requires Usage Access to remain ungranted.",
            AppForegroundObserver.hasUsageAccess(activity))
        val label = activity.applicationInfo.loadLabel(activity.packageManager).toString()
        val command = LocalTaskDispatcher.dispatch(LocalTaskPlanner.plan("打开 $label"))
            as LocalTaskCommand.InvokeCapability
        fun setPrivateField(name: String, value: Any?) {
            MainActivity::class.java.getDeclaredField(name).apply {
                isAccessible = true
                set(activity, value)
            }
        }
        setPrivateField("pendingForegroundSetupCommand", command)
        setPrivateField("pendingForegroundSetupTarget", InstalledAppTarget(label, activity.packageName))
        setPrivateField("pendingForegroundSetupConfirmationShown", false)
        SettingsStore.appForegroundVerificationEnabled = false
        SettingsStore.appForegroundVerificationConsentChoiceRecorded = true
        SettingsStore.appForegroundVerificationPromptPending = false
        SettingsStore.appForegroundVerificationSetupPending = true
        SettingsStore.appForegroundVerificationLaunchPending = true
        return label
    }

    private fun previousForegroundSettings() = listOf(
        SettingsStore.appForegroundVerificationEnabled,
        SettingsStore.appForegroundVerificationConsentChoiceRecorded,
        SettingsStore.appForegroundVerificationPromptPending,
        SettingsStore.appForegroundVerificationSetupPending,
        SettingsStore.appForegroundVerificationLaunchPending
    )

    private fun restoreForegroundSettings(previous: List<Boolean>) {
        SettingsStore.appForegroundVerificationEnabled = previous[0]
        SettingsStore.appForegroundVerificationConsentChoiceRecorded = previous[1]
        SettingsStore.appForegroundVerificationPromptPending = previous[2]
        SettingsStore.appForegroundVerificationSetupPending = previous[3]
        SettingsStore.appForegroundVerificationLaunchPending = previous[4]
    }

    @Test
    fun cancellingPostSettingsConfirmationDoesNotDispatchAppLaunch() {
        var previous: List<Boolean>? = null
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        var dispatchCount = 0
        try {
            scenario.onActivity { activity ->
                previous = previousForegroundSettings()
                activity.appLaunchDispatchOverride = { dispatchCount += 1 }
                seedPendingSettingsReturn(activity)
            }
            scenario.moveToState(androidx.lifecycle.Lifecycle.State.CREATED)
            scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()

            scenario.onActivity { activity ->
                val dialog = activity.postSettingsLaunchConfirmationDialog
                assertNotNull("Returning from settings must show a second confirmation.", dialog)
                assertTrue(dialog!!.isShowing)
                assertTrue(dialog.findViewById<android.widget.TextView>(android.R.id.message)
                    ?.text?.contains(SettingsStore.text(
                        "没有授予 Usage Access",
                        "Usage Access was not granted"
                    )) == true)
                assertEquals("The target app must not launch before the second confirmation.", 0, dispatchCount)
                val cancel = dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
                assertNotNull(cancel)
                assertTrue(cancel.performClick())
            }
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()

            assertEquals("Cancel must not dispatch the target app.", 0, dispatchCount)
            scenario.onActivity { activity ->
                assertFalse(SettingsStore.appForegroundVerificationLaunchPending)
                assertEquals(null, activity.postSettingsLaunchConfirmationDialog)
                assertTrue(findViews(activity.window.decorView) {
                    it is TextView && it.text.toString().contains(SettingsStore.text(
                        "已取消打开应用请求，没有执行操作。",
                        "App-launch request cancelled. Nothing was executed."
                    ))
                }.isNotEmpty())
            }
        } finally {
            scenario.close()
            previous?.let(::restoreForegroundSettings)
        }
    }

    @Test
    fun continuingPostSettingsConfirmationDispatchesExactlyOnceWithoutVerification() {
        var previous: List<Boolean>? = null
        var expectedPackageName: String? = null
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        var dispatchCount = 0
        var dispatchedPackage: String? = null
        try {
            scenario.onActivity { activity ->
                previous = previousForegroundSettings()
                expectedPackageName = activity.packageName
                activity.appLaunchDispatchOverride = { intent ->
                    dispatchCount += 1
                    dispatchedPackage = intent.component?.packageName
                }
                seedPendingSettingsReturn(activity)
            }
            scenario.moveToState(androidx.lifecycle.Lifecycle.State.CREATED)
            scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()

            scenario.onActivity { activity ->
                val dialog = activity.postSettingsLaunchConfirmationDialog
                assertNotNull("Returning from settings must show a second confirmation.", dialog)
                assertTrue(dialog!!.isShowing)
                assertEquals("The target app must not launch before the second confirmation.", 0, dispatchCount)
                val continueButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                assertNotNull(continueButton)
                assertTrue(continueButton.performClick())
            }
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()

            assertEquals(1, dispatchCount)
            assertEquals(
                "The explicitly confirmed target must be dispatched, not substituted.",
                expectedPackageName,
                dispatchedPackage
            )
            assertFalse(SettingsStore.appForegroundVerificationLaunchPending)
        } finally {
            scenario.close()
            previous?.let(::restoreForegroundSettings)
        }
    }

    @Test
    fun recreatingWhilePostSettingsConfirmationIsVisibleDoesNotReplayThePendingLaunch() {
        var previous: List<Boolean>? = null
        var previousDialog: AlertDialog? = null
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        var dispatchCount = 0
        try {
            scenario.onActivity { activity ->
                previous = previousForegroundSettings()
                activity.appLaunchDispatchOverride = { dispatchCount += 1 }
                seedPendingSettingsReturn(activity)
            }
            scenario.moveToState(androidx.lifecycle.Lifecycle.State.CREATED)
            scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()

            scenario.onActivity { activity ->
                assertNotNull(activity.postSettingsLaunchConfirmationDialog)
                assertTrue(activity.postSettingsLaunchConfirmationDialog!!.isShowing)
                previousDialog = activity.postSettingsLaunchConfirmationDialog
            }
            scenario.recreate()
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()

            assertFalse("The old Activity dialog must be dismissed during recreation.", previousDialog!!.isShowing)
            scenario.onActivity { activity ->
                assertEquals(0, dispatchCount)
                assertFalse(SettingsStore.appForegroundVerificationLaunchPending)
                assertEquals(null, activity.postSettingsLaunchConfirmationDialog)
                assertTrue(findViews(activity.window.decorView) {
                    it is TextView && it.text.toString().contains(SettingsStore.text(
                        "JARVIS 不会自动重放旧请求。",
                        "JARVIS will not replay the old request automatically."
                    ))
                }.isNotEmpty())
            }
        } finally {
            scenario.close()
            previous?.let(::restoreForegroundSettings)
        }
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

    @Test
    fun inlineRecoveryCardKeepsFeedbackSeparateAndDismissalPassive() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        var dispatchCount = 0
        try {
            scenario.onActivity { activity ->
                val runtime = (activity.application as JarvisApplication).taskRuntime
                activity.appLaunchDispatchOverride = { dispatchCount += 1 }

                val task = runtime.taskCoordinator.createForAuthorization("app.launch")
                runtime.taskCoordinator.beginAuthorizedExecution(task.taskId)
                val identity = runtime.taskCoordinator.executionIdentity(task.taskId)!!
                runtime.taskCoordinator.recordDispatched(task.taskId)
                runtime.taskCoordinator.recordVerification(
                    task.taskId, identity, TaskVerificationResult.NEEDS_ATTENTION
                )
                assertEquals(TaskState.NEEDS_ATTENTION, runtime.snapshotRepository.get(task.taskId)?.state)
                assertEquals(RecoveryReviewState.NOT_REVIEWED, runtime.recoveryReviewState(task.taskId))

                val home = findViews(activity.window.decorView) {
                    it is TextView && it.isClickable &&
                        it.text.toString() == SettingsStore.text("⌂  首页", "⌂  HOME")
                }.single()
                assertTrue(home.performClick())

                fun clickAppLaunchReview() {
                    val review = findViews(activity.window.decorView) {
                        it is TextView && it.tag == "recovery-review:${task.taskId}"
                    }.single()
                    assertTrue("The exact task's Review button must be enabled.", review.isEnabled)
                    assertTrue("The exact task's Review button must have a click listener.", review.hasOnClickListeners())
                    assertTrue(review.performClick())
                }

                clickAppLaunchReview()
                val explanation = SettingsStore.text(
                    "已请求打开应用，但 JARVIS 没能确认它是否进入前台。请查看手机当前状态。",
                    "JARVIS requested the app launch, but could not confirm that the app entered the foreground. Please check your phone."
                )
                assertTrue(findViews(activity.window.decorView) {
                    it is TextView && it.text.toString().contains(explanation)
                }.isNotEmpty())
                assertTrue(findViews(activity.window.decorView) {
                    it is TextView && it.text.toString() ==
                        SettingsStore.text("我反馈：已完成", "I report: completed")
                }.isNotEmpty())
                assertTrue(findViews(activity.window.decorView) {
                    it is TextView && it.text.toString() ==
                        SettingsStore.text("我反馈：未完成", "I report: not completed")
                }.isNotEmpty())
                assertTrue(findViews(activity.window.decorView) {
                    it is TextView && it.text.toString().contains("Reviewed, still unknown") ||
                        it is TextView && it.text.toString().contains("已查看，结果未知")
                }.isEmpty())

                val dismiss = findViews(activity.window.decorView) {
                    it is TextView && it.isClickable &&
                        it.text.toString() == SettingsStore.text("收起", "Dismiss")
                }.single()
                assertTrue(dismiss.performClick())
                assertEquals(TaskState.NEEDS_ATTENTION, runtime.snapshotRepository.get(task.taskId)?.state)
                assertEquals(RecoveryReviewState.NOT_REVIEWED, runtime.recoveryReviewState(task.taskId))
                assertEquals(0, dispatchCount)

                clickAppLaunchReview()
                val completed = findViews(activity.window.decorView) {
                    it is TextView && it.tag == "recovery-feedback-completed:${task.taskId}"
                }.single()
                assertTrue("The exact task's completed-feedback button must be enabled.", completed.isEnabled)
                assertTrue("The exact task's completed-feedback button must have a click listener.", completed.hasOnClickListeners())
                assertTrue(completed.performClick())
                assertEquals(TaskState.NEEDS_ATTENTION, runtime.snapshotRepository.get(task.taskId)?.state)
                assertEquals(
                    "Feedback click did not persist. Recent JARVIS events: ${AppLogger.readRecent(40)}",
                    RecoveryReviewState.USER_REPORTED_COMPLETED,
                    runtime.recoveryReviewState(task.taskId)
                )
                assertTrue(findViews(activity.window.decorView) {
                    it is TextView && it.text.toString().contains(SettingsStore.text(
                        "你反馈：应用已打开；JARVIS 尚未独立验证。",
                        "You reported that the app opened; JARVIS has not independently verified it."
                    ))
                }.isNotEmpty())

                val notCompleted = findViews(activity.window.decorView) {
                    it is TextView && it.tag == "recovery-feedback-not-completed:${task.taskId}"
                }.single()
                assertTrue("The exact task's not-completed-feedback button must be enabled.", notCompleted.isEnabled)
                assertTrue("The exact task's not-completed-feedback button must have a click listener.", notCompleted.hasOnClickListeners())
                assertTrue(notCompleted.performClick())
                assertEquals(TaskState.NEEDS_ATTENTION, runtime.snapshotRepository.get(task.taskId)?.state)
                assertEquals(
                    RecoveryReviewState.USER_REPORTED_NOT_COMPLETED,
                    runtime.recoveryReviewState(task.taskId)
                )
                assertTrue(findViews(activity.window.decorView) {
                    it is TextView && it.text.toString().contains(SettingsStore.text(
                        "你反馈：操作未完成。原请求不会自动重试；如仍需要，请重新发出指令。",
                        "You reported that it did not complete. The original request will not be retried; issue a new request if you still want to try."
                    ))
                }.isNotEmpty())
                assertEquals(0, dispatchCount)
            }
        } finally {
            scenario.close()
        }
    }

}
