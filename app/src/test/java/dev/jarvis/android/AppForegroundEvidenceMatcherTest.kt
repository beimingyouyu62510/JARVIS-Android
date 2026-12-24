package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppForegroundEvidenceMatcherTest {
    @Test fun matchesOnlyExactTargetPackageAndForegroundEvent() {
        val match = AppForegroundEvidenceMatcher.matchingTimestamp(
            listOf(
                AppForegroundEvent("com.other.app", 1_010L, true),
                AppForegroundEvent("com.target.app", 1_020L, false),
                AppForegroundEvent("com.target.app", 1_030L, true)
            ),
            "com.target.app",
            1_000L
        )
        assertEquals(1_030L, match)
    }

    @Test fun rejectsStaleEventsAndWrongTargets() {
        assertNull(AppForegroundEvidenceMatcher.matchingTimestamp(
            listOf(
                AppForegroundEvent("com.target.app", 999L, true),
                AppForegroundEvent("com.other.app", 1_100L, true)
            ),
            "com.target.app",
            1_000L
        ))
    }

    @Test fun acceptsEventAtInclusiveDispatchBoundary() {
        assertEquals(1_000L, AppForegroundEvidenceMatcher.matchingTimestamp(
            listOf(AppForegroundEvent("com.target.app", 1_000L, true)),
            "com.target.app",
            1_000L
        ))
    }

    @Test fun rejectsBlankPackageAndNegativeDispatchTime() {
        assertNull(AppForegroundEvidenceMatcher.matchingTimestamp(
            listOf(AppForegroundEvent("com.target.app", 1_000L, true)),
            "",
            1_000L
        ))
        assertNull(AppForegroundEvidenceMatcher.matchingTimestamp(
            listOf(AppForegroundEvent("com.target.app", 1_000L, true)),
            "com.target.app",
            -1L
        ))
    }
}
