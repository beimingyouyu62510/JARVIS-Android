package dev.jarvis.android

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Local-only, bounded JSONL event logger.
 * Logs never leave the device unless the user explicitly shares an export.
 */
object AppLogger {
    private const val DIRECTORY = "jarvis-logs"
    private const val ACTIVE_FILE = "current.jsonl"
    private const val MAX_FILE_BYTES = 512 * 1024L
    private const val MAX_ARCHIVES = 3
    private val lock = Any()
    @Volatile private var appContext: Context? = null

    fun initialize(context: Context) {
        appContext = context.applicationContext
        synchronized(lock) {
            log("INFO", "logger_initialized", "Local logging ready")
            prune()
        }
    }

    fun info(event: String, message: String, details: Map<String, String> = emptyMap()) =
        write("INFO", event, message, details)

    fun warn(event: String, message: String, details: Map<String, String> = emptyMap()) =
        write("WARN", event, message, details)

    fun error(event: String, message: String, details: Map<String, String> = emptyMap()) =
        write("ERROR", event, message, details)

    private fun write(level: String, event: String, message: String, details: Map<String, String>) {
        synchronized(lock) { log(level, event, message, details) }
    }

    private fun log(
        level: String,
        event: String,
        message: String,
        details: Map<String, String> = emptyMap()
    ) {
        val context = appContext ?: return
        try {
            val dir = File(context.filesDir, DIRECTORY)
            if (!dir.exists()) dir.mkdirs()
            val active = File(dir, ACTIVE_FILE)
            if (active.exists() && active.length() >= MAX_FILE_BYTES) rotate(dir, active)
            val json = JSONObject()
                .put("time", System.currentTimeMillis())
                .put("level", level)
                .put("event", safe(event, 80))
                .put("message", safe(message, 500))
            val safeDetails = JSONObject()
            details.entries.take(6).forEach { (key, value) ->
                safeDetails.put(safe(key, 40), safe(value, 200))
            }
            json.put("details", safeDetails)
            // Keep each JSONL record complete; truncating serialized JSON can corrupt the line.
            active.appendText(json.toString() + "\n", Charsets.UTF_8)
        } catch (_: Exception) {
            // Logging must never crash or block core app functionality.
        }
    }

    private fun safe(input: String, max: Int): String {
        var value = input
            .replace(Regex("(?i)(token|password|passwd|authorization|api[_-]?key)\\s*[:=]\\s*[^\\s,;]+"), "\\$1=[REDACTED]")
            .replace(Regex("(?i)bearer\\s+[a-z0-9._-]+"), "Bearer [REDACTED]")
            .replace(Regex("(?i)(serial|imei)\\s*[:=]\\s*[^\\s,;]+"), "\\$1=[REDACTED]")
        if (value.length > max) value = value.take(max) + "…"
        return value
    }

    private fun rotate(dir: File, active: File) {
        File(dir, "archive-$MAX_ARCHIVES.jsonl").delete()
        for (i in MAX_ARCHIVES - 1 downTo 1) {
            val from = File(dir, "archive-$i.jsonl")
            val to = File(dir, "archive-${i + 1}.jsonl")
            if (from.exists()) from.renameTo(to)
        }
        if (active.exists()) active.renameTo(File(dir, "archive-1.jsonl"))
    }

    private fun prune() {
        val dir = appContext?.let { File(it.filesDir, DIRECTORY) } ?: return
        dir.listFiles()?.filter { it.isFile }?.forEach { file ->
            if (System.currentTimeMillis() - file.lastModified() > 7L * 24 * 60 * 60 * 1000) file.delete()
        }
    }

    fun readRecent(limit: Int = 200, levelFilter: String? = null): String = synchronized(lock) {
        val dir = appContext?.let { File(it.filesDir, DIRECTORY) } ?: return@synchronized "Logger is not initialized."
        val files = (dir.listFiles()?.filter { it.isFile && it.extension == "jsonl" } ?: emptyList())
            .sortedBy { it.lastModified() }
        val lines = files.flatMap { file ->
            try { file.readLines(Charsets.UTF_8) } catch (_: Exception) { emptyList() }
        }.takeLast(limit)
        val filteredLines = if (levelFilter.isNullOrBlank() || levelFilter == "ALL") {
            lines
        } else {
            lines.filter { line ->
                try { JSONObject(line).optString("level") == levelFilter }
                catch (_: Exception) { false }
            }
        }
        if (filteredLines.isEmpty()) return@synchronized "No matching events."
        filteredLines.joinToString("\n") { line ->
            try {
                val obj = JSONObject(line)
                val time = SimpleDateFormat("MM-dd HH:mm:ss", Locale.US)
                    .format(Date(obj.optLong("time")))
                val details = obj.optJSONObject("details")?.let { d ->
                    d.keys().asSequence().map { key -> "$key=${d.optString(key)}" }.joinToString(" ")
                }.orEmpty()
                "[$time] [${obj.optString("level")}] ${obj.optString("event")}: ${obj.optString("message")}" +
                    if (details.isBlank()) "" else "\n  $details"
            } catch (_: Exception) { line.take(500) }
        }
    }

    fun saveSystemSnapshot(raw: String) = synchronized(lock) {
        val context = appContext ?: return@synchronized
        try {
            val dir = File(context.filesDir, DIRECTORY)
            if (!dir.exists()) dir.mkdirs()
            val sanitized = raw
                .replace(Regex("(?i)(token|password|passwd|authorization|api[_-]?key)\\s*[:=]\\s*[^\\s,;]+"), "\\$1=[REDACTED]")
                .replace(Regex("(?i)bearer\\s+[a-z0-9._-]+"), "Bearer [REDACTED]")
                .replace(Regex("(?i)(serial|imei)\\s*[:=]\\s*[^\\s,;]+"), "\$1=[REDACTED]")
                .take(256 * 1024)
            File(dir, "system-logcat-latest.txt").writeText(sanitized, Charsets.UTF_8)
        } catch (_: Exception) {
            // Snapshot collection is best-effort.
        }
    }

    fun hasSystemSnapshot(): Boolean {
        val dir = appContext?.let { File(it.filesDir, DIRECTORY) } ?: return false
        return File(dir, "system-logcat-latest.txt").isFile
    }

    fun exportText(): String {
        val dir = appContext?.let { File(it.filesDir, DIRECTORY) }
        val snapshot = dir?.let { File(it, "system-logcat-latest.txt") }
        val systemText = try {
            if (snapshot?.isFile == true) snapshot.readText(Charsets.UTF_8).takeLast(80_000)
            else "No system logcat snapshot collected."
        } catch (_: Exception) { "Unable to read system logcat snapshot." }
        return "=== JARVIS EVENTS ===\n" + readRecent(2000).takeLast(80_000) +
            "\n\n=== LATEST SYSTEM LOGCAT SNAPSHOT (up to 80 KB) ===\n" + systemText
    }

    fun clear() = synchronized(lock) {
        val dir = appContext?.let { File(it.filesDir, DIRECTORY) } ?: return@synchronized
        dir.listFiles()?.filter { it.isFile }?.forEach { it.delete() }
        log("WARN", "logs_cleared", "Local logs cleared by user")
    }
}
