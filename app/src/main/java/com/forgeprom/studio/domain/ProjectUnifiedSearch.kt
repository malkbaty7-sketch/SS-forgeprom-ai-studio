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
    val targetId: Long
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
                        snippet = p.content.take(140),
                        targetId = p.id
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
                        snippet = a.summary.take(140),
                        targetId = a.id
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
                        snippet = f.content.take(140),
                        targetId = f.id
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
                        snippet = m.content.take(140),
                        targetId = m.conversationId
                    )
                )
            }
        }

        return hits.take(limit)
    }
}
