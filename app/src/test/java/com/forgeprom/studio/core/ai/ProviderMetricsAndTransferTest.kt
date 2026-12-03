package com.forgeprom.studio.core.ai

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.forgeprom.studio.core.security.ApiKeyStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class ProviderMetricsAndTransferTest {

    @Test
    fun recordsSuccessFailureAndLatencyAccurately() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteSharedPreferences("forgeprom_provider_metrics")
        val store = ProviderMetricsStore(context)

        store.recordSuccess("c1", 200L)
        store.recordSuccess("c1", 400L)
        store.recordFailure("c1")

        val m = store.get("c1")
        assertEquals(2, m.successCount)
        assertEquals(1, m.failureCount)
        assertEquals(3, m.totalCalls)
        assertEquals(300L, m.avgLatencyMs)
        assertEquals(66, m.successRatePercent)
    }

    @Test
    fun exportWithoutKeysNeverIncludesApiKeysAndImportsCleanly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteSharedPreferences("forgeprom_secure_keys")
        context.deleteSharedPreferences("forgeprom_provider_hub")
        val apiKeys = ApiKeyStore(context)
        val store = ProviderConnectionStore(context, apiKeys)

        store.upsert(
            ProviderConnection(
                id = "exp-1",
                name = "Groq Free",
                presetId = "groq",
                protocol = ProviderProtocol.OPENAI_COMPAT,
                baseUrl = "https://api.groq.com/openai/v1",
                defaultModel = "llama-3.3-70b-versatile",
                costTier = CostTier.FREE,
                allowAutoFailover = true
            ),
            newApiKey = "gsk_super_secret_token_9999"
        )

        val exported = store.exportConnectionsJsonWithoutKeys()
        assertFalse(exported.contains("gsk_super_secret_token_9999"))
        assertFalse(exported.contains("9999"))
        assertTrue(exported.contains("Groq Free"))

        // Import into a fresh store
        context.deleteSharedPreferences("forgeprom_provider_hub")
        val freshStore = ProviderConnectionStore(context, apiKeys)
        val importedCount = freshStore.importConnectionsJson(exported).getOrThrow()
        assertEquals(1, importedCount)
        assertEquals("Groq Free", freshStore.getConnection("exp-1")?.name)
    }
}
