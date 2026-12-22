package com.forgeprom.studio.domain

import com.forgeprom.studio.core.settings.PromptLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.8 — حارس تراجع المحرك المحلي على المجموعة الذهبية العربية.
 * العتبات من خط الأساس الموثق في docs/LOCAL_ENGINE_BASELINE.md:
 * لا تراجع أكثر من نقطتين في أي فئة دون تعليل وتحديث الوثيقة.
 */
class LocalEngineGoldenTest {

    private val report = LocalEngineQuality.evaluate(GoldenDataset.cases)

    @Test
    fun datasetCoversSixCategoriesWithSixtyCases() {
        assertEquals(60, GoldenDataset.cases.size)
        assertEquals(6, GoldenDataset.cases.map { it.category }.distinct().size)
        GoldenDataset.cases.groupBy { it.category }.values.forEach {
            assertEquals(10, it.size)
        }
    }

    @Test
    fun featureRecallMeetsDocumentedBaseline() {
        assertTrue(
            "mean recall ${report.meanFeatureRecall} below baseline floor 0.98",
            report.meanFeatureRecall >= 0.98
        )
        report.recallByCategory.forEach { (category, recall) ->
            assertTrue("category $category recall $recall below 0.90", recall >= 0.90)
        }
    }

    @Test
    fun intentAccuracyMeetsDocumentedBaseline() {
        assertTrue(
            "intent accuracy ${report.intentAccuracy} below 0.95",
            report.intentAccuracy >= 0.95
        )
    }

    @Test
    fun everyPromptPassesQualityAndDeclaresAssumptions() {
        report.scores.forEach { score ->
            assertTrue(
                "quality ${score.qualityScore} for: ${score.case.idea}",
                score.qualityScore >= 93
            )
            assertTrue("questions > 3 for: ${score.case.idea}", score.questionCount <= 3)
            assertTrue("prompt too short for: ${score.case.idea}", score.promptChars >= 800)
        }
        assertTrue(report.meanQualityScore >= 99.0)
        assertTrue("extra features ballooned: ${report.meanExtraFeatures}",
            report.meanExtraFeatures <= 1.0)
    }

    @Test
    fun englishPromptsAlsoPassQuality() {
        val en = LocalEngineQuality.evaluate(GoldenDataset.cases, PromptLanguage.EN)
        assertTrue(en.meanQualityScore >= 99.0)
        assertEquals(report.meanFeatureRecall, en.meanFeatureRecall, 0.0001)
    }

    @Test
    fun platformPacksAppendOnceAndStayShort() {
        val draft = IdeaAnalyzer.analyze(GoldenDataset.cases.first().idea, "غير متأكد", "اقترح لي")
        val prompt = PromptBuilder.build(draft, "اقترح لي", PromptLanguage.AR, false)
        PlatformPack.entries.filter { it != PlatformPack.NONE }.forEach { pack ->
            val once = pack.appendTo(prompt, PromptLanguage.AR)
            val twice = pack.appendTo(once, PromptLanguage.AR)
            assertEquals("pack ${pack.name} must append exactly once", once, twice)
            assertTrue(once.length > prompt.length)
            val growth = (once.length - prompt.length).toDouble() / prompt.length
            assertTrue("pack ${pack.name} grows prompt by $growth > 15%", growth <= 0.15)
        }
        assertEquals(prompt, PlatformPack.NONE.appendTo(prompt, PromptLanguage.AR))
        assertEquals(PlatformPack.CURSOR, PlatformPack.fromName("CURSOR"))
        assertEquals(PlatformPack.NONE, PlatformPack.fromName("unknown"))
        assertEquals(PlatformPack.NONE, PlatformPack.fromName(null))
    }

    @Test
    fun clarifyingAnswerChangesOnlyItsTargetSection() {
        val idea = "متجر إلكتروني لبيع العسل مع منتجات وبحث"
        val draft = IdeaAnalyzer.analyze(idea, "غير متأكد", "اقترح لي")
        val questions = ClarifyingQuestions.forIdea(idea, draft)
        val payment = questions.first { it.id == "payment" }
        val answered = ClarifyingQuestions.apply(draft, payment, payment.options[1])
        assertTrue(answered.requirements.any { it.contains("الدفع عند الاستلام") })
        assertEquals(draft.constraints, answered.constraints)
        assertEquals(draft.features, answered.features)
        assertEquals(draft.goals, answered.goals)
        assertTrue(answered.assumptions.any { it.contains("الدفع عند الاستلام") })
    }

    @Test
    fun skippingQuestionDeclaresAssumptionInsteadOfGuessing() {
        val idea = "تطبيق إدارة مهام شخصية"
        val draft = IdeaAnalyzer.analyze(idea, "غير متأكد", "اقترح لي")
        val storage = ClarifyingQuestions.forIdea(idea, draft).first { it.id == "storage" }
        val skipped = ClarifyingQuestions.skip(draft, storage)
        assertEquals(draft.requirements, skipped.requirements)
        assertEquals(draft.constraints, skipped.constraints)
        assertTrue(skipped.assumptions.any { it.contains("افتراض") && it.contains("محلي") })
    }

    @Test
    fun contradictionsAreSurfacedNotSilentlyResolved() {
        val warnings = ClarifyingQuestions.contradictions(
            "تطبيق يعمل بدون إنترنت مع مزامنة سحابية إلزامية وبوابة دفع إلكتروني"
        )
        assertTrue(warnings.size >= 2)
        assertTrue(ClarifyingQuestions.contradictions("تطبيق مهام بسيط").isEmpty())
    }

    @Test
    fun noQuestionWhenDescriptionAlreadyDecides() {
        val idea = "متجر مع دفع عند الاستلام وقاعدة بيانات محلية وواجهة عربية"
        val draft = IdeaAnalyzer.analyze(idea, "غير متأكد", "اقترح لي")
        val ids = ClarifyingQuestions.forIdea(idea, draft).map { it.id }
        assertTrue("payment" !in ids)
        assertTrue("storage" !in ids)
        assertTrue("language" !in ids)
    }
}
