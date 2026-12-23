package dev.jarvis.android

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

class MainActivity : Activity() {
    private lateinit var root: LinearLayout
    private lateinit var content: LinearLayout
    private val busy = AtomicBoolean(false)
    private val worker = Executors.newSingleThreadExecutor()
    private val diagnosticButtons = mutableListOf<Button>()
    private var currentTab = "home"
    private var currentLogFilter = "ALL"
    private var latestDiagnostic = "No diagnostic has been run yet."
    private val chatMessages = mutableListOf<Pair<Boolean, String>>()
    private var chatDiagnosticPending = false

    private val bg: Int get() = if (SettingsStore.theme == "light") Color.rgb(242,247,250) else Color.rgb(7,15,29)
    private val panel: Int get() = if (SettingsStore.theme == "light") Color.WHITE else Color.rgb(15,29,49)
    private val panel2: Int get() = if (SettingsStore.theme == "light") Color.rgb(225,237,244) else Color.rgb(20,39,62)
    private val cyan: Int get() = when(SettingsStore.accent) { "blue" -> Color.rgb(75,145,255); "purple" -> Color.rgb(174,120,255); "green" -> Color.rgb(70,205,145); else -> Color.rgb(77,205,238) }
    private val white: Int get() = if (SettingsStore.theme == "light") Color.rgb(24,39,51) else Color.rgb(230,241,250)
    private val muted: Int get() = if (SettingsStore.theme == "light") Color.rgb(91,112,127) else Color.rgb(139,163,186)
    private val green = Color.rgb(40,190,130)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SettingsStore.initialize(applicationContext)
        currentLogFilter = SettingsStore.logLevel
        restoreConversation(savedInstanceState)
        AppLogger.initialize(applicationContext)
        AppLogger.info("app_started", "JARVIS Android opened", mapOf("version" to (packageManager.getPackageInfo(packageName, 0).versionName ?: "unknown")))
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

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
        }
        root.addView(buildHeader())
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
        }
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(16), dp(18), dp(24))
        }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        root.addView(buildNavigation())
        setContentView(root)
        applyTheme()
        showHome()
    }

    private fun buildHeader(): View {
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(18), dp(12), dp(18), dp(12))
            setBackgroundColor(bg)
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
        brand.addView(label("PERSONAL AI  •  V0.5.0", 9f, muted, true))
        header.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        val status = TextView(this).apply {
            text = SettingsStore.text("● 本地核心就绪", "● LOCAL CORE READY")
            textSize = 9f
            setTextColor(green)
            setPadding(dp(10), dp(7), dp(10), dp(7))
            background = roundedBackground(if (SettingsStore.theme == "light") Color.rgb(226, 246, 239) else Color.rgb(13, 48, 48), 24)
        }
        header.addView(status)
        return header
    }

    private fun buildNavigation(): View {
        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(8), dp(8), dp(8), dp(8))
            setBackgroundColor(panel)
        }
        nav.addView(navButton(SettingsStore.text("⌂  首页","⌂  HOME"), "home"), LinearLayout.LayoutParams(0, dp(48), 1f))
        nav.addView(navButton(SettingsStore.text("≋  日志","≋  LOGS"), "logs"), LinearLayout.LayoutParams(0, dp(48), 1f))
        nav.addView(navButton(SettingsStore.text("⚙  设置","⚙  SETTINGS"), "settings"), LinearLayout.LayoutParams(0, dp(48), 1f))
        return nav
    }

    private fun navButton(text: String, tab: String) = Button(this).apply {
        this.text = text
        textSize = 11f
        isAllCaps = false
        setTextColor(if (currentTab == tab) cyan else muted)
        setBackgroundColor(Color.TRANSPARENT)
        setOnClickListener {
            currentTab = tab
            when(tab) { "home" -> showHome(); "logs" -> showLogs(); else -> showSettings() }
            AppLogger.info("navigation", "Opened $tab screen")
        }
    }

    private fun showHome() {
        currentTab = "home"
        content.removeAllViews()
        diagnosticButtons.clear()

        content.addView(label(SettingsStore.text("个人智能助手  /  PERSONAL ASSISTANT", "PERSONAL ASSISTANT  /  LOCAL CORE"), 9f, cyan, true))
        content.addView(space(8))
        content.addView(label(SettingsStore.text("有什么我可以帮你？", "What can I do for you?"), 27f, white, true))
        content.addView(space(4))
        content.addView(label(SettingsStore.text("直接告诉 JARVIS 你的目的。", "Tell JARVIS what you want to get done."), 12f, muted))
        content.addView(space(16))

        val statusCard = card().apply {
            background = roundedBackground(panel, 18)
            setPadding(dp(15), dp(14), dp(15), dp(14))
        }
        statusCard.addView(label(SettingsStore.text("系统概况", "SYSTEM OVERVIEW"), 9f, muted, true))
        statusCard.addView(space(9))
        statusCard.addView(statusLine(SettingsStore.text("本地任务核心", "LOCAL TASK CORE"), SettingsStore.text("已就绪", "READY"), green))
        statusCard.addView(statusLine(SettingsStore.text("Root 能力", "ROOT ACCESS"), SettingsStore.text("按需授权", "ON DEMAND"), cyan))
        statusCard.addView(statusLine(SettingsStore.text("AI 服务", "AI PROVIDER"), SettingsStore.text("尚未连接 · 本地规划", "NOT CONNECTED · LOCAL PLANNER"), muted))
        content.addView(statusCard)
        content.addView(space(18))

        content.addView(label(SettingsStore.text("与 JARVIS 对话", "JARVIS CONVERSATION"), 10f, muted, true))
        content.addView(space(8))
        val conversation = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = roundedBackground(panel, 18)
        }
        if (chatMessages.isEmpty()) {
            addChatBubble(conversation, false, SettingsStore.text(
                "你好，我是 JARVIS。你可以直接告诉我想做什么。\n\n目前我可以打开系统设置和已安装应用、读取设备与电池信息、检查 Root 和 KernelSU 模块。更多能力正在构建中。",
                "Hello, I'm JARVIS. Tell me what you'd like to do.\n\nI can currently open Android Settings, read device and battery information, and inspect Root and KernelSU modules. More capabilities are being built."
            ))
        } else {
            chatMessages.takeLast(12).forEach { (fromUser, message) ->
                addChatBubble(conversation, fromUser, message)
            }
        }
        content.addView(conversation, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        content.addView(space(10))

        val quickTitle = label(SettingsStore.text("试试这些指令", "TRY A COMMAND"), 9f, muted, true)
        content.addView(quickTitle)
        content.addView(space(7))
        val quickRowOne = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        quickRowOne.addView(quickAction(SettingsStore.text("打开系统设置", "Open Settings")) { handleChatMessage(SettingsStore.text("打开系统设置", "Open Settings")) }, LinearLayout.LayoutParams(0, dp(42), 1f))
        quickRowOne.addView(View(this), LinearLayout.LayoutParams(dp(6), 1))
        quickRowOne.addView(quickAction(SettingsStore.text("查看电池信息", "Battery report")) { handleChatMessage(SettingsStore.text("查看电池信息", "Show battery information")) }, LinearLayout.LayoutParams(0, dp(42), 1f))
        content.addView(quickRowOne)
        content.addView(space(6))
        val quickRowTwo = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        quickRowTwo.addView(quickAction(SettingsStore.text("检查 Root", "Check Root")) { handleChatMessage(SettingsStore.text("检查 Root", "Check Root")) }, LinearLayout.LayoutParams(0, dp(42), 1f))
        quickRowTwo.addView(View(this), LinearLayout.LayoutParams(dp(6), 1))
        quickRowTwo.addView(quickAction(SettingsStore.text("查看模块", "List modules")) { handleChatMessage(SettingsStore.text("查看模块", "List KernelSU modules")) }, LinearLayout.LayoutParams(0, dp(42), 1f))
        content.addView(quickRowTwo)
        content.addView(space(10))

        val composer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(6), dp(7), dp(6))
            background = roundedBackground(panel2, 18, cyan)
        }
        val input = EditText(this).apply {
            hint = SettingsStore.text("输入任务，例如：打开设置", "Type a task, e.g. open settings")
            textSize = 13f * SettingsStore.fontScale / 100f
            setTextColor(white)
            setHintTextColor(muted)
            setPadding(dp(8), dp(8), dp(8), dp(8))
            maxLines = 3
            minLines = 1
            background = null
            setSingleLine(false)
            imeOptions = EditorInfo.IME_ACTION_SEND
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_SEND) {
                    val message = text?.toString().orEmpty()
                    if (message.isNotBlank()) handleChatMessage(message)
                    true
                } else false
            }
        }
        composer.addView(input, LinearLayout.LayoutParams(0, dp(48), 1f))
        val send = TextView(this).apply {
            text = SettingsStore.text("发送", "SEND")
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(5, 20, 34))
            setPadding(dp(15), 0, dp(15), 0)
            background = roundedBackground(cyan, 13)
            setOnClickListener {
                val message = input.text?.toString().orEmpty()
                if (message.isNotBlank()) handleChatMessage(message)
            }
        }
        composer.addView(send, LinearLayout.LayoutParams(-2, dp(40)))
        content.addView(composer)
        content.addView(space(18))

        val toolsCard = card().apply {
            background = roundedBackground(panel, 18)
            setPadding(dp(14), dp(13), dp(14), dp(13))
        }
        toolsCard.addView(label(SettingsStore.text("设备工具", "DEVICE TOOLS"), 9f, muted, true))
        toolsCard.addView(space(8))
        val toolRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        toolRow.addView(smallButton(SettingsStore.text("设备报告", "REPORT")) { requestCapability("device.report") }, LinearLayout.LayoutParams(0, dp(42), 1f))
        toolRow.addView(smallButton(SettingsStore.text("Root", "ROOT")) { requestCapability("root.status") }, LinearLayout.LayoutParams(0, dp(42), 1f))
        toolRow.addView(smallButton(SettingsStore.text("模块", "MODULES")) { requestCapability("kernelsu.modules") }, LinearLayout.LayoutParams(0, dp(42), 1f))
        toolsCard.addView(toolRow)
        content.addView(toolsCard)
        content.addView(space(12))

        val resultCard = card().apply {
            background = roundedBackground(panel2, 16)
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        resultCard.addView(label(SettingsStore.text("最近检测结果", "LATEST DIAGNOSTIC"), 9f, muted, true))
        resultCard.addView(space(6))
        resultCard.addView(TextView(this).apply {
            text = latestDiagnostic
            textSize = 10f * SettingsStore.fontScale / 100f
            setTextColor(white)
            typeface = Typeface.MONOSPACE
            setTextIsSelectable(true)
        })
        content.addView(resultCard)
    }

    private fun addChatBubble(parent: LinearLayout, fromUser: Boolean, message: String) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = if (fromUser) Gravity.END else Gravity.START
            setPadding(0, dp(3), 0, dp(3))
        }
        val bubble = TextView(this).apply {
            text = message
            textSize = 12f * SettingsStore.fontScale / 100f
            setTextColor(if (fromUser) Color.WHITE else white)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = roundedBackground(
                if (fromUser) Color.rgb(20, 91, 130) else panel2,
                15
            )
            maxWidth = dp(300)
            setTextIsSelectable(true)
        }
        row.addView(bubble, LinearLayout.LayoutParams(-2, -2))
        parent.addView(row)
    }

    private fun quickAction(text: String, action: () -> Unit): TextView =
        TextView(this).apply {
            this.text = text
            textSize = 10f * SettingsStore.fontScale / 100f
            gravity = Gravity.CENTER
            setTextColor(cyan)
            background = roundedBackground(panel2, 13)
            setPadding(dp(5), 0, dp(5), 0)
            setOnClickListener { action() }
        }

    private fun handleChatMessage(raw: String) {
        val message = raw.trim()
        if (message.isEmpty()) return
        addChatMessage(true, message)
        val plan = LocalTaskPlanner.plan(message)
        AppLogger.info("task_planned", "Local task planner classified request", mapOf(
            "action" to plan.action.name,
            "input_chars" to message.length.toString()
        ))
        when (val command = LocalTaskDispatcher.dispatch(plan)) {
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

    private fun requestCapability(capabilityId: String) {
        val request = CapabilityRequest(capabilityId)
        when (val validation = CapabilityRegistry.validate(request)) {
            is CapabilityValidation.Accepted -> executeCapability(
                LocalTaskCommand.InvokeCapability(validation.definition, validation.arguments)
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

    private fun executeCapability(command: LocalTaskCommand.InvokeCapability) {
        val definition = command.definition
        when (definition.route) {
            CapabilityRoute.ANDROID_SETTINGS_INTENT ->
                launchSystemIntent(Intent(Settings.ACTION_SETTINGS))
            CapabilityRoute.INSTALLED_APP_LAUNCHER ->
                launchInstalledApp(command.arguments.getValue("label"))
            CapabilityRoute.DEVICE_DIAGNOSTIC,
            CapabilityRoute.ROOT_READ_ONLY_DIAGNOSTIC -> runDiagnostic(definition.id)
        }
    }

    private fun launchInstalledApp(requestedName: String) {
        try {
            val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val matches = packageManager.queryIntentActivities(query, 0).mapNotNull { item ->
                val label = item.loadLabel(packageManager)?.toString()?.trim().orEmpty()
                if (label.equals(requestedName, ignoreCase = true)) label to item.activityInfo.packageName else null
            }.distinctBy { it.second }
            when (matches.size) {
                1 -> {
                    val (label, packageName) = matches.single()
                    val launch = packageManager.getLaunchIntentForPackage(packageName)
                    if (launch != null) {
                        startActivity(launch)
                        addChatMessage(false, SettingsStore.text("已请求打开：", "Launch requested: ") + label)
                        AppLogger.info("app_launch_dispatched", "Installed app launch requested", mapOf("package" to packageName))
                    } else addChatMessage(false, SettingsStore.text("找到应用，但没有可用启动入口。", "App found, but no launch intent is available."))
                }
                0 -> addChatMessage(false, SettingsStore.text("没有找到名称完全匹配的已安装应用：", "No installed app with an exact matching name: ") + requestedName)
                else -> addChatMessage(false, SettingsStore.text("存在多个同名应用，为避免误打开，请提供更完整名称。", "Multiple apps share that name. Please provide a more specific name."))
            }
        } catch (e: Exception) {
            addChatMessage(false, SettingsStore.text("打开应用失败：", "Unable to open app: ") + (e.message ?: e.javaClass.simpleName))
            AppLogger.error("app_launch_failed", "Installed app launch failed", mapOf("exception" to e.javaClass.simpleName))
        }
        showHome()
    }

    private fun launchSystemIntent(intent: Intent) {
        try {
            startActivity(intent)
            addChatMessage(false, SettingsStore.text(
                "已向 Android 系统发起打开请求。系统已接收启动请求；我目前还不能读取目标页面来做视觉验证。",
                "The launch request was accepted by Android. I can't yet inspect the destination screen to visually verify it."
            ))
            AppLogger.info("task_action_dispatched", "System settings intent dispatched", mapOf("action" to (intent.action ?: "unknown")))
        } catch (e: Exception) {
            addChatMessage(false, SettingsStore.text(
                "无法打开该系统页面：", "Unable to open that system page: "
            ) + (e.message ?: e.javaClass.simpleName))
            AppLogger.error("task_action_failed", "System settings intent failed", mapOf("exception" to e.javaClass.simpleName))
        }
        showHome()
    }

    private fun showLogs() {
        currentTab = "logs"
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
            textSize = 10f * SettingsStore.fontScale / 100f
            setTextColor(white)
            typeface = Typeface.MONOSPACE
            setPadding(dp(12), dp(14), dp(12), dp(14))
            setBackgroundColor(panel2)
            setTextIsSelectable(true)
        }
        content.addView(logText, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
    }

    private fun showSettings() {
        currentTab = "settings"; content.removeAllViews()
        content.addView(label(SettingsStore.text("个性化与控制","PERSONALIZATION & CONTROL"),10f,muted,true))
        content.addView(label(SettingsStore.text("设置中心","Settings"),27f,white,true))
        content.addView(label(SettingsStore.text("更改保存在本机，重启后仍然有效。","Changes are saved locally and persist after restart."),11f,muted))
        settingsSection(SettingsStore.text("外观","APPEARANCE"))
        settingsRow(SettingsStore.text("界面语言","Language"), if(SettingsStore.language=="zh") "简体中文" else if(SettingsStore.language=="en") "English" else SettingsStore.text("跟随系统","Follow system")) { chooseSetting("language",arrayOf("system","zh","en"),arrayOf(SettingsStore.text("跟随系统","Follow system"),SettingsStore.text("简体中文","Simplified Chinese"),"English")) }
        settingsRow(SettingsStore.text("主题","Theme"),if(SettingsStore.theme=="light") SettingsStore.text("浅色","Light") else SettingsStore.text("深色","Dark")) { chooseSetting("theme",arrayOf("dark","light"),arrayOf(SettingsStore.text("深色","Dark"),SettingsStore.text("浅色","Light"))) }
        settingsRow(SettingsStore.text("强调色","Accent color"),when(SettingsStore.accent) { "blue"->SettingsStore.text("科技蓝","Tech blue"); "purple"->SettingsStore.text("紫色","Purple"); "green"->SettingsStore.text("绿色","Green"); else->SettingsStore.text("科技青色","Tech cyan") }) { chooseSetting("accent",arrayOf("cyan","blue","purple","green"),arrayOf(SettingsStore.text("科技青色","Tech cyan"),SettingsStore.text("科技蓝","Tech blue"),SettingsStore.text("紫色","Purple"),SettingsStore.text("绿色","Green"))) }
        settingsRow(SettingsStore.text("字体大小","Font size"),SettingsStore.fontScale.toString()+"%") { chooseSetting("font_scale",arrayOf("85","90","95","100","110","120","125"),arrayOf("85%","90%","95%","100%","110%","120%","125%")) }
        settingsSection(SettingsStore.text("安全与权限","SECURITY & PERMISSIONS"))
        settingsRow(SettingsStore.text("Root 操作确认","Root action confirmation"),SettingsStore.text("强制开启","Always on")) { AlertDialog.Builder(this).setMessage(SettingsStore.text("安全确认目前固定开启。当前 Root 诊断为只读，未来任何写入或修改操作都必须单独确认。","Safety confirmation is enforced. Current Root diagnostics are read-only; all future write or modification actions must require explicit confirmation.")).setPositiveButton(SettingsStore.text("知道了","OK"),null).show() }
        content.addView(label(SettingsStore.text("当前 Root 诊断均为只读；此项为未来写入操作预留。","Root diagnostics are read-only; this preference is reserved for future write actions."),10f,muted))
        settingsSection(SettingsStore.text("长期记忆","LONG-TERM MEMORY"))
        settingsRow(SettingsStore.text("存储策略","Storage policy"),when(SettingsStore.memoryMode) { "local_only"->SettingsStore.text("仅本地","Local only"); "disabled"->SettingsStore.text("关闭","Off"); else->SettingsStore.text("本地优先","Local first") }) { chooseSetting("memory_mode",arrayOf("local_first","local_only","disabled"),arrayOf(SettingsStore.text("本地优先","Local first"),SettingsStore.text("仅本地","Local only"),SettingsStore.text("关闭","Off"))) }
        content.addView(label(SettingsStore.text("记忆引擎尚未接入；当前只保存策略，不创建或上传记忆。","Memory engine is not connected; this only stores the policy and does not create or upload memories."),10f,muted))
        settingsSection(SettingsStore.text("日志与诊断","LOGGING & DIAGNOSTICS"))
        settingsRow(SettingsStore.text("默认日志筛选","Default log filter"),SettingsStore.logLevel) { chooseSetting("log_level",arrayOf("ALL","INFO","WARN","ERROR"),arrayOf("ALL","INFO","WARN","ERROR")) }
        settingsRow(SettingsStore.text("清除本地日志","Clear local logs"),SettingsStore.text("需要确认","Confirmation required")) { confirmClearLogs() }
        settingsSection(SettingsStore.text("语音与 AI","VOICE & AI"))
        content.addView(label(SettingsStore.text("唤醒词、离线语音识别、AI 接口和模型管理将在后续版本接入。","Wake word, offline speech, AI providers and model management are planned."),10f,muted))
        content.addView(actionButton(SettingsStore.text("恢复默认设置","RESTORE DEFAULTS")) {
            SettingsStore.language="system"; SettingsStore.theme="dark"; SettingsStore.accent="cyan"; SettingsStore.fontScale=100
            SettingsStore.confirmRootActions=true; SettingsStore.memoryMode="local_first"; SettingsStore.logLevel="ALL"; currentLogFilter="ALL"
            applyTheme(); showSettings(); AppLogger.info("settings_reset","Settings restored to defaults")
        })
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
    private fun applyTheme() { window.statusBarColor=bg; window.navigationBarColor=bg; window.decorView.systemUiVisibility=if(SettingsStore.theme=="light") View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR else 0; root.setBackgroundColor(bg); content.setBackgroundColor(bg); root.getChildAt(0)?.setBackgroundColor(bg); root.getChildAt(2)?.setBackgroundColor(panel) }

    private fun addDiagnosticButton(title: String, capabilityId: String) {
        val button = actionButton(title) { requestCapability(capabilityId) }
        button.isEnabled = !busy.get()
        diagnosticButtons.add(button)
        content.addView(button)
        content.addView(space(6))
    }

    private fun runDiagnostic(capabilityId: String) {
        val capability = when (val validation = CapabilityRegistry.validate(
            CapabilityRequest(capabilityId)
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
            ) ||
            !capability.requiresRoot
        ) {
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
            if (chatDiagnosticPending) {
                chatDiagnosticPending = false
                addChatMessage(false, SettingsStore.text("另一个检测正在运行，请稍后重试。", "Another diagnostic is running. Please try again shortly."))
                showHome()
            }
            return
        }
        val replyToChat = chatDiagnosticPending
        chatDiagnosticPending = false
        diagnosticButtons.forEach { it.isEnabled = false }
        latestDiagnostic = "Running $kind diagnostic…"
        AppLogger.info("diagnostic_started", "Read-only diagnostic started", mapOf("type" to kind))
        if (currentTab == "home") showHome()
        worker.execute {
            val started = System.currentTimeMillis()
            val rawResult = try {
                executeRoot(scriptFor(kind), capability.timeoutMillis)
            } catch (e: Exception) {
                AppLogger.error("diagnostic_exception", "Diagnostic threw an exception", mapOf(
                    "type" to kind, "exception" to e.javaClass.simpleName
                ))
                "Diagnostic failed: ${e.javaClass.simpleName}: ${e.message ?: "no details"}"
            }
            val result = if (kind == "report") {
                DiagnosticOutputFormatter.formatDeviceReport(rawResult)
            } else rawResult
            if (kind == "logcat" && result.startsWith("exit=0")) {
                AppLogger.saveSystemSnapshot(result.substringAfter("\n\n", ""))
            }
            val elapsed = System.currentTimeMillis() - started
            AppLogger.info("diagnostic_finished", "Diagnostic finished", mapOf(
                "type" to kind, "elapsed_ms" to elapsed.toString(),
                "result_chars" to result.length.toString()
            ))
            runOnUiThread {
                busy.set(false)
                latestDiagnostic = result
                if (replyToChat) {
                    addChatMessage(false, SettingsStore.text("检测已结束。以下是实际命令输出：\n", "Diagnostic finished. Here is the command output:\n") + result)
                    AppLogger.info("task_result_returned", "Diagnostic result returned to conversation", mapOf("type" to kind))
                }
                if (!isFinishing && !isDestroyed) {
                    diagnosticButtons.forEach { it.isEnabled = true }
                    if (currentTab == "home") showHome() else showLogs()
                }
            }
        }
    }

    private fun scriptFor(kind: String): String = when (kind) {
        "root" -> "id; if command -v ksud >/dev/null 2>&1; then ksud -V 2>&1; else echo 'ksud not found in PATH'; fi"
        "logcat" -> "logcat -b all -d -t 500 -v threadtime"
        "module" -> """
            echo '=== KERNELSU MODULES ==='
            if [ -d /data/adb/modules ]; then
              for d in /data/adb/modules/*; do
                [ -d "${'$'}d" ] || continue
                name=$(basename "${'$'}d")
                state=enabled
                [ -e "${'$'}d/disable" ] && state=disabled
                [ -e "${'$'}d/remove" ] && state=pending-remove
                prop="${'$'}d/module.prop"
                title=$(sed -n 's/^name=//p' "${'$'}prop" 2>/dev/null | head -n 1)
                [ -n "${'$'}title" ] || title="${'$'}name"
                echo "${'$'}title [${'$'}name]: ${'$'}state"
              done
            else
              echo 'KernelSU module directory unavailable'
            fi
            echo '=== JARVIS MODULE STATUS ==='
            if [ -r /data/adb/jarvis/module-status.txt ]; then cat /data/adb/jarvis/module-status.txt; else echo 'No JARVIS module status marker'; fi
        """.trimIndent()
        else -> """
            echo '=== DEVICE ==='
            getprop ro.product.model
            getprop ro.build.version.release
            echo '=== KERNEL ==='
            uname -a
            echo '=== BATTERY SUPPLIES ==='
            found=0
            for d in /sys/class/power_supply/*; do
              [ -r "${'$'}d/type" ] || continue
              type=$(cat "${'$'}d/type" 2>/dev/null)
              [ "${'$'}type" = Battery ] || continue
              found=1
              echo "[$(basename "${'$'}d")]"
              for f in capacity voltage_now current_now temp charge_counter charge_full charge_full_design cycle_count status health; do
                p="${'$'}d/${'$'}f"
                if [ -r "${'$'}p" ]; then echo "${'$'}f=$(cat "${'$'}p" 2>/dev/null)"; fi
              done
            done
            [ "${'$'}found" = 1 ] || echo 'No readable battery supply node found'
            echo '=== MEMORY ==='
            head -n 8 /proc/meminfo
            echo '=== STORAGE ==='
            df -h /data
        """.trimIndent()
    }

    private fun executeRoot(
        script: String,
        timeoutMillis: Long = 20_000,
        maxOutputChars: Int = 14_000
    ): String {
        var process: Process? = null
        return try {
            val runningProcess = ProcessBuilder("su", "-c", script)
                .redirectErrorStream(true)
                .start()
            process = runningProcess
            val captured = StringBuilder()
            val truncated = java.util.concurrent.atomic.AtomicBoolean(false)
            val reader = Thread({
                BufferedReader(InputStreamReader(runningProcess.inputStream)).use { stream ->
                    while (true) {
                        val line = stream.readLine() ?: break
                        synchronized(captured) {
                            val remaining = maxOutputChars - captured.length
                            if (remaining > 0) {
                                val value = line + '\n'
                                captured.append(value.take(remaining))
                                if (value.length > remaining) truncated.set(true)
                            } else {
                                truncated.set(true)
                            }
                        }
                    }
                }
            }, "JARVIS-RootOutput").apply { isDaemon = true }
            reader.start()
            val completed = runningProcess.waitFor(timeoutMillis, TimeUnit.MILLISECONDS)
            if (!completed) {
                runningProcess.destroy()
                if (!runningProcess.waitFor(1, TimeUnit.SECONDS)) runningProcess.destroyForcibly()
                try { runningProcess.inputStream.close() } catch (_: Exception) { }
                reader.join(500)
                AppLogger.warn("root_command_timeout", "Root command exceeded time limit", mapOf(
                    "timeout_ms" to timeoutMillis.toString()
                ))
                "Root command timed out after ${timeoutMillis / 1000} seconds. Check KernelSU authorization or command availability."
            } else {
                reader.join(1500)
                if (reader.isAlive) {
                    try { runningProcess.inputStream.close() } catch (_: Exception) { }
                    reader.join(500)
                }
                val output = synchronized(captured) { captured.toString() }
                val wasTruncated = truncated.get() || reader.isAlive
                AppLogger.info("root_command_completed", "Root command completed", mapOf(
                    "exit_code" to runningProcess.exitValue().toString(),
                    "output_chars" to output.length.toString(),
                    "output_truncated" to wasTruncated.toString()
                ))
                "exit=${runningProcess.exitValue()}\n\n$output" +
                    if (wasTruncated) "\n[Output truncated]" else ""
            }
        } catch (e: InterruptedException) {
            process?.destroyForcibly()
            Thread.currentThread().interrupt()
            AppLogger.warn("root_command_interrupted", "Root command was interrupted")
            "Diagnostic cancelled."
        } catch (e: Exception) {
            process?.destroyForcibly()
            AppLogger.error("root_command_failed", "Root command failed", mapOf(
                "exception" to e.javaClass.simpleName, "message" to (e.message ?: "no details")
            ))
            "Root command failed: ${e.javaClass.simpleName}: ${e.message ?: "no details"}\n\nCheck KernelSU Next authorization."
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
                    is LocalTaskCommand.InvokeCapability -> executeCapability(command)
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
            putExtra(Intent.EXTRA_SUBJECT, "JARVIS Android diagnostic logs")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        AppLogger.info("logs_exported", "User initiated manual log export")
        startActivity(Intent.createChooser(intent, SettingsStore.text("分享 JARVIS 日志","Share JARVIS logs")))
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
        background = roundedBackground(panel, 16)
    }

    private fun statusLine(name: String, value: String, valueColor: Int): View {
        val row = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        row.addView(label(name, 10f, muted, true), LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(label(value, 10f, valueColor, true))
        return row
    }

    private fun actionButton(text: String, action: () -> Unit) = Button(this).apply {
        this.text = text
        textSize = 11f * SettingsStore.fontScale / 100f
        isAllCaps = false
        setTextColor(cyan)
        background = roundedBackground(panel2, 12)
        setPadding(dp(12), dp(8), dp(12), dp(8))
        setOnClickListener { action() }
    }

    private fun smallButton(text: String, action: () -> Unit) = Button(this).apply {
        this.text = text
        textSize = 10f * SettingsStore.fontScale / 100f
        isAllCaps = false
        setTextColor(cyan)
        background = roundedBackground(panel2, 11)
        setPadding(dp(8), dp(6), dp(8), dp(6))
        setOnClickListener { action() }
    }

    private fun label(text: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            this.text = text
            textSize = size * SettingsStore.fontScale / 100f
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
        latestDiagnostic = state.getString("jarvis_latest_diagnostic") ?: latestDiagnostic
        val texts = state.getStringArrayList("jarvis_chat_texts") ?: return
        val flags = state.getBooleanArray("jarvis_chat_senders") ?: return
        for (index in 0 until minOf(texts.size, flags.size, 40)) {
            addChatMessage(flags[index], texts[index] ?: continue)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        val recent = chatMessages.takeLast(40)
        outState.putStringArrayList("jarvis_chat_texts", ArrayList(recent.map { it.second }))
        outState.putBooleanArray("jarvis_chat_senders", recent.map { it.first }.toBooleanArray())
        outState.putString("jarvis_latest_diagnostic", latestDiagnostic.take(4_000))
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        worker.shutdownNow()
        super.onDestroy()
    }
}
