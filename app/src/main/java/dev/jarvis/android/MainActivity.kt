package dev.jarvis.android

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

class MainActivity : Activity(), DiagnosticCompletionListener, AiPlanningCompletionListener, AndroidCapabilityCompletionListener {
    private lateinit var root: LinearLayout
    private lateinit var content: LinearLayout
    private lateinit var conversationScroll: ScrollView
    private lateinit var composerHost: LinearLayout
    private lateinit var navigationBar: View
    private lateinit var chatInput: EditText
    private var keyboardVisible = false
    private var speechOutput: TextToSpeech? = null
    private var speechOutputReady = false
    private var pendingAiPlan: ValidatedAiPlan? = null
    private var expandedRecoveredTaskId: String? = null
    private var pendingAiRequestId: Long? = null
    // Kept only in this Activity instance while the user visits system settings.
    // Never persisted or replayed after process death.
    private var pendingForegroundSetupCommand: LocalTaskCommand.InvokeCapability? = null
    // Retained only with the in-memory command; never persisted across process death.
    private var pendingForegroundSetupTarget: InstalledAppTarget? = null
    // Process-local approval is retained only while this Activity owns the pending setup flow.
    private var pendingForegroundSetupApproval: AiProposalApprovalContext? = null
    private var pendingForegroundSetupConfirmationShown = false
    internal var firstUseForegroundVerificationDialog: AlertDialog? = null
        private set
    internal var postSettingsLaunchConfirmationDialog: AlertDialog? = null
        private set
    private val voiceInputRequestCode = 8101
    private val runtime: TaskRuntime get() = (application as JarvisApplication).taskRuntime
    private val busy: AtomicBoolean get() = runtime.busy
    private val diagnosticCancellationRequested: AtomicBoolean get() = runtime.diagnosticCancellationRequested
    private val taskCoordinator: TaskLifecycleCoordinator get() = runtime.taskCoordinator
    private val authorizedTaskCoordinator: AuthorizedTaskCoordinator get() = runtime.authorizedTaskCoordinator
    private val verificationCoordinator: TaskVerificationCoordinator get() = runtime.verificationCoordinator
    private val worker get() = runtime.worker
    // Narrow instrumentation seam: tests can count app-launch dispatch without opening another app.
    internal var appLaunchDispatchOverride: ((Intent) -> Unit)? = null
    private val platformAdapter by lazy {
        AndroidCapabilityAdapter(this) { intent ->
            val isLauncherIntent = intent.action == Intent.ACTION_MAIN &&
                intent.categories?.contains(Intent.CATEGORY_LAUNCHER) == true
            val testDispatch = appLaunchDispatchOverride
            if (isLauncherIntent && testDispatch != null) testDispatch(intent)
            else startActivity(intent)
        }
    }
    private val diagnosticButtons = mutableListOf<Button>()
    private var currentTab = "home"
    private var currentLogFilter = "ALL"
    private var latestDiagnostic: String
        get() = runtime.latestDiagnostic
        set(value) { runtime.latestDiagnostic = value }
    private val chatMessages = mutableListOf<Pair<Boolean, String>>()
    private var chatDiagnosticPending = false
    private var activityResumed = false
    private val handledCompletionIds = mutableSetOf<String>()
    private val handledAndroidCapabilityCompletionIds = mutableSetOf<String>()
    private val handledAiPlanningIds = mutableSetOf<Long>()
    private val presentedAiProposalIds = mutableSetOf<Long>()

