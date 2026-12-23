package com.forgeprom.studio.domain

import com.forgeprom.studio.core.data.AnalysisEntity
import com.forgeprom.studio.core.data.EditorFileEntity
import com.forgeprom.studio.core.data.ProjectMessageContext
import com.forgeprom.studio.core.data.PromptEntity

enum class ProjectSearchKind(val labelAr: String) {
    PROMPT("موجّه"),
    ANALYSIS("تحليل"),
    FILE("ملف محرّر"),
    MESSAGE("رسالة محادثة")
}

data class ProjectSearchHit(
    val kind: ProjectSearchKind,
    val title: String,
    val snippet: String,
    val targetId: Long,
    /** v2.2 — درجة صلة للترتيب: العنوان أقوى من المحتوى. */
    val score: Int = 0
)

/**
 * Unified Arabic-aware search across all artifacts of a project:
 * prompts, analyses, editor files, and conversation messages.
 */
object ProjectUnifiedSearch {

    fun search(
        query: String,
        prompts: List<PromptEntity>,
        analyses: List<AnalysisEntity>,
        files: List<EditorFileEntity>,
        messages: List<ProjectMessageContext>,
        limit: Int = 30
    ): List<ProjectSearchHit> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()

        val hits = mutableListOf<ProjectSearchHit>()

        prompts.forEach { p ->
            if (ArabicSearch.matches(p.title, trimmed) ||
                ArabicSearch.matches(p.content, trimmed) ||
                ArabicSearch.matches(p.goal, trimmed)
            ) {
                hits.add(
                    ProjectSearchHit(
                        kind = ProjectSearchKind.PROMPT,
                        title = p.title,
                        snippet = ArabicSearch.snippetAround(p.content, trimmed),
                        targetId = p.id,
                        score = ArabicSearch.score(p.title, trimmed) * 3 +
                            ArabicSearch.score(p.content, trimmed) +
                            ArabicSearch.score(p.goal, trimmed) * 2
                    )
                )
            }
        }

        analyses.forEach { a ->
            if (ArabicSearch.matches(a.summary, trimmed) ||
                ArabicSearch.matches(a.intent, trimmed) ||
                ArabicSearch.matches(a.requirementsJson, trimmed)
            ) {
                hits.add(
                    ProjectSearchHit(
                        kind = ProjectSearchKind.ANALYSIS,
                        title = a.intent.ifBlank { "تحليل فكرة" },
                        snippet = ArabicSearch.snippetAround(a.summary, trimmed),
                        targetId = a.id,
                        score = ArabicSearch.score(a.intent, trimmed) * 3 +
                            ArabicSearch.score(a.summary, trimmed)
                    )
                )
            }
        }

        files.forEach { f ->
            if (ArabicSearch.matches(f.fileName, trimmed) ||
                ArabicSearch.matches(f.content, trimmed)
            ) {
                hits.add(
                    ProjectSearchHit(
                        kind = ProjectSearchKind.FILE,
                        title = f.fileName,
                        snippet = ArabicSearch.snippetAround(f.content, trimmed),
                        targetId = f.id,
                        score = ArabicSearch.score(f.fileName, trimmed) * 3 +
                            ArabicSearch.score(f.content, trimmed)
                    )
                )
            }
        }

        messages.forEach { m ->
            if (ArabicSearch.matches(m.content, trimmed) ||
                ArabicSearch.matches(m.conversationTitle, trimmed)
            ) {
                hits.add(
                    ProjectSearchHit(
                        kind = ProjectSearchKind.MESSAGE,
                        title = m.conversationTitle,
                        snippet = ArabicSearch.snippetAround(m.content, trimmed),
                        targetId = m.conversationId,
                        score = ArabicSearch.score(m.conversationTitle, trimmed) * 2 +
                            ArabicSearch.score(m.content, trimmed)
                    )
                )
            }
        }

        // v2.2 — ترتيب بالصلة لا بترتيب الإدخال؛ الثبات عند التساوي.
        return hits.sortedByDescending { it.score }.take(limit.coerceAtLeast(0))
    }
}
