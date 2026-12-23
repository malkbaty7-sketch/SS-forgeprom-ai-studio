package com.forgeprom.studio.domain

/**
 * v2.2 — سلامة التصدير: اسم ملف آمن من عنوان المستخدم (بلا مسارات
 * ولا محارف تحكم ولا أسماء محجوزة)، وهروب Markdown لعناوين قد
 * تكسر بنية الملف المصدّر. العربية تبقى كما هي.
 */
object ExportSafety {

    private val reserved = setOf(
        "con", "prn", "aux", "nul",
        "com1", "com2", "com3", "com4", "com5", "com6", "com7", "com8", "com9",
        "lpt1", "lpt2", "lpt3", "lpt4", "lpt5", "lpt6", "lpt7", "lpt8", "lpt9"
    )

    fun safeFileName(title: String, extension: String, fallback: String = "forgeprom"): String {
        val ext = extension.trim().trimStart('.').lowercase()
            .filter { it.isLetterOrDigit() }.take(10).ifBlank { "txt" }
        var base = title.trim()
            .map { ch ->
                if (ch in "/\\:*?\"<>|" || ch.code < 0x20 || ch.code == 0x7F) '-' else ch
            }
            .joinToString("")
            .replace(Regex("-{2,}"), "-")
            .replace(Regex("\\s+"), " ")
            .trim(' ', '-', '.')
            .take(80)
            .trim(' ', '-', '.')
        if (base.isBlank()) base = fallback
        if (base.lowercase() in reserved) base = "$base-file"
        return "$base.$ext"
    }

    /** يهرب محارف Markdown البنيوية في سطر عنوان واحد. */
    fun escapeMarkdownInline(text: String): String = buildString {
        for (ch in text.replace('\n', ' ').replace('\r', ' ')) {
            if (ch in "\\`*_[]()#+-.!|<>") append('\\')
            append(ch)
        }
    }.trim()
}
