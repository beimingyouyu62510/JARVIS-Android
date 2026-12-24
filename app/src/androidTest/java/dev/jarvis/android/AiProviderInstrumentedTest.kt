package dev.jarvis.android

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AiProviderInstrumentedTest {
    @Test fun parserAcceptsExactSingleActionSchema() {
        val proposal = AiProposalResponseParser.parse(
            """{"capability_id":"app.launch","arguments":{"label":"WeChat"}}"""
        )
        assertEquals("app.launch", proposal.capabilityId)
        assertEquals(mapOf("label" to "WeChat"), proposal.arguments)
    }

    @Test fun parserRejectsExtraFieldsWrongTypesAndOversizedContent() {
        val invalid = listOf(
            """{"capability_id":"app.launch","arguments":{},"risk":"READ_ONLY"}""",
            """{"capability_id":"app.launch","arguments":{"label":42}}""",
            """{"capability_id":"app.launch","arguments":[] }"""
        )
        invalid.forEach { raw ->
            try {
                AiProposalResponseParser.parse(raw)
                throw AssertionError("Expected malformed proposal rejection")
            } catch (_: IllegalArgumentException) {
                // Expected: model output is not repaired or permissively coerced.
            }
        }
        try {
            AiProposalResponseParser.parse(" ".repeat(AiProposalResponseParser.MAX_RESPONSE_CHARS + 1))
            throw AssertionError("Expected oversized proposal rejection")
        } catch (_: IllegalArgumentException) {
            // Expected.
        }
    }

    @Test fun credentialIsEncryptedAtRestAndCanBeRemoved() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("jarvis_ai_credentials", Context.MODE_PRIVATE)
            .edit().clear().commit()
        val store = AiCredentialStore(context)
        val key = "sk-test-credential-not-for-production-123456"
        store.saveApiKey(key)

        val stored = context.getSharedPreferences(
            "jarvis_ai_credentials", Context.MODE_PRIVATE
        ).getString("api_key_encrypted", null)
        assertTrue(store.hasApiKey())
        assertNotEquals(key, stored)
        assertFalse(stored.orEmpty().contains(key))
        assertEquals(key, store.readApiKey())

        store.removeApiKey()
        assertFalse(store.hasApiKey())
        assertEquals(null, store.readApiKey())
    }
}
