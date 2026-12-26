package dev.jarvis.android

/**
 * Conservative, deterministic local intent router used before an AI provider is connected.
 * Only exact, explicit affirmative command forms map to typed actions. Unknown or unsafe-to-interpret
 * language is never executed.
 */
enum class LocalTaskAction {
    OPEN_SETTINGS,
    OPEN_APP,
    DEVICE_REPORT,
    ROOT_CHECK,
    MODULE_CHECK,
    CAPTURE_SYSTEM_LOG,
    UNKNOWN
}

data class LocalTaskPlan internal constructor(
    val action: LocalTaskAction,
    val displayName: String,
    val target: String? = null,
    /** Code-owned confidence from an exact local grammar match; never supplied by a model. */
    internal val routeConfidence: Int = 0
) {
    init { require(routeConfidence in 0..100) }
}

object LocalTaskPlanner {
    private val politePrefixes = listOf(
        "请帮我", "帮我", "请你", "请", "能否帮我", "可以帮我", "我想", "我需要",
        "please ", "could you please ", "would you please ", "can you please ",
        "could you ", "would you ", "can you "
    )

    private val negationMarkers = listOf(
        "不要", "别", "无需", "不用", "不需要", "不想", "不能", "不可以", "禁止",
        "don't", "do not", "never", "shouldn't", "should not", "can't", "cannot", "must not"
    )
    private val hypotheticalMarkers = listOf(
        "如果", "假如", "假设", "要是", "万一", "如何", "怎么", "怎样", "教我",
        "what if", "suppose", "imagine", "how do i", "how to", "whether"
    )
    private val quoteMarkers = listOf('"', '\'', '“', '”', '‘', '’', '「', '」', '『', '』', '`')

    // Detect compound actions as phrases, not arbitrary substrings in an app's display name.
    // This permits legitimate names such as "Candy Crush" while rejecting "open WeChat and send a message".
    private val unsafeCompoundAction = Regex(
        "(?:并(?:且)?|然后|同时).*(?:删除|清除|卸载|安装|修改|发送|发消息)" +
            "|\\b(?:and|then)\\b.*\\b(?:delete|remove|uninstall|install|change|send|message)\\b"
    )

    fun plan(input: String): LocalTaskPlan {
        val text = normalize(input)
        if (text.isEmpty()) return unknown("empty")
        if (containsUnsafeContext(text)) return unknown()

        val command = stripPolitePrefix(text)
        val action = when {
            matchesAny(command, "打开系统设置", "打开手机设置", "打开设置", "进入设置",
                "系统设置", "手机设置", "open settings", "go to settings", "android settings") ->
                LocalTaskAction.OPEN_SETTINGS
            matchesAny(command, "检查root", "检查 root", "查看root", "查看 root",
                "root状态", "root 状态", "root检测", "root 检测", "root权限", "root 权限",
                "root status", "check root") -> LocalTaskAction.ROOT_CHECK
            matchesAny(command, "查看模块", "列出模块", "检查模块", "查看kernelsu", "查看 kernelsu", "查看 kernelsu 模块", "查看 kernel su", "查看 kernel su 模块", "kernelsu模块",
                "kernelsu 模块", "kernel su 模块", "kernel su modules", "kernelsu modules",
                "list modules", "show modules") -> LocalTaskAction.MODULE_CHECK
            matchesAny(command, "电池信息", "电池健康", "电池情况", "电池报告", "查看电池", "查看电池信息",
                "设备报告", "设备信息", "手机信息", "手机型号", "查看设备", "查看设备报告", "查看设备信息", "查看手机", "查看手机信息", "查看手机型号", "battery information",
                "battery health", "battery report", "device report", "device information") ->
                LocalTaskAction.DEVICE_REPORT
            else -> LocalTaskAction.UNKNOWN
        }
        if (action != LocalTaskAction.UNKNOWN) return LocalTaskPlan(action, action.name.lowercase(), routeConfidence = 95)

        // Extract the app label from the original input, not the globally normalized command.
        // Command punctuation may be discarded at the edges, but punctuation inside a display
        // name (for example "Foo.Bar" or "Foo, Bar") must survive exact PackageManager matching.
        val target = extractAppTarget(input)
        if (target != null && target.length in 2..48 &&
            target !in setOf("设置", "电池", "电池设置", "系统设置", "手机设置") &&
            !unsafeCompoundAction.containsMatchIn(target)) {
            return LocalTaskPlan(LocalTaskAction.OPEN_APP, "open_app", target, routeConfidence = 95)
        }
        return unknown()
    }

    private val trailingCommandPunctuation = setOf('，', '。', '！', '？', '、', ',', '.', '!', '?', ';', '；', ':', '：')

    private fun extractAppTarget(input: String): String? {
        var command = input.trim()
        politePrefixes.firstOrNull { command.startsWith(it, ignoreCase = true) }
            ?.let { command = command.substring(it.length).trim() }

        val prefix = listOf("打开", "启动", "open ")
            .firstOrNull { command.startsWith(it, ignoreCase = true) } ?: return null
        var target = command.substring(prefix.length).trim()
        target = target.trimEnd { it in trailingCommandPunctuation }.trim()
        target = target.removeSuffixIgnoreCase(" 应用")
            .removeSuffixIgnoreCase(" app")
            .removeSuffixIgnoreCase("应用")
            .trim()
            .lowercase()
        return target
    }

    private fun String.removeSuffixIgnoreCase(suffix: String): String =
        if (endsWith(suffix, ignoreCase = true)) dropLast(suffix.length) else this

    private fun normalize(input: String): String = input.trim().lowercase()
        .replace(Regex("[\\t\\n\\r]+"), " ")
        .replace(Regex(" +"), " ")
        .replace(Regex("[，。！？、,.!?;；:：]+"), " ")
        .trim()

    private fun stripPolitePrefix(text: String): String =
        politePrefixes.firstOrNull { text.startsWith(it) }
            ?.let { text.removePrefix(it).trim() } ?: text

    private fun containsQuoteDelimiter(text: String): Boolean =
        quoteMarkers.filter { it.code != 39 }.any(text::contains) ||
            text.indices.any { index ->
                text[index].code == 39 && !(index > 0 && index < text.lastIndex &&
                    text[index - 1].isLetterOrDigit() && text[index + 1].isLetterOrDigit())
            }

    private fun containsUnsafeContext(text: String): Boolean =
        containsQuoteDelimiter(text) ||
            negationMarkers.any { marker ->
                if (marker.all { it.isAscii() }) Regex("(?<![a-z])" + Regex.escape(marker) + "(?![a-z])").containsMatchIn(text)
                else text.contains(marker)
            } ||
            hypotheticalMarkers.any { marker ->
                if (marker.all { it.isAscii() }) Regex("(?<![a-z])" + Regex.escape(marker) + "(?![a-z])").containsMatchIn(text)
                else text.contains(marker)
            }

    private fun Char.isAscii(): Boolean = code < 128

    private fun matchesAny(text: String, vararg phrases: String): Boolean =
        phrases.any { text == it }

    private fun unknown(name: String = "unknown") =
        LocalTaskPlan(LocalTaskAction.UNKNOWN, name)
}
