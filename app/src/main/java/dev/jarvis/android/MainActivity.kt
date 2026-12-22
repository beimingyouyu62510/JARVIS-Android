package dev.jarvis.android

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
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
        AppLogger.initialize(applicationContext)
        AppLogger.info("app_started", "JARVIS Android opened", mapOf("version" to "0.2.0"))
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
            setPadding(dp(20), dp(16), dp(20), dp(14))
            setBackgroundColor(bg)
        }
        val brand = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        brand.addView(label("J A R V I S", 20f, cyan, true))
        brand.addView(label(SettingsStore.text("个人系统助手  •  V0.2.0","PERSONAL SYSTEM ASSISTANT  •  V0.2.0"), 9f, muted))
        header.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        val status = TextView(this).apply {
            text = SettingsStore.text("●  系统就绪","●  SYSTEM READY")
            textSize = 10f
            setTextColor(green)
            typeface = Typeface.MONOSPACE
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
        content.addView(label(SettingsStore.text("状态良好。","GOOD DAY."), 11f, muted, true))
        content.addView(label(SettingsStore.text("需要我做什么？","How can I help?"), 27f, white, true))
        content.addView(label(SettingsStore.text("你的设备，你的助手，由你掌控。","Your device. Your assistant. Your control."), 12f, muted))
        content.addView(space(18))

        val core = card()
        core.addView(label(SettingsStore.text("核心状态","CORE STATUS"), 10f, muted, true))
        core.addView(space(8))
        core.addView(statusLine(SettingsStore.text("ROOT 权限","ROOT ACCESS"), SettingsStore.text("按需检查","CHECKED WHEN REQUESTED"), cyan))
        core.addView(statusLine("KERNELSU NEXT", SettingsStore.text("设备配置记录","PROFILE RECORDED"), cyan))
        core.addView(statusLine(SettingsStore.text("本地日志","LOCAL LOGGING"), SettingsStore.text("运行中 • 仅设备本地","ACTIVE • DEVICE ONLY"), green))
        core.addView(statusLine(SettingsStore.text("AI 连接","AI CONNECTION"), SettingsStore.text("尚未配置","NOT CONFIGURED"), muted))
        content.addView(core)
        content.addView(space(16))

        val voice = card().apply {
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(22), dp(18), dp(22))
        }
        voice.addView(label(SettingsStore.text("语音交互","VOICE INTERFACE"), 10f, muted, true))
        voice.addView(space(10))
        val orb = TextView(this).apply {
            text = "◉"
            textSize = 54f
            gravity = Gravity.CENTER
            setTextColor(cyan)
        }
        voice.addView(orb)
        voice.addView(label(SettingsStore.text("语音核心尚未安装","VOICE CORE NOT INSTALLED"), 12f, white, true))
        voice.addView(label(SettingsStore.text("唤醒词和语音引擎将在后续版本实现。","Wake word and speech engine are planned for a later release."), 10f, muted))
        content.addView(voice)
        content.addView(space(16))

        content.addView(label(SettingsStore.text("快速诊断","QUICK DIAGNOSTICS"), 11f, muted, true))
        content.addView(space(8))
        addDiagnosticButton(SettingsStore.text("检查 Root 授权","CHECK ROOT AUTHORIZATION"), "root")
        addDiagnosticButton(SettingsStore.text("设备与电池报告","DEVICE + BATTERY REPORT"), "report")
        addDiagnosticButton(SettingsStore.text("KernelSU 模块状态","KERNELSU MODULE STATUS"), "module")
        content.addView(space(12))
        content.addView(label(SettingsStore.text("最近一次结果","LATEST RESULT"), 10f, muted, true))
        val result = TextView(this).apply {
            text = latestDiagnostic
            textSize = 11f
            setTextColor(white)
            typeface = Typeface.MONOSPACE
            setPadding(dp(12), dp(12), dp(12), dp(12))
            setBackgroundColor(panel)
            setTextIsSelectable(true)
        }
        content.addView(result)
        content.addView(space(10))
        val openLogs = actionButton(SettingsStore.text("打开系统日志","OPEN SYSTEM LOGS")) { showLogs() }
        content.addView(openLogs)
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

    private fun addDiagnosticButton(title: String, kind: String) {
        val button = actionButton(title) { runDiagnostic(kind) }
        button.isEnabled = !busy.get()
        diagnosticButtons.add(button)
        content.addView(button)
        content.addView(space(6))
    }

    private fun runDiagnostic(kind: String) {
        if (!busy.compareAndSet(false, true)) return
        diagnosticButtons.forEach { it.isEnabled = false }
        latestDiagnostic = "Running $kind diagnostic…"
        AppLogger.info("diagnostic_started", "Read-only diagnostic started", mapOf("type" to kind))
        if (currentTab == "home") showHome()
        worker.execute {
            val started = System.currentTimeMillis()
            val rawResult = try {
                executeRoot(scriptFor(kind), if (kind == "logcat") 120_000 else 14_000)
            } catch (e: Exception) {
                AppLogger.error("diagnostic_exception", "Diagnostic threw an exception", mapOf(
                    "type" to kind, "exception" to e.javaClass.simpleName
                ))
                "Diagnostic failed: ${e.javaClass.simpleName}: ${e.message ?: "no details"}"
            }
            val result = if (kind == "report" && rawResult.startsWith("exit=0")) {
                "exit=0\\n\\n" + BatteryMetricFormatter.format(rawResult.substringAfter("\\n\\n", ""))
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

    private fun executeRoot(script: String, maxOutputChars: Int = 14_000): String {
        var process: Process? = null
        return try {
            val runningProcess = ProcessBuilder("su", "-c", script)
                .redirectErrorStream(true)
                .start()
            process = runningProcess
            val captured = StringBuilder()
            val reader = Thread {
                BufferedReader(InputStreamReader(runningProcess.inputStream)).use { stream ->
                    while (true) {
                        val line = stream.readLine() ?: break
                        if (captured.length < maxOutputChars) captured.append(line).append('\n')
                    }
                }
            }
            reader.start()
            val completed = runningProcess.waitFor(20, TimeUnit.SECONDS)
            if (!completed) {
                runningProcess.destroy()
                if (!runningProcess.waitFor(1, TimeUnit.SECONDS)) runningProcess.destroyForcibly()
                reader.join(1000)
                AppLogger.warn("root_command_timeout", "Root command exceeded time limit")
                "Root command timed out after 20 seconds. Check KernelSU authorization or command availability."
            } else {
                reader.join(1000)
                val output = captured.toString().take(maxOutputChars)
                AppLogger.info("root_command_completed", "Root command completed", mapOf(
                    "exit_code" to runningProcess.exitValue().toString(),
                    "output_chars" to output.length.toString()
                ))
                "exit=${runningProcess.exitValue()}\n\n$output"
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
            .setPositiveButton(SettingsStore.text("采集","CAPTURE")) { _, _ -> runDiagnostic("logcat") }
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

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), dp(14), dp(14), dp(14))
        setBackgroundColor(panel)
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
        setBackgroundColor(panel2)
        setOnClickListener { action() }
    }

    private fun smallButton(text: String, action: () -> Unit) = Button(this).apply {
        this.text = text
        textSize = 10f * SettingsStore.fontScale / 100f
        isAllCaps = false
        setTextColor(cyan)
        setBackgroundColor(panel2)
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

    override fun onDestroy() {
        worker.shutdownNow()
        super.onDestroy()
    }
}
