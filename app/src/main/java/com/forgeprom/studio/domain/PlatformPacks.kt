package com.forgeprom.studio.domain

import com.forgeprom.studio.core.settings.PromptLanguage

/**
 * v1.8 — حزم منصات: ملحق قصير فوق أقسام الموجّه الـ12 يضيف قيود منصة
 * الكود المستهدفة دون نسخ الموجّه كله. نص ثابت محلي؛ لا اتصال بأي منصة
 * ولا ادعاء تكامل رسمي — توجيهات استعمال فقط، والمنصات تتغير.
 */
enum class PlatformPack(
    val labelAr: String,
    private val appendixAr: String,
    private val appendixEn: String
) {
    NONE("بدون حزمة منصة", "", ""),
    CLAUDE_CODE(
        "Claude Code",
        "حزمة منصة Claude Code:\n" +
            "- اعمل داخل مستودع المشروع القائم: اقرأ البنية والملفات ذات الصلة قبل أي تعديل.\n" +
            "- عدّل أقل عدد من الملفات بتعديلات موضعية، وشغّل الاختبارات والبناء واذكر النتيجة بصدق.\n" +
            "- لا تبعيات أو تغييرات بناء جديدة دون سبب معلن.",
        "Platform pack — Claude Code:\n" +
            "- Work inside the existing repository: read the structure and related files before editing.\n" +
            "- Touch the fewest files with local edits; run tests and build and report honestly.\n" +
            "- No new dependencies or build changes without a stated reason."
    ),
    CURSOR(
        "Cursor",
        "حزمة منصة Cursor:\n" +
            "- التزم بأسلوب الكود القائم في الملفات المفتوحة وتسمياتها، ولا تفرض نمطًا غريبًا عن المشروع.\n" +
            "- تعديلات صغيرة قابلة للمراجعة ملفًا ملفًا مع شرح بجملة لكل تغيير.\n" +
            "- لا حذف لكود يعمل ولا تغيير واجهات عامة دون ذكر الأثر.",
        "Platform pack — Cursor:\n" +
            "- Follow the existing code style and naming in the open files; do not impose a foreign pattern.\n" +
            "- Small reviewable edits, one sentence of explanation per change.\n" +
            "- Never delete working code or change public interfaces without stating impact."
    ),
    REPLIT(
        "Replit",
        "حزمة منصة Replit:\n" +
            "- اجعل المشروع يعمل بزر التشغيل مباشرة: نقطة دخول واضحة وأمر تشغيل واحد موثق.\n" +
            "- الأسرار من متغيرات البيئة فقط مع ذكر أسمائها، وتجنّب التبعيات الثقيلة.\n" +
            "- اذكر أي حدّ للبيئة بصراحة.",
        "Platform pack — Replit:\n" +
            "- Make the project run with the Run button: a clear entry point and one documented run command.\n" +
            "- Secrets only from environment variables (list names); avoid heavy dependencies.\n" +
            "- State any environment limit plainly."
    ),
    CHATGPT(
        "ChatGPT",
        "حزمة منصة ChatGPT:\n" +
            "- سلّم ملفات كاملة قابلة للنسخ مباشرة مع اسم كل ملف ومساره، لا مقتطفات ناقصة.\n" +
            "- اذكر أي خطوة يدوية أو مفتاح خارجي قبل الكود لا بعده.\n" +
            "- لا مكتبات أو واجهات مخترعة؛ عند الشك اذكر البديل الآمن.",
        "Platform pack — ChatGPT:\n" +
            "- Deliver complete copy-ready files with each file name and path, not partial snippets.\n" +
            "- State any manual step or external key before the code.\n" +
            "- No invented libraries or APIs; when unsure, name the safe alternative."
    );

    /** الملحق بلغة الموجّه؛ DUAL يأخذ الإنجليزي لأنه قسم التنفيذ التقني. */
    fun appendix(language: PromptLanguage): String = when (language) {
        PromptLanguage.AR -> appendixAr
        else -> appendixEn
    }

    /**
     * يلحق الحزمة بنهاية الموجّه مرة واحدة فقط (متكرر النداء لا يضاعفها)،
     * ويعيد النص كما هو عند NONE أو عند وجود الملحق سلفًا.
     */
    fun appendTo(prompt: String, language: PromptLanguage): String {
        val extra = appendix(language)
        if (extra.isBlank() || prompt.contains(extra)) return prompt
        return prompt.trimEnd() + "\n\n" + extra
    }

    companion object {
        fun fromName(name: String?): PlatformPack =
            entries.firstOrNull { it.name == name } ?: NONE
    }
}
