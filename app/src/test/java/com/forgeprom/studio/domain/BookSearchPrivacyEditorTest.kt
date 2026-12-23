package com.forgeprom.studio.domain

import com.forgeprom.studio.core.ai.ColorRole
import com.forgeprom.studio.core.ai.NormalizedBox
import com.forgeprom.studio.core.ai.PaletteColor
import com.forgeprom.studio.core.ai.UiAnalysisEditor
import com.forgeprom.studio.core.ai.UiAnalysisResult
import com.forgeprom.studio.core.ai.UiCodeSkeleton
import com.forgeprom.studio.core.ai.UiElement
import com.forgeprom.studio.core.ai.UiElementType
import com.forgeprom.studio.core.ai.UiGeometry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v2.0 — بحث كتب بسياق، تحرير عناصر، وخصوصية حية. */
class BookSearchPrivacyEditorTest {

    @Test fun arabicSearchNormalizesDiacriticsAndHamza() {
        val parts = listOf(
            "قالَ الْمَلِكُ لِقَوْمِهِ: إنَّ السدَّ عظيمٌ.",
            "حديث آخر عن السوق والزراعة."
        )
        val hits = BookSearch.search(parts, "الملك السد")
        assertEquals(1, hits.size)
        assertEquals(0, hits.single().partIndex)
        assertEquals(2, hits.single().occurrences)
        // المقتطف من الأصل بتشكيله، وموضع التمييز داخله صحيح.
        val hit = hits.single()
        assertTrue(hit.snippet.contains("الْمَلِكُ"))
        assertTrue(hit.matchStartInSnippet >= 0)
    }

    @Test fun searchRanksByOccurrencesAndProximity() {
        val parts = listOf(
            "سد مأرب " + "كلام ".repeat(60) + "سد",
            "سد مأرب سد مأرب سد"
        )
        val hits = BookSearch.search(parts, "سد مأرب")
        assertEquals(2, hits.size)
        assertEquals(1, hits.first().partIndex)
    }

    @Test fun blankOrShortQueryReturnsNothing() {
        assertTrue(BookSearch.search(listOf("نص طويل هنا"), "").isEmpty())
        assertTrue(BookSearch.search(listOf("نص طويل هنا"), "ا").isEmpty())
        assertTrue(BookSearch.search(emptyList(), "ملك").isEmpty())
    }

    private fun analysis() = UiAnalysisResult(
        screenType = "رئيسية",
        elements = listOf(
            UiElement("e1", UiElementType.HEADING, NormalizedBox(40, 40, 960, 120), "العنوان"),
            UiElement("e2", UiElementType.BUTTON, NormalizedBox(40, 160, 960, 240), "ابدأ")
        ),
        palette = listOf(
            PaletteColor("#112233", ColorRole.BACKGROUND),
            PaletteColor("#FFAA00", ColorRole.PRIMARY)
        ),
        geometry = UiGeometry(bodyTextSp = 15, headingTextSp = 24, cornerRadiusCategory = "medium")
    )

    @Test fun elementEditingReflectsInRegeneratedSkeleton() {
        var edited = UiAnalysisEditor.renameElement(analysis(), "e2", "انطلق الآن")
        edited = UiAnalysisEditor.retypeElement(edited, "e2", UiElementType.FILLED_BUTTON)
        edited = UiAnalysisEditor.addElement(edited, UiElementType.TEXT, "سطر يدوي")
        assertEquals(3, edited.elements.size)
        assertEquals(1f, edited.elements.last().confidence)
        val skeleton = UiCodeSkeleton.generate(edited)
        assertTrue(skeleton.contains("انطلق الآن"))
        edited = UiAnalysisEditor.deleteElement(edited, "e1")
        assertEquals(2, edited.elements.size)
        assertFalse(UiCodeSkeleton.generate(edited).contains("العنوان"))
    }

    @Test fun designTokensAreApproximateAndComplete() {
        val json = UiAnalysisEditor.designTokensJson(analysis())
        assertTrue(json.contains("#112233"))
        assertTrue(json.contains("#FFAA00"))
        assertTrue(json.contains("Approximate"))
        assertTrue(json.contains("\"bodySp\": 15"))
        val md = UiAnalysisEditor.designTokensMarkdown(analysis())
        assertTrue(md.contains("تقريبية"))
        assertTrue(UiAnalysisEditor.verticalGaps(analysis()).isNotEmpty())
    }

    @Test fun privacyReportFollowsConsentAndConnections() {
        val connections = listOf(
            PrivacyReport.ConnectionSummary("سحابي", isLocal = false, enabled = true),
            PrivacyReport.ConnectionSummary("Ollama", isLocal = true, enabled = true),
            PrivacyReport.ConnectionSummary("معطّل", isLocal = false, enabled = false)
        )
        val denied = PrivacyReport.build(false, connections, hasGateway = true)
        assertTrue(denied.none { it.leavesDevice })
        assertTrue(denied.any { it.titleAr.contains("مرفوضة") })
        assertTrue(denied.any { it.titleAr.contains("Ollama") })

        val granted = PrivacyReport.build(true, connections, hasGateway = true)
        assertTrue(granted.any { it.leavesDevice && it.titleAr.contains("سحابي") })
        assertFalse(granted.any { it.titleAr.contains("معطّل") })
        // المحلي يبقى محليًا حتى مع منح الموافقة.
        assertTrue(granted.filter { it.titleAr.contains("Ollama") }.none { it.leavesDevice })
    }
}
