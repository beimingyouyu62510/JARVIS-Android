package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticOutputFormatterTest {
    @Test fun formatsSuccessfulReportUsingActualLineBreaks() {
        val raw = "exit=0\n\n=== BATTERY ===\ncapacity=87"
        val result = DiagnosticOutputFormatter.formatDeviceReport(raw)
        assertTrue(result.startsWith("exit=0\n\n=== BATTERY ==="))
        assertTrue(result.contains("Battery level: 87%"))
        assertFalseLiteral(result.contains("\\n\\n"))
    }

    @Test fun preservesFailedCommandOutput() {
        val raw = "exit=1\n\npermission denied"
        assertEquals(raw, DiagnosticOutputFormatter.formatDeviceReport(raw))
    }

    private fun assertFalseLiteral(value: Boolean) {
        assertEquals(false, value)
    }
}
