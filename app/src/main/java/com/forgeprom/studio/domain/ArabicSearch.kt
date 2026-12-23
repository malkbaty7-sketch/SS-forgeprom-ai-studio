package com.forgeprom.studio.domain

/**
 * تطبيع النص العربي للبحث المحلي.
 *
 * يزيل التشكيل والتطويل، ويوحّد الألف والياء والتاء المربوطة والهمزتين،
 * ثم يحوّل الحروف إلى صغيرة — حتى يجد المستخدم «مشروعى» عند كتابة «مشروعي»
 * أو «إنشاء» عند كتابة «انشاء». لا يغيّر النص المخزّن نفسه.
 */
object ArabicSearch {

    fun normalize(input: String): String {
        if (input.isEmpty()) return input
        val out = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '\u0610'..'\u061A', in '\u064B'..'\u065F', '\u0670',
                in '\u06D6'..'\u06ED', '\u0640' -> Unit

                'أ', 'إ', 'آ', 'ٱ' -> out.append('ا')
                'ى' -> out.append('ي')
                'ة' -> out.append('ه')
                'ؤ' -> out.append('و')
                'ئ' -> out.append('ي')
                else -> out.append(ch)
            }
        }
        return out.toString().lowercase()
    }

    /** هل يحتوي النص على كل كلمات الاستعلام بعد التطبيع؟ */
    fun matches(haystack: String, query: String): Boolean {
        val terms = tokens(query)
        if (terms.isEmpty()) return true
        val target = normalize(haystack)
        return terms.all { target.contains(it) }
    }

    /** كلمات الاستعلام المطبّعة الفريدة بترتيب ظهورها. */
    fun tokens(query: String): List<String> =
        normalize(query).trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.distinct()

    /**
     * v2.2 — درجة صلة حتمية: كل مصطلح موجود يضيف، والتكرار يساعد
     * بسقف، واكتمال كل المصطلحات مكافأة كبيرة، وبداية النص أقوى.
     * صفر يعني لا مطابقة لأي مصطلح.
     */
    fun score(haystack: String, query: String): Int {
        val terms = tokens(query)
        if (terms.isEmpty() || haystack.isBlank()) return 0
        val target = normalize(haystack)
        var total = 0
        var found = 0
        for (term in terms) {
            var count = 0
            var from = 0
            while (count < 5) {
                val at = target.indexOf(term, from)
                if (at < 0) break
                count++
                if (at < 40) total += 6
                from = at + term.length
            }
            if (count > 0) {
                found++
                total += 10 + (count - 1) * 2
            }
        }
        if (found == terms.size && terms.size > 1) total += 25
        return total
    }

    /**
     * v2.2 — مقتطف حول أول مطابقة في النص الأصلي (لا بدايته دائمًا)،
     * مع «…» عند القص. التطبيع قد يغيّر الأطوال بحذف التشكيل، لذا
     * نبحث تقريبيًا في الأصل المطبّع حرفًا بحرف دون حذف: نعيد بناء
     * نسخة بنفس الطول باستبدال المحذوف بمسافة.
     */
    fun snippetAround(text: String, query: String, maxChars: Int = 140): String {
        val clean = text.replace('\n', ' ').trim()
        if (clean.length <= maxChars) return clean
        val terms = tokens(query)
        val sameLength = buildString(clean.length) {
            for (ch in clean) {
                val n = normalize(ch.toString())
                append(if (n.length == 1) n[0] else ' ')
            }
        }
        val at = terms.map { sameLength.indexOf(it) }.filter { it >= 0 }.minOrNull()
            ?: return clean.take(maxChars) + "…"
        val start = (at - maxChars / 3).coerceAtLeast(0)
        val end = (start + maxChars).coerceAtMost(clean.length)
        val realStart = (end - maxChars).coerceAtLeast(0)
        return (if (realStart > 0) "…" else "") + clean.substring(realStart, end) +
            (if (end < clean.length) "…" else "")
    }
}
