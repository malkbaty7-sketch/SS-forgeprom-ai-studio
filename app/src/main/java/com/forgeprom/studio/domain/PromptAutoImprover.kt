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
        if (report.warnings.isNotEmpty()) {
            appendLine("نقاط تحتاج معالجة:")
            report.warnings.forEach { appendLine("- $it") }
        }
        if (report.suggestions.isNotEmpty()) {
            appendLine("اقتراحات التحسين:")
            report.suggestions.forEach { appendLine("- $it") }
        }
        if (critique != null) {
            if (critique.ambiguities.isNotEmpty()) {
                appendLine("نقاط غموض يجب توضيحها:")
                critique.ambiguities.forEach { appendLine("- $it") }
            }
            if (critique.missing.isNotEmpty()) {
                appendLine("عناصر ناقصة يجب إضافتها:")
                critique.missing.forEach { appendLine("- $it") }
            }
        }
        appendLine()
        appendLine("--- الموجّه الحالي ---")
        append(currentPrompt.trim())
    }
}
