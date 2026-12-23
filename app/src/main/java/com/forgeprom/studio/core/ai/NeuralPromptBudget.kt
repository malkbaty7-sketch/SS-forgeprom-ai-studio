package com.forgeprom.studio.core.ai

import com.forgeprom.studio.domain.TokenEstimator

/**
 * v2.2 — ميزانية إدخال النموذج العصبي المحلي (سياق 2048 رمزًا).
 *
 * قبلها كان سياق مشروع طويل يُرفض كله برسالة «اختصر»؛ الآن تُقصّ
 * الأجزاء الأقل أولوية (سياق المشروع ثم أقدم الرسائل) ويبقى طلب
 * المستخدم الحالي كاملًا ما أمكن، مع إعلان القص في النص نفسه حتى
 * لا يظن النموذج أن السياق كامل. التقدير محلي تقريبي، والفحص
 * الحقيقي بعدّاد النموذج يبقى في المحرك.
 */
object NeuralPromptBudget {

    const val CONTEXT_TOKENS = 2048
    const val OUTPUT_RESERVE_TOKENS = 512
    const val INPUT_BUDGET_TOKENS = CONTEXT_TOKENS - OUTPUT_RESERVE_TOKENS

    data class FitResult(val text: String, val trimmed: Boolean, val estimatedTokens: Int)

    /**
     * يلائم أجزاء مرتبة بالأولوية (الأول أهم) داخل الميزانية:
     * الجزء الأول لا يُقصّ إلا إن تجاوز الميزانية وحده، وبقية
     * الأجزاء تُختصر من آخرها مع علامة قص صريحة.
     */
    fun fit(parts: List<String>, budgetTokens: Int = INPUT_BUDGET_TOKENS): FitResult {
        val clean = parts.map { it.trim() }.filter { it.isNotEmpty() }
        if (clean.isEmpty()) return FitResult("", false, 0)
        var remaining = budgetTokens.coerceAtLeast(64)
        var trimmed = false
        val out = mutableListOf<String>()
        clean.forEachIndexed { index, part ->
            if (remaining <= 0) { trimmed = true; return@forEachIndexed }
            val tokens = TokenEstimator.estimateText(part)
            if (tokens <= remaining) {
                out += part
                remaining -= tokens
            } else {
                trimmed = true
                // قصّ بالأحرف بنسبة الميزانية المتبقية مع هامش أمان.
                val keepChars = (part.length.toLong() * remaining / tokens.coerceAtLeast(1))
                    .toInt().coerceIn(0, part.length)
                if (keepChars >= 40 || index == 0) {
                    out += part.take(keepChars.coerceAtLeast(40).coerceAtMost(part.length)) +
                        "\n[قُصّ جزء من السياق لملاءمة النموذج المحلي]"
                }
                remaining = 0
            }
        }
        val text = out.joinToString("\n")
        return FitResult(text, trimmed, TokenEstimator.estimateText(text))
    }
}
