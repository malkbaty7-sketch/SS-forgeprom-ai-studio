package com.forgeprom.studio.domain

import com.forgeprom.studio.core.ai.ElementState
import com.forgeprom.studio.core.ai.LayoutDirection
import com.forgeprom.studio.core.ai.UiAnalysisResult
import com.forgeprom.studio.core.settings.PromptLanguage

/**
 * R7 — مولد البرومبتات: 12 قسماً إلزامياً بثلاث لغات ناتج.
 * يتضمن قيود منع تضخم الكود — ميزة أساسية وليست اختيارية.
 * R27 — عند توفر تحليل واجهة منظم [uiSpec]، يُحقن قسم "مواصفات الواجهة"
 * بالعناصر التقنية والمواضع النسبية ولوحة الألوان والنصوص المقروءة.
 */
object PromptBuilder {

    /** بناء البرومبت الكامل من مسودة معتمدة */
    fun build(
        draft: AnalysisDraft,
        tech: String,
        language: PromptLanguage,
        isImageInspired: Boolean,
        uiSpec: UiAnalysisResult? = null
    ): String {
        return when (language) {
            PromptLanguage.EN -> buildEnglish(draft, tech, isImageInspired, uiSpec)
            PromptLanguage.DUAL -> buildDual(draft, tech, isImageInspired, uiSpec)
            else -> buildArabic(draft, tech, isImageInspired, uiSpec)
        }
    }

    /** البرومبت ثنائي اللغة: إنجليزي تقني + ملخص عربي */
    fun buildDual(
        draft: AnalysisDraft,
        tech: String,
        isImageInspired: Boolean,
        uiSpec: UiAnalysisResult? = null
    ): String {
        return buildEnglish(draft, tech, isImageInspired, uiSpec) + "\n\n" +
            "═══ ملخص عربي ═══\n" +
            buildArabic(draft, tech, isImageInspired, uiSpec)
    }

    private fun buildArabic(
        draft: AnalysisDraft,
        tech: String,
        isImageInspired: Boolean,
        uiSpec: UiAnalysisResult?
    ): String {
        val techLine = if (tech.isBlank() || tech == "اقترح لي") "اقترح التقنية الأنسب لطبيعة المشروع"
        else "التقنية المستهدفة: " + tech
        val uiSpecBlock = formatUiSpecAr(uiSpec)

        return """
الدور:
- أنت مهندس برمجيات خبير تبني تطبيقات إنتاجية عالية الجودة.

الهدف:
${draft.goals.joinToString("\n- ", "- ")}

نوع الطلب: ${draft.intent}
السياق والمجال: ${draft.summary}

المتطلبات الوظيفية:
${draft.requirements.joinToString("\n- ", "- ")}

القيود:
${draft.constraints.joinToString("\n- ", "- ")}
${if (isImageInspired) "- الصورة المرجعية للاستلهام فقط: لا نسخ للأصول أو الهوية البصرية، واذكر ذلك كافتراض." else ""}

الافتراضات المعلنة:
${if (draft.assumptions.isEmpty()) "- لا افتراضات: الوصف كان كافياً" else draft.assumptions.joinToString("\n- ", "- ")}

التقنية المستهدفة:
- $techLine

مواصفات الواجهة:
- تخطيط واضح متجاوب مع الموبايل والتابلت والحاسوب
- دعم العربية واتجاه RTL والنص المختلط
- أحجام لمس مناسبة ومسافات متناسقة$uiSpecBlock

الحالات الإلزامية:
- تحميل | خطأ (مع رسالة وسبيل إعادة محاولة) | فراغ | نجاح

التفاعلات:
- حدد إجراء كل زر ونموذج وتنقل
- تحقق من صحة المدخلات قبل الإرسال
- عالج نجاح وفشل كل عملية بوضوح

الوصولية:
- تسميات وصولية لكل عنصر تفاعلي
- تباين ألوان كافٍ ودعم قارئ الشاشة

قيود جودة الكود (منع التضخم):
- لا تولّد كوداً غير ضروري ولا اعتماديات غير مستخدمة
- لا شاشات placeholder إلا بطلب صريح
- لا تكرار مكونات أو منطقاً — أعد استخدام ما هو قائم
- لا تجريداً مفرطاً للميزات البسيطة
- ملفات الميزة المطلوبة فقط وفق بنية المشروع
- أزل الاستيرادات والكود المعلّق غير المستخدم

معايير القبول:
- الميزة تعمل دون أخطاء تشغيل
- كل الحالات الإلزامية مُعالجة
- لا كسر لأي وظيفة قائمة
- الكود قابل للقراءة والصيانة

شكل التسليم:
- ملفات كاملة قابلة للتشغيل مباشرة مع خطوات التنفيذ
- اذكر أي خطوة يدوية يحتاجها المستخدم
""".trim()
    }

