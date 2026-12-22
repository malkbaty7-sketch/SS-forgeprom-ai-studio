package com.forgeprom.studio.domain

import com.forgeprom.studio.core.settings.PromptLanguage

/**
 * v1.8 — قياس جودة المحرك المحلي على مجموعة ذهبية عربية.
 *
 * منطق نقي حتمي بلا Android وبلا شبكة: يحلّل الفكرة، يبني الموجّه،
 * ويفحص جودته، ثم يقارن بالمتوقع. الغرض حارس تراجع رقمي قبل أي توسع
 * قواعد — لا ادعاء دقة ميدانية؛ خط الأساس موثق في docs/LOCAL_ENGINE_BASELINE.md.
 */
data class GoldenCase(
    val category: String,
    val idea: String,
    val expectedFeatures: List<String>,
    val expectedIntent: String
)

data class GoldenCaseScore(
    val case: GoldenCase,
    val detectedIntent: String,
    val detectedFeatures: List<String>,
    /** نسبة الميزات المتوقعة المكتشفة 0..1؛ 1 عند عدم توقع ميزات. */
    val featureRecall: Double,
    val intentMatches: Boolean,
    /** ميزات مكتشفة غير متوقعة — مؤشر إفراط لا خطأ بالضرورة. */
    val extraFeatures: Int,
    val qualityScore: Int,
    val questionCount: Int,
    val assumptionCount: Int,
    val promptChars: Int
)

data class GoldenReport(
    val scores: List<GoldenCaseScore>,
    val meanFeatureRecall: Double,
    val intentAccuracy: Double,
    val meanExtraFeatures: Double,
    val meanQualityScore: Double,
    val recallByCategory: Map<String, Double>
)

object LocalEngineQuality {

    fun evaluate(
        cases: List<GoldenCase>,
        language: PromptLanguage = PromptLanguage.AR
    ): GoldenReport {
        val scores = cases.map { case ->
            val draft = IdeaAnalyzer.analyze(case.idea, "غير متأكد", "اقترح لي")
            val prompt = PromptBuilder.build(draft, "اقترح لي", language, isImageInspired = false)
            val quality = QualityChecker.check(prompt, draft, isImageInspired = false)
            val recall = if (case.expectedFeatures.isEmpty()) 1.0 else {
                case.expectedFeatures.count { it in draft.features }.toDouble() /
                    case.expectedFeatures.size
            }
            GoldenCaseScore(
                case = case,
                detectedIntent = draft.intent,
                detectedFeatures = draft.features,
                featureRecall = recall,
                intentMatches = draft.intent == case.expectedIntent,
                extraFeatures = draft.features.count { it !in case.expectedFeatures },
                qualityScore = quality.score,
                questionCount = draft.questions.size,
                assumptionCount = draft.assumptions.size,
                promptChars = prompt.length
            )
        }
        val byCategory = scores.groupBy { it.case.category }
            .mapValues { (_, list) -> list.map { it.featureRecall }.average() }
        return GoldenReport(
            scores = scores,
            meanFeatureRecall = scores.map { it.featureRecall }.averageOrZero(),
            intentAccuracy = if (scores.isEmpty()) 0.0
            else scores.count { it.intentMatches }.toDouble() / scores.size,
            meanExtraFeatures = scores.map { it.extraFeatures.toDouble() }.averageOrZero(),
            meanQualityScore = scores.map { it.qualityScore.toDouble() }.averageOrZero(),
            recallByCategory = byCategory
        )
    }

    private fun List<Double>.averageOrZero(): Double =
        if (isEmpty()) 0.0 else average()
}
