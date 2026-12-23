package com.forgeprom.studio.core.ai

/**
 * v2.0 — تحرير عناصر تحليل الصور محليًا بالكامل: إعادة تسمية وتغيير نوع
 * وإضافة وحذف، ثم إعادة توليد هيكل Compose من النسخة المعدّلة (يحدث
 * تلقائيًا لأن الهيكل يُشتق من العناصر الحالية). لا شبكة هنا أبدًا.
 */
object UiAnalysisEditor {

    const val MAX_ELEMENTS = 120
    const val MAX_TEXT_CHARS = 200

    fun renameElement(analysis: UiAnalysisResult, elementId: String, text: String): UiAnalysisResult =
        analysis.copy(elements = analysis.elements.map { element ->
            if (element.id == elementId) {
                element.copy(text = text.trim().take(MAX_TEXT_CHARS).ifBlank { null })
            } else element
        })

    fun retypeElement(
        analysis: UiAnalysisResult,
        elementId: String,
        type: UiElementType
    ): UiAnalysisResult = analysis.copy(elements = analysis.elements.map { element ->
        if (element.id == elementId) element.copy(type = type) else element
    })

    fun deleteElement(analysis: UiAnalysisResult, elementId: String): UiAnalysisResult =
        analysis.copy(elements = analysis.elements.filterNot { it.id == elementId })

    /**
     * إضافة عنصر يدوي بموضع نسبي تقريبي أسفل آخر عنصر؛ المستخدم يحرر
     * نصه ونوعه بعدها. الثقة 1.0 لأن مصدره المستخدم لا نموذج.
     */
    fun addElement(
        analysis: UiAnalysisResult,
        type: UiElementType = UiElementType.BUTTON,
        text: String = ""
    ): UiAnalysisResult {
        if (analysis.elements.size >= MAX_ELEMENTS) return analysis
        // v2.2 — أكبر لاحقة رقمية +1؛ العدّ وحده يصطدم بعد حذف عنصر وسطي.
        val nextSuffix = analysis.elements.mapNotNull {
            it.id.removePrefix("manual-").toIntOrNull()
        }.maxOrNull()?.plus(1) ?: 1
        val nextId = "manual-" + nextSuffix
        val lastBottom = analysis.elements.maxOfOrNull { it.bounds.y2 } ?: 0
        val top = (lastBottom + 20).coerceAtMost(920)
        val element = UiElement(
            id = nextId,
            type = type,
            bounds = NormalizedBox(40, top, 960, (top + 60).coerceAtMost(1000)),
            text = text.trim().take(MAX_TEXT_CHARS).ifBlank { null },
            confidence = 1f
        )
        return analysis.copy(elements = analysis.elements + element)
    }

    /**
     * رموز تصميم تقريبية قابلة للتصدير (JSON): ألوان بأدوارها وأحجام خط
     * مقدّرة ومسافات مستنتجة من مواضع العناصر. قياسات استلهام لا حقيقة
     * تصميم أصلية، ويُصرَّح بذلك داخل الملف نفسه.
     */
    fun designTokensJson(analysis: UiAnalysisResult): String {
        // v2.2 — دور مكرر لا يطغى صامتًا، وقيمة ليست Hex صالحة لا
        // تدخل JSON (قد تحمل علامات اقتباس من تحليل سحابي غير موثوق).
        val hexPattern = Regex("^#[0-9A-Fa-f]{6}$")
        val colors = analysis.palette
            .filter { hexPattern.matches(it.hex.trim()) }
            .distinctBy { it.role }
            .joinToString(",\n") { color ->
                "    \"${color.role.name.lowercase()}\": \"${color.hex.trim().uppercase()}\""
            }
        val gaps = verticalGaps(analysis)
        return buildString {
            appendLine("{")
            appendLine("  \"note\": \"Approximate inspiration tokens extracted locally; not original design values.\",")
            appendLine("  \"direction\": \"${analysis.direction.name}\",")
            appendLine("  \"colors\": {")
            appendLine(colors.ifBlank { "    \"surface\": \"#FFFFFF\"" })
            appendLine("  },")
            appendLine("  \"typography\": {")
            appendLine("    \"bodySp\": ${analysis.geometry.bodyTextSp ?: 16},")
            appendLine("    \"headingSp\": ${analysis.geometry.headingTextSp ?: 22}")
            appendLine("  },")
            appendLine("  \"spacingDpApprox\": [${gaps.joinToString(", ")}],")
            appendLine("  \"cornerRadius\": \"${analysis.geometry.cornerRadiusCategory.ifBlank { "unknown" }}\"")
            appendLine("}")
        }
    }

    fun designTokensMarkdown(analysis: UiAnalysisResult): String = buildString {
        appendLine("# رموز تصميم تقريبية (استلهام محلي)")
        appendLine()
        appendLine("قياسات مستنتجة من لقطة، ليست قيم التصميم الأصلية.")
        appendLine()
        appendLine("## الألوان")
        if (analysis.palette.isEmpty()) appendLine("- لا لوحة ألوان مستخرجة")
        analysis.palette.forEach { color ->
            appendLine("- ${color.role.labelAr}: `${color.hex.uppercase()}`")
        }
        appendLine()
        appendLine("## الخطوط والمسافات")
        appendLine("- نص أساسي تقريبي: ${analysis.geometry.bodyTextSp ?: 16}sp")
        appendLine("- عنوان تقريبي: ${analysis.geometry.headingTextSp ?: 22}sp")
        appendLine("- فجوات رأسية تقريبية (dp): ${verticalGaps(analysis).joinToString("، ").ifBlank { "—" }}")
        appendLine("- استدارة زوايا: ${analysis.geometry.cornerRadiusCategory.ifBlank { "غير معروفة" }}")
    }

    /** فجوات رأسية بين صفوف العناصر مرتبة، محوّلة تقريبيًا من 0..1000 إلى dp على شاشة 800dp. */
    internal fun verticalGaps(analysis: UiAnalysisResult): List<Int> {
        val rows = analysis.elements
            .filter { !it.bounds.isDegenerate }
            .sortedBy { it.bounds.y1 }
        if (rows.size < 2) return emptyList()
        val gaps = mutableListOf<Int>()
        var previousBottom = rows.first().bounds.y2
        for (element in rows.drop(1)) {
            val gap = element.bounds.y1 - previousBottom
            if (gap > 0) gaps += (gap * 800 / 1000).coerceIn(2, 96)
            previousBottom = maxOf(previousBottom, element.bounds.y2)
        }
        return gaps.distinct().sorted().take(8)
    }
}
