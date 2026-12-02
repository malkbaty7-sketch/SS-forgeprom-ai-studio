package com.forgeprom.studio.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IdeaAnalyzerImprovementsTest {
    @Test
    fun normalizedFeatureMatchingSurvivesAlefAndTaMarbutaVariants() {
        val draft = IdeaAnalyzer.analyze("تطبيق لإداره المهام مع إشعارات وبحث", "غير متأكد", "اقترح لي")
        assertTrue(draft.features.any { it.contains("المهام") })
        assertTrue(draft.features.any { it.contains("الإشعارات") })
        assertTrue(draft.features.any { it.contains("البحث") })
        assertTrue(draft.requirements.any { it.contains("إذن") || it.contains("إشعارات") })
    }

    @Test
    fun intentScoringPrefersBugFixOverIncidentalAddWord() {
        val draft = IdeaAnalyzer.analyze(
            "أضف معالجة للخطأ: زر الحفظ لا يعمل ويتوقف التطبيق", "غير متأكد", "Kotlin"
        )
        assertEquals("إصلاح خطأ", draft.intent)
    }

    @Test
    fun offlineKeywordsUseTheSameNormalizationAsInput() {
        for (phrase in listOf("دون إنترنت", "دون انترنت", "بدون إِنْتَرْنِت")) {
            val draft = IdeaAnalyzer.analyze("تطبيق $phrase", "تطبيق كامل", "Kotlin")
            assertTrue(phrase, "غير متصل" in draft.features)
            assertTrue(phrase, draft.requirements.any { it.contains("ترحيلات") })
        }
    }

    @Test
    fun normalizedIntentKeywordsDoNotFallBackToFullApp() {
        val draft = IdeaAnalyzer.analyze("أعد هيكلة", "غير متأكد", "Kotlin")
        assertEquals("إعادة هيكلة", draft.intent)
    }

    @Test
    fun generatedPromptIncludesConcreteRequirementsAndAssumptions() {
        val draft = IdeaAnalyzer.analyze(
            "تطبيق متجر عربي مع سلة ودفع وبحث ويعمل دون إنترنت",
            "تطبيق كامل",
            "Kotlin Compose"
        )
        val prompt = PromptBuilder.build(draft, "Kotlin Compose", com.forgeprom.studio.core.settings.PromptLanguage.AR, false)
        listOf("المتطلبات الوظيفية", "سلة وطلب", "ترحيلات", "معايير القبول", "شكل التسليم").forEach {
            assertTrue("missing $it", prompt.contains(it))
        }
        assertFalse(draft.assumptions.isEmpty())
    }
}
