package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BatteryMetricFormatterTest {
    @Test fun convertsCommonBatteryUnits() {
        val result = BatteryMetricFormatter.format("capacity=87\\nvoltage_now=4200000\\ncurrent_now=-350000\\ntemp=315\\ncycle_count=120")
        assertTrue(result.contains("Battery level: 87%"))
        assertTrue(result.contains("Voltage: 4.200 V"))
        assertTrue(result.contains("Current: -350 mA"))
        assertTrue(result.contains("Temperature: 31.5 °C"))
        assertTrue(result.contains("Cycle count: 120 cycles"))
    }

    @Test fun leavesAmbiguousValuesUnconverted() {
        val result = BatteryMetricFormatter.format("voltage_now=4200\\ncurrent_now=350\\ntemp=42")
        assertTrue(result.contains("4200 (unit unknown)"))
        assertTrue(result.contains("350 (unit unknown)"))
        assertTrue(result.contains("42 (unit unknown)"))
    }

    @Test fun preservesOriginalDiagnosticOutput() {
        val raw = "=== BATTERY ===\\ncapacity=75"
        val result = BatteryMetricFormatter.format(raw)
        assertTrue(result.startsWith(raw))
        assertTrue(result.contains("Battery level: 75%"))
    }

    @Test fun skipsSummaryWithoutBatteryMetrics() {
        val raw = "No readable battery supply node found"
        assertEquals(raw, BatteryMetricFormatter.format(raw))
    }
}