    private fun buildEnglish(
        draft: AnalysisDraft,
        tech: String,
        isImageInspired: Boolean,
        uiSpec: UiAnalysisResult?
    ): String {
        val techLine = if (tech.isBlank() || tech == "اقترح لي") "Suggest the most suitable stack"
        else "Target stack: " + tech
        val uiSpecBlock = formatUiSpecEn(uiSpec)

        return """
ROLE:
- You are a senior software engineer building production-grade applications.

OBJECTIVE:
${draft.goals.joinToString("\n- ", "- ")}

REQUEST TYPE: ${draft.intent}
CONTEXT: ${draft.summary}

FUNCTIONAL REQUIREMENTS:
${draft.requirements.joinToString("\n- ", "- ")}

CONSTRAINTS:
${draft.constraints.joinToString("\n- ", "- ")}
${if (isImageInspired) "- The reference image is for inspiration only: do not copy assets or brand identity; state this as an assumption." else ""}

ASSUMPTIONS:
${if (draft.assumptions.isEmpty()) "- None: the description was sufficient" else draft.assumptions.joinToString("\n- ", "- ")}

TECH STACK:
- $techLine

UI SPECIFICATION:
- Clear responsive layout for mobile, tablet, and desktop
- Arabic-first with RTL support and mixed-script text
- Proper touch targets and consistent spacing$uiSpecBlock

REQUIRED STATES:
- loading | error (with message + retry) | empty | success

INTERACTIONS:
- Specify the action of every button, form, and navigation
- Validate inputs before submission
- Handle success and failure of every operation explicitly

ACCESSIBILITY:
- Accessibility labels on all interactive elements
- Sufficient color contrast and screen reader support

CODE QUALITY CONSTRAINTS (ANTI-BLOAT):
- No unnecessary code or unused dependencies
- No placeholder screens unless explicitly requested
- No duplicated components or logic — reuse what exists
- No over-abstraction for simple features
- Only the files this feature requires, following the project structure
- Remove unused imports and commented-out code

ACCEPTANCE CRITERIA:
- Feature runs without runtime errors
- All required states handled
- No breakage of existing functionality
- Readable, maintainable code

OUTPUT FORMAT:
- Complete runnable files plus implementation steps
- Note any manual step the user must perform
""".trim()
    }

    /**
     * R9 — الإصلاح التلقائي: إضافة الأقسام الناقصة إلى برومبت قائم.
     * لا يدّعي إعادة كتابة كاملة — يضيف فقرات ناقصة بوضوح.
     */
    fun autoFix(prompt: String, missing: List<String>): String {
        if (missing.isEmpty()) return prompt
        val additions = missing.joinToString("\n") { section ->
            when {
                section.contains("الوصولية") || section.contains("ACCESSIBILITY") ->
                    "ACCESSIBILITY: add labels to all interactive elements; ensure contrast and screen-reader support."
                section.contains("معايير القبول") || section.contains("ACCEPTANCE") ->
                    "ACCEPTANCE CRITERIA: runs without errors; all states handled; no breakage; maintainable."
                section.contains("شكل التسليم") || section.contains("OUTPUT FORMAT") ->
                    "OUTPUT FORMAT: complete runnable files plus implementation steps."
                section.contains("الحالات") || section.contains("STATES") ->
                    "REQUIRED STATES: loading | error (message + retry) | empty | success."
                section.contains("التفاعلات") || section.contains("INTERACTIONS") ->
                    "INTERACTIONS: define every button, form, and navigation; validate inputs; handle success/failure."
                section.contains("مواصفات الواجهة") || section.contains("UI SPECIFICATION") ->
                    "UI SPECIFICATION: responsive layout; Arabic RTL; consistent spacing."
                else -> section + ": (auto-filled placeholder — edit before use)"
            }
        }
        return prompt + "\n\n═══ إصلاح تلقائي — أقسام ناقصة أضيفت ═══\n" + additions
    }

