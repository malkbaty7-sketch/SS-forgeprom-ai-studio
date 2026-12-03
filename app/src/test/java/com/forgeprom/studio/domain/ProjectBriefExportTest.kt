package com.forgeprom.studio.domain

import org.junit.Assert.assertTrue
import org.junit.Test

class ProjectBriefExportTest {

    @Test
    fun exportsProjectBriefWithPromptsAndAnalyses() {
        val md = MarkdownExporter.exportProjectBriefMarkdown(
            projectName = "تطبيق المهام",
            description = "تطبيق لإدارة المهام اليومية مع مزامنة محلية",
            promptTitlesAndContent = listOf("موجّه الشاشة الرئيسية" to "ابنِ شاشة رئيسية بـ Jetpack Compose"),
            analysisSummaries = listOf("تحليل البنية المعمارية: MVVM + Room")
        )
        assertTrue(md.contains("# تقرير المشروع: تطبيق المهام"))
        assertTrue(md.contains("## الوصف"))
        assertTrue(md.contains("## الموجّهات (1)"))
        assertTrue(md.contains("Jetpack Compose"))
        assertTrue(md.contains("## التحليلات (1)"))
        assertTrue(md.contains("MVVM + Room"))
    }
}
