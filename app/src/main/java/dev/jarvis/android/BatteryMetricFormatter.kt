package dev.jarvis.android

/**
 * Converts common Android battery sysfs values into human-readable units.
 * Unknown or ambiguous values are preserved rather than guessed.
 */
object BatteryMetricFormatter {
    fun format(rawReport: String): String {
        val output = StringBuilder(rawReport.trimEnd())
        val normalized = mutableListOf<String>()
        rawReport.lineSequence().forEach { line ->
            val match = Regex("^\\s*(capacity|voltage_now|current_now|temp|charge_counter|charge_full|charge_full_design|cycle_count)=(-?\\d+)\\s*$").find(line)
                ?: return@forEach
            val key = match.groupValues[1]
            val value = match.groupValues[2].toLongOrNull() ?: return@forEach
            val display = when (key) {
                "capacity" -> "$value%"
                "voltage_now" -> if (kotlin.math.abs(value) >= 100_000L) "%.3f V".format(java.util.Locale.US, value / 1_000_000.0) else "$value (unit unknown)"
                "current_now" -> if (kotlin.math.abs(value) >= 10_000L) "%.0f mA".format(java.util.Locale.US, value / 1_000.0) else "$value (unit unknown)"
                "temp" -> when {
                    kotlin.math.abs(value) in 1000L..100_000L -> "%.1f °C".format(java.util.Locale.US, value / 1000.0)
                    kotlin.math.abs(value) in 100L..999L -> "%.1f °C".format(java.util.Locale.US, value / 10.0)
                    else -> "$value (unit unknown)"
                }
                "charge_counter", "charge_full", "charge_full_design" ->
                    if (kotlin.math.abs(value) >= 10_000L) "%.0f mAh".format(java.util.Locale.US, value / 1000.0) else "$value (unit unknown)"
                "cycle_count" -> "$value cycles"
                else -> return@forEach
            }
            val label = when (key) {
                "capacity" -> "Battery level"
                "voltage_now" -> "Voltage"
                "current_now" -> "Current"
                "temp" -> "Temperature"
                "charge_counter" -> "Charge counter"
                "charge_full" -> "Full charge capacity"
                "charge_full_design" -> "Design capacity"
                "cycle_count" -> "Cycle count"
                else -> key
            }
            normalized.add("$label: $display")
        }
        if (normalized.isNotEmpty()) {
            output.append("\\n\\n=== NORMALIZED BATTERY SUMMARY ===\\n")
            normalized.forEach { output.append(it).append('\\n') }
            output.append("Note: units are inferred from common Linux power-supply conventions; unknown values are left unconverted.\\n")
        }
        return output.toString()
    }
}
