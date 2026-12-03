package com.forgeprom.studio.core.ai

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.forgeprom.studio.core.security.ApiKeyStore
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class DailyUsageTrackerTest {

    @Test
    fun tracksDailyTokensAndResetsOnNewDayWhilePreservingLimit() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("test_daily_usage_1", Context.MODE_PRIVATE)
        prefs.edit().clear().apply()

        var currentDate = "2026-12-03"
        val tracker = DailyUsageTracker(prefs) { currentDate }

        tracker.setDailyTokenLimit("c1", 1000L)
        tracker.recordUsage("c1", 600L)
        assertFalse(tracker.isOverBudget("c1"))

        tracker.recordUsage("c1", 500L)
        assertTrue(tracker.isOverBudget("c1"))
        assertEquals(2, tracker.get("c1").requestsToday)
        assertEquals(1100L, tracker.get("c1").estimatedTokensToday)

        // Next day: counters reset, daily limit preserved
        currentDate = "2026-12-04"
        assertFalse(tracker.isOverBudget("c1"))
        assertEquals(0, tracker.get("c1").requestsToday)
        assertEquals(1000L, tracker.get("c1").dailyTokenLimit)
    }

    @Test
    fun autoAssistantSkipsOverBudgetConnectionInAutoMode() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteSharedPreferences("forgeprom_secure_keys")
        context.deleteSharedPreferences("forgeprom_provider_hub")
        val usagePrefs = context.getSharedPreferences("test_daily_usage_2", Context.MODE_PRIVATE)
        usagePrefs.edit().clear().apply()

        val apiKeys = ApiKeyStore(context)
        val store = ProviderConnectionStore(context, apiKeys)
        val tracker = DailyUsageTracker(usagePrefs) { "2026-12-03" }

        store.setChatSelectionMode(ChatSelectionMode.AUTO)
        store.setRoutingPolicy(ProviderRoutingPolicy.FREE_ONLY)
        store.upsert(
            ProviderConnection(
                id = "c1", name = "C1", baseUrl = "https://a.example/v1", defaultModel = "m1",
                enabled = true, allowAutoFailover = true, priority = 10, costTier = CostTier.FREE
            ),
            newApiKey = "k1"
        )
        store.upsert(
            ProviderConnection(
                id = "c2", name = "C2", baseUrl = "https://b.example/v1", defaultModel = "m2",
                enabled = true, allowAutoFailover = true, priority = 20, costTier = CostTier.FREE
            ),
            newApiKey = "k2"
        )

        tracker.setDailyTokenLimit("c1", 100L)
        tracker.recordUsage("c1", 120L)

        val orchestrator = AutoAssistantOrchestrator(
            connectionStore = store,
            apiKeyStore = apiKeys,
            transport = object : ProviderExecutionTransport {
                override suspend fun generate(c: ProviderConnection, k: String, m: String, r: GenerationRequest): String = "ok-${c.id}"
            },
            usageTracker = tracker
        )

        val result = orchestrator.execute(
            GenerationRequest(instruction = "اختبار", goal = "اختبار", tech = "")
        )
        assertTrue(result is OrchestratorResult.Success)
        assertEquals("c2", (result as OrchestratorResult.Success).connectionId)
    }
}
