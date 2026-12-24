package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CapabilityRegistryTest {
    @Test fun registryContainsOnlyExplicitTypedCapabilities() {
        val definitions = CapabilityRegistry.all()
        assertEquals(6, definitions.size)
        assertTrue(definitions.filterNot { it.id == "system.logcat.capture" }.all { it.risk == CapabilityRisk.READ_ONLY })
        assertFalse(definitions.any { it.id.contains("shell", ignoreCase = true) })
    }

    @Test fun validatesExactArgumentSchema() {
        assertTrue(
            CapabilityRegistry.validate(CapabilityRequest("app.launch", mapOf("label" to "微信")))
                is CapabilityValidation.Accepted
        )
        assertEquals(
            CapabilityValidation.Reason.ARGUMENT_MISMATCH,
            (CapabilityRegistry.validate(
                CapabilityRequest("app.launch", mapOf("label" to "微信", "package" to "com.example"))
            ) as CapabilityValidation.Rejected).reason
        )
        assertEquals(
            CapabilityValidation.Reason.ARGUMENT_MISMATCH,
            (CapabilityRegistry.validate(CapabilityRequest("device.report", mapOf("command" to "id")))
                as CapabilityValidation.Rejected).reason
        )
    }

    @Test fun rejectsUnknownAndMalformedRequests() {
        assertEquals(
            CapabilityValidation.Reason.UNKNOWN_CAPABILITY,
            (CapabilityRegistry.validate(CapabilityRequest("shell.execute"))
                as CapabilityValidation.Rejected).reason
        )
        assertEquals(
            CapabilityValidation.Reason.INVALID_ARGUMENT,
            (CapabilityRegistry.validate(CapabilityRequest("app.launch", mapOf("label" to " ")))
                as CapabilityValidation.Rejected).reason
        )
        assertNotNull(CapabilityRegistry.find("root.status"))
    }

    @Test fun rootCapabilitiesAreExplicitlyMarked() {
        assertTrue(CapabilityRegistry.find("root.status")!!.requiresRoot)
        assertTrue(CapabilityRegistry.find("kernelsu.modules")!!.requiresRoot)
        assertTrue(CapabilityRegistry.find("device.report")!!.requiresRoot)
        val logcat = CapabilityRegistry.find("system.logcat.capture")!!
        assertTrue(logcat.requiresRoot)
        assertEquals(CapabilityRisk.SENSITIVE_ACTION, logcat.risk)
        assertEquals(120_000L, logcat.timeoutMillis)
        assertEquals(192 * 1024, logcat.maxOutputChars)
        assertTrue(logcat.maxOutputChars > 14_000)
        assertTrue(logcat.maxOutputChars < 256 * 1024)
        assertEquals(14_000, CapabilityRegistry.find("root.status")!!.maxOutputChars)
    }
}
