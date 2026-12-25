package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InstalledAppTargetResolverTest {
    @Test
    fun noExactLabelMatchReturnsNotFound() {
        val result = InstalledAppTargetResolver.resolve(
            "WeChat",
            listOf(InstalledAppTarget("WhatsApp", "com.whatsapp"))
        ) { true }

        assertTrue(result === InstalledAppResolution.NotFound)
    }

    @Test
    fun oneCaseInsensitiveExactLabelMatchResolves() {
        val result = InstalledAppTargetResolver.resolve(
            "wechat",
            listOf(InstalledAppTarget("WeChat", "com.tencent.mm"))
        ) { it == "com.tencent.mm" }

        assertEquals(
            InstalledAppResolution.Resolved(InstalledAppTarget("WeChat", "com.tencent.mm")),
            result
        )
    }

    @Test
    fun duplicateLauncherActivitiesForSamePackageAreOneCandidate() {
        val result = InstalledAppTargetResolver.resolve(
            "Example",
            listOf(
                InstalledAppTarget("Example", "com.example"),
                InstalledAppTarget("Example", "com.example")
            )
        ) { true }

        assertEquals(
            InstalledAppResolution.Resolved(InstalledAppTarget("Example", "com.example")),
            result
        )
    }

    @Test
    fun sameLabelAcrossDifferentPackagesIsAmbiguousAndDoesNotCheckLaunchIntent() {
        var launchIntentChecks = 0
        val result = InstalledAppTargetResolver.resolve(
            "Maps",
            listOf(
                InstalledAppTarget("Maps", "com.vendor.maps"),
                InstalledAppTarget("Maps", "com.other.maps")
            )
        ) {
            launchIntentChecks += 1
            true
        }

        assertTrue(result === InstalledAppResolution.Ambiguous)
        assertEquals(0, launchIntentChecks)
    }

    @Test
    fun uniqueCandidateWithoutLaunchIntentIsRejected() {
        val result = InstalledAppTargetResolver.resolve(
            "Hidden App",
            listOf(InstalledAppTarget("Hidden App", "com.example.hidden"))
        ) { false }

        assertTrue(result === InstalledAppResolution.MissingLaunchIntent)
    }

    @Test
    fun unrelatedCandidatesDoNotCreateFalseAmbiguity() {
        val result = InstalledAppTargetResolver.resolve(
            "Maps",
            listOf(
                InstalledAppTarget("Maps", "com.vendor.maps"),
                InstalledAppTarget("Maps Beta", "com.vendor.maps.beta")
            )
        ) { true }

        assertEquals(
            InstalledAppResolution.Resolved(InstalledAppTarget("Maps", "com.vendor.maps")),
            result
        )
        assertFalse(result === InstalledAppResolution.Ambiguous)
    }
}
