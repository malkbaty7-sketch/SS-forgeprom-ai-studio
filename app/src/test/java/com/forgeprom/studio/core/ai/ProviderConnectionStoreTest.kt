package com.forgeprom.studio.core.ai

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.forgeprom.studio.core.security.ApiKeyStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class ProviderConnectionStoreTest {

    private fun freshContext(): Context {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteSharedPreferences("forgeprom_secure_keys")
        context.deleteSharedPreferences("forgeprom_provider_hub")
        return context
    }

    @Test
    fun supportsMultipleConnectionsForSameProviderAndMasksKeys() {
        val context = freshContext()
        val apiKeys = ApiKeyStore(context)
        val store = ProviderConnectionStore(context, apiKeys)

        val c1 = store.upsert(
            ProviderConnection(
                id = "or-1",
                name = "OpenRouter Account 1",
                presetId = "openrouter",
                protocol = ProviderProtocol.OPENAI_COMPAT,
                baseUrl = "https://openrouter.ai/api/v1",
                defaultModel = "deepseek/deepseek-chat-v3-0324:free",
                costTier = CostTier.FREE
            ),
            newApiKey = "sk-or-v1-secret1234"
        )
        val c2 = store.upsert(
            ProviderConnection(
                id = "or-2",
                name = "OpenRouter Account 2",
                presetId = "openrouter",
                protocol = ProviderProtocol.OPENAI_COMPAT,
                baseUrl = "https://openrouter.ai/api/v1",
                defaultModel = "qwen/qwen-2.5-72b-instruct:free",
                costTier = CostTier.FREE
            ),
            newApiKey = "sk-or-v1-another9876"
        )

        assertEquals(2, store.listConnections().size)
        assertEquals("...1234", c1.maskedKeyHint)
        assertEquals("...9876", c2.maskedKeyHint)
        assertEquals("sk-or-v1-secret1234", apiKeys.connectionKey("or-1"))
        assertEquals("sk-or-v1-another9876", apiKeys.connectionKey("or-2"))
    }

    @Test
    fun migratesLegacyApiKeysWithoutLosingSettings() {
        val context = freshContext()
        val apiKeys = ApiKeyStore(context)
        apiKeys.setGeminiKey("gem-legacy-abcd")
        apiKeys.setOpenAiKey("oa-legacy-wxyz")
        apiKeys.setOpenAiBaseUrl("https://openrouter.ai/api/v1")
        apiKeys.setOpenAiModel("deepseek/deepseek-r1:free")

        val store = ProviderConnectionStore(context, apiKeys)
        val conns = store.listConnections()

        assertEquals(2, conns.size)
        val gemini = store.getConnection(ProviderConnectionStore.LEGACY_GEMINI_ID)
        val openAi = store.getConnection(ProviderConnectionStore.LEGACY_OPENAI_ID)
        assertNotNull(gemini)
        assertNotNull(openAi)
        assertEquals("gem-legacy-abcd", apiKeys.connectionKey(ProviderConnectionStore.LEGACY_GEMINI_ID))
        assertEquals("oa-legacy-wxyz", apiKeys.connectionKey(ProviderConnectionStore.LEGACY_OPENAI_ID))
        assertEquals("...abcd", gemini!!.maskedKeyHint)
        assertEquals(CostTier.FREE, openAi!!.costTier)
    }

    @Test
    fun deleteRemovesConnectionAndItsKey() {
        val context = freshContext()
        val apiKeys = ApiKeyStore(context)
        val store = ProviderConnectionStore(context, apiKeys)

        store.upsert(
            ProviderConnection(
                id = "conn-del",
                name = "Temp",
                baseUrl = "https://api.groq.com/openai/v1",
                defaultModel = "llama-3.3-70b-versatile"
            ),
            newApiKey = "gsk_secret_key"
        )
        assertTrue(apiKeys.hasConnectionKey("conn-del"))

        store.delete("conn-del")
        assertNull(store.getConnection("conn-del"))
        assertFalse(apiKeys.hasConnectionKey("conn-del"))
    }

    @Test
    fun movePriorityReordersConnectionsDeterministically() {
        val context = freshContext()
        val apiKeys = ApiKeyStore(context)
        val store = ProviderConnectionStore(context, apiKeys)

        store.upsert(ProviderConnection(id = "a", name = "A", baseUrl = "https://a.example/v1", defaultModel = "m1", priority = 10))
        store.upsert(ProviderConnection(id = "b", name = "B", baseUrl = "https://b.example/v1", defaultModel = "m2", priority = 20))
        store.upsert(ProviderConnection(id = "c", name = "C", baseUrl = "https://c.example/v1", defaultModel = "m3", priority = 30))

        store.movePriority("c", moveUp = true)
        assertEquals(listOf("a", "c", "b"), store.listConnections().map { it.id })
    }
}
