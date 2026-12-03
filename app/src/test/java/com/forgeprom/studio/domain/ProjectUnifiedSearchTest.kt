package com.forgeprom.studio.domain

import com.forgeprom.studio.core.data.AnalysisEntity
import com.forgeprom.studio.core.data.EditorFileEntity
import com.forgeprom.studio.core.data.ProjectMessageContext
import com.forgeprom.studio.core.data.PromptEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProjectUnifiedSearchTest {

    @Test
    fun searchesAcrossPromptsAnalysesFilesAndMessagesWithArabicNormalization() {
        val prompts = listOf(
            PromptEntity(id = 1, projectId = 10, title = "تطوير مركز المزودين", content = "خطة كاملة", goal = "", tech = "")
        )
        val analyses = listOf(
            AnalysisEntity(id = 2, projectId = 10, intent = "تحليل", summary = "متطلبات الأمان والمفاتيح")
        )
        val files = listOf(
            EditorFileEntity(id = 3, projectId = 10, fileName = "spec.md", language = "md", content = "مواصفات مركز المزودين")
        )
        val messages = listOf(
            ProjectMessageContext(conversationId = 4, conversationTitle = "نقاش", role = "user", content = "تحديث مركز المزوّدين", createdAt = 1L)
        )

        val hits = ProjectUnifiedSearch.search("مزودين", prompts, analyses, files, messages)
        assertEquals(3, hits.size)
        assertTrue(hits.any { it.kind == ProjectSearchKind.PROMPT })
        assertTrue(hits.any { it.kind == ProjectSearchKind.FILE })
        assertTrue(hits.any { it.kind == ProjectSearchKind.MESSAGE })
    }
}
