package com.forgeprom.studio.domain

/**
 * Builds a focused prompt-improvement instruction from QualityReportData and CritiqueData
 * so the user can auto-improve weak prompts with one tap.
 */
object PromptAutoImprover {

    fun buildImprovementInstruction(
        currentPrompt: String,
        report: QualityReportData,
        critique: CritiqueData? = null
    ): String = buildString {
        appendLine("حسّن الموجّه التالي مع الحفاظ على هدفه الأصلي ومعالجة نقاط الضعف المحددة أدناه:")
        appendLine()
        appendLine("الدرجة الحالية: ${report.score}/100")
        if (report.missing.isNotEmpty()) {
            appendLine("أقسام ناقصة يجب إضافتها:")
            report.missing.forEach { appendLine("- $it") }
        }
        if (report.findings.isNotEmpty()) {
            appendLine("ملاحظات الفحص:")
            report.findings.forEach { appendLine("- $it") }
        }
        if (critique != null) {
            if (critique.weaknesses.isNotEmpty()) {
                appendLine("نقاط الضعف:")
                critique.weaknesses.forEach { appendLine("- $it") }
            }
            if (critique.suggestions.isNotEmpty()) {
                appendLine("اقتراحات التحسين:")
                critique.suggestions.forEach { appendLine("- $it") }
            }
        }
        appendLine()
        appendLine("--- الموجّه الحالي ---")
        append(currentPrompt.trim())
    }
}
