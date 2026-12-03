package com.forgeprom.studio.core.ai

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

/** Local reliability & latency metrics for a single provider connection. */
data class ProviderMetrics(
    val connectionId: String,
    val successCount: Int = 0,
    val failureCount: Int = 0,
    val totalLatencyMs: Long = 0L,
    val lastUsedAt: Long = 0L
) {
    val totalCalls: Int get() = successCount + failureCount
    val avgLatencyMs: Long get() = if (successCount > 0) totalLatencyMs / successCount else 0L
    val successRatePercent: Int get() = if (totalCalls > 0) ((successCount * 100) / totalCalls) else 0
}

/** Persistent local telemetry for provider connections (never sent externally). */
class ProviderMetricsStore internal constructor(private val prefs: SharedPreferences) {
    constructor(context: Context) : this(
        context.getSharedPreferences("forgeprom_provider_metrics", Context.MODE_PRIVATE)
    )

    private val _metrics = MutableStateFlow(loadAll())
    val metrics: StateFlow<Map<String, ProviderMetrics>> = _metrics.asStateFlow()

    fun get(connectionId: String): ProviderMetrics =
        _metrics.value[connectionId] ?: ProviderMetrics(connectionId)

    fun recordSuccess(connectionId: String, latencyMs: Long, now: Long = System.currentTimeMillis()) {
        val current = get(connectionId)
        val updated = current.copy(
            successCount = current.successCount + 1,
            totalLatencyMs = current.totalLatencyMs + latencyMs.coerceAtLeast(0L),
            lastUsedAt = now
        )
        save(updated)
    }

    fun recordFailure(connectionId: String, now: Long = System.currentTimeMillis()) {
        val current = get(connectionId)
        val updated = current.copy(
            failureCount = current.failureCount + 1,
            lastUsedAt = now
        )
        save(updated)
    }

    fun remove(connectionId: String) {
        prefs.edit().remove("m_$connectionId").apply()
        _metrics.value = _metrics.value - connectionId
    }

    private fun save(m: ProviderMetrics) {
        val obj = JSONObject()
            .put("successCount", m.successCount)
            .put("failureCount", m.failureCount)
            .put("totalLatencyMs", m.totalLatencyMs)
            .put("lastUsedAt", m.lastUsedAt)
        prefs.edit().putString("m_${m.connectionId}", obj.toString()).apply()
        _metrics.value = _metrics.value + (m.connectionId to m)
    }

    private fun loadAll(): Map<String, ProviderMetrics> {
        val out = mutableMapOf<String, ProviderMetrics>()
        prefs.all.forEach { (key, value) ->
            if (!key.startsWith("m_") || value !is String) return@forEach
            val id = key.removePrefix("m_")
            runCatching {
                val o = JSONObject(value)
                out[id] = ProviderMetrics(
                    connectionId = id,
                    successCount = o.optInt("successCount", 0),
                    failureCount = o.optInt("failureCount", 0),
                    totalLatencyMs = o.optLong("totalLatencyMs", 0L),
                    lastUsedAt = o.optLong("lastUsedAt", 0L)
                )
            }
        }
        return out
    }
}
