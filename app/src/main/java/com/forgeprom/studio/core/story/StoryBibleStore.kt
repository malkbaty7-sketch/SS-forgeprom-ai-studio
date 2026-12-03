package com.forgeprom.studio.core.story

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class StoryCharacter(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val role: String = "",
    val traits: String = ""
)

data class StoryLocation(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = ""
)

data class StoryTimelineEvent(
    val id: String = UUID.randomUUID().toString(),
    val order: Int,
    val summary: String
)

/**
 * Story Bible for a book or project: keeps characters, locations, and timeline
 * consistent across long multi-part scene/chapter generation.
 */
data class StoryBible(
    val scopeKey: String,
    val characters: List<StoryCharacter> = emptyList(),
    val locations: List<StoryLocation> = emptyList(),
    val timeline: List<StoryTimelineEvent> = emptyList(),
    val rules: String = ""
) {
    fun buildConsistencyPrompt(maxChars: Int = 2_400): String {
        val sections = buildList {
            add("مرجع اتساق القصة (Story Bible — التزم بهذه الحقائق دون تناقض):")
            if (characters.isNotEmpty()) {
                add("الشخصيات:\n" + characters.joinToString("\n") { c ->
                    "- ${c.name}" +
                        (if (c.role.isNotBlank()) " (${c.role})" else "") +
                        (if (c.traits.isNotBlank()) ": ${c.traits}" else "")
                })
            }
            if (locations.isNotEmpty()) {
                add("الأماكن:\n" + locations.joinToString("\n") { l ->
                    "- ${l.name}" + (if (l.description.isNotBlank()) ": ${l.description}" else "")
                })
            }
            if (timeline.isNotEmpty()) {
                add("الخط الزمني:\n" + timeline.sortedBy { it.order }.joinToString("\n") { e ->
                    "${e.order}. ${e.summary}"
                })
            }
            if (rules.isNotBlank()) {
                add("قواعد عالم القصة:\n${rules.trim()}")
            }
        }
        val out = StringBuilder()
        for (section in sections) {
            val sep = if (out.isEmpty()) "" else "\n\n"
            val rem = maxChars - out.length - sep.length
            if (rem <= 0) break
            out.append(sep).append(section.take(rem))
        }
        return out.toString()
    }
}

/** Persistent local store for Story Bibles keyed by bookId or projectId. */
class StoryBibleStore internal constructor(private val prefs: SharedPreferences) {
    constructor(context: Context) : this(
        context.getSharedPreferences("forgeprom_story_bible", Context.MODE_PRIVATE)
    )

    fun load(scopeKey: String): StoryBible {
        val raw = prefs.getString("bible_$scopeKey", null) ?: return StoryBible(scopeKey)
        return runCatching {
            val o = JSONObject(raw)
            val chars = mutableListOf<StoryCharacter>()
            val cArr = o.optJSONArray("characters")
            if (cArr != null) {
                for (i in 0 until cArr.length()) {
                    val c = cArr.optJSONObject(i) ?: continue
                    chars.add(StoryCharacter(c.optString("id"), c.optString("name"), c.optString("role"), c.optString("traits")))
                }
            }
            val locs = mutableListOf<StoryLocation>()
            val lArr = o.optJSONArray("locations")
            if (lArr != null) {
                for (i in 0 until lArr.length()) {
                    val l = lArr.optJSONObject(i) ?: continue
                    locs.add(StoryLocation(l.optString("id"), l.optString("name"), l.optString("description")))
                }
            }
            val events = mutableListOf<StoryTimelineEvent>()
            val tArr = o.optJSONArray("timeline")
            if (tArr != null) {
                for (i in 0 until tArr.length()) {
                    val t = tArr.optJSONObject(i) ?: continue
                    events.add(StoryTimelineEvent(t.optString("id"), t.optInt("order", i + 1), t.optString("summary")))
                }
            }
            StoryBible(
                scopeKey = scopeKey,
                characters = chars,
                locations = locs,
                timeline = events,
                rules = o.optString("rules", "")
            )
        }.getOrDefault(StoryBible(scopeKey))
    }

    fun save(bible: StoryBible) {
        val cArr = JSONArray().apply {
            bible.characters.forEach { c ->
                put(JSONObject().put("id", c.id).put("name", c.name).put("role", c.role).put("traits", c.traits))
            }
        }
        val lArr = JSONArray().apply {
            bible.locations.forEach { l ->
                put(JSONObject().put("id", l.id).put("name", l.name).put("description", l.description))
            }
        }
        val tArr = JSONArray().apply {
            bible.timeline.forEach { t ->
                put(JSONObject().put("id", t.id).put("order", t.order).put("summary", t.summary))
            }
        }
        val obj = JSONObject()
            .put("characters", cArr)
            .put("locations", lArr)
            .put("timeline", tArr)
            .put("rules", bible.rules)
        prefs.edit().putString("bible_${bible.scopeKey}", obj.toString()).apply()
    }
}
