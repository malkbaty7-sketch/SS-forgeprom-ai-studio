package com.forgeprom.studio.core.ai

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/**
 * Local provider-independent continuity snapshot for a conversation.
 * Preserves goal, constraints, decisions, summary, completed/remaining items,
 * and any partial draft from an interrupted response.
 */
data class ContinuitySnapshot(
    val conversationId: Long,
    val goal: String = "",
    val constraints: List<String> = emptyList(),
    val decisions: List<String> = emptyList(),
    val summary: String = "",
    val completedItems: List<String> = emptyList(),
    val remainingItems: List<String> = emptyList(),
    val partialDraft: String = "",
    val lastModelLabel: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Builds a bounded handoff packet so an alternative model can continue
 * from where the previous model stopped without asking the user to re-explain.
 */
object ContinuityPacketBuilder {
    const val DEFAULT_MAX_CHARS = 3_500

    fun buildHandoffPrompt(
        snapshot: ContinuitySnapshot,
        currentRequest: String,
        recentTurns: List<ConversationTurn> = emptyList(),
        maxChars: Int = DEFAULT_MAX_CHARS
    ): String {
        val sections = buildList {
            add("حزمة متابعة المحادثة (نقل سياق من نموذج سابق — أكمل العمل دون مطالبة المستخدم بإعادة الشرح):")
            if (snapshot.goal.isNotBlank()) add("الهدف الحالي:\n${snapshot.goal.trim()}")
            if (snapshot.constraints.isNotEmpty()) {
                add("القيود المتفق عليها:\n" + snapshot.constraints.joinToString("\n") { "- $it" })
            }
            if (snapshot.decisions.isNotEmpty()) {
                add("القرارات السابقة المعتمدة:\n" + snapshot.decisions.joinToString("\n") { "- $it" })
            }
            if (snapshot.summary.isNotBlank()) add("ملخص المحادثة:\n${snapshot.summary.trim()}")
            if (snapshot.completedItems.isNotEmpty()) {
                add("ما اكتمل:\n" + snapshot.completedItems.joinToString("\n") { "- $it" })
            }
            if (snapshot.remainingItems.isNotEmpty()) {
                add("ما بقي:\n" + snapshot.remainingItems.joinToString("\n") { "- $it" })
            }
            if (recentTurns.isNotEmpty()) {
                val recentBlock = recentTurns.takeLast(4).joinToString("\n") { turn ->
                    val role = if (turn.role == "assistant") "المساعد" else "المستخدم"
                    "$role: ${turn.content.take(350)}"
                }
                add("أحدث الرسائل ذات الصلة:\n$recentBlock")
            }
            if (snapshot.partialDraft.isNotBlank()) {
                add(
                    "مسودة جزئية من النموذج السابق (انقطع الرد هنا — أكمل مباشرة من حيث توقفت دون تكرار ما كُتب):\n" +
                        snapshot.partialDraft.takeLast(1_200)
                )
            }
            if (currentRequest.isNotBlank()) {
                add("طلب المستخدم الحالي:\n${currentRequest.trim()}")
            }
        }

        val out = StringBuilder()
        for (section in sections) {
            val sep = if (out.isEmpty()) "" else "\n\n"
            val remaining = maxChars - out.length - sep.length
            if (remaining <= 0) break
            out.append(sep).append(section.take(remaining))
        }
        return out.toString()
    }

    /**
     * Lightweight local summary updater: extracts user goal, explicit decisions,
     * and recent progress without requiring an extra cloud call.
     */
    fun updateFromTurn(
        existing: ContinuitySnapshot?,
        conversationId: Long,
        userMessage: String,
        assistantReply: String,
        modelLabel: String
    ): ContinuitySnapshot {
        val base = existing ?: ContinuitySnapshot(conversationId = conversationId)
        val goal = base.goal.ifBlank { userMessage.lineSequence().firstOrNull()?.trim()?.take(200).orEmpty() }
        val newDecisions = extractDecisionLines(userMessage)
        val mergedDecisions = (base.decisions + newDecisions).distinct().takeLast(8)
        val summaryLine = buildString {
            append("آخر طلب: ").append(userMessage.trim().take(160))
            if (assistantReply.isNotBlank()) {
                append(" | آخر رد: ").append(assistantReply.trim().take(200))
            }
        }
        val combinedSummary = listOf(base.summary, summaryLine)
            .filter { it.isNotBlank() }
            .joinToString("\n")
            .takeLast(900)

        return base.copy(
            goal = goal,
            decisions = mergedDecisions,
            summary = combinedSummary,
            partialDraft = "",
            lastModelLabel = modelLabel,
            updatedAt = System.currentTimeMillis()
        )
    }

    private fun extractDecisionLines(text: String): List<String> {
        val markers = listOf("قررنا", "اتفقنا", "استخدم", "لا تستخدم", "يجب", "مطلوب", "الشرط")
        return text.lineSequence()
            .map { it.trim() }
            .filter { line -> line.length in 8..180 && markers.any { line.contains(it) } }
            .take(3)
            .toList()
    }
}

/** Persistent local store for per-conversation continuity snapshots. */
class ContinuityStore internal constructor(private val prefs: SharedPreferences) {
    constructor(context: Context) : this(
        context.getSharedPreferences("forgeprom_continuity", Context.MODE_PRIVATE)
    )

    fun load(conversationId: Long): ContinuitySnapshot? {
        val raw = prefs.getString("conv_$conversationId", null) ?: return null
        return runCatching {
            val o = JSONObject(raw)
            ContinuitySnapshot(
                conversationId = conversationId,
                goal = o.optString("goal", ""),
                constraints = jsonArrayToList(o.optJSONArray("constraints")),
                decisions = jsonArrayToList(o.optJSONArray("decisions")),
                summary = o.optString("summary", ""),
                completedItems = jsonArrayToList(o.optJSONArray("completedItems")),
                remainingItems = jsonArrayToList(o.optJSONArray("remainingItems")),
                partialDraft = o.optString("partialDraft", ""),
                lastModelLabel = o.optString("lastModelLabel", ""),
                updatedAt = o.optLong("updatedAt", 0L)
            )
        }.getOrNull()
    }

    fun save(snapshot: ContinuitySnapshot) {
        val obj = JSONObject()
            .put("goal", snapshot.goal)
            .put("constraints", listToJsonArray(snapshot.constraints))
            .put("decisions", listToJsonArray(snapshot.decisions))
            .put("summary", snapshot.summary)
            .put("completedItems", listToJsonArray(snapshot.completedItems))
            .put("remainingItems", listToJsonArray(snapshot.remainingItems))
            .put("partialDraft", snapshot.partialDraft)
            .put("lastModelLabel", snapshot.lastModelLabel)
            .put("updatedAt", snapshot.updatedAt)
        prefs.edit().putString("conv_${snapshot.conversationId}", obj.toString()).apply()
    }

    fun savePartialDraft(conversationId: Long, partialText: String, failedModelLabel: String) {
        val base = load(conversationId) ?: ContinuitySnapshot(conversationId = conversationId)
        save(
            base.copy(
                partialDraft = partialText,
                lastModelLabel = failedModelLabel,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    fun clearPartialDraft(conversationId: Long) {
        val base = load(conversationId) ?: return
        save(base.copy(partialDraft = "", updatedAt = System.currentTimeMillis()))
    }

    private fun jsonArrayToList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optString(i)
                if (item.isNotBlank()) add(item)
            }
        }
    }

    private fun listToJsonArray(list: List<String>): JSONArray =
        JSONArray().apply { list.forEach { put(it) } }
}
