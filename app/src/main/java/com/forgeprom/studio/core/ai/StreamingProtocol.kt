package com.forgeprom.studio.core.ai

import com.forgeprom.studio.core.backup.SimpleJson

/**
 * Provider-neutral streaming contract. Implementations may emit deltas as they
 * arrive; the final event always contains the complete text. The default
 * engine fallback emits only [GenerationEvent.Completed].
 */
sealed interface GenerationEvent {
    data class TextDelta(val text: String) : GenerationEvent
    data class Completed(val text: String) : GenerationEvent
}

/** Pure SSE payload parsers, kept independent from Android JSON classes for tests. */
internal object StreamingProtocol {
    fun openAiDone(data: String): Boolean = data.trim() == "[DONE]"

    fun openAiText(data: String): String {
        if (openAiDone(data)) return ""
        val root = runCatching { SimpleJson.parse(data) as? Map<*, *> }.getOrNull() ?: return ""
        val choice = (root["choices"] as? List<*>)?.firstOrNull() as? Map<*, *> ?: return ""
        val delta = choice["delta"] as? Map<*, *>
        if (delta != null) {
            val content = delta["content"]
            if (content is String) return content
            val parts = content as? List<*>
            if (parts != null) return parts.mapNotNull { part ->
                (part as? Map<*, *>)?.get("text") as? String
            }.joinToString("")
        }
        return (choice["message"] as? Map<*, *>)?.get("content") as? String ?: ""
    }

    fun geminiText(data: String): String {
        val root = runCatching { SimpleJson.parse(data) as? Map<*, *> }.getOrNull() ?: return ""
        val candidate = (root["candidates"] as? List<*>)?.firstOrNull() as? Map<*, *> ?: return ""
        val parts = (candidate["content"] as? Map<*, *>)?.get("parts") as? List<*> ?: return ""
        return parts.mapNotNull { part -> (part as? Map<*, *>)?.get("text") as? String }.joinToString("")
    }

    fun anthropicText(data: String): String {
        val root = runCatching { SimpleJson.parse(data) as? Map<*, *> }.getOrNull() ?: return ""
        if (root["type"] != "content_block_delta") return ""
        val delta = root["delta"] as? Map<*, *> ?: return ""
        if (delta["type"] != "text_delta") return ""
        return delta["text"] as? String ?: ""
    }
}
