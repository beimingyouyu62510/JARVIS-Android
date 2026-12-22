package dev.jarvis.android

/**
 * Converts a successful Root command envelope into a readable device report.
 * Failed commands are preserved verbatim for diagnosis.
 */
object DiagnosticOutputFormatter {
    private const val SUCCESS_PREFIX = "exit=0\n\n"

    fun formatDeviceReport(rawResult: String): String {
        if (!rawResult.startsWith(SUCCESS_PREFIX)) return rawResult
        val report = rawResult.removePrefix(SUCCESS_PREFIX)
        return SUCCESS_PREFIX + BatteryMetricFormatter.format(report)
    }
}
