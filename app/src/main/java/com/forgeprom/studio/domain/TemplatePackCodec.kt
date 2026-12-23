package com.forgeprom.studio.domain

import com.forgeprom.studio.core.backup.SimpleJson
import com.forgeprom.studio.core.settings.CustomPromptTemplate

/**
 * v2.2 — حزمة قوالب قابلة للتصدير والاستيراد كملف JSON واحد.
 *
 * حدود صارمة عند الاستيراد (ملف خارجي غير موثوق): عدد وحجم وطول
 * حقول، وإزالة تكرار بالعنوان+الجسم، وتخطي التالف بدل إسقاط الحزمة
 * كلها. لا تُستورد معرّفات الملف؛ تُولّد معرّفات جديدة عند الحفظ حتى
 * لا تصطدم بقوالب قائمة ولا تستبدلها صامتًا.
 */
object TemplatePackCodec {

    const val FORMAT = "forgeprom.templates"
    const val VERSION = 1
    const val MAX_TEMPLATES = 200
    const val MAX_PACK_CHARS = 512 * 1024
    const val MAX_TITLE_CHARS = 120
    const val MAX_CATEGORY_CHARS = 60
    const val MAX_BODY_CHARS = 20_000

    data class ImportResult(
        val templates: List<CustomPromptTemplate>,
        val skipped: Int,
        val duplicates: Int
    )

    private val placeholder = Regex("\\{\\{([A-Za-z0-9_\\u0600-\\u06FF -]{1,60})\\}\\}")

    /** أسماء المتغيرات {{...}} الفريدة بترتيب ظهورها في جسم القالب. */
    fun placeholders(body: String): List<String> =
        placeholder.findAll(body).map { it.groupValues[1].trim() }
            .filter { it.isNotEmpty() }.distinct().toList()

    /** متغيرات لم تُملأ بعد — تُعرض للمستخدم بدل إرسال {{...}} كما هي. */
    fun missingVariables(body: String, variables: Map<String, String>): List<String> =
        placeholders(body).filter { variables[it].isNullOrBlank() }

    fun encode(templates: List<CustomPromptTemplate>, exportedAt: String): String =
        SimpleJson.stringifyLimited(
            linkedMapOf<String, Any?>(
                "format" to FORMAT,
                "version" to VERSION,
                "exportedAt" to exportedAt,
                "templates" to templates.take(MAX_TEMPLATES).map { t ->
                    linkedMapOf<String, Any?>(
                        "title" to t.title.take(MAX_TITLE_CHARS),
                        "category" to t.category.take(MAX_CATEGORY_CHARS),
                        "body" to t.body.take(MAX_BODY_CHARS)
                    )
                }
            ),
            MAX_PACK_CHARS
        )

    /** يرمي IllegalArgumentException برسالة عربية عند ملف ليس حزمة قوالب. */
    fun decode(text: String): ImportResult {
        require(text.length <= MAX_PACK_CHARS) { "حزمة القوالب أكبر من الحد المسموح" }
        val root = runCatching { SimpleJson.parse(text) as? Map<*, *> }.getOrNull()
            ?: throw IllegalArgumentException("الملف ليس حزمة قوالب صالحة")
        require(root["format"] == FORMAT) { "الملف ليس حزمة قوالب Forgeprom" }
        val version = (root["version"] as? Number)?.toInt() ?: 0
        require(version in 1..VERSION) { "إصدار حزمة القوالب غير مدعوم: $version" }
        val raw = root["templates"] as? List<*>
            ?: throw IllegalArgumentException("حزمة القوالب بلا قائمة قوالب")
        var skipped = 0
        var duplicates = 0
        val seen = mutableSetOf<String>()
        val out = mutableListOf<CustomPromptTemplate>()
        for (item in raw) {
            if (out.size >= MAX_TEMPLATES) { skipped++; continue }
            val map = item as? Map<*, *>
            val title = (map?.get("title") as? String)?.trim().orEmpty()
            val body = (map?.get("body") as? String)?.trim().orEmpty()
            if (title.isEmpty() || body.isEmpty() ||
                title.length > MAX_TITLE_CHARS || body.length > MAX_BODY_CHARS
            ) {
                skipped++
                continue
            }
            val key = ArabicSearch.normalize(title) + "\u0000" + body
            if (!seen.add(key)) { duplicates++; continue }
            out += CustomPromptTemplate(
                title = title,
                category = (map?.get("category") as? String)?.trim()
                    ?.take(MAX_CATEGORY_CHARS)?.ifBlank { "عام" } ?: "عام",
                body = body
            )
        }
        return ImportResult(out, skipped, duplicates)
    }
}
