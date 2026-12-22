package dev.jarvis.android

/**
 * Conservative, deterministic local intent router used before an AI provider is connected.
 * It only maps explicit phrases to a small set of typed actions; unknown input is never executed.
 */
enum class LocalTaskAction {
    OPEN_SETTINGS,
    OPEN_BATTERY_SETTINGS,
    DEVICE_REPORT,
    ROOT_CHECK,
    MODULE_CHECK,
    UNKNOWN
}

data class LocalTaskPlan(
    val action: LocalTaskAction,
    val displayName: String
)

object LocalTaskPlanner {
    fun plan(input: String): LocalTaskPlan {
        val text = input.trim().lowercase()
        if (text.isEmpty()) return LocalTaskPlan(LocalTaskAction.UNKNOWN, "empty")

        val action = when {
            containsAny(text, "打开电池设置", "进入电池设置", "battery settings", "open battery settings") ->
                LocalTaskAction.OPEN_BATTERY_SETTINGS
            containsAny(text, "打开系统设置", "打开设置", "进入设置", "系统设置", "open settings", "android settings") ->
                LocalTaskAction.OPEN_SETTINGS
            containsAny(text, "检查root", "检查 root", "root状态", "root status", "check root", "root权限") ->
                LocalTaskAction.ROOT_CHECK
            containsAny(text, "查看模块", "检查模块", "kernelsu模块", "kernelsu 模块", "kernel su modules", "kernelsu modules", "list modules") ->
                LocalTaskAction.MODULE_CHECK
            containsAny(text, "电池信息", "电池健康", "电池情况", "设备报告", "设备信息", "battery information", "battery health", "device report") ->
                LocalTaskAction.DEVICE_REPORT
            else -> LocalTaskAction.UNKNOWN
        }
        return LocalTaskPlan(action, action.name.lowercase())
    }

    private fun containsAny(text: String, vararg phrases: String): Boolean =
        phrases.any { text.contains(it) }
}