    private fun formatUiSpecAr(ui: UiAnalysisResult?): String {
        if (ui == null) return ""
        val sb = StringBuilder()
        sb.append("\n- شاشة مستوحاة: ").append(ui.screenType)
            .append(" | الاتجاه: ").append(if (ui.direction == LayoutDirection.RTL) "RTL (من اليمين لليسار)" else "LTR")
        ui.isDark?.let { sb.append(" | النمط: ").append(if (it) "داكن" else "فاتح") }
        if (ui.palette.isNotEmpty()) {
            sb.append("\n- لوحة الألوان (استلهام تقريبي): ")
            sb.append(ui.palette.joinToString("، ") { "${it.role.labelAr}=${it.hex} (${it.coveragePercent.toInt()}%)" })
        }
        val ordered = ui.elementsInReadingOrder().take(25)
        if (ordered.isNotEmpty()) {
            sb.append("\n- عناصر الواجهة المكتشفة (Compose / موضع نسبي 0..1000):")
            ordered.forEach { el ->
                sb.append("\n  * ").append(el.type.technicalLabel)
                    .append(" [").append(el.bounds.x1).append(",").append(el.bounds.y1)
                    .append("..").append(el.bounds.x2).append(",").append(el.bounds.y2).append("]")
                el.text?.takeIf { it.isNotBlank() }?.let { sb.append(" نص=\"").append(it.take(60)).append("\"") }
                el.icon?.takeIf { it.isNotBlank() }?.let { sb.append(" أيقونة=").append(it) }
                if (el.state != ElementState.NONE) sb.append(" حالة=").append(el.state.labelAr)
                sb.append(" (ثقة ").append((el.confidence * 100).toInt()).append("%)")
            }
        }
        ui.geometry.bodyTextSp?.let { body ->
            sb.append("\n- سلم الطباعة التقديري: نص المتن ~").append(body).append("sp")
            ui.geometry.headingTextSp?.let { h -> sb.append("، العناوين ~").append(h).append("sp") }
        }
        return sb.toString()
    }

    private fun formatUiSpecEn(ui: UiAnalysisResult?): String {
        if (ui == null) return ""
        val sb = StringBuilder()
        sb.append("\n- Inspired screen: ").append(ui.screenType)
            .append(" | Direction: ").append(ui.direction.name)
        ui.isDark?.let { sb.append(" | Theme: ").append(if (it) "dark" else "light") }
        if (ui.palette.isNotEmpty()) {
            sb.append("\n- Color palette (approximate inspiration): ")
            sb.append(ui.palette.joinToString(", ") { "${it.role.name}=${it.hex} (${it.coveragePercent.toInt()}%)" })
        }
        val ordered = ui.elementsInReadingOrder().take(25)
        if (ordered.isNotEmpty()) {
            sb.append("\n- Detected UI elements (Compose / normalized bounds 0..1000):")
            ordered.forEach { el ->
                sb.append("\n  * ").append(el.type.technicalLabel)
                    .append(" [").append(el.bounds.x1).append(",").append(el.bounds.y1)
                    .append("..").append(el.bounds.x2).append(",").append(el.bounds.y2).append("]")
                el.text?.takeIf { it.isNotBlank() }?.let { sb.append(" text=\"").append(it.take(60)).append("\"") }
                el.icon?.takeIf { it.isNotBlank() }?.let { sb.append(" icon=").append(it) }
                if (el.state != ElementState.NONE) sb.append(" state=").append(el.state.name)
                sb.append(" (conf ").append((el.confidence * 100).toInt()).append("%)")
            }
        }
        ui.geometry.bodyTextSp?.let { body ->
            sb.append("\n- Estimated type scale: body ~").append(body).append("sp")
            ui.geometry.headingTextSp?.let { h -> sb.append(", heading ~").append(h).append("sp") }
        }
        return sb.toString()
    }
}