    private val bg: Int get() = if (SettingsStore.theme == "light") Color.rgb(235,243,249) else Color.rgb(5,12,25)
    private val panel: Int get() = if (SettingsStore.theme == "light") Color.WHITE else Color.rgb(15,29,49)
    private val panel2: Int get() = if (SettingsStore.theme == "light") Color.rgb(230,241,248) else Color.rgb(20,39,62)
    private val cyan: Int get() = when(SettingsStore.accent) { "blue" -> Color.rgb(75,145,255); "purple" -> Color.rgb(174,120,255); "green" -> Color.rgb(70,205,145); else -> Color.rgb(77,205,238) }
    private val white: Int get() = if (SettingsStore.theme == "light") Color.rgb(24,39,51) else Color.rgb(230,241,250)
    private val muted: Int get() = if (SettingsStore.theme == "light") Color.rgb(91,112,127) else Color.rgb(139,163,186)
    private val green = Color.rgb(40,190,130)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SettingsStore.initialize(applicationContext)
        currentLogFilter = SettingsStore.logLevel
        restoreConversation(savedInstanceState)
        reportInterruptedForegroundVerificationPrompt()
        AppLogger.initialize(applicationContext)
        if (!runtime.snapshotStorageReady) {
            AppLogger.error("task_snapshot_storage_unavailable", "Task history could not be safely loaded; capability execution is disabled", mapOf(
                "exception" to (runtime.snapshotStorageFailure ?: "unknown")
            ))
        }
        AppLogger.info("app_started", "JARVIS opened", mapOf("version" to (packageManager.getPackageInfo(packageName, 0).versionName ?: "unknown")))
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            AppLogger.error("uncaught_exception", "Uncaught app exception", mapOf(
                "thread" to thread.name,
                "exception" to throwable.javaClass.simpleName,
                "message" to (throwable.message ?: "no details")
            ))
            previousHandler?.uncaughtException(thread, throwable)
        }
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility = 0
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        // Android 15+ enforces edge-to-edge for targetSdk 35. The root view
        // applies system-bar and IME insets so the composer stays above the keyboard.
        if (Build.VERSION.SDK_INT >= 35) {
            window.setDecorFitsSystemWindows(false)
        }

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = screenBackground()
        }
        root.addView(buildHeader(), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(dp(12), dp(8), dp(12), dp(4)) })
        conversationScroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
        }
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(16), dp(18), dp(24))
        }
        conversationScroll.addView(content)
        root.addView(conversationScroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        // Keep the composer outside the scrolling transcript so it remains reachable
        // when the IME is visible. adjustResize shrinks this root above the keyboard.
        composerHost = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(2), 0, dp(2))
            clipChildren = false
        }
        composerHost.addView(buildComposer(), LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        root.addView(composerHost, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { setMargins(dp(12), dp(2), dp(12), dp(2)) })

        navigationBar = buildNavigation()
        root.addView(navigationBar, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { setMargins(dp(12), dp(2), dp(12), dp(6)) })
        setContentView(root)

        // Hide only secondary navigation while the IME is visible. Keep the
        // composer in the resized/inset-adjusted root at all times.
        if (Build.VERSION.SDK_INT >= 35) {
            root.setOnApplyWindowInsetsListener { view, insets ->
                val safeDrawing = insets.getInsets(
                    WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
                )
                val ime = insets.getInsets(WindowInsets.Type.ime())
                view.setPadding(
                    safeDrawing.left,
                    safeDrawing.top,
                    safeDrawing.right,
                    maxOf(safeDrawing.bottom, ime.bottom)
                )
                updateKeyboardVisibility(insets.isVisible(WindowInsets.Type.ime()))
                insets
            }
            root.requestApplyInsets()
        } else {
            root.viewTreeObserver.addOnGlobalLayoutListener {
                val visibleFrame = Rect()
                root.getWindowVisibleDisplayFrame(visibleFrame)
                val obscuredHeight = root.rootView.height - visibleFrame.bottom
                updateKeyboardVisibility(obscuredHeight > dp(180))
            }
        }
        applyTheme()
        showHome()
        speechOutput = TextToSpeech(this) { status ->
            speechOutputReady = status == TextToSpeech.SUCCESS
        }
    }

    private fun updateKeyboardVisibility(visible: Boolean) {
        if (keyboardVisible == visible) return
        keyboardVisible = visible
        navigationBar.visibility = if (visible) View.GONE else View.VISIBLE
    }

    private fun buildHeader(): View {
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(18), dp(12), dp(18), dp(12))
            background = glassBackground(22)
            elevation = dp(3).toFloat()
        }
        val mark = ImageView(this).apply {
            setImageResource(R.drawable.ic_jarvis_mark)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        header.addView(mark, LinearLayout.LayoutParams(dp(42), dp(42)))
        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), 0, 0, 0)
        }
        brand.addView(label("JARVIS", 19f, white, true))
        header.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        return header
    }

    /** Shows a small read-only history of retained terminal outcomes. */
    private fun addRecentTaskHistoryCard() {
        if (!runtime.snapshotStorageReady) return
        val recent = TaskRecoveryPresentation.recentTerminalSnapshots(runtime.snapshotRepository.all())
        if (recent.isEmpty()) return

        val historyCard = card().apply {
            background = glassBackground(18)
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        historyCard.addView(label(
            SettingsStore.text("近期操作记录", "RECENT TASK HISTORY"),
            10f, cyan, true
        ))
        historyCard.addView(space(4))
        historyCard.addView(label(
            SettingsStore.text(
                "这里只展示已记录的最终状态；查看记录不会重试或执行操作。",
                "Recorded final outcomes only. Viewing history never retries or executes actions."
            ), 10f, muted
        ))
        recent.forEach { summary ->
            val status = when (summary.state) {
                TaskState.SUCCEEDED -> SettingsStore.text("已验证完成", "Verified")
                TaskState.FAILED -> SettingsStore.text("执行失败", "Failed")
                TaskState.CANCELLED -> SettingsStore.text("已取消", "Cancelled")
                TaskState.BLOCKED -> SettingsStore.text("已阻止", "Blocked")
                else -> return@forEach
            }
            historyCard.addView(space(8))
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            row.addView(label(
                if (SettingsStore.isChinese()) summary.capabilityLabelZh else summary.capabilityLabelEn,
                11f, white, true
            ), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(label(status, 10f, muted, true))
            historyCard.addView(row)
        }
        content.addView(space(9))
        content.addView(historyCard)
    }

    /** Shows every retained unresolved task; inspection never invokes an action or verifier. */
    private fun addRecoveredTaskCard() {
        if (!runtime.snapshotStorageReady) return
        val pending = TaskRecoveryPresentation.pendingAttentionSnapshots(runtime.snapshotRepository.all())
        if (pending.isEmpty()) return

        val recoveryCard = card().apply {
            background = glassBackground(18)
            setPadding(dp(14), dp(13), dp(14), dp(13))
        }
        recoveryCard.addView(label(
            SettingsStore.text("待确认操作", "ACTIONS NEEDING ATTENTION"),
            10f, cyan, true
        ))
        recoveryCard.addView(space(5))
        recoveryCard.addView(label(
            SettingsStore.text(
                "有 ${pending.size} 项操作的结果尚未确认。查看记录不会执行任何操作。",
                "${pending.size} action(s) still need outcome review. Viewing is read-only."
            ), 11f, muted
        ))
        pending.take(3).forEach { summary ->
            recoveryCard.addView(space(9))
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            row.addView(label(
                if (SettingsStore.isChinese()) summary.capabilityLabelZh else summary.capabilityLabelEn,
                11f, white, true
            ), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(smallButton(SettingsStore.text("查看", "Review")) {
                expandedRecoveredTaskId = if (expandedRecoveredTaskId == summary.taskId) null else summary.taskId
                showHome()
            })
            recoveryCard.addView(row)
            if (expandedRecoveredTaskId == summary.taskId) {
                addRecoveredTaskDetail(recoveryCard, summary)
            }
        }
        if (pending.size > 3) {
            recoveryCard.addView(space(6))
            recoveryCard.addView(label(
                SettingsStore.text("还有 ${pending.size - 3} 项待确认", "${pending.size - 3} more need attention"),
                10f, muted
            ))
        }
        recoveryCard.addView(space(8))
        recoveryCard.addView(smallButton(SettingsStore.text("查看全部待确认操作", "View all unresolved actions")) {
            showRecoveryHistory(pending)
        })
        if (!runtime.recoveryReviewStorageReady) {
            recoveryCard.addView(space(5))
            recoveryCard.addView(label(
                SettingsStore.text("审核记录暂不可用；原始恢复记录仍可查看。", "Review metadata is unavailable; original recovery records remain readable."),
                10f, muted
            ))
        }
        content.addView(space(12))
        content.addView(recoveryCard)
    }

    private fun showRecoveryHistory(items: List<RecoveredTaskSummary>) {
        if (items.isEmpty()) return
        val labels = items.map {
            val name = if (SettingsStore.isChinese()) it.capabilityLabelZh else it.capabilityLabelEn
            "${name} · ${recoveryReviewLabel(it.taskId)}"
        }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle(SettingsStore.text("待确认操作", "Unresolved actions"))
            .setItems(labels) { _, index -> showRecoveredTaskDetail(items[index]) }
            .setPositiveButton(SettingsStore.text("关闭", "Close"), null)
            .show()
    }

    private fun recoveryReviewLabel(taskId: String): String {
        if (!runtime.recoveryReviewStorageReady) {
            return SettingsStore.text("审核状态不可用", "Review unavailable")
        }
        return try {
            when (runtime.recoveryReviewState(taskId) ?: return SettingsStore.text("审核状态不可用", "Review unavailable")) {
                RecoveryReviewState.NOT_REVIEWED -> SettingsStore.text("未查看", "Not reviewed")
                RecoveryReviewState.REVIEWED_UNRESOLVED -> SettingsStore.text("已查看 · 结果未知", "Reviewed · unresolved")
                RecoveryReviewState.USER_REPORTED_COMPLETED -> SettingsStore.text("用户报告已完成", "User reported completed")
                RecoveryReviewState.USER_REPORTED_NOT_COMPLETED -> SettingsStore.text("用户报告未完成", "User reported not completed")
            }
        } catch (_: Exception) {
            SettingsStore.text("审核状态不可用", "Review unavailable")
        }
    }

    /**
     * Inline, passive outcome review. Opening or dismissing this card never
     * changes task evidence and never dispatches or retries the original command.
     */
    private fun addRecoveredTaskDetail(parent: LinearLayout, summary: RecoveredTaskSummary) {
        val detail = card().apply {
            background = glassBackground(16, accented = true)
            setPadding(dp(13), dp(12), dp(13), dp(12))
        }
        val isAppLaunch = summary.capabilityLabelEn == "Launch app"
        detail.addView(label(
            SettingsStore.text("这项操作的结果还不能确认", "This action's outcome is not confirmed"),
            14f, white, true
        ))
        detail.addView(space(6))
        detail.addView(label(
            if (isAppLaunch) SettingsStore.text(
                "已请求打开应用，但 JARVIS 没能确认它是否进入前台。请查看手机当前状态。",
                "JARVIS requested the app launch, but could not confirm that the app entered the foreground. Please check your phone."
            ) else SettingsStore.text(
                "这项操作已中断，JARVIS 无法独立确认最终结果。请先检查设备当前状态。",
                "This action was interrupted and JARVIS cannot independently confirm its final outcome. Please check the device's current state."
            ),
            12f, muted
        ))

        val reviewState = if (runtime.recoveryReviewStorageReady) {
            runCatching { runtime.recoveryReviewState(summary.taskId) }
                .getOrNull() ?: RecoveryReviewState.NOT_REVIEWED
        } else RecoveryReviewState.NOT_REVIEWED

        when (reviewState) {
            RecoveryReviewState.USER_REPORTED_COMPLETED -> {
                detail.addView(space(8))
                detail.addView(label(
                    if (isAppLaunch) SettingsStore.text(
                        "你反馈：应用已打开；JARVIS 尚未独立验证。",
                        "You reported that the app opened; JARVIS has not independently verified it."
                    ) else SettingsStore.text(
                        "你反馈：这项操作已完成；JARVIS 尚未独立验证。",
                        "You reported that this action completed; JARVIS has not independently verified it."
                    ),
                    12f, cyan, true
                ))
            }
            RecoveryReviewState.USER_REPORTED_NOT_COMPLETED -> {
                detail.addView(space(8))
                detail.addView(label(
                    SettingsStore.text(
                        "你反馈：操作未完成。原请求不会自动重试；如仍需要，请重新发出指令。",
                        "You reported that it did not complete. The original request will not be retried; issue a new request if you still want to try."
                    ),
                    12f, cyan, true
                ))
            }
            else -> Unit
        }

        if (runtime.recoveryReviewStorageReady) {
            detail.addView(space(10))
            detail.addView(label(
                SettingsStore.text("可选：告诉 JARVIS 你看到的结果", "Optional: tell JARVIS what you see"),
                11f, white, true
            ))
            val feedbackActions = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
            }
            feedbackActions.addView(smallButton(
                SettingsStore.text("我反馈：已完成", "I report: completed")
            ) {
                recordRecoveryReview(summary, RecoveryReviewState.USER_REPORTED_COMPLETED)
            })
            feedbackActions.addView(space(5))
            feedbackActions.addView(smallButton(
                SettingsStore.text("我反馈：未完成", "I report: not completed")
            ) {
                recordRecoveryReview(summary, RecoveryReviewState.USER_REPORTED_NOT_COMPLETED)
            })
            detail.addView(feedbackActions)
        } else {
            detail.addView(space(8))
            detail.addView(label(
                SettingsStore.text("反馈暂不可保存；原始执行记录未受影响。", "Feedback cannot be saved right now; the original execution record is unchanged."),
                11f, muted
            ))
        }

        detail.addView(space(8))
        detail.addView(smallButton(SettingsStore.text("收起", "Dismiss")) {
            expandedRecoveredTaskId = null
            showHome()
        })
        parent.addView(space(8))
        parent.addView(detail)
    }

    private fun recordRecoveryReview(summary: RecoveredTaskSummary, state: RecoveryReviewState) {
        try {
            runtime.recordRecoveryReview(summary.taskId, state)
            AppLogger.info(
                "recovery_user_feedback_recorded",
                "User-reported outcome saved separately from immutable task evidence",
                mapOf("feedback" to state.name)
            )
            // This is feedback only: do not update TaskLifecycleCoordinator or dispatch work.
            showHome()
        } catch (failure: Exception) {
            AppLogger.warn("recovery_review_write_failed", "Recovery review feedback could not be saved", mapOf(
                "exception" to failure.javaClass.simpleName
            ))
            Toast.makeText(
                this,
                SettingsStore.text("反馈保存失败，原始执行记录未改变。", "Feedback could not be saved. The original execution record is unchanged."),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun buildComposer(): View {
        val composer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), dp(5), dp(6), dp(5))
            background = glassBackground(22, accented = true)
            minimumHeight = dp(60)
        }
        val voice = TextView(this).apply {
            text = "🎙"
            textSize = scaledTextSize(18f)
            gravity = Gravity.CENTER
            contentDescription = SettingsStore.text("语音输入", "Voice input")
            setTextColor(cyan)
            isClickable = true
            isFocusable = true
            setOnClickListener { startVoiceInput() }
        }
        composer.addView(voice, LinearLayout.LayoutParams(dp(46), dp(48)))
        chatInput = EditText(this).apply {
            hint = SettingsStore.text("发送消息或描述任务…", "Message JARVIS or describe a task…")
            textSize = scaledTextSize(15f)
            setTextColor(white)
            setHintTextColor(muted)
            setPadding(dp(8), dp(8), dp(8), dp(8))
            minLines = 1
            maxLines = 4
            minHeight = dp(48)
            maxHeight = dp(116)
            background = null
            setSingleLine(false)
            imeOptions = EditorInfo.IME_ACTION_SEND or EditorInfo.IME_FLAG_NO_EXTRACT_UI
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_SEND) {
                    submitComposerMessage()
                    true
                } else false
            }
        }
        composer.addView(chatInput, LinearLayout.LayoutParams(
            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
        ))
        val send = TextView(this).apply {
            contentDescription = SettingsStore.text("发送消息", "Send message")
            text = "↑"
            textSize = scaledTextSize(23f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(5, 20, 34))
            background = roundedBackground(cyan, 16)
            isClickable = true
            isFocusable = true
            setOnClickListener { submitComposerMessage() }
        }
        composer.addView(send, LinearLayout.LayoutParams(dp(48), dp(48)))
        return composer
    }

    private fun startVoiceInput() {
        speechOutput?.stop()
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE,
                if (SettingsStore.isChinese()) "zh-CN" else Locale.getDefault().toLanguageTag()
            )
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                SettingsStore.text("请说出你希望 JARVIS 完成的事情", "Speak the task you want JARVIS to do")
            )
        }
        try {
            startActivityForResult(intent, voiceInputRequestCode)
        } catch (_: Exception) {
            Toast.makeText(
                this,
                SettingsStore.text(
                    "当前设备没有可用的语音识别服务，仍可使用文字输入。",
                    "Speech recognition is unavailable. You can still type a message."
                ),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun speakAssistantMessage(message: String) {
        if (!speechOutputReady) {
            Toast.makeText(
                this,
                SettingsStore.text(
                    "语音朗读暂不可用，文字回复仍然可用。",
                    "Speech playback is unavailable; the written reply is still available."
                ),
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        speechOutput?.language = if (SettingsStore.isChinese()) Locale.SIMPLIFIED_CHINESE else Locale.getDefault()
        speechOutput?.speak(message.take(3_000), TextToSpeech.QUEUE_FLUSH, null, "jarvis-assistant-reply")
    }

    private fun submitComposerMessage() {
        val message = chatInput.text?.toString().orEmpty().trim()
        if (message.isEmpty()) return
        chatInput.text?.clear()
        (getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager)
            ?.hideSoftInputFromWindow(chatInput.windowToken, 0)
        handleChatMessage(message)
    }

    private fun buildNavigation(): View {
        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = glassBackground(24)
            elevation = dp(12).toFloat()
        }
        nav.addView(navButton(SettingsStore.text("⌂  首页","⌂  HOME"), "home"), LinearLayout.LayoutParams(0, dp(50), 1f))
        nav.addView(navButton(SettingsStore.text("◷  日志","◷  LOGS"), "logs"), LinearLayout.LayoutParams(0, dp(50), 1f))
        nav.addView(navButton(SettingsStore.text("⚙  设置","⚙  SETTINGS"), "settings"), LinearLayout.LayoutParams(0, dp(50), 1f))
        return nav
    }

    private fun navButton(text: String, tab: String) = Button(this).apply {
        this.text = text
        textSize = scaledTextSize(13f)
        isAllCaps = false
        setTextColor(if (currentTab == tab) white else muted)
        background = if (currentTab == tab) glassBackground(16, accented = true) else roundedBackground(Color.TRANSPARENT, 16)
        setOnClickListener {
            currentTab = tab
            when(tab) { "home" -> showHome(); "logs" -> showLogs(); else -> showSettings() }
            AppLogger.info("navigation", "Opened $tab screen")
        }
    }

    private fun showHome() {
        currentTab = "home"
        composerHost.visibility = View.VISIBLE
        content.removeAllViews()
        diagnosticButtons.clear()

        if (chatMessages.isEmpty()) {
            content.addView(space(28))
            content.addView(label(
                SettingsStore.text("你好，我是 JARVIS。", "Hello, I'm JARVIS."),
                23f, white, true
            ))
            content.addView(space(7))
            content.addView(label(
                SettingsStore.text(
                    "告诉我你想完成什么。可以输入文字，也可以使用语音。",
                    "Tell me what you'd like to do. Type a message or use voice."
                ), 13f, muted
            ))
            content.addView(space(22))
        }

        if (!runtime.snapshotStorageReady) {
            val warning = card().apply {
                background = roundedBackground(Color.rgb(92, 54, 24), 14)
                setPadding(dp(13), dp(11), dp(13), dp(11))
            }
            warning.addView(label(
                SettingsStore.text(
                    "任务历史无法安全读取。为防止覆盖旧记录或重复执行，JARVIS 已暂时禁用任务操作。现有数据不会被自动删除或重置。",
                    "Task history could not be read safely. Actions are disabled to prevent overwriting records or replaying work. Existing data has not been deleted."
                ), 12f, Color.WHITE, true
            ))
            content.addView(warning)
            content.addView(space(10))
        }

        chatMessages.takeLast(30).forEach { (fromUser, message) ->
            addChatBubble(content, fromUser, message)
        }

        if (chatMessages.isEmpty()) {
            addChatBubble(content, false, SettingsStore.text(
                "我会先理解你的目标，再检查可用能力和授权。需要确认时会先征求你的同意；不确定的操作不会擅自执行。",
                "I'll understand your goal and check available capabilities and authorization first. I'll ask before actions that need confirmation and won't guess when uncertain."
            ))
        }

        addRecoveredTaskCard()
        addRecentTaskHistoryCard()

        pendingAiPlan?.let { plan ->
            content.addView(space(8))
            addAiPlanReviewCard(content, plan, pendingAiRequestId ?: return@let)
        }

        if (busy.get()) {
            content.addView(space(8))
            content.addView(actionButton(
                SettingsStore.text("取消当前 Root 检测", "CANCEL ROOT DIAGNOSTIC")
            ) {
                diagnosticCancellationRequested.set(true)
                val processStopped = RootCommandExecutor.cancelActive()
                addChatMessage(false, if (processStopped) {
                    SettingsStore.text("已请求取消任务，正在停止 Root 进程并保留部分结果。", "Cancellation requested. Stopping the Root process and preserving partial output.")
                } else {
                    SettingsStore.text("已请求取消任务，后台将在当前授权或预检步骤结束后停止。", "Cancellation requested. Work will stop after the current authorization or preflight step.")
                })
                showHome()
            })
        }

        conversationScroll.post { conversationScroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun addChatBubble(parent: LinearLayout, fromUser: Boolean, message: String) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = if (fromUser) Gravity.END else Gravity.START
            setPadding(0, dp(4), 0, dp(4))
        }
        val bubbleColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(13), dp(10), dp(13), dp(8))
            background = if (fromUser) glassBackground(17, accented = true) else glassBackground(17)
        }
        val text = TextView(this).apply {
            this.text = message
            textSize = scaledTextSize(14f)
            setTextColor(if (fromUser) Color.WHITE else white)
            setTextIsSelectable(true)
        }
        bubbleColumn.addView(text)
        if (!fromUser) {
            val speak = TextView(this).apply {
                this.text = SettingsStore.text("▶ 朗读", "▶ Read aloud")
                textSize = scaledTextSize(11f)
                setTextColor(cyan)
                gravity = Gravity.END or Gravity.CENTER_VERTICAL
                setPadding(0, dp(7), 0, 0)
                contentDescription = SettingsStore.text("朗读这条回复", "Read this reply aloud")
                setOnClickListener { speakAssistantMessage(message) }
            }
            bubbleColumn.addView(speak)
        }
        row.addView(bubbleColumn, LinearLayout.LayoutParams(
            0, ViewGroup.LayoutParams.WRAP_CONTENT, if (fromUser) 0.88f else 0.94f
        ))
        parent.addView(row)
    }

    private fun quickAction(text: String, action: () -> Unit): TextView =
        TextView(this).apply {
            this.text = text
            textSize = scaledTextSize(12f)
            gravity = Gravity.CENTER
            setTextColor(cyan)
            background = glassBackground(14)
            setPadding(dp(5), 0, dp(5), 0)
            setOnClickListener { action() }
        }

    private fun handleChatMessage(raw: String) {
        val message = raw.trim()
        if (message.isEmpty()) return
        addChatMessage(true, message)

        // Preserve the process-scoped AI single-flight / pending-review gate before local fast-path routing.
        if (runtime.aiPlanningCoordinator.hasUnresolvedRequest()) {
            val awaitingReview = pendingAiPlan != null && pendingAiRequestId != null
            addChatMessage(false, SettingsStore.text(
                if (awaitingReview) "上一条 AI 建议仍待你确认或取消，请先处理它。" else "AI 正在处理上一条请求，请稍候。",
                if (awaitingReview) "The previous AI proposal is still awaiting your review. Please approve or cancel it first."
                else "AI is still processing the previous request. Please wait."
            ))
            showHome()
            return
        }

        // Prefer deterministic on-device handling for commands already understood locally.
        // Only requests outside the local capability grammar are sent to the configured AI provider.
        val localPlan = LocalTaskPlanner.plan(message)
        val localCommand = LocalTaskDispatcher.dispatch(localPlan)
        if (localCommand is LocalTaskCommand.InvokeCapability) {
            handleLocalChatMessage(message, null, localPlan, localCommand)
            return
        }

        val configured = runCatching { runtime.aiCredentialStore.hasApiKey() }.getOrDefault(false)
        if (!configured) {
            handleLocalChatMessage(message, null, localPlan, localCommand)
            return
        }

        when (runtime.aiPlanningCoordinator.submit(message)) {
            is AiPlanningSubmission.Accepted -> {
                addChatMessage(false, SettingsStore.text("正在安全地分析你的任务…", "Planning your task securely…"))
                AppLogger.info("ai_planning_started", "Remote task planning started", mapOf(
                    "input_chars" to message.length.toString()
                ))
                showHome()
            }
            AiPlanningSubmission.AlreadyRunning -> {
                addChatMessage(false, SettingsStore.text(
                    "AI 正在处理上一条请求，请稍候。",
                    "AI is still processing the previous request. Please wait."
                ))
                showHome()
            }
            AiPlanningSubmission.AwaitingReview -> {
                addChatMessage(false, SettingsStore.text(
                    "上一条 AI 建议仍待你确认或取消，请先处理它。",
                    "The previous AI proposal is still awaiting your review. Please approve or cancel it first."
                ))
                showHome()
            }
            AiPlanningSubmission.SchedulingFailed -> {
                AppLogger.warn("ai_provider_fallback", "Remote planning could not be scheduled; using local planner")
                handleLocalChatMessage(message, SettingsStore.text(
                    "云端 AI 请求未能启动，没有执行任何操作；正在使用本地规则规划。",
                    "The remote AI request could not be started; nothing was executed. Falling back to the local planner."
                ))
            }
        }
    }

    override fun onAiPlanningCompletion(event: AiPlanningCompletion) {
        runOnUiThread {
            if (!activityResumed || isFinishing || isDestroyed) return@runOnUiThread
            if (!handledAiPlanningIds.add(event.requestId)) return@runOnUiThread
            removePendingAiMessage()
            when (val result = event.result) {
                is AiProviderResult.Proposal -> when (val validation = AiPlanValidator.validate(result.value)) {
                    is AiPlanValidationResult.Accepted -> showAiPlanReview(validation.plan, event.requestId)
                    is AiPlanValidationResult.Rejected -> {
                        AppLogger.warn("ai_proposal_rejected", "Remote proposal failed local capability policy", mapOf(
                            "reason" to validation.reason.name
                        ))
                        handleLocalChatMessage(event.userText, SettingsStore.text(
                            "AI 提案未通过本机安全校验，未执行；正在尝试本地规则规划。",
                            "The AI proposal failed local safety validation and was not executed. Trying the local planner."
                        ))
                        runtime.aiPlanningCoordinator.acknowledge(event.requestId)
                    }
                }
                is AiProviderResult.Failure -> {
                    AppLogger.warn("ai_provider_fallback", "Remote planning unavailable; using local planner", mapOf(
                        "reason" to result.reason.name
                    ))
                    handleLocalChatMessage(event.userText, SettingsStore.text(
                        "云端 AI 暂不可用（${result.reason.name}），没有执行任何操作；正在使用本地规则规划。",
                        "Remote AI is unavailable (${result.reason.name}); nothing was executed. Falling back to the local planner."
                    ))
                    runtime.aiPlanningCoordinator.acknowledge(event.requestId)
                }
            }
        }
    }

    private fun removePendingAiMessage() {
        val pending = SettingsStore.text("正在安全地分析你的任务…", "Planning your task securely…")
        ChatTranscriptMessages.removePendingAssistantMessage(chatMessages, pending)
    }

    private fun handleLocalChatMessage(
        message: String,
        preface: String?,
        plan: LocalTaskPlan = LocalTaskPlanner.plan(message),
        command: LocalTaskCommand = LocalTaskDispatcher.dispatch(plan)
    ) {
        preface?.let { addChatMessage(false, it) }
        AppLogger.info("task_planned", "Local task planner classified request", mapOf(
            "action" to plan.action.name,
            "input_chars" to message.length.toString()
        ))
        when (command) {
            is LocalTaskCommand.InvokeCapability -> {
                if (command.definition.route == CapabilityRoute.DEVICE_DIAGNOSTIC ||
                    command.definition.route == CapabilityRoute.ROOT_READ_ONLY_DIAGNOSTIC
                ) chatDiagnosticPending = true
                executeCapability(command)
            }
            LocalTaskCommand.Unsupported -> {
                addChatMessage(false, SettingsStore.text(
                    "我还不能可靠地执行这条指令。目前可执行：打开系统设置和已安装应用、查看设备/电池报告、检查 Root、查看 KernelSU 模块。暂时不会猜测或执行不认识的操作。",
                    "I can't safely execute that request yet. Supported commands: open Android Settings or an installed app by its exact launcher name, show the device/battery report, check Root, or list KernelSU modules. I won't guess or execute unknown actions."
                ))
                AppLogger.warn("task_not_supported", "Local planner did not match a supported action")
                showHome()
            }
        }
    }

    private fun showAiPlanReview(plan: ValidatedAiPlan, requestId: Long) {
        pendingAiRequestId?.takeIf { it != requestId }?.let {
            runtime.aiProposalApprovalRegistry.revokeRequest(it.toString())
        }
        pendingAiPlan = plan
        pendingAiRequestId = requestId
        if (ChatTranscriptMessages.markProposalSummaryPresented(presentedAiProposalIds, requestId)) {
            val summary = aiPlanSummary(plan)
            addChatMessage(false, SettingsStore.text(
                "我已经生成一个建议方案，尚未执行。请在对话下方检查目标并确认，或取消。",
                "I've prepared a proposal. Nothing has been executed. Review the target below and approve or cancel it."
            ) + "\n" + summary)
        }
        showHome()
    }

    private fun aiPlanSummary(plan: ValidatedAiPlan): String = when (plan.definition.id) {
        "android.settings.open" -> SettingsStore.text("打开 Android 系统设置", "Open Android system Settings")
        "app.launch" -> SettingsStore.text("启动应用：", "Launch app: ") + plan.arguments["label"].orEmpty()
        else -> SettingsStore.text("未知操作", "Unknown action")
    }

    private fun addAiPlanReviewCard(parent: LinearLayout, plan: ValidatedAiPlan, requestId: Long) {
        val review = card().apply {
            background = glassBackground(18, accented = true)
            setPadding(dp(14), dp(13), dp(14), dp(13))
        }
        review.addView(label(SettingsStore.text("等待你的确认", "AWAITING YOUR APPROVAL"), 10f, cyan, true))
        review.addView(space(7))
        review.addView(label(aiPlanSummary(plan), 15f, white, true))
        review.addView(space(6))
        review.addView(label(SettingsStore.text(
            "这是单步建议，尚未执行。确认后仍会经过本机能力、权限和任务生命周期校验。",
            "This single-step proposal has not run. Approval still passes local capability, permission and task-lifecycle checks."
        ), 12f, muted))
        review.addView(space(10))
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actions.addView(smallButton(SettingsStore.text("取消", "Cancel")) {
            runtime.aiProposalApprovalRegistry.revokeRequest(requestId.toString())
            runtime.aiPlanningCoordinator.acknowledge(requestId)
            pendingAiPlan = null
            pendingAiRequestId = null
            addChatMessage(false, SettingsStore.text("已取消建议，未执行任何操作。", "Proposal cancelled. Nothing was executed."))
            showHome()
        }, LinearLayout.LayoutParams(0, dp(44), 1f))
        actions.addView(View(this), LinearLayout.LayoutParams(dp(8), 1))
        actions.addView(smallButton(SettingsStore.text("确认并继续", "Approve and continue")) {
            val ticket = runtime.aiProposalApprovalRegistry.issue(requestId.toString(), plan)
            if (ticket == null) {
                runtime.aiPlanningCoordinator.acknowledge(requestId)
                pendingAiPlan = null
                pendingAiRequestId = null
                addChatMessage(false, SettingsStore.text(
                    "无法建立本次操作的安全审批凭证，操作已停止。请重新发出指令。",
                    "A secure approval token could not be created, so the action was stopped. Please issue the request again."
                ))
                showHome()
                return@smallButton
            }
            val approval = AiProposalApprovalContext(requestId.toString(), ticket)
            runtime.aiPlanningCoordinator.acknowledge(requestId)
            pendingAiPlan = null
            pendingAiRequestId = null
            AppLogger.info("ai_plan_user_approved", "User explicitly approved a validated AI proposal", mapOf(
                "capability" to plan.definition.id
            ))
            addChatMessage(false, SettingsStore.text("已收到确认，正在进行执行前校验。", "Approval received. Running pre-execution checks."))
            showHome()
            executeCapability(
                plan.toCommandAfterUserReview(userConfirmed = true),
                aiProposalApproval = approval
            )
        }, LinearLayout.LayoutParams(0, dp(44), 1f))
        review.addView(actions)
        parent.addView(review)
    }

    private fun requestCapability(capabilityId: String) {
        val request = CapabilityRequest(capabilityId)
        when (val validation = CapabilityRegistry.validate(request)) {
            is CapabilityValidation.Accepted -> executeCapability(
                LocalTaskCommand.InvokeCapability(validation.definition, validation.arguments, intentConfidence = 100)
            )
            is CapabilityValidation.Rejected -> {
                AppLogger.warn("capability_request_rejected", "Direct UI capability request rejected", mapOf(
                    "capability" to capabilityId,
                    "reason" to validation.reason.name
                ))
                addChatMessage(false, SettingsStore.text("该操作当前不可用。", "That capability is currently unavailable."))
                showHome()
            }
        }
    }

    /**
     * Explain the privacy-sensitive Usage Access before the first app-launch workflow.
     * Declining verification does not block the separately approved app launch.
     */
    private fun showFirstUseForegroundVerificationPrompt(
        command: LocalTaskCommand.InvokeCapability,
        resolvedTarget: InstalledAppTarget,
        aiProposalApproval: AiProposalApprovalContext? = null
    ) {
        pendingForegroundSetupApproval = aiProposalApproval
        SettingsStore.appForegroundVerificationPromptPending = true
        val dialog = AlertDialog.Builder(this)
            .setTitle(SettingsStore.text("开启应用前台验证？", "Enable app foreground verification?"))
            .setMessage(SettingsStore.text(
                "为了确认 JARVIS 是否成功打开了你指定的应用，需要 Android 的“使用情况访问权限”。开启后，JARVIS 只会在本次打开应用的任务中，检查指定应用是否进入前台；不会建立使用统计、保存事件历史或上传这些记录。它不能证明应用内部操作已经完成。你可以随时在系统设置中撤销权限。\n\n不启用也可以继续打开应用，只是 JARVIS 无法自动确认是否进入前台。",
                "To confirm whether JARVIS opened the app you requested, Android's Usage Access is needed. When enabled, JARVIS checks only whether the specifically requested app entered the foreground for this launch attempt. It does not build usage analytics, store event history or upload those records. It cannot prove that an in-app action completed. You can revoke access in system settings at any time.\n\nYou can still open the app without enabling this; JARVIS simply cannot automatically confirm that it entered the foreground."
            ))
            .setNeutralButton(SettingsStore.text("取消本次操作", "Cancel this action")) { _, _ ->
                cancelFirstUseForegroundVerificationPrompt()
            }
            .setNegativeButton(SettingsStore.text("继续，但不验证", "Continue without verification")) { _, _ ->
                SettingsStore.appForegroundVerificationPromptPending = false
                SettingsStore.appForegroundVerificationConsentChoiceRecorded = true
                executeCapability(
                    command, showStatusMessage = false, expectedAppTarget = resolvedTarget,
                    aiProposalApproval = aiProposalApproval
                )
                pendingForegroundSetupApproval = null
            }
            .setPositiveButton(SettingsStore.text("启用并前往设置", "Enable and open settings")) { _, _ ->
                SettingsStore.appForegroundVerificationPromptPending = false
                SettingsStore.appForegroundVerificationConsentChoiceRecorded = true
                if (AppForegroundObserver.hasUsageAccess(applicationContext)) {
                    SettingsStore.appForegroundVerificationEnabled = true
                    executeCapability(
                        command,
                        showStatusMessage = false,
                        expectedAppTarget = resolvedTarget,
                        aiProposalApproval = aiProposalApproval
                    )
                    pendingForegroundSetupApproval = null
                } else {
                    pendingForegroundSetupCommand = command
                    pendingForegroundSetupTarget = resolvedTarget
                    pendingForegroundSetupApproval = aiProposalApproval
                    SettingsStore.appForegroundVerificationSetupPending = true
                    SettingsStore.appForegroundVerificationLaunchPending = true
                    try {
                        startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                    } catch (_: Exception) {
                        pendingForegroundSetupCommand = null
                        pendingForegroundSetupTarget = null
                        pendingForegroundSetupApproval?.let { runtime.aiProposalApprovalRegistry.revoke(it.ticket) }
                        pendingForegroundSetupApproval = null
                        SettingsStore.appForegroundVerificationSetupPending = false
                        SettingsStore.appForegroundVerificationLaunchPending = false
                        SettingsStore.appForegroundVerificationConsentChoiceRecorded = false
                        addChatMessage(false, SettingsStore.text(
                            "无法打开 Android 的 Usage Access 设置。本次没有启动应用；你可以稍后在 JARVIS 设置中启用验证，或重新发出打开应用的指令。",
                            "Android's Usage Access settings could not be opened. The app was not launched. You can enable verification later in JARVIS settings or repeat your app-launch request."
                        ))
                        showHome()
                    }
                }
            }
            .setOnCancelListener {
                cancelFirstUseForegroundVerificationPrompt()
            }
            .create()
        firstUseForegroundVerificationDialog = dialog
        dialog.setOnDismissListener {
            if (firstUseForegroundVerificationDialog === dialog) {
                firstUseForegroundVerificationDialog = null
            }
        }
        dialog.show()
    }

    private fun cancelFirstUseForegroundVerificationPrompt() {
        pendingForegroundSetupApproval?.let { runtime.aiProposalApprovalRegistry.revoke(it.ticket) }
        pendingForegroundSetupApproval = null
        SettingsStore.appForegroundVerificationPromptPending = false
        addChatMessage(false, SettingsStore.text(
            "本次操作已取消，应用未启动，也没有更改 Usage Access 权限。",
            "This action was cancelled. The app was not launched, and Usage Access permissions were not changed."
        ))
        showHome()
    }

    private fun reportInterruptedForegroundVerificationPrompt() {
        if (!SettingsStore.appForegroundVerificationPromptPending) return
        SettingsStore.appForegroundVerificationPromptPending = false
        addChatMessage(false, SettingsStore.text(
            "刚才的打开应用请求因应用界面重建或进程结束而中断。应用没有启动，旧请求也不会自动重放；请重新发出指令。",
            "The previous app-launch request was interrupted when the Activity or process was recreated. The app was not launched and the old request will not be replayed; please issue the request again."
        ))
    }

    private fun reportAppResolutionFailure(result: AndroidCapabilityResult) {
        val message = when (result) {
            is AndroidCapabilityResult.AppNotFound -> SettingsStore.text(
                "没有找到名称完全匹配的已安装应用：${result.requestedLabel}。未请求额外权限，也没有执行操作。",
                "No installed app exactly matched “${result.requestedLabel}”. No additional permission was requested and nothing was launched."
            )
            AndroidCapabilityResult.AmbiguousAppName -> SettingsStore.text(
                "这个应用名称对应多个已安装应用，无法安全确定目标。请提供更明确的名称；没有请求额外权限，也没有执行操作。",
                "That app name matches multiple installed apps. Please clarify the target; no additional permission was requested and nothing was launched."
            )
            AndroidCapabilityResult.MissingLaunchIntent -> SettingsStore.text(
                "找到了这个应用，但 Android 没有提供可用的启动入口。没有执行操作。",
                "The app was found, but Android did not provide a launch entry point. Nothing was launched."
            )
            AndroidCapabilityResult.ResolvedTargetChanged -> SettingsStore.text(
                "确认期间应用列表发生变化，原目标已无法确认。为避免打开另一个同名应用，本次已停止；请重新发出指令。",
                "The app list changed while confirming the request. JARVIS stopped rather than opening a different app with the same name. Please issue the request again."
            )
            is AndroidCapabilityResult.Failed -> SettingsStore.text(
                "检查应用时发生错误，操作已停止：${result.message}",
                "App resolution failed and the action was stopped: ${result.message}"
            )
            else -> SettingsStore.text("应用未能安全解析，操作已停止。", "The app could not be safely resolved; the action was stopped.")
        }
        AppLogger.warn("app_launch_resolution_rejected", "App launch target was not uniquely resolved", mapOf(
            "result" to result.javaClass.simpleName
        ))
        addChatMessage(false, message)
        showHome()
    }

    private fun executeCapability(
        command: LocalTaskCommand.InvokeCapability,
        sensitiveActionTicket: SensitiveActionApprovalTicket? = null,
        showStatusMessage: Boolean = true,
        expectedAppTarget: InstalledAppTarget? = null,
        aiProposalApproval: AiProposalApprovalContext? = null
    ) {
        if (showStatusMessage) addChatMessage(false, SettingsStore.text(
            "已识别任务：${command.definition.id}。正在进行本机能力、权限和任务状态检查；尚未确认执行成功。",
            "Task identified: ${command.definition.id}. Checking local capability, authorization and task state; success has not yet been confirmed."
        ))
        if (currentTab == "home") showHome()
        if (!runtime.snapshotStorageReady) {
            aiProposalApproval?.let { runtime.aiProposalApprovalRegistry.revoke(it.ticket) }
            sensitiveActionTicket?.let { runtime.sensitiveActionApprovalRegistry.revoke(it) }
            AppLogger.warn("capability_blocked_storage_unavailable", "Capability execution blocked because durable task history is unavailable")
            addChatMessage(false, SettingsStore.text(
                "任务历史存储不可用，所有操作已安全暂停。请先导出日志并反馈问题；JARVIS 不会自动清空历史记录。",
                "Task history storage is unavailable, so actions are safely paused. Export the logs for diagnosis; JARVIS will not automatically clear task history."
            ))
            showHome()
            return
        }
        when (val resolution = CapabilityExecutionRouter.resolve(command)) {
            is CapabilityRoutingResult.Ready -> when (val target = resolution.target) {
                CapabilityExecutionTarget.OpenSystemSettings ->
                    executeAuthorizedAndroidCapability(command, "android.settings.open", aiProposalApproval) {
                        platformAdapter.openSettings()
                    }
                is CapabilityExecutionTarget.LaunchInstalledApp -> {
                    AppLaunchPreflightCoordinator(
                        resolve = platformAdapter::resolveInstalledApp,
                        shouldPromptFirstUse = {
                            AppForegroundVerificationPolicy.shouldPromptFirstUse(
                                AppForegroundObserver.isSupported(),
                                SettingsStore.appForegroundVerificationEnabled,
                                SettingsStore.appForegroundVerificationConsentChoiceRecorded
                            )
                        },
                        showPrompt = { resolvedTarget ->
                            showFirstUseForegroundVerificationPrompt(command, resolvedTarget, aiProposalApproval)
                        },
                        authorizeAndExecute = { launchTarget ->
                            executeAuthorizedAndroidCapability(command, "app.launch", aiProposalApproval) {
                                platformAdapter.launchResolvedApp(launchTarget)
                            }
                        },
                        reject = { failure ->
                            aiProposalApproval?.let { runtime.aiProposalApprovalRegistry.revoke(it.ticket) }
                            reportAppResolutionFailure(failure)
                        }
                    ).run(target.label, expectedAppTarget)
                }
                is CapabilityExecutionTarget.RunRootDiagnostic ->
                    runDiagnostic(command, sensitiveActionTicket)
            }
            is CapabilityRoutingResult.Rejected -> {
                aiProposalApproval?.let { runtime.aiProposalApprovalRegistry.revoke(it.ticket) }
                sensitiveActionTicket?.let { runtime.sensitiveActionApprovalRegistry.revoke(it) }
                AppLogger.warn("capability_execution_rejected", "Capability invocation failed execution-time validation", mapOf(
                    "reason" to resolution.reason.name
                ))
                addChatMessage(false, SettingsStore.text(
                    "该操作未通过执行前安全校验，已停止。",
                    "The operation did not pass execution-time safety validation and was blocked."
                ))
                showHome()
            }
        }
    }

    /**
     * Settings and app-launch intents use the same one-shot authorization broker as
     * future agent actions. The grant is consumed immediately before dispatch.
     */
    private fun executeAuthorizedAndroidCapability(
        command: LocalTaskCommand.InvokeCapability,
        capabilityId: String,
        aiProposalApproval: AiProposalApprovalContext? = null,
        dispatch: () -> AndroidCapabilityResult
    ) {
        when (val authorization = authorizedTaskCoordinator.createAndAuthorize(
            command = command,
            capabilityId = capabilityId,
            aiProposalApproval = aiProposalApproval
        )) {
            is AuthorizedTaskStartResult.Authorized ->
                executeAndroidCapabilityWithTask(
                    capabilityId, authorization.task.taskId, authorization.invocation, dispatch
                )
            is AuthorizedTaskStartResult.Rejected -> {
                AppLogger.warn("capability_authorization_rejected", "Android capability authorization was not granted", mapOf(
                    "capability" to capabilityId,
                    "reason" to authorization.reason
                ))
                val handedOff = authorization.taskId?.let { taskId ->
                    runtime.taskCoordinator.get(taskId)?.state == TaskState.AWAITING_USER
                } == true
                addChatMessage(false, if (handedOff) {
                    SettingsStore.text(
                        "我还不能足够确定你要执行的具体操作，因此没有执行任何操作。请换一种说法，明确目标或应用名称；我会把你的新指令作为一项全新的任务重新校验。",
                        "I wasn't confident enough about the exact action, so nothing was executed. Please restate the goal or app name clearly; your new request will be validated as a completely new task."
                    )
                } else {
                    SettingsStore.text(
                        "操作未获得有效授权，已停止。",
                        "The operation did not receive valid authorization and was stopped."
                    )
                })
                showHome()
            }
        }
    }

    private fun executeAndroidCapabilityWithTask(
        capabilityId: String,
        taskId: String,
        invocation: AuthorizedExecutionHandle,
        dispatch: () -> AndroidCapabilityResult
    ) {
        val result = try {
            dispatch()
        } catch (e: Exception) {
            AndroidCapabilityResult.Failed(
                e.message ?: e.javaClass.simpleName,
                e.javaClass.simpleName
            )
        }

        val observeForeground = result is AndroidCapabilityResult.AppLaunchDispatched &&
            SettingsStore.appForegroundVerificationEnabled &&
            AppForegroundObserver.hasUsageAccess(applicationContext)

        // Lifecycle persistence and bounded observation run off the UI thread.
        // If observation is enabled, persist VERIFYING before the first UsageEvents query.
        Thread({
            if (observeForeground && result is AndroidCapabilityResult.AppLaunchDispatched) {
                val dispatchRecorded = try {
                    taskCoordinator.recordDispatched(taskId)
                    true
                } catch (_: Exception) {
                    false
                }
                if (!dispatchRecorded) {
                    // Make one closure attempt through the standard failure-reporting path;
                    // do not query usage events when the durable verification state is unavailable.
                    finishAndroidCapabilityTask(taskId, capabilityId, invocation, result)
                    return@Thread
                }

                val observation = try {
                    AppForegroundObserver(
                        applicationContext,
                        accessGranted = {
                            SettingsStore.appForegroundVerificationEnabled &&
                                AppForegroundObserver.hasUsageAccess(applicationContext)
                        }
                    ).awaitForeground(
                        result.packageName, result.dispatchStartedAtMillis
                    )
                } catch (_: Exception) {
                    AppForegroundObservation.Unavailable(AppForegroundObservation.Reason.SERVICE_UNAVAILABLE)
                }
                val observedResult = when (observation) {
                    is AppForegroundObservation.Observed ->
                        result.copy(foregroundObservedAtMillis = observation.timestampMillis)
                    is AppForegroundObservation.Unavailable -> result
                }
                finishAndroidCapabilityTask(
                    taskId, capabilityId, invocation, observedResult,
                    dispatchAlreadyRecorded = true
                )
            } else {
                finishAndroidCapabilityTask(taskId, capabilityId, invocation, result)
            }
        }, "jarvis-android-task-closure").apply { isDaemon = true }.start()
    }

    private fun finishAndroidCapabilityTask(
        taskId: String,
        capabilityId: String,
        invocation: AuthorizedExecutionHandle,
        result: AndroidCapabilityResult,
        dispatchAlreadyRecorded: Boolean = false
    ) {
        val completion = AndroidCapabilityTaskCompletionHandler(
            taskCoordinator, verificationCoordinator
        ).complete(taskId, invocation, result, dispatchAlreadyRecorded)
        val closureFailureNotice = if (completion.failureType != null) {
            val fault = completion.runtimeFault
            AppLogger.error("android_task_lifecycle_closure_failed", "Android task result could not be durably committed", mapOf(
                "task_id" to taskId,
                "capability" to capabilityId,
                "exception" to completion.failureType
            ))
            if (fault != null) {
                SettingsStore.text(
                    "操作可能已经发起，但任务最终状态未能保存（最后持久状态：${fault.lastDurableState}）。请检查设备和任务记录，不要直接重复执行。",
                    "The action may have been dispatched, but its final task state could not be saved (last durable state: ${fault.lastDurableState}). Check the device and task history; do not retry blindly."
                )
            } else {
                SettingsStore.text(
                    "任务结果未能可靠保存，请检查任务记录后再继续。",
                    "The task result could not be reliably saved. Review task history before continuing."
                )
            }
        } else null
        AppLogger.info("android_task_lifecycle_finished", "Android capability dispatch classified", mapOf(
            "task_id" to taskId,
            "capability" to capabilityId,
            "task_state" to (completion.task ?: taskCoordinator.get(taskId))?.state?.name.orEmpty(),
            "outcome" to (completion.task ?: taskCoordinator.get(taskId))?.outcome?.name.orEmpty(),
            "closure_warning" to (closureFailureNotice != null).toString()
        ))
        // The process-owned mailbox retains this result until an active Activity
        // presents it. Activity recreation must not silently drop terminal feedback.
        runtime.publishAndroidCapabilityCompletion(
            AndroidCapabilityCompletion(taskId, result, closureFailureNotice)
        )
    }

    private fun handleAndroidCapabilityResult(
        result: AndroidCapabilityResult,
        closureFailureNotice: String? = null
    ) {
        when (result) {
            AndroidCapabilityResult.SettingsDispatched -> {
                addChatMessage(false, SettingsStore.text(
                    "已向 Android 系统发起打开请求。系统已接收启动请求；我目前还不能读取目标页面来做视觉验证。",
                    "The launch request was accepted by Android. I can't yet inspect the destination screen to visually verify it."
                ))
                AppLogger.info("task_action_dispatched", "System settings intent dispatched")
            }
            is AndroidCapabilityResult.AppLaunchDispatched -> {
                if (result.foregroundObservedAtMillis != null) {
                    addChatMessage(false, SettingsStore.text(
                        "已观察到目标应用进入前台：", "Observed target app enter the foreground: "
                    ) + result.label + SettingsStore.text("。这不代表应用内操作已经完成。", ". This does not mean an in-app task has completed."))
                    AppLogger.info("app_foreground_observed", "Target app foreground event observed for this launch attempt")
                } else {
                    addChatMessage(false, SettingsStore.text("已请求打开：", "Launch requested: ") + result.label +
                        SettingsStore.text("；尚未独立确认应用是否进入前台。", "; the app's foreground entry has not been independently confirmed."))
                    AppLogger.info("app_launch_dispatched", "Installed app launch requested; destination foreground not verified")
                }
            }
            is AndroidCapabilityResult.AppNotFound ->
                addChatMessage(false, SettingsStore.text("没有找到名称完全匹配的已安装应用：", "No installed app with an exact matching name: ") + result.requestedLabel)
            AndroidCapabilityResult.AmbiguousAppName ->
                addChatMessage(false, SettingsStore.text("存在多个同名应用，为避免误打开，请提供更完整名称。", "Multiple apps share that name. Please provide a more specific name."))
            AndroidCapabilityResult.MissingLaunchIntent ->
                addChatMessage(false, SettingsStore.text("找到应用，但没有可用启动入口。", "App found, but no launch intent is available."))
            AndroidCapabilityResult.ResolvedTargetChanged ->
                addChatMessage(false, SettingsStore.text(
                    "确认期间应用目标发生变化，为避免误启动其他应用，本次已停止。请重新发出指令。",
                    "The app target changed during confirmation. JARVIS stopped to avoid launching a different app. Please issue the request again."
                ))
            is AndroidCapabilityResult.Failed -> {
                addChatMessage(false, SettingsStore.text("操作失败：", "Operation failed: ") + result.message)
                AppLogger.error("platform_capability_failed", "Android capability dispatch failed", mapOf(
                    "exception" to result.exceptionType
                ))
            }
        }
        closureFailureNotice?.let { addChatMessage(false, it) }
        showHome()
    }

    private fun showLogs() {
        currentTab = "logs"
        composerHost.visibility = View.GONE
        content.removeAllViews()
        content.addView(label(SettingsStore.text("系统遥测","SYSTEM TELEMETRY"), 10f, muted, true))
        content.addView(label(SettingsStore.text("事件日志","Event log"), 27f, white, true))
        content.addView(label(SettingsStore.text("仅保存在本机的诊断记录，不会自动上传。","Local-only diagnostic history. Nothing is uploaded automatically."), 11f, muted))
        content.addView(space(14))

        val summary = card()
        summary.addView(label(SettingsStore.text("日志状态","LOGGING STATUS"), 10f, muted, true))
        summary.addView(space(6))
        summary.addView(statusLine(SettingsStore.text("存储位置","STORAGE"), SettingsStore.text("应用私有目录","PRIVATE APP STORAGE"), green))
        summary.addView(statusLine(SettingsStore.text("日志轮转","ROTATION"), "512 KB × 4 FILES", cyan))
        summary.addView(statusLine(SettingsStore.text("保留期限","RETENTION"), SettingsStore.text("最多 7 天","UP TO 7 DAYS"), cyan))
        summary.addView(statusLine(SettingsStore.text("导出方式","EXPORT"), SettingsStore.text("仅手动导出","MANUAL ONLY"), green))
        content.addView(summary)
        content.addView(space(12))

        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actions.addView(smallButton(SettingsStore.text("刷新","REFRESH")) { showLogs() }, LinearLayout.LayoutParams(0, dp(46), 1f))
        actions.addView(smallButton(SettingsStore.text("导出","EXPORT")) { exportLogs() }, LinearLayout.LayoutParams(0, dp(46), 1f))
        actions.addView(smallButton(SettingsStore.text("清除","CLEAR")) { confirmClearLogs() }, LinearLayout.LayoutParams(0, dp(46), 1f))
        content.addView(actions)
        content.addView(space(8))
        val filters = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("ALL", "INFO", "WARN", "ERROR").forEach { filter ->
            filters.addView(smallButton(if (currentLogFilter == filter) "• $filter" else filter) {
                currentLogFilter = filter
                showLogs()
            }, LinearLayout.LayoutParams(0, dp(40), 1f))
        }
        content.addView(filters)
        content.addView(space(6))
        content.addView(actionButton(SettingsStore.text("采集 Android 系统日志（500 行）","CAPTURE ANDROID SYSTEM LOG (500 LINES)")) {
            confirmSystemLogCapture()
        })
        content.addView(space(12))

        val logText = TextView(this).apply {
            text = AppLogger.readRecent(200, currentLogFilter) + "\n\nLatest system logcat: " + if (AppLogger.hasSystemSnapshot()) "captured and ready to export" else "not captured"
            textSize = scaledTextSize(12f)
            setTextColor(white)
            typeface = Typeface.MONOSPACE
            setPadding(dp(12), dp(14), dp(12), dp(14))
            background = glassBackground(16)
            setTextIsSelectable(true)
        }
        content.addView(logText, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
    }

    private fun showSettings() {
        currentTab = "settings"; composerHost.visibility = View.GONE; content.removeAllViews()
        content.addView(label(SettingsStore.text("个性化与控制","PERSONALIZATION & CONTROL"),10f,muted,true))
        content.addView(label(SettingsStore.text("设置中心","Settings"),27f,white,true))
        content.addView(label(SettingsStore.text("更改保存在本机，重启后仍然有效。","Changes are saved locally and persist after restart."),11f,muted))
        settingsSection(SettingsStore.text("外观","APPEARANCE"))
        settingsRow(SettingsStore.text("界面语言","Language"), if(SettingsStore.language=="zh") "简体中文" else if(SettingsStore.language=="en") "English" else SettingsStore.text("跟随系统","Follow system")) { chooseSetting("language",arrayOf("system","zh","en"),arrayOf(SettingsStore.text("跟随系统","Follow system"),SettingsStore.text("简体中文","Simplified Chinese"),"English")) }
        settingsRow(SettingsStore.text("主题","Theme"),if(SettingsStore.theme=="light") SettingsStore.text("浅色","Light") else SettingsStore.text("深色","Dark")) { chooseSetting("theme",arrayOf("dark","light"),arrayOf(SettingsStore.text("深色","Dark"),SettingsStore.text("浅色","Light"))) }
        settingsRow(SettingsStore.text("强调色","Accent color"),when(SettingsStore.accent) { "blue"->SettingsStore.text("科技蓝","Tech blue"); "purple"->SettingsStore.text("紫色","Purple"); "green"->SettingsStore.text("绿色","Green"); else->SettingsStore.text("科技青色","Tech cyan") }) { chooseSetting("accent",arrayOf("cyan","blue","purple","green"),arrayOf(SettingsStore.text("科技青色","Tech cyan"),SettingsStore.text("科技蓝","Tech blue"),SettingsStore.text("紫色","Purple"),SettingsStore.text("绿色","Green"))) }
        settingsRow(SettingsStore.text("字体大小","Font size"),SettingsStore.fontScale.toString()+"%") { chooseSetting("font_scale",arrayOf("90","100","110","115","120","130","140"),arrayOf("90%","100%","110%","115%","120%","130%","140%")) }
        settingsSection(SettingsStore.text("安全与权限","SECURITY & PERMISSIONS"))
        settingsRow(SettingsStore.text("Root 操作确认","Root action confirmation"),SettingsStore.text("强制开启","Always on")) { AlertDialog.Builder(this).setMessage(SettingsStore.text("安全确认目前固定开启。当前 Root 诊断为只读，未来任何写入或修改操作都必须单独确认。","Safety confirmation is enforced. Current Root diagnostics are read-only; all future write or modification actions must require explicit confirmation.")).setPositiveButton(SettingsStore.text("知道了","OK"),null).show() }
        content.addView(label(SettingsStore.text("当前 Root 诊断均为只读；此项为未来写入操作预留。","Root diagnostics are read-only; this preference is reserved for future write actions."),10f,muted))
        settingsSection(SettingsStore.text("应用前台验证","APP FOREGROUND VERIFICATION"))
        val usageAccess = AppForegroundObserver.hasUsageAccess(applicationContext)
        val foregroundStatus = when {
            !SettingsStore.appForegroundVerificationEnabled -> SettingsStore.text("关闭","Off")
            !AppForegroundObserver.isSupported() -> SettingsStore.text("需要 Android 15+","Requires Android 15+")
            usageAccess -> SettingsStore.text("已启用","Enabled")
            else -> SettingsStore.text("权限未授予或已撤销","Access not granted or revoked")
        }
        settingsRow(
            SettingsStore.text("验证应用是否进入前台","Verify app foreground"),
            foregroundStatus
        ) { showAppForegroundVerificationDialog() }
        content.addView(label(
            SettingsStore.text(
                "仅在你明确开启后，Android 15 及以上会在系统查询层按目标应用过滤本次启动的前台事件。不建立使用统计、不保存事件历史；不会验证应用内部操作是否完成。",
                "Only after you explicitly enable it, Android 15 and later filter foreground events for the target app at the system query layer. JARVIS does not build usage analytics, store event history or verify completion of actions inside the app."
            ),10f,muted
        ))
        settingsSection(SettingsStore.text("长期记忆","LONG-TERM MEMORY"))
        settingsRow(SettingsStore.text("存储策略","Storage policy"),when(SettingsStore.memoryMode) { "local_only"->SettingsStore.text("仅本地","Local only"); "disabled"->SettingsStore.text("关闭","Off"); else->SettingsStore.text("本地优先","Local first") }) { chooseSetting("memory_mode",arrayOf("local_first","local_only","disabled"),arrayOf(SettingsStore.text("本地优先","Local first"),SettingsStore.text("仅本地","Local only"),SettingsStore.text("关闭","Off"))) }
        content.addView(label(SettingsStore.text("记忆引擎尚未接入；当前只保存策略，不创建或上传记忆。","Memory engine is not connected; this only stores the policy and does not create or upload memories."),10f,muted))
        settingsSection(SettingsStore.text("日志与诊断","LOGGING & DIAGNOSTICS"))
        settingsRow(SettingsStore.text("默认日志筛选","Default log filter"),SettingsStore.logLevel) { chooseSetting("log_level",arrayOf("ALL","INFO","WARN","ERROR"),arrayOf("ALL","INFO","WARN","ERROR")) }
        settingsRow(SettingsStore.text("清除本地日志","Clear local logs"),SettingsStore.text("需要确认","Confirmation required")) { confirmClearLogs() }
        settingsSection(SettingsStore.text("语音与 AI","VOICE & AI"))
        val aiConfigured = runCatching { runtime.aiCredentialStore.hasApiKey() }.getOrDefault(false)
        settingsRow(
            SettingsStore.text("OpenAI API 密钥", "OpenAI API key"),
            if (aiConfigured) SettingsStore.text("已安全保存", "Securely saved")
            else SettingsStore.text("未配置", "Not configured")
        ) { showAiCredentialDialog() }
        content.addView(label(
            SettingsStore.text(
                "启用后，聊天任务文本会发送到 OpenAI 进行规划；不会上传本地日志、Root 输出或任务历史。API 使用可能单独收费，与 ChatGPT 订阅无关。密钥由 Android Keystore 加密保存。",
                "When enabled, chat task text is sent to OpenAI for planning. Local logs, Root output and task history are not uploaded. API usage may incur separate charges and is not included with a ChatGPT subscription. The key is encrypted with Android Keystore."
            ),10f,muted
        ))
        content.addView(actionButton(SettingsStore.text("恢复默认设置","RESTORE DEFAULTS")) {
            SettingsStore.language="system"; SettingsStore.theme="dark"; SettingsStore.accent="cyan"; SettingsStore.fontScale=115
            SettingsStore.confirmRootActions=true; SettingsStore.memoryMode="local_first"; SettingsStore.logLevel="ALL"; currentLogFilter="ALL"
            SettingsStore.appForegroundVerificationEnabled=false; SettingsStore.appForegroundVerificationSetupPending=false
            SettingsStore.appForegroundVerificationLaunchPending=false
            SettingsStore.appForegroundVerificationConsentChoiceRecorded=false
            applyTheme(); showSettings(); AppLogger.info("settings_reset","Settings restored to defaults")
        })
    }

    private fun showAppForegroundVerificationDialog() {
        if (!AppForegroundObserver.isSupported()) {
            AlertDialog.Builder(this)
                .setTitle(SettingsStore.text("当前 Android 版本不支持", "Android version not supported"))
                .setMessage(SettingsStore.text(
                    "为避免读取其他应用的使用事件，自动前台验证仅支持 Android 15（API 35）及以上。你仍然可以正常启动应用。",
                    "To avoid querying usage events for other apps, automatic foreground verification requires Android 15 (API 35) or later. App launching remains available."
                ))
                .setPositiveButton(SettingsStore.text("知道了","OK"), null)
                .show()
            return
        }
        if (SettingsStore.appForegroundVerificationEnabled &&
            !AppForegroundObserver.hasUsageAccess(applicationContext)
        ) {
            AlertDialog.Builder(this)
                .setTitle(SettingsStore.text("需要重新授予 Usage Access", "Usage Access needs to be granted again"))
                .setMessage(SettingsStore.text(
                    "JARVIS 的前台验证功能仍已启用，但 Android 系统权限当前未授予或已撤销。你可以重新打开系统设置授予权限；不授予时，打开应用仍可使用，但结果不会被自动验证。",
                    "Foreground verification remains enabled in JARVIS, but Android special access is not currently granted. You can reopen system settings to grant it. App launching still works without it, but foreground will not be automatically verified."
                ))
                .setNegativeButton(SettingsStore.text("稍后","Later"), null)
                .setPositiveButton(SettingsStore.text("前往系统设置","Open system settings")) { _, _ ->
                    SettingsStore.appForegroundVerificationSetupPending = true
                    startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                }.show()
            return
        }
        if (SettingsStore.appForegroundVerificationEnabled) {
            AlertDialog.Builder(this)
                .setTitle(SettingsStore.text("关闭应用前台验证？", "Disable app foreground verification?"))
                .setMessage(SettingsStore.text(
                    "关闭后，启动应用仍可正常使用，但 JARVIS 不再尝试自动确认目标应用是否进入前台。你也可以随时在 Android 系统设置中撤销 Usage Access。",
                    "Disabling this keeps app launching available, but JARVIS will no longer attempt to confirm whether the target app entered the foreground. You can also revoke Usage Access at any time in Android Settings."
                ))
                .setNegativeButton(SettingsStore.text("取消","Cancel"), null)
                .setPositiveButton(SettingsStore.text("关闭","Disable")) { _, _ ->
                    SettingsStore.appForegroundVerificationEnabled = false
                    SettingsStore.appForegroundVerificationSetupPending = false
                    showSettings()
                }.show()
            return
        }
        AlertDialog.Builder(this)
            .setTitle(SettingsStore.text("启用应用前台验证？", "Enable app foreground verification?"))
            .setMessage(SettingsStore.text(
                "Android 会授予 JARVIS 读取应用使用事件的特殊访问权限。JARVIS 只会在你明确发起打开应用的任务后，短暂筛选指定应用在本次请求后进入前台的事件；不会建立使用统计、保存事件历史或上传数据。它不能确认应用内部操作是否完成。你可以随时关闭此功能或撤销系统权限。",
                "Android grants JARVIS special access to app-usage events. Only after you explicitly launch an app, JARVIS briefly filters for a foreground event from that exact app after this request. It does not build usage analytics, save event history or upload data. It cannot confirm actions inside the app. You can disable this feature or revoke system access at any time."
            ))
            .setNegativeButton(SettingsStore.text("暂不启用","Not now"), null)
            .setPositiveButton(SettingsStore.text("前往系统设置","Open system settings")) { _, _ ->
                SettingsStore.appForegroundVerificationSetupPending = true
                try {
                    startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                } catch (_: Exception) {
                    SettingsStore.appForegroundVerificationSetupPending = false
                    addChatMessage(false, SettingsStore.text("无法打开 Usage Access 设置。", "Could not open Usage Access settings."))
                    showSettings()
                }
            }.show()
    }

    private fun showAiCredentialDialog() {
        val configured = runCatching { runtime.aiCredentialStore.hasApiKey() }.getOrDefault(false)
        val input = EditText(this).apply {
            hint = SettingsStore.text("粘贴 OpenAI API Key", "Paste OpenAI API key")
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setSingleLine(true)
            setTextColor(white)
            setHintTextColor(muted)
        }
        val builder = AlertDialog.Builder(this)
            .setTitle(SettingsStore.text("配置 AI 服务", "Configure AI provider"))
            .setMessage(SettingsStore.text(
                "只有保存密钥后才会启用云端规划。你发送的聊天任务文本和固定规划指令会发送到 OpenAI API。JARVIS 不会发送本地日志、Root 输出、任务历史或设备遥测。API 调用可能产生独立费用；ChatGPT 订阅不包含 API 额度。密钥将使用 Android Keystore 加密保存在本机。",
                "Remote planning is enabled only after you save a key. Your chat task text and fixed planning instructions will be sent to the OpenAI API. JARVIS does not send local logs, Root output, task history or device telemetry. API calls may incur separate charges; a ChatGPT subscription does not include API credits. The key is encrypted locally using Android Keystore."
            ))
            .setView(input)
            .setNegativeButton(SettingsStore.text("取消", "Cancel"), null)
            .setPositiveButton(SettingsStore.text("保存并启用", "Save and enable"), null)
        if (configured) {
            builder.setNeutralButton(SettingsStore.text("移除密钥", "Remove key")) { _, _ ->
                try {
                    runtime.aiCredentialStore.removeApiKey()
                    AppLogger.info("ai_credential_removed", "AI provider credential removed")
                    showSettings()
                } catch (_: Exception) {
                    AlertDialog.Builder(this)
                        .setMessage(SettingsStore.text("密钥移除失败，请稍后重试。", "Could not remove the API key. Please try again."))
                        .setPositiveButton(SettingsStore.text("确定", "OK"), null).show()
                }
            }
        }
        val dialog = builder.create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val key = input.text?.toString().orEmpty()
                try {
                    runtime.aiCredentialStore.saveApiKey(key)
                    input.text?.clear()
                    AppLogger.info("ai_credential_saved", "AI provider credential saved securely")
                    dialog.dismiss()
                    showSettings()
                } catch (_: Exception) {
                    input.text?.clear()
                    input.error = SettingsStore.text("密钥无效或无法安全保存", "Invalid key or secure storage unavailable")
                }
            }
        }
        dialog.show()
    }

    private fun settingsSection(title:String) { val v=label(title,10f,cyan,true); v.setPadding(0,dp(10),0,dp(6)); content.addView(v) }
    private fun settingsRow(title:String,value:String,action:()->Unit) { val b=actionButton(title+"    ›    "+value,action); b.gravity=Gravity.CENTER_VERTICAL; content.addView(b); content.addView(space(5)) }
    private fun chooseSetting(key:String,values:Array<String>,labels:Array<String>) {
        val current=when(key) { "language"->SettingsStore.language; "theme"->SettingsStore.theme; "accent"->SettingsStore.accent; "font_scale"->SettingsStore.fontScale.toString(); "memory_mode"->SettingsStore.memoryMode; else->SettingsStore.logLevel }
        AlertDialog.Builder(this).setTitle(SettingsStore.text("选择选项","Choose an option")).setSingleChoiceItems(labels,values.indexOf(current).coerceAtLeast(0)) { dialog,which ->
            when(key) { "language"->SettingsStore.language=values[which]; "theme"->SettingsStore.theme=values[which]; "accent"->SettingsStore.accent=values[which]; "font_scale"->SettingsStore.fontScale=values[which].toInt(); "memory_mode"->SettingsStore.memoryMode=values[which]; else->{ SettingsStore.logLevel=values[which]; currentLogFilter=values[which] } }
            AppLogger.info("setting_changed","Preference updated",mapOf("key" to key,"value" to values[which])); dialog.dismiss(); applyTheme(); showSettings()
        }.setNegativeButton(SettingsStore.text("取消","Cancel"),null).show()
    }
    private fun applyTheme() { window.statusBarColor=bg; window.navigationBarColor=bg; window.decorView.systemUiVisibility=if(SettingsStore.theme=="light") View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR else 0; root.background=screenBackground(); content.setBackgroundColor(Color.TRANSPARENT); root.getChildAt(0)?.background=glassBackground(22); root.getChildAt(2)?.background=glassBackground(24) }

    private fun addDiagnosticButton(title: String, capabilityId: String) {
        val button = actionButton(title) { requestCapability(capabilityId) }
        button.isEnabled = !busy.get()
        diagnosticButtons.add(button)
        content.addView(button)
        content.addView(space(6))
    }

    private fun runDiagnostic(
        command: LocalTaskCommand.InvokeCapability,
        sensitiveActionTicket: SensitiveActionApprovalTicket?
    ) {
        val capabilityId = command.definition.id
        val capability = when (val validation = CapabilityRegistry.validate(
            CapabilityRequest(capabilityId, command.arguments)
        )) {
            is CapabilityValidation.Accepted -> validation.definition
            is CapabilityValidation.Rejected -> null
        }
        val kind = when (capabilityId) {
            "device.report" -> "report"
            "root.status" -> "root"
            "kernelsu.modules" -> "module"
            "system.logcat.capture" -> "logcat"
            else -> null
        }
        if (capability == null || kind == null ||
            capability.route !in setOf(
                CapabilityRoute.DEVICE_DIAGNOSTIC,
                CapabilityRoute.ROOT_READ_ONLY_DIAGNOSTIC
            ) || !capability.requiresRoot
        ) {
            sensitiveActionTicket?.let { runtime.sensitiveActionApprovalRegistry.revoke(it) }
            AppLogger.warn("diagnostic_blocked", "Unregistered or non-Root diagnostic rejected", mapOf(
                "type" to (kind ?: "unknown")
            ))
            if (chatDiagnosticPending) {
                chatDiagnosticPending = false
                addChatMessage(false, SettingsStore.text("该诊断能力未注册，已安全拒绝。", "This diagnostic capability is not registered and was blocked."))
                showHome()
            }
            return
        }
        if (!busy.compareAndSet(false, true)) {
            sensitiveActionTicket?.let { runtime.sensitiveActionApprovalRegistry.revoke(it) }
            if (chatDiagnosticPending) {
                chatDiagnosticPending = false
                addChatMessage(false, SettingsStore.text("另一个检测正在运行，请稍后重试。", "Another diagnostic is running. Please try again shortly."))
                showHome()
            }
            return
        }
        val managedTask = try {
            taskCoordinator.createForAuthorization(capabilityId)
        } catch (e: Exception) {
            sensitiveActionTicket?.let { runtime.sensitiveActionApprovalRegistry.revoke(it) }
            busy.set(false)
            AppLogger.error("task_lifecycle_rejected", "Diagnostic task could not be created", mapOf(
                "capability" to capabilityId, "exception" to e.javaClass.simpleName
            ))
            addChatMessage(false, SettingsStore.text("任务未能通过生命周期校验，已停止。", "The task failed lifecycle validation and was stopped."))
            showHome()
            return
        }
        diagnosticCancellationRequested.set(false)
        val replyToChat = chatDiagnosticPending
        chatDiagnosticPending = false
        diagnosticButtons.forEach { it.isEnabled = false }
        latestDiagnostic = "Authorizing $kind diagnostic…"
        AppLogger.info("diagnostic_authorization_started", "Root diagnostic authorization started", mapOf(
            "type" to kind, "task_id" to managedTask.taskId
        ))
        if (currentTab == "home") showHome()

        val taskRuntime = runtime
        taskRuntime.worker.execute {
            DiagnosticTaskRunner(taskRuntime).run(
                taskId = managedTask.taskId,
                kind = kind,
                capability = capability,
                command = command,
                sensitiveActionTicket = sensitiveActionTicket,
                replyToChat = replyToChat
            )
        }
    }

    private fun confirmSystemLogCapture() {
        AlertDialog.Builder(this)
            .setTitle(SettingsStore.text("采集 Android 系统日志？","Capture Android system log?"))
            .setMessage(SettingsStore.text("将通过 Root 读取最近 500 行 Android logcat 并保存在本机。系统日志可能包含应用名称、网络详情或个人信息，分享前请先检查。","This reads the latest 500 Android logcat lines through Root and stores them locally. System logs may contain app names, network details or personal information. Review before sharing."))
            .setNegativeButton(SettingsStore.text("取消","CANCEL"), null)
            .setPositiveButton(SettingsStore.text("采集","CAPTURE")) { _, _ ->
                val plan = LocalTaskPlan(LocalTaskAction.CAPTURE_SYSTEM_LOG, "capture_system_log")
                when (val command = LocalTaskDispatcher.dispatch(
                    plan,
                    DispatchApproval.EXPLICIT_USER_CONFIRMATION
                )) {
                    is LocalTaskCommand.InvokeCapability -> {
                        val ticket = runtime.sensitiveActionApprovalRegistry.issue(
                            capabilityId = command.definition.id,
                            arguments = command.arguments
                        )
                        if (ticket == null) {
                            addChatMessage(false, SettingsStore.text(
                                "安全确认凭证暂不可用，操作未执行。请稍后重试。",
                                "A secure approval token is unavailable; the action was not run. Please try again."
                            ))
                            showHome()
                        } else {
                            executeCapability(command, sensitiveActionTicket = ticket)
                        }
                    }
                    else -> {
                        AppLogger.warn("system_log_capture_blocked", "Confirmed log capture was not registered")
                        AlertDialog.Builder(this)
                            .setMessage(SettingsStore.text("系统日志采集能力不可用。", "System log capture is unavailable."))
                            .setPositiveButton(SettingsStore.text("确定","OK"), null)
                            .show()
                    }
                }
            }
            .show()
    }

    private fun confirmClearLogs() {
        AlertDialog.Builder(this)
            .setTitle(SettingsStore.text("清除本地日志？","Clear local logs?"))
            .setMessage(SettingsStore.text("这将删除 JARVIS 保存在本机的诊断历史。","This deletes the diagnostic history stored by JARVIS on this device."))
            .setNegativeButton(SettingsStore.text("取消","CANCEL"), null)
            .setPositiveButton(SettingsStore.text("清除","CLEAR")) { _, _ ->
                AppLogger.clear()
                AppLogger.info("logs_cleared_confirmed", "User cleared local event history")
                showLogs()
            }.show()
    }

    private fun exportLogs() {
        val text = AppLogger.exportText()
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "JARVIS diagnostic logs")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        AppLogger.info("logs_exported", "User initiated manual log export")
        startActivity(Intent.createChooser(intent, SettingsStore.text("分享 JARVIS 日志","Share JARVIS logs")))
    }

    /** Translucent surfaces inspired by Liquid Glass. Uses a safe fallback on API 26–30. */
    private fun glassBackground(radius: Int, accented: Boolean = false): GradientDrawable {
        val light = SettingsStore.theme == "light"
        val top = if (light) Color.argb(232, 255, 255, 255) else Color.argb(218, 34, 57, 80)
        val bottom = if (light) Color.argb(205, 238, 247, 252) else Color.argb(188, 10, 25, 43)
        val outline = if (accented) Color.argb(150, 93, 222, 255) else Color.argb(66, 218, 240, 255)
        return GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(top, bottom)).apply {
            cornerRadius = dp(radius).toFloat()
            setStroke(dp(1), outline)
        }
    }

    private fun screenBackground(): GradientDrawable {
        return if (SettingsStore.theme == "light") {
            GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(226, 240, 249), Color.rgb(244, 249, 252), Color.rgb(219, 235, 246)))
        } else {
            GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(5, 12, 25), Color.rgb(9, 25, 43), Color.rgb(7, 15, 31)))
        }
    }

    private fun roundedBackground(color: Int, radius: Int, strokeColor: Int = Color.TRANSPARENT): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            if (strokeColor != Color.TRANSPARENT) setStroke(dp(1), strokeColor)
        }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), dp(14), dp(14), dp(14))
        background = glassBackground(18)
    }

    private fun statusLine(name: String, value: String, valueColor: Int): View {
        val row = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        row.addView(label(name, 10f, muted, true), LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(label(value, 10f, valueColor, true))
        return row
    }

    private fun actionButton(text: String, action: () -> Unit) = Button(this).apply {
        this.text = text
        textSize = scaledTextSize(13f)
        isAllCaps = false
        setTextColor(cyan)
        background = glassBackground(13)
        setPadding(dp(12), dp(8), dp(12), dp(8))
        setOnClickListener { action() }
    }

    private fun smallButton(text: String, action: () -> Unit) = Button(this).apply {
        this.text = text
        textSize = scaledTextSize(12f)
        isAllCaps = false
        setTextColor(cyan)
        background = glassBackground(12)
        setPadding(dp(8), dp(6), dp(8), dp(6))
        setOnClickListener { action() }
    }

    /** Keeps secondary labels readable while honoring app and Android system font scaling. */
    private fun scaledTextSize(requestedSp: Float): Float {
        val readableBase = when {
            requestedSp < 10f -> 11f
            requestedSp < 11f -> 12f
            requestedSp < 12f -> 13f
            requestedSp < 14f -> 14f
            else -> requestedSp
        }
        return readableBase * SettingsStore.fontScale / 100f
    }

    private fun label(text: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            this.text = text
            textSize = scaledTextSize(size)
            setTextColor(color)
            if (bold) typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

    private fun space(height: Int) = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(1, dp(height))
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()


    private fun addChatMessage(fromUser: Boolean, message: String) {
        chatMessages.add(fromUser to message.take(8_000))
        while (chatMessages.size > 40) chatMessages.removeAt(0)
    }

    private fun restoreConversation(state: Bundle?) {
        if (state == null) return
        val app = application as JarvisApplication
        val sameProcess = state.getString("jarvis_process_session_id") == app.processSessionId
        if (sameProcess) {
            state.getLongArray("jarvis_presented_ai_proposal_ids")
                ?.forEach { presentedAiProposalIds.add(it) }
        }
        latestDiagnostic = state.getString("jarvis_latest_diagnostic") ?: latestDiagnostic
        val texts = state.getStringArrayList("jarvis_chat_texts") ?: arrayListOf()
        val flags = state.getBooleanArray("jarvis_chat_senders") ?: booleanArrayOf()
        for (index in 0 until minOf(texts.size, flags.size, 40)) {
            addChatMessage(flags[index], texts[index] ?: continue)
        }
        if (!sameProcess) {
            ChatTranscriptMessages.reconcileAfterProcessRestart(
                messages = chatMessages,
                pendingTexts = setOf(
                    "正在安全地分析你的任务…",
                    "Planning your task securely…"
                ),
                reviewPrefixes = listOf(
                    "我已经生成一个建议方案，尚未执行。",
                    "I've prepared a proposal. Nothing has been executed."
                ),
                interruptionText = SettingsStore.text(
                    "上次 AI 请求因应用进程重启而中断，未执行操作。请重新提交任务。",
                    "The previous AI request was interrupted when the app process restarted. No action was executed; please submit the task again."
                ),
                hadUnresolvedRequest = state.getBoolean("jarvis_ai_unresolved_at_save", false),
                hadPendingReview = state.getBoolean(
                    "jarvis_ai_review_pending",
                    state.getBoolean("jarvis_ai_unresolved_at_save", false)
                )
            )
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        val recent = chatMessages.takeLast(40)
        outState.putStringArrayList("jarvis_chat_texts", ArrayList(recent.map { it.second }))
        outState.putBooleanArray("jarvis_chat_senders", recent.map { it.first }.toBooleanArray())
        outState.putString("jarvis_latest_diagnostic", latestDiagnostic.take(4_000))
        val app = application as JarvisApplication
        outState.putString("jarvis_process_session_id", app.processSessionId)
        outState.putBoolean("jarvis_ai_unresolved_at_save", runtime.aiPlanningCoordinator.hasUnresolvedRequest())
        outState.putBoolean("jarvis_ai_review_pending", pendingAiPlan != null && pendingAiRequestId != null)
        outState.putLongArray("jarvis_presented_ai_proposal_ids", presentedAiProposalIds.toLongArray())
        super.onSaveInstanceState(outState)
    }

    override fun onStart() {
        super.onStart()
        runtime.addCompletionListener(this)
    }

    override fun onResume() {
        super.onResume()
        activityResumed = true
        runtime.addAiPlanningListener(this)
        runtime.dispatchPendingAiPlanning()
        runtime.addAndroidCapabilityCompletionListener(this)
        runtime.dispatchPendingAndroidCapabilityCompletions()
        runtime.dispatchPendingCompletions()

        // Keep a launch-pending marker until the user accepts or cancels the
        // post-settings confirmation. If this Activity is recreated while the
        // dialog is visible, the in-memory command is intentionally lost, but
        // the marker lets the new Activity explain that the request was not run.
        if (SettingsStore.appForegroundVerificationSetupPending ||
            SettingsStore.appForegroundVerificationLaunchPending
        ) {
            SettingsStore.appForegroundVerificationSetupPending = false
            val launchWasPending = SettingsStore.appForegroundVerificationLaunchPending
            val pendingCommand = pendingForegroundSetupCommand
            val pendingTarget = pendingForegroundSetupTarget
            val pendingApproval = pendingForegroundSetupApproval
            val supported = AppForegroundObserver.isSupported()
            val usageAccessGranted = supported &&
                AppForegroundObserver.hasUsageAccess(applicationContext)
            val granted = AppForegroundVerificationPolicy.canEnable(supported, usageAccessGranted)
            if (granted) {
                SettingsStore.appForegroundVerificationEnabled = true
                SettingsStore.appForegroundVerificationConsentChoiceRecorded = true
                AppLogger.info("app_foreground_verification_enabled", "User enabled app foreground verification")
            } else {
                SettingsStore.appForegroundVerificationEnabled = false
                addChatMessage(false, SettingsStore.text(
                    if (supported)
                        "未授予 Usage Access，应用前台验证保持关闭。"
                    else "应用前台验证需要 Android 15（API 35）及以上，当前功能保持关闭。",
                    if (supported)
                        "Usage Access was not granted; app foreground verification remains disabled."
                    else "App foreground verification requires Android 15 (API 35) or later; the feature remains disabled."
                ))
            }

            if (AppForegroundVerificationPolicy.shouldReportInterruptedLaunch(
                    launchWasPending, pendingCommand != null
                )
            ) {
                // The old command is not persisted or replayed. Clear the marker
                // only after recognizing the interrupted request.
                SettingsStore.appForegroundVerificationLaunchPending = false
                addChatMessage(false, SettingsStore.text(
                    "刚才的打开应用请求没有继续执行（应用界面在系统设置期间被重建或进程结束）。权限状态已更新；请重新发出打开应用指令。JARVIS 不会自动重放旧请求。",
                    "The previous app-launch request was not resumed because the app Activity or process was recreated while system settings were open. Permission status has been updated; issue the app-launch request again. JARVIS will not replay the old request automatically."
                ))
                // addChatMessage updates the model only; refresh the visible
                // conversation after lifecycle recovery so the notice is not hidden.
                if (currentTab == "home") showHome()
            }

            if (AppForegroundVerificationPolicy.shouldShowLaunchConfirmation(
                    launchWasPending, pendingCommand != null, pendingForegroundSetupConfirmationShown
                )
            ) {
                // The policy guarantees this logically, but Kotlin cannot infer a smart cast
                // from a boolean helper call. Capture a non-null command for dialog callbacks.
                val commandToResume = pendingCommand ?: return
                pendingForegroundSetupConfirmationShown = true
                if (granted) {
                    AlertDialog.Builder(this)
                        .setTitle(SettingsStore.text("验证权限已启用", "Verification access enabled"))
                        .setMessage(SettingsStore.text(
                            "已获得 Usage Access。是否继续执行刚才已确认的打开应用请求？",
                            "Usage Access is now granted. Continue with the app-launch request you already approved?"
                        ))
                        .setNegativeButton(SettingsStore.text("取消", "Cancel")) { _, _ ->
                            pendingForegroundSetupCommand = null
                            pendingForegroundSetupTarget = null
                            pendingForegroundSetupApproval?.let { runtime.aiProposalApprovalRegistry.revoke(it.ticket) }
                            pendingForegroundSetupApproval = null
                            pendingForegroundSetupConfirmationShown = false
                            SettingsStore.appForegroundVerificationLaunchPending = false
                            addChatMessage(false, SettingsStore.text("已取消打开应用请求，没有执行操作。", "App-launch request cancelled. Nothing was executed."))
                            showHome()
                        }
                        .setPositiveButton(SettingsStore.text("继续打开", "Continue opening")) { _, _ ->
                            pendingForegroundSetupCommand = null
                            pendingForegroundSetupTarget = null
                            pendingForegroundSetupApproval = null
                            pendingForegroundSetupConfirmationShown = false
                            executeCapability(
                                commandToResume, showStatusMessage = false,
                                expectedAppTarget = pendingTarget, aiProposalApproval = pendingApproval
                            )
                            SettingsStore.appForegroundVerificationLaunchPending = false
                        }
                        .setOnCancelListener {
                            pendingForegroundSetupCommand = null
                            pendingForegroundSetupTarget = null
                            pendingForegroundSetupApproval?.let { runtime.aiProposalApprovalRegistry.revoke(it.ticket) }
                            pendingForegroundSetupApproval = null
                            pendingForegroundSetupConfirmationShown = false
                            SettingsStore.appForegroundVerificationLaunchPending = false
                            addChatMessage(false, SettingsStore.text("已取消打开应用请求，没有执行操作。", "App-launch request cancelled. Nothing was executed."))
                            showHome()
                        }
                        .show().also { dialog ->
                            postSettingsLaunchConfirmationDialog = dialog
                            dialog.setOnDismissListener {
                                if (postSettingsLaunchConfirmationDialog === dialog) {
                                    postSettingsLaunchConfirmationDialog = null
                                }
                            }
                        }
                } else {
                    AlertDialog.Builder(this)
                        .setTitle(SettingsStore.text("尚未启用前台验证", "Foreground verification not enabled"))
                        .setMessage(SettingsStore.text(
                            "没有授予 Usage Access。你仍可继续打开应用，但这次无法自动确认它是否进入前台。",
                            "Usage Access was not granted. You can still open the app, but JARVIS cannot automatically confirm that it entered the foreground."
                        ))
                        .setNegativeButton(SettingsStore.text("取消", "Cancel")) { _, _ ->
                            pendingForegroundSetupCommand = null
                            pendingForegroundSetupTarget = null
                            pendingForegroundSetupApproval?.let { runtime.aiProposalApprovalRegistry.revoke(it.ticket) }
                            pendingForegroundSetupApproval = null
                            pendingForegroundSetupConfirmationShown = false
                            SettingsStore.appForegroundVerificationLaunchPending = false
                            addChatMessage(false, SettingsStore.text("已取消打开应用请求，没有执行操作。", "App-launch request cancelled. Nothing was executed."))
                            showHome()
                        }
                        .setPositiveButton(SettingsStore.text("继续打开（不验证）", "Open without verification")) { _, _ ->
                            pendingForegroundSetupCommand = null
                            pendingForegroundSetupTarget = null
                            pendingForegroundSetupApproval = null
                            pendingForegroundSetupConfirmationShown = false
                            executeCapability(
                                commandToResume, showStatusMessage = false,
                                expectedAppTarget = pendingTarget, aiProposalApproval = pendingApproval
                            )
                            SettingsStore.appForegroundVerificationLaunchPending = false
                        }
                        .setOnCancelListener {
                            pendingForegroundSetupCommand = null
                            pendingForegroundSetupTarget = null
                            pendingForegroundSetupApproval?.let { runtime.aiProposalApprovalRegistry.revoke(it.ticket) }
                            pendingForegroundSetupApproval = null
                            pendingForegroundSetupConfirmationShown = false
                            SettingsStore.appForegroundVerificationLaunchPending = false
                            addChatMessage(false, SettingsStore.text("已取消打开应用请求，没有执行操作。", "App-launch request cancelled. Nothing was executed."))
                            showHome()
                        }
                        .show().also { dialog ->
                            postSettingsLaunchConfirmationDialog = dialog
                            dialog.setOnDismissListener {
                                if (postSettingsLaunchConfirmationDialog === dialog) {
                                    postSettingsLaunchConfirmationDialog = null
                                }
                            }
                        }
                }
            }
            if (currentTab == "settings") showSettings()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != voiceInputRequestCode) return
        if (resultCode == RESULT_OK) {
            val transcript = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            if (transcript.isNotBlank()) {
                chatInput.setText(transcript)
                chatInput.setSelection(chatInput.text.length)
                chatInput.requestFocus()
                AppLogger.info("voice_input_transcribed", "Speech recognition returned a draft for user review", mapOf(
                    "transcript_chars" to transcript.length.toString()
                ))
            } else {
                addChatMessage(false, SettingsStore.text("没有识别到内容，请再试一次或使用文字输入。", "I didn't catch that. Try again or use text input."))
                showHome()
            }
        }
    }

    override fun onPause() {
        activityResumed = false
        runtime.removeAiPlanningListener(this)
        runtime.removeAndroidCapabilityCompletionListener(this)
        super.onPause()
    }

    override fun onStop() {
        runtime.removeCompletionListener(this)
        super.onStop()
    }

    override fun onAndroidCapabilityCompletion(taskId: String) {
        runOnUiThread {
            if (!activityResumed || isFinishing || isDestroyed) return@runOnUiThread
            if (!handledAndroidCapabilityCompletionIds.add(taskId)) return@runOnUiThread
            val event = runtime.pendingAndroidCapabilityCompletion(taskId) ?: return@runOnUiThread
            handleAndroidCapabilityResult(event.result, event.closureFailureNotice)
            runtime.acknowledgeAndroidCapabilityCompletion(taskId)
        }
    }

    override fun onDiagnosticCompletion(event: DiagnosticCompletion) {
        runOnUiThread {
            if (!activityResumed || isFinishing || isDestroyed) return@runOnUiThread
            if (!handledCompletionIds.add(event.taskId)) return@runOnUiThread
            runtime.acknowledgeCompletion(event.taskId)
            busy.set(false)
            latestDiagnostic = event.result
            if (event.replyToChat) {
                addChatMessage(false, SettingsStore.text("检测已结束。以下是实际结果：\\n", "Diagnostic finished. Here is the result:\\n") + event.result)
            }
            diagnosticButtons.forEach { it.isEnabled = true }
            if (currentTab == "home") showHome() else showLogs()
        }
    }

    override fun onDestroy() {
        pendingForegroundSetupApproval?.let { runtime.aiProposalApprovalRegistry.revoke(it.ticket) }
        pendingForegroundSetupApproval = null
        // A dialog belongs to this Activity window and must not outlive it
        // during configuration changes or Activity recreation.
        firstUseForegroundVerificationDialog?.dismiss()
        firstUseForegroundVerificationDialog = null
        postSettingsLaunchConfirmationDialog?.dismiss()
        postSettingsLaunchConfirmationDialog = null
        runtime.removeCompletionListener(this)
        runtime.removeAiPlanningListener(this)
        runtime.removeAndroidCapabilityCompletionListener(this)
        speechOutput?.stop()
        speechOutput?.shutdown()
        speechOutput = null
        super.onDestroy()
    }
}
