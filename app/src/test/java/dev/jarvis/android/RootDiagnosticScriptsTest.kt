package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RootDiagnosticScriptsTest {
    @Test fun onlyRegisteredDiagnosticIdsResolveToScripts() {
        val expected = setOf(
            "device.report",
            "root.status",
            "kernelsu.modules",
            "system.logcat.capture"
        )
        expected.forEach { id ->
            assertNotNull("Missing script for $id", RootDiagnosticScripts.forCapability(id))
        }
        assertNull(RootDiagnosticScripts.forCapability("shell.execute"))
        assertNull(RootDiagnosticScripts.forCapability("unknown"))
    }

    @Test fun scriptsRemainReadOnlyAndBoundedToKnownTargets() {
        val scripts = listOf(
            "device.report", "root.status", "kernelsu.modules", "system.logcat.capture"
        ).map { RootDiagnosticScripts.forCapability(it)!! }
        assertTrue(scripts.all { it.isNotBlank() })
        assertFalse(scripts.any { it.contains("rm -") || it.contains("reboot") || it.contains("setprop") })
        assertTrue(RootDiagnosticScripts.forCapability("system.logcat.capture")!!.contains("-t 500"))
    }
}
