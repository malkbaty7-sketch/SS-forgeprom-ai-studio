package com.forgeprom.studio.domain

import com.forgeprom.studio.core.ai.ContinuitySnapshot
import com.forgeprom.studio.core.data.ProjectMessageEntity
import com.forgeprom.studio.core.story.StoryBible

/**
 * Multi-format Markdown exporter for project conversations (with continuity memory)
 * and Story Bibles.
 */
object MarkdownExporter {

    fun exportConversationMarkdown(
        projectName: String,
        conversationTitle: String,
        continuity: ContinuitySnapshot?,
        messages: List<ProjectMessageEntity>
    ): String = buildString {
        appendLine("# " + ExportSafety.escapeMarkdownInline(conversationTitle))
        if (projectName.isNotBlank()) {
            appendLine("**المشروع:** $projectName")
        }
        appendLine()

        if (continuity != null) {
            appendLine("## ذاكرة المتابعة والقرارات")
            if (continuity.goal.isNotBlank()) {
                appendLine("- **الهدف:** ${continuity.goal}")
            }
            if (continuity.constraints.isNotEmpty()) {
                appendLine("- **القيود:**")
                continuity.constraints.forEach { appendLine("  - $it") }
            }
            if (continuity.decisions.isNotEmpty()) {
                appendLine("- **القرارات المعتمدة:**")
                continuity.decisions.forEach { appendLine("  - $it") }
            }
            if (continuity.summary.isNotBlank()) {
                appendLine("- **الملخص:** ${continuity.summary}")
            }
            appendLine()
        }

        appendLine("## سجل المحادثة")
        if (messages.isEmpty()) {
            appendLine("_لا توجد رسائل._")
        } else {
            messages.forEach { msg ->
                val speaker = if (msg.role == "user") "المستخدم" else "المساعد"
                appendLine("### $speaker")
                appendLine(msg.content.trim())
                appendLine()
            }
        }
    }.trimEnd()

    fun exportStoryBibleMarkdown(bookTitle: String, bible: StoryBible): String = buildString {
        appendLine("# مرجع القصة (Story Bible): " + ExportSafety.escapeMarkdownInline(bookTitle))
        appendLine()
        if (bible.characters.isNotEmpty()) {
            appendLine("## الشخصيات")
            bible.characters.forEach { c ->
                append("- **${c.name}**")
                if (c.role.isNotBlank()) append(" (${c.role})")
                if (c.traits.isNotBlank()) append(": ${c.traits}")
                appendLine()
            }
            appendLine()
        }
        if (bible.locations.isNotEmpty()) {
            appendLine("## الأماكن")
            bible.locations.forEach { l ->
                append("- **${l.name}**")
                if (l.description.isNotBlank()) append(": ${l.description}")
                appendLine()
            }
            appendLine()
        }
        if (bible.timeline.isNotEmpty()) {
            appendLine("## الخط الزمني")
            bible.timeline.sortedBy { it.order }.forEach { e ->
                appendLine("${e.order}. ${e.summary}")
            }
            appendLine()
        }
        if (bible.rules.isNotBlank()) {
            appendLine("## قواعد عالم القصة")
            appendLine(bible.rules.trim())
        }
    }.trimEnd()

    fun exportProjectBriefMarkdown(
        projectName: String,
        description: String,
        promptTitlesAndContent: List<Pair<String, String>>,
        analysisSummaries: List<String>
    ): String = buildString {
        appendLine("# تقرير المشروع: " + ExportSafety.escapeMarkdownInline(projectName.ifBlank { "مشروع بلا اسم" }))
        appendLine()
        if (description.isNotBlank()) {
            appendLine("## الوصف")
            appendLine(description.trim())
            appendLine()
        }
        if (promptTitlesAndContent.isNotEmpty()) {
            appendLine("## الموجّهات (${promptTitlesAndContent.size})")
            promptTitlesAndContent.forEachIndexed { idx, (title, content) ->
                appendLine("### ${idx + 1}. ${title.ifBlank { "موجّه" }}")
                appendLine(content.trim())
                appendLine()
            }
        }
        if (analysisSummaries.isNotEmpty()) {
            appendLine("## التحليلات (${analysisSummaries.size})")
            analysisSummaries.forEach { summary ->
                appendLine("- ${summary.trim()}")
            }
            appendLine()
        }
    }.trimEnd()
}
