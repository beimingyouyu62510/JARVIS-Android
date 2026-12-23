package dev.jarvis.android

/**
 * Conservative, deterministic local intent router used before an AI provider is connected.
 * It only maps explicit phrases to a small set of typed actions; unknown input is never executed.
 */
enum class LocalTaskAction {
    OPEN_SETTINGS,
    OPEN_BATTERY_SETTINGS,
    OPEN_APP,
    DEVICE_REPORT,
    ROOT_CHECK,
    MODULE_CHECK,
    UNKNOWN
}

data class LocalTaskPlan(
    val action: LocalTaskAction,
    val displayName: String,
    val target: String? = null
)

object LocalTaskPlanner {
    fun plan(input: String): LocalTaskPlan {
        // Normalize spacing and punctuation without guessing unknown commands.
        val text = input.trim().lowercase()
            .replace(Regex("[\\t\\n\\r]+"), " ")
            .replace(Regex(" +"), " ")
            .replace(Regex("[，。！？、,.!?;；:：]+"), " ")
            .trim()
        if (text.isEmpty()) return LocalTaskPlan(LocalTaskAction.UNKNOWN, "empty")

        val action = when {
            containsAny(text, "打开电池设置", "进入电池设置", "打开电池", "进入电池", "battery settings", "open battery settings", "open battery") ->
                LocalTaskAction.OPEN_BATTERY_SETTINGS
            containsAny(text, "打开系统设置", "打开手机设置", "打开设置", "进入设置", "系统设置", "手机设置", "open settings", "go to settings", "android settings") ->
                LocalTaskAction.OPEN_SETTINGS
            containsAny(text, "检查root", "检查 root", "root状态", "root 状态", "root检测", "root 检测", "root status", "check root", "root权限", "root 权限") ->
                LocalTaskAction.ROOT_CHECK
            containsAny(text, "查看模块", "列出模块", "检查模块", "kernelsu模块", "kernelsu 模块", "kernel su 模块", "kernel su modules", "kernelsu modules", "list modules", "show modules") ->
                LocalTaskAction.MODULE_CHECK
            containsAny(text, "电池信息", "电池健康", "电池情况", "电池报告", "查看电池", "设备报告", "设备信息", "手机信息", "手机型号", "battery information", "battery health", "battery report", "device report", "device information") ->
                LocalTaskAction.DEVICE_REPORT
            else -> LocalTaskAction.UNKNOWN
        }
        if (action != LocalTaskAction.UNKNOWN) return LocalTaskPlan(action, action.name.lowercase())

        val prefixes = listOf("请帮我打开", "帮我打开", "请打开", "打开", "启动", "open ")
        val prefix = prefixes.firstOrNull { text.startsWith(it) }
        if (prefix != null) {
            val target = text.removePrefix(prefix).trim().removeSuffix("应用").removeSuffix("app").trim()
            if (target.length in 2..32 && !target.any { it.isWhitespace() } &&
                target !in setOf("设置", "电池", "系统设置", "手机设置")) {
                return LocalTaskPlan(LocalTaskAction.OPEN_APP, "open_app", target)
            }
        }
        return LocalTaskPlan(LocalTaskAction.UNKNOWN, "unknown")
    }

    private fun containsAny(text: String, vararg phrases: String): Boolean =
        phrases.any { text.contains(it) }
}
