package com.forgeprom.studio.core.ai

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DailyProviderUsage(
    val connectionId: String,
    val dateKey: String,
    val requestsToday: Int = 0,
    val estimatedTokensToday: Long = 0L,
    val dailyTokenLimit: Long = 0L
) {
    val isOverBudget: Boolean
        get() = dailyTokenLimit > 0L && estimatedTokensToday >= dailyTokenLimit
}

/**
 * Local per-connection daily usage & optional token budget tracker.
 * Automatically resets counters on a new calendar day while preserving the user's daily limit.
 */
class DailyUsageTracker internal constructor(
    private val prefs: SharedPreferences,
    private val dateProvider: () -> String = {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }
) {
    constructor(context: Context) : this(
        prefs = context.getSharedPreferences("forgeprom_daily_usage", Context.MODE_PRIVATE)
    )

    private val _usage = MutableStateFlow(loadAll())
    val usage: StateFlow<Map<String, DailyProviderUsage>> = _usage.asStateFlow()

    fun get(connectionId: String): DailyProviderUsage {
        val today = dateProvider()
        val stored = _usage.value[connectionId]
        return when {
            stored == null -> DailyProviderUsage(connectionId, today)
            stored.dateKey != today -> DailyProviderUsage(
                connectionId = connectionId,
                dateKey = today,
                requestsToday = 0,
                estimatedTokensToday = 0L,
                dailyTokenLimit = stored.dailyTokenLimit
            )
            else -> stored
        }
    }

    fun recordUsage(connectionId: String, estimatedTokens: Long) {
        val current = get(connectionId)
        val updated = current.copy(
            requestsToday = current.requestsToday + 1,
            estimatedTokensToday = current.estimatedTokensToday + estimatedTokens.coerceAtLeast(1L)
        )
        save(updated)
    }

    fun setDailyTokenLimit(connectionId: String, limit: Long) {
        val current = get(connectionId)
        save(current.copy(dailyTokenLimit = limit.coerceAtLeast(0L)))
    }

    fun isOverBudget(connectionId: String): Boolean = get(connectionId).isOverBudget

    private fun save(item: DailyProviderUsage) {
        val obj = JSONObject()
            .put("dateKey", item.dateKey)
            .put("requestsToday", item.requestsToday)
            .put("estimatedTokensToday", item.estimatedTokensToday)
            .put("dailyTokenLimit", item.dailyTokenLimit)
        prefs.edit().putString("u_${item.connectionId}", obj.toString()).apply()
        _usage.value = _usage.value + (item.connectionId to item)
    }

    private fun loadAll(): Map<String, DailyProviderUsage> {
        val today = dateProvider()
        val out = mutableMapOf<String, DailyProviderUsage>()
        prefs.all.forEach { (k, v) ->
            if (!k.startsWith("u_") || v !is String) return@forEach
            val id = k.removePrefix("u_")
            runCatching {
                val o = JSONObject(v)
                val dateKey = o.optString("dateKey", today)
                val limit = o.optLong("dailyTokenLimit", 0L)
                out[id] = if (dateKey == today) {
                    DailyProviderUsage(
                        connectionId = id,
                        dateKey = dateKey,
                        requestsToday = o.optInt("requestsToday", 0),
                        estimatedTokensToday = o.optLong("estimatedTokensToday", 0L),
                        dailyTokenLimit = limit
                    )
                } else {
                    DailyProviderUsage(connectionId = id, dateKey = today, dailyTokenLimit = limit)
                }
            }
        }
        return out
    }
}
